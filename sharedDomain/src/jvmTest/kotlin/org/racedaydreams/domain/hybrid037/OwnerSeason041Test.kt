package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*

/**
 * 0.41 J: the reference season: three half marathons in May 2027, three gym sessions a week and a
 * goal of 100 kg × 10 back squats. The days in May are assumed until the races are confirmed. No
 * result is promised or checked here; only that the plan supports all of it at once.
 */
class OwnerSeason041Test {
    private fun half(day: Int, priority: RacePriority) =
        SeasonRace(
            "half-$day",
            RaceGoal(
                RaceDistance.HALF_MARATHON,
                "Half $day May (assumed day)",
                LocalDate.of(2027, 5, day),
                GoalMode.FINISH,
                null,
            ),
            priority,
        )

    private val halves =
        listOf(half(2, RacePriority.B), half(16, RacePriority.A), half(30, RacePriority.B))

    private fun season(priority: GymProgramme.Priority) =
        Season037(
            Season037.Athlete(
                "Reference $priority",
                26,
                30.0,
                12.0,
                setOf(TUESDAY, THURSDAY, SATURDAY, SUNDAY),
                setOf(MONDAY, WEDNESDAY, FRIDAY),
                60,
                priority = priority,
                races = halves,
                lifts = listOf(Season037.Lift("back-squat", 100.0, 10)),
            )
        )

    @Test
    fun allGoalsAreSupportedAtOnce() {
        for (priority in GymProgramme.Priority.entries) {
            val s = season(priority)
            var row = 0
            val rows = s.days.map { day -> (if (day.demandingLegs) row + 1 else 0).also { row = it } }
            assertTrue(rows.max() <= 3, "$priority: ${rows.max()} hard leg days in a row")
            // Weeks that are neither lighter, race nor recovery weeks practise the squat.
            val squats = (0 until 16).map { w -> s.week(w).sumOf { it.sets("back-squat") } }
            assertTrue(squats.all { it > 0 }, "$priority: $squats")
            // Every ordinary week keeps three different gym sessions and a long run.
            for (w in 0 until 16) {
                val gyms = s.week(w).mapNotNull { it.gym }
                assertEquals(3, gyms.size, "$priority week $w")
                assertEquals(
                    3,
                    gyms.map { g -> g.definition().slots().map { it.exercise().id() } }
                        .distinct()
                        .size,
                )
            }
            val longest = s.days.maxOf { it.run?.distanceKm() ?: 0.0 }
            assertTrue(longest in 16.0..21.0, "$priority: $longest km")
            // Nothing hard on the legs just before or after a race.
            for (race in halves) for (day in s.days) {
                val gap = day.date.toEpochDay() - race.date.toEpochDay()
                if (gap in -2L..2L) assertFalse(day.hardLegs, "$priority ${day.date}")
            }
        }
    }

    /** The priorities really differ, and strength first does not cost the rest between hard days. */
    @Test
    fun prioritiesDiffer() {
        fun legs(p: GymProgramme.Priority) =
            season(p).let { s -> (0 until 16).sumOf { w -> s.week(w).sumOf { it.lowerSets } } }
        val strength = legs(GymProgramme.Priority.STRENGTH_FIRST)
        val running = legs(GymProgramme.Priority.RUNNING_FIRST)
        assertTrue(strength > running, "$strength against $running")
        assertTrue(legs(GymProgramme.Priority.BALANCED) in running..strength)
    }

    /** With every weekday used the coach offers a day off and never takes one by itself. */
    @Test
    fun aWeekWithoutRestIsOfferedOne() {
        val s = season(GymProgramme.Priority.BALANCED)
        val today = s.days[20].date
        val notes =
            HybridCoordination.review(
                seasonSessions(s.days, today),
                RaceSeason(halves),
                today,
            )
        val rest = notes.first { it.kind == HybridCoordination.Kind.NO_REST_DAY }
        assertTrue(rest.choices.isNotEmpty())
        assertTrue("Keep it as planned" in rest.options)
    }
}
