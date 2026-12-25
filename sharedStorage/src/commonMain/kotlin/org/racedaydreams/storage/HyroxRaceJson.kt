package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.isNull
import org.racedaydreams.storage.GymStoredJson.nullableLong
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/**
 * 0.35: the HYROX part of a race, in the database and in backups. Strict, like every other payload:
 * a rulebook this version does not know is refused rather than replaced by another.
 */
object HyroxRaceJson {
    fun encode(value: HyroxRace): String = GymStoredJson.write(element(value))

    fun decode(text: String): HyroxRace = decode(GymStoredJson.read(text))

    fun element(value: HyroxRace): JsonObject = buildJsonObject {
        put("version", 1)
        put("division", value.division.name)
        put("standard", value.standardId)
        put("experience", value.experience.name)
        put("gymDays", value.gymDays)
        put("sessionMinutes", value.sessionMinutes)
        put("equipment", names(HyroxStation.entries.filter { it in value.equipment }))
        put(
            "confidence",
            JsonObject(
                HyroxStation.entries
                    .filter { it in value.confidence }
                    .associate { it.name to JsonPrimitive(value.confidence.getValue(it).name) }
            ),
        )
        put("fullSimulation", value.fullSimulation)
        put("constraints", value.constraints)
        put("result", value.result?.let(::result) ?: JsonNull)
    }

    private fun names(values: List<HyroxStation>) = JsonArray(values.map { JsonPrimitive(it.name) })

    private fun number(value: Long?): JsonElement = value?.let { JsonPrimitive(it) } ?: JsonNull

    private fun result(value: HyroxResult): JsonObject = buildJsonObject {
        put("finishSeconds", number(value.finishSeconds))
        put("runs", JsonArray((1..8).map { number(value.runSeconds[it]) }))
        put("stations", JsonArray(HyroxStation.entries.map { number(value.stationSeconds[it]) }))
        put("roxzoneSeconds", number(value.roxzoneSeconds))
        put("penaltySeconds", number(value.penaltySeconds))
        put("finished", value.finished)
        put("notes", value.notes)
    }

    fun decode(r: JsonObject): HyroxRace {
        fields(
            r,
            "version",
            "division",
            "standard",
            "experience",
            "gymDays",
            "sessionMinutes",
            "equipment",
            "confidence",
            "fullSimulation",
            "constraints",
            "result",
        )
        version(r, 1)
        val equipment = array(r, "equipment", 8).map { station(it.jsonPrimitive.content) }
        require(equipment.toSet().size == equipment.size) { "A station is listed twice." }
        return HyroxRace(
            choice<HyroxDivision>(r, "division"),
            text(r, "standard", 20),
            choice<HyroxExperience>(r, "experience"),
            integer(r, "gymDays"),
            integer(r, "sessionMinutes"),
            equipment.toSet(),
            row(r.getValue("confidence")).let { all ->
                all.keys.associate { station(it) to choice<StationConfidence>(all, it) }
            },
            bool(r, "fullSimulation"),
            text(r, "constraints", 1000),
            if (isNull(r, "result")) null else result(row(r.getValue("result"))),
        )
    }

    private fun station(name: String): HyroxStation =
        requireNotNull(HyroxStation.entries.firstOrNull { it.name == name }) {
            "Unknown HYROX station."
        }

    private fun result(r: JsonObject): HyroxResult {
        fields(
            r,
            "finishSeconds",
            "runs",
            "stations",
            "roxzoneSeconds",
            "penaltySeconds",
            "finished",
            "notes",
        )
        fun times(key: String): List<Long?> =
            array(r, key, 8)
                .also { require(it.size == 8) { "A HYROX race has eight of each." } }
                .map { if (it is JsonNull) null else it.jsonPrimitive.long }
        return HyroxResult(
            nullableLong(r, "finishSeconds"),
            times("runs").mapIndexedNotNull { i, it -> it?.let { time -> i + 1 to time } }.toMap(),
            times("stations")
                .mapIndexedNotNull { i, it -> it?.let { time -> HyroxStation.entries[i] to time } }
                .toMap(),
            nullableLong(r, "roxzoneSeconds"),
            nullableLong(r, "penaltySeconds"),
            bool(r, "finished"),
            text(r, "notes", 2000),
        )
    }
}
