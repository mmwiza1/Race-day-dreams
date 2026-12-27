package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.Instant

/**
 * 0.34: sharing a session's time between its blocks. The total is a limit, never a target to fill:
 * unused time is fine, and nothing the athlete set is changed without being asked.
 */
object SessionPlan {
    const val SHORTEST_BLOCK = 60
    private const val STEP = 30

    val PRESET_MINUTES: List<Int> = listOf(20, 30, 45, 60, 75, 90)

    /** A plan that fills less of the chosen time than this says why, however it was made. */
    const val TARGET_PERCENT: Int = 85

    /** Where the time goes. [remaining] is below zero when the plan is over its limit. */
    data class Budget(
        val total: Int?,
        val preparation: Int,
        val blocks: List<Int>,
        val transitions: Int,
        val cooldown: Int,
    ) {
        val allocated: Int = preparation + blocks.sum() + transitions + cooldown
        val remaining: Int? = total?.let { it - allocated }
        val over: Boolean = (remaining ?: 0) < 0
    }

    fun budget(
        structure: WorkoutStructure,
        slots: List<GymWorkoutDefinition.Slot> = emptyList(),
    ): Budget {
        val byId = slots.associateBy { it.id() }
        return Budget(
            structure.totalSeconds,
            structure.preparationSeconds,
            structure.blocks.map { plannedSeconds(it, it.slotIds.mapNotNull(byId::get)) },
            structure.blocks.dropLast(1).sumOf { it.transitionSeconds },
            structure.cooldownSeconds,
        )
    }

    /** The time set aside for a block, or the estimate of its work when none was set. */
    fun plannedSeconds(block: WorkoutBlock, stations: List<GymWorkoutDefinition.Slot>): Int =
        block.plannedSeconds() ?: WorkoutDuration.blockSeconds(block, stations)

    /** Changes only the total. The blocks stay as they are, even when they no longer fit. */
    fun withTotal(structure: WorkoutStructure, seconds: Int?): WorkoutStructure =
        structure.copy(totalSeconds = seconds)

    /** Sets one block's time and keeps it from being shared out again. */
    fun withBlockSeconds(structure: WorkoutStructure, id: String, seconds: Int): WorkoutStructure =
        change(structure, id) { resized(it, seconds).copy(locked = true) }

    fun change(
        structure: WorkoutStructure,
        id: String,
        edit: (WorkoutBlock) -> WorkoutBlock,
    ): WorkoutStructure {
        require(structure.block(id) != null) { "This block is no longer in the workout." }
        return structure.copy(
            blocks = structure.blocks.map { if (it.id == id) edit(it).copy(id = id) else it }
        )
    }

    /**
     * Shares the time that is left equally between the blocks that are not locked, in half-minute
     * steps. What cannot be shared evenly stays unused.
     */
    fun shareEqually(structure: WorkoutStructure): WorkoutStructure {
        val total = requireNotNull(structure.totalSeconds) { "Choose how long you have first." }
        val open = structure.blocks.filter { !it.locked }
        require(open.isNotEmpty()) { "Every block is locked. Unlock one to share the time." }
        val fixed = budget(structure)
        val locked =
            structure.blocks.zip(fixed.blocks).filter { it.first.locked }.sumOf { it.second }
        val available = total - fixed.preparation - fixed.cooldown - fixed.transitions - locked
        val each = available / open.size / STEP * STEP
        require(each >= SHORTEST_BLOCK) {
            "There isn't enough time for ${open.size} more ${if (open.size == 1) "block" else "blocks"}. Remove a block, unlock one or choose a longer session."
        }
        return structure.copy(
            blocks = structure.blocks.map { if (it.locked) it else resized(it, each) }
        )
    }

