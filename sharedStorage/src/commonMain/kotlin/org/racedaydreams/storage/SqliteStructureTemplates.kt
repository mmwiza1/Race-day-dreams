package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.StructureTemplate
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/** Saved session structures (schema 24) and the backup "structureTemplates" section (root 17+). */
class SqliteStructureTemplates(private val database: SqlDatabase) {
    fun all(): List<StructureTemplate> =
        database
            .query("SELECT payload FROM workout_structures ORDER BY id")
            .map { StructureTemplateJson.template(GymStoredJson.read(it[0].sqlText())) }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))

    fun save(template: StructureTemplate) = database.transaction {
        val before = all()
        require(before.any { it.id == template.id } || before.size < StructureTemplate.LIMIT) {
            "You have ${StructureTemplate.LIMIT} saved structures. Remove one first."
        }
        write(template)
    }

    fun delete(id: String) =
        database.execute("DELETE FROM workout_structures WHERE id=?", listOf(SqlValue.Text(id)))

    fun replaceFromBackup(templates: List<StructureTemplate>) = database.transaction {
        database.execute("DELETE FROM workout_structures")
        templates.forEach(::write)
    }

    private fun write(template: StructureTemplate) =
        database.execute(
            "INSERT OR REPLACE INTO workout_structures(id,payload) VALUES(?,?)",
            listOf(
                SqlValue.Text(template.id),
                SqlValue.Text(GymStoredJson.write(StructureTemplateJson.template(template))),
            ),
        )
}

object StructureTemplateJson {
    /** A backup made before 0.34 has none. */
    fun decode(input: JsonObject?): List<StructureTemplate> {
        if (input == null) return emptyList()
        fields(input, "version", "templates")
        version(input, 1)
        val rows = array(input, "templates", StructureTemplate.LIMIT).map { template(row(it)) }
        require(rows.map { it.id }.toSet().size == rows.size) { "Duplicate saved structure." }
        return rows
    }

    fun element(templates: List<StructureTemplate>): JsonObject =
        buildJsonObject {
                put("version", 1)
                put("templates", buildJsonArray { templates.forEach { add(template(it)) } })
            }
            .also { decode(it) }

    fun template(value: StructureTemplate): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("name", value.name)
        put("structure", WorkoutStructureJson.structure(value.structure))
        put("createdAt", value.createdAt.toString())
        put("updatedAt", value.updatedAt.toString())
        put("archived", value.archived)
    }

    fun template(row: JsonObject): StructureTemplate {
        fields(row, "version", "id", "name", "structure", "createdAt", "updatedAt", "archived")
        version(row, 1)
        return StructureTemplate(
            text(row, "id", 256),
            text(row, "name", 80),
            WorkoutStructureJson.readStructure(child(row, "structure")),
            StoredInstant.parse(text(row, "createdAt", 64)),
            StoredInstant.parse(text(row, "updatedAt", 64)),
            bool(row, "archived"),
        )
    }
}
