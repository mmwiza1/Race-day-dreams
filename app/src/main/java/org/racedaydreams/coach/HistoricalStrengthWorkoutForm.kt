package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.*
import java.util.UUID
import org.racedaydreams.coach.strength.StrengthDetailsToggle
import org.racedaydreams.coach.strength.StrengthEntryField
import org.racedaydreams.coach.strength.StrengthExerciseHeader
import org.racedaydreams.coach.strength.StrengthRowState
import org.racedaydreams.coach.strength.StrengthSetTable
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthMeasurements
import org.racedaydreams.domain.strength.StrengthSession

private typealias ActualSet = StrengthSession.SetEntry

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StrengthForm(
    s: CoachUiState,
    model: CoachViewModel,
    plannedDate: LocalDate?,
    editing: StrengthSession? = null,
    onLeave: (() -> Unit)? = null,
    onDraftChanged: (Boolean) -> Unit = {},
    done: () -> Unit,
) {
    val today = LocalDate.now()
    val existingDate = editing?.startedAt()?.atOffset(editing.offset())?.toLocalDate()
    val imperial = s.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val unit = s.massUnit
    var date by rememberSaveable {
        mutableStateOf((existingDate ?: plannedDate?.coerceAtMost(today) ?: today).toString())
    }
    var minutes by rememberSaveable {
        mutableStateOf(
            editing
                ?.takeIf { it.hasRecordedDuration() }
                ?.duration()
                ?.toMinutes()
                ?.toString()
                .orEmpty()
        )
    }
    var rpe by rememberSaveable { mutableStateOf(editing?.rpe()?.toString().orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(editing?.notes().orEmpty()) }
    var sessionDetails by rememberSaveable { mutableStateOf(false) }
    var setDetails by rememberSaveable { mutableStateOf(false) }
    var setError by rememberSaveable { mutableStateOf<String?>(null) }
    var copied by rememberSaveable { mutableStateOf(false) }
    var confirmReuse by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    var selected by rememberSaveable {
        mutableStateOf(
            editing?.exercises()?.firstOrNull()?.exercise()?.id() ?: s.exercises.first().id()
        )
    }
    // Saveable strings hold the draft only. Every set receives its identity when explicitly added.
    var blocks by rememberSaveable {
        mutableStateOf(
            ArrayList(
                editing?.exercises()?.map { encodeBlock(it.exercise().id(), it.sets()) }.orEmpty()
            )
        )
    }
    var activeIndex by rememberSaveable { mutableIntStateOf(if (editing == null) -1 else 0) }
    var sets by rememberSaveable {
        mutableStateOf(
            ArrayList(editing?.exercises()?.firstOrNull()?.sets()?.map(::encodeSet).orEmpty())
        )
    }

    var editingSet by rememberSaveable { mutableStateOf<Int?>(null) }
    val editorLocation = remember { BringIntoViewRequester() }
    LaunchedEffect(editingSet) { if (editingSet != null) editorLocation.bringIntoView() }
    var load by rememberSaveable { mutableStateOf("") }
    var measure by rememberSaveable { mutableStateOf("") }
    var effort by rememberSaveable { mutableStateOf("") }
    var rir by rememberSaveable {
        mutableStateOf(s.gymProgramme?.settings()?.effort()?.name == "RIR")
    }
    var warmUp by rememberSaveable { mutableStateOf(false) }
    // 0.24 Part 7D optional set details.
    var dropSet by rememberSaveable { mutableStateOf(false) }
    var setting by rememberSaveable { mutableStateOf("") }
    var loadBasis by rememberSaveable { mutableStateOf("") }
    var configuration by rememberSaveable { mutableStateOf<String?>(null) }
    var dirty by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var exerciseSaved by rememberSaveable { mutableStateOf(editing != null) }
    var exerciseNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var finishIncludesExercise by rememberSaveable { mutableStateOf(false) }
    val workoutId = rememberSaveable { editing?.id() ?: UUID.randomUUID().toString() }

    val exercise =
        editing?.exercises()?.firstOrNull { it.exercise().id() == selected }?.exercise()
            ?: s.exercises.first { it.id() == selected }
    val profile = exercise.measurement()
    val perDirection = org.racedaydreams.domain.strength.SetDetailsPolicy.distancePerDirection(exercise.id())
    val yards = imperial && !perDirection
    val metresPerUnit = if (yards) 0.9144 else 1.0
    val distanceLabel =
        when {
            perDirection -> "Distance (metres per direction)"
            yards -> "Distance (yards)"
            else -> "Distance (metres)"
        }
    val chosenDay = LocalDate.parse(date)
    val previous =
        remember(s.strengthSessions, exercise, chosenDay, editing?.id()) {
            s.strengthSessions
                .asSequence()
                .filter {
                    it.id() != editing?.id() &&
                        it.startedAt().atOffset(it.offset()).toLocalDate() <= chosenDay
                }
                .sortedByDescending { it.startedAt() }
                .mapNotNull { session ->
                    session.exercises().firstOrNull {
                        ExerciseCatalog.sameDefinition(it.exercise(), exercise)
                    }
                }
                .firstOrNull()
        }
    val previousWorking = previous?.sets()?.lastOrNull { !it.warmUp() }
    var enteredUnit by rememberSaveable { mutableStateOf(unit.name) }
    LaunchedEffect(unit) {
        if (enteredUnit != unit.name) {
            load =
                load.toDoubleOrNull()?.let {
                    unit.fromKilograms(MassUnit.valueOf(enteredUnit).toKilograms(it)).toString()
                } ?: load
            enteredUnit = unit.name
        }
    }
    // The model owns persistence errors. Keep the draft available for correction and retry.
    LaunchedEffect(s.error) { if (s.error != null) saving = false }

    fun clearEntry() {
        setError = null
        load = ""
        measure = ""
        effort = ""
        warmUp = false
        dropSet = false
        setDetails = false
        editingSet = null
        dirty = false
    }

    fun readIntoEntry(set: ActualSet, index: Int? = null) {
        setError = null
        load = if (profile.usesLoad()) unit.fromKilograms(set.kilograms()).toString() else ""
        measure =
            set.durationSeconds()?.toString()
                ?: set.distanceMetres()?.let { (it / metresPerUnit).toString() }
                ?: set.reps().toString()
        warmUp = index != null && set.warmUp()
        effort =
            if (index == null) ""
            else (set.repetitionsInReserve() ?: set.rpe())?.toString().orEmpty()
        if (index != null) rir = set.repetitionsInReserve() != null
        dropSet = index != null && set.dropSet()
        configuration = set.configuration()
        if (index != null) {
            setting = set.setting().orEmpty()
            loadBasis = set.loadBasis()?.name.orEmpty()
        } else {
            set.setting()?.let { setting = it }
            set.loadBasis()?.let { loadBasis = it.name }
        }
        setDetails = warmUp || effort.isNotEmpty() || dropSet
        editingSet = index
        dirty = index == null
        error = null
    }

    fun draftBlocks() =
        ArrayList(blocks).apply {
            if (activeIndex >= 0) {
                if (sets.isEmpty()) removeAt(activeIndex)
                else this[activeIndex] = encodeBlock(selected, sets.map(::decodeSet))
            } else if (sets.isNotEmpty()) add(encodeBlock(selected, sets.map(::decodeSet)))
        }

    var switchTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var switchIndex by rememberSaveable { mutableIntStateOf(-1) }

    fun openExercise(next: String, index: Int) {
        activeIndex = index
        selected = next
        configuration = null
        sets = ArrayList(blocks.getOrNull(index)?.substringAfter('\t')?.split(';').orEmpty())
        clearEntry()
        copied = false
        exerciseSaved = index >= 0
        exerciseNotice = null
        error = null
    }

    fun switchExercise(next: String, index: Int = -1) {
        if (index >= 0 && index == activeIndex) {
            exerciseNotice = "You are editing ${exercise.name()}."
            return
        }
        if (dirty || editingSet != null || (sets.isNotEmpty() && !exerciseSaved)) {
            switchTarget = next
            switchIndex = index
        } else {
            openExercise(next, index)
        }
    }

    fun reuse() {
        setError = null
        clearEntry()
        sets =
            ArrayList(
                previous?.sets().orEmpty().map {
                    encodeSet(it.copy(id = UUID.randomUUID().toString()))
                }
            )
        copied = true
        exerciseSaved = false
        exerciseNotice = null
        error = null
    }

    val operation = editingSet

    fun commitSet() {
        try {
            val usingRir = rir && profile.usesReps()
            val effortValue = effort.takeIf { it.isNotBlank() }?.toDouble()
            val entered =
                ActualSet(
                    operation?.let { decodeSet(sets[it]).id() } ?: UUID.randomUUID().toString(),
                    if (profile.usesReps()) measure.toInt() else 0,
                    if (profile.usesLoad()) unit.toKilograms(load.toDouble()) else 0.0,
                    effortValue.takeUnless { usingRir },
                    warmUp,
                    if (profile.usesDuration()) StrengthMeasurements.seconds(measure) else null,
                    if (profile.usesDistance()) measure.toDouble() * metresPerUnit else null,
                    effortValue.takeIf { usingRir },
                )
            // Editing keeps the basis a set was entered with (none for older sets); a new set is
            // stamped with the conventions it is entered under.
            val original = operation?.let { decodeSet(sets[it]) }
            val chosenLoad =
                org.racedaydreams.domain.strength.ExerciseConventions.Load.entries.firstOrNull {
                    it.name == loadBasis
                }
            val pending =
                if (original != null)
                    org.racedaydreams.domain.strength.SetDetailsPolicy.edit(
                        exercise.id(), entered, original, setting, dropSet, chosenLoad, configuration,
                    )
                else
                    org.racedaydreams.domain.strength.SetDetailsPolicy.stamp(
                        exercise.id(),
                        entered,
                        setting,
                        dropSet,
                        chosenLoad,
                        configuration,
                    )
            val revised = sets.map(::decodeSet).toMutableList()
            if (operation == null) revised.add(pending) else revised[operation] = pending
            StrengthSession.ExerciseSets(exercise, revised)
            exerciseSaved = false
            exerciseNotice = null
            sets = ArrayList(revised.map(::encodeSet))
            dirty = false
            editingSet = null
            error = null
            setError = null
        } catch (e: IllegalArgumentException) {
            setError =
                if (e is NumberFormatException) "Enter a number for each set measurement."
                else e.message ?: "Check the set measurements and effort."
        }
    }

    fun saveExercise(): Boolean {
        if (dirty || editingSet != null) commitSet()
        if (dirty || editingSet != null) return false
        if (sets.isEmpty()) {
            setError = "Add at least one set for this exercise."
            return false
        }
        blocks = draftBlocks()
        if (activeIndex < 0) activeIndex = blocks.lastIndex
        exerciseSaved = true
        exerciseNotice = "${exercise.name()} saved to workout draft."
        return true
    }

    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val originalBlocks =
        editing?.exercises()?.map { encodeBlock(it.exercise().id(), it.sets()) }.orEmpty()
    val draftChanged =
        dirty ||
            editingSet != null ||
            draftBlocks() != originalBlocks ||
            date != (existingDate ?: plannedDate?.coerceAtMost(today) ?: today).toString() ||
            notes != editing?.notes().orEmpty() ||
            rpe != editing?.rpe()?.toString().orEmpty() ||
            minutes !=
                editing
                    ?.takeIf { it.hasRecordedDuration() }
                    ?.duration()
                    ?.toMinutes()
                    ?.toString()
                    .orEmpty()
    SideEffect { onDraftChanged(draftChanged) }
    BackHandler(enabled = onLeave != null && (draftChanged || saving)) {
        if (!saving) confirmLeave = true
    }
    if (confirmLeave)
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Discard this workout draft?") },
            text = { Text("Changes are kept only if you stay here or finish the workout.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLeave = false
                        onLeave?.invoke()
                    }
                ) {
                    Text("Discard draft")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text("Keep editing") }
            },
        )

    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
        org.racedaydreams.coach.strength.StrengthWorkoutTitle(
            if (editing != null) "Edit strength workout" else "Log strength workout"
        )
        DateInput("Session date", date, { date = it }, latest = today, compact = true)
        StrengthExerciseHeader(
            exercise.name(),
            previousWorking?.let {
                StrengthMeasurements.display(
                    it,
                    unit,
                    if (imperial) UnitSystem.IMPERIAL else UnitSystem.METRIC,
                )
            },
            progress =
                if (sets.isEmpty()) null
                else
                    "${sets.size} ${if (sets.size == 1) "set" else "sets"} · ${if (exerciseSaved) "saved to workout draft" else "exercise not saved yet"}",
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
            ) {
                ExercisePicker(
                    s,
                    selected,
                    { switchExercise(it) },
                    "Change exercise",
                    showExclusionNotice = true,
                    modifier = Modifier,
                    chip = true,
                )
                if (previous != null)
                    org.racedaydreams.coach.strength.StrengthChipAction(
                        "Copy all sets from last time",
                        Glyph.LIST,
                        onClick = { if (sets.isEmpty() && !dirty) reuse() else confirmReuse = true },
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
                            reuse()
                        }
                    ) {
                        Text("Replace draft sets")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReuse = false }) { Text("Cancel") }
                },
            )
        if (copied && sets.isNotEmpty())
            Text(
                "Copied from last time. Keep only the sets you actually did.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

        org.racedaydreams.coach.ExerciseConfigurationPicker(
            selected, configuration,
            onSelect = { next ->
                if (next != configuration) {
                    if (configuration != null || editingSet != null) load = ""
                    configuration = next
                }
            },
            enabled = !saving,
            editing = editingSet != null,
        )
        // One table: the sets in this draft, then the set being entered (or edited) in place.
        val decoded = sets.map(::decodeSet)
        val editable = editingSet == null && !dirty
        val weightLabel =
            if (selected == "farmers-carry" || selected == "suitcase-carry") "Load per hand"
            else
                "Weight" +
                    (org.racedaydreams.domain.strength.SetDetailsPolicy.loadEntryQualifier(
                            selected,
                            loadBasis,
                            configuration,
                        )
                        ?.let { ", $it" }
                        .orEmpty())
        // A24-01: say how repetitions are counted where the exercise defines it.
        val measureLabel =
            when {
                profile.usesReps() ->
                    "Reps" +
                        (org.racedaydreams.domain.strength.SetDetailsPolicy.repetitionsQualifier(
                                selected
                            )
                            ?.let { " $it" }
                            .orEmpty())
                profile.usesDuration() -> "Duration (seconds or m:ss)"
                else -> distanceLabel
            }
        val previousSets = previous?.sets().orEmpty().filterNot { it.warmUp() }
        val entryIndex = operation ?: decoded.count { !it.warmUp() }
        StrengthSetTable(
            exercise = exercise,
            mass = unit,
            sets = decoded,
            state = StrengthRowState.DRAFT,
            modifier = Modifier.testTag("draft-strength-sets"),
            previous = previous?.sets().orEmpty(),
            yards = yards,
            editing = editingSet,
            onEdit = if (editable) ({ index -> readIntoEntry(decoded[index], index) }) else null,
            entry =
                org.racedaydreams.coach.strength.StrengthSetEntry(
                    number = (operation ?: sets.size) + 1,
                    previous =
                        previousSets.getOrNull(entryIndex)?.let {
                            org.racedaydreams.coach.strength.strengthCompactPrevious(
                                exercise,
                                unit,
                                it,
                                imperial,
                            )
                        },
                    load =
                        if (profile.usesLoad())
                            org.racedaydreams.coach.strength.StrengthEntryCell(
                                "$weightLabel (${unit.name.lowercase()})",
                                load,
                                {
                                    load = it
                                    exerciseSaved = false
                                    dirty = true
                                },
                                KeyboardType.Decimal,
                            )
                        else null,
                    amounts =
                        listOf(
                            org.racedaydreams.coach.strength.StrengthEntryCell(
                                measureLabel,
                                measure,
                                {
                                    measure = it
                                    exerciseSaved = false
                                    dirty = true
                                },
                                if (profile.usesDuration()) KeyboardType.Text
                                else if (profile.usesReps()) KeyboardType.Number
                                else KeyboardType.Decimal,
                            )
                        ),
                    commitLabel = if (operation == null) "Add set" else "Update set",
                    onCommit = ::commitSet,
                    enabled = !saving,
                    replaces = operation,
                    modifier = Modifier.bringIntoViewRequester(editorLocation),
                ),
        ) { index ->
            val number = index + 1
            var showActions by remember(decoded[index].id()) { mutableStateOf(false) }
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
                            sets = ArrayList(sets.filterIndexed { i, _ -> i != index })
                            exerciseSaved = false
                            exerciseNotice = null
                        },
                    )
                }
            }
        }
        setError?.let { message ->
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
            if (operation != null || dirty) {
                TextButton(
                    onClick = {
                        clearEntry()
                        error = null
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text(if (operation == null) "Clear set entry" else "Cancel set edit")
                }
            } else {
                if (sets.isEmpty() && previousWorking != null)
                    org.racedaydreams.coach.strength.StrengthChipAction(
                        "Fill in last working weight and reps",
                        Glyph.PLUS,
                        onClick = { readIntoEntry(previousWorking) },
                    )
                if (sets.size in 1..99)
                    org.racedaydreams.coach.strength.StrengthChipAction(
                        "Duplicate previous set",
                        Glyph.PLUS,
                        onClick = {
                            sets =
                                ArrayList(
                                    sets +
                                        encodeSet(
                                            decodeSet(sets.last())
                                                .copy(id = UUID.randomUUID().toString())
                                        )
                                )
                            exerciseSaved = false
                            exerciseNotice = null
                            error = null
                        },
                    )
            }
        }
        StrengthDetailsToggle("Warm-up and effort (optional)", setDetails) {
            setDetails = !setDetails
        }
        if (setDetails) {
            if (profile.usesReps())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false, true).forEach { useRir ->
                        CoachFilterChip(
                            rir == useRir,
                            {
                                rir = useRir
                                effort = ""
                                exerciseSaved = false
                                dirty = true
                            },
                            { Text(if (useRir) "RIR" else "RPE") },
                        )
                    }
                }
            CoachInput(
                if (rir && profile.usesReps()) "Reps in reserve (optional)"
                else "Set RPE 0–10 (optional)",
                effort,
                {
                    effort = it
                    exerciseSaved = false
                    dirty = true
                },
                true,
            )
            CheckRow(
                "Warm-up set",
                warmUp,
                {
                    warmUp = it
                    exerciseSaved = false
                    dirty = true
                },
            )
            if (!warmUp)
                CheckRow(
                    "Drop set (reduced load straight after the previous set)",
                    dropSet,
                    {
                        dropSet = it
                        exerciseSaved = false
                        dirty = true
                    },
                )
            if (
                profile.usesLoad() &&
                    org.racedaydreams.domain.strength.SetDetailsPolicy.loadBasisChoice(
                        exercise.id()
                    )
            )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val current =
                        org.racedaydreams.domain.strength.ExerciseConventions.Load.entries
                            .firstOrNull { it.name == loadBasis }
                            ?: org.racedaydreams.domain.strength.ExerciseConventions.load(
                                exercise.id()
                            )
                    listOf(
                            org.racedaydreams.domain.strength.ExerciseConventions.Load
                                .EACH_IMPLEMENT to "Weight of each dumbbell",
                            org.racedaydreams.domain.strength.ExerciseConventions.Load.TOTAL to
                                "Total weight (bar or single)",
                        )
                        .forEach { (basis, label) ->
                            CoachFilterChip(
                                current == basis,
                                {
                                    loadBasis = basis.name
                                    exerciseSaved = false
                                    dirty = true
                                },
                                { Text(label) },
                            )
                        }
                }
            if (org.racedaydreams.domain.strength.SetDetailsPolicy.settingApplies(exercise.id()))
                CoachInput(
                    org.racedaydreams.domain.strength.SetDetailsPolicy.settingLabel(exercise.id()),
                    setting,
                    {
                        setting = it.take(40)
                        exerciseSaved = false
                        dirty = true
                    },
                    false,
                )
        }

        Button(
            onClick = { saveExercise() },
            enabled = !saving && !s.busy && !exerciseSaved,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save exercise")
        }
        exerciseNotice?.let {
            Text(
                it,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (exerciseSaved)
            ExercisePicker(
                s,
                selected,
                { switchExercise(it) },
                "Add another exercise",
                showExclusionNotice = true,
            )

        val savedBlocks = blocks.withIndex().filter { it.index != activeIndex || exerciseSaved }
        if (savedBlocks.isNotEmpty()) {
            Text(
                "Saved exercises",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = CoachSpace.Related),
            )
            savedBlocks.forEach { (index, block) ->
                val id = block.substringBefore('\t')
                val name = s.exercises.firstOrNull { it.id() == id }?.name() ?: id
                val savedSets = block.substringAfter('\t').split(';').map(::decodeSet)
                val count = savedSets.size
                val summary =
                    savedSets
                        .lastOrNull { !it.warmUp() }
                        ?.let {
                            StrengthMeasurements.display(
                                it,
                                unit,
                                if (imperial) UnitSystem.IMPERIAL else UnitSystem.METRIC,
                            )
                        }
                val remove: () -> Unit = {
                    blocks = ArrayList(blocks.filterIndexed { i, _ -> i != index })
                    if (activeIndex == index) {
                        activeIndex = -1
                        sets = arrayListOf()
                        exerciseSaved = false
                        exerciseNotice = null
                        clearEntry()
                    } else if (activeIndex > index) activeIndex--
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
                                    edit = { switchExercise(id, index) },
                                    remove = remove,
                                )
                        }
                        if (enlarged)
                            SavedExerciseActions(
                                name,
                                edit = { switchExercise(id, index) },
                                remove = remove,
                            )
                    }
                }
            }
        }
        StrengthDetailsToggle("Session details (optional)", sessionDetails, Glyph.NOTES) {
            sessionDetails = !sessionDetails
        }
        if (sessionDetails)
            Panel {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                    MassUnit.entries.forEach { choice ->
                        CoachFilterChip(
                            selected = s.massUnit == choice,
                            onClick = { model.settings.setting("mass.unit", choice.name) },
                            label = { Text(choice.name.lowercase()) },
                        )
                    }
                }
                CoachInput("Duration (minutes)", minutes, { minutes = it }, true)
                CoachInput("Session RPE 0–10 (optional)", rpe, { rpe = it }, true)
                CoachInput("Notes (optional)", notes, { notes = it })
            }
        error?.let {
            SemanticCard(Tile.Warning) {
                Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        val exerciseCount = blocks.size
        if (exerciseCount > 0) {
            val setCount = blocks.sumOf { it.substringAfter('\t').count { c -> c == ';' } + 1 }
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
                            if (saveExercise()) openExercise(next, switchIndex)
                        }
                    ) {
                        Text("Save and switch")
                    }
                },
                dismissButton = {
                    FlowRow {
                        TextButton(onClick = { switchTarget = null }) { Text("Cancel") }
                        TextButton(
                            onClick = {
                                switchTarget = null
                                openExercise(next, switchIndex)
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
                            if (dirty || editingSet != null) commitSet()
                            if (!dirty && editingSet == null && sets.isNotEmpty()) {
                                blocks = draftBlocks()
                                if (activeIndex < 0) activeIndex = blocks.lastIndex
                                exerciseSaved = true
                                exerciseNotice =
                                    "Exercise included. Select Finish workout to save the session."
                            }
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
                    if (!exerciseSaved && (sets.isNotEmpty() || dirty || operation != null)) {
                        finishIncludesExercise = true
                        return@Button
                    }
                    require(operation == null && !dirty) {
                        "Add, update or clear the current set before saving."
                    }
                    val exercises =
                        draftBlocks().map { block ->
                            val id = block.substringBefore('\t')
                            val definition =
                                editing
                                    ?.exercises()
                                    ?.firstOrNull { it.exercise().id() == id }
                                    ?.exercise() ?: s.exercises.first { it.id() == id }
                            StrengthSession.ExerciseSets(
                                definition,
                                block.substringAfter('\t').split(';').map(::decodeSet),
                            )
                        }
                    require(exercises.isNotEmpty()) { "Add at least one completed set." }
                    val (start, duration) =
                        historicalStrengthTiming(
                            chosenDay,
                            minutes,
                            editing,
                            Instant.now(),
                            ZoneId.systemDefault(),
                        )
                    val actual =
                        StrengthSession(
                            workoutId,
                            start.toInstant(),
                            start.offset,
                            duration,
                            rpe.takeIf { it.isNotBlank() }?.toDouble(),
                            notes,
                            exercises,
                        )
                    saving = true
                    model.strength.saveStrength(actual, done, plannedDate)
                } catch (e: IllegalArgumentException) {
                    error = e.message ?: "Check workout values."
                }
            },
            enabled = !saving && !s.busy && (blocks.isNotEmpty() || sets.isNotEmpty() || dirty),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text("Finish workout")
        }
    }
}

