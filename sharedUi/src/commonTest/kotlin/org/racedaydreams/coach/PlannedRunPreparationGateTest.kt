package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.time.*

/** 0.27 PA26-024: panel versus routine link, on fixed dates instead of the day the suite runs. */
class PlannedRunPreparationGateTest {
    private val utc = Offsets.ofTotalSeconds(0)
    private val today = CalendarDates.of(2026, 11, 18)

    private fun workout(date: LocalDate) =
        PlannedWorkout("w", date, WorkoutCategory.EASY_RUN, 8.0, null, emptyList(), "")

    private fun recorded(planned: String) =
        ActivityRecord(
            "a",
            SourceIdentity("app", "a", null),
            Instants.ofEpochSecond(today.toEpochDay() * 86_400),
            Instants.ofEpochSecond(today.toEpochDay() * 86_400 + 3000),
            utc,
            utc,
            8_000.0,
            Durations.ofSeconds(3_000),
            null,
            null,
            null,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    @Test
    fun todayAndLaterRunsShowThePanel() {
        assertTrue(PlannedRunPreparationGate.upcoming(workout(today), today, emptyList()))
        assertTrue(
            PlannedRunPreparationGate.upcoming(workout(today.plusDays(3)), today, emptyList())
        )
    }

    @Test
    fun pastOrRecordedRunsKeepTheRoutineLink() {
        assertFalse(
            PlannedRunPreparationGate.upcoming(workout(today.minusDays(1)), today, emptyList())
        )
        assertFalse(
            PlannedRunPreparationGate.upcoming(workout(today), today, listOf(recorded("w")))
        )
    }
}
