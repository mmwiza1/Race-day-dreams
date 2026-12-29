@file:JvmName("StorageHandles")

package org.racedaydreams.data

import android.content.Context
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.json.JSONObject
import org.racedaydreams.domain.strength.ExerciseExclusionRepository
import org.racedaydreams.storage.SqliteCoachingContext
import org.racedaydreams.storage.SqliteDataLifecycle
import org.racedaydreams.storage.SqliteExerciseExclusions
import org.racedaydreams.storage.SqliteGymTools
import org.racedaydreams.storage.SqliteLegacyGymProgrammes
import org.racedaydreams.storage.SqliteRecordingInventory
import org.racedaydreams.storage.SqliteStrengthChoices
import org.racedaydreams.storage.SqliteTrainingMilestones
import org.racedaydreams.storage.UserBackupDataJson

/*
 * Short test names for shared storage classes on this device's database. Each is the class the app
 * itself uses, so a test here checks what Android and iPhone really run.
 */
private fun database(context: Context) = AndroidSqlConnection.forApplication(context)

fun StrengthUserStore(context: Context) = SqliteStrengthChoices(database(context))

fun SqliteExerciseExclusionRepository(context: Context): ExerciseExclusionRepository =
    SqliteExerciseExclusions(database(context))

fun SqliteAchievementsRepository(context: Context) = SqliteTrainingMilestones(database(context))

fun SqliteGymToolsRepository(context: Context) = SqliteGymTools(database(context))

fun GymProgrammeStore(context: Context) = SqliteLegacyGymProgrammes(database(context))

fun DevelopmentStore(context: Context) =
    SqliteCoachingContext(database(context), Instant::now) { UUID.randomUUID().toString() }

fun SqliteRecordingInventoryRepository(context: Context) =
    SqliteRecordingInventory(database(context)) { AndroidDataLifecycle.databaseBytes(context) }

fun SqliteDetailRetentionRepository(context: Context): SqliteDataLifecycle =
    AndroidDataLifecycle.of(context)

/** The app's own backup and restore, with the data section as JSON a test can read and change. */
class SqliteBackupRepository(private val context: Context) {
    fun exportUserData(): JSONObject {
        val bytes = java.io.ByteArrayOutputStream()
        BackupManager(context).exportTo(bytes)
        return JSONObject(bytes.toString("UTF-8")).getJSONObject("data")
    }

    fun validateSnapshot(data: JSONObject) {
        UserBackupDataJson.decode(Json.parseToJsonElement(data.toString()) as JsonObject)
    }

    /** Version 1 promises no later section, so a test may leave any of them out. */
    fun restoreUserData(data: JSONObject) {
        val envelope =
            JSONObject()
                .put("format", "race-day-dreams-backup")
                .put("version", 1)
                .put("createdAt", Instant.now().toString())
                .put("data", data)
        AndroidDataLifecycle.of(context).restoreApplication(envelope.toString().toByteArray())
    }
}
