package org.racedaydreams.domain.strength

import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.CheckIn
import org.racedaydreams.domain.wellbeing.Feeling
import org.racedaydreams.domain.wellbeing.FeelingFactor

/**
 * 0.33: what to do next about a goal. It reads recorded comparable sets, races, nearby sessions and
 * the athlete's own check-in, and offers choices. It never edits a goal, a date, a weight or a
 * programme, and a good health reading never raises the work.
 */
object StrengthGoalCoaching {
    enum class Stage(val label: String) {
        REACHED("Reached"),
        PAUSED("Paused"),
        BASELINE("Finding your starting point"),
        RECOVERING("Recovery first"),
        RACE("Holding for a race"),
        RETURNING("Coming back"),
        EASE("Ease back"),
        PLATEAU("Level for a while"),
        PROGRESSING("Moving forward"),
        STEADY("Building"),
    }

    data class Context(
        val asOf: Instant,
        val today: LocalDate,
        val season: RaceSeason = RaceSeason.EMPTY,
        /** Planned and recent sessions in every sport (see [HybridCoordination]). */
        val nearby: List<HybridCoordination.Session> = emptyList(),
        val checkIn: CheckIn? = null,
        /** Lasting health readings that agree. They may add a caution, never more work. */
        val recoveryCaution: Boolean = false,
    )

    data class Reading(
        val stage: Stage,
        val headline: String,
        val why: String,
        /** Choices for the athlete, gentlest first; none is applied by itself. */
        val options: List<String>,
        /** The closest comparable set, for the current value. */
        val latest: StrengthGoalEvidence.Comparable? = null,
        /** The set that last improved on everything comparable before it. */
        val lastImprovement: StrengthGoalEvidence.Comparable? = null,
        val reached: StrengthGoalResult? = null,
    ) {
        /** True when a step up should wait, whatever one good workout suggests. */
        val holds: Boolean
            get() =
                stage == Stage.RECOVERING ||
                    stage == Stage.RACE ||
                    stage == Stage.RETURNING ||
                    stage == Stage.EASE ||
                    stage == Stage.PAUSED
    }

