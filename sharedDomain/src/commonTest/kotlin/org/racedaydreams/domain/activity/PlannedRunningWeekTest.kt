package org.racedaydreams.domain.activity

import kotlin.test.*
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.time.*

class PlannedRunningWeekTest {
    private val monday = CalendarDates.of(2026, 12, 21)

    private fun run(id: String, offset: Long, km: Double?) =
        PlannedWorkout(
            id,
            monday.plusDays(offset),
            WorkoutCategory.EASY_RUN,
            km,
            Durations.ofMinutes(40),
            emptyList(),
            "",
        )

    private fun week(runs: List<PlannedWorkout>, skipped: Set<String> = emptySet()) =
        PlannedRunningWeek.of(runs, monday, skipped, setOf("a", "after"))

    @Test
    fun sumsMondayToSundayWithoutSkippedRuns() {
        val runs =
            listOf(
                run("before", -1, 9.0),
                run("a", 0, 8.0),
                run("b", 6, 12.5),
                run("after", 7, 9.0),
            )
        assertEquals(PlannedRunningWeek(2, 1, 20.5), week(runs))
        assertEquals(8.0, week(runs, setOf("b")).kilometres)
    }

    @Test
    fun aRunWithoutADistanceMeansNoTotal() {
        val runs = listOf(run("a", 0, 8.0), run("b", 1, null))
        assertEquals(PlannedRunningWeek(2, 1, null), week(runs))
        assertNull(week(emptyList()).kilometres)
    }
}
