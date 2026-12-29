package org.racedaydreams.coach.strength

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.ClockKeyboard
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.GlyphIcon
import org.racedaydreams.coach.LocalHostProvidesNavigation
import org.racedaydreams.coach.activityNumberStyle
import org.racedaydreams.coach.rememberFieldValue
import org.racedaydreams.coach.shown
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

private typealias ActualSet = StrengthSession.SetEntry

enum class StrengthRowState(val label: String) {
    DRAFT("Draft"),
    SAVED("Saved"),
    PREVIOUS("Previous"),
}

/** One editable value in the inline entry row. [label] is the field's accessible name. */
class StrengthEntryCell(
    val label: String,
    val value: String,
    val onValue: (String) -> Unit,
    val keyboard: KeyboardType,
) {
    /** Marks this cell, and is read with it, while its text is not a number or a time like 1:30. */
    val problem: String?
        get() =
            "Enter a number."
                .takeIf {
                    value.isNotBlank() &&
                        EntryNumbers.decimal(value) == null &&
                        !Regex("""\d+(:[0-5]\d){1,2}""").matches(value.trim())
                }
}

/**
 * The set being entered, shown as a row of the same table. [replaces] is the index of the row being
 * edited, or null for a new set after the last row. [commitLabel] names the tick action ("Save
 * actual set", "Add set", "Update set").
 */
class StrengthSetEntry(
    val number: Int,
    val previous: String?,
    val load: StrengthEntryCell?,
    val amounts: List<StrengthEntryCell>,
    val commitLabel: String,
    val onCommit: () -> Unit,
    val enabled: Boolean,
    val canCommit: Boolean = enabled,
    val replaces: Int? = null,
    val modifier: Modifier = Modifier,
    /** 0.28 UX26-011: why the typed set cannot be saved, shown beside the entry. */
    val problem: String? = null,
)

private class SetColumns(val exercise: StrengthExercise, val mass: MassUnit, yards: Boolean) {
    private val perDirection = SetDetailsPolicy.distancePerDirection(exercise.id())
    private val yards = yards && !perDirection
    private val distanceUnit =
        if (perDirection) "m per direction" else if (this.yards) "yd" else "m"
    private val profile = exercise.measurement()
    private val perHand = exercise.id() == "farmers-carry" || exercise.id() == "suitcase-carry"
    /** Full label, used by screen readers and the stacked layout. */
    val loadLabel =
        if (!profile.usesLoad()) null
        else if (perHand) "Per hand (${MassText.symbol(mass)})"
        else "Load (${MassText.symbol(mass)})"
    /** Short column heading for the table. */
    val loadHeading =
        if (!profile.usesLoad()) null
        else if (perHand) "${MassText.symbol(mass)}/hand" else MassText.symbol(mass)
    val amountLabel =
        when {
            profile.usesDuration() -> "Time"
            profile.usesDistance() -> "Distance ($distanceUnit)"
            profile.usesCalories() -> "Machine calories"
            else -> "Reps"
        }
    val amountHeading =
        when {
            profile.usesDuration() -> "Time"
            profile.usesDistance() -> if (perDirection) "m/dir" else distanceUnit
            profile.usesCalories() -> "Cal"
            else -> "Reps"
        }

    fun load(set: ActualSet) = MassText.number(set.kilograms(), mass)

    fun amount(set: ActualSet): String {
        val seconds = set.durationSeconds()
        val metres = set.distanceMetres()
        return when {
            seconds != null -> StrengthPrescriptionText.duration(seconds)
            metres != null ->
                StrengthPrescriptionText.number(if (yards) metres / 0.9144 else metres)
            set.mainCalories() != null -> set.mainCalories().toString()
            else -> set.reps().toString()
        }
    }

    /** Compact previous performance on one line: "80 × 5", "× 12", "1:30" or "40 m". */
    fun compactPrevious(set: ActualSet): String {
        val amount =
            if (profile.usesReps()) set.reps().toString()
            else if (profile.usesDistance()) "${amount(set)} $distanceUnit"
            else if (profile.usesCalories()) "${amount(set)} cal" else amount(set)
        return if (loadLabel != null) "${load(set)} × $amount"
        else "× $amount".takeIf { profile.usesReps() } ?: amount
    }

