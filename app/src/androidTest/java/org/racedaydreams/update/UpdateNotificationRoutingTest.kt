package org.racedaydreams.update

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.DayOfWeek
import java.util.EnumSet
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.CoachActivity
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

/**
 * Part 5C: the "update available" notification opens Settings › App updates from a cold start
 * and from a running app. Before Part 5C both crashed: the request navigated before the
 * navigation graph existed. Sends real PendingIntents shaped exactly as the notification's.
 */
@RunWith(AndroidJUnit4::class)
class UpdateNotificationRoutingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Before
    fun seed() {
        closeActivities()
        SqliteUserPreferencesRepository(context).clear()
        SqliteUserPreferencesRepository(context).save(profile())
        FeatureStore(context).putSetting("baseline.reviewed", "true")
    }

    private fun profile() =
        UserProfile(
            RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null),
            TrainingPreferences(
                TrainingStrategy.ZONE_2,
                EnumSet.allOf(DayOfWeek::class.java),
                3,
                DayOfWeek.SUNDAY,
                EnumSet.noneOf(DayOfWeek::class.java),
                ScheduleType.FLEXIBLE,
                UnitSystem.METRIC,
            ),
            false,
        )

    @After
    fun clean() {
        closeActivities()
        SqliteUserPreferencesRepository(context).clear()
    }

    private fun closeActivities() {
        instrumentation.runOnMainSync {
            for (stage in listOf(Stage.RESUMED, Stage.STARTED, Stage.CREATED))
                ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage).forEach { it.finish() }
        }
        instrumentation.waitForIdleSync()
    }

    private fun resumed(): Activity? {
        var found: Activity? = null
        instrumentation.runOnMainSync {
            found = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull()
        }
        return found
    }

    // While one activity hands over to another there is briefly no Compose hierarchy at all, which
    // the test framework reports by throwing; that means "not yet".
    private fun waitFor(text: String) =
        compose.waitUntil(WAIT_MS) {
            try {
                compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
            } catch (absent: IllegalStateException) {
                false
            }
        }

    private fun notificationIntent(): PendingIntent =
        PendingIntent.getActivity(
            context,
            AppUpdateCoordinator.NOTIFICATION_ID,
            AppUpdateCoordinator.openUpdatesIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    @Test
    fun theUpdateNotificationOpensAppUpdatesFromAColdStart() {
        notificationIntent().send()
        waitFor("App updates")
    }

    @Test
    fun theUpdateNotificationOpensAppUpdatesInTheRunningActivity() {
        context.startActivity(Intent(context, CoachActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        waitFor("Today")
        val running = resumed()
        notificationIntent().send()
        waitFor("App updates")
        assertTrue("The running activity should receive the request, not stack another.", resumed() === running)
    }

    @Test
    fun aNotificationPostedByThePreviousBuildStillOpensAppUpdates() {
        // Notifications already on screen when the app is updated keep the launcher-intent shape.
        context.startActivity(Intent(context, CoachActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        waitFor("Today")
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        PendingIntent.getActivity(
                context,
                AppUpdateCoordinator.NOTIFICATION_ID + 1,
                launch.putExtra(AppUpdateCoordinator.EXTRA_OPEN_UPDATES, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            .send()
        waitFor("App updates")
    }
}

/** A ceiling, not a delay: cold starts on software-emulated API 28 can take most of a minute. */
private const val WAIT_MS = 120_000L
