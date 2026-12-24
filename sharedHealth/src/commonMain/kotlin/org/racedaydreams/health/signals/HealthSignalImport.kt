package org.racedaydreams.health.signals

import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.*

/** Readings from the platform, already translated; [skipped] counts records that were unusable. */
data class SignalRead(
    val readings: List<HealthReading>,
    val skipped: Int = 0,
    /** Marks this read, so the next one can ask only for changes. Null for daily totals. */
    val cursor: String? = null,
)

sealed interface SignalChanges {
    /** Exactly what changed since the marker. */
    data class Records(
        val readings: List<HealthReading>,
        val removedRecordIds: List<String>,
        val cursor: String,
        val skipped: Int = 0,
    ) : SignalChanges

    /** Something changed, but the days it belongs to must be read again to be right. */
    data class ReadAgain(val cursor: String) : SignalChanges

    /** The platform no longer accepts the marker. */
    data object Expired : SignalChanges
}

/** Translates one platform's records. It decides nothing and stores nothing. */
interface HealthSignalSource {
    /** A [org.racedaydreams.domain.diagnostics.DiagnosticSubsystem] name. */
    val subsystem: String
    val measures: List<HealthMeasure>

    suspend fun access(measure: HealthMeasure): HealthAccess

    /** The first day the app may read; earlier days are refused by the platform. */
    suspend fun earliestDay(today: LocalDate): LocalDate

    /** With [mark], the marker must not miss anything written while reading. */
    suspend fun read(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
        mark: Boolean,
    ): SignalRead

    suspend fun changes(measure: HealthMeasure, cursor: String): SignalChanges
}

/**
 * 0.32: the one import for sleep, heart, fitness, body and activity readings on both platforms.
 *
 * Each measure is imported on its own, and its readings are saved together with the marker that
 * describes them. So a refused, broken or interrupted measure never affects another one or the
 * import of runs, and repeating an import never doubles anything.
 */
