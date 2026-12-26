package org.racedaydreams.coach.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.racedaydreams.domain.UserProfile

/**
 * UX26-034: keeps the unsaved goal form in the existing `onboarding_draft` store.
 *
 * It lives as long as the session, not the screen, so leaving the form straight after typing still
 * writes the last answer. Every change is written at once: nothing waits for the app to close. Call
 * on the main thread.
 */
class GoalDraftCoordinator(
    private val scope: CoroutineScope,
    private val operations: CoachOperationRunner,
    private val profile: ProfileOperations,
) {
    private val latest = MutableStateFlow<String?>(null)
    private var write: Job? = null
    private var saving = false

    /** The newest answers, for a snapshot read while their write is still queued. */
    val retained: String?
        get() = latest.value

    fun changed(json: String) {
        if (saving || json == latest.value) return
        latest.value = json
        operations.update { it.copy(draft = json) }
        store(json)
    }

    private fun store(json: String) {
        write?.cancel()
        write =
            scope.launch {
                try {
                    operations.serialiseDraftWrite { profile.saveDraft(json) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    operations.update {
                        it.copy(
                            error =
                                "The latest draft could not be saved. Keep this form open and try again."
                        )
                    }
                }
            }
    }

    /** Saves the goal; the same transaction removes the draft. A second tap does nothing. */
    fun save(
        goal: UserProfile,
        eligible: Boolean,
        onFailure: (String) -> Unit = {},
        onSuccess: () -> Unit,
    ) {
        if (saving) return
        saving = true
        write?.cancel()
        operations.submit(
            message = "Your goal and routine are saved on this device.",
            onSuccess = {
                forget()
                saving = false
                onSuccess()
            },
            onFailure = {
                saving = false
                latest.value?.let(::store)
                onFailure(it)
            },
        ) {
            profile.save(goal, eligible)
        }
    }

    fun discard(onSuccess: () -> Unit = {}) {
        if (saving) return
        write?.cancel()
        forget()
        operations.submit(onSuccess = onSuccess) { profile.clearDraft() }
    }

    private fun forget() {
        latest.value = null
        operations.update { it.copy(draft = null) }
    }
}
