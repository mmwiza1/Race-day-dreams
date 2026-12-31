package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone

/** Chooses another exercise: the current id, the button's words, a compact chip or a button. */
typealias HistoricalExercisePicker =
    @Composable (selected: String, label: String, chip: Boolean, choose: (String) -> Unit) -> Unit

/**
 * Log or edit a past strength workout, on Android and iPhone alike (0.31, PA26-018/019). It was
 * Android's own form; the iPhone had a second, smaller one. The rules are in
 * [HistoricalStrengthForm]. A host supplies only what is native to it: the date field, the exercise
 * picker and, where the system has one, Back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedHistoricalStrengthForm(
    state: CoachUiState,
    editing: StrengthSession?,
    day: LocalDate,
    newId: () -> String,
    now: () -> Instant,
    exercisePicker: HistoricalExercisePicker,
    setUnit: (MassUnit) -> Unit,
    save: (StrengthSession) -> Unit,
    /** 0.31: keeps the plate calculator's bar and plates; null leaves the calculator out. */
    savePlates: ((org.racedaydreams.domain.strength.PlateSetups) -> Unit)? = null,
    /** Offered on the form where the workout page has no delete action of its own. */
    delete: (() -> Unit)? = null,
    /** Keeps the unsaved form after the screen is left; null keeps it with the screen only. */
    draft: HistoricalLogDraft? = null,
    onChanged: (Boolean) -> Unit = {},
    /** System Back: while enabled, asks before leaving. Used with [onLeave]. */
    onLeave: (() -> Unit)? = null,
    /** 0.42: a workout from the health app: where it came from and what was measured. */
    source: String? = null,
    /** 0.42: planned, saved and earlier workouts that can serve as a reminder. */
    starts: List<HistoricalStarts.Start> = emptyList(),
    dateLabel: (LocalDate) -> String = { it.toString() },
    backHandler: @Composable (enabled: Boolean, ask: () -> Unit) -> Unit = { _, _ -> },
) {
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val unit = state.massUnit
    val busy = state.busy
    val create = {
        HistoricalStrengthForm(editing, day, state.exercises, unit, state.plansEffortAsRir(), newId)
    }
    var restored by rememberSaveable { mutableStateOf(false) }
    val form =
        rememberSaveable(saver = HistoricalStrengthForm.saver(create)) {
            create().also { fresh ->
                draft?.read(fresh.definitions())?.let {
                    fresh.restore(it)
                    restored = fresh.changed
                }
            }
        }
    form.exercises = state.exercises
    LaunchedEffect(unit) { form.useUnit(unit) }
    if (draft != null) {
        val snapshot = form.snapshot()
        LaunchedEffect(snapshot) { if (form.changed) draft.write(snapshot) else draft.clear() }
    }

    val exercise = form.exercise
    val profile = exercise.measurement()
    val sets = form.sets
    val operation = form.editingSet
    val perDirection = SetDetailsPolicy.distancePerDirection(exercise.id())
    val yards = imperial && !perDirection
    val distanceLabel =
        when {
            perDirection -> "Distance (metres per direction)"
            yards -> "Distance (yards)"
            else -> "Distance (metres)"
        }
    val previous =
        remember(state.strengthSessions, exercise, form.date) {
            form.previous(state.strengthSessions)
        }
    val previousWorking = previous.lastOrNull { !it.warmUp() }
    val editorLocation = remember { BringIntoViewRequester() }
    LaunchedEffect(operation) { if (operation != null) editorLocation.bringIntoView() }

    var sessionDetails by rememberSaveable { mutableStateOf(false) }
    var confirmReuse by rememberSaveable { mutableStateOf(false) }
    var finishIncludesExercise by rememberSaveable { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var switchTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var switchIndex by rememberSaveable { mutableIntStateOf(-1) }
    val workoutId = rememberSaveable { editing?.id() ?: newId() }
    var saving by remember { mutableStateOf(false) }
    // The model owns persistence errors. Keep the draft available for correction and retry.
    LaunchedEffect(state.error) { if (state.error != null) saving = false }

    fun switchExercise(next: String, index: Int = -1) {
        if (form.alreadyOpen(index)) return
        if (form.switchNeedsChoice) {
            switchTarget = next
            switchIndex = index
        } else form.openExercise(next, index)
    }

    val changed = form.changed
    SideEffect { onChanged(changed) }
    backHandler(onLeave != null && (changed || saving)) { if (!saving) confirmLeave = true }
    if (confirmLeave)
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Discard this workout draft?") },
            text = {
                Text(
                    if (draft == null)
                        "Changes are kept only if you stay here or finish the workout."
                    else "Keep it to finish later, or discard what you entered."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLeave = false
                        draft?.clear()
                        onLeave?.invoke()
                    }
                ) {
                    Text("Discard draft")
                }
            },
            dismissButton = {
                Row {
                    if (draft != null)
                        TextButton(
                            onClick = {
                                confirmLeave = false
                                onLeave?.invoke()
                            }
                        ) {
                            Text("Keep for later")
                        }
                    TextButton(onClick = { confirmLeave = false }) { Text("Keep editing") }
                }
            },
        )
    if (confirmDelete && delete != null) {
        val explanation =
            if (form.imported)
                "Exercises, effort and notes are removed and personal bests recalculated. The workout itself stays."
            else "Its sets are removed from history and personal bests. This cannot be undone."
        val confirmed = {
            confirmDelete = false
            delete()
        }
        DestructiveConfirmation(
            if (form.imported) "Remove the details you added?" else "Delete this workout?",
            explanation,
            "Delete",
            "Keep",
            onConfirm = confirmed,
            onCancel = { confirmDelete = false },
        ) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = {
                    Text(
                        if (form.imported) "Remove the details you added?"
                        else "Delete this workout?"
                    )
                },
                text = { Text(explanation) },
                confirmButton = { TextButton(onClick = confirmed) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
        StrengthWorkoutTitle(
            when {
                form.imported &&
                    editing!!.exercises().isEmpty() &&
                    editing.remembered().isEmpty() -> "Add exercise details"
                editing != null -> "Edit strength workout"
                else -> "Log a past workout"
            }
        )
        if (source != null)
            CoachCard {
                Text(source, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Add only what you know. The recorded time and measurements stay as they are.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        if (restored)
            CoachCard {
                Text(
                    "Your unsaved entries were restored.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                TextButton(
                    onClick = {
                        form.reset()
                        restored = false
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Discard unsaved entries")
                }
            }
        if (!form.imported)
            CoachDateField(
                "Session date",
                form.date,
                { form.date = it },
                latest = deviceToday(),
                compact = true,
            )
        HistoricalReminderSection(
            form,
            starts,
            !saving && !busy,
            dateLabel,
            open = { switchExercise(it) },
        )
        StrengthExerciseHeader(
            exercise.name(),
            previousWorking?.let { strengthSetSummary(it, unit, imperial) },
            progress =
                if (sets.isEmpty()) null
                else
                    "${sets.size} ${if (sets.size == 1) "set" else "sets"} · ${if (form.exerciseSaved) "saved to workout draft" else "exercise not saved yet"}",
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
            ) {
                exercisePicker(exercise.id(), "Change exercise", true) { switchExercise(it) }
                if (!RunSegment.matches(exercise.id()))
                    StrengthChipAction(
                        "Add a run",
                        Glyph.RUN,
                        onClick = { switchExercise(RunSegment.ID) },
                        modifier = Modifier.testTag("past-add-run"),
                    )
                if (previous.isNotEmpty())
                    StrengthChipAction(
                        "Copy all sets from last time",
                        Glyph.LIST,
                        onClick = {
                            if (sets.isEmpty() && !form.dirty) form.copyAll(previous)
                            else confirmReuse = true
                        },
                    )
            }
        }
        if (confirmReuse)
            AlertDialog(
                onDismissRequest = { confirmReuse = false },
                title = { Text("Replace these draft sets?") },
                text = { Text("Copy the sets from your last workout. Review them before saving.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmReuse = false
                            form.copyAll(previous)
                        }
                    ) {
                        Text("Replace draft sets")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReuse = false }) { Text("Cancel") }
                },
            )
        if (form.copied && sets.isNotEmpty())
            Text(
                "Copied from last time. Keep only the sets you actually did.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

        ExerciseConfigurationPicker(
            exercise.id(),
            form.configuration,
            onSelect = form::chooseConfiguration,
            enabled = !saving,
            editing = operation != null,
        )
        MeasuredByChoice(exercise, !saving && operation == null, form::measureBy)
        // One table: the sets in this draft, then the set being entered (or edited) in place.
        val editable = operation == null && !form.dirty
        val weightLabel =
            if (exercise.id() == "farmers-carry" || exercise.id() == "suitcase-carry")
                "Load per hand"
            else
                "Weight" +
                    (SetDetailsPolicy.loadEntryQualifier(
                            exercise.id(),
                            form.loadBasis,
                            form.configuration,
                        )
                        ?.let { ", $it" }
                        .orEmpty())
        // A24-01: say how repetitions are counted where the exercise defines it.
        val measureLabel =
            when {
                profile.usesReps() ->
                    "Reps" +
                        (SetDetailsPolicy.repetitionsQualifier(exercise.id())
                            ?.let { " $it" }
                            .orEmpty())
                profile.usesDuration() -> "Duration (minutes:seconds)"
                profile.usesCalories() -> "Machine calories"
                else -> distanceLabel
            }
        val previousSets = previous.filterNot { it.warmUp() }
        val entryIndex = operation ?: sets.count { !it.warmUp() }
        StrengthSetTable(
            exercise = exercise,
            mass = unit,
            sets = sets,
            state = StrengthRowState.DRAFT,
            modifier = Modifier.testTag("draft-strength-sets"),
            previous = previous,
            yards = yards,
            editing = operation,
            onEdit = if (editable) ({ index -> form.editSet(index, yards) }) else null,
            entry =
                StrengthSetEntry(
                    number = (operation ?: sets.size) + 1,
                    previous =
                        previousSets.getOrNull(entryIndex)?.let {
                            strengthCompactPrevious(exercise, unit, it, imperial)
                        },
                    load =
                        if (profile.usesLoad())
                            StrengthEntryCell(
                                "$weightLabel (${unit.name.lowercase()})",
                                form.load,
                                form::enterLoad,
                                KeyboardType.Decimal,
                            )
                        else null,
                    amounts =
                        listOf(
                            StrengthEntryCell(
                                measureLabel,
                                form.measure,
                                form::enterMeasure,
                                if (profile.usesDuration()) ClockKeyboard
                                else if (profile.usesReps() || profile.usesCalories())
                                    KeyboardType.Number
                                else KeyboardType.Decimal,
                            )
                        ),
                    commitLabel = if (operation == null) "Add set" else "Update set",
                    onCommit = { form.commitSet(yards) },
                    enabled = !saving,
                    replaces = operation,
                    modifier = Modifier.bringIntoViewRequester(editorLocation),
                ),
        ) { index ->
            val number = index + 1
            var showActions by remember(sets[index].id()) { mutableStateOf(false) }
            Box {
                IconButton(
                    onClick = { showActions = true },
                    enabled = editable,
                    modifier =
                        Modifier.size(CoachSpace.Touch).semantics {
                            contentDescription = "Set $number options"
                        },
                ) {
                    Text(
                        "⋮",
                        Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                    DropdownMenuItem(
                        text = { Text("Remove set $number") },
                        onClick = {
                            showActions = false
                            form.removeSet(index)
                        },
                    )
                }
            }
        }
        if (measuresLead(exercise))
            MeasureFields(exercise, form.measures, !saving, yards, form::enterMeasures)
        form.setError?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(message, Modifier.padding(CoachSpace.Card))
            }
        }
        // Quick reuse and editing controls sit directly under the table.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        ) {
            if (
                savePlates != null &&
                    profile.usesLoad() &&
                    org.racedaydreams.domain.strength.PlateCalculator.applies(
                        exercise.id(),
                        form.loadBasis,
                    )
            )
                PlateCalculatorAction(
                    form.load,
                    unit,
                    state.plates,
                    !saving,
                    savePlates,
                    form::enterLoad,
                )
            if (operation != null || form.dirty) {
                TextButton(
                    onClick = {
                        form.clearEntry()
                        error = null
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text(if (operation == null) "Clear set entry" else "Cancel set edit")
                }
            } else {
                if (sets.isEmpty() && previousWorking != null)
                    StrengthChipAction(
                        "Fill in last working weight and reps",
                        Glyph.PLUS,
                        onClick = { form.fillFrom(previousWorking, yards) },
                    )
                if (sets.size in 1..99)
                    StrengthChipAction(
                        "Duplicate previous set",
                        Glyph.PLUS,
                        onClick = {
                            form.duplicateLastSet()
                            error = null
                        },
                    )
            }
        }
        StrengthDetailsToggle("Warm-up and effort (optional)", form.setDetails) {
            form.setDetails = !form.setDetails
        }
        if (form.setDetails) {
            if (profile.usesReps())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(false, true).forEach { useRir ->
                        CoachFilterChip(
                            form.rir == useRir,
                            { form.chooseEffortScale(useRir) },
                            { Text(if (useRir) "RIR" else "RPE") },
                        )
                    }
                }
            CoachTextInput(
                if (form.rir && profile.usesReps()) "Reps in reserve (optional)"
                else "Set RPE 0–10 (optional)",
                form.effort,
                form::enterEffort,
                true,
            )
            GlossaryLink(
                listOf(
                    org.racedaydreams.domain.presentation.TrainingGlossary.Term.RIR,
                    org.racedaydreams.domain.presentation.TrainingGlossary.Term.RPE,
                    org.racedaydreams.domain.presentation.TrainingGlossary.Term.WARM_UP_SET,
                    org.racedaydreams.domain.presentation.TrainingGlossary.Term.WORKING_SET,
                    org.racedaydreams.domain.presentation.TrainingGlossary.Term.DROP_SET,
                )
            )
            if (!measuresLead(exercise))
                MeasureFields(exercise, form.measures, !saving, yards, form::enterMeasures)
            CheckRow("Warm-up set", form.warmUp, onCheckedChange = form::markWarmUp)
            if (!form.warmUp)
                CheckRow(
                    "Drop set (reduced load straight after the previous set)",
                    form.dropSet,
                    onCheckedChange = form::markDropSet,
                )
            if (profile.usesLoad() && SetDetailsPolicy.loadBasisChoice(exercise.id()))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val current =
                        ExerciseConventions.Load.entries.firstOrNull { it.name == form.loadBasis }
                            ?: ExerciseConventions.load(exercise.id())
                    listOf(
                            ExerciseConventions.Load.EACH_IMPLEMENT to "Weight of each dumbbell",
                            ExerciseConventions.Load.TOTAL to "Total weight (bar or single)",
                        )
                        .forEach { (basis, label) ->
                            CoachFilterChip(
                                current == basis,
                                { form.chooseLoadBasis(basis) },
                                { Text(label) },
                            )
                        }
                }
            if (SetDetailsPolicy.settingApplies(exercise.id()))
                CoachTextInput(
                    SetDetailsPolicy.settingLabel(exercise.id()),
                    form.setting,
                    form::enterSetting,
                    false,
                )
        }

        Button(
            onClick = { form.saveExercise(yards) },
            enabled = !saving && !busy && !form.exerciseSaved,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save exercise")
        }
        form.notice?.let {
            Text(
                it,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (form.exerciseSaved)
            exercisePicker(exercise.id(), "Add another exercise", false) { switchExercise(it) }

        val savedBlocks =
            form.groups.withIndex().filter { it.index != form.active || form.exerciseSaved }
        if (savedBlocks.isNotEmpty()) {
            Text(
                "Saved exercises",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = CoachSpace.Related).semantics { heading() },
            )
            savedBlocks.forEach { (index, group) ->
                val id = group.exercise().id()
                val name = group.exercise().name()
                val savedSets = group.sets()
                val count = savedSets.size
                val summary =
                    savedSets
                        .lastOrNull { !it.warmUp() }
                        ?.let { strengthSetSummary(it, unit, imperial) }
                val remove = { form.removeExercise(index) }
                val earlier = { form.moveExercise(index, later = false) }.takeIf { index > 0 }
                val later =
                    { form.moveExercise(index, later = true) }.takeIf {
                        index < form.groups.lastIndex
                    }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val enlarged = LocalDensity.current.fontScale >= 1.5f
                    Column(Modifier.padding(CoachSpace.Inset)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                        ) {
                            GlyphIcon(Glyph.DUMBBELL, MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOfNotNull(
                                            "$count ${if (count == 1) "set" else "sets"}",
                                            summary,
                                        )
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!enlarged)
                                SavedExerciseActions(
                                    name,
                                    { switchExercise(id, index) },
                                    remove,
                                    earlier,
                                    later,
                                )
                        }
                        if (enlarged)
                            SavedExerciseActions(
                                name,
                                { switchExercise(id, index) },
                                remove,
                                earlier,
                                later,
                            )
                    }
                }
            }
        }
        HistoricalRememberedSection(form, unit, exercisePicker, !saving && !busy)
        HistoricalBlockSection(form, !saving && !busy)
        StrengthDetailsToggle("Session details (optional)", sessionDetails, Glyph.NOTES) {
            sessionDetails = !sessionDetails
        }
        if (sessionDetails)
            Panel {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    MassUnit.entries.forEach { choice ->
                        CoachFilterChip(
                            selected = unit == choice,
                            onClick = { setUnit(choice) },
                            label = { Text(choice.name.lowercase()) },
                        )
                    }
                }
                CoachTextInput("Duration (minutes)", form.minutes, { form.minutes = it }, true)
                CoachTextInput("Session RPE 0–10 (optional)", form.rpe, { form.rpe = it }, true)
                CoachTextInput("Notes (optional)", form.notes, { form.notes = it })
            }
        FormMessage(error)
        val unanswered = form.unanswered
        if (unanswered.isNotEmpty())
            Text(
                if (unanswered.size == 1)
                    "1 exercise from the reminder has no answer. It will not be saved."
                else
                    "${unanswered.size} exercises from the reminder have no answer. They will not be saved.",
                style = MaterialTheme.typography.bodySmall,
            )
        val exerciseCount = form.groups.size
        if (exerciseCount > 0) {
            val setCount = form.groups.sumOf { it.sets().size }
            val exercisesLabel = if (exerciseCount == 1) "exercise" else "exercises"
            val setsLabel = if (setCount == 1) "set" else "sets"
            Text(
                "$exerciseCount $exercisesLabel · $setCount $setsLabel",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = CoachSpace.Related),
            )
        }
        switchTarget?.let { next ->
            AlertDialog(
                onDismissRequest = { switchTarget = null },
                title = { Text("Keep changes to ${exercise.name()}?") },
                text = { Text("Save these changes to the draft before switching exercises.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            switchTarget = null
                            if (form.saveExercise(yards)) form.openExercise(next, switchIndex)
                        }
                    ) {
                        Text("Save and switch")
                    }
                },
                dismissButton = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    ) {
                        TextButton(onClick = { switchTarget = null }) { Text("Cancel") }
                        TextButton(
                            onClick = {
                                switchTarget = null
                                form.openExercise(next, switchIndex)
                            }
                        ) {
                            Text("Discard changes")
                        }
                    }
                },
            )
        }
        if (finishIncludesExercise)
            AlertDialog(
                onDismissRequest = { finishIncludesExercise = false },
                title = { Text("Include the current exercise?") },
                text = { Text("Keep these sets in the workout before finishing.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            finishIncludesExercise = false
                            form.includeExercise(yards)
                        }
                    ) {
                        Text("Include exercise")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { finishIncludesExercise = false }) { Text("Cancel") }
                },
            )
        Button(
            onClick = {
                try {
                    error = null
                    if (form.finishNeedsChoice) {
                        finishIncludesExercise = true
                        return@Button
                    }
                    val workout = form.finish(workoutId, now(), LocalZone.SYSTEM)
                    saving = true
                    save(workout)
                } catch (e: IllegalArgumentException) {
                    error = e.message ?: "Check workout values."
                }
            },
            enabled =
                !saving &&
                    !busy &&
                    (form.groups.isNotEmpty() ||
                        sets.isNotEmpty() ||
                        form.dirty ||
                        form.remembered.isNotEmpty() ||
                        form.imported && form.changed),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(if (form.imported) "Save details" else "Finish workout")
        }
        if (delete != null)
            TextButton(
                onClick = { confirmDelete = true },
                enabled = !saving && !busy,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(
                    if (form.imported) "Remove exercise details" else "Delete workout",
                    color = MaterialTheme.colorScheme.error,
                )
            }
    }
}

