package org.racedaydreams.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

/** 0.26.1: the on-device diagnostic history persists, exports as version 4 and clears safely. */
@RunWith(AndroidJUnit4::class)
class DiagnosticExportContractTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun eventsPersistOutsideBackupsExportSanitisedAndClearIndependently() {
        AndroidDiagnostics.install(context)
        AndroidDiagnostics.clear(context)
        AndroidDiagnostics.drain()
        Diagnostics.record(
            DiagnosticSubsystem.HEALTH_CONNECT,
            "run_import",
            DiagnosticOutcome.FAILED,
            trigger = "manual",
            stage = "change-feed",
            error = IllegalStateException("bad record for runner@example.com at 51.507351,-0.127758"),
            errorCategory = "unexpected",
        )
        repeat(3) {
            Diagnostics.record(DiagnosticSubsystem.PREPARATION, "strength_preparation", DiagnosticOutcome.COMPLETED)
        }
        AndroidDiagnostics.drain()

        val file = File(context.noBackupFilesDir, "diagnostics/events.jsonl")
        assertTrue("history is stored under noBackupFilesDir", file.isFile)

        val report = DiagnosticReport.build(context, "AVAILABLE", setOf("READ_EXERCISE"))
        assertEquals("rdd-diagnostic", report.getString("format"))
        assertEquals(4, report.getInt("version"))
        listOf(
                "appVersion", "androidApi", "healthPermissions", "batterySaver", "processExits",
                "healthConnectSync", "recordingSummary", "configuration", "subsystems",
                "errorHistory", "diagnosticStorage", "diagnosticLimitations",
            )
            .forEach { assertTrue("missing $it", report.has(it)) }
        val health = report.getJSONObject("subsystems").getJSONObject("health_connect")
        assertEquals(1, health.getJSONObject("outcomes").getInt("FAILED"))
        val failure = report.getJSONArray("errorHistory").getJSONObject(0)
        assertEquals("change-feed", failure.getString("stage"))
        assertEquals("IllegalStateException", failure.getString("exceptionType"))
        val preparation = report.getJSONObject("subsystems").getJSONObject("preparation")
        assertEquals("coalesced", 1, preparation.getJSONArray("recent").length())
        assertEquals(3, preparation.getInt("eventCount"))

        val text = report.toString()
        listOf("runner@example.com", "51.507351", "0.127758", "changesToken", "pageToken")
            .forEach { assertFalse("export leaked $it", text.contains(it)) }

        // Restart: a fresh parse of the persisted file restores the same events.
        val restored =
            file.readLines().filter { it.isNotBlank() }.map { AndroidDiagnostics.fromJson(JSONObject(it)) }
        assertTrue(restored.any { it.operation == "run_import" && it.stage == "change-feed" })

        AndroidDiagnostics.clear(context)
        AndroidDiagnostics.drain()
        val after = AndroidDiagnostics.events()
        assertTrue(after.none { it.operation == "run_import" })
        assertTrue(after.any { it.operation == "history_cleared" })
    }

    @Test
    fun clearingDiagnosticHistoryLeavesTrainingDataAndPreferencesUntouched() {
        AndroidDiagnostics.install(context)
        val sensors = context.getSharedPreferences("run-sensors", android.content.Context.MODE_PRIVATE)
        val coach = context.getSharedPreferences("live-coach", android.content.Context.MODE_PRIVATE)
        sensors.edit().putBoolean("auto-pause", true).putString("hr-device", "AA:BB").commit()
        coach.edit().putString("diagnostic-clear-probe", "kept").commit()
        val database = context.getDatabasePath("racedaydreams.db")
        val dbBefore = if (database.isFile) database.readBytes().contentHashCode() else null
        val probe = File(context.filesDir, "diagnostic-clear-probe.txt").apply { writeText("training") }
        Diagnostics.record(DiagnosticSubsystem.HEALTH_CONNECT, "run_import", DiagnosticOutcome.FAILED)
        AndroidDiagnostics.drain()

        AndroidDiagnostics.clear(context)
        AndroidDiagnostics.drain()

        assertTrue(sensors.getBoolean("auto-pause", false))
        assertEquals("AA:BB", sensors.getString("hr-device", null))
        assertEquals("kept", coach.getString("diagnostic-clear-probe", null))
        assertEquals("training", probe.readText())
        assertEquals(dbBefore, if (database.isFile) database.readBytes().contentHashCode() else null)
        assertTrue(AndroidDiagnostics.events().none { it.operation == "run_import" })

        sensors.edit().remove("auto-pause").remove("hr-device").commit()
        coach.edit().remove("diagnostic-clear-probe").commit()
        probe.delete()
    }
}
