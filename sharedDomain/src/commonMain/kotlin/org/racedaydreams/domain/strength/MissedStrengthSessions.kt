package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching.coachingMonday
import org.racedaydreams.domain.time.*

/**
 * 0.25 Part 8G (F25-13): what to do about planned strength sessions missed earlier this week.
 *
 * This is advice only. The programme, the user's available days, completed sessions and actual
 * workouts are never changed. At most one missed session is suggested for a remaining day of the
 * same week, and only on a day that:
 * - is one of the programme's available days, from today onwards;
 * - holds no other planned or already-logged strength session (sessions are never stacked);
 * - for a session with meaningful lower-body work, is not the day of or the day before a demanding
 *   run (long run, intervals, tempo, race-pace, progression, race or time trial) and is not next to
 *   another planned lower-body strength session.
 *
 * Nothing is suggested in a week with a race, or after a break of at least [BREAK_DAYS] days
 * without strength training: the plan simply resumes. Other missed sessions are skipped, not
 * doubled up.
 */
object MissedStrengthSessions {
    /** A gap this long without any strength workout counts as a break, not a missed session. */
    const val BREAK_DAYS = 21

    data class Advice(
        /** Planned sessions earlier this week with no completed or logged workout. */
        val missed: List<StrengthProgramme.Workout>,
        /** The one missed session worth moving, if any. */
        val makeUp: StrengthProgramme.Workout?,
        /** The suggested day for [makeUp]; null when nothing is suggested. */
        val suggestedDate: LocalDate?,
        val message: String,
    )

    @JvmStatic
    fun review(
        programme: StrengthProgramme,
        completedIds: Set<String>,
        actual: List<StrengthSession>,
        runs: List<PlannedWorkout>,
        today: LocalDate,
        /** 0.30: sessions left out by choice after a check-in are not missed. */
        chosenRest: Set<String> = emptySet(),
    ): Advice? {
        val weekStart = coachingMonday(today)
        val weekEnd = weekStart.plusDays(6)
        val loggedDays = actual.map { CalendarDates.atOffset(it.startedAt(), it.offset()) }.toSet()
        val week =
            programme.workouts().filter {
                it.date().toEpochDay() in weekStart.toEpochDay()..weekEnd.toEpochDay()
            }
        val missed =
            week.filter {
                it.date().toEpochDay() < today.toEpochDay() &&
                    it.id() !in completedIds &&
                    it.id() !in chosenRest &&
                    it.date() !in loggedDays
            }
        if (missed.isEmpty()) return null
        val skipped = missed.size > 1
        fun skippedNote() =
            if (skipped)
                " The other missed sessions are skipped rather than doubled up; carry on with the plan."
            else ""

        val lastLogged =
            loggedDays.map { it.toEpochDay() }.filter { it < today.toEpochDay() }.maxOrNull()
        if (lastLogged != null && lastLogged <= today.toEpochDay() - BREAK_DAYS)
            return Advice(
                missed,
                null,
                null,
                "Welcome back. After a break, missed sessions are not made up: continue with the next planned session at a comfortable effort.",
            )
        if (
            runs.any {
                it.category() == WorkoutCategory.RACE &&
                    it.date().toEpochDay() in
                        weekStart.toEpochDay()..weekEnd.plusDays(1).toEpochDay()
            }
        )
            return Advice(
                missed,
                null,
                null,
                "This is a race week, so missed strength work is not made up. Keep the remaining sessions as planned, or skip them if you feel tired.",
            )
        // The most recent missed session is the one worth moving; earlier ones are further from
        // the rest of the week's plan.
        val candidate = missed.maxBy { it.date().toEpochDay() }
        val lower = RunConflicts.lowerBody(candidate.definition().slots())
        val plannedDays = week.filter { it.id() != candidate.id() }.map { it.date() }.toSet()
        val plannedLowerDays =
            week
                .filter {
                    it.id() != candidate.id() &&
                        it.date().toEpochDay() >= today.toEpochDay() &&
                        RunConflicts.lowerBody(it.definition().slots())
                }
                .map { it.date() }
                .toSet()
        val demandingRunDays =
            runs.filter { RunConflicts.demanding(it.category()) }.map { it.date() }.toSet()
        val available = programme.settings().days()
        var day = today
        while (day.toEpochDay() <= weekEnd.toEpochDay()) {
            val suitable =
                day.getDayOfWeek() in available &&
                    day !in plannedDays &&
                    day !in loggedDays &&
                    (!lower ||
                        day !in demandingRunDays &&
                            day.plusDays(1) !in demandingRunDays &&
                            day.minusDays(1) !in plannedLowerDays &&
                            day.plusDays(1) !in plannedLowerDays)
            if (suitable)
                return Advice(
                    missed,
                    candidate,
                    day,
                    "${candidate.definition().title()} was missed. It fits on ${label(day, today)} without doubling up or clashing with a demanding run. This is optional; the plan is unchanged." +
                        skippedNote(),
                )
            day = day.plusDays(1)
        }
        return Advice(
            missed,
            null,
            null,
            "${candidate.definition().title()} was missed and no suitable day remains this week without doubling up" +
                (if (lower) " or loading your legs before a demanding run" else "") +
                ". Skip it and continue with the plan." +
                skippedNote(),
        )
    }

    private fun label(day: LocalDate, today: LocalDate): String =
        if (day == today) "today"
        else day.getDayOfWeek().name.lowercase().replaceFirstChar { it.uppercase() }
}
