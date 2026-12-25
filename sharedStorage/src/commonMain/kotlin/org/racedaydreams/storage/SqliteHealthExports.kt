package org.racedaydreams.storage

import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.Instant

/** What this app added to the health app (`health_exports`, schema 22). Never part of a backup. */
class SqliteHealthExports(private val database: SqlDatabase, private val now: () -> Instant) :
    HealthExportLedger {
    override fun records(): List<HealthExportRecord> =
        database
            .query("SELECT id,kind,version,fingerprint,state,updated_at FROM health_exports")
            .map { r ->
                HealthExportRecord(
                    r[0].sqlText(),
                    HealthExportKind.valueOf(r[1].sqlText()),
                    r[2].sqlLong(),
                    r[3].sqlText(),
                    HealthExportRecord.State.valueOf(r[4].sqlText()),
                    StoredInstant.parse(r[5].sqlText()),
                )
            }

    override fun save(record: HealthExportRecord) =
        database.execute(
            "INSERT OR REPLACE INTO health_exports(id,kind,version,fingerprint,state,updated_at) VALUES(?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(record.id),
                SqlValue.Text(record.kind.name),
                SqlValue.Integer(record.version),
                SqlValue.Text(record.fingerprint),
                SqlValue.Text(record.state.name),
                SqlValue.Text(record.updatedAt.toString()),
            ),
        )

    /** Every finished workout that may be written; imported ones are never among them. */
    fun workouts(): List<HealthExportWorkout> {
        val runs = SqliteActivities(database, now).activitySummaries()
        return HealthExports.runs(runs) +
            HealthExports.strength(SqliteCoachSnapshotReads(database, now).strength(), runs) +
            HealthExports.climbs(SqliteClimbing(database).sessions())
    }

    companion object {
        /** Part of deleting a workout here, so the health app's copy cannot be forgotten. */
        internal fun deleted(database: SqlDatabase, id: String) =
            database.execute(
                "UPDATE health_exports SET state='DELETING' WHERE id=? AND state='WRITTEN'",
                listOf(SqlValue.Text(id)),
            )
    }
}
