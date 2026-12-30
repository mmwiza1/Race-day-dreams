package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.strength.GymExecution.Event
import org.racedaydreams.domain.strength.GymExecution.EventType
import org.racedaydreams.domain.strength.GymExecution.Status
import org.racedaydreams.domain.strength.GymExecution.Tick
import org.racedaydreams.domain.time.*

/** One deterministic execution path. Callers supply clocks and persist snapshots; no IO here. */
class GymExecutionEngine private constructor(private var state: GymExecution) {
    companion object {
        @JvmStatic
        fun start(
            id: String?,
            origin: GymExecution.Origin?,
            prescription: GymWorkoutDefinition?,
            source: GymExecution.SourceReference?,
            offset: ZoneOffset?,
            at: Tick?,
        ): GymExecutionEngine {
            if (at == null) throw NullPointerException("start tick")
            val slots = prescription?.slots() ?: Immutable.list()
            val first = slots.firstOrNull()?.id()
            val event = Event(0, EventType.WORKOUT_STARTED, first, null, 0, 0, at.wallTime())
            return GymExecutionEngine(
                GymExecution(
                    id,
                    origin,
                    prescription,
                    source,
                    at.wallTime(),
                    offset,
                    Status.ACTIVE,
                    at,
                    0,
                    0,
                    first,
                    slots,
                    Immutable.list(),
                    Immutable.list(event),
                    null,
                    false,
                )
            )
        }

        /** Process interruption is an explicit gap. Never count clock downtime as exercise. */
        @JvmStatic
        fun recover(saved: GymExecution?, at: Tick?): GymExecutionEngine {
            if (saved == null) throw NullPointerException("saved execution")
            if (at == null) throw NullPointerException("recovery tick")
            require(saved.status() != Status.FINISHED && saved.status() != Status.DISCARDED) {
                "Only unfinished gym execution can be recovered."
            }
            val engine = GymExecutionEngine(saved)
            val recovered =
                if (saved.status() == Status.PAUSED) Status.PAUSED else Status.RECOVERY_REQUIRED
            engine.state =
                engine.withEvent(
                    recovered,
                    Timing(at, saved.recordedElapsedMillis(), saved.activeMillis()),
                    saved.selectedSlotId(),
                    saved.slots(),
                    saved.actualSets(),
                    EventType.RECOVERED_WITH_GAP,
                    saved.selectedSlotId(),
                    null,
                    null,
                    false,
                )
            return engine
        }
    }

    fun snapshot(): GymExecution = state

    fun observe(at: Tick?): GymExecution {
        requireUnfinished()
        val timing = timing(at)
        state =
            snapshot(
                state.status(),
                timing,
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                state.events(),
                null,
                false,
            )
        return state
    }

    fun pause(at: Tick?): GymExecution {
        requireActive()
        state =
            withEvent(
                Status.PAUSED,
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                EventType.PAUSED,
                state.selectedSlotId(),
                null,
                null,
                false,
            )
        return state
    }

    fun resume(at: Tick?): GymExecution {
        require(state.status() == Status.PAUSED || state.status() == Status.RECOVERY_REQUIRED) {
            "Only a paused or explicitly recovered workout can resume."
        }
        state =
            withEvent(
                Status.ACTIVE,
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                EventType.RESUMED,
                state.selectedSlotId(),
                null,
                null,
                false,
            )
        return state
    }

    fun selectExercise(slotId: String?, at: Tick?): GymExecution {
        requireActive()
        slot(slotId)
        if (slotId == state.selectedSlotId()) return state
        state =
            withEvent(
                state.status(),
                timing(at),
                slotId,
                state.slots(),
                state.actualSets(),
                EventType.EXERCISE_SELECTED,
                slotId,
                null,
                null,
                false,
            )
        return state
    }

    fun addExercises(added: List<GymWorkoutDefinition.Slot>?, at: Tick?): GymExecution {
        requireActive()
        require(added != null && added.isNotEmpty()) { "Choose an exercise to add." }
        val slots = state.slots() + added
        GymWorkoutDefinition.validateSlots(slots, false)
        val selected = state.selectedSlotId() ?: slots[0].id()
        state =
            withEvent(
                state.status(),
                timing(at),
                selected,
                slots,
                state.actualSets(),
                EventType.EXERCISES_ADDED,
                added[0].id(),
                null,
                null,
                false,
            )
        return state
    }

