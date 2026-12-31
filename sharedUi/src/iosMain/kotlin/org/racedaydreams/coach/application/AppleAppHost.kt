package org.racedaydreams.coach.application

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import org.racedaydreams.coach.diagnostics.AppleDiagnostics
import org.racedaydreams.coach.reminders.AppleNotificationRouting
import org.racedaydreams.domain.presentation.BackupText
import org.racedaydreams.domain.presentation.DeletionText
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.health.body.BodyReadWindow
import org.racedaydreams.recording.AppleRecordingClock
import platform.Foundation.NSProcessInfo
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
    // Normally installed by the app delegate before launch finished; installing is idempotent.
    AppleNotificationRouting.install()
    AppleDiagnostics.install()
    val services =
        IosShellServices(
            preferences = NSUserDefaults.standardUserDefaults,
            settingsSection = mutableStateOf(null),
        )
    val deletion = AppleLocalDataDeletion(databasePath, services.preferences, bundleIdentifier)
    val runtime =
        processRuntime
            ?: IosAppRuntime(
                    openSession = {
                        withContext(applicationIoDispatcher()) { deletion.finishInterrupted() }
                        openAppleSession(databasePath, bundleIdentifier, services)
                    },
                    closeSession = { it.close() },
                )
                .also { processRuntime = it }
    val shell = IosShell(runtime, services, isUiTestLaunch())
    val coordinator =
        IosNavigationCoordinator(shell) { runtime.session?.recording?.status?.value != null }
    shell.coordinator = coordinator
    IosShellHolder.shell = shell
    services.restoreOutcome = { shell.presentNotice(it.title, it.detail) }
    services.restore = { reviewed ->
        val recorder = runtime.session?.recording
        // A restore replaces the database under a run being recorded or saved (6D): refused until
        // the run is saved or discarded, so it can never race the finish commit.
        val recordingInProgress =
            recorder != null && (recorder.recordingId != null || recorder.finalisation.finishing)
        val started =
            !recordingInProgress &&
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
                    onError = { services.restoreOutcome(BackupText.restoreFailed(it)) },
                    onReplaced = {
                        // Every screen is rebuilt on the new session; none keeps the closed one.
                        coordinator.resetAfterRestore {
                            runtime.session?.let { confirmRestored(it, services) }
                        }
                    },
                )
        if (recordingInProgress)
            services.restoreOutcome(BackupText.restoreFailed(RESTORE_DURING_RECORDING))
        if (!started) runCatching { reviewed.close() }
    }
    services.deleteData = {
        val recorder = runtime.session?.recording
        if (recorder != null && (recorder.recordingId != null || recorder.finalisation.finishing))
            services.restoreOutcome(DeletionText.FAILED.copy(detail = DeletionText.RECORDING))
        else
            runtime.delete({ withContext(applicationIoDispatcher()) { deletion.erase() } }) {
                failure ->
                services.settingsSection.value = null
                services.setupResumeChecked = false
                // Every screen and draft of the deleted data goes with its stack; Home comes first.
                coordinator.resetAfterRestore {
                    coordinator.select(IosTab.HOME)
                    services.restoreOutcome(
                        if (failure == null) DeletionText.DONE else DeletionText.FAILED
                    )
                }
            }
    }
    IosReminderDelivery(
            router = AppleNotificationRouting.router,
            runtime = runtime.state,
            shellChanges = shell.changes,
            inCurrentPlan = { session, workoutId -> workoutId in session.plannedWorkoutIds() },
            coordinator = { coordinator },
            showUnavailable = { shell.presentNotice("Workout unavailable", it) },
            scope = IosAppRuntime.mainScope(),
        )
        .start()
    attachAppleWidgets(runtime, shell, coordinator, IosAppRuntime.mainScope())
    shell.start()
    runtime.start()
    checkHealthReadingsWhenActive(runtime)
    if (isUiTestLaunch()) simulateUiTestReminder(runtime)
    return shell.root
}

/**
 * Says what the device now holds. Called only with an open session: if the restored data could not
 * be reopened, the shell shows that failure and no success is claimed.
 */
private fun confirmRestored(session: AppleCoachSession<Unit>, services: IosShellServices) {
    IosAppRuntime.mainScope().launch {
        val counts =
            try {
                session.services.historyCounts()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        services.restoreOutcome(BackupText.restored(counts))
    }
}

/**
 * Swift's app delegate calls this from `application(_:willFinishLaunchingWithOptions:)`, so a
 * reminder tap that launches the app reaches the delegate (Apple requires the delegate to be set
 * before launch finishes).
 */
internal const val RESTORE_DURING_RECORDING =
    "A run is being recorded or saved. Finish or discard it, then restore the backup."

/** First in the app delegate, so the whole launch is covered. Installing twice does nothing. */
fun installAppleDiagnostics() {
    AppleDiagnostics.install()
    ScreenReaderGuard.install()
}

fun installAppleNotificationRouting() = AppleNotificationRouting.install()

/** The current plan's workout IDs, once the session's first load has finished. */
private suspend fun AppleCoachSession<Unit>.plannedWorkoutIds(): List<String> =
    services.operations.state
        .first { !it.loading }
        .currentPlan
        ?.plan()
        ?.workouts()
        ?.map { it.id() }
        .orEmpty()

/**
 * UI tests only (simulated activation, not operating-system delivery): `RDD_UI_TEST_REMINDER` set
 * to a workout ID queues a tap at launch exactly as the delegate would, before the session is open;
 * `@first` waits until a plan exists and taps its first workout.
 */
private fun simulateUiTestReminder(runtime: IosAppRuntime<AppleCoachSession<Unit>>) {
    val requested =
        NSProcessInfo.processInfo.environment["RDD_UI_TEST_REMINDER"] as? String ?: return
    if (requested != "@first") {
        AppleNotificationRouting.router.activate(requested)
        return
    }
    IosAppRuntime.mainScope().launch {
        val ready =
            runtime.state.first { it is IosAppRuntime.State.Ready }
                as IosAppRuntime.State.Ready<AppleCoachSession<Unit>>
        // Waits until the test has created a plan, then taps its first workout.
        ready.session.services.operations.state
            .first { it.currentPlan?.plan()?.workouts()?.isNotEmpty() == true }
            .currentPlan
            ?.plan()
            ?.workouts()
            ?.firstOrNull()
            ?.let { AppleNotificationRouting.router.activate(it.id()) }
    }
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
        shortDate = { AppleCalendarDates.label(it).substringBeforeLast(' ') },
    )
}

/**
 * When the app opens or comes back, optional health readings are checked, at most once an hour.
 * Nothing runs in the background.
 */
private fun checkHealthReadingsWhenActive(runtime: IosAppRuntime<AppleCoachSession<Unit>>) {
    platform.Foundation.NSNotificationCenter.defaultCenter.addObserverForName(
        platform.UIKit.UIApplicationDidBecomeActiveNotification,
        null,
        platform.Foundation.NSOperationQueue.mainQueue,
    ) { _ ->
        runtime.session?.healthSignals?.run {
            coordinator.foreground()
            gym.foreground()
        }
    }
}
