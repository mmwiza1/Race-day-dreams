package org.racedaydreams.storage

import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*

/**
 * Gym workouts from a health app (`imported_workouts`, schema 28). Details the athlete adds are an
 * ordinary `strength_sessions` row with the same id, so this class never writes sets.
 */
class SqliteImportedWorkouts(private val database: SqlDatabase) : ImportedWorkoutStore {
    override fun all(): List<ImportedWorkout> =
        read(
            "SELECT w.payload,w.answers,m.payload FROM imported_workouts w LEFT JOIN imported_workout_measures m ON m.id=w.id ORDER BY w.start_seconds DESC,w.id"
        )

    /** Without what was measured; enough for counting, and the only form a backup gets. */
    fun described(): List<ImportedWorkout> =
        read("SELECT payload,answers,NULL FROM imported_workouts ORDER BY start_seconds DESC,id")

    private fun read(sql: String): List<ImportedWorkout> =
        database.query(sql).map { r ->
            ImportedWorkoutsJson.source(GymStoredJson.read(r[0].sqlText()))
                .copy(
                    answers =
                        r[1].nullableSqlText()?.let {
                            ImportedWorkoutsJson.answers(GymStoredJson.read(it))
                        } ?: ImportedAnswers.NONE,
                    measures =
                        r[2].nullableSqlText()?.let {
                            ImportedWorkoutsJson.measures(GymStoredJson.read(it))
                        } ?: WorkoutMeasures.NONE,
                )
        }

    override fun commit(change: WorkoutChange, state: WorkoutImportState) =
        database.transaction {
            val stored = all()
            val result = ImportedWorkoutMerge.of(stored, change, touched(stored))
            for (id in result.delete) delete(id)
            val before = stored.associateBy { it.id }
            for (workout in result.save) {
                before[workout.id]?.let { followTimes(it, workout) }
                write(workout)
            }
            save(state)
        }

    /** Details, a planned workout, or an answer: any of them keeps the import. */
    private fun touched(stored: List<ImportedWorkout>): Set<String> {
        fun ids(table: String, column: String) =
            database.query("SELECT $column FROM $table").map { it.single().sqlText() }
        return ids("strength_sessions", "id").toSet() +
            ids("strength_association_targets", "actual_id") +
            stored.filter { it.answers.adds && !it.answers.removed }.map { it.id }
    }

    /** The source corrected its times. Times the athlete changed by hand stay as they are. */
    private fun followTimes(old: ImportedWorkout, new: ImportedWorkout) {
        if (old.start == new.start && old.end == new.end) return
        val id = listOf(SqlValue.Text(old.id))
        val saved =
            database
                .query("SELECT payload FROM strength_sessions WHERE id=?", id)
                .firstOrNull()
                ?.let { StrengthEvidenceJson.decodeSession(it.single().sqlText()) } ?: return
        val times = old.session()
        if (saved.startedAt() != times.startedAt() || saved.duration() != times.duration()) return
        val next = new.session()
        val moved =
            StrengthSession(
                saved.id(),
                next.startedAt(),
                next.offset(),
                next.duration(),
                saved.rpe(),
                saved.notes(),
                saved.exercises(),
                saved.blocks(),
                saved.remembered(),
            )
        database.execute(
            "UPDATE strength_sessions SET started_at=?,payload=? WHERE id=?",
            listOf(
                SqlValue.Text(moved.startedAt().toString()),
                SqlValue.Text(StrengthEvidenceJson.encodeSession(moved)),
            ) + id,
        )
    }

    private fun write(value: ImportedWorkout) {
        val id = SqlValue.Text(value.id)
        database.execute("DELETE FROM imported_workouts WHERE id=?", listOf(id))
        database.execute(
            "INSERT INTO imported_workouts(id,provider,record_id,start_seconds,payload,answers) VALUES(?,?,?,?,?,?)",
            listOf(
                id,
                SqlValue.Text(value.provider),
                SqlValue.Text(value.recordId),
                SqlValue.Integer(value.start.getEpochSecond()),
                SqlValue.Text(GymStoredJson.write(ImportedWorkoutsJson.source(value))),
                answers(value.answers),
            ),
        )
        if (!value.measures.empty)
            database.execute(
                "INSERT INTO imported_workout_measures(id,payload) VALUES(?,?)",
                listOf(
                    id,
                    SqlValue.Text(
                        GymStoredJson.write(ImportedWorkoutsJson.measures(value.measures))
                    ),
                ),
            )
    }

    private fun answers(value: ImportedAnswers): SqlValue =
        if (value == ImportedAnswers.NONE) SqlValue.Null
        else SqlValue.Text(GymStoredJson.write(ImportedWorkoutsJson.answers(value)))

    private fun delete(id: String) =
        database.execute("DELETE FROM imported_workouts WHERE id=?", listOf(SqlValue.Text(id)))

