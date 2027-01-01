package org.racedaydreams.coach

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.R
import org.racedaydreams.domain.reminders.QuietWindow
import org.racedaydreams.domain.reminders.ReminderSettings

@Composable
fun SettingsScreen(
    state: CoachUiState,
    model: CoachViewModel,
    historyAvailable: Boolean,
    connect: (Boolean, Boolean) -> Unit,
    providerUpdate: () -> Unit,
    providerSettings: () -> Unit,
    editGoals: () -> Unit,
    reviewBaseline: () -> Unit,
    shoes: () -> Unit,
    export: () -> Unit,
    restore: () -> Unit,
    reset: () -> Unit,
    weightPermissions: () -> Unit = {},
    healthContext: () -> Unit = {},
    storage: (() -> Unit)? = null,
    widgets: () -> Unit = {},
    exercises: () -> Unit = {},
    journeys: () -> Unit = {},
    exportComplete: (() -> Unit)? = null,
) = CoachPage {
    SettingsIntroduction()
    val context = LocalContext.current
    var showLicence by rememberSaveable { mutableStateOf(false) }
    var noticeAsset by rememberSaveable { mutableStateOf<String?>(null) }
    AppUpdatesSettings(card = false)

    SettingsSection(SettingsCategory.TRAINING, model.settingsSection) {
        SharedPrimaryFocusSettings(state) { model.settings.primaryFocus(it) }
        SharedPreparationSettings(model.preparation, enabled = !state.busy)
        org.racedaydreams.coach.strength.TrainingPlacesRow(model.trainingPlaces)
        ActionGroup(null) {
            ActionRow("Edit race goal and availability", "Goal, race date and weekly routine") {
                editGoals()
            }
            ActionRow("Review running baseline", onClick = reviewBaseline)
            ActionRow("Shoes and mileage", onClick = shoes)
        }
        SchedulePreferences()
        org.racedaydreams.coach.journeys.JourneysRow(journeys)
        org.racedaydreams.coach.journeys.DreamRouteSettings(
            remember(context) { org.racedaydreams.data.SupportStore.archives(context) }
        )
    }

    SettingsSection(SettingsCategory.HEALTH, model.settingsSection) {
        HealthConnectionCard(state, model, historyAvailable, connect, providerUpdate)
        ActionGroup(null) {
            ActionRow(
                "Health and recovery",
                "Choose what your health app shares, and what this app adds",
                onClick = healthContext,
            )
        }
        Panel {
            Text(
                "Activity data source",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Health Connect · optional. Manual entry works independently.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val weightAvailable =
                state.healthAvailability == org.racedaydreams.health.HealthAvailability.AVAILABLE
            ActionGroup(null) {
                ActionRow(
                    "Manage Health Connect permissions",
                    "Opens Health Connect",
                    onClick = providerSettings,
                )
                if (weightAvailable)
                    ActionRow(
                        "Allow optional Health Connect weight",
                        "For your weight trend only",
                        onClick = weightPermissions,
                    )
            }
            if (!weightAvailable)
                Text(
                    "Optional weight access becomes available once Health Connect is installed and up to date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            WhyDetails(
                "Revoking access stops future reads. Existing locally imported records remain until you delete local data. The app adds workouts to Health Connect only if you turn that on or pick a run yourself, and corrects or deletes only what it added.\n\n" +
                    "Optional weight observations support your personal trend and any general protein guidance you choose to enable. Body measurements are not required for training.",
                "What access means",
            )
        }
    }

    SettingsSection(SettingsCategory.REMINDERS, model.settingsSection) {
        AndroidReminders(state, model)
    }

    SettingsSection(SettingsCategory.APPEARANCE, model.settingsSection) {
        AppearanceSettings()
        org.racedaydreams.coach.theme.DisciplineColourSettings(
            state.disciplineColours,
            state.busy,
            model.settings::colour,
        )
    }

    SettingsPageLink(SettingsCategory.WIDGETS, widgets)
    GlossarySettingsRow()
    SettingsPageLink(SettingsCategory.EXERCISES, exercises)

    SettingsSection(SettingsCategory.DATA, model.settingsSection) {
        val recording by org.racedaydreams.recording.RunRecordingService.running.collectAsState()
        SharedBackupSettings(state.busy || recording, export, restore, exportComplete)
        if (recording) Text("Finish the current run before backing up or restoring.")
        state.message
            ?.takeIf { it.contains("backup", ignoreCase = true) }
            ?.let {
                Text(
                    it,
                    Modifier.semantics {
                        liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                    },
                )
            }
        storage?.let {
            OutlinedButton(it, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Storage & recording detail")
            }
        }
        DiagnosticExport(state)
        DeleteDataAction(!state.busy, reset)
    }

    SettingsSection(SettingsCategory.PRIVACY, model.settingsSection) {
        CoachCard {
            Text("Privacy", style = MaterialTheme.typography.titleLarge)
            Text(
                "No account, advertising, subscriptions, analytics or backend. Health access is optional. Records stay in this app’s private on-device storage; automatic Android backup and device transfer are excluded. Export is an explicit choice. The only network access is the optional update check, which sends no training data."
            )
            Text(
                "The local database relies on Android’s application storage and device protection. Exported backups are not encrypted by the app; store them somewhere you trust."
            )
        }
        FitnessGuidanceCard()
        CoachCard {
            Text("About and licences", style = MaterialTheme.typography.titleLarge)
            Text("Race Day Dreams · free and open source · original code under the MIT License.")
            TextButton(onClick = { showLicence = true }) { Text("Read app licence") }
            WhyDetails("Third-party licences and route sources") {
                Text(
                    "Kotlin, kotlinx.coroutines, AndroidX Compose / Material 3, Activity, Navigation, Lifecycle and Health Connect are used under Apache License 2.0. The exercise muscle map is adapted from Body Muscles by Ivan Vulović (Apache License 2.0). Their source, versions and required notices are recorded in THIRD_PARTY.md."
                )
                Text(
                    "No commercial training schedules or proprietary assets are included. NHS programme structure is not implemented in this version; NHS source and reuse terms must be verified before adding it."
                )
                listOf(
                        "third_party.md" to "Third-party inventory and source notices",
                        "apache-2.0.txt" to "Apache License 2.0",
                        "kotlin-LICENSE.txt" to "Kotlin licence",
                        "coroutines-LICENSE.txt" to "Coroutines licence",
                        "protobuf-LICENSE.txt" to "Protocol Buffers licence",
                        "licences/berlin-2014-MIT.txt" to "Berlin route source licence",
                        "licences/tokyo-2026-CC0.txt" to "Tokyo route source licence",
                        "licences/london-historical-MIT.txt" to "London route source licence",
                        "licences/new-york-2026-NOTICE.txt" to "New York route source attribution",
                        "licences/paris-2026-NOTICE.txt" to
                            "Paris2026 annual route source attribution",
                        "licences/ODbL-1.0.txt" to "Open Database Licence",
                        "licences/dream-basemaps-NOTICE.txt" to "Offline city context attribution",
                        "transitive-NOTICES.txt" to "Dependency notices",
                    )
                    .forEach { (asset, label) ->
                        TextButton(onClick = { noticeAsset = asset }) { Text(label) }
                    }
            }
        }
    }

    SettingsSection(SettingsCategory.UPDATES, model.settingsSection) {
        AppUpdatesSettings(effects = false)
    }
    if (showLicence)
        AlertDialog(
            onDismissRequest = { showLicence = false },
            title = { Text("MIT License") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn {
                    item { Text(context.getString(R.string.licence_mit)) }
                }
            },
            confirmButton = { TextButton(onClick = { showLicence = false }) { Text("Close") } },
        )
    noticeAsset?.let { asset ->
        val contents by
            produceState<String?>(null, asset) {
                value =
                    withContext(Dispatchers.IO) {
                        try {
                            context.assets.open(asset).bufferedReader().use { it.readText() }
                        } catch (_: Exception) {
                            "The bundled notice could not be opened. The source inventory is also included in the project repository."
                        }
                    }
            }
        AlertDialog(
            onDismissRequest = { noticeAsset = null },
            title = { Text("Open-source notices") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    item {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(contents ?: "Loading bundled notice…")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { noticeAsset = null }) { Text("Close") } },
        )
    }
}

/** Android's part of the shared reminder form: asking to notify, and where to change it. */
@Composable
private fun AndroidReminders(state: CoachUiState, model: CoachViewModel) {
    val context = LocalContext.current
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    // Kept as text while Android's own question is on screen, which can recreate this one.
    var waiting by rememberSaveable { mutableStateOf<List<String>?>(null) }
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val (mode, evening, quiet, zone) = waiting ?: return@rememberLauncherForActivityResult
            waiting = null
            if (!granted)
                notice =
                    "Notification access was declined. Reminders remain disabled; every other feature is available."
            model.settings.saveReminderPreferences(
                ReminderSettings(
                    if (granted) ReminderSettings.Mode.valueOf(mode)
                    else ReminderSettings.Mode.DISABLED,
                    evening.toLong(),
                    quiet
                        .takeIf { it.isNotEmpty() }
                        ?.split('-')
                        ?.let { QuietWindow(it[0].toLong(), it[1].toLong()) },
                    zone,
                )
            )
        }
    SharedReminderSettings(
        state,
        ZoneId.systemDefault().id,
        notice,
        save = { chosen ->
            notice = null
            if (
                chosen.mode != ReminderSettings.Mode.DISABLED &&
                    Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
            ) {
                waiting =
                    listOf(
                        chosen.mode.name,
                        chosen.eveningNanoOfDay.toString(),
                        chosen.quietHours?.let { "${it.start}-${it.end}" }.orEmpty(),
                        chosen.zoneId,
                    )
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else model.settings.saveReminderPreferences(chosen)
        },
        openNotificationSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        },
    )
}

/** Uses a local display preference; changes neither athlete data nor portable backup formats. */
@Composable
private fun AppearanceSettings() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(org.racedaydreams.coach.theme.APPEARANCE_PREFERENCES, 0)
    }
    var enabled by remember {
        mutableStateOf(prefs.getBoolean(org.racedaydreams.coach.theme.DYNAMIC_COLOUR, true))
    }
    CoachCard {
        Text("Appearance", style = MaterialTheme.typography.titleLarge)
        Text("Follows your device's light or dark theme.")
        if (Build.VERSION.SDK_INT >= 31) {
            CheckRow("Use device colours", enabled) {
                enabled = it
                prefs.edit().putBoolean(org.racedaydreams.coach.theme.DYNAMIC_COLOUR, it).apply()
            }
            Text(
                "Turn off to use Race Day Dreams blue. This display choice stays on this device.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else Text("Race Day Dreams blue · device colours are available on Android 12 and later.")
    }
}
