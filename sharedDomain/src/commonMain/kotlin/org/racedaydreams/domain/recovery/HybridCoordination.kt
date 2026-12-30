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
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.workouts.ImportedWorkout
import org.racedaydreams.domain.workouts.WorkoutFocus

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
        /** The programme already cut it to one set an exercise, as it does beside a race. */
        val eased: Boolean = false,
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
        /** 0.37: three or more days in a row that are hard on the legs, whichever sport asks. */
        LEG_DAYS_IN_A_ROW,
        /** 0.37 (COACH-01): two weeks without one day free of training. */
        NO_REST_DAY,
    }

    /** One change the app can make when the athlete accepts it, and undo until that day. */
    data class Choice(val session: Session, val option: Option)

    data class Advice(
        val kind: Kind,
        /** The day the choice is about. */
        val date: LocalDate,
        /** The sessions involved; the first is the one worth changing. */
        val sessions: List<Session>,
        val headline: String,
        val why: String,
        val options: List<String>,
        /** What the app can do about it now; [options] are the athlete's own alternatives. */
        val choices: List<Choice> = emptyList(),
    ) {
        /** Set training days that clash again every week. */
        val weekly: Boolean
            get() =
                kind == Kind.LEGS_AND_RUN ||
                    kind == Kind.GRIP_AND_PULL ||
                    kind == Kind.LEG_DAYS_IN_A_ROW ||
                    kind == Kind.NO_REST_DAY

        /**
         * What "keep as planned" remembers: these sessions or, for set training days, the weekly
         * pattern, so someone who trains this way by choice is asked once and not every week.
         */
        val key: String
            get() =
                if (kind == Kind.NO_REST_DAY) "$kind:weekly"
                else if (weekly)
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
    private const val KEEP = "Keep it as planned"
    /** This many days in a row with training is worth pointing out. */
    const val REST_WINDOW = 14
    /** [review] looks this far back and ahead for a day without training. */
    const val DAYS_BACK = 7L
    const val DAYS_AHEAD = 13L
    /** Fewer demanding days than this in the next week is mostly easy training, by choice. */
    private const val DEMANDING_WEEK = 3
    private const val LEG_DAYS = 3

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
            .copy(eased = workout.definition().slots().all { (it.target()?.sets() ?: 2) <= 1 })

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

    /** [import] is what a health app and the athlete said about it, when it came from one. */
    fun strength(session: StrengthSession, import: ImportedWorkout? = null): Session {
        val date = CalendarDates.atOffset(session.startedAt(), session.offset())
        if (session.exercises().isEmpty() && session.blocks().isEmpty())
            return Session(
                Sport.STRENGTH,
                session.id(),
                date,
                import?.chosenKind?.label ?: "Strength workout",
                undetailed(session.rpe(), import),
                done = true,
            )
        val sets =
            session.exercises().map { block ->
                block.exercise() to
                    block.sets().count { TrainingExposure.workingSet(block.exercise().id(), it) }
            }
        return strength(session.id(), date, "Strength workout", sets)
            .with(session.blocks().filter { it.outcome != BlockOutcome.SKIPPED }.map { it.block })
            .let {
                val open = session.remembered().isNotEmpty() && it.demands.isEmpty()
                it.copy(done = true, demands = if (open) setOf(Demand.GENERAL) else it.demands)
            }
    }

    /**
     * 0.42: training happened, but not what it consisted of. It is neither heavy leg work nor rest
     * unless the athlete says how hard it was and which muscles it was for.
     */
    private fun undetailed(effort: Double?, import: ImportedWorkout?): Set<Demand> {
        if (effort != null && effort <= LIGHT_EFFORT) return emptySet()
        val out = mutableSetOf(Demand.GENERAL)
        if (effort == null || effort < HARD_EFFORT) return out
        val focus = import?.answers?.focus
        if (focus == WorkoutFocus.LOWER || focus == WorkoutFocus.FULL) out += Demand.LOWER_BODY
        if (focus == WorkoutFocus.UPPER || focus == WorkoutFocus.FULL) out += Demand.UPPER_BODY
        if (import?.chosenKind?.conditioning == true) out += Demand.HIGH_INTENSITY
        return out
    }

    private const val LIGHT_EFFORT = 4.0
    private const val HARD_EFFORT = 7.0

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
     * Advice for today and the next six days, soonest first. [sessions] holds planned sessions up
     * to [DAYS_AHEAD] and those done in the last [DAYS_BACK] days. Someone who trains in one sport
     * gets nothing here: their own programme already spaces its sessions.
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
        for (run in ahead) if (run.sport == Sport.RUN) legsYesterday(run, near)?.let { out += it }
        legDaysInARow(near, first)?.let { row ->
            // One note about the row says it all; its pairs are not repeated.
            val ids = row.sessions.map { it.id }.toSet()
            out.removeAll { it.kind == Kind.LEGS_AND_RUN && it.sessions.all { s -> s.id in ids } }
            out += row
        }
        (noRestDay(sessions, first) ?: noEasierDay(ahead, first))?.let { out += it }
        // One grip clash is reported once, not from both sides.
        return out.distinctBy { advice -> advice.kind to advice.sessions.map { it.id }.toSet() }
            .sortedWith(compareBy<Advice> { it.date.toEpochDay() }.thenBy { it.kind.ordinal })
    }

    private fun beforeRace(s: Session, season: RaceSeason, today: LocalDate): Advice? {
        // Asking for less when the plan already asks for little would only be noise.
        if (!s.demanding || s.eased && Demand.LOWER_BODY !in s.demands) return null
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
                listOf("Climb easily and stop early", "Climb after the race", KEEP)
            else listOf("Do the upper-body part only", "Use lighter weights", KEEP),
            choices(s, rest = true),
        )
    }

    private fun afterRace(s: Session, season: RaceSeason, today: LocalDate): Advice? {
        val yesterday =
            season.races.firstOrNull {
                it.date.plusDays(1) == s.date &&
                    it.distance.kilometres() > 10 &&
                    it.state != RaceState.CANCELLED &&
                    it.state != RaceState.MISSED
            }
        if (yesterday != null)
            return Advice(
                Kind.AFTER_RACE,
                s.date,
                listOf(s),
                "${s.title} is the day after ${yesterday.title.ifBlank { "your race" }}",
                "A full day off is a good default after a long race. Tiredness can last longer than soreness.",
                listOf("Go for an easy walk instead", KEEP),
                listOf(Choice(s, Option.REST)),
            )
        // Asking for less when the plan already asks for little would only be noise.
        if (!s.demanding || s.eased && Demand.LOWER_BODY !in s.demands) return null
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
            listOf("Keep it light", "Wait until you feel recovered", KEEP),
            choices(s, rest = true),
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
                KEEP,
            ),
            choices(s) + choices(run),
        )
    }

    /** The athlete's own recorded work counts, planned or not: hard legs before a hard run. */
    private fun legsYesterday(run: Session, near: List<Session>): Advice? {
        if (Demand.LOWER_BODY !in run.demands || run.race) return null
        val done =
            near.firstOrNull {
                it.done &&
                    Demand.LOWER_BODY in it.demands &&
                    run.date.toEpochDay() - it.date.toEpochDay() == 1L
            } ?: return null
        return Advice(
            Kind.LEGS_AND_RUN,
            run.date,
            listOf(run, done),
            "Your legs worked hard the day before your ${run.title.lowercase()}",
            "You recorded ${if (done.sport == Sport.RUN) "a hard run" else "demanding leg work"}. Tired legs can make the run harder than planned.",
            listOf("Move the run by a day or two", "Start easy and decide after the warm-up", KEEP),
            choices(run),
        )
    }

    private fun choices(s: Session, rest: Boolean = false): List<Choice> =
        if (s.done || s.race) emptyList()
        else
            listOfNotNull(
                    when (s.sport) {
                        Sport.RUN ->
                            if (Demand.HIGH_INTENSITY in s.demands) Option.EASY_INSTEAD
                            else if (Demand.LONG_ENDURANCE in s.demands) Option.SHORTER else null
                        Sport.STRENGTH -> Option.FEWER_SETS
                        Sport.CLIMB -> null
                    },
                    Option.REST.takeIf { rest },
                )
                .map { Choice(s, it) }

    private fun legDaysInARow(near: List<Session>, first: Long): Advice? {
        val hard = near.filter { Demand.LOWER_BODY in it.demands && !it.race }
        val days = hard.map { it.date.toEpochDay() }.toSet()
        val start =
            (first - 2 until first + HORIZON_DAYS).firstOrNull { d ->
                d - 1 !in days && (0 until LEG_DAYS).all { d + it in days } && d + LEG_DAYS > first
            } ?: return null
        val end = generateSequence(start) { it + 1 }.takeWhile { it in days }.last()
        val row =
            hard.filter { it.date.toEpochDay() in start..end }.sortedBy { it.date.toEpochDay() }
        val open = row.filter { !it.done && it.date.toEpochDay() >= first }
        // A day inside the row gives the most relief; the athlete picks which sport gives way.
        val inside = open.filter { it.date.toEpochDay() in start + 1..end }.ifEmpty { open }
        val gym = inside.firstOrNull { it.sport == Sport.STRENGTH }
        val run = inside.firstOrNull { it.sport == Sport.RUN }
        val pick = gym ?: run ?: return null
        return Advice(
            Kind.LEG_DAYS_IN_A_ROW,
            pick.date,
            listOf(pick) + (row - pick),
            "${end - start + 1} days in a row are hard on your legs",
            row.map { it.title }.distinct().joinToString(", ").replaceFirstChar { it.uppercase() } +
                ". Each is fine alone. An easier day between them helps you do the important ones well.",
            listOf("Move one of them to a day after an easy day", KEEP),
            listOfNotNull(gym, run).flatMap { choices(it) },
        )
    }

    /**
     * COACH-01: complete rest, not only an easier day. Past days count only when something was
     * recorded, so missing records are never read as training. It suggests the day that costs
     * least.
     */
    private fun noRestDay(sessions: List<Session>, first: Long): Advice? {
        val trained =
            sessions
                .filter {
                    if (it.done) it.date.toEpochDay() <= first else it.date.toEpochDay() >= first
                }
                .groupBy { it.date.toEpochDay() }
        val back = (1..DAYS_BACK).takeWhile { first - it in trained }.count()
        val ahead = (0..DAYS_AHEAD).takeWhile { first + it in trained }.count()
        if (back + ahead < REST_WINDOW || ahead < HORIZON_DAYS) return null
        val week = (first until first + HORIZON_DAYS).associateWith { trained.getValue(it) }
        val demanding = week.values.count { day -> day.any { it.demanding } }
        if (demanding < DEMANDING_WEEK) return null
        // Leaving out the only session of a day makes it a rest day. Key sessions stay.
        val open =
            week.values
                .mapNotNull { it.singleOrNull() }
                .filter { !it.done && !it.race && Demand.LOWER_BODY !in it.demands }
                // The same weekday every week, so the note stays about one day.
                .sortedBy { it.date.getDayOfWeek() }
        val picks =
            listOfNotNull(
                    open.firstOrNull { it.sport == Sport.RUN },
                    open.firstOrNull { it.sport != Sport.RUN },
                )
                .ifEmpty {
                    listOfNotNull(
                        week.values
                            .mapNotNull { it.singleOrNull() }
                            .firstOrNull { !it.done && !it.race && it.sport != Sport.RUN }
                    )
                }
        val pick = picks.firstOrNull() ?: return null
        return Advice(
            Kind.NO_REST_DAY,
            pick.date,
            picks,
            "Two weeks without a rest day",
            "You have training every day, and $demanding of the next 7 days are demanding. A day off gives your body time to adapt. Easy days help too, but they are not rest.",
            listOf(
                "Do two sessions on one day and leave the other free",
                "Choose fewer training days in your programme",
                KEEP,
            ),
            picks.map { Choice(it, Option.REST) },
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
            listOf("Leave out or lighten the pulling exercises", "Leave a day between them", KEEP),
            choices(if (s.sport == Sport.CLIMB && !other.done) other else s),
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
            listOf("Move one session, so that a day is free or easy", KEEP),
            choices(pick, rest = true),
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
