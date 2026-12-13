package org.racedaydreams.domain.coaching025

import kotlin.test.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymNowWorkouts
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.time.Instants

/** 0.25 Part 8B, F25-01: every offered equipment label must be accepted end to end. */
class EquipmentSelection025Test {
    private val time = Instants.ofEpochSecond(100)

    private fun request(
        equipment: Set<String>,
        groups: Set<GymNowWorkouts.MuscleGroup> = emptySet(),
        focus: GymNowWorkouts.Focus = GymNowWorkouts.Focus.UPPER,
    ) =
        GymNowWorkouts.Request(
            30,
            equipment,
            focus,
            GymProgramme.Goal.GENERAL,
            GymProgramme.Experience.INTERMEDIATE,
            GymProgramme.Priority.STRENGTH_FIRST,
            GymProgramme.Effort.RPE,
            groups,
        )

    @Test
    fun everyOfferedLabelBuildsAValidRequest() {
        GymProgramme.SUPPORTED_EQUIPMENT.forEach { label ->
            val result = runCatching { request(setOf("bodyweight", label)) }
            assertTrue(result.isSuccess, "label '$label' rejected: ${result.exceptionOrNull()}")
        }
    }

    @Test
    fun endlessRopeSelectionIsNoLongerRejected() {
        // Reproduces F25-01: this request threw "Unsupported equipment selection." in 0.24.
        val rope = request(setOf("bodyweight", "endless rope machine"))
        val workout = GymNowWorkouts.generate("rope", time, rope).definition()
        assertTrue(workout.slots().isNotEmpty())
        val setup = GymNowWorkouts.capabilities(rope.equipment())
        assertTrue(Equipment.ENDLESS_ROPE_MACHINE in setup)
        assertTrue(
            workout.slots().all {
                ExerciseMetadataCatalog.require(it.exercise().id()).equipment().availableWith(setup)
            }
        )
    }

    @Test
    fun specialistRopeIsNeverImpliedByGenericLabels() {
        assertFalse(
            Equipment.ENDLESS_ROPE_MACHINE in
                GymNowWorkouts.capabilities(setOf("full gym", "machines", "cables"))
        )
    }

    @Test
    fun unknownLabelsAreStillRejected() {
        assertFailsWith<IllegalArgumentException> { request(setOf("hovercraft")) }
    }
}
