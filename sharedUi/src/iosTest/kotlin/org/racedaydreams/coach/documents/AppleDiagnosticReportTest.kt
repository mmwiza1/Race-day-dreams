package org.racedaydreams.coach.documents

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.health.HealthAvailability

class AppleDiagnosticReportTest {
    private val device =
        AppleDeviceFacts("0.12.3", "19", "26.0", healthAvailability = HealthAvailability.AVAILABLE)

    private fun report(events: List<DiagnosticEvent> = emptyList()) =
        Json.parseToJsonElement(appleDiagnosticReport(device, 1_000, events).decodeToString())
            .jsonObject

    @Test
    fun exportsOnlyExplicitlyAllowedMetadata() {
        assertEquals(
            setOf(
                "format",
                "version",
                "platform",
                "generatedAt",
                "appVersion",
                "versionCode",
                "schema",
                "backupEnvelope",
                "iosVersion",
                "lowPowerMode",
                "appleHealthAvailability",
                "locationGranted",
                "preciseLocationGranted",
                "widgetInstalled",
                "appleHealthSync",
                "recordingSummary",
                "configuration",
                "subsystems",
                "errorHistory",
                "diagnosticStorage",
                "diagnosticLimitations",
            ),
            report().keys,
        )
    }

    @Test
    fun recordedEventsReachTheReportInTheSharedFormat() {
        val report =
            report(
                listOf(
                    DiagnosticEvent(
                        2_000,
                        DiagnosticSubsystem.APPLE_HEALTH,
                        "import",
                        DiagnosticOutcome.FAILED,
                        errorCategory = "PROVIDER_ERROR",
                    )
                )
            )
        assertEquals(4, report["version"]!!.jsonPrimitive.int)
        val health = report["subsystems"]!!.jsonObject["apple_health"]!!.jsonObject
        assertEquals("1970-01-01T00:00:02Z", health["lastFailureAt"]!!.jsonPrimitive.content)
        assertEquals(1, report["errorHistory"]!!.jsonArray.size)
        assertTrue("recording" in report["subsystems"]!!.jsonObject)
        assertFalse("health_connect" in report["subsystems"]!!.jsonObject)
    }
}
