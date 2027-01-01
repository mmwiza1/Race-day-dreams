package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.racedaydreams.coach.*
import org.racedaydreams.coach.activity.SharedShoesScreen
import org.racedaydreams.coach.health.ImportedText
import org.racedaydreams.coach.health.appleHealthStatusText
import org.racedaydreams.coach.journeys.JourneyScreen
import org.racedaydreams.coach.journeys.JourneysScreen
import org.racedaydreams.coach.strength.SharedHistoricalPbScreen
import org.racedaydreams.coach.strength.SharedHistoricalStrengthForm
import org.racedaydreams.coach.strength.SharedStrengthAnalyticsScreen
import org.racedaydreams.coach.strength.SharedStrengthRecordsScreen
import org.racedaydreams.coach.strength.SharedTrainingRecoveryContent
import org.racedaydreams.coach.strength.historicalStarts
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.presentation.AthleteLanguage
import org.racedaydreams.domain.presentation.BackupText
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.StrengthMeasurementPolicy
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.health.body.BodyMetric
import org.racedaydreams.recording.AppleRecordingClock
import org.racedaydreams.reminders.KotlinxReminderCalendar
import org.racedaydreams.storage.LocalBackupOperations.ReviewedBackup
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

/** What a hosted screen may ask of the shell. Every change goes through the coordinator. */
class IosScreenNavigator
internal constructor(
    private val coordinator: IosNavigationCoordinator,
    val context: IosContext,
    val entry: IosEntry,
) {
    fun open(route: IosRoute) = coordinator.open(context, route)

    /** Back from this screen. Optionally skip a detail screen that no longer has a record. */
    fun back(skipPrevious: IosRoute? = null) = coordinator.back(context, entry, skipPrevious)

    /** Finishes this screen on [route], with Back to the nearest [returnTo] below it. */
    fun replace(returnTo: IosRoute, route: IosRoute) =
        coordinator.replace(context, entry, returnTo, route)
}

/** Process-wide screen state that outlives any one screen. */
internal class IosShellServices(
    val preferences: NSUserDefaults,
    /** The last opened Settings section, for this app session only (as in 0.22). */
    val settingsSection: MutableState<String?>,
) {
    /** Shows what a restore did in a native alert that stays until it is dismissed (UX26-022). */
    var restoreOutcome: (BackupText.Outcome) -> Unit = {}

    /** UX26-034: whether this process has already looked for a setup left part-way. */
    var setupResumeChecked = false

    /** Restores a reviewed backup (set by the app host once the runtime exists). */
    var restore: (ReviewedBackup) -> Unit = { runCatching { it.close() } }

    /** Deletes everything the app keeps on this iPhone (set by the app host, as above). */
    var deleteData: () -> Unit = {}

    val workoutKey = "healthkit.workouts"
    val weightKey = "healthkit.weight"
    val heightKey = "healthkit.height"
    val metrics: () -> Set<BodyMetric> = {
        buildSet {
            if (preferences.boolForKey(weightKey)) add(BodyMetric.WEIGHT_KILOGRAMS)
            if (preferences.boolForKey(heightKey)) add(BodyMetric.HEIGHT_METRES)
        }
    }
}

/** Native bar controls a screen can change. */
internal interface IosChrome {
    /** Settings is hidden while the first-run focus choice is shown, as on Android. */
    fun setSettingsAvailable(available: Boolean)

    /**
     * Recording: whether a run is in progress and whether a command (such as Finish) is running.
     */
    fun setRecordingState(active: Boolean, busy: Boolean)
}

