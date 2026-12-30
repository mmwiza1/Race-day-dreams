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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*

/** What is typed for one block of a past workout. Anything left blank stays unknown. */
data class PastBlockEntry(
    val title: String = "",
    val kind: WorkoutBlock.Kind = WorkoutBlock.Kind.TIMED,
    /** Length or cap, as minutes:seconds. */
    val length: String = "",
    /** Rounds that were planned, or intervals. */
    val planned: String = "",
    val work: String = "",
    val rest: String = "",
    val outcome: BlockOutcome = BlockOutcome.COMPLETED,
    /** Whole rounds (or intervals) that were done. */
    val rounds: String = "",
    val partial: String = "",
    /** Time really spent, as minutes:seconds. */
    val elapsed: String = "",
    /** 0.35: all the time between runs and stations, as minutes:seconds. */
    val transitions: String = "",
    /** Positions of the draft's exercises that were in the block. */
    val exercises: Set<Int> = emptySet(),
    /** False until the athlete says how a planned block ended. */
    val answered: Boolean = true,
)

/** 0.34: blocks of a workout entered or corrected afterwards. Pure rules, shared by the form. */
object HistoricalBlocks {
    /** Blocks whose exercises carry targets were prescribed; only their results can change. */
    fun prescribed(record: BlockRecord): Boolean = record.stations.any { it.target() != null }

    /** 0.42: a planned block as a start. How it went is left for the athlete to say. */
    fun planned(
        block: WorkoutBlock,
        outline: GymWorkoutDefinition,
        exercises: List<StrengthExercise>,
    ): PastBlockEntry {
        val own =
            outline.slots().filter { it.id() in block.slotIds }.map { it.exercise().id() }.toSet()
        return PastBlockEntry(
            block.title,
            block.kind,
            clockText(block.seconds),
            block.rounds?.toString().orEmpty(),
            clockText(block.workSeconds),
            clockText(block.restSeconds),
            exercises = exercises.indices.filter { exercises[it].id() in own }.toSet(),
            answered = false,
        )
    }

    fun entry(
        record: BlockRecord,
        groups: List<StrengthSession.ExerciseSets>,
        remembered: List<StrengthExercise> = emptyList(),
    ): PastBlockEntry {
        val block = record.block
        return PastBlockEntry(
            block.title,
            block.kind,
            clockText(block.seconds),
            block.rounds?.toString().orEmpty(),
            clockText(block.workSeconds),
            clockText(block.restSeconds),
            record.outcome,
            (if (intervals(block.kind) && record.intervals.isNotEmpty())
                    record.intervals.count { it.outcome == IntervalResult.Outcome.COMPLETED }
                else record.rounds)
                ?.toString()
                .orEmpty(),
            record.partialRepetitions?.toString().orEmpty(),
            clockText(record.elapsedSeconds?.toInt()),
            clockText(record.transitionSeconds),
            groups.indices
                .filter { i -> groups[i].sets().any { it.id() in record.setIds } }
                .toSet() +
                remembered.indices
                    .filter { i ->
                        record.stations.any { it.exercise().id() == remembered[i].id() }
                    }
                    .map { groups.size + it },
        )
    }

    fun intervals(kind: WorkoutBlock.Kind): Boolean =
        kind == WorkoutBlock.Kind.EMOM || kind == WorkoutBlock.Kind.INTERVALS

