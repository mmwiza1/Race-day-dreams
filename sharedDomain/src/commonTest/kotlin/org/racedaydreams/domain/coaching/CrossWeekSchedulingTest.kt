package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.CoachingFixtures.allDays
import org.racedaydreams.domain.time.*

/**
 * Part 2: quality sessions are scheduled across week boundaries. Original defect (December 2026
 * audit): with Monday as a running day and a Sunday long run, the scheduler chose Monday as the
 * quality day, the generator cancelled it for following last Sunday's long run, and no other day
 * was considered, so the plan had no structured sessions at all.
 */
class CrossWeekSchedulingTest {
    private val start = CalendarDates.of(2027, 1, 4) // a Monday
    private val race = start.plusWeeks(26).minusDays(1)
    private val experienced =
        CoachingFixtures.manual(start, 60.0, 5.0, 25.0, 8, Durations.ofMinutes(95))
    private val intermediate = CoachingFixtures.manual(start, 30.0, 4.0, 12.0, 8)

    private fun days(vararg names: String) =
        names.map { n -> allDays.first { it.name.startsWith(n) } }.toSet()

    private fun plan(
        distance: RaceDistance,
        running: Set<DayOfWeek>,
        long: DayOfWeek?,
        baseline: org.racedaydreams.domain.baseline.RunnerBaseline = experienced,
        strategy: TrainingStrategy = TrainingStrategy.BALANCED,
        first: LocalDate = start,
        gym: Set<DayOfWeek> = emptySet(),
    ) =
        CoachingFixtures.generate(
            CoachingFixtures.profile(
                distance,
                if (distance == RaceDistance.GENERAL_FITNESS) null else race,
                CoachingFixtures.prefs(running, minOf(5, running.size), long, strategy, gym),
            ),
            baseline,
            first,
        )

    private fun demandingAreSpaced(plan: TrainingPlan) {
        val demanding =
            plan
                .workouts()
                .filter {
                    WorkoutCategories.isDemanding(it.category()) &&
                        it.category() != WorkoutCategory.RACE
                }
                .sortedBy { it.date().toEpochDay() }
        for (i in 1 until demanding.size) assertTrue(
            demanding[i].date().toEpochDay() - demanding[i - 1].date().toEpochDay() >= 2,
            "${demanding[i - 1].date()} ${demanding[i - 1].category()} then ${demanding[i].date()} ${demanding[i].category()}",
        )
    }

    @Test
    fun theOriginalMondayAndSundayDefectIsCorrected() {
        // Before the fix each of these produced 0 sessions in 26 weeks; without Monday, 19.
        for (distance in
            listOf(RaceDistance.TEN_K, RaceDistance.HALF_MARATHON, RaceDistance.MARATHON)) {
            for (set in
                listOf(
                    days("MO", "WE", "FR", "SU"),
                    days("MO", "TH", "SU"),
                    days("MO", "TU", "TH", "SU"),
                    days("MO", "WE", "SU"),
                )) {
                for (b in listOf(experienced, intermediate)) {
                    val p = plan(distance, set, DayOfWeek.SUNDAY, b)
                    // Part 3: the intermediate runner's cutback-week runs can be slightly too
                    // short for a session since long runs take a smaller share of the week.
                    val q = CoachingFixtures.quality(p)
                    if (b == experienced) assertEquals(19, q, "$distance $set")
                    else assertTrue(q in 17..19, "$distance $set $q")
                    demandingAreSpaced(p)
                }
            }
            // The same athletes without Monday are unchanged.
            assertEquals(
                19,
                CoachingFixtures.quality(
                    plan(distance, days("TU", "TH", "SA", "SU"), DayOfWeek.SUNDAY)
                ),
            )
        }
    }

    @Test
    fun everyLongRunWeekdayAndDayPatternKeepsSpacingAndGetsSessionsWhereAPlaceExists() {
        // All 3-, 4- and 5-day patterns, every long-run weekday, four race distances, two
        // strategies and two start weekdays. Generation stays deterministic throughout.
        val patterns = mutableListOf<Set<DayOfWeek>>()
        for (mask in 1 until 128) if (mask.countOneBits() in 3..5)
            patterns += allDays.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet()
        var plans = 0
        for (distance in
            listOf(
                RaceDistance.FIVE_K,
                RaceDistance.TEN_K,
                RaceDistance.HALF_MARATHON,
                RaceDistance.MARATHON,
            )) for (strategy in
            listOf(TrainingStrategy.BALANCED, TrainingStrategy.PERFORMANCE)) for (set in patterns) {
            for (long in set) for (first in listOf(start, start.plusDays(2))) {
                // Sampled to keep the run short while still covering every weekday and pattern.
                if ((set.hashCode() + long.ordinal + first.toEpochDay().toInt()) % 3 != 0) continue
                val p = plan(distance, set, long, experienced, strategy, first)
                plans++
                demandingAreSpaced(p)
                assertEquals(p, plan(distance, set, long, experienced, strategy, first))
                // A session fits beside the preferred long-run day when some running day is at
                // least two days from it in both directions (this week's and next week's long
                // run). Then sessions must appear. Otherwise the plan keeps the long run and every
                // week without a session says why (the long-run day stays the runner's choice).
                val placeable =
                    set.any { d -> kotlin.math.abs(d.getValue() - long.getValue()) in 2..5 }
                if (placeable)
                    assertTrue(
                        CoachingFixtures.quality(p) > 0,
                        "$distance $strategy $set long $long",
                    )
                if (CoachingFixtures.quality(p) == 0)
                    assertTrue(
                        p.workouts().any {
                            it.note()!!.contains("No structured session this week")
                        },
                        "$distance $strategy $set long $long: no explanation",
                    )
            }
        }
        assertTrue(plans > 500, "$plans")
    }

