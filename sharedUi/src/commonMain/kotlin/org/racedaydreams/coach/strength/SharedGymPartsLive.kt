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
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.hyrox.MixedWorkoutGuidance
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*

/**
 * 0.35: runs and stations one at a time. The athlete starts and finishes each part; time passing
 * never does it for them. Every clock comes from the workout's active time, so a locked phone, a
 * restart or a clock change cannot shift it.
 */
@Composable
internal fun OpenParts(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    execution: GymExecution,
    plan: WorkoutStructure,
    block: WorkoutBlock,
    progress: BlockProgress,
    enabled: Boolean,
) {
    var ending by rememberSaveable(block.id) { mutableStateOf(false) }
    val slots = execution.slots().filter { it.id() in block.slotIds }
    fun slot(id: String?) = slots.firstOrNull { it.id() == id }
    fun name(step: BlockParts.Step) =
        slot(step.slotId)?.exercise()?.name().orEmpty() +
            if ((block.rounds ?: 1) > 1) ", round ${step.round + 1}" else ""
    fun task(step: BlockParts.Step) =
        slot(step.slotId)?.let { stationLine(it, block, step.round, state) }.orEmpty()

    val elapsed = progress.elapsedMillis(execution.activeMillis())
    val clock = BlockClock.at(block, elapsed, progress.adjustmentSeconds)
    val capped = clock.phase == BlockClock.Phase.TIME_UP && block.kind == WorkoutBlock.Kind.FOR_TIME
    val steps = BlockParts.steps(block)
    val open = progress.segments.lastOrNull { it.endMillis == null }
    val working = open?.takeIf { it.kind == BlockPart.Kind.WORK }
    val current = working?.let { BlockParts.Step(it.round, it.slotId!!) }
    val next = BlockParts.next(block, progress)
    val shown = current ?: next
    val finished =
        steps.count { step ->
            progress.segments.any {
                it.slotId == step.slotId && it.round == step.round && it.endMillis != null
            }
        }

    Panel(Modifier.testTag("live-parts")) {
        Text(
            "Block ${plan.blocks.indexOf(block) + 1} of ${plan.blocks.size} · ${block.title}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            if (next == null && working == null) "All ${steps.size} parts are over"
            else "Part ${minOf(finished + 1, steps.size)} of ${steps.size}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("live-part-count"),
        )
        LinearProgressIndicator(
            progress = { if (steps.isEmpty()) 0f else finished.toFloat() / steps.size },
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        )
        Text(
            when {
                current != null -> name(current)
                open != null -> "Resting"
                next == null -> "Finish the block when you are ready"
                progress.segments.isEmpty() -> "First: ${name(next)}"
                else -> "Next: ${name(next)}"
            },
            style = MaterialTheme.typography.headlineSmall,
            modifier =
                Modifier.testTag("live-part-name").semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
        )
        val since =
            when {
                open != null -> open.startMillis
                else -> progress.segments.lastOrNull()?.endMillis ?: 0
            }
        Text(
            WorkoutBlockText.clock(elapsed - since),
            style =
                MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("live-part-clock"),
        )
        Text(
            when {
                working != null -> "Time for this part"
                open != null -> "Rest so far"
                progress.segments.isEmpty() -> "Since the block started"
                else -> "Between parts"
            } +
                " · ${WorkoutBlockText.clock(elapsed)} in total" +
                (clock.blockRemainingMillis
                    ?.takeIf { !capped }
                    ?.let { " · ${WorkoutBlockText.countdown(it)} left" }
                    .orEmpty()),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (capped)
            SemanticCard(Tile.Warning) {
                Text("Time cap reached. Finish the block, or carry on for your own record.")
            }
        if (shown != null) {
            Text(
                "Target: ${task(shown)}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("live-part-target"),
            )
            MixedWorkoutGuidance.forStep(shown, slots, progress, execution.actualSets())?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
        val wide = Modifier.fillMaxWidth().heightIn(min = 64.dp)
        if (current != null) {
            val ready =
                remember(progress, execution.actualSets(), state.massUnit) {
                    model.blocks.readyPart()
                }
            if (ready != null) {
                Button(
                    onClick = { model.blocks.confirmPart(ready) },
                    enabled = enabled,
                    modifier = wide.testTag("live-part-done"),
                ) {
                    Text("${ready.exercise.name()} done")
                }
                Text(
                    "Saves ${savedLine(ready, state)} and this time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = model.blocks::openPart,
                    enabled = enabled,
                    modifier = wide.testTag("live-part-other"),
                ) {
                    Text("Stop and enter something else")
                }
            } else
                Button(
                    onClick = model.blocks::openPart,
                    enabled = enabled,
                    modifier = wide.testTag("live-part-other"),
                ) {
                    Text("Stop and enter the result")
                }
            TextButton(
                onClick = { model.blocks.undoPart(current) },
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Started by mistake")
            }
        } else if (next != null) {
            Button(
                onClick = { model.blocks.startPart(next) },
                enabled = enabled,
                modifier = wide.testTag("live-part-start"),
            ) {
                Text("Start ${name(next)}")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (open == null)
                    OutlinedButton(
                        onClick = model.blocks::restBetweenParts,
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = 56.dp).testTag("live-part-rest"),
                    ) {
                        Text("Rest")
                    }
                TextButton(
                    onClick = { model.blocks.skipPart(next) },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 56.dp).testTag("live-part-skip"),
                ) {
                    Text("Leave this part out")
                }
            }
        }
        val after = shown?.let { steps.getOrNull(steps.indexOf(it) + 1) }
        if (after != null)
            Text(
                "Then: ${name(after)} · ${task(after).substringAfter(" · ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        if (working == null) {
            val whole = next == null && progress.rounds >= (block.rounds ?: 1) && !capped
            val finish: () -> Unit = {
                if (whole) model.blocks.endBlock(BlockOutcome.COMPLETED) else ending = true
            }
            val size = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("live-finish-block")
            if (next == null)
                Button(onClick = finish, enabled = enabled, modifier = size) {
                    Text("Finish block")
                }
            else
                OutlinedButton(onClick = finish, enabled = enabled, modifier = size) {
                    Text("Stop the block here")
                }
        }
        if (progress.segments.any { it.kind == BlockPart.Kind.WORK && it.endMillis != null })
            WhyDetails("Done so far") {
                DoneParts(model, state, execution, block, progress, enabled)
            }
        BlockOverview(execution, plan)
    }
    if (ending)
        EndBlockDialog(block, capped, { ending = false }, partial = false) { outcome, _ ->
            ending = false
            model.blocks.endBlock(outcome)
        }
}

/** Finished parts with their results, each open to correction. */
@Composable
internal fun DoneParts(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    execution: GymExecution,
    block: WorkoutBlock,
    progress: BlockProgress,
    enabled: Boolean,
) {
    for (part in progress.segments) {
        if (part.kind != BlockPart.Kind.WORK || part.endMillis == null) continue
        val slot = execution.slots().firstOrNull { it.id() == part.slotId } ?: continue
        val name =
            slot.exercise().name() +
                if ((block.rounds ?: 1) > 1) ", round ${part.round + 1}" else ""
        val set = execution.actualSets().firstOrNull { it.actual().id() == part.setId }
        val step = BlockParts.Step(part.round, part.slotId!!)
        Column {
            Text(
                "$name · " + partLine(part, set?.let { it.exercise() to it.actual() }, state),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (part.outcome == BlockPart.Outcome.SKIPPED) {
                if (progress.endedAtMillis == null)
                    TextButton(
                        onClick = { model.blocks.undoPart(step) },
                        enabled = enabled,
                        modifier =
                            Modifier.heightIn(min = 48.dp).semantics {
                                contentDescription = "Do $name after all"
                            },
                    ) {
                        Text("Do it after all")
                    }
            } else
                TextButton(
                    onClick = { model.blocks.correctPart(block.id, step) },
                    enabled = enabled,
                    modifier =
                        Modifier.heightIn(min = 48.dp).semantics {
                            contentDescription = "Correct $name"
                        },
                ) {
                    Text(if (set == null) "Enter the result" else "Correct")
                }
        }
    }
}

/** "4:10 · 1,000 m · treadmill display", or what is not known about it. */
internal fun partLine(
    part: BlockPart,
    result: Pair<StrengthExercise, StrengthSession.SetEntry>?,
    state: GymNowState,
): String =
    listOfNotNull(
            part.outcome?.takeIf { it != BlockPart.Outcome.COMPLETED }?.label,
            part.seconds
                ?.takeIf { part.outcome != BlockPart.Outcome.SKIPPED }
                ?.let { WorkoutBlockText.clock((it * 1000).toLong()) },
            result?.let { (exercise, set) -> strengthSetSummary(set, state.massUnit, false) }
                ?: "no result recorded".takeIf { part.outcome != BlockPart.Outcome.SKIPPED },
        )
        .joinToString(" · ")

/** Check and save one part. Its clock stopped when this opened. */
@Composable
internal fun PartDialog(model: SharedGymNowCoordinator, state: GymNowState) {
    val entry = state.part ?: return
    val enabled = !state.busy && state.view?.pending() == null
    val correcting = entry.endedMillis == null
    AlertDialog(
        onDismissRequest = model.blocks::closePart,
        title = { Text("${entry.row.exercise.name()}: what did you do?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).testTag("part-dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.error?.let { SemanticCard(Tile.Warning) { Text(it) } }
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(BlockPart.Outcome.COMPLETED, BlockPart.Outcome.PARTIAL).forEach { option
                        ->
                        CoachFilterChip(
                            option == entry.outcome,
                            {
                                model.blocks.changePart(
                                    entry.copy(
                                        outcome = option,
                                        row =
                                            if (option == BlockPart.Outcome.COMPLETED)
                                                entry.row.copy(skipped = false)
                                            else entry.row,
                                    )
                                )
                            },
                            {
                                Text(
                                    if (option == BlockPart.Outcome.COMPLETED) "All of it"
                                    else "Not all of it"
                                )
                            },
                        )
                    }
                }
                if (entry.outcome == BlockPart.Outcome.PARTIAL && !correcting)
                    BlockCheck("I don't know how much", entry.row.skipped, enabled) {
                        model.blocks.changePart(entry.copy(row = entry.row.copy(skipped = it)))
                    }
                if (!entry.row.skipped)
                    EntryFields(entry.row, state, enabled, everything = true) {
                        model.blocks.changePart(entry.copy(row = it))
                    }
            }
        },
        confirmButton = {
            TextButton(
                onClick = model.blocks::savePart,
                enabled = enabled,
                modifier = Modifier.testTag("part-save"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = model.blocks::closePart) {
                Text(if (correcting) "Cancel" else "Keep going")
            }
        },
    )
}
