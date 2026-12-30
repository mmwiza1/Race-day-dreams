package org.racedaydreams.storage

import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** Owned by the serial snapshot reader. Every read verifies the exact current SQLite rows. */
class SqliteCoachSnapshotReads(private val database: SqlDatabase, now: () -> Instant) {
    private val activities = SqliteActivities(database, now)
    private val activityRows = SnapshotRowDecoder(::readAnnotatedActivity)
    private val strengthRows = SnapshotRowDecoder { row ->
        StrengthEvidenceJson.decodeSession(row.single().sqlText())
    }
    private val planRows = SnapshotRowDecoder { row ->
        RunningCoachingJson.decodeVersion(row.single().sqlText())
    }

    fun activities(today: LocalDate): List<ActivityRecord> =
        activities.coachingActivities(today, activityRows::decode)

    private var training = emptyList<StrengthSession>()

    /** 0.42: with imported workouts that count. The same list object while nothing changed. */
    fun strength(): List<StrengthSession> {
        val read =
            SqliteImportedWorkouts(database)
                .training(strengthRows.decode(readActualStrengthRows(database)))
        if (read != training) training = read
        return training
    }

    data class Plans(val current: PlanVersion?, val versions: List<PlanVersion>)

    fun plans(): Plans =
        database.transaction {
            val currentId =
                database
                    .query("SELECT version_id FROM coach_current_plan WHERE id=1")
                    .firstOrNull()
                    ?.single()
                    ?.sqlText()
            val versions = planRows.decode(readRunningPlanRows(database))
            Plans(versions.firstOrNull { it.id() == currentId }, versions)
        }
}

/** Retains one generation of exact inputs. Edits decode only rows whose stored values changed. */
internal class SnapshotRowDecoder<T : Any>(private val read: (List<SqlValue>) -> T) {
    private var previousRows = emptyList<List<SqlValue>>()
    private var previousValues = emptyList<T>()

    fun decode(rows: List<List<SqlValue>>): List<T> {
        if (rows == previousRows) return previousValues
        val known = previousRows.indices.associate { previousRows[it] to previousValues[it] }
        val values = Immutable.copyList(rows.map { known[it] ?: read(it) })
        // Bound both row overhead and retained raw text. Oversize histories still read normally.
        if (
            rows.size <= 4096 &&
                rows.sumOf { row ->
                    row.sumOf { value -> (value as? SqlValue.Text)?.value?.length?.toLong() ?: 0L }
                } <= 1_000_000L
        ) {
            previousRows = rows
            previousValues = values
        } else {
            previousRows = emptyList()
            previousValues = emptyList()
        }
        return values
    }
}