    @Test
    fun weeksWithoutAPlaceForASessionExplainIt() {
        // Week 11 (within 20 weeks of the race, so a session is due): Wednesday and Friday are
        // blocked, leaving Monday, one day after last Sunday's long run, and Sunday's long run.
        val week = start.plusWeeks(10)
        val p =
            CoachingFixtures.generate(
                CoachingFixtures.profile(
                    RaceDistance.HALF_MARATHON,
                    race,
                    CoachingFixtures.prefs(days("MO", "WE", "FR", "SU"), 4, DayOfWeek.SUNDAY),
                ),
                experienced,
                start,
                unavailable = setOf(week.plusDays(2), week.plusDays(4)),
            )
        val runs =
            p.workouts().filter {
                it.date().toEpochDay() in week.toEpochDay()..week.plusDays(6).toEpochDay()
            }
        assertTrue(runs.none { it.category() !in CoachingFixtures.easy }, "$runs")
        assertTrue(
            runs.any { it.note()!!.contains("No structured session this week") },
            "explanation missing: ${runs.map { it.note() }}",
        )
        demandingAreSpaced(p)
        // Sessions return the next week, and never carry that sentence.
        assertTrue(
            p.workouts()
                .filter { it.category() !in CoachingFixtures.easy }
                .all {
                    it.note()!!.contains("one structured session a week") &&
                        !it.note()!!.contains("No structured session")
                }
        )
    }

    @Test
    fun legitimateEasyOnlyProgrammesStayEasy() {
        val set = days("MO", "WE", "FR", "SU")
        assertEquals(
            0,
            CoachingFixtures.quality(
                plan(
                    RaceDistance.HALF_MARATHON,
                    set,
                    DayOfWeek.SUNDAY,
                    strategy = TrainingStrategy.ZONE_2,
                )
            ),
        )
        assertEquals(
            0,
            CoachingFixtures.quality(plan(RaceDistance.GENERAL_FITNESS, set, DayOfWeek.SUNDAY)),
        )
        // Two running days without enough consistent evidence stay easy with strides (Part 3:
        // an established, consistent runner on two days gets a session every other week).
        val newer = CoachingFixtures.manual(start, 30.0, 2.0, 12.0, 4)
        assertEquals(
            0,
            CoachingFixtures.quality(
                plan(RaceDistance.HALF_MARATHON, days("MO", "TH"), DayOfWeek.MONDAY, newer)
            ),
        )
        val twoDay = plan(RaceDistance.HALF_MARATHON, days("MO", "TH"), DayOfWeek.MONDAY)
        val weeks =
            twoDay
                .workouts()
                .filter { it.category() !in CoachingFixtures.easy }
                .map { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
        assertTrue(weeks.isNotEmpty())
        for (i in 1 until weeks.size) assertTrue(weeks[i] - weeks[i - 1] >= 2, "$weeks")
    }

    @Test
    fun gymDaysStillShapePlacementWithoutLosingSessions() {
        // Three gym days; the scheduler's existing soft costs still apply.
        val p =
            plan(
                RaceDistance.HALF_MARATHON,
                days("MO", "TH", "SA"),
                DayOfWeek.MONDAY,
                gym = days("TU", "WE", "FR"),
            )
        assertTrue(CoachingFixtures.quality(p) > 0)
        demandingAreSpaced(p)
    }

    @Test
    fun theSchedulerItselfSkipsAQualityDayTooSoonAfterThePreviousDemandingRun() {
        val prefs = CoachingFixtures.prefs(days("MO", "WE", "FR", "SU"), 4, DayOfWeek.SUNDAY)
        val monday = start
        val schedule =
            ConstraintScheduler.select(
                monday,
                monday.plusDays(6),
                4,
                prefs,
                emptySet(),
                emptySet(),
                true,
                null,
                monday.minusDays(1),
            )
        assertEquals(monday.plusDays(6), schedule.longRun())
        assertNotNull(schedule.quality())
        assertTrue(schedule.quality()!!.toEpochDay() - monday.minusDays(1).toEpochDay() >= 2)
        // Without the previous week's long run, Monday is still a valid choice, as before.
        val first =
            ConstraintScheduler.select(
                monday,
                monday.plusDays(6),
                4,
                prefs,
                emptySet(),
                emptySet(),
                true,
                null,
            )
        assertEquals(monday, first.quality())
    }
}
