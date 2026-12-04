package org.racedaydreams.health

import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.time.Instant

enum class HealthSyncStatus {
    SUCCESS,
    PARTIAL,
    PERMISSION_REQUIRED,
    UNAVAILABLE,
    UPDATE_REQUIRED,
    FAILED,
}

data class HealthSyncResult(
    val status: HealthSyncStatus,
    val importedCount: Int = 0,
    val windowStart: Instant? = null,
    val windowEnd: Instant? = null,
    val message: String,
    val changes: RunningImportChanges = RunningImportChanges(),
    val checkedAt: Instant? = null,
)

/** Presentation/import boundary. Future providers need not expose Health Connect record types. */
interface HealthGateway {
    fun availability(): HealthAvailability

    suspend fun grantedPermissions(): Set<String>

    suspend fun sync(store: HealthImportRepository): HealthSyncResult
}

/** Android discovery stages provider reads before entering the local command boundary. */
interface ForegroundHealthGateway : HealthGateway {
    val exercisePermission: String

    fun extendedHistoryAvailable(): Boolean = false

    fun lastCompletedRunCheck(store: HealthImportRepository): Instant? = null

    suspend fun syncRuns(
        store: HealthImportRepository,
        permissions: Set<String>,
        onRecovery: () -> Unit,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
    ): HealthSyncResult
}

data class RunningImportChanges(val added: Int = 0, val edited: Int = 0, val removed: Int = 0) {
    val any: Boolean
        get() = added + edited + removed > 0
}

/** Validated local write for an explicitly staged measurement import. */
typealias BodyImportCommit = suspend (suspend () -> Unit, () -> Unit) -> Unit