    /** Today-only replacement preserves original prescriptions and all already entered actuals. */
    fun replaceExercise(slotId: String?, replacement: StrengthExercise?, at: Tick?): GymExecution {
        requireActive()
        val original = slot(slotId)
        if (replacement == null) throw NullPointerException("replacement exercise")
        var target = original.target()
        if (target != null) {
            target =
                if (original.exercise().measurement() == replacement.measurement())
                    target.withoutLoadReference()
                else null
            if (target != null && replacement.mode() == StrengthExercise.Mode.BODYWEIGHT)
                target = target.withoutLoadReference()
        }
        val changed =
            GymWorkoutDefinition.Slot(
                slotId,
                replacement,
                target,
                original.supersetGroup(),
                original.rule(),
            )
        val slots = state.slots().map { if (it.id() == slotId) changed else it }
        state =
            withEvent(
                state.status(),
                timing(at),
                state.selectedSlotId(),
                slots,
                state.actualSets(),
                EventType.EXERCISE_REPLACED,
                slotId,
                null,
                null,
                false,
            )
        return state
    }

    /**
     * 0.41: the exercises done today instead of the planned ones, before anything is recorded. The
     * prescription stays as planned.
     */
    fun changeForToday(slots: List<GymWorkoutDefinition.Slot>, at: Tick?): GymExecution {
        requireActive()
        require(state.actualSets().isEmpty() && state.blocks().isEmpty()) {
            "Change the whole workout before the first set."
        }
        val planned = state.slots().map { it.id() }.toSet()
        require(slots.isNotEmpty() && slots.all { it.id() in planned }) {
            "Today's workout must come from the planned one."
        }
        if (slots == state.slots()) return state
        state =
            withEvent(
                state.status(),
                timing(at),
                slots[0].id(),
                slots,
                state.actualSets(),
                EventType.EXERCISE_REPLACED,
                slots[0].id(),
                null,
                null,
                false,
            )
        return state
    }

    fun saveSet(slotId: String?, actual: StrengthSession.SetEntry?, at: Tick?): GymExecution =
        saveSet(GymExecutionSet(slotId, slot(slotId).exercise(), actual), at)

    /** Identical stable-ID retries do not append events, including after completion. */
    fun saveSet(row: GymExecutionSet?, at: Tick?): GymExecution {
        if (row == null) throw NullPointerException("actual set")
        for (saved in state.actualSets()) if (saved.actual().id() == row.actual().id()) {
            if (saved == row) return state
            throw IllegalArgumentException(
                "An actual set ID cannot be reused with different evidence."
            )
        }
        requireActive()
        require(
            state.events().none {
                it.type() == EventType.SET_REMOVED && it.actualSetId() == row.actual().id()
            }
        ) {
            "A removed set's identity cannot be reused."
        }
        require(slot(row.slotId()).exercise() == row.exercise()) {
            "Actual set must retain the exercise currently being performed."
        }
        val sets = state.actualSets() + row
        GymExecution.actualBlocks(sets)
        state =
            withEvent(
                state.status(),
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                sets,
                EventType.SET_SAVED,
                row.slotId(),
                row.actual().id(),
                null,
                false,
            )
        return state
    }

    /**
     * 0.28 UX26-032: corrects a saved set in place. The identity, exercise and slot stay the same,
     * so counts, completion and every later calculation read the corrected evidence; nothing is
     * duplicated. Only an active workout can be corrected.
     */
    fun editSet(row: GymExecutionSet?, at: Tick?): GymExecution {
        if (row == null) throw NullPointerException("corrected set")
        requireActive()
        val index = state.actualSets().indexOfFirst { it.actual().id() == row.actual().id() }
        require(index >= 0) { "Only a saved set can be corrected." }
        val saved = state.actualSets()[index]
        require(saved.slotId() == row.slotId() && saved.exercise() == row.exercise()) {
            "A correction keeps the set's exercise."
        }
        if (saved == row) return state
        val sets = state.actualSets().toMutableList().also { it[index] = row }
        GymExecution.actualBlocks(sets)
        state =
            withEvent(
                state.status(),
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                Immutable.copyList(sets),
                EventType.SET_EDITED,
                row.slotId(),
                row.actual().id(),
                null,
                false,
            )
        return state
    }

