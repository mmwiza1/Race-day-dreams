package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.racedaydreams.coach.CoachCard
import org.racedaydreams.coach.CoachPage
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.DeleteDataAction
import org.racedaydreams.coach.DeleteDataDialog
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.SettingsCategory
import org.racedaydreams.coach.SettingsIntroduction
import org.racedaydreams.coach.SettingsPageLink
import org.racedaydreams.coach.SettingsSection
import org.racedaydreams.coach.SharedBackupSettings
import org.racedaydreams.coach.SharedPrimaryFocusSettings
import org.racedaydreams.coach.SharedReminderSettings
import org.racedaydreams.coach.diagnostics.AppleDiagnostics
import org.racedaydreams.coach.documents.AppleBackupDocuments
import org.racedaydreams.domain.presentation.DeletionText
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.domain.storage.DetailRetention
import org.racedaydreams.recording.AppleRecordingDiagnostics
import org.racedaydreams.storage.LocalBackupOperations.ReviewedBackup
import org.racedaydreams.storage.SqliteRecordingInventory
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController

/**
 * UI tests only: `RDD_UI_TEST_BACKUP` (`valid` or `damaged`) stands in for a file chosen in the
 * system picker. Reviewing, confirming and restoring it are the real steps.
 */
private fun uiTestBackup(): String? =
    if (isUiTestLaunch()) NSProcessInfo.processInfo.environment["RDD_UI_TEST_BACKUP"] as? String
    else null

