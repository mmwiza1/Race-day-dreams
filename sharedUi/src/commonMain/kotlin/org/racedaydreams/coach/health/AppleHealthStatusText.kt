package org.racedaydreams.coach.health

import org.racedaydreams.health.HealthSyncAttempt
import org.racedaydreams.health.HealthSyncFailure
import org.racedaydreams.health.HealthSyncStatus

/** What Settings says about the last Apple Health import; [time] formats a moment for display. */
fun appleHealthStatusText(
    attempt: HealthSyncAttempt?,
    time: (org.racedaydreams.domain.time.Instant) -> String,
): String? {
    if (attempt == null) return null
    if (attempt.status != HealthSyncStatus.FAILED)
        return "Last import: ${time(attempt.attemptedAt)}."
    val reason =
        when (attempt.failure) {
            HealthSyncFailure.PROVIDER_UNAVAILABLE ->
                "Apple Health is closed while the iPhone is locked."
            HealthSyncFailure.STORAGE -> "The runs could not be saved on this iPhone."
            else -> "Apple Health did not complete the read."
        }
    val success =
        attempt.lastSuccessAt?.let { " The last successful import was ${time(it)}." }.orEmpty()
    return "The import on ${time(attempt.attemptedAt)} did not finish. $reason Nothing already imported was changed; you can try again.$success"
}
