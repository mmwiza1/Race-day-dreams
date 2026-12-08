package org.racedaydreams.coach.application

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.racedaydreams.coach.reminders.AppleNotificationDelegate
import org.racedaydreams.coach.reminders.AppleReminderIdentity
import org.racedaydreams.coach.reminders.AppleReminderRouter
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound

/** 6D reminder routing: identity, the tap queue and when a tap is shown. No UIKit, no database. */
class IosReminderRoutingTest {
    // Identity ------------------------------------------------------------------------------

    @Test
    fun newRemindersCarryTheirWorkoutExplicitlyAndLegacyOnesResolveFromTheIdentifier() {
        val identifier = AppleReminderIdentity.identifier("w-42")
        assertEquals("org.racedaydreams.evening.w-42", identifier)
        assertEquals(
            "w-42",
            AppleReminderIdentity.workoutId(identifier, AppleReminderIdentity.userInfo("w-42")),
        )
        // A 0.22 reminder: same identifier, no user info.
        assertEquals("w-42", AppleReminderIdentity.workoutId(identifier, null))
        assertEquals("w-42", AppleReminderIdentity.workoutId(identifier, emptyMap<Any?, Any?>()))
        // The explicit identity wins over the identifier text.
        assertEquals(
            "w-7",
            AppleReminderIdentity.workoutId(identifier, AppleReminderIdentity.userInfo("w-7")),
        )
    }

    @Test
    fun onlyTheAppsOwnRemindersWithAWorkoutAreRouted() {
        assertNull(AppleReminderIdentity.workoutId("org.racedaydreams.evening.", null))
        assertNull(AppleReminderIdentity.workoutId("org.racedaydreams.evening.   ", null))
        assertNull(
            AppleReminderIdentity.workoutId(
                "org.racedaydreams.gym.rest",
                AppleReminderIdentity.userInfo("w-1"),
            )
        )
        assertNull(AppleReminderIdentity.workoutId("someone.else", null))
        // A blank explicit ID falls back to the identifier.
        assertEquals(
            "w-1",
            AppleReminderIdentity.workoutId(
                "org.racedaydreams.evening.w-1",
                mapOf(AppleReminderIdentity.WORKOUT_KEY to " "),
            ),
        )
    }

    @Test
    fun onlyWorkoutRemindersUseTheSystemBannerWhileTheAppIsOpen() {
        val shown =
            UNNotificationPresentationOptionBanner or
                UNNotificationPresentationOptionList or
                UNNotificationPresentationOptionSound
        assertEquals(
            shown,
            AppleNotificationDelegate.foregroundPresentation("org.racedaydreams.evening.w-1"),
        )
        assertEquals(0u, AppleNotificationDelegate.foregroundPresentation("org.racedaydreams.gym"))
    }

    @Test
    fun gymRestAlertsKeepTheir022BehaviourWhileTheAppIsOpen() {
        // 0.22 installed no notification delegate, so iOS presented nothing in the foreground. The
        // 6D delegate must keep that for the rest alert (6E check) and never route its tap.
        assertEquals(0u, AppleNotificationDelegate.foregroundPresentation(APPLE_GYM_REST_ALERT_ID))
        assertFalse(AppleReminderIdentity.isReminder(APPLE_GYM_REST_ALERT_ID))
        assertNull(AppleReminderIdentity.workoutId(APPLE_GYM_REST_ALERT_ID, null))
    }

    @Test
    fun aCalendarDetailOpenedAsItsOwnPageReliesOnTheNativeBack() {
        // N23-28: opened from Home, Plan, Strength or a reminder, the page has the native Back.
        assertFalse(
            calendarDetailNeedsInPageBack(hostProvidesNavigation = true, openedAsPage = true)
        )
        // Chosen inside the Calendar tab's own calendar: the in-page control returns to it.
        assertTrue(
            calendarDetailNeedsInPageBack(hostProvidesNavigation = true, openedAsPage = false)
        )
        // Without host navigation (the default) the in-page control is always kept.
        assertTrue(
            calendarDetailNeedsInPageBack(hostProvidesNavigation = false, openedAsPage = true)
        )
        assertTrue(
            calendarDetailNeedsInPageBack(hostProvidesNavigation = false, openedAsPage = false)
        )
    }

    // Router ---------------------------------------------------------------------------------

    @Test
    fun eachTapIsConsumedOnceAndALaterTapReplacesOneNotYetShown() {
        val router = AppleReminderRouter { true }
        router.activate("w-1")
        val first = router.requests.value!!
        router.activate("w-2")
        val second = router.requests.value!!
        assertEquals("w-2", second.workoutId)
        assertFalse(router.consume(first), "A replaced tap must not be shown")
        assertTrue(router.consume(second))
        assertFalse(router.consume(second), "A tap must be shown only once")
        assertNull(router.requests.value)
        // Tapping the same reminder again is a new tap.
        router.activate("w-2")
        assertTrue(router.consume(router.requests.value!!))
        router.activate("  ")
        assertNull(router.requests.value)
    }