    fun read(goal: StrengthGoal, sessions: List<StrengthSession>, context: Context): Reading {
        val target = goal.target as? StrengthGoalTarget.Performance
        val sets = target?.let { StrengthGoalEvidence.comparable(it, sessions, context.asOf) }
        val improvement = sets?.let(::lastImprovement)
        val latest = sets?.lastOrNull()
        fun reading(
            stage: Stage,
            headline: String,
            why: String,
            vararg options: String,
            reached: StrengthGoalResult? = null,
        ) = Reading(stage, headline, why, options.toList(), latest, improvement, reached)

        (goal.result ?: StrengthGoalEvidence.achievement(goal, sessions, context.asOf))?.let {
            return reading(
                Stage.REACHED,
                "You did it on ${plainDate(it.date)}",
                if (it.setId == null) "Your recorded weeks meet this goal."
                else "One recorded working set met the whole target.",
                "Mark it complete",
                "Set a new target",
                "Keep what you have built",
                reached = it,
            )
        }
        if (goal.status == StrengthGoal.Status.PAUSED)
            return reading(
                Stage.PAUSED,
                "Paused",
                "Your history is kept, and new workouts are not planned around it.",
                "Resume when you are ready",
            )
        recovering(goal, context)?.let {
            return reading(
                Stage.RECOVERING,
                "Recovery comes first",
                it,
                "Rest or train lightly",
                "Do other muscles today",
            )
        }
        raceHold(goal, context)?.let {
            return reading(
                Stage.RACE,
                "Hold your strength for now",
                it,
                "Keep the weight and do fewer sets",
                "Leave leg work until after the race",
            )
        }
        if (target == null) return general(goal, sessions, context, ::reading)
        if (sets.isNullOrEmpty())
            return reading(
                Stage.BASELINE,
                "Record a comfortable starting set",
                "There is no comparable set yet. Leave 3 or more repetitions in reserve; no maximum attempt is needed.",
                "Add the exercise to your next workout",
            )
        val days = sets.map { it.date.toEpochDay() }.distinct()
        val sinceLast = context.today.toEpochDay() - days.last()
        if (sinceLast >= ProgrammeAdaptation.REBUILD_GAP_DAYS)
            return reading(
                Stage.RETURNING,
                "Start lighter and rebuild",
                "Your last comparable set was $sinceLast days ago. Nothing is lost from your history, but it may not show today's strength.",
                "Begin below your last weight",
                "Give it two or three workouts before stepping up",
            )
        // Only the current run of training counts; an earlier spell ended with a long gap.
        val spell = currentSpell(sets)
        val workouts = spell.groupBy { it.workoutId }.values.toList()
        if (workouts.size < sets.groupBy { it.workoutId }.size && workouts.size < BACK_AFTER)
            return reading(
                Stage.RETURNING,
                "Rebuild before stepping up",
                "You are back after a break. Repeat comfortable sets until training feels normal again.",
                "Repeat the same weight",
            )
        if (workouts.size < StrengthGoalFeasibility.BASELINE_SESSIONS)
            return reading(
                Stage.BASELINE,
                "One more comparable workout",
                "One workout is a useful start. A second shows whether it is typical.",
                "Repeat the same exercise and equipment",
            )
        if (
            workouts.takeLast(HARD_WORKOUTS).let { recent ->
                recent.size == HARD_WORKOUTS &&
                    recent.all { sets -> sets.any { (it.set.coachingRpe() ?: 0.0) >= TOO_HARD } }
            }
        )
            return reading(
                Stage.EASE,
                "Recent sets were very hard",
                "Two workouts in a row had a set at RPE 9 or more. That leaves little room to recover.",
                "Repeat the weight with fewer repetitions",
                "Use a little less weight",
                "Leave an extra day between sessions",
            )
        if (plateau(workouts))
            return reading(
                Stage.PLATEAU,
                "Try a small change or an easier week",
                "Your results have stayed level for at least $PLATEAU_WEEKS weeks. That happens to everyone and is not a failure.",
                "Keep the weight and aim for one more repetition",
                "Take an easier week, then repeat",
                "Change the repetition range for a few weeks",
                "Review the target or its date",
            )
        if (improvement != null && improvement.workoutId == workouts.last().first().workoutId)
            return reading(
                Stage.PROGRESSING,
                "Repeat your best sets before stepping up",
                "Your latest workout was your best comparable one. One good day is not yet a new level.",
                "Repeat the same sets",
            )
        return reading(
            Stage.STEADY,
            "Repeat your planned sets until they are steady",
            "Step up only when every set reaches the top of its range at the planned effort.",
            "Follow the next planned session",
        )
    }

    private fun general(
        goal: StrengthGoal,
        sessions: List<StrengthSession>,
        context: Context,
        reading: (Stage, String, String, Array<out String>, StrengthGoalResult?) -> Reading,
    ): Reading {
        val target = goal.target
        if (target is StrengthGoalTarget.Consistency) {
            val weeks = StrengthGoalEvidence.weeks(goal, target, sessions, context.asOf)
            val met = weeks.count { it.met }
            val now = weeks.lastOrNull()?.sessions ?: 0
            return reading(
                Stage.STEADY,
                "$met of ${target.weeks} weeks",
                "$now of ${target.sessionsPerWeek} sessions this week. A week off for illness, tiredness or a race takes nothing away.",
                arrayOf("Follow the next planned session"),
                null,
            )
        }
        return reading(
            Stage.STEADY,
            if (goal.kind == StrengthGoalKind.MAINTENANCE) "Keep it steady" else "Keep training",
            when (goal.kind) {
                StrengthGoalKind.MUSCLE ->
                    "Regular, varied work for these muscles is what the app can show. It cannot measure their size."
                StrengthGoalKind.MAINTENANCE ->
                    "Two sets at your usual effort are planned for each exercise."
                else -> "This goal shapes your workouts. There is no number to reach."
            },
            arrayOf("Follow the next planned session"),
            null,
        )
    }

