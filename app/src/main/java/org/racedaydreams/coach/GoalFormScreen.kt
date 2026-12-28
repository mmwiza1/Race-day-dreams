package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/** The shared goal steps with this app's saving. */
@Composable
internal fun GoalForm(state: CoachUiState, model: CoachViewModel, onCancel: () -> Unit) =
    SharedGoalSetup(
        state,
        AndroidCoachCalendarDates,
        changed = { model.saveDraft(it.encode()) },
        preview = { model.runningPlan.previewFeasibility(it) },
        save = { profile, failed ->
            // A HYROX programme starts from the race, added next.
            model.saveProfile(profile, createPlan = !profile.needsHyroxRace(), onFailed = failed)
        },
        leave = onCancel,
        discard = {
            // Leaving an edit already discards it; first-time answers are discarded only here.
            if (state.profile == null) model.cancelGoalEditing()
            onCancel()
        },
        updatesPlan = true,
        backHandler = { BackHandler(onBack = it) },
    )
