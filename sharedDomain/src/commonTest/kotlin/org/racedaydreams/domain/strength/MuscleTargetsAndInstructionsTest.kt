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
    fun everyRegionMapsToABroadArea() {
        MuscleRegion.entries.forEach { assertNotNull(it.broadArea(), it.name) }
        assertEquals(ExerciseMetadata.BodyArea.NECK, MuscleRegion.NECK.broadArea())
    }

    @Test
    fun everyGuideBelongsToABuiltInExerciseAndHasBothLayers() {
        assertTrue(MuscleTargetCatalog.ids().containsAll(pilot))
        assertEquals(MuscleTargetCatalog.ids(), ExerciseInstructionCatalog.ids())
        MuscleTargetCatalog.ids().forEach { assertNotNull(ExerciseCatalog.definition(it), it) }
    }

    @Test
    fun noBuiltInTargetsContradictThemselvesOrTheCoachingPrimary() {
        val problems =
            MuscleTargetCatalog.ids().flatMap { id ->
                MuscleTargetPolicy.contradictions(
                        MuscleTargetCatalog.find(id)!!,
                        ExerciseMetadataCatalog.require(id),
                    )
                    .map { "$id: $it" }
            }
        assertEquals(emptyList(), problems)
    }

    @Test
    fun policyDetectsContradictoryAndUnsupportedTargets() {
        val bench = ExerciseMetadataCatalog.require("bench-press")
        val wrong = MuscleTargets(setOf(MuscleRegion.QUADRICEPS), setOf(MuscleRegion.HAMSTRINGS))
        assertTrue(MuscleTargetPolicy.contradictions(wrong, bench).isNotEmpty())
        val overlap = MuscleTargets(setOf(MuscleRegion.PECTORALS), setOf(MuscleRegion.PECTORALS))
        assertTrue(MuscleTargetPolicy.contradictions(overlap, bench).isNotEmpty())
        assertTrue(MuscleTargetPolicy.contradictions(MuscleTargets(emptySet()), bench).isNotEmpty())
        val stretchedAndTrained =
            MuscleTargets(setOf(MuscleRegion.PECTORALS), stretched = setOf(MuscleRegion.PECTORALS))
        assertTrue(MuscleTargetPolicy.contradictions(stretchedAndTrained, bench).isNotEmpty())
    }

    @Test
    fun deadliftMapAndCoachingGroupsShowTheFullPosteriorChain() {
        val deadlift = MuscleTargetCatalog.find("deadlift")!!
        listOf(MuscleRegion.GLUTE_MAX, MuscleRegion.HAMSTRINGS, MuscleRegion.LOWER_BACK).forEach {
            assertEquals(MuscleRole.PRIMARY, deadlift.roleOf(it, null), it.name)
        }
        assertEquals(MuscleRole.SECONDARY, deadlift.roleOf(MuscleRegion.QUADRICEPS, null))
        assertEquals(MuscleRole.SECONDARY, deadlift.roleOf(MuscleRegion.LATISSIMUS, null))
        // 0.25 Part 8B (F24-23): the coaching groups are generated from the reviewed anatomy, so
        // the deadlift is now a glute and hamstring hinge; the 0.24 record is kept for comparison.
        val metadata = ExerciseMetadataCatalog.require("deadlift")
        assertEquals(
            setOf(ExerciseMetadata.BodyArea.GLUTES, ExerciseMetadata.BodyArea.HAMSTRINGS),
            metadata.primaryAreas(),
        )
        assertTrue(ExerciseMetadata.BodyArea.QUADS in metadata.secondaryAreas())
        assertTrue(ExerciseMetadata.BodyArea.TRUNK in metadata.secondaryAreas())
        assertEquals(
            setOf(ExerciseMetadata.BodyArea.GLUTES, ExerciseMetadata.BodyArea.QUADS),
            ExerciseMetadataCatalog.frozen024("deadlift")!!.primaryAreas(),
        )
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
        assertEquals(MuscleRole.PRIMARY, hammer.roleOf(MuscleRegion.FOREARM_EXTENSORS, null))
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
        listOf("custom-123", "not-a-catalogue-id", null).forEach {
            assertNull(MuscleTargetCatalog.find(it))
            assertNull(ExerciseInstructionCatalog.find(it))
        }
        assertNull(ExerciseLoggingGuidance.forExercise("custom-123"))
        assertNotNull(TechniqueGuide.forExercise("plank"))
    }

    @Test
    fun guidesAreCompleteConciseAndPrescribeNoDose() {
        ExerciseInstructionCatalog.ids().forEach { id ->
            val g = ExerciseInstructionCatalog.find(id)!!
            assertTrue(g.overview().isNotBlank() && g.equipment().isNotBlank(), id)
            assertTrue(g.setup().isNotBlank(), id)
            assertTrue(g.steps().size >= 3, id)
            assertTrue(g.cues().size in 2..5, id)
            assertTrue(g.mistakes().size in 2..5, id)
            // R-1: complex lifts may run longer; the bounds catch empty or runaway guides only.
            assertTrue(g.wordCount() in 50..320, "$id ${g.wordCount()}")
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
