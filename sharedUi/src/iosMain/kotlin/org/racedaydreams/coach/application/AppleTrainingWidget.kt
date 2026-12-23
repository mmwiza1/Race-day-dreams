package org.racedaydreams.coach.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.widgets.TrainingWidget
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

interface AppleWidgetPublisher {
    /**
     * Called off the main thread. The publisher writes atomically and returns whether it succeeded.
     */
    fun publish(snapshot: String): Boolean
}

private var publisher: AppleWidgetPublisher? = null
private val requests = MutableStateFlow<Destination?>(null)
private val clockChanges = MutableStateFlow(0)

fun refreshAppleWidgetClock() {
    clockChanges.value++
}

fun installAppleWidgetPublisher(bridge: AppleWidgetPublisher) {
    publisher = bridge
}

/** Whether this build carries the widget extension and could open its shared container. */
internal fun appleWidgetInstalled(): Boolean = publisher != null

fun openAppleWidget(disciplineName: String?, activityId: String?) {
    val discipline = Discipline.entries.firstOrNull { it.name == disciplineName }
    requests.value =
        Destination(
            discipline,
            activityId?.takeIf { discipline != null && it.isNotBlank() && it.length <= 256 },
        )
}

internal fun attachAppleWidgets(
    runtime: IosAppRuntime<AppleCoachSession<Unit>>,
    shell: IosShell,
    nav: IosNavigationCoordinator,
    scope: CoroutineScope,
) {
    publisher?.let { writer ->
        scope.launch {
            runtime.state.collectLatest { sessionState ->
                val session =
                    (sessionState as? IosAppRuntime.State.Ready)?.session ?: return@collectLatest
                var last: CoachUiState? = null
                var lastDay: Long? = null
                var lastZone: String? = null
                combine(session.services.operations.state, clockChanges) { state, _ -> state }
                    .collect { state ->
                        if (state.loading) return@collect
                        val zone = TimeZone.currentSystemDefault()
                        val today = TrainingWidget.today(zone)
                        if (
                            lastDay == today &&
                                lastZone == zone.id &&
                                last?.let { WidgetSnapshot.sameEvidence(it, state) } == true
                        )
                            return@collect
                        val written =
                            withContext(Dispatchers.Default) {
                                try {
                                    val text = WidgetSnapshot.build(state, today, zone.id).encode()
                                    text.encodeToByteArray().size <= WidgetSnapshot.MAX_BYTES &&
                                        writer.publish(text)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    false
                                }
                            }
                        if (written) {
                            // Once per launch: later snapshots follow every training change.
                            if (last == null)
                                Diagnostics.record(
                                    DiagnosticSubsystem.WIDGETS,
                                    "snapshot_publish",
                                    DiagnosticOutcome.COMPLETED,
                                )
                            last = state
                            lastDay = today
                            lastZone = zone.id
                        } else {
                            Diagnostics.record(
                                DiagnosticSubsystem.WIDGETS,
                                "snapshot_publish",
                                DiagnosticOutcome.FAILED,
                                stage = "shared_container",
                            )
                        }
                    }
            }
        }
    }
    scope.launch {
        combine(requests, runtime.state, shell.changes) { request, session, _ ->
                request to session
            }
            .collectLatest { (request, sessionState) ->
                if (request == null) return@collectLatest
                val session =
                    (sessionState as? IosAppRuntime.State.Ready)?.session ?: return@collectLatest
                val state = session.services.operations.state.first { !it.loading }
                if (
                    !nav.canOpenReminder() ||
                        requests.value != request ||
                        runtime.state.value != sessionState
                )
                    return@collectLatest
                requests.value = null
                val target = TrainingWidget.resolve(state, request)
                when (target.discipline) {
                    Discipline.RUNNING -> {
                        val id = target.id
                        if (id != null) nav.openReminder(id, available = true)
                        else nav.select(IosTab.PLAN)
                    }
                    Discipline.STRENGTH -> {
                        nav.select(IosTab.STRENGTH)
                        val id = target.id
                        val date =
                            state.authoredGymProgramme
                                ?.workouts()
                                ?.firstOrNull { it.id() == id }
                                ?.date()
                                ?: state.gymProgramme
                                    ?.sessions()
                                    ?.firstOrNull { it.id() == id }
                                    ?.date()
                        if (date != null) {
                            nav.open(
                                IosContext.Tab(IosTab.STRENGTH),
                                IosRoute.Calendar(strengthDate = date.toString(), strengthId = id),
                            )
                        }
                    }
                    Discipline.CALENDAR -> nav.select(IosTab.CALENDAR)
                    Discipline.BOULDERING -> {
                        nav.select(IosTab.HOME)
                        nav.open(IosContext.Tab(IosTab.HOME), IosRoute.Bouldering)
                    }
                    Discipline.RACE -> {
                        nav.select(IosTab.HOME)
                        nav.open(IosContext.Tab(IosTab.HOME), IosRoute.Races)
                    }
                    null -> nav.select(IosTab.HOME)
                }
            }
    }
}
