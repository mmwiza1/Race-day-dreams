package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.baseline.AssessmentAnalyzer
import org.racedaydreams.domain.time.Duration

data class CompletedAssessmentInput(
    val distance: Int,
    val duration: Duration,
    val date: String,
    val time: String,
    val bestEffort: Boolean,
    val rpe: Double?,
    val notes: String,
)

private const val START = "Start time (24-hour, HH:MM)"
private const val ELAPSED = "Total time (MM:SS or H:MM:SS)"
private const val EFFORT = "Effort 0–10 (optional)"
private const val RANGE = "Enter an effort from 0 to 10, or leave it empty."

@Composable
fun SharedAssessmentScreen(
    state: CoachUiState,
    defaultDate: String,
    defaultTime: String,
    save: (CompletedAssessmentInput, saved: () -> Unit) -> Unit,
    onDone: () -> Unit,
    saveError: String? = null,
) {
    val recommendation = remember(state.baseline) { AssessmentAnalyzer.recommend(state.baseline) }
    val draft = rememberTypedDraft("assessment")
    var distance by rememberSaveable { mutableIntStateOf(recommendation.distanceKm()) }
    var bestEffort by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf(defaultDate) }
    var startTime by rememberSaveable { mutableStateOf(defaultTime) }
    var time by draft.text("time")
    var rpe by draft.text("effort")
    var notes by draft.text("notes")
    val form = rememberFormState()
    CoachForm(form) {
        CoachPage {
            CoachHeading("Optional baseline assessment")
            TypedDraftNotice(draft)
            recommendation.reasons().forEach { Text(it) }
            Text(
                "Choose a distance and effort that fit your experience. You may stop, shorten it, or skip it. This screen records an assessment you have already completed; it does not record GPS."
            )
            Text("Assessment distance", style = MaterialTheme.typography.titleMedium)
            (1..5).forEach { value ->
                // One selectable row announced as a single radio button.
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = distance == value,
                            role = androidx.compose.ui.semantics.Role.RadioButton,
                            onClick = { distance = value },
                        ),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = distance == value, onClick = null)
                    Text("${value}K", style = MaterialTheme.typography.bodyLarge)
                }
            }
            CheckRow("Best effort (optional; controlled effort is the default)", bestEffort) {
                bestEffort = it
            }
            Text(
                if (bestEffort)
                    "Avoid an unnecessary maximal effort when new or returning to running. One result is not proof of longer-distance endurance."
                else
                    "Controlled assessment: use a sustainable effort. The entered pace will not automatically become your easy-running pace."
            )
            CoachDateField("Completed run date", date, { date = it })
            CoachTextInput(START, startTime, { startTime = it })
            CoachTextInput(ELAPSED, time, { time = it })
            CoachTextInput(EFFORT, rpe, { rpe = it }, decimal = true)
            CoachTextInput("Context or notes (optional)", notes, { notes = it }, lines = 2)
            FormMessage(form.message ?: saveError)
            Button(
                onClick = {
                    form.submit("Check the values.") {
                        val duration = inField(ELAPSED) { PaceCalculator.parseTime(time) }
                        val effort = optionalNumberIn(EFFORT, rpe, RANGE)
                        if (effort != null && effort !in 0.0..10.0)
                            throw FieldProblem(EFFORT, RANGE)
                        dateIn("Completed run date", date)
                        save(
                            CompletedAssessmentInput(
                                distance,
                                duration,
                                date.trim(),
                                startTime.trim(),
                                bestEffort,
                                effort,
                                notes,
                            ),
                            draft::clear,
                        )
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Save completed assessment")
            }
            Text(
                "Splits, heart rate, cadence and elevation are never guessed. A detailed imported recording can add them."
            )
            Text(
                "If you experience chest pain, fainting, severe difficulty breathing or serious injury symptoms, stop exercise and seek appropriate medical advice."
            )
            TextButton(onDone) { Text("Skip assessment") }
        }
    }
}
