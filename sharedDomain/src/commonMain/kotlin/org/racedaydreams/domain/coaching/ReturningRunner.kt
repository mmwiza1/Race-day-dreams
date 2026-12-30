package org.racedaydreams.domain.coaching

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import org.racedaydreams.domain.baseline.RecordedTrainingGap
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.baseline.WeeklyRunningSummary

/**
 * Where a plan restarts after an interruption in recorded running (Part 2, refined in Part 3).
 *
 * The weekly average describes the runner's earlier running, because weeks without records are not
 * counted as zero. After a break it is historical ability, not current tolerance. The plan starts
 * at a fraction of it and rebuilds with the generator's usual bounded weekly growth.
 *
 * Fractions (owner-approved product heuristics, docs/coaching-0.20/COACHING_POLICY.md):
 * - 14–27 days: 60%;
 * - 28–55 days: 50%;
 * - 56 days or more: 35%.
 *
 * Part 3 adds recent demonstrated tolerance:
 * - Only **representative** complete weeks count as evidence: a whole Monday–Sunday week inside the
 *   observation window (a complete calendar observation), with every run's distance known and about
 *   the runner's usual number of runs. A week with one short run is observed, not representative.
 * - Two or more representative weeks since running resumed are the runner's current tolerance:
 *   their average can raise the restart up to the earlier level, or lower it (with one small step
 *   above it) when they show reduced tolerance, including after a break of 10–13 days.
 * - A single representative week can raise the restart by at most 15 percentage points of the
 *   earlier level, and never lowers it: one unusually large or quiet week is not a trend.
 * - Without a representative week (for example, one short comeback run), the restart is the
 *   fraction alone, and the generator holds it until a week has been tolerated.
 * - Missing records are never treated as confirmed inactivity: the plan says so and asks the runner
 *   to update their recent running.
 */
internal object ReturningRunner {
    /** Breaks of this length or more are looked at; the baseline records gaps from 10 days. */
    const val SHORTEST_BREAK_DAYS = 10L

    data class Reentry(
        val interruptionDays: Long,
        /** startKm / historicalKm: also applied to the longest recent run. */
        val fraction: Double,
        val historicalKm: Double,
        val startKm: Double,
        /** Average of the representative weeks since running resumed, if any. */
        val recentKm: Double?,
        /** How many representative complete weeks support [recentKm]. */
        val representativeWeeks: Int,
    ) {
        /** Recent evidence raised the restart above the break fraction. */
        fun credited(): Boolean =
            recentKm != null && startKm > historicalKm * fraction(interruptionDays) + .05

        /** Recent evidence showed lower tolerance than the break fraction alone suggests. */
        fun reduced(): Boolean =
            recentKm != null && startKm < historicalKm * fraction(interruptionDays) - .05

        /** No representative week since running resumed: tolerance is not yet demonstrated. */
        fun unconfirmed(): Boolean = representativeWeeks == 0
    }

    fun fraction(days: Long): Double =
        when {
            days < 14 -> 1.0
            days < 28 -> .6
            days < 56 -> .5
            else -> .35
        }

    /**
     * A complete calendar week that also represents normal training: every run has a known distance
     * and there were about as many runs as usual (at least 60% of the usual frequency, and at least
     * two).
     */
    fun representative(week: WeeklyRunningSummary, usualRuns: Double?): Boolean =
        week.completeWindowWeek() &&
            week.distanceKm() != null &&
            week.recordedRuns() >= max(2, ceil((usualRuns ?: 3.0) * .6).toInt())

    /**
     * The runner's earlier weekly volume from representative complete weeks that ended before the
     * latest break began (at least two), or null. The baseline's average also counts observed but
     * unrepresentative weeks, such as one short comeback run after the break, which would
     * understate historical ability.
     */
    fun historicalWeekly(baseline: RunnerBaseline, breaks: List<RecordedTrainingGap>): Double? {
        val began = breaks.maxByOrNull { it.before().getEpochSecond() }?.after() ?: return null
        val weeks =
            baseline.weeklyHistory().filter {
                (it.weekStarting().toEpochDay() + 7) * 86400 <= began.getEpochSecond() + 86400 &&
                    representative(it, baseline.runsPerWeek())
            }
        if (weeks.size < 2) return null
        return weeks.sumOf { it.distanceKm()!! } / weeks.size
    }