    override fun answer(id: String, answers: ImportedAnswers) =
        database.transaction {
            require(
                database
                    .query("SELECT 1 FROM imported_workouts WHERE id=?", listOf(SqlValue.Text(id)))
                    .isNotEmpty()
            ) {
                "This workout is no longer here."
            }
            database.execute(
                "UPDATE imported_workouts SET answers=? WHERE id=?",
                listOf(answers(answers), SqlValue.Text(id)),
            )
        }

    override fun forget() =
        database.transaction {
            val stored = described()
            val touched = touched(stored)
            stored.filter { it.id !in touched }.forEach { delete(it.id) }
            forgetProgress()
        }

    private fun forgetProgress() =
        database.execute(
            "DELETE FROM health_import_state WHERE measure=?",
            listOf(SqlValue.Text(MEASURE)),
        )

    /** The next import reads everything again, which also brings the measurements back. */
    fun replaceFromBackup(values: List<ImportedWorkout>) =
        database.transaction {
            val measured = all().associate { it.id to it.measures }
            database.execute("DELETE FROM imported_workouts")
            for (value in values) write(
                value.copy(measures = measured[value.id] ?: WorkoutMeasures.NONE)
            )
            forgetProgress()
        }

    /** Every workout that counts: saved ones, and imports without details. */
    fun training(saved: List<StrengthSession>): List<StrengthSession> {
        val imports = described()
        if (imports.isEmpty()) return saved
        return ImportedWorkouts.sessions(saved, imports, reading(saved, imports).counted)
    }

    /** Which of these count, and what the athlete still has to answer. */
    fun reading(imports: List<ImportedWorkout>): ImportedWorkouts.Reading =
        reading(
            readActualStrengthRows(database).map {
                StrengthEvidenceJson.decodeSession(it.single().sqlText())
            },
            imports,
        )

    fun reading(
        saved: List<StrengthSession>,
        imports: List<ImportedWorkout>,
    ): ImportedWorkouts.Reading {
        val own = imports.map { it.id }.toSet()
        return ImportedWorkouts.read(
            imports,
            others(saved.filter { it.id() !in own }),
            saved.map { it.id() }.filter { it in own }.toSet(),
        )
    }

    private fun others(saved: List<StrengthSession>): List<ImportedWorkouts.Span> {
        fun span(kind: WorkoutTwin.Kind, id: String, from: Long, to: Long) =
            ImportedWorkouts.Span(WorkoutTwin(kind, id), from, to)
        return database.query("SELECT id,start_millis,end_millis FROM activities").map {
            span(
                WorkoutTwin.Kind.RUN,
                it[0].sqlText(),
                it[1].sqlLong() / 1000,
                it[2].sqlLong() / 1000,
            )
        } +
            SqliteClimbing(database).sessions().map {
                val from = it.startedAt.getEpochSecond()
                span(WorkoutTwin.Kind.CLIMB, it.id, from, from + it.durationSeconds)
            } +
            saved
                .filter { it.hasRecordedDuration() }
                .map {
                    val from = it.startedAt().getEpochSecond()
                    span(
                        WorkoutTwin.Kind.STRENGTH,
                        it.id(),
                        from,
                        from + it.duration().getSeconds(),
                    )
                }
    }

    override fun state(): WorkoutImportState? =
        database
            .query(
                "SELECT outcome,last_attempt,last_success,cursor,covered_from,imported,removed,skipped,recovered,failure FROM health_import_state WHERE measure=?",
                listOf(SqlValue.Text(MEASURE)),
            )
            .firstOrNull()
            ?.let { r ->
                WorkoutImportState(
                    HealthImportOutcome.valueOf(r[0].sqlText()),
                    StoredInstant.parse(r[1].sqlText()),
                    r[2].nullableSqlText()?.let(StoredInstant::parse),
                    r[3].nullableSqlText(),
                    r[4].nullableSqlText()?.let(StoredDate::parse),
                    r[5].sqlLong().toInt(),
                    r[6].sqlLong().toInt(),
                    r[7].sqlLong().toInt(),
                    r[8].sqlLong().toInt(),
                    r[9].nullableSqlText(),
                )
            }

    override fun note(state: WorkoutImportState) = save(state)

    private fun save(state: WorkoutImportState) =
        database.execute(
            "INSERT OR REPLACE INTO health_import_state(measure,outcome,last_attempt,last_success,cursor,covered_from,imported,removed,skipped,recovered,failure) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(MEASURE),
                SqlValue.Text(state.outcome.name),
                SqlValue.Text(state.lastAttempt.toString()),
                sqlText(state.lastSuccess?.toString()),
                sqlText(state.cursor),
                sqlText(state.coveredFrom?.toString()),
                SqlValue.Integer(state.imported.toLong()),
                SqlValue.Integer(state.removed.toLong()),
                SqlValue.Integer(state.skipped.toLong()),
                SqlValue.Integer(state.recovered.toLong()),
                sqlText(state.failure),
            ),
        )

    private companion object {
        /** Beside the health measures; their reader leaves names it does not know alone. */
        const val MEASURE = "GYM_WORKOUTS"
    }
}
