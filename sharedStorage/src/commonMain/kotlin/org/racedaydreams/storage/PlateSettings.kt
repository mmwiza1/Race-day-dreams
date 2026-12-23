package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.isNull
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.version

/** 0.31: the bar and plates used by the plate calculator, one setting that backups carry. */
object PlateSettings {
    const val KEY = "strength.plates"

    fun read(settings: SettingsRepository): PlateSetups =
        settings.getSetting(KEY)?.let { text ->
            runCatching { decode(GymStoredJson.read(text)) }.getOrNull()
        } ?: PlateSetups()

    fun save(settings: SettingsRepository, setups: PlateSetups) =
        if (setups == PlateSetups()) settings.removeSetting(KEY)
        else settings.putSetting(KEY, GymStoredJson.write(encode(setups)))

    fun encode(value: PlateSetups): JsonObject = buildJsonObject {
        put("version", 1)
        put("kg", setup(value.kilograms))
        put("lb", setup(value.pounds))
    }

    fun decode(input: JsonObject): PlateSetups {
        fields(input, "version", "kg", "lb")
        version(input, 1)
        return PlateSetups(setup(child(input, "kg")), setup(child(input, "lb")))
    }

    private fun setup(value: PlateSetup) = buildJsonObject {
        put("bar", value.bar?.let { JsonPrimitive(it) } ?: JsonNull)
        put(
            "plates",
            JsonArray(
                value.plates.map {
                    buildJsonObject {
                        put("weight", it.weight)
                        put("count", it.count)
                    }
                }
            ),
        )
    }

    private fun setup(input: JsonObject): PlateSetup {
        fields(input, "bar", "plates")
        return PlateSetup(
            if (isNull(input, "bar")) null else integer(input, "bar"),
            array(input, "plates", PlateCalculator.MAX_SIZES).map {
                val plate = row(it)
                fields(plate, "weight", "count")
                PlateStock(integer(plate, "weight"), integer(plate, "count"))
            },
        )
    }
}
