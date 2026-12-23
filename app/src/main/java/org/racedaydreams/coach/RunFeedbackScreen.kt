package org.racedaydreams.coach

import androidx.compose.runtime.Composable
import org.racedaydreams.coach.activity.SharedRunPlanFeedback
import org.racedaydreams.domain.activity.ActivityRecord

@Composable
fun RunFeedbackSection(state: CoachUiState, model: CoachViewModel, activity: ActivityRecord) =
    SharedRunPlanFeedback(
        state,
        activity,
        java.time.LocalDate.now(),
        ::friendlyDate,
        { formatDistance(it, state) },
        { proposal, option -> model.runningPlan.decide(proposal, option) },
        { run, version, workout -> model.runningEvidence.linkRun(run, version, workout) },
    )
