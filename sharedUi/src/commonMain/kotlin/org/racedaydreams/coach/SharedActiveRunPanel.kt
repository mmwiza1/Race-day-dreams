package org.racedaydreams.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.racedaydreams.domain.execution.WorkoutExecutionEngine
import org.racedaydreams.domain.recording.RunMetricsEngine

/**
 * A dedicated running computer: the distance leads, elapsed time and current pace follow, and the
 * pause and finish controls stay pinned within reach. All state and platform content are supplied
 * by the authoritative recorder, never timed here.
 */
@Composable
fun SharedActiveRunPanel(
    s: RunMetricsEngine.Status,
    w: WorkoutExecutionEngine.State?,
    hr: Double?,
    cue: String?,
    race: String?,
    notice: String?,
    imperial: Boolean,
    send: (String) -> Unit,
    formatTime: (Long) -> String,
    formatPace: (Double) -> String,
    formatDecimal: (Double) -> String,
    formatDistance: (Double) -> String,
    routeContent: @Composable () -> Unit,
    dreamContent: @Composable () -> Unit,
    diagnostics: (@Composable () -> Unit)? = null,
) {
    val gps = s.gps() ?: "GPS status unavailable"
    var routeView by rememberSaveable { mutableStateOf(false) }
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val unit = if (imperial) "mi" else "km"
    val pace =
        s.secondsPerKm()
            ?.takeIf { s.hasReliablePace() }
            ?.let { "${formatPace(it*if(imperial)1.609344 else 1.0)} /$unit" } ?: NO_PACE
    val distance = formatDistance(s.metres())
    val elapsed = formatTime(s.elapsedMillis())
    Column(
        Modifier.fillMaxHeight()
            .readableWidth()
            .testTag("live-running-panel")
            .semantics { paneTitle = "Live run" }
            .padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Section),
        ) {
            LiveRunHeader(s.paused(), gps, notice, largeText)
            // Part 1C: with no usable route the runner may keep the run as time only instead of
            // discarding it. Distance and pace stay unavailable.
            if (
                notice ==
                    org.racedaydreams.recording.SharedRecordingSessionCoordinator.NEEDS_GPS_MESSAGE
            )
                OutlinedButton(
                    onClick = { send("SAVE_TIME_ONLY") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Save as time-only run")
                }
            if (s.paused()) LivePausedBanner()
            if (!routeView) {
                LiveHeroDistance(distance, s.paused())
                LiveSplitMetrics(elapsed, pace, s.paused(), largeText)
            }
            LiveViewSwitch(routeView, largeText) { routeView = it }
            if (routeView) {
                // The figures stay above the route so they remain glanceable without scrolling.
                LiveCompactMetrics(distance, elapsed, pace, largeText)
                routeContent()
            }
            if (w?.complete() == true) LiveStepsFinished()
            else if (w != null) LiveWorkoutStep(w, imperial, formatDecimal, formatPace)
            w?.current()?.let { step ->
                val fast = step.fastPace()
                val slow = step.slowPace()
                if (fast != null && slow != null)
                    SharedPaceRange(
                        fast,
                        slow,
                        if (s.hasReliablePace()) s.secondsPerKm() else null,
                        imperial,
                        formatPace,
                    )
            }
            val averagePace =
                if (s.metres() > 0 && s.movingMillis() > 0)
                    "${formatPace(s.movingMillis()/1000.0/(s.metres()/if(imperial)1609.344 else 1000.0))} /$unit"
                else null
            LiveSecondaryMetrics(
                buildList {
                    add(LiveFigure(Glyph.TIMER, "Active time", formatTime(s.movingMillis())))
                    averagePace?.let { add(LiveFigure(Glyph.GAUGE, "Active average pace", it)) }
                    hr?.let { add(LiveFigure(Glyph.HEART, "Heart rate", "${it.toInt()} bpm")) }
                },
                largeText,
            )
            ExpandableSection(
                "Workout details / controls",
                "Workout steps, pace and coaching",
                "live-workout-details",
            ) {
                Text(
                    "Current pace reflects recent reliable GPS movement. Average pace summarises the run using the timing shown. Weak GPS can make current pace unavailable. Missing movement is never guessed."
                )
                w?.current()?.rpe()?.let {
                    Text(
                        "RPE (rating of perceived effort): ${formatDecimal(it)}/10. This is how hard the planned section should feel."
                    )
                }
                dreamContent()
                w?.current()?.let { Text(it.label()) }
                w?.next()?.let { Text("Next: ${it.label()}") }
                cue?.let { Text(it) }
                race?.let { Text(it) }
                if (w != null && !w.complete() && !w.early())
                    OutlinedButton(
                        onClick = {
                            send(
                                if (w.current()?.metres() == null && w.current()?.millis() == null)
                                    "COMPLETE_OPEN"
                                else "SKIP_STEP"
                            )
                        },
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Text(
                            if (w.current()?.metres() == null && w.current()?.millis() == null)
                                "Complete open step"
                            else "Skip current step"
                        )
                    }
                Text(
                    "You can finish early. Unobserved distance and incomplete steps are never filled in."
                )
            }
            ExpandableSection(
                "GPS troubleshooting",
                "Review recording and signal information",
                "live-gps-troubleshooting",
            ) {
                Text("If the signal drops, keep recording and use your effort to guide your pace.")
                if (diagnostics != null) diagnostics()
                else Text("Find recording reports in Settings under Data and storage.")
            }
        }
        var confirmFinish by rememberSaveable { mutableStateOf(false) }
        var confirmDiscard by rememberSaveable { mutableStateOf(false) }
        LiveControls(s.paused(), largeText, send) { confirmFinish = true }
        if (confirmFinish)
            AlertDialog(
                onDismissRequest = { confirmFinish = false },
                title = { Text("Finish this run?") },
                text = { Text("Save the distance and time recorded so far.") },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmFinish = false
                            send("FINISH")
                        }
                    ) {
                        Text("Save recorded run")
                    }
                },
                dismissButton = {
                    Row {
                        // UX26-030: an accidental recording can be thrown away, after confirming.
                        TextButton(
                            onClick = {
                                confirmFinish = false
                                confirmDiscard = true
                            }
                        ) {
                            Text("Discard run")
                        }
                        TextButton(onClick = { confirmFinish = false }) { Text("Keep recording") }
                    }
                },
            )
        if (confirmDiscard)
            AlertDialog(
                onDismissRequest = { confirmDiscard = false },
                title = { Text("Discard this run?") },
                text = {
                    Text(
                        (if (s.metres() < 100.0) "Less than 100 m has been recorded. " else "") +
                            "Recording stops and nothing from this run is saved. This cannot be undone."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDiscard = false
                            send("DISCARD")
                        }
                    ) {
                        Text("Discard run")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDiscard = false }) { Text("Keep recording") }
                },
            )
    }
}

