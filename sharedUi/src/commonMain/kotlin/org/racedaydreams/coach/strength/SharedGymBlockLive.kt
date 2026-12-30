@file:OptIn(ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.BlockCues

/**
 * 0.34: the block in progress, or the choice of the next one. Every time shown comes from the
 * workout's active time, so leaving the screen, locking the phone or restarting cannot shift it.
 */
@Composable
internal fun LiveBlocks(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    execution: GymExecution,
    enabled: Boolean,
    onCue: ((BlockCues, Boolean) -> Unit)?,
) {
    val plan = execution.prescription()?.structure() ?: return
    val open = execution.openBlock()
    val block = plan.block(open?.blockId)
    if (open != null && block != null) {
        if (BlockParts.applies(block, execution.slots()))
            OpenParts(model, state, execution, plan, block, open, enabled)
        else OpenBlock(model, state, execution, plan, block, open, enabled, onCue)
        return
    }
    val waiting = plan.blocks.filter { b -> execution.blocks().none { it.blockId == b.id } }
    val next = waiting.firstOrNull()
    Panel(Modifier.testTag("live-blocks")) {
        Text(
            if (next == null) "All blocks are done"
            else "Block ${plan.blocks.indexOf(next) + 1} of ${plan.blocks.size}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (next != null) {
            Text(next.title, style = MaterialTheme.typography.headlineSmall)
            Text("${next.kind.label} · ${WorkoutBlockText.summary(next)}")
            Text(
                execution
                    .slots()
                    .filter { it.id() in next.slotIds }
                    .joinToString("\n") { stationLine(it, next, 0, state) },
                style = MaterialTheme.typography.bodyMedium,
            )
            SetUpTime(model, state, execution, enabled)
            Button(
                onClick = { model.blocks.startBlock(next.id) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("live-start-block"),
            ) {
                Text("Start ${next.title}")
            }
            TextButton(
                onClick = { model.blocks.skipBlock(next.id) },
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (next.optional) "Leave it out today" else "Skip this block")
            }
        } else Text("Finish the workout, or add another exercise.")
        BlockOverview(execution, plan)
    }
}

/** 0.41: the planned time to set up before the next block. The block never starts by itself. */
@Composable
private fun SetUpTime(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    execution: GymExecution,
    enabled: Boolean,
) {
    val seconds = GymTimers.setUpSeconds(execution) ?: return
    val timer = state.restTimer?.takeIf { it.purpose() == GymRestTimer.Purpose.SETUP }
    when (timer?.phase()) {
        GymRestTimer.Phase.RUNNING,
        GymRestTimer.Phase.PAUSED -> {
            val left = timer.secondsRemaining()
            Text("Time to set up", style = MaterialTheme.typography.labelLarge)
            Text(
                WorkoutBlockText.countdown(timer.remainingMillis()),
                style =
                    MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                color = timerColour(left, state.cues),
                modifier = Modifier.testTag("live-setup-clock"),
            )
        }
        GymRestTimer.Phase.COMPLETE ->
            Text(
                "Set-up time is over. Start when you are ready.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        else ->
            OutlinedButton(
                onClick = { model.restAction("setup") },
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp).testTag("live-start-setup"),
            ) {
                Text("Time ${WorkoutBlockText.time(seconds)} to set up")
            }
    }
}

/** What is done and what is still to come. */
@Composable
internal fun BlockOverview(execution: GymExecution, plan: WorkoutStructure) {
    if (plan.blocks.size < 2) return
    WhyDetails("All blocks") {
        plan.blocks.forEachIndexed { index, block ->
            val progress = execution.blocks().firstOrNull { it.blockId == block.id }
            Text(
                "${index + 1}. ${block.title} · " +
                    when {
                        progress == null -> WorkoutBlockText.summary(block)
                        progress.outcome == null -> "in progress"
                        else ->
                            progress.outcome!!.label +
                                " · " +
                                WorkoutBlockText.clock(
                                    progress.elapsedMillis(execution.activeMillis())
                                )
                    }
            )
        }
    }
}

internal fun stationLine(
    slot: GymWorkoutDefinition.Slot,
    block: WorkoutBlock,
    done: Int,
    state: GymNowState,
): String {
    val target = slot.target() ?: return "${slot.exercise().name()} · open"
    val step = target.step(done)
    val load = step?.kilograms ?: target.referenceLoadKg()
    val task =
        when {
            step != null -> "${step.repetitions} reps"
            block.kind == WorkoutBlock.Kind.SETS && target.ladder().isEmpty() ->
                "${target.sets()} × ${StrengthPrescriptionText.task(target, slot.exercise().id())}"
            else -> StrengthPrescriptionText.task(target, slot.exercise().id())
        }
    val rule = slot.rule()
    return "${slot.exercise().name()} · $task" +
        load?.let { " · ${MassText.label(it, state.massUnit)}" }.orEmpty() +
        rule
            ?.maximumSets
            ?.let {
                if (done >= it) " · finished, ${plural(it, "set")} at most"
                else " · ${plural(it, "set")} at most"
            }
            .orEmpty() +
        rule?.oneOf?.let { " · choose one: $it" }.orEmpty() +
        if (rule?.optional == true) " · optional" else ""
}

@Composable
private fun OpenBlock(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    execution: GymExecution,
    plan: WorkoutStructure,
    block: WorkoutBlock,
    progress: BlockProgress,
    enabled: Boolean,
    onCue: ((BlockCues, Boolean) -> Unit)?,
) {
    var ending by rememberSaveable(block.id) { mutableStateOf(false) }
    val clock =
        BlockClock.at(
            block,
            progress.elapsedMillis(execution.activeMillis()),
            progress.adjustmentSeconds,
            execution.slots(),
        )
    val current = WorkoutBlocks.adjusted(block, progress)
    val intervals =
        block.kind == WorkoutBlock.Kind.EMOM || block.kind == WorkoutBlock.Kind.INTERVALS
    val timeUp = clock.phase == BlockClock.Phase.TIME_UP
    val stage = Triple(block.id, clock.interval, clock.phase)
    val left = clock.remainingMillis?.let { (it + 999) / 1000 }
    key(block.id) { TimerCues(stage, left, state.cues, enabled, onCue) }
    val slots = execution.slots().filter { it.id() in block.slotIds }
    fun done(id: String) =
        execution.actualSets().count { it.slotId() == id && it.actual().countsAsWorkingSet() }
    Panel(Modifier.testTag("live-block")) {
        Text(
            "Block ${plan.blocks.indexOf(block) + 1} of ${plan.blocks.size} · ${block.kind.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            block.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        val phase =
            when {
                timeUp ->
                    if (block.kind == WorkoutBlock.Kind.FOR_TIME) "Time cap reached"
                    else "Time is up"
                clock.interval != null ->
                    "Interval ${clock.interval!! + 1} of ${current.rounds} · " +
                        if (clock.phase == BlockClock.Phase.REST) "Easy" else "Work"
                clock.remainingMillis != null -> "Time left"
                else -> "Time so far"
            }
        Text(
            phase,
            style = MaterialTheme.typography.titleMedium,
            // Spoken when the phase changes, never every second.
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            clock.remainingMillis?.let(WorkoutBlockText::countdown)
                ?: WorkoutBlockText.clock(clock.elapsedMillis),
            style =
                MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            color = timerColour(left, state.cues),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("live-block-clock"),
        )
        if (clock.interval != null)
            Text(
                "${WorkoutBlockText.countdown(clock.blockRemainingMillis!!)} left in this block",
                style = MaterialTheme.typography.bodyMedium,
            )
        fun named(ids: List<String>) =
            slots
                .filter { it.id() in ids }
                .joinToString(" or ") {
                    it.exercise().name() + if (it.rule()?.optional == true) " (optional)" else ""
                }
                .ifEmpty { "Rest. The planned sets are over." }
        if (clock.interval != null && WorkoutBlocks.takesTurns(block)) {
            Text(
                (if (clock.phase == BlockClock.Phase.REST) "Just done: " else "Now: ") +
                    named(clock.choices),
                style = MaterialTheme.typography.titleMedium,
            )
            if (clock.interval!! + 1 < current.rounds!!)
                Text("Next: ${named(WorkoutBlocks.turn(block, slots, clock.interval!! + 1))}")
        }
        val counted = !intervals && block.kind != WorkoutBlock.Kind.SETS
        if (counted)
            Text(
                "${WorkoutBlockText.rounds(progress.rounds)} recorded" +
                    if (block.rounds != null) " of ${block.rounds}" else "",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("live-rounds"),
            )
        Text("Targets", style = MaterialTheme.typography.labelLarge)
        slots.forEach { slot ->
            Text(
                stationLine(slot, block, done(slot.id()), state),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (counted) {
            val allRounds = block.rounds != null && progress.rounds >= block.rounds!!
            // One tap for a round done as shown; the form is for anything else.
            val ready =
                remember(block.id, progress.rounds, execution.actualSets(), state.massUnit) {
                    model.blocks.readyRound()
                }
            if (!allRounds && ready != null) {
                Button(
                    onClick = { model.blocks.confirmRound(ready) },
                    enabled = enabled,
                    modifier =
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("live-confirm-round"),
                ) {
                    Text("Round ${progress.rounds + 1} done")
                }
                Text(
                    "Saves " + ready.joinToString(", ") { savedLine(it, state) } + ".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("live-confirm-values"),
                )
            }
            val record: @Composable () -> Unit = {
                Text(
                    if (ready == null) "Record round ${progress.rounds + 1}"
                    else "Change what I did"
                )
            }
            val wide = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("live-record-round")
            if (!allRounds)
                if (ready == null)
                    Button(onClick = model.blocks::openRound, enabled = enabled, modifier = wide) {
                        record()
                    }
                else
                    OutlinedButton(
                        onClick = model.blocks::openRound,
                        enabled = enabled,
                        modifier = wide,
                    ) {
                        record()
                    }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!allRounds)
                    TextButton(
                        onClick = { model.blocks.countRound(1) },
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Count the round only")
                    }
                if (
                    progress.rounds >
                        WorkoutBlocks.recordedRounds(block, execution.actualSets(), slots)
                )
                    TextButton(
                        onClick = { model.blocks.countRound(-1) },
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Take back a round")
                    }
            }
        }
        if (intervals) {
            val started = clock.interval ?: (current.rounds!! - 1)
            IntervalAnswers(model, block, progress, started, timeUp, enabled)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Before its time is up, a block with a set length can only be stopped early.
            val finishable = timeUp || block.fixedSeconds() == null
            val direct =
                block.kind != WorkoutBlock.Kind.AMRAP &&
                    !(timeUp && block.kind == WorkoutBlock.Kind.FOR_TIME)
            if (finishable)
                FilledTonalButton(
                    onClick = {
                        if (direct) model.blocks.endBlock(BlockOutcome.COMPLETED) else ending = true
                    },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 56.dp).testTag("live-finish-block"),
                ) {
                    Text("Finish block")
                }
            if (timeUp && block.kind == WorkoutBlock.Kind.TIMED)
                OutlinedButton(
                    onClick = { ending = true },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 56.dp).testTag("live-part-round"),
                ) {
                    Text("Add part of a round")
                }
            else if (direct || !finishable)
                OutlinedButton(
                    onClick = { ending = true },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text("Stop early")
                }
            val step =
                when (block.kind) {
                    WorkoutBlock.Kind.TIMED,
                    WorkoutBlock.Kind.AMRAP -> 60
                    WorkoutBlock.Kind.FOR_TIME -> if (block.seconds != null) 60 else null
                    WorkoutBlock.Kind.EMOM -> block.workSeconds
                    WorkoutBlock.Kind.INTERVALS -> block.workSeconds!! + (block.restSeconds ?: 0)
                    else -> null
                }
            if (step != null)
                OutlinedButton(
                    onClick = { model.blocks.adjustBlock(step) },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text(if (intervals) "Add an interval" else "Add 1 minute")
                }
        }
        plan.blocks.getOrNull(plan.blocks.indexOf(block) + 1)?.let {
            Text(
                "Then: ${it.title}" +
                    if (block.transitionSeconds > 0)
                        " · ${WorkoutBlockText.time(block.transitionSeconds)} to set up"
                    else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (block.kind.clocked() && onCue != null)
            WhyDetails("Signals") {
                TimerCueChoices(state.cues, enabled, model::saveCues)
                Text(
                    "The time stays right on a locked phone. With notifications on in Timer settings, an iPhone also tells you at each change. An Android phone tells you when the block is over, sometimes late.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        BlockOverview(execution, plan)
    }
    if (ending)
        EndBlockDialog(block, timeUp, { ending = false }) { outcome, repetitions ->
            ending = false
            model.blocks.endBlock(outcome, repetitions)
        }
}

/** What one tap will save for an exercise, in the athlete's own unit. */
internal fun savedLine(row: RoundEntry, state: GymNowState): String {
    val form = row.form
    return row.exercise.name() +
        " " +
        listOfNotNull(
                form.repetitions
                    .ifBlank { null }
                    ?.let {
                        it +
                            if (
                                ExerciseConventions.count(row.exercise.id()) ==
                                    ExerciseConventions.Count.EACH_SIDE
                            )
                                " each side"
                            else ""
                    },
                form.seconds.ifBlank { null }?.let { "$it s" },
                form.metres.ifBlank { null }?.let { "$it m" },
                form.measures.calories.ifBlank { null }?.let { "$it cal" },
                form.kilograms.ifBlank { null }?.let { "× $it ${MassText.symbol(state.massUnit)}" },
            )
            .joinToString(" ")
}

/** Nothing is assumed about an interval that has passed: the athlete says how it went. */
@Composable
private fun IntervalAnswers(
    model: SharedGymNowCoordinator,
    block: WorkoutBlock,
    progress: BlockProgress,
    started: Int,
    timeUp: Boolean,
    enabled: Boolean,
) {
    val answers = progress.intervals.associate { it.index to it.outcome }
    val open = (0..started).filter { it !in answers }
    val focus = open.lastOrNull() ?: started
    IntervalRow(model, block.id, focus, answers[focus], enabled)
    val earlier = if (timeUp) open else open.filter { it < started }
    if (earlier.size > 1)
        TextButton(
            onClick = {
                model.blocks.markIntervals(block.id, earlier, IntervalResult.Outcome.COMPLETED)
            },
            enabled = enabled,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Mark ${earlier.size} unanswered intervals as done")
        }
    if (started > 0)
        WhyDetails("Earlier intervals") {
            for (index in started downTo 0) if (index != focus)
                IntervalRow(model, block.id, index, answers[index], enabled)
        }
}

@Composable
private fun IntervalRow(
    model: SharedGymNowCoordinator,
    blockId: String,
    index: Int,
    answer: IntervalResult.Outcome?,
    enabled: Boolean,
) {
    Text(
        "Interval ${index + 1}" + if (answer == null) " · not recorded yet" else "",
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IntervalResult.Outcome.entries.forEach { option ->
            CoachFilterChip(
                option == answer,
                {
                    model.blocks.markIntervals(
                        blockId,
                        listOf(index),
                        option.takeIf { it != answer },
                    )
                },
                { Text(option.label) },
                Modifier.semantics {
                    contentDescription = "Interval ${index + 1}: ${option.label}"
                },
                enabled,
            )
        }
    }
}

@Composable
internal fun EndBlockDialog(
    block: WorkoutBlock,
    timeUp: Boolean,
    onDismiss: () -> Unit,
    /** Whether repetitions of an unfinished round can be entered. */
    partial: Boolean = true,
    onEnd: (BlockOutcome, String) -> Unit,
) {
    var repetitions by rememberSaveable { mutableStateOf("") }
    val rounds =
        partial &&
            (block.kind == WorkoutBlock.Kind.AMRAP ||
                block.kind == WorkoutBlock.Kind.TIMED ||
                block.kind == WorkoutBlock.Kind.FOR_TIME ||
                block.kind == WorkoutBlock.Kind.ROUNDS)
    val outcomes =
        when {
            timeUp &&
                (block.kind == WorkoutBlock.Kind.AMRAP || block.kind == WorkoutBlock.Kind.TIMED) ->
                listOf(BlockOutcome.COMPLETED, BlockOutcome.ABANDONED)
            block.kind == WorkoutBlock.Kind.FOR_TIME && timeUp ->
                listOf(BlockOutcome.CAP_REACHED, BlockOutcome.ABANDONED)
            else -> listOf(BlockOutcome.PARTIAL, BlockOutcome.ABANDONED)
        }
    var chosen by rememberSaveable { mutableStateOf(outcomes.first().name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finish ${block.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How did it end?")
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    outcomes.forEach { option ->
                        CoachFilterChip(
                            option.name == chosen,
                            { chosen = option.name },
                            { Text(option.label) },
                        )
                    }
                }
                if (rounds)
                    CoachTextInput(
                        "Reps of an unfinished round · optional",
                        repetitions,
                        { repetitions = it },
                        keyboard = KeyboardType.Number,
                    )
            }
        },
        confirmButton = {
            TextButton(onClick = { onEnd(BlockOutcome.valueOf(chosen), repetitions) }) {
                Text("Finish block")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep going") } },
    )
}

/** What was done in one effort. Shared by a round and by a single run or station. */
@Composable
internal fun EntryFields(
    row: RoundEntry,
    state: GymNowState,
    enabled: Boolean,
    /** Also offers the added measurements of an exercise counted in repetitions. */
    everything: Boolean = false,
    onChange: (RoundEntry) -> Unit,
) {
    val profile = row.exercise.measurement()
    val symbol = MassText.symbol(state.massUnit)
    fun change(form: GymSetDraft) = onChange(row.copy(form = form))
    if (profile.usesLoad() && row.exercise.mode() != StrengthExercise.Mode.BODYWEIGHT)
        GymActualField(
            row.form.kilograms,
            { change(row.form.copy(kilograms = it)) },
            "Load" +
                SetDetailsPolicy.loadEntryQualifier(
                        row.exercise.id(),
                        row.form.loadBasis,
                        row.form.configuration,
                    )
                    ?.let { ", $it" }
                    .orEmpty() +
                " · $symbol",
            KeyboardType.Decimal,
            enabled,
        )
    if (profile.usesReps())
        GymActualField(
            row.form.repetitions,
            { change(row.form.copy(repetitions = it)) },
            repetitionsLabel(row.exercise.id()),
            KeyboardType.Number,
            enabled,
        )
    if (profile.usesDuration())
        GymActualField(
            row.form.seconds,
            { change(row.form.copy(seconds = it)) },
            "Time · seconds",
            KeyboardType.Number,
            enabled,
        )
    if (profile.usesDistance())
        GymActualField(
            row.form.metres,
            { change(row.form.copy(metres = it)) },
            "Distance · metres",
            KeyboardType.Decimal,
            enabled,
        )
    if (profile.usesCalories())
        GymActualField(
            row.form.measures.calories,
            { change(row.form.copy(measures = row.form.measures.copy(calories = it))) },
            "Machine calories",
            KeyboardType.Number,
            enabled,
        )
    if (everything || measuresLead(row.exercise))
        MeasureFields(row.exercise, row.form.measures, enabled) {
            change(row.form.copy(measures = it))
        }
}

/** Check and save one round. The values are a starting point; only what is saved is recorded. */
@Composable
internal fun RoundDialog(model: SharedGymNowCoordinator, state: GymNowState) {
    val rows = state.round ?: return
    val enabled = !state.busy && state.view?.pending() == null
    val round = (state.view?.observed()?.openBlock()?.rounds ?: 0) + 1
    val scroll = rememberScrollState()
    AlertDialog(
        onDismissRequest = model.blocks::closeRound,
        title = { Text("Round $round: what did you do?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Above the list, not in it: with several exercises the reason a round was not
                // saved used to be off the screen (C1-32).
                state.error?.let {
                    SemanticCard(Tile.Warning) {
                        Text(
                            it,
                            Modifier.testTag("round-error").semantics {
                                liveRegion = LiveRegionMode.Assertive
                            },
                        )
                    }
                }
                Column(
                    Modifier.weight(1f, fill = false)
                        .verticalScroll(scroll)
                        .testTag("round-dialog"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rows.forEach { row ->
                        val name = row.exercise.name()
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        model.blocks.otherChoices(row.slotId).forEach { other ->
                            TextButton(
                                onClick = { model.blocks.chooseStation(row.slotId, other.id()!!) },
                                enabled = enabled,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("I did ${other.exercise().name()} instead")
                            }
                        }
                        BlockCheck("Left out this round", row.skipped, enabled) {
                            model.blocks.changeRound(row.copy(skipped = it))
                        }
                        if (!row.skipped) {
                            EntryFields(row, state, enabled) { model.blocks.changeRound(it) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = model.blocks::saveRound,
                enabled = enabled,
                modifier = Modifier.testTag("round-save"),
            ) {
                Text("Save round")
            }
        },
        dismissButton = { TextButton(onClick = model.blocks::closeRound) { Text("Cancel") } },
    )
}

/** The blocks of a finished workout, as they were done. */
@Composable
fun WorkoutBlockResults(
    blocks: List<BlockRecord>,
    compared: Map<String, ConditioningAnalytics.Attempt> = emptyMap(),
    session: StrengthSession? = null,
    /** 0.41: what was done inside a block, under its result. */
    inside: @Composable (BlockRecord) -> Unit = {},
) {
    if (blocks.isEmpty()) return
    Column(
        Modifier.testTag("block-results"),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
    ) {
        Text(
            "Blocks",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        blocks.forEachIndexed { index, record ->
            Column {
                Text(
                    "${index + 1}. ${record.block.title}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "${record.block.kind.label} · ${WorkoutBlockText.summary(record.block)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(WorkoutBlockText.result(record), style = MaterialTheme.typography.bodyMedium)
                session?.let { whole ->
                    WorkoutBlockText.partTimes(BlockParts.time(record, whole)).forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
                val attempt = compared[record.block.id]
                if (attempt?.value != null && (attempt.improvement || attempt.previous == null))
                    SetBadgeText(
                        SetBadge(
                            if (attempt.improvement) "New best for this block"
                            else "First benchmark for this block",
                            attempt.improvement,
                        )
                    )
                inside(record)
            }
        }
    }
}
