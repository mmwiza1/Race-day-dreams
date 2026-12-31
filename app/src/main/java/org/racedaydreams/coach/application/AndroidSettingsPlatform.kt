package org.racedaydreams.coach.application

import android.app.Application
import android.net.Uri
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipException
import org.json.JSONException
import org.racedaydreams.data.BackupManager
import org.racedaydreams.data.CompleteBackup
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.reminders.ReminderPreferences
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.reminders.EveningReminders

/** Original Android document, backup and alarm boundaries; no second restore/reset engine. */
class AndroidSettingsPlatform(
    private val app: Application,
    private val profiles: SqliteUserPreferencesRepository,
    private val reminders: EveningReminders,
    private val openChosen: (Uri) -> OutputStream? = {
        app.contentResolver.openOutputStream(it, "wt")
    },
) : SettingsPlatform<Uri> {
    override val restoredMessage =
        "Backup restored. Data from Health Connect can be imported again."

    override fun exportBackup(file: Uri) =
        export(file, ".json") { BackupManager(app).exportTo(it) }

    override fun exportCompleteBackup(file: Uri) =
        export(file, ".zip") { CompleteBackup(app).exportTo(it) }

    /**
     * Made completely in private storage first and then copied in blocks, so the size of a backup
     * does not decide how much memory this takes, and a failed backup never empties the chosen
     * file. A copy that fails halfway leaves an incomplete file there; restoring refuses it.
     */
    private fun export(file: Uri, suffix: String, make: (OutputStream) -> Unit) {
        val prepared = File.createTempFile("backup-", suffix, app.cacheDir)
        try {
            prepared.outputStream().use(make)
            val output = openChosen(file) ?: throw IllegalArgumentException(NOT_OPENED)
            output.use { target -> prepared.inputStream().use { it.copyTo(target) } }
        } catch (memory: OutOfMemoryError) {
            // Checking the finished backup still needs memory that grows with the history.
            throw IllegalArgumentException(NO_MEMORY, memory)
        } catch (missing: FileNotFoundException) {
            throw IllegalArgumentException(NOT_OPENED, missing)
        } catch (failure: IOException) {
            throw IllegalArgumentException(NOT_SAVED, failure)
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
                if (zip) CompleteBackup(app).restoreFrom(it) else BackupManager(app).restoreFrom(it)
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
        const val NOT_OPENED =
            "The chosen place could not be opened, so no backup was saved. Your training is unchanged."
        const val NOT_SAVED =
            "The backup could not be saved completely. Check the free space on this device, delete the incomplete file and try again. Your training is unchanged."
        const val NO_MEMORY =
            "This device does not have enough free memory to make this backup. No backup was saved and your training is unchanged."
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
