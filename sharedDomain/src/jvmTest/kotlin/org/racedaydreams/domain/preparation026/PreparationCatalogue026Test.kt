package org.racedaydreams.domain.preparation026

import java.time.Instant
import java.time.LocalDate
import kotlin.test.*
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching025.Fixtures025
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.support.RunningRoutines

class PreparationCatalogue026Test {
    private val now = Instant.parse("2027-02-01T18:00:00Z")
    private val ids =
        setOf("a-march", "a-skip", "b-skip", "butt-kicks", "carioca", "ankling", "rowing-machine")

    @Test
    fun sevenNewEntriesHaveMatchingGuidesArtAndNoStrengthCredit() {
        assertEquals(ids, ExerciseCatalog.exercises().map { it.id() }.subList(375, 382).toSet())
        for (id in ids) {
            assertNotNull(ExerciseInstructionCatalog.find(id), id)
            assertEquals(
                "guide_" + id.replace('-', '_'),
                TechniqueIllustrations.forExercise(id)?.asset(),
            )
            assertTrue(assertNotNull(MuscleTargetCatalog.find(id)).primary().isNotEmpty(), id)
            assertTrue(ExerciseCatalog.excludedFromAutomaticGeneration(id), id)
            assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(id), id)
            val stimulus = assertNotNull(TrainingClassification.find(id))
            assertTrue(stimulus.direct().isEmpty() && stimulus.indirect().isEmpty(), id)
        }
        assertNotNull(ExerciseCatalog.definition("high-knees"))
        assertNull(ExerciseCatalog.definition("straight-leg-bounds"))
    }

    @Test
    fun rowerNeedsExplicitEquipmentAndCanBeUsedInAManualWorkout() {
        assertTrue("rowing machine" in GymProgramme.SUPPORTED_EQUIPMENT)
        val broad = GymNowWorkouts.capabilities(setOf("machines", "full gym"))
        val explicit = GymNowWorkouts.capabilities(setOf("rowing machine"))
        assertTrue(Equipment.ROW_MACHINE in broad)
        assertFalse(Equipment.ROWER in broad)
        assertEquals(setOf(Equipment.ROWER), explicit)
        val rowing = Fixtures025.exercise("rowing-machine")
        assertEquals(StrengthExercise.MeasurementProfile.DURATION, rowing.measurement())
        assertFalse(ExerciseMetadataCatalog.require(rowing.id()).equipment().availableWith(broad))
        assertTrue(ExerciseMetadataCatalog.require(rowing.id()).equipment().availableWith(explicit))
        val swaps =
            ExerciseSubstitutionEngine.rank(
                ExerciseSubstitutionEngine.Context(
                    Fixtures025.exercise("high-knees"),
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.EXPERIENCED,
                    explicit,
                    emptySet(),
                    emptySet(),
                    emptySet(),
                    ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
                ),
                10,
            )
        assertTrue(swaps.none { it.exercise().id() in ids })
        val rowSlot =
            GymWorkoutDefinition.Slot(
                "row",
                rowing,
                GymWorkoutDefinition.Target(1, null, null, 120L, null, null, null, null),
                null,
            )
        val manual = GymWorkoutDefinition("conditioning", 1, now, "Indoor row", listOf(rowSlot))
        assertEquals(120L, manual.slots().single().target()?.seconds())
        val context =
            StrengthPreparationContext(
                listOf(
                    GymWorkoutDefinition.Slot(
                        "lift",
                        Fixtures025.exercise("goblet-squat"),
                        null,
                        null,
                    )
                ),
                40,
                GymProgramme.Experience.BEGINNER,
                emptyList(),
                now,
            )
        val normal =
            StrengthPreparation.plan(
                context.copy(availableEquipment = broad),
                PreparationLevel.STANDARD,
            )
        val withRower =
            StrengthPreparation.plan(
                context.copy(availableEquipment = explicit),
                PreparationLevel.STANDARD,
            )
        assertTrue(normal.items.none { it.catalogueId == rowing.id() })
        assertEquals(rowing.id(), withRower.items.first().catalogueId)
        assertEquals(normal.estimatedSeconds, withRower.estimatedSeconds)

        val workout =
            Fixtures025.session(
                "row-actual",
                LocalDate.of(2027, 2, 1),
                null,
                Fixtures025.timed(rowing.id(), 1, 120),
            )
        val facts = StrengthSetFacts.facts(workout).single()
        assertEquals(120L, facts.set.durationSeconds())
        // 0.35: like every machine, it can set a best over an exact distance; time alone sets none.
        assertTrue(facts.recordEligible)
        assertFalse(facts.strength)
        assertNull(facts.externalLoadKg)
        assertTrue(StrengthRecords.progression(listOf(workout), now).isEmpty())
    }

    @Test
    fun cariocaDistanceIsStoredOnceAndGuideExplainsDirection() {
        val exercise = Fixtures025.exercise("carioca")
        assertEquals(StrengthExercise.MeasurementProfile.DISTANCE, exercise.measurement())
        assertEquals(
            ExerciseConventions.Count.EACH_DIRECTION,
            ExerciseConventions.count(exercise.id()),
        )
        assertTrue(SetDetailsPolicy.distancePerDirection(exercise.id()))
        assertTrue(
            assertNotNull(ExerciseLoggingGuidance.forExercise(exercise.id()))
                .contains("one direction")
        )
        assertFalse(SetDetailsPolicy.distancePerDirection("ankling"))
        val actual = StrengthSession.SetEntry("distance", 0, 0.0, null, false, null, 8.0)
        val workout =
            Fixtures025.session(
                "carioca-actual",
                LocalDate.of(2027, 2, 1),
                null,
                exercise to listOf(actual),
            )
        assertEquals(8.0, StrengthSetFacts.facts(workout).single().set.distanceMetres())
        assertTrue(StrengthRecords.progression(listOf(workout), now).isEmpty())
    }

    @Test
    fun onlyEquivalentRoutineLinkAddedAndDrillsRespectContext() {
        val unlinked =
            RunningRoutines.MOVEMENTS.mapNotNull { it.id() }
                .filter { RunningPreparation.catalogueIdFor(it) == null }
                .toSet()
        assertEquals(setOf("jog", "walk", "calf", "stride"), unlinked)
        assertEquals("a-march", RunningPreparation.catalogueIdFor("march"))
        val quality = RunningPreparationContext(WorkoutCategory.INTERVALS)
        fun plan(context: RunningPreparationContext) =
            RunningPreparation.plan(context, PreparationLevel.EXTENDED)
        val outdoors = plan(quality)
        assertTrue(outdoors.items.any { it.catalogueId == "a-skip" })
        assertTrue(
            plan(RunningPreparationContext(WorkoutCategory.EASY_RUN)).items.any {
                it.catalogueId == "ankling"
            }
        )
        assertTrue(outdoors.items.none { it.catalogueId == "b-skip" })
        for (context in
            listOf(
                quality.copy(indoor = true),
                quality.copy(runner = RunnerStatus.BEGINNER),
                quality.copy(runner = RunnerStatus.RETURNING),
                quality.copy(taper = true),
                quality.copy(recentDemandingLowerBody = true),
                quality.copy(category = WorkoutCategory.RACE, raceDistanceKm = 21.1),
                quality.copy(category = WorkoutCategory.RACE, raceDistanceKm = 42.2),
            )) {
            assertTrue(
                plan(context).items.none {
                    it.catalogueId in setOf("a-skip", "b-skip", "carioca", "ankling")
                }
            )
        }
        val candidates =
            PreparationSuitability.candidates(
                PreparationSuitability.Use.ACTIVATION,
                emptySet(),
                GymProgramme.Experience.EXPERIENCED,
                emptySet(),
                allowTravelling = false,
            )
        assertTrue(candidates.any { it.id == "a-march" })
        assertTrue(candidates.none { it.travelling || it.id == "b-skip" })
        assertEquals(45, outdoors.items.single { it.catalogueId == "a-skip" }.estimatedSeconds)
    }
}
