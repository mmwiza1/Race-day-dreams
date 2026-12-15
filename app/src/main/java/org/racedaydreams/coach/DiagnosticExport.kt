package org.racedaydreams.coach

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.racedaydreams.data.DiagnosticReport
import org.racedaydreams.data.RecordingDiagnostics

@Composable
fun DiagnosticExport(state: CoachUiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var sessions by remember { mutableStateOf<List<JSONObject>?>(null) }
    val export =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            val text = pendingExport
            pendingExport = null
            if (uri != null && text != null)
                scope.launch {
                    message =
                        try {
                            withContext(Dispatchers.IO) {
                                requireNotNull(context.contentResolver.openOutputStream(uri, "wt"))
                                    .use { it.write(text.toByteArray(Charsets.UTF_8)) }
                            }
                            "Diagnostic report exported."
                        } catch (_: Exception) {
                            "Diagnostic export could not complete."
                        }
                }
        }
    // Built off the main thread: version 4 reads the bounded event history and recording summary.
    fun basic() =
        DiagnosticReport.build(
            context,
            state.healthAvailability.name,
            state.healthPermissions,
            configuration =
                mapOf(
                    "massUnit" to state.massUnit.name,
                    "calendarView" to state.calendarView,
                    "reminderMode" to state.reminderPreferences.mode.name,
                    "milestonesEnabled" to state.milestonesEnabled,
                    "activitySyncResult" to state.activitySync.result?.name,
                    "hasProfile" to (state.profile != null),
                    "hasRunningPlan" to (state.currentPlan != null),
                    "hasGymProgramme" to (state.gymProgramme != null || state.authoredGymProgramme != null),
                ),
            healthHistoryFeature = state.healthHistoryAvailable,
        )
    fun review(extra: JSONObject.() -> Unit = {}) =
        scope.launch {
            preview = withContext(Dispatchers.Default) { basic().apply(extra).toString(2) }
        }
    var confirmClear by remember { mutableStateOf(false) }

    // Inside Settings' Data and storage group: a quiet panel with one main action, so it reads as
    // a tool for troubleshooting rather than a feature.
    Panel {
        Text(
            "Diagnostics",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Diagnostics show device, app and permission information, plus a short history of recent checks, imports and errors on this device. Health records, routes and workout details are never included. You review the report before anything is exported.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryAction(null, "Review diagnostics", Glyph.LIST) { review() }
        OutlinedButton(
            onClick = {
                if (sessions != null) sessions = null
                else
                    scope.launch {
                        sessions =
                            withContext(Dispatchers.IO) { RecordingDiagnostics(context).recent() }
                    }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
        ) {
            Text(if (sessions == null) "Find recording troubleshooting reports" else "Hide recording reports")
        }
        sessions?.let { runs ->
            Text(
                "Reports cover up to 12 recent recording attempts on this device. They include the session time, GPS delivery and saving evidence. Coordinates, routes and health measurements are excluded."
            )
            if (runs.isEmpty()) Text("No troubleshooting reports are available yet.")
            if (runs.isNotEmpty()) ActionGroup(null) { runs.forEach { run ->
                val whenRecorded =
                    Instant.parse(run.getString("startedAt"))
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.UK))
                ActionRow("Review recording from $whenRecorded") {
                    review { put("recording", run) }
                }
            } }
        }
        if (sessions != null && android.os.Build.VERSION.SDK_INT >= 31) LocationProviderTest()
        OutlinedButton(
            onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
        ) {
            Text("Clear diagnostic history")
        }
        message?.let { Text(it) }
    }
    if (confirmClear)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear diagnostic history?") },
            text = {
                Text(
                    "This removes the troubleshooting history kept on this device. Activities, settings, programmes and personal bests are not affected."
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        confirmClear = false
                        org.racedaydreams.data.AndroidDiagnostics.clear(context)
                        message = "Diagnostic history cleared."
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel")
                }
            },
        )
    preview?.let { json ->
        DiagnosticReview(json, dismiss = { preview = null }) {
            pendingExport = json
            preview = null
            export.launch("race-day-dreams-diagnostic.json")
        }
    }
}

/**
 * Comparison testing only (Part 1B): chooses the location provider for the next recording.
 * Satellite GPS stays the default; the platform fused provider needs no Play services library.
 */
@Composable
private fun LocationProviderTest() {
    val context = LocalContext.current
    val preferences =
        remember { context.getSharedPreferences("run-sensors", android.content.Context.MODE_PRIVATE) }
    var provider by remember {
        mutableStateOf(
            preferences.getString(
                org.racedaydreams.recording.RunRecordingService.LOCATION_PROVIDER,
                "gps",
            ) ?: "gps"
        )
    }
    val fused = provider == "fused"
    Text(
        "Location provider for testing: " +
            if (fused) "Android fused provider" else "Satellite GPS (default)",
        style = MaterialTheme.typography.bodyMedium,
    )
    OutlinedButton(
        onClick = {
            provider = if (fused) "gps" else "fused"
            preferences
                .edit()
                .putString(org.racedaydreams.recording.RunRecordingService.LOCATION_PROVIDER, provider)
                .apply()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
    ) {
        Text(if (fused) "Use satellite GPS next run" else "Use Android fused provider next run")
    }
}
