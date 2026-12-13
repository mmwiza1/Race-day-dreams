package org.racedaydreams.domain.coaching025

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymProgrammeGenerator
import org.racedaydreams.domain.strength.MissedStrengthSessions
import org.racedaydreams.domain.strength.StrengthSession

/** 0.25 Part 8G.1 (F25-13): missed planned strength sessions. */
class Missed8GTest {
    private fun programme(
        days: Set<DayOfWeek>,
        frequency: Int,
        runs: List<PlannedWorkout> = emptyList(),
    ) =
        GymProgrammeGenerator()
            .generate(
                "p",
                1,
                start.atStartOfDay().toInstant(utc),
                "test",
                GymProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Experience.INTERMEDIATE,
                    days,
                    frequency,
                    setOf("full gym"),
                    45,
                    GymProgramme.Effort.RPE,
                ),
                start,
                runs,
                emptyList(),
            )

    private val everyDay = DayOfWeek.entries.toSet()

    private fun run(day: LocalDate, category: WorkoutCategory) =
        PlannedWorkout("run-$day", day, category, null, null, emptyList(), null)

    private fun logged(day: LocalDate): StrengthSession =
        session("s-$day", day, null, sets("bench-press", 3, 5, 60.0))

    private fun week0(p: GymProgramme) = p.sessions().filter { it.date() < start.plusDays(7) }

    /** The suggested day respects every scheduling rule and the plan is never changed. */
    private fun checkSuggestion(
        p: GymProgramme,
        advice: MissedStrengthSessions.Advice,
        today: LocalDate,
        runs: List<PlannedWorkout>,
    ) {
        val day = advice.suggestedDate ?: return
        assertTrue(day >= today && day < start.plusDays(7), "$day")
        assertTrue(day.dayOfWeek in p.settings().days())
        assertTrue(week0(p).none { it.date() == day }, "no stacking on $day")
        if (GymProgrammeGenerator.lowerConflict(advice.makeUp!!.exercises())) {
            val demanding =
                runs.filter { GymProgrammeGenerator.demanding(it.category()) }.map { it.date() }
            assertTrue(day !in demanding && day.plusDays(1) !in demanding, "run clash $day")
        }
    }

    @Test
    fun oneMissedSessionIsSuggestedOnASuitableDayWithoutChangingThePlan() {
        val p = programme(everyDay, 2)
        val before = p.sessions().toList()
        val first = week0(p).first()
        val today = first.date().plusDays(1)
        val advice =
            assertNotNull(
                MissedStrengthSessions.review(p, emptySet(), emptyList(), emptyList(), today)
            )
        assertEquals(listOf(first), advice.missed)
        assertNotNull(advice.suggestedDate, advice.message)
        assertEquals(first, advice.makeUp)
        checkSuggestion(p, advice, today, emptyList())
        assertTrue("optional" in advice.message)
        assertEquals(before, p.sessions())
    }

    @Test
    fun completedOrLoggedSessionsAreNotMissed() {
        val p = programme(everyDay, 2)
        val first = week0(p).first()
        val today = first.date().plusDays(1)
        assertNull(
            MissedStrengthSessions.review(p, setOf(first.id()), emptyList(), emptyList(), today)
        )
        assertNull(
            MissedStrengthSessions.review(
                p,
                emptySet(),
                listOf(logged(first.date())),
                emptyList(),
                today,
            )
        )
    }

    @Test
    fun severalMissedSessionsAreNeverDoubledUp() {
        val p = programme(everyDay, 3)
        val week = week0(p)
        val today = week[1].date().plusDays(1)
        val advice =
            assertNotNull(
                MissedStrengthSessions.review(p, emptySet(), emptyList(), emptyList(), today)
            )
        assertEquals(2, advice.missed.size)
        assertTrue("doubled up" in advice.message, advice.message)
        checkSuggestion(p, advice, today, emptyList())
    }

    @Test
    fun endOfWeekAndLimitedAvailabilityFallBackToSkipping() {
        val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val p = programme(mwf, 3)
        // Every remaining available day already holds a session.
        val advice =
            assertNotNull(
                MissedStrengthSessions.review(
                    p,
                    emptySet(),
                    emptyList(),
                    emptyList(),
                    start.plusDays(1),
                )
            )
        assertNull(advice.suggestedDate)
        assertTrue("Skip it" in advice.message, advice.message)
        // Sunday: nothing of the week remains.
        val sunday =
            MissedStrengthSessions.review(
                p,
                emptySet(),
                emptyList(),
                emptyList(),
                start.plusDays(6),
            )
        assertNull(assertNotNull(sunday).suggestedDate)
    }

    @Test
    fun lowerBodyWorkIsNotMovedOntoOrBeforeADemandingRun() {
        val p = programme(everyDay, 2)
        val first = week0(p).first()
        assertTrue(GymProgrammeGenerator.lowerConflict(first.exercises()))
        val today = first.date().plusDays(1)
        val free = MissedStrengthSessions.review(p, emptySet(), emptyList(), emptyList(), today)!!
        val day = assertNotNull(free.suggestedDate)
        val runs = listOf(run(day.plusDays(1), WorkoutCategory.LONG_RUN))
        val hybrid = MissedStrengthSessions.review(p, emptySet(), emptyList(), runs, today)!!
        assertTrue(hybrid.suggestedDate != day, hybrid.message)
        checkSuggestion(p, hybrid, today, runs)
        // An easy run does not block the day.
        val easy =
            MissedStrengthSessions.review(
                p,
                emptySet(),
                emptyList(),
                listOf(run(day.plusDays(1), WorkoutCategory.EASY_RUN)),
                today,
            )!!
        assertEquals(day, easy.suggestedDate)
    }

    @Test
    fun raceWeeksAndReturnsAfterABreakDoNotMakeUpSessions() {
        val p = programme(everyDay, 2)
        val today = week0(p).first().date().plusDays(1)
        val race = listOf(run(start.plusDays(6), WorkoutCategory.RACE))
        val raceWeek = MissedStrengthSessions.review(p, emptySet(), emptyList(), race, today)!!
        assertNull(raceWeek.suggestedDate)
        assertTrue("race week" in raceWeek.message, raceWeek.message)
        val returning =
            MissedStrengthSessions.review(
                p,
                emptySet(),
                listOf(logged(today.minusDays(40))),
                emptyList(),
                today,
            )!!
        assertNull(returning.suggestedDate)
        assertTrue("After a break" in returning.message, returning.message)
    }
}
