package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.Instants

/** Stage I-3 contract for the 54 exercises added in 0.24. */
class CatalogueAdditions024ContractTest {
    private val ids = CatalogueAdditions024.ids()

    @Test
    fun fiftyFourNewIdentitiesAreAppendedWithoutTouchingEarlierOnes() {
        val all = ExerciseCatalog.definitions().map { it.exercise().id() }
        assertEquals(54, ids.size)
        assertEquals(516, all.size)
        assertEquals(all.size, all.toSet().size)
        assertEquals(ids.toList(), all.subList(248, 302))
    }

    @Test
    fun everyNewExerciseHasMetadataStructuredGuideTargetsAndArtwork() {
        for (id in ids) {
            assertNotNull(ExerciseMetadataCatalog.find(id), id)
            assertNotNull(TechniqueGuide.forExercise(id), id)
            assertNotNull(ExerciseInstructionCatalog.find(id), id)
            assertNotNull(MuscleTargetCatalog.find(id), id)
            assertNotNull(ExerciseLoggingGuidance.forExercise(id), id)
            val art = assertNotNull(TechniqueIllustrations.forExercise(id), id)
            assertTrue(art.asset().startsWith("guide_"), id)
            assertTrue(art.description().length > 60, id)
        }
    }

    @Test
    fun intendedCountAndLoadConventionsMatchTheDerivedOnes() {
        for (entry in CatalogueAdditions024.entries) {
            val id = entry.definition.exercise().id()
            assertEquals(entry.count, ExerciseConventions.count(id), "count $id")
            assertEquals(entry.load, ExerciseConventions.load(id), "load $id")
        }
    }

    @Test
    fun loggingGuidanceFollowsTheCountingRules() {
        fun text(id: String) = assertNotNull(ExerciseLoggingGuidance.forExercise(id), id)
        assertEquals(
            ExerciseConventions.Count.EACH_SIDE,
            ExerciseConventions.count("single-leg-plank"),
        )
        assertEquals(
            ExerciseConventions.Count.EACH_DIRECTION,
            ExerciseConventions.count("lateral-squat-walk"),
        )
        assertEquals(
            ExerciseConventions.Count.EACH_DIRECTION,
            ExerciseConventions.count("kettlebell-tandem-around-the-body-pass"),
        )
        assertEquals(ExerciseConventions.Count.STANDARD, ExerciseConventions.count("jumping-lunge"))
        assertEquals(
            ExerciseConventions.Count.EACH_SIDE,
            ExerciseConventions.count("wall-supported-alternating-dumbbell-curl"),
        )
        assertEquals(
            ExerciseConventions.Count.STANDARD,
            ExerciseConventions.count("wall-supported-dumbbell-curl"),
        )
        assertEquals(ExerciseConventions.Load.TOTAL, ExerciseConventions.load("barbell-thruster"))
        assertEquals(
            ExerciseConventions.Load.EACH_IMPLEMENT,
            ExerciseConventions.load("kettlebell-thruster"),
        )
        for (id in ids) assertTrue(text(id).isNotBlank())
    }

    @Test
    fun counterweightAndRopeResistanceAreNeverTreatedAsLoad() {
        assertEquals(
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            ExerciseCatalog.definition("counterbalance-pistol-squat")!!.exercise().measurement(),
        )
        assertEquals(
            ExerciseConventions.Load.NONE,
            ExerciseConventions.load("counterbalance-pistol-squat"),
        )
        val rope = ids.filter { it.contains("rope-pull") }
        assertEquals(8, rope.size)
        for (id in rope) {
            val exercise = ExerciseCatalog.definition(id)!!.exercise()
            assertFalse(exercise.estimateOneRepMax(), id)
            assertNotEquals(
                StrengthExercise.MeasurementProfile.LOAD_REPS,
                exercise.measurement(),
                id,
            )
            val equipment = ExerciseMetadataCatalog.require(id).equipment()
            assertFalse(equipment.availableWith(GymNowWorkouts.capabilities(setOf("full gym"))), id)
        }
        assertEquals(
            StrengthExercise.MeasurementProfile.DURATION,
            ExerciseCatalog.definition("timed-seated-rope-pull")!!.exercise().measurement(),
        )
    }

    @Test
    fun newExercisesAreSelectableAndSearchableAndOnlyReviewedOnesGenerated() {
        val selectable = ExerciseCatalog.selectable(ExerciseCatalog.exercises()).map { it.id() }
        assertTrue(selectable.containsAll(ids))
        val search =
            ExerciseSearch.search(
                ExerciseCatalog.exercises(),
                "Zottman",
                emptySet(),
                emptyList(),
                emptySet(),
            )
        assertEquals("zottman-curl", search.first().id())
        assertEquals(
            "elevated-pistol-squat",
            ExerciseSearch.search(
                    ExerciseCatalog.exercises(),
                    "Deficit Pistol Squat",
                    emptySet(),
                    emptyList(),
                    emptySet(),
                )
                .first()
                .id(),
        )
        // Issue #65 (0.25 Part 8D): every addition has exactly one recorded review decision.
        assertEquals(
            ids,
            GenerationReview.approved.keys.filter { it in ids }.toSet() +
                GenerationReview.retained.keys.filter { it in ids },
        )
        assertTrue(GenerationReview.approved.keys.none { it in GenerationReview.retained })
        assertTrue(
            GenerationReview.retained.keys
                .filter { it in ids }
                .all { CatalogueAdditions024.excludedFromAutomaticGeneration(it) }
        )
        assertTrue(
            ids.filter { it in GenerationReview.approved }
                .none { CatalogueAdditions024.excludedFromAutomaticGeneration(it) }
        )
        assertFalse(CatalogueAdditions024.excludedFromAutomaticGeneration("back-squat"))
        val equipment =
            setOf(
                "full gym",
                "bodyweight",
                "dumbbells",
                "kettlebells",
                "barbell",
                "bench",
                "resistance bands",
                "band anchor",
                "stable step",
            )
        val time = Instants.ofEpochSecond(100)
        for (group in GymNowWorkouts.MuscleGroup.entries) for (focus in
            GymNowWorkouts.Focus.entries) {
            val request =
                GymNowWorkouts.Request(
                    45,
                    equipment,
                    focus,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Effort.RPE,
                    setOf(group),
                )
            val slots = GymNowWorkouts.generate("g", time, request).definition().slots()
            // Only additions approved by the issue #65 review may be generated.
            val retained = GenerationReview.retained.keys
            assertTrue(slots.none { it.exercise().id() in retained }, "$group $focus")
            val plain = GymNowWorkouts.generate("p", time, request.copy(muscleGroups = emptySet()))
            assertTrue(plain.definition().slots().none { it.exercise().id() in retained }, "$focus")
        }
    }
}
