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

private const val EVENING = "Evening time"
private const val QUIET_START = "Quiet hours begin"
private const val QUIET_END = "Quiet hours end"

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
    val form = rememberFormState()
    CoachForm(form) {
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
            CoachTextInput(
                EVENING,
                time,
                { time = it },
                supporting = "24-hour time on this phone, for example 19:30",
            )
            CheckRow("Respect quiet hours", quiet) { quiet = it }
            if (quiet) {
                CoachTextInput(
                    QUIET_START,
                    start,
                    { start = it },
                    supporting = "For example, 22:00",
                )
                CoachTextInput(QUIET_END, end, { end = it }, supporting = "For example, 07:00")
            }
            if (state.plannedWorkouts.isEmpty())
                Text(
                    "There are no scheduled runs yet. These settings will apply when there are; turning reminders on does not create a training plan."
                )
            Text(
                "Preparation messages use general advice about normal food, hydration, sleep and kit. They do not prescribe fluid volumes, supplements or universal carb-loading rules."
            )
            FormMessage(form.message ?: notice)
            Button(
                onClick = {
                    form.submit("Check the times.") {
                        clockIn(EVENING, time)
                        if (quiet) {
                            clockIn(QUIET_START, start)
                            clockIn(QUIET_END, end)
                        }
                        save(
                            reminderChoice(
                                ReminderSettings.Mode.valueOf(mode),
                                time,
                                if (quiet) start to end else null,
                                zoneId,
                            )
                                ?: throw FieldProblem(
                                    QUIET_END,
                                    "Quiet hours must start and end at different times.",
                                )
                        )
                    }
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
}
