package org.racedaydreams.coach.application

import androidx.compose.runtime.mutableStateOf
import kotlinx.datetime.Instant
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.health.body.BodyReadWindow
import org.racedaydreams.recording.AppleRecordingClock
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

/** The process's single app runtime: one session for the whole app, whatever the screens do. */
private var processRuntime: IosAppRuntime<AppleCoachSession<Unit>>? = null

/**
 * Swift's entry point (unchanged name): returns the native iOS shell (Part 6B), a UIKit tab bar
 * with one navigation stack per tab, coordinated from Kotlin. The session is owned by the
 * process-scoped [IosAppRuntime], not by any screen or composition.
 */
fun raceDayViewController(databasePath: String, bundleIdentifier: String): UIViewController {
    val services =
        IosShellServices(
            preferences = NSUserDefaults.standardUserDefaults,
            settingsSection = mutableStateOf(null),
            restoreError = mutableStateOf(null),
        )
    val runtime =
        processRuntime
            ?: IosAppRuntime(
                    openSession = { openAppleSession(databasePath, bundleIdentifier, services) },
                    closeSession = { it.close() },
                )
                .also { processRuntime = it }
    val shell = IosShell(runtime, services, isUiTestLaunch())
    val coordinator =
        IosNavigationCoordinator(shell) { runtime.session?.recording?.status?.value != null }
    shell.coordinator = coordinator
    IosShellHolder.shell = shell
    services.restore = { reviewed ->
        services.restoreError.value = null
        val started =
            runtime.restore(
                restoreInto = { session ->
                    try {
                        session.services.operations.serialiseDraftWrite {
                            session.backupDocuments.restoreReviewed(reviewed)
                        }
                    } finally {
                        // Closed whatever the outcome, as in 0.22.
                        runCatching { reviewed.close() }
                    }
                },
                onError = { services.restoreError.value = it },
                // Every screen is rebuilt on the new session; no screen keeps the closed one.
                onReplaced = coordinator::resetAfterRestore,
            )
        if (!started) runCatching { reviewed.close() }
    }
    shell.start()
    runtime.start()
    return shell.root
}

private suspend fun openAppleSession(
    databasePath: String,
    bundleIdentifier: String,
    services: IosShellServices,
): AppleCoachSession<Unit> {
    val preferences = services.preferences
    return AppleCoachSession.open(
        path = databasePath,
        bundleIdentifier = bundleIdentifier,
        readWindow = {
            val now = AppleRecordingClock.now()
            BodyReadWindow(
                Instant.fromEpochSeconds(now.getEpochSecond() - 84 * 86_400L, now.getNano()),
                Instant.fromEpochSeconds(now.getEpochSecond(), now.getNano()),
            )
        },
        selectedWorkouts = { preferences.boolForKey(services.workoutKey) },
        selectedBodyMetrics = services.metrics,
        savedDraft = { null },
        documents = {
            object : SettingsPlatform<Unit> {
                override val restoredMessage = ""

                override fun exportBackup(file: Unit) = error("Use the system backup picker.")

                override fun restoreBackup(file: Unit) = error("Restore is unavailable.")

                override fun reset() = error("Reset is unavailable.")

                override fun saveReminderPreferences(preferences: ReminderSettings) =
                    error("Use the app reminder settings.")
            }
        },
        shortDate = {
            "${it.getDayOfMonth().toString().padStart(2, '0')}/${it.getMonthValue().toString().padStart(2, '0')}"
        },
    )
}
