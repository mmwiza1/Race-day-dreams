package org.racedaydreams.coach.application

import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.storage.SqlitePrimaryFocus

/** User-selected portability/settings operations over the existing shared transaction. */
class SettingsCoordinator<File>(
    private val operations: CoachOperationRunner,
    private val settings: org.racedaydreams.domain.settings.SettingsRepository,
    private val focus: SqlitePrimaryFocus,
    private val platform: SettingsPlatform<File>,
    private val recordingActive: () -> Boolean,
) {
    fun startingPath(path: String, onSuccess: () -> Unit = {}) =
        operations.submit(onSuccess = onSuccess) {
            require(path in listOf("record", "race", "hybrid"))
            settings.putSetting("starting.path", path)
            focus.save(requireNotNull(PrimaryFocus.fromLegacyStartingPath(path)))
        }

    /** UX26-034: keeps unsaved setup answers without refreshing the form being typed into. */
    suspend fun saveBaselineDraft(draft: String) =
        operations.serialiseDraftWrite { settings.putSetting(BASELINE_DRAFT, draft) }

    fun discardBaselineDraft(onSuccess: () -> Unit = {}) =
        operations.submit(onSuccess = onSuccess) { settings.removeSetting(BASELINE_DRAFT) }

    /** Forgets how far first-time setup got. Recorded training and a saved baseline stay. */
    fun restartSetup(clearGoalDraft: () -> Unit, onSuccess: () -> Unit) =
        operations.submit(onSuccess = onSuccess) {
            clearGoalDraft()
            settings.removeSetting(BASELINE_DRAFT)
            settings.removeSetting("starting.path")
            settings.removeSetting("baseline.reviewed")
        }

    fun acknowledgeFeasibility(key: String) =
        operations.submit { settings.putSetting(FEASIBILITY_ACKNOWLEDGED, key) }

    fun primaryFocus(selected: PrimaryFocus, onSuccess: () -> Unit = {}) =
        operations.submit(onSuccess = onSuccess) { focus.save(selected) }

    fun setting(key: String, value: String) {
        val save = {
            require(key in setOf("calendar.view", "mass.unit", "provider.preference"))
            settings.putSetting(key, value)
        }
        if (key == "calendar.view") operations.chooseCalendarView(value, save)
        else operations.submit { save() }
    }

    /** 0.31: the bar and plates of the plate calculator. */
    fun plates(setups: org.racedaydreams.domain.strength.PlateSetups) =
        operations.submit { org.racedaydreams.storage.PlateSettings.save(settings, setups) }

    fun colour(
        discipline: org.racedaydreams.domain.settings.ColourDiscipline,
        colour: org.racedaydreams.domain.settings.AccentColour?,
    ) =
        operations.submit {
            org.racedaydreams.domain.settings.DisciplineColours.save(settings, discipline, colour)
        }

    /** 0.31: the standard widget setup and the iPhone's named ones. */
    fun widgetSetups(setups: org.racedaydreams.coach.widgets.WidgetSetups, onSuccess: () -> Unit) =
        operations.submit(onSuccess = onSuccess) {
            org.racedaydreams.coach.widgets.WidgetSetups.save(settings, setups)
        }

    fun exportBackup(file: File) =
        operations.submit(org.racedaydreams.domain.presentation.BackupText.EXPORTED) {
            org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                "backup_export",
                trigger = "user",
            ) {
                platform.exportBackup(file)
            }
        }

    /** PA26-016: app history and detailed recordings in one file. */
    fun exportCompleteBackup(file: File) {
        if (recordingActive()) {
            operations.update {
                it.copy(error = "Finish the current run before making a complete backup.")
            }
            return
        }
        operations.submit(
            org.racedaydreams.domain.presentation.BackupText.COMPLETE_EXPORTED,
            progress = "Making your backup. Keep the app open.",
        ) {
            org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                "complete_backup_export",
                trigger = "user",
            ) {
                platform.exportCompleteBackup(file)
            }
        }
    }

    fun restoreBackup(
        file: File,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
        onFailureReason: (String) -> Unit = {},
    ) =
        operations.submit(
            platform.restoredMessage,
            onSuccess,
            {
                onFailure()
                onFailureReason(it)
            },
            invalidatesExternalReads = true,
            progress = "Restoring your backup. Keep the app open.",
        ) {
            org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                "backup_restore",
                trigger = "user",
            ) {
                platform.restoreBackup(file)
            }
        }

    fun canReset(): Boolean {
        if (!recordingActive()) return true
        operations.update {
            it.copy(error = "Finish the active recording before deleting app data.")
        }
        return false
    }

    fun reset(onSuccess: () -> Unit, onFailure: () -> Unit) =
        operations.submit(
            "Local app data deleted.",
            onSuccess,
            { onFailure() },
            invalidatesExternalReads = true,
            progress = "Deleting your local data",
        ) {
            org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                "local_data_reset",
                trigger = "user",
            ) {
                platform.reset()
            }
        }

    fun setMilestonesEnabled(enabled: Boolean) =
        operations.submit { settings.putSetting("milestones.enabled", enabled.toString()) }

    companion object {
        const val BASELINE_DRAFT = "baseline.draft"
        const val FEASIBILITY_ACKNOWLEDGED = "feasibility.acknowledged"
    }

    fun saveReminderPreferences(preferences: ReminderSettings) =
        operations.submit(
            "Reminder preferences saved. Reminders only apply to actual scheduled workouts."
        ) {
            platform.saveReminderPreferences(preferences)
        }
}

/** Actual document IO, original destructive-data owner and OS reminder scheduling remain native. */
interface SettingsPlatform<File> {
    val restoredMessage: String

    fun exportBackup(file: File)

    /** Platforms with their own document flow for complete backups do not use this. */
    fun exportCompleteBackup(file: File): Unit =
        throw IllegalArgumentException("Complete backup is not available here.")

    fun restoreBackup(file: File)

    fun reset()

    fun saveReminderPreferences(preferences: ReminderSettings)
}
