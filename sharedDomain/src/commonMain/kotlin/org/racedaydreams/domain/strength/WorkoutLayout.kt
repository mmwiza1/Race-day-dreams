package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot

/**
 * 0.34: the exercises and blocks of a workout being built. Blocks may still be empty here. Every
 * change returns a new layout whose exercises are in block order.
 */
data class WorkoutLayout(val slots: List<Slot>, val structure: WorkoutStructure? = null) {
    init {
        structure?.let { plan ->
            val filled = plan.blocks.filter { it.slotIds.isNotEmpty() }
            if (filled.isEmpty()) require(slots.isEmpty()) { "Put each exercise in a block." }
            else plan.copy(blocks = filled).requireMatches(slots)
        }
    }

    /**
     * Uses [next] with the exercises already chosen: those of the first block stay in the first
     * block, and so on. Exercises of an ordinary workout start in the first block.
     */
    fun with(next: WorkoutStructure): WorkoutLayout {
        val groups = structure?.blocks?.map { it.slotIds } ?: listOf(slots.map { it.id() })
        val last = next.blocks.lastIndex
        return arranged(
            next.copy(
                blocks =
                    next.blocks.mapIndexed { i, block ->
                        block.copy(
                            slotIds =
                                if (i < last) groups.getOrElse(i) { emptyList() }
                                else groups.drop(last).flatten()
                        )
                    }
            ),
            slots,
        )
    }

    /** The same exercises without blocks. */
    fun plain(): WorkoutLayout = WorkoutLayout(slots)

    fun put(slot: Slot, blockId: String?): WorkoutLayout {
        val at = slots.indexOfFirst { it.id() == slot.id() }
        if (at >= 0)
            return arranged(
                structure,
                slots.toMutableList().also {
                    it[at] = Slot(slot.id(), slot.exercise(), slot.target(), it[at].supersetGroup())
                },
            )
        val plan = structure ?: return WorkoutLayout(slots + slot)
        val block = plan.block(blockId) ?: plan.blocks.last()
        return arranged(edit(plan, block.id) { it + slot.id() }, slots + slot)
    }

    fun remove(slotId: String): WorkoutLayout {
        val group = slots.firstOrNull { it.id() == slotId }?.supersetGroup()
        val rows = if (group == null) slots else GymSupersets.ungroup(slots, group)
        return arranged(
            structure?.let { plan ->
                plan.copy(blocks = plan.blocks.map { it.copy(slotIds = it.slotIds - slotId) })
            },
            rows.filterNot { it.id() == slotId },
        )
    }

    fun duplicate(slotId: String, newId: () -> String): WorkoutLayout {
        val at = slots.indexOfFirst { it.id() == slotId }
        if (at < 0) return this
        val copy = Slot(newId(), slots[at].exercise(), slots[at].target(), null)
        val rows = slots.toMutableList().also { it.add(at + 1, copy) }
        val block = structure?.blockOf(slotId) ?: return WorkoutLayout(rows)
        return arranged(
            edit(structure, block.id) { ids ->
                ids.toMutableList().also { it.add(it.indexOf(slotId) + 1, copy.id()) }
            },
            rows,
        )
    }

    /** One place up or down. At the edge of a block the exercise moves into the next block. */
    fun move(slotId: String, delta: Int): WorkoutLayout {
        val from = slots.indexOfFirst { it.id() == slotId }
        if (from < 0) return this
        val plan = structure
        if (plan == null) {
            val to = from + delta
            if (to !in slots.indices) return this
            return WorkoutLayout(slots.toMutableList().also { it.add(to, it.removeAt(from)) })
        }
        val here = plan.blocks.indexOfFirst { slotId in it.slotIds }
        val ids = plan.blocks[here].slotIds
        val within = ids.indexOf(slotId) + delta
        if (within in ids.indices)
            return arranged(
                edit(plan, plan.blocks[here].id) {
                    it.toMutableList().also { row -> row.add(within, row.removeAt(within - delta)) }
                },
                slots,
            )
        val there = plan.blocks.getOrNull(here + delta) ?: return this
        val group = slots[from].supersetGroup()
        val left = edit(plan, plan.blocks[here].id) { it - slotId }
        return arranged(
            edit(left, there.id) { if (delta > 0) listOf(slotId) + it else it + slotId },
            if (group == null) slots else GymSupersets.ungroup(slots, group),
        )
    }

