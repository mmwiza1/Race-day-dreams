package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.coach.climbing.climbOutcome
import org.racedaydreams.coach.climbing.discardText
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.ClimbOutcome
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.Offsets

/** The rules behind the smaller corrections of 0.40, by finding number. */
class Usability040Test {
    private val monday = CalendarDates.of(2027, 3, 1)

    @Test
    fun noClimbingResultIsChosenForThePerson() {
        assertNull(climbOutcome(null, 1, known = false))
        assertNull(climbOutcome(null, 3, known = true))
        assertEquals(ClimbOutcome.FLASH, climbOutcome(ClimbOutcome.FLASH, 1, known = false))
        // A second try, or a project tried before, can only be a send.
        assertEquals(ClimbOutcome.SEND, climbOutcome(ClimbOutcome.FLASH, 2, known = false))
        assertEquals(ClimbOutcome.SEND, climbOutcome(ClimbOutcome.FLASH, 1, known = true))
        assertEquals(ClimbOutcome.NOT_SENT, climbOutcome(ClimbOutcome.NOT_SENT, 2, known = false))
    }

    @Test
    fun anEmptyClimbingSessionIsNotSaidToLoseProblems() {
        assertFalse("0" in discardText(0))
        assertTrue("1 problem will" in discardText(1))
        assertTrue("2 problems will" in discardText(2))
    }

    @Test
    fun theFirstLookIsThisWeekUnlessOnlyEarlierWeeksHaveTraining() {
        assertTrue(startsWithThisWeek(emptyList(), monday))
        assertFalse(startsWithThisWeek(listOf(monday.plusDays(-1)), monday))
        assertTrue(startsWithThisWeek(listOf(monday.plusDays(-1), monday), monday))
        assertTrue(startsWithThisWeek(listOf(monday), monday.plusDays(6)))
        assertFalse(startsWithThisWeek(listOf(monday), monday.plusDays(7)))
    }

    @Test
    fun aWeekWithChosenStrengthDaysIsNotCalledUnplanned() {
        val week =
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY),
                1,
                DayOfWeek.TUESDAY,
                setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                ScheduleType.FLEXIBLE,
                UnitSystem.METRIC,
            )
        val goal = RaceGoal(RaceDistance.FIVE_K, null, null, GoalMode.FINISH, null)
        val state = CoachUiState(profile = UserProfile(goal, week, false))
        val days =
            WeekAtAGlance.nextSevenDays(
                state,
                monday,
                { CalendarDates.atOffset(it, Offsets.ofTotalSeconds(0)) },
                { it.name },
            )
        assertEquals("2 strength days, no programme yet", WeekAtAGlance.summary(days))
    }
}