/** Activity identity, the recording state and GPS quality in one line of sight. */
@Composable
private fun LiveRunHeader(paused: Boolean, gps: String, notice: String?, largeText: Boolean) {
    val colours = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colours.primaryContainer)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(Glyph.RUN, colours.onPrimaryContainer, 26.dp)
            }
            Text(
                "Live run",
                Modifier.weight(1f).semantics { heading() },
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
            )
            if (!largeText) LiveStatePill(paused)
        }
        // With enlarged text the state gets its own line so the heading is never squeezed.
        if (largeText) LiveStatePill(paused)
        val lost = gps.contains("lost") || gps.contains("unavailable")
        val weak = gps.contains("weak")
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            lost -> colours.error
                            weak -> colours.tertiary
                            else -> colours.primary
                        }
                    )
            )
            Text(
                gps,
                style = MaterialTheme.typography.labelLarge,
                color = colours.onSurfaceVariant,
                modifier =
                    Modifier.semantics {
                        if (!paused && gps.contains("temporarily lost"))
                            liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                    },
            )
        }
        if (gps == "GPS signal weak")
            Text(
                "Your pace may be temporarily inaccurate. Continue by effort.",
                style = MaterialTheme.typography.bodySmall,
            )
        notice?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier.semantics {
                        liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                    },
            )
        }
    }
}

