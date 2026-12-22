package org.racedaydreams.coach.navigation

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import java.time.Instant
import java.time.LocalDate
import org.racedaydreams.coach.climbing.*
import org.racedaydreams.coach.friendlyDate

/** Bouldering pages inside the Strength section; no new tab. */
fun NavGraphBuilder.boulderingGraph(
    nav: NavHostController,
    model: () -> SharedBoulderingCoordinator,
) {
    composable("bouldering") {
        SharedBoulderingHome(
            model(),
            LocalDate.now(),
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            appBarBack = true,
            openSession = { nav.navigate("bouldering/session") },
            openDetail = { nav.navigate("bouldering/detail/${Uri.encode(it)}") },
            openHistory = { nav.navigate("bouldering/history") },
            openProjects = { nav.navigate("bouldering/projects") },
            openProject = { nav.navigate("bouldering/project/${Uri.encode(it)}") },
        )
    }
    composable("bouldering/projects") {
        SharedClimbingProjects(
            model(),
            onBack = { nav.popBackStack() },
            openProject = { nav.navigate("bouldering/project/${Uri.encode(it)}") },
            appBarBack = true,
        )
    }
    composable("bouldering/project/{id}") { entry ->
        SharedClimbingProject(
            model(),
            entry.arguments?.getString("id").orEmpty(),
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            openDetail = { nav.navigate("bouldering/detail/${Uri.encode(it)}") },
            appBarBack = true,
        )
    }
    composable("bouldering/session") {
        SharedBoulderingSession(
            model(),
            Instant::now,
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            appBarBack = true,
            openReview = { nav.navigate("bouldering/review") },
        )
    }
    composable("bouldering/review") {
        SharedBoulderingReview(
            model(),
            Instant::now,
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            appBarBack = true,
            onSaved = { id ->
                nav.navigate("bouldering/detail/${Uri.encode(id)}") {
                    popUpTo("bouldering") { inclusive = false }
                }
            },
        )
    }
    composable("bouldering/detail/{id}") { entry ->
        SharedBoulderingDetail(
            model(),
            entry.arguments?.getString("id").orEmpty(),
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            appBarBack = true,
            openCorrection = { nav.navigate("bouldering/session") },
        )
    }
    composable("bouldering/history") {
        SharedBoulderingHistory(
            model(),
            ::friendlyDate,
            onBack = { nav.popBackStack() },
            appBarBack = true,
            openDetail = { nav.navigate("bouldering/detail/${Uri.encode(it)}") },
        )
    }
}
