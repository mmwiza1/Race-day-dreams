package org.racedaydreams.coach

import androidx.compose.runtime.Composable
import java.time.LocalDate
import org.racedaydreams.coach.strength.SharedAuthoredProgrammeOverview
import org.racedaydreams.coach.strength.SharedAuthoredProgrammeWorkout
import org.racedaydreams.coach.strength.SharedNoProgramme
import org.racedaydreams.coach.strength.SharedSessionChanges
import org.racedaydreams.coach.strength.gymTargetDescription

/** The current strength programme, or the way to create one ([create]). */
@Composable
fun GymProgrammeScreen(
    state: CoachUiState,
    create: () -> Unit,
    author: (() -> Unit)? = null,
    change: (() -> Unit)? = null,
    differentWeeks: (() -> Unit)? = null,
    open: (String) -> Unit,
) {
    val programme = state.gymProgramme
    if (programme == null)
        SharedNoProgramme(state.olderGymVersions, ::friendlyDate, create, author)
    else
        SharedAuthoredProgrammeOverview(
            programme,
            open,
            ::friendlyDate,
            author,
            state.olderGymVersions,
            change,
            differentWeeks,
        )
}

/** One planned session: what it contains, starting it, logging it by hand and changing it. */
@Composable
fun GymSessionScreen(
    state: CoachUiState,
    model: CoachViewModel,
    id: String?,
    log: (String) -> Unit,
    start: (() -> Unit)? = null,
    leave: () -> Unit = {},
) {
    val programme = state.gymProgramme ?: return
    val today = LocalDate.now()
    SharedAuthoredProgrammeWorkout(
        programme,
        id,
        start,
        ::friendlyDate,
        ::gymTargetDescription,
    ) { workout ->
        SharedSessionChanges(
            state,
            model.strength,
            workout,
            today,
            ::friendlyDate,
            LocalDate::parse,
            log = { log(it.toString()) },
            skipped = leave,
        )
    }
}
