package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.GymExecution.*
import org.racedaydreams.domain.time.*

/** 0.28 UX26-032: saved sets can be corrected or removed during a live workout. */
class LiveSetCorrection028Test {
    private val now = Instants.ofEpochSecond(1793102400)
    private val bench = ExerciseCatalog.definition("bench-press")!!.exercise()
    private val plank = ExerciseCatalog.definition("plank")!!.exercise()

    private fun tick(millis: Long) = Tick("boot", millis, now)

    private fun set(
        id: String,
        reps: Int = 6,
        kg: Double = 80.0,
        warmUp: Boolean = false,
        drop: Boolean = false,
    ) = StrengthSession.SetEntry(id, reps, kg, 7.0, warmUp).withDetails(null, drop, null, null)

    private fun start(): GymExecutionEngine {
        val target =
            GymWorkoutDefinition.Target(
                3,
                4,
                6,
                null,
                null,
                GymWorkoutDefinition.EffortRange(GymWorkoutDefinition.EffortScale.RPE, 6.0, 8.0),
                120,
                null,
            )
        val timed = GymWorkoutDefinition.Target(2, null, null, 30, null, null, 60, null)
        return GymExecutionEngine.start(
            "e",
            Origin.CUSTOM,
            GymWorkoutDefinition(
                "w",
                1,
                now,
                "Upper",
                listOf(
                    GymWorkoutDefinition.Slot("a", bench, target, null),
                    GymWorkoutDefinition.Slot("b", plank, timed, null),
                ),
            ),
            null,
            Offsets.ofTotalSeconds(0),
            tick(0),
        )
    }

