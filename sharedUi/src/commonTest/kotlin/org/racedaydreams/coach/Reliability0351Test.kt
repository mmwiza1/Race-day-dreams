package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.strideText
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.35.1: rules several screens now share. */
class Reliability0351Test {
    private val today = CalendarDates.of(2027, 3, 1)

    private fun session(id: String, day: LocalDate) =
        GymProgramme.Session(
            id,
            day,
            "Full body",
            listOf(
                GymProgramme.Prescription(
                    "back-squat",
                    3,
                    5,
                    8,
                    null,
                    null,
                    6,
                    7,
                    120,
                    "Controlled working sets",
                )
            ),
            "Original prescription",
        )

    private val state =
        CoachUiState(
            loading = false,
            gymProgramme =
                GymProgramme(
                    "gym",
                    1,
                    Instants.ofEpochSecond(1_803_891_600),
                    "Accepted",
                    GymProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Experience.BEGINNER,
                        setOf(DayOfWeek.MONDAY),
                        1,
                        setOf("full gym"),
                        45,
                        GymProgramme.Effort.RPE,
                    ),
                    today,
                    today.plusDays(41),
                    listOf(session("done", today), session("next", today.plusDays(7))),
                    emptyList(),
                ),
            strengthSessions =
                listOf(
                    StrengthSession(
                        "actual",
                        Instants.ofEpochSecond(1_803_895_200),
                        Offsets.ofTotalSeconds(0),
                        Durations.ofMinutes(40),
                        null,
                        "",
                        listOf(
                            StrengthSession.ExerciseSets(
                                ExerciseCatalog.definition("back-squat")!!.exercise(),
                                listOf(StrengthSession.SetEntry("set", 5, 80.0, 7.0, false)),
                            )
                        ),
                    )
                ),
            gymLinks =
                mapOf("actual" to StrengthTodaySummary.Association("actual", "gym:v1", "done")),
        )

    @Test
    fun aStrengthWorkoutOpensByWhatItIs() {
        assertEquals(
            StrengthDestination.Planned("next", today.plusDays(7)),
            state.strengthDestination("next"),
        )
        // A finished session opens what was done, from the calendar entry or from the plan.
        assertEquals(StrengthDestination.Recorded("actual"), state.strengthDestination("actual"))
        assertEquals(StrengthDestination.Recorded("actual"), state.strengthDestination("done"))
        // Deleting the record makes it a planned session again.
        assertEquals(
            StrengthDestination.Planned("done", today),
            state.copy(strengthSessions = emptyList()).strengthDestination("done"),
        )
        for (id in listOf("gone", "", null)) assertEquals(
            StrengthDestination.Missing,
            state.strengthDestination(id),
        )
        assertEquals(
            StrengthDestination.Missing,
            state.copy(gymProgramme = null).strengthDestination("next"),
        )
    }

    @Test
    fun everyStrengthCalendarEntryHasSomewhereToGo() {
        val days = sharedCalendarDays(state, today, 14, today.plusDays(1))
        val entries =
            days.values.flatten().filter { it.category() == CalendarData.Category.STRENGTH }
        assertEquals(2, entries.size)
        for (entry in entries) assertNotEquals(
            StrengthDestination.Missing,
            state.strengthDestination(entry.id()),
        )
    }

    private fun run(category: WorkoutCategory, km: Double?, minutes: Long?) =
        PlannedWorkout(
            "run",
            today,
            category,
            km,
            minutes?.let { Durations.ofMinutes(it) },
            emptyList(),
            "",
        )

    @Test
    fun aFirstShortLongRunIsNamedForItsPurpose() {
        val name = "Easy endurance run"
        assertEquals(name, CalendarData.label(run(WorkoutCategory.LONG_RUN, null, 15)))
        assertEquals(name, CalendarData.label(run(WorkoutCategory.LONG_RUN, 3.0, null)))
        assertEquals("Long run", CalendarData.label(run(WorkoutCategory.LONG_RUN, 8.0, null)))
        assertEquals("Long run", CalendarData.label(run(WorkoutCategory.LONG_RUN, null, 45)))
        assertEquals("Easy run", CalendarData.label(run(WorkoutCategory.EASY_RUN, null, 15)))
    }

    @Test
    fun stridesAreCountedNotMeasured() {
        fun part(guidance: String) =
            WorkoutSegment(WorkoutSegment.Kind.RUN, .4, null, null, null, null, 5.0, guidance)
        assertEquals(
            "6 × 20-second strides",
            part(
                    "6 × 20-second strides: quick but relaxed, not sprints; walk or jog back to recover fully between them."
                )
                .strideText(),
        )
        assertNull(part("Easy conversational running.").strideText())
    }
}
