package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.racedaydreams.coach.ChartHue
import org.racedaydreams.coach.ClockKeyboard
import org.racedaydreams.coach.CoachCard
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachLoading
import org.racedaydreams.coach.CoachPage
import org.racedaydreams.coach.CoachTextInput
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.coach.Discipline
import org.racedaydreams.coach.ExpressiveSection
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.HostDialogKeyboardDone
import org.racedaydreams.coach.Panel
import org.racedaydreams.coach.ScreenHeader
import org.racedaydreams.coach.SectionLabel
import org.racedaydreams.coach.SemanticCard
import org.racedaydreams.coach.Tile
import org.racedaydreams.coach.hostDialogKeyboard
import org.racedaydreams.coach.plural
import org.racedaydreams.coach.rememberHostDialogKeyboard
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.ExerciseMeasurements
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.WorkoutBlock

/** One reusable editor for frozen workout intentions. Set logging remains a separate flow. */
@Composable
fun SharedGymWorkoutBuilderScreen(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    onWorkout: () -> Unit,
    onBack: () -> Unit,
    formatExercise: (StrengthExercise) -> String,
    formatTarget: (GymWorkoutDefinition.Slot) -> String,
    formatNumber: (Double) -> String,
) {
    // Practice opens this page directly, so it cannot rely on Gym now having read saved workouts.
    LaunchedEffect(model) { if (model.state.value.loading) model.refresh() }
    val draft = state.builder
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingSlotId by rememberSaveable { mutableStateOf<String?>(null) }
    var addingTo by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val enabled = !state.loading && !state.busy && state.view?.pending() == null

    val exerciseCard: @Composable (GymWorkoutDefinition.Slot) -> Unit = { slot ->
        val index = draft.slots.indexOf(slot)
        key(slot.id()) {
            val name = slot.exercise().name()
            // The same exercise card as the generated workout and programme: number tile,
            // bold name and badge, short facts, then compact named actions.
            Panel(contentPadding = PaddingValues(16.dp)) {
                NumberedExerciseHeader(
                    index + 1,
                    name,
                    slot,
                    inBlock =
                        draft.structure?.blockOf(slot.id())?.kind?.let {
                            it != WorkoutBlock.Kind.SETS
                        } == true,
                )
                Text(
                    formatExercise(slot.exercise()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val facts =
                    org.racedaydreams.domain.presentation.StrengthPrescriptionText.supportingFacts(
                        slot
                    )
                if (slot.target() == null || facts.isEmpty()) Text(formatTarget(slot))
                else
                    Text(
                        facts.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                val supersetGroup = slot.supersetGroup()
                val block = draft.structure?.blockOf(slot.id())
                val next = draft.slots.getOrNull(index + 1)
                // Supersets belong to sets; a circuit already alternates its exercises.
                val canPair =
                    next != null &&
                        next.supersetGroup() == null &&
                        (block == null ||
                            block.kind == WorkoutBlock.Kind.SETS && next.id() in block.slotIds)
                if (supersetGroup != null) Text("Superset · record each movement separately")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NamedChipAction("Edit", "Edit $name", Glyph.TUNE, enabled) {
                        model.clearMessage()
                        editingSlotId = slot.id()
                        editorOpen = true
                    }
                    NamedChipAction(
                        "Duplicate",
                        "Duplicate $name",
                        Glyph.PLUS,
                        enabled && draft.slots.size < 100,
                    ) {
                        model.builder.builderDuplicate(slot.id())
                    }
                    if (supersetGroup != null) {
                        if (canPair)
                            NamedChipAction(
                                "Add next to superset",
                                "Add next exercise to superset",
                                Glyph.SWAP,
                                enabled,
                            ) {
                                model.builder.builderExtend(slot.id())
                            }
                        NamedChipAction(
                            "Break superset",
                            "Break this superset",
                            Glyph.CROSS,
                            enabled,
                        ) {
                            model.builder.builderUngroup(supersetGroup)
                        }
                    } else if (canPair)
                        NamedChipAction(
                            "Pair with next",
                            "Pair with next exercise",
                            Glyph.SWAP,
                            enabled,
                        ) {
                            model.builder.builderPair(slot.id())
                        }
                    ArrangeActions(
                        name,
                        enabled,
                        if (draft.layout().canMove(slot.id(), -1)) {
                            { model.builder.builderMove(slot.id(), -1) }
                        } else null,
                        if (draft.layout().canMove(slot.id(), 1)) {
                            { model.builder.builderMove(slot.id(), 1) }
                        } else null,
                        { model.builder.builderRemove(slot.id()) },
                    )
                }
            }
        }
    }

    CoachPage {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Back to Gym now")
        }
        // Compact strength header; the screen's one filled action stays "Start this workout".
        ScreenHeader(
            discipline = Discipline.STRENGTH,
            glyph = Glyph.DUMBBELL,
            eyebrow = "Your own workout",
            title = "Build a workout",
        )
        Text(
            "Choose the exercises and targets you want. Actual sets are entered when you train.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (draft.resumed)
            CoachCard {
                Text(
                    "Your unfinished workout is back. Carry on, or start again.",
                    Modifier.testTag("builder-resumed").semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
                TextButton(
                    { confirmReset = true },
                    Modifier.heightIn(min = 48.dp),
                    enabled = enabled,
                ) {
                    Text("Start again")
                }
            }
        if (state.loading) CoachLoading("Loading your workout…")
        state.error?.let { error -> SemanticCard(Tile.Warning) { Text(error) } }
        state.notice?.let { notice -> SemanticCard(Tile.Insight) { Text(notice) } }
        CoachTextInput("Workout name", draft.title, model.builder::builderTitle, enabled = enabled)
        SessionTimeSection(model, state, enabled)
        if (draft.structure != null) Unit
        else if (draft.slots.isEmpty()) {
            SemanticCard(Tile.Strength) {
                Text("Start with your first exercise", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Add an exercise, then choose working sets, a repetition range, duration or distance. You can also leave an exercise open."
                )
            }
        } else {
            val prescribedSets = draft.slots.mapNotNull { it.target()?.sets() }.sum()
            val openCount = draft.slots.count { it.target() == null }
            SectionLabel(
                title =
                    "${plural(draft.slots.size, "exercise")} · ${plural(prescribedSets, "planned set")}" +
                        if (openCount > 0) " · $openCount open" else "",
                glyph = Glyph.LIST,
                hue = ChartHue.PLUM,
            )
            if (draft.structure == null) draft.slots.forEach { exerciseCard(it) }
        }
        val addExercise: (String?) -> Unit = { blockId ->
            model.clearMessage()
            editingSlotId = null
            addingTo = blockId
            editorOpen = true
        }
        if (draft.structure != null)
            BuilderBlocks(model, state, enabled, exerciseCard) { addExercise(it) }
        else
            OutlinedButton(
                onClick = { addExercise(null) },
                enabled = enabled && draft.slots.size < 100,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Add exercise")
            }
        ExpressiveSection(title = "Your workout preview", glyph = Glyph.PLAY, hue = ChartHue.PLUM) {
            Text(
                if (draft.slots.isEmpty()) "Add at least one exercise to preview and save."
                else if (draft.structure != null) blockPreview(draft.layout())
                else
                    draft.slots.joinToString("\n") {
                        "${it.exercise().name()} · ${formatTarget(it)}"
                    }
            )
            Text(
                "A reference load is optional guidance. It never becomes an actual logged set automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = { model.builder.startBuilder(onWorkout) },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text("Start this workout")
        }
        OutlinedButton(
            onClick = model.builder::saveBuilderFavourite,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save as a favourite")
        }
        Text(
            "Saving keeps earlier versions of this workout and your training history.",
            style = MaterialTheme.typography.bodySmall,
        )
        TextButton(
            onClick = {
                if (draft.slots.isNotEmpty() || draft.title.isNotBlank()) confirmReset = true
                else model.builder.newBuilder()
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("New workout")
        }
    }

    if (editorOpen) {
        SharedGymSlotEditor(
            formatExercise = formatExercise,
            formatNumber = formatNumber,
            massUnit = state.massUnit,
            slot = draft.slots.firstOrNull { it.id() == editingSlotId },
            exercises = state.exercises,
            favourites = state.favouriteExerciseIds,
            recent =
                state.recent
                    .flatMap { session -> session.exercises().map { it.exercise().id() } }
                    .distinct(),
            archived = state.archivedExerciseIds,
            ownNames = state.exerciseNames,
            excluded = state.excludedExerciseIds,
            error = state.error,
            blockKind =
                (editingSlotId?.let { draft.structure?.blockOf(it) }
                        ?: draft.structure?.block(addingTo))
                    ?.kind,
            onDismiss = {
                editorOpen = false
                model.clearMessage()
            },
            onSave = { exercise, input ->
                if (model.builder.builderPutSlot(editingSlotId, exercise, input, addingTo))
                    editorOpen = false
            },
        )
    }
    if (confirmReset) {
        DestructiveConfirmation(
            "Start a new workout draft?",
            "This clears the current editor. Your favourites and recorded workouts remain.",
            "New draft",
            "Keep editing",
            {
                confirmReset = false
                model.builder.newBuilder()
            },
            { confirmReset = false },
        ) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text("Start a new workout draft?") },
                text = {
                    Text(
                        "This clears the current editor. Your favourites and recorded workouts remain."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmReset = false
                            model.builder.newBuilder()
                        }
                    ) {
                        Text("New draft")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) { Text("Keep editing") }
                },
            )
        }
    }
}

@Composable
fun SharedGymSlotEditor(
    slot: GymWorkoutDefinition.Slot?,
    exercises: List<StrengthExercise>,
    favourites: Set<String>,
    recent: List<String>,
    archived: Set<String>,
    ownNames: Map<String, List<String>>,
    excluded: Set<String>,
    error: String?,
    formatExercise: (StrengthExercise) -> String,
    formatNumber: (Double) -> String,
    allowOpen: Boolean = true,
    allowExerciseChange: Boolean = true,
    allowReferenceLoad: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (StrengthExercise, GymSlotInput) -> Unit,
    /** The reference load is entered in this unit and saved in kg (audit B-05). */
    massUnit: MassUnit = MassUnit.KG,
    /** 0.34: the kind of block the exercise is in; its rounds and rest then come from the block. */
    blockKind: WorkoutBlock.Kind? = null,
) {
    val inBlock = blockKind != null && blockKind != WorkoutBlock.Kind.SETS
    var measuredBy by
        rememberSaveable(slot?.id() ?: "new") {
            mutableStateOf(slot?.exercise()?.measurement()?.name)
        }
    var calories by
        rememberSaveable(slot?.id() ?: "new") {
            mutableStateOf(slot?.target()?.calories()?.toString() ?: "")
        }
    var ladder by
        rememberSaveable(slot?.id() ?: "new") {
            mutableStateOf(ladderText(slot?.target(), massUnit))
        }
    val identity = slot?.id() ?: "new"
    val target = slot?.target()
    var most by rememberSaveable(identity) { mutableStateOf(target?.mostInSeconds() != null) }
    var mostIn by
        rememberSaveable(identity) { mutableStateOf(GymSlotInput.clock(target?.mostInSeconds())) }
    var within by
        rememberSaveable(identity) { mutableStateOf(GymSlotInput.clock(target?.withinSeconds())) }
    var maximumSets by
        rememberSaveable(identity) {
            mutableStateOf(slot?.rule()?.maximumSets?.toString().orEmpty())
        }
    var optional by rememberSaveable(identity) { mutableStateOf(slot?.rule()?.optional == true) }
    var oneOf by rememberSaveable(identity) { mutableStateOf(slot?.rule()?.oneOf.orEmpty()) }
    var selectedId by rememberSaveable(identity) { mutableStateOf(slot?.exercise()?.id()) }
    var open by
        rememberSaveable(identity) { mutableStateOf(allowOpen && slot != null && target == null) }
    var sets by rememberSaveable(identity) { mutableStateOf(target?.sets()?.toString() ?: "3") }
    var minimumReps by
        rememberSaveable(identity) { mutableStateOf(target?.minimumReps()?.toString() ?: "") }
    var maximumReps by
        rememberSaveable(identity) { mutableStateOf(target?.maximumReps()?.toString() ?: "") }
    var seconds by
        rememberSaveable(identity) { mutableStateOf(target?.seconds()?.toString() ?: "") }
    var metres by
        rememberSaveable(identity) { mutableStateOf(target?.metres()?.let(formatNumber) ?: "") }
    var minimumEffort by
        rememberSaveable(identity) {
            mutableStateOf(target?.effort()?.minimum()?.let(formatNumber) ?: "")
        }
    var maximumEffort by
        rememberSaveable(identity) {
            mutableStateOf(target?.effort()?.maximum()?.let(formatNumber) ?: "")
        }
    var rir by
        rememberSaveable(identity) {
            mutableStateOf(target?.effort()?.scale() == GymWorkoutDefinition.EffortScale.RIR)
        }
    var rest by
        rememberSaveable(identity) { mutableStateOf(target?.restSeconds()?.toString() ?: "") }
    var reference by
        rememberSaveable(identity) {
            mutableStateOf(
                target?.referenceLoadKg()?.let {
                    if (massUnit == MassUnit.KG) formatNumber(it) else MassText.entry(it, massUnit)
                } ?: ""
            )
        }
    val selected =
        (exercises.firstOrNull { it.id() == selectedId }
                ?: slot?.exercise()?.takeIf { it.id() == selectedId }
                ?: RunSegment.exercise.takeIf { RunSegment.matches(selectedId) })
            ?.let { exercise ->
                ExerciseMeasurements.profiles(exercise.id())
                    .firstOrNull { it.name == measuredBy }
                    ?.let { ExerciseMeasurements.recordedBy(exercise, it) } ?: exercise
            }
    val keyboard = rememberHostDialogKeyboard()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // iOS: the dialog covers the navigation bar, so it draws its own Done while editing.
        Surface(
            Modifier.fillMaxSize().hostDialogKeyboard(keyboard),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (selected == null)
                org.racedaydreams.coach.ExerciseChooser(
                    if (slot == null) "Add exercise" else "Choose another exercise",
                    { query ->
                        chooserFindings(
                            exercises,
                            query,
                            favourites,
                            recent,
                            archived,
                            excluded,
                            listOfNotNull(slot?.exercise()?.id()),
                            run = allowExerciseChange,
                            own = ownNames,
                        )
                    },
                    excluded,
                    onDismiss,
                    key = listOf(exercises, ownNames),
                ) { exercise ->
                    // Different exercises have different loading relationships. No target or
                    // reference moves over merely because they share an equipment type.
                    if (exercise.id() != slot?.exercise()?.id()) {
                        open = false
                        sets = "3"
                        minimumReps = ""
                        maximumReps = ""
                        seconds = ""
                        metres = ""
                        minimumEffort = ""
                        maximumEffort = ""
                        rir = false
                        rest = ""
                        reference = ""
                        calories = ""
                        ladder = ""
                        most = false
                        mostIn = ""
                        within = ""
                        maximumSets = ""
                        optional = false
                        oneOf = ""
                        measuredBy = null
                    }
                    selectedId = exercise.id()
                }
            else
                Box(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            if (slot == null) "Add exercise" else "Edit exercise",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() },
                        )
                        selected?.let {
                            SemanticCard(Tile.Strength) {
                                Text(it.name(), style = MaterialTheme.typography.titleLarge)
                                Text(formatExercise(it))
                                if (allowExerciseChange)
                                    TextButton(
                                        onClick = { selectedId = null },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("Choose another exercise")
                                    }
                            }
                        }
                        if (selected != null) {
                            HorizontalDivider()
                            if (allowOpen)
                                Row(Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = open,
                                        onCheckedChange = { open = it },
                                        modifier =
                                            Modifier.semantics {
                                                contentDescription = "Open exercise without targets"
                                            },
                                    )
                                    Column(Modifier.weight(1f).padding(top = 12.dp)) {
                                        Text("Open exercise")
                                        Text(
                                            "Choose sets and measurements while training.",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            if (!open) {
                                MeasuredByChoice(selected, true) { measuredBy = it.name }
                                if (inBlock)
                                    Text(
                                        "Enter what one round of this exercise is. The block sets the rounds and rest.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                else if (ladder.isBlank())
                                    GymBuilderField(
                                        sets,
                                        { sets = it },
                                        if (selected.id() == "rowing-machine") "Rowing bouts"
                                        else "Working sets",
                                        KeyboardType.Number,
                                    )
                                val measurement = selected.measurement()
                                if (measurement.usesReps() && ladder.isBlank()) {
                                    FlowRow(
                                        Modifier.selectableGroup().testTag("target-kind"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                                false to "A number of repetitions",
                                                true to "As many as possible in a time",
                                            )
                                            .forEach { (value, label) ->
                                                CoachFilterChip(
                                                    selected = most == value,
                                                    onClick = { most = value },
                                                    label = { Text(label) },
                                                )
                                            }
                                    }
                                    if (most) {
                                        GymBuilderField(
                                            mostIn,
                                            { mostIn = it },
                                            "Time · minutes:seconds",
                                            ClockKeyboard,
                                        )
                                        Text(
                                            "Stop when your form goes, even if time is left. You enter what you did.",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                if (measurement.usesReps() && ladder.isBlank() && !most) {
                                    GymBuilderField(
                                        minimumReps,
                                        { minimumReps = it },
                                        "Minimum repetitions",
                                        KeyboardType.Number,
                                    )
                                    GymBuilderField(
                                        maximumReps,
                                        { maximumReps = it },
                                        "Maximum repetitions",
                                        KeyboardType.Number,
                                    )
                                }
                                if (measurement.usesReps() && !most) {
                                    GymBuilderField(
                                        ladder,
                                        { ladder = it },
                                        "Ladder · optional",
                                        KeyboardType.Text,
                                    )
                                    Text(
                                        if (
                                            measurement.usesLoad() &&
                                                selected.mode() != StrengthExercise.Mode.BODYWEIGHT
                                        )
                                            "For repetitions that change from set to set, such as 10, 8, 6. Add a load with x: 10x60, 8x65."
                                        else
                                            "For repetitions that change from set to set, such as 10, 8, 6.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (measurement.usesCalories())
                                    GymBuilderField(
                                        calories,
                                        { calories = it },
                                        "Machine calories",
                                        KeyboardType.Number,
                                    )
                                if (measurement.usesDuration())
                                    GymBuilderField(
                                        seconds,
                                        { seconds = it },
                                        "Duration per set · seconds",
                                        KeyboardType.Number,
                                    )
                                if (measurement.usesDistance())
                                    GymBuilderField(
                                        metres,
                                        { metres = it },
                                        if (SetDetailsPolicy.distancePerDirection(selected.id()))
                                            "Distance per direction · metres"
                                        else "Distance per set · metres",
                                        KeyboardType.Decimal,
                                    )
                                if (!measurement.usesDuration() && !most)
                                    GymBuilderField(
                                        within,
                                        { within = it },
                                        "Finish within · minutes:seconds, optional",
                                        ClockKeyboard,
                                    )
                                if (inBlock) {
                                    if (blockKind != WorkoutBlock.Kind.ROUNDS)
                                        GymBuilderField(
                                            maximumSets,
                                            { maximumSets = it },
                                            "Stop after this many sets · optional",
                                            KeyboardType.Number,
                                        )
                                    GymBuilderField(
                                        oneOf,
                                        { oneOf = it },
                                        "Choice group · optional",
                                        KeyboardType.Text,
                                    )
                                    Text(
                                        "Give two exercises the same group name to do only one of them.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Row(Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = optional,
                                        onCheckedChange = { optional = it },
                                        modifier =
                                            Modifier.semantics {
                                                contentDescription = "Optional exercise"
                                            },
                                    )
                                    Text(
                                        "Optional exercise: leaving it out is not missed work",
                                        Modifier.weight(1f).padding(top = 12.dp),
                                    )
                                }
                                Text(
                                    "Intensity guidance · optional",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "Leave both effort fields blank to train without an effort target.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (measurement.usesReps()) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { rir = false },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            enabled = rir,
                                        ) {
                                            Text(if (!rir) "RPE selected" else "Use RPE")
                                        }
                                        OutlinedButton(
                                            onClick = { rir = true },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            enabled = !rir,
                                        ) {
                                            Text(if (rir) "RIR selected" else "Use RIR")
                                        }
                                    }
                                }
                                val effortLabel =
                                    if (rir && measurement.usesReps()) "RIR" else "RPE"
                                GymBuilderField(
                                    minimumEffort,
                                    { minimumEffort = it },
                                    "Minimum $effortLabel · optional",
                                    KeyboardType.Decimal,
                                )
                                GymBuilderField(
                                    maximumEffort,
                                    { maximumEffort = it },
                                    "Maximum $effortLabel · optional",
                                    KeyboardType.Decimal,
                                )
                                if (!inBlock)
                                    GymBuilderField(
                                        rest,
                                        { rest = it },
                                        "Rest between sets · seconds, optional",
                                        KeyboardType.Number,
                                    )
                                if (
                                    allowReferenceLoad &&
                                        measurement.usesLoad() &&
                                        selected.mode() != StrengthExercise.Mode.BODYWEIGHT
                                ) {
                                    GymBuilderField(
                                        reference,
                                        { reference = it },
                                        "Reference load · ${MassText.symbol(massUnit)}, optional",
                                        KeyboardType.Decimal,
                                    )
                                    Text(
                                        "A reference is guidance only. You will enter the actual load when training.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            error?.let { SemanticCard(Tile.Warning) { Text(it) } }
                            Button(
                                onClick = {
                                    onSave(
                                        selected,
                                        GymSlotInput(
                                            open,
                                            sets,
                                            minimumReps,
                                            maximumReps,
                                            seconds,
                                            metres,
                                            minimumEffort,
                                            maximumEffort,
                                            rir && selected.measurement().usesReps(),
                                            rest,
                                            referenceKilogramsText(reference, massUnit),
                                            calories,
                                            if (most) "" else ladder,
                                            if (most) mostIn.ifBlank { "0" } else "",
                                            within,
                                            if (inBlock) maximumSets else "",
                                            optional,
                                            if (inBlock) oneOf else "",
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            ) {
                                Text("Save exercise")
                            }
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Cancel")
                        }
                    }
                    HostDialogKeyboardDone(
                        keyboard,
                        Modifier.align(Alignment.TopEnd)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                            )
                            .padding(8.dp),
                    )
                }
        }
    }
}

@Composable
private fun GymBuilderField(
    value: String,
    change: (String) -> Unit,
    label: String,
    keyboard: KeyboardType,
) {
    CoachTextInput(label, value, change, keyboard = keyboard)
}
