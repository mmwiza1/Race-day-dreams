package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.CalendarDates

/** C1-04: when the athlete is asked what comes after their last race. */
class AfterRace040Test {
    private val day = CalendarDates.of(2027, 5, 2)

    private fun race(id: String, after: Long, state: RaceState = RaceState.UPCOMING) =
        SeasonRace(
            id,
            RaceGoal(RaceDistance.HALF_MARATHON, id, day.plusDays(after), GoalMode.FINISH, null),
            state = state,
        )

    private fun ask(vararg races: SeasonRace, goal: RaceDistance? = RaceDistance.HALF_MARATHON) =
        AfterRace.of(RaceSeason(races.toList()), goal, day.plusDays(1))

    @Test
    fun askedOnlyWhenTheLastRaceIsBehind() {
        assertEquals("a", ask(race("a", 0, RaceState.COMPLETED))?.race?.id)
        assertEquals("a", ask(race("a", 0))?.race?.id, "also before a result is given")
        assertNull(ask(race("a", 0, RaceState.COMPLETED), race("b", 40)))
        assertNull(ask(race("a", 1)), "race day itself")
        assertNull(ask())
        assertNull(ask(race("a", 0, RaceState.CANCELLED)))
        assertNull(ask(race("a", 0, RaceState.MISSED)))
        assertNull(
            ask(race("a", 0, RaceState.COMPLETED), goal = RaceDistance.GENERAL_FITNESS),
            "another goal was chosen",
        )
        assertNull(ask(race("a", 0), goal = null))
    }

    @Test
    fun recoveryIsNamedOnlyWhileItLasts() {
        val season = RaceSeason(listOf(race("a", 0, RaceState.COMPLETED)))
        fun until(after: Long) =
            AfterRace.of(season, RaceDistance.HALF_MARATHON, day.plusDays(after))?.easyUntil
        assertEquals(day.plusDays(7), until(1))
        assertEquals(day.plusDays(7), until(7))
        assertNull(until(8))
    }
}
