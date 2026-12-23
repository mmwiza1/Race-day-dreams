package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.StrengthSession.SetEntry
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.Offsets

/** 0.31.1 contract for the 134 reviewed additions, their variations and the slam's weight. */
class CatalogueAdditions0311ContractTest {
    private val ids = CatalogueAdditions0311.ids()

    @Test
    fun additionsAreAppendedAfterEveryEarlierIdentity() {
        val all = ExerciseCatalog.definitions().map { it.exercise().id() }
        assertEquals(134, ids.size)
        assertEquals(ids.toList(), all.takeLast(134))
        assertFalse("landmine-clean-press" in all, "Its picture was rejected, so it is deferred.")
    }

    @Test
    fun everyAdditionHasItsOwnGuidePictureAndMuscles() {
        val artwork = mutableSetOf<String>()
        for (entry in CatalogueAdditions0311.entries) {
            val id = entry.id
            val guide = assertNotNull(ExerciseInstructionCatalog.find(id), id)
            assertTrue(guide.overview().length >= 40, id)
            assertTrue(guide.setup().length >= 30, id)
            assertTrue(assertNotNull(MuscleTargetCatalog.find(id)).primary().isNotEmpty(), id)
            val art = assertNotNull(TechniqueIllustrations.forExercise(id), id)
            assertTrue(art.phases().isNotEmpty() && art.description().length > 60, id)
            // The dynamic plank reuses the matching single-leg plank picture.
            if (id != "dynamic-plank-leg-raise") {
                assertEquals("guide_" + id.replace('-', '_'), art.asset())
                assertTrue(artwork.add(art.asset()), id)
            }
        }
    }

    @Test
    fun suggestedAlternativesAreRealExercisesOutsideTheSameEntry() {
        val names = ExerciseCatalog.definitions().map { it.exercise().name() }.toSet()
        for (entry in CatalogueAdditions0311.entries) for (name in
            assertNotNull(entry.guide.alternatives())) {
            assertTrue(name in names, "${entry.id}: $name")
            assertNotEquals(entry.definition.exercise().name(), name)
        }
    }

    @Test
    fun everyAdditionHasOneRecordedGenerationDecision() {
        val approved = GenerationReview0311.approved.keys
        val retained = GenerationReview0311.retained.keys
        assertEquals(ids, approved + retained)
        assertTrue(approved.intersect(retained).isEmpty())
        // Nothing explosive, technical or pure conditioning is ever chosen for someone.
        for (id in approved) {
            val roles = ExerciseMetadataCatalog.require(id).roles()
            assertFalse(ExerciseMetadata.Role.POWER in roles, id)
            assertFalse(ExerciseMetadata.Role.CONDITIONING in roles, id)
            assertNotEquals(
                ExerciseMetadata.Suitability.TECHNICAL,
                ExerciseMetadataCatalog.require(id).suitability(),
                id,
            )
        }
    }