@Composable
private fun LiveStatePill(paused: Boolean) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (paused) colours.tertiaryContainer else colours.primaryContainer,
        contentColor = if (paused) colours.onTertiaryContainer else colours.onPrimaryContainer,
        border = BorderStroke(1.dp, if (paused) colours.tertiary else colours.primary),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (paused)
                Box(Modifier.clearAndSetSemantics {}) {
                    GlyphIcon(Glyph.PAUSE, colours.onTertiaryContainer, 14.dp)
                }
            else Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(colours.primary))
            Text(
                if (paused) "PAUSED" else "RECORDING",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.sp),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LivePausedBanner() {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colours.tertiaryContainer,
        contentColor = colours.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            "Recording is paused. Active time stops until you resume; elapsed time keeps counting.",
            Modifier.padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Splits "5.24 km" or "6:10 /km" into its figure and unit, keeping the whole text for search. */
private fun figure(value: String, unitScale: Float, unitColour: Color) = buildAnnotatedString {
    // "6:16/km" has no space before its unit; treat the slash as the boundary.
    val slash = value.lastIndexOf('/')
    val cut =
        if (value.lastIndexOf(' ') < 0 && slash > 0 && value[slash - 1].isDigit()) slash
        else value.lastIndexOf(' ')
    if (
        cut <= 0 ||
            value.substring(cut + 1).any { it.isDigit() } ||
            value.substring(0, cut).none { it.isDigit() }
    )
        append(value)
    else {
        append(value.substring(0, cut))
        withStyle(
            SpanStyle(fontSize = unitScale.em, fontWeight = FontWeight.Medium, color = unitColour)
        ) {
            append(value.substring(cut))
        }
    }
}

@Composable
internal fun LiveHeroDistance(
    distance: String,
    paused: Boolean,
    label: String = "Distance",
    tag: String? = null,
) {
    val colours = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val accent = if (paused) colours.outline else colours.primary
    // The accent bar is drawn behind the figure, so no intrinsic measurement is needed.
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                drawRoundRect(
                    accent,
                    size = Size(6.dp.toPx(), size.height),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            .padding(start = 22.dp)
    ) {
        // The headline figure is already the largest text on screen, so it keeps a fixed
        // physical size (scaled only to fit the width) rather than doubling with font scale.
        // Sized in dp and converted with the current density, which applies Compose's
        // non-linear font scaling correctly.
        val sizeDp = minOf(88f, maxWidth.value / 4.4f)
        val size = with(density) { sizeDp.dp.toSp() }.value
        Column(Modifier.alpha(if (paused) 0.6f else 1f)) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = colours.onSurfaceVariant,
            )
            // OUT-06: words instead of a figure are read whole, not cut like a value and its unit.
            if (distance.none { it.isDigit() })
                Text(
                    distance,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            else
                Text(
                    figure(distance, 0.36f, colours.onSurfaceVariant),
                    style =
                        MaterialTheme.typography.displayLarge.copy(
                            fontSize = size.sp,
                            lineHeight = (size * 1.05f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.5).sp,
                            fontFeatureSettings = "tnum",
                        ),
                    maxLines = 1,
                    softWrap = false,
                )
        }
    }
}

@Composable
private fun LiveSplitMetrics(elapsed: String, pace: String, paused: Boolean, largeText: Boolean) =
    RunSplitFigures(
        LiveFigure(Glyph.TIMER, "Elapsed time", elapsed),
        LiveFigure(Glyph.GAUGE, "Current pace", pace),
        paused,
        largeText,
        "live-elapsed",
    )

/** Two headline figures side by side with a divider, stacked with enlarged text. */
@Composable
internal fun RunSplitFigures(
    first: LiveFigure,
    second: LiveFigure,
    dim: Boolean,
    largeText: Boolean,
    firstTag: String? = null,
) {
    // Only the second figure dims: elapsed time keeps counting while a run is paused.
    val cells: List<@Composable (Modifier) -> Unit> =
        listOf(
            { m ->
                LiveSplitFigure(
                    first.glyph,
                    first.label,
                    first.value,
                    if (firstTag != null) m.testTag(firstTag) else m,
                )
            },
            { m ->
                LiveSplitFigure(
                    second.glyph,
                    second.label,
                    second.value,
                    m.alpha(if (dim) 0.6f else 1f),
                )
            },
        )
    Box {
        if (largeText)
            Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
                cells.forEach { it(Modifier.fillMaxWidth()) }
            }
        else
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                cells[0](Modifier.weight(1f))
                VerticalDivider(Modifier.padding(horizontal = CoachSpace.Card))
                cells[1](Modifier.weight(1f))
            }
    }
}

/** Shown for a pace that cannot be worked out: a dash, read aloud as words. */
internal const val NO_PACE = "–"

