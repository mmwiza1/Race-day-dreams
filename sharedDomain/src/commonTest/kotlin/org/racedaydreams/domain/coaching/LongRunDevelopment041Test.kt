package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.time.*

/** 0.41 H: the long run follows the runner, not one number for everybody. */
class LongRunDevelopment041Test {
    private val start = LocalDate.parse("2027-01-04")
    private val race = LocalDate.parse("2027-06-20")

    private fun plan(
        distance: RaceDistance,
        weeklyKm: Double,
        runs: Int,
        longest: Double,
        consistent: Int,
    ): TrainingPlan {
        val days =
            listOf(
                    DayOfWeek.SUNDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.SATURDAY,
                    DayOfWeek.WEDNESDAY,
                )
                .take(runs)
                .toSet()
        return CoachingFixtures.generate(
            CoachingFixtures.profile(
                distance,
                race,
                CoachingFixtures.prefs(days, long = DayOfWeek.SUNDAY),
            ),
            CoachingFixtures.manual(start, weeklyKm, runs.toDouble(), longest, consistent),
            start,
        )
    }

    private fun longs(plan: TrainingPlan) =
        plan.workouts().filter { it.category() == WorkoutCategory.LONG_RUN }

    private fun longest(plan: TrainingPlan) = longs(plan).maxOf { it.distanceKm()!! }

    @Test
    fun theHalfMarathonLongRunFollowsExperienceAndWeeklyDistance() {
        val half = RaceDistance.HALF_MARATHON
        // The same running, without a settled habit yet, keeps the useful minimum.
        assertEquals(16.0, longest(plan(half, 30.0, 4, 13.0, 4)), .5)
        val settled = longest(plan(half, 30.0, 4, 13.0, 12))
        assertTrue(settled > 17.0, "$settled")
        val more = longest(plan(half, 45.0, 5, 17.0, 20))
        assertTrue(more > settled, "$more")
        assertTrue(more <= 21.0)
        // Few kilometres a week are never answered with a long run that swallows the week.
        assertTrue(longest(plan(half, 18.0, 3, 8.0, 12)) < settled)
    }

    @Test
    fun growthKeepsEveryGuardAtEveryDistance() {
        for (distance in
            listOf(
                RaceDistance.FIVE_K,
                RaceDistance.TEN_K,
                RaceDistance.HALF_MARATHON,
                RaceDistance.MARATHON,
            )) for (weekly in listOf(20.0, 35.0, 55.0)) for (runs in 3..5) {
            val plan = plan(distance, weekly, runs, weekly * .35, 12)
            val label = "$distance $weekly $runs"
            val longs = longs(plan)
            for ((index, run) in longs.withIndex()) {
                val km = run.distanceKm()!!
                val month =
                    longs.take(index).filter {
                        run.date().toEpochDay() - it.date().toEpochDay() <= 30
                    }
                if (month.isNotEmpty()) {
                    val before = month.maxOf { it.distanceKm()!! }
                    assertTrue(
                        km <= before * 1.10 + .06 && km <= before + 1.56,
                        "$label $before $km",
                    )
                }
            }
            val far = longs.filter { race.toEpochDay() - it.date().toEpochDay() < 7 }
            assertTrue(far.isEmpty(), "$label long run in race week")
        }
    }

    @Test
    fun oneThingChangesAtATime() {
        val plan = plan(RaceDistance.HALF_MARATHON, 40.0, 4, 17.0, 20)
        val steady = longs(plan).filter { it.segments().size == 2 }
        assertTrue(steady.isNotEmpty())
        for (run in steady) {
            val before =
                longs(plan).filter { run.date().toEpochDay() - it.date().toEpochDay() in 1L..30L }
            assertTrue(run.distanceKm()!! <= before.maxOf { it.distanceKm()!! } + .3)
            assertEquals(run.distanceKm()!!, run.segments().sumOf { it.distanceKm()!! }, .05)
            assertTrue("a little quicker" in run.note()!!)
        }
        for (other in
            listOf(
                plan(RaceDistance.HALF_MARATHON, 40.0, 4, 17.0, 4),
                plan(RaceDistance.TEN_K, 40.0, 4, 14.0, 20),
            )) assertTrue(longs(other).all { it.segments().size == 1 })
    }
}
