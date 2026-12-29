@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.racedaydreams.coach.CoachBusy
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachLoading
import org.racedaydreams.coach.CoachPage
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.CoachTextInput
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.GlyphIcon
import org.racedaydreams.coach.HostDialogTitle
import org.racedaydreams.coach.SemanticCard
import org.racedaydreams.coach.Tile
import org.racedaydreams.coach.WhyDetails
import org.racedaydreams.coach.hostDialogKeyboard
import org.racedaydreams.coach.rememberHostDialogKeyboard
import org.racedaydreams.domain.preparation.PreparationText
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningAnalytics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.ExerciseSubstitutionEngine
import org.racedaydreams.domain.strength.GymExecution
import org.racedaydreams.domain.strength.GymRestTimer
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/** The screen displays acknowledged evidence; the shared coordinator owns all workout timing. */
@Composable
fun SharedGymWorkoutScreen(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    onBack: () -> Unit,
    formatElapsed: (Long) -> String,
    formatActual: (StrengthSession.SetEntry, StrengthExercise) -> String,
    formatExercise: (StrengthExercise) -> String,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    formatAssociationDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    restControls:
        @Composable
        (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot, Boolean) -> Unit,
    /** Opens an exercise's guide (0.26 Part 9E); null hides the preparation "Guide" links. */
    onGuide: ((String) -> Unit)? = null,
    /**
     * Opens an existing mobility routine after a finished workout (0.26 Part 9E, D-6); null hides
     * the shortcut. It reuses the existing routines and makes no recovery claim.
     */
    onMobility: ((String) -> Unit)? = null,
    /** 0.28 UX26-015: the exercise's existing guide artwork; null on platforms without it. */
    exerciseThumbnail: (@Composable (String) -> Unit)? = null,
    /** 0.34: gives the chosen signal when an interval or block changes; null hides the choice. */
    onCue: ((org.racedaydreams.storage.BlockCues) -> Unit)? = null,
) {
    var chooseExercise by rememberSaveable { mutableStateOf(false) }
    var confirmRemoval by rememberSaveable { mutableStateOf<String?>(null) }
    var discardConfirmation by rememberSaveable { mutableStateOf(false) }
    val execution = state.view?.observed()
    val pending = state.view?.pending() != null || state.association?.pending() != null
    val enabled = !state.loading && !state.busy && !pending
    val active = execution?.status() == GymExecution.Status.ACTIVE
    val terminal =
        execution?.status() == GymExecution.Status.FINISHED ||
            execution?.status() == GymExecution.Status.DISCARDED
    val slot = execution?.slots()?.firstOrNull { it.id() == execution.selectedSlotId() }
    var effortDetails by rememberSaveable(execution?.id(), slot?.id()) { mutableStateOf(false) }
    val currentSets =
        remember(execution?.actualSets(), slot) {
            execution?.actualSets()?.filter {
                slot != null && it.slotId() == slot.id() && it.exercise() == slot.exercise()
            } ?: emptyList()
        }
    val beforeSwap =
        remember(execution?.actualSets(), slot) {
            execution?.actualSets()?.filter {
                slot != null && it.slotId() == slot.id() && it.exercise() != slot.exercise()
            } ?: emptyList()
        }

    CoachPage {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                if (terminal) "Back to Strength" else "Back to Gym now",
                style = MaterialTheme.typography.labelLarge,
            )
        }
        if (state.loading) CoachLoading("Loading your workout…")
        else if (state.busy) CoachBusy("Saving")
        state.error?.let { SemanticCard(Tile.Warning) { Text(it) } }
        state.notice?.let { SemanticCard(Tile.Insight) { Text(it) } }
        if (pending) SharedGymPendingWriteCard(model, enabled = !state.busy)

        if (execution == null) {
            if (!pending) {
                SemanticCard(Tile.Insight) {
                    Text("Choose a workout, or continue an unfinished one, in Gym now.")
                    Text(
                        "After an interruption, review the saved workout before restarting its timer."
                    )
                }
            }
        } else if (terminal) {
            GymCompletion(
                execution = execution,
                state = state,
                model = model,
                enabled = enabled,
                formatElapsed = formatElapsed,
                formatActual = formatActual,
                formatTarget = formatTarget,
                formatAssociationDate = formatAssociationDate,
                onBack = onBack,
                onMobility = onMobility,
            )
        } else {
            val activeTime = formatElapsed(execution.activeMillis())
            StrengthWorkoutTitle(
                execution.prescription()?.title() ?: "Gym workout",
                caption = {
                    StrengthStatusPill(gymStatusLabel(execution.status()), active)
                    Text(
                        gymOriginLabel(execution.origin()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailing = {
                    // One clock: active training time. Recorded elapsed time lives in the summary.
                    Text(
                        activeTime,
                        style =
                            MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                        maxLines = 1,
                        softWrap = false,
                        modifier =
                            Modifier.semantics { contentDescription = "Workout time $activeTime" },
                    )
                },
            )
            if (execution.status() == GymExecution.Status.RECOVERY_REQUIRED)
            // Reassurance, not an error (UX26-023).
            SemanticCard(Tile.Progress) {
                    Text(
                        "Your saved sets are safe. Time while the workout was interrupted isn't counted. Resume when you're ready."
                    )
                }

            // 0.26.1 diagnostics (UX26-001): record why the section is or is not shown, once per
            // workout/result change rather than per recomposition.
            val preparationKey = state.preparation?.workoutKey
            androidx.compose.runtime.LaunchedEffect(execution.id(), preparationKey, active) {
                org.racedaydreams.domain.diagnostics.Diagnostics.record(
                    org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PREPARATION,
                    "strength_preparation_display",
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.COMPLETED,
                    context =
                        mapOf(
                            "shown" to (preparationKey == execution.id()),
                            "reason" to
                                when {
                                    preparationKey == null -> "no-result-yet-or-not-generated"
                                    preparationKey != execution.id() -> "result-for-other-workout"
                                    else -> "section-rendered"
                                },
                            "active" to active,
                            "status" to execution.status().name,
                        ),
                )
            }
            // 0.26 Part 9E: optional preparation, collapsed. It never blocks the workout.
            state.preparation
                ?.takeIf { it.workoutKey == execution.id() }
                ?.let { preparation ->
                    org.racedaydreams.coach.PreparationSection(
                        options = preparation.options,
                        preference = preparation.preference,
                        progress = preparation.progress,
                        onProgress = model.preparation::preparationProgress,
                        tile = Tile.Strength,
                        recordedWarmUpExercises = preparation.recordedWarmUps,
                        massUnit = state.massUnit,
                        enabled = enabled,
                        onGuide = onGuide,
                        onUseWarmUpStep = if (active) model.preparation::useWarmUpStep else null,
                        // Once training has begun it steps back; it can still be opened.
                        quiet =
                            execution.blocks().isNotEmpty() || execution.actualSets().isNotEmpty(),
                    )
                }

            if (active) LiveBlocks(model, state, execution, enabled, onCue)
            // 0.34: while a block is open, only its exercises and unplanned ones are offered.
            val openBlock =
                execution.openBlock()?.let {
                    execution.prescription()?.structure()?.block(it.blockId)
                }
            val shownSlots =
                if (openBlock == null) execution.slots()
                else
                    execution.slots().filter {
                        it.id() in openBlock.slotIds ||
                            execution.prescription()?.structure()?.blockOf(it.id()) == null
                    }

            // Exercise navigation once there is more than one exercise; Add exercise ends the
            // strip.
            val byParts =
                openBlock != null &&
                    org.racedaydreams.domain.strength.BlockParts.applies(
                        openBlock,
                        execution.slots(),
                    )
            if (execution.slots().size > 1 && !byParts)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (execution.slots().size > 1)
                        for (exerciseSlot in shownSlots) {
                            val current = exerciseSlot.id() == execution.selectedSlotId()
                            CoachFilterChip(
                                selected = current,
                                // The current exercise stays visibly selected rather than greyed
                                // out.
                                enabled = enabled && active,
                                onClick = { if (!current) model.select(exerciseSlot.id()) },
                                label = { Text(exerciseSlot.exercise().name()) },
                            )
                        }
                    if (active)
                        StrengthChipAction(
                            "Add exercise",
                            Glyph.PLUS,
                            onClick = { chooseExercise = true },
                            enabled = enabled && execution.slots().size < 100,
                        )
                }

            // 0.35: runs and stations are entered where they are timed.
            if (slot != null && !byParts) {
                val previous =
                    remember(state.recent, slot.exercise(), execution.id()) {
                        state.recent
                            .asSequence()
                            .filter { it.id() != execution.id() }
                            .mapNotNull { session ->
                                val sets =
                                    session
                                        .exercises()
                                        .filter {
                                            ExerciseCatalog.sameDefinition(
                                                it.exercise(),
                                                slot.exercise(),
                                            )
                                        }
                                        .flatMap { it.sets() }
                                        .filterNot { it.warmUp() }
                                if (sets.isEmpty()) null else sets
                            }
                            .firstOrNull()
                    }
                val working = currentSets.count { it.actual().countsAsWorkingSet() }
                val target = slot.target()
                val countsAsStrength =
                    ExerciseCatalog.countsTowardsStrengthAnalytics(slot.exercise().id())
                val singular = if (countsAsStrength) "working set" else "bout"
                val plural = if (countsAsStrength) "working sets" else "bouts"
                val slotBlock =
                    execution.prescription()?.structure()?.blockOf(slot.id())?.takeIf {
                        it.kind != org.racedaydreams.domain.strength.WorkoutBlock.Kind.SETS
                    }
                val progress =
                    if (slotBlock != null)
                        "$working ${if (working == 1) "effort" else "efforts"} saved in ${slotBlock.title}"
                    else if (target == null)
                        "$working ${if (working == 1) singular else plural} saved"
                    else "$working of ${target.sets()} $plural"
                val position =
                    if (execution.slots().size > 1)
                        "Exercise ${execution.slots().indexOf(slot) + 1} of ${execution.slots().size} · "
                    else ""
                exerciseThumbnail?.let { thumbnail ->
                    Box(
                        Modifier.clickable(
                                enabled = onGuide != null,
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClickLabel = "Open the exercise guide",
                            ) {
                                onGuide?.invoke(slot.exercise().id())
                            }
                            .semantics {
                                contentDescription = "${slot.exercise().name()} guide illustration"
                            }
                    ) {
                        thumbnail(slot.exercise().id())
                    }
                }
                StrengthExerciseHeader(
                    slot.exercise().name(),
                    previous?.lastOrNull()?.let { formatActual(it, slot.exercise()) },
                    progress = position + progress,
                    target =
                        target?.let {
                            if (slotBlock != null && it.ladder().isEmpty())
                                "Target each round: " +
                                    org.racedaydreams.domain.presentation.StrengthPrescriptionText
                                        .task(it, slot.exercise().id())
                            else
                                org.racedaydreams.domain.presentation.StrengthPrescriptionText
                                    .compactTarget(it, slot.exercise().id())
                        },
                ) {
                    if (active)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                            verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
                        ) {
                            StrengthChipAction(
                                "Swap exercise",
                                Glyph.SWAP,
                                onClick = {
                                    model.substitutions.openSubstitutions(
                                        ExerciseSubstitutionEngine.Reason.ALTERNATIVES
                                    )
                                },
                                enabled = enabled,
                            )
                            TextButton(
                                onClick = {
                                    model.substitutions.openSubstitutions(
                                        ExerciseSubstitutionEngine.Reason.EQUIPMENT_BUSY
                                    )
                                },
                                enabled = enabled,
                                modifier = Modifier.heightIn(min = CoachSpace.Touch),
                            ) {
                                Text("Equipment busy?")
                            }
                        }
                }

                if (active && slot.supersetGroup() != null)
                    SemanticCard(Tile.Strength) {
                        Text("Superset", style = MaterialTheme.typography.titleMedium)
                        val next = org.racedaydreams.domain.strength.GymSupersets.next(execution)
                        Text(
                            execution
                                .slots()
                                .filter { it.supersetGroup() == slot.supersetGroup() }
                                .mapIndexed { index, movement ->
                                    "${index+1}. ${movement.exercise().name()}"
                                }
                                .joinToString("\n")
                        )
                        Text(
                            next?.instruction()
                                ?: "No further movement is suggested in this group. Skips are not recorded as completed sets.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (next != null && next.slotId() != slot.id())
                            Button(onClick = model::nextSuperset, enabled = enabled) {
                                Text("Continue to next movement · round ${next.round()}")
                            }
                        else if (next != null)
                            Text(
                                "Log this movement's set below, then continue to the next.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                        ) {
                            TextButton(onClick = model::skipMovement, enabled = enabled) {
                                Text("Skip this movement today")
                            }
                            TextButton(onClick = model::breakSuperset, enabled = enabled) {
                                Text("Use ordinary exercises today")
                            }
                        }
                    }

                val timerVisible =
                    state.restTimer?.phase() in
                        setOf(GymRestTimer.Phase.RUNNING, GymRestTimer.Phase.PAUSED)
                if (active && timerVisible) restControls(slot, enabled)

                // The set workspace: saved sets and the set being entered share one table.
                val profile = slot.exercise().measurement()
                val hasLoad =
                    profile.usesLoad() && slot.exercise().mode() != StrengthExercise.Mode.BODYWEIGHT
                val symbol = org.racedaydreams.domain.presentation.MassText.symbol(state.massUnit)
                val canEdit = enabled && active
                val nextPrevious =
                    previous?.getOrNull(working)
                        ?: previous?.lastOrNull().takeIf { working >= (previous?.size ?: 0) }
                SetEquipmentChoice(
                    slot.exercise().id(),
                    state.form,
                    canEdit,
                    update = model::updateForm,
                )
                MeasuredByChoice(slot.exercise(), canEdit && state.editingSetId == null) {
                    model.measureBy(it)
                }
                val entryProblem =
                    org.racedaydreams.domain.presentation.EntryNumbers.setProblem(
                        slot.exercise().measurement(),
                        hasLoad,
                        state.form.kilograms,
                        state.form.repetitions,
                        state.form.seconds,
                        state.form.metres,
                        state.form.effort,
                        calories = state.form.measures.calories,
                    ) ?: state.form.measures.problem(slot.exercise())
                // 0.28 UX26-032: a saved set can be corrected in place or removed.
                val editingIndex =
                    currentSets
                        .indexOfFirst { it.actual().id() == state.editingSetId }
                        .takeIf { it >= 0 }
                val correcting = editingIndex != null
                StrengthSetTable(
                    slot.exercise(),
                    state.massUnit,
                    currentSets.map { it.actual() },
                    StrengthRowState.SAVED,
                    modifier =
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("gym-set-workspace"),
                    previous = previous.orEmpty(),
                    badges = setBadges(state.recognised),
                    editing = editingIndex,
                    onEdit =
                        if (canEdit && !correcting)
                            { index -> model.beginEditSet(currentSets[index].actual().id()) }
                        else null,
                    actions =
                        if (canEdit && !correcting)
                            { index ->
                                TextButton(
                                    onClick = { confirmRemoval = currentSets[index].actual().id() },
                                    modifier =
                                        Modifier.heightIn(min = CoachSpace.Touch)
                                            .testTag("gym-remove-set-${index + 1}"),
                                ) {
                                    Text("Remove set ${index + 1}")
                                }
                            }
                        else null,
                    entry =
                        StrengthSetEntry(
                            replaces = editingIndex,
                            number = (editingIndex ?: currentSets.size) + 1,
                            previous =
                                nextPrevious?.let {
                                    strengthCompactPrevious(slot.exercise(), state.massUnit, it)
                                },
                            load =
                                if (hasLoad)
                                    StrengthEntryCell(
                                        "Actual load" +
                                            (SetDetailsPolicy.loadEntryQualifier(
                                                    slot.exercise().id(),
                                                    state.form.loadBasis,
                                                    state.form.configuration,
                                                )
                                                ?.let { ", $it" }
                                                .orEmpty()) +
                                            " · $symbol",
                                        state.form.kilograms,
                                        { value ->
                                            model.updateForm { it.copy(kilograms = value) }
                                        },
                                        KeyboardType.Decimal,
                                    )
                                else null,
                            amounts =
                                listOfNotNull(
                                    StrengthEntryCell(
                                            repetitionsLabel(slot.exercise().id()),
                                            state.form.repetitions,
                                            { value ->
                                                model.updateForm { it.copy(repetitions = value) }
                                            },
                                            KeyboardType.Number,
                                        )
                                        .takeIf { profile.usesReps() },
                                    StrengthEntryCell(
                                            "Actual duration · seconds",
                                            state.form.seconds,
                                            { value ->
                                                model.updateForm { it.copy(seconds = value) }
                                            },
                                            KeyboardType.Number,
                                        )
                                        .takeIf { profile.usesDuration() },
                                    StrengthEntryCell(
                                            if (
                                                SetDetailsPolicy.distancePerDirection(
                                                    slot.exercise().id()
                                                )
                                            )
                                                "Actual distance · metres per direction"
                                            else "Actual distance · metres",
                                            state.form.metres,
                                            { value ->
                                                model.updateForm { it.copy(metres = value) }
                                            },
                                            KeyboardType.Decimal,
                                        )
                                        .takeIf { profile.usesDistance() },
                                    StrengthEntryCell(
                                            "Machine calories",
                                            state.form.measures.calories,
                                            { value ->
                                                model.updateForm {
                                                    it.copy(
                                                        measures =
                                                            it.measures.copy(calories = value)
                                                    )
                                                }
                                            },
                                            KeyboardType.Number,
                                        )
                                        .takeIf { profile.usesCalories() },
                                ),
                            commitLabel = if (correcting) "Save correction" else "Save actual set",
                            onCommit = model::saveSet,
                            enabled = canEdit,
                            canCommit = canEdit && entryProblem == null,
                            // Also a refused save: its reason belongs with the set, not only at
                            // the top of the page (ACC-02).
                            problem = entryProblem ?: state.error,
                        ),
                )
                if (measuresLead(slot.exercise()))
                    MeasureFields(slot.exercise(), state.form.measures, canEdit) { typed ->
                        model.updateForm { it.copy(measures = typed) }
                    }
                // 0.28 UX26-015: the next exercise is offered, never forced. It is the next slot
                // in order that still has prescribed sets to do; the rest timer is unaffected.
                if (active && !correcting) {
                    val slots = execution.slots()
                    val here = slots.indexOf(slot)
                    val next =
                        if (slotBlock != null)
                            org.racedaydreams.domain.strength.WorkoutBlocks.nextStation(
                                    slotBlock,
                                    execution.actualSets(),
                                )
                                ?.let { id -> slots.firstOrNull { it.id() == id } }
                                ?.takeIf { it.id() != slot.id() }
                        else
                            (slots.drop(here + 1) + slots.take(maxOf(0, here))).firstOrNull { other
                                ->
                                val done =
                                    execution.actualSets().count {
                                        it.slotId() == other.id() &&
                                            it.actual().countsAsWorkingSet()
                                    }
                                other.id() != slot.id() && done < (other.target()?.sets() ?: 1)
                            }
                    if (next != null)
                        StrengthChipAction(
                            "Next: ${next.exercise().name()}",
                            Glyph.CHEVRON,
                            onClick = { model.select(next.id()) },
                            enabled = enabled,
                            modifier = Modifier.testTag("gym-next-exercise"),
                        )
                }
                if (correcting)
                    StrengthChipAction(
                        "Cancel correction",
                        Glyph.BACK,
                        onClick = model::cancelEditSet,
                        enabled = !state.busy,
                    )
                confirmRemoval?.let { removing ->
                    val index = currentSets.indexOfFirst { it.actual().id() == removing }
                    val stages =
                        if (index < 0 || currentSets[index].actual().dropSet()) 0
                        else
                            currentSets
                                .drop(index + 1)
                                .takeWhile { it.actual().dropSet() && !it.actual().warmUp() }
                                .size
                    AlertDialog(
                        onDismissRequest = { confirmRemoval = null },
                        title = { Text("Remove set ${index + 1}?") },
                        text = {
                            Text(
                                "The set is removed from this workout" +
                                    (if (stages > 0)
                                        ", with its ${if (stages == 1) "drop stage" else "$stages drop stages"}"
                                    else "") +
                                    ". Set counts, completion, volume and records will use the remaining sets."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    confirmRemoval = null
                                    model.removeSet(removing)
                                }
                            ) {
                                Text("Remove set")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmRemoval = null }) { Text("Keep set") }
                        },
                    )
                }
                // Repeat the last saved set, or last time's matching set, with one tap.
                val repeat = currentSets.lastOrNull()?.actual() ?: nextPrevious
                val formEmpty =
                    state.form.kilograms.isBlank() &&
                        state.form.repetitions.isBlank() &&
                        state.form.seconds.isBlank() &&
                        state.form.metres.isBlank() &&
                        state.form.measures.copy(sledIncluded = null, target = "").isBlank()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
                ) {
                    if (canEdit && formEmpty && repeat != null) {
                        val compact =
                            strengthCompactPrevious(slot.exercise(), state.massUnit, repeat)
                        StrengthChipAction(
                            if (currentSets.isEmpty()) "Use last time · $compact"
                            else "Repeat · $compact",
                            Glyph.PLUS,
                            onClick = {
                                model.updateForm {
                                    it.copy(
                                        kilograms =
                                            if (hasLoad)
                                                org.racedaydreams.domain.presentation.MassText
                                                    .number(repeat.kilograms(), state.massUnit)
                                            else it.kilograms,
                                        loadBasis = repeat.loadBasis()?.name ?: it.loadBasis,
                                        configuration = repeat.configuration(),
                                        repetitions =
                                            if (profile.usesReps()) repeat.reps().toString()
                                            else it.repetitions,
                                        seconds =
                                            repeat.durationSeconds()?.toString() ?: it.seconds,
                                        metres =
                                            repeat.distanceMetres()?.let {
                                                org.racedaydreams.domain.presentation
                                                    .StrengthPrescriptionText
                                                    .number(it)
                                            } ?: it.metres,
                                        measures =
                                            repeat.mainCalories()?.let { shown ->
                                                it.measures.copy(calories = shown.toString())
                                            } ?: it.measures,
                                    )
                                }
                            },
                        )
                    }
                    if (
                        canEdit &&
                            hasLoad &&
                            org.racedaydreams.domain.strength.PlateCalculator.applies(
                                slot.exercise().id(),
                                state.form.loadBasis,
                            )
                    )
                        PlateCalculatorAction(
                            state.form.kilograms,
                            state.massUnit,
                            state.plates,
                            enabled,
                            model::savePlates,
                        ) { weight ->
                            model.updateForm { it.copy(kilograms = weight) }
                        }
                    // With one exercise, the next one is added after its sets, where the athlete
                    // is.
                    if (active && execution.slots().size <= 1)
                        StrengthChipAction(
                            "Add exercise",
                            Glyph.PLUS,
                            onClick = { chooseExercise = true },
                            enabled = enabled && execution.slots().size < 100,
                        )
                }
                if (active)
                    GymSetOptions(
                        exerciseId = slot.exercise().id(),
                        hasLoad = hasLoad,
                        form = state.form,
                        enabled = canEdit,
                        update = model::updateForm,
                    )
                if (!active)
                    Text(
                        "Resume the workout to log another set.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                StrengthDetailsToggle(
                    if (state.form.warmUp) "Warm-up set · effort options"
                    else "Warm-up and effort (optional)",
                    effortDetails,
                ) {
                    effortDetails = !effortDetails
                }
                if (effortDetails)
                    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
                        if (profile.usesReps()) {
                            FlowRow(
                                Modifier.selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                            ) {
                                listOf(false, true).forEach { useRir ->
                                    val selected = state.form.rir == useRir
                                    val scale = if (useRir) "RIR" else "RPE"
                                    CoachFilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (!selected)
                                                model.updateForm { it.copy(rir = useRir) }
                                        },
                                        label = { Text(if (selected) scale else "Use $scale") },
                                        enabled = canEdit,
                                    )
                                }
                            }
                        }
                        GymActualField(
                            state.form.effort,
                            { value -> model.updateForm { it.copy(effort = value) } },
                            if (state.form.rir && profile.usesReps()) "RIR · optional"
                            else "RPE · optional",
                            KeyboardType.Decimal,
                            canEdit,
                        )
                        Text(
                            if (state.form.rir && profile.usesReps())
                                "Reps you could still have done. Leave blank if unsure."
                            else "How hard the set felt, 1–10. Leave blank if unsure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        org.racedaydreams.coach.GlossaryLink(
                            listOf(
                                org.racedaydreams.domain.presentation.TrainingGlossary.Term.RIR,
                                org.racedaydreams.domain.presentation.TrainingGlossary.Term.RPE,
                                org.racedaydreams.domain.presentation.TrainingGlossary.Term
                                    .WARM_UP_SET,
                                org.racedaydreams.domain.presentation.TrainingGlossary.Term
                                    .WORKING_SET,
                                org.racedaydreams.domain.presentation.TrainingGlossary.Term.DROP_SET,
                            )
                        )
                        if (!measuresLead(slot.exercise()))
                            MeasureFields(slot.exercise(), state.form.measures, canEdit) { typed ->
                                model.updateForm { it.copy(measures = typed) }
                            }
                        // The whole row toggles, announced as one checkbox with its explanation.
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = state.form.warmUp,
                                    enabled = canEdit,
                                    role = Role.Checkbox,
                                    onValueChange = { value ->
                                        model.updateForm { it.copy(warmUp = value) }
                                    },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(
                                checked = state.form.warmUp,
                                onCheckedChange = null,
                                enabled = canEdit,
                            )
                            Column(Modifier.weight(1f)) {
                                Text("Warm-up set")
                                Text(
                                    "Not counted in working sets or personal bests.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                if (active && !timerVisible) restControls(slot, enabled)
                if (active)
                    GymWarmupGuidanceCard(
                        slotId = slot.id(),
                        exerciseId = slot.exercise().id(),
                        sets = state.preparation?.warmUpFor(slot.id()),
                        unavailableReason =
                            state.preparation
                                ?.takeIf { it.workoutKey == execution.id() }
                                ?.warmUpUnavailableReason(
                                    slot.id(),
                                    slot.exercise().name(),
                                    slot.exercise().measurement().usesLoad(),
                                    currentSets.any { !it.actual().warmUp() },
                                ) ?: GymWarmupReasons.GENERATING,
                        recorded = currentSets.any { it.actual().warmUp() },
                        enabled = canEdit,
                        massUnit = state.massUnit,
                        onUse = model.preparation::useWarmUpStep,
                        onOwn = { model.updateForm { it.copy(warmUp = true, dropSet = false) } },
                    )

                // Prescription, technique cues, last workout and plan provenance: on request.
                WhyDetails("Exercise details") {
                    SharedPlainWorkoutTarget(slot, formatTarget)
                    Text(
                        formatExercise(slot.exercise()),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (previous != null && previous.size > 1) {
                        Text("Last time", style = MaterialTheme.typography.titleSmall)
                        StrengthSetTable(
                            slot.exercise(),
                            state.massUnit,
                            previous.take(6),
                            StrengthRowState.PREVIOUS,
                        )
                        if (previous.size > 6)
                            Text("${previous.size - 6} more $plural in that workout")
                    }
                    if (execution.origin() == GymExecution.Origin.PLANNED)
                        Text(
                            "From your programme (version ${execution.source()?.revision()}). Your programme isn't changed by what you log here.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    else
                        Text(
                            "This workout is separate from your programme.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                }

                if (beforeSwap.isNotEmpty()) {
                    SemanticCard(Tile.Neutral) {
                        Text("Before this swap", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "These sets keep their original exercise and don't count toward the replacement.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        beforeSwap
                            .groupBy { it.exercise() }
                            .forEach { (exercise, sets) ->
                                Text(exercise.name(), style = MaterialTheme.typography.titleSmall)
                                StrengthSetTable(
                                    exercise,
                                    state.massUnit,
                                    sets.map { it.actual() },
                                    StrengthRowState.SAVED,
                                )
                            }
                    }
                }
            } else {
                SemanticCard(Tile.Insight) {
                    Text("Choose your first exercise", style = MaterialTheme.typography.titleLarge)
                    Text("Add exercises as you go. Nothing is logged until you enter a set.")
                    if (active && execution.slots().size <= 1)
                        Button(
                            onClick = { chooseExercise = true },
                            enabled = enabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Text("Add exercise")
                        }
                }
            }

            // Workout controls: pause or resume beside a distinct finish; discard stays quiet.
            Row(
                Modifier.fillMaxWidth().padding(top = CoachSpace.Related),
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                if (active)
                    OutlinedButton(
                        onClick = model::pause,
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Text("Pause workout")
                    }
                else
                    Button(
                        onClick = model::resume,
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Text("Resume workout")
                    }
                val finish = enabled && execution.actualSets().isNotEmpty()
                if (active)
                    Button(
                        onClick = { model.finish() },
                        enabled = finish,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text("Finish and save workout")
                    }
                else
                    FilledTonalButton(
                        onClick = { model.finish() },
                        enabled = finish,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text("Finish and save workout")
                    }
            }
            TextButton(
                onClick = { discardConfirmation = true },
                enabled = enabled,
                colors =
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Discard unfinished workout")
            }
        }
    }

    state.substitution?.let { swap ->
        SharedGymSubstitutionSheet(
            swap = swap,
            busy = state.busy,
            error = state.error,
            enabled = !state.busy && state.view?.pending() == null,
            onClose = model.substitutions::closeSubstitutions,
            onReasonChange = model.substitutions::changeSubstitutionReason,
            onEquipmentChange = model.substitutions::changeSubstitutionEquipment,
            onShowMore = model.substitutions::showMoreSubstitutions,
            onReplace = model.substitutions::replaceForToday,
            exerciseContext = formatExercise,
        )
    }

    if (execution != null && !terminal) {
        RoundDialog(model, state)
        PartDialog(model, state)
    }
    if (state.finishEarlyRequired) {
        AlertDialog(
            onDismissRequest = model::clearFinishPrompt,
            title = { Text("Finish this workout early?") },
            text = {
                Text(
                    "Some planned sets are not recorded. Save only what you did; the workout is marked partly completed. The planned workout is kept."
                )
            },
            confirmButton = {
                TextButton(onClick = { model.finish(true) }, enabled = enabled) {
                    Text("Finish early and save")
                }
            },
            dismissButton = {
                TextButton(onClick = model::clearFinishPrompt) { Text("Keep training") }
            },
        )
    }
    if (discardConfirmation) {
        val message =
            "It will not count as completed training or towards PBs. Your other workouts and programme remain unchanged."
        DestructiveConfirmation(
            "Discard this unfinished workout?",
            message,
            "Discard workout",
            "Keep workout",
            {
                discardConfirmation = false
                // A native alert closes on any tap: while saving it discards nothing.
                if (enabled) model.discard()
            },
            { discardConfirmation = false },
        ) {
            AlertDialog(
                onDismissRequest = { discardConfirmation = false },
                title = { Text("Discard this unfinished workout?") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            discardConfirmation = false
                            model.discard()
                        },
                        enabled = enabled,
                    ) {
                        Text("Discard workout")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { discardConfirmation = false }) { Text("Keep workout") }
                },
            )
        }
    }
    if (chooseExercise) {
        GymExercisePicker(
            state = state,
            onDismiss = { chooseExercise = false },
            onChoose = {
                model.addExercise(it)
                chooseExercise = false
            },
        )
    }
}

@Composable
fun SharedGymPendingWriteCard(model: SharedGymNowCoordinator, enabled: Boolean) {
    var confirmReload by rememberSaveable { mutableStateOf(false) }
    SemanticCard(Tile.Warning) {
        Text("Saving not yet confirmed", style = MaterialTheme.typography.titleMedium)
        Text(
            "What you entered is still here. Retry the same save before another action; it may already be safely stored."
        )
        Button(
            onClick = model::retry,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Retry save")
        }
        TextButton(
            onClick = { confirmReload = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Reload saved sets")
        }
    }
    if (confirmReload)
        AlertDialog(
            onDismissRequest = { confirmReload = false },
            title = { Text("Reload the saved workout?") },
            text = {
                Text(
                    "Use this if an exact retry keeps reporting a conflict. Values whose save has not been confirmed stay in the form; they are not presented as saved. An unfinished workout will require an explicit resume; completed association choices are reloaded without restarting execution."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReload = false
                        model.reloadSavedEvidence()
                    },
                    enabled = enabled,
                ) {
                    Text("Reload saved sets")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReload = false }) { Text("Keep pending save") }
            },
        )
}

