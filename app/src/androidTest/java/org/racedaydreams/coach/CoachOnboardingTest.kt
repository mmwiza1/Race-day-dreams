package org.racedaydreams.coach

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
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
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withHint
import androidx.test.espresso.matcher.ViewMatchers.withText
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
import org.racedaydreams.R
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
import org.racedaydreams.ui.OnboardingView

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
        repeat(3) { index -> nativeContinue(index + 2) }
        waitNativeText(R.string.onboarding_save)
        onView(withText(R.string.onboarding_save)).perform(scrollTo(), click())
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
        repeat(3) { index -> nativeContinue(index + 2) }
        waitNativeText(R.string.onboarding_save)
        onView(withText(R.string.onboarding_save)).perform(scrollTo())

        // Returning to the app refreshes local data and may import health records. That shared
        // work must not relabel the form as saving, disable it or move it back to the top.
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        repeat(30) {
            scenario!!.onActivity { activity ->
                assertTrue(
                    "Create my programme must stay enabled during an unrelated refresh",
                    hasEnabledText(activity.window.decorView, context.getString(R.string.onboarding_save)),
                )
            }
            Thread.sleep(100)
        }
        onView(withText(R.string.onboarding_save))
            .check(matches(androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed()))

        onView(withText(R.string.onboarding_back)).perform(scrollTo(), click())
        waitNativeStep(3)
        nativeContinue(4)
        onView(withText(R.string.onboarding_save)).perform(scrollTo(), click())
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
        onView(withText("Half Marathon")).perform(scrollTo(), click())
        nativeContinue(2)
        onView(withText("Target Time")).perform(scrollTo(), click())
        onView(withHint(R.string.onboarding_target_hint))
            .perform(scrollTo(), replaceText("1:59:59"))
        closeSoftKeyboard()

        scenario!!.recreate()
        onView(withHint(R.string.onboarding_target_hint)).check(matches(withText("1:59:59")))
        onView(withText("Target race pace: 5:41/km over Half Marathon (21.1 km)"))
            .perform(scrollTo())
            .check(matches(isDisplayed()))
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
        waitNativeText(R.string.onboarding_edit_title)
        nativeContinue(2)
        onView(withText(R.string.onboarding_performance_retained))
            .perform(scrollTo())
            .check(matches(isDisplayed()))
        nativeContinue(3)
        nativeContinue(4)
        onView(withText(R.string.onboarding_performance_retained))
            .perform(scrollTo())
            .check(matches(isDisplayed()))
        waitNativeText(R.string.onboarding_save)
        onView(withText(R.string.onboarding_save)).perform(scrollTo(), click())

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
        waitNativeStep(1)
        waitNativeText(R.string.onboarding_title)
        onView(withText(R.string.onboarding_title)).check(matches(isDisplayed()))
    }

    /**
     * Espresso's scrollTo() does nothing once 90% of a view is visible, so on a page only slightly
     * taller than its viewport the last pixels of Continue can stay clipped. Ask the scroll
     * container for the button's whole rectangle, as a person scrolling to it would; the
     * navigation-safe bounds check below is unchanged.
     */
    private fun scrollFullyIntoView() =
        object : androidx.test.espresso.ViewAction {
            override fun getConstraints() =
                androidx.test.espresso.matcher.ViewMatchers.isDisplayed()

            override fun getDescription() = "scroll the whole view into its scroll container"

            override fun perform(uiController: androidx.test.espresso.UiController, view: View) {
                view.requestRectangleOnScreen(android.graphics.Rect(0, 0, view.width, view.height), true)
                uiController.loopMainThreadUntilIdle()
            }
        }

    private fun nativeContinue(nextStep: Int) {
        waitNativeStep(nextStep - 1)
        waitNativeText(R.string.onboarding_continue)
        onView(withText(R.string.onboarding_continue))
            .perform(scrollTo(), scrollFullyIntoView())
            .check { view, missing ->
                if (missing != null) throw missing
                val button = requireNotNull(view)
                val location = IntArray(2)
                button.getLocationOnScreen(location)
                val root = button.rootView
                val origin = IntArray(2)
                root.getLocationOnScreen(origin)
                val navigation =
                    androidx.core.view.ViewCompat.getRootWindowInsets(root)
                        ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
                        ?.bottom ?: 0
                val safeBottom = origin[1] + root.height - navigation
                android.util.Log.i(
                    "RddGate",
                    "NATIVE_CONTINUE x=${location[0]} y=${location[1]} width=${button.width} height=${button.height} root=${root.width}x${root.height} safeBottom=$safeBottom",
                )
                var ancestor: View? = button
                repeat(6) {
                    ancestor?.let { current ->
                        val xy = IntArray(2)
                        current.getLocationOnScreen(xy)
                        android.util.Log.i(
                            "RddGate",
                            "NATIVE_ANCESTOR ${current.javaClass.simpleName} x=${xy[0]} y=${xy[1]} width=${current.width} height=${current.height} scrollY=${current.scrollY}",
                        )
                        ancestor = current.parent as? View
                    }
                }
                assertTrue(
                    "Continue must be inside navigation-safe bounds: y=${location[1]}, height=${button.height}, safeBottom=$safeBottom",
                    location[1] + button.height <= safeBottom,
                )
            }
            .perform(click())
        waitNativeStep(nextStep)
    }

    private fun waitNativeStep(step: Int) {
        val names =
            listOf(
                R.string.onboarding_step_goal,
                R.string.onboarding_step_approach,
                R.string.onboarding_step_routine,
                R.string.onboarding_step_review,
            )
        waitNativeText(
            context.getString(R.string.onboarding_step, step, context.getString(names[step - 1]))
        )
    }

    private fun waitNativeText(resource: Int) = waitNativeText(context.getString(resource))

    private fun waitNativeText(expected: String) {
        awaitCondition("enabled native text '$expected'") {
            var found = false
            scenario!!.onActivity { activity ->
                found = hasEnabledText(activity.window.decorView, expected)
            }
            found
        }
    }

    private fun hasEnabledText(view: View, text: String): Boolean {
        if (view is TextView && view.text.toString() == text && view.isShown && view.isEnabled)
            return true
        if (view is ViewGroup)
            for (index in 0 until view.childCount) {
                if (hasEnabledText(view.getChildAt(index), text)) return true
            }
        return false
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

    private fun failureDiagnostics(): String {
        val native = StringBuilder()
        runCatching { scenario?.onActivity { appendView(it.window.decorView, native, 0) } }
            .onFailure { native.append("Native hierarchy unavailable: ").append(it.message) }
        val semantics =
            runCatching { compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 8) }
                .getOrElse { "Compose hierarchy unavailable: ${it.message}" }
        return "Native hierarchy and current goal draft:\n$native\nCompose hierarchy:\n$semantics"
    }

    private fun appendView(view: View, output: StringBuilder, depth: Int) {
        if (output.length > 16_000) return
        output
            .append("  ".repeat(depth))
            .append(view.javaClass.simpleName)
            .append(" shown=")
            .append(view.isShown)
            .append(" enabled=")
            .append(view.isEnabled)
        if (view is TextView) output.append(" text=").append(view.text)
        if (view is OnboardingView) output.append(" draft=").append(view.draftJson())
        output.append('\n')
        if (view is ViewGroup)
            for (index in 0 until view.childCount) {
                appendView(view.getChildAt(index), output, depth + 1)
            }
    }
}
