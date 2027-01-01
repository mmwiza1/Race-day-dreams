@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.activity

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlin.math.abs
import org.racedaydreams.coach.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RecordingEvidence
import org.racedaydreams.domain.activity.RunAnalysis
import org.racedaydreams.domain.activity.RunAnalysis.Tint
import org.racedaydreams.domain.activity.SplitAnalysis
import org.racedaydreams.domain.polish.RoutePresentation
import org.racedaydreams.domain.polish.RouteRenderGeometry
import org.racedaydreams.domain.recording.RunMetricsEngine

/** A pause somebody chose, where it happened on the route. */
data class RoutePause(val startedMillis: Long, val lastedMillis: Long, val metres: Double)

/** Everything the cards draw, worked out once and away from the screen's own thread. */
class PreparedRunAnalysis(
    val activity: ActivityRecord,
    val points: List<RunMetricsEngine.Point>,
    val pauses: List<RoutePause>,
    /** Raw detail was removed by the person, to save space. */
    val detailRemoved: Boolean,
    /**
     * 0.27 10C: false after the person corrected this run's distance. The line is still where they
     * ran, but distances and paces measured from the original GPS would contradict the correction.
     */
    val gpsDistanceStands: Boolean,
    val imperial: Boolean,
) {
    val unitMetres = if (imperial) 1609.344 else 1000.0
    val unit = if (imperial) "mi" else "km"
    internal val xy = RoutePresentation.fit(points)
    internal val spanX = (xy.maxOfOrNull { abs(it.x() - .5) } ?: 0.0).coerceAtLeast(.00001) * 2
    internal val spanY = (xy.maxOfOrNull { abs(it.y() - .5) } ?: 0.0).coerceAtLeast(.00001) * 2
    internal val edges =
        RouteRenderGeometry.prepare(points, xy, 0.0015).flatMap { edge ->
            // Bound the profile sample width even on long straights. Split only at recorded fixes.
            buildList {
                var first = edge.from()
                for (i in first + 1..edge.to()) {
                    if (
                        i == edge.to() ||
                            points[i].cumulativeMetres() - points[first].cumulativeMetres() >= 25 ||
                            (points[i].heartRate() == null) != (points[i - 1].heartRate() == null)
                    ) {
                        add(RouteRenderGeometry.Edge(first, i))
                        first = i
                    }
                }
            }
        }
    internal val reliable = gpsDistanceStands && RecordingEvidence.countsDistance(activity)
    internal val tints =
        RunAnalysis.tints(points, edges).filterKeys {
            // An incomplete recording is not evidence of pace anywhere else either.
            it == Tint.PLAIN || reliable
        }
    internal val markers = if (reliable) RunAnalysis.markers(points, unitMetres) else emptyList()
    internal val sections = if (reliable) RoutePresentation.kilometres(points) else emptyList()
    internal val gaps =
        points.zipWithNext().count { (a, b) -> b.discontinuity() || a.segment() != b.segment() }
    internal val pausePlaces =
        pauses.map { pause ->
            points
                .indexOfLast { it.fix().monotonicMillis() <= pause.startedMillis }
                .coerceAtLeast(0)
        }
    internal val pace = RunAnalysis.pace(activity)
    internal val heartRate = RunAnalysis.heartRate(activity)
    internal val elevation =
        if (gpsDistanceStands) RunAnalysis.elevation(activity, points) else null
    val hasRoute: Boolean = xy.size >= 2
}

/**
 * The analysis part of a run, the same on Android and iPhone. [prepared] is null while it is being
 * read. [dreamRoute] is null when the run has none.
 */
