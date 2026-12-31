package org.racedaydreams.coach

import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment

/**
 * Builds the days for Home's strip from existing records only: the running plan, the gym schedule
 * and recorded sessions. Home looks forward (today and the next six calendar days, today first);
 * Monday–Sunday weekly figures stay in Plan, Calendar and Progress. Completion uses the same rules
 * as the calendar (a run linked to its planned workout; a gym link to a scheduled session). Nothing
 * is inferred: a day with no plan and no record is a rest day.
 */
object WeekAtAGlance {
    val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val months =
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** "Nov", for chart month labels. */
    fun monthShort(date: LocalDate): String = months[date.getMonthValue() - 1]

    private val monthNames =
        listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December",
        )

    /** "December 2026", where the day does not matter. */
    fun monthAndYear(date: LocalDate): String =
        "${monthNames[date.getMonthValue() - 1]} ${date.getYear()}"

    fun weekStart(today: LocalDate): LocalDate =
        today.minusDays((today.getDayOfWeek().getValue() - 1).toLong())

    fun weekday(date: LocalDate): String = weekdays[date.getDayOfWeek().getValue() - 1]

    /** "Sun 22 Nov", for the strip's range line and the selected day's heading. */
    fun dayLabel(date: LocalDate): String =
        "${weekday(date)} ${date.getDayOfMonth()} ${months[date.getMonthValue() - 1]}"

    /** "Sunday 22 November", for screen readers. */
    fun spokenDay(date: LocalDate): String =
        "${spokenWeekdays[date.getDayOfWeek().getValue() - 1]} ${date.getDayOfMonth()} " +
            monthNames[date.getMonthValue() - 1]

    private val spokenWeekdays =
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    /** "Sun 22 Nov – Sat 28 Nov"; years are added when the days cross into a new year. */
    fun range(days: List<WeekDay>): String {
        if (days.isEmpty()) return ""
        val first = days.first().date
        val last = days.last().date
        return if (first.getYear() == last.getYear()) "${dayLabel(first)} – ${dayLabel(last)}"
        else "${dayLabel(first)} ${first.getYear()} – ${dayLabel(last)} ${last.getYear()}"
    }

    /** Today and the following six calendar days, today always first. */
    fun nextSevenDays(
        state: CoachUiState,
        today: LocalDate,
        dateOf: ((Instant) -> LocalDate)?,
        workoutName: (WorkoutCategory) -> String,
    ): List<WeekDay> = build(state, today, today, dateOf, workoutName)

    private fun build(
        state: CoachUiState,
        start: LocalDate,
        today: LocalDate,
        dateOf: ((Instant) -> LocalDate)?,
        workoutName: (WorkoutCategory) -> String,
    ): List<WeekDay> {
        val plan = state.currentPlan?.plan()?.workouts().orEmpty()
        val planIds = plan.map { it.id() }.toSet()
        val completedRuns =
            (state.activities.mapNotNull { it.plannedWorkoutId() } +
                    state.runResponses.mapNotNull { it.plannedWorkoutId() })
                .toSet()
        val gym = programmeSchedule(state)
        val rested =
            state.adjustments
                .filter { !it.reversed && it.option == AcceptedAdjustment.Option.REST }
                .map { it.targetId }
                .toSet()
        // One chip per physical run (B-07): another source's copy of a run is not a second run,
        // and a copy of a run linked to a planned workout is already shown by that workout.
        val unplannedRuns =
            if (dateOf == null) emptyList()
            else
                org.racedaydreams.domain.activity.PhysicalRunSessions.sessions(state.activities)
                    .filter { session ->
                        session.records().none { record ->
                            record.plannedWorkoutId()?.let { it in planIds } == true
                        }
                    }
                    .map { ActivityDates.localDate(it.counted, dateOf) }
        // A recorded gym workout linked to a scheduled session is shown as that session, done, on
        // its scheduled day; it is not also listed on the day it was recorded (B-07). Links may
        // join sessions up to three days apart.
        val linkedActualIds =
            gym?.let { (scheduled, completed) ->
                val shown = scheduled.map { it.first }.toSet()
                state.gymLinks.values
                    .filter {
                        it.prescribedSessionId() in shown && it.prescribedSessionId() in completed
                    }
                    .map { it.actualSessionId() }
                    .toSet()
            } ?: emptySet()
        return (0 until 7).map { offset ->
            val day = start.plusDays(offset.toLong())
            val past = day.toEpochDay() < today.toEpochDay()
            val sessions = mutableListOf<DaySession>()
            for (workout in plan.filter { it.date() == day }) {
                sessions +=
                    DaySession(
                        Discipline.RUNNING,
                        when {
                            workout.id() in completedRuns -> SessionMark.DONE
                            past -> SessionMark.MISSED
                            else -> SessionMark.PLANNED
                        },
                        if (
                            org.racedaydreams.domain.presentation.CalendarData.shortEndurance(
                                workout
                            )
                        )
                            org.racedaydreams.domain.presentation.CalendarData.label(workout)
                        else workoutName(workout.category()),
                    )
            }
            repeat(unplannedRuns.count { it == day }) {
                sessions += DaySession(Discipline.RUNNING, SessionMark.DONE, "Run")
            }
            gym?.let { (scheduled, completed) ->
                for ((id, date) in scheduled.distinctBy { it.first }) {
                    if (date != day || id in rested) continue
                    val done = id in completed
                    sessions +=
                        DaySession(
                            Discipline.STRENGTH,
                            when {
                                done -> SessionMark.DONE
                                past -> SessionMark.MISSED
                                else -> SessionMark.PLANNED
                            },
                            "Strength session",
                        )
                }
            }
            if (state.intendedStrengthDay(day, today) && sessions.none { it.strength })
                sessions +=
                    DaySession(
                        Discipline.STRENGTH,
                        SessionMark.PLANNED,
                        INTENDED_STRENGTH,
                        intended = true,
                    )
            repeat(state.climbingSessions.count { it.date() == day }) {
                sessions += DaySession(Discipline.BOULDERING, SessionMark.DONE, "Bouldering")
            }
            repeat(
                state.plannedClimbs.count {
                    it.date == day && it.state == PlannedClimb.State.PLANNED
                }
            ) {
                sessions += DaySession(Discipline.BOULDERING, SessionMark.PLANNED, "Bouldering")
            }
            if (dateOf != null) {
                state.strengthSessions
                    .filter { it.id() !in linkedActualIds && dateOf(it.startedAt()) == day }
                    .forEach {
                        val name = state.imports[it.id()]?.chosenKind?.label ?: "Strength workout"
                        sessions += DaySession(Discipline.STRENGTH, SessionMark.DONE, name)
                    }
            }
            WeekDay(day, weekday(day), sessions)
        }
    }

    /**
     * What is still ahead in the shown days, e.g. "3 runs planned" or "4 planned: 3 runs, 1
     * strength". Sessions already done today are not counted as upcoming. Null when nothing is
     * shown.
     */
    fun summary(days: List<WeekDay>): String? {
        val sessions = days.flatMap { it.sessions }
        if (sessions.isEmpty()) return null
        // A chosen strength day without a programme is not a planned session.
        val planned = sessions.filter { it.mark == SessionMark.PLANNED && !it.intended }
        val runs = planned.count { it.discipline == Discipline.RUNNING }
        val strength = planned.count { it.discipline == Discipline.STRENGTH }
        return when {
            // The days shown above are still ahead, so "nothing planned" would contradict them.
            planned.isEmpty() && sessions.any { it.intended } ->
                "${plural(sessions.count { it.intended }, "strength day")}, no programme yet"
            planned.isEmpty() -> "Nothing else planned"
            planned.size > runs + strength ->
                "${planned.size} planned: " +
                    listOfNotNull(
                            plural(runs, "run").takeIf { runs > 0 },
                            "$strength strength".takeIf { strength > 0 },
                            "${planned.size - runs - strength} climbing",
                        )
                        .joinToString()
            strength == 0 -> "${plural(runs, "run")} planned"
            runs == 0 ->
                "$strength strength ${if (strength == 1) "session" else "sessions"} planned"
            else -> "${planned.size} planned: ${plural(runs, "run")}, $strength strength"
        }
    }
}
