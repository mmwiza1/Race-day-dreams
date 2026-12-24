package org.racedaydreams.coach

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.health.HealthExportKind
import org.racedaydreams.domain.health.HealthMeasure
import org.racedaydreams.health.HealthConnectGateway
import org.racedaydreams.health.signals.HealthConnectExportTarget
import org.racedaydreams.health.signals.HealthConnectSignalSource

private val moment = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.UK)

@Composable
private fun rememberHealthActions(model: CoachViewModel): HealthScreenActions {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(model.health.permissionContract()) {
            model.healthSignals.accessChanged()
        }
    var adding by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val writeLauncher =
        rememberLauncherForActivityResult(model.health.permissionContract()) {
            model.healthExport.choose(adding.map(HealthExportKind::valueOf).toSet())
        }
    val export by model.healthExport.state.collectAsStateWithLifecycle()
    LaunchedEffect(model) {
        model.healthSignals.refresh()
        model.healthExport.refresh()
    }
    return remember(model, launcher, writeLauncher, export) {
        HealthScreenActions(
            provider = "Health Connect",
            hidesRefusal = false,
            measures = model.healthSignals.measures,
            connect = { chosen ->
                val asked = chosen.mapNotNull(HealthConnectSignalSource::permission).toSet()
                // Older readings are a separate choice in the same system request.
                launcher.launch(
                    if (model.health.extendedHistoryAvailable())
                        asked + HealthConnectGateway.HISTORY_PERMISSION
                    else asked
                )
            },
            manage = {
                try {
                    context.startActivity(model.health.settingsIntent())
                } catch (_: ActivityNotFoundException) {
                    // Health Connect was removed since the screen opened; the next check says so.
                    model.healthSignals.refresh()
                }
            },
            refresh = { model.healthSignals.sync() },
            readAgain = { model.healthSignals.sync(readAgain = true) },
            forgetTurnedOff = model.healthSignals::forgetTurnedOff,
            moment = { it.atZone(ZoneId.systemDefault()).format(moment) },
            zone = androidZone,
            export =
                HealthExportActions(
                    export,
                    { kinds ->
                        if ((kinds - export.allowed).isEmpty()) model.healthExport.choose(kinds)
                        else {
                            adding = kinds.map { it.name }
                            writeLauncher.launch(HealthConnectExportTarget.permissions(kinds))
                        }
                    },
                    model.healthExport::removeAll,
                ),
        )
    }
}

@Composable
fun HealthOverviewScreen(
    state: CoachUiState,
    model: CoachViewModel,
    openMeasure: (HealthMeasure) -> Unit,
    openWeight: () -> Unit,
) {
    val signals by model.healthSignals.state.collectAsStateWithLifecycle()
    SharedHealthOverview(
        state,
        androidHomePresentation(state),
        signals,
        rememberHealthActions(model),
        openMeasure,
        openWeight,
    )
}

@Composable
fun HealthMeasureScreen(measure: HealthMeasure, state: CoachUiState, model: CoachViewModel) {
    val signals by model.healthSignals.state.collectAsStateWithLifecycle()
    SharedHealthMeasureScreen(
        measure,
        state,
        androidHomePresentation(state),
        signals,
        rememberHealthActions(model),
    )
}
