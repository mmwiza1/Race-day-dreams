package org.racedaydreams.coach.activity

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.CoachForm
import org.racedaydreams.coach.CoachTextInput
import org.racedaydreams.coach.FieldProblem
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.coach.optionalNumberIn
import org.racedaydreams.coach.rememberFormState
import org.racedaydreams.domain.activity.ActivityRecord

private const val EFFORT = "Your effort, 0–10 (optional)"
private const val RANGE = "Enter an effort from 0 to 10, or leave it empty."

/** Edits athlete observations independently of recorded GPS and timing evidence. */
@Composable
fun SharedRunNotes(activity: ActivityRecord, busy: Boolean, onSave: (String, Double?) -> Unit) {
    var notes by
        rememberSaveable(activity.id(), activity.notes()) {
            mutableStateOf(activity.notes().orEmpty())
        }
    var effort by
        rememberSaveable(activity.id(), activity.rpe()) {
            mutableStateOf(activity.rpe()?.toString()?.removeSuffix(".0").orEmpty())
        }
    val form = rememberFormState(activity.id())

    CoachForm(form) { CoachTextInput(EFFORT, effort, { effort = it }, decimal = true) }
    CoachTextInput("Your notes", notes, { notes = it }, lines = 2)
    FormMessage(form)
    Button(
        onClick = {
            form.submit("Check your effort.") {
                val parsed = optionalNumberIn(EFFORT, effort, RANGE)
                if (parsed != null && parsed !in 0.0..10.0) throw FieldProblem(EFFORT, RANGE)
                onSave(notes, parsed)
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text("Save notes and effort")
    }
}
