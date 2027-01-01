@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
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
    internal val edges = RouteRenderGeometry.prepare(points, xy, 0.0015)
    internal val tints =
        RunAnalysis.tints(points, edges).filterKeys {
            // An incomplete recording is not evidence of pace anywhere else either.
            it != Tint.PACE || gpsDistanceStands && !RecordingEvidence.limited(activity)
        }
    internal val markers =
        if (gpsDistanceStands) RunAnalysis.markers(points, unitMetres) else emptyList()
    internal val story = if (gpsDistanceStands) RoutePresentation.story(points) else emptyList()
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
            dreamRoute?.let { add(AnalysisCard("DREAM_ROUTE", "Dream Route", it)) }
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
    SectionLabel("Pace", Glyph.GAUGE, ChartHue.VIOLET)
    Panel {
        AnalysisLineChart(
            "Pace",
            curve,
            AnalysisScale(
                ChartHue.VIOLET,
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

/** One hue from light to dark, checked for order and contrast on each background. */
@Composable
private fun stepColours(tint: Tint): List<Color> {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (tint) {
        Tint.PLAIN -> List(RunAnalysis.STEPS) { chartAccent(ChartHue.BLUE).strong }
        Tint.PACE ->
            if (dark) listOf(0xFF5F4BA6, 0xFF8570CC, 0xFFAE9CEB, 0xFFDACFFF).map(::Color)
            else listOf(0xFFA894E6, 0xFF8066D6, 0xFF5B3FC4, 0xFF351C8F).map(::Color)
        Tint.HEART_RATE ->
            if (dark) listOf(0xFF8C473E, 0xFFB9655A, 0xFFE08F83, 0xFFFFCFC7).map(::Color)
            else listOf(0xFFE89A8E, 0xFFD9685A, 0xFFB23A2E, 0xFF7A1D14).map(::Color)
    }
}

/** Thickness repeats what colour says, so the grading survives without colour. */
private fun stepWidth(step: Int) = (3 + step * 1.6f).dp

@Composable
private fun RouteCard(run: PreparedRunAnalysis, actions: @Composable () -> Unit) {
    var chosen by rememberSaveable(run.activity.id()) { mutableStateOf(Tint.PLAIN) }
    val tint = chosen.takeIf { it in run.tints } ?: Tint.PLAIN
    SectionLabel("Your recorded route", Glyph.FLAG, ChartHue.BLUE)
    Panel {
        if (run.tints.size > 1)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                for (choice in run.tints.keys) CoachFilterChip(
                    selected = choice == tint,
                    onClick = { chosen = choice },
                    label = {
                        Text(
                            when (choice) {
                                Tint.PLAIN -> "Plain"
                                Tint.PACE -> "By pace"
                                Tint.HEART_RATE -> "By heart rate"
                            }
                        )
                    },
                    modifier = Modifier.testTag("route-tint-${choice.name}"),
                )
            }
        RouteDrawing(run, tint)
        run.tints[tint]?.let { RouteLegend(it, tint, run) }
        CardNote(
            listOfNotNull(
                    "Numbers are ${if (run.imperial) "miles" else "kilometres"}."
                        .takeIf { run.markers.isNotEmpty() },
                    "Two bars mark a pause.".takeIf { run.pauses.isNotEmpty() },
                    "Gaps in GPS are left blank.".takeIf { run.gaps > 0 },
                    "North is up.",
                )
                .joinToString(" ")
        )
        if (!run.gpsDistanceStands)
            Text(
                "You corrected this run's distance, so kilometre markers and kilometre paces from the original GPS are not shown. The line is the route as recorded.",
                Modifier.testTag("route-distance-corrected"),
            )
        actions()
    }
    SectionLabel("Route story", Glyph.SPARK, ChartHue.BLUE)
    Panel {
        if (run.story.isEmpty())
            Text("Not enough of this run was recorded without gaps to describe its pacing.")
        else run.story.take(2).forEach { Text(it) }
        run.pauses.take(2).forEach {
            Text(
                "Paused near ${RunDetailText.decimal(it.metres / run.unitMetres)} ${run.unit} for ${it.lastedMillis / 1000} seconds"
            )
        }
        WhyDetails(
            "The line joins the positions your phone or file recorded, with nothing added and no " +
                "street map. Only complete, uninterrupted kilometres are compared. A gap in GPS is " +
                "not called a pause, and no reason for a stop is guessed.",
            "How this was calculated",
        )
    }
}

@Composable
private fun RouteLegend(scale: RunAnalysis.RouteTint, tint: Tint, run: PreparedRunAnalysis) {
    val colours = stepColours(tint)
    fun value(it: Double) =
        if (tint == Tint.PACE) "${RunDetailText.pace(it * run.unitMetres / 1000)}/${run.unit}"
        else "${kotlin.math.round(it).toInt()} bpm"
    val low = if (tint == Tint.PACE) "Slower" else "Lower"
    val high = if (tint == Tint.PACE) "Faster" else "Higher"
    FlowRow(
        Modifier.testTag("route-legend").clearAndSetSemantics {
            contentDescription =
                "$low, ${value(scale.low)}, is thin and light. $high, ${value(scale.high)}, is thick and strong."
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$low ${value(scale.low)}", style = MaterialTheme.typography.labelMedium)
        Canvas(Modifier.size(120.dp, 16.dp)) {
            val slot = size.width / RunAnalysis.STEPS
            repeat(RunAnalysis.STEPS) {
                val width = stepWidth(it).toPx()
                drawLine(
                    colours[it],
                    Offset(slot * it + width / 2 + 2.dp.toPx(), size.height / 2),
                    Offset(slot * (it + 1) - width / 2 - 2.dp.toPx(), size.height / 2),
                    width,
                    StrokeCap.Round,
                )
            }
        }
        Text("$high ${value(scale.high)}", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RouteDrawing(run: PreparedRunAnalysis, tint: Tint) {
    val colours = MaterialTheme.colorScheme
    val steps = stepColours(tint)
    val measurer = rememberTextMeasurer()
    val number = MaterialTheme.typography.labelSmall.copy(color = colours.onSurface)
    val name =
        MaterialTheme.typography.labelMedium.copy(
            color = colours.inverseOnSurface,
            fontWeight = FontWeight.SemiBold,
        )
    val graded = run.tints[tint]
    // Too many numbers hide the route: a marathon shows every fifth kilometre.
    val every = listOf(1, 2, 5, 10, 20, 50).first { run.markers.size / it <= 12 || it == 50 }
    val markers = run.markers.filter { it.number % every == 0 }
    Canvas(
        Modifier.fillMaxWidth().height(300.dp).testTag("recorded-route").semantics {
            contentDescription =
                "Outline of the recorded route with start and finish" +
                    (if (markers.isEmpty()) "" else ", ${markers.size} distance markers") +
                    (if (run.pauses.isEmpty()) "" else ", ${run.pauses.size} pauses") +
                    ". " +
                    (if (run.gaps > 0) "Gaps are not joined. " else "") +
                    run.story.joinToString(" ")
        }
    ) {
        val side = size.minDimension
        val origin = Offset((size.width - side) / 2, (size.height - side) / 2)
        fun place(p: RoutePresentation.XY) =
            origin + Offset((p.x() * side).toFloat(), (p.y() * side).toFloat())
        run.edges.forEachIndexed { i, edge ->
            val step = if (graded == null) null else graded.steps[i]
            drawLine(
                if (graded == null) steps[0] else step?.let { steps[it] } ?: colours.outlineVariant,
                place(run.xy[edge.from()]),
                place(run.xy[edge.to()]),
                (if (graded == null) 5.dp else stepWidth(step ?: 0)).toPx(),
                StrokeCap.Round,
            )
        }
        run.pausePlaces.forEach { index ->
            val at = place(run.xy[index])
            for (shift in listOf(-4.dp.toPx(), 4.dp.toPx())) {
                val bar = at + Offset(shift, 0f)
                val half = Offset(0f, 7.dp.toPx())
                drawLine(colours.surfaceContainerLow, bar - half, bar + half, 6.dp.toPx())
                drawLine(colours.onSurface, bar - half, bar + half, 3.dp.toPx())
            }
        }
        markers.forEach { marker ->
            val a = run.xy[marker.from]
            val b = run.xy[marker.from + 1]
            val at =
                place(
                    RoutePresentation.XY(
                        a.x() + (b.x() - a.x()) * marker.share,
                        a.y() + (b.y() - a.y()) * marker.share,
                    )
                )
            val text = measurer.measure(marker.number.toString(), number)
            val radius = maxOf(text.size.width, text.size.height) / 2 + 2.dp.toPx()
            drawCircle(colours.surface, radius, at)
            drawCircle(colours.outline, radius, at, style = Stroke(1.dp.toPx()))
            drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f))
        }
        val start = place(run.xy.first())
        val finish = place(run.xy.last())
        for (at in listOf(start, finish)) {
            drawCircle(colours.surface, 7.dp.toPx(), at)
            drawCircle(colours.onSurface, 7.dp.toPx(), at, style = Stroke(3.dp.toPx()))
        }
        // A loop starts and finishes in one place, so the names go to opposite sides of it.
        for ((words, at, below) in
            listOf(Triple("Start", start, true), Triple("Finish", finish, false))) {
            val text = measurer.measure(words, name)
            val box = Size(text.size.width + 16.dp.toPx(), text.size.height + 4.dp.toPx())
            val corner =
                Offset(
                    (at.x - box.width / 2).coerceIn(0f, size.width - box.width),
                    (if (below) at.y + 12.dp.toPx() else at.y - 12.dp.toPx() - box.height).coerceIn(
                        0f,
                        size.height - box.height,
                    ),
                )
            drawRoundRect(colours.inverseSurface, corner, box, CornerRadius(box.height / 2))
            drawText(text, topLeft = corner + Offset(8.dp.toPx(), 2.dp.toPx()))
        }
    }
}
