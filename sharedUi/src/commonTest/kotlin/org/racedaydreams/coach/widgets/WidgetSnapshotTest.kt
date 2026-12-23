package org.racedaydreams.coach.widgets

import kotlin.test.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment

/** The facts behind each page, from the same records Home, Calendar and Progress use. */
class WidgetSnapshotTest {
    // A Wednesday.
    private val date = CalendarDates.of(2026, 12, 23)
    private val day = date.toEpochDay()
    private val monday = date.minusDays(2)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun run(id: String, on: LocalDate, km: Double? = 8.0) =
        PlannedWorkout(
            id,
            on,
            WorkoutCategory.EASY_RUN,
            km,
            if (km == null) Durations.ofMinutes(40) else null,
            emptyList(),
            "",
        )

    private fun at(on: LocalDate, hour: Int = 12) =
        Instants.ofEpochSecond(on.toEpochDay() * 86_400 + hour * 3600)

    private fun recorded(id: String, on: LocalDate, metres: Double?, planned: String? = null) =
        ActivityRecord(
            id,
            SourceIdentity("health-connect", id, null),
            at(on),
            at(on, 13),
            utc,
            utc,
            metres,
            Durations.ofMinutes(40),
            null,
            null,
            null,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    private fun plan(units: UnitSystem, vararg workouts: PlannedWorkout) =
        PlanVersion(
            "version",
            "plan",
            1,
            at(monday),
            "",
            UserProfile(
                RaceGoal(RaceDistance.HALF_MARATHON, "", null, GoalMode.FINISH, null),
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    DayOfWeek.entries.toSet(),
                    4,
                    DayOfWeek.SUNDAY,
                    emptySet(),
                    ScheduleType.FIXED,
                    units,
                ),
                false,
            ),
            "",
            TrainingPlan(
                "plan",
                monday.minusDays(28),
                monday.plusDays(55),
                emptyList(),
                workouts.toList(),
            ),
        )

    private fun state(
        vararg workouts: PlannedWorkout,
        units: UnitSystem = UnitSystem.METRIC,
    ): CoachUiState {
        val plan = plan(units, *workouts)
        return CoachUiState(loading = false, currentPlan = plan, profile = plan.goalSnapshot())
    }

    private inline fun <reified T : WidgetScene> CoachUiState.page(
        page: WidgetPage,
        ahead: Int = 0,
    ): T? {
        val load = WidgetSnapshot.build(this, day, "UTC")
        assertEquals(load, WidgetSnapshot.decode(load.encode()))
        return load.scene(load.days[ahead], page) as T?
    }

    private val week =
        arrayOf(
            run("mon", monday),
            run("wed", date, 10.0),
            run("fri", date.plusDays(2), 6.0),
            run("sun", date.plusDays(4), 14.0),
        )

    @Test
    fun runningWeekUsesTheRecordedTotalAndTheCurrentPlan() {
        val state = state(*week).copy(activities = listOf(recorded("a", monday, 8_200.0, "mon")))
        val shown = state.page<WidgetScene.Week>(WidgetPage.RUN_WEEK)!!
        assertEquals(
            listOf("8.2", "km", "of 38 km planned"),
            listOf(shown.done, shown.unit, shown.target),
        )
        assertEquals(listOf("1 of 4 runs", "Next run today"), listOf(shown.sessions, shown.next))
        assertEquals(38.0, shown.of)
        assertEquals(
            "Next run tomorrow",
            state.page<WidgetScene.Week>(WidgetPage.RUN_WEEK, 3)?.next,
        )
        // Next week starts from nothing and has no plan here.
        assertNull(state.page<WidgetScene.Week>(WidgetPage.RUN_WEEK, 5))
        val miles =
            state(*week, units = UnitSystem.IMPERIAL).page<WidgetScene.Week>(WidgetPage.RUN_WEEK)!!
        assertEquals("of 23.6 mi planned", miles.target)
    }

    @Test
    fun aTimedRunLeavesOutTheDistanceTargetAndSkippedRunsDoNotCount() {
        val timed = state(*week, run("tue", monday.plusDays(1), null))
        val shown = timed.page<WidgetScene.Week>(WidgetPage.RUN_WEEK)!!
        assertEquals(listOf("", "0 of 5 runs"), listOf(shown.target, shown.sessions))
        assertEquals(0.0, shown.of)
        val skip =
            WorkoutDecision("s", "sun", "v", date, null, WorkoutDecision.Kind.SKIPPED, at(date))
        val skipped = state(*week).copy(workoutDecisions = listOf(skip))
        assertEquals(
            "of 24 km planned",
            skipped.page<WidgetScene.Week>(WidgetPage.RUN_WEEK)?.target,
        )
    }

    @Test
    fun weekPlanHidesMissedSessionsAndCountsWhatIsLeft() {
        val race = race("race", date.plusDays(4), RacePriority.A)
        val state = state(*week.dropLast(1).toTypedArray()).copy(races = listOf(race))
        val shown = state.page<WidgetScene.Plan>(WidgetPage.WEEK_PLAN)!!
        assertEquals("21–27 Dec", shown.title)
        assertTrue(shown.cells.first().marks.isEmpty())
        assertEquals("2 sessions and a race left", shown.summary(day))
        assertEquals("a race left", shown.summary(day + 3))
        assertEquals("MTWTFSS", shown.cells.joinToString("") { it.letter })
        assertNull(state.page<WidgetScene.Plan>(WidgetPage.WEEK_PLAN, 5))
    }