    /**
     * 0.28 UX26-032: removes a saved set. Removing a working set also removes the drop-set stages
     * that directly follow it on the same exercise, so no stage is left without its set. Returns
     * the identities removed.
     */
    fun removeSet(setId: String?, at: Tick?): List<String> {
        if (setId == null) throw NullPointerException("set identity")
        requireActive()
        val sets = state.actualSets()
        val index = sets.indexOfFirst { it.actual().id() == setId }
        require(index >= 0) { "Only a saved set can be removed." }
        val target = sets[index]
        val removed = mutableListOf(target)
        if (!target.actual().dropSet()) {
            for (later in sets.drop(index + 1).filter { it.slotId() == target.slotId() }) {
                if (!later.actual().dropSet() || later.actual().warmUp()) break
                removed += later
            }
        }
        GymExecution.actualBlocks(sets.filter { it !in removed })
        val timing = timing(at)
        for (row in removed) {
            state =
                withEvent(
                    state.status(),
                    timing,
                    state.selectedSlotId(),
                    state.slots(),
                    Immutable.copyList(state.actualSets().filter { it != row }),
                    EventType.SET_REMOVED,
                    row.slotId(),
                    row.actual().id(),
                    null,
                    false,
                    state.blocks().map { withoutResult(it, row.actual().id()) },
                )
        }
        return removed.map { it.actual().id() }
    }

    /** The time of a part stays when its result is removed; it is no longer complete. */
    private fun withoutResult(progress: BlockProgress, setId: String): BlockProgress {
        if (progress.segments.none { it.setId == setId }) return progress
        val block = block(progress.blockId)
        val parts =
            progress.segments.map {
                if (it.setId == setId) it.copy(setId = null, outcome = BlockPart.Outcome.PARTIAL)
                else it
            }
        val rounds =
            progress.rounds + BlockParts.finishedRounds(block, parts) -
                BlockParts.finishedRounds(block, progress.segments)
        return progress.copy(
            segments = parts,
            rounds = rounds,
            outcome =
                if (progress.outcome == BlockOutcome.COMPLETED && rounds < progress.rounds)
                    BlockOutcome.PARTIAL
                else progress.outcome,
        )
    }

    /** Skipping preserves the target. Completion may honestly be partial. */
    fun skipExercise(slotId: String?, at: Tick?): GymExecution {
        requireActive()
        slot(slotId)
        state =
            withEvent(
                state.status(),
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                EventType.EXERCISE_SKIPPED,
                slotId,
                null,
                null,
                false,
            )
        return state
    }

    fun breakSuperset(slotId: String?, at: Tick?): GymExecution {
        requireActive()
        val selected = slot(slotId)
        if (selected.supersetGroup() == null) return state
        val changed = GymSupersets.ungroup(state.slots(), selected.supersetGroup())
        state =
            withEvent(
                state.status(),
                timing(at),
                state.selectedSlotId(),
                changed,
                state.actualSets(),
                EventType.SUPERSET_UNGROUPED,
                slotId,
                null,
                null,
                false,
            )
        return state
    }

    /** 0.34: begins a block. Its clock is this workout's active time from now on. */
    fun startBlock(blockId: String?, at: Tick?): GymExecution {
        requireActive()
        val block = block(blockId)
        require(state.openBlock() == null) { "Finish the current block first." }
        require(state.blocks().none { it.blockId == block.id }) { "This block is already done." }
        val timing = timing(at)
        return changeBlocks(
            EventType.BLOCK_STARTED,
            block,
            timing,
            state.blocks() + BlockProgress(block.id, timing.activeMillis),
            block.slotIds.firstOrNull { id -> state.slots().any { it.id() == id } },
        )
    }