    // Delivery -------------------------------------------------------------------------------

    private val shell = FakeShell()
    private var recordingActive = false
    private val coordinator =
        IosNavigationCoordinator(shell) { recordingActive }.also { shell.coordinator = it }
    private val router = AppleReminderRouter { true }
    private val runtime = MutableStateFlow<IosAppRuntime.State<String>>(IosAppRuntime.State.Opening)
    private val changes = MutableStateFlow(0)
    private var plan = CompletableDeferred<Set<String>>()
    private val notices = mutableListOf<String>()
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private fun start() =
        IosReminderDelivery(
                router,
                runtime,
                changes,
                inCurrentPlan = { _, id -> id in plan.await() },
                coordinator = { coordinator },
                showUnavailable = { notices += it },
                scope = scope,
            )
            .start()

    private fun homeRoutes() = shell.stack(IosTab.HOME).routes

    private fun ready(generation: Int = 1) {
        runtime.value = IosAppRuntime.State.Ready("session", generation)
    }

    @Test
    fun aColdStartTapWaitsForTheSessionAndThePlanThenOpensTheWorkoutOnHome() {
        try {
            start()
            shell.stack(IosTab.HOME)
            shell.selectedTab = IosTab.PLAN
            router.activate("w-1") // Delivered before launch finished.
            assertEquals(listOf<IosRoute>(IosRoute.Home), homeRoutes())
            ready()
            assertEquals(
                listOf<IosRoute>(IosRoute.Home),
                homeRoutes(),
                "Shown before the plan loaded",
            )
            plan.complete(setOf("w-1", "w-2"))
            assertEquals(IosTab.HOME, shell.selectedTab)
            assertEquals(listOf(IosRoute.Home, IosRoute.Calendar(workoutId = "w-1")), homeRoutes())
            assertNull(router.requests.value)
            assertTrue(notices.isEmpty())
            // Later shell changes do not replay it.
            changes.value++
            assertEquals(2, homeRoutes().size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun warmTapsInSuccessionEachOpenTheirOwnWorkoutOnceAboveWhatHomeShows() {
        try {
            plan.complete(setOf("w-1", "w-2"))
            ready()
            start()
            coordinator.open(IosContext.Tab(IosTab.HOME), IosRoute.Activity("run-9"))
            router.activate("w-1")
            router.activate("w-1") // The same banner tapped twice.
            router.activate("w-2")
            assertEquals(
                listOf(
                    IosRoute.Home,
                    IosRoute.Activity("run-9"),
                    IosRoute.Calendar(workoutId = "w-1"),
                    IosRoute.Calendar(workoutId = "w-2"),
                ),
                homeRoutes(),
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aWorkoutNoLongerInThePlanOpensHomeWithAnExplanationAndNoOtherWorkout() {
        try {
            plan.complete(setOf("w-2"))
            ready()
            start()
            shell.selectedTab = IosTab.STRENGTH
            router.activate("w-replaced")
            assertEquals(IosTab.HOME, shell.selectedTab)
            assertEquals(listOf<IosRoute>(IosRoute.Home), homeRoutes())
            assertEquals(listOf(IosReminderDelivery.UNAVAILABLE), notices)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun settingsAndAFullScreenRecordingAreNeverCoveredOrClosedByATap() {
        try {
            plan.complete(setOf("w-1"))
            ready()
            start()
            coordinator.open(IosContext.Tab(IosTab.HOME), IosRoute.Settings)
            router.activate("w-1")
            assertTrue(shell.settings != null, "Settings was closed by a reminder")
            assertEquals(listOf<IosRoute>(IosRoute.Home), homeRoutes())
            coordinator.back(IosContext.Settings, shell.settingsStack!!.list.first())
            changes.value++
            assertEquals(listOf(IosRoute.Home, IosRoute.Calendar(workoutId = "w-1")), homeRoutes())

            // An active, full-screen recording: the tap waits until the run is minimised.
            recordingActive = true
            coordinator.open(IosContext.Tab(IosTab.HOME), IosRoute.Recording())
            router.activate("w-1")
            changes.value++
            assertTrue(router.requests.value != null, "Routed over the full-screen recording")
            assertEquals(1, shell.recordingPresentations)
            coordinator.minimiseRecording()
            changes.value++
            assertNull(router.requests.value)
            assertTrue(shell.recording != null && shell.recordingMinimised, "The run was closed")
            assertEquals(1, shell.recordingPresentations, "A second recorder was presented")
            assertEquals(IosRoute.Calendar(workoutId = "w-1"), homeRoutes().last())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aTapDuringARestoreWaitsForTheReplacementSession() {
        try {
            plan.complete(setOf("w-1"))
            runtime.value = IosAppRuntime.State.Restoring
            start()
            router.activate("w-1")
            assertEquals(listOf<IosRoute>(IosRoute.Home), homeRoutes())
            ready(generation = 2)
            assertEquals(IosRoute.Calendar(workoutId = "w-1"), homeRoutes().last())
        } finally {
            scope.cancel()
        }
    }
}
