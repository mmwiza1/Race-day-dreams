package org.racedaydreams.coach.navigation

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import org.racedaydreams.coach.*
import org.racedaydreams.coach.strength.*

/** Feature-owned destinations retain the existing flat routes and back stack. */
fun NavGraphBuilder.strengthGraph(
    readState: () -> CoachUiState,
    model: CoachViewModel,
    nav: NavHostController,
    gymModel: () -> GymNowViewModel = {
        error("A gym session owner is required for this destination.")
    },
    programmeModel: () -> StrengthProgrammeViewModel = {
        error("A programme authoring owner is required.")
    },
    boulderingModel: (() -> org.racedaydreams.coach.climbing.BoulderingViewModel)? = null,
) {
    composable("gym-programme-builder") {
        StrengthProgrammeBuilderScreen(
            programmeModel(),
            onTemplates = { nav.navigate("gym-programme-templates") },
            onCreateCustom = { nav.navigate("strength-custom-exercise") },
            onBack = { nav.popBackStack() },
            onActivated = {
                model.refresh()
                if (!nav.popBackStack("gym", false)) nav.navigate("gym") { launchSingleTop = true }
            },
        )
    }
    composable("gym-programme-templates") {
        val generationModel: StrengthGenerationViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        StrengthGenerationScreen(
            generationModel,
            onBack = { nav.popBackStack() },
            onActivated = {
                model.refresh()
                programmeModel().reload()
                if (!nav.popBackStack("gym", false)) nav.navigate("gym") { launchSingleTop = true }
            },
            buildOwn = {
                if (!nav.popBackStack("gym-programme-builder", false))
                    nav.navigate("gym-programme-builder")
            },
        )
    }
    composable("gym-programme-change") {
        val generation: StrengthGenerationViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        StrengthGenerationScreen(
            generation,
            onBack = { nav.popBackStack() },
            onActivated = {
                model.refresh()
                programmeModel().reload()
                if (!nav.popBackStack("gym", false)) nav.navigate("gym") { launchSingleTop = true }
            },
            changeFuture = true,
        )
    }
    composable("gym-programme-weeks") {
        val generation: StrengthGenerationViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        StrengthGenerationScreen(
            generation,
            onBack = { nav.popBackStack() },
            onActivated = {
                model.refresh()
                programmeModel().reload()
                if (!nav.popBackStack("gym", false)) nav.navigate("gym") { launchSingleTop = true }
            },
            differentWeeks = true,
        )
    }
    composable("strength/recovery") {
        val recovery: TrainingRecoveryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
        TrainingRecoveryScreen(recovery, onBack = { nav.popBackStack() }) {
            nav.navigate("gym-programme-review/${Uri.encode(it)}")
        }
    }
    composable("gym-programme-review/{draftId}") { destination ->
        val generation: StrengthGenerationViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        StrengthGenerationScreen(
            generation,
            onBack = { nav.popBackStack() },
            onActivated = {
                model.refresh()
                programmeModel().reload()
                if (!nav.popBackStack("gym", false)) nav.navigate("gym") { launchSingleTop = true }
            },
            initialDraftId = destination.arguments?.getString("draftId"),
        )
    }
    composable("strength-custom-exercise") {
        CustomStrengthExerciseScreen(programmeModel(), onBack = { nav.popBackStack() }) {
            model.refresh()
            nav.popBackStack()
        }
    }
    composable("gym-now") {
        // System and app-bar Back leave the overview with the same refresh as the screen's own
        // Back (C-03). GymNowScreen's sub-section handler is registered later, so it wins first.
        androidx.activity.compose.BackHandler {
            model.refresh()
            nav.popBackStack()
        }
        GymNowScreen(
            gymModel(),
            onWorkout = { nav.navigate("gym-workout") { launchSingleTop = true } },
            onBuild = { nav.navigate("gym-workout-builder") },
            onBack = {
                model.refresh()
                nav.popBackStack()
            },
            openLibrary = { nav.navigate("exercises") },
            recoveryCaution = readState().recoverySignals?.askHowTheyFeel == true,
        )
    }

    composable("gym-workout") {
        GymWorkoutScreen(
            gymModel(),
            { nav.navigate(exerciseGuideRoute(it)) },
            { nav.navigate("routine/$it") },
        ) {
            model.refresh()
            if (!nav.popBackStack("gym-now", false)) nav.navigate("gym-now")
        }
    }

    composable("gym-workout-builder") {
        GymWorkoutBuilderScreen(
            gymModel(),
            onWorkout = { nav.navigate("gym-workout") },
            onBack = { nav.popBackStack() },
        )
    }

    composable(
        "strength?date={date}",
        arguments =
            listOf(
                navArgument("date") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
    ) { destination ->
        val date = destination.arguments?.getString("date")
        if (date != null) StrengthScreen(readState(), model, date, onLeave = { nav.popBackStack() })
        else {
            val state = readState()
            StrengthDashboard(
                state,
                boulderingModel?.invoke(),
                org.racedaydreams.coach.rememberUnfinishedWork(model::unfinishedWork, state),
            ) {
                nav.navigate(it)
            }
        }
    }

    boulderingModel?.let { owner -> boulderingGraph(nav) { owner().coordinator } }

    composable("strength/log") {
        StrengthScreen(readState(), model, onLeave = { nav.popBackStack() })
    }

    composable("strength/analytics") {
        StrengthAnalyticsScreen(
            readState().strengthSessions,
            onBack = { nav.popBackStack() },
            massUnit = readState().massUnit,
        )
    }

    composable("strength/pbs") {
        StrengthRecordsScreen(
            readState().strengthSessions,
            readState().massUnit,
            readState().historicalStrength.size,
            onHistory = { nav.navigate("strength/pbs/history") },
            onWorkout = { nav.navigate("strength/source/${Uri.encode(it)}") },
            onBack = { nav.popBackStack() },
        )
    }
    composable("strength/goals") {
        SharedStrengthGoals(
            readState(),
            goalPresentation,
            openGoal = { nav.navigate("strength/goal/${Uri.encode(it)}") },
            addGoal = { nav.navigate("strength/goal-form") },
        )
    }
    composable("strength/goal/{id}") { d ->
        val id = d.arguments?.getString("id").orEmpty()
        SharedStrengthGoalDetail(
            readState(),
            id,
            goalPresentation,
            model.strengthGoals,
            edit = { nav.navigate("strength/goal-form?id=${Uri.encode(id)}") },
            replace = { nav.navigate("strength/goal-form?replaces=${Uri.encode(id)}") },
            openExercise = { nav.navigate(exerciseProgressRoute(it)) },
            openWorkout = { nav.navigate("strength/source/${Uri.encode(it)}") },
            close = { nav.popBackStack() },
        )
    }
    composable(
        "strength/goal-form?id={id}&replaces={replaces}",
        arguments =
            listOf("id", "replaces").map {
                navArgument(it) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            },
    ) { d ->
        SharedStrengthGoalForm(
            readState(),
            d.arguments?.getString("id"),
            d.arguments?.getString("replaces"),
            goalPresentation,
            model.strengthGoals,
        ) {
            nav.popBackStack()
        }
    }
    composable("strength/pbs/history") { StrengthScreen(readState(), model, section = "pbs") }

    composable("strength/source/{id}") { d ->
        StrengthScreen(
            readState(),
            model,
            section = "history",
            sourceId = d.arguments?.getString("id"),
            onLeave = { nav.popBackStack() },
            openExercise = { nav.navigate(exerciseProgressRoute(it)) },
        )
    }

    composable("gym") {
        GymProgrammeScreen(
            readState(),
            create = { nav.navigate("gym-programme-templates") },
            author = { nav.navigate("gym-programme-builder") },
            change = { nav.navigate("gym-programme-change") },
            differentWeeks = { nav.navigate("gym-programme-weeks") },
        ) {
            nav.navigate("gym/session/${Uri.encode(it)}")
        }
    }

    composable("gym/session/{id}") { destination ->
        val state = readState()
        when (val open = state.strengthDestination(destination.arguments?.getString("id"))) {
            is StrengthDestination.Planned ->
                GymSessionScreen(
                    state,
                    model,
                    open.id,
                    log = { nav.navigate("strength?date=$it") },
                    start = { nav.navigate("gym-now") },
                    leave = { nav.popBackStack() },
                )
            is StrengthDestination.Recorded ->
                StrengthScreen(
                    state,
                    model,
                    section = "history",
                    sourceId = open.id,
                    onLeave = { nav.popBackStack() },
                    openExercise = { nav.navigate(exerciseProgressRoute(it)) },
                )
            StrengthDestination.Missing ->
                if (!state.loading)
                    StrengthSessionMissing(
                        programme = { nav.navigate("gym") },
                        history = { nav.navigate("history?kind=STRENGTH") },
                    )
        }
    }

    composable("exercises") {
        val authoring by programmeModel().state.collectAsStateWithLifecycle()
        ExerciseBrowser(
            readState(),
            model,
            createClassifiedCustom = { nav.navigate("strength-custom-exercise") },
            customMetadata = authoring.customExercises,
        ) {
            nav.navigate("exercise/${Uri.encode(it)}")
        }
    }

    // 0.25 Part 8F.4: "?section=Progress" opens the exercise's performance history.
    composable(
        "exercise/{id}?section={section}",
        arguments =
            listOf(
                navArgument("section") {
                    type = NavType.StringType
                    defaultValue = "Overview"
                }
            ),
    ) { destination ->
        val authoring by programmeModel().state.collectAsStateWithLifecycle()
        val id = destination.arguments?.getString("id")
        ExerciseDetail(
            readState(),
            model,
            id,
            customMetadata = authoring.customExercises[id],
            section = destination.arguments?.getString("section") ?: "Overview",
            openExercise = { nav.navigate("exercise/${Uri.encode(it)}") },
        ) {
            nav.navigate("strength/source/${Uri.encode(it)}")
        }
    }
}

private val goalPresentation =
    GoalPresentation(AndroidCoachCalendarDates, { java.time.Instant.now() }, ::shortDate)