    /**
     * 0.34: one whole round done, with the efforts the athlete confirmed. The round and its sets
     * are saved together, so a retry can never count one without the other.
     */
    fun saveRound(rows: List<GymExecutionSet>, at: Tick?): GymExecution {
        requireActive()
        val progress = requireNotNull(state.openBlock()) { "Start a block first." }
        val block = block(progress.blockId)
        val ids = rows.map { it.actual().id() }
        val known = state.actualSets().associateBy { it.actual().id() }
        if (ids.isNotEmpty() && ids.all { it in known }) {
            require(rows.all { known[it.actual().id()] == it }) {
                "An actual set ID cannot be reused with different evidence."
            }
            return state
        }
        require(rows.all { it.slotId() in block.slotIds }) {
            "A round holds only this block's exercises."
        }
        val before = state
        try {
            for (row in rows) saveSet(row, at)
            return changeBlock(progress.copy(rounds = progress.rounds + 1), at)
        } catch (wrong: IllegalArgumentException) {
            // A round is saved whole or not at all.
            state = before
            throw wrong
        }
    }

    /** 0.35: starts one run or station of the open block. A rest that was going on ends. */
    fun startPart(slotId: String, round: Int, at: Tick?): GymExecution =
        parts(at) { block, progress, now ->
            require(slotId in block.slotIds && round in 0 until (block.rounds ?: 1)) {
                "This part is not in the block."
            }
            require(progress.segments.none { it.slotId == slotId && it.round == round }) {
                "This part is already done."
            }
            rested(progress, now) + BlockPart(BlockPart.Kind.WORK, slotId, round, now)
        }

    /** 0.35: a rest the athlete chose to take, until the next part starts. */
    fun startRest(at: Tick?): GymExecution =
        parts(at) { block, progress, now ->
            val round = BlockParts.next(block, progress)?.round ?: 0
            rested(progress, now) + BlockPart(BlockPart.Kind.REST, null, round, now)
        }

    /** 0.35: leaves one run or station out. It takes no time and has no result. */
    fun skipPart(slotId: String, round: Int, at: Tick?): GymExecution =
        parts(at) { block, progress, now ->
            require(slotId in block.slotIds && round in 0 until (block.rounds ?: 1)) {
                "This part is not in the block."
            }
            rested(progress, now) +
                BlockPart(BlockPart.Kind.WORK, slotId, round, now, now, BlockPart.Outcome.SKIPPED)
        }

    /**
     * 0.35: ends the run or station in progress with what the athlete confirmed. The time and the
     * result are saved together, so a retry can never keep one without the other.
     */
    fun finishPart(
        row: GymExecutionSet?,
        outcome: BlockPart.Outcome,
        /** When it ended, from the start of the block; null is now. Never later than now. */
        endedMillis: Long?,
        at: Tick?,
    ): GymExecution {
        requireActive()
        val open = requireNotNull(state.openBlock()) { "Start a block first." }
        if (row != null && open.segments.any { it.setId == row.actual().id() }) {
            require(state.actualSets().any { it == row }) {
                "An actual set ID cannot be reused with different evidence."
            }
            return state
        }
        val current =
            requireNotNull(open.segments.lastOrNull { it.endMillis == null && it.slotId != null }) {
                "Start this part first."
            }
        require(outcome != BlockPart.Outcome.COMPLETED || row != null) {
            "Record what you did, or say that it was not finished."
        }
        require(row == null || row.slotId() == current.slotId) {
            "The result belongs to another part."
        }
        val before = state
        try {
            if (row != null) saveSet(row, at)
            return parts(at) { _, progress, now ->
                progress.segments.map {
                    if (it != current) it
                    else
                        it.copy(
                            endMillis =
                                (endedMillis ?: now).coerceIn(
                                    it.startMillis,
                                    maxOf(now, it.startMillis),
                                ),
                            outcome = outcome,
                            setId =
                                row?.actual()?.id()?.takeIf { outcome != BlockPart.Outcome.SKIPPED },
                        )
                }
            }
        } catch (wrong: IllegalArgumentException) {
            state = before
            throw wrong
        }
    }

