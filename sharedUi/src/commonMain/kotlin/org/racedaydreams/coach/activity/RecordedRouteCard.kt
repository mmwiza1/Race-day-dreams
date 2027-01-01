@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.*
import org.racedaydreams.coach.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.activity.RunAnalysis
import org.racedaydreams.domain.activity.RunAnalysis.Tint
import org.racedaydreams.domain.polish.RoutePresentation
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.time.Durations

private val navy = Color(0xFF101D30)
private val ink = Color(0xFFF1F8FF)
private val muted = Color(0xFFB4C6DC)
private val paceStops = listOf(Color(0xFFBC96FF), Color(0xFF52BAFF), Color(0xFF35EDB2))
private val pulseStops = listOf(Color(0xFF9CAAFF), Color(0xFFFF84B3), Color(0xFFFF9253))

private fun stops(mode: Tint) = if (mode == Tint.PACE) paceStops else pulseStops

private fun shade(mode: Tint, fraction: Float?): Color {
    if (mode == Tint.PLAIN) return Color(0xFF70CAFF)
    if (fraction == null) return Color(0xFF929BA9)
    val palette = stops(mode)
    return if (fraction < .5f) lerp(palette[0], palette[1], fraction * 2)
    else lerp(palette[1], palette[2], fraction * 2 - 1)
}

private fun PreparedRunAnalysis.value(mode: Tint, v: Double) =
    if (mode == Tint.PACE) RunDetailText.pace(v * unitMetres / 1000) + "/" + unit
    else v.roundToInt().toString() + " bpm"

private fun PreparedRunAnalysis.distance(m: Double): String {
    val hundredths = (m / unitMetres * 100).roundToLong()
    return "${hundredths/100}.${(hundredths%100).toString().padStart(2,'0')} $unit"
}

@Composable
internal fun RouteCard(run: PreparedRunAnalysis, actions: @Composable () -> Unit) {
    val id = run.activity.id()
    var mode by
        rememberSaveable(id) { mutableStateOf(if (Tint.PACE in run.tints) "PACE" else "PLAIN") }
    val tint = run.tints.keys.firstOrNull { it.name == mode } ?: Tint.PLAIN
    var markers by rememberSaveable(id) { mutableStateOf(true) }
    var index by rememberSaveable(id, run.points.size) { mutableIntStateOf(-1) }
    val scale = run.tints[tint]
    val selected = index.takeIf { it in run.edges.indices && scale != null }
    SectionLabel("Your recorded route", Glyph.FLAG, ChartHue.BLUE)
    Text(
        if (run.activity.source().provider() == "gpx") "Imported GPS" else "Recorded GPS",
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
    )
    val average = DashboardAnalytics.averagePace(listOf(run.activity))
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DashboardAnalytics.countedDistance(run.activity)?.let { Stat("Distance", run.distance(it)) }
        val moving = run.activity.movingTime()?.takeIf { it.toMillis() > 0 }
        Stat(
            if (moving != null) "Moving time" else "Elapsed time",
            PaceCalculator.formatTime(moving ?: run.activity.elapsedTime()),
        )
        if (average != null && run.reliable && average.secondsPerKm > 0)
            Stat("Avg pace", run.value(Tint.PACE, average.secondsPerKm))
    }
    val chip = RoundedCornerShape(12.dp)
    val scheme = MaterialTheme.colorScheme
    FlowRow(
        Modifier.fillMaxWidth().background(scheme.surfaceContainer, chip).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(Modifier.selectableGroup()) {
            for (choice in run.tints.keys) {
                val active = choice == tint
                val title =
                    when (choice) {
                        Tint.PLAIN -> "Route"
                        Tint.PACE -> "Pace"
                        Tint.HEART_RATE -> "Heart rate"
                    }
                Box(
                    Modifier.testTag("route-tint-" + choice.name)
                        .clip(chip)
                        .background(if (active) scheme.surface else Color.Transparent)
                        .selectable(active, role = Role.RadioButton) {
                            mode = choice.name
                            index = -1
                        }
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (if (active) "✓ " else "") + title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) scheme.primary else scheme.onSurface,
                    )
                }
            }
        }
        if (run.markers.isNotEmpty())
            Box(
                Modifier.testTag("route-markers")
                    .clip(chip)
                    .background(if (markers) scheme.secondaryContainer else scheme.surfaceVariant)
                    .semantics { contentDescription = "Distance markers in " + run.unit }
                    .toggleable(markers, role = Role.Switch) { markers = it }
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (if (markers) "✓ " else "") + run.unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (markers) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                )
            }
    }
    Column(
        Modifier.fillMaxWidth().background(navy, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RouteMap(run, tint, markers, selected) { index = it }
        if (scale != null) {
            Profile(run, tint, scale, selected) { index = it }
        }
    }
    if (!run.gpsDistanceStands)
        Text(
            "You corrected this run's distance. The original GPS line is shown without distance markers or performance overlays.",
            Modifier.testTag("route-distance-corrected"),
        )
    else if (!run.reliable)
        Text("Distance evidence is limited. Only the recorded positions are shown.")
    else {
        if (Tint.HEART_RATE !in run.tints && run.activity.averageHeartRate() != null)
            Text(
                if (run.points.none { it.heartRate() != null })
                    "Average heart rate cannot be placed on the route. Timed readings are needed."
                else "Too few matching readings or too little variation for heart-rate colours.",
                style = MaterialTheme.typography.bodyMedium,
            )
        if (Tint.PACE !in run.tints)
            Text(
                "Pace colours need enough uninterrupted distance and pace variation.",
                style = MaterialTheme.typography.bodyMedium,
            )
    }
    if (run.gaps > 0) Text("GPS breaks are left unconnected.")
    if (run.pauses.isNotEmpty()) Text("Two bars mark a recorded pause.")
    RouteStory(run)
    actions()
}

