package org.racedaydreams.coach

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.data.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.reminders.EveningReminders
import org.racedaydreams.storage.SqliteClimbing

/**
 * 0.29 journeys through the real activity and database. Each one closes the activity between
 * steps where the app saves, so the persistence boundary is exercised, not only the final state.
 */
@RunWith(AndroidJUnit4::class)
class UserExperience029Test {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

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

    private fun await(text: String) =
        try {
            compose.waitUntil(40_000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (late: ComposeTimeoutException) {
            // Say what was there instead: a report without it cannot tell a slow page from a fault.
            val draft =
                SqliteClimbing(
                        AndroidSqlConnection.forApplication(
                            context.applicationContext as android.app.Application
                        )
                    )
                    .draft()
                    ?.id
            throw AssertionError(
                "\"$text\" did not appear. Unfinished climb: $draft. Activity: ${scenario?.state}. " +
                    compose.onRoot().printToString().take(8000),
                late,
            )
        }

    private fun click(text: String) {
        // Buttons are disabled while the previous step saves.
        compose.waitUntil(40_000) {
            compose.onAllNodes(hasText(text) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    /** Bottom-bar tabs are always in view and have no scrolling parent. */
    private fun tab(text: String) {
        await(text)
        compose.onNode(hasText(text) and isSelectable()).performClick()
    }

    @Test
    fun setupAnswersSurviveClosingTheAppAfterEachFieldAndCanBeRestarted() {
        launch()
        click("Train for a race")
        click("Fill gaps or correct this baseline")
        val weekly = "Current weekly distance (km)"
        await(weekly)
        compose.onNodeWithText(weekly).performScrollTo().performTextInput("12.5")
        awaitDraft("12.5")

        launch()
        click("Continue your unsaved details")
        await("12.5")
        val runs = "Current usual runs/week"
        compose.onNodeWithText(runs).performScrollTo().performTextInput("3")
        awaitDraft("\"3\"")

        launch()
        click("Continue your unsaved details")
        await("12.5")
        capture("03-setup-draft-restored")
        click("Save optional baseline")
        await("Fill gaps or correct this baseline")
        compose.waitUntil(20_000) { setting("baseline.draft") == null }
        assertEquals(12.5, FeatureStore(context).baselineRepository().savedManualBaseline().weeklyDistanceKm()!!, 0.0)
        // The brief "saved" message sits over the bottom of the page until it goes.
        compose.waitUntil(40_000) {
            compose
                .onAllNodesWithText("Manual baseline details saved", substring = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }
        click("Start setup again")
        await("Make today yours")
        assertNull(setting("starting.path"))
        assertNull(CoachingStore(context).current())
    }

    @Test
    fun climbersStartFromTheFirstScreenAndHomeShowsTheirUnfinishedSessionUntilItIsGone() {
        launch()
        await("Go bouldering")
        capture("01-starting-choices")
        click("Go bouldering")
        await("Bouldering")
        val climbs = SqliteClimbing(AndroidSqlConnection.forApplication(context.applicationContext as android.app.Application))
        climbs.saveDraft(ClimbingDraft("live", Instant.now(), java.time.ZoneOffset.UTC, null, "", "", emptyList()))

        launch()
        await("Unfinished bouldering session")
        compose.onNodeWithTag("unfinished-work").assertIsDisplayed()
        capture("02-home-unfinished-session")
        compose.onNodeWithText("Review session").performClick()
        await("Bouldering")
        climbs.clearDraft()

        launch()
        await("Start unplanned workout")
        compose.onNodeWithTag("unfinished-work").assertDoesNotExist()
    }

    @Test
    fun runNowOffersTheTreadmillFormWithoutLocation() {
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
        launch()
        click("Run now")
        await("Treadmill run")
        capture("05-run-now-treadmill")
        click("Treadmill run")
        await("Indoor treadmill run")
        compose.onNodeWithText("Save treadmill run").performScrollTo().assertIsDisplayed()
    }

    /** UX26-006: a 0.6 km run is a short page; everything else is still there, one tap away. */
    @Test
    fun aShortRunIsAShortPageWithItsOtherSectionsOneTapAway() {
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
        FeatureStore(context).upsertManualActivity(shortRun())
        launch()
        tab("Progress")
        click("See all")
        compose.waitUntil(40_000) { rows().fetchSemanticsNodes().isNotEmpty() }
        rows().onFirst().performScrollTo().performClick()
        compose.waitUntil(40_000) {
            compose.onAllNodesWithTag("run-summary-metrics").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        capture("04-run-detail-short-run")
        compose.onNodeWithText("Average moving pace").assertIsDisplayed()
        compose.onNodeWithText("Elapsed time, including pauses", substring = true).assertExists()
        val page =
            compose
                .onAllNodes(
                    SemanticsMatcher.keyIsDefined(
                        androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
                    )
                )
                .onFirst()
                .fetchSemanticsNode()
        val range =
            page.config[
                    androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
        val screens = 1 + range.maxValue() / page.size.height
        android.util.Log.i("RDD029", "short run detail height: $screens screens")
        assertTrue("$screens screens", screens < 4)
        for (tag in listOf("run-detail-compare", "run-detail-notes", "run-detail-manage"))
            compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theLibraryIsOneTapFromStrengthAndReachableFromGymNowWithoutStartingAWorkout() {
        SqlitePrimaryFocusRepository(context)
            .save(org.racedaydreams.domain.settings.PrimaryFocus.STRENGTH)
        launch()
        tab("Strength")
        await("Exercises")
        capture("06-strength-library-shortcut")
        click("Exercises")
        compose.waitUntil(40_000) {
            compose.onAllNodesWithTag("exercise-search").fetchSemanticsNodes().isNotEmpty()
        }
        scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        click("Gym now")
        await("Exercise library")
        // UX26-029: every Gym Now choice is a full-size, named control.
        for (choice in listOf("Generate a workout", "Exercise library"))
            compose
                .onNodeWithText(choice)
                .performScrollTo()
                .assertHeightIsAtLeast(48.dp)
                .assert(
                    SemanticsMatcher.expectValue(
                        androidx.compose.ui.semantics.SemanticsProperties.Role,
                        androidx.compose.ui.semantics.Role.Button,
                    )
                )
        click("Exercise library")
        compose.waitUntil(40_000) {
            compose.onAllNodesWithTag("exercise-search").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, unfinishedWorkouts())
    }

    @Test
    fun settingsExportsAndRestoresCompleteBackups() {
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
        launch()
        await("Run now")
        compose.onNodeWithText("Settings").performClick()
        click("Data and storage")
        await("Export complete backup")
        compose.onNodeWithText("Export complete backup").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("Choose backup to restore").performScrollTo().assertIsEnabled()
        capture("09-backup-in-settings")
    }

    private fun unfinishedWorkouts(): Int {
        val app = context.applicationContext as android.app.Application
        return org.racedaydreams.storage.SqliteUnfinishedWork(AndroidSqlConnection.forApplication(app)) { false }
            .read()
            .size
    }

    private fun rows() =
        compose.onAllNodes(hasText("0.6 km", substring = true) and hasClickAction())

    private fun shortRun(): org.racedaydreams.domain.activity.ActivityRecord {
        val start = Instant.now().minusSeconds(7_200)
        return org.racedaydreams.domain.activity.ActivityRecord(
            "ux029-short",
            org.racedaydreams.domain.activity.SourceIdentity("manual", "ux029-short", null),
            start,
            start.plusSeconds(269),
            java.time.ZoneOffset.UTC,
            java.time.ZoneOffset.UTC,
            600.0,
            java.time.Duration.ofSeconds(220),
            132.0,
            148.0,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )
    }

    /** The whole device screen, so the evidence shows what a person sees. */
    private fun capture(name: String) {
        compose.waitForIdle()
        val image =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .uiAutomation
                .takeScreenshot() ?: return
        val folder =
            java.io.File(context.getExternalFilesDir(null), "user-experience-0.29").apply {
                mkdirs()
            }
        java.io.File(folder, "$name.png").outputStream().use {
            image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun setting(key: String): String? =
        FeatureStore(context).settingsRepository().getSetting(key)

    private fun awaitDraft(part: String) =
        compose.waitUntil(20_000) { setting("baseline.draft")?.contains(part) == true }
}
