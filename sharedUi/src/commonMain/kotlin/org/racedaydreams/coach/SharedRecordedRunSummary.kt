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
            activity.distanceMetres()?.let(formatDistance) ?: "Distance unavailable",
            paused = false,
        )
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

fun sharedRecordedElapsedPace(
    activity: ActivityRecord,
    imperial: Boolean,
    formatPaceSeconds: (Double) -> String,
): String? =
    activity
        .distanceMetres()
        ?.takeIf { it > 0 }
        ?.let { metres ->
            val unitMetres = if (imperial) 1609.344 else 1000.0
            "${formatPaceSeconds(activity.elapsedTime().toMillis() / 1000.0 / (metres / unitMetres))}/${if (imperial) "mi" else "km"}"
        }