/** iOS settings content wired to the real session and system document picker. */
@Composable
fun AppleSettingsScreen(
    session: AppleCoachSession<*>,
    presenter: UIViewController,
    onRestore: (ReviewedBackup) -> Unit,
    onRestoreFailed: (String?) -> Unit,
    lastOpened: MutableState<String?>? = null,
    openWidgets: () -> Unit = {},
    openExercises: () -> Unit = {},
    openJourneys: () -> Unit = {},
    deleteData: () -> Unit = {},
    training: @Composable () -> Unit = {},
    health: @Composable () -> Unit = {},
) {
    val state by session.services.operations.state.collectAsState()
    val reminderFailure by session.platform.reminderFailure.collectAsState()
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var diagnosticPreview by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var diagnosticRuns by remember { mutableStateOf<List<JsonObject>?>(null) }
    fun previewReport(run: JsonObject? = null) {
        scope.launch {
            try {
                diagnosticPreview =
                    session.backupDocuments.diagnosticPreview(
                        state.healthAvailability,
                        session.recording.permission.value,
                        session.recording.preciseLocationGranted(),
                        session.health.lastAttempt.value,
                        // Choices and yes/no facts only, as on Android.
                        mapOf(
                            "massUnit" to state.massUnit.name,
                            "calendarView" to state.calendarView,
                            "reminderMode" to state.reminderPreferences.mode.name,
                            "milestonesEnabled" to state.milestonesEnabled,
                            "hasProfile" to (state.profile != null),
                            "hasRunningPlan" to (state.currentPlan != null),
                            "hasGymProgramme" to (state.gymProgramme != null),
                        ),
                        run,
                        session.healthSignals::diagnostics,
                    )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = "Could not prepare the diagnostic report."
            }
        }
    }

    fun export(kind: AppleBackupDocuments.Kind) {
        if (exporting) return
        exporting = true
        message = null
        scope.launch {
            try {
                session.backupDocuments.export(kind, presenter) { outcome ->
                    exporting = false
                    message =
                        when (outcome) {
                            AppleBackupDocuments.Outcome.SAVED ->
                                "Backup saved. Keep it somewhere you trust."
                            AppleBackupDocuments.Outcome.CANCELLED -> "Backup export cancelled."
                        }
                }
            } catch (cancelled: CancellationException) {
                exporting = false
                throw cancelled
            } catch (failure: Exception) {
                exporting = false
                message = failure.message ?: "Could not export the backup."
            }
        }
    }

    var importing by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf<ReviewedBackup?>(null) }

    fun dismissReview() {
        val previous = reviewed
        reviewed = null
        previous?.close()
    }
    DisposableEffect(Unit) { onDispose { dismissReview() } }

    fun importApp() {
        importing = true
        message = null
        try {
            val choose: ((NSURL?) -> Unit) -> Unit = { selected ->
                val prepared = uiTestBackup()
                if (prepared == null) session.backupDocuments.chooseBackup(presenter, selected)
                else
                    scope.launch {
                        selected(session.backupDocuments.stageForUiTest(prepared == "damaged"))
                    }
            }
            choose { url ->
                if (url == null) importing = false
                else
                    scope.launch {
                        try {
                            reviewed = session.backupDocuments.review(url)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            // A parser's position and token text means nothing to a person.
                            onRestoreFailed(
                                failure.message.takeUnless {
                                    failure is kotlinx.serialization.SerializationException
                                }
                            )
                        } finally {
                            importing = false
                        }
                    }
            }
        } catch (failure: Exception) {
            importing = false
            message = failure.message ?: "Could not open the backup picker."
        }
    }

    reviewed?.let { backup ->
        val explanation =
            "Backup created ${backup.createdAt}. Restoring replaces your current app data with this backup. " +
                (if (backup.includesRecordings) "This backup includes detailed recordings. "
                else "") +
                "Finish any open run or gym workout first."
        val restore = {
            reviewed = null
            onRestore(backup)
        }
        DestructiveConfirmation(
            "Replace app data?",
            explanation,
            "Replace app data",
            "Cancel",
            restore,
            ::dismissReview,
        ) {
            AlertDialog(
                onDismissRequest = ::dismissReview,
                title = { Text("Replace app data?") },
                text = { Text(explanation) },
                confirmButton = { TextButton(onClick = restore) { Text("Replace app data") } },
                dismissButton = { TextButton(onClick = ::dismissReview) { Text("Cancel") } },
            )
        }
    }

    CoachPage {
        // The native navigation bar titles this sheet (N23-23); no second "Settings" heading.
        SettingsIntroduction()
        SettingsSection(SettingsCategory.TRAINING, lastOpened) {
            SharedPrimaryFocusSettings(state) { session.services.settings.primaryFocus(it) }
            org.racedaydreams.coach.SharedPreparationSettings(
                session.services.preparation,
                enabled = !state.busy,
            )
            org.racedaydreams.coach.strength.TrainingPlacesRow(session.services.trainingPlaces)
            training()
            AppleScheduleSettings(session.runningSupport)
            org.racedaydreams.coach.journeys.JourneysRow(openJourneys)
            org.racedaydreams.coach.journeys.DreamRouteSettings(session.runningSupport)
        }
        SettingsSection(SettingsCategory.HEALTH, lastOpened) { health() }
        SettingsSection(SettingsCategory.REMINDERS, lastOpened) { AppleReminders(session, state) }
        SettingsSection(SettingsCategory.APPEARANCE, lastOpened) {
            CoachCard {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                Text("Follows your iPhone's light or dark appearance and text size.")
            }
            org.racedaydreams.coach.theme.DisciplineColourSettings(
                state.disciplineColours,
                state.busy,
                session.services.settings::colour,
            )
        }
        SettingsPageLink(SettingsCategory.WIDGETS, openWidgets)
        org.racedaydreams.coach.GlossarySettingsRow()
        SettingsPageLink(SettingsCategory.EXERCISES, openExercises)
        SettingsSection(SettingsCategory.DATA, lastOpened) {
            SharedBackupSettings(
                busy = state.busy || exporting || importing,
                restore = ::importApp,
                export = { export(AppleBackupDocuments.Kind.APP) },
                completeExport = { export(AppleBackupDocuments.Kind.COMPLETE) },
                description =
                    "The app backup saves your goals, workouts and settings. " +
                        "The complete backup also includes detailed recordings still on this device. " +
                        "These backups are not encrypted by the app. Keep them somewhere you trust.",
            )
            TextButton(
                enabled = !importing && !exporting && !state.busy,
                onClick = {
                    importing = true
                    message = null
                    try {
                        session.backupDocuments.chooseGpx(presenter) { url ->
                            if (url == null) importing = false
                            else
                                scope.launch {
                                    try {
                                        session.backupDocuments.importGpx(url)
                                        session.services.operations.refresh()
                                        message = "The GPX run is available in history."
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        message =
                                            failure.message ?: "Could not import the GPX track."
                                    } finally {
                                        importing = false
                                    }
                                }
                        }
                    } catch (failure: Exception) {
                        importing = false
                        message = failure.message ?: "Could not open the GPX picker."
                    }
                },
            ) {
                Text("Import recorded route (GPX)")
            }
            AppleRecordingStorage(session.backupDocuments)
            // Diagnostics as on Android: a quiet panel with one main action and report rows.
            org.racedaydreams.coach.Panel {
                Text(
                    "Diagnostics",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
                Text(
                    "Diagnostics show device, app and permission information, plus a short history of recent imports, recordings and errors on this iPhone. Health records, routes and workout details are never included. You review the report before anything is exported.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                org.racedaydreams.coach.PrimaryAction(
                    null,
                    "Review diagnostics",
                    Glyph.LIST,
                    enabled = !exporting,
                ) {
                    previewReport()
                }
                OutlinedButton(
                    onClick = {
                        diagnosticRuns =
                            if (diagnosticRuns == null) AppleRecordingDiagnostics.recent() else null
                    },
                    enabled = !exporting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        if (diagnosticRuns == null) "Find recording troubleshooting reports"
                        else "Hide recording reports"
                    )
                }
                diagnosticRuns?.let { runs ->
                    if (runs.isEmpty()) Text("No troubleshooting reports are available yet.")
                    if (runs.isNotEmpty())
                        org.racedaydreams.coach.ActionGroup(null) {
                            runs.forEach { run ->
                                org.racedaydreams.coach.ActionRow(
                                    "Review recording from ${run["startedAt"]?.jsonPrimitive?.content.orEmpty()}"
                                ) {
                                    previewReport(run)
                                }
                            }
                        }
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    enabled = !exporting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Clear diagnostic history")
                }
            }
            if (confirmClear) {
                val explanation =
                    "This removes the troubleshooting history and recording reports kept on this iPhone. Activities, settings, programmes and personal bests are not affected."
                val clear = {
                    confirmClear = false
                    AppleDiagnostics.clear { AppleRecordingDiagnostics.clear() }
                    diagnosticRuns = null
                    message = "Diagnostic history cleared."
                }
                DestructiveConfirmation(
                    "Clear diagnostic history?",
                    explanation,
                    "Clear",
                    "Cancel",
                    clear,
                    { confirmClear = false },
                ) {
                    AlertDialog(
                        onDismissRequest = { confirmClear = false },
                        title = { Text("Clear diagnostic history?") },
                        text = { Text(explanation) },
                        confirmButton = { TextButton(onClick = clear) { Text("Clear") } },
                        dismissButton = {
                            TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
                        },
                    )
                }
            }
            diagnosticPreview?.let { report ->
                org.racedaydreams.coach.DiagnosticReview(
                    report,
                    dismiss = { diagnosticPreview = null },
                ) {
                    if (!state.busy && !importing && !exporting) {

                        diagnosticPreview = null
                        exporting = true
                        scope.launch {
                            try {
                                session.backupDocuments.exportDiagnostics(report, presenter) {
                                    outcome ->
                                    exporting = false
                                    message =
                                        when (outcome) {
                                            AppleBackupDocuments.Outcome.SAVED ->
                                                "Diagnostic report saved."
                                            AppleBackupDocuments.Outcome.CANCELLED ->
                                                "Diagnostic export cancelled."
                                        }
                                }
                            } catch (cancelled: CancellationException) {
                                exporting = false
                                throw cancelled
                            } catch (_: Exception) {
                                exporting = false
                                message = "Could not export the diagnostic report."
                            }
                        }
                    }
                }
            }
            DeleteDataAction(!state.busy && !exporting && !importing) { confirmDelete = true }
            if (confirmDelete)
                DeleteDataDialog(
                    DeletionText.Platform.IPHONE,
                    backup = {
                        confirmDelete = false
                        export(AppleBackupDocuments.Kind.APP)
                    },
                    delete = {
                        confirmDelete = false
                        deleteData()
                    },
                    cancel = { confirmDelete = false },
                )
        }
        SettingsSection(SettingsCategory.PRIVACY, lastOpened) { ApplePrivacyAndLicences() }
        SettingsSection(SettingsCategory.UPDATES, lastOpened) { AppleVersion() }
        val feedback = message ?: state.error ?: state.message ?: reminderFailure
        if (feedback != null) {
            Text(feedback, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

/** iPhone's part of the shared reminder form: asking to notify, and where to change it. */
@Composable
private fun AppleReminders(session: AppleCoachSession<*>, state: CoachUiState) {
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }
    SharedReminderSettings(
        state,
        TimeZone.currentSystemDefault().id,
        notice,
        save = { chosen ->
            notice = null
            scope.launch {
                val allowed =
                    chosen.mode == ReminderSettings.Mode.DISABLED ||
                        try {
                            session.reminders.requestPermission()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            false
                        }
                if (!allowed)
                    notice =
                        "Notifications are turned off for this app, so reminders stay disabled. Allow them in your iPhone's settings, then save again."
                session.services.settings.saveReminderPreferences(
                    if (allowed) chosen else chosen.copy(mode = ReminderSettings.Mode.DISABLED)
                )
            }
        },
        openNotificationSettings = {
            NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
            }
        },
    )
}

/** An iPhone app cannot fetch or install its own update, so this says what is installed and how. */
@Composable
private fun AppleVersion() {
    val bundle = NSBundle.mainBundle
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString")
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion")
    CoachCard {
        Text(
            "App updates",
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        Text("Installed: $version (build $build)")
        Text(
            "The app does not check for updates on iPhone. New versions are on the project's release page. Install one the same way you installed this one; your data stays."
        )
        OutlinedButton(
            {
                NSURL.URLWithString(RELEASES)?.let {
                    UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
                }
            },
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Open release page")
        }
    }
}

private const val RELEASES = "https://github.com/mmwiza1/Race-day-dreams/releases/tag/development"

@Composable
private fun AppleRecordingStorage(documents: AppleBackupDocuments) {
    var expanded by remember { mutableStateOf(false) }
    var usage by remember { mutableStateOf<SqliteRecordingInventory.Usage?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    LaunchedEffect(expanded, documents) {
        if (expanded) {
            usage = null
            unavailable = false
            try {
                usage = documents.recordingInventory().usage
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                unavailable = true
            }
        }
    }
    TextButton(
        onClick = { expanded = !expanded },
        modifier =
            Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
    ) {
        Text("Recording storage")
    }
    if (expanded) {
        val current = usage
        when {
            unavailable ->
                Text(
                    "Recording storage is temporarily unavailable. Close and reopen this section to try again."
                )
            current == null -> Text("Checking recording storage…")
            else -> {
                AppleRetentionPreferences(documents) { usage = it }
                Text("${current.activityRows} activity summaries saved")
                Text(
                    "${current.pointRows} recorded points and ${current.eventRows} recording events"
                )
                Text("Detailed recording content: ${current.detailPayloadBytes} bytes")
                Text(
                    "This counts stored recording content. Database files, backups and other app data use additional space."
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppleRetentionPreferences(
    documents: AppleBackupDocuments,
    onInventory: (SqliteRecordingInventory.Usage) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var preferences by remember { mutableStateOf<DetailRetention.Preferences?>(null) }
    var selected by remember { mutableStateOf(DetailRetention.Policy.KEEP_FOREVER) }
    var preview by remember { mutableStateOf<DetailRetention.Preview?>(null) }
    var confirming by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var cleanupReview by remember { mutableStateOf<DetailRetention.Preview?>(null) }
    var cleanupStatus by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        val saved = documents.retentionPreferences()
        preferences = saved
        selected = saved.policy()
    }
    fun operate(action: suspend () -> Unit) {
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error =
                    "Could not access retention settings. Try again when other data operations finish."
            } finally {
                busy = false
            }
        }
    }
    LaunchedEffect(documents) { operate { load() } }

    Text("Detailed recording retention")
    val saved = preferences
    if (saved != null) {
        Text("Saved choice: ${retentionLabel(saved.policy())}")
        if (saved.choice() == DetailRetention.Choice.EXISTING_UNREVIEWED) {
            Text("Your existing recordings are protected until you review a retention choice.")
        }
        Text(
            "A shorter choice can make old map routes and detailed sensor readings eligible for future cleanup. Workout summaries and training history stay."
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailRetention.Policy.entries.forEach { policy ->
                FilterChip(
                    selected = selected == policy,
                    onClick = {
                        selected = policy
                        preview = null
                    },
                    label = { Text(retentionLabel(policy)) },
                    enabled = !busy,
                )
            }
        }
        TextButton(onClick = { confirming = true }, enabled = !busy) {
            Text("Review retention choice")
        }
        TextButton(
            onClick = { operate { preview = documents.previewRetention(selected) } },
            enabled = !busy,
        ) {
            Text("Preview eligible detail")
        }
    } else if (error != null) {
        TextButton(onClick = { operate { load() } }, enabled = !busy) {
            Text("Retry retention settings")
        }
    }
    preview?.let { inspected ->
        Text(
            "${inspected.recordings().size} finished recordings eligible for the selected policy. ${inspected.points()} recorded points and ${inspected.events()} events."
        )
        if (
            saved != null &&
                saved.choice() != DetailRetention.Choice.EXISTING_UNREVIEWED &&
                saved.policy() == inspected.policy() &&
                inspected.recordings().isNotEmpty()
        ) {
            TextButton(onClick = { cleanupReview = inspected }, enabled = !busy) {
                Text("Review removal")
            }
        }
    }
    cleanupStatus?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    cleanupReview?.let { inspected ->
        val explanation =
            "Remove GPS routes and sensor detail from ${inspected.recordings().size} finished recordings? Saved summaries, personal bests and training history stay. Removed detail can only be restored from a compatible backup that contains it."
        val removeDetail = {
            cleanupReview = null
            preview = null
            cleanupStatus = null
            operate {
                var removed = 0
                try {
                    documents.cleanRetention(inspected) {
                        removed = it
                        cleanupStatus = "Removed detail from $removed recordings so far."
                    }
                    cleanupStatus =
                        "Removed detail from $removed recordings. Saved summaries and training history remain."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    cleanupStatus =
                        "Cleanup stopped after $removed recordings. Finish any open run or data operation, then check a fresh preview."
                }
                onInventory(documents.recordingInventory().usage)
            }
        }
        DestructiveConfirmation(
            "Remove detailed recordings?",
            explanation,
            "Remove recording detail",
            "Cancel",
            removeDetail,
            { cleanupReview = null },
        ) {
            AlertDialog(
                onDismissRequest = { cleanupReview = null },
                title = { Text("Remove detailed recordings?") },
                text = { Text(explanation) },
                confirmButton = {
                    TextButton(onClick = removeDetail) { Text("Remove recording detail") }
                },
                dismissButton = {
                    TextButton(onClick = { cleanupReview = null }) { Text("Cancel") }
                },
            )
        }
    }
    error?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Save ${retentionLabel(selected)}?") },
            text = {
                Text(
                    "With a shorter policy, future cleanup can permanently remove detailed routes and sensor readings. Saving this choice does not delete any recordings."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        operate {
                            documents.acknowledgeRetention(selected)
                            load()
                        }
                    }
                ) {
                    Text("Save retention choice")
                }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Cancel") } },
        )
    }
}

private fun retentionLabel(policy: DetailRetention.Policy): String =
    when (policy) {
        DetailRetention.Policy.LAST_24_MONTHS -> "24 months"
        DetailRetention.Policy.LAST_5_YEARS -> "5 years"
        DetailRetention.Policy.KEEP_FOREVER -> "Keep forever"
    }