@Composable
private fun Stat(label: String, value: String) {
    Column(Modifier.padding(end = 6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun RouteStory(run: PreparedRunAnalysis) {
    val sections = run.sections
    SectionLabel("Route story", Glyph.SPARK, ChartHue.BLUE)
    Panel {
        if (sections.isEmpty()) Text("No complete, uninterrupted kilometre to compare.")
        else {
            val comparison = RoutePresentation.comparison(sections)
            if (comparison != null && run.gaps == 0 && run.pauses.isEmpty()) {
                val (n, first, last) = comparison
                val diff = last.roundToLong() - first.roundToLong()
                fun clock(s: Double) =
                    PaceCalculator.formatTime(Durations.ofSeconds(s.roundToLong()))
                val headline =
                    if (!comparison.significant) "Similar opening and closing times"
                    else
                        "${abs(diff)} s " +
                            (if (diff < 0) "faster" else "slower") +
                            " over the final $n complete km"
                Text(headline, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Opening $n km · ${clock(first)}   Closing $n complete km · ${clock(last)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val best = sections.minBy { it.secondsPerKm() }
            Text(
                if (sections.size > 1) "Fastest complete kilometre:" else "Complete kilometre:",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "Km ${best.kilometre()} · " + run.value(Tint.PACE, best.secondsPerKm()),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        run.pauses.take(2).forEach {
            Text(
                "Paused" +
                    (if (run.reliable) " near " + run.distance(it.metres) else "") +
                    " for ${it.lastedMillis/1000} s"
            )
        }
        WhyDetails(
            "Only complete, uninterrupted kilometres are compared using active time. The two groups have equal length. An odd middle kilometre and the partial finish are excluded. Differences below five seconds or 1% are described as similar. GPS gaps are not pauses. Colours use the 5th to 95th percentiles, with extremes capped for display. Pace uses ${RunAnalysis.PACE_WINDOW_METRES.toInt()} m windows within one continuous stretch. Heart rate averages matching readings on each segment.",
            "How this was calculated",
        )
    }
}

/** Both the drawing and its hit test use the same uniform scale. */
private class Viewport(run: PreparedRunAnalysis, width: Float, height: Float, pad: Float) {
    private val center = Offset(width / 2, height / 2)
    private val scale =
        min((width - 2 * pad) / run.spanX, (height - 2 * pad) / run.spanY).coerceAtLeast(0.0)

    fun at(p: RoutePresentation.XY) =
        center + Offset(((p.x() - .5) * scale).toFloat(), ((p.y() - .5) * scale).toFloat())
}

@Composable
private fun RouteMap(
    run: PreparedRunAnalysis,
    mode: Tint,
    show: Boolean,
    selected: Int?,
    select: (Int) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall.copy(color = ink)
    val scale = run.tints[mode]
    val width = run.spanX / run.spanY
    val every = max(1, ceil(run.markers.size / 10.0).toInt())
    val description =
        "Recorded GPS, north up. Circle starts, square finishes. " +
            (if (run.gaps > 0) "Gaps are not joined. " else "") +
            (if (scale != null) "Use the profile controls to inspect each section." else "")
    Canvas(
        Modifier.fillMaxWidth()
            .heightIn(210.dp, 350.dp)
            .aspectRatio(width.toFloat().coerceIn(.85f, 1.6f))
            .testTag("recorded-route")
            .semantics { contentDescription = description }
            .pointerInput(run, mode, selected) {
                if (scale != null)
                    detectTapGestures { tap ->
                        val view =
                            Viewport(run, size.width.toFloat(), size.height.toFloat(), 27.dp.toPx())
                        var best = 24.dp.toPx()
                        var match = -1
                        // Repeated taps on coincident stretches cycle through equal-distance
                        // candidates.
                        for (k in 1..run.edges.size) {
                            val i = ((selected ?: -1) + k) % run.edges.size
                            val edge = run.edges[i]
                            val a = view.at(run.xy[edge.from()])
                            val delta = view.at(run.xy[edge.to()]) - a
                            val t =
                                (((tap - a).x * delta.x + (tap - a).y * delta.y) /
                                        delta.getDistanceSquared().coerceAtLeast(.001f))
                                    .coerceIn(0f, 1f)
                            val distance = (a + delta * t - tap).getDistance()
                            if (distance < best - .1f) {
                                best = distance
                                match = i
                            }
                        }
                        if (match >= 0) select(match)
                    }
            }
    ) {
        val v = Viewport(run, size.width, size.height, 27.dp.toPx())
        fun pos(i: Int) = v.at(run.xy[i])
        val start = pos(0)
        val finish = pos(run.xy.lastIndex)
        val together = (finish - start).getDistance() < 21.dp.toPx()
        for (outline in listOf(true, false)) run.edges.forEachIndexed { i, e ->
            val fraction = scale?.fraction(i)
            val line = if (scale == null) 5f else 4f + 2f * (fraction ?: 0f)
            drawLine(
                if (outline) Color(0xFF071223) else shade(mode, fraction),
                pos(e.from()),
                pos(e.to()),
                (if (outline) line + 3 else line).dp.toPx(),
                StrokeCap.Round,
            )
        }
        val reserved = mutableListOf(start, finish)
        run.pausePlaces.forEach { i ->
            val at = pos(i)
            reserved.add(at)
            for (dx in listOf(-3, 3)) {
                val bar = at + Offset(dx.dp.toPx(), 0f)
                val h = Offset(0f, 6.dp.toPx())
                drawLine(navy, bar - h, bar + h, 5.dp.toPx())
                drawLine(ink, bar - h, bar + h, 2.dp.toPx())
            }
        }
        fun caption(text: String, at: Offset) {
            val layout = measurer.measure(text, label)
            drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
        if (show)
            run.markers.forEach { marker ->
                if (marker.number % every != 0) return@forEach
                val a = pos(marker.from)
                val at = a + (pos(marker.from + 1) - a) * marker.share.toFloat()
                val r =
                    max(
                        10.dp.toPx(),
                        measurer.measure(marker.number.toString(), label).size.width / 2f +
                            3.dp.toPx(),
                    )
                if (
                    r < 26.dp.toPx() &&
                        reserved.none { (it - at).getDistance() < r * 2 + 5.dp.toPx() }
                ) {
                    reserved.add(at)
                    drawCircle(navy, r, at)
                    drawCircle(ink, r, at, style = Stroke(1.dp.toPx()))
                    caption(marker.number.toString(), at)
                }
            }
        val r = 8.dp.toPx()
        drawCircle(ink, r + 2.dp.toPx(), start)
        drawCircle(Color(0xFF008569), r, start)
        val unit = if (together) r * .58f else r
        val end = if (together) start else finish
        drawRect(ink, end - Offset(unit, unit), Size(2 * unit, 2 * unit))
        drawRect(navy, end - Offset(unit, unit), Size(unit, unit))
        drawRect(navy, end, Size(unit, unit))
        if (fontScale <= 1.25f && size.width > 110.dp.toPx()) {
            if (together)
                caption(
                    "Start / Finish",
                    Offset(
                        start.x.coerceIn(48.dp.toPx(), size.width - 48.dp.toPx()),
                        start.y + 17.dp.toPx(),
                    ),
                )
            else {
                val dy = if (start.y > finish.y) 17.dp.toPx() else -17.dp.toPx()
                caption("Start", start + Offset(0f, dy))
                caption("Finish", finish - Offset(0f, dy))
            }
        }
        if (fontScale <= 1.25f) caption("↑ N", Offset(16.dp.toPx(), 11.dp.toPx()))
        selected?.let {
            val e = run.edges[it]
            val at = pos(e.to())
            drawLine(ink, pos(e.from()), at, 3.dp.toPx(), StrokeCap.Round)
            drawCircle(navy, 8.dp.toPx(), at)
            drawCircle(ink, 8.dp.toPx(), at, style = Stroke(3.dp.toPx()))
        }
    }
    if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f)
        Text("North up · Circle starts · Square finishes", color = ink)
}

@Composable
private fun Profile(
    run: PreparedRunAnalysis,
    mode: Tint,
    scale: RunAnalysis.RouteTint,
    selected: Int?,
    select: (Int) -> Unit,
) {
    val pace = mode == Tint.PACE
    val total = run.points.last().cumulativeMetres()
    if (total <= 0.0) return
    val low = (if (pace) "Slower " else "Lower ") + run.value(mode, scale.low)
    val high = (if (pace) "Faster " else "Higher ") + run.value(mode, scale.high)
    val title = if (pace) "Pace by distance" else "Heart rate by distance"
    val axis = if (pace) "Faster ↑" else "Higher ↑"
    Box(
        Modifier.fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.horizontalGradient(stops(mode)))
    )
    FlowRow(
        Modifier.fillMaxWidth().testTag("route-legend"),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for (s in listOf(low, run.value(mode, (scale.low + scale.high) / 2), high)) Text(
            s,
            style = MaterialTheme.typography.labelSmall,
            color = muted,
        )
    }
    if (remember(scale) { scale.values.any { it == null } })
        Text(
            "Grey sections have no reading.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
    HorizontalDivider(color = Color(0xFF344660))
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = ink, style = MaterialTheme.typography.titleMedium)
        Text(axis, color = muted, style = MaterialTheme.typography.labelMedium)
    }
    fun metres(point: Int) = run.points[point].cumulativeMetres()
    fun details(i: Int): String {
        val e = run.edges[i]
        val point = run.points[e.to()]
        val time = PaceCalculator.formatTime(Durations.ofSeconds(point.activeMillis() / 1000))
        val measures =
            listOf(Tint.PACE, Tint.HEART_RATE).mapNotNull { t ->
                run.tints[t]?.let { grade ->
                    grade.values[i]?.let { run.value(t, it) }
                        ?: if (t == Tint.PACE) "No pace" else "No pulse"
                }
            }
        return (listOf(run.distance(metres(e.to())), "Active $time") + measures).joinToString(" · ")
    }
    Canvas(
        Modifier.fillMaxWidth()
            .height(72.dp)
            .testTag("route-profile")
            .semantics {
                contentDescription =
                    "$title. $low to $high. $axis. Adjust to inspect a recorded section."
                stateDescription = selected?.let { details(it) } ?: "No selection"
                progressBarRangeInfo =
                    ProgressBarRangeInfo(
                        (selected ?: 0).toFloat(),
                        0f..run.edges.lastIndex.toFloat(),
                    )
                setProgress { value ->
                    select(value.roundToInt().coerceIn(run.edges.indices))
                    true
                }
            }
            .pointerInput(run) {
                detectTapGestures { tap ->
                    val target = tap.x / size.width * total
                    val i =
                        run.edges.indexOfFirst {
                            target >= metres(it.from()) && target <= metres(it.to())
                        }
                    select(i)
                }
            }
    ) {
        fun x(point: Int) = (metres(point) / total).toFloat() * size.width
        run.edges.forEachIndexed { i, e ->
            val f = scale.fraction(i) ?: return@forEachIndexed
            val h = size.height * (.14f + .84f * f)
            val left = x(e.from())
            val width = x(e.to()) - left
            if (width > 0)
                drawRect(
                    shade(mode, f),
                    Offset(left, size.height - h),
                    Size(if (width > 4) width - 1 else width, h),
                )
        }
        selected?.let {
            val at = x(run.edges[it].to())
            drawLine(ink, Offset(at, 0f), Offset(at, size.height), 2.dp.toPx())
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (s in listOf("0", run.distance(total / 2), run.distance(total))) Text(
            s,
            color = muted,
            style = MaterialTheme.typography.labelMedium,
        )
    }
    if (selected != null)
        Text(
            details(selected),
            Modifier.testTag("route-readout").semantics { liveRegion = LiveRegionMode.Polite },
            color = ink,
        )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val buttons = ButtonDefaults.textButtonColors(contentColor = paceStops[1])
        if (selected == null)
            TextButton(onClick = { select(0) }, colors = buttons) { Text("Inspect sections") }
        else {
            if (selected > 0)
                TextButton(onClick = { select(selected - 1) }, colors = buttons) {
                    Text("Previous")
                }
            if (selected < run.edges.lastIndex)
                TextButton(onClick = { select(selected + 1) }, colors = buttons) { Text("Next") }
            TextButton(onClick = { select(-1) }, colors = buttons) { Text("Clear") }
        }
    }
}
