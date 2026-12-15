package org.racedaydreams.health

import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import org.racedaydreams.domain.activity.ActivityRecord

internal enum class RunMetric {
    DISTANCE,
    HEART_RATE,
}

/** Exact provider interval and writer. The opaque ID is only used in the private checkpoint. */
internal data class MetricObservation(
    val metric: RunMetric,
    val writer: String,
    val start: Instant,
    val end: Instant,
) {
    fun overlaps(run: ActivityRecord): Boolean =
        writer == run.source().originPackage() &&
            start < run.end() &&
            (end > run.start() || metric == RunMetric.HEART_RATE && end == run.start())
}

internal data class HealthConnectRunCheckpoint(
    val token: String,
    val permissions: Set<String>,
    val windowStart: Instant,
    val windowEnd: Instant,
    val observations: Map<String, MetricObservation> = emptyMap(),
    val pendingMetrics: Set<RunMetric> = emptySet(),
    val deferredSessions: Map<String, Instant> = emptyMap(),
    val version: Int = CURRENT_VERSION,
    val checkedAt: Instant? = null,
    /** Imported runs whose optional metric read failed; refreshed on the next check (0.26.1). */
    val metricRetry: Set<String> = emptySet(),
) {
    fun encode(): String =
        JSONObject()
            .put("version", version)
            .put("token", token)
            .put("permissions", JSONArray(permissions.sorted()))
            .put("windowStart", windowStart.toString())
            .put("windowEnd", windowEnd.toString())
            .put("checkedAt", checkedAt?.toString())
            .put(
                "observations",
                JSONObject().apply {
                    observations.forEach { (id, observation) ->
                        put(
                            id,
                            JSONArray(
                                listOf(
                                    observation.metric.name,
                                    observation.writer,
                                    observation.start.toString(),
                                    observation.end.toString(),
                                )
                            ),
                        )
                    }
                },
            )
            .put("pendingMetrics", JSONArray(pendingMetrics.map { it.name }.sorted()))
            .put(
                "deferredSessions",
                JSONObject().apply {
                    deferredSessions.forEach { (id, end) -> put(id, end.toString()) }
                },
            )
            .put("metricRetry", JSONArray(metricRetry.sorted()))
            .toString()

    companion object {
        // Version 2 binds one all-origins token to exercise plus the granted run metric types.
        // History permission determines coverage. Any token protocol change invalidates this
        // version.
        const val CURRENT_VERSION = 2
        const val MAX_OBSERVATIONS = 2048
        const val MAX_DEFERRED = 10000
        const val MAX_METRIC_RETRY = 2000

        fun decode(value: String?): HealthConnectRunCheckpoint? {
            if (value == null) return null
            return try {
                val json = JSONObject(value)
                val version = json.get("version")
                if (version != 1 && version != CURRENT_VERSION) return null
                val token = json.getString("token")
                val from = Instant.parse(json.getString("windowStart"))
                val to = Instant.parse(json.getString("windowEnd"))
                if (token.isBlank() || !to.isAfter(from)) return null
                val permissions =
                    json.getJSONArray("permissions").let { list ->
                        (0 until list.length()).map { list.getString(it) }.toSet()
                    }
                if (version == 1)
                    return HealthConnectRunCheckpoint(token, permissions, from, to, version = 1)

                val observations = json.getJSONObject("observations")
                val deferred = json.getJSONObject("deferredSessions")
                if (observations.length() > MAX_OBSERVATIONS || deferred.length() > MAX_DEFERRED)
                    return null
                HealthConnectRunCheckpoint(
                    token,
                    permissions,
                    from,
                    to,
                    observations.keys().asSequence().associateWith { id ->
                        val entry = observations.getJSONArray(id)
                        MetricObservation(
                            RunMetric.valueOf(entry.getString(0)),
                            entry.getString(1),
                            Instant.parse(entry.getString(2)),
                            Instant.parse(entry.getString(3)),
                        )
                    },
                    json.getJSONArray("pendingMetrics").let { list ->
                        (0 until list.length())
                            .map { RunMetric.valueOf(list.getString(it)) }
                            .toSet()
                    },
                    deferred.keys().asSequence().associateWith { id ->
                        Instant.parse(deferred.getString(id))
                    },
                    checkedAt =
                        json.optString("checkedAt").takeIf { it.isNotBlank() }?.let(Instant::parse),
                    // Optional and additive: 0.21–0.26 checkpoints decode with an empty set.
                    metricRetry =
                        json.optJSONArray("metricRetry")?.let { list ->
                            (0 until minOf(list.length(), MAX_METRIC_RETRY))
                                .map { list.getString(it) }
                                .toSet()
                        } ?: emptySet(),
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