    /** Reads [entry], or throws an [IllegalArgumentException] saying what to correct. */
    fun record(
        entry: PastBlockEntry,
        original: BlockRecord?,
        groups: List<StrengthSession.ExerciseSets>,
        others: List<BlockRecord>,
        newId: () -> String,
        /** 0.42: exercises without sets, counted on after [groups] in [PastBlockEntry]. */
        remembered: List<StrengthExercise> = emptyList(),
    ): BlockRecord {
        require(entry.answered) { "Say how this block ended." }
        val rounds = whole(entry.rounds, "rounds done")
        val partial = whole(entry.partial, "reps of the unfinished round")
        val elapsed = time(entry.elapsed, "time taken")
        // Measured parts keep their own times; a typed total is only for a workout without them.
        val transitions =
            if (original?.segments?.isNotEmpty() == true) null
            else time(entry.transitions, "time between parts")
        require(transitions == null || elapsed == null || transitions <= elapsed) {
            "The time between parts is longer than the block."
        }
        require(rounds == null || entry.outcome != BlockOutcome.SKIPPED) {
            "A skipped block has no rounds."
        }
        if (original != null && prescribed(original)) {
            return original.copy(
                outcome = entry.outcome,
                elapsedSeconds =
                    if (entry.elapsed == clockText(original.elapsedSeconds?.toInt()))
                        original.elapsedSeconds
                    else elapsed?.toDouble(),
                // Interval results are kept as they were answered; the count only reads them.
                rounds =
                    if (intervals(original.block.kind) && original.intervals.isNotEmpty())
                        original.rounds
                    else rounds,
                partialRepetitions = partial,
                transitionSeconds = transitions,
            )
        }
        require(entry.title.isNotBlank()) { "Name the block, for example “Block 1”." }
        val taken = others.flatMap { it.setIds }.toSet()
        val own = entry.exercises.sorted().mapNotNull(groups::getOrNull)
        val bare = entry.exercises.sorted().mapNotNull { remembered.getOrNull(it - groups.size) }
        require(own.isNotEmpty() || bare.isNotEmpty()) {
            "Choose the exercises that were in this block."
        }
        require(own.none { group -> group.sets().any { it.id() in taken } }) {
            "One of these exercises is already in another block."
        }
        val planned = whole(entry.planned, "number of rounds")
        val kind = entry.kind
        val interval = intervals(kind)
        val stations =
            (own.map { it.exercise() } + bare).map { exercise ->
                val kept = original?.stations?.firstOrNull { it.exercise() == exercise }?.id()
                GymWorkoutDefinition.Slot(kept ?: newId(), exercise, null, null)
            }
        // The same exercise twice in one block still needs two identities.
        val unique =
            stations.mapIndexed { i, slot ->
                if (stations.take(i).any { it.id() == slot.id() })
                    GymWorkoutDefinition.Slot(newId(), slot.exercise(), null, null)
                else slot
            }
        val block =
            WorkoutBlock(
                original?.block?.id ?: newId(),
                entry.title.trim(),
                kind,
                original?.block?.purpose ?: WorkoutBlock.Purpose.MAIN,
                unique.map { it.id() },
                seconds = if (interval) null else time(entry.length, "block length"),
                rounds =
                    when (kind) {
                        WorkoutBlock.Kind.SETS,
                        WorkoutBlock.Kind.TIMED,
                        WorkoutBlock.Kind.AMRAP -> null
                        // A circuit entered afterwards may only be known by what was done.
                        WorkoutBlock.Kind.ROUNDS,
                        WorkoutBlock.Kind.FOR_TIME ->
                            planned ?: rounds?.takeIf { entry.outcome == BlockOutcome.COMPLETED }
                        else -> planned
                    },
                workSeconds = if (interval) time(entry.work, "interval length") else null,
                restSeconds =
                    if (kind == WorkoutBlock.Kind.INTERVALS) time(entry.rest, "easy time") else null,
            )
        require(!interval || rounds == null || rounds <= block.rounds!!) {
            "The block had ${block.rounds} intervals."
        }
        return BlockRecord(
            block,
            unique,
            entry.outcome,
            elapsed?.toDouble(),
            rounds,
            partial,
            emptyList(),
            own.flatMap { group -> group.sets().map { it.id() } },
            transitionSeconds = transitions,
        )
    }

    /**
     * Keeps the blocks true after sets change: a removed set leaves its block, and a set added to
     * an exercise that belongs to one block joins it. A set that never had a block stays without.
     */
    fun reconciled(
        blocks: List<BlockRecord>,
        groups: List<StrengthSession.ExerciseSets>,
        withoutBlock: Set<String>,
    ): List<BlockRecord> {
        val ids = groups.flatMap { group -> group.sets().map { it.id() } }.toSet()
        val joined = mutableMapOf<String, MutableList<String>>()
        for (group in groups) {
            val own = group.sets().map { it.id() }
            val owner = blocks.filter { b -> own.any { it in b.setIds } }.singleOrNull() ?: continue
            joined.getOrPut(owner.block.id) { mutableListOf() } +=
                own.filter { it !in owner.setIds && it !in withoutBlock }
        }
        return blocks.map { record ->
            val kept = record.keeping(ids)
            kept.copy(setIds = kept.setIds + joined[record.block.id].orEmpty())
        }
    }

