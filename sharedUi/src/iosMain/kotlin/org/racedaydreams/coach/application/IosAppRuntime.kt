package org.racedaydreams.coach.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import platform.Foundation.NSThread

/**
 * Process-scoped owner of the single app session (N23-09). The session no longer belongs to a
 * composition: tab switches, pushed screens, sheets and controller recreation never open, close or
 * duplicate it. Only a successful restore replaces it, closing the old session (as 0.22 did) before
 * the new one opens, and a failed start can be retried.
 *
 * Generic over the session type so the ownership rules are testable without a database; the app
 * uses [AppleCoachSession]. All calls must be on the main thread, as opening and closing the
 * session require.
 */
class IosAppRuntime<S : Any>
internal constructor(
    private val openSession: suspend () -> S,
    private val closeSession: suspend (S) -> Unit,
    private val scope: CoroutineScope = mainScope(),
    private val mainThread: () -> Boolean = { NSThread.isMainThread },
) {
    sealed interface State<out S> {
        data object Opening : State<Nothing>

        /**
         * The open session. [generation] grows each time a session replaces another (after a
         * restore), so a screen created for an older session can tell it must not use this one.
         */
        data class Ready<S>(val session: S, val generation: Int) : State<S>

        data class Failed(val message: String) : State<Nothing>

        data object Restoring : State<Nothing>

        data object Deleting : State<Nothing>
    }

    private val mutableState = MutableStateFlow<State<S>>(State.Opening)
    val state: StateFlow<State<S>> = mutableState.asStateFlow()

    /** Sessions this process opened: one, plus one per completed restore. */
    var opened = 0
        private set

    /** Sessions this process closed (only a restore closes one). */
    var closed = 0
        private set

    private var generation = 0
    private var started = false
    private var opening = false

    /** The session, only while it is ready. */
    val session: S?
        get() = (mutableState.value as? State.Ready)?.session

    /** Opens the session once. Later calls do nothing. */
    fun start() {
        check(mainThread())
        if (started) return
        started = true
        open()
    }

    /** After a failed start: try once more. Ignored unless the last attempt failed. */
    fun retry() {
        check(mainThread())
        if (mutableState.value !is State.Failed) return
        open()
    }

    private fun open() {
        if (opening) return
        opening = true
        mutableState.value = State.Opening
        scope.launch {
            try {
                val session =
                    Diagnostics.measure(DiagnosticSubsystem.LIFECYCLE, "session_open") {
                        openSession()
                    }
                opened++
                generation++
                mutableState.value = State.Ready(session, generation)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value =
                    State.Failed(failure.message ?: "Could not open local training data.")
            } finally {
                opening = false
            }
        }
    }

    /**
     * Runs [restoreInto] (the reviewed-backup restore) on the open session, then closes that
     * session and opens a new one on the restored data, as 0.22 did.
     *
     * [onReplaced] runs once the replacement has opened (or failed to open), so the shell can reset
     * its navigation stacks to fresh screens bound to the new session. If [restoreInto] itself
     * fails, the existing session stays open, nothing is reset and [onError] gets the message.
     * Returns false (and does nothing) unless a session is open.
     */
    fun restore(
        restoreInto: suspend (S) -> Unit,
        onError: (String) -> Unit,
        onReplaced: () -> Unit,
    ): Boolean {
        check(mainThread())
        val ready = mutableState.value as? State.Ready ?: return false
        mutableState.value = State.Restoring
        scope.launch {
            try {
                restoreInto(ready.session)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = ready
                onError(failure.message ?: "Could not restore the backup.")
                return@launch
            }
            try {
                closed++
                closeSession(ready.session)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // The data is restored but the old session did not close cleanly: never reuse it.
                // Opening again shows the restored data or an actionable failure.
            }
            val before = generation
            open()
            state.first { it is State.Ready && it.generation > before || it is State.Failed }
            onReplaced()
        }
        return true
    }

    /**
     * Closes the session, runs [erase] on the closed data and opens a new session, whatever [erase]
     * did, so the app always shows what is really there. [onDone] gets null when everything is
     * gone.
     */
    fun delete(erase: suspend () -> Unit, onDone: (Exception?) -> Unit): Boolean {
        check(mainThread())
        val ready = mutableState.value as? State.Ready ?: return false
        mutableState.value = State.Deleting
        scope.launch {
            var problem: Exception? = null
            try {
                closed++
                closeSession(ready.session)
                erase()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                problem = failure
            }
            val before = generation
            open()
            state.first { it is State.Ready && it.generation > before || it is State.Failed }
            onDone(problem)
        }
        return true
    }

    companion object {
        /** Main thread, never cancelled while the process lives. */
        internal fun mainScope(): CoroutineScope =
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
