package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.StrengthProgramme
import org.racedaydreams.domain.strength.TrainingWeek

/** 0.41: one planned workout with other equipment or less time today. The programme and the places stay. */
@Composable
internal fun ElsewhereDialog(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    workout: StrengthProgramme.Workout,
    mayStart: Boolean,
    onWorkout: () -> Unit,
    dismiss: () -> Unit,
) {
    val usual = state.programme?.settings()?.on(workout.date().getDayOfWeek())?.equipment().orEmpty()
    var minutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var equipment by rememberSaveable { mutableStateOf(usual.map { it.name }) }
    val preview = state.elsewhere?.takeIf { it.sessionId == workout.id() }
    fun close() {
        model.closeElsewhere()
        dismiss()
    }
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Less time or another place") },
        text = {
            key(preview != null) {
                Column(
                    Modifier.testTag("elsewhere").verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    FormMessage(state.error)
                    if (preview == null) {
                        Text(
                            "Changes ${workout.definition().title()} for today only. Your programme and places stay as they are."
                        )
                        Text("Time today", style = MaterialTheme.typography.titleSmall)
                        MinutesChoice(
                            minutes,
                            !state.busy,
                            "As planned · about ${workout.estimatedMinutes()} min",
                            TrainingWeek.MINUTES,
                        ) {
                            minutes = it
                        }
                        Text("Place today", style = MaterialTheme.typography.titleSmall)
                        PlaceChoice(model.places, place, !state.busy, "Choose equipment") {
                            place = it?.id
                            if (it != null) equipment = it.equipment.map { item -> item.name }
                        }
                        ExpandableSection(
                            title = "Only this equipment today",
                            summary =
                                equipmentSummary(equipment.map(Equipment::valueOf).toSet()),
                            tag = "elsewhere-equipment",
                        ) {
                            EquipmentGroups(equipment, !state.busy) { equipment = it }
                        }
                    } else {
                        val result = preview.result
                        result.minutes?.let {
                            Text("About $it min", style = MaterialTheme.typography.titleMedium)
                        }
                        if (result.changes.isEmpty() && result.fewer.isEmpty())
                            Text("Everything in this workout can be done today. Nothing changes.")
                        else {
                            if (result.kept > 0)
                                Text("${exerciseCount(result.kept)} stay as planned.")
                            result.fewer.forEach { Text(it) }
                            result.changes.forEach { change ->
                                Column {
                                    Text(
                                        if (change.to == null) "${change.from} is left out"
                                        else "${change.from} → ${change.to}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(change.why, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                "${if (result.changes.any { it.to != null }) "Weights and personal bests do not carry over between exercises. " else ""}Finishing this still completes the planned workout."
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (preview == null)
                Button(
                    onClick = {
                        model.previewElsewhere(
                            workout.id()!!,
                            equipment.map(Equipment::valueOf).toSet(),
                            minutes,
                        )
                    },
                    enabled = !state.busy,
                ) {
                    Text("See today's workout")
                }
            else
                Button(
                    onClick = {
                        model.startPlanned(workout.id()!!, preview) {
                            dismiss()
                            onWorkout()
                        }
                    },
                    enabled = mayStart,
                ) {
                    Text("Start this workout")
                }
        },
        dismissButton = {
            TextButton(onClick = { if (preview != null) model.closeElsewhere() else close() }) {
                Text(if (preview != null) "Back" else "Cancel")
            }
        },
    )
}
