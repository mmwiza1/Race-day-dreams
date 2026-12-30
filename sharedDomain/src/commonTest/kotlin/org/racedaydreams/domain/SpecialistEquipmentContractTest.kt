package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentRequirement

/**
 * 0.24 Part 7B.2: broad equipment labels never imply specialist equipment. An endless rope machine
 * is available only when the person selects it explicitly.
 */
class SpecialistEquipmentContractTest {
    private val broadLabels =
        listOf(
            setOf("full gym"),
            setOf("machines"),
            setOf("cables"),
            setOf("machines", "cables", "dumbbells", "barbell", "bench"),
        )

    @Test
    fun onlyReviewedEquipmentIsSpecialist() {
        assertEquals(
            setOf(
                Equipment.ENDLESS_ROPE_MACHINE,
                Equipment.Q_ROPE,
                // 0.31.1: never assumed to be in an ordinary gym or home.
                Equipment.BATTLE_ROPE,
                Equipment.JUMP_ROPE,
                Equipment.CURVED_TREADMILL,
                Equipment.VERTICAL_CLIMBER,
                Equipment.ARM_ERGOMETER,
                Equipment.YOKE,
                Equipment.CLIMBING_ROPE,
                Equipment.HURDLES,
                Equipment.FIXED_HANDHOLD,
                Equipment.FIXED_COUNTER,
                Equipment.TOWEL,
                Equipment.LONG_BAND,
                Equipment.MINI_BAND,
                Equipment.TUBE_BAND,
            ),
            Equipment.entries.filter { it.specialist() }.toSet(),
        )
    }

    @Test
    fun broadLabelsExcludeSpecialistEquipment() {
        for (labels in broadLabels) {
            val capabilities = GymNowWorkouts.capabilities(labels)
            assertFalse(
                Equipment.ROWER in capabilities,
                "$labels must not imply a rowing ergometer",
            )
            assertFalse(Equipment.Q_ROPE in capabilities, "$labels must not imply Q-Rope")
            assertFalse(
                Equipment.ENDLESS_ROPE_MACHINE in capabilities,
                "$labels must not imply a rope machine",
            )
        }
    }

    @Test
    fun ordinaryMachinesRemainAvailableThroughBroadLabels() {
        assertTrue(
            Equipment.INCLINE_CHEST_PRESS_MACHINE in GymNowWorkouts.capabilities(setOf("full gym"))
        )
        assertTrue(
            Equipment.INCLINE_CHEST_PRESS_MACHINE in GymNowWorkouts.capabilities(setOf("machines"))
        )
        val nonSpecialist =
            Equipment.entries.filterNot { it.specialist() }.toSet() - Equipment.ROWER
        assertEquals(nonSpecialist, GymNowWorkouts.capabilities(setOf("full gym")))
    }

    @Test
    fun specialistRequirementNeedsExplicitSelection() {
        val rope = EquipmentRequirement(listOf(setOf(Equipment.ENDLESS_ROPE_MACHINE)))
        for (labels in broadLabels) assertFalse(
            rope.availableWith(GymNowWorkouts.capabilities(labels))
        )
        assertTrue(rope.availableWith(setOf(Equipment.ENDLESS_ROPE_MACHINE)))
        assertTrue(rope.availableWith(Equipment.entries.toSet()))
    }

    @Test
    fun catalogueEntriesNeedingOnlySpecialistKitAreNeverOfferedThroughBroadLabels() {
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            val requirement = ExerciseMetadataCatalog.require(id).equipment()
            val explicitOnly =
                requirement.alternatives().all { option -> option.any { it.specialist() } }
            if (!explicitOnly) continue
            for (labels in broadLabels) {
                assertFalse(requirement.availableWith(GymNowWorkouts.capabilities(labels)), id)
                assertFalse(SixWeeks.available(id, labels), id)
            }
        }
    }

    @Test
    fun newBodyweightEntriesKeepTheirEquipmentHonest() {
        val bench = ExerciseMetadataCatalog.require("bodyweight-bulgarian-split-squat").equipment()
        assertFalse(bench.availableWith(emptySet()))
        assertTrue(bench.availableWith(setOf(Equipment.BENCH)))
        val walking = ExerciseMetadataCatalog.require("bodyweight-walking-lunge").equipment()
        assertTrue(walking.availableWith(emptySet()))
        assertEquals(
            ExerciseConventions.Count.EACH_SIDE,
            ExerciseConventions.count("bodyweight-bulgarian-split-squat"),
        )
        assertEquals(
            ExerciseConventions.Count.EACH_SIDE,
            ExerciseConventions.count("bodyweight-walking-lunge"),
        )
        for (id in listOf("bodyweight-bulgarian-split-squat", "bodyweight-walking-lunge")) {
            val exercise = ExerciseCatalog.definition(id)!!.exercise()
            assertEquals(StrengthExercise.MeasurementProfile.REPS_ONLY, exercise.measurement())
            assertNotNull(TechniqueGuide.forExercise(id))
            assertNotNull(TechniqueIllustrations.forExercise(id))
        }
    }

    @Test
    fun loadedOriginalsKeepTheirMeaning() {
        for (id in listOf("split-squat", "walking-lunge")) {
            val exercise = ExerciseCatalog.definition(id)!!.exercise()
            assertEquals(StrengthExercise.Mode.WEIGHTED, exercise.mode(), id)
            assertEquals(StrengthExercise.MeasurementProfile.LOAD_REPS, exercise.measurement(), id)
        }
        assertEquals(
            "Bulgarian Split Squat",
            ExerciseCatalog.definition("split-squat")!!.exercise().name(),
        )
        assertEquals(
            "Walking Lunge",
            ExerciseCatalog.definition("walking-lunge")!!.exercise().name(),
        )
    }
}
