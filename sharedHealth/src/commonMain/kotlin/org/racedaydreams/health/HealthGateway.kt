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

/** Why a run check did not complete. Categories only; never provider payloads or messages. */
enum class HealthSyncFailure {
    RATE_LIMITED,
    PROVIDER_UNAVAILABLE,
    PROVIDER_ERROR,
    STORAGE,
    UNEXPECTED,
}

/** Last attempt as persisted by the provider adapter, so status survives a restart. */
data class HealthSyncAttempt(
    val attemptedAt: Instant,
    val status: HealthSyncStatus,
    val failure: HealthSyncFailure? = null,
    val lastSuccessAt: Instant? = null,
)

/** Where a provider adapter keeps [HealthSyncAttempt], outside training data and backups. */
interface HealthSyncAttemptStore {
    fun load(): HealthSyncAttempt?

    fun save(attempt: HealthSyncAttempt)
}

/**
 * A health provider could not be read. Its message is written for the person and nothing has been
 * changed, so it is shown as it is rather than as a problem with their own saved data.
 */
class HealthReadFailure(val failure: HealthSyncFailure, message: String, cause: Throwable? = null) :
    IllegalStateException(message, cause)

data class HealthSyncResult(
    val status: HealthSyncStatus,
    val importedCount: Int = 0,
    val windowStart: Instant? = null,
    val windowEnd: Instant? = null,
    val message: String,
    val changes: RunningImportChanges = RunningImportChanges(),
    val checkedAt: Instant? = null,
    val failure: HealthSyncFailure? = null,
    /** Runs imported without a distance/heart-rate value that will be retried next check. */
    val metricRetries: Int = 0,
)

/** Presentation/import boundary. Future providers need not expose Health Connect record types. */
interface HealthGateway {
    fun availability(): HealthAvailability

    suspend fun grantedPermissions(): Set<String>

    suspend fun sync(store: HealthImportRepository): HealthSyncResult

    /** Reads everything the provider still holds, where that differs from a normal check. */
    suspend fun syncFullHistory(store: HealthImportRepository): HealthSyncResult = sync(store)
}

/** Android discovery stages provider reads before entering the local command boundary. */
interface ForegroundHealthGateway : HealthGateway {
    val exercisePermission: String

    fun extendedHistoryAvailable(): Boolean = false

    fun lastCompletedRunCheck(store: HealthImportRepository): Instant? = null

    fun lastSyncAttempt(): HealthSyncAttempt? = null

    suspend fun syncRuns(
        store: HealthImportRepository,
        permissions: Set<String>,
        onRecovery: () -> Unit,
        trigger: String = "unspecified",
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
    ): HealthSyncResult
}

data class RunningImportChanges(val added: Int = 0, val edited: Int = 0, val removed: Int = 0) {
    val any: Boolean
        get() = added + edited + removed > 0
}

/** Validated local write for an explicitly staged measurement import. */
typealias BodyImportCommit = suspend (suspend () -> Unit, () -> Unit) -> Unit