    private fun race(
        id: String,
        on: LocalDate,
        priority: RacePriority,
        state: RaceState = RaceState.UPCOMING,
    ) = SeasonRace(id, RaceGoal(RaceDistance.TEN_K, id, on, GoalMode.FINISH, null), priority, state)

    @Test
    fun racesFollowTheSeasonAndCancelledOnesLeave() {
        val near = race("near", date.plusDays(3), RacePriority.C)
        val main = race("main", date.plusDays(30), RacePriority.A)
        val state = state(*week).copy(races = listOf(near, main))
        val load = WidgetSnapshot.build(state, day, "UTC")
        assertEquals(listOf("near", "main"), load.races.map { it.id })
        assertEquals("main", load.days[0].mainRace)
        assertEquals(listOf(2, 14), load.races.map { it.window })
        val cancelled = race("main", main.date, RacePriority.A, RaceState.CANCELLED)
        val without = WidgetSnapshot.build(state.copy(races = listOf(near, cancelled)), day, "UTC")
        assertEquals("near", without.days[0].mainRace)
        assertNull(without.days[4].mainRace)
        val raceDay = load.days[3]
        assertEquals(WidgetSport.RACE, raceDay.idle.items.first().sport)
        assertFalse(WidgetSnapshot.sameEvidence(state, state.copy(races = listOf(near))))
    }

    @Test
    fun anAcceptedEasingShowsAndUndoingItRestoresTheSession() {
        val change =
            AcceptedAdjustment(
                "x",
                "check",
                at(date),
                AcceptedAdjustment.Target.RUN,
                "wed",
                date,
                AcceptedAdjustment.Option.SHORTER,
            )
        val state = state(*week).copy(adjustments = listOf(change))
        val item = state.page<WidgetScene.Day>(WidgetPage.DAY)!!.items.single()
        assertEquals(WidgetMark.EASED, item.mark)
        assertEquals("Eased after your check-in", item.detail)
        val undone = state.copy(adjustments = listOf(change.copy(reversed = true)))
        assertEquals(
            WidgetMark.PLANNED,
            undone.page<WidgetScene.Day>(WidgetPage.DAY)!!.items.single().mark,
        )
        assertFalse(WidgetSnapshot.sameEvidence(state, undone))
    }

    @Test
    fun boulderingShowsTheLastClimbAndUnsentProjects() {
        fun problem(id: String, attempts: Int, outcome: ClimbOutcome) =
            ClimbingProblem(id, ClimbingGrade(GradeSystem.V_SCALE, "V4"), attempts, outcome)
        val session =
            ClimbingSession(
                "s",
                at(date.minusDays(4)),
                utc,
                95 * 60,
                "",
                "private",
                listOf(
                    problem("a", 14, ClimbOutcome.NOT_SENT),
                    problem("b", 1, ClimbOutcome.FLASH),
                    problem("c", 3, ClimbOutcome.SEND),
                ),
            )
        fun project(id: String, problem: String, archived: Boolean = false) =
            ClimbingProject(
                id,
                "Project $id",
                null,
                "",
                "",
                at(date),
                archived,
                listOf(ClimbingProblemRef("s", problem)),
            )
        val state =
            state()
                .copy(
                    climbingSessions = listOf(session),
                    climbingProjects =
                        listOf(
                            project("open", "a"),
                            project("sent", "c"),
                            project("old", "b", true),
                        ),
                    plannedClimbs = listOf(PlannedClimb("p", date.plusDays(2), "private")),
                )
        val shown = state.page<WidgetScene.Climb>(WidgetPage.CLIMB_PROGRESS)!!
        assertEquals(2, shown.sends)
        assertEquals("1 flash · 1 h 35 min", shown.detail)
        assertEquals(listOf("Sat 19 Dec", "Fri 25 Dec"), listOf(shown.last, shown.next))
        assertEquals(
            listOf("Project open" to "14 attempts"),
            shown.projects.map { it.name to it.attempts },
        )
        assertFalse("private" in WidgetSnapshot.build(state, day, "UTC").encode())
        assertNull(state().page<WidgetScene.Climb>(WidgetPage.CLIMB_PROGRESS))
    }

    @Test
    fun finishingTheDayLeadsToTheSportFinishedLast() {
        val state = state(*week).copy(activities = listOf(recorded("a", date, 10_000.0, "wed")))
        val today = WidgetSnapshot.build(state, day, "UTC").days[0]
        assertTrue(today.started && today.left.isEmpty())
        assertEquals(WidgetPage.RUN_WEEK, today.after.first())
        assertEquals(emptyList(), WidgetSnapshot.build(state, day, "UTC").days[2].after)
    }

    @Test
    fun aBusySeasonStaysWellInsideTheFileLimit() {
        val runs = (0L..40L).map { run("workout-identity-$it", monday.plusDays(it)) }
        val races =
            (1L..30L).map {
                race("A long race name number $it", date.plusDays(it * 2), RacePriority.B)
            }
        val state = state(*runs.toTypedArray()).copy(races = races)
        val bytes = WidgetSnapshot.build(state, day, "UTC").encode().encodeToByteArray().size
        assertTrue(bytes < WidgetSnapshot.MAX_BYTES / 2, "$bytes bytes")
    }
}
