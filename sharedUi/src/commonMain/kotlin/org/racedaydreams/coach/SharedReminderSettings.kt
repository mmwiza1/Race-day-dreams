package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalTime
import org.racedaydreams.domain.reminders.QuietWindow
import org.racedaydreams.domain.reminders.ReminderSettings

/** What was typed, as text; null when a time cannot be read or quiet hours have no length. */
internal fun reminderChoice(
    mode: ReminderSettings.Mode,
    evening: String,
    quiet: Pair<String, String>?,
    zoneId: String,
): ReminderSettings? {
    fun time(value: String) = LocalTime.parse(value.trim()).toNanosecondOfDay()
    return try {
        ReminderSettings(
            mode,
            time(evening),
            quiet?.let { QuietWindow(time(it.first), time(it.second)) },
            zoneId,
        )
    } catch (_: IllegalArgumentException) {
        null
    }
}

/**
 * Evening-before reminders on both platforms. [save] asks for permission to notify where the phone
 * needs it; [notice] is what the platform has to say about that.
 */
@Composable
fun SharedReminderSettings(
    state: CoachUiState,
    zoneId: String,
    notice: String?,
    save: (ReminderSettings) -> Unit,
    openNotificationSettings: () -> Unit,
) {
    val saved = state.reminderPreferences
    fun text(nanos: Long) = LocalTime.fromNanosecondOfDay(nanos).toString()
    var mode by rememberSaveable(saved) { mutableStateOf(saved.mode.name) }
    var time by rememberSaveable(saved) { mutableStateOf(text(saved.eveningNanoOfDay)) }
    var quiet by rememberSaveable(saved) { mutableStateOf(saved.quietHours != null) }
    var start by
        rememberSaveable(saved) {
            mutableStateOf(saved.quietHours?.let { text(it.start) } ?: "22:00")
        }
    var end by
        rememberSaveable(saved) {
            mutableStateOf(saved.quietHours?.let { text(it.end) } ?: "07:00")
        }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    CoachCard {
        Text("Evening-before preparation", style = MaterialTheme.typography.titleLarge)
        Text(
            "Optional reminders the evening before a planned run. Moving, replacing or skipping the run updates its reminder. Your phone may deliver one a little late."
        )
        listOf(
                ReminderSettings.Mode.DISABLED to "Disabled",
                ReminderSettings.Mode.ALL to "Every planned run",
                ReminderSettings.Mode.LONG_HARD_ONLY to "Long or hard workouts only",
            )
            .forEach { (value, label) ->
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(mode == value.name, role = Role.RadioButton) {
                            mode = value.name
                        }
                        .testTag("reminder-${value.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(mode == value.name, null)
                    Text(label, Modifier.padding(start = 12.dp))
                }
            }
        CoachTextInput("Evening time (HH:MM, your phone's time)", time, { time = it })
        CheckRow("Respect quiet hours", quiet) { quiet = it }
        if (quiet) {
            CoachTextInput("Quiet hours begin (HH:MM)", start, { start = it })
            CoachTextInput("Quiet hours end (HH:MM)", end, { end = it })
        }
        if (state.plannedWorkouts.isEmpty())
            Text(
                "There are no scheduled runs yet. These settings will apply when there are; turning reminders on does not create a training plan."
            )
        Text(
            "Preparation messages use general advice about normal food, hydration, sleep and kit. They do not prescribe fluid volumes, supplements or universal carb-loading rules."
        )
        (error ?: notice)?.let {
            Text(
                it,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = {
                val chosen =
                    reminderChoice(
                        ReminderSettings.Mode.valueOf(mode),
                        time,
                        if (quiet) start to end else null,
                        zoneId,
                    )
                error =
                    if (chosen == null)
                        "Enter valid times in HH:MM format. Quiet hours must start and end at different times."
                    else null
                chosen?.let(save)
            },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save reminder choices")
        }
        TextButton(openNotificationSettings, Modifier.heightIn(min = 48.dp)) {
            Text("Open notification settings")
        }
    }
}
