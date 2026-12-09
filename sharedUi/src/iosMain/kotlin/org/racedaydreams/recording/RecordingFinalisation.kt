package org.racedaydreams.recording

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns an accepted Finish & save for the recording session (6D, H22-05), so the screen that asked
 * for it can be dismissed, recreated or minimised without cancelling or restarting the save.
 * - A finish is accepted at most once per recording while it runs, and never again once that
 *   recording is saved: repeated taps or a recreated screen cannot start a second save.
 * - The commit runs to completion even if the session scope is cancelled meanwhile (a restore or
 *   close waits for it, because closing joins the scope), so it is never interrupted between the
 *   durable commit and the result.
 * - Work after the commit (diagnostics) can fail without turning a saved run into a failure.
 * - A failed commit is published with its message; the caller keeps the staged evidence, so a retry
 *   can be requested and the repository's idempotent finish returns the same activity.
 *
 * Process termination or suspension is outside what this can protect: the staged recording is then
 * recovered at the next launch (or, if the commit was durable, the activity is already saved and
 * the staging row finished).
 */
class RecordingFinalisation(private val scope: CoroutineScope) {
    sealed interface State {
        data object Idle : State

        data class Finishing(val recordingId: String) : State

        data class Saved(val recordingId: String, val activityId: String) : State

        data class Failed(val recordingId: String, val message: String) : State
    }

    private val mutableState = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = mutableState.asStateFlow()
    private var job: Job? = null

    /** True while an accepted finish has not produced its result. */
    val finishing: Boolean
        get() = mutableState.value is State.Finishing

    /**
     * Accepts a finish for [recordingId] unless one is running or that recording is already saved.
     * [commit] returns the saved activity's ID; [afterCommit] runs once it is durable, and its
     * failures are ignored. Returns whether the request was accepted.
     */
    fun request(
        recordingId: String,
        commit: suspend () -> String,
        afterCommit: suspend (String) -> Unit = {},
    ): Boolean {
        if (job?.isActive == true) return false
        val current = mutableState.value
        if (current is State.Saved && current.recordingId == recordingId) return false
        mutableState.value = State.Finishing(recordingId)
        // Started at once, on the caller's thread: a session already being cancelled still runs
        // it, because the commit is non-cancellable from its first instruction.
        job =
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) {
                    val activityId =
                        try {
                            commit()
                        } catch (failure: Exception) {
                            mutableState.value =
                                State.Failed(
                                    recordingId,
                                    failure.message.takeUnless {
                                        failure is CancellationException || it.isNullOrBlank()
                                    } ?: FAILED,
                                )
                            return@withContext
                        }
                    // Published before the follow-up work, which can never undo it.
                    mutableState.value = State.Saved(recordingId, activityId)
                    try {
                        afterCommit(activityId)
                    } catch (_: Exception) {
                        // Diagnostics after a durable commit are best effort.
                    }
                }
            }
        return true
    }

    /**
     * The saved run was opened: forget the result so a later recording starts from Idle. Ignored
     * unless [activityId] is the saved result.
     */
    fun acknowledge(activityId: String) {
        val current = mutableState.value
        if (current is State.Saved && current.activityId == activityId)
            mutableState.value = State.Idle
    }

    /** The person read a failure message; the staged run stays recoverable either way. */
    fun dismissFailure() {
        if (mutableState.value is State.Failed) mutableState.value = State.Idle
    }

    /** Waits for an accepted finish to produce its result (used before closing a session). */
    suspend fun join() {
        job?.join()
    }

    companion object {
        const val FAILED = "Could not save the run. Your recording is kept; try again."
    }
}