    fun previous(set: ActualSet): String =
        listOfNotNull(
                MassText.label(set.kilograms(), mass).takeIf { loadLabel != null },
                if (profile.usesReps()) "${set.reps()} reps"
                else if (profile.usesDistance()) "${amount(set)} $distanceUnit"
                else if (profile.usesCalories()) "${amount(set)} cal" else amount(set),
            )
            .joinToString(" · ")
}

/** Compact previous-performance text for an entry row, in the table's own format. */
fun strengthCompactPrevious(
    exercise: StrengthExercise,
    mass: MassUnit,
    set: ActualSet,
    yards: Boolean = false,
): String = SetColumns(exercise, mass, yards).compactPrevious(set)

private val SetColumnWidth = 36.dp
private val TickColumnWidth = 44.dp

/**
 * The set-logging workspace: one table of set number, previous performance, load and the exercise's
 * own measurement, with a completion tick. Saved and draft rows are read-only cells; an optional
 * [entry] row is edited in place in the same grid. With enlarged text or a narrow screen each set
 * becomes a labelled stack so nothing clips.
 */
@Composable
fun StrengthSetTable(
    exercise: StrengthExercise,
    mass: MassUnit,
    sets: List<ActualSet>,
    state: StrengthRowState,
    modifier: Modifier = Modifier,
    previous: List<ActualSet> = emptyList(),
    yards: Boolean = false,
    editing: Int? = null,
    onEdit: ((Int) -> Unit)? = null,
    entry: StrengthSetEntry? = null,
    /** 0.31.1: new PBs and first benchmarks by set id. */
    badges: Map<String, SetBadge> = emptyMap(),
    actions: (@Composable (Int) -> Unit)? = null,
) {
    if (sets.isEmpty() && entry == null) return
    val columns = SetColumns(exercise, mass, yards)
    val previousWorking = previous.filterNot { it.warmUp() }
    val showPrevious = previousWorking.isNotEmpty() || entry?.previous != null
    val colours = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val table = maxWidth >= 280.dp && LocalDensity.current.fontScale < 1.5f
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colours.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (table)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp).clearAndSetSemantics {},
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ColumnHeading("Set", Modifier.width(SetColumnWidth), TextAlign.Center)
                        if (showPrevious) ColumnHeading("Previous", Modifier.weight(1.15f))
                        columns.loadHeading?.let {
                            ColumnHeading(it, Modifier.weight(1f), TextAlign.Center)
                        }
                        ColumnHeading(columns.amountHeading, Modifier.weight(1f), TextAlign.Center)
                        if (state != StrengthRowState.PREVIOUS || entry != null)
                            Spacer(Modifier.width(TickColumnWidth))
                        if (actions != null) Spacer(Modifier.width(CoachSpace.Touch))
                    }
                var workingIndex = 0
                sets.forEachIndexed { index, set ->
                    val prior =
                        if (set.warmUp()) null
                        else
                            previousWorking.getOrNull(workingIndex++)?.let(columns::compactPrevious)
                    if (entry != null && entry.replaces == index) {
                        EntryRow(entry, columns, showPrevious, table, actions != null)
                    } else {
                        SetRow(
                            index,
                            set,
                            prior,
                            columns,
                            state,
                            showPrevious,
                            table,
                            editing == index,
                            onEdit,
                            actions,
                        )
                        badges[set.id()]?.let {
                            SetBadgeText(it, Modifier.padding(start = 12.dp, bottom = 4.dp))
                        }
                    }
                }
                if (entry != null && entry.replaces == null)
                    EntryRow(entry, columns, showPrevious, table, actions != null)
            }
        }
    }
}

