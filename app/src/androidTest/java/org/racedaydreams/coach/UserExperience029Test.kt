package org.racedaydreams.coach

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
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
        compose.waitUntil(40_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun click(text: String) {
        await(text)
        compose.onNodeWithText(text).performScrollTo().performClick()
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
        click("Save optional baseline")
        await("Fill gaps or correct this baseline")
        compose.waitUntil(20_000) { setting("baseline.draft") == null }
        assertEquals(12.5, FeatureStore(context).baselineRepository().savedManualBaseline().weeklyDistanceKm()!!, 0.0)
        click("Start setup again")
        await("Make today yours")
        assertNull(setting("starting.path"))
        assertNull(CoachingStore(context).current())
    }

    @Test
    fun climbersStartFromTheFirstScreenAndHomeShowsTheirUnfinishedSessionUntilItIsGone() {
        launch()
        click("Go bouldering")
        await("Bouldering")
        val climbs = SqliteClimbing(AndroidSqlConnection.forApplication(context.applicationContext as android.app.Application))
        climbs.saveDraft(ClimbingDraft("live", Instant.now(), java.time.ZoneOffset.UTC, null, "", "", emptyList()))

        launch()
        await("Unfinished bouldering session")
        compose.onNodeWithTag("unfinished-work").assertIsDisplayed()
        compose.onNodeWithText("Review session").performClick()
        await("Bouldering")
        climbs.clearDraft()

        launch()
        await("Start unplanned workout")
        compose.onNodeWithTag("unfinished-work").assertDoesNotExist()
    }

    @Test
    fun runNowOffersTheTreadmillFormWithoutLocation() {
        SqlitePrimaryFocusRepository(context).save(org.racedaydreams.domain.settings.PrimaryFocus.RUNNING)
        launch()
        click("Run now")
        click("Treadmill run")
        await("Indoor treadmill run")
        compose.onNodeWithText("Save treadmill run").performScrollTo().assertIsDisplayed()
    }

    private fun setting(key: String): String? =
        FeatureStore(context).settingsRepository().getSetting(key)

    private fun awaitDraft(part: String) =
        compose.waitUntil(20_000) { setting("baseline.draft")?.contains(part) == true }
}
