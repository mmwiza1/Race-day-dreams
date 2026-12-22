package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.CalendarDates

/** 0.30: Race Day opens the intended race, never one matched by name or distance. */
class RaceDaySelectionTest {
    private val today = CalendarDates.of(2027, 3, 1)

    private fun race(id: String, month: Int, state: RaceState = RaceState.UPCOMING) =
        SeasonRace(
            id,
            RaceGoal(
                RaceDistance.TEN_K,
                "Same name",
                CalendarDates.of(2027, month, 10),
                GoalMode.FINISH,
                null,
            ),
            state = state,
        )

    @Test
    fun theChosenRaceThenTheNextThenTheUnresolvedOne() {
        val races =
            listOf(race("past", 2), race("off", 4, RaceState.CANCELLED), race("a", 5), race("b", 6))
        val state = CoachUiState(races = races)
        assertEquals("b", raceDayRace(state, today, "b")?.id)
        assertEquals("a", raceDayRace(state, today, null)?.id)
        assertEquals("a", raceDayRace(state, today, "removed")?.id)
        assertEquals("past", raceDayRace(CoachUiState(races = races.take(2)), today, null)?.id)
        assertNull(raceDayRace(CoachUiState(), today, null))
    }
}