@Composable
private fun SetRow(
    index: Int,
    set: ActualSet,
    prior: String?,
    columns: SetColumns,
    state: StrengthRowState,
    showPrevious: Boolean,
    table: Boolean,
    editing: Boolean,
    onEdit: ((Int) -> Unit)?,
    actions: (@Composable (Int) -> Unit)?,
) {
    val colours = MaterialTheme.colorScheme
    val number = index + 1
    val stateLabel = if (editing) "Editing" else state.label
    val label = if (onEdit != null) "Edit set $number" else "Set $number"
    val effort =
        set.repetitionsInReserve()?.let { "RIR ${StrengthPrescriptionText.number(it)}" }
            ?: set.rpe()?.let { "RPE ${StrengthPrescriptionText.number(it)}" }
    // 0.24 Part 7D: drop set, setting and basis appear only on sets entered with them.
    val note =
        listOfNotNull(
                "Warm-up".takeIf { set.warmUp() },
                SetDetailsPolicy.extras(set, columns.exercise.id()),
                effort,
            )
            .joinToString(" · ")
    val load =
        columns.loadLabel?.let {
            columns.load(set) + SetDetailsPolicy.loadSuffix(set, columns.exercise.id())
        }
    val amount =
        columns.amount(set) + SetDetailsPolicy.countSuffix(set).takeIf { set.reps() > 0 }.orEmpty()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (editing) colours.secondaryContainer else colours.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val figure =
                Modifier.weight(1f)
                    .then(
                        if (onEdit != null) Modifier.clickable(role = Role.Button) { onEdit(index) }
                        else Modifier
                    )
                    .testTag("strength-set-${state.name.lowercase()}-$number")
                    .semantics(mergeDescendants = true) {
                        contentDescription = label
                        stateDescription = stateLabel
                    }
                    .heightIn(min = 52.dp)
            if (table)
                Row(
                    figure,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SetNumber(number, set.warmUp(), Modifier.width(SetColumnWidth))
                    if (showPrevious)
                        Column(Modifier.weight(1.15f)) {
                            Text(
                                prior ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colours.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                            if (note.isNotEmpty())
                                Text(
                                    note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colours.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                        }
                    load?.let { ValueCell(columns.loadLabel!!, it, Modifier.weight(1f)) }
                    ValueCell(columns.amountLabel, amount, Modifier.weight(1f))
                    if (!showPrevious && note.isNotEmpty())
                        Text(note, style = MaterialTheme.typography.labelSmall)
                }
            else
                Column(
                    figure.padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Set $number", style = activityNumberStyle())
                    prior?.let { Hint("Previous · $it") }
                    columns.loadLabel?.let { ValueCell(it, load!!, Modifier.fillMaxWidth(), true) }
                    ValueCell(columns.amountLabel, amount, Modifier.fillMaxWidth(), true)
                    if (note.isNotEmpty()) Hint(note)
                    Hint(stateLabel)
                }
            if (state != StrengthRowState.PREVIOUS)
                Box(Modifier.width(TickColumnWidth), contentAlignment = Alignment.Center) {
                    StateTick(state)
                }
            actions?.invoke(index)
        }
    }
}

/** The set being entered: number badge, previous, inline cells and the tick that commits it. */
@Composable
private fun EntryRow(
    entry: StrengthSetEntry,
    columns: SetColumns,
    showPrevious: Boolean,
    table: Boolean,
    hasActions: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EntryRowBody(entry, columns, showPrevious, table, hasActions)
        // 0.28 UX26-011: a value that cannot be saved is named next to the entry, announced to
        // screen readers, and marked with a warning symbol as well as colour.
        entry.problem?.let { problem ->
            Text(
                "⚠ $problem",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier.padding(horizontal = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("strength-set-entry-problem"),
            )
        }
    }
}

