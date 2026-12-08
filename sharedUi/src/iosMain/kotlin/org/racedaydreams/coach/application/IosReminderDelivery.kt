package org.racedaydreams.coach.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.racedaydreams.coach.reminders.AppleReminderRouter

/**
 * Shows queued reminder taps (6D). A tap is shown once the session is open, its plan has loaded and
 * the shell can show it ([IosNavigationCoordinator.canOpenReminder]); until then it waits, whether
 * the app is still starting (cold start), restoring a backup, or the person is in Settings or a
 * full-screen recording. The workout is resolved against the plan as it is when the tap is shown,
 * not when the reminder was scheduled.
 *
 * Generic over the session so the ordering rules are testable without a database.
 */
internal class IosReminderDelivery<S : Any>(
    private val router: AppleReminderRouter,
    private val runtime: StateFlow<IosAppRuntime.State<S>>,
    /** Bumped whenever Settings or the recording is presented, minimised or closed. */
    private val shellChanges: StateFlow<Int>,
    /** Waits for the session's plan to load, then says whether it still has the workout. */
    private val inCurrentPlan: suspend (S, String) -> Boolean,
    private val coordinator: () -> IosNavigationCoordinator,
    private val showUnavailable: (String) -> Unit,
    private val scope: CoroutineScope,
) {
    fun start(): Job =
        scope.launch {
            combine(router.requests, runtime, shellChanges) { activation, state, _ ->
                    activation to state
                }
                .collectLatest { (activation, state) ->
                    if (activation == null) return@collectLatest
                    val ready = state as? IosAppRuntime.State.Ready ?: return@collectLatest
                    val available = inCurrentPlan(ready.session, activation.workoutId)
                    // Checked after the plan has loaded: the person may have opened Settings or
                    // returned to the run meanwhile. The tap then waits for the next change.
                    if (!coordinator().canOpenReminder()) return@collectLatest
                    if (runtime.value != state || !router.consume(activation)) return@collectLatest
                    coordinator().openReminder(activation.workoutId, available)
                    if (!available) showUnavailable(UNAVAILABLE)
                }
        }

    companion object {
        const val UNAVAILABLE =
            "The workout from that reminder is no longer in your current plan. Here is Home instead."
    }
}