@Composable
private fun SetInput(
    label: String,
    text: String,
    change: (String) -> Unit,
    modifier: Modifier,
    keyboard: KeyboardType = KeyboardType.Decimal,
) {
    StrengthEntryField(label, text, change, keyboard, modifier)
}

internal fun historicalStrengthTiming(
    date: LocalDate,
    minutes: String,
    editing: StrengthSession?,
    now: Instant,
    zone: ZoneId,
): Pair<OffsetDateTime, Duration> {
    require(date <= now.atZone(zone).toLocalDate()) { "Choose today or an earlier session date." }
    val previousDuration = editing?.duration()?.takeIf { editing.hasRecordedDuration() }
    val duration =
        when {
            minutes.isBlank() -> StrengthSession.UNRECORDED_DURATION
            previousDuration?.toMinutes()?.toString() == minutes -> previousDuration
            else ->
                Duration.ofMinutes(
                    minutes.toLong().also {
                        require(it in 1..720) { "Enter 1–720 minutes or leave duration blank." }
                    }
                )
        }
    val original =
        editing?.startedAt()?.atOffset(editing.offset())?.takeIf { it.toLocalDate() == date }
    val start =
        original
            ?: if (date == now.atZone(zone).toLocalDate()) {
                maxOf(date.atStartOfDay(zone).toInstant(), now.minus(duration))
                    .atZone(zone)
                    .toOffsetDateTime()
            } else date.atTime(12, 0).atZone(zone).toOffsetDateTime()
    require(start.toInstant().plus(duration) <= now) {
        "The session duration must fit before now on the selected day."
    }
    return start to duration
}

