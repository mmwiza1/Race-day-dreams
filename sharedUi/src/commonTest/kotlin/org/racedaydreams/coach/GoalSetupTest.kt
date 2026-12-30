package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.AfterRace
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek

/** UX-08 and FUNC-01: the rules behind the shared goal steps. */
class GoalSetupTest {
    private val today = CalendarDates.of(2027, 3, 1)

    private fun setup(answers: GoalFormDraft, eligible: Boolean = false, keeps: Boolean = false) =
        GoalSetup(answers, eligible, keeps)

    @Test
    fun theFirstAnswersAreAReadyRaceGoalNotGeneralFitness() {
        val first = GoalSetup.first()
        assertEquals(RaceDistance.FIVE_K, first.distance)
        for (step in 0..3) setup(first.copy(step = step)).check(today)
        val profile = setup(first).profile(today)
        assertNull(profile.raceGoal().raceDate())
        assertEquals(3, profile.preferences().runningDays().size)
        assertFalse(profile.needsHyroxRace())
    }

    @Test
    fun eachStepAsksOnlyForItsOwnAnswers() {
        val dated = GoalSetup.first().copy(event = true)
        val missing = assertFailsWith<IllegalArgumentException> { setup(dated).check(today) }
        assertTrue(missing.message!!.contains("race date"))
        assertFailsWith<IllegalArgumentException> {
            setup(dated.copy(raceDate = "2027-02-01")).check(today)
        }
        val target = dated.copy(raceDate = "2027-06-06", mode = GoalMode.TARGET_TIME)
        // The target belongs to the second step.
        setup(target).check(today)
        assertFailsWith<IllegalArgumentException> { setup(target.copy(step = 1)).check(today) }
        setup(target.copy(step = 1, targetTime = "25:00")).check(today)
        assertFailsWith<IllegalArgumentException> {
            setup(target.copy(step = 2, runsPerWeek = "5")).check(today)
        }
    }

    @Test
    fun performanceNeedsEvidenceUnlessItIsAlreadyTheStrategy() {
        val wanted = GoalSetup.first().copy(step = 1, strategy = TrainingStrategy.PERFORMANCE)
        assertFailsWith<IllegalArgumentException> { setup(wanted).check(today) }
        setup(wanted, eligible = true).check(today)
        setup(wanted, keeps = true).check(today)
    }

    @Test
    fun afterARaceEachChoiceFillsTheFormAndTheOldRaceIsGone() {
        val raced =
            setup(
                GoalSetup.first()
                    .copy(event = true, raceName = "Spring 5K", raceDate = "2027-02-28")
            )
        assertFailsWith<IllegalArgumentException> { raced.check(today) }
        assertEquals(raced.answers, raced.next(AfterRace.Choice.RECOVER))
        val keep = raced.next(AfterRace.Choice.MAINTAIN)
        assertEquals(TrainingStrategy.ZONE_2, keep.strategy)
        val build = raced.next(AfterRace.Choice.FITNESS)
        assertEquals(TrainingStrategy.DISTANCE_FIRST, build.strategy)
        for (answers in listOf(keep, build)) {
            val profile = setup(answers).profile(today)
            assertEquals(RaceDistance.GENERAL_FITNESS, profile.raceGoal().distance())
            assertNull(profile.raceGoal().raceDate())
            assertEquals(raced.answers.runningDays, profile.preferences().runningDays())
        }
        // A new race needs its own date before anything can be saved.
        val next = raced.next(AfterRace.Choice.NEW_RACE)
        assertEquals("", next.raceDate)
        assertFailsWith<IllegalArgumentException> { setup(next).check(today) }
    }

    @Test
    fun hyroxIsAFirstGoalThatContinuesWithTheRace() {
        val first = setup(GoalSetup.first())
        assertTrue(RaceDistance.HYROX in first.distances(editing = false))
        assertFalse(RaceDistance.HYROX in first.distances(editing = true))
        val dated = first.answers.copy(event = true, mode = GoalMode.TARGET_TIME)
        val hyrox = setup(dated).choose(RaceDistance.HYROX)
        assertFalse(hyrox.event)
        assertEquals(GoalMode.FINISH, hyrox.mode)
        assertFalse(setup(hyrox).canNameRace)
        assertTrue(RaceDistance.HYROX in setup(hyrox).distances(editing = true))
        for (step in 0..3) setup(hyrox.copy(step = step)).check(today)
        assertTrue(setup(hyrox).profile(today).needsHyroxRace())
    }

    @Test
    fun aSavedGoalOpensAsItWasSaved() {
        val answers =
            GoalSetup.first()
                .copy(
                    distance = RaceDistance.TEN_K,
                    event = true,
                    raceName = "City 10K",
                    raceDate = "2027-06-06",
                    mode = GoalMode.TARGET_TIME,
                    targetTime = "50:00",
                    gymDays = setOf(DayOfWeek.MONDAY),
                )
        val profile = setup(answers).profile(today)
        assertEquals(profile, setup(GoalSetup.from(profile)).profile(today))
        assertEquals(answers, GoalFormDraft.decode(answers.encode()))
    }
}
