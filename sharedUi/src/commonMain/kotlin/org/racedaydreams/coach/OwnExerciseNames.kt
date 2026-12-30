package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.OwnExerciseNames
import org.racedaydreams.domain.strength.StrengthExercise

/** 0.41: what else the exercise is called, and the athlete's own names to find it by. */
@Composable
internal fun OwnExerciseNamesPanel(
    state: CoachUiState,
    exercise: StrengthExercise,
    add: (String) -> Unit,
    remove: (String) -> Unit,
) {
    val id = exercise.id()
    val own = state.exerciseNames[id].orEmpty()
    var name by rememberSaveable(id) { mutableStateOf("") }
    var open by rememberSaveable(id) { mutableStateOf(false) }
    var problem by remember(id) { mutableStateOf<String?>(null) }
    Panel {
        Text("Other names", style = MaterialTheme.typography.titleMedium)
        ExerciseCatalog.otherNames(id)
            .takeIf { it.isNotEmpty() }
            ?.let { Text("Also called: ${it.joinToString(", ")}") }
        own.forEach { mine ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mine, Modifier.weight(1f))
                TextButton(
                    onClick = { remove(mine) },
                    enabled = !state.busy,
                    modifier =
                        Modifier.heightIn(min = CoachSpace.Touch).semantics {
                            contentDescription = "Remove your name $mine"
                        },
                ) {
                    Text("Remove")
                }
            }
        }
        if (!open)
            TextButton(
                onClick = { open = true },
                modifier = Modifier.heightIn(min = CoachSpace.Touch).testTag("add-exercise-name"),
            ) {
                Text("Add your own name")
            }
        else {
            CoachTextInput(
                "Your name for it",
                name,
                {
                    name = it
                    problem = null
                },
                supporting = "Search finds it by this name. Your history stays together.",
                error = problem,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                OutlinedButton(
                    onClick = {
                        problem =
                            OwnExerciseNames.problem(
                                state.exercises,
                                exercise,
                                name,
                                state.exerciseNames,
                            )
                        if (problem == null) {
                            add(name)
                            name = ""
                            open = false
                        }
                    },
                    enabled = !state.busy,
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Add name")
                }
                TextButton(
                    onClick = {
                        open = false
                        name = ""
                        problem = null
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}
