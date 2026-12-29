package org.racedaydreams.data

import android.content.Context
import android.database.sqlite.SQLiteException
import android.os.Looper
import java.io.File
import java.util.Optional
import org.racedaydreams.domain.UserPreferencesRepository
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.storage.SqliteAthleteProfile

/**
 * The athlete's goal and training days, stored by the shared rules. Only deleting the database file
 * is Android's own. Everything except construction runs on an IO executor.
 */
class SqliteUserPreferencesRepository(context: Context) : UserPreferencesRepository, AutoCloseable {
    private val context = context.applicationContext
    private val helper = ProfileDatabase.get(this.context)
    private val shared = SqliteAthleteProfile(AndroidSqlConnection.forApplication(this.context))

    override fun load(): Optional<UserProfile> = Optional.ofNullable(shared.load())

    override fun save(profile: UserProfile) = shared.save(profile)

    fun loadDraft(): Optional<String> = Optional.ofNullable(shared.loadDraft())

    fun saveDraft(json: String) = shared.saveDraft(json)

    fun clearDraft() = shared.clearDraft()

    /**
     * The explicitly confirmed reset, not a read-error recovery path. Deleting the closed database
     * also works when corruption prevents SQLite from opening it at all.
     */
    override fun clear() {
        requireIo()
        // SQLiteOpenHelper opens on this same monitor: no reader can reopen it half way through.
        synchronized(helper) {
            helper.close()
            val database = context.getDatabasePath(ProfileDatabase.NAME)
            val existed = database.exists()
            if (!context.deleteDatabase(ProfileDatabase.NAME) && existed)
                throw SQLiteException("Your local data could not be deleted.")
            if (listOf("", "-journal", "-wal", "-shm").any { File(database.path + it).exists() })
                throw SQLiteException("Your local data could not be completely deleted.")
        }
    }

    override fun close() {
        requireIo()
        helper.close()
    }

    private fun requireIo() =
        check(Looper.myLooper() != Looper.getMainLooper()) {
            "Local storage must be accessed on an IO executor."
        }
}
