package org.racedaydreams.coach.activity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.LocalDate

private const val FINISH = "Finishing time (MM:SS or H:MM:SS)"

@Composable
fun SharedResultEditor(
    state: CoachUiState,
    today: LocalDate,
    describeActivity: (ActivityRecord) -> String,
    formatDistance: (Double) -> String,
    newId: () -> String,
    saveResult: (RecordedResult, saved: () -> Unit) -> Unit,
) {
    val draft = rememberTypedDraft("result")
    var code by draft.text("distance", PerformanceDistance.FIVE_K.code())
    var time by draft.text("time")
    var date by draft.text("date", today.toString())
    var event by draft.text("event")
    var note by draft.text("note")
    var official by draft.flag("official")
    var activityId by rememberSaveable { mutableStateOf<String?>(null) }
    var chooseActivity by rememberSaveable { mutableStateOf(false) }
    var activitySearch by rememberSaveable { mutableStateOf("") }
    val form = rememberFormState()
    CoachForm(form) {
        CoachCard {
            Text("Record a result", style = MaterialTheme.typography.titleLarge)
            TypedDraftNotice(draft)
            PerformanceDistance.CORE.forEach { distance ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                        code == distance.code(),
                        role = Role.RadioButton,
                    ) {
                        code = distance.code()
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(code == distance.code(), null)
                    Text(distance.label())
                }
            }
            CoachTextInput(FINISH, time, { time = it })
            CoachDateField("Result date", date, { date = it }, latest = today)
            CoachTextInput("Race or event name (optional)", event, { event = it })
            org.racedaydreams.coach.CheckRow("This is my official chip time", official) {
                official = it
            }
            Text(
                "Otherwise this is a manually entered result. Both are kept independently of GPS-recorded totals."
            )
            Text(
                activityId?.let {
                    "Linked activity: ${state.activities.firstOrNull { a -> a.id() == it }?.let(describeActivity) ?: it}"
                } ?: "No linked activity"
            )
            TextButton(onClick = { chooseActivity = !chooseActivity }) {
                Text(
                    if (chooseActivity) "Hide activity choices"
                    else "Choose optional linked activity"
                )
            }
            if (chooseActivity) {
                CoachTextInput(
                    "Find activity date (e.g. 19 October, optional)",
                    activitySearch,
                    { activitySearch = it },
                )
                TextButton(
                    onClick = {
                        activityId = null
                        chooseActivity = false
                    }
                ) {
                    Text("No linked activity")
                }
                val matches =
                    state.activities.filter {
                        activitySearch.isBlank() ||
                            describeActivity(it).contains(activitySearch.trim())
                    }
                matches.take(100).forEach { activity ->
                    TextButton(
                        onClick = {
                            activityId = activity.id()
                            chooseActivity = false
                        }
                    ) {
                        Text(
                            "${describeActivity(activity)} · ${activity.distanceMetres()?.let { formatDistance(it) } ?: "distance unavailable"}"
                        )
                    }
                }
                if (matches.size > 100)
                    Text(
                        "Only the most recent 100 matches are shown. Enter a date to find older activities. Linking an activity is optional."
                    )
                if (matches.isEmpty()) Text("No activities on that date.")
            }
            CoachTextInput("Result notes (optional)", note, { note = it }, lines = 2)
            FormMessage(form)
            Button(
                onClick = {
                    form.submit("Check the result date and finishing time.") {
                        val day = dateIn("Result date", date)
                        inField("Result date") {
                            require(day.toEpochDay() <= today.toEpochDay()) {
                                "A completed race result cannot be in the future."
                            }
                        }
                        val distance = PerformanceDistance.CORE.first { it.code() == code }
                        val result =
                            RecordedResult(
                                newId(),
                                distance,
                                inField(FINISH) { PaceCalculator.parseTime(time) },
                                day,
                                event.trim().takeIf { it.isNotEmpty() },
                                if (official) ResultSource.OFFICIAL_CHIP else ResultSource.MANUAL,
                                activityId,
                                note.trim().takeIf { it.isNotEmpty() },
                            )
                        saveResult(result, draft::clear)
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Save result")
            }
        }
    }
}