@Composable
private fun LiveSplitFigure(glyph: Glyph, label: String, value: String, modifier: Modifier) {
    val colours = MaterialTheme.colorScheme
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.clearAndSetSemantics {}) { GlyphIcon(glyph, colours.primary, 18.dp) }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = colours.onSurfaceVariant,
            )
        }
        // A figure gets the display size; a word reads as a status.
        val numeric = value.any { it.isDigit() }
        Text(
            figure(value, 0.5f, colours.onSurfaceVariant),
            style =
                if (numeric)
                    MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    )
                else MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (numeric) colours.onSurface else colours.onSurfaceVariant,
            maxLines = if (numeric) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = if (value == NO_PACE) Modifier.clearAndSetSemantics {} else Modifier,
        )
        // Half a phone is too narrow for words at figure size, which broke mid-word (C1-21).
        if (value == NO_PACE)
            Text(
                "Not available",
                style = MaterialTheme.typography.bodySmall,
                color = colours.onSurfaceVariant,
            )
    }
}

@Composable
private fun LiveViewSwitch(routeView: Boolean, largeText: Boolean, choose: (Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (largeText && maxWidth < 360.dp) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Statistics", true to "Route").forEach { (route, label) ->
                    CoachFilterChip(
                        selected = routeView == route,
                        onClick = { choose(route) },
                        label = { Text(label) },
                        modifier =
                            Modifier.fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag(if (route) "live-route-tab" else "live-statistics-tab"),
                    )
                }
            }
        } else {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !routeView,
                    onClick = { choose(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier =
                        Modifier.weight(1f).heightIn(min = 48.dp).testTag("live-statistics-tab"),
                ) {
                    Text("Statistics")
                }
                SegmentedButton(
                    selected = routeView,
                    onClick = { choose(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("live-route-tab"),
                ) {
                    Text("Route")
                }
            }
        }
    }
}

/** Distance, elapsed time and pace in one compact strip beneath the route. */
@Composable
private fun LiveCompactMetrics(
    distance: String,
    elapsed: String,
    pace: String,
    largeText: Boolean,
) {
    LiveSecondaryMetrics(
        listOf(
            LiveFigure(Glyph.RUN, "Distance", distance),
            LiveFigure(Glyph.TIMER, "Elapsed time", elapsed),
            LiveFigure(Glyph.GAUGE, "Current pace", pace),
        ),
        largeText,
    )
}

internal class LiveFigure(val glyph: Glyph, val label: String, val value: String)

/** Supporting figures in one divided strip, stacked with enlarged text. */
@Composable
internal fun LiveSecondaryMetrics(figures: List<LiveFigure>, largeText: Boolean) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colours.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val cell: @Composable (LiveFigure, Modifier) -> Unit = { f, m ->
            Column(
                m.padding(vertical = CoachSpace.Card).semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.clearAndSetSemantics {}) {
                        GlyphIcon(
                            f.glyph,
                            if (f.glyph == Glyph.HEART) colours.error else colours.onSurfaceVariant,
                            16.dp,
                        )
                    }
                    Text(
                        f.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colours.onSurfaceVariant,
                        maxLines = if (largeText) 3 else 2,
                    )
                }
                Text(
                    figure(f.value, 0.7f, colours.onSurfaceVariant),
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                )
            }
        }
        if (largeText)
            Column(Modifier.padding(horizontal = CoachSpace.Inset)) {
                figures.forEachIndexed { i, f ->
                    if (i > 0) HorizontalDivider()
                    cell(f, Modifier.fillMaxWidth())
                }
            }
        else
            Row(
                Modifier.fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = CoachSpace.Inset)
            ) {
                figures.forEachIndexed { i, f ->
                    if (i > 0) VerticalDivider(Modifier.padding(horizontal = CoachSpace.Related))
                    cell(f, Modifier.weight(1f))
                }
            }
    }
}