@Composable
private fun EntryRowBody(
    entry: StrengthSetEntry,
    columns: SetColumns,
    showPrevious: Boolean,
    table: Boolean,
    hasActions: Boolean,
) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colours.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, colours.primary),
        modifier = entry.modifier.fillMaxWidth().testTag("strength-set-entry"),
    ) {
        if (table)
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(SetColumnWidth), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = colours.primary,
                        contentColor = colours.onPrimary,
                    ) {
                        Text(
                            entry.number.toString(),
                            Modifier.size(28.dp).wrapContentHeight(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (showPrevious)
                    Text(
                        entry.previous ?: "—",
                        Modifier.weight(1.15f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colours.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                entry.load?.let { CellField(it, entry.enabled, Modifier.weight(1f)) }
                // Timed and distance exercises may record more than one measurement; share the
                // width.
                entry.amounts.forEach { CellField(it, entry.enabled, Modifier.weight(1f)) }
                Box(Modifier.width(TickColumnWidth), contentAlignment = Alignment.Center) {
                    CommitTick(entry)
                }
                if (hasActions) Spacer(Modifier.width(CoachSpace.Touch))
            }
        else
            Column(
                Modifier.fillMaxWidth().padding(CoachSpace.Card),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                Text("Set ${entry.number}", style = activityNumberStyle())
                entry.previous?.let { Hint("Previous · $it") }
                entry.load?.let {
                    StrengthEntryField(
                        it.label,
                        it.value,
                        it.onValue,
                        it.keyboard,
                        Modifier.fillMaxWidth(),
                        entry.enabled,
                    )
                }
                entry.amounts.forEach {
                    StrengthEntryField(
                        it.label,
                        it.value,
                        it.onValue,
                        it.keyboard,
                        Modifier.fillMaxWidth(),
                        entry.enabled,
                    )
                }
                Button(
                    onClick = entry.onCommit,
                    enabled = entry.canCommit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(entry.commitLabel)
                }
            }
    }
}

/** A compact centred input cell. Its accessible text is the full field label. */
@Composable
private fun CellField(cell: StrengthEntryCell, enabled: Boolean, modifier: Modifier) {
    val colours = MaterialTheme.colorScheme
    val hostNames = LocalHostProvidesNavigation.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = cell.value,
        onValueChange = cell.onValue,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = cell.keyboard),
        cursorBrush = SolidColor(colours.primary),
        textStyle =
            activityNumberStyle()
                .copy(
                    textAlign = TextAlign.Center,
                    color = if (enabled) colours.onSurface else colours.onSurfaceVariant,
                ),
        modifier =
            modifier
                .heightIn(min = CoachSpace.Touch)
                .onFocusChanged { focused = it.isFocused }
                .semantics {
                    cell.problem?.let { error(it) }
                    // iPhone names a field only from its description; without one VoiceOver reads
                    // the typed value alone, and nothing at all while the field is empty. On
                    // Android the field's own empty value hides a name given as text (ACC-05).
                    if (hostNames) {
                        contentDescription = cell.label
                        stateDescription = cell.value
                    } else {
                        contentDescription =
                            listOf(cell.label, cell.value)
                                .filter(String::isNotBlank)
                                .joinToString(" ")
                        text = AnnotatedString(cell.label)
                    }
                },
        decorationBox = { field ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colours.surfaceContainerHighest,
                border =
                    BorderStroke(
                        if (focused || cell.problem != null) 2.dp else 1.dp,
                        when {
                            cell.problem != null -> colours.error
                            focused -> colours.primary
                            else -> colours.outlineVariant
                        },
                    ),
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .heightIn(min = CoachSpace.Touch)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cell.value.isEmpty() && !focused)
                        Text(
                            "–",
                            Modifier.clearAndSetSemantics {},
                            style = activityNumberStyle(),
                            color = colours.onSurfaceVariant,
                        )
                    field()
                }
            }
        },
    )
}

/**
 * The entry row's tick: outlined until every value is entered, then filled. It stays tappable while
 * enabled so an incomplete set still gets its validation message.
 */
