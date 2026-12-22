package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RecordingQualityLevel
import org.racedaydreams.domain.time.*

/**
 * UX26-002: delete any saved run, and correct the distance or moving time of a run entered or
 * recorded in the app. Imported runs keep their provider values; deleting one removes it from Race
 * Day Dreams only and it is never imported again. Nothing is deleted from the provider.
 */
@Composable
fun SharedRunManagement(
    activity: ActivityRecord,
    imperial: Boolean,
    busy: Boolean,
    onCorrect: (distanceMetres: Double?, movingTime: Duration?) -> Unit,
    onDelete: () -> Unit,
) {
    val provider = activity.source().provider()
    val appOwned = provider in listOf("manual", "assessment", "rdd", "gpx")
    val distanceEditable =
        appOwned &&
            activity.recordingQuality().let {
                it == null || it.level == RecordingQualityLevel.MEASURED
            }
    var editing by rememberSaveable(activity.id()) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(activity.id()) { mutableStateOf(false) }
    val unitMetres = if (imperial) 1_609.344 else 1_000.0
    val unit = if (imperial) "mi" else "km"
    ExpressiveSection("Manage this run", Glyph.TUNE, ChartHue.TEAL) {
        if (appOwned)
            OutlinedButton(
                onClick = { editing = !editing },
                enabled = !busy,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(if (editing) "Close correction" else "Correct distance or time")
            }
        else
            Text(
                "Imported runs show the values from their source. To change them, edit the run in the app that recorded it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        if (editing && appOwned) {
            var distance by
                rememberSaveable(activity.id()) {
                    mutableStateOf(
                        activity.distanceMetres()?.let {
                            RunManagementText.decimal(it / unitMetres)
                        } ?: ""
                    )
                }
            var time by
                rememberSaveable(activity.id()) {
                    mutableStateOf(activity.movingTime()?.let(RunManagementText::clock) ?: "")
                }
            var problem by remember { mutableStateOf<String?>(null) }
            if (distanceEditable)
                OutlinedTextField(
                    distance,
                    { distance = it },
                    label = { Text("Distance ($unit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            else
                Text(
                    "This recording's GPS evidence was incomplete, so its distance stays uncounted and can't be corrected.",
                    style = MaterialTheme.typography.bodySmall,
                )
            OutlinedTextField(
                time,
                { time = it },
                label = { Text("Moving time (h:mm:ss or mm:ss)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val metres =
                        if (
                            !distanceEditable ||
                                distance.isBlank() ||
                                !RunManagementText.distanceEdited(
                                    distance,
                                    activity.distanceMetres(),
                                    unitMetres,
                                )
                        )
                            null
                        else distance.trim().replace(',', '.').toDoubleOrNull()?.times(unitMetres)
                    val moving = if (time.isBlank()) null else RunManagementText.parseClock(time)
                    problem =
                        when {
                            distanceEditable &&
                                distance.isNotBlank() &&
                                RunManagementText.distanceEdited(
                                    distance,
                                    activity.distanceMetres(),
                                    unitMetres,
                                ) &&
                                (metres == null || metres <= 0) -> "Enter a distance above zero."
                            time.isNotBlank() && moving == null ->
                                "Enter moving time as h:mm:ss or mm:ss."
                            moving != null && moving > activity.elapsedTime() ->
                                "Moving time cannot exceed the run's elapsed time (${RunManagementText.clock(activity.elapsedTime())})."
                            else -> null
                        }
                    if (problem == null) {
                        onCorrect(metres, moving)
                        editing = false
                    }
                },
                enabled = !busy,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Save correction")
            }
        }
        TextButton(
            onClick = { confirmDelete = true },
            enabled = !busy,
            modifier = Modifier.heightIn(min = CoachSpace.Touch),
        ) {
            Text("Delete run…", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmDelete)
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this run?") },
            text = {
                Text(
                    if (appOwned)
                        "The run, its notes and its personal bests are removed from Race Day Dreams. Weekly totals and shoe distance update. This cannot be undone."
                    else
                        "The run is removed from Race Day Dreams and won't be imported again. It stays in the app that recorded it. Weekly totals, personal bests and shoe distance update."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete run", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
}

/** Plain text conversions for the correction form. */
object RunManagementText {
    fun decimal(value: Double): String {
        val hundredths = kotlin.math.round(value * 100).toLong()
        return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
    }

    /**
     * The form shows a rounded distance. Left as shown, it isn't a correction, so a time-only
     * change keeps the measured distance and its splits.
     */
    fun distanceEdited(text: String, storedMetres: Double?, unitMetres: Double): Boolean =
        text.trim().replace(',', '.') != storedMetres?.let { decimal(it / unitMetres) }

    fun clock(duration: Duration): String {
        val total = duration.getSeconds()
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        else "$m:${s.toString().padStart(2, '0')}"
    }

    /** "h:mm:ss" or "mm:ss"; null when malformed or zero. */
    fun parseClock(text: String): Duration? {
        val parts = text.trim().split(':').map { it.toIntOrNull() ?: return null }
        if (parts.size !in 2..3 || parts.any { it < 0 }) return null
        val (h, m, s) = if (parts.size == 3) parts else listOf(0) + parts
        if (m > 59 || s > 59) return null
        val seconds = h * 3600L + m * 60L + s
        return if (seconds > 0) Durations.ofSeconds(seconds) else null
    }
}