@Composable
private fun GymExercisePicker(
    state: GymNowState,
    onDismiss: () -> Unit,
    onChoose: (StrengthExercise) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val recent =
        remember(state.recent) {
            state.recent.flatMap { it.exercises().map { row -> row.exercise().id() } }.distinct()
        }
    val candidates =
        remember(
            state.exercises,
            query,
            recent,
            state.favouriteExerciseIds,
            state.archivedExerciseIds,
            state.excludedExerciseIds,
        ) {
            ExerciseSearch.search(
                    ExerciseCatalog.selectable(
                        state.exercises,
                        state.favouriteExerciseIds + recent,
                    ),
                    query,
                    state.favouriteExerciseIds,
                    recent,
                    state.archivedExerciseIds,
                )
                .filter { query.isNotBlank() || it.id() !in state.excludedExerciseIds }
                .take(8)
        }
    val keyboard = rememberHostDialogKeyboard()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { HostDialogTitle("Add an exercise", keyboard) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).hostDialogKeyboard(keyboard),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoachTextInput("Exercise name or alias", query, { query = it })
                Text(
                    "Recent and favourite exercises appear first. Search to explore all.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (
                    candidates.isEmpty() &&
                        query.isNotBlank() &&
                        !"run".contains(query.trim(), true)
                )
                    Text("No matching exercises.")
                (candidates +
                        listOfNotNull(
                            org.racedaydreams.domain.hyrox.RunSegment.exercise.takeIf {
                                it.name().contains(query.trim(), true)
                            }
                        ))
                    .forEach { exercise ->
                        TextButton(
                            onClick = { onChoose(exercise) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(exercise.name())
                                // The added run is not a catalogue exercise.
                                if (exercise != org.racedaydreams.domain.hyrox.RunSegment.exercise)
                                    Text(
                                        org.racedaydreams.coach.gymExerciseContext(exercise),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                            }
                        }
                    }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Entry label for the count, naming the counting rule ("per side", total pulls). */
internal fun repetitionsLabel(exerciseId: String): String =
    when {
        SetDetailsPolicy.countsPulls(exerciseId) -> "Actual pulls (total, both hands)"
        else ->
            "Actual repetitions" +
                SetDetailsPolicy.repetitionsQualifier(exerciseId)?.let { " $it" }.orEmpty()
    }

/**
 * 0.24 Part 7D set options: drop set, the load basis for mixed-equipment exercises and an optional
 * band, machine or counterweight setting. The setting is a label and never counts as load.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GymSetOptions(
    exerciseId: String,
    hasLoad: Boolean,
    form: GymSetDraft,
    enabled: Boolean,
    update: ((GymSetDraft) -> GymSetDraft) -> Unit,
) {
    val basisChoice = hasLoad && SetDetailsPolicy.loadBasisChoice(exerciseId)
    val settingApplies = SetDetailsPolicy.settingApplies(exerciseId)
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        ) {
            if (!form.warmUp)
                CoachFilterChip(
                    selected = form.dropSet,
                    onClick = { update { it.copy(dropSet = !it.dropSet) } },
                    label = { Text("Drop set") },
                    enabled = enabled,
                )
            if (basisChoice) {
                val current =
                    ExerciseConventions.Load.entries.firstOrNull { it.name == form.loadBasis }
                        ?: ExerciseConventions.load(exerciseId)
                listOf(
                        ExerciseConventions.Load.EACH_IMPLEMENT to "Weight of each dumbbell",
                        ExerciseConventions.Load.TOTAL to "Total weight (bar or single)",
                    )
                    .forEach { (basis, label) ->
                        CoachFilterChip(
                            selected = current == basis,
                            onClick = { update { it.copy(loadBasis = basis.name) } },
                            label = { Text(label) },
                            enabled = enabled,
                        )
                    }
            }
        }
        if (settingApplies)
            GymActualField(
                form.setting,
                { value -> update { it.copy(setting = value.take(40)) } },
                SetDetailsPolicy.settingLabel(exerciseId),
                KeyboardType.Text,
                enabled,
            )
    }
}

@Composable
internal fun GymActualField(
    value: String,
    change: (String) -> Unit,
    label: String,
    keyboard: KeyboardType,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    StrengthEntryField(label, value, change, keyboard, modifier, enabled)
}

private fun gymOriginLabel(origin: GymExecution.Origin): String =
    when (origin) {
        GymExecution.Origin.PLANNED -> "From your programme"
        GymExecution.Origin.QUICK -> "Quick workout"
        GymExecution.Origin.CUSTOM -> "Custom workout"
        GymExecution.Origin.REPEATED -> "Repeat workout"
        GymExecution.Origin.FAVOURITE -> "Favourite workout"
        GymExecution.Origin.GENERATED -> "Suggested workout"
        GymExecution.Origin.FREE -> "Free workout"
    }

private fun gymStatusLabel(status: GymExecution.Status): String =
    when (status) {
        GymExecution.Status.ACTIVE -> "In progress"
        GymExecution.Status.PAUSED -> "Paused"
        GymExecution.Status.RECOVERY_REQUIRED -> "Recovered"
        GymExecution.Status.FINISHED -> "Workout saved"
        GymExecution.Status.DISCARDED -> "Workout discarded"
    }

/**
 * The finished (or discarded) workout: a clear saved state, the headline figures, programme
 * association where it applies, and each exercise's sets with its best set of the day.
 */
@Composable
private fun GymCompletion(
    execution: GymExecution,
    state: GymNowState,
    model: SharedGymNowCoordinator,
    enabled: Boolean,
    formatElapsed: (Long) -> String,
    formatActual: (StrengthSession.SetEntry, StrengthExercise) -> String,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    formatAssociationDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    onBack: () -> Unit,
    onMobility: ((String) -> Unit)? = null,
) {
    val colours = MaterialTheme.colorScheme
    val finished = execution.status() == GymExecution.Status.FINISHED
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
    ) {
        Surface(
            shape = CircleShape,
            color = if (finished) colours.primary else colours.surfaceContainerHighest,
            modifier = Modifier.size(72.dp).clearAndSetSemantics {},
        ) {
            Box(contentAlignment = Alignment.Center) {
                GlyphIcon(
                    if (finished) Glyph.CHECK else Glyph.DUMBBELL,
                    if (finished) colours.onPrimary else colours.onSurfaceVariant,
                    36.dp,
                )
            }
        }
        Text(
            if (finished) "Workout saved" else "Workout discarded",
            style =
                MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            execution.prescription()?.title() ?: "Your workout",
            style = MaterialTheme.typography.titleMedium,
            color = colours.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    if (!finished) {
        Text(
            "It doesn't count as training or toward personal bests.",
            style = MaterialTheme.typography.bodyMedium,
            color = colours.onSurfaceVariant,
        )
    } else {
        val sets = execution.actualSets()
        val working = sets.count { it.actual().countsAsWorkingSet() }
        val exercises = sets.map { it.exercise() }.distinct().size
        StrengthStatRow(
            listOf(
                exercises.toString() to if (exercises == 1) "Exercise" else "Exercises",
                working.toString() to
                    when {
                        // Rounds of a circuit are recorded efforts, not strength sets.
                        !execution.completedSession()?.blocks().isNullOrEmpty() ->
                            if (working == 1) "Effort" else "Efforts"
                        working == 1 -> "Working set"
                        else -> "Working sets"
                    },
                formatElapsed(execution.activeMillis()) to "Workout time",
            )
        )
        if (execution.partial())
            SemanticCard(Tile.Insight) {
                Text(
                    "Finished early. Your sets are saved and your plan is unchanged.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        execution.completedSession()?.let { session ->
            WorkoutBlockResults(session.blocks(), state.blockResults, session)
            ConditioningAnalytics.timeUse(session)?.let { time ->
                org.racedaydreams.coach.WhyDetails("Where the time went") {
                    WorkoutBlockText.timeUse(time).forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        WorkoutPbSummary(state.recognised, state.massUnit) {
            org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)
        }
        if (execution.origin() != GymExecution.Origin.PLANNED)
            SharedGymAssociationCard(
                formatDate = formatAssociationDate,
                formatTarget = formatTarget,
                view = state.association,
                enabled = enabled,
                onChoose = model::reviewAssociation,
                onRefresh = model::refreshAssociation,
            )
        sets
            .groupBy { it.exercise() }
            .forEach { (exercise, rows) ->
                val actual = rows.map { it.actual() }
                val best =
                    actual
                        .filterNot { it.warmUp() }
                        .maxWithOrNull(
                            compareBy<StrengthSession.SetEntry> { it.kilograms() }
                                .thenBy { it.reps() }
                                .thenBy { it.durationSeconds() ?: 0 }
                                .thenBy { it.distanceMetres() ?: 0.0 }
                        )
                Row(
                    Modifier.fillMaxWidth().padding(top = CoachSpace.Related),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                ) {
                    Text(
                        exercise.name(),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    best?.let {
                        Text(
                            "Best ${formatActual(it, exercise)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colours.primary,
                        )
                    }
                }
                StrengthSetTable(
                    exercise,
                    state.massUnit,
                    actual,
                    StrengthRowState.SAVED,
                    badges = setBadges(state.recognised),
                )
            }
        Text(
            "You can edit this workout later from your history.",
            style = MaterialTheme.typography.bodySmall,
            color = colours.onSurfaceVariant,
        )
        if (onMobility != null)
            OutlinedButton(
                onClick = { onMobility(PreparationText.MOBILITY_ROUTINE) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gym-mobility"),
            ) {
                Text("Optional: 5-minute mobility routine")
            }
    }
    Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text("Done")
    }
}

@Composable
internal fun SetEquipmentChoice(
    exerciseId: String,
    form: GymSetDraft,
    enabled: Boolean,
    editing: Boolean = false,
    update: ((GymSetDraft) -> GymSetDraft) -> Unit,
) {
    org.racedaydreams.coach.ExerciseConfigurationPicker(
        exerciseId,
        form.configuration,
        onSelect = { key ->
            update {
                if (key == it.configuration) it
                else
                    it.copy(
                        configuration = key,
                        kilograms = if (it.configuration == null && !editing) it.kilograms else "",
                    )
            }
        },
        enabled = enabled,
        editing = editing,
    )
}
