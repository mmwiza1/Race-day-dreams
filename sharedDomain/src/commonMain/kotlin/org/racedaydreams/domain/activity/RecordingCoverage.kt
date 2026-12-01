package org.racedaydreams.domain.activity

import kotlin.jvm.JvmStatic
import kotlin.math.max

/**
 * Minimum Part 1B safeguard: how much of a recorded run's moving time has GPS evidence behind it.
 *
 * Covered time is the time between consecutive samples of one continuous segment (the engine never
 * joins samples more than 15 s apart). Acquisition before the first fix is not counted against the
 * run. A run is partial when more than max(120 s, 10%) of its remaining moving time has no
 * evidence. A partial run keeps every original sample and its measured distance, but its whole-run
 * average pace is not meaningful.
 *
 * The persisted Measured / Partial / Time only / Legacy model is Part 1C. Its additional rule that
 * any single gap over five minutes makes a run partial needs the pause events, which samples alone
 * cannot separate from gaps; this derives the coverage rule only and adds no stored state.
 */
object RecordingCoverage {
    const val TOLERANCE_MILLIS = 120_000L
    const val TOLERANCE_FRACTION = 0.10

    /** Moving time with no GPS evidence, or null when the activity has no recorded samples. */
    @JvmStatic
    fun uncoveredMillis(activity: ActivityRecord): Long? {
        val samples = activity.samples()
        if (samples.size < 2) return null
        val moving = (activity.movingTime() ?: activity.elapsedTime()).toMillis()
        val acquisition = samples.first().elapsed().toMillis()
        return max(0L, moving - acquisition - coveredMillis(samples))
    }

    @JvmStatic
    fun isPartial(activity: ActivityRecord): Boolean {
        val samples = activity.samples()
        if (samples.size < 2) return false
        val uncovered = uncoveredMillis(activity) ?: return false
        val moving = (activity.movingTime() ?: activity.elapsedTime()).toMillis()
        return uncovered > max(TOLERANCE_MILLIS, (moving * TOLERANCE_FRACTION).toLong())
    }

    private fun coveredMillis(samples: List<DistanceSample>): Long {
        var covered = 0L
        for (i in 1 until samples.size) {
            if (samples[i].discontinuity()) continue
            covered += samples[i].elapsed().toMillis() - samples[i - 1].elapsed().toMillis()
        }
        return covered
    }
}
