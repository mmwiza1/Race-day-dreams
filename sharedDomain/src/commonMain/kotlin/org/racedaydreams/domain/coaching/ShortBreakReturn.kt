package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.30 (PA26-030): returning after 7–13 days without running, or after a week that was mostly
 * missed. The decision uses running that was actually recorded, planned or not, so continued
 * unplanned training is not a break. A quiet spell the plan itself asked for (taper, race recovery,
 * few planned runs) is not one either.
 *
 * Fitness changes little in under two weeks, so this never restarts a programme; it only stops the
 * plan progressing from training that did not happen. Product policy, not a physiological rule.
 */
object ShortBreakReturn {
    const val SHORTEST_DAYS = 7L
    const val LONGEST_DAYS = 13L

    /** From this length, or after reported illness or injury, the first week is reduced. */
    const val REDUCED_FROM_DAYS = 10L

    /** A reviewed week below this part of its planned amount was mostly missed. */
    const val MOSTLY_MISSED = .5

    class Assessment(
        /** Days without a recorded run; null when the week was only partly missed. */
        val gapDays: Long?,
        /** The last completed week: recorded distance and minutes. */
        val kilometres: Double,
        val minutes: Double,
        /** Part of that week to return at. */
        val share: Double,
        /** Structured sessions in the first week become easy running. */
        val easyOnly: Boolean,
        val explanation: String,
        val recommendation: String,
    )

    fun assess(
        version: PlanVersion,
        planned: List<PlannedWorkout>,
        runs: List<ActivityRecord>,
        history: List<PlanVersion>,
        interruption: WeeklyCoaching.Interruption?,
        today: LocalDate,
    ): Assessment? {
        val now = today.toEpochDay()
        val monday = coachingMonday(today).toEpochDay()
        // One offer per break: an accepted repeat still applies.
        if (
            history.any {
                it.reason().endsWith(WeeklyCoaching.REPEAT_LABEL) &&
                    it.createdAt().getEpochSecond() >= (now - 14) * 86400
            }
        )
            return null
        val days =
            runs.map { coachingDate(it).toEpochDay() }.filter { it <= now }.distinct().sorted()
        val last = days.lastOrNull() ?: return null
        // The break still running, or one that ended with a run in the last week.
        val ended =
            days.zipWithNext().filter { (_, back) -> back >= now - 6 }.map { (a, b) -> a to b }
        val gap =
            (ended + (last to now))
                .filter { (a, b) -> b - a in SHORTEST_DAYS..LONGEST_DAYS }
                .maxByOrNull { (a, b) -> b - a }
        val reported =
            interruption?.takeIf {
                it.returned().toEpochDay() in now - 7..now &&
                    it.returned().toEpochDay() - it.from().toEpochDay() in
                        SHORTEST_DAYS..LONGEST_DAYS
            }
        fun plannedIn(from: Long, until: Long) =
            planned.filter {
                it.date().toEpochDay() in from until until && it.category() != WorkoutCategory.RACE
            }
        val races =
            (listOf(version) + history)
                .flatMap { it.plan().workouts() }
                .filter { it.category() == WorkoutCategory.RACE }
                .map { it.date().toEpochDay() }
        val from = gap?.first ?: (monday - 7)
        // A race just run, or one close ahead, already explains and governs a quiet spell.
        if (races.any { it in from - 7..now || it in now..now + 14 }) return null
        val weekPlan = plannedIn(monday - 7, monday)
        val weekRuns = runs.filter { coachingDate(it).toEpochDay() in monday - 7 until monday }
        val mostlyMissed =
            weekPlan.size >= 2 &&
                run {
                    val plannedKm = weekPlan.sumOf { it.distanceKm() ?: 0.0 }
                    if (plannedKm > 0) kilometres(weekRuns) < plannedKm * MOSTLY_MISSED
                    else
                        minutes(weekRuns) <
                            weekPlan.sumOf { (it.duration()?.getSeconds() ?: 0L) / 60.0 } *
                                MOSTLY_MISSED
                }
        val interrupted =
            reported != null || gap != null && plannedIn(gap.first + 1, gap.second).size >= 2
        if (!interrupted && !mostlyMissed) return null
        // The last week with real training before it: at least two runs.
        val reference =
            (1L..5L)
                .map { monday - 7 * it }
                .map { start ->
                    runs.filter { coachingDate(it).toEpochDay() in start until start + 7 }
                }
                .drop(if (mostlyMissed) 1 else 0)
                .firstOrNull { it.size >= 2 } ?: return null
        val length =
            if (!interrupted) null
            else
                maxOf(
                    gap?.let { it.second - it.first } ?: 0L,
                    reported?.let { it.returned().toEpochDay() - it.from().toEpochDay() } ?: 0L,
                )
        val reduced = reported != null || (length ?: 0L) >= REDUCED_FROM_DAYS
        val km = kilometres(reference)
        val amount =
            if (km > 0) "${kotlin.math.round(km * 10) / 10} km"
            else "${minutes(reference).toInt()} minutes"
        return Assessment(
            length,
            km,
            minutes(reference),
            if (reduced) .85 else 1.0,
            reduced,
            (if (length != null) "You had $length days without a recorded run. "
            else "Less than half of last week's planned running was recorded. ") +
                "Your last completed week was $amount.",
            if (reduced)
                "Consider an easier week at about 85% of your last completed week, all easy running, then rebuild gradually. Missed running is not made up. If you were ill or injured, return only when you feel ready, and ask a health professional if you are unsure. This is a suggestion, not medical clearance."
            else
                "Consider repeating your last completed week before building again. One missed week does not undo your training, and missed running is not made up.",
        )
    }

    private fun kilometres(runs: List<ActivityRecord>) =
        runs.sumOf { (it.distanceMetres() ?: 0.0) / 1000 }

    private fun minutes(runs: List<ActivityRecord>) =
        runs.sumOf { (it.end().getEpochSecond() - it.start().getEpochSecond()) / 60.0 }
}
