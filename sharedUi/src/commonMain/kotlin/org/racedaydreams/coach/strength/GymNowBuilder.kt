package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** Building a workout, saved favourites, and saved arrangements of blocks. */
class GymNowBuilder internal constructor(private val core: GymNowCore) {
    fun newBuilder() {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        publishBuilder(core.drafts.newBuilderDraft())
    }

    /** Opens the builder: with the work left unfinished there, or else empty (0.40, C1-31). */
    fun openBuilder() {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val draft = core.mutable.value.builder
        if (draft.unfinished) publishBuilder(draft.copy(resumed = true)) else newBuilder()
    }

    fun editFavourite(definition: GymWorkoutDefinition) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        publishBuilder(
            GymBuilderDraft(
                definition.id(),
                definition.revision() + 1,
                core.now(),
                definition.title(),
                definition.slots(),
                definition.revision(),
                definition.structure(),
            )
        )
    }

    /** 0.34: a separate copy to change. The original and its history stay as they are. */
    fun duplicateFavourite(definition: GymWorkoutDefinition) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        publishBuilder(
            GymBuilderDraft(
                core.newId(),
                createdAt = core.now(),
                title = "${definition.title()} copy".take(120),
                slots = definition.slots(),
                structure = definition.structure(),
            )
        )
    }

    /** 0.34: puts the workout's exercises into [structure]; null returns to ordinary sets. */
    fun builderStructure(structure: WorkoutStructure?) = changeLayout {
        if (structure == null) it.plain() else it.with(structure)
    }

    fun builderPreset(preset: SessionPlan.Preset, totalSeconds: Int?) =
        builderStructure(SessionPlan.preset(preset, totalSeconds, core.newId))

    fun builderTemplate(template: StructureTemplate) = builderStructure(template.use(core.newId))

    /** Changes only the time around the blocks, never the blocks. */
    fun builderTimes(total: Int?, preparation: Int, cooldown: Int) = changeLayout { layout ->
        val plan = requireNotNull(layout.structure) { "Add a block first." }
        layout.copy(
            structure =
                plan.copy(
                    totalSeconds = total,
                    preparationSeconds = preparation,
                    cooldownSeconds = cooldown,
                )
        )
    }

    fun builderShareTime() = changeLayout { layout ->
        layout.copy(structure = SessionPlan.shareEqually(requireNotNull(layout.structure)))
    }

    fun builderAddBlock(kind: WorkoutBlock.Kind, purpose: WorkoutBlock.Purpose) =
        changeLayout { layout ->
            val base =
                WorkoutBlock(
                    core.newId(),
                    if (purpose == WorkoutBlock.Purpose.FINISHER) purpose.label else kind.label,
                    WorkoutBlock.Kind.TIMED,
                    purpose,
                    seconds = if (purpose == WorkoutBlock.Purpose.FINISHER) 180 else 600,
                    optional = purpose == WorkoutBlock.Purpose.FINISHER,
                )
            if (layout.structure == null && layout.slots.isNotEmpty()) {
                // The exercises already chosen become the first block, unchanged.
                val first =
                    WorkoutBlock(
                        core.newId(),
                        "Strength",
                        WorkoutBlock.Kind.SETS,
                        WorkoutBlock.Purpose.STRENGTH,
                    )
                layout
                    .with(WorkoutStructure(null, 0, 0, listOf(first)))
                    .add(SessionPlan.converted(base, kind))
            } else layout.add(SessionPlan.converted(base, kind))
        }

    fun builderChangeBlock(block: WorkoutBlock) = changeLayout { it.change(block) }

    fun builderMoveBlock(id: String, delta: Int) = changeLayout { it.moveBlock(id, delta) }

    fun builderDuplicateBlock(id: String) = changeLayout { it.duplicateBlock(id, core.newId) }

    fun builderRemoveBlock(id: String) = changeLayout { it.removeBlock(id) }

    /** Saves the blocks without exercises. The same name replaces the earlier saved structure. */
    fun saveStructure(name: String) =
        core.command(onSuccess = { core.mutable.update { it.copy(notice = "Structure saved.") } }) {
            val plan = requireNotNull(core.mutable.value.builder.structure) { "Add a block first." }
            val old = core.structures.all().firstOrNull { it.name.equals(name.trim(), true) }
            core.structures.save(
                StructureTemplate(
                    old?.id ?: core.newId(),
                    name.trim(),
                    StructureTemplate.emptied(plan),
                    old?.createdAt ?: core.now(),
                    core.now(),
                )
            )
        }

    fun renameStructure(template: StructureTemplate, name: String) =
        core.command {
            require(
                core.structures.all().none {
                    it.id != template.id && it.name.equals(name.trim(), true)
                }
            ) {
                "Another saved structure has this name."
            }
            core.structures.save(template.copy(name = name.trim(), updatedAt = core.now()))
        }

    fun removeStructure(template: StructureTemplate) =
        core.command { core.structures.delete(template.id) }

    private fun changeLayout(change: (WorkoutLayout) -> WorkoutLayout): Boolean = changeBuilder {
        it.with(change(it.layout()))
    }

    fun builderPair(slotId: String) = changeBuilder { draft ->
        val from = draft.slots.indexOfFirst { it.id() == slotId }
        draft.copy(slots = GymSupersets.group(draft.slots, from, 2, core.newId()))
    }

    fun builderExtend(slotId: String) = changeBuilder { draft ->
        val at = draft.slots.indexOfFirst { it.id() == slotId }
        val group = draft.slots.getOrNull(at)?.supersetGroup() ?: error("Choose a superset.")
        val first = draft.slots.indexOfFirst { it.supersetGroup() == group }
        val last = draft.slots.indexOfLast { it.supersetGroup() == group }
        require(last < draft.slots.lastIndex && draft.slots[last + 1].supersetGroup() == null) {
            "Choose an adjacent ungrouped exercise."
        }
        draft.copy(
            slots =
                GymSupersets.group(
                    GymSupersets.ungroup(draft.slots, group),
                    first,
                    last - first + 2,
                    group,
                )
        )
    }

    fun builderUngroup(group: String) = changeBuilder {
        it.copy(slots = GymSupersets.ungroup(it.slots, group))
    }

    fun builderTitle(title: String) = changeBuilder { it.copy(title = title) }

    fun builderRemove(slotId: String) = changeLayout { it.remove(slotId) }

    fun builderMove(slotId: String, delta: Int) = changeLayout { it.move(slotId, delta) }

    fun builderDuplicate(slotId: String) = changeLayout { it.duplicate(slotId, core.newId) }

    /** A new exercise goes into [blockId], or the last block when none is named. */
    fun builderPutSlot(
        slotId: String?,
        exercise: StrengthExercise,
        input: GymSlotInput,
        blockId: String? = null,
    ): Boolean {
        return try {
            val slot =
                gymSlotFromInput(slotId, exercise, input, core.mutable.value.massUnit, core.newId)
            changeLayout { it.put(slot, blockId) }
        } catch (error: IllegalArgumentException) {
            core.mutable.update { it.copy(error = error.message) }
            false
        }
    }

    fun saveBuilderFavourite() =
        core.command(
            onSuccess = {
                val current = core.mutable.value.builder
                publishBuilder(
                    current.copy(
                        savedRevision = current.revision,
                        unfinished = false,
                        resumed = false,
                    )
                )
                core.mutable.update {
                    it.copy(
                        notice =
                            "Favourite workout saved. Earlier versions and recorded workouts are unchanged."
                    )
                }
            }
        ) {
            val definition = builderDefinition()
            core.repository.saveWorkout(definition, null)
            core.repository.savePreference(
                GymExecutionRepository.Preference(definition.id(), definition.revision(), true)
            )
        }

    fun removeFavourite(definition: GymWorkoutDefinition) =
        core.command {
            core.repository.savePreference(
                GymExecutionRepository.Preference(definition.id(), definition.revision(), false)
            )
        }

    fun startBuilder(onReady: () -> Unit) =
        core.start({
            publishBuilder(core.mutable.value.builder.copy(unfinished = false, resumed = false))
            onReady()
        }) {
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.CUSTOM,
                builderDefinition(),
                null,
                core.offsetAt(core.now()),
            )
        }

    private fun builderDefinition(): GymWorkoutDefinition {
        val draft = core.mutable.value.builder
        val ready = draft.layout().ready()
        return GymWorkoutDefinition(
            draft.id,
            draft.revision,
            draft.createdAt,
            draft.title.trim(),
            ready.slots,
            ready.structure,
        )
    }

    private fun changeBuilder(change: (GymBuilderDraft) -> GymBuilderDraft): Boolean {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return false
        try {
            var current = core.mutable.value.builder
            if (current.savedRevision == current.revision)
                current = current.copy(revision = current.revision + 1, createdAt = core.now())
            val next = change(current)
            next.layout()
            if (next.slots.isNotEmpty())
                GymWorkoutDefinition(
                    next.id,
                    next.revision,
                    next.createdAt,
                    "Workout draft",
                    next.slots,
                )
            publishBuilder(
                next.copy(
                    unfinished =
                        next.slots.isNotEmpty() || next.title.isNotBlank() || next.structure != null
                )
            )
            return true
        } catch (error: IllegalArgumentException) {
            core.mutable.update { it.copy(error = error.message) }
            return false
        }
    }

    internal fun publishBuilder(draft: GymBuilderDraft) {
        core.mutable.update { it.copy(builder = draft, error = null, notice = null) }
        core.retained["gym.builder.title"] = draft.title
        core.retained["gym.builder.saved"] = draft.savedRevision
        core.retained["gym.builder.unfinished"] = if (draft.unfinished) 1 else null
        if (draft.slots.isNotEmpty())
            core.retained["gym.builder.payload"] =
                FrozenGymWorkoutJson.encode(
                    GymWorkoutDefinition(
                        draft.id,
                        draft.revision,
                        draft.createdAt,
                        draft.title.takeIf { it.isNotBlank() && it.length <= 120 }
                            ?: "Workout draft",
                        draft.slots,
                    )
                )
        else core.retained.remove("gym.builder.payload")
        // Kept apart from the workout, because a draft may still have empty blocks.
        val plan = draft.structure
        if (plan != null)
            core.retained["gym.builder.structure"] = WorkoutStructureJson.writeStructure(plan)
        else core.retained.remove("gym.builder.structure")
    }
}
