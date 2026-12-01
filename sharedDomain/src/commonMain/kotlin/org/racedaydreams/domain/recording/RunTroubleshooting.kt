package org.racedaydreams.domain.recording

/** Coordinate-free evidence, owned by the recording thread. All times are relative to run start. */
class RunTroubleshooting(private val startMillis: Long) {
    data class Event(
        val elapsedMillis: Long,
        val kind: String,
        val observationMillis: Long?,
        val count: Int?,
    )

    data class Snapshot(
        val checkpoints: List<Event>,
        val omittedEvents: Int,
        val callbacks: Int,
        val batchedCallbacks: Int,
        val deliveredFixes: Int,
        val callbackObservations: Int,
        val lateFixes: Int,
        val acceptedFixes: Int,
        val rejected: Map<String, Int>,
        val checkpointElapsedMillis: Long,
        val pointCount: Int,
        val acknowledgedPointCount: Int,
        val longestCallbackGapMillis: Long,
        val longestAcceptedGapMillis: Long,
        val maximumReceiptDelayMillis: Long,
        val flushFailures: Int,
        val heartbeats: List<Heartbeat> = emptyList(),
    )

    /**
     * One bounded sample of the recording's condition. [state] holds short coordinate-free
     * key=value pairs supplied by the platform (screen, power saving, wake lock and so on).
     */
    data class Heartbeat(
        val elapsedMillis: Long,
        val callbacks: Int,
        val acceptedFixes: Int,
        val sinceCallbackMillis: Long,
        val state: String,
    )

    private val first = mutableListOf<Event>()
    private val recent = ArrayDeque<Event>()
    private var omitted = 0
    private var callbacks = 0
    private var batches = 0
    private var delivered = 0
    private var callbackObservations = 0
    private var late = 0
    private var accepted = 0
    private var lastCallback = startMillis
    private var lastAccepted = startMillis
    private var callbackGap = 0L
    private var acceptedGap = 0L
    private var maxAge = 0L
    private var failures = 0
    private var gps: String? = null
    private val rejected = mutableMapOf<String, Int>()
    private val heartbeats = mutableListOf<Heartbeat>()
    private var heartbeatEvery = HEARTBEAT_MILLIS
    private var nextHeartbeat = startMillis

    /**
     * Records a heartbeat when one is due: every minute, and the whole run always stays covered.
     * When [HEARTBEAT_LIMIT] samples are held, every second one is dropped and the interval
     * doubles, so a long run keeps an even, bounded timeline from start to finish.
     */
    fun heartbeat(now: Long, state: String) {
        if (now < nextHeartbeat) return
        heartbeats += Heartbeat(now - startMillis, callbacks, accepted, now - lastCallback, state)
        if (heartbeats.size > HEARTBEAT_LIMIT) {
            val kept = heartbeats.filterIndexed { index, _ -> index % 2 == 0 }
            heartbeats.clear()
            heartbeats += kept
            heartbeatEvery *= 2
        }
        nextHeartbeat = now + heartbeatEvery
    }

    fun event(kind: String, received: Long, observation: Long? = null, count: Int? = null) {
        val row = Event(received - startMillis, kind, observation?.minus(startMillis), count)
        if (first.size < 32) first.add(row)
        else {
            if (recent.size == 224) {
                recent.removeFirst()
                omitted++
            }
            recent.addLast(row)
        }
    }

    fun callback(received: Long, count: Int, oldest: Long?) {
        callbacks++
        callbackObservations += count
        if (count > 1) batches++
        val interval = received - lastCallback
        callbackGap = maxOf(callbackGap, interval)
        lastCallback = received
        if (callbacks == 1 || count > 1 || interval >= 15_000 || callbacks % 30 == 0)
            event("location_callback", received, oldest, count)
    }

    fun fix(received: Long, observation: Long, acceptedForRoute: Boolean, reason: String?) {
        delivered++
        val age = received - observation
        maxAge = maxOf(maxAge, age)
        if (age > 10_000) late++
        if (acceptedForRoute) {
            accepted++
            val interval = observation - lastAccepted
            acceptedGap = maxOf(acceptedGap, interval)
            if (accepted == 1 || interval >= 15_000 || accepted % 30 == 0)
                event("accepted_fix", received, observation)
            lastAccepted = observation
        } else {
            val key = reason ?: "not_staged"
            val count = (rejected[key] ?: 0) + 1
            rejected[key] = count
            if (count == 1 || count % 30 == 0) event(key, received, observation, count)
        }
    }

    fun status(value: String?, received: Long) {
        val kind =
            when {
                value?.contains("lost", ignoreCase = true) == true -> "gps_lost"
                value?.contains("weak", ignoreCase = true) == true -> "gps_weak"
                value?.contains("recovered", ignoreCase = true) == true -> "gps_returned"
                value?.contains("ready", ignoreCase = true) == true -> "gps_ready"
                else -> "gps_waiting"
            }
        if (kind != gps) {
            gps = kind
            event(kind, received)
        }
    }

    fun flushFailed(received: Long) {
        failures++
        event("recording_flush_failed", received, count = failures)
    }

    fun snapshot(now: Long, points: Int, persisted: Int) =
        Snapshot(
            first + recent,
            omitted,
            callbacks,
            batches,
            delivered,
            callbackObservations,
            late,
            accepted,
            rejected.toMap(),
            now - startMillis,
            points,
            persisted,
            maxOf(callbackGap, now - lastCallback),
            maxOf(acceptedGap, now - lastAccepted),
            maxAge,
            failures,
            heartbeats.toList(),
        )

    companion object {
        const val HEARTBEAT_MILLIS = 60_000L
        const val HEARTBEAT_LIMIT = 180
    }
}
