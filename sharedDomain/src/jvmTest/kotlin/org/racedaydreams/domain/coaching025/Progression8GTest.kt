package org.racedaydreams.domain.coaching025

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor.Action
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthTargetProgression

/** 0.25 Part 8G.1 (F25-23): one progression policy for programmes and saved workout targets. */
class Progression8GTest {
    private val asOf: Instant = start.plusDays(20).atTime(23, 0).toInstant(utc)
    private val prescription =
        GymProgramme.Prescription("bench-press", 3, 6, 8, null, null, 6, 8, 120, "test")
    private val target =
        GymWorkoutDefinition.Target(
            3,
            6,
            8,
            null,
            null,
            GymWorkoutDefinition.EffortRange(GymWorkoutDefinition.EffortScale.RPE, 6.0, 8.0),
            120,
            null,
        )
    private val slot = GymWorkoutDefinition.Slot("s", exercise("bench-press"), target, null)

    private fun workout(
        id: String,
        day: LocalDate,
        reps: Int = 8,
        kg: Double = 60.0,
        rpe: Double? = null,
        configuration: String? = null,
        extra: List<StrengthSession.SetEntry> = emptyList(),
    ) =
        session(
            id,
            day,
            null,
            exercise("bench-press") to
                (1..3).map { set("$id-$it", reps, kg, rpe).withConfiguration(configuration) } +
                    extra,
        )

    private fun both(history: List<StrengthSession>): Pair<Action, Action> =
        StrengthProgressionAdvisor.review(prescription, history, asOf).action()!! to
            StrengthTargetProgression.review(slot, history, asOf).action()

    @Test
    fun oneSuccessfulWorkoutNeverSuggestsAnIncrease() {
        val result = both(listOf(workout("a", start.plusDays(18), rpe = 7.0)))
        assertEquals(Action.HOLD to Action.HOLD, result)
    }

    @Test
    fun missingEffortIsNotTreatedAsLowEffort() {
        val two = listOf(workout("a", start.plusDays(14)), workout("b", start.plusDays(18)))
        assertEquals(Action.HOLD to Action.HOLD, both(two))
        val three = two + workout("c", start.plusDays(10))
        val (programme, saved) = both(three)
        assertEquals(Action.CONSIDER_INCREASE, programme)
        assertEquals(Action.CONSIDER_INCREASE, saved)
        val advice = StrengthTargetProgression.review(slot, three, asOf)
        assertTrue("Effort was not recorded" in advice.reason(), advice.reason())
        assertNotNull(advice.proposedTarget())
    }

    @Test
    fun recordedEffortNeedsTwoSessionsAndBothPoliciesAgree() {
        val history =
            listOf(
                workout("a", start.plusDays(14), rpe = 7.0),
                workout("b", start.plusDays(18), rpe = 7.5),
            )
        assertEquals(Action.CONSIDER_INCREASE to Action.CONSIDER_INCREASE, both(history))
        val hard =
            listOf(
                workout("a", start.plusDays(14), rpe = 7.0),
                workout("b", start.plusDays(18), rpe = 9.5),
            )
        assertEquals(Action.REDUCE_OR_SIMPLIFY to Action.REDUCE_OR_SIMPLIFY, both(hard))
    }

    @Test
    fun dropStagesAndSettingsAreNotProgressionEvidence() {
        val drop = listOf(set("d", 12, 40.0, 7.0, drop = true))
        val history =
            listOf(
                workout("a", start.plusDays(14), rpe = 7.0, extra = drop),
                workout("b", start.plusDays(18), rpe = 7.0, extra = drop),
            )
        // The lighter drop stage would otherwise break the same-load rule.
        assertEquals(Action.CONSIDER_INCREASE to Action.CONSIDER_INCREASE, both(history))
        val labelled =
            listOf(
                session(
                    "m",
                    start.plusDays(18),
                    null,
                    exercise("bench-press") to
                        (1..3).map { set("m$it", 8, 60.0, 7.0, setting = "Pin 7") },
                )
            )
        assertEquals(Action.GATHER_EVIDENCE, both(labelled).first)
    }

    @Test
    fun evidenceStaysWithinOneEquipmentConfiguration() {
        val history =
            listOf(
                workout("a", start.plusDays(10), rpe = 7.0, configuration = "single-dumbbell"),
                workout("b", start.plusDays(14), rpe = 7.0, configuration = "double-dumbbell"),
                workout("c", start.plusDays(18), rpe = 7.0, configuration = "double-dumbbell"),
            )
        assertEquals(Action.CONSIDER_INCREASE to Action.CONSIDER_INCREASE, both(history))
        val mixed = history.take(2)
        assertEquals(Action.HOLD to Action.HOLD, both(mixed))
    }
}
