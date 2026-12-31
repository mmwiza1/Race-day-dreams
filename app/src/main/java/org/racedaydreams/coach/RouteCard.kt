package org.racedaydreams.coach

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import org.racedaydreams.coach.activity.*
import org.racedaydreams.coach.journeys.*
import org.racedaydreams.data.AndroidDataLifecycle
import org.racedaydreams.data.RecordingStore
import org.racedaydreams.data.SupportStore
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SplitAnalysis
import org.racedaydreams.domain.presentation.DreamRouteProgress
import org.racedaydreams.domain.support.DreamRoutes

private class LoadedRun(val run: PreparedRunAnalysis, val dream: DreamRoutes.Assignment?)

/** Reads what the phone kept about a run, off the main thread, for the shared analysis cards. */
@Composable
fun RecordedRunAnalysis(
    activity: ActivityRecord,
    splits: SplitAnalysis?,
    splitMiles: Boolean,
    onSplitMiles: (Boolean) -> Unit,
    imperial: Boolean,
    /** False after a distance correction, which removes the GPS samples (UX26-002). */
    gpsDistanceStands: Boolean,
    journeys: Journeys,
    look: JourneyLook,
    openJourney: (String) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    // One published snapshot, so that no card appears before the evidence behind it was read.
    val loaded by
        produceState<LoadedRun?>(null, activity, imperial, gpsDistanceStands) {
            value =
                withContext(Dispatchers.IO) {
                    val store = RecordingStore(context)
                    val recorded = activity.source().provider() in listOf("rdd", "gpx")
                    val id = activity.source().recordId()
                    val points = if (recorded) store.points(id) else emptyList()
                    val metres = activity.distanceMetres() ?: 0.0
                    LoadedRun(
                        PreparedRunAnalysis(
                            activity,
                            points,
                            if (recorded)
                                store.pauses(id).map {
                                    RoutePause(it.start, it.duration, it.metres)
                                }
                            else emptyList(),
                            points.isEmpty() &&
                                recorded &&
                                AndroidDataLifecycle.of(context).removal(id) != null,
                            gpsDistanceStands,
                            imperial,
                        ),
                        if (metres > 0)
                            SupportStore(context).dream(activity.id(), metres)?.let {
                                DreamRouteProgress.shown(it, metres)
                            }
                        else null,
                    )
                }
        }
    // Read again whenever the run changes, so that a correction shows here too.
    LaunchedEffect(journeys, activity) { journeys.reload() }
    val journeyState by journeys.state.collectAsState()
    val id = activity.id()
    SharedRunAnalysis(
        loaded?.run,
        splits,
        splitMiles,
        onSplitMiles,
        loaded?.dream?.let { dream ->
            { DreamRouteExperience(DreamRoutes.forId(dream.routeId()), dream) }
        },
        if (journeyState.has(id!!)) ({ JourneyRunCards(journeys, id, look, openJourney) }) else null,
    )
}
