package org.racedaydreams.data

import android.content.Context
import android.database.sqlite.SQLiteException
import java.io.File
import org.racedaydreams.widgets.TrainingWidgets

/**
 * Everything the app keeps on this phone, removed together after the person confirmed it.
 *
 * The request is noted before anything is removed and the note goes last, so a deletion that was
 * interrupted is finished as the app next starts and never leaves half of it behind.
 *
 * Kept on purpose: update checks and the phone-colour choice describe this installation, not the
 * athlete; the random timer identity (`gym-rest-clock`) says nothing about anyone. Records in Health
 * Connect are never touched.
 */
internal object LocalDataDeletion {
    private const val NOTE = "local-data-deletion"
    private const val PENDING = "pending"
    private const val HEALTH_PAUSED = "health-paused"

    /** Personal choices and operational state outside the database. */
    private val PREFERENCES =
        listOf(
            "run-sensors",
            "recording-readiness",
            "live-coach",
            "health_export",
            "health_gym",
            "health-sync-state",
            "widgets",
            TypedDraftStore.NAME,
        )

    /** [clearDatabase] owns closing and removing the open database. */
    fun erase(context: Context, clearDatabase: () -> Unit) {
        val app = context.applicationContext
        check(note(app).edit().putBoolean(PENDING, true).commit())
        clearDatabase()
        eraseRest(app)
    }

    /** Before anything opens the database: completes a deletion that was cut short. */
    @JvmStatic
    fun finishInterrupted(context: Context) {
        val app = context.applicationContext
        if (!note(app).getBoolean(PENDING, false)) return
        app.deleteDatabase(ProfileDatabase.NAME)
        if (app.getDatabasePath(ProfileDatabase.NAME).exists())
            throw SQLiteException("Your local data could not be completely deleted.")
        eraseRest(app)
    }

    private fun eraseRest(app: Context) {
        for (name in PREFERENCES) app.getSharedPreferences(name, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        File(app.noBackupFilesDir, "recording-diagnostics").deleteRecursively()
        TrainingWidgets.forget(app)
        // Copies left by an export or restore that was cut short; downloaded updates are kept.
        app.cacheDir.listFiles().orEmpty().filter { it.isFile }.forEach { it.delete() }
        AndroidDiagnostics.clear(app)
        // Android permissions outlive the data, so reading them again waits for the person.
        note(app).edit().remove(PENDING).putBoolean(HEALTH_PAUSED, true).commit()
    }

    /** True from a deletion until the person asks for health data again. */
    fun healthPaused(context: Context) = note(context).getBoolean(HEALTH_PAUSED, false)

    fun resumeHealth(context: Context) {
        if (healthPaused(context)) note(context).edit().remove(HEALTH_PAUSED).apply()
    }

    private fun note(context: Context) =
        context.applicationContext.getSharedPreferences(NOTE, Context.MODE_PRIVATE)
}