@Composable
private fun CommitTick(entry: StrengthSetEntry) {
    val colours = MaterialTheme.colorScheme
    val complete =
        (entry.load?.value?.isNotBlank() ?: true) && entry.amounts.all { it.value.isNotBlank() }
    val ready = entry.canCommit && complete
    val clickable = entry.canCommit
    Surface(
        onClick = entry.onCommit,
        enabled = clickable,
        shape = RoundedCornerShape(12.dp),
        color = if (ready) colours.primary else colours.surfaceContainerHighest,
        contentColor = if (ready) colours.onPrimary else colours.onSurfaceVariant,
        border = if (ready) null else BorderStroke(1.5.dp, colours.outline),
        modifier =
            Modifier.size(CoachSpace.Touch).clearAndSetSemantics {
                text = AnnotatedString(entry.commitLabel)
                role = Role.Button
                if (!clickable) disabled()
                onClick(entry.commitLabel) {
                    if (clickable) entry.onCommit()
                    clickable
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            GlyphIcon(
                Glyph.CHECK,
                if (ready) colours.onPrimary else colours.onSurfaceVariant,
                22.dp,
            )
        }
    }
}

/**
 * Read-only completion state. A saved set has a solid accent tick. A set in a draft that is not
 * saved yet has an outlined note mark instead, so the two differ by shape as well as colour. The
 * row's state description names which.
 */
@Composable
private fun StateTick(state: StrengthRowState) {
    val colours = MaterialTheme.colorScheme
    val saved = state == StrengthRowState.SAVED
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (saved) colours.primary else Color.Transparent,
        border = if (saved) null else BorderStroke(1.5.dp, colours.outline),
        modifier = Modifier.size(28.dp).clearAndSetSemantics {},
    ) {
        Box(contentAlignment = Alignment.Center) {
            GlyphIcon(
                if (saved) Glyph.CHECK else Glyph.NOTES,
                if (saved) colours.onPrimary else colours.onSurfaceVariant,
                if (saved) 18.dp else 16.dp,
            )
        }
    }
}

@Composable
private fun SetNumber(number: Int, warmUp: Boolean, modifier: Modifier) {
    val colours = MaterialTheme.colorScheme
    Box(modifier, contentAlignment = Alignment.Center) {
        Surface(
            shape = CircleShape,
            color = if (warmUp) colours.tertiaryContainer else colours.surfaceContainerHighest,
            contentColor = if (warmUp) colours.onTertiaryContainer else colours.onSurface,
        ) {
            Text(
                if (warmUp) "W" else number.toString(),
                Modifier.size(28.dp).wrapContentHeight().clearAndSetSemantics {},
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ColumnHeading(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(
        text.uppercase(),
        modifier,
        textAlign = align,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ValueCell(
    label: String,
    value: String,
    modifier: Modifier,
    showLabel: Boolean = false,
) {
    Column(
        modifier.semantics { contentDescription = "$label $value" },
        horizontalAlignment = if (showLabel) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        if (showLabel) Hint(label, Modifier.clearAndSetSemantics {})
        Text(value, style = activityNumberStyle(), modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Compact editable value with a persistent label, including when its keyboard is open. */
@Composable
fun StrengthEntryField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    keyboard: KeyboardType,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colours = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val (entry, edit) = rememberFieldValue(value, keyboard == ClockKeyboard, onValue)
    BasicTextField(
        value = entry,
        onValueChange = edit,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard.shown()),
        cursorBrush = SolidColor(colours.primary),
        textStyle =
            activityNumberStyle()
                .copy(color = if (enabled) colours.onSurface else colours.onSurfaceVariant),
        modifier =
            modifier
                .heightIn(min = CoachSpace.Touch)
                .onFocusChanged { focused = it.isFocused }
                .semantics(mergeDescendants = true) {},
        decorationBox = { field ->
            Surface(
                color = colours.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp),
                border =
                    BorderStroke(
                        if (focused) 2.dp else 1.dp,
                        if (focused) colours.primary else colours.outlineVariant,
                    ),
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(min = CoachSpace.Touch)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (focused) colours.primary else colours.onSurfaceVariant,
                    )
                    Box {
                        if (value.isEmpty() && !focused)
                            Text(
                                "–",
                                Modifier.clearAndSetSemantics {},
                                style = activityNumberStyle(),
                                color = colours.onSurfaceVariant,
                            )
                        field()
                    }
                }
            }
        },
    )
}
