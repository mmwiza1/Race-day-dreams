package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.*

/** 0.24 Part 7D: set details, equipment-dependent load basis, rope option and row label. */
class SetDetailsPolicyTest {
    private val at = Instants.ofEpochSecond(1794218400)

    private fun set(kg: Double = 20.0, reps: Int = 8, warm: Boolean = false) =
        StrengthSession.SetEntry("s", reps, kg, null, warm)

    @Test
    fun newSetsAreStampedWithTheirConventionsAndCustomExercisesAreNot() {
        val curl = SetDetailsPolicy.stamp("dumbbell-curl", set(), null, false, null)
        assertEquals(ExerciseConventions.Load.EACH_IMPLEMENT, curl.loadBasis())
        assertEquals(ExerciseConventions.Count.STANDARD, curl.countBasis())
        val bench = SetDetailsPolicy.stamp("bench-press", set(80.0), null, false, null)
        assertEquals(ExerciseConventions.Load.TOTAL, bench.loadBasis())
        val custom = SetDetailsPolicy.stamp("custom-thing", set(), "Blue", false, null)
        assertNull(custom.loadBasis())
        assertNull(custom.countBasis())
        assertEquals("Blue", custom.setting())
        val unloaded = SetDetailsPolicy.stamp("dumbbell-curl", set(0.0), null, false, null)
        assertNull(unloaded.loadBasis())
    }

    @Test
    fun mixedEquipmentExercisesTakeThePerSetChoiceSoBarbellWeightIsNeverPerDumbbell() {
        assertTrue(SetDetailsPolicy.loadBasisChoice("split-squat"))
        assertTrue(SetDetailsPolicy.loadBasisChoice("chest-supported-row"))
        assertFalse(SetDetailsPolicy.loadBasisChoice("bench-press"))
        assertFalse(SetDetailsPolicy.loadBasisChoice("dumbbell-curl"))
        val barbell =
            SetDetailsPolicy.stamp(
                "split-squat",
                set(60.0),
                null,
                false,
                ExerciseConventions.Load.TOTAL,
            )
        assertEquals(ExerciseConventions.Load.TOTAL, barbell.loadBasis())
        assertEquals(" total", SetDetailsPolicy.loadSuffix(barbell))
        // Without a choice the catalogue default applies, but only to new sets.
        assertEquals(
            ExerciseConventions.Load.EACH_IMPLEMENT,
            SetDetailsPolicy.stamp("split-squat", set(), null, false, null).loadBasis(),
        )
    }

    @Test
    fun loadBasisDoesNotRescalePbEvidenceOrRelabelHistoricalSets() {
        val id = "split-squat"
        val exercise = ExerciseCatalog.definition(id)!!.exercise()
        val each = ExerciseConventions.Load.EACH_IMPLEMENT
        val total = ExerciseConventions.Load.TOTAL
        fun evidence(entry: StrengthSession.SetEntry): List<Pair<StrengthRecords.Key?, Double>> {
            val session =
                StrengthSession(
                    "load-basis",
                    at,
                    Offsets.ofTotalSeconds(0),
                    Durations.ofMinutes(30),
                    null,
                    null,
                    listOf(StrengthSession.ExerciseSets(exercise, listOf(entry))),
                )
            return StrengthRecords.progression(
                    listOf(session),
                    Instants.ofEpochSecond(at.getEpochSecond() + 60),
                )
                .map { it.key() to it.value() }
        }

        for (kg in listOf(20.0, 40.0)) {
            val historical = set(kg)
            val eachSet = SetDetailsPolicy.stamp(id, historical, null, false, each)
            val totalSet = SetDetailsPolicy.stamp(id, historical, null, false, total)
            assertEquals(kg, eachSet.kilograms())
            assertEquals(kg, totalSet.kilograms())
            assertEquals(each, eachSet.loadBasis())
            assertEquals(total, totalSet.loadBasis())
            assertNull(historical.loadBasis())
            // Values are never rescaled: the recorded number stays the record value. Only sets
            // with a known load meaning gain an estimated 1RM.
            fun measured(entry: StrengthSession.SetEntry) =
                evidence(entry)
                    .filter { it.first!!.kind() != StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX }
                    .map { it.second }
            assertEquals(measured(historical), measured(eachSet))
            assertEquals(measured(historical), measured(totalSet))
            assertTrue(
                evidence(historical).none {
                    it.first!!.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX
                }
            )
            // 0.25 Part 8C (F24-32): a mixed-equipment exercise keeps separate histories for a
            // whole load, a per-dumbbell load and an older set whose meaning is unknown.
            val headline = { entry: StrengthSession.SetEntry ->
                evidence(entry)
                    .first { it.first!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }
                    .first!!
            }
            assertEquals(StrengthSetFacts.LoadBasis.AS_RECORDED, headline(historical).loadBasis())
            assertEquals(StrengthSetFacts.LoadBasis.EACH_IMPLEMENT, headline(eachSet).loadBasis())
            assertNull(headline(totalSet).loadBasis())
        }
        assertNotEquals(evidence(set(20.0)), evidence(set(40.0)))
    }