    /** The newest set that beats every earlier comparable one on load and count together. */
    private fun lastImprovement(
        sets: List<StrengthGoalEvidence.Comparable>
    ): StrengthGoalEvidence.Comparable? =
        sets.indices.lastOrNull { improves(sets[it], sets.subList(0, it)) }?.let { sets[it] }

    /** A first set is a starting point, not an improvement. No estimate is involved. */
    private fun improves(
        set: StrengthGoalEvidence.Comparable,
        earlier: List<StrengthGoalEvidence.Comparable>,
    ): Boolean =
        earlier.any { it.workoutId != set.workoutId } && earlier.none { covers(it.set, set.set) }

    private fun covers(a: StrengthSession.SetEntry, b: StrengthSession.SetEntry) =
        a.kilograms() >= b.kilograms() &&
            a.reps() >= b.reps() &&
            (a.durationSeconds() ?: 0L) >= (b.durationSeconds() ?: 0L)

    private fun currentSpell(
        sets: List<StrengthGoalEvidence.Comparable>
    ): List<StrengthGoalEvidence.Comparable> {
        var start = 0
        for (i in 1 until sets.size) if (
            sets[i].date.toEpochDay() - sets[i - 1].date.toEpochDay() >=
                ProgrammeAdaptation.REBUILD_GAP_DAYS
        )
            start = i
        return sets.subList(start, sets.size)
    }

    /**
     * Level only after [PLATEAU_WORKOUTS] later workouts over [PLATEAU_WEEKS] weeks fail to improve
     * on what came before. One or two poor sessions never count, and neither does a break.
     */
    private fun plateau(workouts: List<List<StrengthGoalEvidence.Comparable>>): Boolean =
        level(
            attempts(workouts.map { sets -> sets.first().date.toEpochDay() to sets.map { it.set } })
        )

    /**
     * 0.41: the same rule for an exercise without a goal, so months at one weight are said and not
     * only repeated. Null while it moves, after a break, or without enough workouts.
     */
    internal fun levelNote(
        exercise: StrengthExercise,
        recorded: List<StrengthSession>,
        asOf: Instant,
    ): String? {
        val workouts =
            ConditioningAnalytics.strengthOnly(recorded)
                .filter { !it.startedAt().isAfter(asOf) }
                .sortedBy { it.startedAt() }
                .map { session ->
                    CalendarDates.atOffset(session.startedAt(), session.offset()).toEpochDay() to
                        session
                            .exercises()
                            .filter { it.exercise().id() == exercise.id() }
                            .flatMap { it.sets() }
                            .filter { StrengthProgressionAdvisor.comparable(exercise, it) }
                }
                .filter { it.second.isNotEmpty() }
        val setup =
            StrengthProgressionAdvisor.setup((workouts.lastOrNull() ?: return null).second[0])
        val same =
            workouts
                .map { (day, sets) ->
                    day to sets.filter { StrengthProgressionAdvisor.setup(it) == setup }
                }
                .filter { it.second.isNotEmpty() }
        val gap =
            (1 until same.size).lastOrNull {
                same[it].first - same[it - 1].first >= ProgrammeAdaptation.REBUILD_GAP_DAYS
            } ?: 0
        val attempts = attempts(same.drop(gap))
        if (!level(attempts)) return null
        // 0.42: said when it becomes true and then at most once in four weeks, each time with
        // another thing to try. In between nothing has changed, so nothing is repeated. The weeks
        // are fixed on the calendar, so the answer does not depend on how much history is read.
        val before = attempts.dropLast(1)
        val period = attempts.last().first / LEVEL_REPEAT_DAYS
        val news =
            !level(before) ||
                before.last().first / LEVEL_REPEAT_DAYS != period &&
                    level(
                        before.filter { it.first <= attempts.last().first - LEVEL_REPEAT_DAYS / 2 }
                    )
        if (!news) return null
        return "Your results have been level for at least $PLATEAU_WEEKS weeks, which happens to everyone. ${LEVEL_IDEAS[(period % LEVEL_IDEAS.size).toInt()]}"
    }

