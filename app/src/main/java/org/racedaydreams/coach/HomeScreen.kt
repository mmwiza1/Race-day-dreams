package org.racedaydreams.coach

import android.net.Uri
import androidx.compose.runtime.Composable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Original Android formatting/navigation bindings; the actual Home UI is common. */
@Composable
internal fun HomeScreen(
    state: CoachUiState,
    weekly: () -> Unit,
    baseline: () -> Unit,
    assessment: () -> Unit,
    history: () -> Unit,
    plan: () -> Unit,
    workout: (String) -> Unit,
    record: () -> Unit = {},
    quick: (String) -> Unit = {},
    race: () -> Unit = {},
    unfinished: List<org.racedaydreams.domain.presentation.UnfinishedWork> = emptyList(),
    acknowledgeFeasibility: ((String) -> Unit)? = null,
    keepNote: ((String) -> Unit)? = null,
    chooseNote: ((org.racedaydreams.domain.recovery.HybridCoordination.Choice) -> Unit)? = null,
) =
    SharedHomeScreen(
        state,
        androidHomePresentation(state),
        {
            StrengthTodayScreen(
                state,
                quick,
                gymNow = { quick("gym-now") },
                unfinished = unfinished,
                keepNote = keepNote,
                chooseNote = chooseNote,
            )
        },
        weekly,
        baseline,
        assessment,
        history,
        plan,
        workout,
        record,
        quick,
        race,
        unfinished = unfinished,
        openUnfinished = { quick(unfinishedRoute(it)) },
        acknowledgeFeasibility = acknowledgeFeasibility,
        keepNote = keepNote,
        chooseNote = chooseNote,
    )

internal fun unfinishedRoute(
    kind: org.racedaydreams.domain.presentation.UnfinishedWork.Kind
): String =
    when (kind) {
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.RUN -> "record-run"
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.STRENGTH -> "gym-now"
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.BOULDERING -> "bouldering"
    }

internal fun androidHomePresentation(state: CoachUiState) =
    HomePresentation(
        LocalDate::now,
        { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.UK)) },
        ::friendlyDate,
        ::shortDate,
        ::workoutName,
        ::decimal,
        ::formatPaceSeconds,
        ::displayActivityDate,
        { formatDistance(it, state) },
        Uri::encode,
        { it.atZone(java.time.ZoneId.systemDefault()).toLocalDate() },
    )
