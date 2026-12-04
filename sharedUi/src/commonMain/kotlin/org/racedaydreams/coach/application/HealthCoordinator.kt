package org.racedaydreams.coach.application

import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.ActivitySyncState
import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.health.*

/** Requests arrive on the host's main dispatcher. Provider reads never own the command mutex. */
class HealthCoordinator(
    private val operations: CoachOperationRunner,
    private val health: HealthGateway,
    private val imports: HealthImportRepository,
    private val bodyPermissions: Set<String>,
    private val syncBodyMeasurements: suspend () -> String,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val stageBodyMeasurements: (suspend (suspend () -> Unit, () -> Unit) -> String)? = null,
    private val elapsedMillis: () -> Long =
        TimeSource.Monotonic.markNow().let { start -> { start.elapsedNow().inWholeMilliseconds } },
) {
    private var active: Job? = null
    private var foreground = false
    private var wantsBody = false
    private var checkScopeAgain = false
    private var successfulScope: Set<String>? = null
    private var successElapsed = 0L

    fun foregroundChanged(visible: Boolean) {
        if (foreground == visible) return
        foreground = visible
        if (visible) requestCheck()
    }

    fun syncHealth() {
        if (health is ForegroundHealthGateway) requestCheck(manual = true)
        else
            operations.submit {
                // HealthKit retains its explicit, selected import transaction.
                val result = health.sync(imports)
                val body =
                    if (health.grantedPermissions().any { it in bodyPermissions })
                        syncBodyMeasurements()
                    else null
                operations.update {
                    it.copy(message = listOfNotNull(result.message, body).joinToString("\n"))
                }
            }
    }

    fun permissionResult(granted: Set<String>) {
        if (granted.isNotEmpty()) syncHealth()
        else {
            operations.update {
                it.copy(
                    message =
                        "Health access was not granted. You can continue with optional manual details and use the app without it."
                )
            }
            if (health is ForegroundHealthGateway) requestCheck() else operations.refresh()
        }
    }

    private fun requestCheck(manual: Boolean = false) {
        val gateway = health as? ForegroundHealthGateway ?: return
        wantsBody = wantsBody || manual
        if (active != null) {
            checkScopeAgain = true
            return
        }
        active =
            scope.launch(start = CoroutineStart.LAZY) {
                try {
                    operations.state.first { !it.loading }
                    if (operations.current.activitySync.lastChecked == null) {
                        val generation = operations.externalUpdateGeneration
                        val last =
                            withContext(applicationIoDispatcher()) {
                                gateway.lastCompletedRunCheck(imports)
                            }
                        if (last != null && generation == operations.externalUpdateGeneration)
                            updateStatus { it.copy(lastChecked = last) }
                    }
                    checkActivities(gateway)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    successfulScope = null
                    updateStatus { it.copy(result = HealthSyncStatus.FAILED) }
                } finally {
                    active = null
                    wantsBody = false
                    checkScopeAgain = false
                    updateStatus { it.copy(checking = false, recovering = false) }
                }
            }
        active?.start()
    }

    private suspend fun checkActivities(gateway: ForegroundHealthGateway) {
        for (attempt in 0..1) {
            checkScopeAgain = false
            val generation = operations.externalUpdateGeneration
            val (available, grants, extendedHistory) =
                withContext(applicationIoDispatcher()) {
                    val available = gateway.availability()
                    if (available == HealthAvailability.AVAILABLE)
                        Triple(
                            available,
                            gateway.grantedPermissions(),
                            gateway.extendedHistoryAvailable(),
                        )
                    else Triple(available, emptySet(), false)
                }
            operations.update {
                it.copy(
                    healthAvailability = available,
                    healthPermissions = grants,
                    healthHistoryAvailable = extendedHistory,
                )
            }
            if (!foreground && !wantsBody) return
            if (
                attempt == 0 &&
                    !wantsBody &&
                    available == HealthAvailability.AVAILABLE &&
                    grants == successfulScope &&
                    operations.current.activitySync.lastChecked != null &&
                    elapsedMillis() - successElapsed < 15_000L
            )
                return

            val result =
                when {
                    available == HealthAvailability.UPDATE_REQUIRED ->
                        HealthSyncResult(HealthSyncStatus.UPDATE_REQUIRED, message = "")
                    available != HealthAvailability.AVAILABLE ->
                        HealthSyncResult(HealthSyncStatus.UNAVAILABLE, message = "")
                    gateway.exercisePermission !in grants ->
                        HealthSyncResult(HealthSyncStatus.PERMISSION_REQUIRED, message = "")
                    else -> {
                        updateStatus {
                            it.copy(
                                checking = true,
                                recovering = false,
                                changes = RunningImportChanges(),
                            )
                        }
                        gateway.syncRuns(
                            imports,
                            grants,
                            { updateStatus { it.copy(recovering = true) } },
                        ) { validate, write ->
                            operations.commitExternalUpdate(generation, validate, write) { it.any }
                        }
                    }
                }
            if (generation != operations.externalUpdateGeneration) {
                successfulScope = null
                return
            }
            val checked = result.status in setOf(HealthSyncStatus.SUCCESS, HealthSyncStatus.PARTIAL)
            successfulScope = grants.takeIf { checked }
            if (checked) successElapsed = elapsedMillis()
            updateStatus {
                it.copy(
                    checking = false,
                    recovering = false,
                    result = result.status,
                    changes = result.changes,
                    lastChecked = if (checked) result.checkedAt ?: now() else it.lastChecked,
                )
            }

            // Resolve newer grants before optional work so a body read cannot delay its run check.
            suspend fun needsFollowUp(authorityRejected: Boolean): Boolean {
                if (
                    attempt != 0 ||
                        (!foreground && !wantsBody) ||
                        available != HealthAvailability.AVAILABLE ||
                        (!checkScopeAgain && !authorityRejected)
                )
                    return false
                checkScopeAgain = false
                return withContext(applicationIoDispatcher()) { gateway.grantedPermissions() } !=
                    grants
            }
            if (
                needsFollowUp(
                    result.status == HealthSyncStatus.PERMISSION_REQUIRED &&
                        gateway.exercisePermission in grants
                )
            )
                continue

            val fetchBody = stageBodyMeasurements
            if (wantsBody && fetchBody != null && grants.any { it in bodyPermissions }) {
                val failed =
                    try {
                        fetchBody { validate, write ->
                            operations.commitExternalUpdate(generation, validate, write) { true }
                        }
                        false
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        true
                    }
                if (generation != operations.externalUpdateGeneration) return
                updateStatus { it.copy(bodyFailed = failed) }
                if (needsFollowUp(false)) continue
            }
            return
        }
    }

    private fun updateStatus(transform: (ActivitySyncState) -> ActivitySyncState) =
        operations.update { it.copy(activitySync = transform(it.activitySync)) }
}
