package org.racedaydreams.domain.activity

import kotlin.jvm.JvmStatic
import kotlin.math.max
import kotlin.math.min

/** How completely a native GPS recording's moving time is backed by route evidence. */
enum class RecordingQualityLevel {
    /** Route evidence covers the run within the tolerances below. Distance and pace count. */
    MEASURED,
    /** Gaps too large to treat the observed distance as the run's distance. Time still counts. */
    PARTIAL,
    /** No usable route: fewer than two fixes, or under 30 s covered and under half the run. */
    TIME_ONLY,
}

/**
 * Durable quality decision for one native recording, assessed once when it is saved and kept with
 * the activity, so it survives raw-sample pruning, export, backup and restore. All times are active
 * (moving) milliseconds: paused time is never counted as covered or uncovered.
 *
 * [observedMetres] is the GPS distance actually observed. For a partial recording it is kept for
 * review only; the activity's counted distance is absent.
 */
data class RecordingQuality(
    val level: RecordingQualityLevel,
    val observedMetres: Double?,
    val activeMillis: Long,
    val acquisitionMillis: Long,
    val coveredMillis: Long,
    val uncoveredMillis: Long,
    val longestGapMillis: Long,
    val interrupted: Boolean,
    val version: Int = VERSION,
) {
    init {
        require(
            activeMillis >= 0 &&
                acquisitionMillis >= 0 &&
                coveredMillis >= 0 &&
                uncoveredMillis >= 0 &&
                longestGapMillis >= 0 &&
                (observedMetres == null || observedMetres.isFinite() && observedMetres >= 0) &&
                version >= 1
        ) {
            "Invalid recording quality"
        }
    }

    companion object {
        const val VERSION = 1
    }
}

/**
 * Classifies a native recording from its observation times, segment breaks and pauses.
 *
 * Thresholds (documented in PART_1C_IMPLEMENTATION.md):
 * - Acquisition: the first [ACQUISITION_GRACE_MILLIS] of active time before the first fix is normal
 *   satellite acquisition and is not held against the run. Anything beyond counts as uncovered,
 *   because the runner may already have been moving and that distance is not recorded.
 * - Allowance: total uncovered time may be at most 5% of active time, never less than 30 s and
 *   never more than 300 s. A five-minute run therefore tolerates 30 s, not two minutes.
 * - Long interruption: any single uncovered span over [LONG_GAP_MILLIS] makes the run partial
 *   however long the run is (about 300–400 m of running).
 * - Time only: fewer than two fixes, or under [MIN_COVERED_MILLIS] of covered movement that is also
 *   less than half the run (a fully covered ten-second recording is still measured). Pace is never
 *   used: slow walking with continuous fixes is measured.
 */
object RecordingQualityAssessor {
    const val ACQUISITION_GRACE_MILLIS = 60_000L
    const val MIN_ALLOWANCE_MILLIS = 30_000L
    const val MAX_ALLOWANCE_MILLIS = 300_000L
    const val ALLOWANCE_FRACTION = 0.05
    const val LONG_GAP_MILLIS = 120_000L
    const val MIN_COVERED_MILLIS = 30_000L

    /** One retained observation: its monotonic time and whether it starts a new segment. */
    data class Observation(val monotonicMillis: Long, val discontinuity: Boolean)

    /** A paused interval [startMillis, endMillis). */
    data class Pause(val startMillis: Long, val endMillis: Long)

