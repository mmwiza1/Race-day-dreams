@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.coach.reminders

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSThread
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * The workout a reminder is for (6D, N23-06). Reminders scheduled from 6D carry the workout ID in
 * their user info; reminders scheduled by 0.22 carry it only in the request identifier, which both
 * versions build the same way, so both still open their workout.
 */
object AppleReminderIdentity {
    const val PREFIX = "org.racedaydreams.evening."
    const val WORKOUT_KEY = "rddWorkoutId"
    const val VERSION_KEY = "rddReminderVersion"
    const val VERSION = 1

    fun identifier(workoutId: String) = PREFIX + workoutId

    fun userInfo(workoutId: String): Map<Any?, Any?> =
        mapOf(WORKOUT_KEY to workoutId, VERSION_KEY to VERSION)

    fun isReminder(identifier: String) = identifier.startsWith(PREFIX)

    /**
     * The workout ID, or null when the notification is not a workout reminder or names no workout.
     * Only the app's own reminder identifiers are trusted.
     */
    fun workoutId(identifier: String, userInfo: Map<Any?, *>?): String? {
        if (!isReminder(identifier)) return null
        val explicit = (userInfo?.get(WORKOUT_KEY) as? String)?.trim()
        if (!explicit.isNullOrEmpty()) return explicit
        return identifier.removePrefix(PREFIX).trim().takeIf { it.isNotEmpty() }
    }
}

/**
 * The process's queue of reminder taps. A tap is held here until the app session and the native
 * shell are ready to show it, and is then consumed exactly once. A later tap replaces one that has
 * not been shown yet: only the most recent reminder the person tapped is opened.
 */
class AppleReminderRouter(private val mainThread: () -> Boolean = { NSThread.isMainThread }) {
    data class Activation(val workoutId: String, val sequence: Long)

    private var sequence = 0L
    private val pending = MutableStateFlow<Activation?>(null)

    /** The tap waiting to be shown, if any. */
    val requests: StateFlow<Activation?> = pending.asStateFlow()

    fun activate(workoutId: String) {
        check(mainThread())
        val id = workoutId.trim()
        if (id.isEmpty()) return
        pending.value = Activation(id, ++sequence)
    }

    /**
     * Claims [activation] for showing. False when it was already shown or a newer tap replaced it.
     */
    fun consume(activation: Activation): Boolean {
        check(mainThread())
        if (pending.value != activation) return false
        pending.value = null
        return true
    }
}

/**
 * The notification centre delegate. It is installed before launch finishes (so a tap that launches
 * the app is delivered) and lives for the whole process. A workout reminder that arrives while the
 * app is open is shown as the system banner; the app draws no banner of its own. Gym rest and
 * recording alerts keep their 0.22 behaviour (not shown while the app is open). A tap only queues
 * navigation: it never starts, completes, deletes or changes a workout.
 */
class AppleNotificationDelegate(private val router: AppleReminderRouter) :
    NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        withCompletionHandler(foregroundPresentation(willPresentNotification.request.identifier))
    }

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        try {
            val request = didReceiveNotificationResponse.notification.request
            val workoutId =
                if (
                    didReceiveNotificationResponse.actionIdentifier ==
                        UNNotificationDefaultActionIdentifier
                )
                    AppleReminderIdentity.workoutId(request.identifier, request.content.userInfo)
                else null
            // The centre may call on another queue; the router and navigation are main-thread only.
            if (workoutId != null) {
                if (NSThread.isMainThread) router.activate(workoutId)
                else dispatch_async(dispatch_get_main_queue()) { router.activate(workoutId) }
            }
        } finally {
            withCompletionHandler()
        }
    }

    companion object {
        /** Banner, Notification Centre list and sound for workout reminders; nothing for others. */
        fun foregroundPresentation(identifier: String): UNNotificationPresentationOptions =
            if (AppleReminderIdentity.isReminder(identifier))
                UNNotificationPresentationOptionBanner or
                    UNNotificationPresentationOptionList or
                    UNNotificationPresentationOptionSound
            else 0u
    }
}

/** The one router and delegate for the process; the centre holds its delegate weakly. */
object AppleNotificationRouting {
    val router = AppleReminderRouter()
    private var delegate: AppleNotificationDelegate? = null

    /** Installs the delegate once. Call before application launch finishes. */
    fun install() {
        check(NSThread.isMainThread)
        if (delegate != null) return
        val installed = AppleNotificationDelegate(router)
        delegate = installed
        UNUserNotificationCenter.currentNotificationCenter().delegate = installed
    }

    val installed: Boolean
        get() = delegate != null
}
