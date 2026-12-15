package org.racedaydreams.coach

import org.racedaydreams.domain.time.Instant
import org.racedaydreams.health.HealthSyncFailure
import org.racedaydreams.health.HealthSyncStatus
import org.racedaydreams.health.RunningImportChanges

data class ActivitySyncState(
    val checking: Boolean = false,
    val recovering: Boolean = false,
    val lastChecked: Instant? = null,
    val result: HealthSyncStatus? = null,
    val changes: RunningImportChanges = RunningImportChanges(),
    val bodyFailed: Boolean = false,
    /** Last attempt, successful or not; [lastChecked] remains the last successful check. */
    val lastAttempted: Instant? = null,
    val failure: HealthSyncFailure? = null,
    val metricRetries: Int = 0,
)
