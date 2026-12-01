package org.racedaydreams.domain.coaching

import kotlin.math.max
import kotlin.math.min
import org.racedaydreams.domain.baseline.RecordedTrainingGap
import org.racedaydreams.domain.baseline.RunnerBaseline

/**
 * Part 2: where a plan restarts after an interruption in recorded running.
 *
 * The weekly average describes the runner's earlier running, because weeks without records are not
 * counted as zero. After a break it is historical ability, not current tolerance. The plan starts
 * at a fraction of it and rebuilds with the generator's usual bounded weekly growth. Recent
 * complete weeks of running since the break raise the start, but never above the earlier level. A
 * single comeback run is not a complete week, so it cannot restore the earlier volume.
 *
 * Fractions (product heuristics, rationale in docs/coaching-0.20/PART_2_IMPLEMENTATION.md):
 * - 14–27 days: 60%, inside the commonly advised 50–75% restart after a 2–4 week break.
 * - 28–55 days: 50%, the lower end of that range, because fitness loss grows after about four
 *   weeks.
 * - 56 days or more: 35%, for longer breaks.
 */
internal object ReturningRunner {
    data class Reentry(
        val interruptionDays: Long,
        /** startKm / historicalKm: also applied to the longest recent run. */
        val fraction: Double,
        val historicalKm: Double,
        val startKm: Double,
        /** Best complete week of recorded distance since running resumed, if any. */
        val recentKm: Double?,
    )

    fun fraction(days: Long): Double =
        when {
            days < 14 -> 1.0
            days < 28 -> .6
            days < 56 -> .5
            else -> .35
        }

    fun reentry(
        interruptionDays: Long,
        recentGaps: List<RecordedTrainingGap>,
        baseline: RunnerBaseline,
        historicalKm: Double,
    ): Reentry? {
        val f = fraction(interruptionDays)
        if (f >= 1.0 || historicalKm <= 0) return null
        val resumed = recentGaps.maxByOrNull { it.before().getEpochSecond() }?.before()
        val recentKm =
            if (resumed == null) null
            else
                baseline
                    .weeklyHistory()
                    .filter {
                        // Weeks ending on or after the day running resumed hold only post-break
                        // runs: the break itself lasted at least 14 days.
                        it.completeWindowWeek() &&
                            (it.weekStarting().toEpochDay() + 7) * 86400 > resumed.getEpochSecond()
                    }
                    .mapNotNull { it.distanceKm() }
                    .maxOrNull()
        val start = min(historicalKm, max(historicalKm * f, recentKm ?: 0.0))
        return Reentry(interruptionDays, start / historicalKm, historicalKm, start, recentKm)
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
