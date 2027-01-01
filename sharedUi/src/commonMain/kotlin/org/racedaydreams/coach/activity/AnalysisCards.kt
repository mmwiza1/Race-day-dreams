@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package org.racedaydreams.coach.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.launch
import org.racedaydreams.coach.*
import org.racedaydreams.domain.activity.RunAnalysis

/** One way of looking at an activity. A card exists only when there is something to show on it. */
class AnalysisCard(val key: String, val label: String, val content: @Composable () -> Unit)

/**
 * Cards for one activity, side by side (0.40, Checkpoint G). A swipe, a named chip and the two
 * buttons underneath all move between them, so nothing depends on discovering the swipe. It knows
 * nothing about running: any sport can hand it cards.
 */
@Composable
fun AnalysisCards(cards: List<AnalysisCard>, owner: String) {
    if (cards.isEmpty()) return
    if (cards.size == 1) {
        cards.single().content()
        return
    }
    val pages = rememberPagerState { cards.size }
    // The card stays chosen by name when another one appears or goes, such as after a correction.
    var chosen by rememberSaveable(owner) { mutableStateOf(cards.first().key) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(cards.map { it.key }) {
        val index = cards.indexOfFirst { it.key == chosen }.coerceAtLeast(0)
        if (pages.currentPage != index) pages.scrollToPage(index)
        snapshotFlow { pages.settledPage }
            .collect { page -> cards.getOrNull(page)?.let { chosen = it.key } }
    }
    fun open(index: Int) {
        scope.launch { pages.animateScrollToPage(index) }
    }
    val shown = pages.targetPage.coerceIn(cards.indices)
    Column(
        Modifier.fillMaxWidth().testTag("analysis-cards"),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
    ) {
        LibraryChipScrollRow {
            cards.forEachIndexed { index, card ->
                CoachFilterChip(
                    selected = shown == index,
                    onClick = { open(index) },
                    label = { Text(card.label) },
                    modifier = Modifier.testTag("analysis-tab-${card.key}"),
                )
            }
        }
        HorizontalPager(
            pages,
            pageSpacing = CoachSpace.Card,
            verticalAlignment = Alignment.Top,
            key = { cards[it].key },
        ) { page ->
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            ) {
                cards[page].content()
            }
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { open(shown - 1) },
                enabled = shown > 0,
                modifier = Modifier.heightIn(min = CoachSpace.Touch).testTag("analysis-previous"),
            ) {
                Text(cards.getOrNull(shown - 1)?.let { "‹ ${it.label}" } ?: "‹ Previous")
            }
            Text(
                "${shown + 1} of ${cards.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = { open(shown + 1) },
                enabled = shown < cards.lastIndex,
                modifier = Modifier.heightIn(min = CoachSpace.Touch).testTag("analysis-next"),
            ) {
                Text(cards.getOrNull(shown + 1)?.let { "${it.label} ›" } ?: "Next ›")
            }
        }
    }
}

/** How one measurement is written and scaled on a chart. */
class AnalysisScale(
    val hue: ChartHue,
    /** Axis steps to choose from, smallest first. */
    val steps: List<Double>,
    val format: (Double) -> String,
    /** True where a smaller number is better and so drawn higher, as with pace. */
    val smallerIsHigher: Boolean = false,
    /** Values beyond this are drawn at the edge, so that one stop does not flatten the line. */
    val limit: Double = Double.MAX_VALUE,
)

/**
 * A measurement against distance, or against time with a unit of 60 seconds. Both axes are
 * labelled, a break in the recording is a break in the line, and the place read out above the
 * drawing can be moved by touch or by a screen reader.
 */
