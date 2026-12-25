package org.racedaydreams.domain.recovery

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.time.*

/**
 * 0.30: how running, strength and climbing share a week. It adds no fatigue score and never
 * converts between kilometres, sets and attempts: it only compares which parts of the body two
 * nearby sessions ask for. Every result is advice with choices; nothing here moves, cancels or adds
 * a session. Running and strength rules reuse [TrainingRecovery] and [TrainingExposure].
 */
object HybridCoordination {
    enum class Sport {
        RUN,
        STRENGTH,
        CLIMB,
    }

    enum class Demand {
        LOWER_BODY,
        UPPER_BODY,
        GRIP,
        HIGH_INTENSITY,
        LONG_ENDURANCE,
        /** Something was done, but not enough is known to say what it asked for. */
        GENERAL,
    }

    data class Session(
        val sport: Sport,
        val id: String,
        val date: LocalDate,
        val title: String,
        val demands: Set<Demand>,
        val done: Boolean = false,
        val race: Boolean = false,
    ) {
        val demanding: Boolean
            get() = demands.any { it != Demand.GENERAL }
    }

    enum class Kind {
        RACE_NEAR,
        AFTER_RACE,
        LEGS_AND_RUN,
        GRIP_AND_PULL,
        NO_EASIER_DAY,
    }

    data class Advice(
        val kind: Kind,
        /** The day the choice is about. */
        val date: LocalDate,
        /** The sessions involved; the first is the one worth changing. */
        val sessions: List<Session>,
        val headline: String,
        val why: String,
        val options: List<String>,
    ) {
        /** Two set training days that clash again every week. */
        val weekly: Boolean
            get() = kind == Kind.LEGS_AND_RUN || kind == Kind.GRIP_AND_PULL

        /**
         * What "keep as planned" remembers: these sessions or, for set training days, the weekly
         * pattern, so someone who trains this way by choice is asked once and not every week.
         */
        val key: String
            get() =
                if (weekly)
                    "$kind:weekly:" +
                        sessions
                            .map { "${it.sport}-${it.date.getDayOfWeek()}" }
                            .sorted()
                            .joinToString("+")
                else "$kind:$date:" + sessions.joinToString("+") { it.id }
    }

    /** Upper-body or pulling sets, weighted like [TrainingExposure], that make a clash real. */
    const val PLANNED_UPPER = 2.0
    const val HORIZON_DAYS = 7L
    /** Home speaks up only this close to the day, when a choice is still practical. */
    const val HOME_DAYS = 3L

    // ---- What each session asks for ----

    fun run(workout: PlannedWorkout): Session =
        Session(
            Sport.RUN,
            workout.id(),
            workout.date(),
            title(workout.category()),
            when {
                !TrainingRecovery.demanding(workout) -> emptySet()
                workout.category() == WorkoutCategory.LONG_RUN ->
                    setOf(Demand.LOWER_BODY, Demand.LONG_ENDURANCE)
                else -> setOf(Demand.LOWER_BODY, Demand.HIGH_INTENSITY)
            },
            race = workout.category() == WorkoutCategory.RACE,
        )

    /** A recorded run is demanding only when its effort says so; otherwise that is unknown. */
    fun run(record: ActivityRecord, date: LocalDate): Session =
        Session(
            Sport.RUN,
            record.id(),
            date,
            "Recorded run",
            when (record.rpe()?.let { it >= 8 }) {
                true -> setOf(Demand.LOWER_BODY, Demand.HIGH_INTENSITY)
                false -> emptySet()
                null -> setOf(Demand.GENERAL)
            },
            done = true,
        )

    fun strength(
        id: String,
        date: LocalDate,
        title: String,
        sets: List<Pair<StrengthExercise, Int>>,
    ): Session = Session(Sport.STRENGTH, id, date, title, demands(sets))

    fun strength(workout: StrengthProgramme.Workout): Session =
        strength(
                workout.id(),
                workout.date(),
                workout.definition().title(),
                workout.definition().slots().map { it.exercise() to (it.target()?.sets() ?: 0) },
            )
            .with(workout.definition().structure()?.blocks.orEmpty())

    /** 0.35: runs and stations together are one hard session, not a run and a gym workout. */
    private fun Session.with(blocks: List<WorkoutBlock>): Session =
        if (
            blocks.any {
                it.purpose == WorkoutBlock.Purpose.RUN_AND_STATIONS ||
                    it.purpose == WorkoutBlock.Purpose.PART_SIMULATION ||
                    it.purpose == WorkoutBlock.Purpose.FULL_SIMULATION
            }
        )
            copy(demands = demands + Demand.LOWER_BODY + Demand.HIGH_INTENSITY)
        else this

    fun strength(session: GymProgramme.Session): Session =
        strength(
            session.id(),
            session.date(),
            session.title(),
            session.exercises().mapNotNull { planned ->
                ExerciseCatalog.definition(planned.exerciseId())?.exercise()?.let {
                    it to planned.sets()
                }
            },
        )

