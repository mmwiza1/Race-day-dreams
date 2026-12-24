package org.racedaydreams.storage

import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.LocalDate

/**
 * Imported health readings (`health_observations`, schema 7, with `health_observation_details`,
 * schema 22) and how far each measure has been imported. A copy of what the health app holds: it is
 * never part of a backup, and removing it never touches the health app.
 */
class SqliteHealthSignals(private val database: SqlDatabase) : HealthSignalStore {
    override fun state(measure: HealthMeasure): HealthImportState? =
        states("WHERE measure=?", listOf(SqlValue.Text(measure.name))).singleOrNull()

    override fun states(): List<HealthImportState> = states("", emptyList())

    private fun states(where: String, arguments: List<SqlValue>): List<HealthImportState> =
        database
            .query(
                "SELECT measure,outcome,last_attempt,last_success,cursor,covered_from,imported,removed,skipped,recovered,failure FROM health_import_state $where",
                arguments,
            )
            .mapNotNull { r ->
                // A newer app may have stored a measure this one does not know.
                val measure = measure(r[0].sqlText()) ?: return@mapNotNull null
                HealthImportState(
                    measure,
                    HealthImportOutcome.valueOf(r[1].sqlText()),
                    StoredInstant.parse(r[2].sqlText()),
                    r[3].nullableSqlText()?.let(StoredInstant::parse),
                    r[4].nullableSqlText(),
                    r[5].nullableSqlText()?.let(StoredDate::parse),
                    r[6].sqlLong().toInt(),
                    r[7].sqlLong().toInt(),
                    r[8].sqlLong().toInt(),
                    r[9].sqlLong().toInt(),
                    r[10].nullableSqlText(),
                )
            }

    override fun commit(change: HealthSignalChange, state: HealthImportState) {
        require(
            change.measure == state.measure && change.readings.all { it.measure == change.measure }
        )
        database.transaction {
            val from = change.replaceFrom
            if (from != null)
                database.execute(
                    "DELETE FROM health_observations WHERE metric=? AND day>=? AND day<=?",
                    listOf(
                        SqlValue.Text(change.measure.name),
                        SqlValue.Text(from.toString()),
                        SqlValue.Text(requireNotNull(change.replaceUntil).toString()),
                    ),
                )
            for (id in change.removedIds) database.execute(
                "DELETE FROM health_observations WHERE id=? AND metric=?",
                listOf(SqlValue.Text(id), SqlValue.Text(change.measure.name)),
            )
            for (reading in change.readings) write(reading)
            save(state)
        }
    }

    override fun note(state: HealthImportState) = save(state)

    private fun save(state: HealthImportState) =
        database.execute(
            "INSERT OR REPLACE INTO health_import_state(measure,outcome,last_attempt,last_success,cursor,covered_from,imported,removed,skipped,recovered,failure) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(state.measure.name),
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

    private fun write(r: HealthReading) {
        // Replacing the reading removes its old details with it.
        database.execute(
            "INSERT OR REPLACE INTO health_observations(id,metric,day,start_time,end_time,value,source,imported_at) VALUES(?,?,?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(r.id),
                SqlValue.Text(r.measure.name),
                SqlValue.Text(r.date.toString()),
                SqlValue.Text(r.start.toString()),
                SqlValue.Text(r.end.toString()),
                SqlValue.Real(r.value),
                SqlValue.Text(r.source),
                SqlValue.Text(r.importedAt.toString()),
            ),
        )
        if (r.offsetSeconds != null || r.device != null || r.stages != null)
            database.execute(
                "INSERT OR REPLACE INTO health_observation_details(id,offset_seconds,device,stages) VALUES(?,?,?,?)",
                listOf(
                    SqlValue.Text(r.id),
                    r.offsetSeconds?.let { SqlValue.Integer(it.toLong()) } ?: SqlValue.Null,
                    sqlText(r.device),
                    sqlText(r.stages?.encode()),
                ),
            )
    }

    override fun readings(from: LocalDate, until: LocalDate): List<HealthReading> =
        database
            .query(
                "SELECT o.id,o.metric,o.day,o.start_time,o.end_time,o.value,o.source,o.imported_at,d.offset_seconds,d.device,d.stages FROM health_observations o LEFT JOIN health_observation_details d ON d.id=o.id WHERE o.day>=? AND o.day<=? ORDER BY o.start_time DESC,o.id",
                listOf(SqlValue.Text(from.toString()), SqlValue.Text(until.toString())),
            )
            .mapNotNull { r ->
                val measure = measure(r[1].sqlText()) ?: return@mapNotNull null
                HealthReading(
                    r[0].sqlText(),
                    measure,
                    StoredDate.parse(r[2].sqlText()),
                    StoredInstant.parse(r[3].sqlText()),
                    StoredInstant.parse(r[4].sqlText()),
                    r[5].nullableSqlNumber() ?: return@mapNotNull null,
                    r[6].sqlText(),
                    StoredInstant.parse(r[7].sqlText()),
                    (r[8] as? SqlValue.Integer)?.value?.toInt(),
                    r[9].nullableSqlText(),
                    SleepStages.decode(r[10].nullableSqlText()),
                )
            }

    /** The last five weeks, in the form the recovery rules read. */
    fun recent(today: LocalDate): List<HealthIntelligence.Observation> =
        HealthReading.observations(readings(today.minusDays(34), today), today)

    override fun forget(measure: HealthMeasure) =
        database.transaction {
            val name = listOf(SqlValue.Text(measure.name))
            database.execute("DELETE FROM health_observations WHERE metric=?", name)
            database.execute("DELETE FROM health_import_state WHERE measure=?", name)
        }

    private fun measure(name: String) = HealthMeasure.entries.firstOrNull { it.name == name }
}
