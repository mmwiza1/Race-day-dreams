package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor.Action
import org.racedaydreams.domain.time.*

/** 0.28 PA26-027: equipment-aware increments, rep-first progression and accurate reasons. */
class Progression028Test {
    private val now = Instants.ofEpochSecond(1793188800, 0)

    private fun ex(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun p(id: String, sets: Int = 2) =
        GymProgramme.Prescription(id, sets, 8, 12, null, null, 6, 8, 90, "test")

    private fun session(
        n: Int,
        e: StrengthExercise,
        load: Double,
        reps: Int = 12,
        effort: Double? = 7.0,
        sets: Int = 2,
        seconds: Long? = null,
    ) =
        StrengthSession(
            "s$n",
            Instants.ofEpochSecond(now.getEpochSecond() - n * 3 * 86400L, 0),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    e,
                    (0 until sets).map {
                        StrengthSession.SetEntry(
                            "s$n-$it",
                            reps,
                            load,
                            effort,
                            false,
                            seconds,
                            null,
                            null,
                        )
                    },
                )
            ),
        )

    private fun review(
        id: String,
        load: Double,
        effort: Double? = 7.0,
        sessions: Int = 2,
        reps: Int = 12,
    ) =
        StrengthProgressionAdvisor.review(
            p(id),
            (1..sessions).map { session(it, ex(id), load, reps, effort) },
            now,
        )

    @Test
    fun lightDumbbellsBuildRepetitionsFirstInsteadOfStalling() {
        for (load in listOf(2.0, 5.0, 8.0, 9.5)) {
            val advice = review("dumbbell-curl", load)
            // Repetition progression keeps the load, so it is HOLD with the next step named.
            assertEquals(Action.HOLD, advice.action(), "$load")
            assertNull(advice.suggestedKilograms(), "$load")
            assertTrue("build repetitions first" in advice.reason()!!, "$load")
        }
    }

    @Test
    fun heavierDumbbellsAndBarbellsMoveByARealEquipmentStep() {
        assertEquals(22.0, review("dumbbell-curl", 20.0).suggestedKilograms())
        val bench = review("bench-press", 20.0)
        assertEquals(22.5, bench.suggestedKilograms())
        assertTrue("next realistic step is 22.5 kg" in bench.reason()!!)
        for (load in listOf(40.0, 60.0, 100.0)) assertEquals(
            load + 2.5,
            review("bench-press", load).suggestedKilograms(),
        )
    }

    @Test
    fun theOldPercentageRuleNoLongerRoundsBackToTheSameLoad() {
        for (load in listOf(2.0, 5.0, 8.0, 9.5, 10.0, 20.0)) {
            val advice = review("bench-press", load)
            advice.suggestedKilograms()?.let { assertTrue(it > load, "$load -> $it") }
        }
    }

    @Test
    fun missingEffortNeedsThreeSessionsAndIsNamed() {
        assertEquals(Action.HOLD, review("bench-press", 60.0, effort = null).action())
        val three = review("bench-press", 60.0, effort = null, sessions = 3)
        assertEquals(Action.CONSIDER_INCREASE, three.action())
        assertTrue("Effort was not recorded" in three.reason()!!)
    }

    @Test
    fun recordedEffortIsNeverDescribedAsMissing() {
        val notYet = review("bench-press", 60.0, reps = 10)
        assertEquals(Action.HOLD, notYet.action())
        assertFalse("missing effort" in notYet.reason()!!.lowercase())
        assertTrue("Effort was recorded" in notYet.reason()!!)
        val noEffort = review("bench-press", 60.0, effort = null, reps = 10, sessions = 3)
        assertTrue("missing effort" in noEffort.reason()!!.lowercase())
    }

    @Test
    fun failedRepsAndExcessiveEffortReduceNotIncrease() {
        assertEquals(Action.REDUCE_OR_SIMPLIFY, review("bench-press", 60.0, reps = 5).action())
        assertEquals(Action.REDUCE_OR_SIMPLIFY, review("bench-press", 60.0, effort = 9.5).action())
    }

    @Test
    fun interruptedSessionHolds() {
        val history =
            listOf(
                session(1, ex("bench-press"), 60.0, sets = 1),
                session(2, ex("bench-press"), 60.0),
            )
        assertEquals(
            Action.HOLD,
            StrengthProgressionAdvisor.review(p("bench-press"), history, now).action(),
        )
    }

    @Test
    fun bodyweightAndTimedWorkProgressWithoutInventedLoad() {
        val push = review("push-up", 0.0)
        assertEquals(Action.HOLD, push.action())
        assertNull(push.suggestedKilograms())
        assertTrue("harder variation" in push.reason()!!)
        val plank = ex("plank")
        val timed =
            StrengthProgressionAdvisor.review(
                GymProgramme.Prescription("plank", 2, 0, 0, 30, null, 6, 8, 60, "test"),
                listOf(
                    session(1, plank, 0.0, reps = 0, seconds = 30),
                    session(2, plank, 0.0, reps = 0, seconds = 30),
                ),
                now,
            )
        assertEquals(Action.HOLD, timed.action())
        assertNull(timed.suggestedKilograms())
    }

    @Test
    fun assistedMachineWorkUsesTheMachineStep() {
        val machine =
            ExerciseCatalog.definitions()
                .map { it.exercise() }
                .first {
                    it.measurement() == StrengthExercise.MeasurementProfile.LOAD_REPS &&
                        ExerciseMetadataCatalog.find(it.id())?.equipment()?.alternatives()?.all {
                            set ->
                            set.any { e -> e.group() == ExerciseMetadata.EquipmentGroup.MACHINES }
                        } == true
                }
        assertEquals(45.0, review(machine.id(), 40.0).suggestedKilograms())
    }
}
