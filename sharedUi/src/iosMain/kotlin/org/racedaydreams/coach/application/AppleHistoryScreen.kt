package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.*
import org.racedaydreams.coach.activity.*
import org.racedaydreams.coach.documents.AppleBackupDocuments
import org.racedaydreams.coach.journeys.*
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.ActivitySources
import org.racedaydreams.domain.activity.SplitAnalysis
import org.racedaydreams.domain.activity.SplitCalculator
import org.racedaydreams.domain.activity.WorkoutHistoryQuery
import org.racedaydreams.domain.presentation.DreamRouteProgress
import org.racedaydreams.domain.support.DreamRandoms
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.time.*
import org.racedaydreams.reminders.KotlinxReminderCalendar
import org.racedaydreams.storage.SqliteRunningSupportArchives.StructuredRun
import platform.Foundation.NSUUID
import platform.UIKit.UIViewController

@Composable
fun AppleHistoryScreen(
    session: AppleCoachSession<*>,
    openStrength: (String) -> Unit,
    openClimb: (String) -> Unit,
    strengthOnly: Boolean = false,
    open: (String) -> Unit,
) {
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    SharedActivityHistoryScreen(
        state = state,
        filterFrom =
            if (strengthOnly) WorkoutHistoryQuery.Kind.STRENGTH else WorkoutHistoryQuery.Kind.ALL,
        open = open,
        openStrength = openStrength,
        openClimb = openClimb,
        loadSummaryPage = { time, id, limit ->
            withContext(applicationIoDispatcher()) {
                session.activities.activitySummaryPage(time, id, limit)
            }
        },
        activityDate = { dateLabel(it) },
        strengthDate = ::dateLabel,
        distance = { distanceLabel(it, imperial) },
        elapsedPace = { activity, miles ->
            activity
                .distanceMetres()
                ?.takeIf { it > 0 }
                ?.let { metres ->
                    val seconds =
                        activity.elapsedTime().getSeconds() +
                            activity.elapsedTime().getNano() / 1_000_000_000.0
                    val unitMetres = if (miles) 1609.344 else 1000.0
                    "${RunDetailText.pace(seconds * unitMetres / metres)}/${if (miles) "mi" else "km"}"
                }
        },
        movingPace = { activity, miles ->
            sharedRecordedMovingPace(activity, miles, RunDetailText::pace)
        },
        imports = { AppleImportQuestions(session) },
        emptyMessage =
            "No completed workouts yet. Record a run or import selected workouts from Apple Health.",
    )
}

