package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.coach.journeys.LiveJourney
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.polish.CustomWorkout
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.recording.CustomRecordingExecution
import org.racedaydreams.recording.LocationAccessWatch
import org.racedaydreams.recording.PlannedRecordingExecution
import org.racedaydreams.recording.QuickRecordingExecution
import org.racedaydreams.recording.RecordingFinalisation
import platform.Foundation.NSUUID

/** Native command bindings for the existing active run panel and retained run recovery. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppleRecordingScreen(
    session: AppleCoachSession<*>,
    plannedId: String? = null,
    raceVersion: String? = null,
    hilly: Boolean = false,
    /** Reports whether a recording command (such as Finish & save) is running. */
    onBusyChanged: (Boolean) -> Unit = {},
    openSaved: (String) -> Unit,
) {
    val recorder = session.recording
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val status by recorder.status.collectAsState()
    val monitors by recorder.monitors.collectAsState()
    val heartRate by recorder.heartRate.collectAsState()
    var monitorId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(recorder) { onDispose { recorder.stopHeartRateScan() } }
    val cue by recorder.cue.collectAsState()
    val raceContext by recorder.raceContext.collectAsState()
    val workout by recorder.workout.collectAsState()
    val authorized by recorder.permission.collectAsState()
    val retained by recorder.recovery.collectAsState()
    val storageError by recorder.error.collectAsState()
    val scope = rememberCoroutineScope()
    var spokenCues by remember { mutableStateOf(false) }
    var showQuickTargets by remember { mutableStateOf(false) }
    var editorId by remember { mutableStateOf<String?>(null) }
    var editorSource by remember { mutableStateOf<CustomWorkout?>(null) }
    var favouriteRuns by remember { mutableStateOf<List<CustomWorkout>?>(null) }
    var moreFavourites by remember { mutableStateOf(false) }
    var previousRuns by remember { mutableStateOf<List<CustomWorkout>?>(null) }
    var quickDistance by remember { mutableStateOf("5") }
    var quickMinutes by remember { mutableStateOf("30") }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    // Finish & save belongs to the recording session (6D, H22-05): this screen only asks for it
    // and shows the result, so dismissing or recreating the screen cannot cancel the save.
    val finalisation by recorder.finalisation.state.collectAsState()
    val finishing = finalisation is RecordingFinalisation.State.Finishing
    LaunchedEffect(working, finishing) { onBusyChanged(working || finishing) }

    fun command(action: suspend () -> Unit) {
        if (working || finishing) return
        working = true
        error = null
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "Could not complete the recording action."
            } finally {
                working = false
            }
        }
    }

    fun saved(id: String) {
        session.services.operations.refresh()
        openSaved(id)
    }

    // The saved run opens once, from whichever recording screen is showing when the save ends.
    LaunchedEffect(finalisation) {
        val result = finalisation as? RecordingFinalisation.State.Saved ?: return@LaunchedEffect
        recorder.finalisation.acknowledge(result.activityId)
        saved(result.activityId)
    }

    fun finish(timeOnly: Boolean) {
        if (working || finishing) return
        error = null
        if (!recorder.requestFinish(timeOnly) && !timeOnly)
            error = org.racedaydreams.recording.SharedRecordingSessionCoordinator.NEEDS_GPS_MESSAGE
    }

    val live = status
    val recovery = retained
    if (live != null) {
        SharedActiveRunPanel(
            s = live,
            w = workout,
            hr = heartRate,
            cue = cue,
            race = raceContext,
            notice =
                if (finishing) "Saving your run…"
                else
                    error
                        ?: (finalisation as? RecordingFinalisation.State.Failed)?.message
                        ?: storageError
                        ?: LocationAccessWatch.LOST_NOTICE.takeIf { !authorized },
            imperial = imperial,
            send = { action ->
                when (action) {
                    "PAUSE" -> command { recorder.pause() }
                    "RESUME" -> command { recorder.resume() }
                    "FINISH" ->
                        if (recorder.canFinish()) finish(timeOnly = false)
                        else
                            error =
                                org.racedaydreams.recording.SharedRecordingSessionCoordinator
                                    .NEEDS_GPS_MESSAGE
                    "SAVE_TIME_ONLY" -> finish(timeOnly = true)
                    "DISCARD" -> command { recorder.discardActive() }
                    "COMPLETE_OPEN" -> command { recorder.changeWorkoutStep(skip = false) }
                    "SKIP_STEP" -> command { recorder.changeWorkoutStep(skip = true) }
                    else -> Unit
                }
            },
            formatTime = ::recordingTime,
            formatPace = { recordingTime((it * 1_000).toLong()) },
            formatDecimal = ::recordingDecimal,
            formatDistance = {
                if (imperial) "${recordingDecimal(it / 1_609.344)} mi"
                else "${recordingDecimal(it / 1_000)} km"
            },
            routeContent = {
                var route by remember { mutableStateOf<PreparedLiveRoute?>(null) }
                // The route tab alone prepares geometry. Copy on the recorder owner thread.
                LaunchedEffect(live.elapsedMillis() / 2_000) {
                    val points = recorder.routePoints()
                    route =
                        withContext(applicationIoDispatcher()) {
                            PreparedLiveRoute.fromPoints(points)
                        }
                }
                SharedLiveRecordedRoute(route, unavailable = false)
            },
            dreamContent = {
                val state by session.services.operations.state.collectAsState()
                LiveJourney(
                    session.services.journeys,
                    live.metres(),
                    rememberAppleJourneyLook(state),
                )
            },
        )
        return
    }

    CoachPage {
        CoachHeading("Record a run")
        val draft = editorId
        if (draft == null && recovery == null && plannedId == null && !working) {
            TextButton(
                onClick = {
                    editorSource = null
                    editorId = NSUUID().UUIDString
                }
            ) {
                Text("Create custom workout")
            }
        }
        if (draft != null && recovery == null) {
            if (!authorized) {
                Text(
                    "You can edit and save this workout now. Allow location access when you want to record it."
                )
                TextButton(onClick = { recorder.requestLocationPermission() }) {
                    Text("Allow location access")
                }
            }
            key(draft) {
                SharedRunningWorkoutEditor(
                    draft,
                    editorSource,
                    start =
                        if (authorized)
                            { workout ->
                                command {
                                    recorder.start(
                                        CustomRecordingExecution(workout, "custom"),
                                        imperial,
                                        spokenCues,
                                        monitorId,
                                    )
                                    editorId = null
                                }
                            }
                        else null,
                    save = { workout ->
                        command {
                            withContext(applicationIoDispatcher()) {
                                session.runningSupport.saveFavouriteRun(workout)
                            }
                            favouriteRuns = null
                            editorId = null
                        }
                    },
                    close = { if (!working) editorId = null },
                )
            }
        } else if (recovery != null) {
            CoachCard {
                Text("Interrupted recording")
                Text("Time recorded: ${recordingTime(recovery.elapsedMillis)}")
                Text("Active time: ${recordingTime(recovery.activeMillis)}")
                Text(
                    "${recovery.pointCount} saved GPS observations. Time after the last save is unavailable."
                )
                // PA26-005: as on Android, fewer than two GPS points is still recoverable as time
                // only (the shared finalisation already allows it for a recovered run).
                val timeOnly = recovery.pointCount < 2
                if (timeOnly)
                    Text(
                        "No usable GPS route was recorded. Saving keeps the time only; distance and pace stay unavailable."
                    )
                if (!working) {
                    CoachButton(if (timeOnly) "Save as time-only run" else "Save run so far") {
                        command { saved(recorder.saveInterrupted(recovery.session)) }
                    }
                }
                TextButton(onClick = { confirmDiscard = true }, enabled = !working) {
                    Text("Discard interrupted recording")
                }
            }
            if (confirmDiscard) {
                DestructiveConfirmation(
                    "Discard interrupted recording?",
                    "The saved details of this unfinished run will be removed.",
                    "Discard",
                    "Keep recording details",
                    {
                        confirmDiscard = false
                        command {
                            if (!recorder.discardInterrupted(recovery.session)) {
                                error = "The interrupted recording changed. Review it again."
                            }
                        }
                    },
                    { confirmDiscard = false },
                ) {
                    AlertDialog(
                        onDismissRequest = { confirmDiscard = false },
                        title = { Text("Discard interrupted recording?") },
                        text = {
                            Text("The saved details of this unfinished run will be removed.")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    confirmDiscard = false
                                    command {
                                        if (!recorder.discardInterrupted(recovery.session)) {
                                            error =
                                                "The interrupted recording changed. Review it again."
                                        }
                                    }
                                }
                            ) {
                                Text("Discard")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDiscard = false }) {
                                Text("Keep recording details")
                            }
                        },
                    )
                }
            }
        } else if (!working) {
            val plannedVersion = plannedId?.let { state.currentPlan?.id() }
            if (
                plannedId == null ||
                    (plannedVersion != null &&
                        (raceVersion == null || raceVersion == plannedVersion))
            ) {
                SharedTreadmillEntry(
                    state,
                    session.services.runningEvidence,
                    AppleCalendarDates,
                    { it.trim() },
                    plannedVersion,
                    plannedId,
                    openSaved,
                )
            }

            if (!authorized) {
                Text(
                    "Outdoor runs need location access. If you declined it, turn it on for this app in iPhone Settings. You can log an indoor treadmill run above without it."
                )
                CoachButton("Allow location access") { recorder.requestLocationPermission() }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = spokenCues, onCheckedChange = { spokenCues = it })
                    Text("Speak coaching cues")
                }
                TextButton(
                    onClick = {
                        monitorId = null
                        recorder.scanHeartRateMonitors()
                    }
                ) {
                    Text("Find a Bluetooth heart-rate monitor")
                }
                if (monitorId != null) {
                    TextButton(onClick = { monitorId = null }) { Text("Record without a monitor") }
                }
                monitors.forEach { (id, name) ->
                    TextButton(
                        onClick = {
                            monitorId = id
                            recorder.stopHeartRateScan()
                        }
                    ) {
                        Text(if (monitorId == id) "$name · selected" else name)
                    }
                }
            }
            if (plannedId == null) {
                TextButton(
                    onClick = {
                        if (previousRuns != null) previousRuns = null
                        else
                            command {
                                previousRuns =
                                    withContext(applicationIoDispatcher()) {
                                        session.runningSupport.previousStructuredRuns()
                                    }
                            }
                    }
                ) {
                    Text(
                        if (previousRuns == null) "Repeat previous workout"
                        else "Hide previous workouts"
                    )
                }
                previousRuns?.let { workouts ->
                    if (workouts.isEmpty()) Text("No saved structured runs to repeat yet.")
                    workouts.forEach { previous ->
                        TextButton(
                            enabled = authorized,
                            onClick = {
                                command {
                                    recorder.start(
                                        CustomRecordingExecution(previous),
                                        imperial,
                                        spokenCues,
                                        monitorId,
                                    )
                                }
                            },
                        ) {
                            Text("Repeat ${previous.title()} · ${previous.flattened().size} steps")
                        }
                    }
                }
                TextButton(
                    onClick = {
                        if (favouriteRuns != null) favouriteRuns = null
                        else
                            command {
                                val workouts =
                                    withContext(applicationIoDispatcher()) {
                                        session.runningSupport.favouriteRuns(limit = 21)
                                    }
                                favouriteRuns = workouts.take(20)
                                moreFavourites = workouts.size > 20
                            }
                    }
                ) {
                    Text(
                        if (favouriteRuns == null) "Favourite workouts"
                        else "Hide favourite workouts"
                    )
                }
                favouriteRuns?.let { workouts ->
                    if (workouts.isEmpty()) Text("No favourite running workouts saved.")
                    workouts.forEach { favourite ->
                        TextButton(
                            enabled = authorized,
                            onClick = {
                                command {
                                    recorder.start(
                                        CustomRecordingExecution(favourite),
                                        imperial,
                                        spokenCues,
                                        monitorId,
                                    )
                                }
                            },
                        ) {
                            Text("Start ${favourite.title()} · ${favourite.flattened().size} steps")
                        }
                        TextButton(
                            onClick = {
                                editorSource = favourite
                                editorId = favourite.id()
                            }
                        ) {
                            Text("Edit ${favourite.title()}")
                        }
                        TextButton(
                            onClick = {
                                command {
                                    val refreshed =
                                        withContext(applicationIoDispatcher()) {
                                            session.runningSupport.removeFavouriteRun(
                                                favourite.id()
                                            )
                                            session.runningSupport.favouriteRuns(limit = 21)
                                        }
                                    favouriteRuns = refreshed.take(20)
                                    moreFavourites = refreshed.size > 20
                                }
                            }
                        ) {
                            Text("Remove favourite ${favourite.title()}")
                        }
                    }
                    if (moreFavourites) {
                        TextButton(
                            onClick = {
                                command {
                                    val next =
                                        withContext(applicationIoDispatcher()) {
                                            session.runningSupport.favouriteRuns(
                                                offset = workouts.size,
                                                limit = 21,
                                            )
                                        }
                                    favouriteRuns = workouts + next.take(20)
                                    moreFavourites = next.size > 20
                                }
                            }
                        ) {
                            Text("Load more favourite workouts")
                        }
                    }
                }
                if (authorized) {
                    TextButton(onClick = { showQuickTargets = !showQuickTargets }) {
                        Text(if (showQuickTargets) "Hide quick targets" else "Quick run targets")
                    }
                    if (showQuickTargets) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        ) {
                            listOf(3, 5, 10).forEach { kilometres ->
                                TextButton(onClick = { quickDistance = kilometres.toString() }) {
                                    Text("$kilometres km")
                                }
                            }
                        }
                        CoachTextInput(
                            "Distance target (km)",
                            quickDistance,
                            { quickDistance = it },
                            decimal = true,
                        )
                        TextButton(
                            onClick = {
                                command {
                                    val distance =
                                        requireNotNull(quickDistance.trim().toDoubleOrNull()) {
                                            "Enter 0.1–100 km."
                                        }
                                    recorder.start(
                                        QuickRecordingExecution(distance * 1000, null),
                                        imperial,
                                        spokenCues,
                                        monitorId,
                                    )
                                }
                            }
                        ) {
                            Text("Start distance target")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        ) {
                            listOf(20, 30, 45, 60).forEach { minutes ->
                                TextButton(onClick = { quickMinutes = minutes.toString() }) {
                                    Text("$minutes min")
                                }
                            }
                        }
                        CoachTextInput(
                            "Duration target (minutes)",
                            quickMinutes,
                            { quickMinutes = it },
                            decimal = true,
                        )
                        TextButton(
                            onClick = {
                                command {
                                    val minutes = quickMinutes.trim().toDoubleOrNull()
                                    require(minutes != null && minutes in 1.0..360.0) {
                                        "Enter 1–360 minutes."
                                    }
                                    recorder.start(
                                        QuickRecordingExecution(null, (minutes * 60_000).toLong()),
                                        imperial,
                                        spokenCues,
                                        monitorId,
                                    )
                                }
                            }
                        ) {
                            Text("Start duration target")
                        }
                    }
                }
            }
            if (authorized)
                CoachButton(if (plannedId == null) "Start recording" else "Start planned workout") {
                    command {
                        val planned =
                            plannedId?.let {
                                val version =
                                    requireNotNull(state.currentPlan) { "No current plan." }
                                require(raceVersion == null || raceVersion == version.id()) {
                                    "The plan changed. Open Race Day again."
                                }
                                PlannedRecordingExecution(
                                    version,
                                    it,
                                    hilly,
                                    session.services.operations.current.races,
                                )
                            }
                        recorder.start(planned, imperial, spokenCues, monitorId, hilly)
                    }
                }
        }
        (error ?: storageError)?.let {
            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

internal fun recordingTime(millis: Long): String =
    PaceCalculator.formatTime(Durations.ofMillis(millis))

internal fun recordingDecimal(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
