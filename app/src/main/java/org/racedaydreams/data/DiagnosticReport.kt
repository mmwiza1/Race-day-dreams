package org.racedaydreams.data

import android.Manifest
import android.app.ActivityManager
import android.app.ApplicationStartInfo
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import org.json.JSONArray
import org.json.JSONObject
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.health.PreferencesHealthSyncStateStore
import org.racedaydreams.health.SyncReport
import org.racedaydreams.portability.BackupManager

/**
 * Diagnostic export. Version 3 fields are unchanged; version 4 (0.26.1) adds execution evidence:
 * Health Connect sync state, start-up reasons, a recording summary, per-subsystem recent events,
 * the bounded error history and the diagnostic store's own size. Nothing here reads health
 * records, routes, names or workout histories; see DIAGNOSTIC_FIELD_REFERENCE.md.
 */
object DiagnosticReport {
    const val VERSION = 4

    /** Per-subsystem event limits keep a typical export well under 100 KB. */
    private val SECTION_LIMITS =
        linkedMapOf(
            DiagnosticSubsystem.HEALTH_CONNECT to 40,
            DiagnosticSubsystem.LIFECYCLE to 20,
            DiagnosticSubsystem.RECORDING to 20,
            DiagnosticSubsystem.PREPARATION to 20,
            DiagnosticSubsystem.STRENGTH to 20,
            DiagnosticSubsystem.COACHING to 20,
            DiagnosticSubsystem.PERSISTENCE to 20,
            DiagnosticSubsystem.PERFORMANCE to 20,
            DiagnosticSubsystem.UPDATES to 20,
            DiagnosticSubsystem.DIAGNOSTICS to 5,
        )
    private const val ERROR_HISTORY = 30

