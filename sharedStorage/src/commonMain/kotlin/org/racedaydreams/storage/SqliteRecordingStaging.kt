package org.racedaydreams.storage

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.racedaydreams.domain.recording.RecordingTimeline
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.storage.SqlValue.Integer
import org.racedaydreams.storage.SqlValue.Text

/** Writes native in-progress evidence to the existing recording archive tables. */
class SqliteRecordingStaging(private val database: SqlDatabase) {
    data class Session(
        val id: String,
        val state: String,
        val start: Instant,
        val startedMono: Long,
        val lastMono: Long,
    )

    fun unfinished(): Session? =
        database
            .query(
                "SELECT id,state,started_at,started_mono,last_mono FROM recording_sessions WHERE state IN ('ACTIVE','PAUSED','RECOVERABLE')"
            )
            .singleOrNull()
            ?.let {
                Session(
                    (it[0] as Text).value,
                    (it[1] as Text).value,
                    StoredInstant.parse((it[2] as Text).value),
                    (it[3] as Integer).value,
                    (it[4] as Integer).value,
                )
            }

    fun start(id: String, wall: Instant, mono: Long, execution: String?, origin: String?) {
        require(id.length in 1..256 && mono >= 0)
        database.transaction {
            database.execute(
                "INSERT INTO recording_sessions(id,state,started_at,started_mono,last_mono) VALUES(?,'ACTIVE',?,?,?)",
                listOf(Text(id), Text(wall.toString()), Integer(mono), Integer(mono)),
            )
            writeExecution(id, execution)
            origin?.let {
                StoredJson.objectValue(it)
                database.execute(
                    "INSERT OR REPLACE INTO release08(kind,id,payload) VALUES('origin',?,?)",
                    listOf(Text(id), Text(it)),
                )
            }
        }
    }

    fun append(
        id: String,
        points: List<RunMetricsEngine.Point>,
        events: List<RunMetricsEngine.Event>,
        fromPoint: Int,
        fromEvent: Int,
        last: Long,
        state: String,
        execution: String?,
    ) {
        require(fromPoint >= 0 && fromEvent >= 0 && state in unfinishedStates)
        database.transaction {
            val row =
                database
                    .query(
                        "SELECT started_mono,last_mono,state FROM recording_sessions WHERE id=?",
                        listOf(Text(id)),
                    )
                    .singleOrNull() ?: error("No staged recording")
            check((row[2] as Text).value in unfinishedStates) { "Recording already finished" }
            val first = (row[0] as Integer).value
            require(last >= (row[1] as Integer).value) { "Staged time cannot move backwards" }
            require(fromPoint.toLong() <= nextSequence("recording_points", id))
            require(fromEvent.toLong() <= nextSequence("recording_events", id))
            points.forEachIndexed { index, point ->
                require(point.fix().monotonicMillis() in first..last)
                writeRow(
                    "recording_points",
                    id,
                    fromPoint.toLong() + index,
                    RecordingPointJson.encode(point),
                )
            }
            events.forEachIndexed { index, event ->
                require(event.monotonicMillis() in first..last)
                val payload =
                    buildJsonObject {
                            put("type", requireNotNull(event.type()))
                            put("mono", event.monotonicMillis())
                            put("wall", requireNotNull(event.timestamp()).toString())
                            event.value()?.let { put("value", it) }
                        }
                        .toString()
                writeRow("recording_events", id, fromEvent.toLong() + index, payload)
            }
            database.execute(
                "UPDATE recording_sessions SET last_mono=?,state=? WHERE id=?",
                listOf(Integer(last), Text(state), Text(id)),
            )
            writeExecution(id, execution)
        }
    }

    fun markRecoverable() {
        database.execute(
            "UPDATE recording_sessions SET state='RECOVERABLE' WHERE state IN ('ACTIVE','PAUSED')"
        )
    }

    data class Recovery(
        val session: Session,
        val elapsedMillis: Long,
        val activeMillis: Long,
        val pointCount: Long,
        val paused: Boolean,
        val structured: Boolean,
    )

    fun recovery(): Recovery? = unfinished()?.takeIf { it.state == "RECOVERABLE" }?.let(::summary)

    /** What is retained of an unfinished recording, for the choice to save or discard it. */
    fun summary(session: Session): Recovery =
        database.transaction {
            val key = listOf(Text(session.id))
            val events = readRecordingEvents(database, session.id)
            Recovery(
                session,
                (session.lastMono - session.startedMono).coerceAtLeast(0),
                RecordingTimeline.activeMillis(session.startedMono, session.lastMono, events),
                database
                    .query("SELECT COUNT(*) FROM recording_points WHERE session_id=?", key)
                    .single()
                    .single()
                    .sqlLong(),
                RecordingTimeline.pausedAt(session.startedMono, session.lastMono, events),
                database
                    .query("SELECT 1 FROM coach_support WHERE kind='execution' AND id=?", key)
                    .isNotEmpty(),
            )
        }

