package org.racedaydreams.domain.strength

import kotlin.test.*

/**
 * Stage I-4 strict completeness: every built-in exercise must carry the full instruction standard
 * and a valid anatomical map. Custom exercises are deliberately outside this rule. See
 * docs/EXERCISE_DEVELOPMENT_STANDARDS.md.
 */
class BuiltInGuideCompletenessTest {
    private val catalogue = ExerciseCatalog.exercises().map { it.id() }

    @Test
    fun guideLibraryCoversExactlyTheBuiltInCatalogue() {
        assertEquals(catalogue.toSet(), ExerciseInstructionCatalog.ids())
        assertEquals(catalogue.toSet(), MuscleTargetCatalog.ids())
    }

    @Test
    fun everyBuiltInExerciseMeetsTheInstructionStandard() {
        for (id in catalogue) {
            val guide = assertNotNull(ExerciseInstructionCatalog.find(id), id)
            assertTrue(guide.overview().length >= 40, "overview $id")
            assertTrue(guide.equipment().isNotBlank(), "equipment $id")
            assertTrue(guide.setup().length >= 30, "setup $id")
            assertTrue(guide.steps().size >= 2, "steps $id")
            assertTrue(guide.steps().none { it.isBlank() }, "blank step $id")
            assertTrue(guide.cues().isNotEmpty(), "cues $id")
            assertTrue(guide.mistakes().isNotEmpty(), "mistakes $id")
            assertFalse(guide.breathing().isNullOrBlank(), "breathing $id")
            assertFalse(ExerciseLoggingGuidance.forExercise(id).isNullOrBlank(), "logging $id")
            val name = ExerciseCatalog.definition(id)!!.exercise().name()
            assertFalse(
                guide.overview().trim().equals(name, ignoreCase = true),
                "overview repeats name $id",
            )
        }
    }

    @Test
    fun everyBuiltInExerciseHasAValidNonContradictoryMap() {
        for (id in catalogue) {
            val targets = assertNotNull(MuscleTargetCatalog.find(id), id)
            val metadata = ExerciseMetadataCatalog.require(id)
            assertEquals(emptyList(), MuscleTargetPolicy.contradictions(targets, metadata), id)
            assertTrue(targets.accessibleDescription(id).isNotBlank(), id)
        }
    }

    @Test
    fun variationsAreNotCopiesOfEachOther() {
        // Hidden legacy duplicates are the same movement as their current entry by definition.
        val current = catalogue.filter { ExerciseCatalog.legacyDuplicateOf(it) == null }
        val overviews = current.groupBy { ExerciseInstructionCatalog.find(it)!!.overview() }
        assertEquals(emptyMap(), overviews.filterValues { it.size > 1 }, "duplicate overviews")
        val bodies =
            current.groupBy {
                val guide = ExerciseInstructionCatalog.find(it)!!
                guide.setup() + "|" + guide.steps().joinToString("|")
            }
        assertEquals(emptyMap(), bodies.filterValues { it.size > 1 }, "duplicate setup and steps")
    }

    @Test
    fun customExercisesNeedNoGuideAndGetNoInventedTargets() {
        val custom =
            StrengthExercise(
                "my-own-move",
                "My Own Move",
                StrengthExercise.Region.FULL,
                StrengthExercise.Mode.WEIGHTED,
                false,
            )
        assertFalse(ExerciseCatalog.recognises(custom))
        assertNull(ExerciseInstructionCatalog.find(custom.id()))
        assertNull(MuscleTargetCatalog.find(custom.id()))
        assertNull(ExerciseLoggingGuidance.forExercise(custom.id()))
    }
}
