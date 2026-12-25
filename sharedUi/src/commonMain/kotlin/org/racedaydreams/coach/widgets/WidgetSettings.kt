package org.racedaydreams.coach.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.racedaydreams.coach.*
import org.racedaydreams.domain.RaceDistance

/** What the platform is asked to draw. It uses the widget's real views, never a second drawing. */
data class WidgetPreview(
    val snapshot: WidgetSnapshot,
    val day: WidgetSnapshot.Day,
    val setup: WidgetSetup,
    val size: WidgetSize,
    /** The page the person is looking at; null lets the setup decide. */
    val page: WidgetPage?,
)

/** Everything one editor can change; [keep] is only for a widget already on the home screen. */
data class WidgetEdit(val setup: WidgetSetup, val name: String = "", val keep: WidgetPage? = null)

@Composable
fun WidgetPreviewFrame(content: @Composable () -> Unit) {
    // A calm stand-in for a home-screen picture, the same in light and dark.
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF8FA3BF))
            .padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

/**
 * One setup. The preview changes at once; the home screen changes only with Save. [named] shows the
 * name field of an iPhone setup, [placed] the choices that belong to one widget.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetSetupEditor(
    initial: WidgetEdit,
    snapshot: WidgetSnapshot,
    today: Long,
    size: WidgetSize,
    preview: @Composable (WidgetPreview) -> Unit,
    onSave: (WidgetEdit) -> Unit,
    onCancel: () -> Unit,
    named: Boolean = false,
    placed: Boolean = false,
    /** Only what the platform can do: iPhone arrows need iOS 17. */
    arrows: Boolean = true,
    onUseStandard: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    var stored by rememberSaveable { mutableStateOf(initial.setup.encode().toString()) }
    val setup = remember(stored) { WidgetSetup.decode(Json.parseToJsonElement(stored).jsonObject) }
    // Kept apart from the saved form, which would turn an unfinished choice into Fixed.
    var mode by rememberSaveable { mutableStateOf(initial.setup.mode) }
    var pages by rememberSaveable {
        mutableStateOf(initial.setup.pages.joinToString(",") { it.name })
    }
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var keep by rememberSaveable { mutableStateOf(initial.keep) }
    var shownSize by rememberSaveable { mutableStateOf(size) }
    var example by rememberSaveable { mutableStateOf(WidgetExample.TODAY) }
    val chosen = pages.split(',').mapNotNull { n -> WidgetPage.entries.find { it.name == n } }
    val current =
        setup.copy(mode = mode, pages = if (mode == WidgetMode.FIXED) chosen.take(1) else chosen)
    val racesAhead = snapshot.races.filter { it.date >= today }
    val problem =
        if (named && name.isBlank()) "Name this setup."
        else current.problem(racesAhead.mapTo(mutableSetOf()) { it.id })
    fun change(next: WidgetSetup) {
        stored = next.encode().toString()
    }

    val drawable =
        if (current.pages.isEmpty()) current.copy(pages = initial.setup.pages) else current
    val (exampleSnapshot, day) =
        remember(snapshot, today, example) { example.apply(snapshot, today) }
    WidgetPreviewFrame {
        preview(WidgetPreview(exampleSnapshot, day, drawable, shownSize, keep))
        val reason =
            WidgetRules.show(
                    exampleSnapshot,
                    day,
                    drawable,
                    shownSize != WidgetSize.SMALL,
                    0,
                    12 * 60,
                    pinned = keep,
                )
                .reason
        val words =
            listOf(
                    if (example == WidgetExample.TODAY) "" else "Example, not your training.",
                    if (mode == WidgetMode.SMART || keep != null) reason else "",
                )
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        if (words.isNotEmpty())
            Text(
                words,
                Modifier.clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color(0xFF1D1D33),
                style = MaterialTheme.typography.bodyMedium,
            )
    }
    Choices(WidgetSize.entries, shownSize, { it.label }, "Preview size") { shownSize = it }
    Label("Try it with")
    Choices(WidgetExample.entries, example, { it.label }, "Try it with") { example = it }

    if (named)
        OutlinedTextField(
            name,
            { name = it.take(WidgetSetups.MAX_NAME) },
            Modifier.fillMaxWidth().testTag("widget-setup-name"),
            label = { Text("Name") },
            supportingText = { Text("Pick it by this name when you edit the widget.") },
            singleLine = true,
        )

    Section("What decides the page") {
        Choices(WidgetMode.entries, mode, { it.label }, "What decides the page") {
            mode = it
            if (it == WidgetMode.FIXED) keep = null
        }
        Hint(mode.explanation)
        if (mode == WidgetMode.ROTATING) {
            Label("Change about every")
            Choices(WidgetSetup.INTERVALS, setup.minutes, ::intervalText, "Change about every") {
                change(setup.copy(minutes = it))
            }
            Hint("Your phone may delay a change to save battery.")
        }
    }

    Section(if (mode == WidgetMode.FIXED) "Page" else "Pages") {
        if (problem != null)
            Text(
                problem,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
            )
        fun note(page: WidgetPage) =
            when (page) {
                WidgetPage.DAY -> "Every session today, or what comes next"
                WidgetPage.WEEK_PLAN -> "Medium and large only"
                WidgetPage.RACE -> if (racesAhead.isEmpty()) "Hidden until you add a race" else null
                else -> null
            }
        val hyrox = racesAhead.any { it.distance == RaceDistance.HYROX.label() }
        val offered = WidgetPage.entries.filter { !it.hyrox || hyrox || it in chosen }
        if (mode == WidgetMode.FIXED)
            offered.forEach { page ->
                Option(page.label, note(page), chosen.firstOrNull() == page) { pages = page.name }
            }
        else {
            val rows = chosen + (offered - chosen.toSet())
            rows.forEach { page ->
                val at = chosen.indexOf(page)
                fun move(by: Int) {
                    val next = chosen.toMutableList()
                    next.removeAt(at)
                    next.add(at + by, page)
                    pages = next.joinToString(",") { it.name }
                }
                PageRow(
                    page,
                    note(page),
                    at,
                    chosen.size,
                    onToggle = { on ->
                        val next = if (on) chosen + page else chosen - page
                        pages = next.joinToString(",") { it.name }
                        if (keep == page && !on) keep = null
                    },
                    onMove = ::move,
                )
            }
            Hint("Pages with nothing to show are skipped.")
        }
    }

    Section("Style") {
        Choices(WidgetStyle.entries, setup.style, { it.label }, "Style") {
            change(setup.copy(style = it))
        }
        Hint(
            when (setup.style) {
                WidgetStyle.STRIDE -> "Full colour, with the number as the picture."
                WidgetStyle.CLEAR -> "A quiet background with one main message."
                WidgetStyle.AGENDA -> "A dated page of what is due and done."
            }
        )
    }
    Section("Look") {
        Label("Colours")
        Choices(
            listOf(false, true),
            setup.appColours,
            { if (it) "My app colours" else "By sport" },
            "Colours",
        ) {
            change(setup.copy(appColours = it))
        }
        Label("Light or dark")
        Choices(WidgetAppearance.entries, setup.appearance, { it.label }, "Light or dark") {
            change(setup.copy(appearance = it))
        }
        Label("Detail")
        Choices(listOf(false, true), setup.simple, { if (it) "Simple" else "Detailed" }, "Detail") {
            change(setup.copy(simple = it))
        }
    }
    if (mode != WidgetMode.FIXED)
        Section("Changing pages") {
            if (arrows) {
                Toggle("Show arrows", "A page you choose stays for 2 hours", setup.arrows) {
                    change(setup.copy(arrows = it))
                }
                if (setup.arrows)
                    Toggle("Show page marks", "Which page you are on", setup.marks) {
                        change(setup.copy(marks = it))
                    }
            } else Hint("Arrows on the widget need iOS 17 or later.")
            if (placed) {
                Toggle("Keep showing one page", "Pauses automatic changes", keep != null) {
                    keep = if (it) chosen.firstOrNull() else null
                }
                if (keep != null)
                    chosen.forEach { page ->
                        Option(page.label, null, keep == page) { keep = page }
                    }
            }
        }
    if (WidgetPage.RACE in current.pages)
        Section("Race") {
            Label("Count down to")
            WidgetRaceChoice.entries.forEach { option ->
                val race =
                    when (option) {
                        WidgetRaceChoice.NEXT -> racesAhead.firstOrNull()
                        WidgetRaceChoice.MAIN ->
                            racesAhead.find { race ->
                                race.id == snapshot.days.firstOrNull { it.date == today }?.mainRace
                            }
                        WidgetRaceChoice.ONE -> null
                    }
                Option(
                    option.label,
                    race?.let { "${it.name} · ${it.dateText}" }
                        ?: if (option == WidgetRaceChoice.ONE) "Stays with the race you pick"
                        else "No race ahead",
                    setup.race == option,
                ) {
                    change(
                        setup.copy(
                            race = option,
                            raceId = setup.raceId.takeIf { option == WidgetRaceChoice.ONE },
                        )
                    )
                }
            }
            if (setup.race == WidgetRaceChoice.ONE) {
                Label("Your races ahead")
                racesAhead.forEach { race ->
                    Option(
                        race.name,
                        "${race.priority} · ${race.dateText}",
                        setup.raceId == race.id,
                    ) {
                        change(setup.copy(raceId = race.id))
                    }
                }
                Hint("Finished and cancelled races are not listed.")
            }
        }

    if (onUseStandard != null || onDelete != null)
        ActionGroup(null) {
            onUseStandard?.let {
                ActionRow(
                    "Use the standard setup",
                    "Clears this widget's own choices",
                    onClick = it,
                )
            }
            onDelete?.let {
                ActionRow(
                    "Delete this setup",
                    "Widgets using it go back to the standard setup",
                    onClick = it,
                )
            }
        }
    if (problem != null) Hint("Save is off: $problem")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onCancel, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Cancel") }
        Button(
            { onSave(WidgetEdit(current, name.trim(), keep)) },
            Modifier.weight(1f).heightIn(min = 52.dp).testTag("widget-save"),
            enabled = problem == null,
        ) {
            Text("Save")
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Panel {
    Text(
        title,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
    content()
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.titleSmall)

@Composable
private fun Hint(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    group: String,
    onSelect: (T) -> Unit,
) {
    FlowRow(
        Modifier.semantics { contentDescription = group },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                modifier = Modifier.heightIn(min = 48.dp),
                leadingIcon =
                    if (option == selected) {
                        { GlyphIcon(Glyph.CHECK, LocalContentColor.current, 18.dp) }
                    } else null,
            )
        }
    }
}

@Composable
private fun Option(title: String, note: String?, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected, null)
        Column {
            Text(title)
            if (note != null) Hint(note)
        }
    }
}

@Composable
private fun Toggle(title: String, note: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Hint(note)
        }
        Switch(on, null)
    }
}

@Composable
private fun PageRow(
    page: WidgetPage,
    note: String?,
    at: Int,
    count: Int,
    onToggle: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .toggleable(at >= 0, role = Role.Checkbox, onValueChange = onToggle)
                .testTag("widget-page-${page.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(at >= 0, null)
            Column {
                Text(page.label)
                if (note != null) Hint(note)
            }
        }
        if (at >= 0) {
            IconButton(
                { onMove(-1) },
                Modifier.size(48.dp).semantics {
                    contentDescription = "Move ${page.label} earlier"
                },
                enabled = at > 0,
            ) {
                GlyphIcon(Glyph.ARROW_UP, LocalContentColor.current, 20.dp)
            }
            IconButton(
                { onMove(1) },
                Modifier.size(48.dp).semantics { contentDescription = "Move ${page.label} later" },
                enabled = at < count - 1,
            ) {
                GlyphIcon(Glyph.ARROW_DOWN, LocalContentColor.current, 20.dp)
            }
        }
    }
}
