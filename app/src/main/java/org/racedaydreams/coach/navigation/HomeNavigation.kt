package org.racedaydreams.coach.navigation

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import org.racedaydreams.coach.*

/** Feature-owned destinations retain the existing flat routes and back stack. */
fun NavGraphBuilder.homeGraph(
    readState: () -> CoachUiState,
    model: CoachViewModel,
    nav: NavHostController,
) {
    composable("welcome") {
        StartingPath(model) {
            nav.navigate(it) {
                // UX26-034: Back from the first setup step returns to the choice, not out of
                // the app. Finishing a choice that needs no setup still leaves Home alone.
                if (it != "baseline") popUpTo(nav.graph.id) { inclusive = true }
            }
        }
    }

    composable("routines") { RoutineLibrary { nav.navigate("routine/$it") } }

    composable("routine/{id}?related={related}") { d ->
        RoutineScreen(d.arguments?.getString("id"), d.arguments?.getString("related")) {
            nav.popBackStack()
        }
    }

    composable("weekly") { WeeklyReviewScreen(readState(), model, { nav.navigate("goals") }) }

    composable("check-in") {
        SharedCheckIn(readState(), AndroidCoachCalendarDates, model.checkIns) {
            nav.navigate("weekly")
        }
    }

    composable("home") {
        val state = readState()
        val unfinished = rememberUnfinishedWork(model::unfinishedWork, state)
        HomeScreen(
            state,
            { nav.navigate("weekly") },
            { nav.navigate("baseline") },
            { nav.navigate("assessment") },
            { nav.navigate("history") },
            { nav.navigate("plan") },
            { nav.navigate("workout/${Uri.encode(it)}") },
            record = { nav.navigate("run-now") },
            quick = { nav.navigate(it) },
            race = { nav.navigate("race") },
            unfinished = unfinished,
            acknowledgeFeasibility = model.settings::acknowledgeFeasibility,
            keepNote = { model.checkIns.keepAsPlanned(it) },
            chooseNote = { model.checkIns.acceptAdvice(it.session.id, it.option) },
        )
    }
}
