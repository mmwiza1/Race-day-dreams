package org.racedaydreams.coach.application

import androidx.compose.runtime.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.workouts.ImportedWorkout
import org.racedaydreams.domain.workouts.WorkoutMeasures

/** What the watch measured; read apart from the shared state because it can be long. */
@Composable
internal fun appleMeasures(session: AppleCoachSession<*>, id: String): WorkoutMeasures {
    val gym by session.healthSignals.gym.state.collectAsState()
    LaunchedEffect(id) { session.healthSignals.gym.refresh() }
    return gym.workout(id)?.measures ?: WorkoutMeasures.NONE
}

@Composable
internal fun AppleImportedWorkout(
    session: AppleCoachSession<*>,
    state: CoachUiState,
    item: ImportedWorkout,
    workout: StrengthSession,
    edit: () -> Unit,
) {
    val places by session.services.trainingPlaces.state.collectAsState()
    LaunchedEffect(item.id) { session.services.trainingPlaces.reload() }
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    ImportedWorkoutSection(
        state,
        item,
        workout,
        ImportedWorkoutActions(
            answer = session.healthSignals.gym::answer,
            saveEffort = { session.services.strength.saveStrength(it) },
            link = { id, planned -> session.services.strength.linkImported(id, planned) },
            addDetails = edit,
            date = AppleCalendarDates::label,
            distance = { distanceLabel(it, imperial) },
            places = places.places,
        ),
    )
}

@Composable
internal fun AppleImportQuestions(session: AppleCoachSession<*>) {
    val gym by session.healthSignals.gym.state.collectAsState()
    LaunchedEffect(session) { session.healthSignals.gym.refresh() }
    ImportedQuestions(gym, AppleCalendarDates::label, session.healthSignals.gym::answer)
}
