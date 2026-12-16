package org.racedaydreams.health

import android.os.SystemClock
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSanitizer
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

/**
 * Aggregate evidence for one Health Connect run check. Counts, stages and categories only: never
 * record IDs, provider cursors, times of individual runs, distances or heart rates. Writer apps are
 * reduced to a small set of provider labels so other installed apps are not disclosed.
 */
internal class SyncReport(val trigger: String, startedAt: Instant) {
    private val operation = Diagnostics.begin(DiagnosticSubsystem.HEALTH_CONNECT, "run_import", trigger)
    private val started = SystemClock.elapsedRealtime()
    val json: JSONObject =
        JSONObject()
            .put("operationId", operation.id)
            .put("trigger", trigger)
            .put("startedAt", startedAt.toString())
            .put("clientLibrary", CLIENT_LIBRARY)
    private val rejections = linkedMapOf<String, Int>()
    private val counters = linkedMapOf<String, Int>()
    private val metricFailures = linkedMapOf<String, Int>()
    var stage: String? = null
        set(value) {
            field = value
            operation.stage = value
        }

    var failedStage: String? = null
        private set

    var exceptionType: String? = null
        private set

    var exceptionMessage: String? = null
        private set

    /** Why the change feed stopped early, or null when it completed normally. */
    var feedEnd: String? = null
        private set

    fun elapsedMillis(): Long = SystemClock.elapsedRealtime() - started

    fun put(name: String, value: Any?) {
        runCatching {
            json.put(
                name,
                when (value) {
                    null -> JSONObject.NULL
                    is Collection<*> -> JSONArray(value)
                    else -> value
                },
            )
        }
    }

    fun increment(name: String, by: Int = 1) {
        counters[name] = (counters[name] ?: 0) + by
        put("counts", JSONObject(counters as Map<*, *>))
    }

    fun reject(reason: String) {
        rejections[reason] = (rejections[reason] ?: 0) + 1
        put("rejected", JSONObject(rejections as Map<*, *>))
    }

    fun metricFailure(error: Throwable) {
        val key =
            HealthConnectGateway.classify(error, HealthConnectGateway.STAGE_METRICS).name.lowercase() +
                ":" + (DiagnosticSanitizer.exceptionType(error) ?: "unknown")
        metricFailures[key] = (metricFailures[key] ?: 0) + 1
        put("optionalMetricFailures", JSONObject(metricFailures as Map<*, *>))
    }

    fun feedEnded(reason: String?, pages: Int, records: Int): String? {
        feedEnd = reason
        put("changePages", pages)
        put("changeRecords", records)
        put("feedEndedEarly", reason ?: JSONObject.NULL)
        if (reason != null)
            operation.event(
                DiagnosticOutcome.PARTIAL,
                context = mapOf("feed" to reason, "pages" to pages, "changes" to records),
                recoveryAction = "full-session-reread",
                name = "change_feed",
            )
        return null
    }

    fun recordDelta(delta: RunChanges, staged: List<ActivityRecord>) {
        delta.counts.forEach { (name, value) -> increment(name, value) }
        delta.rejections.forEach { (reason, value) ->
            rejections[reason] = (rejections[reason] ?: 0) + value
        }
        if (rejections.isNotEmpty()) put("rejected", JSONObject(rejections as Map<*, *>))
        put("deferredRuns", delta.deferred.size)
        put("deletedByProvider", delta.deleted.size)
        val providers = linkedMapOf<String, Int>()
        delta.sessions.values.forEach {
            val label = providerLabel(it.metadata.dataOrigin.packageName)
            providers[label] = (providers[label] ?: 0) + 1
        }
        put("runsByProvider", JSONObject(providers as Map<*, *>))
        put("stagedRuns", staged.size)
    }

    fun event(outcome: DiagnosticOutcome, reason: String? = null) {
        operation.event(
            outcome,
            context =
                buildMap {
                    put("mode", json.opt("mode"))
                    put("imported", json.opt("imported"))
                    put("updated", json.opt("updated"))
                    put("removed", json.opt("removed"))
                    put("rejected", rejections.values.sum())
                    put("metricRetry", json.opt("metricRetryPending"))
                    put("instantHeartRate", counters["instantHeartRate"])
                    if (reason != null) put("reason", reason)
                },
        )
    }

    fun fail(error: Throwable, category: HealthSyncFailure, categoryOverride: String? = null) {
        failedStage = stage
        exceptionType = DiagnosticSanitizer.exceptionType(error)
        exceptionMessage = DiagnosticSanitizer.message(error.message)
        put("failedStage", failedStage)
        put("errorCategory", categoryOverride ?: category.name)
        put("exceptionType", exceptionType)
        put("exceptionMessage", exceptionMessage)
        put("cursorAdvanced", false)
        put("recoverable", true)
        operation.fail(
            error,
            context = mapOf("mode" to json.opt("mode")),
            errorCategory = categoryOverride ?: category.name,
            recoveryAction = "retry-next-check",
        )
    }

    companion object {
        const val CLIENT_LIBRARY = "androidx.health.connect:connect-client:1.1.0"

        /** Known run writers only; every other app is reported as "other". */
        fun providerLabel(packageName: String?): String =
            when (packageName) {
                "com.sec.android.app.shealth" -> "samsung_health"
                "com.fitbit.FitbitMobile" -> "fitbit"
                "com.google.android.apps.fitness" -> "google_fit"
                "com.strava" -> "strava"
                "com.garmin.android.apps.connectmobile" -> "garmin_connect"
                "com.nike.plusgps" -> "nike_run_club"
                null,
                "" -> "unknown"
                else -> "other"
            }
    }
}
