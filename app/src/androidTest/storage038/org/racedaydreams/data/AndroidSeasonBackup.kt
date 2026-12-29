package org.racedaydreams.data

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.json.JSONObject
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.storage.SeasonArchiveJson
import org.racedaydreams.storage.SqliteSeason

/**
 * Lets the Android repositories use the SAME shared season storage and backup codec as iOS (the
 * "season" section, root 15+). Runs inside the caller's open transaction on the same database.
 */
object AndroidSeasonBackup {
    private fun season(db: SQLiteDatabase) = SqliteSeason(AndroidSqlConnection { db })

    @JvmStatic
    fun goalSaved(db: SQLiteDatabase, before: RaceGoal?, goal: RaceGoal) =
        season(db).run { goalSaved(before, goal, deviceToday()) }

    /** 0.30: the single goal older screens read, always worked out from the season. */
    @JvmStatic
    fun currentGoal(db: SQLiteDatabase, stored: RaceGoal): RaceGoal =
        season(db).run { currentGoal(stored, deviceToday()) }

    @JvmStatic
    fun exportData(db: SQLiteDatabase): JSONObject =
        JSONObject(SeasonArchiveJson.element(season(db).snapshot()).toString())

    /** Full validation before any database change; null for a backup made before 0.30. */
    @JvmStatic
    fun validate(section: JSONObject?): SeasonArchiveJson.Snapshot? =
        section?.let {
            SeasonArchiveJson.decode(Json.parseToJsonElement(it.toString()).jsonObject)
        }

    @JvmStatic
    fun restore(db: SQLiteDatabase, snapshot: SeasonArchiveJson.Snapshot?, profile: UserProfile?) =
        season(db).replaceFromBackup(snapshot, profile)
}