    fun strength(session: StrengthSession): Session {
        val date = CalendarDates.atOffset(session.startedAt(), session.offset())
        val sets =
            session.exercises().map { block ->
                block.exercise() to
                    block.sets().count { TrainingExposure.workingSet(block.exercise().id(), it) }
            }
        return strength(session.id(), date, "Strength workout", sets)
            .with(session.blocks().filter { it.outcome != BlockOutcome.SKIPPED }.map { it.block })
            .copy(done = true)
    }

    /**
     * Climbing always uses the grip and upper body. A harder grade or more attempts is not read as
     * more fatigue, and no effort is recorded, so nothing more is claimed.
     */
    fun climb(session: ClimbingSession): Session =
        Session(Sport.CLIMB, session.id, session.date(), "Bouldering", CLIMBING, done = true)

    fun climb(planned: PlannedClimb): Session =
        Session(Sport.CLIMB, planned.id, planned.date, "Bouldering", CLIMBING)

    private val CLIMBING = setOf(Demand.UPPER_BODY, Demand.GRIP)

    private val PULLING = setOf(BodyArea.LATS, BodyArea.UPPER_BACK, BodyArea.FOREARMS)

    private fun demands(sets: List<Pair<StrengthExercise, Int>>): Set<Demand> {
        var lower = 0.0
        var upper = 0.0
        var pulling = 0.0
        for ((exercise, count) in sets) {
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())) continue
            val weighted = count * TrainingExposure.demand(exercise).weight
            if (TrainingExposure.lowerBody(exercise)) lower += weighted else upper += weighted
            val areas = TrainingClassification.find(exercise.id())?.coachingPrimary().orEmpty()
            if (areas.any { it in PULLING }) pulling += weighted
        }
        return buildSet {
            if (lower >= TrainingExposure.PLANNED_LOWER_CONFLICT) add(Demand.LOWER_BODY)
            if (upper >= PLANNED_UPPER) add(Demand.UPPER_BODY)
            if (pulling >= PLANNED_UPPER) add(Demand.GRIP)
        }
    }

    // ---- What to say about the days ahead ----

    /**
     * Advice for today and the next six days, soonest first. [sessions] holds planned sessions and
     * those done in the last two days. Someone who trains in one sport gets nothing here: their own
     * programme already spaces its sessions.
     */
    fun review(sessions: List<Session>, season: RaceSeason, today: LocalDate): List<Advice> {
        val first = today.toEpochDay()
        val last = first + HORIZON_DAYS - 1
        val near = sessions.filter { it.date.toEpochDay() in first - 2..last + 1 }
        val ahead = near.filter { !it.done && it.date.toEpochDay() in first..last }
        if (near.map { it.sport }.toSet().size < 2 && season.races.isEmpty()) return emptyList()
        val out = mutableListOf<Advice>()
        val other = ahead.filter { it.sport != Sport.RUN }
        for (session in other) {
            val advice =
                beforeRace(session, season, today)
                    ?: afterRace(session, season, today)
                    ?: legs(session, near)
                    ?: grip(session, near)
            if (advice != null) out += advice
        }
        noEasierDay(ahead, first)?.let { out += it }
        // One grip clash is reported once, not from both sides.
        return out.distinctBy { advice -> advice.kind to advice.sessions.map { it.id }.toSet() }
            .sortedWith(compareBy<Advice> { it.date.toEpochDay() }.thenBy { it.kind.ordinal })
    }

    private fun beforeRace(s: Session, season: RaceSeason, today: LocalDate): Advice? {
        if (!s.demanding) return null
        val race =
            season.ahead(today).firstOrNull {
                val days = it.date.toEpochDay() - s.date.toEpochDay()
                val legs = Demand.LOWER_BODY in s.demands
                val window =
                    when (it.priority) {
                        RacePriority.A -> if (legs) 6 else 2
                        RacePriority.B -> if (legs) 3 else 1
                        RacePriority.C -> if (legs) 2 else 0
                    }
                days in 0..window
            } ?: return null
        val days = race.date.toEpochDay() - s.date.toEpochDay()
        val whenIs = if (days == 0L) "on race day" else "${days(days)} before your race"
        return Advice(
            Kind.RACE_NEAR,
            s.date,
            listOf(s),
            "${s.title} is $whenIs",
            if (Demand.LOWER_BODY in s.demands)
                "Heavy leg work can leave your legs sore on race day. Upper-body and light work is fine."
            else "You will race better if you arrive fresh. Easy movement is fine.",
            if (s.sport == Sport.CLIMB)
                listOf("Climb easily and stop early", "Climb after the race", "Keep it as planned")
            else
                listOf(
                    "Do the upper-body part only",
                    "Use lighter weights and fewer sets",
                    "Keep it as planned",
                ),
        )
    }

    private fun afterRace(s: Session, season: RaceSeason, today: LocalDate): Advice? {
        if (!s.demanding) return null
        val race =
            season.races
                .filter {
                    it.state == RaceState.COMPLETED ||
                        it.isUnresolved(today) ||
                        it.isAhead(today) && it.date.toEpochDay() < s.date.toEpochDay()
                }
                .firstOrNull { race ->
                    val since = s.date.toEpochDay() - race.date.toEpochDay()
                    val window =
                        PostRaceRecovery.window(
                                PostRaceRecovery.CompletedRace(
                                    race.date,
                                    race.distance,
                                    race.effort,
                                )
                            )
                            ?.easyOnlyDays ?: return@firstOrNull false
                    since in 1..(if (Demand.LOWER_BODY in s.demands) window else minOf(window, 3))
                } ?: return null
        val since = s.date.toEpochDay() - race.date.toEpochDay()
        return Advice(
            Kind.AFTER_RACE,
            s.date,
            listOf(s),
            "${s.title} is ${days(since)} after a race",
            if (Demand.LOWER_BODY in s.demands)
                "Your running is easy while you recover, so hard leg work here would work against it."
            else "The whole body is still recovering in the first few days after a race.",
            listOf("Keep it light", "Wait until you feel recovered", "Keep it as planned"),
        )
    }

    private fun legs(s: Session, near: List<Session>): Advice? {
        if (Demand.LOWER_BODY !in s.demands) return null
        val run =
            near
                .filter { it.sport == Sport.RUN && Demand.LOWER_BODY in it.demands }
                .firstOrNull {
                    // The same day, or the day before a run that is still to come.
                    val gap = it.date.toEpochDay() - s.date.toEpochDay()
                    gap == 0L || gap == 1L && !it.done
                } ?: return null
        val same = run.date == s.date
        return Advice(
            Kind.LEGS_AND_RUN,
            s.date,
            listOf(s, run),
            if (same) "Leg work and ${run.title.lowercase()} on the same day"
            else "Leg work the day before your ${run.title.lowercase()}",
            "Both ask a lot of your legs. ${if (same) "If you do both, run first and leave a few hours between them." else "Tired legs can make the run harder than planned."}",
            listOf(
                "Move the strength session",
                "Do the upper-body part and leave the leg work",
                "Keep both",
            ),
        )
    }

    private fun grip(s: Session, near: List<Session>): Advice? {
        if (Demand.GRIP !in s.demands) return null
        val other =
            near
                .filter {
                    it.sport != s.sport && it.sport != Sport.RUN && Demand.GRIP in it.demands
                }
                .firstOrNull {
                    val gap = s.date.toEpochDay() - it.date.toEpochDay()
                    gap == 0L || gap == 1L || gap == -1L && !it.done
                } ?: return null
        val climbing = if (s.sport == Sport.CLIMB) s else other
        val lifting = if (s.sport == Sport.CLIMB) other else s
        return Advice(
            Kind.GRIP_AND_PULL,
            s.date,
            if (other.done) listOf(s, other) else listOf(lifting, climbing),
            if (s.date == other.date) "Climbing and pulling exercises on the same day"
            else "Climbing next to a day of pulling exercises",
            "Both tire your grip, forearms and back. " +
                if (other.done && other.sport == Sport.CLIMB)
                    "You climbed ${if (s.date == other.date) "the same day" else "the day before"}; how hard it was is not recorded."
                else "Skin and fingers need easier days too.",
            listOf(
                "Leave out or lighten the pulling exercises",
                "Leave a day between them",
                "Keep both",
            ),
        )
    }

    private fun noEasierDay(ahead: List<Session>, first: Long): Advice? {
        val demanding = ahead.filter { it.demanding }
        if (demanding.map { it.sport }.toSet().size < 2) return null
        if (
            (0 until HORIZON_DAYS).any { d -> demanding.none { it.date.toEpochDay() == first + d } }
        )
            return null
        val movable = demanding.filter { it.sport != Sport.RUN }.sortedBy { it.date.toEpochDay() }
        val pick = movable.getOrNull(movable.size / 2) ?: return null
        return Advice(
            Kind.NO_EASIER_DAY,
            pick.date,
            listOf(pick),
            "No easier day in the next 7 days",
            "Every day has a demanding session. At least one easy or free day helps you absorb the training.",
            listOf("Leave out one strength or climbing session", "Keep it light", "Keep the week"),
        )
    }

    private fun days(count: Long) = if (count == 1L) "1 day" else "$count days"

    private fun title(category: WorkoutCategory): String =
        when (category) {
            WorkoutCategory.TEMPO_THRESHOLD_RUN -> "Tempo run"
            WorkoutCategory.ZONE_2_RUN -> "Zone 2 run"
            else -> category.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
}
