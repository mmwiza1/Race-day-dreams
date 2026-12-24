package org.racedaydreams.health.signals

import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.health.HealthExportRecord.State
import org.racedaydreams.domain.time.Instant

/** The health app as somewhere to write. Implementations touch only records this app made. */
interface HealthExportTarget {
    val subsystem: String

    suspend fun canWrite(kind: HealthExportKind): Boolean

    /** Creates or replaces the record with this identifier; [version] always grows. */
    suspend fun write(workout: HealthExportWorkout, version: Long)

    suspend fun remove(id: String, kind: HealthExportKind)
}

data class HealthExportResult(
    val written: Int = 0,
    val corrected: Int = 0,
    val removed: Int = 0,
    val failed: Int = 0,
    val notAllowed: Set<HealthExportKind> = emptySet(),
    /** Error type only. */
    val failure: String? = null,
)

/**
 * One way, and only after the person turned it on: finished workouts from that moment, later
 * corrections to them, and removal when the person deletes them here. A workout that is merely
 * missing, for example after restoring an older backup, is left alone in the health app.
 */
class HealthExporter(
    private val target: HealthExportTarget,
    private val ledger: HealthExportLedger,
    private val now: () -> Instant,
) {
    suspend fun run(
        workouts: List<HealthExportWorkout>,
        /** Each chosen kind, from when it was turned on. */
        chosen: Map<HealthExportKind, Instant>,
        trigger: String,
    ): HealthExportResult {
        val records = ledger.records().associateBy { it.id }
        val allowed = HealthExportKind.entries.filter { target.canWrite(it) }.toSet()
        var result = HealthExportResult(notAllowed = chosen.keys - allowed)
        for (record in records.values) if (record.state == State.DELETING && record.kind in allowed)
            result =
                attempt(result) {
                    remove(record)
                    result.copy(removed = result.removed + 1)
                }
        for (workout in workouts) {
            val record = records[workout.id]
            val since = chosen[workout.kind]
            if (since == null || workout.kind !in allowed) continue
            if (record?.state == State.DELETING || record?.state == State.REMOVED) continue
            if (record == null && workout.start.isBefore(since)) continue
            if (record?.fingerprint == workout.fingerprint) continue
            result =
                attempt(result) {
                    write(workout, record)
                    if (record == null) result.copy(written = result.written + 1)
                    else result.copy(corrected = result.corrected + 1)
                }
        }
        report(result, trigger)
        return result
    }

    /** One workout the person picked themselves, whenever it was. */
    suspend fun one(workout: HealthExportWorkout) {
        check(target.canWrite(workout.kind)) { "Optional write permission required" }
        val record = ledger.records().firstOrNull { it.id == workout.id }
        if (record?.state == State.WRITTEN && record.fingerprint == workout.fingerprint) return
        write(workout, record)
        report(HealthExportResult(written = 1), "one_workout")
    }

    /** Takes back everything this app added; the workouts stay in this app. */
    suspend fun removeAll(): HealthExportResult {
        var result = HealthExportResult()
        for (record in ledger.records()) if (record.state != State.REMOVED)
            result =
                attempt(result) {
                    remove(record)
                    result.copy(removed = result.removed + 1)
                }
        report(result, "remove_all")
        return result
    }

    private suspend fun write(workout: HealthExportWorkout, record: HealthExportRecord?) {
        // Time based, so it still grows on a phone whose own notes were lost.
        val version = maxOf(now().getEpochSecond(), (record?.version ?: 0) + 1)
        target.write(workout, version)
        ledger.save(
            HealthExportRecord(
                workout.id,
                workout.kind,
                version,
                workout.fingerprint,
                State.WRITTEN,
                now(),
            )
        )
    }

    private suspend fun remove(record: HealthExportRecord) {
        target.remove(record.id, record.kind)
        ledger.save(record.copy(state = State.REMOVED, updatedAt = now()))
    }

    /** One refused workout never stops the others; it is tried again next time. */
    private suspend fun attempt(
        before: HealthExportResult,
        work: suspend () -> HealthExportResult,
    ): HealthExportResult =
        try {
            work()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            before.copy(
                failed = before.failed + 1,
                failure = failure::class.simpleName ?: "Unknown",
            )
        }

    private fun report(result: HealthExportResult, trigger: String) {
        if (result == HealthExportResult()) return
        Diagnostics.record(
            target.subsystem,
            "health_export",
            when {
                result.failed == 0 -> DiagnosticOutcome.COMPLETED
                result.written + result.corrected + result.removed == 0 -> DiagnosticOutcome.FAILED
                else -> DiagnosticOutcome.PARTIAL
            },
            trigger = trigger,
            errorCategory = result.failure,
            context =
                mapOf(
                    "written" to result.written,
                    "corrected" to result.corrected,
                    "removed" to result.removed,
                    "failed" to result.failed,
                    "notAllowed" to result.notAllowed.size,
                ),
        )
    }
}
