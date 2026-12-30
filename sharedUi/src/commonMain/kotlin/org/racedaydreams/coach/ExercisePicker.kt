package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.strength.StrengthChipAction
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.StrengthExercise

/** Favourites and recent exercises first; excluded ones only when searched for. */
fun exerciseMatches(state: CoachUiState, query: String): List<StrengthExercise> =
    exerciseFindings(state, query).rows

private fun exerciseFindings(state: CoachUiState, query: String): ExerciseSearch.Found {
    val recent =
        state.strengthSessions
            .sortedByDescending { it.startedAt() }
            .flatMap { it.exercises().map { it.exercise().id() } }
            .distinct()
    val inUse = recent + state.exerciseChoices.filter { it.favourite() }.map { it.exerciseId() }
    return ExerciseSearch.find(
            ExerciseCatalog.selectable(state.exercises, inUse),
            query,
            state.exerciseChoices.filter { it.favourite() }.map { it.exerciseId() }.toSet(),
            recent,
            state.exerciseChoices.filter { it.archived() }.map { it.exerciseId() }.toSet(),
            state.exerciseNames,
        )
        .only { candidate ->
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
    if (menu)
        ExerciseChooserDialog(
            "Choose exercise",
            { query -> ExerciseFindings(exerciseFindings(state, query).only(eligible)) },
            state.exerciseExclusions.map { it.exerciseId() }.toSet(),
            { menu = false },
            key = listOf(state.exercises, state.exerciseNames),
        ) {
            menu = false
            onSelect(it.id())
        }
}

/** Muscle group and equipment, shown under an exercise's name wherever one is chosen. */
fun gymExerciseContext(exercise: StrengthExercise): String =
    org.racedaydreams.domain.strength.ExerciseCatalog.definition(exercise.id())?.let {
        "${it.category()} · ${it.equipment()}"
    } ?: "Custom exercise · ${exercise.measurement().name.lowercase().replace('_', ' ')}"