    private const val LEVEL_REPEAT_DAYS = 28L

    /** One thing to try at a time. */
    private val LEVEL_IDEAS =
        listOf(
            "Next time, try one more repetition in your first set.",
            "An easier week with the same weight and fewer sets often helps. Then try again.",
            "Another repetition range for three or four weeks can help, or a similar exercise. If keeping this level suits you, nothing needs to change.",
        )

    /** A planned easier workout is lighter for no more repetitions. It is no attempt to improve. */
    private fun attempts(
        workouts: List<Pair<Long, List<StrengthSession.SetEntry>>>
    ): List<Pair<Long, List<StrengthSession.SetEntry>>> {
        val out = mutableListOf<Pair<Long, List<StrengthSession.SetEntry>>>()
        for (workout in workouts) {
            val before = out.lastOrNull()?.second
            val easier =
                before != null &&
                    workout.second.maxOf { it.kilograms() } <
                        before.maxOf { it.kilograms() } * EASIER &&
                    workout.second.maxOf { it.reps() } <= before.maxOf { it.reps() }
            if (!easier) out += workout
        }
        return out
    }

    private const val EASIER = .92

    private fun level(workouts: List<Pair<Long, List<StrengthSession.SetEntry>>>): Boolean {
        if (workouts.size <= PLATEAU_WORKOUTS) return false
        // Both limits must be met, so frequent training needs more workouts, not a longer wait.
        val last = workouts.last().first
        val from =
            workouts.indices.lastOrNull {
                workouts.size - it >= PLATEAU_WORKOUTS &&
                    last - workouts[it].first >= PLATEAU_WEEKS * 7L
            } ?: return false
        val recent = workouts.drop(from).flatMap { it.second }
        val earlier = workouts.take(from).flatMap { it.second }
        if (earlier.isEmpty()) return false
        return recent.none { set -> earlier.none { covers(it, set) } }
    }

    // ---- Recovery, races and nearby sessions ----

    private fun recovering(goal: StrengthGoal, context: Context): String? {
        val checkIn = context.checkIn?.takeIf { it.isCurrent(context.today) }
        when (checkIn?.feeling) {
            Feeling.PAIN ->
                return "You reported pain or a possible injury. Do not train through it; a health professional can help."
            Feeling.UNWELL -> return "You said you are unwell. The goal will wait."
            Feeling.SIGNIFICANT -> return "You said you are very tired."
            else -> {}
        }
        val areas = areas(goal)
        val factors = checkIn?.factors.orEmpty()
        if (FeelingFactor.HEAVY_LEGS in factors && lower(goal))
            return "You said your legs feel heavy."
        if (FeelingFactor.GRIP in factors && areas.any { it in pulling })
            return "You said your grip or forearms are tired."
        if (FeelingFactor.UPPER_BODY in factors && areas.isNotEmpty() && !lower(goal))
            return "You said your upper body is sore."
        return null
    }

    /** Why leg strength is held around a race, or null when no race is close enough to matter. */
    fun raceHold(goal: StrengthGoal, context: Context): String? {
        if (!lower(goal)) return null
        return raceNear(context)
    }

    /** Why training is held around a race, whatever the goal, or null when none is close. */
    internal fun raceNear(context: Context): String? {
        val today = context.today.toEpochDay()
        context.season.races
            .filter { it.date.toEpochDay() <= today }
            .filter { it.state == RaceState.COMPLETED || it.isUnresolved(context.today) }
            .firstOrNull { race ->
                val window =
                    PostRaceRecovery.window(
                        PostRaceRecovery.CompletedRace(race.date, race.distance, race.effort)
                    )
                window != null && today - race.date.toEpochDay() <= window.easyOnlyDays
            }
            ?.let {
                return "You are still recovering from ${it.title}. Leg strength returns gradually once easy running feels normal."
            }
        val ahead = context.season.ahead(context.today)
        ahead
            .firstOrNull { race ->
                race.date.toEpochDay() - today <=
                    when (race.priority) {
                        RacePriority.A -> 14
                        RacePriority.B -> 7
                        RacePriority.C -> 3
                    }
            }
            ?.let { race ->
                val next =
                    ahead.firstOrNull {
                        it.date.toEpochDay() > race.date.toEpochDay() &&
                            it.date.toEpochDay() - race.date.toEpochDay() <= CLOSE_RACES
                    }
                return "${race.title} is on ${plainDate(race.date)}, and fresh legs matter more than a new best." +
                    if (next != null)
                        " Another race follows soon after, so expect to hold your strength until both are done."
                    else ""
            }
        return null
    }

