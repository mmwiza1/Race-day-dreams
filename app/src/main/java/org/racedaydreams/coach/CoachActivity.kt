package org.racedaydreams.coach

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.racedaydreams.coach.navigation.*
import org.racedaydreams.coach.strength.GymNowViewModel
import org.racedaydreams.coach.strength.StrengthProgrammeViewModel
import org.racedaydreams.coach.theme.DisciplineAppearance
import org.racedaydreams.coach.widgets.TrainingWidget
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.health.HealthConnectGateway
import org.racedaydreams.widgets.TrainingWidgets

/** Modern shell; the established goal form remains an AndroidView during incremental migration. */
class CoachActivity : ComponentActivity() {
    private lateinit var model: CoachViewModel
    // All gym destinations share one session coordinator, created only when Strength needs it.
    private val typedDrafts by lazy { org.racedaydreams.data.TypedDraftStore(this) }
    private val gymModel by lazy { ViewModelProvider(this)[GymNowViewModel::class.java] }
    private val boulderingModel by lazy {
        ViewModelProvider(this)[org.racedaydreams.coach.climbing.BoulderingViewModel::class.java]
            .also { it.coordinator.onChanged = model::refresh }
    }
    private val programmeModel by lazy {
        ViewModelProvider(this)[StrengthProgrammeViewModel::class.java]
    }
    private var hasResumed = false
    private val processForeground =
        object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                model.healthOperations.foregroundChanged(true)
                model.healthSignals.foreground()
                model.gymImport.foreground()
            }

            override fun onStop(owner: LifecycleOwner) =
                model.healthOperations.foregroundChanged(false)
        }
    /** Set when the "update available" notification opened the app. */
    private val openUpdatesRequest = mutableStateOf(false)
    /** H22-02: the workout a tapped reminder asked for, until the app has opened it once. */
    private val reminderRequest = mutableStateOf<String?>(null)
    private val widgetRequest = mutableStateOf<TrainingWidget.Destination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!RoomToOpen.available(noBackupFilesDir)) {
            setContent {
                org.racedaydreams.coach.theme.RaceDayTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.safeDrawingPadding()) {
                            FullPhonePage {
                                finish()
                                startActivity(intent)
                            }
                        }
                    }
                }
            }
            return
        }
        model = ViewModelProvider(this)[CoachViewModel::class.java]
        ProcessLifecycleOwner.get().lifecycle.addObserver(processForeground)
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_DATA_DELETED, false))
            model.restoreOutcome.value = org.racedaydreams.domain.presentation.DeletionText.DONE
        // A recreated activity restores its own navigation; its original intent is not replayed.
        val updates = intent.consumeOpenUpdates()
        val reminder = ReminderNavigation.consume(intent)
        if (savedInstanceState == null) {
            openUpdatesRequest.value = updates
            reminderRequest.value = reminder
            widgetRequest.value = TrainingWidgets.consume(intent)
        }
        setContent {
            org.racedaydreams.coach.theme.RaceDayTheme {
                Surface(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(
                        LocalTypedDrafts provides typedDrafts,
                        LocalExerciseThumbnail provides { ExerciseLibraryThumbnail(it) },
                    ) {
                        CoachApp(
                            model,
                            { gymModel },
                            { programmeModel },
                            { boulderingModel },
                            openUpdatesRequest,
                            reminderRequest,
                            widgetRequest,
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The full-phone page must not open the database, which this check reads (C1-35).
        if (!::model.isInitialized) return
        // At most a daily check, only for builds signed with the release key; never a background
        // job.
        org.racedaydreams.update.AppUpdateCoordinator.get(this).onAppStarted()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A later unrelated intent never clears a request that has not been handled yet.
        if (intent.consumeOpenUpdates()) openUpdatesRequest.value = true
        ReminderNavigation.consume(intent)?.let { reminderRequest.value = it }
        TrainingWidgets.consume(intent)?.let { widgetRequest.value = it }
    }

    override fun onStop() {
        if (::model.isInitialized) model.flushDraft()
        super.onStop()
    }

    override fun onDestroy() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processForeground)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        // Recheck permissions and data after returning from Android settings or a document picker.
        if (hasResumed && ::model.isInitialized) model.refresh()
        hasResumed = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachApp(
    model: CoachViewModel,
    gymModel: () -> GymNowViewModel,
    programmeModel: () -> StrengthProgrammeViewModel,
    boulderingModel: () -> org.racedaydreams.coach.climbing.BoulderingViewModel,
    openUpdates: MutableState<Boolean> = mutableStateOf(false),
    reminder: MutableState<String?> = mutableStateOf(null),
    widget: MutableState<TrainingWidget.Destination?> = mutableStateOf(null),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val snackbars = remember { SnackbarHostState() }
    val context = LocalContext.current
    var runSnapshot by rememberSaveable { mutableStateOf<String?>(null) }
    var resetDialog by rememberSaveable { mutableStateOf(false) }
    var restoreUri by rememberSaveable { mutableStateOf<String?>(null) }
    val permissions =
        rememberLauncherForActivityResult(
            model.health.permissionContract(),
            model::permissionResult,
        )
    val export =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) {
            if (it != null) model.exportBackup(it)
        }
    val exportComplete =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/zip")
        ) {
            if (it != null) model.exportCompleteBackup(it)
        }
    val restore =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            restoreUri = it?.toString()
        }
    val connect: (Boolean, Boolean) -> Unit = { heartRate, history ->
        val requested = HealthConnectGateway.BASELINE_PERMISSIONS.toMutableSet()
        if (heartRate) requested.addAll(HealthConnectGateway.OPTIONAL_PERMISSIONS)
        if (history && state.healthHistoryAvailable)
            requested.add(HealthConnectGateway.HISTORY_PERMISSION)
        permissions.launch(requested)
    }
    val providerUpdate: () -> Unit = {
        try {
            context.startActivity(model.health.providerUpdateIntent())
        } catch (_: ActivityNotFoundException) {
            model.refresh()
        }
    }
    val providerSettings: () -> Unit = {
        try {
            context.startActivity(model.health.settingsIntent())
        } catch (_: ActivityNotFoundException) {
            model.refresh()
        }
    }

    LaunchedEffect(state.message, state.error) {
        (state.error ?: state.message)?.let {
            snackbars.showSnackbar(it)
            model.dismissMessage()
        }
    }
    LaunchedEffect(state.savedProfileRevision) {
        if (state.savedProfileRevision > 0 && state.profile != null) {
            nav.navigate("home") {
                popUpTo(nav.graph.id) { inclusive = true }
                launchSingleTop = true
            }
            // FUNC-01: a first HYROX goal continues with the race itself.
            if (state.profile?.needsHyroxRace() == true) nav.navigate("races")
            model.acknowledgeProfileSaved(state.savedProfileRevision)
        }
    }
    LaunchedEffect(state.profile, state.loading, state.primaryFocus, route) {
        if (
            !state.loading &&
                state.profile == null &&
                state.primaryFocus != PrimaryFocus.STRENGTH &&
                route == "plan"
        ) {
            nav.navigate("baseline") { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }

    if (state.loading) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
            Text("Loading your local training information…", Modifier.padding(top = 16.dp))
        }
        return
    }

    // Profile/review changes navigate explicitly. Rebuilding this graph while a runner is
    // typing would recreate the retained goal form and can discard the current interaction.
    val startDestination = rememberSaveable {
        when {
            org.racedaydreams.recording.RunRecordingService.running.value -> "record-run"
            state.primaryFocus == PrimaryFocus.STRENGTH -> "home"
            state.profile != null -> "home"
            state.startingPath == "record" -> "home"
            // UX26-034: setup resumes at the step that was left, with its answers.
            state.draft != null || state.baselineReviewed -> "goals"
            state.startingPath in listOf("race", "hybrid") -> "baseline"
            else -> "welcome"
        }
    }

    // The update notification opens Settings once the navigation graph exists. Before Part 5C this
    // effect ran while the app was still loading and navigating crashed (no graph was set yet).
    // Loading alone is not enough: the NavHost sets its graph when the shell's content is laid
    // out, which can come after this effect starts (seen on the optimised build, Part 5D). Wait
    // for the graph's first destination before clearing the request, which restarts this effect.
    LaunchedEffect(openUpdates.value) {
        if (openUpdates.value) {
            nav.currentBackStackEntryFlow.first()
            openUpdates.value = false
            // Open the section that holds App updates, as the notification text says.
            model.settingsSection.value = SettingsCategory.UPDATES.tag
            nav.navigate("settings") { launchSingleTop = true }
        }
    }

    // H22-02: open a tapped reminder's workout once the local state has loaded. The workout is
    // resolved against the current plan; if it is no longer there, Today opens with a short note,
    // never another workout. Nothing is started, completed or changed.
    // Clearing the request restarts this effect, so the note is shown from the screen's own scope.
    val reminderScope = rememberCoroutineScope()
    LaunchedEffect(reminder.value) {
        val workoutId = reminder.value ?: return@LaunchedEffect
        nav.currentBackStackEntryFlow.first() // the graph exists, as for the update request above
        reminder.value = null
        val route = ReminderNavigation.route(state.currentPlan, workoutId)
        if (route != null) nav.navigate(route) { launchSingleTop = true }
        else {
            nav.navigate("home") { launchSingleTop = true }
            reminderScope.launch { snackbars.showSnackbar(ReminderNavigation.UNAVAILABLE) }
        }
    }

    LaunchedEffect(widget.value) {
        val request = widget.value ?: return@LaunchedEffect
        val ready = model.state.first { !it.loading }
        nav.currentBackStackEntryFlow.first()
        val target = TrainingWidget.resolve(ready, request)
        if (request.id != null && target.id == null) {
            org.racedaydreams.domain.diagnostics.Diagnostics.record(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.WIDGETS,
                "widget_open",
                org.racedaydreams.domain.diagnostics.DiagnosticOutcome.PARTIAL,
                stage = "resolve",
                context = mapOf("discipline" to request.discipline?.name),
            )
        }
        val destination =
            when (target.discipline) {
                TrainingWidget.Discipline.RUNNING ->
                    target.id?.let(ReminderNavigation::workoutRoute) ?: "plan"
                TrainingWidget.Discipline.STRENGTH ->
                    target.id?.let { "gym/session/${Uri.encode(it)}" } ?: "strength"
                TrainingWidget.Discipline.BOULDERING -> "bouldering"
                TrainingWidget.Discipline.RACE -> "races"
                TrainingWidget.Discipline.CALENDAR -> "calendar"
                else ->
                    if (ready.profile == null && ready.primaryFocus == null) startDestination
                    else "home"
            }
        nav.navigate(destination) { launchSingleTop = true }
        widget.value = null
    }

    val backDispatcher =
        androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val useRail = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 480
    CoachShell(
        route = route,
        useRail = useRail,
        snackbars = snackbars,
        selectTab = { destination -> nav.selectTab(destination) },
        // Same as the system Back (C-03): screens step out of their sub-sections first.
        onBack = { appBarBack(backDispatcher, nav) },
        onSettings = { nav.navigate("settings") },
        measure = entry?.arguments?.getString("measure"),
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (state.busy)
                state.busyLabel?.let { Column(Modifier.padding(16.dp)) { CoachLoading(it) } }
                    ?: CoachBusy("Updating your training")
            if (state.error != null && state.profile == null && state.activities.isEmpty()) {
                Text(state.error!!, Modifier.padding(16.dp))
                Row(Modifier.padding(horizontal = 16.dp)) {
                    TextButton(onClick = { model.refresh() }) { Text("Try again") }
                    TextButton(onClick = { resetDialog = true }) { Text("Delete local data") }
                }
            }
            DisciplineAppearance(
                state.disciplineColours,
                routeDiscipline(route),
                Modifier.weight(1f),
            ) {
                NavHost(
                    navController = nav,
                    startDestination = startDestination,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    homeGraph({ state }, model, nav)
                    runningGraph(
                        { state },
                        model,
                        nav,
                        { runSnapshot },
                        startSpontaneous = { snapshot ->
                            runSnapshot = snapshot
                            nav.navigate("spontaneous-run")
                        },
                        connect = connect,
                        providerUpdate = providerUpdate,
                        gymModel = gymModel,
                    )
                    strengthGraph({ state }, model, nav, gymModel, programmeModel, boulderingModel)
                    progressGraph(
                        { state },
                        model,
                        nav,
                        requestBodyPermissions = {
                            permissions.launch(HealthConnectGateway.BODY_PERMISSIONS)
                        },
                        boulderingModel = boulderingModel,
                    )
                    settingsGraph(
                        { state },
                        model,
                        nav,
                        connect,
                        providerUpdate,
                        providerSettings,
                        exportBackup = { export.launch("race-day-dreams-backup.json") },
                        exportComplete = {
                            exportComplete.launch("race-day-dreams-complete-backup.zip")
                        },
                        restoreBackup = {
                            restore.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/json",
                                    "text/plain",
                                    "application/octet-stream",
                                )
                            )
                        },
                        requestReset = { resetDialog = true },
                        requestWeightPermission = {
                            permissions.launch(setOf(HealthConnectGateway.WEIGHT_PERMISSION))
                        },
                    )
                }
            }
        }
    }
    if (resetDialog)
        DeleteDataDialog(
            org.racedaydreams.domain.presentation.DeletionText.Platform.ANDROID,
            // Nothing readable is left to back up when the app could not load it.
            backup =
                if (state.error != null && state.profile == null && state.activities.isEmpty()) null
                else {
                    {
                        resetDialog = false
                        export.launch("race-day-dreams-backup.json")
                    }
                },
            delete = {
                resetDialog = false
                model.reset()
            },
            cancel = { resetDialog = false },
        )
    // Every screen and draft of the deleted data goes with its activity; the new one starts at the
    // first page and says what happened.
    val deleted by model.dataDeleted.collectAsState()
    val activity = LocalContext.current
    LaunchedEffect(deleted) {
        if (deleted)
            activity.startActivity(
                android.content
                    .Intent(activity, CoachActivity::class.java)
                    .putExtra(EXTRA_DATA_DELETED, true)
                    .addFlags(
                        android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
            )
    }
    val restoreOutcome by model.restoreOutcome.collectAsState()
    restoreOutcome?.let { outcome ->
        AlertDialog(
            // UX26-022: a stray tap beside the result must not hide it; OK and Back close it.
            properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = false),
            onDismissRequest = { model.dismissRestoreOutcome() },
            title = { Text(outcome.title) },
            text = { Text(outcome.detail) },
            confirmButton = {
                TextButton(onClick = { model.dismissRestoreOutcome() }) { Text("OK") }
            },
        )
    }
    if (restoreUri != null)
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("Replace local app data from this backup?") },
            text = {
                Text(
                    "The file is checked before anything changes. A successful restore replaces this app’s current local data; a complete backup also adds its detailed recordings. Health Connect records can be imported again. Export your current data first if you want to keep it."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = restoreUri
                        restoreUri = null
                        if (uri != null) model.restoreBackup(android.net.Uri.parse(uri))
                    }
                ) {
                    Text("Check and replace")
                }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("Cancel") } },
        )
}

