package org.racedaydreams.coach.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import org.racedaydreams.coach.*
import org.racedaydreams.coach.widgets.WidgetSetup
import org.racedaydreams.widgets.PlacedWidgetScreen
import org.racedaydreams.widgets.StandardWidgetScreen
import org.racedaydreams.widgets.WidgetSettingsScreen

/** Feature-owned destinations retain the existing flat routes and back stack. */
fun NavGraphBuilder.settingsGraph(
    readState: () -> CoachUiState,
    model: CoachViewModel,
    nav: NavHostController,
    connect: (Boolean, Boolean) -> Unit,
    providerUpdate: () -> Unit,
    providerSettings: () -> Unit,
    exportBackup: () -> Unit,
    exportComplete: () -> Unit,
    restoreBackup: () -> Unit,
    requestReset: () -> Unit,
    requestWeightPermission: () -> Unit,
) {
    composable("settings/storage") {
        val storage: org.racedaydreams.coach.storage.StorageManagementViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        org.racedaydreams.coach.storage.StorageManagementScreen(storage) { nav.popBackStack() }
    }

    composable("settings") {
        SettingsScreen(
            readState(),
            model,
            readState().healthHistoryAvailable,
            connect,
            providerUpdate,
            providerSettings,
            { nav.navigate("goals") },
            { nav.navigate("baseline") },
            { nav.navigate("shoes") },
            exportBackup,
            restoreBackup,
            requestReset,
            requestWeightPermission,
            { nav.navigate("progress/health") },
            { nav.navigate("settings/storage") },
            { nav.navigate("settings/widgets") },
            { nav.navigate("exercises") },
            { nav.navigate("journeys") },
            exportComplete,
        )
    }

    composable("settings/widgets") {
        WidgetSettingsScreen(
            readState(),
            { nav.navigate("settings/widgets/standard") },
            { nav.navigate("settings/widgets/$it") },
            {
                val setups = readState().widgetSetups
                model.settings.widgetSetups(setups.copy(standard = WidgetSetup.STANDARD)) {}
            },
        )
    }

    composable("settings/widgets/standard") {
        StandardWidgetScreen(
            readState(),
            { setup ->
                val setups = readState().widgetSetups
                model.settings.widgetSetups(setups.copy(standard = setup)) { nav.popBackStack() }
            },
            { nav.popBackStack() },
        )
    }

    composable("settings/widgets/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.toIntOrNull()
        PlacedWidgetScreen(id ?: -1) { nav.popBackStack("settings/widgets", false) }
    }
}
