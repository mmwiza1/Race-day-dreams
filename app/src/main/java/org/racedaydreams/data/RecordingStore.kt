package org.racedaydreams.data

import android.content.Context
import java.time.Instant
import java.util.UUID
import org.json.JSONObject
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.storage.SqliteRecordingFinalisation
import org.racedaydreams.storage.SqliteRecordingStaging

/**
 * Android's handle on the shared recording journal: what is staged while a run is recorded, and the
 * one transaction that turns it into an activity. Call from IO.
 */
class RecordingStore(context: Context) {
    private val database = AndroidSqlConnection.forApplication(context)
    private val staging = SqliteRecordingStaging(database)
    private val finalisation =
        SqliteRecordingFinalisation(database, Instant::now) { UUID.randomUUID().toString() }

    data class Session(
        val id: String,
        val state: String,
        val start: Instant,
        val mono: Long,
        val last: Long,
    )

    fun recoverySummary(session: Session) = staging.summary(session.shared())

    fun unfinished(): Session? =
        staging.unfinished()?.let { Session(it.id, it.state, it.start, it.startedMono, it.lastMono) }

    fun start(
        id: String,
        wall: Instant,
        mono: Long,
        execution: JSONObject? = null,
        origin: JSONObject? = null,
    ) = staging.start(id, wall, mono, execution?.toString(), origin?.toString())

    fun flush(
        id: String,
        points: List<RunMetricsEngine.Point>,
        events: List<RunMetricsEngine.Event>,
        fromPoint: Int,
        fromEvent: Int,
        last: Long,
        state: String,
        executionContext: JSONObject? = null,
    ) {
        require(fromPoint in 0..points.size && fromEvent in 0..events.size)
        appendBatch(
            id,
            points.subList(fromPoint, points.size),
            events.subList(fromEvent, events.size),
            fromPoint,
            fromEvent,
            last,
            state,
            executionContext,
        )
    }

    /** An identical committed retry is safe; a conflicting retry fails and keeps the original. */
    fun appendBatch(
        id: String,
        points: List<RunMetricsEngine.Point>,
        events: List<RunMetricsEngine.Event>,
        fromPoint: Int,
        fromEvent: Int,
        last: Long,
        state: String,
        executionContext: JSONObject? = null,
    ) =
        staging.append(
            id,
            points,
            events,
            fromPoint,
            fromEvent,
            last,
            state,
            executionContext?.toString(),
        )

    fun pointsFrom(id: String, from: Int) = staging.points(id, from)

    fun points(id: String) = staging.points(id)

    fun pauses(id: String) = staging.pauses(id)

    fun discardUnfinished(id: String) {
        staging.discardUnfinished(id)
    }

    fun recoverable() = staging.markRecoverable()

    /** [allowTimeOnly]: the runner chose to keep a run without a usable route (Part 1C). */
    @JvmOverloads
    fun finish(
        session: Session,
        movingMillis: Long? = null,
        recovered: Boolean = true,
        allowTimeOnly: Boolean = false,
    ): String = finalisation.finish(session.shared(), movingMillis, recovered, allowTimeOnly)

    fun existingActivity(id: String): String? = staging.savedActivity(id)

    fun importRecording(
        id: String,
        wall: Instant,
        last: Long,
        points: List<RunMetricsEngine.Point>,
        events: List<RunMetricsEngine.Event>,
    ) =
        database.transaction {
            start(id, wall, 0)
            flush(id, points, events, 0, 0, last, "ACTIVE")
        }

    fun finished(): List<Pair<String, String>> = staging.finished()

    private fun Session.shared() = SqliteRecordingStaging.Session(id, state, start, mono, last)
}
