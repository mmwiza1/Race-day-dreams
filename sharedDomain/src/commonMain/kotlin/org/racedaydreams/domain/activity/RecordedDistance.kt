package org.racedaydreams.domain.activity

import kotlin.jvm.JvmStatic
import kotlin.math.abs

/** Whether a run's stored distance is still the one its own recording measured. */
object RecordedDistance {
    /**
     * Every recorded or imported track is stored with its last sample's distance, or with none when
     * the evidence is incomplete. A different stored distance is therefore a user's correction, and
     * splits or efforts from the samples would contradict it.
     */
    @JvmStatic
    fun wasCorrected(activity: ActivityRecord, samples: List<DistanceSample>): Boolean {
        val stored = activity.distanceMetres() ?: return false
        val measured = samples.lastOrNull()?.distanceMetres() ?: return false
        return abs(stored - measured) > TOLERANCE_METRES
    }

    /** Half of 0.01 mile: the correction form's rounding, which is not a change by the user. */
    private const val TOLERANCE_METRES = 8.1
}