    fun canMove(slotId: String, delta: Int): Boolean {
        val plan = structure
        val at = slots.indexOfFirst { it.id() == slotId } + delta
        return if (plan == null) at in slots.indices
        else {
            val here = plan.blocks.indexOfFirst { slotId in it.slotIds }
            plan.blocks[here].slotIds.indexOf(slotId) + delta in
                plan.blocks[here].slotIds.indices || here + delta in plan.blocks.indices
        }
    }

    fun change(block: WorkoutBlock): WorkoutLayout {
        val plan = requireNotNull(structure) { "This workout has no blocks." }
        return arranged(SessionPlan.change(plan, block.id) { block }, slots)
    }

    fun add(block: WorkoutBlock): WorkoutLayout =
        arranged(
            structure?.let { SessionPlan.add(it, block) }
                ?: WorkoutStructure(null, 0, 0, listOf(block)),
            slots,
        )

    fun moveBlock(id: String, delta: Int): WorkoutLayout =
        arranged(structure?.let { SessionPlan.move(it, id, delta) }, slots)

    /** Removes a block with its exercises. Without its last block the workout is ordinary again. */
    fun removeBlock(id: String): WorkoutLayout {
        val plan = structure ?: return this
        val gone = plan.block(id)?.slotIds?.toSet() ?: return this
        val left = plan.blocks.filterNot { it.id == id }
        return arranged(
            if (left.isEmpty()) null else plan.copy(blocks = left),
            slots.filterNot { it.id() in gone },
        )
    }

    fun duplicateBlock(id: String, newId: () -> String): WorkoutLayout {
        val plan = structure ?: return this
        val at = plan.blocks.indexOfFirst { it.id == id }
        if (at < 0) return this
        require(plan.blocks.size < 20) { "A workout has up to 20 blocks." }
        val source = plan.blocks[at]
        val groups = mutableMapOf<String, String>()
        val copies =
            slots
                .filter { it.id() in source.slotIds }
                .map { slot ->
                    Slot(
                        newId(),
                        slot.exercise(),
                        slot.target(),
                        slot.supersetGroup()?.let { groups.getOrPut(it, newId) },
                    )
                }
        val copy = source.copy(id = newId(), slotIds = copies.map { it.id() })
        return arranged(
            plan.copy(blocks = plan.blocks.toMutableList().also { it.add(at + 1, copy) }),
            slots + copies,
        )
    }

    /** What can be saved or started: optional blocks left empty are dropped. */
    fun ready(): WorkoutLayout {
        val plan = structure ?: return this
        val kept = plan.blocks.filter { it.slotIds.isNotEmpty() || !it.optional }
        require(kept.isNotEmpty() && slots.isNotEmpty()) { "Add at least one exercise." }
        kept
            .firstOrNull { it.slotIds.isEmpty() }
            ?.let {
                throw IllegalArgumentException("Add an exercise to \"${it.title}\", or remove it.")
            }
        return WorkoutLayout(slots, plan.copy(blocks = kept))
    }

    companion object {
        private fun edit(
            plan: WorkoutStructure,
            id: String,
            ids: (List<String>) -> List<String>,
        ): WorkoutStructure =
            plan.copy(
                blocks =
                    plan.blocks.map { if (it.id == id) it.copy(slotIds = ids(it.slotIds)) else it }
            )

        private fun arranged(plan: WorkoutStructure?, slots: List<Slot>): WorkoutLayout =
            WorkoutLayout(plan?.let { SessionPlan.arranged(it, slots) } ?: slots, plan)
    }
}
