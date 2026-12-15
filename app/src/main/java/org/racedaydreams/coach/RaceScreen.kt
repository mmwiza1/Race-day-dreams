package org.racedaydreams.coach

import androidx.compose.runtime.Composable
import java.time.LocalDate

@Composable
fun RaceScreen(
    state: CoachUiState,
    start: (String, String, Boolean) -> Unit,
    results: () -> Unit,
    routine: (String) -> Unit,
    preparation: org.racedaydreams.coach.application.PreparationSettingsCoordinator? = null,
    openExercise: ((String) -> Unit)? = null,
) =
    SharedRaceDay(
        state,
        LocalDate.now(),
        ::friendlyDate,
        ::decimal,
        ::formatPaceSeconds,
        start,
        results,
        routine,
        checklist = { RaceWeekChecklist(it) },
        preparation = preparation,
        openExercise = openExercise,
    )
