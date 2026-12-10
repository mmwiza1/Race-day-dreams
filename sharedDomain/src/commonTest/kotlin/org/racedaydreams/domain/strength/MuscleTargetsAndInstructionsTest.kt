package org.racedaydreams.domain.strength

import kotlin.test.*

/** Stage I-1: structured muscle targets, guide fields and generated logging guidance. */
class MuscleTargetsAndInstructionsTest {
    private val pilot =
        setOf(
            "back-squat",
            "bench-press",
            "deadlift",
            "dumbbell-curl",
            "barbell-curl",
            "ez-bar-curl",
            "hammer-curl",
            "incline-dumbbell-curl",
            "preacher-curl",
            "concentration-curl",
        )

    @Test
    fun regionIdsAreStableUniqueAndRoundTrip() {
        val ids = MuscleRegion.entries.map { it.id() }
        assertEquals(23, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.matches(Regex("[a-z_]+")) })
        MuscleRegion.entries.forEach { assertEquals(it, MuscleRegion.fromId(it.id())) }
        assertNull(MuscleRegion.fromId("serratus"))
        assertNull(MuscleRegion.fromId(null))
    }

    @Test
    fun everyRegionExceptNeckMapsToAnExistingBroadArea() {
        MuscleRegion.entries.forEach {
            if (it == MuscleRegion.NECK) assertNull(it.broadArea())
            else assertNotNull(it.broadArea())
        }
    }

    @Test
    fun pilotCoversExactCatalogueVariantsWithBothLayers() {
        assertEquals(pilot, MuscleTargetCatalog.ids())
        assertEquals(pilot, ExerciseInstructionCatalog.ids())
        pilot.forEach { assertNotNull(ExerciseCatalog.definition(it), it) }
    }

    @Test
    fun pilotTargetsAgreeWithExistingBroadClassifications() {
        pilot.forEach { id ->
            val problems =
                MuscleTargetPolicy.problems(
                    MuscleTargetCatalog.find(id)!!,
                    ExerciseMetadataCatalog.require(id),
                )
            assertEquals(emptyList(), problems, id)
        }
    }

    @Test
    fun policyDetectsContradictoryAndUnsupportedTargets() {
        val bench = ExerciseMetadataCatalog.require("bench-press")
        val wrong = MuscleTargets(setOf(MuscleRegion.QUADRICEPS), setOf(MuscleRegion.HAMSTRINGS))
        val problems = MuscleTargetPolicy.problems(wrong, bench)
        assertTrue(problems.size >= 3, problems.toString())
        val overlap = MuscleTargets(setOf(MuscleRegion.PECTORALS), setOf(MuscleRegion.PECTORALS))
        assertTrue(MuscleTargetPolicy.problems(overlap, bench).isNotEmpty())
        assertTrue(MuscleTargetPolicy.problems(MuscleTargets(emptySet()), bench).isNotEmpty())
    }

    @Test
    fun primaryAndSecondaryHighlightingFollowsTheTargets() {
        val squat = MuscleTargetCatalog.find("back-squat")!!
        assertEquals(MuscleRole.PRIMARY, squat.roleOf(MuscleRegion.QUADRICEPS, BodySide.LEFT))
        assertEquals(MuscleRole.PRIMARY, squat.roleOf(MuscleRegion.GLUTE_MAX, BodySide.RIGHT))
        assertEquals(MuscleRole.SECONDARY, squat.roleOf(MuscleRegion.LOWER_BACK, null))
        assertNull(squat.roleOf(MuscleRegion.PECTORALS, BodySide.LEFT))
        val hammer = MuscleTargetCatalog.find("hammer-curl")!!
        val curl = MuscleTargetCatalog.find("dumbbell-curl")!!
        assertEquals(MuscleRole.SECONDARY, hammer.roleOf(MuscleRegion.FOREARM_EXTENSORS, null))
        assertEquals(MuscleRole.SECONDARY, curl.roleOf(MuscleRegion.FOREARM_FLEXORS, null))
        assertNull(curl.roleOf(MuscleRegion.FOREARM_EXTENSORS, null))
    }

    @Test
    fun leftAndRightCanBeHighlightedIndependently() {
        val left = MuscleTargets(setOf(MuscleRegion.QUADRICEPS), sides = setOf(BodySide.LEFT))
        assertEquals(MuscleRole.PRIMARY, left.roleOf(MuscleRegion.QUADRICEPS, BodySide.LEFT))
        assertNull(left.roleOf(MuscleRegion.QUADRICEPS, BodySide.RIGHT))
    }

    @Test
    fun accessibleDescriptionNamesEveryHighlightedMuscle() {
        pilot.forEach { id ->
            val targets = MuscleTargetCatalog.find(id)!!
            val text = targets.accessibleDescription("Test")
            (targets.primary() + targets.secondary()).forEach {
                assertTrue(text.contains(it.label(), ignoreCase = true), "$id ${it.label()}")
            }
            assertTrue(text.contains("Primary"))
        }
    }

    @Test
    fun customAndUnknownExercisesGetNoInventedTargetsOrText() {
        listOf("custom-123", "plank", null).forEach {
            assertNull(MuscleTargetCatalog.find(it))
            assertNull(ExerciseInstructionCatalog.find(it))
        }
        assertNull(ExerciseLoggingGuidance.forExercise("custom-123"))
        // Legacy guides stay available for exercises not yet rewritten.
        assertNotNull(TechniqueGuide.forExercise("plank"))
    }

    @Test
    fun pilotGuidesAreCompleteConciseAndPrescribeNoDose() {
        pilot.forEach { id ->
            val g = ExerciseInstructionCatalog.find(id)!!
            assertTrue(g.overview().isNotBlank() && g.equipment().isNotBlank(), id)
            assertTrue(g.setup().isNotBlank(), id)
            assertTrue(g.steps().size >= 3, id)
            assertTrue(g.cues().size in 2..5, id)
            assertTrue(g.mistakes().size in 2..5, id)
            assertTrue(g.wordCount() in 60..260, "$id ${g.wordCount()}")
            val text = (g.steps() + g.cues() + g.mistakes() + g.setup()).joinToString(" ")
            assertFalse(Regex("\\b\\d+\\s*(reps?|sets?|seconds?)\\b").containsMatchIn(text), id)
        }
    }

    @Test
    fun gripDifferencesBetweenCurlVariantsAreExplicit() {
        fun all(id: String) =
            ExerciseInstructionCatalog.find(id)!!.let { g ->
                (listOf(g.overview(), g.setup()) + g.steps()).joinToString(" ")
            }
        assertTrue(all("hammer-curl").contains("facing each other", true))
        assertTrue(all("dumbbell-curl").contains("palms facing forward", true))
        assertFalse(all("dumbbell-curl").contains("facing each other", true))
    }

    @Test
    fun loggingGuidanceMatchesCountingAndLoadRules() {
        assertTrue(ExerciseLoggingGuidance.forExercise("concentration-curl")!!.contains("per side"))
        assertTrue(ExerciseLoggingGuidance.forExercise("bench-press")!!.contains("bar and plates"))
        val dumbbell = ExerciseLoggingGuidance.forExercise("dumbbell-curl")!!
        assertTrue(dumbbell.contains("one complete movement"))
        assertTrue(dumbbell.contains("one dumbbell"))
        val plank = ExerciseLoggingGuidance.forExercise("plank")!!
        assertTrue(plank.contains("time"))
        assertFalse(plank.contains("weight"))
        assertTrue(
            ExerciseLoggingGuidance.forExercise("weighted-pull-up")!!.contains(
                "not your bodyweight"
            )
        )
    }
}
