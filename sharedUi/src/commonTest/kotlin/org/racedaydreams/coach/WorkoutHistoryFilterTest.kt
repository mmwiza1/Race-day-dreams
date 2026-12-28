package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.coach.activity.linkChoices
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.activity.WorkoutHistoryQuery.Kind
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/** 0.38: the iPhone history filters give what Android's history gives. */
class WorkoutHistoryFilterTest {
    private val day = CalendarDates.of(2026, 11, 10)

    private fun at(date: LocalDate) = Instants.ofEpochSecond(date.toEpochDay() * 86_400 + 43_200)

    private fun run(id: String, date: LocalDate, planned: String? = null) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            at(date),
            Instants.ofEpochSecond(at(date).getEpochSecond() + 1800),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            5000.0,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    private fun gym(id: String, date: LocalDate, exercise: String) =
        StrengthSession(
            id,
            at(date),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(40),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    requireNotNull(ExerciseCatalog.definition(exercise)).exercise(),
                    listOf(StrengthSession.SetEntry("$id-set", 5, 80.0, 7.0, false)),
                )
            ),
        )

    private val state =
        CoachUiState(
            loading = false,
            activities =
                listOf(
                    run("easy", day, "p1"),
                    run("old", day.minusDays(40)),
                    run("extra", day.minusDays(1)),
                ),
            strengthSessions =
                listOf(
                    gym("squat", day, "back-squat"),
                    gym("bench", day.minusDays(2), "bench-press"),
                ),
        )

    private fun ids(filter: WorkoutHistoryFilter, from: CoachUiState = state) =
        filter.apply(from).let { (runs, gym, climbs) ->
            runs.map { it.id() } + gym.map { it.id() } + climbs.map { it.id }
        }

    @Test
    fun eachFilterNarrowsAndTheyCombine() {
        assertEquals(listOf("easy", "old", "extra", "squat", "bench"), ids(WorkoutHistoryFilter()))
        assertEquals(listOf("easy", "old", "extra"), ids(WorkoutHistoryFilter(Kind.RUNNING)))
        assertEquals(listOf("squat", "bench"), ids(WorkoutHistoryFilter(Kind.STRENGTH)))
        val lately = WorkoutHistoryFilter(from = "2026-11-09", through = "2026-11-10")
        assertEquals(listOf("easy", "extra", "squat"), ids(lately))
        assertEquals(listOf("squat"), ids(lately.copy(kind = Kind.STRENGTH)))
        // An exercise search leaves runs out, as on Android.
        assertEquals(listOf("squat"), ids(WorkoutHistoryFilter(query = "squat")))
        assertEquals(emptyList(), ids(WorkoutHistoryFilter(Kind.RUNNING, query = "squat")))
        assertEquals(emptyList(), ids(WorkoutHistoryFilter(query = "no such exercise")))
    }

    @Test
    fun aDeletedRunLeavesTheFilteredListAtOnce() {
        val after = state.copy(activities = state.activities.drop(1))
        assertEquals(listOf("old", "extra"), ids(WorkoutHistoryFilter(Kind.RUNNING), after))
    }

    @Test
    fun clearingKeepsTheKindAndDefaultsAreNotActive() {
        assertFalse(WorkoutHistoryFilter().active)
        assertTrue(WorkoutHistoryFilter(Kind.STRENGTH).active)
        assertFalse(WorkoutHistoryFilter(Kind.STRENGTH).narrowed)
        assertTrue(WorkoutHistoryFilter(type = WorkoutCategory.EASY_RUN).narrowed)
    }

    /** UX-12: a session two weeks away was offered as readily as the day's own. */
    @Test
    fun sessionsNearTheRunAreOfferedFirst() {
        fun planned(id: String, date: LocalDate) =
            PlannedWorkout(id, date, WorkoutCategory.EASY_RUN, 5.0, null, emptyList(), "")
        val choices =
            linkChoices(
                listOf(
                    planned("far", day.minusDays(9)),
                    planned("next", day.plusDays(1)),
                    planned("same", day),
                    planned("edge", day.minusDays(2)),
                    planned("out", day.plusDays(3)),
                ),
                day,
            )
        assertEquals(listOf("same", "next", "edge"), choices.near.map { it.id() })
        assertEquals(listOf("out", "far"), choices.others.map { it.id() })
    }
}
