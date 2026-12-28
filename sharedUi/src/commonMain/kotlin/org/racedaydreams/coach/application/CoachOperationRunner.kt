package org.racedaydreams.coach.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.health.HealthReadFailure

/**
 * Serialises application commands across features and publishes one coherent read model.
 *
 * Feature coordinators own their operations. They do not each create a competing copy of
 * application state or a separate transaction/database. Success callbacks run in the caller's
 * lifecycle scope, after the refreshed snapshot has been published.
 */
class CoachOperationRunner(
    private val scope: CoroutineScope,
    private val readSnapshot: suspend () -> CoachUiState,
    private val ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
    private val preserveHealthAccess: Boolean = false,
    /** Puts saved data right before it is shown; true when the snapshot must be read again. */
    private val repair: (CoachUiState) -> Boolean = { false },
) {
    private val mutex = Mutex()
    private val externalGeneration = MutableStateFlow(0L)
    internal val externalUpdateGeneration: Long
        get() = externalGeneration.value

    private val mutableState = MutableStateFlow(CoachUiState())
    val state: StateFlow<CoachUiState> = mutableState.asStateFlow()
    val current: CoachUiState
        get() = state.value

    fun update(transform: (CoachUiState) -> CoachUiState) {
        mutableState.update(transform)
    }

    /** A calendar view being saved. Reads that began earlier must not bring the old one back. */
    private var chosenCalendarView: String? = null

    /**
     * Shows the view at once and saves it. Nothing else changed, so nothing is read again: with
     * years of training that would keep the page waiting.
     */
    internal fun chooseCalendarView(view: String, save: () -> Unit) {
        chosenCalendarView = view
        update { it.copy(calendarView = view) }
        scope.launch {
            try {
                serialiseDraftWrite(save)
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                showFailure(failure)
            }
            if (chosenCalendarView == view) chosenCalendarView = null
        }
    }

    /** Saves something the page already shows. Failing only means it is asked again another day. */
    internal fun saveQuietly(transform: (CoachUiState) -> CoachUiState, save: () -> Unit) {
        update(transform)
        scope.launch {
            try {
                serialiseDraftWrite(save)
                // A refresh that was already reading may have put the old value back.
                update(transform)
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
            }
        }
    }

    /** True while a mergeable refresh is queued and has not started reading. Main thread only. */
    private var mergeableRefreshWaiting = false

    /**
     * Re-reads and publishes the snapshot.
     *
     * With [merge], a request made while another merged refresh is still queued, and has not yet
     * started reading, is folded into it. Resuming the app, returning from a permission screen and
     * re-entering a screen often ask at almost the same moment; the queued refresh reads after all
     * of those requests, so it already sees every change made before them, and one full read
     * replaces several. A refresh that has started reading is never relied on: a later request
     * queues a new read, so data is never left stale. Only use [merge] when [beforeRead] does
     * nothing. Call on the [scope]'s main thread.
     */
    fun refresh(beforeRead: suspend () -> Unit = {}, merge: Boolean = false) {
        if (merge) {
            if (mergeableRefreshWaiting) return
            mergeableRefreshWaiting = true
        }
        scope.launch {
            var waiting = merge
            update { it.copy(busy = true, error = null) }
            try {
                mutex.withLock {
                    if (waiting) {
                        mergeableRefreshWaiting = false
                        waiting = false
                    }
                    beforeRead()
                    publishSnapshot()
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                showFailure(failure)
            } finally {
                // Cancelled before reading: let the next request queue its own refresh.
                if (waiting) mergeableRefreshWaiting = false
            }
        }
    }

    fun submit(
        message: String? = null,
        onSuccess: () -> Unit = {},
        /** Receives the same message shown to the runner, after state is left unchanged. */
        onFailure: (String) -> Unit = {},
        invalidatesExternalReads: Boolean = false,
        /** Shown and announced while this runs, for work long enough to look stuck. */
        progress: String? = null,
        operation: suspend () -> Unit,
    ) {
        scope.launch {
            update { it.copy(busy = true, busyLabel = progress, error = null, message = null) }
            try {
                mutex.withLock {
                    withContext(ioDispatcher) { operation() }
                    if (invalidatesExternalReads) {
                        externalGeneration.update { it + 1 }
                        update {
                            it.copy(activitySync = org.racedaydreams.coach.ActivitySyncState())
                        }
                    }
                    publishSnapshot()
                    // Publish and deliver this command as one serial boundary. A queued
                    // feature must not replace its read model before its callback observes it.
                    onSuccess()
                    if (message != null) update { it.copy(message = message) }
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                Diagnostics.record(
                    DiagnosticSubsystem.PERSISTENCE,
                    "local_command",
                    DiagnosticOutcome.FAILED,
                    error = failure,
                    errorCategory =
                        when (failure) {
                            is IllegalArgumentException -> "validation"
                            is HealthReadFailure -> "health-read"
                            else -> "storage"
                        },
                    recoveryAction = "existing-data-left-in-place",
                )
                val message = failureMessage(failure)
                onFailure(message)
                update { it.copy(loading = false, busy = false, busyLabel = null, error = message) }
            }
        }
    }

    /** Draft writes share the command lock without refreshing or clearing the form. */
    suspend fun serialiseDraftWrite(operation: () -> Unit) {
        mutex.withLock { withContext(ioDispatcher) { operation() } }
    }

    /** Recheck permissions outside the lock if a local command was ahead of the staged write. */
    suspend fun <T> commitExternalUpdate(
        generation: Long,
        validate: suspend () -> Unit,
        writes: () -> T,
        refresh: (T) -> Boolean,
    ): T {
        while (true) {
            check(generation == externalUpdateGeneration) {
                "Local history was replaced during sync."
            }
            validate()
            currentCoroutineContext().ensureActive()
            if (mutex.tryLock()) break
            mutex.withLock {}
        }
        try {
            check(generation == externalUpdateGeneration) {
                "Local history was replaced during sync."
            }
            val result = withContext(ioDispatcher) { writes() }
            if (refresh(result)) {
                try {
                    publishSnapshot()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    // SQL already succeeded. Report a snapshot failure independently.
                    showFailure(failure)
                }
            }
            return result
        } finally {
            mutex.unlock()
        }
    }

    private var snapshotsPublished = 0

    private suspend fun publishSnapshot() {
        val first = snapshotsPublished == 0
        val snapshot =
            Diagnostics.measure(
                DiagnosticSubsystem.PERFORMANCE,
                if (first) "initial_dashboard_load" else "dashboard_snapshot",
                context = mapOf("thread" to "background"),
            ) {
                val read = readSnapshot()
                if (withContext(ioDispatcher) { repair(read) }) readSnapshot() else read
            }
        snapshotsPublished++
        update {
            snapshot.copy(
                calendarView = chosenCalendarView ?: snapshot.calendarView,
                message = it.message,
                savedProfileRevision = it.savedProfileRevision,
                activitySync = it.activitySync,
                healthHistoryAvailable = it.healthHistoryAvailable,
                healthPermissions =
                    if (preserveHealthAccess) it.healthPermissions else snapshot.healthPermissions,
                healthAvailability =
                    if (preserveHealthAccess) it.healthAvailability else snapshot.healthAvailability,
            )
        }
    }

    private fun showFailure(failure: Exception) {
        Diagnostics.record(
            DiagnosticSubsystem.PERSISTENCE,
            "snapshot_read",
            DiagnosticOutcome.FAILED,
            error = failure,
            errorCategory = "storage",
            recoveryAction = "existing-data-left-in-place",
        )
        val message = failureMessage(failure)
        update { it.copy(loading = false, busy = false, busyLabel = null, error = message) }
    }

    // Preserve retained observations and input; corruption is never replaced by defaults.
    private fun failureMessage(failure: Exception): String =
        if (failure is IllegalArgumentException) {
            failure.message ?: "Check the entered values."
        } else if (failure is HealthReadFailure) {
            failure.message ?: "Health data could not be read."
        } else {
            "Your local data could not be read or saved. It has been left in place. Try again, or use the confirmed local-data reset."
        }
}

internal expect fun applicationIoDispatcher(): CoroutineDispatcher
