package org.racedaydreams.coach.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.*

/** What the shared screens need from the phone. */
class HealthScreenActions(
    /** "Health Connect" or "Apple Health". */
    val provider: String,
    /** Apple never tells an app that reading was refused. */
    val hidesRefusal: Boolean,
    val measures: List<HealthMeasure>,
    /** Opens the system's own request for exactly these measures. */
    val connect: (Set<HealthMeasure>) -> Unit,
    /** Where access is turned off again; null when the app cannot open it. */
    val manage: (() -> Unit)?,
    val refresh: () -> Unit,
    val readAgain: () -> Unit,
    val forgetTurnedOff: () -> Unit,
    /** Date and time of the last update. */
    val moment: (Instant) -> String,
    val zone: LocalZone,
    /** Null where nothing can be added to the health app. */
    val export: HealthExportActions? = null,
    /** 0.42: gym workouts recorded by a watch or another app. */
    val gym: GymImportActions? = null,
)

private enum class HealthGroup(
    val title: String,
    val glyph: Glyph,
    val hue: ChartHue,
    val measures: List<HealthMeasure>,
) {
    SLEEP("Sleep", Glyph.CALENDAR, ChartHue.VIOLET, listOf(HealthMeasure.SLEEP_MINUTES)),
    HEART(
        "Heart and fitness",
        Glyph.HEART,
        ChartHue.CORAL,
        listOf(
            HealthMeasure.RESTING_HR,
            HealthMeasure.HRV_RMSSD,
            HealthMeasure.HRV_SDNN,
            HealthMeasure.VO2_MAX,
        ),
    ),
    ACTIVITY(
        "Daily activity",
        Glyph.VOLUME,
        ChartHue.BLUE,
        listOf(HealthMeasure.STEPS, HealthMeasure.EXERCISE_MINUTES, HealthMeasure.ACTIVE_ENERGY),
    ),
    BODY(
        "Body",
        Glyph.BODY,
        ChartHue.TEAL,
        listOf(HealthMeasure.BODY_FAT, HealthMeasure.LEAN_MASS),
    );

    companion object {
        fun of(measure: HealthMeasure) = entries.first { measure in it.measures }
    }
}

private const val CONTEXT_NOTE =
    "These readings describe patterns from your devices. They are not medical advice, and they never change your plan by themselves."

/** Progress > Health and recovery: only measures that have readings, each opening its own page. */
@Composable
fun SharedHealthOverview(
    coach: CoachUiState,
    presentation: HomePresentation,
    state: HealthSignalsState,
    actions: HealthScreenActions,
    openMeasure: (HealthMeasure) -> Unit,
    openWeight: () -> Unit,
) = CoachPage {
    val today = state.today ?: presentation.currentDate()
    val text = HealthText(coach.massUnit, presentation.decimal)
    CompactScreenHeader(Discipline.RECOVERY, Glyph.HEART, "Progress", "Health and recovery")
    if (!state.loaded) {
        AnalyticsLoading("Reading your saved health readings…")
        return@CoachPage
    }
    var periodName by rememberSaveable { mutableStateOf(Period.FOUR_WEEKS.name) }
    val period = Period.valueOf(periodName)
    val summaries =
        remember(state.readings, today, period) {
            HealthMeasure.entries
                .mapNotNull { HealthAnalytics.summary(state.readings, it, today, period) }
                .associateBy { it.measure }
        }
    val weight = remember(coach.weights, today, period) { weightTile(coach, text, today, period) }
    if (summaries.isEmpty() && weight == null)
        ProgressEmptyState(
            Glyph.HEART,
            if (state.connected.isEmpty()) "No health readings yet" else "Nothing recorded yet",
            when {
                !state.available -> "${actions.provider} is not available on this phone."
                state.connected.isEmpty() ->
                    "Choose what ${actions.provider} may share. Everything is optional."
                else -> "Your readings will appear after your watch or phone records them."
            },
            "Sleep, resting heart rate, fitness and daily activity will appear here, compared only with your own past.",
        )
    else {
        PeriodSelector(period, Discipline.PROGRESS) { periodName = it.name }
        WorthNoticing(summaries.values.toList(), text)
        for (group in HealthGroup.entries) {
            val own = group.measures.mapNotNull { summaries[it] }
            val tiles =
                own.map { tile(it, text, period) { openMeasure(it.measure) } } +
                    listOfNotNull(
                        weight
                            ?.takeIf { group == HealthGroup.BODY }
                            ?.let { Kpi("Body weight", it.first, it.second, openWeight) }
                    )
            if (tiles.isEmpty()) continue
            SectionLabel(group.title, group.glyph, group.hue, period.label)
            KpiGrid(tiles)
        }
    }
    HealthAccessPanel(state, actions)
    actions.gym?.let {
        GymImportPanel(
            it,
            actions.provider,
            actions.hidesRefusal,
            actions.manage,
            actions.moment,
            presentation.friendlyDate,
        )
    }
    actions.export?.let { HealthExportPanel(actions.provider, it) }
    QuietNote(CONTEXT_NOTE)
}