@Composable
fun SharedRunAnalysis(
    prepared: PreparedRunAnalysis?,
    splits: SplitAnalysis?,
    splitMiles: Boolean,
    onSplitMiles: (Boolean) -> Unit,
    dreamRoute: (@Composable () -> Unit)?,
    /** 0.44: what this run gave to a virtual journey; null when it is on none. */
    journey: (@Composable () -> Unit)? = null,
    routeActions: @Composable () -> Unit = {},
) {
    if (prepared == null || splits == null) {
        Panel {
            Text(
                "Preparing your run…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CoachBusy("Preparing the run analysis")
        }
        return
    }
    val id = prepared.activity.id()
    if (prepared.detailRemoved)
        Panel {
            Text("Detailed recording removed", style = MaterialTheme.typography.titleMedium)
            Text(
                "You removed this run's raw GPS and sensor detail through storage cleanup. The distance, times, summary and PBs are kept. The map and detailed splits are gone."
            )
            Text("Only a compatible backup containing the original detail can restore it.")
        }
    AnalysisCards(
        buildList {
            if (splits.splits().isNotEmpty())
                add(
                    AnalysisCard("SPLITS", "Splits") {
                        SharedRunSplits(id, splits, splitMiles, onSplitMiles)
                    }
                )
            prepared.pace?.let { curve ->
                add(AnalysisCard("PACE", "Pace") { PaceCard(curve, prepared) })
            }
            prepared.heartRate?.let { curve ->
                add(AnalysisCard("HEART_RATE", "Heart rate") { HeartRateCard(curve, prepared) })
            }
            prepared.elevation?.let { curve ->
                add(AnalysisCard("ELEVATION", "Elevation") { ElevationCard(curve, prepared) })
            }
            if (prepared.hasRoute)
                add(AnalysisCard("ROUTE", "Route") { RouteCard(prepared, routeActions) })
            journey?.let { add(AnalysisCard("JOURNEY", "Virtual journey", it)) }
            dreamRoute?.let {
                add(
                    AnalysisCard("DREAM_ROUTE", "Dream Route") {
                        CardNote("Virtual course progress · separate from recorded GPS")
                        it()
                    }
                )
            }
        },
        id,
    )
    if (splits.splits().isEmpty() && !prepared.detailRemoved)
        Text(
            splits.reasons().firstOrNull()?.takeIf { prepared.points.isNotEmpty() }
                ?: "This run has no detailed distance and time, so splits cannot be shown.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
}

@Composable
private fun CardNote(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

private fun gapNote(curve: RunAnalysis.Curve) =
    if (curve.hasGaps) " Pauses and gaps are left blank." else ""

@Composable
private fun PaceCard(curve: RunAnalysis.Curve, run: PreparedRunAnalysis) {
    // Two and a half times the middle pace is a stop or a walk home, not a running pace.
    val middle =
        remember(curve) {
            curve.stretches.flatten().map { it.value }.sorted().let { it[it.size / 2] }
        }
    val limit = middle * 2.5
    val factor = run.unitMetres / 1000
    SectionLabel("Pace", Glyph.GAUGE, ChartHue.BLUE)
    Panel {
        AnalysisLineChart(
            "Pace",
            curve,
            AnalysisScale(
                ChartHue.BLUE,
                // Round minutes and seconds in the unit shown.
                listOf(5.0, 10.0, 15.0, 30.0, 60.0, 120.0, 300.0).map { it / factor },
                { "${RunDetailText.pace(it * factor)}/${run.unit}" },
                smallerIsHigher = true,
                limit = limit,
            ),
            run.unitMetres,
            run.unit,
        )
        CardNote(
            "Minutes per ${if (run.imperial) "mile" else "kilometre"}. Faster is higher.${gapNote(curve)}"
        )
        if (curve.high > limit) CardNote("The slowest part is off the scale, at the bottom edge.")
        WhyDetails(
            "Each place is the average over ${RunAnalysis.PACE_WINDOW_METRES.toInt()} m around it, " +
                "because GPS cannot measure pace reliably over less. It uses the time between " +
                "recorded positions, and never runs across a pause or a gap.",
            "How pace is worked out",
        )
    }
}

@Composable
private fun HeartRateCard(curve: RunAnalysis.Curve, run: PreparedRunAnalysis) {
    SectionLabel("Heart rate", Glyph.HEART, ChartHue.CORAL)
    Panel {
        AnalysisLineChart(
            "Heart rate",
            curve,
            AnalysisScale(
                ChartHue.CORAL,
                listOf(5.0, 10.0, 20.0, 25.0, 50.0),
                { "${kotlin.math.round(it).toInt()} bpm" },
            ),
            run.unitMetres,
            run.unit,
        )
        CardNote("Beats per minute.${gapNote(curve)}")
        WhyDetails(
            "Only readings recorded during this run are drawn. Close readings are averaged; where " +
                "none arrived for more than 30 seconds the line stops.",
            "About these readings",
        )
    }
}

@Composable
private fun ElevationCard(curve: RunAnalysis.Curve, run: PreparedRunAnalysis) {
    val factor = if (run.imperial) 3.28084 else 1.0
    val unit = if (run.imperial) "ft" else "m"
    SectionLabel("Elevation", Glyph.TREND, ChartHue.TEAL)
    Panel {
        AnalysisLineChart(
            "Elevation",
            curve,
            AnalysisScale(
                ChartHue.TEAL,
                listOf(5.0, 10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0).map { it / factor },
                { "${kotlin.math.round(it * factor).toInt()} $unit" },
            ),
            run.unitMetres,
            run.unit,
        )
        CardNote("Height above sea level.${gapNote(curve)}")
        WhyDetails(
            if (run.points.isEmpty()) "These heights came with the imported run."
            else
                "Heights come from GPS and are only shown when at least 80% were accurate to 10 m. " +
                    "Small rises and falls can still be GPS error, so total climb is not given.",
            "How reliable is this?",
        )
    }
}
