package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.strength.StrengthChipAction
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.StrengthExercise

/** Favourites and recent exercises first; excluded ones only when searched for. */
fun exerciseMatches(state: CoachUiState, query: String): List<StrengthExercise> {
    val recent =
        state.strengthSessions
            .sortedByDescending { it.startedAt() }
            .flatMap { it.exercises().map { it.exercise().id() } }
            .distinct()
    val inUse = recent + state.exerciseChoices.filter { it.favourite() }.map { it.exerciseId() }
    return ExerciseSearch.search(
            ExerciseCatalog.selectable(state.exercises, inUse),
            query,
            state.exerciseChoices.filter { it.favourite() }.map { it.exerciseId() }.toSet(),
            recent,
            state.exerciseChoices.filter { it.archived() }.map { it.exerciseId() }.toSet(),
        )
        .filter { candidate ->
            query.isNotBlank() ||
                state.exerciseExclusions.none { it.exerciseId() == candidate.id() }
        }
}

/** One button that opens the searchable exercise list, the same on Android and iPhone. */
@Composable
fun ExercisePicker(
    state: CoachUiState,
    selected: String,
    onSelect: (String) -> Unit,
    buttonLabel: String? = null,
    showExclusionNotice: Boolean = buttonLabel == null,
    modifier: Modifier = Modifier.fillMaxWidth(),
    chip: Boolean = false,
    eligible: (StrengthExercise) -> Boolean = { true },
) {
    var menu by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val label =
        buttonLabel
            ?: state.exercises.firstOrNull { it.id() == selected }?.name()
            ?: "Choose exercise"
    // A compact chip inside the exercise card; a full-width button elsewhere.
    if (chip) StrengthChipAction(label, Glyph.SWAP, { menu = true }, modifier = modifier)
    else
        OutlinedButton(onClick = { menu = true }, modifier = modifier.heightIn(min = 48.dp)) {
            Text(label)
        }
    if (showExclusionNotice && state.exerciseExclusions.any { it.exerciseId() == selected }) {
        Text(
            "Excluded from recommendations. Existing actuals remain editable; search to choose it explicitly.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    val keyboard = rememberHostDialogKeyboard()
    if (menu)
        AlertDialog(
            onDismissRequest = { menu = false },
            title = { HostDialogTitle("Choose exercise", keyboard) },
            text = {
                Column(Modifier.hostDialogKeyboard(keyboard)) {
                    CoachExerciseSearch(query, { query = it })
                    val rows = exerciseMatches(state, query).filter(eligible)
                    Text("${rows.size} matching exercises")
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(rows.size) { index ->
                            val exercise = rows[index]
                            TextButton(
                                onClick = {
                                    onSelect(exercise.id())
                                    menu = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Column {
                                    Text(exercise.name())
                                    Text(
                                        gymExerciseContext(exercise),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    if (
                                        state.exerciseExclusions.any {
                                            it.exerciseId() == exercise.id()
                                        }
                                    ) {
                                        Text(
                                            "Excluded from recommendations · explicit selection",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { menu = false }) { Text("Cancel") } },
        )
}

/** Muscle group and equipment, shown under an exercise's name wherever one is chosen. */
fun gymExerciseContext(exercise: StrengthExercise): String =
    org.racedaydreams.domain.strength.ExerciseCatalog.definition(exercise.id())?.let {
        "${it.category()} · ${it.equipment()}"
    } ?: "Custom exercise · ${exercise.measurement().name.lowercase().replace('_', ' ')}"
