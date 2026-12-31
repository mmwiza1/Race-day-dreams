package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.racedaydreams.coach.*
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.health.HealthMeasure
import org.racedaydreams.domain.time.LocalZone

@Composable
private fun rememberActions(
    session: AppleCoachSession<Unit>,
    failed: (String?) -> Unit,
): HealthScreenActions {
    val scope = rememberCoroutineScope()
    val signals = session.healthSignals
    val export by signals.export.state.collectAsState()
    val gym by signals.gym.state.collectAsState()
    LaunchedEffect(signals) {
        signals.gym.refresh()
        signals.coordinator.refresh()
        signals.export.refresh()
    }
    fun ask(request: suspend () -> Unit) {
        scope.launch {
            failed(null)
            try {
                request()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed("Could not ask Apple Health for access. Nothing was changed.")
            }
        }
    }
    return remember(signals, export, gym) {
        HealthScreenActions(
            provider = "Apple Health",
            hidesRefusal = true,
            measures = signals.coordinator.measures,
            connect = { chosen -> ask { signals.choose(chosen) } },
            manage = null,
            refresh = { signals.coordinator.sync() },
            readAgain = { signals.coordinator.sync(readAgain = true) },
            forgetTurnedOff = signals.coordinator::forgetTurnedOff,
            moment = ::appleMoment,
            zone = LocalZone.SYSTEM,
            gym =
                GymImportActions(
                    gym,
                    turnOn = { ask { signals.chooseGym() } },
                    turnOff = signals.gym::turnOff,
                    sync = signals.gym::sync,
                    answer = signals.gym::answer,
                ),
            export =
                HealthExportActions(
                    export,
                    { kinds -> ask { signals.chooseExport(kinds) } },
                    signals.export::removeAll,
                ),
        )
    }
}

@Composable
internal fun AppleHealthOverview(
    session: AppleCoachSession<Unit>,
    state: CoachUiState,
    openMeasure: (HealthMeasure) -> Unit,
    openWeight: () -> Unit,
) {
    val signals by session.healthSignals.coordinator.state.collectAsState()
    var failure by remember { mutableStateOf<String?>(null) }
    val actions = rememberActions(session) { failure = it }
    Column {
        failure?.let { Text(it) }
        SharedHealthOverview(
            state,
            appleHomePresentation(state),
            signals,
            actions,
            openMeasure,
            openWeight,
        )
    }
}

@Composable
internal fun AppleHealthMeasure(
    session: AppleCoachSession<Unit>,
    state: CoachUiState,
    measure: HealthMeasure,
) {
    val signals by session.healthSignals.coordinator.state.collectAsState()
    SharedHealthMeasureScreen(
        measure,
        state,
        appleHomePresentation(state),
        signals,
        rememberActions(session) {},
    )
}
