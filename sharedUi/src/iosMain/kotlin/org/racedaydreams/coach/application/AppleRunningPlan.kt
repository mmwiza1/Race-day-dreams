package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import org.racedaydreams.coach.*
import org.racedaydreams.domain.*

@Composable
internal fun AppleRunningPlan(
    session: AppleCoachSession<*>,
    openWorkout: (String) -> Unit,
    openStrength: (String) -> Unit,
    openRaces: () -> Unit,
    createStrength: () -> Unit,
    routine: (String) -> Unit,
    routines: () -> Unit,
    activity: (String) -> Unit,
    climb: (String?) -> Unit,
) {
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    var editing by rememberSaveable { mutableStateOf(false) }
    // Decided once for each starting choice, so closing the form keeps it closed.
    var resumeChecked by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.loading, state.startingPath) {
        val choice = state.startingPath ?: "none"
        if (!state.loading && resumeChecked != choice) {
            resumeChecked = choice
            if (state.goalSetupUnfinished() || state.goalSetupWaiting()) editing = true
        }
    }
    if (editing) {
        val close = { editing = false }
        AppleGoalForm(
            session,
            state,
            addRace = {
                close()
                openRaces()
            },
            saved = close,
            leave = close,
        )
        return
    }
    SharedTrainingPlanScreen(
        state = state,
        dates = AppleCalendarDates,
        weekRangeLabel = {
            "${AppleCalendarDates.label(it)} – ${AppleCalendarDates.label(it.plusDays(6))}"
        },
        distanceLabel = { distanceLabel(it, imperial) },
        generate = {
            if (state.profile == null) editing = true
            else session.services.runningPlan.generatePlan()
        },
        decide = { proposal, choice -> session.services.runningPlan.decide(proposal, choice) },
        open = openWorkout,
        editGoal = { editing = true },
        strength = openStrength,
        routine = { id, _ -> routine(id) },
        warmup = { _, _, open -> TextButton(onClick = open) { Text("View warm-up") } },
        mobility = { MobilitySupportCard(routines) },
        races = openRaces,
        createStrength = createStrength,
        strengthProgramme = createStrength,
        activity = activity,
        climb = climb,
    )
}

/** The shared goal steps with this session's saving; used by Plan and by the Goals page. */
@Composable
internal fun AppleGoalForm(
    session: AppleCoachSession<*>,
    state: CoachUiState,
    addRace: () -> Unit,
    saved: () -> Unit,
    leave: () -> Unit,
) {
    val first = remember { state.profile == null }
    SharedGoalSetup(
        state,
        AppleCalendarDates,
        changed = { session.goalDraft.changed(it.encode()) },
        preview = { session.services.runningPlan.previewFeasibility(it) },
        save = { profile, failed ->
            session.goalDraft.save(profile, state.performanceEligible, failed) {
                when {
                    profile.needsHyroxRace() -> addRace()
                    else -> {
                        // As on Android, the first goal leads straight to its programme.
                        if (first) session.services.runningPlan.generatePlan()
                        saved()
                    }
                }
            }
        },
        leave = leave,
        discard = { session.goalDraft.discard(leave) },
    ) { label, value, change ->
        AppleDateField(label, "$label (YYYY-MM-DD)", value, change)
    }
}