    /** What a one-off workout today should use, with the reason for anything left out. */
    data class Today(val policy: StrengthGoalPolicy, val notes: List<String>)

    /**
     * 0.33: goals for one workout now. A target is left out when it was trained in the last two
     * days, is planned for today or tomorrow, or when recovery, a race, a hard run or climbing
     * comes first. The planned programme is only read; it is never changed.
     */
    fun today(
        goals: StrengthGoals,
        sessions: List<StrengthSession>,
        plannedExercises: Map<LocalDate, Set<String>>,
        context: Context,
    ): Today {
        val notes = mutableListOf<String>()
        val now = context.today.toEpochDay()
        val kept =
            goals.active.filter { goal ->
                val id = goal.exerciseId ?: return@filter true
                val name = ExerciseCatalog.definition(id)?.exercise()?.name() ?: return@filter true
                val trained =
                    sessions.any { session ->
                        val age =
                            now -
                                CalendarDates.atOffset(session.startedAt(), session.offset())
                                    .toEpochDay()
                        age in 0..1 && session.exercises().any { it.exercise().id() == id }
                    }
                val planned =
                    plannedExercises.any { (date, ids) ->
                        date.toEpochDay() - now in 0..1 && id in ids
                    }
                val near = context.nearby.filter { it.date.toEpochDay() - now in -1..1 }
                val reason =
                    when {
                        trained -> "$name was trained in the last two days"
                        planned -> "$name is already in your programme today or tomorrow"
                        recovering(goal, context) != null ->
                            "$name is left out because of how you said you feel"
                        raceHold(goal, context) != null -> "$name is left out because of a race"
                        lower(goal) &&
                            near.any {
                                it.sport == Sport.RUN && Demand.LOWER_BODY in it.demands && !it.done
                            } -> "$name is left out because a demanding run is close"
                        areas(goal).any { it in pulling } && near.any { it.sport == Sport.CLIMB } ->
                            "$name is left out because climbing is close"
                        else -> null
                    }
                if (reason != null) notes += "$reason. Add it yourself if you prefer."
                reason == null
            }
        if (context.recoveryCaution && kept.any { it.exerciseId != null })
            notes +=
                "Your recent readings differ from your usual ones. Check how you feel before the goal sets; nothing has been changed."
        val ids = kept.map { it.id }.toSet()
        val asOf = context.asOf
        return Today(
            StrengthGoalPolicy.of(
                StrengthGoals(goals.all.filter { it.id in ids }),
                sessions,
                asOf,
                context.today,
            ),
            notes,
        )
    }

    /**
     * What an active goal adds to a progression review of its exercise: a reason to wait, and which
     * workouts say something about this prescription.
     */
    class Guide internal constructor(val hold: String?) {
        /**
         * The workouts that say something about this prescription. A main goal is practised on two
         * days with different counts, so the other day's workout is neither a failure nor a success
         * here and is set aside. A workout that was too hard always stays.
         */
        class Evidence(
            val sessions: List<StrengthSession>,
            /**
             * The newest workout had fewer repetitions at a weight that is not heavier, and no
             * effort. It may be the other day or a miss, so nothing should change.
             */
            val unclear: Boolean,
        )