    /**
     * 0.35: takes back a part that was started or left out by mistake, so it can be done after all.
     * A part with a result is corrected instead.
     */
    fun undoPart(slotId: String, round: Int, at: Tick?): GymExecution =
        parts(at) { _, progress, _ ->
            val part =
                requireNotNull(
                    progress.segments.firstOrNull { it.slotId == slotId && it.round == round }
                ) {
                    "This part has not been started."
                }
            require(part.setId == null) { "Correct the result instead." }
            progress.segments - part
        }

    /** 0.35: corrects the result of a part that is over. Its time stays as it was measured. */
    fun correctPart(
        blockId: String,
        slotId: String,
        round: Int,
        row: GymExecutionSet,
        outcome: BlockPart.Outcome,
        at: Tick?,
    ): GymExecution {
        requireActive()
        val progress =
            requireNotNull(state.blocks().firstOrNull { it.blockId == blockId }) {
                "This block has not been started."
            }
        val block = block(blockId)
        val part =
            requireNotNull(
                progress.segments.firstOrNull {
                    it.slotId == slotId && it.round == round && it.endMillis != null
                }
            ) {
                "This part is not finished."
            }
        require(row.slotId() == slotId) { "The result belongs to another part." }
        require(outcome != BlockPart.Outcome.SKIPPED && part.outcome != BlockPart.Outcome.SKIPPED) {
            "Take the skipped part back first."
        }
        require(part.setId == null || part.setId == row.actual().id()) {
            "A correction keeps the result it corrects."
        }
        val before = state
        try {
            if (part.setId == null) saveSet(row, at) else editSet(row, at)
            val parts =
                progress.segments.map {
                    if (it == part) it.copy(outcome = outcome, setId = row.actual().id()) else it
                }
            val rounds =
                progress.rounds + BlockParts.finishedRounds(block, parts) -
                    BlockParts.finishedRounds(block, progress.segments)
            return changeBlock(progress.copy(segments = parts, rounds = rounds), at)
        } catch (wrong: IllegalArgumentException) {
            state = before
            throw wrong
        }
    }

    private fun rested(progress: BlockProgress, now: Long): List<BlockPart> {
        require(progress.segments.none { it.endMillis == null && it.slotId != null }) {
            "Finish the current part first."
        }
        return progress.segments.map { if (it.endMillis == null) it.copy(endMillis = now) else it }
    }

    private fun parts(
        at: Tick?,
        change: (WorkoutBlock, BlockProgress, Long) -> List<BlockPart>,
    ): GymExecution {
        requireActive()
        val progress = requireNotNull(state.openBlock()) { "Start a block first." }
        val block = block(progress.blockId)
        require(BlockParts.applies(block, state.slots())) { "This block is not done part by part." }
        val timing = timing(at)
        val before = BlockParts.finishedRounds(block, progress.segments)
        val next = change(block, progress, progress.elapsedMillis(timing.activeMillis))
        val rounds = progress.rounds + BlockParts.finishedRounds(block, next) - before
        val changed = progress.copy(segments = next, rounds = rounds)
        return changeBlocks(
            EventType.BLOCK_CHANGED,
            block,
            timing,
            state.blocks().map { if (it.blockId == block.id) changed else it },
            BlockParts.next(block, changed)?.slotId?.takeIf { id ->
                state.slots().any { it.id() == id }
            },
        )
    }

    /** 0.34: corrects what was recorded about a block, including one that has ended. */
    fun changeBlock(changed: BlockProgress, at: Tick?): GymExecution {
        requireActive()
        val old =
            requireNotNull(state.blocks().firstOrNull { it.blockId == changed.blockId }) {
                "This block has not been started."
            }
        require(
            changed.startedAtMillis == old.startedAtMillis &&
                changed.endedAtMillis == old.endedAtMillis
        ) {
            "The recorded time of a block is kept."
        }
        if (changed == old) return state
        return changeBlocks(
            EventType.BLOCK_CHANGED,
            block(changed.blockId),
            timing(at),
            state.blocks().map { if (it.blockId == changed.blockId) changed else it },
            state.selectedSlotId(),
        )
    }