    /** [block] in [seconds]: intervals keep their length and change in number. */
    fun resized(block: WorkoutBlock, seconds: Int): WorkoutBlock {
        require(seconds >= 10) { "A block lasts at least 10 seconds." }
        return when (block.kind) {
            WorkoutBlock.Kind.EMOM ->
                block.copy(rounds = (seconds / block.workSeconds!!).coerceIn(1, 100))
            WorkoutBlock.Kind.INTERVALS -> {
                val easy = block.restSeconds ?: 0
                block.copy(
                    rounds = ((seconds + easy) / (block.workSeconds!! + easy)).coerceIn(1, 100)
                )
            }
            else -> block.copy(seconds = seconds)
        }
    }

    /** [block] as another kind, with sensible starting values and the same time and exercises. */
    fun converted(block: WorkoutBlock, kind: WorkoutBlock.Kind): WorkoutBlock {
        if (kind == block.kind) return block
        val seconds = block.plannedSeconds() ?: 600
        val next =
            WorkoutBlock(
                block.id,
                if (block.title == block.kind.label) kind.label else block.title,
                kind,
                block.purpose,
                block.slotIds,
                seconds = if (kind == WorkoutBlock.Kind.FOR_TIME) null else seconds,
                rounds =
                    when (kind) {
                        WorkoutBlock.Kind.ROUNDS,
                        WorkoutBlock.Kind.FOR_TIME -> block.rounds ?: 3
                        WorkoutBlock.Kind.EMOM,
                        WorkoutBlock.Kind.INTERVALS -> 1
                        else -> null
                    },
                workSeconds =
                    when (kind) {
                        WorkoutBlock.Kind.EMOM -> 60
                        WorkoutBlock.Kind.INTERVALS -> 30
                        else -> null
                    },
                restSeconds =
                    when (kind) {
                        WorkoutBlock.Kind.INTERVALS -> 60
                        WorkoutBlock.Kind.ROUNDS -> 60
                        else -> null
                    },
                transitionSeconds = block.transitionSeconds,
                optional = block.optional,
                locked = block.locked,
            )
        return if (kind == WorkoutBlock.Kind.EMOM || kind == WorkoutBlock.Kind.INTERVALS)
            resized(next, seconds).copy(seconds = null)
        else next
    }

    fun add(structure: WorkoutStructure, block: WorkoutBlock): WorkoutStructure {
        require(structure.blocks.size < 20) { "A workout has up to 20 blocks." }
        // A finisher stays last, because that is what makes it one.
        val at =
            if (
                block.purpose != WorkoutBlock.Purpose.FINISHER &&
                    structure.blocks.last().purpose == WorkoutBlock.Purpose.FINISHER
            )
                structure.blocks.size - 1
            else structure.blocks.size
        return structure.copy(blocks = structure.blocks.toMutableList().also { it.add(at, block) })
    }