@Composable
fun AnalysisLineChart(
    title: String,
    curve: RunAnalysis.Curve,
    scale: AnalysisScale,
    unitMetres: Double,
    unit: String,
    /** How the chosen place is read out; a distance unless the chart runs against time. */
    at: (Double) -> String = { "${RunDetailText.decimal(it / unitMetres)} $unit" },
) {
    val places = remember(curve) { curve.stretches.flatten() }
    var chosenIndex by rememberSaveable(title, places.size) { mutableIntStateOf(places.size / 2) }
    val index = chosenIndex.coerceIn(places.indices)
    val top = curve.high.coerceAtMost(scale.limit).coerceAtLeast(curve.low)
    val rows = remember(curve, scale.limit) { RunAnalysis.ticks(curve.low, top, scale.steps) }
    val end = places.last().metres / unitMetres
    val columns =
        remember(curve, unitMetres) {
            RunAnalysis.ticks(0.0, end, listOf(0.25, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0)).filter {
                it <= end
            }
        }
    val colours = MaterialTheme.colorScheme
    val tones = chartAccent(scale.hue)
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall.copy(color = colours.onSurfaceVariant)
    fun describe(place: RunAnalysis.Place) = "${at(place.metres)} · ${scale.format(place.value)}"
    Text(
        describe(places[index]),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clearAndSetSemantics {},
    )
    Canvas(
        Modifier.fillMaxWidth()
            .height(if (LocalDensity.current.fontScale >= 1.5f) 260.dp else 200.dp)
            .testTag("analysis-chart")
            .semantics {
                contentDescription =
                    "$title chart. Lowest ${scale.format(minOf(curve.low, curve.high))}, " +
                        "highest ${scale.format(maxOf(curve.low, curve.high))}." +
                        if (curve.hasGaps) " Pauses and gaps are left blank." else ""
                stateDescription = describe(places[index])
                progressBarRangeInfo =
                    ProgressBarRangeInfo(index.toFloat(), 0f..places.lastIndex.toFloat())
                setProgress { target ->
                    // A screen reader asks for a twentieth more or less; go at least one place.
                    val wanted = target.toInt().coerceIn(places.indices)
                    chosenIndex =
                        if (wanted == index && target != index.toFloat())
                            (index + if (target > index) 1 else -1).coerceIn(places.indices)
                        else wanted
                    true
                }
            }
            .pointerInput(places, columns) {
                detectTapGestures { touch ->
                    val gutter =
                        gutter(rows.maxOf { measurer.measure(scale.format(it), label).size.width })
                    val metres = (touch.x - gutter) / (size.width - gutter) * places.last().metres
                    chosenIndex = places.indices.minBy { abs(places[it].metres - metres) }
                }
            }
    ) {
        val names = rows.map { measurer.measure(scale.format(it), label) }
        val left = gutter(names.maxOf { it.size.width })
        val line = names.first().size.height.toFloat()
        val upper = line / 2
        val lower = size.height - line * 1.5f
        val right = size.width - 4.dp.toPx()
        fun x(metres: Double) = left + (metres / places.last().metres).toFloat() * (right - left)
        fun y(value: Double): Float {
            val share =
                ((value.coerceIn(rows.first(), rows.last()) - rows.first()) /
                        (rows.last() - rows.first()))
                    .toFloat()
            return if (scale.smallerIsHigher) upper + share * (lower - upper)
            else lower - share * (lower - upper)
        }
        rows.forEachIndexed { i, value ->
            drawLine(colours.outlineVariant, Offset(left, y(value)), Offset(right, y(value)), 1f)
            drawText(
                names[i],
                topLeft = Offset(left - 6.dp.toPx() - names[i].size.width, y(value) - line / 2),
            )
        }
        var free = Float.NEGATIVE_INFINITY
        columns.forEach { value ->
            val name =
                value.toString().removeSuffix(".0") + if (value == columns.last()) " $unit" else ""
            val text = measurer.measure(name, label)
            val from =
                (x(value * unitMetres) - text.size.width / 2).coerceIn(
                    0f,
                    (size.width - text.size.width).coerceAtLeast(0f),
                )
            if (from > free) {
                drawText(text, topLeft = Offset(from, size.height - line))
                free = from + text.size.width + 6.dp.toPx()
            }
        }
        for (stretch in curve.stretches) {
            val path = Path()
            stretch.forEachIndexed { i, place ->
                if (i == 0) path.moveTo(x(place.metres), y(place.value))
                else path.lineTo(x(place.metres), y(place.value))
            }
            drawPath(
                path,
                tones.strong,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        val chosen = places[index]
        val centre = Offset(x(chosen.metres), y(chosen.value))
        drawLine(
            colours.onSurfaceVariant,
            Offset(centre.x, upper),
            Offset(centre.x, lower),
            1.dp.toPx(),
        )
        drawCircle(colours.surfaceContainerLow, 7.dp.toPx(), centre)
        drawCircle(tones.strong, 5.dp.toPx(), centre)
    }
}

private fun androidx.compose.ui.unit.Density.gutter(widest: Int) = widest + 10.dp.toPx()
