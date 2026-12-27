package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.time.*

/** 0.36 22D: the chosen time is a limit for conditioning and HYROX too, and short plans say why. */
class DurationPolicy036Test {
    private val today = LocalDate.of(2026, 12, 28)
    private val at = today.atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))

    @Test
    fun conditioningNeverRunsOverAndSaysWhyItIsShort() {
        for (kit in
            listOf(setOf("full gym"), setOf("dumbbells"), setOf("bodyweight"))) for (level in
            GymProgramme.Experience.entries) for (objective in
            ConditioningCoach.Objective.entries) for (minutes in SessionPlan.PRESET_MINUTES) {
            val plan =
                ConditioningCoach.suggest(
                    "w",
                    at,
                    ConditioningCoach.Request(minutes, kit, level, objective),
                )
            val seconds = WorkoutDuration.estimatedSeconds(plan.definition(), minutes, null)
            val label = "$kit $level $objective $minutes"
            assertTrue(seconds <= minutes * 60, label)
            if (seconds * 100 < minutes * 60 * SessionPlan.TARGET_PERCENT)
                assertTrue(plan.limitations().any { "minutes are left over" in it }, label)
        }
    }

    private fun session(
        experience: HyroxExperience,
        kind: HyroxSessions.Kind,
        minutes: Int,
        planned: Int,
        phase: HyroxPhase = HyroxPhase.BUILD,
        ease: Boolean = false,
    ): HyroxSessions.Session {
        val race =
            HyroxRace.starting(HyroxDivision.MEN)
                .copy(experience = experience, sessionMinutes = minutes)
        return HyroxSessions.build(
            "w",
            1,
            at,
            HyroxSessions.Request(
                kind,
                race,
                phase,
                minutes,
                today,
                HyroxAssessment.of(race, emptyList(), today),
                gym,
                planned = planned,
                ease = ease,
            ),
        )!!
    }

    @Test
    fun hyroxPracticeUsesLongerSessionsGraduallyAndExplainsShortOnes() {
        for (experience in HyroxExperience.entries) for (kind in
            listOf(HyroxSessions.Kind.STATIONS, HyroxSessions.Kind.MIXED)) for (minutes in
            listOf(45, 60, 75, 90)) for (planned in listOf(0, 3, 6, 9)) {
            val made = session(experience, kind, minutes, planned)
            val label = "$experience $kind $minutes $planned ${made.minutes}"
            assertTrue(made.minutes <= minutes, label)
            assertEquals(
                made.minutes * 100 < minutes * SessionPlan.TARGET_PERCENT,
                "of your $minutes minutes" in made.explanation,
                label,
            )
            assertTrue(HyroxSessions.untouched(made.definition), label)
        }
    }

    @Test
    fun hyroxRoundsGrowOnlyWithTimeAndSteadyWeeks() {
        fun rounds(
            experience: HyroxExperience,
            minutes: Int,
            planned: Int,
            phase: HyroxPhase = HyroxPhase.BUILD,
            ease: Boolean = false,
        ) =
            session(experience, HyroxSessions.Kind.STATIONS, minutes, planned, phase, ease)
                .definition
                .structure()!!
                .blocks
                .single()
                .rounds
        val some = HyroxExperience.SOME
        // At 45 minutes the four stations come first, so fewer rounds fit.
        assertTrue(rounds(some, 45, 9)!! <= 4)
        assertEquals(4, rounds(some, 90, 0))
        assertEquals(5, rounds(some, 60, 3))
        // The work limit for the level still holds: 30 minutes, or 40 for regular racers.
        assertEquals(5, rounds(some, 90, 6))
        assertEquals(6, rounds(HyroxExperience.EXPERIENCED, 90, 6))
        assertEquals(3, rounds(HyroxExperience.FIRST, 90, 0))
        assertTrue(rounds(HyroxExperience.FIRST, 90, 9)!! <= 4)
        // A taper or a lighter week is never extended.
        assertEquals(2, rounds(some, 90, 9, HyroxPhase.TAPER))
        assertEquals(2, rounds(some, 90, 9, ease = true))
    }
}