    fun move(structure: WorkoutStructure, id: String, delta: Int): WorkoutStructure {
        val from = structure.blocks.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in structure.blocks.indices) return structure
        return structure.copy(
            blocks = structure.blocks.toMutableList().also { it.add(to, it.removeAt(from)) }
        )
    }

    /** A ready-made arrangement of time. It never chooses exercises. */
    enum class Preset(
        val label: String,
        val explanation: String,
        /** Minutes of each timed block; empty when the preset has none. */
        val minutes: List<Int>,
    ) {
        FIVE_BY_FIVE(
            "Five 5-minute blocks",
            "Five timed blocks and an optional finisher.",
            listOf(5, 5, 5, 5, 5),
        ),
        THREE_BY_TEN(
            "Three 10-minute blocks",
            "Three timed blocks and an optional finisher.",
            listOf(10, 10, 10),
        ),
        TWO_BY_FOURTEEN(
            "Two 14-minute blocks",
            "Two timed blocks and an optional finisher.",
            listOf(14, 14),
        ),
        MIXED(
            "14, 7, 7 and 3 minutes",
            "Four timed blocks of different lengths.",
            listOf(14, 7, 7, 3),
        ),
        STRENGTH(
            "Strength and a finisher",
            "Sets and rest as usual, then an optional finisher.",
            emptyList(),
        ),
    }

    fun preset(preset: Preset, totalSeconds: Int?, newId: () -> String): WorkoutStructure {
        val timed =
            preset.minutes.mapIndexed { index, minutes ->
                WorkoutBlock(
                    newId(),
                    "Block ${index + 1}",
                    WorkoutBlock.Kind.TIMED,
                    seconds = minutes * 60,
                    transitionSeconds = 60,
                )
            }
        fun finisher() =
            WorkoutBlock(
                newId(),
                "Finisher",
                WorkoutBlock.Kind.TIMED,
                WorkoutBlock.Purpose.FINISHER,
                seconds = 180,
                optional = true,
            )
        val blocks =
            when (preset) {
                Preset.FIVE_BY_FIVE,
                Preset.THREE_BY_TEN,
                Preset.TWO_BY_FOURTEEN -> timed + finisher()
                Preset.MIXED -> timed
                Preset.STRENGTH ->
                    listOf(
                        WorkoutBlock(
                            newId(),
                            "Strength",
                            WorkoutBlock.Kind.SETS,
                            WorkoutBlock.Purpose.STRENGTH,
                            transitionSeconds = 60,
                        ),
                        finisher(),
                    )
            }
        return WorkoutStructure(totalSeconds, 300, 180, blocks)
    }

    /**
     * The exercises of [slots] in block order. Inside a circuit or a race against the clock each
     * exercise is done once a round, so its target follows the rounds.
     */
    fun arranged(
        structure: WorkoutStructure,
        slots: List<GymWorkoutDefinition.Slot>,
    ): List<GymWorkoutDefinition.Slot> {
        val byId = slots.associateBy { it.id() }
        return structure.blocks.flatMap { block ->
            block.slotIds.mapNotNull(byId::get).map { slot -> fitted(block, slot) }
        }
    }

    private fun fitted(
        block: WorkoutBlock,
        slot: GymWorkoutDefinition.Slot,
    ): GymWorkoutDefinition.Slot {
        val target = slot.target()
        if (block.kind == WorkoutBlock.Kind.SETS) return slot
        val sets =
            when (block.kind) {
                WorkoutBlock.Kind.ROUNDS,
                WorkoutBlock.Kind.FOR_TIME -> block.rounds!!
                else -> 1
            }
        if (target != null && target.ladder().isNotEmpty())
            require(
                target.sets() == sets ||
                    block.kind != WorkoutBlock.Kind.ROUNDS &&
                        block.kind != WorkoutBlock.Kind.FOR_TIME
            ) {
                "The ${slot.exercise().name()} ladder has ${target.sets()} steps, so the block needs ${target.sets()} rounds."
            }
        if (target == null || target.ladder().isNotEmpty() || target.sets() == sets)
            return if (slot.supersetGroup() == null) slot
            else GymWorkoutDefinition.Slot(slot.id(), slot.exercise(), target, null)
        return GymWorkoutDefinition.Slot(
            slot.id(),
            slot.exercise(),
            GymWorkoutDefinition.Target(
                sets,
                target.minimumReps(),
                target.maximumReps(),
                target.seconds(),
                target.metres(),
                target.effort(),
                target.restSeconds(),
                target.referenceLoadKg(),
                target.calories(),
            ),
            null,
        )
    }
}

/**
 * 0.34: a saved arrangement of blocks without exercises. Workouts made from it keep their own copy,
 * so changing or removing it never changes a workout or its history.
 */
data class StructureTemplate(
    val id: String,
    val name: String,
    val structure: WorkoutStructure,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        GymWorkoutDefinition.requireId(id, "structure")
        require(name.isNotBlank() && name.length <= 80) { "Name it in 1 to 80 characters." }
        require(structure.blocks.all { it.slotIds.isEmpty() }) {
            "A saved structure holds no exercises."
        }
    }

    /** A fresh copy for a new workout. */
    fun use(newId: () -> String): WorkoutStructure =
        structure.copy(blocks = structure.blocks.map { it.copy(id = newId()) })

    companion object {
        const val LIMIT = 100

        /** [structure] without its exercises. */
        fun emptied(structure: WorkoutStructure): WorkoutStructure =
            structure.copy(blocks = structure.blocks.map { it.copy(slotIds = emptyList()) })
    }
}
