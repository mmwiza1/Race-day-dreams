package org.racedaydreams.coach.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import org.racedaydreams.coach.*
import org.racedaydreams.domain.settings.PrimaryFocus

/** Feature-owned destinations retain the existing flat routes and back stack. */
fun NavGraphBuilder.runningGraph(
    readState: () -> CoachUiState,
    model: CoachViewModel,
    nav: NavHostController,
    runSnapshot: () -> String?,
    startSpontaneous: (String?) -> Unit,
    connect: (Boolean, Boolean) -> Unit,
    providerUpdate: () -> Unit,
    gymModel: () -> org.racedaydreams.coach.strength.GymNowViewModel,
) {
    composable("run-now") {
        RunNowScreen(
            readState(),
            model.preparation,
            { nav.navigate(exerciseGuideRoute(it)) },
            treadmill = {
                AndroidTreadmillEntry(model, null, null, startOpen = true) {
                    nav.openSavedActivity("run-now", it)
                }
            },
        ) { snapshot ->
            startSpontaneous(snapshot)
        }
    }

    composable("spontaneous-run") {
        RecordingScreen(
            model,
            customSnapshot = runSnapshot(),
            startWhenPermitted = true,
            onSaved = { nav.openSavedActivity("spontaneous-run", it) },
        )
    }

    composable("record-run") {
        RecordingScreen(model, onSaved = { nav.openSavedActivity("record-run", it) })
    }

    composable("execute/{version}/{workout}") { d ->
        RecordingScreen(
            model,
            d.arguments?.getString("version"),
            d.arguments?.getString("workout"),
            onSaved = { nav.openSavedActivity("execute/{version}/{workout}", it) },
        )
    }

    composable("race?id={id}") { d ->
        RaceScreen(
            readState(),
            { v, w, h -> nav.navigate("race-run/${Uri.encode(v)}/${Uri.encode(w)}/$h") },
            { nav.navigate("progress/pbs") },
            { r -> nav.navigate("routine/$r") },
            model.preparation,
            { nav.navigate(exerciseGuideRoute(it)) },
            d.arguments?.getString("id"),
            { nav.navigate("races") { launchSingleTop = true } },
            org.racedaydreams.coach.hyrox.HyroxActions(
                review = { workout, refused ->
                    gymModel().review(workout, refused) { nav.navigate("gym-workout-builder") }
                },
                save = { race, saved, failed -> model.runningPlan.saveRace(race, saved, failed) },
                openExercise = { nav.navigate(exerciseGuideRoute(it)) },
            ),
        )
    }

    composable("races") {
        RaceSeasonScreen(
            readState(),
            model,
            { nav.navigate("race?id=${Uri.encode(it)}") },
            { nav.navigate("goals") },
        )
    }

    composable("race-run/{version}/{workout}/{hilly}") { d ->
        RecordingScreen(
            model,
            d.arguments?.getString("version"),
            d.arguments?.getString("workout"),
            d.arguments?.getString("hilly") == "true",
            onSaved = { nav.openSavedActivity("race-run/{version}/{workout}/{hilly}", it) },
        )
    }

    composable("baseline") {
        BaselineScreen(
            readState(),
            model,
            readState().healthHistoryAvailable,
            connect,
            providerUpdate,
            onManual = { nav.navigate("manual") },
            onAssessment = { nav.navigate("assessment") },
            onContinue = {
                model.reviewBaseline {
                    nav.navigate(if (readState().profile == null) "goals" else "home") {
                        launchSingleTop = true
                    }
                }
            },
            onRestart = {
                model.restartSetup {
                    nav.navigate("welcome") { popUpTo(nav.graph.id) { inclusive = true } }
                }
            },
        )
    }

    composable("manual") { ManualBaselineScreen(readState(), model) { nav.popBackStack() } }

    composable("assessment") {
        AssessmentScreen(readState(), model) { nav.navigate("calendar") { launchSingleTop = true } }
    }

    composable("goals") {
        GoalForm(readState(), model) {
            // First-time setup keeps its answers on Back; editing a saved goal discards them.
            if (readState().profile == null) nav.navigate("baseline") { launchSingleTop = true }
            else {
                model.cancelGoalEditing()
                nav.navigate("home") { launchSingleTop = true }
            }
        }
    }

    composable("plan") {
        val state = readState()
        if (state.primaryFocus == PrimaryFocus.STRENGTH) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    GymProgrammeScreen(
                        state,
                        create = { nav.navigate("gym-programme-templates") },
                        author = { nav.navigate("gym-programme-builder") },
                        change = { nav.navigate("gym-programme-change") },
                        differentWeeks = { nav.navigate("gym-programme-weeks") },
                    ) {
                        nav.navigate("gym/session/${Uri.encode(it)}")
                    }
                }
                if (state.profile != null) {
                    TextButton(
                        onClick = { nav.navigate("running-plan") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("View running programme")
                    }
                }
            }
        } else RunningPlanDestination(readState, model, nav)
    }

    // An explicit secondary destination preserves Back to the athlete's Strength-first Plan.
    composable("running-plan") { RunningPlanDestination(readState, model, nav) }

    composable("workout/{id}") { destination ->
        PlannedWorkoutScreen(
            readState(),
            model,
            destination.arguments?.getString("id"),
            { nav.navigate("activity/${Uri.encode(it)}") },
            { v, w -> nav.navigate("execute/${Uri.encode(v)}/${Uri.encode(w)}") },
            { r, w -> nav.navigate("routine/$r?related=${Uri.encode(w?:"")}") },
            { nav.navigate(exerciseGuideRoute(it)) },
        )
    }

    composable("history?kind={kind}") { d ->
        WorkoutHistoryScreen(
            readState(),
            { nav.navigate("activity/${Uri.encode(it)}") },
            { nav.navigate("strength/source/${Uri.encode(it)}") },
            d.arguments?.getString("kind") ?: "ALL",
        ) {
            val gym by model.gymImport.state.collectAsStateWithLifecycle()
            LaunchedEffect(model) { model.gymImport.refresh() }
            org.racedaydreams.coach.health.ImportedQuestions(
                gym,
                ::friendlyDate,
                model.gymImport::answer,
            )
        }
    }

    composable("calendar") {
        ActivityCalendarScreen(
            readState(),
            model,
            { nav.navigate("workout/${Uri.encode(it)}") },
            // The session's own page shows what was done once it is recorded (NAV-01).
            { nav.navigate("gym/session/${Uri.encode(it)}") },
            activity = { nav.navigate("activity/${Uri.encode(it)}") },
            openStrengthRecord = { nav.navigate("strength/source/${Uri.encode(it)}") },
            climb = {
                nav.navigate(
                    it?.let { id -> "bouldering/detail/${Uri.encode(id)}" } ?: "bouldering"
                )
            },
            createStrength = { nav.navigate("gym-programme-templates") },
            openRaces = { nav.navigate("races") },
        )
    }

    composable("activity/{id}") { destination ->
        ActivityDetailScreen(readState(), model, destination.arguments?.getString("id")) {
            nav.navigate("journey/${Uri.encode(it)}")
        }
    }
}

@Composable
private fun RunningPlanDestination(
    readState: () -> CoachUiState,
    model: CoachViewModel,
    nav: NavHostController,
) {
    TrainingPlanScreen(
        readState(),
        model,
        { nav.navigate("workout/${Uri.encode(it)}") },
        { nav.navigate("goals") },
        { nav.navigate("gym/session/${Uri.encode(it)}") },
        { nav.navigate("routines") },
        { id, related ->
            nav.navigate("routine/${Uri.encode(id)}?related=${Uri.encode(related?:"")}")
        },
        { nav.navigate("races") },
        { nav.navigate("gym-programme-templates") },
        { nav.navigate("gym") },
        activity = { nav.navigate("activity/${Uri.encode(it)}") },
        climb = {
            nav.navigate(it?.let { id -> "bouldering/detail/${Uri.encode(id)}" } ?: "bouldering")
        },
    )
}