    @Test
    fun correctionReplacesTheSetWithoutDuplicatingIt() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.saveSet("a", set("s2"), tick(2000))
        val edited =
            engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 5, kg = 75.0)), tick(3000))
        assertEquals(listOf("s1", "s2"), edited.actualSets().map { it.actual().id() })
        assertEquals(75.0, edited.actualSets()[0].actual().kilograms())
        assertEquals(EventType.SET_EDITED, edited.events().last().type())
        val done = engine.finish(tick(4000), null, null, true)
        val sets = done.completedSession()!!.exercises().single().sets()
        assertEquals(2, sets.size)
        assertEquals(75.0, sets[0].kilograms())
    }

    @Test
    fun timedAndWarmUpSetsCanBeCorrectedAndRemoved() {
        val engine = start()
        engine.saveSet("a", set("w", reps = 8, kg = 40.0, warmUp = true), tick(500))
        engine.saveSet(
            "b",
            StrengthSession.SetEntry("t", 0, 0.0, null, false, 30L, null, null),
            tick(1000),
        )
        val corrected =
            engine.editSet(
                GymExecutionSet(
                    "b",
                    plank,
                    StrengthSession.SetEntry("t", 0, 0.0, null, false, 45L, null, null),
                ),
                tick(1500),
            )
        assertEquals(
            45L,
            corrected.actualSets().single { it.actual().id() == "t" }.actual().durationSeconds(),
        )
        assertEquals(listOf("w"), engine.removeSet("w", tick(2000)))
        assertEquals(listOf("t"), engine.snapshot().actualSets().map { it.actual().id() })
    }

    @Test
    fun removingAWorkingSetRemovesItsDropStagesAndNothingElse() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.saveSet("a", set("d1", reps = 8, kg = 60.0, drop = true), tick(1100))
        engine.saveSet("a", set("d2", reps = 8, kg = 40.0, drop = true), tick(1200))
        engine.saveSet("a", set("s2"), tick(2000))
        assertEquals(listOf("s1", "d1", "d2"), engine.removeSet("s1", tick(3000)))
        val left = engine.snapshot()
        assertEquals(listOf("s2"), left.actualSets().map { it.actual().id() })
        assertEquals(1, engine.workingSets("a"))
        // Removing one drop stage leaves its working set.
        engine.saveSet("a", set("d3", reps = 8, kg = 60.0, drop = true), tick(3100))
        assertEquals(listOf("d3"), engine.removeSet("d3", tick(3200)))
        assertEquals(listOf("s2"), engine.snapshot().actualSets().map { it.actual().id() })
    }

    @Test
    fun removedIdentitiesCannotReturnAndHistoryStaysValid() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.removeSet("s1", tick(2000))
        assertFailsWith<IllegalArgumentException> { engine.saveSet("a", set("s1"), tick(3000)) }
        // The snapshot revalidates on reconstruction (what recovery and storage do).
        val snapshot = engine.snapshot()
        val recovered = GymExecutionEngine.recover(snapshot, tick(4000)).snapshot()
        assertTrue(recovered.actualSets().isEmpty())
        assertTrue(recovered.events().any { it.type() == EventType.SET_REMOVED })
        assertFalse(recovered.hasUnfinishedTargets().not())
    }

    @Test
    fun finishedWorkoutsCannotBeCorrectedHere() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.finish(tick(2000), null, null, true)
        assertFails { engine.removeSet("s1", tick(3000)) }
        assertFails { engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 4)), tick(3000)) }
    }

    @Test
    fun repeatedCorrectionsAndRemovalAfterCorrectionNeverDuplicate() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.saveSet("a", set("s2"), tick(2000))
        engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 5, kg = 75.0)), tick(3000))
        engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 6, kg = 77.5)), tick(3500))
        val twice =
            engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 6, kg = 78.0)), tick(3600))
        assertEquals(listOf("s1", "s2"), twice.actualSets().map { it.actual().id() })
        assertEquals(78.0, twice.actualSets()[0].actual().kilograms())
        engine.editSet(GymExecutionSet("a", bench, set("s2", reps = 4, kg = 90.0)), tick(3700))
        assertEquals(listOf("s2"), engine.removeSet("s2", tick(3800)))
        val done = engine.finish(tick(4000), null, null, true)
        val sets = done.completedSession()!!.exercises().single().sets()
        assertEquals(1, sets.size)
        // Volume counts only the corrected surviving set; the removed 90 kg set leaves no record.
        assertEquals(
            78.0 * 6,
            sets.filter { it.countsAsWorkingSet() }.sumOf { it.kilograms() * it.reps() },
        )
        val best =
            StrengthRecords.best(
                StrengthRecords.progression(
                    listOf(done.completedSession()!!),
                    Instants.ofEpochSecond(now.getEpochSecond() + 86400),
                )
            )
        // Records come only from the corrected 78 kg x 6 set: its load is the heaviest, and nothing
        // reflects the removed 90 kg x 4 set (load 90, volume 360).
        assertTrue(best.any { it.value() == 78.0 }, "corrected load is the best load")
        assertTrue(
            best.none { it.value() == 90.0 || it.value() == 360.0 },
            "removed set must not become a personal best",
        )
    }

    @Test
    fun correctionsSurviveInterruptionAndRecovery() {
        val engine = start()
        engine.saveSet("a", set("s1"), tick(1000))
        engine.saveSet("a", set("s2"), tick(2000))
        engine.editSet(GymExecutionSet("a", bench, set("s1", reps = 5, kg = 72.5)), tick(3000))
        engine.removeSet("s2", tick(3100))
        val saved = engine.snapshot()
        val recovered = GymExecutionEngine.recover(saved, Tick("boot-2", 10, now))
        val resumed = recovered.resume(Tick("boot-2", 20, now))
        assertEquals(listOf("s1"), resumed.actualSets().map { it.actual().id() })
        assertEquals(72.5, resumed.actualSets()[0].actual().kilograms())
        // The removed identity stays retired after recovery.
        assertFails { recovered.saveSet("a", set("s2"), Tick("boot-2", 30, now)) }
        recovered.saveSet("a", set("s3"), Tick("boot-2", 40, now))
        assertEquals(listOf("s1", "s3"), recovered.snapshot().actualSets().map { it.actual().id() })
    }
}

/** 0.28 UX26-033: one-weight exercises never read "each"; volume is unchanged. */
class SingleImplementWording028Test {
    @Test
    fun oneWeightExercisesDropEach() {
        val set =
            StrengthSession.SetEntry("s", 10, 10.0, null, false)
                .withDetails(null, false, null, ExerciseConventions.Load.EACH_IMPLEMENT)
        assertEquals("", SetDetailsPolicy.loadSuffix(set, "goblet-squat"))
        assertEquals(" each", SetDetailsPolicy.loadSuffix(set, "dumbbell-bench-press"))
        assertEquals(" each", SetDetailsPolicy.loadSuffix(set))
        assertEquals("single weight", SetDetailsPolicy.loadEntryQualifier("goblet-squat", ""))
    }
}
