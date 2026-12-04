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
) : ForegroundHealthGateway {
    constructor(
        context: Context,
        clock: Clock = Clock.systemUTC(),
    ) : this(context, clock, { HealthConnectClient.getOrCreate(context.applicationContext) }, null)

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
                    "Incomplete health read; retained measurements are unchanged."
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
            SYNC_LOCK.withLock { syncLocked(store, grantedPermissions(), {}, ::writeValidated) }
        }

    private suspend fun <T> writeValidated(validate: suspend () -> Unit, write: () -> T): T {
        validate()
        return write()
    }

    override suspend fun syncRuns(
        store: HealthImportRepository,
        permissions: Set<String>,
        onRecovery: () -> Unit,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
    ): HealthSyncResult =
        withContext(Dispatchers.IO) {
            SYNC_LOCK.withLock { syncLocked(store, permissions, onRecovery, commit) }
        }

    private suspend fun syncLocked(
        store: HealthImportRepository,
        granted: Set<String>,
        onRecovery: () -> Unit,
        commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
    ): HealthSyncResult {
        when (availability()) {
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
        if (EXERCISE_PERMISSION !in granted)
            return result(
                HealthSyncStatus.PERMISSION_REQUIRED,
                "Exercise-session access was not granted. Your existing data is unchanged; manual setup remains available.",
            )

        return try {
            val scope = granted.intersect(ALL_PERMISSIONS + HISTORY_PERMISSION)
            val metrics = retainedMetricScope(scope)
            val hasHistory = HISTORY_PERMISSION in scope
            val now = clock.instant()
            val start = HealthReadPolicy.windowStart(now, hasHistory)
            val savedToken = store.importToken(PROVIDER)
            val previous = HealthConnectRunCheckpoint.decode(savedToken)
            val reusable =
                previous?.takeIf {
                    it.version == HealthConnectRunCheckpoint.CURRENT_VERSION &&
                        it.permissions == scope
                }
            val existing = store.providerActivities(PROVIDER).associateBy { it.source().recordId() }
            var delta = RunChanges(reusable, existing)
            val changedToken =
                reusable?.let { readChanges(it.token) { change -> delta.apply(change, now) } }
            val repair = changedToken == null
            if (repair) onRecovery()
            val queryStart =
                if (repair && hasHistory)
                    minOf(start, existing.values.minOfOrNull { it.start() } ?: start)
                else start
            val nextToken =
                if (changedToken == null) {
                    // Discard an expired feed's staged pages, then hold the pre-read cursor
                    // so changes racing this snapshot can be replayed.
                    val anchor = client.getChangesToken(ChangesTokenRequest(recordTypes(scope)))
                    delta = RunChanges(null, existing)
                    delta.resetForSnapshot(
                        metrics +
                            previous?.pendingMetrics.orEmpty() +
                            retainedMetricScope(previous?.permissions.orEmpty())
                    )
                    readSessions(queryStart, now).forEach { delta.session(it, now) }
                    anchor
                } else changedToken
            for ((id, _) in delta.deferred.filterValues { it <= now }) {
                val response = client.readRecord(ExerciseSessionRecord::class, id)
                check(response.record.metadata.id == id)
                delta.session(response.record, now)
            }

            val staged = mutableListOf<ActivityRecord>()
            val pending = mutableSetOf<RunMetric>()
            for ((id, session) in delta.sessions) {
                val old = existing[id]
                val activity = mapSession(session, old)
                val sameWindow =
                    old != null &&
                        old.start() == activity.start() &&
                        old.end() == activity.end() &&
                        old.source() == activity.source()
                val affected = if (sameWindow) delta.affectedMetrics(activity) else metrics
                val allowed = if (activity.start() >= start || hasHistory) metrics else emptySet()
                pending.addAll(affected - allowed)
                staged.add(refreshMetrics(activity, affected.intersect(allowed)))
            }
            for ((id, old) in existing) {
                if (id in delta.sessions || id in delta.deleted) continue
                val affected = delta.affectedMetrics(old)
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
                if (repairable.isNotEmpty()) staged.add(refreshMetrics(old, repairable))
            }
            // An old pending obligation may still be outside the same unchanged permission scope.
            if (!repair) pending.addAll(reusable!!.pendingMetrics)

            var checkedAt: Instant? = null
            val changes =
                commit({
                    if (
                        grantedPermissions().intersect(ALL_PERMISSIONS + HISTORY_PERMISSION) !=
                            scope
                    )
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
                            retained ==
                                existing.mapValues { it.value.withDuplicateChoices(emptyMap()) }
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
                    "Distance permission is missing; unavailable distances remain blank. Previously imported distance is retained."
                )
            if (RunMetric.HEART_RATE !in metrics)
                parts.add("Heart rate is optional and was not refreshed.")
            if (olderUnavailable)
                parts.add(
                    "Some associated metrics could not be refreshed with the current permissions and were retained."
                )
            if (delta.deleted.isNotEmpty())
                parts.add(
                    "Health Connect removed or changed ${delta.deleted.size} previously imported running sessions. Other recordings are retained."
                )
            parts.add(
                "Session totals do not provide continuous samples for kilometre splits or rolling personal bests."
            )
            HealthSyncResult(
                if (!hasDistance || olderUnavailable) HealthSyncStatus.PARTIAL
                else HealthSyncStatus.SUCCESS,
                recentCount,
                start,
                now,
                parts.joinToString(" "),
                changes,
                checkedAt,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            result(
                HealthSyncStatus.PERMISSION_REQUIRED,
                "Health Connect did not allow this read. No import/checkpoint was committed. Review permissions or continue manually.",
            )
        } catch (_: Exception) {
            // Do not log health content, provider IDs, checkpoints or sensitive exception messages.
            result(
                HealthSyncStatus.FAILED,
                "Health Connect could not finish the import. Your existing data and checkpoint are unchanged. Try again or continue manually.",
            )
        }
    }

    private suspend fun readSessions(start: Instant, end: Instant): List<ExerciseSessionRecord> {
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

    private suspend fun readChanges(token: String, consume: (Change) -> Unit): String? {
        var next = token
        var pages = 0
        var records = 0
        do {
            check(++pages <= MAX_PAGES) { "Too many Health Connect change pages." }
            val changes =
                try {
                    client.getChanges(next)
                } catch (_: IllegalArgumentException) {
                    // A provider can reject an obsolete opaque cursor after a reinstall/reset.
                    return null
                }
            if (changes.changesTokenExpired) return null
            records += changes.changes.size
            check(records <= MAX_CHANGES) { "Too many Health Connect changes for one import." }
            changes.changes.forEach(consume)
            next = changes.nextChangesToken
            check(next.isNotBlank()) { "Health Connect returned an empty changes cursor." }
        } while (changes.hasMore)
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
        private const val MAX_SESSIONS = 10000
        private const val MAX_CHANGES = 50000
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
