package org.racedaydreams.data

// Added in 0.41 so the 0.38 witness beside it can carry the section it never knew. Never used by the app.

import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.json.JSONObject
import org.racedaydreams.domain.strength.TrainingPlace
import org.racedaydreams.storage.ExerciseNamesJson
import org.racedaydreams.storage.DreamJourneysJson
import org.racedaydreams.storage.ImportedWorkoutsJson
import org.racedaydreams.storage.SqliteDreamJourneys
import org.racedaydreams.storage.SqliteImportedWorkouts
import org.racedaydreams.storage.SqliteStrengthChoices
import org.racedaydreams.storage.SqliteTrainingPlaces
import org.racedaydreams.storage.TrainingWeekJson

/** Android's way into the places and own exercise names of a backup (root 20+). */
object AndroidTrainingPlaces {
    @JvmStatic
    fun store(db: SQLiteDatabase) = SqliteTrainingPlaces(AndroidSqlConnection { db })

    @JvmStatic
    fun exportData(db: SQLiteDatabase): JSONObject =
        JSONObject(TrainingWeekJson.element(store(db).all()).toString())

    /** Full validation before any database change; a backup made before 0.41 has none. */
    @JvmStatic
    fun validate(section: JSONObject?): List<TrainingPlace> =
        TrainingWeekJson.decodePlaces(
            section?.let { Json.parseToJsonElement(it.toString()).jsonObject }
        )

    @JvmStatic
    fun restore(db: SQLiteDatabase, places: List<TrainingPlace>) =
        store(db).replaceFromBackup(places)

    /** Gym workouts from a health app (root 21+). */
    @JvmStatic
    fun exportImported(db: SQLiteDatabase): JSONObject =
        JSONObject(
            ImportedWorkoutsJson.element(
                    SqliteImportedWorkouts(AndroidSqlConnection { db }).described()
                )
                .toString()
        )

    @JvmStatic
    fun validateImported(
        section: JSONObject?
    ): List<org.racedaydreams.domain.workouts.ImportedWorkout> =
        ImportedWorkoutsJson.decode(
            section?.let { Json.parseToJsonElement(it.toString()).jsonObject }
        )

    @JvmStatic
    fun restoreImported(
        db: SQLiteDatabase,
        workouts: List<org.racedaydreams.domain.workouts.ImportedWorkout>,
    ) = SqliteImportedWorkouts(AndroidSqlConnection { db }).replaceFromBackup(workouts)

    private fun journeys(db: SQLiteDatabase) =
        SqliteDreamJourneys(AndroidSqlConnection { db }) { error("No clock is needed") }

    /** Virtual journeys (root 22+). */
    @JvmStatic
    fun exportJourneys(db: SQLiteDatabase): JSONObject =
        JSONObject(DreamJourneysJson.element(journeys(db).all()).toString())

    @JvmStatic
    fun validateJourneys(section: JSONObject?): List<org.racedaydreams.domain.journeys.DreamJourney> =
        DreamJourneysJson.decode(section?.let { Json.parseToJsonElement(it.toString()).jsonObject })

    @JvmStatic
    fun restoreJourneys(
        db: SQLiteDatabase,
        saved: List<org.racedaydreams.domain.journeys.DreamJourney>,
    ) = journeys(db).replaceFromBackup(saved)

    private fun choices(db: SQLiteDatabase) = SqliteStrengthChoices(AndroidSqlConnection { db })

    @JvmStatic
    fun exportNames(db: SQLiteDatabase): JSONObject =
        JSONObject(ExerciseNamesJson.element(choices(db).names()).toString())

    @JvmStatic
    fun validateNames(section: JSONObject?): Map<String, List<String>> =
        ExerciseNamesJson.decode(section?.let { Json.parseToJsonElement(it.toString()).jsonObject })

    @JvmStatic
    fun restoreNames(db: SQLiteDatabase, names: Map<String, List<String>>) =
        choices(db).replaceNamesFromBackup(names)
}