    private fun whole(text: String, what: String): Int? {
        if (text.isBlank()) return null
        return requireNotNull(text.trim().toIntOrNull()?.takeIf { it >= 0 }) {
            "Enter the $what as a whole number."
        }
    }

    private fun time(text: String, what: String): Int? {
        if (text.isBlank()) return null
        return requireNotNull(clockSeconds(text)) {
            "Enter the $what as minutes and seconds, for example 5:00."
        }
    }
}

/** The blocks of a past workout: optional, and ordinary logging never needs them. */
@Composable
internal fun HistoricalBlockSection(form: HistoricalStrengthForm, enabled: Boolean) {
    val blocks = form.reconciledBlocks()
    var open by rememberSaveable { mutableStateOf(blocks.isNotEmpty()) }
    // "" adds a block; a block's id corrects it.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    StrengthDetailsToggle("Blocks, circuits and intervals (optional)", open, Glyph.LIST) {
        open = !open
    }
    if (!open) return
    Panel(Modifier.testTag("past-blocks")) {
        if (blocks.isEmpty())
            Text(
                "Save the exercises first, then group them into the blocks you did. Leave out anything you don't remember."
            )
        blocks.forEach { record ->
            Text(record.block.title, style = MaterialTheme.typography.titleSmall)
            Text(
                "${record.block.kind.label} · ${WorkoutBlockText.summary(record.block)}\n" +
                    WorkoutBlockText.result(record) +
                    "\n" +
                    record.stations.joinToString { it.exercise().name() },
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = { editing = record.block.id },
                    enabled = enabled,
                    modifier =
                        Modifier.heightIn(min = 48.dp).semantics {
                            contentDescription = "Correct ${record.block.title}"
                        },
                ) {
                    Text("Correct")
                }
                TextButton(
                    onClick = { form.removeBlock(record.block.id) },
                    enabled = enabled,
                    modifier =
                        Modifier.heightIn(min = 48.dp).semantics {
                            contentDescription = "Remove block ${record.block.title}, keep its sets"
                        },
                ) {
                    Text("Remove block, keep sets")
                }
            }
        }
        OutlinedButton(
            onClick = { editing = "" },
            enabled = enabled && form.blockExercises.isNotEmpty() && blocks.size < 20,
            modifier = Modifier.heightIn(min = 48.dp).testTag("past-block-add"),
        ) {
            Text("Add a block")
        }
    }
    editing?.let { id ->
        val original = blocks.firstOrNull { it.block.id == id }
        PastBlockDialog(form, original, blocks.size, { editing = null })
    }
}

