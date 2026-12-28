package org.racedaydreams.coach

import android.content.Context
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import java.util.EnumSet
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.GoalMode
import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.ScheduleType
import org.racedaydreams.domain.TrainingPreferences
import org.racedaydreams.domain.TrainingStrategy
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PerformanceDistance
import org.racedaydreams.domain.activity.ResultSource
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.reminders.EveningReminders

/** Tests the real Compose/retained-View boundary with isolated synthetic local fixtures. */
@RunWith(AndroidJUnit4::class)
class CoachOnboardingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private var scenario: ActivityScenario<CoachActivity>? = null

    @Before
    fun clearFixture() {
        // JUnit runs on the instrumentation thread, not the UI thread. No health provider is
        // queried or seeded, and the app remains usable regardless of provider availability.
        val store = FeatureStore(context)
        EveningReminders(context, store).cancelAllScheduled()
        SqliteUserPreferencesRepository(context).clear()
    }

    @After
    fun closeFixture() {
        scenario?.close()
        scenario = null
        EveningReminders(context, FeatureStore(context)).cancelAllScheduled()
        SqliteUserPreferencesRepository(context).clear()
    }

    @Test
    fun canContinueWithoutHealthAndSaveGoalThroughExistingForm() {
        launch()
        continueToGoals()
        repeat(3) { index -> continueTo(index + 2) }
        saveGoal()
        waitForText("Review running baseline")
        val profile = SqliteUserPreferencesRepository(context).load().get()
        assertEquals(RaceDistance.FIVE_K, profile.raceGoal().distance())
        assertEquals(3, profile.preferences().runsPerWeek())

        scenario!!.recreate()
        waitForText("Review running baseline")
        // C-R02: "5K" is Home's "Current goal" panel after recreation. The node can exist before
        // the asynchronous refresh has settled its layout, so let layout go idle and scroll it
        // into view until it is actually displayed, then assert exactly as before.
        compose.waitForIdle()
        awaitCondition("the current goal '5K' to be scrolled into view and displayed") {
            runCatching { compose.onNodeWithText("5K").performScrollTo().assertIsDisplayed() }
                .isSuccess
        }
        compose.onNodeWithText("5K").performScrollTo().assertIsDisplayed()
        assertEquals(profile, SqliteUserPreferencesRepository(context).load().get())
    }

    @Test
    fun reviewControlsStayUsableAndInPlaceWhenTheAppResumesAndRefreshes() {
        launch()
        continueToGoals()
        repeat(3) { index -> continueTo(index + 2) }
        waitForText("Create my programme")
        compose.onNodeWithText("Create my programme").performScrollTo()

        // Returning to the app refreshes local data and may import health records. That shared
        // work must not relabel the form as saving, disable it or move it back to the top.
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        repeat(30) {
            compose.onNodeWithText("Create my programme").assertIsEnabled()
            Thread.sleep(100)
        }
        compose.onNodeWithText("Create my programme").assertIsDisplayed()

        compose.onNodeWithText("Back").performScrollTo().performClick()
        waitStep(3)
        continueTo(4)
        saveGoal()
        waitForText("Review running baseline")
        assertTrue(SqliteUserPreferencesRepository(context).load().isPresent)
    }

    @Test
    fun optionalManualBaselineSurvivesRecreationAndKeepsItsProvenance() {
        launch()
        compose
            .onNodeWithText("Fill gaps or correct this baseline")
            .performScrollTo()
            .performClick()
        waitForText("Optional current-running details")
        field("Current weekly distance (km)").performScrollTo().performTextInput("24.5")
        field("Current usual runs/week").performScrollTo().performTextInput("3")
        field("Longest recent run (km)").performScrollTo().performTextInput("10")

        scenario!!.recreate()
        waitForText("Optional current-running details")
        field("Current weekly distance (km)").assertTextContains("24.5")
        field("Current usual runs/week").assertTextContains("3")
        field("Longest recent run (km)").assertTextContains("10")
        compose.onNodeWithText("Save optional baseline").performScrollTo().performClick()
        waitForText("Start with the running you already do")
        compose
            .onNodeWithText("Average recorded weekly distance: 24.5 km · manual")
            .performScrollTo()
            .assertIsDisplayed()
        val stored = FeatureStore(context).savedManualBaseline()
        assertEquals(24.5, stored.weeklyDistanceKm()!!, 0.0)
        assertTrue(FeatureStore(context).manualBaselineRecordedAt() != null)
        assertTrue(FeatureStore(context).activities().isEmpty())
    }

    @Test
    fun unfinishedTargetTimeFormSurvivesRecreationWithoutChangingGoal() {
        launch()
        continueToGoals()
        compose.onNodeWithText("Half Marathon (21.1 km)").performScrollTo().performClick()
        continueTo(2)
        compose.onNodeWithText("Target Time").performScrollTo().performClick()
        field("Target finishing time").performScrollTo().performTextReplacement("1:59:59")
        closeSoftKeyboard()

        scenario!!.recreate()
        waitStep(2)
        field("Target finishing time").performScrollTo().assertTextContains("1:59:59")
        compose
            .onNodeWithText("Target race pace: 5:41/km over Half Marathon (21.1 km)")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(
            "An unfinished form must not create a saved goal",
            !SqliteUserPreferencesRepository(context).load().isPresent,
        )
    }

    @Test
    fun existingHistoryIsReviewedBeforeOptionalGapQuestions() {
        val monday =
            LocalDate.now(ZoneOffset.UTC).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val records =
            (1L..8L).flatMap { week ->
                listOf(0L, 2L, 5L).map { day ->
                    val start =
                        monday
                            .minusWeeks(week)
                            .plusDays(day)
                            .atTime(LocalTime.of(7, 0))
                            .toInstant(ZoneOffset.UTC)
                    fixtureRun("run-$week-$day", start)
                }
            }
        FeatureStore(context).applyImport("health-connect", records, emptyList(), null)
        launch()

        compose
            .onNodeWithText("Found 24 recorded runs in the available history window.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose
            .onNodeWithText("Fill gaps or correct this baseline")
            .performScrollTo()
            .performClick()
        waitForText("Optional current-running details")
        field("Current weekly distance (km)").assertDoesNotExist()
        field("Current usual runs/week").assertDoesNotExist()
        field("Longest recent run (km)").assertDoesNotExist()
        field("Approximate easy pace (MM:SS/km)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun officialResultIsStoredSeparatelyFromActivitiesAndProgressSurvivesRecreation() {
        launchSavedProfile()
        compose.onNodeWithText("Progress").performClick()
        waitForText("Running PBs")
        compose.onNodeWithText("Running PBs").performScrollTo().performClick()
        compose.onNodeWithText("Add a race or manual result").performScrollTo().performClick()
        field("Finishing time (MM:SS or H:MM:SS)").performScrollTo().performTextInput("26:00")
        compose
            .onNodeWithText("Result date: ${friendlyDate(LocalDate.now())}")
            .performScrollTo()
            .performClick()
        // The date picker opens in its own dialog window, which a slow emulator can register
        // after the tap returns (API 28 run on a7eadfdd); wait for it before confirming, as
        // CoachingInteractionTest does.
        waitForText("Choose date")
        compose.onNodeWithText("Choose date").performClick()
        field("Race or event name (optional)")
            .performScrollTo()
            .performTextInput("Synthetic fixture 5K")
        // The keyboard from the event name must not cover the row being tapped.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose
            .onNodeWithText("This is my official chip time")
            .performScrollTo()
            .performClick()
            .assertIsOn()
        compose.onNodeWithText("Save result").performScrollTo().performClick()

        compose.waitUntil(15_000) { FeatureStore(context).results().size == 1 }
        val result = FeatureStore(context).results().single()
        assertEquals(PerformanceDistance.FIVE_K, result.distance())
        assertEquals(Duration.ofMinutes(26), result.duration())
        assertEquals(ResultSource.OFFICIAL_CHIP, result.source())
        assertEquals("Synthetic fixture 5K", result.eventName())
        assertEquals(LocalDate.now(), result.date())
        assertNull(
            "Entering an official result must not invent a linked activity",
            result.activityId(),
        )
        assertTrue(FeatureStore(context).activities().isEmpty())

        scenario!!.recreate()
        waitForText("Running PBs")
        compose.onNodeWithText("Running PBs").performScrollTo().assertIsDisplayed()
        assertEquals(listOf(result), FeatureStore(context).results())
        assertTrue(FeatureStore(context).activities().isEmpty())
    }

    @Test
    fun shoeFormRetainsExplicitZeroStartingMileageAndDefaultMetadata() {
        launchSavedProfile()
        compose.onNodeWithText("Progress").performClick()
        waitForText("Training trends")
        compose.onNodeWithText("Training trends").performScrollTo().performClick()
        waitForText("About these measures")
        compose.onNodeWithText("View and manage shoes").performScrollTo().performClick()
        waitForText("Your shoes")
        compose.onNodeWithText("Add shoes").performScrollTo().performClick()
        field("Brand (optional)").performScrollTo().performTextInput("Test Brand")
        field("Model").performScrollTo().performTextInput("Everyday Trainer")
        field("Starting mileage (km, optional)").performScrollTo().performTextInput("0")
        compose.onNodeWithText("Use as default for new runs").performScrollTo().performClick()
        field("Shoe notes (optional)").performScrollTo().performTextInput("Synthetic shoe fixture")
        compose.onNodeWithText("Save shoes").performScrollTo().performClick()

        compose.waitUntil(15_000) { FeatureStore(context).shoes().size == 1 }
        val shoe = FeatureStore(context).shoes().single()
        assertEquals("Test Brand", shoe.brand())
        assertEquals("Everyday Trainer", shoe.model())
        assertEquals(0.0, shoe.startingDistanceMetres()!!, 0.0)
        assertTrue(shoe.defaultShoe())
        assertFalse(shoe.retired())
        assertNull(shoe.purchaseDate())
        assertEquals("Synthetic shoe fixture", shoe.notes())
        assertTrue(FeatureStore(context).activities().isEmpty())

        scenario!!.recreate()
        waitForText("Your shoes")
        compose.onNodeWithText("Test Brand Everyday Trainer").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Default for newly added runs").performScrollTo().assertIsDisplayed()
        assertEquals(listOf(shoe), FeatureStore(context).shoes())
    }

    @Test
    fun savedPerformancePreferenceCanBeKeptWithoutInventingCurrentEligibility() {
        launchSavedProfile(TrainingStrategy.PERFORMANCE, true)
        val original = SqliteUserPreferencesRepository(context).load().get()
        assertTrue(original.performanceEligible())
        assertTrue(FeatureStore(context).activities().isEmpty())
        compose
            .onNodeWithText(
                "Current evidence does not support extra performance-focused workload. Your saved goal and routine have not been changed."
            )
            .performScrollTo()
            .assertIsDisplayed()

        compose.onNodeWithText("Settings").performClick()
        compose.openSettingsSection("settings-training")
        compose.onNodeWithText("Edit race goal and availability").performScrollTo().performClick()
        waitForText("Update your goals and routine")
        continueTo(2)
        val kept = "Your current evidence does not support extra performance-focused workload"
        compose.onNodeWithText(kept, substring = true).performScrollTo().assertIsDisplayed()
        continueTo(3)
        continueTo(4)
        compose.onNodeWithText(kept, substring = true).performScrollTo().assertIsDisplayed()
        saveGoal("Save and update my programme")

        waitForText("Review running baseline")
        val stored = SqliteUserPreferencesRepository(context).load().get()
        assertEquals(original.raceGoal(), stored.raceGoal())
        assertEquals(original.preferences(), stored.preferences())
        assertEquals(TrainingStrategy.PERFORMANCE, stored.preferences().strategy())
        assertFalse(
            "Current eligibility must come from the empty evidence, not the legacy flag",
            stored.performanceEligible(),
        )
        assertTrue(FeatureStore(context).activities().isEmpty())
    }

    private fun fixtureRun(id: String, start: Instant) =
        ActivityRecord(
            id,
            SourceIdentity("health-connect", id, "org.racedaydreams.synthetic.test"),
            start,
            start.plus(Duration.ofMinutes(40)),
            ZoneOffset.UTC,
            ZoneOffset.UTC,
            6_000.0,
            null,
            null,
            null,
            null,
            null,
            null,
            "Synthetic instrumentation fixture",
            emptyList(),
            emptyList(),
            null,
            null,
        )

    private fun launch() {
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        waitForText("Make today yours")
        compose.onNodeWithText("Train for a race", useUnmergedTree = false).performClick()
        waitForText("Start with the running you already do")
    }

    private fun launchSavedProfile(
        strategy: TrainingStrategy = TrainingStrategy.DISTANCE_FIRST,
        legacyEligibility: Boolean = false,
    ) {
        val profile =
            UserProfile(
                RaceGoal(RaceDistance.FIVE_K, "", null, GoalMode.FINISH, null),
                TrainingPreferences(
                    strategy,
                    EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
                    3,
                    DayOfWeek.SATURDAY,
                    emptySet(),
                    ScheduleType.FLEXIBLE,
                    UnitSystem.METRIC,
                ),
                legacyEligibility,
            )
        SqliteUserPreferencesRepository(context).save(profile)
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        waitForText("Today")
    }

    private fun continueToGoals() {
        compose
            .onNodeWithText("Looks right / continue to my goals")
            .performScrollTo()
            .performClick()
        awaitCondition("baseline review to be persisted") {
            FeatureStore(context).getSetting("baseline.reviewed") == "true"
        }
        waitStep(1)
        compose.onNodeWithText("Your running, your way").assertExists()
    }


    /** Goes to [nextStep]; Continue must be reachable above the navigation bar. */
    private fun continueTo(nextStep: Int) {
        waitStep(nextStep - 1)
        compose.onNodeWithTag("goal-next").performScrollTo().assertIsDisplayed().performClick()
        waitStep(nextStep)
    }

    private fun waitStep(step: Int) =
        waitForText("Step $step of 4 · ${GoalSetup.stepNames[step - 1]}")

    private fun saveGoal(label: String = "Create my programme") {
        waitForText(label)
        compose.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    private fun waitForText(text: String) {
        awaitCondition("Compose text '$text'") {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitCondition(description: String, condition: () -> Boolean) {
        try {
            compose.waitUntil(15_000, condition)
        } catch (failure: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError("While waiting for $description\n${failureDiagnostics()}", failure)
        } catch (failure: AssertionError) {
            throw AssertionError("While waiting for $description\n${failureDiagnostics()}", failure)
        } catch (failure: Exception) {
            throw AssertionError("While waiting for $description\n${failureDiagnostics()}", failure)
        }
    }

    private fun failureDiagnostics(): String =
        runCatching { compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 8) }
            .getOrElse { "Compose hierarchy unavailable: ${it.message}" }
}