class HealthSignalImport(
    private val source: HealthSignalSource,
    private val store: HealthSignalStore,
    private val now: () -> Instant,
    private val zone: LocalZone,
) {
    val measures: List<HealthMeasure>
        get() = source.measures

    suspend fun access(measure: HealthMeasure): HealthAccess = source.access(measure)

    /**
     * [readAgain] ignores the markers and reads the whole period, for "Import everything again".
     */
    suspend fun run(
        chosen: Set<HealthMeasure>,
        readAgain: Boolean = false,
        trigger: String = "manual",
    ): List<HealthImportState> =
        source.measures.filter { it in chosen }.map { one(it, readAgain, trigger) }

    private suspend fun one(
        measure: HealthMeasure,
        readAgain: Boolean,
        trigger: String,
    ): HealthImportState {
        val before = store.state(measure)
        val at = now()
        val result =
            try {
                when (source.access(measure)) {
                    HealthAccess.UNSUPPORTED ->
                        note(measure, before, at, HealthImportOutcome.UNSUPPORTED)
                    HealthAccess.NOT_ALLOWED ->
                        note(measure, before, at, HealthImportOutcome.NOT_ALLOWED)
                    HealthAccess.ALLOWED ->
                        read(measure, before.takeUnless { readAgain }, before, at, false)
                    HealthAccess.HIDDEN ->
                        read(measure, before.takeUnless { readAgain }, before, at, true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val refused =
                    runCatching { source.access(measure) }.getOrNull() == HealthAccess.NOT_ALLOWED
                if (refused) note(measure, before, at, HealthImportOutcome.NOT_ALLOWED)
                else
                    note(
                        measure,
                        before,
                        at,
                        HealthImportOutcome.FAILED,
                        failure::class.simpleName ?: "Unknown",
                    )
            }
        // Counts and categories only: no value, date of a reading, source or marker.
        Diagnostics.record(
            source.subsystem,
            "health_signal_import",
            if (result.outcome == HealthImportOutcome.FAILED) DiagnosticOutcome.FAILED
            else DiagnosticOutcome.COMPLETED,
            trigger = trigger,
            errorCategory = result.failure,
            context =
                mapOf(
                    "measure" to measure.name,
                    "result" to result.outcome.name,
                    "imported" to result.imported,
                    "removed" to result.removed,
                    "skipped" to result.skipped,
                    "markerRecovered" to (result.recovered > (before?.recovered ?: 0)),
                ),
        )
        return result
    }

    private fun note(
        measure: HealthMeasure,
        before: HealthImportState?,
        at: Instant,
        outcome: HealthImportOutcome,
        failure: String? = null,
    ): HealthImportState {
        val state =
            (before ?: HealthImportState(measure, outcome, at)).copy(
                outcome = outcome,
                lastAttempt = at,
                imported = 0,
                removed = 0,
                skipped = 0,
                failure = failure,
            )
        store.note(state)
        return state
    }

    private suspend fun read(
        measure: HealthMeasure,
        resume: HealthImportState?,
        before: HealthImportState?,
        at: Instant,
        hidden: Boolean,
    ): HealthImportState {
        val today = CalendarDates.atOffset(at, zone.offsetAt(at))
        val allowed = source.earliestDay(today)
        val wanted = today.minusDays(HISTORY_DAYS)
        val first = if (allowed.toEpochDay() > wanted.toEpochDay()) allowed else wanted
        val covered = resume?.coveredFrom
        val success = resume?.lastSuccess
        // More history became readable, for example after the history permission was given.
        val widened = covered == null || first.toEpochDay() < covered.toEpochDay() - 1
        if (success == null || widened || covered == null)
            return whole(measure, first, today, at, before, hidden, before?.recovered ?: 0)
        if (measure.dailyTotal) {
            // Totals change late, when a watch syncs, so the last days are always read again.
            val last = CalendarDates.atOffset(success, zone.offsetAt(success))
            val again = minOf(last.toEpochDay(), today.toEpochDay()) - RECHECK_DAYS
            return days(
                measure,
                CalendarDates.ofEpochDay(maxOf(again, first.toEpochDay())),
                today,
                at,
                requireNotNull(before),
                before.cursor,
                hidden,
            )
        }
        val cursor =
            resume.cursor
                ?: return whole(measure, first, today, at, before, hidden, before?.recovered ?: 0)
        return when (val changes = source.changes(measure, cursor)) {
            SignalChanges.Expired ->
                whole(measure, first, today, at, before, hidden, (before?.recovered ?: 0) + 1)
            is SignalChanges.ReadAgain ->
                days(
                    measure,
                    CalendarDates.ofEpochDay(
                        maxOf(today.toEpochDay() - REREAD_DAYS, first.toEpochDay())
                    ),
                    today,
                    at,
                    requireNotNull(before),
                    changes.cursor,
                    hidden,
                )
            is SignalChanges.Records -> {
                val kept = changes.readings.filter { it.date.toEpochDay() >= first.toEpochDay() }
                val state =
                    requireNotNull(before)
                        .copy(
                            outcome = HealthImportOutcome.IMPORTED,
                            lastAttempt = at,
                            lastSuccess = at,
                            cursor = changes.cursor,
                            imported = kept.size,
                            removed = changes.removedRecordIds.size,
                            skipped = changes.skipped,
                            failure = null,
                        )
                store.commit(
                    HealthSignalChange(
                        measure,
                        kept,
                        // An edited record may have become unusable, so its old copy goes too.
                        changes.removedRecordIds.map { "${measure.prefix}:$it" },
                    ),
                    state,
                )
                state
            }
        }
    }

    private suspend fun whole(
        measure: HealthMeasure,
        first: LocalDate,
        today: LocalDate,
        at: Instant,
        before: HealthImportState?,
        hidden: Boolean,
        recovered: Int,
    ): HealthImportState {
        val read = source.read(measure, first, today, !measure.dailyTotal)
        return save(
            measure,
            first,
            today,
            read,
            HealthImportState(
                measure,
                HealthImportOutcome.IMPORTED,
                at,
                at,
                read.cursor,
                first,
                read.readings.size,
                skipped = read.skipped,
                recovered = recovered,
            ),
            hidden,
        )
    }

    private suspend fun days(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
        at: Instant,
        before: HealthImportState,
        cursor: String?,
        hidden: Boolean,
    ): HealthImportState {
        val read = source.read(measure, from, today, false)
        return save(
            measure,
            from,
            today,
            read,
            before.copy(
                outcome = HealthImportOutcome.IMPORTED,
                lastAttempt = at,
                lastSuccess = at,
                cursor = cursor,
                imported = read.readings.size,
                removed = 0,
                skipped = read.skipped,
                failure = null,
            ),
            hidden,
        )
    }

    /**
     * Where the platform hides whether reading is allowed, an empty or shorter answer is not proof
     * that records were deleted: only days from the first returned reading are replaced.
     */
    private fun save(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
        read: SignalRead,
        state: HealthImportState,
        hidden: Boolean,
    ): HealthImportState {
        val kept = read.readings.filter { it.date.toEpochDay() >= from.toEpochDay() }
        val replaceFrom = if (hidden) kept.minByOrNull { it.date.toEpochDay() }?.date else from
        val result =
            if (kept.isEmpty()) state.copy(outcome = HealthImportOutcome.NO_DATA, imported = 0)
            else state.copy(imported = kept.size)
        store.commit(
            HealthSignalChange(
                measure,
                kept,
                replaceFrom = replaceFrom,
                // A record from a time zone ahead can already belong to tomorrow.
                replaceUntil = today.plusDays(1),
            ),
            result,
        )
        return result
    }

    companion object {
        /** A year for the longest chart, and five weeks before it for a baseline. */
        const val HISTORY_DAYS = 400L
        const val RECHECK_DAYS = 3L
        const val REREAD_DAYS = 35L
    }
}