    /** 0.34: ends the block in progress with the outcome the athlete chose. */
    fun endBlock(outcome: BlockOutcome, partialRepetitions: Int?, at: Tick?): GymExecution {
        requireActive()
        val progress = requireNotNull(state.openBlock()) { "No block is in progress." }
        val block = block(progress.blockId)
        val timing = timing(at)
        val length =
            (block.fixedSeconds() ?: block.seconds.takeIf { block.kind.clocked() })?.let {
                (it + progress.adjustmentSeconds).coerceAtLeast(0) * 1000L
            }
        // A clocked block never lasts longer than its clock, however late it is acknowledged.
        val end =
            minOf(
                timing.activeMillis,
                length?.let { progress.startedAtMillis + it } ?: timing.activeMillis,
            )
        if (outcome == BlockOutcome.COMPLETED && block.kind == WorkoutBlock.Kind.FOR_TIME)
            require(length == null || timing.activeMillis - progress.startedAtMillis <= length) {
                "The time cap was reached before you finished."
            }
        // 0.35: a run or station that was left out or cut short means the block was not completed.
        val incomplete =
            outcome == BlockOutcome.COMPLETED &&
                progress.segments.isNotEmpty() &&
                progress.rounds < (block.rounds ?: 1)
        // 0.34.1: a block with a set length that is ended early was not completed.
        val early =
            outcome == BlockOutcome.COMPLETED &&
                block.fixedSeconds() != null &&
                timing.activeMillis - progress.startedAtMillis < length!!
        return changeBlocks(
            EventType.BLOCK_ENDED,
            block,
            timing,
            state.blocks().map {
                if (it.blockId == block.id)
                    progress.copy(
                        endedAtMillis = end,
                        outcome = if (early || incomplete) BlockOutcome.PARTIAL else outcome,
                        partialRepetitions = partialRepetitions,
                        segments =
                            BlockParts.closed(progress.segments, end - progress.startedAtMillis),
                    )
                else it
            },
            state.selectedSlotId(),
        )
    }

    /** 0.34: leaves a block out. It is recorded as skipped, never as done. */
    fun skipBlock(blockId: String?, at: Tick?): GymExecution {
        startBlock(blockId, at)
        return endBlock(BlockOutcome.SKIPPED, null, at)
    }

    private fun block(blockId: String?): WorkoutBlock =
        requireNotNull(state.prescription()?.structure()?.block(blockId)) {
            "Unknown workout block."
        }

    private fun changeBlocks(
        type: EventType,
        block: WorkoutBlock,
        timing: Timing,
        blocks: List<BlockProgress>,
        selected: String?,
    ): GymExecution {
        state =
            withEvent(
                state.status(),
                timing,
                selected ?: state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                type,
                null,
                null,
                null,
                false,
                blocks,
                block.id,
            )
        return state
    }

    fun workingSets(slotId: String?): Int {
        val selected = slot(slotId)
        return state.actualSets().count {
            it.slotId() == slotId &&
                it.exercise() == selected.exercise() &&
                it.actual().countsAsWorkingSet()
        }
    }

    /** Only entered evidence becomes a completed session; never pre-fill actuals from targets. */
    fun finish(at: Tick?, sessionRpe: Double?, notes: String?, finishEarly: Boolean): GymExecution {
        if (state.status() == Status.FINISHED) {
            if (
                state.completedSession()!!.rpe()?.toBits() == sessionRpe?.toBits() &&
                    state.completedSession()!!.notes() == (notes ?: "")
            )
                return state
            throw IllegalArgumentException(
                "Finished workout evidence cannot be overwritten by a retry."
            )
        }
        requireUnfinished()
        require(state.actualSets().isNotEmpty()) {
            "Record an actual set or discard this unfinished workout."
        }
        val timing = timing(at)
        // A block still running when the workout ends was stopped, never completed.
        val ended =
            state.blocks().map {
                if (it.endedAtMillis == null)
                    it.copy(
                        endedAtMillis = timing.activeMillis,
                        outcome = BlockOutcome.PARTIAL,
                        segments =
                            BlockParts.closed(it.segments, it.elapsedMillis(timing.activeMillis)),
                    )
                else it
            }
        val partial =
            finishEarly ||
                GymExecution.hasUnfinishedTargets(
                    state.prescription(),
                    state.slots(),
                    state.actualSets(),
                    ended,
                )
        val session =
            StrengthSession(
                state.id(),
                state.startedAt(),
                state.offset(),
                Durations.ofMillis(timing.activeMillis),
                sessionRpe,
                notes,
                GymExecution.actualBlocks(state.actualSets()),
                WorkoutBlocks.records(state, timing.activeMillis),
            )
        state =
            withEvent(
                Status.FINISHED,
                timing,
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                if (partial) EventType.WORKOUT_FINISHED_EARLY else EventType.WORKOUT_COMPLETED,
                state.selectedSlotId(),
                null,
                session,
                partial,
                blocks = ended,
            )
        return state
    }

