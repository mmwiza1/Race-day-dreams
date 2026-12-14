package org.racedaydreams.domain.coaching025

import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConfigurations
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthSetFacts
import org.racedaydreams.domain.strength.StrengthVolume

/**
 * 0.25 Part 8C / 8F.1 regression tests: personal-best and volume correctness and the shared
 * analytics foundation. Each test names the finding or decision it protects.
 */
class Analytics025Test {
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val total = ExerciseConventions.Load.TOTAL
    private val later: Instant = start.plusDays(60).atStartOfDay().toInstant(Fixtures025.utc)

    @AfterTest fun reset() = ExerciseConfigurations.resetForTest()

    private fun facts(vararg sessions: StrengthSession) =
        sessions.flatMap { StrengthSetFacts.facts(it) }

    private fun records(vararg sessions: StrengthSession) =
        StrengthRecords.progression(sessions.toList(), later)

    private fun heaviest(points: List<StrengthRecords.Point>) =
        points.filter { it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }

    @Test
    fun twoDumbbellsAreTheirCombinedLoadAndOneArmIsNotDoubled() {
        val pair =
            session(
                "pair",
                start,
                null,
                exercise("dumbbell-bench-press") to listOf(set("p", 10, 27.0, load = each)),
            )
        val single =
            session(
                "single",
                start,
                null,
                exercise("dumbbell-row") to
                    listOf(
                        set("s", 10, 27.0, load = each, count = ExerciseConventions.Count.EACH_SIDE)
                    ),
            )
        assertEquals(27.0 * 2 * 10, facts(pair).single().externalLoadKg)
        // One 27 kg dumbbell, 10 repetitions on each side: 27 kg is moved 20 times, never 54 kg.
        assertEquals(27.0 * 20, facts(single).single().externalLoadKg)
        // The personal best stays the per-dumbbell weight the user entered.
        assertEquals(27.0, heaviest(records(pair)).single().value())
        val week = StrengthVolume.weekly(listOf(pair, single), start, 1, later).single()
        val byId = week.exercises().associateBy { it.exercise()!!.id() }
        assertEquals(540.0, byId.getValue("dumbbell-bench-press").comparableExternalLoadKg())
        assertEquals(540.0, byId.getValue("dumbbell-row").comparableExternalLoadKg())
        // The descriptive recorded-weight figure keeps its 0.24 meaning.
        assertEquals(270.0, byId.getValue("dumbbell-bench-press").loadRepetitions())
    }

    @Test
    fun barbellAndDumbbellSetsOfOneExerciseKeepSeparateHistories() {
        // F24-32: split squats can be done with a barbell (whole load) or dumbbells (per weight).
        val barbell =
            session(
                "bar",
                start,
                null,
                exercise("split-squat") to listOf(set("b", 8, 40.0, load = total)),
            )
        val dumbbell =
            session(
                "db",
                start.plusDays(7),
                null,
                exercise("split-squat") to listOf(set("d", 8, 24.0, load = each)),
            )
        val points = heaviest(records(barbell, dumbbell))
        assertEquals(2, points.size)
        assertNotEquals(points[0].key(), points[1].key())
        // A lighter per-dumbbell set is its own first record, not a regression and not a PB.
        assertTrue(StrengthRecords.improvements(records(barbell, dumbbell)).isEmpty())
        val labels = StrengthAnalytics.progression(listOf(barbell, dumbbell)).map { it.category() }
        assertTrue("Load" in labels)
        assertTrue("Load (each weight)" in labels)
    }

