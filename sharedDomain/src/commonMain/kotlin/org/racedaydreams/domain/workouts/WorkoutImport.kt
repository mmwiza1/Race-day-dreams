package org.racedaydreams.domain.workouts

import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.time.*

/** How far gym workouts have been imported. Saved together with the workouts it describes. */
data class WorkoutImportState(
    val outcome: HealthImportOutcome,
    val lastAttempt: Instant,
    val lastSuccess: Instant? = null,
    val cursor: String? = null,
    val coveredFrom: LocalDate? = null,
    val imported: Int = 0,
    val removed: Int = 0,
    val skipped: Int = 0,
    val recovered: Int = 0,
    /** Category only; never the platform's message or a value. */
    val failure: String? = null,
)

/** One record as it was just read, and the measurements that could not be read this time. */
data class SourceWorkout(
    val workout: ImportedWorkout,
    val unread: Set<WorkoutMeasures.Kind> = emptySet(),
    /** Reading failed although it is allowed, so it is worth trying again. */
    val interrupted: Boolean = false,
)

data class WorkoutChange(
    val workouts: List<SourceWorkout> = emptyList(),
    val removedRecordIds: Set<String> = emptySet(),
    /** When set, [workouts] is everything the source has from this moment on. */
    val completeFrom: Instant? = null,
)

interface ImportedWorkoutStore {
    fun state(): WorkoutImportState?

    fun all(): List<ImportedWorkout>

    /** Saves workouts and the state that describes them together, or not at all. */
    fun commit(change: WorkoutChange, state: WorkoutImportState)

    fun note(state: WorkoutImportState)

    fun answer(id: String, answers: ImportedAnswers)

    /** Removes the copies nothing was added to. What the athlete entered stays. */
    fun forget()
}

/** What a read changes. Decided here once, for both phones. */
object ImportedWorkoutMerge {
    data class Result(val save: List<ImportedWorkout>, val delete: Set<String>)

    /** [touched] are imports the athlete added something to: details, a plan or an answer. */
    fun of(stored: List<ImportedWorkout>, change: WorkoutChange, touched: Set<String>): Result {
        val byRecord = stored.associateBy { it.recordId }
        val incoming = change.workouts.map { it.workout.recordId }.toSet()
        val matched = mutableSetOf<String>()
        val save = mutableListOf<ImportedWorkout>()
        for (item in change.workouts.distinctBy { it.workout.recordId }) {
            val new = item.workout
            // A new phone, or a source that writes a workout again, gives it another name.
            val old =
                byRecord[new.recordId]
                    ?: stored.firstOrNull {
                        it.recordId !in incoming && it.id !in matched && it.sameRecording(new)
                    }
            if (old == null) save += new
            else {
                matched += old.id
                val next =
                    new.copy(
                        id = old.id,
                        answers = old.answers,
                        measures = new.measures.keeping(old.measures, item.unread),
                        goneAtSource = false,
                    )
                if (next != old) save += next
            }
        }
        val from = change.completeFrom?.getEpochSecond()
        val gone =
            stored.filter {
                it.id !in matched &&
                    (it.recordId in change.removedRecordIds ||
                        from != null && it.start.getEpochSecond() >= from)
            }
        val (kept, deleted) = gone.partition { it.id in touched }
        save += kept.filterNot { it.goneAtSource }.map { it.copy(goneAtSource = true) }
        return Result(save, deleted.map { it.id }.toSet())
    }
}