/** The content of one route. The former `ApplePage` branches, with their arguments in the route. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IosRouteScreen(
    route: IosRoute,
    session: AppleCoachSession<Unit>,
    nav: IosScreenNavigator,
    presenter: UIViewController,
    services: IosShellServices,
    chrome: IosChrome,
) {
    val state by session.services.operations.state.collectAsState()
    val climbingState by session.bouldering.state.collectAsState()
    val openDatedGym: (org.racedaydreams.domain.time.LocalDate) -> Unit = {
        nav.open(IosRoute.Gym(it))
    }
    val openActivity: (String) -> Unit = { nav.open(IosRoute.Activity(it)) }
    when (route) {
        IosRoute.Settings -> {
            AppleSettingsScreen(
                session,
                presenter,
                services.restore,
                onRestoreFailed = { services.restoreOutcome(BackupText.restoreFailed(it)) },
                lastOpened = services.settingsSection,
                openWidgets = { nav.open(IosRoute.Widgets) },
                openExercises = { nav.open(IosRoute.Exercises) },
                openJourneys = { nav.open(IosRoute.Journeys) },
                deleteData = services.deleteData,
                training = {
                    ActionGroup(null) {
                        ActionRow(
                            "Edit race goal and availability",
                            "Goal, race date and weekly routine",
                        ) {
                            nav.open(IosRoute.Goals)
                        }
                        ActionRow("Review running baseline") { nav.open(IosRoute.Baseline) }
                        ActionRow("Shoes and mileage") { nav.open(IosRoute.Shoes) }
                    }
                },
            ) {
                IosHealthControls(session, services, bodyOnly = false)
                ActionGroup(null) {
                    ActionRow(
                        "Health and recovery",
                        "Sleep, heart and activity readings, and what this app adds",
                    ) {
                        nav.open(IosRoute.Health)
                    }
                    ActionRow("Body measurements and protein") { nav.open(IosRoute.Body) }
                }
            }
        }
        IosRoute.Widgets ->
            AppleWidgetSettings(state, { nav.open(IosRoute.WidgetSetup(it)) }) {
                session.services.settings.widgetSetups(
                    state.widgetSetups.copy(
                        standard = org.racedaydreams.coach.widgets.WidgetSetup.STANDARD
                    )
                ) {}
            }
        is IosRoute.WidgetSetup ->
            AppleWidgetEditor(
                state,
                route.id,
                save = { setups, saved -> session.services.settings.widgetSetups(setups, saved) },
                back = nav::back,
            )
        IosRoute.Health ->
            AppleHealthOverview(
                session,
                state,
                { nav.open(IosRoute.HealthDetail(it)) },
                { nav.open(IosRoute.Body) },
            )
        is IosRoute.HealthDetail -> AppleHealthMeasure(session, state, route.measure)
        IosRoute.Shoes ->
            SharedShoesScreen(
                state = state,
                today = AppleCalendarDates.today(),
                now = AppleRecordingClock::now,
                newId = { NSUUID().UUIDString },
                formatDecimal = { it.toString().removeSuffix(".0") },
                formatDistance = {
                    distanceLabel(it, state.profile?.preferences()?.units() == UnitSystem.IMPERIAL)
                },
                firstRunDate = {
                    val date =
                        Instant.fromEpochSeconds(it.getEpochSecond(), it.getNano())
                            .toLocalDateTime(TimeZone.currentSystemDefault())
                            .date
                    AppleCalendarDates.label(AppleCalendarDates.parse(date.toString()))
                },
                saveShoe = session.services.runningEvidence::saveShoe,
            )
        IosRoute.Body ->
            AppleBodyMeasurements(
                session,
                back = {
                    session.services.operations.refresh()
                    nav.back()
                },
                healthControls = { IosHealthControls(session, services, bodyOnly = true) },
            )
        is IosRoute.Recording -> {
            val status by session.recording.status.collectAsState()
            var busy by remember { mutableStateOf(false) }
            LaunchedEffect(status != null, busy) { chrome.setRecordingState(status != null, busy) }
            AppleRecordingScreen(
                session,
                route.workoutId,
                route.raceVersion,
                route.hilly,
                onBusyChanged = { busy = it },
                openSaved = openActivity,
            )
        }
        is IosRoute.Calendar ->
            AppleCalendar(
                session,
                route.workoutId,
                strengthId = route.strengthId,
                startPlanned = { nav.open(IosRoute.Recording(workoutId = it)) },
                startStrength = openDatedGym,
                openStrength = { nav.open(IosRoute.Calendar(strengthId = it)) },
                strengthHistory = { nav.open(IosRoute.StrengthHistory) },
                logStrength = { nav.open(IosRoute.StrengthLog(plannedDate = it)) },
                record = { id ->
                    AppleStrengthRecord(
                        state,
                        id,
                        edit = { nav.open(IosRoute.StrengthLog(id)) },
                        openExercise = { nav.open(IosRoute.ExerciseProgress(it)) },
                        session = session,
                    ) {
                        nav.back()
                    }
                },
                activity = openActivity,
                openExercise = { nav.open(IosRoute.ExerciseProgress(it, "How to do it")) },
                routine = { nav.open(IosRoute.Routine(it)) },
                openStrengthRecord = { nav.open(IosRoute.StrengthRecord(it)) },
                climb = { nav.open(it?.let(IosRoute::BoulderingDetail) ?: IosRoute.Bouldering) },
                createStrength = { nav.open(IosRoute.Programmes) },
                openRaces = { nav.open(IosRoute.Races) },
            )
        IosRoute.ActivityHistory ->
            AppleHistoryScreen(
                session,
                { nav.open(IosRoute.StrengthRecord(it)) },
                { nav.open(IosRoute.BoulderingDetail(it)) },
                open = openActivity,
            )
        IosRoute.Plan ->
            AppleRunningPlan(
                session,
                openWorkout = { nav.open(IosRoute.Calendar(workoutId = it)) },
                openStrength = { nav.open(IosRoute.Calendar(strengthId = it)) },
                openRaces = { nav.open(IosRoute.Races) },
                createStrength = { nav.open(IosRoute.Programmes) },
                routine = { nav.open(IosRoute.Routine(it)) },
                routines = { nav.open(IosRoute.Routines) },
                activity = openActivity,
                climb = { nav.open(it?.let(IosRoute::BoulderingDetail) ?: IosRoute.Bouldering) },
            )
        IosRoute.Goals ->
            AppleGoalForm(
                session,
                state,
                addRace = { nav.replace(IosRoute.Goals, IosRoute.Races) },
                saved = {
                    nav.back()
                    nav.open(IosRoute.Plan)
                },
                leave = nav::back,
            )
        IosRoute.Races ->
            SharedRaceSeason(
                state,
                AppleCalendarDates,
                remember(session) { RaceSeasonActions(session.services.runningPlan) },
                openRaceDay = { nav.open(IosRoute.RaceDay(it)) },
                setUpGoal = { nav.open(IosRoute.Goals) },
            )
        IosRoute.CheckIn ->
            SharedCheckIn(state, AppleCalendarDates, session.services.checkIns) {
                nav.open(IosRoute.Weekly)
            }
        IosRoute.Weekly -> AppleWeeklyReview(session, state) { nav.open(IosRoute.Goals) }
        IosRoute.Baseline ->
            AppleBaselineSummary(
                state,
                manual = { nav.open(IosRoute.ManualBaseline) },
                assessment = { nav.open(IosRoute.Assessment) },
            )
        // As in 0.22, finishing an assessment or a manual baseline shows the baseline summary.
        IosRoute.Assessment ->
            AppleAssessmentScreen(session, state) {
                nav.replace(IosRoute.Baseline, IosRoute.Baseline)
            }
        IosRoute.ManualBaseline ->
            SharedManualBaselineScreen(
                state,
                appleHomePresentation(state).decimal,
                org.racedaydreams.coach.activity.RunDetailText::pace,
                save = {
                    session.services.baseline.saveManualBaseline(it) {
                        nav.replace(IosRoute.Baseline, IosRoute.Baseline)
                    }
                },
                onDone = { nav.replace(IosRoute.Baseline, IosRoute.Baseline) },
                saveDraft = session.services.settings::saveBaselineDraft,
                discardDraft = { session.services.settings.discardBaselineDraft() },
            )
        is IosRoute.Gym ->
            // Its related pages are on the Strength tab, as on Android (UI-07).
            key(route.date) {
                AppleGymScreen(
                    session,
                    route.date,
                    openExercise = { nav.open(IosRoute.ExerciseProgress(it, "How to do it")) },
                    openRoutine = { nav.open(IosRoute.Routine(it)) },
                    openLibrary = { nav.open(IosRoute.Exercises) },
                    recoveryCaution = state.recoverySignals?.askHowTheyFeel == true,
                    builder = route.builder,
                ) {
                    nav.back()
                }
            }
        IosRoute.TrainingRecovery -> {
            val recovery = session.trainingRecovery
            val review by recovery.state.collectAsState()
            LaunchedEffect(recovery) { recovery.refresh() }
            val openDraft: (String) -> Unit = { nav.open(IosRoute.RecoveryPreview(it)) }
            SharedTrainingRecoveryContent(
                review,
                onBack = { nav.back() },
                onRefresh = recovery::refresh,
                onKeep = recovery::keep,
                onLighterWeek = { recovery.prepareLighterWeek(openDraft) },
                onMove = { id, date -> recovery.prepareMove(id, date, openDraft) },
                dateLabel = AppleCalendarDates::label,
                instantLabel = {
                    AppleCalendarDates.label(
                        KotlinxReminderCalendar.at(it, TimeZone.currentSystemDefault().id).date
                    )
                },
                appBarBack = true,
            )
        }
        is IosRoute.RecoveryPreview ->
            AppleStrengthProgrammes(session, route.draftId) { nav.back() }
        IosRoute.Programmes ->
            AppleStrengthProgrammes(
                session,
                openSession = { nav.open(IosRoute.Calendar(strengthId = it)) },
            ) {
                nav.back()
            }
        IosRoute.Exercises ->
            AppleExerciseLibrary(
                session,
                openExercise = { nav.open(IosRoute.ExerciseProgress(it, "Overview")) },
                openRecord = { nav.open(IosRoute.StrengthRecord(it)) },
            ) {
                nav.back()
            }
        is IosRoute.ExerciseProgress ->
            AppleExerciseLibrary(
                session,
                route.exerciseId,
                route.section,
                openExercise = { nav.open(IosRoute.ExerciseProgress(it, "Overview")) },
                openRecord = { nav.open(IosRoute.StrengthRecord(it)) },
            ) {
                nav.back()
            }
        IosRoute.StrengthHistory ->
            AppleHistoryScreen(
                session,
                openStrength = { nav.open(IosRoute.StrengthRecord(it)) },
                openClimb = { nav.open(IosRoute.BoulderingDetail(it)) },
                strengthOnly = true,
                open = openActivity,
            )
        IosRoute.StrengthAnalytics ->
            SharedStrengthAnalyticsScreen(
                state.strengthSessions,
                { nav.back() },
                AppleRecordingClock.now(),
                AppleCalendarDates.today(),
                AppleCalendarDates::label,
                { it.toString().removeSuffix(".0") },
                StrengthMeasurementPolicy::duration,
                AthleteLanguage.WORKING_SETS,
                state.massUnit,
            )
        IosRoute.Progress -> {
            LaunchedEffect(session.bouldering) { session.bouldering.refresh() }
            val zone = TimeZone.currentSystemDefault().id
            SharedProgressDashboard(
                state,
                appleHomePresentation(state),
                { KotlinxReminderCalendar.at(it, zone).date },
                listOf(
                    ProgressLink.TRENDS,
                    ProgressLink.PBS,
                    ProgressLink.WEEKLY_REVIEW,
                    ProgressLink.JOURNEYS,
                    ProgressLink.MILESTONES,
                    ProgressLink.HEALTH,
                    ProgressLink.BODY_GUIDANCE,
                    ProgressLink.STRENGTH_GOALS,
                    ProgressLink.STRENGTH_ANALYTICS,
                ),
                openRun = openActivity,
                asOf = AppleRecordingClock.now(),
                openWorkout = { nav.open(IosRoute.StrengthRecord(it)) },
                climbing = climbingState.sessions,
                climbingGradeSystem = climbingState.gradeSystem,
                climbingScales = climbingState.scales,
                openBouldering = { nav.open(IosRoute.Bouldering) },
                openRace = { nav.open(IosRoute.RaceDay(it)) },
                openExercise = { nav.open(IosRoute.ExerciseProgress(it)) },
            ) { link ->
                nav.open(
                    when (link) {
                        ProgressLink.TRENDS -> IosRoute.RunningTrends
                        ProgressLink.PBS -> IosRoute.Results
                        ProgressLink.WEEKLY_REVIEW -> IosRoute.Weekly
                        ProgressLink.JOURNEYS -> IosRoute.Journeys
                        ProgressLink.MILESTONES -> IosRoute.Achievements
                        ProgressLink.STRENGTH_GOALS -> IosRoute.StrengthGoals
                        ProgressLink.STRENGTH_ANALYTICS -> IosRoute.StrengthAnalytics
                        ProgressLink.HEALTH -> IosRoute.Health
                        ProgressLink.HISTORY -> IosRoute.ActivityHistory
                        ProgressLink.BODY_WEIGHT,
                        ProgressLink.BODY_GUIDANCE -> IosRoute.Body
                    }
                )
            }
        }
        IosRoute.StrengthHome -> {
            LaunchedEffect(session.bouldering) { session.bouldering.refresh() }
            SharedStrengthDashboard(
                state,
                AppleCalendarDates.today(),
                AppleRecordingClock.now(),
                AppleCalendarDates::label,
                AppleCalendarDates::label,
                { it.toString().removeSuffix(".0") },
                listOf(
                    StrengthLink.GYM_NOW,
                    StrengthLink.LOG,
                    StrengthLink.PROGRAMME,
                    StrengthLink.ANALYTICS,
                    StrengthLink.PBS,
                    StrengthLink.MILESTONES,
                    StrengthLink.HISTORY,
                    StrengthLink.EXERCISES,
                    StrengthLink.GOALS,
                    StrengthLink.RECOVERY,
                    StrengthLink.BOULDERING,
                ),
                open = { link ->
                    nav.open(
                        when (link) {
                            StrengthLink.PROGRAMME,
                            StrengthLink.CREATE -> IosRoute.Programmes
                            StrengthLink.ANALYTICS -> IosRoute.StrengthAnalytics
                            StrengthLink.MILESTONES -> IosRoute.Achievements
                            StrengthLink.HISTORY -> IosRoute.StrengthHistory
                            StrengthLink.EXERCISES -> IosRoute.Exercises
                            StrengthLink.GOALS -> IosRoute.StrengthGoals
                            StrengthLink.RECOVERY -> IosRoute.TrainingRecovery
                            StrengthLink.BOULDERING -> IosRoute.Bouldering
                            StrengthLink.LOG -> IosRoute.StrengthLog()
                            StrengthLink.PBS -> IosRoute.StrengthRecords
                            StrengthLink.GYM_NOW -> IosRoute.Gym()
                        }
                    )
                },
                openWorkout = { nav.open(IosRoute.StrengthRecord(it)) },
                openSession = { nav.open(IosRoute.Calendar(strengthId = it)) },
                unfinished = rememberAppleUnfinishedWork(session, state),
                openUnfinished = { nav.open(unfinishedRoute(it)) },
                climbing = climbingState.sessions,
                climbingDraft = climbingState.draft != null,
                gradeSystem = climbingState.gradeSystem,
                climbingScales = climbingState.scales,
                openExercise = { nav.open(IosRoute.ExerciseProgress(it)) },
                openGoal = { nav.open(IosRoute.StrengthGoal(it)) },
                openRace = { nav.open(IosRoute.RaceDay(it)) },
            )
        }
        IosRoute.StrengthGoals ->
            org.racedaydreams.coach.strength.SharedStrengthGoals(
                state,
                appleGoalPresentation,
                openGoal = { nav.open(IosRoute.StrengthGoal(it)) },
                addGoal = { nav.open(IosRoute.StrengthGoalForm()) },
            )
        is IosRoute.StrengthGoal ->
            org.racedaydreams.coach.strength.SharedStrengthGoalDetail(
                state,
                route.goalId,
                appleGoalPresentation,
                session.services.strengthGoals,
                edit = { nav.open(IosRoute.StrengthGoalForm(goalId = route.goalId)) },
                replace = { nav.open(IosRoute.StrengthGoalForm(replaces = route.goalId)) },
                openExercise = { nav.open(IosRoute.ExerciseProgress(it)) },
                openWorkout = { nav.open(IosRoute.StrengthRecord(it)) },
                close = { nav.back() },
            )
        is IosRoute.StrengthGoalForm ->
            org.racedaydreams.coach.strength.SharedStrengthGoalForm(
                state,
                route.goalId,
                route.replaces,
                appleGoalPresentation,
                session.services.strengthGoals,
                close = { nav.back() },
            )
        IosRoute.Bouldering ->
            org.racedaydreams.coach.climbing.SharedBoulderingHome(
                session.bouldering,
                AppleCalendarDates.today(),
                AppleCalendarDates::label,
                onBack = { nav.back() },
                openSession = { nav.open(IosRoute.BoulderingSession) },
                openDetail = { nav.open(IosRoute.BoulderingDetail(it)) },
                openHistory = { nav.open(IosRoute.BoulderingHistory) },
                appBarBack = true,
                openProjects = { nav.open(IosRoute.ClimbingProjects) },
                openProject = { nav.open(IosRoute.ClimbingProject(it)) },
            )
        IosRoute.ClimbingProjects ->
            org.racedaydreams.coach.climbing.SharedClimbingProjects(
                session.bouldering,
                onBack = { nav.back() },
                openProject = { nav.open(IosRoute.ClimbingProject(it)) },
                appBarBack = true,
            )
        is IosRoute.ClimbingProject ->
            org.racedaydreams.coach.climbing.SharedClimbingProject(
                session.bouldering,
                route.projectId,
                AppleCalendarDates::label,
                onBack = { nav.back() },
                openDetail = { nav.open(IosRoute.BoulderingDetail(it)) },
                appBarBack = true,
            )
        IosRoute.BoulderingSession ->
            org.racedaydreams.coach.climbing.SharedBoulderingSession(
                session.bouldering,
                AppleRecordingClock::now,
                AppleCalendarDates::label,
                onBack = { nav.back() },
                openReview = { nav.open(IosRoute.BoulderingReview) },
                appBarBack = true,
            )
        IosRoute.BoulderingReview ->
            org.racedaydreams.coach.climbing.SharedBoulderingReview(
                session.bouldering,
                AppleRecordingClock::now,
                AppleCalendarDates::label,
                onBack = { nav.back() },
                onSaved = { nav.replace(IosRoute.Bouldering, IosRoute.BoulderingDetail(it)) },
                appBarBack = true,
            )
        is IosRoute.BoulderingDetail ->
            org.racedaydreams.coach.climbing.SharedBoulderingDetail(
                session.bouldering,
                route.sessionId,
                AppleCalendarDates::label,
                onBack = { nav.back() },
                openCorrection = { nav.open(IosRoute.BoulderingSession) },
                appBarBack = true,
            )
        IosRoute.BoulderingHistory ->
            org.racedaydreams.coach.climbing.SharedBoulderingHistory(
                session.bouldering,
                AppleCalendarDates::label,
                onBack = { nav.back() },
                openDetail = { nav.open(IosRoute.BoulderingDetail(it)) },
                appBarBack = true,
            )
        IosRoute.RunningTrends ->
            AppleRunningTrends(
                state,
                results = { nav.open(IosRoute.Results) },
                routines = { nav.open(IosRoute.Routines) },
                back = { nav.back() },
                openRun = openActivity,
            )
        IosRoute.Race,
        is IosRoute.RaceDay ->
            SharedRaceDay(
                state,
                AppleCalendarDates.today(),
                AppleCalendarDates::label,
                { it.toString().removeSuffix(".0") },
                org.racedaydreams.coach.activity.RunDetailText::pace,
                start = { version, workout, hilly ->
                    nav.open(IosRoute.Recording(workout, version, hilly))
                },
                results = { nav.open(IosRoute.Results) },
                routine = { nav.open(IosRoute.Routine(it)) },
                preparation = session.services.preparation,
                openExercise = { nav.open(IosRoute.ExerciseProgress(it, "How to do it")) },
                raceId = (route as? IosRoute.RaceDay)?.raceId,
                allRaces = { nav.open(IosRoute.Races) },
                hyrox =
                    org.racedaydreams.coach.hyrox.HyroxActions(
                        review = { workout, refused ->
                            session.gym.suggestions.review(workout, refused) {
                                nav.open(IosRoute.Gym(builder = true))
                            }
                        },
                        save = { race, saved, failed ->
                            session.services.runningPlan.saveRace(race, saved, failed)
                        },
                        openExercise = { nav.open(IosRoute.ExerciseProgress(it, "How to do it")) },
                    ),
                checklist = { goal ->
                    SharedRaceChecklist(
                        goal,
                        load = {
                            withContext(applicationIoDispatcher()) {
                                session.raceChecklist.checked(it)
                            }
                        },
                        save = { id, label, checked ->
                            withContext(applicationIoDispatcher()) {
                                session.raceChecklist.save(id, label, checked)
                            }
                        },
                    )
                },
            )
        IosRoute.Routines -> SharedRoutineLibrary { nav.open(IosRoute.Routine(it)) }
        is IosRoute.Routine -> AppleSupportingRoutine(session, route.routineId) { nav.back() }
        IosRoute.Results -> AppleRecordedResults(session, { nav.back() }, openActivity)
        IosRoute.Achievements ->
            AppleAchievements(
                session,
                back = { nav.back() },
                openRun = openActivity,
                openGym = { nav.open(IosRoute.StrengthRecord(it)) },
            )
        is IosRoute.StrengthRecord ->
            AppleStrengthRecord(
                state,
                route.activityId,
                edit = { nav.open(IosRoute.StrengthLog(route.activityId)) },
                openExercise = { nav.open(IosRoute.ExerciseProgress(it)) },
                session = session,
            ) {
                nav.back()
            }
        // 0.24 Part 7D: strength history parity with Android.
        IosRoute.StrengthRecords ->
            SharedStrengthRecordsScreen(
                state.strengthSessions,
                state.massUnit,
                state.historicalStrength.size,
                onHistory = { nav.open(IosRoute.StrengthHistoricalPbs) },
                onWorkout = { nav.open(IosRoute.StrengthRecord(it)) },
                onBack = { nav.back() },
                now = { AppleRecordingClock.now() },
                friendlyDate = AppleCalendarDates::label,
                decimal = { it.toString().removeSuffix(".0") },
            )
        // 0.25 Part 8G.2 (F25-20): historical PB entry and history (Android parity).
        IosRoute.StrengthHistoricalPbs ->
            SharedHistoricalPbScreen(
                records = state.historicalStrength,
                exercises = state.exercises,
                unit = state.massUnit,
                today = AppleCalendarDates.today(),
                dateLabel = AppleCalendarDates::label,
                decimal = { it.toString().removeSuffix(".0") },
                newId = { NSUUID().UUIDString },
                busy = state.busy,
                save = { record, done -> session.services.strength.saveHistorical(record, done) },
                delete = { session.services.strength.deleteHistorical(it) },
                onWorkoutHistory = { nav.open(IosRoute.StrengthHistory) },
                ownNames = state.exerciseNames,
            )
        is IosRoute.StrengthLog -> {
            val editing =
                route.activityId?.let { id -> state.strengthSessions.firstOrNull { it.id() == id } }
            if (route.activityId != null && editing == null) Text("This workout is unavailable.")
            else
                key(route.activityId) {
                    val draft = remember {
                        session.gym.historicalLogDraft(
                            route.activityId,
                            route.plannedDate?.toString(),
                        )
                    }
                    val saved = {
                        draft.clear()
                        nav.back()
                    }
                    CoachPage {
                        SharedHistoricalStrengthForm(
                            state = state,
                            editing = editing,
                            day = route.plannedDate ?: AppleCalendarDates.today(),
                            newId = { NSUUID().UUIDString },
                            now = { AppleRecordingClock.now() },
                            exercisePicker = { selected, label, chip, choose ->
                                ExercisePicker(
                                    state,
                                    selected,
                                    choose,
                                    label,
                                    showExclusionNotice = true,
                                    modifier = if (chip) Modifier else Modifier.fillMaxWidth(),
                                    chip = chip,
                                )
                            },
                            setUnit = { session.services.settings.setting("mass.unit", it.name) },
                            savePlates = session.services.settings::plates,
                            save = { workout ->
                                // A workout logged for a planned day stays with that day when
                                // edited.
                                session.services.strength.saveStrength(
                                    workout,
                                    saved,
                                    if (editing == null) route.plannedDate
                                    else state.strengthPlannedDates[editing.id()],
                                )
                            },
                            delete =
                                editing?.let { workout ->
                                    {
                                        session.services.strength.deleteStrength(workout.id()) {
                                            draft.clear()
                                            nav.back(
                                                skipPrevious = IosRoute.StrengthRecord(workout.id())
                                            )
                                        }
                                    }
                                },
                            draft = draft,
                            source =
                                state.imports[editing?.id()]?.let {
                                    ImportedText.summary(it, AppleCalendarDates::label)
                                },
                            starts =
                                remember(state.gymProgramme, state.savedWorkouts, editing) {
                                    state.historicalStarts(
                                        editing?.let {
                                            CalendarDates.atOffset(it.startedAt(), it.offset())
                                        } ?: route.plannedDate ?: AppleCalendarDates.today(),
                                        editing?.id(),
                                    )
                                },
                            dateLabel = AppleCalendarDates::label,
                        )
                    }
                }
        }
        is IosRoute.Activity ->
            AppleRunDetails(session, route.activityId, presenter) { nav.open(IosRoute.Journey(it)) }
        IosRoute.Journeys ->
            JourneysScreen(session.services.journeys, rememberAppleJourneyLook(state)) {
                nav.open(IosRoute.Journey(it))
            }
        is IosRoute.Journey ->
            JourneyScreen(
                session.services.journeys,
                route.journeyId,
                rememberAppleJourneyLook(state),
                openRun = openActivity,
                open = { nav.open(IosRoute.Journey(it)) },
                gone = { nav.back() },
            )
        IosRoute.Home -> IosHome(session, state, nav, chrome, services)
    }
}

@Composable
private fun IosHome(
    session: AppleCoachSession<Unit>,
    state: CoachUiState,
    nav: IosScreenNavigator,
    chrome: IosChrome,
    services: IosShellServices,
) {
    // UX26-034: a launch returns to the setup step that was left, as Android's start screen does.
    LaunchedEffect(state.loading) {
        if (!state.loading && !services.setupResumeChecked) {
            services.setupResumeChecked = true
            if (state.goalSetupUnfinished() && session.recording.status.value == null)
                nav.open(IosRoute.Plan)
        }
    }
    // No Settings while choosing a first focus (as on Android).
    val firstRun = !state.loading && !state.busy && state.primaryFocus == null
    LaunchedEffect(firstRun) { chrome.setSettingsAvailable(!firstRun) }
    val record = { nav.open(IosRoute.Recording()) }
    val unfinished = rememberAppleUnfinishedWork(session, state)
    val openUnfinished: (org.racedaydreams.domain.presentation.UnfinishedWork.Kind) -> Unit = {
        nav.open(unfinishedRoute(it))
    }
    if (state.loading) {
        CoachPage { Text("Loading local training…") }
    } else if (firstRun) {
        SharedStartingPath(
            record = { session.services.settings.startingPath("record") { record() } },
            race = { session.services.settings.startingPath("race") { nav.open(IosRoute.Goals) } },
            // Home then offers a gym programme and an unplanned workout, as on Android.
            strength = { session.services.settings.primaryFocus(PrimaryFocus.STRENGTH) },
            hybrid = {
                session.services.settings.startingPath("hybrid") { nav.open(IosRoute.Goals) }
            },
            bouldering = {
                session.services.settings.primaryFocus(PrimaryFocus.STRENGTH) {
                    nav.open(IosRoute.Bouldering)
                }
            },
            restore = { nav.open(IosRoute.Settings) },
        )
    } else if (state.primaryFocus == PrimaryFocus.STRENGTH && state.strengthToday != null) {
        val today = AppleCalendarDates.today()
        SharedStrengthTodayScreen(
            requireNotNull(state.strengthToday),
            today,
            AppleCalendarDates.label(today),
            state.gymProgramme != null,
            open = { route ->
                nav.open(
                    when {
                        route.startsWith("strength/source/") ->
                            IosRoute.StrengthRecord(route.removePrefix("strength/source/"))
                        route == "gym" || route == "gym-programme-templates" -> IosRoute.Programmes
                        route == "exercises" || route == "strength/pbs" -> IosRoute.Exercises
                        route.startsWith("history") -> IosRoute.StrengthHistory
                        route == "strength/recovery" -> IosRoute.TrainingRecovery
                        route == "bouldering" -> IosRoute.Bouldering
                        route.startsWith("strength?date=") ->
                            IosRoute.StrengthLog(plannedDate = today)
                        else -> IosRoute.Gym()
                    }
                )
            },
            openSession = { nav.open(IosRoute.Calendar(strengthId = it)) },
            gymNow = { nav.open(IosRoute.Gym()) },
            week =
                WeekAtAGlance.nextSevenDays(
                    state,
                    today,
                    { KotlinxReminderCalendar.at(it, TimeZone.currentSystemDefault().id).date },
                    CalendarData::label,
                ),
            notes = {
                StrengthHomeNotes(
                    state,
                    today,
                    { route -> iosQuickRoute(state, route)?.let(nav::open) },
                    session.services.checkIns,
                )
            },
            partlyDoneThisWeek =
                org.racedaydreams.coach.StrengthPartialWeek.count(
                    state,
                    requireNotNull(state.strengthToday).weekStart(),
                ),
            unfinished = unfinished,
            openUnfinished = openUnfinished,
        )
    } else if (state.primaryFocus == PrimaryFocus.STRENGTH) {
        CoachPage { Text(state.error ?: "Loading strength training…") }
    } else {
        SharedHomeScreen(
            state = state,
            presentation = appleHomePresentation(state),
            strengthContent = { Text("Loading strength training…") },
            weekly = { nav.open(IosRoute.Weekly) },
            baseline = { nav.open(IosRoute.Baseline) },
            assessment = { nav.open(IosRoute.Assessment) },
            history = { nav.open(IosRoute.ActivityHistory) },
            plan = { nav.open(IosRoute.Plan) },
            workout = { nav.open(IosRoute.Calendar(workoutId = it)) },
            record = record,
            quick = { route -> iosQuickRoute(state, route)?.let(nav::open) },
            race = { nav.open(IosRoute.Race) },
            unfinished = unfinished,
            openUnfinished = openUnfinished,
            acknowledgeFeasibility = { session.services.settings.acknowledgeFeasibility(it) },
            noteActions = session.services.checkIns,
        )
    }
}

/** Home's quick links, as 0.22 mapped them. Null when the link no longer applies. */
internal fun iosQuickRoute(state: CoachUiState, route: String): IosRoute? =
    when {
        route.startsWith("execute/") -> {
            val version = state.currentPlan
            val prefix = "execute/${version?.id()}/"
            if (version != null && route.startsWith(prefix))
                IosRoute.Recording(workoutId = route.removePrefix(prefix))
            else null
        }
        route == "goals" -> IosRoute.Goals
        route == "races" -> IosRoute.Races
        route == "check-in" -> IosRoute.CheckIn
        route == "calendar" -> IosRoute.Calendar()
        route == "gym-programme-templates" -> IosRoute.Programmes
        route == "bouldering" -> IosRoute.Bouldering
        route.startsWith("strength/source/") ->
            IosRoute.StrengthRecord(route.removePrefix("strength/source/"))
        route.startsWith("activity/") -> IosRoute.Activity(route.removePrefix("activity/"))
        route.startsWith("gym/session/") -> {
            IosRoute.Calendar(strengthId = route.removePrefix("gym/session/"))
        }
        route.startsWith("strength?date=") ->
            IosRoute.Gym(AppleCalendarDates.parse(route.removePrefix("strength?date=")))
        route == "progress/trends" -> IosRoute.RunningTrends
        route == "achievements" -> IosRoute.Achievements
        route == "progress/weight" -> IosRoute.Body
        route == "strength/recovery" -> IosRoute.TrainingRecovery
        route == "gym-now" || route.startsWith("strength") -> IosRoute.Gym()
        else -> null
    }

