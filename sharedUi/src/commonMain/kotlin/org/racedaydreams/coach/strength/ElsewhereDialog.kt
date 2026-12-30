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

/** 0.41: one planned workout with other equipment today. The programme and the places stay. */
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
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var equipment by rememberSaveable { mutableStateOf(usual.map { it.name }) }
    val preview = state.elsewhere?.takeIf { it.sessionId == workout.id() }
    fun close() {
        model.closeElsewhere()
        dismiss()
    }
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Train somewhere else today") },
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
                        if (result.changes.isEmpty())
                            Text("Everything in this workout can be done here. Nothing changes.")
                        else {
                            if (result.kept > 0)
                                Text("${exerciseCount(result.kept)} stay as planned.")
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
                                "Weights and personal bests do not carry over between exercises. Finishing this still completes the planned workout."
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
