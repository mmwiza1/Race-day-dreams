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
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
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
    private val stageBodyMeasurements: (suspend (BodyImportCommit) -> String)? = null,
    private val elapsedMillis: () -> Long =
        TimeSource.Monotonic.markNow().let { start -> { start.elapsedNow().inWholeMilliseconds } },
) {
    private var active: Job? = null
    private var foreground = false
    private var wantsBody = false
    private var checkScopeAgain = false
    private var successfulScope: Set<String>? = null
    private var successElapsed = 0L
    private var startupChecked = false
    private var pendingTrigger: String? = null

    fun foregroundChanged(visible: Boolean) {
        if (foreground == visible) return
        foreground = visible
        if (visible) requestCheck(trigger = if (startupChecked) "foreground" else "startup")
    }

    /** [fullHistory] applies to Apple Health, whose normal import reads the recent weeks only. */
    fun syncHealth(fullHistory: Boolean = false) {
        if (health is ForegroundHealthGateway) requestCheck(manual = true)
        else
            operations.submit {
                // HealthKit retains its explicit, selected import transaction.
                val result =
                    if (fullHistory) health.syncFullHistory(imports) else health.sync(imports)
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

    private fun requestCheck(
        manual: Boolean = false,
        trigger: String = if (manual) "manual" else "permission",
    ) {
        val gateway = health as? ForegroundHealthGateway ?: return
        startupChecked = true
        wantsBody = wantsBody || manual
        if (active != null) {
            checkScopeAgain = true
            // A manual request during a running check is folded into it, not lost.
            Diagnostics.record(
                DiagnosticSubsystem.HEALTH_CONNECT,
                "run_check_request",
                DiagnosticOutcome.SKIPPED,
                trigger = trigger,
                context = mapOf("reason" to "already-in-progress"),
            )
            return
        }
        pendingTrigger = trigger
        Diagnostics.record(
            DiagnosticSubsystem.HEALTH_CONNECT,
            "run_check_request",
            DiagnosticOutcome.SCHEDULED,
            trigger = trigger,
        )
        active =
            scope.launch(start = CoroutineStart.LAZY) {
                try {
                    operations.state.first { !it.loading }
                    if (operations.current.activitySync.lastChecked == null) {
                        val generation = operations.externalUpdateGeneration
                        val (last, attempt) =
                            withContext(applicationIoDispatcher()) {
                                gateway.lastCompletedRunCheck(imports) to gateway.lastSyncAttempt()
                            }
                        if (generation == operations.externalUpdateGeneration)
                            updateStatus {
                                // Restore a failure from before a restart so it stays visible.
                                val failedLast =
                                    attempt?.status == HealthSyncStatus.FAILED &&
                                        (last == null || attempt.attemptedAt > last)
                                it.copy(
                                    lastChecked = last ?: it.lastChecked,
                                    lastAttempted = attempt?.attemptedAt ?: it.lastAttempted,
                                    result = if (failedLast) HealthSyncStatus.FAILED else it.result,
                                    failure = if (failedLast) attempt?.failure else it.failure,
                                )
                            }
                    }
                    checkActivities(gateway)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    successfulScope = null
                    Diagnostics.record(
                        DiagnosticSubsystem.HEALTH_CONNECT,
                        "run_check",
                        DiagnosticOutcome.FAILED,
                        trigger = pendingTrigger,
                        stage = "coordinator",
                        error = error,
                        errorCategory = "UNEXPECTED",
                        recoveryAction = "retry-next-check",
                    )
                    updateStatus {
                        it.copy(
                            result = HealthSyncStatus.FAILED,
                            failure = HealthSyncFailure.UNEXPECTED,
                            lastAttempted = now(),
                        )
                    }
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
            if (!foreground && !wantsBody) {
                Diagnostics.record(
                    DiagnosticSubsystem.HEALTH_CONNECT,
                    "run_check",
                    DiagnosticOutcome.SKIPPED,
                    trigger = pendingTrigger,
                    context = mapOf("reason" to "app-not-in-foreground"),
                )
                return
            }
            if (
                attempt == 0 &&
                    !wantsBody &&
                    available == HealthAvailability.AVAILABLE &&
                    grants == successfulScope &&
                    operations.current.activitySync.lastChecked != null &&
                    elapsedMillis() - successElapsed < 15_000L
            ) {
                Diagnostics.record(
                    DiagnosticSubsystem.HEALTH_CONNECT,
                    "run_check",
                    DiagnosticOutcome.SKIPPED,
                    trigger = pendingTrigger,
                    context = mapOf("reason" to "checked-within-15s"),
                )
                return
            }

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
                            pendingTrigger ?: "unspecified",
                        ) { validate, write ->
                            operations
                                .commitExternalUpdate(generation, validate, write) { it.any }
                                .also { changes ->
                                    // Persistence finished; the read model refreshes only on
                                    // change.
                                    Diagnostics.record(
                                        DiagnosticSubsystem.HEALTH_CONNECT,
                                        "import_persisted",
                                        DiagnosticOutcome.COMPLETED,
                                        trigger = pendingTrigger,
                                        context =
                                            mapOf(
                                                "added" to changes.added,
                                                "edited" to changes.edited,
                                                "removed" to changes.removed,
                                                "dashboardRefreshed" to changes.any,
                                            ),
                                    )
                                }
                        }
                    }
                }
            if (generation != operations.externalUpdateGeneration) {
                successfulScope = null
                Diagnostics.record(
                    DiagnosticSubsystem.HEALTH_CONNECT,
                    "run_check",
                    DiagnosticOutcome.CANCELLED,
                    trigger = pendingTrigger,
                    context = mapOf("reason" to "local-data-changed-during-check"),
                )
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
                    lastAttempted = now(),
                    failure = result.failure,
                    metricRetries = result.metricRetries,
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
