package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*
import org.racedaydreams.domain.wellbeing.*

/** 0.42 B: a first 5 km (C1-05) and runs missed now and then. */
class FirstFiveK042Test {
    private val start = CalendarDates.of(2027, 1, 4)
    private val three = setOf(TUESDAY, THURSDAY, SUNDAY)

    private fun plan(
        weeks: Int,
        runs: List<ActivityRecord> = emptyList(),
        distance: RaceDistance = RaceDistance.FIVE_K,
        minutes: Int? = null,
        days: Set<DayOfWeek> = three,
        follow: RunFollowThrough? = null,
    ): Pair<TrainingPlan, PlanFeasibility.Assessment> {
        val goal =
            RaceGoal(distance, "First", start.plusDays(weeks * 7L - 1), GoalMode.FINISH, null)
        val prefs = CoachingFixtures.prefs(days, long = SUNDAY)
        val baseline = CoachingFixtures.derive(start, runs)
        val plan =
            OriginalTrainingPlanGenerator()
                .generate(
                    PlanRequest(
                        UserProfile(goal, prefs, false),
                        baseline,
                        start,
                        emptySet(),
                        emptyList(),
                        minutes,
                        "BALANCED",
                        PlanRequest.recentLongestKm(runs, start),
                        followThrough = follow,
                    )
                )
        return plan to assertNotNull(PlanFeasibility.assess(plan, goal, prefs, baseline))
    }

    /** The longest session of each week, in minutes. */
    private fun longest(plan: TrainingPlan): List<Int> =
        plan
            .workouts()
            .filter { it.category() != WorkoutCategory.RACE }
            .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
            .toList()
            .sortedBy { it.first }
            .map { (_, week) -> week.maxOf { (it.duration()!!.getSeconds() / 60).toInt() } }

    private fun runs(vararg minutes: Int, pace: Double, daysAgo: Int = 1) =
        minutes.mapIndexed { i, m ->
            CoachingFixtures.run(start.minusDays(daysAgo + i * 3L), m / pace, m.toLong())
        }

    @Test
    fun aBeginnerComesNearTheTimeTheRaceTakes() {
        for (weeks in listOf(8, 10, 12)) {
            val (plan, verdict) = plan(weeks)
            val long = longest(plan)
            assertTrue(long.max() in 35..40, "$weeks weeks: $long")
            assertTrue(long.first() <= 20, "$long")
            // Never more than three minutes beyond anything done before.
            for (i in 1 until long.size) assertTrue(
                long[i] <= long.take(i).max() + 6,
                "$weeks weeks: $long",
            )
            assertTrue(verdict.reasons().any { "before race day" in it }, "${verdict.reasons()}")
            // One session grows; the others stay short, and running without a break is not asked.
            assertTrue(
                plan
                    .workouts()
                    .filter { it.category() == WorkoutCategory.EASY_RUN }
                    .all { it.duration()!!.getSeconds() <= 30 * 60 }
            )
            assertTrue(
                plan.workouts().any { "walking" in (it.segments().getOrNull(1)?.guidance() ?: "") }
            )
        }
    }

    @Test
    fun aShortPlanSaysSoAndIsNotRushed() {
        val (plan, verdict) = plan(4)
        assertTrue(longest(plan).max() <= 29, "${longest(plan)}")
        assertTrue(
            verdict.reasons().any { "Plan to walk parts of it" in it },
            "${verdict.reasons()}",
        )
        // The runner's own time limit still counts.
        assertTrue(longest(plan(10, minutes = 25).first).max() <= 25)
    }