@Composable
private fun IosHealthControls(
    session: AppleCoachSession<Unit>,
    services: IosShellServices,
    bodyOnly: Boolean,
) {
    val preferences = services.preferences
    val scope = rememberCoroutineScope()
    var workouts by remember { mutableStateOf(preferences.boolForKey(services.workoutKey)) }
    var weight by remember { mutableStateOf(preferences.boolForKey(services.weightKey)) }
    var height by remember { mutableStateOf(preferences.boolForKey(services.heightKey)) }
    var pending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val attempt by session.health.lastAttempt.collectAsState()
    val state by session.services.operations.state.collectAsState()
    fun import(fullHistory: Boolean) {
        pending = true
        message = null
        scope.launch {
            try {
                if (!bodyOnly && workouts) session.health.requestWorkoutReadAccess()
                val selected = services.metrics()
                if (selected.isNotEmpty()) session.health.requestBodyReadAccess(selected)
                if (bodyOnly) session.body.sync()
                else session.services.health.syncHealth(fullHistory)
                message =
                    "Apple Health shares only records you allow. A finished permission request does not confirm access."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                message = failure.message ?: "Could not request Apple Health access."
            } finally {
                pending = false
            }
        }
    }
    CoachCard {
        Text(
            "Apple Health",
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        Text("Choose what to read. Training and manual entry work without Apple Health.")
        if (!bodyOnly) {
            IosHealthChoice("Running workouts", workouts) {
                workouts = it
                preferences.setBool(it, services.workoutKey)
            }
        }
        IosHealthChoice("Weight", weight) {
            weight = it
            preferences.setBool(it, services.weightKey)
        }
        IosHealthChoice("Height", height) {
            height = it
            preferences.setBool(it, services.heightKey)
        }
        val ready = !pending && !state.busy
        Button(
            enabled = ready && ((!bodyOnly && workouts) || weight || height),
            onClick = { import(fullHistory = false) },
        ) {
            Text("Request access and import")
        }
        if (!bodyOnly && workouts) {
            Text(
                "Each import checks the last 12 weeks. Read older runs once if you want your full history here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(enabled = ready, onClick = { import(fullHistory = true) }) {
                Text("Import all past runs")
            }
        }
        // Announced when it changes, so a finished or failed import is heard as well as seen.
        Text(
            appleHealthStatusText(attempt, ::appleMoment) ?: "Nothing has been imported yet.",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        message?.let { Text(it) }
    }
}

@Composable
private fun IosHealthChoice(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

private val appleGoalPresentation =
    org.racedaydreams.coach.strength.GoalPresentation(
        AppleCalendarDates,
        { AppleRecordingClock.now() },
        AppleCalendarDates::label,
    )

/**
 * UX26-005: unfinished training, for Home and the Strength tab. Read again when any recovery owner
 * changes; a run being recorded now has its own bar.
 */
@Composable
private fun rememberAppleUnfinishedWork(
    session: AppleCoachSession<*>,
    state: CoachUiState,
): List<org.racedaydreams.domain.presentation.UnfinishedWork> {
    val retained by session.recording.recovery.collectAsState()
    val gym by session.gym.state.collectAsState()
    val climbing by session.bouldering.state.collectAsState()
    return rememberUnfinishedWork(
            { session.services.unfinishedWork() },
            state,
            retained,
            gym,
            climbing,
        )
        .filterNot { it.live }
}

private fun unfinishedRoute(
    kind: org.racedaydreams.domain.presentation.UnfinishedWork.Kind
): IosRoute =
    when (kind) {
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.RUN -> IosRoute.Recording()
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.STRENGTH -> IosRoute.Gym()
        org.racedaydreams.domain.presentation.UnfinishedWork.Kind.BOULDERING -> IosRoute.Bouldering
    }