    @Test
    fun olderSetsShowExactlyAsRecorded() {
        val legacy = set()
        assertEquals("", SetDetailsPolicy.loadSuffix(legacy))
        assertEquals("", SetDetailsPolicy.countSuffix(legacy))
        assertNull(SetDetailsPolicy.extras(legacy))
    }

    @Test
    fun dropSetsAndSettingsNeverChangeLoadRecordsOrVolume() {
        val machine = ExerciseCatalog.definition("lat-pulldown")!!.exercise()
        val plain = set(50.0, 10)
        val drop =
            SetDetailsPolicy.stamp(
                "lat-pulldown",
                StrengthSession.SetEntry("d", 8, 40.0, null, false),
                "Pin 7",
                true,
                null,
            )
        assertTrue(drop.dropSet())
        assertEquals("Drop set · Pin 7", SetDetailsPolicy.extras(drop))
        fun session(vararg sets: StrengthSession.SetEntry) =
            StrengthSession(
                "w",
                at,
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(30),
                null,
                null,
                listOf(StrengthSession.ExerciseSets(machine, sets.toList())),
            )
        val undetailed = StrengthSession.SetEntry("d", 8, 40.0, null, false)
        val later = Instants.ofEpochSecond(at.getEpochSecond() + 86400)
        assertEquals(
            StrengthRecords.progression(listOf(session(plain, undetailed)), later).map {
                it.key() to it.value()
            },
            StrengthRecords.progression(listOf(session(plain, drop)), later).map {
                it.key() to it.value()
            },
        )
        val day = CalendarDates.atOffset(at, Offsets.ofTotalSeconds(0))
        // 0.25 Part 8C (decision 3.1): a drop stage is completed work but not an extra working
        // set. Repetitions and load are still counted.
        val straight =
            StrengthVolume.weekly(listOf(session(plain, undetailed)), day, 1, later).single()
        val dropped = StrengthVolume.weekly(listOf(session(plain, drop)), day, 1, later).single()
        assertEquals(2, straight.workingSets())
        assertEquals(1, dropped.workingSets())
        assertEquals(1, dropped.dropStages())
        assertEquals(
            straight.exercises().single().repetitions(),
            dropped.exercises().single().repetitions(),
        )
        assertEquals(
            straight.exercises().single().comparableExternalLoadKg(),
            dropped.exercises().single().comparableExternalLoadKg(),
        )
        // A warm-up is never a drop set, and settings apply only where they make sense.
        assertFalse(
            SetDetailsPolicy.stamp("lat-pulldown", set(warm = true), null, true, null).dropSet()
        )
        assertNull(SetDetailsPolicy.stamp("bench-press", set(), "Pin 3", false, null).setting())
        assertTrue(SetDetailsPolicy.settingApplies("counterbalance-pistol-squat"))
        assertTrue(
            SetDetailsPolicy.settingLabel("counterbalance-pistol-squat").contains("not counted")
        )
    }

    @Test
    fun countLabelsNameTheRuleAndRopePullsAreTotals() {
        assertEquals("Reps/side", SetDetailsPolicy.countHeading("dead-bug"))
        assertEquals("Reps", SetDetailsPolicy.countHeading("bench-press"))
        val rope = CatalogueAdditions024.ids().first { SetDetailsPolicy.countsPulls(it) }
        assertEquals("Pulls", SetDetailsPolicy.countHeading(rope))
    }

    @Test
    fun ropeMachineIsOfferedOnlyWhenChosenExplicitly() {
        val rope = ExerciseMetadata.Equipment.ENDLESS_ROPE_MACHINE
        assertFalse(rope in GymNowWorkouts.capabilities(setOf("full gym")))
        assertFalse(rope in GymNowWorkouts.capabilities(setOf("machines")))
        assertTrue(rope in GymNowWorkouts.capabilities(setOf("endless rope machine")))
        assertTrue(rope in GymNowWorkouts.capabilities(setOf("full gym", "endless rope machine")))
        assertTrue(
            ExerciseMetadata.Equipment.BARBELL in
                GymNowWorkouts.capabilities(setOf("full gym", "endless rope machine"))
        )
    }

    @Test
    fun chestSupportedRowMatchesItsGuideAndArtwork() {
        assertEquals("dumbbells", ExerciseCatalog.definition("chest-supported-row")!!.equipment())
        val options =
            ExerciseMetadataCatalog.find("chest-supported-row")!!.equipment().alternatives()
        assertTrue(options.any { ExerciseMetadata.Equipment.DUMBBELLS in it })
        assertTrue(options.any { ExerciseMetadata.Equipment.BARBELL in it })
    }
}
