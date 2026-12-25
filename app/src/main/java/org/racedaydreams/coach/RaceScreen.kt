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
    raceId: String? = null,
    allRaces: (() -> Unit)? = null,
    hyrox: org.racedaydreams.coach.hyrox.HyroxActions =
        org.racedaydreams.coach.hyrox.HyroxActions(openExercise = openExercise),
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
        raceId = raceId,
        allRaces = allRaces,
        hyrox = hyrox,
    )

@Composable
fun RaceSeasonScreen(
    state: CoachUiState,
    model: CoachViewModel,
    openRaceDay: (String) -> Unit,
    setUpGoal: () -> Unit,
) =
    SharedRaceSeason(
        state,
        AndroidCoachCalendarDates,
        androidx.compose.runtime.remember(model) { RaceSeasonActions(model.runningPlan) },
        openRaceDay,
        setUpGoal,
    ) { label, value, change ->
        DateInput(label, value, change)
    }
