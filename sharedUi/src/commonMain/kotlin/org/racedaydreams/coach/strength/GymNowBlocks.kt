package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** Timed blocks, rounds, and runs and stations while a workout is open. */
class GymNowBlocks
internal constructor(
    private val core: GymNowCore,
    private val blockDone: () -> Unit,
    private val blockStarted: () -> Unit,
) {
    /** 0.34: starts a block. Its clock is the workout's own active time, so a pause stops it. */
    fun startBlock(blockId: String) =
        core.command {
            core.coordinator.startBlock(blockId)
            blockStarted()
        }

    fun skipBlock(blockId: String) = core.command { core.coordinator.skipBlock(blockId) }

    /** 0.34: ends the open block. An unfinished round is never counted as a whole one. */
    fun endBlock(outcome: BlockOutcome, partialRepetitions: String = "") =
        core.command {
            core.coordinator.endBlock(
                outcome,
                enteredWhole(partialRepetitions, "repetitions of the unfinished round"),
            )
            blockDone()
            core.mutable.update { it.copy(round = null, part = null) }
        }

    private fun openBlock(): BlockProgress =
        requireNotNull(core.coordinator.view().observed()?.openBlock()) { "Start a block first." }

    /** 0.34: gives the open block more time, or less. */
    fun adjustBlock(seconds: Int) =
        core.command {
            val open = openBlock()
            core.coordinator.changeBlock(
                open.copy(adjustmentSeconds = open.adjustmentSeconds + seconds)
            )
        }

    /** 0.34: what happened in each of these intervals; null clears an answer given by mistake. */
    fun markIntervals(blockId: String, indexes: List<Int>, outcome: IntervalResult.Outcome?) =
        core.command {
            val progress =
                requireNotNull(
                    core.coordinator.view().observed()?.blocks()?.firstOrNull {
                        it.blockId == blockId
                    }
                ) {
                    "This block has not been started."
                }
            val others = progress.intervals.filterNot { it.index in indexes }
            core.coordinator.changeBlock(
                progress.copy(
                    intervals =
                        (others +
                                outcome
                                    ?.let { indexes.map { index -> IntervalResult(index, it) } }
                                    .orEmpty())
                            .sortedBy { it.index }
                )
            )
        }

    /** 0.34: a round counted without entering each exercise, or one taken back. */
    fun countRound(delta: Int) =
        core.command {
            val open = openBlock()
            core.coordinator.changeBlock(open.copy(rounds = (open.rounds + delta).coerceAtLeast(0)))
        }

    /**
     * 0.34: opens the next round for checking. Each exercise starts from what was recorded last
     * time in this workout, or from its target; nothing counts until the athlete saves it.
     */
    fun openRound() {
        val rows = nextRound() ?: return
        core.mutable.update { it.copy(error = null, round = rows) }
    }

    private fun nextRound(): List<RoundEntry>? {
        val execution = core.mutable.value.view?.observed() ?: return null
        val open = execution.openBlock() ?: return null
        val block = execution.prescription()?.structure()?.block(open.blockId) ?: return null
        // 0.41: an exercise at its set limit has left the round; one of a choice stands for it.
        val due =
            WorkoutBlocks.due(block, execution.slots(), execution.actualSets()).filterNot {
                it.finished
            }
        return due.map { it.slotId }
            .mapNotNull { id ->
                execution
                    .slots()
                    .firstOrNull { it.id() == id }
                    ?.let { slot ->
                        val done =
                            execution.actualSets().filter { row ->
                                row.slotId() == id && row.actual().countsAsWorkingSet()
                            }
                        RoundEntry(
                            id,
                            slot.exercise(),
                            roundForm(
                                slot,
                                done.lastOrNull()?.actual(),
                                done.size,
                                core.mutable.value.massUnit,
                            ),
                        )
                    }
            }
    }

    /**
     * 0.34.1: the next round exactly as it would be saved, for confirming with one tap. Null while
     * something only the athlete knows, such as a weight, has not been entered yet.
     */
    fun readyRound(): List<RoundEntry>? {
        val unit = core.mutable.value.massUnit
        return nextRound()?.takeIf { rows ->
            rows.isNotEmpty() &&
                rows.all { row ->
                    (!row.exercise.measurement().usesLoad() ||
                        row.exercise.mode() == StrengthExercise.Mode.BODYWEIGHT ||
                        row.form.kilograms.isNotBlank()) &&
                        runCatching { gymDraftSet(row.exercise, row.form, unit) }.isSuccess
                }
        }
    }

    /** 0.34.1: saves [rows], which the athlete saw on the screen and confirmed. */
    fun confirmRound(rows: List<RoundEntry>) = saveRound(rows)

    private fun roundForm(
        slot: GymWorkoutDefinition.Slot,
        last: StrengthSession.SetEntry?,
        done: Int,
        unit: MassUnit,
    ): GymSetDraft {
        val target = slot.target()
        val step = target?.step(done)
        val number = org.racedaydreams.domain.presentation.StrengthPrescriptionText::number
        val load =
            step?.kilograms ?: last?.kilograms()?.takeIf { it > 0 } ?: target?.referenceLoadKg()
        val profile = slot.exercise().measurement()
        return core.drafts
            .newForm()
            .copy(
                kilograms =
                    if (
                        load != null &&
                            profile.usesLoad() &&
                            slot.exercise().mode() != StrengthExercise.Mode.BODYWEIGHT
                    )
                        MassText.number(load, unit)
                    else "",
                repetitions =
                    if (!profile.usesReps()) ""
                    else
                        (step?.repetitions ?: last?.reps() ?: target?.maximumReps())
                            ?.toString()
                            .orEmpty(),
                seconds =
                    if (!profile.usesDuration()) ""
                    else (target?.seconds() ?: last?.durationSeconds())?.toString().orEmpty(),
                metres =
                    if (!profile.usesDistance()) ""
                    else (target?.metres() ?: last?.distanceMetres())?.let(number).orEmpty(),
                measures =
                    MeasureDraft(
                        calories =
                            if (!profile.usesCalories()) ""
                            else target?.calories()?.toString().orEmpty(),
                        sledIncluded = last?.measures()?.sledIncluded,
                        target = MeasureDraft.of(last?.measures()).target,
                        source = last?.measures()?.distanceSource,
                        help = MeasureDraft.of(last?.measures()).help,
                        helpDetail = MeasureDraft.of(last?.measures()).helpDetail,
                    ),
                setting = last?.setting().orEmpty(),
                loadBasis = last?.loadBasis()?.name.orEmpty(),
                configuration = last?.configuration(),
            )
    }

    /** 0.35: starts the next run or station. Its time runs from this moment. */
    fun startPart(step: BlockParts.Step) =
        core.command { core.coordinator.startPart(step.slotId, step.round) }

    fun skipPart(step: BlockParts.Step) =
        core.command { core.coordinator.skipPart(step.slotId, step.round) }

    /** 0.35: a part started or left out by mistake comes next again. */
    fun undoPart(step: BlockParts.Step) =
        core.command { core.coordinator.undoPart(step.slotId, step.round) }

    fun restBetweenParts() = core.command { core.coordinator.startRest() }

    /**
     * 0.35: the part in progress as one tap would save it, without its time. Null while something
     * only the athlete knows is missing.
     */
    fun readyPart(): RoundEntry? {
        val row = currentPart()?.second ?: return null
        val load =
            !row.exercise.measurement().usesLoad() ||
                row.exercise.mode() == StrengthExercise.Mode.BODYWEIGHT ||
                row.form.kilograms.isNotBlank()
        return row.takeIf {
            load &&
                runCatching { gymDraftSet(it.exercise, it.form, core.mutable.value.massUnit) }
                    .isSuccess
        }
    }

    private fun currentPart(): Pair<BlockPart, RoundEntry>? {
        val execution = core.mutable.value.view?.observed() ?: return null
        val part =
            execution.openBlock()?.segments?.lastOrNull {
                it.endMillis == null && it.slotId != null
            } ?: return null
        val slot = execution.slots().firstOrNull { it.id() == part.slotId } ?: return null
        val done = execution.actualSets().filter { it.slotId() == part.slotId }
        // A run is the same distance as another run of the workout, so its source carries over.
        val last =
            done.lastOrNull()
                ?: execution.actualSets().lastOrNull {
                    BlockParts.isRun(slot) && it.exercise() == slot.exercise()
                }
        return part to
            RoundEntry(
                slot.id(),
                slot.exercise(),
                roundForm(slot, last?.actual(), part.round, core.mutable.value.massUnit),
            )
    }

    /** The measured time belongs to the result unless the athlete typed another one. */
    private fun timed(row: RoundEntry, part: BlockPart, endedMillis: Long): RoundEntry {
        val seconds = ((endedMillis - part.startMillis) / 1000).coerceAtLeast(1)
        val form = row.form
        return row.copy(
            form =
                if (row.exercise.measurement().usesDuration())
                    form.copy(seconds = seconds.toString())
                else
                    form.copy(
                        measures =
                            form.measures.copy(
                                time =
                                    org.racedaydreams.domain.presentation.WorkoutBlockText.clock(
                                        seconds * 1000
                                    )
                            )
                    )
        )
    }

    private fun blockMillis(): Long {
        val execution = requireNotNull(core.coordinator.observe().observed())
        return openBlock().elapsedMillis(execution.activeMillis())
    }

    /** 0.35: the part was done as shown. Saves the result with the time until now. */
    fun confirmPart(row: RoundEntry) {
        val part = currentPart()?.first ?: return
        core.command {
            val ended = blockMillis()
            core.coordinator.finishPart(
                result(timed(row, part, ended)),
                BlockPart.Outcome.COMPLETED,
                ended,
            )
        }
    }

    /** Reads the clock once, as the visible workout does every second. */
    internal fun observeNow() = core.command { core.coordinator.observe() }

    /** 0.35: stops the clock of the part and opens its result. Nothing is saved until confirmed. */
    fun openPart() {
        val (part, row) = currentPart() ?: return
        val execution = core.mutable.value.view?.observed() ?: return
        val open = execution.openBlock() ?: return
        val ended = open.elapsedMillis(execution.activeMillis())
        core.mutable.update {
            it.copy(
                error = null,
                part = PartEntry(open.blockId, part.round, timed(row, part, ended), ended),
            )
        }
    }

    /** 0.35: opens a finished part, to correct what was recorded or add what was not. */
    fun correctPart(blockId: String, step: BlockParts.Step) {
        val execution = core.mutable.value.view?.observed() ?: return
        val part =
            execution
                .blocks()
                .firstOrNull { it.blockId == blockId }
                ?.segments
                ?.firstOrNull { it.slotId == step.slotId && it.round == step.round } ?: return
        val slot = execution.slots().firstOrNull { it.id() == step.slotId } ?: return
        val saved = execution.actualSets().firstOrNull { it.actual().id() == part.setId }
        val row =
            if (saved != null) RoundEntry(step.slotId, saved.exercise(), core.formOf(saved))
            else
                timed(
                    RoundEntry(
                        step.slotId,
                        slot.exercise(),
                        roundForm(slot, null, step.round, core.mutable.value.massUnit),
                    ),
                    part,
                    part.endMillis ?: return,
                )
        core.mutable.update {
            it.copy(
                error = null,
                part =
                    PartEntry(
                        blockId,
                        step.round,
                        row,
                        null,
                        part.outcome ?: BlockPart.Outcome.COMPLETED,
                    ),
            )
        }
    }

    fun changePart(entry: PartEntry) {
        if (!core.mutable.value.busy) core.mutable.update { it.copy(part = entry) }
    }

    fun closePart() {
        if (!core.mutable.value.busy) core.mutable.update { it.copy(part = null) }
    }

    /** 0.35: saves the entered result, or only that the part was cut short. */
    fun savePart() {
        val entry = core.mutable.value.part ?: return
        core.command(onSuccess = { core.mutable.update { it.copy(part = null) } }) {
            if (entry.endedMillis != null)
                core.coordinator.finishPart(
                    if (entry.row.skipped) null else result(entry.row),
                    if (entry.row.skipped) BlockPart.Outcome.PARTIAL else entry.outcome,
                    entry.endedMillis,
                )
            else {
                val saved =
                    core.coordinator.view().observed()?.actualSets()?.firstOrNull {
                        it.actual().id() == entry.row.form.id
                    }
                core.coordinator.correctPart(
                    entry.blockId,
                    entry.row.slotId,
                    entry.round,
                    result(entry.row, saved?.actual()),
                    entry.outcome,
                )
            }
        }
    }

    private fun result(row: RoundEntry, original: StrengthSession.SetEntry? = null) =
        GymExecutionSet(
            row.slotId,
            row.exercise,
            try {
                gymDraftSet(row.exercise, row.form, core.mutable.value.massUnit, original)
            } catch (wrong: IllegalArgumentException) {
                throw IllegalArgumentException("${row.exercise.name()}: ${wrong.message}")
            },
        )

    /** 0.41: the other exercises the athlete can do instead of [slotId], when it is a choice. */
    fun otherChoices(slotId: String): List<GymWorkoutDefinition.Slot> {
        val execution = core.mutable.value.view?.observed() ?: return emptyList()
        val block =
            execution.openBlock()?.let { execution.prescription()?.structure()?.block(it.blockId) }
                ?: return emptyList()
        val own = execution.slots().filter { it.id() in block.slotIds }
        val group = own.firstOrNull { it.id() == slotId }?.rule()?.oneOf ?: return emptyList()
        return own.filter { it.id() != slotId && it.rule()?.oneOf == group }
    }

    /** 0.41: records this round for another exercise of the same choice. */
    fun chooseStation(from: String, to: String) {
        val slot = otherChoices(from).firstOrNull { it.id() == to } ?: return
        val done =
            core.mutable.value.view!!.observed()!!.actualSets().filter {
                it.slotId() == to && it.actual().countsAsWorkingSet()
            }
        val entry =
            RoundEntry(
                to,
                slot.exercise(),
                roundForm(slot, done.lastOrNull()?.actual(), done.size, core.mutable.value.massUnit),
            )
        core.mutable.update { state ->
            state.copy(round = state.round?.map { if (it.slotId == from) entry else it })
        }
    }

    fun changeRound(entry: RoundEntry) {
        if (core.mutable.value.busy) return
        core.mutable.update { state ->
            state.copy(round = state.round?.map { if (it.slotId == entry.slotId) entry else it })
        }
    }

    fun closeRound() {
        if (!core.mutable.value.busy) core.mutable.update { it.copy(round = null) }
    }

    /** 0.34: saves the round and its efforts together, or nothing. */
    fun saveRound() {
        saveRound(core.mutable.value.round ?: return)
    }

    private fun saveRound(rows: List<RoundEntry>) {
        val unit = core.mutable.value.massUnit
        core.command(onSuccess = { core.mutable.update { it.copy(round = null) } }) {
            core.coordinator.saveRound(rows.filterNot { it.skipped }.map { result(it) })
        }
    }
}
