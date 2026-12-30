package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.OwnExerciseNames
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/** 0.41: the athlete's own names for exercises, the backup's "exerciseNames" (root 20+). */
object ExerciseNamesJson {
    private const val LIMIT = 5000

    /** A backup made before 0.41 has none. */
    fun decode(input: JsonObject?): Map<String, List<String>> {
        if (input == null) return emptyMap()
        fields(input, "version", "names")
        version(input, 1)
        val rows =
            array(input, "names", LIMIT).map {
                val item = row(it)
                fields(item, "exerciseId", "name")
                text(item, "exerciseId", 200) to text(item, "name", OwnExerciseNames.LENGTH)
            }
        return rows.groupBy({ it.first }, { it.second }).onEach { (_, names) ->
            require(OwnExerciseNames.tidy(names) == names) { "Invalid exercise names." }
        }
    }

    fun element(names: Map<String, List<String>>): JsonObject =
        buildJsonObject {
                put("version", 1)
                put(
                    "names",
                    buildJsonArray {
                        for (id in names.keys.sorted()) for (name in names.getValue(id)) add(
                            buildJsonObject {
                                put("exerciseId", id)
                                put("name", name)
                            }
                        )
                    },
                )
            }
            .also { decode(it) }
}