private fun encodeBlock(exercise: String, sets: List<ActualSet>) =
    "$exercise\t${sets.joinToString(";", transform = ::encodeSet)}"

private fun encodeSet(set: ActualSet) =
    listOf(
            set.id(),
            set.reps(),
            set.kilograms(),
            set.rpe(),
            set.warmUp(),
            set.durationSeconds(),
            set.distanceMetres(),
            set.repetitionsInReserve(),
            // 0.24 Part 7D details; an older draft line has only the eight fields above.
            set.setting()?.let(::escapeDraft),
            set.dropSet().takeIf { it },
            set.countBasis()?.name,
            set.loadBasis()?.name,
            set.configuration()?.let(::escapeDraft),
        )
        .joinToString("|") { it?.toString().orEmpty() }

private fun escapeDraft(text: String) =
    text.replace("%", "%25").replace("|", "%7C").replace(";", "%3B").replace("\t", "%09")

private fun unescapeDraft(text: String) =
    text.replace("%09", "\t").replace("%3B", ";").replace("%7C", "|").replace("%25", "%")

private fun decodeSet(line: String): ActualSet {
    val fields = line.split('|')
    return ActualSet(
        fields[0],
        fields[1].toInt(),
        fields[2].toDouble(),
        fields[3].toDoubleOrNull(),
        fields[4].toBooleanStrict(),
        fields[5].toLongOrNull(),
        fields[6].toDoubleOrNull(),
        fields[7].toDoubleOrNull(),
    )
        .let { set ->
            if (fields.size < 12) set
            else
                set.withDetails(
                    fields[8].ifEmpty { null }?.let(::unescapeDraft),
                    fields[9] == "true",
                    org.racedaydreams.domain.strength.ExerciseConventions.Count.entries
                        .firstOrNull { it.name == fields[10] },
                    org.racedaydreams.domain.strength.ExerciseConventions.Load.entries
                        .firstOrNull { it.name == fields[11] },
                ).withConfiguration(fields.getOrNull(12)?.takeIf { it.isNotEmpty() }?.let(::unescapeDraft))
        }
}

@Composable
private fun SavedExerciseActions(name: String, edit: () -> Unit, remove: () -> Unit) {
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
