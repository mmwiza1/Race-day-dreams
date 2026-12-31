package org.racedaydreams.health.workouts

import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*

data class GymRead(
    val workouts: List<SourceWorkout>,
    /** Records of a gym kind that could not be used. */
    val skipped: Int = 0,
    val cursor: String? = null,
)

sealed interface GymChanges {
    data class Records(
        val workouts: List<SourceWorkout>,
        /** Deleted, or changed into something that is not gym training. */
        val removed: Set<String>,
        val cursor: String,
        val skipped: Int = 0,
    ) : GymChanges

    data object Expired : GymChanges
}

/** Translates one platform's workouts. It decides nothing and stores nothing. */
interface GymWorkoutSource {
    /** A [org.racedaydreams.domain.diagnostics.DiagnosticSubsystem] name. */
    val subsystem: String

    suspend fun access(): HealthAccess

    /** Each measurement is optional: without it the workout is still imported. */
    suspend fun measures(): Map<WorkoutMeasures.Kind, HealthAccess>

    /** The first moment that may be read. */
    suspend fun earliest(): Instant

    /** The marker must not miss anything written while reading. */
    suspend fun read(from: Instant): GymRead

    suspend fun changes(cursor: String): GymChanges

    /** The present form of these records, for measurements that arrive after the workout. */
    suspend fun again(recordIds: List<String>): List<SourceWorkout>
}

/**
 * 0.42: the one import of gym workouts on both phones, apart from the import of runs, so that a
 * fault in one never stops the other. Workouts and marker are saved together or not at all.
 */
class GymWorkoutImport(
    private val source: GymWorkoutSource,
    private val store: ImportedWorkoutStore,
    private val now: () -> Instant,
    private val zone: LocalZone,
) {
    suspend fun access(): HealthAccess = source.access()

    suspend fun measures(): Map<WorkoutMeasures.Kind, HealthAccess> = source.measures()

    suspend fun run(readAgain: Boolean = false, trigger: String = "manual"): WorkoutImportState {
        val before = store.state()
        val at = now()
        val result =
            try {
                when (source.access()) {
                    HealthAccess.UNSUPPORTED -> note(before, at, HealthImportOutcome.UNSUPPORTED)
                    HealthAccess.NOT_ALLOWED -> note(before, at, HealthImportOutcome.NOT_ALLOWED)
                    HealthAccess.ALLOWED -> read(before, readAgain, at, false)
                    HealthAccess.HIDDEN -> read(before, readAgain, at, true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val refused =
                    runCatching { source.access() }.getOrNull() == HealthAccess.NOT_ALLOWED
                if (refused) note(before, at, HealthImportOutcome.NOT_ALLOWED)
                else
                    note(
                        before,
                        at,
                        HealthImportOutcome.FAILED,
                        failure::class.simpleName ?: "Unknown",
                    )
            }
        // Counts and categories only: no time, heart rate, place, source or marker.
        Diagnostics.record(
            source.subsystem,
            "gym_workout_import",
            if (result.outcome == HealthImportOutcome.FAILED) DiagnosticOutcome.FAILED
            else DiagnosticOutcome.COMPLETED,
            trigger = trigger,
            errorCategory = result.failure,
            context =
                mapOf(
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
        before: WorkoutImportState?,
        at: Instant,
        outcome: HealthImportOutcome,
        failure: String? = null,
    ): WorkoutImportState =
        (before ?: WorkoutImportState(outcome, at))
            .copy(
                outcome = outcome,
                lastAttempt = at,
                imported = 0,
                removed = 0,
                skipped = 0,
                failure = failure,
            )
            .also(store::note)

    private suspend fun read(
        before: WorkoutImportState?,
        readAgain: Boolean,
        at: Instant,
        hidden: Boolean,
    ): WorkoutImportState {
        val first = source.earliest()
        val firstDay = CalendarDates.atOffset(first, zone.offsetAt(first))
        val covered = before?.coveredFrom
        val cursor = before?.cursor
        val narrower = covered == null || firstDay.toEpochDay() < covered.toEpochDay() - 1
        val changes = if (readAgain || narrower || cursor == null) null else changes(cursor)
        if (changes !is GymChanges.Records) {
            val expired = changes == GymChanges.Expired
            val read = source.read(first)
            val interrupted = read.workouts.any { it.interrupted }
            return save(
                // Where refusal is hidden, a missing workout is no proof that it was deleted.
                WorkoutChange(read.workouts, completeFrom = first.takeUnless { hidden }),
                WorkoutImportState(
                    outcome(read.workouts.size),
                    at,
                    at,
                    // Without a marker the next import reads the period again and fills the gaps.
                    read.cursor.takeUnless { interrupted },
                    firstDay,
                    read.workouts.size,
                    skipped = read.skipped,
                    recovered = (before?.recovered ?: 0) + if (expired) 1 else 0,
                    failure = LATER.takeIf { interrupted },
                ),
            )
        }
        val seen = changes.workouts.map { it.workout.recordId }.toSet() + changes.removed
        // A watch often sends heart rate some time after the workout itself.
        val recent =
            store
                .all()
                .filter {
                    !it.goneAtSource &&
                        !it.answers.removed &&
                        it.recordId !in seen &&
                        it.end.getEpochSecond() > at.getEpochSecond() - LATE_SECONDS
                }
                .map { it.recordId }
        val late = if (recent.isEmpty()) emptyList() else source.again(recent)
        val interrupted = (changes.workouts + late).any { it.interrupted }
        return save(
            WorkoutChange(changes.workouts + late, changes.removed),
            requireNotNull(before)
                .copy(
                    outcome = HealthImportOutcome.IMPORTED,
                    lastAttempt = at,
                    lastSuccess = at,
                    // The same changes come again; saving them twice changes nothing.
                    cursor = if (interrupted) cursor else changes.cursor,
                    imported = changes.workouts.size,
                    removed = changes.removed.size,
                    skipped = changes.skipped,
                    failure = LATER.takeIf { interrupted },
                ),
        )
    }

    /** A marker the health app rejects must not stop every later import: read again instead. */
    private suspend fun changes(cursor: String): GymChanges =
        try {
            source.changes(cursor)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            GymChanges.Expired
        }

    private fun save(change: WorkoutChange, state: WorkoutImportState): WorkoutImportState {
        store.commit(change, state)
        return state
    }

    private fun outcome(count: Int) =
        if (count == 0) HealthImportOutcome.NO_DATA else HealthImportOutcome.IMPORTED

    companion object {
        const val LATE_SECONDS = 3 * 86_400L
        /** The workout is here; a measurement could not be read yet and is tried again. */
        const val LATER = "MeasurementsLater"
    }
}