@Composable
fun AppleRunDetails(
    session: AppleCoachSession<*>,
    id: String,
    presenter: UIViewController,
    openJourney: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var exporting by remember(id) { mutableStateOf(false) }
    var exportStatus by remember(id) { mutableStateOf<String?>(null) }
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    var activity by remember(id) { mutableStateOf<ActivityRecord?>(null) }
    // Miles or kilometres for this run's splits, as on Android.
    var splitMiles by rememberSaveable(id, imperial) { mutableStateOf(imperial) }
    var structured by remember(id) { mutableStateOf<StructuredRun?>(null) }
    var deleted by rememberSaveable(id) { mutableStateOf(false) }
    // A correction, a note or a new link changes this record, so the page reads the run again.
    val retained = state.activities.firstOrNull { it.id() == id }
    var splits by remember(id, splitMiles) { mutableStateOf<SplitAnalysis?>(null) }
    var prepared by remember(id) { mutableStateOf<PreparedRunAnalysis?>(null) }
    var dream by remember(id) { mutableStateOf<DreamRoutes.Assignment?>(null) }
    var editingShoes by remember(id) { mutableStateOf(false) }
    var loading by remember(id) { mutableStateOf(true) }
    var failed by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id, splitMiles, retained) {
        if (deleted) return@LaunchedEffect
        try {
            failed = false
            val (detail, analysis, execution) =
                withContext(applicationIoDispatcher()) {
                    val detail = session.activities.recordedRunDetail(id)
                    val analysis =
                        detail?.let {
                            SplitCalculator.calculate(
                                it.activity,
                                if (splitMiles) 1609.344 else 1000.0,
                            )
                        }
                    Triple(
                        detail,
                        analysis,
                        detail?.let {
                            session.runningSupport.structuredRun(it.activity.source().recordId())
                        },
                    )
                }
            activity = detail?.activity
            splits = analysis
            structured = execution
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    val journeys = session.services.journeys
    // Read again whenever the run changes, so that a correction shows here too.
    LaunchedEffect(journeys, activity) { journeys.reload() }
    val journeyState by journeys.state.collectAsState()
    val journeyLook = rememberAppleJourneyLook(state)
    var analysisFailed by remember(id) { mutableStateOf(false) }
    // One published snapshot, so that no card appears before the evidence behind it was read.
    LaunchedEffect(id, activity, imperial) {
        val run = activity ?: return@LaunchedEffect
        try {
            val (ready, assigned) =
                withContext(applicationIoDispatcher()) {
                    val saved = session.activities.recordedRoute(id)
                    val metres = run.distanceMetres() ?: 0.0
                    val now = org.racedaydreams.recording.AppleRecordingClock.now()
                    PreparedRunAnalysis(
                        run,
                        saved.points,
                        saved.pauses.map { RoutePause(it.start, it.duration, it.metres) },
                        saved.detailRemoved,
                        // A distance correction removes the GPS samples (UX26-002).
                        gpsDistanceStands = saved.points.isEmpty() || run.samples().isNotEmpty(),
                        imperial,
                    ) to
                        if (metres > 0)
                            session.runningSupport
                                .dreamAssignment(id, metres, now) { distance, cities, begin ->
                                    DreamRoutes.assign(
                                        distance,
                                        DreamRandoms.seeded(now.getEpochSecond()),
                                        cities,
                                        begin,
                                    )
                                }
                                ?.let { DreamRouteProgress.shown(it, metres) }
                        else null
                }
            prepared = ready
            dream = assigned
            analysisFailed = false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            analysisFailed = true
        }
    }
    if (deleted) {
        CoachPage {
            CoachHeading("Run deleted")
            Text("Weekly totals, personal bests and shoe distance no longer include this run.")
        }
        return
    }
    CoachPage {
        CoachHeading("Run detail")
        val run = activity
        when {
            loading -> Text("Loading run…")
            failed -> Text("Could not load the run. Your records are safe.")
            run == null -> Text("This run is unavailable.")
            else ->
                // The shared summary, heart-rate and route sections carry their own labelled
                // panels.
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(dateLabel(run))
                    SharedRecordedRunSummary(
                        run,
                        { distanceLabel(it, imperial) },
                        sharedRecordedElapsedPace(run, imperial) { seconds ->
                            val rounded = kotlin.math.round(seconds).toLong()
                            "${rounded / 60}:${(rounded % 60).toString().padStart(2, '0')}"
                        },
                        sharedRecordedMovingPace(run, imperial, RunDetailText::pace),
                    )
                    // UX26-006: the key figures first, as on Android; the rest is one tap away.
                    SharedRecordedHeartRateSummary(run) { it.toString().removeSuffix(".0") }
                    // Whose record this is decides what may be corrected.
                    Text("Source: ${ActivitySources.friendly(run.source())}")
                    (state.error ?: state.message)?.let {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    if (analysisFailed)
                        Text("The detailed recording could not be read. The run summary is safe.")
                    else
                        SharedRunAnalysis(
                            prepared,
                            splits,
                            splitMiles,
                            { splitMiles = it },
                            dream?.let { { AppleSavedDreamRoute(it) } },
                            if (journeyState.has(id))
                                ({ JourneyRunCards(journeys, id, journeyLook, openJourney) })
                            else null,
                        ) {
                            TextButton(
                                enabled = !exporting,
                                onClick = {
                                    exporting = true
                                    exportStatus = null
                                    scope.launch {
                                        try {
                                            session.backupDocuments.exportRecordedRoute(
                                                id,
                                                session.activities,
                                                presenter,
                                            ) {
                                                exporting = false
                                                exportStatus =
                                                    when (it) {
                                                        AppleBackupDocuments.Outcome.SAVED ->
                                                            "GPX file saved."
                                                        AppleBackupDocuments.Outcome.CANCELLED ->
                                                            "GPX export cancelled."
                                                    }
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (failure: Exception) {
                                            exporting = false
                                            exportStatus =
                                                failure.message ?: "Could not export the route."
                                        }
                                    }
                                },
                            ) {
                                Text("Export recorded route (GPX)")
                            }
                        }
                    exportStatus?.let { Text(it) }
                    SharedRunLaps(run) { distanceLabel(it, imperial) }
                    structured?.let {
                        SharedStructuredRunSection(
                            it,
                            run,
                            state,
                            { NSUUID().UUIDString },
                            { result -> session.services.runningEvidence.saveResult(result) },
                        )
                    }
                    SharedPlannedAndActual(state, run) { distanceLabel(it, imperial) }
                    SharedLinkedResults(state, run)
                    SharedRunComparison(
                        run,
                        state.activities,
                        imperial,
                        state.busy,
                        ::comparisonDate,
                        session.services.runningEvidence::reviewDuplicate,
                        session.services.runningEvidence::removeLocalDuplicate,
                    )
                    if (run.source().provider() == "rdd") {
                        val mode by
                            produceState<String?>(null, id) {
                                value =
                                    withContext(applicationIoDispatcher()) {
                                        runCatching {
                                                session.runningSupport.recordingMode(
                                                    run.source().recordId()
                                                )
                                            }
                                            .getOrNull()
                                    }
                            }
                        mode?.let {
                            SharedSpontaneousAssociation(
                                state,
                                run,
                                it,
                                KotlinxReminderCalendar.at(
                                        run.start(),
                                        TimeZone.currentSystemDefault().id,
                                    )
                                    .date,
                                AppleCalendarDates.today(),
                                AppleCalendarDates::label,
                                session.services.runningPlan::chooseEasy,
                                { activity, version, workout ->
                                    session.services.runningEvidence.linkRun(
                                        activity,
                                        version,
                                        workout,
                                    )
                                },
                            )
                        }
                    }
                    SharedRunPlanFeedback(
                        state,
                        run,
                        AppleCalendarDates.today(),
                        AppleCalendarDates::label,
                        { distanceLabel(it, imperial) },
                        { proposal, option ->
                            session.services.runningPlan.decide(proposal, option)
                        },
                        { activity, version, workout ->
                            session.services.runningEvidence.linkRun(activity, version, workout)
                        },
                    )
                    SharedAssessmentFindings(state, run)
                    SharedRunDurabilityCard(
                        run,
                        imperial,
                        RunDetailText::pace,
                        RunDetailText::decimal,
                    )
                    ExpandableSection(
                        "Compare and look back",
                        "Similar runs you have done",
                        "run-detail-compare",
                        glyph = Glyph.TREND,
                    ) {
                        AppleSimilarRuns(state, run, imperial)
                    }
                    ExpandableSection(
                        "Shoe and your notes",
                        "Shoe, comfort, effort and notes",
                        "run-detail-notes",
                        glyph = Glyph.LIST,
                    ) {
                        val current = state.activities.firstOrNull { it.id() == id } ?: run
                        val shoeId = current.shoeId()
                        val shoe = state.shoes.firstOrNull { it.id() == shoeId }
                        Text(
                            shoe?.let { "Shoes: ${"${it.brand()} ${it.model()}".trim()}" }
                                ?: "No shoes assigned"
                        )
                        if (state.shoes.isNotEmpty()) {
                            TextButton(
                                onClick = { editingShoes = !editingShoes },
                                enabled = !state.busy,
                            ) {
                                Text(if (editingShoes) "Close shoe choices" else "Assign shoes")
                            }
                            if (editingShoes) {
                                TextButton(
                                    onClick = {
                                        session.services.runningEvidence.assignShoe(id, null)
                                        editingShoes = false
                                    },
                                    enabled = !state.busy,
                                ) {
                                    Text("No shoes")
                                }
                                state.shoes.forEach { choice ->
                                    TextButton(
                                        onClick = {
                                            session.services.runningEvidence.assignShoe(
                                                id,
                                                choice.id(),
                                            )
                                            editingShoes = false
                                        },
                                        enabled = !state.busy,
                                    ) {
                                        Text(
                                            "${choice.brand()} ${choice.model()}".trim() +
                                                if (choice.retired()) " (retired)" else ""
                                        )
                                    }
                                }
                            }
                        }
                        if (shoe != null) {
                            val noted = id in state.shoeDiscomfort
                            Row(
                                Modifier.heightIn(min = 48.dp)
                                    .toggleable(
                                        value = noted,
                                        enabled = !state.busy,
                                        role = Role.Checkbox,
                                        onValueChange = {
                                            session.services.runningEvidence.shoeDiscomfort(id, it)
                                        },
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Checkbox(
                                    checked = noted,
                                    onCheckedChange = null,
                                    enabled = !state.busy,
                                )
                                Text(
                                    "I noted discomfort while wearing this shoe (no cause inferred)"
                                )
                            }
                        }
                        SharedRunNotes(current, state.busy) { notes, effort ->
                            session.services.runningEvidence.saveNotes(id, notes, effort)
                        }
                    }
                    ExpandableSection(
                        "Manage and source",
                        "Correct or delete, and where this run came from",
                        "run-detail-manage",
                        glyph = Glyph.TUNE,
                    ) {
                        // UX26-002: delete or correct the run (shared rules and UI).
                        org.racedaydreams.coach.SharedRunManagement(
                            run,
                            imperial,
                            state.busy,
                            { metres, moving ->
                                session.services.runningEvidence.correctRun(
                                    run.id(),
                                    metres,
                                    moving,
                                )
                            },
                            {
                                session.services.runningEvidence.deleteRun(run.id()) {
                                    deleted = true
                                }
                            },
                        )
                        ExpressiveSection("Source and measurements", Glyph.LIST, ChartHue.TEAL) {
                            SharedRunSource(run)
                        }
                    }
                }
        }
    }
}

@Composable
private fun AppleSimilarRuns(state: CoachUiState, run: ActivityRecord, imperial: Boolean) {
    val prescriptions =
        remember(state.planVersions) {
            state.planVersions.flatMap { it.plan().workouts() }.distinctBy { it.id() }
        }
    SharedRunComparisonSection(
        run,
        state.activities,
        prescriptions,
        imperial,
        { dateLabel(it) },
        { distanceLabel(it, imperial) },
        RunDetailText::pace,
        RunDetailText::decimal,
    )
}

/** Runs use the shared dating rule: the source's offset, else the device zone (audit B-01). */
private fun comparisonDate(run: ActivityRecord): String =
    dateAndTime(run.start(), org.racedaydreams.domain.activity.ActivityDates.recordedOffset(run))

/** "26 Dec 2026 · 07:15", in the recorded zone or else this iPhone's (UI-10). */
internal fun dateAndTime(at: Instant, recorded: ZoneOffset?): String {
    val offset = org.racedaydreams.domain.activity.ActivityDates.offsetAt(at, recorded)
    val localSeconds = (at.getEpochSecond() + offset.getTotalSeconds()) % 86_400
    val seconds = (localSeconds + 86_400) % 86_400
    val h = (seconds / 3_600).toString().padStart(2, '0')
    val m = (seconds / 60 % 60).toString().padStart(2, '0')
    return "${dateLabel(at, recorded)} · $h:$m"
}

private fun dateLabel(run: ActivityRecord): String =
    dateText(org.racedaydreams.domain.activity.ActivityDates.localDate(run))

private fun dateLabel(instant: Instant, offset: ZoneOffset?): String =
    dateText(org.racedaydreams.domain.activity.ActivityDates.localDate(instant, offset))

/** One way of writing a date and a distance everywhere on iPhone, as on Android (UI-10). */
private fun dateText(date: LocalDate): String = AppleCalendarDates.label(date)

internal fun distanceLabel(metres: Double, miles: Boolean): String =
    if (miles) "${RunDetailText.decimal(metres / 1609.344)} mi"
    else "${RunDetailText.decimal(metres / 1000)} km"
