package org.racedaydreams.coach

import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.application.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.PlanSchedule
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Status
import org.racedaydreams.storage.*

/**
 * 0.30 review: a change accepted after a check-in survives every way the programme can change. The
 * real commands run over a database file, which is closed and opened again after each action.
 */
class CarryOver030Test {
    private val monday = LocalDate.of(2027, 3, 1)
    private val now = Instant.parse("2027-03-01T09:00:00Z")
    private val ids = AtomicInteger()

    /** The day the app was last opened; saved versions carry its date, as they do on a phone. */
    private var opened = monday

    private fun tick() =
        now.plusSeconds(
            (opened.toEpochDay() - monday.toEpochDay()) * 86400L + ids.incrementAndGet()
        )

    private fun id() = "id-${ids.incrementAndGet()}"

    private inner class App(val db: SqlDatabase, val day: LocalDate, scope: CoroutineScope) {
        val season = SqliteSeason(db)
        val profiles = SqliteAthleteProfile(db) { day }
        val context = SqliteCoachingContext(db, ::tick, ::id)
        val coaching = SqliteCoachingRepository(db, ::tick, ::id, PortableLegacyStrengthFingerprint)
        val programming = SqliteStrengthProgramming(db, ::tick, { day })
        val activities = SqliteActivities(db, ::tick)

        fun read() =
            CoachUiState(
                loading = false,
                profile = profiles.load(),
                baseline =
                    RunnerBaseline.empty(now.minusSeconds(84L * 86400), now)
                        .copy(
                            weeklyDistanceKm = 32.0,
                            runsPerWeek = 4.0,
                            longestRunKm = 14.0,
                            consistentWeeks = 10,
                            manualRecordedAt = now,
                        ),
                currentPlan = coaching.current(),
                planVersions = coaching.versions(),
                workoutDecisions = context.sessionDecisions(),
                checkIns = season.checkIns(),
                adjustments = season.adjustments(),
                activities = activities.activities(),
                races = season.season().races,
            )

        val carry = CheckInCarryOver(season, coaching, programming, context, ::tick, { day }, ::id)
        val runner =
            CoachOperationRunner(scope, { read() }, Dispatchers.Unconfined, repair = carry::repair)
        val plans =
            RunningPlanCoordinator(
                SqliteRunningSupportArchives(db),
                runner,
                activities,
                profiles,
                coaching,
                context,
                ::tick,
                { day },
                ::id,
                { it.toString() },
                season,
                carry,
            )
        val checkIns =
            CheckInCoordinator(
                runner,
                season,
                coaching,
                programming,
                context,
                SqliteSettings(db),
                ::tick,
                { day },
                ::id,
            )
        val state
            get() = runner.current

        fun workouts() = coaching.current()!!.plan().workouts()

        fun on(date: LocalDate) = workouts().firstOrNull { it.date() == date }

        fun ok(work: () -> Unit) {
            work()
            assertNull(state.error)
        }
    }

    private val file = File.createTempFile("carry", ".db")

    @AfterTest fun clean() = file.delete().let {}

