package org.racedaydreams.reminders

import android.app.Activity
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.EnumSet
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.CoachActivity
import org.racedaydreams.data.CoachingStore
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.GoalMode
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.ScheduleType
import org.racedaydreams.domain.TrainingPlan
import org.racedaydreams.domain.TrainingPreferences
import org.racedaydreams.domain.TrainingStrategy
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.reminders.EveningReminder
import org.racedaydreams.domain.reminders.EveningReminderPolicy
import org.racedaydreams.domain.reminders.ReminderPlanEntry
import org.racedaydreams.domain.reminders.ReminderPreferences

/**
 * H22-02 regression at the Android boundary: real deliveries post real notifications, and the
 * tests send each notification's own content intent into the app. Synthetic plan data only.
 */
@RunWith(AndroidJUnit4::class)
class ReminderRoutingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val zone = ZoneId.systemDefault()
    private val preferences = ReminderPreferences(ReminderPreferences.Mode.ALL, LocalTime.of(19, 0), null, zone)
    private val dayA = LocalDate.now().plusDays(3)
    private val dayB = LocalDate.now().plusDays(5)
    private lateinit var profile: UserProfile

    @Before
    fun seed() {
        closeActivities()
        EveningReminders(context, FeatureStore(context)).cancelAllScheduled()
        context.getSystemService(NotificationManager::class.java).cancelAll()
        SqliteUserPreferencesRepository(context).clear()
        profile =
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
        SqliteUserPreferencesRepository(context).save(profile)
        FeatureStore(context).putSetting("baseline.reviewed", "true")
        if (android.os.Build.VERSION.SDK_INT >= 33)
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS,
            )
        plan(1, workout("reminder-a", dayA, "Fixture A conversational"), workout("reminder-b", dayB, "Fixture B steady"))
        EveningReminders(context, FeatureStore(context)).savePreferences(preferences)
    }

    @After
    fun clean() {
        closeActivities()
        EveningReminders(context, FeatureStore(context)).let {
            it.savePreferences(ReminderPreferences.defaults(zone))
            it.cancelAllScheduled()
        }
        context.getSystemService(NotificationManager::class.java).cancelAll()
        SqliteUserPreferencesRepository(context).clear()
    }

    private fun workout(id: String, date: LocalDate, guidance: String) =
        PlannedWorkout(
            id,
            date,
            WorkoutCategory.EASY_RUN,
            5.0,
            null,
            listOf(WorkoutSegment(WorkoutSegment.Kind.RUN, 5.0, null, null, null, null, 3.0, guidance)),
            "Test-only reminder fixture",
        )

    private fun plan(version: Int, vararg workouts: PlannedWorkout) =
        CoachingStore(context)
            .saveCurrent(
                PlanVersion(
                    "reminder-version-$version",
                    "reminder-plan",
                    version,
                    Instant.now(),
                    "Runner-requested fixture",
                    profile,
                    "Test-only intentions",
                    TrainingPlan("reminder-plan", LocalDate.now(), LocalDate.now().plusWeeks(4), emptyList(), workouts.toList()),
                )
            )

    /** Delivers the real scheduled reminder at its trigger time and returns its content intent. */
    private fun deliver(workoutId: String): PendingIntent {
        val store = FeatureStore(context)
        val workout = store.plannedWorkouts().first { it.id() == workoutId }
        val entry = ReminderPlanEntry(workout, store.plannedWorkoutRevision(workoutId), ReminderPlanEntry.Status.PLANNED)
        val reminder: EveningReminder = EveningReminderPolicy.candidate(entry, preferences).get()
        EveningReminders(context, store, Clock.fixed(reminder.triggerAt(), ZoneOffset.UTC)).deliver(reminder)
        // Posting is asynchronous in the system server; wait for the real notification.
        val manager = context.getSystemService(NotificationManager::class.java)
        var posted = manager.activeNotifications.firstOrNull { it.tag == workoutId }
        val deadline = System.currentTimeMillis() + 5_000
        while (posted == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(100)
            posted = manager.activeNotifications.firstOrNull { it.tag == workoutId }
        }
        assertNotNull("The reminder for $workoutId was not posted.", posted)
        return requireNotNull(posted!!.notification.contentIntent)
    }

    private fun waitFor(text: String) {
        // Between an activity's recreation and the new content there is briefly no Compose
        // hierarchy at all, which the test framework reports by throwing; that means "not yet".
        compose.waitUntil(WAIT_MS) {
            try {
                compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
            } catch (absent: IllegalStateException) {
                false
            }
        }
        compose.waitForIdle()
    }

    private fun shown(text: String) =
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun resumed(): Activity? {
        var found: Activity? = null
        instrumentation.runOnMainSync {
            found = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull()
        }
        return found
    }

    private fun closeActivities() {
        instrumentation.runOnMainSync {
            for (stage in listOf(Stage.RESUMED, Stage.STARTED, Stage.CREATED))
                ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage).forEach { it.finish() }
        }
        instrumentation.waitForIdleSync()
    }

    private fun launchToday() {
        context.startActivity(
            android.content.Intent(context, CoachActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        waitFor("Today")
    }

    @Test
    fun twoRemindersHaveIndependentIdentitiesAndEachOpensItsOwnWorkoutFromAColdActivity() {
        val a = deliver("reminder-a")
        val b = deliver("reminder-b")
        assertNotEquals("Each workout needs its own pending intent.", a, b)
        // Opened out of order with no activity running: the older reminder still opens its own
        // workout, not the latest payload.
        a.send()
        waitFor("Fixture A conversational")
        assertFalse(shown("Fixture B steady"))
        b.send()
        waitFor("Fixture B steady")
        assertFalse(shown("Fixture A conversational"))
    }

    @Test
    fun aReminderOpensItsWorkoutInARunningAppAndRepeatedTapsDoNotStackOrReplay() {
        val a = deliver("reminder-a")
        launchToday()
        val activity = resumed()
        a.send()
        waitFor("Fixture A conversational")
        a.send()
        waitFor("Fixture A conversational")
        assertTrue("The running activity should receive the reminder, not stack another.", resumed() === activity)
        // Recreating the activity keeps the workout and does not replay the request.
        resumed()!!.let { activity -> instrumentation.runOnMainSync { activity.recreate() } }
        waitFor("Fixture A conversational")
        // One Back returns to Today: the repeated tap and the recreation added no second entry.
        Espresso.pressBack()
        waitFor("Today")
        assertFalse(shown("Fixture A conversational"))
    }

    @Test
    fun aReminderFromTheBackgroundOpensTheCurrentlyScheduledWorkout() {
        val a = deliver("reminder-a")
        launchToday()
        // Moved to another day and given new guidance after the reminder was posted.
        plan(2, workout("reminder-a", dayA.plusDays(1), "Fixture A moved"), workout("reminder-b", dayB, "Fixture B steady"))
        resumed()!!.let { activity -> instrumentation.runOnMainSync { activity.moveTaskToBack(true) } }
        a.send()
        waitFor("Fixture A moved")
        assertFalse(shown("Fixture A conversational"))
    }

    @Test
    fun aCompletedWorkoutOpensWithItsCompletedRun() {
        val a = deliver("reminder-a")
        FeatureStore(context)
            .upsertManualActivity(
                ActivityRecord(
                    "manual:reminder-a",
                    SourceIdentity("manual", "reminder-a", null),
                    Instant.now().minusSeconds(3600),
                    Instant.now().minusSeconds(1800),
                    ZoneOffset.UTC,
                    ZoneOffset.UTC,
                    5000.0,
                    null,
                    null,
                    null,
                    null,
                    null,
                    3.0,
                    "",
                    emptyList(),
                    emptyList(),
                    "reminder-a",
                    null,
                )
            )
        a.send()
        waitFor("Fixture A conversational")
        waitFor("View completed run and feedback")
    }

    @Test
    fun aReplacedOrDeletedWorkoutFallsBackToTodayWithoutOpeningAnotherWorkout() {
        val a = deliver("reminder-a")
        val b = deliver("reminder-b")
        // A rebuilt plan no longer contains workout A.
        plan(2, workout("reminder-b", dayB, "Fixture B steady"))
        a.send()
        waitFor("no longer in your current plan")
        waitFor("Today")
        assertFalse(shown("Fixture B steady"))
        assertFalse(shown("Fixture A conversational"))
        // The note is not replayed when the activity is recreated.
        resumed()!!.let { activity -> instrumentation.runOnMainSync { activity.recreate() } }
        waitFor("Today")
        Thread.sleep(1500)
        assertFalse(shown("no longer in your current plan"))
        // With the whole plan deleted, B's reminder falls back too; nothing is recreated.
        closeActivities()
        SqliteUserPreferencesRepository(context).clear()
        SqliteUserPreferencesRepository(context).save(profile)
        FeatureStore(context).putSetting("baseline.reviewed", "true")
        b.send()
        waitFor("no longer in your current plan")
        assertEquals(null, CoachingStore(context).current())
    }

    @Test
    fun aReminderPostedByThePreviousBuildStillOpensTheAppSafely() {
        // Notifications already on screen during an upgrade keep the old launcher-intent shape,
        // which carried the workout only as an extra. They open Today and never start anything.
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        PendingIntent.getActivity(
                context,
                0,
                launch.putExtra("plannedWorkoutId", "reminder-a"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            .send()
        waitFor("Today")
        assertFalse(shown("Fixture A conversational"))
        assertFalse(shown("no longer in your current plan"))
    }
}

/** A ceiling, not a delay: cold starts on software-emulated API 28 can take most of a minute. */
private const val WAIT_MS = 120_000L