@Composable
private fun LiveStepsFinished() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(CoachSpace.Inset),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.clearAndSetSemantics {}) {
                GlyphIcon(Glyph.CHECK, MaterialTheme.colorScheme.onPrimaryContainer, 24.dp)
            }
            Text("Workout steps finished", style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** "4:42", or "1:02:05" from an hour: whole seconds left, never negative (UX26-010). */
internal fun countdownClock(millis: Long): String {
    val seconds = millis.coerceAtLeast(0) / 1000
    val tail = (seconds % 60).toString().padStart(2, '0')
    return if (seconds < 3600) "${seconds / 60}:$tail"
    else "${seconds / 3600}:${(seconds / 60 % 60).toString().padStart(2, '0')}:$tail"
}

/** The structured-workout step in focus: what it is, what remains, the target and what follows. */
@Composable
private fun LiveWorkoutStep(
    w: WorkoutExecutionEngine.State,
    imperial: Boolean,
    formatDecimal: (Double) -> String,
    formatPace: (Double) -> String,
) {
    val step = w.current() ?: return
    val colours = MaterialTheme.colorScheme
    val metres = step.metres()
    val metresRemaining = w.metresRemaining()
    val millis = step.millis()
    val millisRemaining = w.millisRemaining()
    val progress =
        when {
            metres != null && metresRemaining != null -> 1.0 - metresRemaining / metres
            millis != null && millisRemaining != null -> 1.0 - millisRemaining.toDouble() / millis
            else -> null
        }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colours.surfaceContainerHigh,
        border = BorderStroke(1.dp, colours.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("live-workout-progress"),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Step ${w.index()+1} of ${w.total()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colours.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    step.kind().name.lowercase().replace('_', ' ').replaceFirstChar {
                        it.uppercase()
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                w.metresRemaining()?.let {
                    if (imperial) "${formatDecimal(it/1609.344)} mi remaining"
                    else "${it.toInt()} m remaining"
                }
                    ?: w.millisRemaining()?.let { "${countdownClock(it)} remaining" }
                    ?: "Continue by effort",
                style =
                    MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
            )
            progress?.let {
                LinearProgressIndicator(
                    progress = { it.coerceIn(0.0, 1.0).toFloat() },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = colours.primary,
                    trackColor = colours.primary.copy(alpha = .16f),
                    drawStopIndicator = {},
                )
            }
            val fast = step.fastPace()
            val slow = step.slowPace()
            if (fast != null && slow != null)
                Text(
                    "Target ${formatPace(fast*if(imperial)1.609344 else 1.0)}–${formatPace(slow*if(imperial)1.609344 else 1.0)}/${if(imperial)"mi"else"km"}",
                    style = MaterialTheme.typography.titleSmall,
                )
            else
                step.rpe()?.let {
                    Text(
                        "Aim for a ${org.racedaydreams.domain.presentation.StrengthPrescriptionText.effortDescription(it)} effort. Use how hard running feels to guide you.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            w.next()?.let {
                Text(
                    "Then · ${it.label()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colours.onSurfaceVariant,
                )
            }
        }
    }
}

/** Pause or resume and finish: large, pinned and distinct, with icons as well as words. */
@Composable
private fun LiveControls(
    paused: Boolean,
    largeText: Boolean,
    send: (String) -> Unit,
    finish: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val height = Modifier.heightIn(min = 64.dp)
    val content: @Composable RowScope.(Glyph, String, Color) -> Unit = { glyph, label, tint ->
        Box(Modifier.clearAndSetSemantics {}) { GlyphIcon(glyph, tint, 22.dp) }
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = if (largeText) 2 else 1,
            softWrap = largeText,
        )
    }
    val padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    val colours = MaterialTheme.colorScheme
    // Pause and Resume are always the primary, filled action; Finish & save is a distinct
    // outlined action that still asks for confirmation before saving.
    val pauseButton: @Composable (Modifier) -> Unit = { m ->
        Button(
            onClick = { send(if (paused) "RESUME" else "PAUSE") },
            shape = shape,
            contentPadding = padding,
            modifier = m.then(height),
        ) {
            if (paused) content(Glyph.PLAY, "Resume", colours.onPrimary)
            else content(Glyph.PAUSE, "Pause", colours.onPrimary)
        }
    }
    val finishButton: @Composable (Modifier) -> Unit = { m ->
        OutlinedButton(
            onClick = finish,
            shape = shape,
            contentPadding = padding,
            border = BorderStroke(1.5.dp, colours.outline),
            modifier = m.then(height),
        ) {
            content(Glyph.STOP, "Finish & save", colours.onSurface)
        }
    }
    if (largeText)
        Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            pauseButton(Modifier.fillMaxWidth())
            finishButton(Modifier.fillMaxWidth())
        }
    else
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pauseButton(Modifier.weight(1f))
            finishButton(Modifier.weight(1f))
        }
}
