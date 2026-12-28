package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.presentation.AthleteLanguage
import org.racedaydreams.domain.settings.PrimaryFocus

@Composable
fun SharedPrimaryFocusSettings(state: CoachUiState, save: (PrimaryFocus) -> Unit) {
    var selected by
        rememberSaveable(state.primaryFocus) { mutableStateOf(state.primaryFocus?.storageValue()) }
    CoachCard {
        Text("Primary focus", style = MaterialTheme.typography.titleLarge)
        state.primaryFocus?.let { focus ->
            Text("Current primary focus: ${primaryFocusLabel(focus)}")
        }
        Text(
            "Choose the training you want to focus on. Every feature stays available. Changing focus preserves your goals, programmes and workout history."
        )
        PrimaryFocus.values().forEach { focus ->
            val label = primaryFocusLabel(focus)
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = selected == focus.storageValue(),
                        enabled = !state.busy,
                        role = Role.RadioButton,
                        onClick = { selected = focus.storageValue() },
                    )
                    .testTag("primary-focus-choice-${focus.storageValue()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(
                    selected = selected == focus.storageValue(),
                    onClick = null,
                    enabled = !state.busy,
                )
                Text(label)
            }
        }
        Button(
            onClick = { selected?.let { save(requireNotNull(PrimaryFocus.fromStorageValue(it))) } },
            enabled = !state.busy && selected != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save primary focus")
        }
    }
}

private fun primaryFocusLabel(focus: PrimaryFocus): String =
    when (focus) {
        PrimaryFocus.RUNNING -> "Running"
        PrimaryFocus.STRENGTH -> "Strength"
        PrimaryFocus.HYBRID -> "Hybrid"
    }

@Composable
fun SharedBackupSettings(
    busy: Boolean,
    export: () -> Unit,
    restore: (() -> Unit)? = null,
    completeExport: (() -> Unit)? = null,
    description: String = AthleteLanguage.BACKUP,
) = CoachCard {
    Text(
        if (restore == null) "Local backups" else "Local backup and restore",
        style = MaterialTheme.typography.titleLarge,
    )
    Text(description)
    Button(export, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Export local backup")
    }
    completeExport?.let {
        OutlinedButton(
            it,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Export complete backup")
        }
    }
    if (restore != null) {
        OutlinedButton(
            restore,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Choose backup to restore")
        }
        Text(
            "Choose either kind of backup. The file is checked before anything is replaced, and restoring replaces your current app data."
        )
    }
}

/**
 * Global workout preparation preference (0.26 Part 9E, D-2). Saved immediately in the settings
 * table, so it travels with backups. Hiding suggestions never removes a planned run's warm-up
 * segment or the option to record a warm-up set, and a single workout can still show them.
 */
@Composable
fun SharedPreparationSettings(
    coordinator: org.racedaydreams.coach.application.PreparationSettingsCoordinator,
    enabled: Boolean = true,
) {
    LaunchedEffect(coordinator) { coordinator.refresh() }
    val current by coordinator.preference.collectAsState()
    CoachCard {
        Text("Preparation suggestions", style = MaterialTheme.typography.titleLarge)
        Text(
            "Optional warm-up suggestions before runs and strength workouts. You can always start straight away, and change or skip preparation for a single workout."
        )
        org.racedaydreams.domain.preparation.PreparationPreference.entries.forEach { option ->
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = current == option,
                        enabled = enabled && current != null,
                        role = Role.RadioButton,
                        onClick = { coordinator.setPreference(option) },
                    )
                    .testTag("preparation-preference-${option.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = current == option, onClick = null, enabled = enabled)
                Column {
                    Text(preparationPreferenceLabel(option))
                    if (option == org.racedaydreams.domain.preparation.PreparationPreference.HIDE)
                        Text(
                            "Planned warm-up segments and warm-up sets stay available.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                }
            }
        }
    }
}

internal fun preparationPreferenceLabel(
    option: org.racedaydreams.domain.preparation.PreparationPreference
): String =
    when (option) {
        org.racedaydreams.domain.preparation.PreparationPreference.SHOW_STANDARD ->
            "Show suggestions (Standard)"
        org.racedaydreams.domain.preparation.PreparationPreference.QUICK_BY_DEFAULT ->
            "Quick preparation by default"
        org.racedaydreams.domain.preparation.PreparationPreference.HIDE -> "Hide suggestions"
    }
