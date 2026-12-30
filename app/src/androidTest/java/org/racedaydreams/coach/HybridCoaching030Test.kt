package org.racedaydreams.coach

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.*
import java.time.temporal.ChronoUnit
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.data.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.reminders.EveningReminders
import org.racedaydreams.storage.*

/**
 * 0.30 journeys through the real activity and database, closing the activity wherever a choice is
 * saved. Synthetic data. Each step also leaves a screenshot of the whole device screen.
 */
@RunWith(AndroidJUnit4::class)
class HybridCoaching030Test {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val database
        get() = AndroidSqlConnection.forApplication(context.applicationContext as Application)

    private val season
        get() = SqliteSeason(database)

    private val today = LocalDate.now()
    private var scenario: ActivityScenario<CoachActivity>? = null

    @Before fun clear() = reset()

    @After
    fun close() {
        scenario?.close()
        scenario = null
        reset()
    }

    private fun reset() {
        EveningReminders(context, FeatureStore(context)).cancelAllScheduled()
        SqliteUserPreferencesRepository(context).clear()
    }

    private fun launch() {
        scenario?.close()
        scenario = ActivityScenario.launch(CoachActivity::class.java)
    }

    private fun back() = scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun await(text: String, substring: Boolean = false) =
        compose.waitUntil(60_000) {
            compose
                .onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

    private fun awaitTag(tag: String) =
        compose.waitUntil(60_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }

    /** The control named [text]: its own label, or the innermost row that holds it. */
    private fun click(text: String) {
        val own = hasText(text) and hasClickAction() and isEnabled()
        val row = hasAnyDescendant(hasText(text)) and hasClickAction() and isEnabled()
        compose.waitUntil(60_000) {
            compose.onAllNodes(own or row).fetchSemanticsNodes().isNotEmpty()
        }
        val named = compose.onAllNodes(own)
        val target =
            if (named.fetchSemanticsNodes().isNotEmpty()) named.onFirst()
            else compose.onAllNodes(row).onLast()
        target.bring().performClick()
    }

    private fun clickTag(tag: String) {
        compose.waitUntil(60_000) {
            compose.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithTag(tag).onFirst().bring().performClick()
    }

    /** Dialog buttons and tabs are already in view and have nothing to scroll. */
    private fun SemanticsNodeInteraction.bring() = apply {
        try {
            performScrollTo()
        } catch (_: AssertionError) {}
    }

    private fun tab(text: String) {
        await(text)
        compose.onNode(hasText(text) and isSelectable()).performClick()
    }

    private fun waitFor(what: () -> Boolean) = compose.waitUntil(60_000) { what() }

    private fun race(id: String, weeks: Long, priority: RacePriority) =
        SeasonRace(
            id,
            RaceGoal(
                RaceDistance.HALF_MARATHON,
                "$id Half",
                today.plusWeeks(weeks),
                GoalMode.FINISH,
                null,
            ),
            priority,
        )

    private fun seed(races: List<SeasonRace>) {
        val rest = today.plusDays(2).dayOfWeek
        val gym = setOf(today.dayOfWeek, today.plusDays(3).dayOfWeek)
        val running = DayOfWeek.values().filter { it != rest }.toSet()
        val main = RaceSeason(races).primary(today)!!
        val profile =
            UserProfile(
                main.goal,
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    running,
                    running.size,
                    today.plusDays(5).dayOfWeek,
                    gym,
                    ScheduleType.FIXED,
                    UnitSystem.METRIC,
                ),
                false,
            )
        SqliteUserPreferencesRepository(context).save(profile)
        // Saving the goal already created its race; the others are added to the season.
        val saved = season.season().races.single()
        races.forEach { season.saveRace(if (it.id == main.id) it.copy(id = saved.id) else it, today) }
        fun run(id: String, days: Long, kind: WorkoutCategory, km: Double) =
            PlannedWorkout(id, today.plusDays(days), kind, km, null, emptyList(), "Planned")
        val runs =
            listOf(
                run("a", 0, WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0),
                run("b", 1, WorkoutCategory.EASY_RUN, 6.0),
                run("c", 3, WorkoutCategory.EASY_RUN, 6.0),
                run("d", 5, WorkoutCategory.LONG_RUN, 14.0),
            ) +
                races.map {
                    PlannedWorkout(
                        "race-${it.id}",
                        it.date,
                        WorkoutCategory.RACE,
                        it.distance.kilometres(),
                        null,
                        emptyList(),
                        "Race",
                    )
                }
        CoachingStore(context)
            .saveCurrent(
                PlanVersion(
                    "seed",
                    "plan",
                    1,
                    Instant.now().minusSeconds(60),
                    "Seed",
                    profile,
                    "Synthetic",
                    TrainingPlan("plan", today, races.maxOf { it.date }, emptyList(), runs),
                )
            )
    }

    private fun PlannedWorkout.withDistance(km: Double) =
        PlannedWorkout(id(), date(), category(), km, duration(), segments(), note() ?: "")

    private fun runs() = CoachingStore(context).current()!!.plan().workouts()

    private fun seedThreeRacesAndAClimb() {
        seed(
            listOf(
                race("Spring", 8, RacePriority.B),
                race("City", 9, RacePriority.A),
                race("Coast", 16, RacePriority.B),
            )
        )
        season.saveClimb(PlannedClimb("climb", today.plusDays(1)))
    }

    @Test
    fun aRunnerWithThreeRacesChecksInChangesTodayAndTakesItBack() {
        seedThreeRacesAndAClimb()
        launch()
        await("Not feeling 100%?")
        capture("01-home-hybrid-day")
        // UX26-004: a chosen strength day is an intention with a direct next step.
        compose.onNodeWithText("Create gym programme").bring().assertExists()
        capture("02-home-intended-strength-day")

        val before = runs()
        click("Not feeling 100%?")
        clickTagless("Very tired")
        capture("03-check-in")
        clickTag("check-in-save")
        awaitTag("check-in-EASY_INSTEAD")
        assertEquals(before, runs())
        capture("04-check-in-suggestions")
        clickTag("check-in-EASY_INSTEAD")
        waitFor { season.adjustments().size == 1 }
        assertEquals(WorkoutCategory.EASY_RUN, runs().first { it.id() == "a" }.category())
        assertEquals(before.drop(1), runs().drop(1))
        awaitTag("check-in-undo")
        waitFor {
            compose.onAllNodesWithText("Changed. You can undo", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithTag("check-in-undo").bring()
        capture("05-check-in-accepted")

        // The choice is there after a restart, named on Home, and can be taken back.
        launch()
        await("Changed after your check-in")
        compose.onNodeWithText("See or undo").bring()
        capture("06-home-after-change")

        // A programme rebuilt with a different session that day keeps today easy and says so.
        val rebuilt = before.map { if (it.id() == "a") it.withDistance(9.0) else it }
        val store = CoachingStore(context)
        val current = store.current()!!
        store.saveCurrent(
            PlanVersion(
                "rebuilt", current.planId(), current.version() + 1, Instant.now(), "Rebuilt",
                current.goalSnapshot(), "Synthetic",
                TrainingPlan(
                    current.planId(), current.plan().startDate(), current.plan().endDate(),
                    emptyList(), rebuilt,
                ),
            )
        )
        launch()
        await("Changed after your check-in")
        waitFor { runs().first { it.id() == "a" }.category() == WorkoutCategory.EASY_RUN }
        click("See or undo")
        await("Your programme changed", substring = true)
        compose.onNodeWithTag("check-in-undo").bring()
        capture("20-change-kept-after-a-new-programme")
        clickTag("check-in-undo")
        waitFor { season.adjustments().single().reversed }
        waitFor {
            compose.onAllNodesWithTag("check-in-undo").fetchSemanticsNodes().isEmpty()
        }
        capture("21-change-undone")
        assertEquals(rebuilt, runs())
    }

    @Test
    fun everySportSharesTheCalendarAndEveryRaceIsInOnePlace() {
        seedThreeRacesAndAClimb()
        launch()
        tab("Calendar")
        click("Week")
        // The climb is tomorrow, which on a Sunday is in the next week.
        if (today.dayOfWeek == DayOfWeek.SUNDAY) {
            compose.onNodeWithContentDescription("Next week").bring().performClick()
        }
        await("Bouldering", substring = true)
        compose.onAllNodesWithText("Bouldering", substring = true).onFirst().bring()
        capture("15-calendar-three-sports")

        // The same season, seen from Your races.
        launch()
        clickTag("home-races")
        await("falls in the recovery", substring = true)
        click("Your options")
        await("Nothing changes unless you change it.")
        compose.onNodeWithText("Nothing changes unless you change it.").bring()
        capture("08-race-conflict")
        compose.onAllNodesWithText("Edit race").onLast().bring()
        capture("07-races")
        compose.onAllNodesWithText("Edit race").onFirst().bring()
        click("Edit race")
        await("Save race")
        compose.onNodeWithText("B · Important").bring()
        capture("09-edit-race-priority")
        assertEquals(3, season.season().races.size)
    }

    @Test
    fun aClimberPlansLogsAndFollowsAProjectAcrossSessions() {
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
        val start = Instant.now().minus(4, ChronoUnit.DAYS)
        val grade = ClimbingGrade.of(GradeSystem.V_SCALE, "V5")
        SqliteClimbing(database)
            .saveNew(
                ClimbingSession(
                    "first",
                    start,
                    ZoneOffset.UTC,
                    3600,
                    "Gym",
                    "",
                    listOf(ClimbingProblem("p1", grade, 6, ClimbOutcome.NOT_SENT, "Blue slab")),
                )
            )
        launch()
        click("Climb")
        click("Plan a day")
        clickTag("plan-climb-save")
        waitFor { season.climbs().size == 1 }
        launch()
        click("Climb")
        click("Start one")
        clickTag("climbing-new-project")
        awaitTag("project-name")
        compose.onNodeWithTag("project-name").performTextInput("Blue slab")
        capture("10-new-project")
        clickTag("project-save")
        waitFor { season.projects().size == 1 }
        val project = season.projects().single()
        season.saveProject(project.copy(problems = listOf(ClimbingProblemRef("first", "p1"))))

        launch()
        await("Climb")
        capture("11-home-climbing-day")
        click("Climb")
        click("Start bouldering session")
        clickTag("climbing-add-problem")
        // Nothing is chosen for the climber, and nothing can be saved until it is (C1-12).
        awaitTag("outcome-FLASH")
        compose.onNodeWithTag("outcome-FLASH").bring().assertIsNotSelected()
        compose.onNodeWithTag("climbing-save-problem").assertIsNotEnabled()
        compose.onNodeWithTag("outcome-FLASH").performClick().assertIsSelected()
        capture("12-flash-chosen")
        clickTag("problem-project-${project.id}")
        // This one was tried before, so the same single try is a send.
        compose.onNodeWithTag("outcome-FLASH").bring().assertIsNotEnabled()
        compose.onNodeWithTag("outcome-SEND").bring().assertIsSelected()
        capture("13-send-of-a-known-project")
        clickTag("climbing-save-problem")
        waitFor { SqliteClimbing(database).draft()?.problems?.size == 1 }

        launch()
        click("Review session")
        click("Resume session")
        click("Finish and review")
        awaitTag("climbing-save-session")
        compose.onNodeWithTag("climbing-minutes").bring().performTextReplacement("60")
        clickTag("climbing-save-session")
        waitFor { SqliteClimbing(database).sessions().size == 2 }
        // The planned day is linked to what was climbed, never counted twice.
        waitFor { season.climbs().single().state == PlannedClimb.State.COMPLETED }

        launch()
        click("Climb")
        clickTag("climbing-project-${project.id}")
        await("Recorded attempts")
        await("after 7 recorded attempts", substring = true)
        capture("14-project-history")
    }

    /** Radio rows merge their label, so any selectable with this text will do. */
    private fun clickTagless(text: String) {
        compose.waitUntil(60_000) {
            compose
                .onAllNodes(hasText(text, substring = true) and isSelectable())
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose
            .onAllNodes(hasText(text, substring = true) and isSelectable())
            .onFirst()
            .bring()
            .performClick()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        // The slow emulator draws the last frame after Compose is idle.
        Thread.sleep(800)
        val image =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .uiAutomation
                .takeScreenshot() ?: return
        val folder =
            java.io.File(context.getExternalFilesDir(null), "hybrid-coaching-0.30").apply {
                mkdirs()
            }
        java.io.File(folder, "$name.png").outputStream().use {
            image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
