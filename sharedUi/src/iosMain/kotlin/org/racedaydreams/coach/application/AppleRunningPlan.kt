package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.LocalDate

@Composable
internal fun AppleRunningPlan(
    session: AppleCoachSession<*>,
    openWorkout: (String) -> Unit,
    openStrength: (String) -> Unit,
    openRaces: () -> Unit,
    createStrength: () -> Unit,
) {
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    var editing by rememberSaveable { mutableStateOf(false) }
    var routineId by rememberSaveable { mutableStateOf<String?>(null) }
    // Decided once for each starting choice, so closing the form keeps it closed.
    var resumeChecked by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.loading, state.startingPath) {
        val choice = state.startingPath ?: "none"
        if (!state.loading && resumeChecked != choice) {
            resumeChecked = choice
            if (state.goalSetupUnfinished() || state.goalSetupWaiting()) editing = true
        }
    }
    val routine = routineId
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
    if (routine != null) {
        CoachPage {
            CoachButton("Back to plan") { routineId = null }
            val definition = RunningRoutines.get(routine)
            CoachHeading(requireNotNull(definition.title()))
            definition.movements().orEmpty().forEach { move ->
                CoachCard {
                    Text(requireNotNull(move.title()))
                    Text(requireNotNull(move.dose()))
                    Text(requireNotNull(move.instructions()))
                }
            }
        }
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
        routine = { id, _ -> routineId = id },
        warmup = { _, _, open -> TextButton(onClick = open) { Text("View warm-up") } },
        mobility = {
            Text("Optional movement support", style = MaterialTheme.typography.titleMedium)
            RunningRoutines.all().forEach { item ->
                TextButton(onClick = { routineId = requireNotNull(item.id()) }) {
                    Text(requireNotNull(item.title()))
                }
            }
        },
        races = openRaces,
        createStrength = createStrength,
        strengthProgramme = createStrength,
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
