package org.racedaydreams.coach.health

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.activity.ActivityRepository
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.health.HealthImportPolicy
import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.health.*
import org.racedaydreams.health.body.*
import org.racedaydreams.health.workouts.*
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteHealthKitBodyImport

/** Workouts one read returned, and how many were left out as unusable. */
data class AppleWorkoutRead(val runs: List<HealthKitRun>, val skipped: Int = 0)

/** Native SDK evidence only. These methods never claim that Apple disclosed a read grant. */
interface AppleHealthReadSource {
    fun available(): Boolean

    suspend fun workouts(window: BodyReadWindow): AppleWorkoutRead

    suspend fun body(window: BodyReadWindow, metrics: Set<BodyMetric>): BodyReadSnapshot
}

/** Actual provider import orchestration; the native facade owns SDK queries and request sheets. */
class SharedAppleHealthGateway(
    private val database: SqlDatabase,
    private val activities: ActivityRepository,
    private val bundleIdentifier: String,
    private val source: AppleHealthReadSource,
    private val readWindow: () -> BodyReadWindow,
    private val selectedWorkouts: () -> Boolean,
    private val selectedBodyMetrics: () -> Set<BodyMetric>,
    private val now: () -> Instant,
    newId: () -> String,
    private val attempts: HealthSyncAttemptStore? = null,
) : HealthGateway {
    private val bodyImport = SqliteHealthKitBodyImport(database, now, newId)
    private val mutableAttempt = MutableStateFlow(runCatching { attempts?.load() }.getOrNull())

    /** The last import's time and result, kept across restarts. */
    val lastAttempt: StateFlow<HealthSyncAttempt?> = mutableAttempt.asStateFlow()

    init {
        require(bundleIdentifier.isNotBlank()) { "The application bundle identity is required." }
    }

    override fun availability() =
        if (source.available()) HealthAvailability.AVAILABLE else HealthAvailability.UNAVAILABLE

    /** Unknown read permission is not a grant and is not a claim that access was refused. */
    override suspend fun grantedPermissions(): Set<String> = emptySet()

    override suspend fun sync(store: HealthImportRepository): HealthSyncResult =
        import(store, fullHistory = false)

    /** The same import over every workout Apple Health still holds; body data keeps its window. */
    override suspend fun syncFullHistory(store: HealthImportRepository): HealthSyncResult =
        import(store, fullHistory = true)

    private suspend fun import(store: HealthImportRepository, fullHistory: Boolean) =
        if (store !== activities)
            throw IllegalArgumentException(
                "Health import must use the application's own repository."
            )
        else tracked(if (fullHistory) "full-history" else "manual", bodyOnly = false, fullHistory)

    /** Explicit body-screen refresh never reads workouts, even when selected elsewhere. */
    suspend fun syncBodyMeasurements(): HealthSyncResult =
        tracked("body-screen", bodyOnly = true, fullHistory = false)

    /** Records what happened, for the person and for diagnostics, without changing the outcome. */
    private suspend fun tracked(
        trigger: String,
        bodyOnly: Boolean,
        fullHistory: Boolean,
    ): HealthSyncResult {
        val operation = Diagnostics.begin(DiagnosticSubsystem.APPLE_HEALTH, "import", trigger)
        operation.stage = "check"
        operation.event(DiagnosticOutcome.STARTED)
        val before = lastAttempt.value
        val recovered =
            "succeeded-after-failure".takeIf { before?.status == HealthSyncStatus.FAILED }
        try {
            val import = syncSelection(bodyOnly, fullHistory) { operation.stage = it }
            val result = import.result
            val read = result.status == HealthSyncStatus.PARTIAL
            if (read) remember(HealthSyncAttempt(now(), result.status, lastSuccessAt = now()))
            operation.event(
                when {
                    !read -> DiagnosticOutcome.SKIPPED
                    import.skipped > 0 -> DiagnosticOutcome.PARTIAL
                    else -> DiagnosticOutcome.COMPLETED
                },
                context =
                    mapOf(
                        "status" to result.status.name,
                        "visibleRuns" to result.importedCount,
                        "added" to result.changes.added,
                        "edited" to result.changes.edited,
                        "bodyMeasurements" to import.bodyMeasurements,
                        "skippedRecords" to import.skipped,
                    ),
                recoveryOutcome = recovered.takeIf { read },
            )
            return result
        } catch (cancelled: CancellationException) {
            operation.event(DiagnosticOutcome.CANCELLED)
            throw cancelled
        } catch (error: Exception) {
            val failure =
                (error as? HealthReadFailure)?.failure
                    ?: if (operation.stage == "save") HealthSyncFailure.STORAGE
                    else HealthSyncFailure.UNEXPECTED
            remember(
                HealthSyncAttempt(now(), HealthSyncStatus.FAILED, failure, before?.lastSuccessAt)
            )
            operation.fail(
                error,
                errorCategory = failure.name,
                recoveryAction = "retained-history-unchanged",
            )
            throw error
        }
    }

    private fun remember(attempt: HealthSyncAttempt) {
        mutableAttempt.value = attempt
        // Losing this note must never turn a finished import into a failure.
        runCatching { attempts?.save(attempt) }
    }

    /** SDK failures keep their message and are never mistaken for damaged local data. */
    private suspend fun <T> reading(read: suspend () -> T): T =
        try {
            read()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (known: HealthReadFailure) {
            throw known
        } catch (error: Exception) {
            throw HealthReadFailure(
                HealthSyncFailure.PROVIDER_ERROR,
                error.message ?: "Apple Health did not complete the read. Try again.",
                error,
            )
        }

    private class Import(
        val result: HealthSyncResult,
        val bodyMeasurements: Int = 0,
        val skipped: Int = 0,
    )

    private suspend fun syncSelection(
        bodyOnly: Boolean,
        fullHistory: Boolean,
        stage: (String) -> Unit,
    ): Import {
        if (availability() != HealthAvailability.AVAILABLE)
            return Import(
                HealthSyncResult(
                    HealthSyncStatus.UNAVAILABLE,
                    message =
                        "Apple Health is unavailable. You can still enter details yourself, and your training is safe.",
                )
            )
        val wantWorkouts = !bodyOnly && selectedWorkouts()
        val metrics = selectedBodyMetrics().toSet()
        if (!wantWorkouts && metrics.isEmpty())
            return Import(
                HealthSyncResult(
                    HealthSyncStatus.PERMISSION_REQUIRED,
                    message =
                        "Choose which Apple Health data you want to read. No history has been changed; manual details remain available.",
                )
            )
        val window = readWindow()
        val workoutWindow =
            if (fullHistory) BodyReadWindow(EARLIEST_WORKOUT, window.until) else window
        var skipped = 0
        val runs =
            if (wantWorkouts) {
                stage("read-workouts")
                val result = reading { source.workouts(workoutWindow) }
                require(result.runs.size <= HealthKitRunningImport.MAX_RECORDS) {
                    "Choose a shorter workout read window; nothing was truncated."
                }
                skipped += result.skipped
                Immutable.copyList(result.runs)
            } else null
        // Stage every selected read before any SQL. SDK failure leaves the whole selection intact.
        if (metrics.isNotEmpty()) stage("read-body")
        val measurements = if (metrics.isEmpty()) null else reading { source.body(window, metrics) }
        skipped += measurements?.skipped ?: 0
        val inScope =
            measurements == null ||
                measurements.completeness == ReadCompleteness.VISIBLE_RECORDS_ONLY &&
                    measurements.metrics == metrics &&
                    measurements.window.from == window.from &&
                    measurements.window.until == window.until &&
                    measurements.records.all {
                        it.provider == "health-kit" && it.offsetSeconds == null
                    }
        if (!inScope)
            throw HealthReadFailure(
                HealthSyncFailure.PROVIDER_ERROR,
                "Apple Health returned data that was not asked for. Your history is unchanged.",
            )
        stage("save")
        val importedAt = now()
        // A sample outside what the app can keep is left out on its own.
        fun <T> kept(metric: BodyMetric, convert: (BodyObservation) -> T): List<T> =
            measurements
                ?.records
                .orEmpty()
                .filter { it.metric == metric }
                .mapNotNull { record ->
                    try {
                        convert(record)
                    } catch (_: IllegalArgumentException) {
                        skipped++
                        null
                    }
                }
        val heights =
            kept(BodyMetric.HEIGHT_METRES) {
                BodyEvidence.height(it, "hk-height:${it.sourceId}", importedAt)
            }
        val weights =
            kept(BodyMetric.WEIGHT_KILOGRAMS) {
                BodyEvidence.weight(it, "hk-weight:${it.sourceId}")
            }
        var changes = RunningImportChanges()
        var contradictory = 0
        var bodyLeftOut = 0
        val count =
            withContext(applicationIoDispatcher()) {
                database.transaction {
                    val batch =
                        runs?.let {
                            val provider = HealthKitRunningImport.PROVIDER
                            val existing = activities.providerActivities(provider)
                            val checkpoint = activities.importToken(provider)
                            val reconciled =
                                HealthKitRunningImport.reconcile(
                                    workoutWindow,
                                    bundleIdentifier,
                                    it,
                                    existing,
                                    checkpoint,
                                )
                            contradictory = reconciled.skipped
                            val saved =
                                HealthImportPolicy.commitIncremental(
                                    activities,
                                    reconciled.batch,
                                    existing.associateBy { it.source().recordId() },
                                    checkpoint,
                                )
                            // Counted from what was kept: a run the athlete deleted stays deleted.
                            val added = activities.providerActivities(provider).size - existing.size
                            changes = RunningImportChanges(added, saved.edited, saved.removed)
                            reconciled.batch
                        }
                    bodyLeftOut = bodyImport.merge(heights, weights).skipped
                    batch?.upserts()?.size ?: 0
                }
            }
        skipped += contradictory + bodyLeftOut
        val summaries =
            listOfNotNull(
                if (wantWorkouts) "$count available workouts (${changes.added} new)" else null,
                if (metrics.isNotEmpty())
                    "${heights.size + weights.size - bodyLeftOut} body measurements"
                else null,
            )
        // No authoritative-window fields: a visible-only read cannot prove complete coverage.
        return Import(
            HealthSyncResult(
                HealthSyncStatus.PARTIAL,
                importedCount = count,
                changes = changes,
                message =
                    "Read ${summaries.joinToString(" and ")} from Apple Health. Existing history was kept. Apple does not confirm read access or complete coverage." +
                        when (skipped) {
                            0 -> ""
                            1 -> " One unusual record was left out."
                            else -> " $skipped unusual records were left out."
                        } +
                        if (weights.isNotEmpty())
                            " Choose a weight explicitly before using protein guidance."
                        else "",
            ),
            heights.size + weights.size,
            skipped,
        )
    }

    companion object {
        /** Before any workout Apple Health could hold. */
        private val EARLIEST_WORKOUT = kotlinx.datetime.Instant.parse("2000-01-01T00:00:00Z")
    }
}
