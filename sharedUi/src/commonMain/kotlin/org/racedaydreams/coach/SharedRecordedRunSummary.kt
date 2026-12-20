package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RecordingEvidence
import org.racedaydreams.domain.activity.RecordingQualityAssessor
import org.racedaydreams.domain.activity.RecordingQualityLevel

/**
 * Presentation only: source summaries retain their original distance and timing semantics. The
 * post-run view mirrors the live running computer: the distance leads, then elapsed time and pace,
 * with moving time and its explanation beneath.
 */
@Composable
fun SharedRecordedRunSummary(
    activity: ActivityRecord,
    formatDistance: (Double) -> String,
    elapsedPace: String?,
) {
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Column(
        Modifier.fillMaxWidth().testTag("run-summary-metrics"),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Section),
    ) {
        SectionLabel("Recorded summary", Glyph.RUN, ChartHue.TEAL)
        when (activity.environment()) {
            org.racedaydreams.domain.activity.RunEnvironment.TREADMILL -> Text("Treadmill run")
            org.racedaydreams.domain.activity.RunEnvironment.INDOOR -> Text("Indoor run")
            null -> Unit
        }
        LiveHeroDistance(
            activity.distanceMetres()?.let(formatDistance)
                ?: if (RecordingEvidence.of(activity) == RecordingEvidence.Evidence.PARTIAL)
                    "Distance not counted"
                else "Distance unavailable",
            paused = false,
        )
        sharedRecordingQualityNotice(activity, formatDistance)?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("run-summary-coverage"),
            )
        }
        RunSplitFigures(
            LiveFigure(
                Glyph.TIMER,
                "Elapsed time",
                PaceCalculator.formatTime(activity.elapsedTime()),
            ),
            LiveFigure(Glyph.GAUGE, "Elapsed average pace", elapsedPace ?: "Pace unavailable"),
            dim = false,
            largeText = largeText,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            activity.movingTime()?.let {
                Text(
                    "Moving time: ${PaceCalculator.formatTime(it)}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Text(
                "Elapsed time includes pauses. Average pace uses elapsed time and distance. Moving time is shown when recorded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** No zone boundaries, missing values or whole-session HR streams are inferred from summaries. */
@Composable
fun SharedRecordedHeartRateSummary(activity: ActivityRecord, decimal: (Double) -> String) {
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Column(
        Modifier.fillMaxWidth().testTag("recorded-heart-rate"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel("Recorded heart rate", Glyph.TREND, ChartHue.CORAL)
        if (activity.averageHeartRate() == null && activity.maxHeartRate() == null) {
            Text("Average and maximum heart-rate summaries are unavailable for this run.")
        } else {
            LiveSecondaryMetrics(
                listOf(
                    LiveFigure(
                        Glyph.HEART,
                        "Average recorded heart rate",
                        activity.averageHeartRate()?.let { "${decimal(it)} bpm" } ?: "Unavailable",
                    ),
                    LiveFigure(
                        Glyph.HEART,
                        "Maximum recorded heart rate",
                        activity.maxHeartRate()?.let { "${decimal(it)} bpm" } ?: "Unavailable",
                    ),
                ),
                largeText,
            )
            Text(
                "Source-supplied measurements. Missing heart-rate observations remain unknown.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Whole-run average pace, or null when the run has no counted distance (Part 1C). */
fun sharedRecordedElapsedPace(
    activity: ActivityRecord,
    imperial: Boolean,
    formatPaceSeconds: (Double) -> String,
): String? {
    val metres = activity.distanceMetres()?.takeIf { it > 0 } ?: return null
    if (!RecordingEvidence.countsDistance(activity)) return null
    val unitMetres = if (imperial) 1609.344 else 1000.0
    return "${formatPaceSeconds(activity.elapsedTime().toMillis() / 1000.0 / (metres / unitMetres))}/${if (imperial) "mi" else "km"}"
}

private fun minutesText(millis: Long): String {
    val seconds = (millis + 500) / 1000
    return if (seconds < 90) "$seconds s" else "${(seconds + 30) / 60} min"
}

/**
 * Plain explanation of a native recording's quality, or null for a measured, legacy or imported
 * run. States what was observed; it never names a cause the app cannot know.
 */
fun sharedRecordingQualityNotice(
    activity: ActivityRecord,
    formatDistance: (Double) -> String,
): String? {
    if (RecordingEvidence.implausibleSummary(activity))
        return "This imported distance is faster than any possible running pace, so it is not " +
            "counted in distance totals, PBs or your plan. The run and its time are kept."
    val quality = activity.recordingQuality() ?: return null
    val acquisition =
        if (quality.acquisitionMillis > RecordingQualityAssessor.ACQUISITION_GRACE_MILLIS)
            " GPS positions began ${minutesText(quality.acquisitionMillis)} after the start; " +
                "distance before that was not recorded."
        else ""
    return when (quality.level) {
        RecordingQualityLevel.MEASURED -> acquisition.trim().ifEmpty { null }
        RecordingQualityLevel.PARTIAL -> {
            val observed =
                quality.observedMetres?.let { " ${formatDistance(it)} was observed by GPS." } ?: ""
            "Incomplete GPS recording. No positions were received for " +
                "${minutesText(quality.uncoveredMillis)} of ${minutesText(quality.activeMillis)} " +
                "moving time (longest ${minutesText(quality.longestGapMillis)})." +
                observed +
                " Distance and pace are not counted, so this run adds time but no distance to " +
                "your totals, PBs or comparisons. If a watch or another app also recorded it, " +
                "choose which record counts under Possible duplicate runs." +
                acquisition
        }
        RecordingQualityLevel.TIME_ONLY ->
            "Time-only run. GPS did not record a usable route, so distance and pace are " +
                "unavailable. Elapsed and moving time are counted."
    }
}
