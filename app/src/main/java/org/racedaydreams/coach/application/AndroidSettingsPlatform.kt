package org.racedaydreams.coach.application

import android.app.Application
import android.net.Uri
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.zip.ZipException
import org.json.JSONException
import org.racedaydreams.data.BackupRepository
import org.racedaydreams.data.CompleteBackup
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.reminders.ReminderPreferences
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.portability.BackupManager
import org.racedaydreams.reminders.EveningReminders

/** Original Android document, backup and alarm boundaries; no second restore/reset engine. */
class AndroidSettingsPlatform(
    private val app: Application,
    private val backups: BackupRepository,
    private val profiles: SqliteUserPreferencesRepository,
    private val reminders: EveningReminders,
) : SettingsPlatform<Uri> {
    override val restoredMessage =
        "Backup restored. Data from Health Connect can be imported again."

    override fun exportBackup(file: Uri) {
        // Prepare before opening an existing document in truncating mode.
        val prepared =
            ByteArrayOutputStream().also { BackupManager(app, backups).exportTo(it) }.toByteArray()
        val output =
            app.contentResolver.openOutputStream(file, "wt")
                ?: throw IllegalArgumentException("The selected document could not be opened.")
        output.use { it.write(prepared) }
    }

    override fun exportCompleteBackup(file: Uri) {
        // Built in private storage first, so a failed backup never truncates the chosen file.
        val prepared = File.createTempFile("complete-backup-", ".zip", app.cacheDir)
        try {
            prepared.outputStream().use { CompleteBackup(app).exportTo(it) }
            val output =
                app.contentResolver.openOutputStream(file, "wt")
                    ?: throw IllegalArgumentException("The selected document could not be opened.")
            output.use { target -> prepared.inputStream().use { it.copyTo(target) } }
        } finally {
            prepared.delete()
        }
    }

    /** One restore entry: a complete backup is a ZIP, an app backup is JSON text. */
    override fun restoreBackup(file: Uri) {
        reminders.cancelAllScheduled()
        try {
            val input =
                app.contentResolver.openInputStream(file)
                    ?: throw IllegalArgumentException(COULD_NOT_OPEN)
            BufferedInputStream(input).use {
                it.mark(2)
                val zip = it.read() == 'P'.code && it.read() == 'K'.code
                it.reset()
                if (zip) CompleteBackup(app).restoreFrom(it)
                else BackupManager(app, backups).restoreFrom(it)
            }
        } catch (failure: Exception) {
            throw explained(failure)
        } finally {
            // Invalid backups retain the old plan; its alarms must also be reconciled.
            reminders.reconcile()
        }
    }

    /**
     * UX26-022: a refused file is a problem with the file, not with this device's storage. The
     * readers say what is wrong in an [IOException]; platform ZIP and JSON errors are not readable.
     * Database failures keep their own handling.
     */
    private fun explained(failure: Exception): Exception =
        when (failure) {
            is FileNotFoundException -> IllegalArgumentException(COULD_NOT_OPEN, failure)
            is ZipException,
            is EOFException,
            is JSONException -> IllegalArgumentException(UNREADABLE, failure)
            is IOException -> IllegalArgumentException(failure.message ?: UNREADABLE, failure)
            else -> failure
        }

    private companion object {
        const val COULD_NOT_OPEN = "The selected backup could not be opened."
        const val UNREADABLE = "This backup is incomplete or damaged, so it was not restored."
    }

    override fun reset() {
        reminders.cancelAllScheduled()
        try {
            org.racedaydreams.data.LocalDataDeletion.erase(app, profiles::clear)
        } finally {
            reminders.reconcile()
        }
    }

    override fun saveReminderPreferences(preferences: ReminderSettings) {
        reminders.savePreferences(ReminderPreferences.fromShared(preferences))
    }
}