    /** Only a still-matching interrupted session may be explicitly discarded. */
    fun discardRecovery(expected: Session): Boolean =
        database.transaction {
            if (expected.state != "RECOVERABLE" || unfinished() != expected) {
                return@transaction false
            }
            discardUnfinished(expected.id)
        }

    /**
     * Removes an unfinished recording and what was staged with it; a saved run is never touched.
     */
    fun discardUnfinished(id: String): Boolean =
        database.transaction {
            val key = listOf(Text(id))
            database.execute(
                "DELETE FROM recording_sessions WHERE id=? AND state IN ('ACTIVE','PAUSED','RECOVERABLE')",
                key,
            )
            if (database.query("SELECT changes()").single().single().sqlLong() == 0L)
                return@transaction false
            database.execute("DELETE FROM coach_support WHERE kind='execution' AND id=?", key)
            database.execute("DELETE FROM release08 WHERE kind='origin' AND id=?", key)
            true
        }

    /** Retained points from [from] on, in order; staging sequences have no gaps. */
    fun points(id: String, from: Int = 0): List<RunMetricsEngine.Point> {
        require(from >= 0)
        return database
            .query(
                "SELECT sequence,payload FROM recording_points WHERE session_id=? AND sequence>=? ORDER BY sequence",
                listOf(Text(id), Integer(from.toLong())),
            )
            .mapIndexed { index, row ->
                check(row[0].sqlLong() == from.toLong() + index) { "Staged route sequence gap" }
                RecordingPointJson.decode(row[1].sqlText())
            }
    }

    data class Pause(val start: Long, val duration: Long, val metres: Double)

    fun pauses(id: String): List<Pause> = recordingPauses(database, id, points(id))

    /** The activity a finished recording was saved as. */
    fun savedActivity(id: String): String? =
        database
            .query("SELECT activity_id FROM recording_sessions WHERE id=?", listOf(Text(id)))
            .singleOrNull()
            ?.single()
            ?.let { (it as? Text)?.value }

    /** Saved recordings, newest first: their identity and start. */
    fun finished(): List<Pair<String, String>> =
        database
            .query(
                "SELECT id,started_at FROM recording_sessions WHERE state='FINISHED' ORDER BY started_at DESC"
            )
            .map { it[0].sqlText() to it[1].sqlText() }

    private fun nextSequence(table: String, id: String): Long {
        val max =
            database
                .query("SELECT MAX(sequence) FROM $table WHERE session_id=?", listOf(Text(id)))
                .single()
                .single()
        return if (max is Integer) max.value + 1 else 0
    }

    private fun writeRow(table: String, id: String, sequence: Long, payload: String) {
        require(sequence <= Int.MAX_VALUE)
        val key = listOf(Text(id), Integer(sequence))
        val existing =
            database
                .query("SELECT payload FROM $table WHERE session_id=? AND sequence=?", key)
                .singleOrNull()
                ?.single()
        if (existing != null) {
            check((existing as Text).value == payload) {
                "Conflicting staged evidence; original samples retained"
            }
        } else {
            database.execute(
                "INSERT INTO $table(session_id,sequence,payload) VALUES(?,?,?)",
                key + Text(payload),
            )
        }
    }

    private fun writeExecution(id: String, payload: String?) {
        if (payload == null) return
        // The whole prescription is checked, so a run never continues on steps it cannot follow.
        SupportArchiveJson.executionSteps(payload)
        database.execute(
            "INSERT OR REPLACE INTO coach_support(kind,id,payload) VALUES('execution',?,?)",
            listOf(Text(id), Text(payload)),
        )
    }

    private companion object {
        val unfinishedStates = setOf("ACTIVE", "PAUSED", "RECOVERABLE")
    }
}

/** Pauses somebody chose or auto-pause made, each at the last position before it. */
internal fun recordingPauses(
    database: SqlDatabase,
    id: String,
    points: List<RunMetricsEngine.Point>,
): List<SqliteRecordingStaging.Pause> {
    var start: Long? = null
    return buildList {
        for (event in readRecordingEvents(database, id)) {
            if (event.type() in listOf("PAUSE", "AUTO_PAUSE")) start = event.monotonicMillis()
            if (event.type() !in listOf("RESUME", "AUTO_RESUME", "FINISH")) continue
            start?.let { at ->
                add(
                    SqliteRecordingStaging.Pause(
                        at,
                        (event.monotonicMillis() - at).coerceAtLeast(0),
                        points.lastOrNull { it.fix().monotonicMillis() <= at }?.cumulativeMetres()
                            ?: 0.0,
                    )
                )
            }
            start = null
        }
    }
}
