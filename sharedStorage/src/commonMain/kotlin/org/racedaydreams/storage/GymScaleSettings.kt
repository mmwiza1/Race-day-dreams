package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.isNull
import org.racedaydreams.storage.GymStoredJson.nullableText
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/**
 * 0.31: gym scales are one setting, so every backup already carries them. Climbs keep their own
 * copy of the grade, so a missing or unreadable setting never affects a recorded climb.
 */
object GymScaleSettings {
    const val KEY = "climbing.gym_scales"

    fun read(settings: SettingsRepository): GymScales =
        settings.getSetting(KEY)?.let { text ->
            runCatching { decode(GymStoredJson.read(text)) }.getOrNull()
        } ?: GymScales()

    fun save(settings: SettingsRepository, scales: GymScales) =
        if (scales == GymScales()) settings.removeSetting(KEY)
        else settings.putSetting(KEY, GymStoredJson.write(encode(scales)))

    fun encode(value: GymScales): JsonObject = buildJsonObject {
        put("version", 1)
        put("preferred", nullable(value.preferredId))
        put(
            "scales",
            JsonArray(
                value.scales.map { scale ->
                    buildJsonObject {
                        put("id", scale.id)
                        put("name", scale.name)
                        put(
                            "grades",
                            JsonArray(
                                scale.grades.map {
                                    buildJsonObject {
                                        put("id", it.id)
                                        put("name", it.name)
                                        put("colour", nullable(it.colour?.name))
                                    }
                                }
                            ),
                        )
                    }
                }
            ),
        )
    }

    fun decode(input: JsonObject): GymScales {
        fields(input, "version", "preferred", "scales")
        version(input, 1)
        return GymScales(
            array(input, "scales", GymScales.MAX_SCALES).map { element ->
                val scale = row(element)
                fields(scale, "id", "name", "grades")
                GymScale(
                    text(scale, "id", GymScale.MAX_ID),
                    text(scale, "name", GymScale.MAX_NAME),
                    array(scale, "grades", GymScale.MAX_GRADES).map {
                        val grade = row(it)
                        fields(grade, "id", "name", "colour")
                        GymGrade(
                            text(grade, "id", GymScale.MAX_ID),
                            text(grade, "name", GymGrade.MAX_NAME),
                            if (isNull(grade, "colour")) null
                            else choice<GymColour>(grade, "colour"),
                        )
                    },
                )
            },
            nullableText(input, "preferred", GymScale.MAX_ID),
        )
    }

    private fun nullable(value: String?): JsonElement = value?.let { JsonPrimitive(it) } ?: JsonNull
}
