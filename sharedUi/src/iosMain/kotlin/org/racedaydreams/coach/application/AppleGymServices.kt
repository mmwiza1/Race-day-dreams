@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.coach.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import org.racedaydreams.coach.strength.GymBlockAlert
import org.racedaydreams.coach.strength.GymNowRetainedState
import org.racedaydreams.coach.strength.SharedGymNowCoordinator
import org.racedaydreams.coach.strength.gymTimerAlert
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.Offsets
import org.racedaydreams.recording.AppleRecordingClock
import org.racedaydreams.storage.*
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.*

/** Gym actuals stay in SQLite. Only unsaved input is in the app's private defaults. */
internal fun appleGymCoordinator(
    database: SqlDatabase,
    scope: CoroutineScope,
    programming: StrengthProgrammingRepository,
    coaching: CoachingRepository,
    nextId: () -> String,
): SharedGymNowCoordinator {
    val now = AppleRecordingClock::now
    val executions = SqliteGymExecutions(database, now, PortableLegacyStrengthFingerprint)
    val legacy = SqliteLegacyGymProgrammes(database)
    val epoch = NSUUID().UUIDString
    val alerts = AppleGymRestAlerts()
    return SharedGymNowCoordinator(
        database,
        executions,
        SqliteGymAssociations(database, now),
        programming,
        coaching,
        legacy::version,
        executions::favourites,
        executions::recentActual,
        executions::finishedActualIds,
        AppleTypedDrafts,
        scope,
        GymWorkoutSessionCoordinator.TickSource {
            GymExecution.Tick(epoch, AppleRecordingClock.monotonicMillis(), now())
        },
        { GymRestTimer.Clock(epoch, AppleRecordingClock.monotonicMillis()) },
        alerts::sync,
        now,
        { instant ->
            val at =
                kotlinx.datetime.Instant.fromEpochSeconds(
                    instant.getEpochSecond(),
                    instant.getNano(),
                )
            Offsets.ofTotalSeconds(TimeZone.currentSystemDefault().offsetAt(at).totalSeconds)
        },
        nextId,
        syncBlockAlerts = AppleGymBlockAlerts()::sync,
    )
}

/** The gym rest alert's request identifier (unchanged since 0.22). */
internal const val APPLE_GYM_REST_ALERT_ID = "org.racedaydreams.gym.rest"

private class AppleGymRestAlerts {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val identifier = APPLE_GYM_REST_ALERT_ID

    fun sync(timer: GymRestTimer?, preferences: GymRestTimer.Preferences) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(identifier))
        if (
            !preferences.notifications() ||
                timer == null ||
                timer.purpose() == GymRestTimer.Purpose.STOPWATCH ||
                timer.phase() != GymRestTimer.Phase.RUNNING
        )
            return
        if (timer.remainingMillis() <= 0) return
        val content =
            UNMutableNotificationContent().apply {
                val (title, body) = gymTimerAlert(timer.purpose())
                setTitle(title)
                setBody(body)
                if (preferences.audio()) setSound(UNNotificationSound.defaultSound())
            }
        val trigger =
            UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                (timer.remainingMillis() / 1000.0).coerceAtLeast(1.0),
                false,
            )
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(identifier, content, trigger),
            null,
        )
    }
}

/**
 * 0.41: the coming changes of a timed block, planned ahead because the app sleeps on a locked
 * phone. iOS keeps a limited number of notifications for the whole app, so the next ones and the
 * end are planned; the list is made again at every change of the workout.
 */
private class AppleGymBlockAlerts {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    fun sync(alerts: List<GymBlockAlert>, preferences: GymRestTimer.Preferences) {
        center.removePendingNotificationRequestsWithIdentifiers((0 until MOST).map(::identifier))
        if (!preferences.notifications()) return
        val planned =
            (alerts.filter { !it.end }.take(MOST - 1) + alerts.filter { it.end }).filter {
                it.inMillis > 0
            }
        planned.forEachIndexed { index, alert ->
            val content =
                UNMutableNotificationContent().apply {
                    setTitle(alert.title)
                    setBody(alert.text)
                    if (preferences.audio()) setSound(UNNotificationSound.defaultSound())
                }
            center.addNotificationRequest(
                UNNotificationRequest.requestWithIdentifier(
                    identifier(index),
                    content,
                    UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                        alert.inMillis / 1000.0,
                        false,
                    ),
                ),
                null,
            )
        }
    }

    private fun identifier(index: Int) = "org.racedaydreams.gym.block.$index"

    private companion object {
        const val MOST = 30
    }
}

/** Unfinished input in the app's private defaults; see TypedDraft. */
internal object AppleTypedDrafts : GymNowRetainedState {
    private val defaults = NSUserDefaults.standardUserDefaults

    private fun key(value: String) = "gym.input.$value"

    override fun get(key: String): Any? =
        when (val stored = defaults.objectForKey(key(key))) {
            is platform.Foundation.NSNumber -> stored.intValue
            else -> stored
        }

    override fun set(key: String, value: Any?) {
        defaults.setObject(value, key(key))
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey(key(key))
    }

    override fun strings(key: String): List<String>? =
        defaults.arrayForKey(key(key))?.filterIsInstance<String>()
}
