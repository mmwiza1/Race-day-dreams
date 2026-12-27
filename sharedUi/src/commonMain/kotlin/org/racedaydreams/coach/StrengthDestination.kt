package org.racedaydreams.coach

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.racedaydreams.domain.time.LocalDate

/**
 * Where a strength workout opens, whichever screen it is chosen on. Both platforms map these to
 * their own routes, so Plan, Calendar, Home, Strength, history and widgets cannot disagree (NAV-01,
 * NAV-04, NAV-05).
 */
sealed interface StrengthDestination {
    /** What was done. */
    data class Recorded(val id: String) : StrengthDestination

    /** A session of the current programme that has not been done yet. */
    data class Planned(val id: String, val date: LocalDate) : StrengthDestination

    /** Neither: deleted, or from a programme that has been replaced. */
    data object Missing : StrengthDestination
}

/** [id] is a recorded workout or a session of the current programme, as in a calendar entry. */
fun CoachUiState.strengthDestination(id: String?): StrengthDestination {
    if (id == null) return StrengthDestination.Missing
    if (strengthSessions.any { it.id() == id }) return StrengthDestination.Recorded(id)
    val date =
        if (authoredGymProgramme != null)
            authoredGymProgramme.workouts().firstOrNull { it.id() == id }?.date()
        else gymProgramme?.sessions()?.firstOrNull { it.id() == id }?.date()
    // A session that was done opens what was done, even from a link made before.
    programmeLinks(this)[id]?.let { done ->
        return StrengthDestination.Recorded(done)
    }
    return if (date == null) StrengthDestination.Missing else StrengthDestination.Planned(id, date)
}

/** Shown instead of an empty page when a session no longer exists, with a way on. */
@Composable
fun StrengthSessionMissing(programme: () -> Unit, history: () -> Unit) = CoachPage {
    CoachHeading("Session unavailable")
    Text(
        "This session is no longer in your programme. Anything you recorded is still in your history."
    )
    CoachButton("Open strength programme", programme)
    CoachButton("Open workout history", history)
}