    @JvmStatic
    fun assess(
        startMillis: Long,
        endMillis: Long,
        observations: List<Observation>,
        pauses: List<Pause>,
        observedMetres: Double?,
        interrupted: Boolean,
    ): RecordingQuality {
        require(endMillis >= startMillis) { "Invalid recording bounds" }
        val points =
            observations
                .filter { it.monotonicMillis in startMillis..endMillis }
                .sortedBy { it.monotonicMillis }
        fun active(from: Long, to: Long): Long {
            val a = max(from, startMillis)
            val b = min(to, endMillis)
            if (b <= a) return 0
            var paused = 0L
            for (p in pauses) paused += max(0L, min(b, p.endMillis) - max(a, p.startMillis))
            return max(0L, b - a - paused)
        }
        val total = active(startMillis, endMillis)
        if (points.size < 2) {
            return RecordingQuality(
                RecordingQualityLevel.TIME_ONLY,
                null,
                total,
                total,
                0,
                0,
                0,
                interrupted,
            )
        }
        val acquisition = active(startMillis, points.first().monotonicMillis)
        var covered = 0L
        var longest = 0L
        var gaps = 0L
        for (i in 1 until points.size) {
            val span = active(points[i - 1].monotonicMillis, points[i].monotonicMillis)
            if (points[i].discontinuity) {
                gaps += span
                longest = max(longest, span)
            } else covered += span
        }
        val tail = active(points.last().monotonicMillis, endMillis)
        gaps += tail
        longest = max(longest, tail)
        val excess = max(0L, acquisition - ACQUISITION_GRACE_MILLIS)
        val uncovered = gaps + excess
        val allowance =
            min(
                MAX_ALLOWANCE_MILLIS,
                max(MIN_ALLOWANCE_MILLIS, (total * ALLOWANCE_FRACTION).toLong()),
            )
        val level =
            when {
                covered < MIN_COVERED_MILLIS && covered * 2 < total ->
                    RecordingQualityLevel.TIME_ONLY
                uncovered > allowance || max(longest, excess) > LONG_GAP_MILLIS ->
                    RecordingQualityLevel.PARTIAL
                else -> RecordingQualityLevel.MEASURED
            }
        return RecordingQuality(
            level,
            if (level == RecordingQualityLevel.TIME_ONLY) null else observedMetres,
            total,
            acquisition,
            covered,
            uncovered,
            max(longest, excess),
            interrupted,
        )
    }
}

/**
 * The single eligibility policy for recorded evidence. Imported and manual activities are never
 * reclassified: only this app's native recordings carry a quality decision, and native recordings
 * saved before it existed are [Evidence.LEGACY] and keep counting as they always did.
 */
object RecordingEvidence {
    enum class Evidence {
        MEASURED,
        PARTIAL,
        TIME_ONLY,
        LEGACY,
        /** Imported, manual or other sources: their own semantics apply. */
        EXTERNAL,
    }

    @JvmStatic
    fun of(activity: ActivityRecord): Evidence =
        when (activity.recordingQuality()?.level) {
            RecordingQualityLevel.MEASURED -> Evidence.MEASURED
            RecordingQualityLevel.PARTIAL -> Evidence.PARTIAL
            RecordingQualityLevel.TIME_ONLY -> Evidence.TIME_ONLY
            null ->
                if (activity.source().provider() == "rdd") Evidence.LEGACY else Evidence.EXTERNAL
        }

    /** Incomplete evidence: no distance, pace, splits, PBs or distance-based completion. */
    @JvmStatic
    fun limited(activity: ActivityRecord): Boolean =
        of(activity) == Evidence.PARTIAL || of(activity) == Evidence.TIME_ONLY

    /** Distance and everything derived from it (mileage, shoes, PBs, trends, predictions). */
    @JvmStatic
    fun countsDistance(activity: ActivityRecord): Boolean =
        !limited(activity) && !implausibleSummary(activity)

    /**
     * 0.27 PA26-017: an imported or manual summary whose whole-run average speed is above the
     * running limit live recording already enforces (12 m/s, faster than any human running pace
     * over any distance) cannot be a run as recorded. The run, its date and duration are kept and
     * shown; only its distance is treated as unknown in totals, PBs, comparisons and plan inputs.
     * App recordings are not affected: their samples are already checked against this limit.
     */
    @JvmStatic
    fun implausibleSummary(activity: ActivityRecord): Boolean {
        if (of(activity) != Evidence.EXTERNAL) return false
        val metres = activity.distanceMetres() ?: return false
        val seconds = activity.elapsedTime().toMillis() / 1000.0
        if (metres <= 0 || seconds <= 0) return false
        return metres / seconds > MAX_RUNNING_SPEED_METRES_PER_SECOND
    }

    /** The same limit as live recording's sample check. */
    const val MAX_RUNNING_SPEED_METRES_PER_SECOND = 12.0

    /** Duration is genuinely measured by the clock and always counts. */
    @JvmStatic fun countsDuration(activity: ActivityRecord): Boolean = true
}
