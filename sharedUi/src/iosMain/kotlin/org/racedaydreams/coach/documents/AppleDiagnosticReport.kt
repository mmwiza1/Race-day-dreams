package org.racedaydreams.coach.documents

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.health.HealthAvailability
import org.racedaydreams.health.HealthSyncAttempt
import org.racedaydreams.storage.ApplicationSchema
import org.racedaydreams.storage.BackupEnvelopeJson
import org.racedaydreams.storage.DiagnosticReportSections

/** What the phone itself reports; every value is a version, a model name or a yes/no. */
internal data class AppleDeviceFacts(
    val appVersion: String?,
    val buildNumber: String?,
    val systemVersion: String,
    val deviceModel: String? = null,
    val lowPowerMode: Boolean? = null,
    val healthAvailability: HealthAvailability = HealthAvailability.UNAVAILABLE,
    val locationGranted: Boolean = false,
    val preciseLocationGranted: Boolean? = null,
    val widgetInstalled: Boolean? = null,
)

/**
 * The iPhone diagnostic report: the same format and version as Android's, with the sections that
 * exist on this platform. A fixed allow-list of metadata plus the sanitised event history; this
 * boundary has no access to athlete records, routes or device IDs. Android-only facts (process
 * exits, battery optimisation, Health Connect grants) are absent, not invented.
 */
internal fun appleDiagnosticReport(
    device: AppleDeviceFacts,
    generatedAtMillis: Long,
    events: List<DiagnosticEvent> = emptyList(),
    storage: JsonObject = JsonObject(emptyMap()),
    healthSync: HealthSyncAttempt? = null,
    configuration: Map<String, Any?> = emptyMap(),
    recordings: List<JsonObject> = emptyList(),
    recording: JsonObject? = null,
    healthReadings: JsonObject? = null,
): ByteArray =
    buildJsonObject {
            put("format", "rdd-diagnostic")
            put("version", DiagnosticReportSections.VERSION)
            put("platform", "iOS")
            put(
                "generatedAt",
                org.racedaydreams.storage.DiagnosticEventJson.instant(generatedAtMillis),
            )
            device.appVersion?.let { put("appVersion", it) }
            device.buildNumber?.let { put("versionCode", it) }
            put("schema", ApplicationSchema.VERSION)
            put("backupEnvelope", BackupEnvelopeJson.VERSION)
            put("iosVersion", device.systemVersion)
            device.deviceModel?.let { put("deviceModel", it) }
            put("lowPowerMode", device.lowPowerMode)
            put("appleHealthAvailability", device.healthAvailability.name)
            put("locationGranted", device.locationGranted)
            put("preciseLocationGranted", device.preciseLocationGranted)
            put("widgetInstalled", device.widgetInstalled)
            putJsonObject("appleHealthSync") {
                put("lastAttemptAt", healthSync?.attemptedAt?.toString())
                put("lastStatus", healthSync?.status?.name)
                put("lastFailure", healthSync?.failure?.name)
                put("lastSuccessAt", healthSync?.lastSuccessAt?.toString())
            }
            healthReadings?.let { put("healthReadings", it) }
            putJsonObject("recordingSummary") {
                fun text(run: JsonObject?, name: String) =
                    run?.get(name)?.jsonPrimitive?.contentOrNull
                put("retainedReports", recordings.size)
                put("latestStartedAt", text(recordings.firstOrNull(), "startedAt"))
                put("latestState", text(recordings.firstOrNull(), "lastCheckpointState"))
                putJsonObject("states") {
                    recordings
                        .groupBy { text(it, "lastCheckpointState") ?: "unknown" }
                        .forEach { (state, runs) -> put(state, runs.size) }
                }
            }
            putJsonObject("configuration") {
                configuration.forEach { (name, value) ->
                    put(
                        name,
                        when (value) {
                            null -> JsonNull
                            is Boolean -> JsonPrimitive(value)
                            is Number -> JsonPrimitive(value)
                            else -> JsonPrimitive(value.toString())
                        },
                    )
                }
            }
            put(
                "subsystems",
                DiagnosticReportSections.subsystems(events, DiagnosticReportSections.apple),
            )
            put("errorHistory", DiagnosticReportSections.errorHistory(events))
            put("diagnosticStorage", storage)
            put("diagnosticLimitations", limitations())
            recording?.let { put("recording", it) }
        }
        .toString()
        .encodeToByteArray()

private fun limitations(): JsonArray = buildJsonArray {
    add(
        "Device-local history only: nothing is uploaded; events older than 14 days or beyond 500 events / 512 KB are discarded, routine events first."
    )
    add(
        "Apple Health does not reveal whether read access was refused: a read that finds nothing may mean either."
    )
    add(
        "iOS does not report why a suspended or stopped process ended. A start with no earlier app_backgrounded event suggests it was stopped while open."
    )
    add("Events are recorded at subsystem boundaries, not for every user interaction.")
    add(
        "Recording reports exclude coordinates and routes; choose one separately to include it in this report."
    )
}