@Composable
private fun PastBlockDialog(
    form: HistoricalStrengthForm,
    original: BlockRecord?,
    count: Int,
    onDismiss: () -> Unit,
) {
    var entry by remember {
        mutableStateOf(
            original?.let {
                HistoricalBlocks.entry(it, form.groups, form.remembered.map { r -> r.exercise })
            } ?: PastBlockEntry(title = "Block ${count + 1}")
        )
    }
    var problem by remember { mutableStateOf<String?>(null) }
    val fixed = original != null && HistoricalBlocks.prescribed(original)
    val interval = HistoricalBlocks.intervals(entry.kind)
    val clock = ClockKeyboard
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (original == null) "Add a block" else "Correct ${original.block.title}")
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).testTag("past-block-dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                problem?.let { SemanticCard(Tile.Warning) { Text(it) } }
                val outline = form.outline
                if (original == null && outline?.structure() != null) {
                    Text("Start from a planned block", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        outline.structure()!!.blocks.forEach { block ->
                            OutlinedButton({
                                entry =
                                    HistoricalBlocks.planned(block, outline, form.blockExercises)
                            }) {
                                Text(block.title)
                            }
                        }
                    }
                }
                if (!fixed) {
                    Entry("Name", entry.title, KeyboardType.Text) {
                        entry = entry.copy(title = it.take(60))
                    }
                    FlowRow(
                        Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WorkoutBlock.Kind.entries.forEach { kind ->
                            CoachFilterChip(
                                kind == entry.kind,
                                { entry = entry.copy(kind = kind) },
                                { Text(kind.label) },
                            )
                        }
                    }
                    Text(
                        WorkoutBlockText.explanation(entry.kind),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (interval) {
                        Entry("Number of intervals", entry.planned) {
                            entry = entry.copy(planned = it)
                        }
                        Entry("Interval · minutes:seconds", entry.work, clock) {
                            entry = entry.copy(work = it)
                        }
                        if (entry.kind == WorkoutBlock.Kind.INTERVALS)
                            Entry("Easy between · minutes:seconds, optional", entry.rest, clock) {
                                entry = entry.copy(rest = it)
                            }
                    } else {
                        val needed =
                            entry.kind == WorkoutBlock.Kind.TIMED ||
                                entry.kind == WorkoutBlock.Kind.AMRAP
                        Entry(
                            "Length · minutes:seconds" + if (needed) "" else ", optional",
                            entry.length,
                            clock,
                        ) {
                            entry = entry.copy(length = it)
                        }
                        if (
                            entry.kind == WorkoutBlock.Kind.ROUNDS ||
                                entry.kind == WorkoutBlock.Kind.FOR_TIME
                        )
                            Entry("Rounds planned", entry.planned) {
                                entry = entry.copy(planned = it)
                            }
                    }
                    Text("Exercises in this block", style = MaterialTheme.typography.labelLarge)
                    form.blockExercises.forEachIndexed { index, exercise ->
                        BlockCheck(exercise.name(), index in entry.exercises, true) {
                            entry =
                                entry.copy(
                                    exercises =
                                        if (it) entry.exercises + index else entry.exercises - index
                                )
                        }
                    }
                } else
                    Text(
                        "${original!!.block.kind.label} · ${WorkoutBlockText.summary(original.block)}"
                    )
                Text("How did it end?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BlockOutcome.entries
                        .filter {
                            it != BlockOutcome.CAP_REACHED ||
                                entry.kind == WorkoutBlock.Kind.FOR_TIME
                        }
                        .forEach { option ->
                            CoachFilterChip(
                                entry.answered && option == entry.outcome,
                                { entry = entry.copy(outcome = option, answered = true) },
                                { Text(option.label) },
                            )
                        }
                }
                if (
                    entry.kind != WorkoutBlock.Kind.SETS &&
                        !(interval && original?.intervals?.isNotEmpty() == true)
                )
                    Entry(
                        if (interval) "Intervals done, if known" else "Whole rounds, if known",
                        entry.rounds,
                    ) {
                        entry = entry.copy(rounds = it)
                    }
                if (!interval && entry.kind != WorkoutBlock.Kind.SETS)
                    Entry("Reps of an unfinished round, if any", entry.partial) {
                        entry = entry.copy(partial = it)
                    }
                Entry("Time taken · minutes:seconds, if known", entry.elapsed, clock) {
                    entry = entry.copy(elapsed = it)
                }
                val runs =
                    original?.stations?.any { BlockParts.isRun(it) } == true ||
                        entry.exercises.any {
                            RunSegment.matches(form.blockExercises.getOrNull(it)?.id())
                        }
                if (runs && original?.segments.isNullOrEmpty())
                    Entry(
                        "All time between runs and stations · minutes:seconds, if known",
                        entry.transitions,
                        clock,
                    ) {
                        entry = entry.copy(transitions = it)
                    }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    problem = form.saveBlock(original?.block?.id, entry)
                    if (problem == null) onDismiss()
                },
                modifier = Modifier.testTag("past-block-save"),
            ) {
                Text("Save block")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Entry(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Number,
    change: (String) -> Unit,
) = CoachTextInput(label, value, change, keyboard = keyboard)
