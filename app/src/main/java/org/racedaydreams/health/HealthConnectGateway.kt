package org.racedaydreams.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.toKotlinInstant
import org.racedaydreams.data.DevelopmentStore
import org.racedaydreams.data.SqliteBodyMeasurementsRepository
import org.racedaydreams.domain.activity.ActivityLap
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RunEnvironment
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.health.HealthImportPolicy
import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.health.HealthReadPolicy
import org.racedaydreams.health.body.BodyEvidence
import org.racedaydreams.health.body.BodyMetric
import org.racedaydreams.health.body.BodyReadWindow
import org.racedaydreams.health.body.HealthConnectBodyReader
import org.racedaydreams.health.body.ReadCompleteness

/**
 * Read-only Health Connect adapter. Uses the official Android Health sample as an API reference;
 * all mapping/synchronization logic here is original. It never writes to Health Connect or sends
 * records off-device. A complete read is staged before its transaction/checkpoint is committed.
 */
class HealthConnectGateway
internal constructor(
    context: Context,
    private val clock: Clock,
    clientFactory: () -> HealthConnectClient,
    private val availabilityOverride: HealthAvailability?,
    stateStore: HealthSyncStateStore? = null,
) : ForegroundHealthGateway {
    constructor(
        context: Context,
        clock: Clock = Clock.systemUTC(),
    ) : this(context, clock, { HealthConnectClient.getOrCreate(context.applicationContext) }, null)

    private val stateStore: HealthSyncStateStore =
        stateStore ?: PreferencesHealthSyncStateStore(context)

    private val context = context.applicationContext
    private val client: HealthConnectClient by lazy(clientFactory)

    override val exercisePermission: String
        get() = EXERCISE_PERMISSION

    override fun lastCompletedRunCheck(store: HealthImportRepository): Instant? =
        HealthConnectRunCheckpoint.decode(store.importToken(PROVIDER))?.checkedAt

    override fun availability(): HealthAvailability = availabilityOverride ?: sdkAvailability()

    private fun sdkAvailability(): HealthAvailability =
        try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthAvailability.UPDATE_REQUIRED
                else -> HealthAvailability.UNAVAILABLE
            }
        } catch (_: RuntimeException) {
            HealthAvailability.UNAVAILABLE
        }

    override suspend fun grantedPermissions(): Set<String> {
        if (availability() != HealthAvailability.AVAILABLE) return emptySet()
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun permissionContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    override fun extendedHistoryAvailable(): Boolean =
        availability() == HealthAvailability.AVAILABLE &&
            runCatching {
                    client.features.getFeatureStatus(
                        HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY
                    ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
                }
                .getOrDefault(false)

    fun providerUpdateIntent(): Intent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=com.google.android.apps.healthdata"),
        )

    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    /** Optional measurement feature; a completed bounded read replaces only its provider window. */
    suspend fun syncWeights(store: DevelopmentStore) =
        withContext(Dispatchers.IO) {
            if (WEIGHT_PERMISSION !in grantedPermissions()) return@withContext
            val end = clock.instant()
            val start =
                end.minus(
                    Duration.ofDays(if (HISTORY_PERMISSION in grantedPermissions()) 84 else 29)
                )
            val weights = mutableListOf<BodyWeight>()
            var page: String? = null
            var pages = 0
            do {
                check(++pages <= MAX_PAGES) { "Weight history exceeds this import limit." }
                val response =
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = WeightRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(start, end),
                            pageSize = 500,
                            pageToken = page,
                        )
                    )
                response.records.forEach { r ->
                    weights.add(
                        BodyWeight(
                            "hc-weight:${r.metadata.id}",
                            r.weight.inKilograms,
                            r.time,
                            r.zoneOffset ?: ZoneOffset.UTC,
                            PROVIDER,
                            r.metadata.id,
                            r.metadata.dataOrigin.packageName,
                        )
                    )
                }
                page = response.pageToken
            } while (page != null)
            check(WEIGHT_PERMISSION in grantedPermissions()) {
                "Weight permission changed; no measurements were replaced."
            }
            store.replaceWeightWindow(PROVIDER, start, end, weights)
        }

    /** Body permissions are independent of exercise access. Stage every authorized page first. */
    suspend fun syncBodyMeasurements(store: SqliteBodyMeasurementsRepository): String =
        syncBodyMeasurements(store, ::writeValidated)

    suspend fun syncBodyMeasurements(
        store: SqliteBodyMeasurementsRepository,
        commit: suspend (suspend () -> Unit, () -> Unit) -> Unit,
    ): String =
        withContext(Dispatchers.IO) {
            SYNC_LOCK.withLock {
                check(availability() == HealthAvailability.AVAILABLE) {
                    "Health Connect is unavailable. Manual body measurements remain available."
                }
                val granted = grantedPermissions()
                val authorized = granted.intersect(BODY_PERMISSIONS)
                check(authorized.isNotEmpty()) { "Body measurement access is unavailable." }
                val until = clock.instant()
                val from =
                    until.minus(Duration.ofDays(if (HISTORY_PERMISSION in granted) 84 else 29))
                val metrics = buildSet {
                    if (HEIGHT_PERMISSION in authorized) add(BodyMetric.HEIGHT_METRES)
                    if (WEIGHT_PERMISSION in authorized) add(BodyMetric.WEIGHT_KILOGRAMS)
                }
                val snapshot =
                    HealthConnectBodyReader(client)
                        .read(
                            BodyReadWindow(from.toKotlinInstant(), until.toKotlinInstant()),
                            metrics,
                        )
                check(snapshot.completeness == ReadCompleteness.AUTHORIZED_WINDOW) {
                    "Not everything could be read. Your saved measurements are unchanged."
                }
                val heights =
                    if (BodyMetric.HEIGHT_METRES in metrics)
                        snapshot.recordsForReplacement(BodyMetric.HEIGHT_METRES).map { record ->
                            BodyEvidence.height(record, "hc-height:${record.sourceId}", until)
                        }
                    else null
                val weights =
                    if (BodyMetric.WEIGHT_KILOGRAMS in metrics)
                        snapshot.recordsForReplacement(BodyMetric.WEIGHT_KILOGRAMS).map { record ->
                            BodyEvidence.weight(record, "hc-weight:${record.sourceId}")
                        }
                    else null
                val requiredAtCommit =
                    authorized +
                        if (HISTORY_PERMISSION in granted) setOf(HISTORY_PERMISSION) else emptySet()
                commit(
                    {
                        check(grantedPermissions().containsAll(requiredAtCommit)) {
                            "Body or history permissions changed during import."
                        }
                        currentCoroutineContext().ensureActive()
                    },
                    { store.replaceImportedWindow(PROVIDER, from, until, heights, weights) },
                )
                "Body measurements refreshed from the authorized ${if(HISTORY_PERMISSION in granted)84 else 29}-day window. Choose a weight explicitly before using protein guidance."
            }
        }

    override suspend fun sync(store: HealthImportRepository): HealthSyncResult =
        withContext(Dispatchers.IO) {
            SYNC_LOCK.withLock {
                syncLocked(store, grantedPermissions(), {}, ::writeValidated, "direct")
            }
        }

    private suspend fun <T> writeValidated(validate: suspend () -> Unit, write: () -> T): T {
        validate()
        return write()
    }

    override suspend fun syncRuns(
        store: HealthImportRepository,
        permissions: Set<String>,
        onRecovery: () -> Unit,
        trigger: String,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
    ): HealthSyncResult =
        withContext(Dispatchers.IO) {
            SYNC_LOCK.withLock { syncLocked(store, permissions, onRecovery, commit, trigger) }
        }

    private suspend fun syncLocked(
        store: HealthImportRepository,
        granted: Set<String>,
        onRecovery: () -> Unit,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
        trigger: String,
    ): HealthSyncResult {
        val report = SyncReport(trigger, clock.instant())
        val previousState = stateStore.read()
        val outcome =
            try {
                syncAttempt(store, granted, onRecovery, commit, report, previousState)
            } catch (cancelled: CancellationException) {
                report.event(DiagnosticOutcome.CANCELLED)
                throw cancelled
            } catch (denied: SecurityException) {
                report.fail(denied, HealthSyncFailure.PROVIDER_ERROR, "permission-denied")
                result(
                    HealthSyncStatus.PERMISSION_REQUIRED,
                    "Health Connect did not allow this read. No import/checkpoint was committed. Review permissions or continue manually.",
                )
            } catch (error: Exception) {
                // Never log health content, provider IDs, checkpoints or raw exception messages:
                // the report holds the stage, category, exception type and a sanitised message.
                val category = classify(error, report.stage)
                report.fail(error, category)
                HealthSyncResult(
                    HealthSyncStatus.FAILED,
                    message = failureMessage(category),
                    failure = category,
                )
            }
        persist(report, outcome, previousState)
        return outcome
    }

    private suspend fun syncAttempt(
        store: HealthImportRepository,
        granted: Set<String>,
        onRecovery: () -> Unit,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
        report: SyncReport,
        previousState: HealthSyncState,
    ): HealthSyncResult {
        report.stage = STAGE_AVAILABILITY
        val available = availability()
        report.put("availability", available.name)
        when (available) {
            HealthAvailability.UNAVAILABLE ->
                return result(
                    HealthSyncStatus.UNAVAILABLE,
                    "Health Connect is unavailable on this device. Manual setup remains available.",
                )
            HealthAvailability.UPDATE_REQUIRED ->
                return result(
                    HealthSyncStatus.UPDATE_REQUIRED,
                    "Health Connect needs installation or an update. You can continue manually.",
                )
            HealthAvailability.AVAILABLE -> Unit
        }
        report.stage = STAGE_PERMISSIONS
        report.put(
            "permissions",
            granted.intersect(ALL_PERMISSIONS + HISTORY_PERMISSION).map(::permissionLabel).sorted(),
        )
        if (EXERCISE_PERMISSION !in granted)
            return result(
                HealthSyncStatus.PERMISSION_REQUIRED,
                "Exercise-session access was not granted. Your existing data is unchanged; manual setup remains available.",
            )

        report.stage = STAGE_CHECKPOINT
        val scope = granted.intersect(ALL_PERMISSIONS + HISTORY_PERMISSION)
        val metrics = retainedMetricScope(scope)
        val hasHistory = HISTORY_PERMISSION in scope
        val now = clock.instant()
        val start = HealthReadPolicy.windowStart(now, hasHistory)
        val savedToken = store.importToken(PROVIDER)
        val previous = HealthConnectRunCheckpoint.decode(savedToken)
        val reusable =
            previous?.takeIf {
                it.version == HealthConnectRunCheckpoint.CURRENT_VERSION && it.permissions == scope
            }
        // A change feed that failed repeatedly in the same place may hold a record this version
        // cannot process. A full re-read of sessions never replays it and is duplicate-safe.
        val forceSnapshot =
            reusable != null &&
                previousState.consecutiveFailures >= FORCED_SNAPSHOT_AFTER &&
                previousState.lastFailureStage in INCREMENTAL_STAGES
        report.put(
            "checkpoint",
            when {
                previous == null -> if (savedToken == null) "none" else "unreadable"
                reusable == null -> "rescope-or-version"
                else -> "reusable"
            },
        )
        report.put("historyAccess", hasHistory)
        val existing = store.providerActivities(PROVIDER).associateBy { it.source().recordId() }
        report.put("existingImported", existing.size)
        var delta = RunChanges(reusable, existing)
        report.stage = STAGE_CHANGES
        val feed =
            if (reusable == null || forceSnapshot) null
            else readChanges(reusable.token, report) { change -> delta.apply(change, now) }
        val changedToken = feed
        val repair = changedToken == null
        report.put(
            "mode",
            when {
                !repair -> "incremental"
                forceSnapshot -> "snapshot-after-repeated-failures"
                reusable == null -> "snapshot-initial-or-rescope"
                else -> "snapshot-feed-${report.feedEnd ?: "unavailable"}"
            },
        )
        if (repair) onRecovery()
        val queryStart =
            if (repair && hasHistory)
                minOf(start, existing.values.minOfOrNull { it.start() } ?: start)
            else start
        report.put("queryWindowStart", queryStart.toString())
        report.put("queryWindowEnd", now.toString())
        val nextToken =
            if (changedToken == null) {
                report.stage = STAGE_SNAPSHOT
                // Discard an expired feed's staged pages, then hold the pre-read cursor
                // so changes racing this snapshot can be replayed.
                val anchor = client.getChangesToken(ChangesTokenRequest(recordTypes(scope)))
                delta = RunChanges(null, existing)
                delta.resetForSnapshot(
                    metrics +
                        previous?.pendingMetrics.orEmpty() +
                        retainedMetricScope(previous?.permissions.orEmpty())
                )
                val sessions = readSessions(queryStart, now, report)
                report.put("snapshotSessions", sessions.size)
                sessions.forEach { delta.session(it, now) }
                anchor
            } else changedToken

        report.stage = STAGE_DEFERRED
        for ((id, _) in delta.deferred.filterValues { it <= now }) {
            val record =
                try {
                    client.readRecord(ExerciseSessionRecord::class, id).record.takeIf {
                        it.metadata.id == id
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (denied: SecurityException) {
                    throw denied
                } catch (_: Exception) {
                    null
                }
            if (record == null) {
                // A run that ended in the future and has since disappeared or become unreadable
                // must not block every later import. A deletion change still removes it.
                delta.deferred.remove(id)
                report.reject("deferred-unreadable")
            } else delta.session(record, now)
        }

        report.stage = STAGE_METRICS
        val staged = mutableListOf<ActivityRecord>()
        val pending = mutableSetOf<RunMetric>()
        val retry = mutableSetOf<String>()
        suspend fun refresh(activity: ActivityRecord, wanted: Set<RunMetric>): ActivityRecord {
            if (wanted.isEmpty()) return activity
            return try {
                refreshMetrics(activity, wanted).also { report.increment("metricRefreshes") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (denied: SecurityException) {
                throw denied
            } catch (error: Exception) {
                // Import the run with its previous values; retry the optional metrics next check.
                report.metricFailure(error)
                retry.add(activity.source().recordId())
                activity
            }
        }
        for ((id, session) in delta.sessions) {
            val old = existing[id]
            val activity = mapSession(session, old)
            val sameWindow =
                old != null &&
                    old.start() == activity.start() &&
                    old.end() == activity.end() &&
                    old.source() == activity.source()
            val affected =
                if (sameWindow)
                    delta.affectedMetrics(activity) +
                        if (id in reusable?.metricRetry.orEmpty()) metrics else emptySet()
                else metrics
            val allowed = if (activity.start() >= start || hasHistory) metrics else emptySet()
            pending.addAll(affected - allowed)
            staged.add(refresh(activity, affected.intersect(allowed)))
        }
        for ((id, old) in existing) {
            if (id in delta.sessions || id in delta.deleted) continue
            val retrying = !repair && id in reusable!!.metricRetry
            val affected = delta.affectedMetrics(old) + if (retrying) metrics else emptySet()
            if (affected.isEmpty()) continue
            // With only ordinary access, never interpret unavailable old measurements as
            // empty. A later rescope with a history grant can apply these obligations.
            val allowed =
                if (
                    old.source().originPackage().isNullOrBlank() ||
                        old.start() < start && !hasHistory
                )
                    emptySet()
                else metrics
            pending.addAll(affected - allowed)
            val repairable = affected.intersect(allowed)
            if (repairable.isNotEmpty()) staged.add(refresh(old, repairable))
        }
        // An old pending obligation may still be outside the same unchanged permission scope.
        if (!repair) pending.addAll(reusable!!.pendingMetrics)
        report.recordDelta(delta, staged)

        report.stage = STAGE_COMMIT
        var checkedAt: Instant? = null
        val changes =
            commit({
                if (grantedPermissions().intersect(ALL_PERMISSIONS + HISTORY_PERMISSION) != scope)
                    throw SecurityException("Health Connect run scope changed.")
                currentCoroutineContext().ensureActive()
            }) {
                check(store.importToken(PROVIDER) == savedToken) {
                    "The Health Connect cursor changed while fetching activity data."
                }
                if (staged.isNotEmpty() || delta.deleted.isNotEmpty()) {
                    val retained =
                        store.providerActivities(PROVIDER).associate {
                            it.source().recordId() to it.withDuplicateChoices(emptyMap())
                        }
                    check(
                        retained == existing.mapValues { it.value.withDuplicateChoices(emptyMap()) }
                    ) {
                        "The Health Connect observations changed while fetching activity data."
                    }
                }
                val completed = clock.instant()
                val checkpoint =
                    HealthConnectRunCheckpoint(
                            nextToken,
                            scope,
                            start,
                            now,
                            delta.observations,
                            pending,
                            delta.deferred,
                            checkedAt = completed,
                            metricRetry =
                                retry.take(HealthConnectRunCheckpoint.MAX_METRIC_RETRY).toSet(),
                        )
                        .encode()
                val applied =
                    HealthImportPolicy.commitIncremental(
                        store,
                        HealthImportPolicy.Batch(
                            PROVIDER,
                            staged,
                            delta.deleted.toList(),
                            checkpoint,
                            queryStart,
                            now,
                            false, // Absence never supplies deletion authority.
                        ),
                        existing,
                        savedToken,
                    )
                checkedAt = completed
                RunningImportChanges(applied.added, applied.edited, applied.removed)
            }
        report.stage = STAGE_DONE
        report.put("cursorAdvanced", true)
        report.put("persistenceCompleted", true)
        report.put("imported", changes.added)
        report.put("updated", changes.edited)
        report.put("removed", changes.removed)
        report.put(
            "unchangedOrDuplicate",
            (staged.size - changes.added - changes.edited).coerceAtLeast(0),
        )
        report.put("metricRetryPending", retry.size)

        val updated = staged.associateBy { it.source().recordId() }
        val recentCount =
            ((existing - delta.deleted) + updated).values.count { it.start() >= start }
        val hasDistance = RunMetric.DISTANCE in metrics
        val olderUnavailable =
            pending.isNotEmpty() || !hasHistory && existing.values.any { it.start() < start }
        val windowText =
            if (hasHistory) "up to 12 weeks"
            else "the last 29 days (extended history is not enabled)"
        val parts =
            mutableListOf(
                "Your history includes $recentCount Health Connect runs from $windowText. Review the recorded baseline before using it."
            )
        if (!hasDistance)
            parts.add(
                "Distance permission is missing; unavailable distances remain blank. Distances imported earlier are kept."
            )
        if (RunMetric.HEART_RATE !in metrics)
            parts.add("Heart rate is optional and was not refreshed.")
        if (olderUnavailable)
            parts.add(
                "Some associated metrics could not be refreshed with the current permissions, so the earlier values are kept."
            )
        if (retry.isNotEmpty())
            parts.add(
                "Distance or heart rate could not be read for ${retry.size} runs; they were imported and will be refreshed at the next check."
            )
        if (delta.deleted.isNotEmpty())
            parts.add(
                "Health Connect removed or changed ${delta.deleted.size} previously imported running sessions. Other recordings are kept."
            )
        parts.add(
            "Session totals do not provide continuous samples for kilometre splits or rolling personal bests."
        )
        return HealthSyncResult(
            if (!hasDistance || olderUnavailable || retry.isNotEmpty()) HealthSyncStatus.PARTIAL
            else HealthSyncStatus.SUCCESS,
            recentCount,
            start,
            now,
            parts.joinToString(" "),
            changes,
            checkedAt,
            metricRetries = retry.size,
        )
    }

    private fun persist(report: SyncReport, outcome: HealthSyncResult, previous: HealthSyncState) {
        try {
            val at = clock.instant()
            val ok =
                outcome.status == HealthSyncStatus.SUCCESS ||
                    outcome.status == HealthSyncStatus.PARTIAL
            val failed = outcome.status == HealthSyncStatus.FAILED
            report.put("status", outcome.status.name)
            report.put("durationMillis", report.elapsedMillis())
            if (!failed && !ok)
                report.event(DiagnosticOutcome.SKIPPED, outcome.status.name.lowercase())
            else if (ok)
                report.event(
                    if (outcome.status == HealthSyncStatus.PARTIAL) DiagnosticOutcome.PARTIAL
                    else DiagnosticOutcome.COMPLETED
                )
            stateStore.write(
                previous.copy(
                    lastAttemptAt = at,
                    lastAttemptStatus = outcome.status.name,
                    lastTrigger = report.trigger,
                    lastSuccessAt = if (ok) outcome.checkedAt ?: at else previous.lastSuccessAt,
                    lastFailureAt = if (failed) at else previous.lastFailureAt,
                    lastFailureCategory =
                        if (failed) outcome.failure?.name else previous.lastFailureCategory,
                    lastFailureStage =
                        if (failed) report.failedStage else previous.lastFailureStage,
                    lastFailureException =
                        if (failed) report.exceptionType else previous.lastFailureException,
                    lastFailureMessage =
                        if (failed) report.exceptionMessage else previous.lastFailureMessage,
                    consecutiveFailures =
                        when {
                            failed -> previous.consecutiveFailures + 1
                            ok -> 0
                            else -> previous.consecutiveFailures
                        },
                    lastReport = report.json,
                )
            )
        } catch (_: Exception) {
            // Diagnostic persistence must never change the import result.
        }
    }

    override fun lastSyncAttempt(): HealthSyncAttempt? {
        val state = stateStore.read()
        val at = state.lastAttemptAt ?: return null
        val status =
            state.lastAttemptStatus?.let {
                runCatching { HealthSyncStatus.valueOf(it) }.getOrNull()
            } ?: return null
        return HealthSyncAttempt(
            at,
            status,
            state.lastFailureCategory
                ?.takeIf { status == HealthSyncStatus.FAILED }
                ?.let { runCatching { HealthSyncFailure.valueOf(it) }.getOrNull() },
            state.lastSuccessAt,
        )
    }

    /** Snapshot for the diagnostic export; never contains record IDs or provider cursors. */
    internal fun diagnosticState(): HealthSyncState = stateStore.read()

    private suspend fun readSessions(
        start: Instant,
        end: Instant,
        report: SyncReport,
    ): List<ExerciseSessionRecord> {
        val sessions = mutableListOf<ExerciseSessionRecord>()
        var page: String? = null
        var pages = 0
        do {
            if (++pages > MAX_PAGES)
                throw IllegalStateException("Too many Health Connect record pages.")
            val response =
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        ascendingOrder = false,
                        timeRangeFilter = TimeRangeFilter.between(start, end),
                        pageSize = 500,
                        pageToken = page,
                    )
                )
            report.increment("snapshotPages")
            sessions.addAll(response.records)
            if (sessions.size > MAX_SESSIONS)
                throw IllegalStateException("The readable history is too large for one import.")
            page = response.pageToken
        } while (page != null)
        return sessions
    }

    private fun mapSession(
        session: ExerciseSessionRecord,
        previous: ActivityRecord?,
    ): ActivityRecord {
        val writer = session.metadata.dataOrigin.packageName
        val prior = previous?.takeIf { it.source().originPackage() == writer }
        return ActivityRecord(
            "$PROVIDER:${session.metadata.id}",
            SourceIdentity(PROVIDER, session.metadata.id, session.metadata.dataOrigin.packageName),
            session.startTime,
            session.endTime,
            session.startZoneOffset,
            session.endZoneOffset,
            prior?.distanceMetres(),
            null,
            prior?.averageHeartRate(),
            prior?.maxHeartRate(),
            null,
            null,
            null,
            session.notes,
            emptyList(),
            session.laps.mapIndexed { index, lap ->
                ActivityLap(
                    "${session.metadata.id}:lap:$index",
                    lap.startTime,
                    lap.endTime,
                    lap.length?.inMeters,
                    "Lap ${index + 1}",
                    null,
                )
            },
            null,
            null,
            environment =
                RunEnvironment.TREADMILL.takeIf {
                    session.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
                },
        )
    }

    private suspend fun refreshMetrics(
        activity: ActivityRecord,
        metrics: Set<RunMetric>,
    ): ActivityRecord {
        if (metrics.isEmpty()) return activity
        val writer = activity.source().originPackage()
        check(!writer.isNullOrBlank()) { "Health Connect workout writer is unavailable." }
        val distanceAllowed = RunMetric.DISTANCE in metrics
        val heartRateAllowed = RunMetric.HEART_RATE in metrics
        val request =
            AggregateRequest(
                metrics =
                    buildSet {
                        if (distanceAllowed) add(DistanceRecord.DISTANCE_TOTAL)
                        if (heartRateAllowed) {
                            add(HeartRateRecord.BPM_AVG)
                            add(HeartRateRecord.BPM_MAX)
                        }
                    },
                timeRangeFilter = TimeRangeFilter.between(activity.start(), activity.end()),
                dataOriginFilter = setOf(DataOrigin(writer)),
            )
        val aggregate = client.aggregate(request)
        val distance =
            if (distanceAllowed) aggregate[DistanceRecord.DISTANCE_TOTAL]?.inMeters
            else activity.distanceMetres()
        val average =
            if (heartRateAllowed) aggregate[HeartRateRecord.BPM_AVG]?.toDouble()
            else activity.averageHeartRate()
        val maximum =
            if (heartRateAllowed) aggregate[HeartRateRecord.BPM_MAX]?.toDouble()
            else activity.maxHeartRate()
        return activity.copy(
            distanceMetres = distance,
            averageHeartRate = average,
            maxHeartRate = maximum,
        )
    }

    /**
     * Returns the next cursor, or null when the feed cannot be used and a full session re-read is
     * required (expired, rejected, or larger than one import can safely stage). Before 0.26.1 an
     * oversized feed failed the import without advancing, so it could never recover.
     */
    private suspend fun readChanges(
        token: String,
        report: SyncReport,
        consume: (Change) -> Unit,
    ): String? {
        var next = token
        var pages = 0
        var records = 0
        do {
            if (++pages > MAX_PAGES) return report.feedEnded("too-many-pages", pages - 1, records)
            val changes =
                try {
                    client.getChanges(next)
                } catch (_: IllegalArgumentException) {
                    // A provider can reject an obsolete opaque cursor after a reinstall/reset.
                    return report.feedEnded("cursor-rejected", pages - 1, records)
                }
            if (changes.changesTokenExpired) return report.feedEnded("expired", pages - 1, records)
            records += changes.changes.size
            if (records > MAX_CHANGES) return report.feedEnded("too-many-changes", pages, records)
            changes.changes.forEach(consume)
            next = changes.nextChangesToken
            check(next.isNotBlank()) { "Health Connect returned an empty changes cursor." }
        } while (changes.hasMore)
        report.feedEnded(null, pages, records)
        return next
    }

    private fun retainedMetricScope(permissions: Set<String>): Set<RunMetric> = buildSet {
        if (DISTANCE_PERMISSION in permissions) add(RunMetric.DISTANCE)
        if (HEART_RATE_PERMISSION in permissions) add(RunMetric.HEART_RATE)
    }

    private fun recordTypes(granted: Set<String>): Set<KClass<out Record>> = buildSet {
        add(ExerciseSessionRecord::class)
        if (DISTANCE_PERMISSION in granted) add(DistanceRecord::class)
        if (HEART_RATE_PERMISSION in granted) add(HeartRateRecord::class)
    }

    companion object {
        const val PROVIDER = "health-connect"
        // Multiple Activity/ViewModel instances must not race provider checkpoints.
        private val SYNC_LOCK = Mutex()
        private const val MAX_PAGES = 1000
        private const val MAX_SESSIONS = 50000
        private const val MAX_CHANGES = 50000
        private const val FORCED_SNAPSHOT_AFTER = 2
        internal const val STAGE_AVAILABILITY = "availability"
        internal const val STAGE_PERMISSIONS = "permissions"
        internal const val STAGE_CHECKPOINT = "checkpoint"
        internal const val STAGE_CHANGES = "change-feed"
        internal const val STAGE_SNAPSHOT = "session-snapshot"
        internal const val STAGE_DEFERRED = "deferred-sessions"
        internal const val STAGE_METRICS = "run-metrics"
        internal const val STAGE_COMMIT = "commit"
        internal const val STAGE_DONE = "done"
        // Commit failures are storage problems, not evidence of an unprocessable change feed.
        private val INCREMENTAL_STAGES = setOf(STAGE_CHANGES, STAGE_DEFERRED, STAGE_METRICS)

        internal fun permissionLabel(permission: String): String =
            permission.substringAfterLast('.').lowercase()

        /** Sanitised failure category. Messages are matched only to recognise rate limiting. */
        internal fun classify(error: Throwable, stage: String?): HealthSyncFailure {
            val text = (error.message ?: "").lowercase()
            return when {
                "rate limit" in text || "quota" in text -> HealthSyncFailure.RATE_LIMITED
                error is android.os.DeadObjectException -> HealthSyncFailure.PROVIDER_UNAVAILABLE
                error is android.os.RemoteException || error is java.io.IOException ->
                    HealthSyncFailure.PROVIDER_ERROR
                error is android.database.SQLException || stage == STAGE_COMMIT ->
                    HealthSyncFailure.STORAGE
                else -> HealthSyncFailure.UNEXPECTED
            }
        }

        internal fun failureMessage(category: HealthSyncFailure): String =
            when (category) {
                HealthSyncFailure.RATE_LIMITED ->
                    "Health Connect is limiting requests from this app. Your data is unchanged; try again in a few minutes."
                HealthSyncFailure.PROVIDER_UNAVAILABLE,
                HealthSyncFailure.PROVIDER_ERROR ->
                    "Health Connect did not respond. Your existing data and checkpoint are unchanged. Try again."
                HealthSyncFailure.STORAGE ->
                    "Imported runs could not be saved. Your existing history is unchanged. Try again."
                HealthSyncFailure.UNEXPECTED ->
                    "Health Connect could not finish the import. Your existing data and checkpoint are unchanged. Try again or export a diagnostic report from Settings."
            }

        val HEIGHT_PERMISSION: String = HealthPermission.getReadPermission(HeightRecord::class)
        val BODY_PERMISSIONS: Set<String>
            get() = setOf(HEIGHT_PERMISSION, WEIGHT_PERMISSION)

        val WEIGHT_PERMISSION: String = HealthPermission.getReadPermission(WeightRecord::class)
        val EXERCISE_PERMISSION: String =
            HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val DISTANCE_PERMISSION: String = HealthPermission.getReadPermission(DistanceRecord::class)
        val HEART_RATE_PERMISSION: String =
            HealthPermission.getReadPermission(HeartRateRecord::class)
        const val HISTORY_PERMISSION: String = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        val BASELINE_PERMISSIONS: Set<String> = setOf(EXERCISE_PERMISSION, DISTANCE_PERMISSION)
        val OPTIONAL_PERMISSIONS: Set<String> = setOf(HEART_RATE_PERMISSION)
        val ALL_PERMISSIONS: Set<String> = BASELINE_PERMISSIONS + OPTIONAL_PERMISSIONS

        /** Covered baseline window is committed atomically with the opaque provider checkpoint. */
        fun importWindow(checkpoint: String?): Pair<Instant, Instant>? =
            HealthConnectRunCheckpoint.decode(checkpoint)?.let { it.windowStart to it.windowEnd }

        private fun result(status: HealthSyncStatus, message: String) =
            HealthSyncResult(status, message = message)
    }
}