    @Test
    fun slowerAndReturningRunnersStartFromWhatTheyDo() {
        // A known slow pace makes the longest session longer, a quick one shorter, within limits.
        assertEquals(
            listOf(45, 45, 41, 35, 40),
            listOf(700.0, 570.0, 500.0, 330.0, null)
                .map(OriginalTrainingPlanGenerator::beginnerRaceMinutes),
        )
        val slow = longest(plan(12, runs(24, 22, 24, 23, 24, 22, 24, 24, pace = 9.5)).first)
        assertTrue(slow.max() in 40..45, "$slow")
        assertTrue(slow.first() <= 27, "$slow")
        // Someone whose last run was two months ago begins like a beginner.
        val back = longest(plan(8, runs(35, 35, 35, pace = 7.0, daysAgo = 60)).first)
        assertTrue(back.first() <= 20, "$back")
    }

    @Test
    fun longerRacesKeepTheirOwnLimits() {
        val ten = longest(plan(12, distance = RaceDistance.TEN_K).first)
        assertTrue(ten.max() in 35..50, "$ten")
        val (_, verdict) = plan(12, distance = RaceDistance.HALF_MARATHON)
        assertEquals(PlanFeasibility.Level.NOT_SUPPORTED, verdict.level())
    }

    // ---- Missed runs ----

    private fun planned(days: Set<DayOfWeek>) =
        (1..28)
            .map { start.minusDays(it.toLong()) }
            .filter { it.getDayOfWeek() in days }
            .map {
                PlannedWorkout("p$it", it, WorkoutCategory.EASY_RUN, 6.0, null, emptyList(), "")
            }

    private fun follow(
        days: Set<DayOfWeek>,
        checkIns: List<CheckIn> = emptyList(),
        missed: (PlannedWorkout, Int) -> Boolean,
    ): RunFollowThrough? {
        val asked = planned(days)
        val runs =
            asked
                .filterNot {
                    missed(it, ((start.toEpochDay() - 1 - it.date().toEpochDay()) / 7).toInt())
                }
                .map { CoachingFixtures.run(it.date(), 6.0, 38) }
        return RunFollowThrough.of(asked, runs, checkIns, start)
    }

    private val four = three + SATURDAY

    @Test
    fun onlyOccasionalMissesCount() {
        // One of four runs in each week.
        val one = assertNotNull(follow(four) { w, _ -> w.date().getDayOfWeek() == THURSDAY })
        assertEquals(24.0, assertNotNull(one.weeklyKm(18.0, 4)), .3)
        // Doing everything changes nothing, and missing never gives more than that.
        assertNull(assertNotNull(follow(four) { _, _ -> false }).weeklyKm(24.0, 4))
        // Two of four, an empty week or one of three every week is no longer occasional.
        assertNull(follow(four) { w, _ -> w.date().getDayOfWeek() in setOf(THURSDAY, TUESDAY) })
        assertNull(follow(four) { _, week -> week == 1 })
        assertNull(follow(three) { w, _ -> w.date().getDayOfWeek() == THURSDAY })
        // Illness, pain or strong tiredness: the plan starts from what was really run.
        for (feeling in listOf(Feeling.UNWELL, Feeling.PAIN, Feeling.SIGNIFICANT)) {
            val day = start.minusDays(9)
            val said = CheckIn("c", Instants.ofEpochSecond(day.toEpochDay() * 86400), day, feeling)
            assertNull(follow(four, listOf(said)) { w, _ -> w.date().getDayOfWeek() == THURSDAY })
        }
    }

    @Test
    fun thePlanKeepsTheLengthOfTheOtherRuns() {
        val history = CoachingFixtures.history(start.minusDays(1), 12, 18.0, 8.0, runsPerWeek = 3)
        fun first(follow: RunFollowThrough?) =
            plan(16, history, RaceDistance.TEN_K, days = four, follow = follow)
                .first
                .workouts()
                .filter { it.date().toEpochDay() < start.toEpochDay() + 7 }
                .sumOf { it.distanceKm()!! }
        val without = first(null)
        val with = first(RunFollowThrough(16, 12, 6.0, 18.0))
        assertTrue(with > without * 1.2 && with <= without * 1.34, "$without to $with")
    }
}