    @Test
    fun conditioningDrillsNeverAddToStrengthFigures() {
        assertTrue(ids.containsAll(CatalogueAdditions0311.conditioningOnly))
        for (id in CatalogueAdditions0311.conditioningOnly) {
            assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(id), id)
            assertTrue(ExerciseCatalog.excludedFromAutomaticGeneration(id), id)
        }
        assertTrue(ExerciseCatalog.countsTowardsStrengthAnalytics("burpee"))
    }

    @Test
    fun techniqueVariationsDescribeCatalogueExercisesAndNeverChangeLogging() {
        val pictures =
            ExerciseCatalog.definitions()
                .mapNotNull { TechniqueIllustrations.forExercise(it.exercise().id())?.asset() }
                .toMutableSet()
        for (id in TechniqueVariations.exerciseIds()) {
            assertNotNull(ExerciseCatalog.definition(id), id)
            assertTrue(ExerciseConfigurations.of(id).isEmpty(), id)
            for (variation in TechniqueVariations.of(id)) {
                assertTrue(variation.label.isNotBlank() && variation.instructions.length > 40, id)
                assertTrue(variation.artwork.phases().isNotEmpty(), id)
                assertTrue(variation.artwork.description().length > 60, variation.artwork.asset())
                assertTrue(pictures.add(variation.artwork.asset()), variation.artwork.asset())
            }
        }
        assertEquals(
            30,
            TechniqueVariations.exerciseIds().sumOf { TechniqueVariations.of(it).size },
        )
        assertTrue(TechniqueVariations.of("custom-1").isEmpty())
    }

    @Test
    fun oneWeightIsNeverCountedTwice() {
        for (id in
            listOf(
                "kettlebell-high-pull",
                "single-arm-dumbbell-thruster",
                "suitcase-march",
            )) assertEquals(1, StrengthSetFacts.implementsPerRepetition(id, null), id)
        assertEquals(2, StrengthSetFacts.implementsPerRepetition("dumbbell-push-jerk", null))
        assertEquals(
            2,
            StrengthSetFacts.implementsPerRepetition("kettlebell-clean-jerk", "double-kettlebell"),
        )
        assertEquals(
            1,
            StrengthSetFacts.implementsPerRepetition("kettlebell-clean-jerk", "single-kettlebell"),
        )
    }

    private val old =
        StrengthExercise(
            "medicine-ball-slam",
            "Medicine-Ball Slam",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            false,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
        )
    private val current = ExerciseCatalog.definition("medicine-ball-slam")!!.exercise()
    private val at = Instant.parse("2026-12-01T09:00:00Z")

    private fun workout(id: String, day: Long, exercise: StrengthExercise, set: SetEntry) =
        StrengthSession(
            id,
            Instants.ofEpochSecond(at.getEpochSecond() + day * 86_400),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            null,
            listOf(StrengthSession.ExerciseSets(exercise, listOf(set))),
        )

    @Test
    fun aSlamWeightIsOptionalAndEarlierRepetitionsStayComparable() {
        assertTrue(current.measurement().usesLoad() && current.measurement().usesReps())
        assertTrue(ExerciseCatalog.recognises(old))
        assertTrue(ExerciseCatalog.sameDefinition(old, current))
        val points =
            StrengthRecords.progression(
                listOf(
                    workout("a", 0, old, SetEntry("a1", 12, 0.0, null, false)),
                    workout("b", 1, current, SetEntry("b1", 15, 0.0, null, false)),
                    workout("c", 2, current, SetEntry("c1", 10, 20.0, null, false)),
                    workout("d", 3, current, SetEntry("d1", 12, 20.0, null, false)),
                ),
                Instants.ofEpochSecond(at.getEpochSecond() + 10 * 86_400),
            )
        val unweighted =
            points.filter { it.key()!!.kind() == StrengthRecords.Kind.BODYWEIGHT_REPETITIONS }
        assertEquals(listOf(12.0, 15.0), unweighted.map { it.value() })
        assertEquals(1, unweighted.map { it.key() }.toSet().size)
        // A weighted set never replaces or competes with an unweighted one.
        val weighted =
            points.filter { it.key()!!.kind() == StrengthRecords.Kind.REPETITIONS_AT_LOAD }
        assertEquals(listOf(10.0, 12.0), weighted.map { it.value() })
        assertEquals(setOf<Double?>(20.0), weighted.map { it.key()!!.load() }.toSet())
    }

    @Test
    fun anOrdinaryExerciseStillNeedsTheSameMeasurementToBeTheSameDefinition() {
        val squat = ExerciseCatalog.definition("back-squat")!!.exercise()
        val changed =
            StrengthExercise(
                squat.id(),
                squat.name(),
                squat.region(),
                StrengthExercise.Mode.BODYWEIGHT,
                false,
                StrengthExercise.MeasurementProfile.REPS_ONLY,
            )
        assertFalse(ExerciseCatalog.sameDefinition(squat, changed))
    }

    private fun generated(experience: GymProgramme.Experience, equipment: String): Set<String> =
        GymProgrammeGenerator()
            .generate(
                "p",
                1,
                at,
                "test",
                GymProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.BALANCED,
                    experience,
                    setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                    3,
                    setOf(equipment),
                    45,
                    GymProgramme.Effort.RPE,
                ),
                CalendarDates.of(2026, 12, 21),
                emptyList(),
                emptyList(),
                emptySet(),
                emptySet(),
            )
            .sessions()
            .flatMap { it.exercises() }
            .map { it.exerciseId() }
            .toSet()

    @Test
    fun additionsFillGapsWithoutHardMovementsForBeginners() {
        val beginner = GymProgramme.Experience.BEGINNER
        val intermediate = GymProgramme.Experience.INTERMEDIATE
        assertTrue("pike-push-up" in generated(intermediate, "bodyweight"))
        assertFalse("pike-push-up" in generated(beginner, "bodyweight"))
        // One kettlebell now allows a row; before 0.31.1 there was no pulling exercise at all.
        assertTrue("single-arm-kettlebell-gorilla-row" in generated(intermediate, "kettlebells"))
        // A gym already had proven choices, so nothing is replaced for novelty.
        assertTrue(generated(intermediate, "full gym").intersect(ids).isEmpty())
    }
}
