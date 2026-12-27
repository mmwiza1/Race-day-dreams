@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.domain.hyrox.isHyrox
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** Template selection, configuration and exact dated previews share one durable authoring path. */
@Composable
fun SharedStrengthGenerationScreen(
    model: SharedStrengthGenerationCoordinator,
    state: StrengthGenerationState,
    presentation: ProgrammeScreenPresentation,
    today: () -> LocalDate,
    newId: () -> String,
    backHandler: @Composable (() -> Unit) -> Unit,
    onBack: () -> Unit,
    onActivated: () -> Unit,
    initialDraftId: String? = null,
    buildOwn: (() -> Unit)? = null,
) {
    val hostBack = org.racedaydreams.coach.LocalHostProvidesNavigation.current
    var section by rememberSaveable { mutableStateOf("library") }
    var templateId by rememberSaveable { mutableStateOf<String?>(null) }
    var workoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var slotEdit by remember { mutableStateOf<Pair<String, GymWorkoutDefinition.Slot?>?>(null) }
    var confirmation by remember {
        mutableStateOf<Pair<ConcreteStrengthProgrammeDraft, String>?>(null)
    }
    var deletion by remember {
        mutableStateOf<ConcreteStrengthProgrammeDraftRepository.Summary?>(null)
    }
    // The goal that sent the athlete back to the form, so the form can point at what it needs.
    var reconsider by remember { mutableStateOf<MissingGoal?>(null) }
    val enabled = !state.busy && !state.loading
    fun back() {
        if (!enabled) return
        when {
            section == "preview" && workoutId != null -> workoutId = null
            section == "preview" -> {
                model.close()
                if (initialDraftId != null) onBack() else section = "library"
            }
            section == "configure" -> section = "library"
            else -> onBack()
        }
    }
    backHandler { back() }
    LaunchedEffect(state.loading, initialDraftId) {
        if (!state.loading && initialDraftId != null && state.draft?.id() != initialDraftId) {
            model.open(initialDraftId) { section = "preview" }
        }
    }
    LaunchedEffect(state.loading) {
        if (!state.loading && state.draft != null && section == "library") section = "preview"
    }
    LaunchedEffect(state.loading, state.draft?.id()) {
        if (!state.loading && section == "preview" && state.draft == null) section = "library"
    }
    key(section, state.draft?.id(), workoutId) {
        CoachPage {
            // The first page's "Back" only leaves the screen; native navigation already has that.
            if (section != "library" || !hostBack)
                TextButton(onClick = ::back, enabled = enabled) {
                    Text(if (workoutId != null) "Programme preview" else "Back")
                }
            CoachHeading(
                when (section) {
                    "configure" -> "Shape your programme"
                    "preview" -> if (workoutId == null) "Review every block" else "Dated workout"
                    else -> "Templates & generation"
                }
            )
            if (state.busy || state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            state.notice?.let {
                Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (section == "library") {
                Text(
                    "Choose a template or generate from your preferences. Review before activation."
                )
                Button(
                    onClick = {
                        if (state.draft != null) model.close()
                        templateId = null
                        section = "configure"
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Generate from my preferences")
                }
                if (buildOwn != null)
                    OutlinedButton(
                        onClick = buildOwn,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Build my own or open a draft")
                    }
                OutlinedButton(onClick = model::openHistory, enabled = enabled) {
                    Text("Programme revision history")
                }
                if (state.current?.owner() == StrengthProgrammingRepository.Owner.AUTHORED)
                    SemanticCard(Tile.Strength) {
                        Text("Current programme", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Prepare edits or regenerate future workouts. Nothing changes until a new revision is reviewed and activated."
                        )
                        Button(
                            onClick = {
                                model.prepareFuture {
                                    workoutId = null
                                    section = "preview"
                                }
                            },
                            enabled = enabled,
                        ) {
                            Text("Review future programme changes")
                        }
                    }
                Text("Editable starting points", style = MaterialTheme.typography.titleLarge)
                StrengthProgrammeTemplates.all().forEach { template ->
                    SemanticCard(Tile.Strength) {
                        Text(
                            requireNotNull(template.name()),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "${template.frequency()} days · about ${template.suggestedMinutes()} min per session"
                        )
                        Text(requireNotNull(template.intendedUser()))
                        WhyDetails(
                            "${template.emphasis()}\n${template.tradeoff()}",
                            "Emphasis & trade-offs",
                        )
                        OutlinedButton(
                            onClick = {
                                if (state.draft != null) model.close()
                                templateId = template.id()
                                section = "configure"
                            },
                            enabled = enabled,
                        ) {
                            Text("Configure ${template.name()}")
                        }
                    }
                }
                Text("Saved concrete previews", style = MaterialTheme.typography.titleLarge)
                if (state.saved.isEmpty())
                    Text(
                        "Generated previews save locally here. Your manual drafts remain in the programme builder."
                    )
                state.saved.forEach { row ->
                    SemanticCard(Tile.Neutral) {
                        Text(
                            requireNotNull(row.name()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Programme revision ${row.programmeRevision()} · draft edit ${row.revision()}"
                        )
                        Text(
                            "${presentation.formatDate(requireNotNull(row.start()))} – ${presentation.formatDate(requireNotNull(row.end()))}${if (row.revisionExists()) " · revision preserved" else " · not active"}"
                        )
                        TextButton(
                            onClick = {
                                model.open(requireNotNull(row.id())) {
                                    workoutId = null
                                    section = "preview"
                                }
                            },
                            enabled = enabled,
                        ) {
                            Text("Open ${row.name()}")
                        }
                        TextButton(onClick = { deletion = row }, enabled = enabled) {
                            Text("Delete preview · ${row.name()}")
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    if (state.page > 0)
                        TextButton(onClick = { model.page(-1) }, enabled = enabled) {
                            Text("Previous previews")
                        }
                    if (state.more)
                        TextButton(onClick = { model.page(1) }, enabled = enabled) {
                            Text("More previews")
                        }
                }
                TextButton(onClick = { model.reload() }, enabled = enabled) {
                    Text("Refresh saved previews")
                }
            } else if (section == "configure") {
                GenerationConfiguration(
                    presentation,
                    today,
                    templateId,
                    enabled,
                    state.draft?.programme(),
                    state.error,
                    state.chosenDays,
                    reconsider?.takeIf { state.draft != null },
                ) { name, start, weeks, settings, recovery ->
                    val compatibleTemplate =
                        templateId?.takeIf {
                            StrengthProgrammeTemplates.require(it).frequency() ==
                                settings.frequency()
                        }
                    model.generate(name, start, weeks, settings, compatibleTemplate, recovery) {
                        workoutId = null
                        section = "preview"
                    }
                }
            } else
                state.draft?.let { draft ->
                    val programme = draft.programme()
                    val workout = programme.workouts().firstOrNull { it.id() == workoutId }
                    if (workout == null) {
                        Text(programme.name(), style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${programme.settings().frequency()} days per week · ${programmeLabel(programme.settings().goal().name)} · ${programmeLabel(programme.settings().experience().name)}"
                        )
                        Text(
                            "${presentation.formatDate(programme.start())} – ${presentation.formatDate(programme.end())}"
                        )
                        if (programme.parentRevision() > 0)
                            Text(
                                "${if (state.accepted) "Accepted" else if (state.superseded) "Unaccepted" else "Proposed"} revision ${programme.revision()} · changes from ${presentation.formatDate(programme.effectiveFrom())}. Earlier and completed workouts remain read only."
                            )
                        if (state.superseded)
                            Text(
                                "Another proposal was accepted for this revision. This unaccepted preview remains read only. Prepare new changes from the current programme."
                            )
                        else if (state.accepted)
                            Text(
                                "Accepted prescription · read only. Removing this preview does not remove history."
                            )
                        else {
                            state.missingGoals.forEach { goal ->
                                MissingGoalNotice(
                                    goal,
                                    "programme",
                                    enabled,
                                    if (
                                        goal.reason == MissingGoal.Reason.EQUIPMENT ||
                                            goal.reason == MissingGoal.Reason.NO_ROOM
                                    )
                                        ({
                                            templateId = programme.templateId()
                                            reconsider = goal
                                            section = "configure"
                                        })
                                    else null,
                                )
                            }
                            Text("Edit dated workouts below. Activation is your choice.")
                            Button(
                                onClick = { confirmation = draft to newId() },
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Review activation")
                            }
                            TextButton(
                                onClick = {
                                    templateId = programme.templateId()
                                    reconsider = null
                                    section = "configure"
                                },
                                enabled = enabled,
                            ) {
                                Text(
                                    if (programme.parentRevision() > 0)
                                        "Regenerate future programme"
                                    else "Generate another preview"
                                )
                            }
                            state.hyroxRace?.let { race ->
                                ProgrammeHyrox(
                                    race,
                                    state.hyroxReasons,
                                    programme.workouts().any { it.definition().isHyrox },
                                    enabled,
                                    model::addHyrox,
                                )
                            }
                            if (programme.workouts().none { it.definition().structure() != null })
                                ProgrammeConditioning(enabled, model::addConditioning)
                        }
                        WhyDetails(programme.tradeoffs().joinToString("\n"), "Why this programme?")
                        programme.blocks().forEach { block ->
                            SectionLabel(
                                block.name().replaceFirstChar { it.uppercase() },
                                Glyph.FLAG,
                                ChartHue.PLUM,
                                caption =
                                    "${block.weeks()} weeks · ${presentation.formatDate(block.start())} – ${presentation.formatDate(block.end())}",
                            )
                            Panel(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                WhyDetails(block.explanation(), "Block emphasis")
                                var limit by remember(block.id()) { mutableIntStateOf(6) }
                                block
                                    .workouts()
                                    .sortedBy { it.date().toEpochDay() }
                                    .take(limit)
                                    .forEach { row ->
                                        HorizontalDivider()
                                        GymTextLink(
                                            "${presentation.formatDate(row.date())} · ${row.definition().title()} · about ${row.estimatedMinutes()} min",
                                            enabled,
                                        ) {
                                            workoutId = row.id()
                                        }
                                    }
                                if (limit < block.workouts().size)
                                    TextButton(onClick = { limit += 6 }) {
                                        Text("Show more dated workouts")
                                    }
                            }
                        }
                    } else {
                        Text(
                            workout.definition().title(),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            "${presentation.formatDate(workout.date())} · about ${workout.estimatedMinutes()} min"
                        )
                        val editable =
                            !state.accepted &&
                                !state.superseded &&
                                (programme.parentRevision() == 0 ||
                                    (workout.date().toEpochDay() >=
                                        programme.effectiveFrom().toEpochDay() &&
                                        workout.id() !in state.protectedWorkoutIds))
                        if (!editable)
                            Text(
                                "Preserved earlier, completed, active or accepted prescription · read only"
                            )
                        workout.notes()?.let { WhyDetails(it, "Workout guidance") }
                        val structure = workout.definition().structure()
                        workout.definition().slots().forEachIndexed { index, slot ->
                            structure
                                ?.blockOf(slot.id())
                                ?.takeIf { it.slotIds.first() == slot.id() }
                                ?.let { GeneratedBlockHeading(it) }
                            val inBlock =
                                structure?.blockOf(slot.id())?.kind?.let {
                                    it != org.racedaydreams.domain.strength.WorkoutBlock.Kind.SETS
                                } == true
                            val name = slot.exercise().name()
                            // One card per exercise, as in the workout builder: number, name and
                            // prescription badge, the instructions, then compact named actions.
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    Modifier.padding(CoachSpace.Card),
                                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                                ) {
                                    Row(
                                        horizontalArrangement =
                                            Arrangement.spacedBy(CoachSpace.Card),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier.size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Discipline.STRENGTH.container())
                                                .clearAndSetSemantics {},
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "${index + 1}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Discipline.STRENGTH.onContainer(),
                                            )
                                        }
                                        Text(
                                            name,
                                            Modifier.weight(1f),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        slotBadge(slot, inBlock)?.let { (value, caption) ->
                                            PrescriptionBadge(
                                                value,
                                                caption,
                                                if (inBlock) null
                                                else
                                                    org.racedaydreams.domain.presentation
                                                        .StrengthPrescriptionText
                                                        .instructions(slot)
                                                        .first(),
                                            )
                                        }
                                    }
                                    SharedCompactWorkoutTarget(slot, presentation.formatTarget)
                                    if (editable) {
                                        val retained =
                                            state.baseProgramme?.let {
                                                ConcreteStrengthProgrammeEditor.retainedIntent(
                                                    draft,
                                                    it,
                                                    workout.id(),
                                                    slot.id(),
                                                )
                                            } == true
                                        val last = workout.definition().slots().lastIndex
                                        FlowRow(
                                            horizontalArrangement =
                                                Arrangement.spacedBy(CoachSpace.Chip),
                                            verticalArrangement =
                                                Arrangement.spacedBy(CoachSpace.Chip),
                                        ) {
                                            NamedChipAction(
                                                "Edit",
                                                "Edit $name",
                                                Glyph.TUNE,
                                                enabled,
                                            ) {
                                                slotEdit = workout.id() to slot
                                            }
                                            NamedChipAction(
                                                "Progression",
                                                "Review progression for $name",
                                                Glyph.TREND,
                                                enabled,
                                            ) {
                                                model.reviewProgression(workout.id(), slot.id())
                                            }
                                            if (programme.parentRevision() > 0 && retained)
                                                NamedChipAction(
                                                    "Swap",
                                                    "Swap $name in programme",
                                                    Glyph.SWAP,
                                                    enabled,
                                                ) {
                                                    model.openProgrammeSwap(workout.id(), slot.id())
                                                }
                                            ArrangeActions(
                                                name,
                                                enabled,
                                                if (index > 0) {
                                                    { model.reorder(workout.id(), slot.id(), -1) }
                                                } else null,
                                                if (index < last) {
                                                    { model.reorder(workout.id(), slot.id(), 1) }
                                                } else null,
                                                if (workout.definition().slots().size > 1) {
                                                    { model.removeSlot(workout.id(), slot.id()) }
                                                } else null,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (editable && workout.definition().slots().size < 12)
                            OutlinedButton(
                                onClick = { slotEdit = workout.id() to null },
                                enabled = enabled,
                            ) {
                                Text("Add exercise to dated workout")
                            }
                        Text(
                            "Only this dated workout changes. Other weeks, active programming and actual sets remain separate."
                        )
                    }
                }
        }
    }
    SharedProgrammeSwapDialog(model, state, presentation)
    SharedProgrammeProgressionDialog(model, state, presentation.formatDate)
    SharedProgrammeHistoryDialog(model, state, presentation.formatDate, presentation.formatTarget)
    slotEdit?.let { (workout, slot) ->
        SharedGymSlotEditor(
            slot = slot,
            exercises = state.exercises,
            favourites = state.favourites,
            recent = emptyList(),
            archived = state.archived,
            excluded = state.excluded,
            error = state.error,
            formatExercise = presentation.formatExercise,
            formatNumber = presentation.formatNumber,
            allowOpen = false,
            allowExerciseChange =
                state.draft?.programme()?.parentRevision() == 0 ||
                    slot == null ||
                    state.baseProgramme?.let {
                        ConcreteStrengthProgrammeEditor.retainedIntent(
                            state.draft!!,
                            it,
                            workout,
                            slot.id(),
                        )
                    } != true,
            onDismiss = {
                if (enabled) {
                    slotEdit = null
                    model.clearMessage()
                }
            },
            onSave = { exercise, input ->
                model.putSlot(workout, slot?.id(), exercise, input) { slotEdit = null }
            },
        )
    }
    confirmation?.let { (reviewed, decisionId) ->
        AlertDialog(
            onDismissRequest = { if (enabled) confirmation = null },
            title = { Text("Activate this programme?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        if (reviewed.programme().parentRevision() > 0)
                            "${reviewed.programme().name()}: revision ${reviewed.programme().revision()} changes future programming from ${presentation.formatDate(reviewed.programme().effectiveFrom())}. Earlier and completed prescriptions, actual sets and PB evidence remain. Nothing is completed automatically."
                        else
                            "${reviewed.programme().name()} starts ${presentation.formatDate(reviewed.programme().start())}. Activation replaces current programming immediately, even if the start date is in the future. Historical versions, entered sets and PBs remain. Nothing is completed automatically."
                    )
                    state.missingGoals.forEach {
                        Text(
                            it.title("programme") + ".",
                            Modifier.padding(top = CoachSpace.Related),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        model.activate(reviewed, decisionId) {
                            confirmation = null
                            onActivated()
                        }
                    },
                    enabled = enabled,
                ) {
                    Text("Activate programme")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = null }, enabled = enabled) {
                    Text("Keep reviewing")
                }
            },
        )
    }
    deletion?.let { row ->
        val message =
            "${row.name()} will be removed from saved previews. Accepted programming, history and actual sets remain."
        DestructiveConfirmation(
            "Delete this preview?",
            message,
            "Delete preview",
            "Cancel",
            {
                // A native alert closes on any tap: while busy it deletes nothing.
                if (enabled) model.delete(requireNotNull(row.id()), row.revision())
                deletion = null
            },
            { deletion = null },
        ) {
            AlertDialog(
                onDismissRequest = { if (enabled) deletion = null },
                title = { Text("Delete this preview?") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            model.delete(requireNotNull(row.id()), row.revision())
                            deletion = null
                        },
                        enabled = enabled,
                    ) {
                        Text("Delete preview")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletion = null }, enabled = enabled) { Text("Cancel") }
                },
            )
        }
    }
}

@Composable
private fun ColumnScope.GenerationConfiguration(
    presentation: ProgrammeScreenPresentation,
    today: () -> LocalDate,
    templateId: String?,
    enabled: Boolean,
    initial: StrengthProgramme?,
    externalError: String?,
    chosenDays: Set<org.racedaydreams.domain.time.DayOfWeek>,
    reconsider: MissingGoal?,
    generate: (String, LocalDate, Int, StrengthProgramme.Settings, Boolean) -> Unit,
) =
    SharedGenerationConfiguration(
        templateId = templateId,
        enabled = enabled,
        initial = initial,
        externalError = externalError,
        today = today,
        formatDate = presentation.formatInputDate,
        parseDate = presentation.parseInputDate,
        weekday = presentation.weekday,
        weekdayLabel = { presentation.weekdayLabel(it, true) },
        formatLabel = ::programmeLabel,
        chosenDays = chosenDays,
        reconsider = reconsider,
        generate = generate,
    )