    fun discard(at: Tick?): GymExecution {
        requireUnfinished()
        state =
            withEvent(
                Status.DISCARDED,
                timing(at),
                state.selectedSlotId(),
                state.slots(),
                state.actualSets(),
                EventType.WORKOUT_DISCARDED,
                state.selectedSlotId(),
                null,
                null,
                false,
            )
        return state
    }

    private fun slot(slotId: String?): GymWorkoutDefinition.Slot =
        state.slots().firstOrNull { it.id() == slotId }
            ?: throw IllegalArgumentException("Unknown exercise slot.")

    private fun requireActive() {
        require(state.status() == Status.ACTIVE) {
            "Resume the workout before entering or changing exercise evidence."
        }
    }

    private fun requireUnfinished() {
        require(state.status() != Status.FINISHED && state.status() != Status.DISCARDED) {
            "This workout has already ended."
        }
    }

    private data class Timing(val at: Tick, val elapsedMillis: Long, val activeMillis: Long)

    private fun timing(at: Tick?): Timing {
        if (at == null) throw NullPointerException("clock observation")
        require(
            at.continuityId() == state.lastTick().continuityId() &&
                at.monotonicMillis() >= state.lastTick().monotonicMillis()
        ) {
            "Clock continuity changed. Recover the unfinished workout explicitly."
        }
        val delta =
            if (state.status() == Status.RECOVERY_REQUIRED) 0
            else at.monotonicMillis() - state.lastTick().monotonicMillis()
        return Timing(
            at,
            checkedAdd(state.recordedElapsedMillis(), delta),
            checkedAdd(state.activeMillis(), if (state.status() == Status.ACTIVE) delta else 0),
        )
    }

    private fun withEvent(
        status: Status,
        timing: Timing,
        selected: String?,
        slots: List<GymWorkoutDefinition.Slot>,
        sets: List<GymExecutionSet>,
        type: EventType,
        eventSlot: String?,
        actualId: String?,
        completed: StrengthSession?,
        partial: Boolean,
        blocks: List<BlockProgress> = state.blocks(),
        eventBlock: String? = null,
    ): GymExecution {
        val events =
            state.events() +
                Event(
                    state.events().size,
                    type,
                    eventSlot,
                    actualId,
                    timing.elapsedMillis,
                    timing.activeMillis,
                    timing.at.wallTime(),
                    eventBlock,
                )
        return snapshot(status, timing, selected, slots, sets, events, completed, partial, blocks)
    }

    private fun snapshot(
        status: Status,
        timing: Timing,
        selected: String?,
        slots: List<GymWorkoutDefinition.Slot>,
        sets: List<GymExecutionSet>,
        events: List<Event>,
        completed: StrengthSession?,
        partial: Boolean,
        blocks: List<BlockProgress> = state.blocks(),
    ): GymExecution =
        GymExecution(
            state.id(),
            state.origin(),
            state.prescription(),
            state.source(),
            state.startedAt(),
            state.offset(),
            status,
            timing.at,
            timing.elapsedMillis,
            timing.activeMillis,
            selected,
            slots,
            sets,
            events,
            completed,
            partial,
            blocks,
        )
}
