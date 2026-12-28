package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.BaselineConfidence
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.presentation.*
import org.racedaydreams.domain.time.*

/** 0.37 (DATA-01, UX-02): what counts against a plan, and what never does. */
class Adherence037Test {
    private val monday = CalendarDates.of(2026, 11, 16)
    private val saturday = monday.plusDays(5)
    private val sunday = monday.plusDays(6)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun at(date: LocalDate, hour: Int = 12) =
        Instants.ofEpochSecond(date.toEpochDay() * 86400 + hour * 3600)

    private fun workout(id: String, date: LocalDate, km: Double = 10.0) =
        PlannedWorkout(id, date, WorkoutCategory.EASY_RUN, km, null, emptyList(), "")

    private val profile =
        UserProfile(
            RaceGoal(RaceDistance.FIVE_K, "", null, GoalMode.FINISH, null),
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                3,
                DayOfWeek.FRIDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun version(id: String, created: Instant, vararg workouts: PlannedWorkout) =
        PlanVersion(
            id,
            "plan-$id",
            1,
            created,
            "",
            profile,
            "",
            TrainingPlan(
                "plan-$id",
                monday.minusDays(28),
                monday.plusDays(60),
                emptyList(),
                workouts.toList(),
            ),
        )

    private fun run(
        id: String,
        date: LocalDate,
        km: Double,
        hour: Int = 9,
        planned: String? = null,
    ) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            at(date, hour),
            at(date, hour + 1),
            utc,
            utc,
            km * 1000,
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

    private fun week(
        versions: List<PlanVersion>,
        runs: List<ActivityRecord>,
        today: LocalDate,
        decisions: List<WorkoutDecision> = emptyList(),
    ): DashboardAnalytics.PlannedWeek? {
        val schedule =
            PlanSchedule.of(
                versions,
                emptyList(),
                runs.mapNotNull { it.plannedWorkoutId() }.toSet(),
            ) {
                CalendarDates.atOffset(it, utc)
            }
        return DashboardAnalytics.plannedWeek(
            schedule.workouts,
            runs,
            decisions,
            today,
            schedule.beganInWeek(monday),
        )
    }

    @Test
    fun runsBeforeTheFirstPlanDoNotCountTowardsIt() {
        val plan = version("a", at(saturday), workout("sat", saturday), workout("sun", sunday, 7.2))
        val before = listOf(run("r1", monday, 8.0), run("r2", saturday, 6.5, hour = 8))
        val fresh = assertNotNull(week(listOf(plan), before, saturday))
        assertEquals(17_200.0, assertNotNull(fresh.targetMetres), .1)
        assertEquals(0.0, fresh.metres)
        assertEquals(saturday, fresh.since)
        // The athlete may link an earlier run to a planned one; a later run always counts.
        val linked = before.take(1) + run("r2", saturday, 6.5, 8, "sat") + run("r3", sunday, 7.0, 9)
        val after = assertNotNull(week(listOf(plan), linked, sunday))
        assertEquals(13_500.0, after.metres)
        assertEquals(1, after.completed)
    }

    /** Rest accepted once and carried through a rebuilt plan is one rested day, not two. */
    @Test
    fun restCarriedThroughARebuildIsCountedOnce() {
        fun rest(id: String, hour: Int) =
            WorkoutDecision(
                "d-$id",
                id,
                "v",
                saturday,
                null,
                WorkoutDecision.Kind.SKIPPED,
                at(monday, hour),
            )
        val plan = version("a", at(monday.minusDays(7)), workout("sun", sunday))
        val twice = listOf(rest("first", 9), rest("rebuilt", 10))
        assertEquals(1, assertNotNull(week(listOf(plan), emptyList(), sunday, twice)).skipped)
        val window = DashboardAnalytics.Window(monday, sunday)
        fun skipped(vararg asked: PlannedWorkout) =
            DashboardAnalytics.planCompletion(asked.toList(), emptyList(), twice, window, sunday)
                .skipped
        assertEquals(1, skipped(workout("sun", sunday)))
        // Undone, the plan asks for the day again.
        assertEquals(0, skipped(workout("again", saturday), workout("sun", sunday)))
    }

    @Test
    fun aRebuiltPlanKeepsWhatTheEarlierOneAskedAndAsksNothingOfThePast() {
        val old =
            version(
                "a",
                at(monday.minusDays(20)),
                workout("tue", monday.plusDays(1)),
                workout("thu", monday.plusDays(3)),
                workout("old-sun", sunday),
            )
        // The new version repeats Monday, which had already gone by.
        val new = version("b", at(saturday), workout("mon", monday), workout("new-sun", sunday))
        val runs = listOf(run("r", monday.plusDays(1), 10.0, planned = "tue"))
        val week = assertNotNull(week(listOf(new, old), runs, saturday))
        assertEquals(3, week.sessions)
        assertEquals(1, week.completed)
        assertEquals(1, week.remaining)
        assertNull(week.since)
        assertEquals(10_000.0, week.metres)
    }

    @Test
    fun aMovedWorkoutIsAskedForOnce() {
        val old = version("a", at(monday.minusDays(20)), workout("w", monday.plusDays(1)))
        val new = version("b", at(monday.plusDays(2)), workout("w", sunday))
        val week = assertNotNull(week(listOf(old, new), emptyList(), saturday))
        assertEquals(1, week.sessions)
        assertEquals(1, week.remaining)
    }

    @Test
    fun acceptedGymRestIsNeverMissed() {
        val window = DashboardAnalytics.Window(monday, sunday)
        val scheduled = listOf("a" to monday, "b" to monday.plusDays(2), "c" to sunday)
        val result =
            DashboardAnalytics.programmeCompletion(
                scheduled,
                setOf("a"),
                window,
                saturday,
                rested = setOf("b"),
            )
        assertEquals(DashboardAnalytics.PlanCompletion(1, 1, 1, 0), result)
    }

    private fun review(
        version: PlanVersion,
        today: LocalDate,
        runs: List<ActivityRecord> = emptyList(),
        decisions: List<WorkoutDecision> = emptyList(),
        rested: Set<String> = emptySet(),
    ) =
        WeeklyCoaching.review(
            version,
            listOf(version),
            runs,
            emptyList(),
            emptyList(),
            emptyList(),
            today,
            null,
            decisions,
            BaselineConfidence.LOW,
            emptyList(),
            rested,
        )

    @Test
    fun theReviewSaysWhenNothingWasPlannedAndWhatWasDone() {
        val next = monday.plusDays(7)
        val plan = version("a", at(next), workout("w", next.plusDays(1)))
        val review = review(plan, next, listOf(run("r", monday, 35.1)))
        assertEquals(0, review.planned())
        assertEquals(35.1, review.kilometres(), .01)
        assertEquals(
            WeeklyReviewData.NOTHING_PLANNED,
            WeeklyReviewData.of(review).headline(review.completed(), planned = review.planned()),
        )
        val home = HomeCoachingSummary.from(review, lastWeek = "1 run (35.1 km)")
        assertEquals("No runs were planned last week", home.title())
        assertEquals("You did 1 run (35.1 km).", home.observations()!!.first())
        val without = HomeCoachingSummary.from(null, lastWeek = "2 strength workouts")
        assertEquals("Training without a running plan", without.title())
        assertNull(without.recommendation())
    }

    @Test
    fun restTheAthleteAcceptedLeavesTheReview() {
        val next = monday.plusDays(7)
        val plan =
            version(
                "a",
                at(monday.minusDays(20)),
                workout("x", monday.plusDays(1)),
                workout("y", monday.plusDays(3)),
            )
        val runs = listOf(run("r", monday.plusDays(1), 10.0, planned = "x"))
        val skip =
            WorkoutDecision(
                "d",
                "y",
                "a",
                monday.plusDays(3),
                null,
                WorkoutDecision.Kind.SKIPPED,
                at(monday.plusDays(3)),
            )
        assertEquals(2, review(plan, next, runs, listOf(skip)).planned())
        assertEquals(1, review(plan, next, runs, listOf(skip), setOf("y")).planned())
    }

    @Test
    fun recordedTrainingReadsPlainly() {
        fun km(m: Double) = "${m / 1000} km"
        assertEquals(
            "4 runs (35.1 km) and 2 strength workouts",
            RecordedTraining(4, 35_100.0, 2).text(::km),
        )
        assertEquals("1 strength workout", RecordedTraining(0, null, 1).text(::km))
        assertNull(RecordedTraining(0, null, 0).text(::km))
    }
}