/** Lasting differences only, in plain words; silent when there are none. */
@Composable
private fun WorthNoticing(summaries: List<HealthAnalytics.Summary>, text: HealthText) {
    val notable =
        summaries.filter {
            it.standing == PersonalRange.Standing.ABOVE ||
                it.standing == PersonalRange.Standing.BELOW
        }
    if (notable.isEmpty()) return
    Panel(Modifier.testTag("health-noticing")) {
        Text(
            "Different from your usual this week",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        for (summary in notable) Text(
            "${summary.measure.label}: ${text.value(summary.measure, requireNotNull(summary.recent))}, usually ${text.value(summary.measure, requireNotNull(summary.range).centre)}"
        )
        Text(
            "Many ordinary things cause this. How you feel matters more than any of these numbers.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun tile(
    summary: HealthAnalytics.Summary,
    text: HealthText,
    period: Period,
    open: () -> Unit,
): Kpi {
    val typical = summary.typical
    val earlier = summary.earlier
    return Kpi(
        if (summary.measure == HealthMeasure.SLEEP_MINUTES) "Time asleep"
        else summary.measure.label,
        typical?.let { text.value(summary.measure, it) } ?: "None recorded",
        if (typical == null) "Latest ${text.value(summary.measure, summary.latest.value)}"
        else "${if (summary.average) "Average" else "Middle value"} · ${text.coverage(summary)}",
        open,
        if (typical != null && earlier != null) percentComparison(typical, earlier, period)
        else null,
    )
}

private fun weightTile(
    coach: CoachUiState,
    text: HealthText,
    today: LocalDate,
    period: Period,
): Pair<String, String>? {
    val window = DashboardAnalytics.window(period, today)
    val rows = coach.weights.map { CalendarDates.atOffset(it.at(), it.offset()) to it }
    val latest = rows.maxByOrNull { (_, row) -> row.at() }?.second ?: return null
    val inside = rows.filter { (date, _) -> window.contains(date) }.map { it.second }
    val middle = PersonalRange.median(inside.map { it.kilograms() })
    return if (middle == null) text.mass(latest.kilograms()) to "Latest reading"
    else
        text.mass(middle) to
            "Middle value · ${inside.size} ${if (inside.size == 1) "reading" else "readings"}"
}

/** What is shared, when it was last read, and how to change it. */
@Composable
fun HealthAccessPanel(state: HealthSignalsState, actions: HealthScreenActions) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    val connected = actions.measures.filter { it in state.connected }
    ExpressiveSection("Your health sources", Glyph.SETTINGS, ChartHue.TEAL) {
        if (!state.available) {
            Text("${actions.provider} is not available on this phone. Everything else still works.")
            return@ExpressiveSection
        }
        val last = state.imports.values.mapNotNull { it.lastSuccess }.maxByOrNull { it }
        Text(
            when {
                state.busy -> "Reading from ${actions.provider}…"
                connected.isEmpty() -> "Nothing is shared with this app."
                last == null -> "Not updated yet."
                else -> "Last updated ${actions.moment(last)}."
            },
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        val failed = connected.filter { state.imports[it]?.outcome == HealthImportOutcome.FAILED }
        if (failed.isNotEmpty())
            Text(
                "Could not update ${failed.joinToString { it.label.lowercase() }}. Saved readings are kept, and the app will try again."
            )
        if (choosing)
            HealthChoices(state, actions) { chosen ->
                choosing = false
                actions.connect(chosen)
            }
        else
            Button(
                { choosing = true },
                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("health-choose"),
                enabled = !state.busy,
            ) {
                Text("Choose what to share")
            }
        if (connected.isNotEmpty()) {
            OutlinedButton(
                actions.refresh,
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = !state.busy,
            ) {
                Text("Update now")
            }
            TextButton({ details = !details }, Modifier.heightIn(min = 48.dp)) {
                Text(if (details) "Hide details" else "Show each measure")
            }
        }
        if (details) {
            for (measure in actions.measures) Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(measure.label, Modifier.weight(1f))
                Text(
                    HealthText.status(measure, state, actions.hidesRefusal),
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(actions.readAgain, Modifier.heightIn(min = 48.dp), enabled = !state.busy) {
                Text("Read everything again")
            }
        }
        actions.manage?.let {
            TextButton(it, Modifier.heightIn(min = 48.dp)) { Text("Open ${actions.provider}") }
        }
        val saved = state.readings.map { it.measure }.toSet() - state.connected
        if (saved.isNotEmpty())
            TextButton(
                actions.forgetTurnedOff,
                Modifier.heightIn(min = 48.dp),
                enabled = !state.busy,
            ) {
                Text("Delete saved readings for measures that are off")
            }
        WhyDetails(
            "Readings are copied to this phone and stay here. They are not sent anywhere, not written to diagnostics and not included in backups; after a restore the app reads them again. " +
                if (actions.hidesRefusal)
                    "Apple does not tell apps when access is refused, so a refused measure looks the same as one with no readings."
                else "You can turn any measure off in ${actions.provider} at any time.",
            "Your privacy",
        )
    }
}

@Composable
private fun HealthChoices(
    state: HealthSignalsState,
    actions: HealthScreenActions,
    confirm: (Set<HealthMeasure>) -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(state.connected.map { it.name }) }
    Text("Choose any. The app works without them.")
    for (measure in actions.measures) {
        if (state.access[measure] == HealthAccess.UNSUPPORTED) continue
        val on = measure.name in chosen
        // On Android only the system can turn a measure off again.
        val fixed = !actions.hidesRefusal && measure in state.connected
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                on,
                enabled = !fixed,
                role = Role.Checkbox,
            ) {
                chosen = if (it) chosen + measure.name else chosen - measure.name
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(on, null, enabled = !fixed)
            Column(Modifier.weight(1f)) {
                Text(measure.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (fixed) "Already shared" else measure.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Button(
        { confirm(chosen.map(HealthMeasure::valueOf).toSet()) },
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("health-choices-continue"),
        enabled = chosen.isNotEmpty() || actions.hidesRefusal,
    ) {
        Text("Continue")
    }
}

/** One measure over time, with its source, method and coverage. */
@Composable
fun SharedHealthMeasureScreen(
    measure: HealthMeasure,
    coach: CoachUiState,
    presentation: HomePresentation,
    state: HealthSignalsState,
    actions: HealthScreenActions,
) = CoachPage {
    val today = state.today ?: presentation.currentDate()
    val text = HealthText(coach.massUnit, presentation.decimal)
    val group = HealthGroup.of(measure)
    CompactScreenHeader(
        Discipline.RECOVERY,
        group.glyph,
        "Health and recovery",
        if (measure == HealthMeasure.SLEEP_MINUTES) "Sleep" else measure.label,
    )
    if (!state.loaded) {
        AnalyticsLoading("Reading your saved health readings…")
        return@CoachPage
    }
    var periodName by rememberSaveable { mutableStateOf(Period.FOUR_WEEKS.name) }
    val period = Period.valueOf(periodName)
    val summary =
        remember(state.readings, measure, today, period) {
            HealthAnalytics.summary(state.readings, measure, today, period)
        }
    if (summary == null) {
        ProgressEmptyState(
            group.glyph,
            "No readings",
            "Nothing is saved for this measure.",
            "Turn it on under Health and recovery to see it here.",
        )
        return@CoachPage
    }
    val format = { value: Double -> text.value(measure, value) }
    PeriodSelector(period, Discipline.PROGRESS) { periodName = it.name }
    val typical = summary.typical
    val earlier = summary.earlier
    PeriodHeadline(
        "${if (summary.average) "Daily average" else "Middle value"} · ${period.label}",
        typical?.let(format) ?: "None recorded",
        "${text.coverage(summary)} · latest ${format(summary.latest.value)} on ${presentation.shortDate(summary.latest.date)}",
        if (typical != null && earlier != null) percentComparison(typical, earlier, period)
        else null,
        periodRange(
            summary.window,
            if (earlier != null) DashboardAnalytics.previousWindow(period, today) else null,
            presentation.shortDate,
        ),
        "health-headline",
    )
    ExpressiveSection(
        "Over time",
        group.glyph,
        group.hue,
        when {
            !summary.weekly -> "Each day"
            summary.average -> "Average for each week"
            else -> "Middle value for each week"
        },
    ) {
        HealthTrendChart(
            summary,
            group.hue,
            format,
            presentation.friendlyDate,
            presentation.shortDate,
        )
    }
    if (measure == HealthMeasure.SLEEP_MINUTES) SleepDetail(state, summary, actions, presentation)
    ExpressiveSection("Compared with your usual", Glyph.TREND, group.hue) {
        Text(HealthText.standing(summary), style = MaterialTheme.typography.titleMedium)
        val range = summary.range
        val recent = summary.recent
        if (range != null && recent != null && !summary.sourceChanged)
            Text(
                "Last 7 days: ${format(recent)}. Your usual: ${format(range.low.coerceAtLeast(0.0))} to ${format(range.high)}."
            )
        WhyDetails(
            "The app takes the middle value of the last 7 days and compares it with the 28 days before. It needs at least 4 recent and 14 earlier days from one source. Single odd readings have little effect. You are never compared with other people.",
            "How this is worked out",
        )
    }
    ExpressiveSection("About this measure", Glyph.NOTES, group.hue) {
        Text(HealthText.about(measure))
        Text(
            listOfNotNull(
                    "Source: ${HealthText.source(summary.source)}",
                    summary.latest.reading.device?.let { "Device: $it" },
                    "Last read: ${actions.moment(summary.lastImported)}",
                    if (summary.otherSources > 0)
                        "Readings from ${summary.otherSources} other ${if (summary.otherSources == 1) "source" else "sources"} are kept but not mixed in."
                    else null,
                )
                .joinToString("\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    QuietNote(CONTEXT_NOTE)
}

@Composable
private fun SleepDetail(
    state: HealthSignalsState,
    summary: HealthAnalytics.Summary,
    actions: HealthScreenActions,
    presentation: HomePresentation,
) {
    val sleep =
        remember(state.readings, summary, actions.zone) {
            HealthAnalytics.sleep(state.readings, summary.source, summary.window, actions.zone)
        }
    val night = summary.latest.reading
    fun time(at: Instant): String {
        val offset = night.offsetSeconds ?: actions.zone.offsetAt(at).getTotalSeconds()
        return HealthText.clock(((at.getEpochSecond() + offset).mod(86_400L) / 60).toInt())
    }
    KpiGrid(
        listOf(
            Kpi(
                if (summary.latest.date == state.today) "Last night" else "Latest night",
                HealthText.duration(night.value),
                "${presentation.shortDate(night.date)} · ${time(night.start)}–${time(night.end)}",
            ),
            Kpi(
                "Timing",
                sleep.timingMinutes?.let { "± ${HealthText.duration(it)}" } ?: "Not enough nights",
                if (sleep.usualStart != null && sleep.usualEnd != null)
                    "Usually ${HealthText.clock(requireNotNull(sleep.usualStart))}–${HealthText.clock(requireNotNull(sleep.usualEnd))}"
                else "Needs 4 nights in this period",
            ),
        )
    )
    val stages = sleep.stages ?: return
    ExpressiveSection(
        "Sleep stages",
        Glyph.VOLUME,
        ChartHue.VIOLET,
        "Estimated by your device · average of ${sleep.stagedNights} ${if (sleep.stagedNights == 1) "night" else "nights"}",
    ) {
        val tones = chartAccent(ChartHue.VIOLET)
        val rows =
            listOf(
                    Triple("Deep", stages.deep, tones.strong),
                    Triple("REM", stages.rem, tones.strong.copy(alpha = 0.72f)),
                    Triple("Light", stages.light, tones.soft.copy(alpha = 0.6f)),
                    Triple("Asleep, stage unknown", stages.asleep, tones.soft.copy(alpha = 0.35f)),
                )
                .filter { it.second >= 0.5 }
        Row(
            Modifier.fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for ((_, minutes, colour) in rows) Box(
                Modifier.weight(minutes.toFloat()).fillMaxHeight().background(colour)
            )
        }
        val total = rows.sumOf { it.second }
        for ((label, minutes, colour) in rows) Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(colour))
            Text(label, Modifier.weight(1f))
            Text(
                "${HealthText.duration(minutes)} · ${kotlin.math.round(minutes * 100 / total).toInt()}%"
            )
        }
        if (stages.awake >= 0.5)
            Text("Awake during the night: ${HealthText.duration(stages.awake)}")
    }
}