    fun build(
        context: Context,
        availability: String,
        healthPermissions: Set<String>,
        configuration: Map<String, Any?> = emptyMap(),
        healthHistoryFeature: Boolean? = null,
    ): JSONObject =
        basic(context, availability, healthPermissions).apply {
            put("version", VERSION)
            put("generatedAt", java.time.Instant.now().toString())
            put("healthConnectSync", healthConnectSync(context, healthHistoryFeature))
            put("processStarts", processStarts(context))
            put("recordingSummary", recordingSummary(context))
            put(
                "configuration",
                JSONObject().apply { configuration.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } },
            )
            val events = AndroidDiagnostics.events()
            put("subsystems", subsystems(events))
            put(
                "errorHistory",
                JSONArray().apply {
                    events
                        .filter { it.severity != DiagnosticSeverity.INFO }
                        .takeLast(ERROR_HISTORY)
                        .forEach { put(AndroidDiagnostics.toJson(it)) }
                },
            )
            put("diagnosticStorage", AndroidDiagnostics.storageSummary())
            put(
                "diagnosticLimitations",
                JSONArray(
                    listOf(
                        "Device-local history only: nothing is uploaded; events older than 14 days or beyond 500 events / 512 KB are discarded, routine events first.",
                        "Health Connect does not expose its remaining request quota; rate limiting is inferred from the error text.",
                        "Events are recorded at subsystem boundaries, not for every user interaction.",
                        "Recording reports exclude coordinates and routes; see the separate recording troubleshooting report.",
                        "iOS does not yet persist diagnostic events.",
                    )
                ),
            )
        }

    private fun subsystems(events: List<DiagnosticEvent>): JSONObject =
        JSONObject().apply {
            val grouped = events.groupBy { it.subsystem }
            (SECTION_LIMITS.keys + grouped.keys).distinct().forEach { name ->
                val list = grouped[name].orEmpty()
                val limit = SECTION_LIMITS[name] ?: 10
                put(
                    name,
                    JSONObject()
                        .put("eventCount", list.sumOf { it.repeat })
                        .put(
                            "outcomes",
                            JSONObject().apply {
                                list.groupBy { it.outcome.name }.forEach { (o, e) ->
                                    put(o, e.sumOf { it.repeat })
                                }
                            },
                        )
                        .put(
                            "lastFailureAt",
                            list.lastOrNull { it.severity == DiagnosticSeverity.ERROR }?.let {
                                java.time.Instant.ofEpochMilli(it.lastAtMillis).toString()
                            } ?: JSONObject.NULL,
                        )
                        .put(
                            "recent",
                            JSONArray().apply {
                                list.takeLast(limit).forEach { put(AndroidDiagnostics.toJson(it)) }
                            },
                        ),
                )
            }
        }

    private fun healthConnectSync(context: Context, historyFeature: Boolean?): JSONObject =
        runCatching {
                PreferencesHealthSyncStateStore.read(context)
                    .toJson()
                    .put("clientLibrary", SyncReport.CLIENT_LIBRARY)
                    .put("historyFeatureAvailable", historyFeature ?: JSONObject.NULL)
            }
            .getOrElse { JSONObject().put("available", false) }

    /** API 35+: why and how the last processes started (cold/warm, launcher, service, broadcast). */
    private fun processStarts(context: Context): Any {
        if (Build.VERSION.SDK_INT < 35) return JSONObject.NULL
        val manager = context.getSystemService(ActivityManager::class.java) ?: return JSONObject.NULL
        return runCatching {
                JSONArray().apply {
                    manager.getHistoricalProcessStartReasons(5).forEach { start ->
                        val stamps = start.startupTimestamps
                        val launch = stamps[ApplicationStartInfo.START_TIMESTAMP_LAUNCH]
                        val frame = stamps[ApplicationStartInfo.START_TIMESTAMP_FIRST_FRAME]
                        put(
                            JSONObject()
                                .put("reason", start.reason)
                                .put("startType", start.startType)
                                .put("startupState", start.startupState)
                                .put("wasForceStopped", start.wasForceStopped())
                                .put(
                                    "launchToFirstFrameMillis",
                                    if (launch != null && frame != null && frame >= launch)
                                        (frame - launch) / 1_000_000
                                    else JSONObject.NULL,
                                )
                        )
                    }
                }
            }
            .getOrDefault(JSONObject.NULL)
    }

    /** Counts and the newest report's state only; the full reports stay in their own export. */
    private fun recordingSummary(context: Context): JSONObject =
        runCatching {
                val reports = RecordingDiagnostics(context).recent()
                val latest = reports.firstOrNull()
                JSONObject()
                    .put("retainedReports", reports.size)
                    .put("latestStartedAt", latest?.optString("startedAt") ?: JSONObject.NULL)
                    .put("latestState", latest?.optString("lastCheckpointState") ?: JSONObject.NULL)
                    .put(
                        "states",
                        JSONObject().apply {
                            reports.groupBy { it.optString("lastCheckpointState") }.forEach { (k, v) ->
                                put(k.ifEmpty { "unknown" }, v.size)
                            }
                        },
                    )
            }
            .getOrElse { JSONObject().put("available", false) }

    /** Version 3 fields, unchanged. */
    private fun basic(context: Context, availability: String, healthPermissions: Set<String>): JSONObject {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        fun permission(name: String) =
            context.checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED

        val precise = permission(Manifest.permission.ACCESS_FINE_LOCATION)
        val approximate = permission(Manifest.permission.ACCESS_COARSE_LOCATION)
        val power = context.getSystemService(PowerManager::class.java)
        val notifications = context.getSystemService(NotificationManager::class.java)
        return JSONObject()
            .put("format", "rdd-diagnostic")
            .put("version", 3)
            .put("appVersion", info.versionName)
            .put("versionCode", info.longVersionCode)
            .put("schema", ProfileDatabase.VERSION)
            .put("backupEnvelope", BackupManager.VERSION)
            .put("recordingArchive", RecordingArchive.VERSION)
            .put("completePackage", 1)
            .put("androidApi", Build.VERSION.SDK_INT)
            .put("androidVersion", Build.VERSION.RELEASE)
            .put("deviceModel", Build.MODEL)
            .put("healthConnect", availability)
            .put("healthPermissions", JSONArray(healthPermissions.sorted()))
            .put("locationGranted", precise)
            .put("preciseLocationGranted", precise)
            .put("approximateLocationGranted", approximate)
            .put(
                "notificationGranted",
                Build.VERSION.SDK_INT < 33 || permission(Manifest.permission.POST_NOTIFICATIONS),
            )
            .put(
                "notificationsEnabled",
                notifications?.areNotificationsEnabled() ?: JSONObject.NULL,
            )
            .put("batterySaver", power?.isPowerSaveMode ?: JSONObject.NULL)
            .put(
                "batteryOptimisationExempt",
                power?.isIgnoringBatteryOptimizations(context.packageName) ?: JSONObject.NULL,
            )
            .put(
                "backgroundRestricted",
                context.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted
                    ?: JSONObject.NULL,
            )
            .put("locationPowerSaveMode", power?.locationPowerSaveMode ?: JSONObject.NULL)
            .put(
                "batteryExemptionDeclined",
                context
                    .getSharedPreferences("recording-readiness", Context.MODE_PRIVATE)
                    .getBoolean("battery-exemption-declined", false),
            )
            .put(
                "locationProviderPreference",
                context
                    .getSharedPreferences("run-sensors", Context.MODE_PRIVATE)
                    .getString("location-provider", "gps"),
            )
            .put("manufacturer", Build.MANUFACTURER)
            .put("processExits", processExits(context))
    }

    /**
     * Why the app's recent processes ended (API 30+), so an interrupted run can be told apart:
     * user stop, low memory, Android 17 memory limits, crashes or system restrictions. Reasons and
     * times only; descriptions are system text with no personal data.
     */
    private fun processExits(context: Context): Any {
        if (Build.VERSION.SDK_INT < 30) return JSONObject.NULL
        val manager = context.getSystemService(ActivityManager::class.java) ?: return JSONObject.NULL
        return runCatching {
                JSONArray().apply {
                    manager.getHistoricalProcessExitReasons(context.packageName, 0, 5).forEach {
                        put(
                            JSONObject()
                                .put("at", java.time.Instant.ofEpochMilli(it.timestamp).toString())
                                .put("reason", it.reason)
                                .put("status", it.status)
                                .put("importance", it.importance)
                                .put("description", it.description?.take(100) ?: JSONObject.NULL)
                        )
                    }
                }
            }
            .getOrDefault(JSONObject.NULL)
    }
}