private const val EXTRA_DATA_DELETED = "org.racedaydreams.DATA_DELETED"

/** True once for an intent from the update notification; the extra is removed after reading. */
private fun android.content.Intent?.consumeOpenUpdates(): Boolean {
    val key = org.racedaydreams.update.AppUpdateCoordinator.EXTRA_OPEN_UPDATES
    if (this == null || !getBooleanExtra(key, false)) return false
    removeExtra(key)
    return true
}

private fun routeDiscipline(route: String?): ColourDiscipline? {
    val root = route?.substringBefore('/')?.substringBefore('?')
    return when {
        root == "progress" -> ColourDiscipline.PROGRESS
        root == "settings" -> ColourDiscipline.SETTINGS
        root == "bouldering" -> ColourDiscipline.BOULDERING
        root?.startsWith("gym") == true ||
            root?.startsWith("strength") == true ||
            root == "exercise" ||
            root == "exercises" -> ColourDiscipline.STRENGTH
        root in
            setOf(
                "plan",
                "running-plan",
                "weekly",
                "workout",
                "activity",
                "record-run",
                "execute",
                "spontaneous-run",
                "run-now",
                "race",
                "races",
                "race-run",
                "baseline",
                "assessment",
                "manual",
                "goals",
            ) -> ColourDiscipline.RUNNING
        else -> null
    }
}