/** One set in a few words: "80.0 kg × 5 reps", "1 min 30 sec" or "40.0 m". */
internal fun strengthSetSummary(
    set: StrengthSession.SetEntry,
    unit: MassUnit,
    imperial: Boolean,
): String {
    fun tenths(value: Double) = (kotlin.math.round(value * 10) / 10).toString()
    val load =
        if (set.kilograms() > 0)
            "${tenths(unit.fromKilograms(set.kilograms()))} ${unit.name.lowercase()} × "
        else ""
    val seconds = set.durationSeconds()
    val metres = set.distanceMetres()
    return load +
        when {
            seconds != null -> StrengthMeasurementPolicy.duration(seconds)
            metres != null ->
                if (imperial) "${tenths(metres / 0.9144)} yd" else "${tenths(metres)} m"
            set.mainCalories() != null -> "${set.mainCalories()} cal"
            else -> "${set.reps()} reps"
        }
}

/** A saved set as text, with the 0.24 count, load and detail labels only where stamped. */
internal fun historicalSetText(
    set: StrengthSession.SetEntry,
    unit: MassUnit,
    exerciseId: String? = null,
    decimal: (Double) -> String,
): String {
    val load =
        if (set.kilograms() > 0)
            "${decimal(unit.fromKilograms(set.kilograms()))} ${unit.name.lowercase()}" +
                SetDetailsPolicy.loadSuffix(set, exerciseId) +
                " × "
        else ""
    val measure =
        set.durationSeconds()?.let { StrengthMeasurementPolicy.duration(it) }
            ?: set.distanceMetres()?.let {
                "${decimal(it)} m" +
                    if (SetDetailsPolicy.distancePerDirection(exerciseId)) " per direction" else ""
            }
            ?: set.mainCalories()?.let { "$it cal" }
            ?: "${set.reps()} reps${SetDetailsPolicy.countSuffix(set)}"
    val extras = SetDetailsPolicy.extras(set, exerciseId)
    return (if (set.warmUp()) "Warm-up · " else "") +
        load +
        measure +
        if (extras.isNullOrEmpty()) "" else " · $extras"
}

@Composable
private fun SavedExerciseActions(
    name: String,
    edit: () -> Unit,
    remove: () -> Unit,
    earlier: (() -> Unit)?,
    later: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = "Actions for $name" },
        ) {
            Text("⋮", Modifier.clearAndSetSemantics {})
        }
        DropdownMenu(expanded, { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Edit") },
                onClick = {
                    expanded = false
                    edit()
                },
                modifier = Modifier.semantics { contentDescription = "Edit $name" },
            )
            for ((label, move) in listOf("Move up" to earlier, "Move down" to later)) if (
                move != null
            )
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        move()
                    },
                    modifier = Modifier.semantics { contentDescription = "$label, $name" },
                )
            DropdownMenuItem(
                text = { Text("Remove") },
                onClick = {
                    expanded = false
                    remove()
                },
                modifier = Modifier.semantics { contentDescription = "Remove $name" },
            )
        }
    }
}
