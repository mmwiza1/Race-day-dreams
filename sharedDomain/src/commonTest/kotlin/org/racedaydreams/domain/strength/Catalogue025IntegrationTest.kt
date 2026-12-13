package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.Offsets

class Catalogue025IntegrationTest {
    private val now = Instants.ofEpochSecond(1794218400)
    private val generic = setOf("endless rope machine")
    private val qRope = setOf("q-rope")
    private val march = "overhead-march"

    @Test
    fun equipmentSelectionIsDirectionalAndLeavesExistingRopePreferencesValid() {
        val genericOnly = "seated-incline-rope-pull"
        val genericCompatible = "standing-rope-pull"
        val specialist = "q-rope-tall-kneeling-pull"
        for (equipment in
            listOf(generic, qRope, generic + qRope, setOf("full gym"), setOf("bodyweight"))) {
            val available = GymNowWorkouts.capabilities(equipment)
            assertEquals(
                "endless rope machine" in equipment,
                ExerciseMetadataCatalog.require(genericOnly).equipment().availableWith(available),
            )
            assertEquals(
                equipment.any { it in generic || it in qRope },
                GymProgrammeGenerator.available(genericCompatible, equipment),
            )
            assertEquals(
                "q-rope" in equipment,
                GymProgrammeGenerator.available(specialist, equipment),
            )
            val request =
                GymNowWorkouts.Request(
                    45,
                    equipment,
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                )
            val result = GymNowWorkouts.generate("scope-test", now, request)
            for (slot in result.definition().slots()) {
                assertTrue(
                    ExerciseMetadataCatalog.require(slot.exercise().id())
                        .equipment()
                        .availableWith(available)
                )
                assertFalse(
                    slot.exercise().id().startsWith("q-rope-"),
                    "Specialist exercises are manual only",
                )
            }
        }
        for (query in listOf("Q-Rope", "QRope", "Q Rope", "Endless Rope")) {
            val result =
                ExerciseSearch.search(
                    ExerciseCatalog.exercises(),
                    query,
                    emptySet(),
                    emptyList(),
                    emptySet(),
                )
            assertTrue(result.any { it.id() == specialist }, query)
        }
        val entry = SetDetailsPolicy.stamp(specialist, actual("rope", 0.0), "Level 4", false, null)
        assertEquals("Level 4", entry.setting())
        assertNull(entry.loadBasis())
        assertNull(fact(specialist, entry).externalLoadKg)
    }

    @Test
    fun specialistRopeSubstitutionRequiresItsExplicitEquipment() {
        val original = ExerciseCatalog.definition("standing-rope-pull")!!.exercise()
        fun alternatives(labels: Set<String>) =
            ExerciseSubstitutionEngine.rank(
                    ExerciseSubstitutionEngine.Context(
                        original,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymNowWorkouts.capabilities(labels),
                        emptySet(),
                        emptySet(),
                        emptySet(),
                        ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
                    ),
                    50,
                )
                .map { it.exercise().id() }
        assertTrue("q-rope-tall-kneeling-pull" in alternatives(qRope))
        assertFalse("q-rope-tall-kneeling-pull" in alternatives(generic))
        assertTrue("q-rope-tall-kneeling-pull" in alternatives(generic + qRope))
        assertFalse("q-rope-tall-kneeling-pull" in alternatives(setOf("full gym")))
    }

    @Test
    fun allFiveMarchConfigurationsUseDistinctPicturesAndRecordsWithoutWeightedVolume() {
        val options = ExerciseConfigurations.of(march)
        assertEquals(
            listOf(
                "single-dumbbell",
                "double-dumbbell",
                "single-kettlebell",
                "double-kettlebell",
                "weight-plate",
            ),
            options.map { it.id },
        )
        assertEquals(5, options.map { it.artwork!!.asset() }.toSet().size)
        assertEquals(listOf(1, 2, 1, 2, 1), options.map { it.implements })
        val sets =
            options.map {
                SetDetailsPolicy.stamp(march, actual(it.id, 16.0), null, false, null, it.id)
            }
        for ((option, set) in options.zip(sets)) {
            assertEquals(option.id, set.configuration())
            assertEquals(option.load, set.loadBasis())
            assertEquals(20, fact(march, set).completedRepetitions)
            assertNull(fact(march, set).externalLoadKg)
        }
        val records =
            StrengthRecords.progression(listOf(session(march, sets)), now).mapNotNull { it.key() }
        assertEquals(options.map { it.id }.toSet(), records.map { it.configuration() }.toSet())
        assertTrue(records.none { it.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX })
        assertFailsWith<IllegalArgumentException> {
            SetDetailsPolicy.stamp(march, actual("new", 16.0), null, false, null)
        }
        for (unknown in listOf(null, "future-setting")) {
            val historical =
                actual("prior", 16.0)
                    .withDetails(
                        null,
                        false,
                        ExerciseConventions.Count.EACH_SIDE,
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                    )
                    .withConfiguration(unknown)
            assertEquals(unknown, historical.configuration())
            assertFalse(fact(march, historical).recordEligible)
            assertEquals(StrengthSetFacts.LoadBasis.AS_RECORDED, fact(march, historical).loadBasis)
            assertEquals(
                "Configuration not recorded",
                ExerciseConfigurations.historyLabel(march, unknown),
            )
        }
    }

    @Test
    fun singleArmAndBilateralRowsDistinguishSimultaneousLoadAndCompletedReps() {
        val single = "standing-single-arm-staggered-stance-dumbbell-row"
        val double = "standing-bilateral-staggered-stance-dumbbell-row"
        fun row(id: String) =
            fact(id, SetDetailsPolicy.stamp(id, actual("row", 27.0), null, false, null))
        assertEquals(20, row(single).completedRepetitions)
        assertEquals(10, row(double).completedRepetitions)
        assertEquals(540.0, row(single).externalLoadKg)
        assertEquals(540.0, row(double).externalLoadKg)
        assertEquals(1, StrengthSetFacts.implementsPerRepetition(single, null))
        assertEquals(2, StrengthSetFacts.implementsPerRepetition(double, null))
    }

    @Test
    fun mobilityDoesNotContributeWorkingSetsVolumeRecordsOrRecovery() {
        val ids = MobilityCatalogue025.ids()
        assertEquals(49, ids.size)
        for (id in ids) {
            assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(id), id)
            assertTrue(ExerciseCatalog.excludedFromAutomaticGeneration(id), id)
            val exercise = ExerciseCatalog.definition(id)!!.exercise()
            val set =
                if (exercise.measurement().usesDuration())
                    StrengthSession.SetEntry("hold", 0, 0.0, null, false, 15, null)
                else actual("reps", 0.0)
            val fact = fact(id, set)
            assertFalse(fact.working || fact.recordEligible || fact.strength, id)
            assertNull(fact.externalLoadKg, id)
            assertEquals(RecoveryDemand.NONE, TrainingClassification.find(id)?.demand(), id)
        }
    }

    private fun actual(id: String, load: Double) =
        StrengthSession.SetEntry(id, 10, load, null, false)

    private fun session(id: String, sets: List<StrengthSession.SetEntry>) =
        StrengthSession(
            "session",
            now,
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            null,
            listOf(StrengthSession.ExerciseSets(ExerciseCatalog.definition(id)!!.exercise(), sets)),
        )

    private fun fact(id: String, set: StrengthSession.SetEntry) =
        StrengthSetFacts.facts(session(id, listOf(set))).single()
}