    fun reentry(
        interruptionDays: Long,
        recentGaps: List<RecordedTrainingGap>,
        baseline: RunnerBaseline,
        historicalKm: Double,
    ): Reentry? {
        if (historicalKm <= 0 || interruptionDays < SHORTEST_BREAK_DAYS) return null
        val f = fraction(interruptionDays)
        val resumed = recentGaps.maxByOrNull { it.before().getEpochSecond() }?.before()
        val recent =
            if (resumed == null) emptyList()
            else
                baseline
                    .weeklyHistory()
                    .filter {
                        // Weeks ending after the day running resumed hold only post-break runs:
                        // the break itself lasted at least 10 days.
                        (it.weekStarting().toEpochDay() + 7) * 86400 > resumed.getEpochSecond() &&
                            representative(it, baseline.runsPerWeek())
                    }
                    .sortedBy { it.weekStarting().toEpochDay() }
                    .takeLast(3)
                    .map { it.distanceKm()!! }
        val recentKm = if (recent.isEmpty()) null else recent.sum() / recent.size
        val start =
            when {
                recentKm == null -> historicalKm * f
                recent.size == 1 ->
                    // One week can only add a little, and never lowers the restart.
                    max(historicalKm * f, min(recentKm, historicalKm * min(1.0, f + .15)))
                recentKm >= historicalKm * f -> recentKm
                // Reduced tolerance: what the runner has actually been doing, plus one small step.
                else -> min(historicalKm * f, recentKm * 1.1)
            }.let { min(historicalKm, it) }
        if (start >= historicalKm - .05) return null
        return Reentry(
            interruptionDays,
            start / historicalKm,
            historicalKm,
            start,
            recentKm,
            recent.size,
        )
    }

    /**
     * Part 3: current tolerance without a break: the average of the two or three most recent
     * representative complete weeks (within four weeks), or null with fewer than two. The generator
     * starts from it when it is well below the longer-term average (reduced running, a held plan, a
     * race and its recovery: plus one 10% step) or clearly above it (genuine recent building, which
     * a 12-week average under-credits). An average, so one unusually large week cannot restore a
     * peak on its own.
     */
    fun recentAverage(baseline: RunnerBaseline, startEpochDay: Long): Double? {
        val recent =
            baseline
                .weeklyHistory()
                .filter {
                    startEpochDay - it.weekStarting().toEpochDay() <= 28 &&
                        representative(it, baseline.runsPerWeek())
                }
                .sortedBy { it.weekStarting().toEpochDay() }
                .takeLast(3)
                .map { it.distanceKm()!! }
        if (recent.size < 2) return null
        return recent.sum() / recent.size
    }

    /**
     * 0.41: the middle week of the complete weeks in the last eight, so one lighter week in four
     * does not lower it and one large week does not raise it. Null with fewer than six.
     */
    fun usualWeek(baseline: RunnerBaseline, startEpochDay: Long): Double? {
        val weeks =
            baseline
                .weeklyHistory()
                .filter {
                    it.completeWindowWeek() &&
                        startEpochDay - it.weekStarting().toEpochDay() in 7..56
                }
                .mapNotNull { it.distanceKm() }
                .sorted()
        return if (weeks.size < 6) null
        else (weeks[(weeks.size - 1) / 2] + weeks[weeks.size / 2]) / 2
    }

    /**
     * Consecutive weeks with recorded runs before the latest week without any, when that break
     * ended within the last six weeks. The baseline counts consistency back from the latest run, so
     * even one empty week (a short interruption) resets it to the weeks since. Readiness for
     * structured sessions uses the consistency the runner had built before the break; returning
     * weeks (14+ days) still stay easy.
     */
    fun consistentBeforeLatestBreak(baseline: RunnerBaseline, startEpochDay: Long): Int {
        val weeks =
            baseline
                .weeklyHistory()
                .filter { it.recordedRuns() > 0 }
                .map { it.weekStarting().toEpochDay() }
                .distinct()
                .sortedDescending()
        var i = 0
        while (i + 1 < weeks.size && weeks[i + 1] == weeks[i] - 7) i++
        // weeks[i] is the first week after the latest break; weeks[i + 1] the last before it.
        if (i + 1 >= weeks.size || startEpochDay - weeks[i] > 42) return 0
        var count = 1
        var j = i + 1
        while (j + 1 < weeks.size && weeks[j + 1] == weeks[j] - 7) {
            count++
            j++
        }
        return count
    }
}