    @Test
    fun unknownPre024PairWeightsStayAsRecordedAndOutOfKnownVolume() {
        val old =
            session(
                "old",
                start,
                null,
                exercise("dumbbell-bench-press") to listOf(set("o", 8, 30.0)),
            )
        val fact = facts(old).single()
        assertEquals(StrengthSetFacts.LoadBasis.AS_RECORDED, fact.loadBasis)
        assertEquals(
            StrengthSetFacts.LoadBasis.AS_RECORDED,
            heaviest(records(old)).single().key()!!.loadBasis(),
        )
        assertTrue(
            records(old).none { it.key()!!.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX }
        )
        val row = StrengthVolume.weekly(listOf(old), start, 1, later).single().exercises().single()
        assertNull(row.comparableExternalLoadKg())
        assertEquals(240.0, row.asRecordedLoadRepetitions())
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(old), later)
        assertEquals(
            StrengthAnalyticsEngine.Availability.UNAVAILABLE,
            snapshot.comparableVolumeKg().availability(),
        )
        assertEquals(240.0, snapshot.asRecordedVolumeKg().value)
        // A barbell exercise has only one possible meaning, so its old sets stay whole loads.
        val bench =
            session("bench", start, null, exercise("bench-press") to listOf(set("b", 5, 80.0)))
        assertEquals(StrengthSetFacts.LoadBasis.TOTAL, facts(bench).single().loadBasis)
        assertEquals(400.0, facts(bench).single().externalLoadKg)
    }

    @Test
    fun machineSettingsAndUnloadedWeightedSetsAreNeverKilogramRecords() {
        // F25-04: a lat pulldown logged with only a pin setting must not become a 0 kg PB.
        val setting =
            session(
                "pin",
                start,
                null,
                exercise("lat-pulldown") to listOf(set("pin", 10, 0.0, setting = "Pin 7")),
            )
        assertTrue(records(setting).isEmpty())
        assertNull(facts(setting).single().externalLoadKg)
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(setting), later)
        assertEquals("Pin 7", snapshot.settingHistory("lat-pulldown").single().setting)
        assertEquals(1, snapshot.workingSets())
        assertEquals(
            StrengthAnalyticsEngine.Availability.UNAVAILABLE,
            snapshot.comparableVolumeKg().availability(),
        )
    }

    @Test
    fun mobilityWorkIsHistoryNotStrength() {
        val stretch = Fixtures025.timed("standing-quad-stretch", 2, 45)
        assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics("standing-quad-stretch"))
        val mobility = session("mob", start, null, stretch)
        assertTrue(records(mobility).isEmpty())
        assertTrue(StrengthAnalytics.progression(listOf(mobility)).isEmpty())
        assertEquals(
            0,
            StrengthVolume.weekly(listOf(mobility), start, 1, later).single().workingSets(),
        )
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(mobility), later)
        assertEquals(0, snapshot.completedWorkouts())
        assertTrue(snapshot.directRegionSets().isEmpty())
    }

    @Test
    fun validDropStagesMayHoldRecordsButAreNotExtraWorkingSets() {
        val valid =
            session(
                "drop",
                start,
                null,
                exercise("bench-press") to
                    listOf(
                        set("top", 8, 80.0, load = total),
                        set("stage", 12, 60.0, load = total, drop = true),
                    ),
            )
        val stage = facts(valid)[1]
        assertTrue(stage.dropStage)
        assertTrue(stage.recordEligible)
        assertFalse(stage.working)
        val points = records(valid)
        // 12 repetitions at 60 kg is a genuine repetition record at that load...
        assertTrue(
            points.any {
                it.key()!!.kind() == StrengthRecords.Kind.REPETITIONS_AT_LOAD &&
                    it.key()!!.load() == 60.0 &&
                    it.value() == 12.0
            }
        )
        // ...but the stage gives no estimated 1RM and never merges the 8 + 12 repetitions.
        assertTrue(
            points.none {
                it.actual()!!.id() == "stage" &&
                    it.key()!!.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX
            }
        )
        assertTrue(points.none { it.value() == 20.0 })
        val week = StrengthVolume.weekly(listOf(valid), start, 1, later).single()
        assertEquals(1, week.workingSets())
        assertEquals(1, week.dropStages())
        assertEquals(80.0 * 8 + 60.0 * 12, week.exercises().single().comparableExternalLoadKg())
    }

    @Test
    fun ambiguousDropStagesAreNotComparableRecords() {
        fun stageEligible(vararg sets: StrengthSession.SetEntry) =
            facts(session("x", start, null, exercise("bench-press") to sets.toList()))
                .last()
                .recordEligible
        // Not lighter than the set before it.
        assertFalse(
            stageEligible(
                set("a", 8, 60.0, load = total),
                set("b", 8, 70.0, load = total, drop = true),
            )
        )
        // First set of the exercise: nothing to continue.
        assertFalse(stageEligible(set("b", 8, 60.0, load = total, drop = true)))
        // Unknown load meaning on a pair-of-dumbbells exercise.
        val unknown =
            facts(
                    session(
                        "u",
                        start,
                        null,
                        exercise("dumbbell-bench-press") to
                            listOf(set("a", 8, 30.0), set("b", 12, 20.0, drop = true)),
                    )
                )
                .last()
        assertFalse(unknown.recordEligible)
    }

    @Test
    fun perSideRepetitionsCountBothSidesWithoutDoubleCountingRecords() {
        val lunge =
            session(
                "lunge",
                start,
                null,
                exercise("split-squat") to
                    listOf(
                        set("l", 8, 20.0, load = each, count = ExerciseConventions.Count.EACH_SIDE)
                    ),
            )
        val fact = facts(lunge).single()
        assertEquals(16, fact.completedRepetitions)
        assertEquals(20.0 * 2 * 16, fact.externalLoadKg)
        // The repetition record keeps the number entered, with its count basis in the key.
        val reps =
            records(lunge).first { it.key()!!.kind() == StrengthRecords.Kind.REPETITIONS_AT_LOAD }
        assertEquals(8.0, reps.value())
        assertEquals(ExerciseConventions.Count.EACH_SIDE, reps.key()!!.countBasis())
        // A pre-0.24 per-side set has an unknown count meaning and adds no known volume.
        val old = session("old", start, null, exercise("split-squat") to listOf(set("o", 8, 20.0)))
        assertNull(facts(old).single().completedRepetitions)
        assertTrue(
            records(old)
                .first { it.key()!!.kind() == StrengthRecords.Kind.REPETITIONS_AT_LOAD }
                .key()!!
                .countUnknown()
        )
    }

    @Test
    fun configurationsKeepSeparateHistoriesWithinOneExercise() {
        // Part 8E.3 will declare the Overhead March configurations; a test table stands in.
        ExerciseConfigurations.overrideForTest(
            mapOf(
                "farmers-carry" to
                    listOf(
                        ExerciseConfigurations.Configuration(
                            "single-dumbbell",
                            "Single dumbbell",
                            each,
                            1,
                        ),
                        ExerciseConfigurations.Configuration(
                            "double-dumbbell",
                            "Double dumbbell",
                            each,
                            2,
                        ),
                    )
            )
        )
        val carry = exercise("farmers-carry")
        fun carried(id: String, config: String, kg: Double) =
            session(
                id,
                start,
                null,
                carry to
                    listOf(
                        StrengthSession.SetEntry("$id-s", 0, kg, null, false, null, 40.0)
                            .withConfiguration(config)
                    ),
            )
        val one = carried("one", "single-dumbbell", 32.0)
        val two = carried("two", "double-dumbbell", 24.0)
        val points = records(one, two)
        assertEquals(
            setOf("single-dumbbell", "double-dumbbell"),
            points.map { it.key()!!.configuration() }.toSet(),
        )
        assertTrue(StrengthRecords.improvements(points).isEmpty())
        assertTrue(
            StrengthAnalytics.progression(listOf(one, two)).any {
                it.category()!!.contains("Single dumbbell")
            }
        )
    }

    @Test
    fun directMuscleSetsCountInFullAndAreNeverSummedIntoTotals() {
        // Decision 3.5: three squat sets are three direct sets for glutes and for quadriceps.
        val squat =
            session("sq", start, null, Fixtures025.sets("back-squat", 3, 5, 100.0, load = total))
        val week = StrengthVolume.weekly(listOf(squat), start, 1, later).single()
        assertEquals(3, week.workingSets())
        assertEquals(3, week.directRegionSets()[MuscleRegion.QUADRICEPS])
        assertEquals(3, week.directRegionSets()[MuscleRegion.GLUTE_MAX])
        assertTrue(week.directRegionSets().values.sum() > week.workingSets())
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(squat), later)
        assertEquals(week.directRegionSets(), snapshot.directRegionSets())
        assertTrue(
            snapshot.indirectRegionSets().keys.none { it in snapshot.directRegionSets().keys }
        )
        assertEquals(3, snapshot.workingSets())
        // Legacy shares still sum to the set total for the existing screen.
        assertEquals(3.0, week.primarySetShares().values.filterNotNull().sum(), 1e-9)
    }

    @Test
    fun todayAndDashboardCountTheSamePersonalBests() {
        // F25-05: a first performance is a starting record on every screen.
        val first =
            session(
                "a",
                start,
                null,
                exercise("bench-press") to listOf(set("a", 5, 80.0, load = total)),
            )
        val better =
            session(
                "b",
                start.plusDays(7),
                null,
                exercise("bench-press") to listOf(set("b", 5, 85.0, load = total)),
            )
        val asOf = start.plusDays(8).atStartOfDay().toInstant(Fixtures025.utc)
        val today = start.plusDays(8)
        val onlyFirst = StrengthTodaySummary.from(null, listOf(first), emptyList(), today, asOf)
        assertEquals(0, onlyFirst.recentPbExercises())
        val improved =
            StrengthTodaySummary.from(null, listOf(first, better), emptyList(), today, asOf)
        assertEquals(1, improved.recentPbExercises())
        val dashboard =
            DashboardAnalytics.strength(
                listOf(first, better),
                today,
                asOf,
                DashboardAnalytics.Period.FOUR_WEEKS,
            )
        assertEquals(1, dashboard.recordImprovements)
    }

    @Test
    fun editsAndDeletionsRecalculateFromTheRemainingWorkouts() {
        val first =
            session(
                "a",
                start,
                null,
                exercise("bench-press") to listOf(set("a", 5, 80.0, load = total)),
            )
        val second =
            session(
                "b",
                start.plusDays(7),
                null,
                exercise("bench-press") to listOf(set("b", 5, 90.0, load = total)),
            )
        assertEquals(
            90.0,
            StrengthRecords.best(records(first, second))
                .first { it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }
                .value(),
        )
        // Deleting the heavier workout removes its record; nothing is cached between calls.
        assertEquals(
            80.0,
            StrengthRecords.best(records(first))
                .first { it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }
                .value(),
        )
        // Editing it to a lighter weight makes the earlier workout the best again.
        val edited =
            session(
                "b",
                start.plusDays(7),
                null,
                exercise("bench-press") to listOf(set("b", 5, 70.0, load = total)),
            )
        assertEquals(
            "a",
            StrengthRecords.best(records(first, edited))
                .first { it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }
                .workoutId(),
        )
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(first, edited), later)
        assertEquals(80.0 * 5 + 70.0 * 5, snapshot.comparableVolumeKg().value)
    }

    @Test
    fun foundationReportsBalanceFrequencyAndUnavailableData() {
        val week =
            session(
                "w",
                start,
                null,
                Fixtures025.sets("bench-press", 3, 5, 80.0, load = total),
                Fixtures025.sets("pull-up", 3, 8, 0.0),
                Fixtures025.sets("back-squat", 2, 5, 100.0, load = total),
            )
        val snapshot = StrengthAnalyticsEngine.snapshot(listOf(week), later)
        assertEquals(1, snapshot.completedWorkouts())
        assertEquals(8, snapshot.workingSets())
        assertEquals(StrengthAnalyticsEngine.Balance(3, 3), snapshot.pushPull())
        assertEquals(1, snapshot.frequency(9, Fixtures025.utc).sumOf { it.second })
        assertEquals(1, snapshot.exerciseFrequency()["bench-press"])
        assertEquals(60L, snapshot.durationTrend().single().durationMinutes)
        val relative = snapshot.bodyweightRelative("back-squat")
        assertEquals(StrengthAnalyticsEngine.Availability.UNAVAILABLE, relative.availability())
        val withMass =
            StrengthAnalyticsEngine.snapshot(
                listOf(week),
                later,
                listOf(StrengthAnalyticsEngine.BodyMass(start.minusDays(3), 80.0)),
            )
        assertEquals(1.25, withMass.bodyweightRelative("back-squat").value!!, 1e-9)
        // No unilateral exercise: a real zero share, not unavailable.
        assertEquals(0.0, snapshot.unilateralShare().value)
        assertEquals(
            StrengthAnalyticsEngine.Availability.UNAVAILABLE,
            StrengthAnalyticsEngine.snapshot(emptyList(), later).unilateralShare().availability(),
        )
        assertTrue(snapshot.estimatedOneRepMax("bench-press").isNotEmpty())
        assertTrue(
            StrengthAnalyticsEngine.snapshot(emptyList(), later).comparableVolumeKg().value == null
        )
    }
}
