package org.racedaydreams.domain.strength

import kotlin.math.ceil
import org.racedaydreams.domain.preparation.WarmUpSetPlanner
import org.racedaydreams.domain.time.*

/**
 * 0.33: what the athlete's own records say about a goal, in words. There is no probability,
 * percentage or predicted date. The pace is not a forecast of the athlete: it is how many workouts
 * the app's own progression rule needs at the very least, which is known exactly.
 */
object StrengthGoalFeasibility {
    enum class State(val label: String) {
        INCOMPATIBLE("Needs a change"),
        BASELINE_NEEDED("Starting point needed"),
        BASELINE_READY("Starting point recorded"),
        REASONABLE("Room to progress"),
        AMBITIOUS("Ambitious"),
        UNCERTAIN("Hard to judge"),
    }

    data class Context(
        val today: LocalDate,
        val asOf: Instant,
        /** Strength days available each week. */
        val sessionsPerWeek: Int,
        /** Null when the athlete's equipment is not known. */
        val equipment: Set<ExerciseMetadata.Equipment>? = null,
        val experience: GymProgramme.Experience? = null,
        /** Weeks before the target date in which a race or its recovery comes first. */
        val easierWeeks: Int = 0,
        /** Current reasons for less training, already in plain words. */
        val recovery: List<String> = emptyList(),
    )

    data class Assessment(
        val state: State,
        val summary: String,
        val reasons: List<String>,
        /** The closest comparable recorded set, or null without one. */
        val current: StrengthGoalEvidence.Comparable?,
        /** The target was already recorded before the goal was set. */
        val alreadyDone: Boolean = false,
    )

    fun assess(
        kind: StrengthGoalKind,
        target: StrengthGoalTarget,
        targetDate: LocalDate?,
        exercise: StrengthExercise?,
        sessions: List<StrengthSession>,
        context: Context,
    ): Assessment {
        if (targetDate != null && targetDate.toEpochDay() <= context.today.toEpochDay())
            return blocked("Choose a date after today, or no date.")
        return when (target) {
            is StrengthGoalTarget.Performance ->
                performance(target, targetDate, exercise, sessions, context)
            is StrengthGoalTarget.Consistency -> consistency(target, targetDate, context)
            is StrengthGoalTarget.Muscles ->
                Assessment(
                    State.BASELINE_READY,
                    "The app can show the training these muscles get. It cannot measure muscle size.",
                    context.recovery,
                    null,
                )
            StrengthGoalTarget.None ->
                Assessment(
                    State.BASELINE_READY,
                    if (kind == StrengthGoalKind.MAINTENANCE)
                        "Your recent results are what this goal protects."
                    else "This goal guides your training. There is no number to reach.",
                    context.recovery,
                    null,
                )
        }
    }

    private fun performance(
        target: StrengthGoalTarget.Performance,
        targetDate: LocalDate?,
        exercise: StrengthExercise?,
        sessions: List<StrengthSession>,
        context: Context,
    ): Assessment {
        StrengthGoal.incompatibility(target, exercise)?.let {
            return blocked(it)
        }
        val available =
            context.equipment?.let {
                ExerciseMetadataCatalog.find(target.exerciseId)?.equipment()?.availableWith(it)
            }
        if (available == false)
            return blocked(
                "${exercise!!.name()} needs equipment you have not listed. Add it, or choose another exercise."
            )
        val all = StrengthGoalEvidence.comparable(target, sessions, context.asOf)
        val from = context.today.minusDays(RECENT_DAYS).toEpochDay()
        val recent = all.filter { it.date.toEpochDay() >= from }
        val done = all.lastOrNull { StrengthGoalEvidence.reaches(target, it.set) }
        val reasons = mutableListOf<String>()
        if (recent.map { it.workoutId }.distinct().size < BASELINE_SESSIONS) {
            if (all.isEmpty())
                reasons += "No comparable set of ${exercise!!.name()} is recorded yet."
            else if (recent.isEmpty())
                reasons +=
                    "The last comparable set was on ${plainDate(all.last().date)}. It stays in your history, but it may not show today's strength."
            else reasons += "Only one recent workout has a comparable set."
            reasons += context.recovery
            return Assessment(
                State.BASELINE_NEEDED,
                "Start with about two weeks of comfortable sets, leaving 3 or more repetitions in reserve. No maximum attempt is needed.",
                reasons,
                closest(target, recent.ifEmpty { all }),
                done != null,
            )
        }
        val current = closest(target, recent)
        if (done != null) {
            val again = recent.any { StrengthGoalEvidence.reaches(target, it.set) }
            return Assessment(
                State.BASELINE_READY,
                if (again)
                    "You have already recorded this. A higher target would give you something to work towards."
                else
                    "You recorded this on ${plainDate(done.date)}. The goal would be to do it again.",
                context.recovery,
                if (again) done else current,
                true,
            )
        }
        if (current == null)
            return Assessment(
                State.UNCERTAIN,
                "Your recent sets are shorter than this target, so they cannot show how close you are.",
                listOf("Record a comfortable set with more repetitions to compare.") +
                    context.recovery,
                recent.last(),
            )
        val steps = steps(target, current.set)
        reasons += steps.text
        if (context.experience == GymProgramme.Experience.BEGINNER)
            reasons += "You are newer to strength training, so early changes are hard to predict."
        reasons += context.recovery
        if (targetDate == null)
            return Assessment(
                if (steps.far) State.UNCERTAIN else State.BASELINE_READY,
                if (steps.far)
                    "This is a long way from your recent sets. A nearer target first would tell you more."
                else "Your starting point is clear. Without a date there is nothing to rush.",
                reasons,
                current,
            )
        val weeks = ((targetDate.toEpochDay() - context.today.toEpochDay()) / 7).toInt()
        val easier = context.easierWeeks.coerceIn(0, weeks)
        // Two exposures a week at most count for one exercise, however many days are available.
        val exposures = (weeks - easier) * context.sessionsPerWeek.coerceIn(1, 2)
        val needed = steps.count * StrengthProgressionAdvisor.RECORDED_EFFORT_SESSIONS
        reasons +=
            "The app never steps up before ${StrengthProgressionAdvisor.RECORDED_EFFORT_SESSIONS} good workouts, so this takes at least $needed. Up to $exposures fit before your date."
        if (easier > 0)
            reasons +=
                "${if (easier == 1) "One week is" else "$easier weeks are"} left out for races and recovery."
        return when {
            needed > exposures ->
                Assessment(
                    State.AMBITIOUS,
                    "There is less time than the app's careful steps need. A later date or a nearer target would fit better.",
                    reasons,
                    current,
                )
            steps.far ->
                Assessment(
                    State.UNCERTAIN,
                    "This is a long way from your recent sets, so your records cannot show whether the date fits.",
                    reasons,
                    current,
                )
            exposures < needed * ROOM ->
                Assessment(
                    State.AMBITIOUS,
                    "It fits only if almost every step goes well. Progress is rarely that even.",
                    reasons,
                    current,
                )
            else ->
                Assessment(
                    State.REASONABLE,
                    "There is time for careful steps, repeats and missed weeks. That is room, not a promise.",
                    reasons,
                    current,
                )
        }
    }

