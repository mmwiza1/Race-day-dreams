package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.41: one planned workout done with other equipment today. The programme, the place it was planned
 * for and every other workout stay as they are; only the workout that is started differs.
 */
object TodayWorkout {
    data class Change(val from: String, val to: String?, val why: String)

    data class Result(
        val definition: GymWorkoutDefinition,
        val changes: List<Change>,
        /** Exercises that stay as planned. */
        val kept: Int,
    )

    /**
     * Exercises that need something missing are replaced by the closest one that is possible here.
     * An exercise with nothing suitable is left out rather than replaced by something unrelated.
     */
    fun with(
        planned: GymWorkoutDefinition,
        settings: StrengthProgramme.Settings,
        equipment: Set<Equipment>,
        excluded: Set<String> = emptySet(),
        favourites: Set<String> = emptySet(),
        custom: Map<String, ExerciseMetadata.EquipmentRequirement> = emptyMap(),
    ): Result {
        val there = settings.with(null).with(equipment)
        val changes = mutableListOf<Change>()
        fun possible(slot: GymWorkoutDefinition.Slot): Boolean {
            val id = slot.exercise().id()
            val needs = ExerciseMetadataCatalog.find(id)?.equipment() ?: custom[id]
            // Nothing is known about it, so the athlete decides.
            return needs?.availableWith(equipment) != false
        }
        val used = planned.slots().filter(::possible).map { it.exercise().id() }.toMutableSet()
        val slots =
            planned.slots().mapNotNull { slot ->
                if (possible(slot)) return@mapNotNull slot
                val from = slot.exercise()
                val choice =
                    ExerciseSubstitutionEngine.rank(
                            ExerciseSubstitutionEngine.Context(
                                from,
                                settings.goal(),
                                settings.experience(),
                                equipment,
                                excluded + used,
                                favourites,
                                emptySet(),
                                ExerciseSubstitutionEngine.Reason.EQUIPMENT_UNAVAILABLE,
                            ),
                            50,
                        )
                        .firstOrNull { planned.structure() == null || !it.measurementChanged() }
                if (choice == null) {
                    require(planned.structure() == null) {
                        "${from.name()} has no match with this equipment, and this workout's timed blocks need every exercise. Choose Gym now for a workout that fits this place."
                    }
                    changes +=
                        Change(from.name(), null, "Nothing suitable fits the equipment here.")
                    return@mapNotNull null
                }
                val to = choice.exercise()
                used += to.id()
                changes += Change(from.name(), to.name(), choice.explanation())
                slot.copy(
                    exercise = to,
                    target =
                        slot.target()?.let { target ->
                            if (planned.structure() != null) target.withoutLoadReference()
                            else
                                SessionComposer.targetFor(
                                    there,
                                    to,
                                    target.sets(),
                                    if (
                                        target.effort()?.scale() ==
                                            GymWorkoutDefinition.EffortScale.RIR
                                    )
                                        GymProgramme.Effort.RIR
                                    else GymProgramme.Effort.RPE,
                                )
                        },
                )
            }
        require(slots.isNotEmpty()) {
            "Nothing in this workout can be done with this equipment. Choose Gym now for a workout that fits this place."
        }
        // A superset that lost its partner is an ordinary exercise.
        val pairs = slots.groupingBy { it.supersetGroup() }.eachCount()
        val whole =
            slots.map { if (pairs[it.supersetGroup()] == 1) it.copy(supersetGroup = null) else it }
        return Result(
            planned.copy(slots = whole),
            changes,
            whole.size - changes.count { it.to != null },
        )
    }
}