    /** One launch of the app: every value is read from the file again. */
    private fun launch(day: LocalDate = monday, block: App.() -> Unit) {
        opened = day
        val db = JdbcDatabase("jdbc:sqlite:${file.path}")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "carry")
            }
            App(db, day, scope).apply {
                runner.refresh()
                block()
            }
        } finally {
            scope.cancel()
            db.close()
        }
    }

    private fun goal(name: String, date: LocalDate) =
        RaceGoal(RaceDistance.HALF_MARATHON, name, date, GoalMode.FINISH, null)

    private fun race(id: String, date: LocalDate, priority: RacePriority = RacePriority.B) =
        SeasonRace(id, goal(id, date), priority)

    private val main = LocalDate.of(2027, 5, 30)

    private fun profile(vararg days: DayOfWeek) =
        UserProfile(
            goal("Main", main),
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                days.toSet(),
                days.size,
                DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private val usual =
        arrayOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    /** A generated programme, and the first day with a structured run in it. */
    private fun programme(): LocalDate {
        var hard: LocalDate? = null
        launch {
            profiles.save(profile(*usual))
            ok { plans.generatePlan() }
            hard = workouts().first { it.category() in structured }.date()
        }
        return hard!!
    }

    private val structured =
        setOf(
            WorkoutCategory.TEMPO_THRESHOLD_RUN,
            WorkoutCategory.INTERVALS,
            WorkoutCategory.RACE_PACE_RUN,
        )

    private fun accept(day: LocalDate, option: Option, feeling: Feeling = Feeling.SIGNIFICANT) =
        launch(day) {
            ok { checkIns.checkIn(feeling, emptySet()) }
            ok { checkIns.accept(on(day)!!.id(), option) }
        }

    @Test
    fun addingARaceAndRebuildingKeepTheEasierDayAndItsUndo() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            ok { plans.saveRace(race("Extra", day.plusDays(26))) }
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            ok { plans.updateForRaces() }
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            assertTrue(
                workouts().any { it.category() == WorkoutCategory.RACE && it.date() != main }
            )
            assertTrue(state.adjustments.single().isActive(day))
            ok { plans.generatePlan() }
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            val versions = coaching.versions().size
            // Opening the app again changes nothing more.
            ok { runner.refresh() }
            assertEquals(versions, coaching.versions().size)
            ok { checkIns.undo(state.adjustments.single().id) }
        }
        launch(day) {
            assertTrue(on(day)!!.category() in structured)
            // Undone is the runner's decision, so a later rebuild does not ease it again.
            ok { plans.generatePlan() }
            assertTrue(on(day)!!.category() in structured)
        }
    }

    @Test
    fun aChosenRestDayStaysFreeThroughARebuildAndACancelledRace() {
        val day = programme()
        launch(day) { ok { plans.saveRace(race("Other", main.minusDays(28), RacePriority.A)) } }
        launch(day) { ok { plans.generatePlan() } }
        launch(day) {
            ok { checkIns.checkIn(Feeling.UNWELL, emptySet()) }
            ok { checkIns.accept(on(day)!!.id(), Option.REST) }
        }
        launch(day) {
            val other = season.season().races.first { it.id == "Other" }
            ok { plans.saveRace(other.copy(state = RaceState.CANCELLED)) }
        }
        launch(day) {
            assertNull(on(day))
            ok { plans.generatePlan() }
        }
        launch(day) {
            assertNull(on(day))
            assertTrue(state.adjustments.single { it.targetDate == day }.isActive(day))
            ok { checkIns.undo(state.adjustments.single { it.targetDate == day }.id) }
            assertNotNull(on(day))
        }
    }

    @Test
    fun aMovedSessionKeepsItsChoiceAndASkippedOneSaysSo() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        var free = day
        launch(day) {
            free = (1L..5L).map { day.plusDays(it) }.first { on(it) == null }
            ok { plans.changeWorkout(on(day)!!.id(), free) }
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(free)!!.category())
            assertEquals(free, state.adjustments.single().targetDate)
            ok { checkIns.undo(state.adjustments.single().id) }
            assertTrue(on(free)!!.category() in structured)
            assertNull(on(day))
            ok { checkIns.accept(on(free)!!.id(), Option.EASY_INSTEAD) }
        }
    }

    /** FUNC-07: the page itself says what a move or skip did, because iPhone has no message bar. */
    @Test
    fun movingAndSkippingReportTheirResultToThePage() {
        val day = programme()
        launch(day) {
            val first = on(day)!!.id()
            val taken = (1L..7L).map { day.plusDays(it) }.first { on(it) != null }
            val told = mutableListOf<String>()
            runCatching {
                ok { plans.changeWorkout(first, taken, { told += "moved" }, { told += it }) }
            }
            assertEquals(listOf("A run is already planned on that date."), told)
            assertEquals(first, on(day)!!.id())
            told.clear()
            ok { plans.changeWorkout(first, null, { told += "skipped" }, { told += it }) }
            assertEquals(listOf("skipped"), told)
            assertNull(on(day))
        }
    }

    @Test
    fun aSessionTheNewProgrammeDropsIsExplainedAndHarderTrainingIsNotBroughtInQuietly() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        launch(day) {
            // Different days: nothing falls on the day any more, and tomorrow is a running day.
            val next = day.plusDays(1).dayOfWeek
            val days =
                (listOf(next) + DayOfWeek.values().filter { it != day.dayOfWeek && it != next })
                    .take(3)
            profiles.save(profile(*days.toTypedArray(), DayOfWeek.SUNDAY))
            ok { plans.generatePlan() }
        }
        launch(day) {
            val gone = state.adjustments.first { it.targetDate == day }
            assertEquals(Status.NOT_PLANNED, gone.status)
            assertFalse(gone.isActive(day))
            assertNull(on(day))
            assertFalse(on(day.plusDays(1))?.category() in structured)
            // A reminder cannot be undone, and coming back to the old days applies it again.
            checkIns.undo(gone.id)
            assertNotNull(state.error)
            profiles.save(profile(*usual))
            ok { plans.generatePlan() }
        }
        launch(day) {
            assertFalse(on(day)!!.category() in structured)
            assertTrue(state.adjustments.any { it.targetDate == day && it.isCurrent(day) })
        }
    }

    @Test
    fun aRaceOnTheDayIsNeverChangedAndCancellingItProtectsTheDayAgain() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        launch(day) {
            ok { plans.saveRace(race("Today", day, RacePriority.C)) }
            ok { plans.updateForRaces() }
        }
        launch(day) {
            assertEquals(WorkoutCategory.RACE, on(day)!!.category())
            assertEquals(Status.RACE_DAY, state.adjustments.single().status)
            val race = season.season().races.first { it.id == "Today" }
            ok { plans.saveRace(race.copy(state = RaceState.CANCELLED)) }
            ok { plans.generatePlan() }
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            assertTrue(state.adjustments.single().isActive(day))
        }
    }

    @Test
    fun anExpiredChoiceDoesNotReachIntoLaterTraining() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        val later = day.plusDays(1)
        launch(later) {
            ok { plans.generatePlan() }
            assertEquals(Status.AS_CHOSEN, state.adjustments.single().status)
            assertFalse(state.adjustments.single().isActive(later))
            assertTrue(workouts().any { it.category() in structured })
        }
    }

    @Test
    fun workInterruptedAfterAPlanWasSavedIsPutRightOnTheNextLaunch() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        launch(day) {
            // As any older or outside route would leave it: a newer plan without the choice.
            val current = coaching.current()!!
            val original =
                coaching.versions().first {
                    it.id() == state.adjustments.single().originalVersionId
                }
            coaching.saveCurrent(
                PlanVersion(
                    id(),
                    current.planId(),
                    current.version() + 1,
                    tick(),
                    "Other change",
                    current.goalSnapshot(),
                    "Evidence",
                    original.plan(),
                )
            )
        }
        launch(day) {
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
            assertTrue(state.adjustments.single().isActive(day))
        }
        // A failure while saving leaves both the plan and the choice as they were.
        launch(day) {
            val plan = coaching.current()
            val choice = season.adjustments()
            db.execute(
                "CREATE TRIGGER broken BEFORE INSERT ON wellbeing_adjustments BEGIN SELECT RAISE(ABORT,'stop'); END"
            )
            plans.generatePlan()
            assertNotNull(state.error)
            assertEquals(plan, coaching.current())
            assertEquals(choice, season.adjustments())
            db.execute("DROP TRIGGER broken")
            ok { plans.generatePlan() }
            assertEquals(WorkoutCategory.EASY_RUN, on(day)!!.category())
        }
    }

    @Test
    fun aBackupBringsBackTheChoiceAndItsUndo() {
        val day = programme()
        accept(day, Option.EASY_INSTEAD)
        launch(day) {
            ok { plans.generatePlan() }
            val bytes = SqliteApplicationBackup(db).encode(tick())
            val saved = season.adjustments()
            val plan = coaching.current()
            ok { checkIns.undo(state.adjustments.single().id) }
            SqliteDataLifecycle(db, file.parent, { "restored" }, ::id).restoreApplication(bytes)
            ok { runner.refresh() }
            assertEquals(saved, season.adjustments())
            assertEquals(plan, coaching.current())
        }
        launch(day) {
            ok { checkIns.undo(state.adjustments.single().id) }
            assertTrue(on(day)!!.category() in structured)
        }
    }

    private fun ran(id: String, date: LocalDate, km: Double, planned: String? = null) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            date.atTime(8, 0).toInstant(java.time.ZoneOffset.UTC),
            date.atTime(9, 0).toInstant(java.time.ZoneOffset.UTC),
            java.time.ZoneOffset.UTC,
            java.time.ZoneOffset.UTC,
            km * 1000,
            null,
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

    /** Due, completed, skipped and missed in the week from [start], as Progress counts them. */
    private fun App.adherence(start: LocalDate): DashboardAnalytics.PlanCompletion {
        val runs = activities.activities()
        return DashboardAnalytics.planCompletion(
            PlanSchedule.of(
                    coaching.versions(),
                    workouts(),
                    runs.mapNotNull { it.plannedWorkoutId() }.toSet(),
                )
                .workouts,
            runs,
            context.sessionDecisions(),
            DashboardAnalytics.Window(start, start.plusDays(6)),
            day,
        )
    }

    /**
     * 0.37 23F: one season as it is lived. Runs are done, missed, moved, skipped and added; races
     * are added, reordered and finished; the runner is unwell and comes back; the plan is rebuilt
     * and the phone replaced. What happened in the past never changes because of any of it.
     */
    @Test
    fun aSeasonKeepsItsHistoryThroughEveryChange() {
        val first = race("First", LocalDate.of(2027, 5, 9))
        val third = race("Third", LocalDate.of(2027, 5, 23))
        launch {
            profiles.save(profile(*usual))
            ok { plans.saveRace(first) }
            ok { plans.generatePlan() }
            val week = workouts().filter { it.date() < monday.plusDays(7) }
            assertEquals(4, week.size)
            activities.upsertManualActivity(ran("done", week[0].date(), 6.0, week[0].id()))
            activities.upsertManualActivity(ran("extra", monday, 4.0))
            ok { runner.refresh() }
        }
        val saturday = monday.plusDays(5)
        launch(saturday) {
            // Thursday was missed. Saturday's run is skipped by choice; Sunday's is still to come.
            ok { plans.changeWorkout(on(saturday)!!.id()) }
            assertEquals(DashboardAnalytics.PlanCompletion(2, 1, 1, 1), adherence(monday))
        }
        val second = monday.plusDays(7)
        val expected = DashboardAnalytics.PlanCompletion(3, 1, 1, 2)
        launch(second) {
            assertEquals(expected, adherence(monday))
            val tuesday = on(second.plusDays(1))!!
            ok { plans.changeWorkout(tuesday.id(), second.plusDays(2)) }
            assertEquals(tuesday.id(), on(second.plusDays(2))!!.id())
            // Another race and a new order of importance, then the plan is updated for them.
            ok { plans.saveRace(third) }
            ok { plans.saveRace(first.copy(priority = RacePriority.C)) }
            ok { plans.updateForRaces() }
            assertEquals(3, workouts().count { it.category() == WorkoutCategory.RACE })
            assertEquals(expected, adherence(monday))
        }
        val ill = second.plusDays(3)
        launch(ill) {
            ok { checkIns.checkIn(Feeling.UNWELL, emptySet()) }
            ok { checkIns.accept(on(ill)!!.id(), Option.REST) }
            assertNull(on(ill))
        }
        launch(ill) {
            // Opening the app again, or rebuilding, never repeats the choice or loses it.
            ok { plans.generatePlan() }
            assertNull(on(ill))
            assertEquals(1, season.adjustments().size)
            assertEquals(expected, adherence(monday))
        }
        val back = ill.plusDays(12)
        launch(back) {
            ok { plans.reportInterruption(ill, back, "Illness") }
            ok { checkIns.checkIn(Feeling.GOOD, emptySet()) }
            ok { plans.generatePlan() }
            assertEquals(1, season.adjustments().size)
            assertEquals(expected, adherence(monday))
            // Rest the runner accepted is not a missed run.
            assertEquals(1, adherence(second).skipped)
        }
        val after = first.goal.raceDate()!!.plusDays(1)
        launch(after) {
            activities.upsertManualActivity(ran("race", first.goal.raceDate()!!, 21.1))
            val finished =
                state.races
                    .single { it.id == "First" }
                    .copy(
                        state = RaceState.COMPLETED,
                        activityId = "race",
                        effort = RaceEffort.HARD,
                    )
            ok { plans.saveRace(finished) }
            ok { plans.updateForRaces() }
            val easyDays = workouts().filter { it.date() in after..after.plusDays(6) }
            assertTrue(easyDays.none { it.category() in structured })
            assertEquals(
                setOf(third.goal.raceDate(), main),
                workouts()
                    .filter { it.category() == WorkoutCategory.RACE && it.date() >= after }
                    .map { it.date() }
                    .toSet(),
            )
        }
        launch(after.plusDays(1)) {
            ok { plans.generatePlan() }
            // A finished race stays finished, and its result is not counted twice.
            assertEquals(RaceState.COMPLETED, state.races.single { it.id == "First" }.state)
            assertEquals(3, activities.activities().size)
            assertEquals(expected, adherence(monday))
            val bytes = SqliteApplicationBackup(db).encode(tick())
            val before =
                listOf(
                    coaching.versions(),
                    season.season().races,
                    season.adjustments(),
                    season.checkIns(),
                    context.sessionDecisions(),
                    activities.activities().map { it.id() to it.plannedWorkoutId() },
                    profiles.load(),
                )
            SqliteDataLifecycle(db, file.parent, { "restored" }, ::id).restoreApplication(bytes)
            ok { runner.refresh() }
            assertEquals(
                before,
                listOf(
                    coaching.versions(),
                    season.season().races,
                    season.adjustments(),
                    season.checkIns(),
                    context.sessionDecisions(),
                    activities.activities().map { it.id() to it.plannedWorkoutId() },
                    profiles.load(),
                ),
            )
        }
        launch(after.plusDays(1)) { assertEquals(expected, adherence(monday)) }
    }

    /**
     * FUNC-01: HYROX as the very first goal. The goal is saved without a race, nothing is planned
     * from a race that does not exist, and adding the race makes one goal and one programme.
     */
    @Test
    fun hyroxAsTheFirstGoalContinuesToOneRaceAndOneProgramme() {
        val answers =
            GoalSetup.first().let {
                GoalSetup(it, performanceEligible = false).choose(RaceDistance.HYROX)
            }
        launch {
            profiles.save(GoalSetup(answers, false).profile(day))
            ok { runner.refresh() }
        }
        launch {
            assertTrue(state.profile!!.needsHyroxRace())
            assertTrue(state.races.isEmpty())
            assertNull(state.currentPlan)
            val race =
                SeasonRace(
                    "hyrox",
                    RaceGoal(RaceDistance.HYROX, "City", day.plusWeeks(10), GoalMode.FINISH, null),
                    RacePriority.A,
                    hyrox =
                        org.racedaydreams.domain.hyrox.HyroxRace.starting(
                            org.racedaydreams.domain.hyrox.HyroxDivision.WOMEN
                        ),
                )
            ok { plans.saveRace(race) }
            assertEquals(listOf(race), state.races)
            ok { plans.generatePlan() }
        }
        launch {
            val profile = state.profile!!
            assertFalse(profile.needsHyroxRace())
            assertEquals(RaceDistance.HYROX, profile.raceGoal().distance())
            assertEquals(day.plusWeeks(10), profile.raceGoal().raceDate())
            assertEquals(1, state.races.size)
            assertEquals(1, state.planVersions.size)
            assertEquals(answers.runningDays, profile.preferences().runningDays())
            assertTrue(workouts().any { it.category() == WorkoutCategory.RACE })
            val strides = workouts().flatMap { it.segments() }.mapNotNull { it.strideText() }
            assertTrue(strides.all { it == "6 × 20-second strides" })
        }
    }
}
