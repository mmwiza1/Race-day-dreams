package org.racedaydreams.data

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.json.JSONObject
import org.racedaydreams.domain.strength.StrengthGoals
import org.racedaydreams.storage.SqliteStrengthGoals
import org.racedaydreams.storage.StrengthGoalArchiveJson

/** Android's way into the shared goal storage and its backup section (root 16+). */
object AndroidStrengthGoals {
    @JvmStatic
    fun store(db: SQLiteDatabase) = SqliteStrengthGoals(AndroidSqlConnection { db })

    @JvmStatic
    fun exportData(db: SQLiteDatabase): JSONObject =
        JSONObject(StrengthGoalArchiveJson.element(store(db).goals()).toString())

    /** Full validation before any database change; a backup made before 0.33 has no goals. */
    @JvmStatic
    fun validate(section: JSONObject?): StrengthGoals =
        StrengthGoalArchiveJson.decode(
            section?.let { Json.parseToJsonElement(it.toString()).jsonObject }
        )

    @JvmStatic
    fun restore(db: SQLiteDatabase, goals: StrengthGoals) = store(db).replaceFromBackup(goals)
}
