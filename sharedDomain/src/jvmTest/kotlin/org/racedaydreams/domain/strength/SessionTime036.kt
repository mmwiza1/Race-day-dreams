package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot

/** 0.36: where the estimated minutes of a workout go, by the model the app shows people. */
internal data class SessionTime036(
    val preparation: Int,
    val rampUps: Int,
    val work: Int,
    val rest: Int,
    val changes: Int,
    val conditioning: Int,
    val optional: Int,
    val cooldown: Int,
) {
    val total: Int =
        preparation + rampUps + work + rest + changes + conditioning + optional + cooldown

    companion object {
        fun of(definition: GymWorkoutDefinition, asked: Int): SessionTime036 {
            val structure = definition.structure()
            val slots = definition.slots().associateBy { it.id() }
            val sets =
                structure
                    ?.blocks
                    ?.filter { it.kind == WorkoutBlock.Kind.SETS }
                    ?.flatMap { it.slotIds }
                    ?.map(slots::getValue) ?: definition.slots()
            var ramp = 0
            var work = 0
            var rest = 0
            var changes = 0
            for (slot in sets) {
                val target = slot.target()!!
                val id = slot.exercise().id()
                val r = (target.sets() - 1).coerceAtLeast(0) * (target.restSeconds() ?: 90)
                val change = if (ProgrammeTime.barbell(id)) 120 else 60
                val warm =
                    if (slot.exercise().measurement().usesLoad() && !ProgrammeTime.accessory(id)) 90
                    else 0
                rest += r
                changes += change
                ramp += warm
                work += seconds(slot) - r - change - warm
            }
            val timed = structure?.blocks?.filter { it.kind != WorkoutBlock.Kind.SETS }.orEmpty()
            fun length(blocks: List<WorkoutBlock>) =
                blocks.sumOf { block ->
                    WorkoutDuration.blockSeconds(block, block.slotIds.map(slots::getValue))
                }
            changes += structure?.blocks?.dropLast(1)?.sumOf { it.transitionSeconds } ?: 0
            return SessionTime036(
                structure?.preparationSeconds ?: ProgrammeTime.warmUpSeconds(asked),
                ramp,
                work,
                rest,
                changes,
                length(timed.filter { !it.optional }),
                length(timed.filter { it.optional }),
                structure?.cooldownSeconds ?: 0,
            )
        }

        private fun seconds(slot: Slot) =
            WorkoutDuration.blockSeconds(
                WorkoutBlock("one", "One", WorkoutBlock.Kind.SETS, slotIds = listOf(slot.id())),
                listOf(slot),
            )
    }
}
