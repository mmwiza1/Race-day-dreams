package org.racedaydreams.data

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.json.JSONObject
import org.racedaydreams.domain.strength.StructureTemplate
import org.racedaydreams.storage.SqliteStructureTemplates
import org.racedaydreams.storage.StructureTemplateJson

/** Android's way into the shared saved structures and their backup section (root 17+). */
object AndroidStructureTemplates {
    @JvmStatic
    fun store(db: SQLiteDatabase) = SqliteStructureTemplates(AndroidSqlConnection { db })

    @JvmStatic
    fun exportData(db: SQLiteDatabase): JSONObject =
        JSONObject(StructureTemplateJson.element(store(db).all()).toString())

    /** Full validation before any database change; a backup made before 0.34 has none. */
    @JvmStatic
    fun validate(section: JSONObject?): List<StructureTemplate> =
        StructureTemplateJson.decode(
            section?.let { Json.parseToJsonElement(it.toString()).jsonObject }
        )

    @JvmStatic
    fun restore(db: SQLiteDatabase, templates: List<StructureTemplate>) =
        store(db).replaceFromBackup(templates)
}
