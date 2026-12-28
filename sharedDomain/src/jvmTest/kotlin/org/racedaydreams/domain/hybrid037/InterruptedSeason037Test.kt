package org.racedaydreams.domain.coaching

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.*
import org.racedaydreams.domain.race.RaceSeason
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Kind
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option

/**
 * 0.37 23F: things that were not planned, laid over the generated season with three half marathons.
 * What the app says must follow from what was recorded, and the plan itself must stay.
 */
class InterruptedSeason037Test {
    private val athlete = Athletes037.owners.first()
    private val season = Season037(athlete)

    /** An ordinary week well before the first race. */
    private val monday: LocalDate = season.week(8)[0].date

    private fun planned(from: LocalDate) =
        season.days
            .filter { it.date >= from && it.date <= from.plusDays(13) }
            .flatMap { day ->
                listOfNotNull(day.run?.let { HybridCoordination.run(it) }, day.session)
            }

    private fun review(today: LocalDate, vararg done: HybridCoordination.Session) =
        HybridCoordination.review(done.toList() + planned(today), RaceSeason(athlete.races), today)

    @Test
    fun aHardGymWorkoutNobodyPlannedIsReadAgainstTomorrowsRun() {
        val tuesday = monday.plusDays(1)
        val hard = season.days.single { it.date == tuesday }.run!!
        val squats =
            season
                .week(8)
                .first { it.hardLegs && it.gym != null }
                .session!!
                .copy(id = "extra", date = monday, title = "Strength workout", done = true)
        assertTrue(Demand.LOWER_BODY in squats.demands)
        fun notes(vararg done: HybridCoordination.Session) =
            review(tuesday, *done).filter { note -> note.sessions.any { it.id == hard.id() } }
        assertTrue(notes().none { it.kind != Kind.NO_REST_DAY })
        // The extra squats, the run and Wednesday's squats are one row, so there is one note.
        val note = notes(squats).single { it.kind != Kind.NO_REST_DAY }
        assertEquals(Kind.LEG_DAYS_IN_A_ROW, note.kind)
        assertTrue(note.sessions.any { it.id == "extra" })
        // Only what is still ahead can change, and only if the athlete says so.
        assertTrue(note.choices.none { it.session.done })
        assertTrue(
            note.choices.any { it.session.id == hard.id() && it.option == Option.EASY_INSTEAD }
        )
    }

    @Test
    fun aVeryTiringRunCountsAndAnOrdinaryOneIsNotOverread() {
        val wednesday = monday.plusDays(2)
        fun ran(effort: Double?) =
            HybridCoordination.run(
                CoachingFixtures.run(wednesday.minusDays(1), 8.0, 50, effort = effort),
                wednesday.minusDays(1),
            )
        assertEquals(setOf(Demand.LOWER_BODY, Demand.HIGH_INTENSITY), ran(9.0).demands)
        assertEquals(emptySet(), ran(4.0).demands)
        // Without an effort the app says nothing about how hard it was.
        assertEquals(setOf(Demand.GENERAL), ran(null).demands)
        val plain = review(wednesday, ran(null)).map { it.kind to it.date }
        assertEquals(plain, review(wednesday, ran(4.0)).map { it.kind to it.date })
    }

    /** Fewer minutes for the whole season: shorter sessions, the same goal, no new clashes. */
    @Test
    fun lessTimeInTheGymKeepsTheGoalAndTheProtection() {
        val short = Season037(athlete.copy(minutes = 30))
        val squat = athlete.lifts.single().id
        for (w in 1..15) {
            val week = short.week(w)
            assertTrue(week.all { (it.gym?.estimatedMinutes() ?: 0) <= 30 }, "week ${w + 1}")
            assertTrue(week.any { it.sets(squat) > 0 }, "week ${w + 1}")
        }
        assertTrue(
            short.days.zipWithNext().none { (a, b) -> a.gym != null && a.hardLegs && b.hardRun }
        )
        // Running does not change because the gym got shorter.
        assertEquals(
            season.days.map { it.run?.distanceKm() },
            short.days.map { it.run?.distanceKm() },
        )
    }

    /** A week away: running restarts below where it stopped and is back within a month. */
    @Test
    fun aWeekOfIllnessLowersTheReturnAndKeepsTheSeason() {
        val ill = Season037(Athletes037.owners.single { it.illWeek != null })
        fun km(s: Season037, w: Int) = s.week(w).sumOf { it.run?.distanceKm() ?: 0.0 }
        val week = athlete().illWeek!!
        val before = km(ill, week - 1)
        assertTrue(km(ill, week + 1) < before)
        assertTrue((week + 2..week + 5).any { km(ill, it) >= before * .95 })
        assertEquals(season.days.mapNotNull { it.race }, ill.days.mapNotNull { it.race })
        assertTrue(ill.days.filter { it.date.getDayOfWeek() == DayOfWeek.SUNDAY }.isNotEmpty())
    }

    private fun athlete() = Athletes037.owners.single { it.illWeek != null }
}