    private fun consistency(
        target: StrengthGoalTarget.Consistency,
        targetDate: LocalDate?,
        context: Context,
    ): Assessment {
        if (target.sessionsPerWeek > context.sessionsPerWeek)
            return blocked(
                "You have ${context.sessionsPerWeek} strength ${if (context.sessionsPerWeek == 1) "day" else "days"} a week. Choose fewer sessions, or add a day."
            )
        val weeks = targetDate?.let { (it.toEpochDay() - context.today.toEpochDay()) / 7 }
        if (weeks != null && weeks < target.weeks)
            return Assessment(
                State.AMBITIOUS,
                "There are fewer than ${target.weeks} weeks before your date.",
                context.recovery,
                null,
            )
        return Assessment(
            State.REASONABLE,
            "Weeks are added up, not counted in a row. Resting when you are ill or tired never undoes them.",
            context.recovery,
            null,
        )
    }

    /** The recent set nearest the target **with at least the target count**, else null. */
    private fun closest(
        target: StrengthGoalTarget.Performance,
        sets: List<StrengthGoalEvidence.Comparable>,
    ): StrengthGoalEvidence.Comparable? {
        val order =
            compareBy<StrengthGoalEvidence.Comparable>(
                { it.set.kilograms() },
                { it.set.reps() },
                { it.set.durationSeconds() ?: 0L },
                { it.at },
            )
        if (target.kilograms == null) return sets.maxWithOrNull(order)
        return sets
            .filter {
                it.set.reps() >= (target.repetitions ?: 0) &&
                    (it.set.durationSeconds() ?: 0L) >= (target.seconds ?: 0L)
            }
            .maxWithOrNull(order)
    }

    private class Steps(val count: Int, val far: Boolean, val text: String)

    private fun steps(
        target: StrengthGoalTarget.Performance,
        set: StrengthSession.SetEntry,
    ): Steps {
        val kilograms = target.kilograms
        if (kilograms != null) {
            val step =
                WarmUpSetPlanner.progressionStepKg(
                    target.exerciseId,
                    target.loadBasis == ExerciseConventions.Load.TOTAL,
                )
            val gap = kilograms - set.kilograms()
            val count = ceil(gap / step - 1e-9).toInt().coerceAtLeast(1)
            return Steps(
                count,
                gap / set.kilograms() > FAR,
                "${number(gap)} kg more than your closest recent set, about $count ${if (count == 1) "step" else "steps"} on this equipment.",
            )
        }
        target.repetitions?.let {
            val gap = it - set.reps()
            return Steps(
                gap,
                gap.toDouble() / set.reps() > FAR_COUNT,
                "$gap more ${if (gap == 1) "repetition" else "repetitions"} than your best recent set.",
            )
        }
        val now = set.durationSeconds() ?: 1L
        val gap = requireNotNull(target.seconds) - now
        var count = 0
        var reached = now
        while (reached < target.seconds) {
            reached = StrengthTargetProgression.nextSeconds(reached)
            count++
        }
        return Steps(
            count,
            gap.toDouble() / now > FAR_COUNT,
            "$gap seconds more than your longest recent hold.",
        )
    }

    private fun blocked(reason: String) = Assessment(State.INCOMPATIBLE, reason, emptyList(), null)

    private fun number(value: Double): String {
        val tenths = kotlin.math.round(value * 10).toLong()
        return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    // Our choices, not research findings.
    const val RECENT_DAYS = 56L
    const val BASELINE_SESSIONS = 2
    private const val ROOM = 2
    private const val FAR = 0.25
    private const val FAR_COUNT = 1.0
}
