package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor.Action
import org.racedaydreams.domain.time.*

/**
 * 0.28 owner review: a lifter at a light load (goblet squat 8 kg, next dumbbell 10 kg = +25 %) is
 * never stuck. Simulated week by week, following the advice each time.
 */
class LowLoadProgression028Test {
    private val start = Instants.ofEpochSecond(1793188800, 0)
    private val goblet = ExerciseCatalog.definition("goblet-squat")!!.exercise()
    private val prescription =
        GymProgramme.Prescription("goblet-squat", 3, 8, 12, null, null, 6, 8, 90, "test")

    private fun session(day: Int, kg: Double, reps: Int, effort: Double?) =
        StrengthSession(
            "d$day",
            Instants.ofEpochSecond(start.getEpochSecond() + day * 86400L, 0),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    goblet,
                    (0 until 3).map {
                        StrengthSession.SetEntry(
                            "d$day-$it",
                            reps,
                            kg,
                            effort,
                            false,
                            null,
                            null,
                            null,
                        )
                    },
                )
            ),
        )

    private fun review(history: List<StrengthSession>) =
        StrengthProgressionAdvisor.review(
            prescription,
            history.reversed(),
            Instants.ofEpochSecond(start.getEpochSecond() + (history.size * 3 + 1) * 86400L, 0),
        )

    /**
     * Follows the advice: reps rise by one a session at the same load; a trial resets to the range
     * bottom.
     */
    private fun simulate(
        effort: Double?,
        weeks: Int,
    ): List<Pair<Double, StrengthProgressionAdvisor.Advice>> {
        val history = mutableListOf<StrengthSession>()
        var kg = 8.0
        var reps = 12
        val out = mutableListOf<Pair<Double, StrengthProgressionAdvisor.Advice>>()
        repeat(weeks * 2) { i ->
            history += session(i * 3, kg, reps, effort)
            val advice = review(history)
            out += kg to advice
            if (advice.action() == Action.CONSIDER_INCREASE) {
                kg = advice.suggestedKilograms()!!
                reps = prescription.minimumReps()
            } else
                reps =
                    minOf(
                        reps + 1,
                        prescription.maximumReps() + StrengthProgressionAdvisor.REPETITION_BUFFER,
                    )
        }
        return out
    }

    @Test
    fun recordedEffortReachesTheNextDumbbellAfterTheRepetitionBuffer() {
        val steps = simulate(effort = 7.0, weeks = 6)
        // At 12 reps the jump is too large: build repetitions first, no load named.
        assertEquals(Action.HOLD, steps[1].second.action())
        assertTrue("build repetitions first" in steps[1].second.reason()!!)
        val trial = steps.first { it.second.action() == Action.CONSIDER_INCREASE }
        assertEquals(8.0, trial.first)
        assertEquals(10.0, trial.second.suggestedKilograms())
        assertTrue("aim for 8 repetitions" in trial.second.reason()!!)
        assertTrue("go back to 8 kg" in trial.second.reason()!!)
        // Never more than one equipment step at a time, and progress keeps going at 10 kg.
        steps
            .mapNotNull { it.second.suggestedKilograms()?.let { s -> s - it.first } }
            .forEach { assertEquals(2.0, it) }
        assertTrue(steps.any { it.first == 10.0 })
        assertTrue(steps.size - steps.indexOf(trial) > 1)
    }

    @Test
    fun withoutEffortTheTrialStillComesButNeedsThreeSessions() {
        val steps = simulate(effort = null, weeks = 8)
        val first = steps.indexOfFirst { it.second.action() == Action.CONSIDER_INCREASE }
        assertTrue(first > 0, "no progression pathway without recorded effort")
        assertTrue("Effort was not recorded" in steps[first].second.reason()!!)
        assertEquals(10.0, steps[first].second.suggestedKilograms())
    }

    @Test
    fun hardSetsAtTheBufferNeverTriggerTheTrial() {
        val history = (0 until 4).map { session(it * 3, 8.0, 14, 8.5) }
        val advice = review(history)
        assertNotEquals(Action.CONSIDER_INCREASE, advice.action())
        assertNull(advice.suggestedKilograms())
    }

    @Test
    fun repetitionsAtTheTopButNotTheBufferStillHold() {
        val advice = review(listOf(session(0, 8.0, 13, 7.0), session(3, 8.0, 13, 7.0)))
        assertEquals(Action.HOLD, advice.action())
        assertTrue("aim for 14 repetitions" in advice.reason()!!)
    }
}
