package org.racedaydreams.coach.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.ChartHue
import org.racedaydreams.coach.chartAccent
import org.racedaydreams.domain.health.HealthAnalytics
import org.racedaydreams.domain.health.HealthAnalytics.Point
import org.racedaydreams.domain.time.LocalDate

/**
 * Bars from zero for totals and sleep; a line with points for heart, fitness and body readings. A
 * gap stays a gap. The shaded band is the person's own usual range. The chosen day or week is named
 * above the chart and can be stepped through without touching the drawing.
 */
@Composable
internal fun HealthTrendChart(
    summary: HealthAnalytics.Summary,
    hue: ChartHue,
    format: (Double) -> String,
    friendlyDate: (LocalDate) -> String,
    shortDate: (LocalDate) -> String,
) {
    val points = summary.points
    val recorded = points.indices.filter { points[it].value != null }
    if (recorded.isEmpty()) {
        Text("Nothing was recorded in this period.")
        return
    }
    var selected by
        rememberSaveable(summary.measure, points.size) { mutableStateOf(recorded.last()) }
    val index = selected.coerceIn(points.indices)
    val tones = chartAccent(hue)
    val colours = MaterialTheme.colorScheme
    val band = summary.range?.takeIf { !summary.sourceChanged }
    val values = points.mapNotNull { it.value }
    val low = if (summary.average) 0.0 else minOf(values.min(), band?.low ?: values.min())
    val high = maxOf(values.max(), band?.high ?: values.max())
    val pad = if (summary.average) 0.0 else ((high - low) * 0.12).coerceAtLeast(high * 0.01)
    val bottom = (low - pad).coerceAtLeast(0.0)
    val top = (high + pad).takeIf { it > bottom } ?: (bottom + 1)
    fun describe(point: Point): String =
        (if (summary.weekly) "Week of ${friendlyDate(point.start)}"
        else friendlyDate(point.start)) +
            ": " +
            (point.value?.let {
                format(it) +
                    if (summary.weekly)
                        ", ${point.days} ${if (point.days == 1) "day" else "days"} recorded"
                    else ""
            } ?: "nothing recorded")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            describe(points[index]),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Canvas(
            Modifier.fillMaxWidth()
                .height(if (LocalDensity.current.fontScale >= 1.5f) 200.dp else 160.dp)
                .testTag("health-trend-chart")
                .semantics {
                    contentDescription = "${summary.measure.label} chart"
                    stateDescription = describe(points[index])
                }
                .pointerInput(points.size) {
                    detectTapGestures {
                        selected =
                            (it.x / size.width * points.size).toInt().coerceIn(points.indices)
                    }
                }
        ) {
            val slot = size.width / points.size
            fun x(i: Int) = slot * i + slot / 2
            fun y(value: Double) = (size.height * (1 - (value - bottom) / (top - bottom))).toFloat()
            if (band != null)
                drawRect(
                    tones.soft.copy(alpha = 0.18f),
                    Offset(0f, y(band.high.coerceAtMost(top))),
                    Size(
                        size.width,
                        y(band.low.coerceAtLeast(bottom)) - y(band.high.coerceAtMost(top)),
                    ),
                )
            for (line in 0..2) {
                val at = size.height * line / 2
                drawLine(colours.outlineVariant, Offset(0f, at), Offset(size.width, at), 1f)
            }
            if (summary.average) {
                val width = (slot * 0.66f).coerceAtMost(28.dp.toPx())
                points.forEachIndexed { i, point ->
                    val value = point.value ?: return@forEachIndexed
                    drawRoundRect(
                        if (i == index) tones.strong else tones.soft,
                        Offset(x(i) - width / 2, y(value)),
                        Size(width, size.height - y(value)),
                        CornerRadius(minOf(4.dp.toPx(), width / 2)),
                    )
                }
            } else {
                val path = Path()
                var drawing = false
                points.forEachIndexed { i, point ->
                    val value = point.value
                    if (value != null) {
                        if (drawing) path.lineTo(x(i), y(value)) else path.moveTo(x(i), y(value))
                    }
                    drawing = value != null
                }
                drawPath(path, tones.soft, style = Stroke(2.dp.toPx()))
                points.forEachIndexed { i, point ->
                    val value = point.value ?: return@forEachIndexed
                    val chosen = i == index
                    if (chosen)
                        drawCircle(colours.surfaceContainerLow, 7.dp.toPx(), Offset(x(i), y(value)))
                    drawCircle(
                        if (chosen) tones.strong else tones.soft,
                        (if (chosen) 5.5 else if (points.size > 30) 2.5 else 3.5).dp.toPx(),
                        Offset(x(i), y(value)),
                    )
                }
            }
            drawLine(
                tones.strong,
                Offset(x(index), size.height - 5.dp.toPx()),
                Offset(x(index), size.height),
                3.dp.toPx(),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (date in listOf(points.first().start, summary.window.end)) Text(
                shortDate(date),
                style = MaterialTheme.typography.bodySmall,
                color = colours.onSurfaceVariant,
            )
        }
        Text(
            "Scale: ${format(bottom)} to ${format(top)}" +
                if (band != null) ". Shaded: your usual range" else "",
            style = MaterialTheme.typography.bodySmall,
            color = colours.onSurfaceVariant,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val unit = if (summary.weekly) "week" else "day"
            TextButton({ selected = index - 1 }, enabled = index > 0) { Text("‹ Earlier $unit") }
            TextButton({ selected = index + 1 }, enabled = index < points.lastIndex) {
                Text("Later $unit ›")
            }
        }
    }
}