        fun evidence(
            exerciseId: String,
            counts: IntRange,
            maximumRpe: Number,
            timed: Boolean,
            sessions: List<StrengthSession>,
        ): Evidence {
            fun count(set: StrengthSession.SetEntry) =
                if (timed) set.durationSeconds()?.toInt() ?: 0 else set.reps()
            val working =
                sessions.associateWith { session ->
                    session
                        .exercises()
                        .filter { it.exercise().id() == exerciseId }
                        .flatMap { block ->
                            block.sets().filter {
                                StrengthProgressionAdvisor.evidence(block.exercise(), it)
                            }
                        }
                }
            val onTarget = working.values.filter { sets -> sets.any { count(it) in counts } }
            fun hard(sets: List<StrengthSession.SetEntry>) =
                sets.any { (it.coachingRpe() ?: 0.0) > maximumRpe.toDouble() + .5 }
            fun fewer(sets: List<StrengthSession.SetEntry>) =
                sets.isNotEmpty() &&
                    sets.all { count(it) < counts.first && count(it) >= counts.first * FEWER }
            fun explained(sets: List<StrengthSession.SetEntry>): Boolean {
                val load = sets.maxOf { it.kilograms() }
                return load <= 0 ||
                    sets.all { it.coachingRpe() != null } ||
                    onTarget.all { other -> other.all { it.kilograms() < load } }
            }
            fun otherDay(sets: List<StrengthSession.SetEntry>): Boolean {
                if (sets.isEmpty() || hard(sets)) return false
                if (fewer(sets)) return explained(sets)
                val load = sets.maxOf { it.kilograms() }
                return sets.all { count(it) > counts.last } &&
                    onTarget.any { other -> other.all { it.kilograms() > load } }
            }
            val kept = sessions.filterNot { otherDay(working.getValue(it)) }
            val newest =
                kept
                    .filter { working.getValue(it).isNotEmpty() }
                    .maxWithOrNull(compareBy { it.startedAt() })
                    ?.let(working::getValue)
            return Evidence(kept, newest != null && fewer(newest) && !hard(newest))
        }
    }

    /**
     * Guidance for [exerciseId], or null without a current or recent goal for it, so that
     * progression without a goal stays exactly as it was.
     */
    fun guide(
        exerciseId: String,
        goals: StrengthGoals,
        sessions: List<StrengthSession>,
        context: Context,
    ): Guide? {
        val goal = goals.active.firstOrNull { it.exerciseId == exerciseId }
        if (goal == null) {
            // A programme built around the goal keeps its two days after a pause or a finish.
            val from = context.today.minusDays(PROGRAMME_DAYS).toEpochDay()
            val recent =
                goals.all.any { past ->
                    past.exerciseId == exerciseId &&
                        past.changes.lastOrNull()?.let {
                            CalendarDates.atOffset(it.at, past.offset).toEpochDay() >= from
                        } == true
                }
            return if (recent) Guide(null) else null
        }
        val reading = read(goal, sessions, context)
        return Guide(if (reading.holds) "${reading.headline}. ${reading.why}" else null)
    }

    /** Why a suggested step up should wait, or null. */
    fun holdReason(
        exerciseId: String,
        goals: StrengthGoals,
        sessions: List<StrengthSession>,
        context: Context,
    ): String? = guide(exerciseId, goals, sessions, context)?.hold

    private fun areas(goal: StrengthGoal): Set<BodyArea> =
        ExerciseMetadataCatalog.find(goal.exerciseId)?.primaryAreas()?.toSet() ?: emptySet()

    private fun lower(goal: StrengthGoal): Boolean =
        goal.exerciseId?.let { StrengthGoalPolicy.lowerBody(it) } == true

    private val pulling =
        setOf(BodyArea.LATS, BodyArea.UPPER_BACK, BodyArea.BICEPS, BodyArea.FOREARMS)

    // Our choices, not research findings.
    const val PLATEAU_WORKOUTS = 4
    const val PLATEAU_WEEKS = 3
    /** A planned lower count is at least this share of the other day's. */
    private const val FEWER = 0.4
    private const val HARD_WORKOUTS = 2
    private const val TOO_HARD = 9.0
    private const val BACK_AFTER = 3
    private const val CLOSE_RACES = 28L
    /** The longest generated programme, 26 weeks. */
    private const val PROGRAMME_DAYS = 182L
}
