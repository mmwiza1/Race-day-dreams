package org.racedaydreams.storage

import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.time.Instant

/** Leaves the rows that versions before 0.36 saved, so that tests can start from older data. */
internal object OlderGymBlocks {
    /** Saves a block, or its next revision, and makes it the active one. */
    fun save(db: SqlDatabase, programme: GymProgramme) =
        db.transaction {
            db.execute(
                "INSERT INTO gym_plan_versions(version_id,plan_id,version,payload) VALUES(?,?,?,?)",
                listOf(
                    SqlValue.Text(key(programme)),
                    SqlValue.Text(programme.id()),
                    SqlValue.Integer(programme.version().toLong()),
                    SqlValue.Text(LegacyGymProgrammePayloadJson.encode(programme)),
                ),
            )
            stop(db)
            db.execute(
                "INSERT INTO gym_current(id,version_id) VALUES(1,?)",
                listOf(SqlValue.Text(key(programme))),
            )
        }

    /** What stopping a block did: its versions stay. */
    fun stop(db: SqlDatabase) = db.execute("DELETE FROM gym_current WHERE id=1")

    /** The answer to an older suggestion to add weight; [next] is null when it was kept. */
    fun decide(
        db: SqlDatabase,
        id: String,
        reviewed: GymProgramme,
        next: GymProgramme?,
        session: String,
        exercise: String,
        evidence: String,
        at: Instant,
    ) {
        if (next != null) save(db, next)
        val decision =
            LegacyGymProgrammePayloadJson.Decision(
                id,
                key(reviewed),
                key(next ?: reviewed),
                session,
                exercise,
                if (next == null) "KEEP" else "INCREASE",
                evidence,
                at,
            )
        db.execute(
            "INSERT INTO gym_progression_decisions(id,payload) VALUES(?,?)",
            listOf(
                SqlValue.Text(id),
                SqlValue.Text(LegacyGymProgrammePayloadJson.encodeDecision(decision)),
            ),
        )
    }

    private fun key(programme: GymProgramme) = "${programme.id()}:v${programme.version()}"
}
