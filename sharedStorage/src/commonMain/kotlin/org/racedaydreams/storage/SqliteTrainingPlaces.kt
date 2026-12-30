package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.TrainingDay
import org.racedaydreams.domain.strength.TrainingPlace
import org.racedaydreams.domain.strength.TrainingWeek
import org.racedaydreams.domain.strength.WorkoutBlock
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.invalid
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/** Where the athlete trains (schema 27) and the backup "trainingPlaces" section (root 20+). */
class SqliteTrainingPlaces(private val database: SqlDatabase) {
    fun all(): List<TrainingPlace> =
        database
            .query("SELECT payload FROM training_places ORDER BY id")
            .map { TrainingWeekJson.place(GymStoredJson.read(it[0].sqlText())) }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))

    fun save(place: TrainingPlace) =
        database.transaction {
            val others = all().filter { it.id != place.id }
            require(others.size < TrainingPlace.LIMIT) {
                "You have ${TrainingPlace.LIMIT} places. Remove one first."
            }
            require(others.none { it.name.equals(place.name, ignoreCase = true) }) {
                "You already have a place called ${place.name}."
            }
            write(place)
        }

    /** Programmes keep their own copy, so removing a place changes none of them. */
    fun delete(id: String) =
        database.execute("DELETE FROM training_places WHERE id=?", listOf(SqlValue.Text(id)))

    fun replaceFromBackup(places: List<TrainingPlace>) =
        database.transaction {
            database.execute("DELETE FROM training_places")
            places.forEach(::write)
        }

    private fun write(place: TrainingPlace) =
        database.execute(
            "INSERT OR REPLACE INTO training_places(id,payload) VALUES(?,?)",
            listOf(
                SqlValue.Text(place.id),
                SqlValue.Text(GymStoredJson.write(TrainingWeekJson.place(place))),
            ),
        )
}

/** 0.41: places, and the athlete's own week inside programme settings. */
object TrainingWeekJson {
    const val WEEK = "week"

    /** A backup made before 0.41 has none. */
    fun decodePlaces(input: JsonObject?): List<TrainingPlace> {
        if (input == null) return emptyList()
        fields(input, "version", "places")
        version(input, 1)
        val rows = array(input, "places", TrainingPlace.LIMIT).map { place(row(it)) }
        require(rows.map { it.id }.toSet().size == rows.size) { "Duplicate place." }
        return rows
    }

    fun element(places: List<TrainingPlace>): JsonObject =
        buildJsonObject {
                put("version", 1)
                put("places", buildJsonArray { places.forEach { add(place(it)) } })
            }
            .also { decodePlaces(it) }

    fun place(value: TrainingPlace): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("name", value.name)
        put("kind", value.kind.name)
        put("equipment", names(value.equipment))
    }

    fun place(value: JsonObject): TrainingPlace {
        fields(value, "version", "id", "name", "kind", "equipment")
        version(value, 1)
        return TrainingPlace(
            text(value, "id", 256),
            text(value, "name", TrainingPlace.NAME_LENGTH),
            choice(value, "kind"),
            set(value, "equipment"),
        )
    }

    internal fun week(value: TrainingWeek): JsonObject = buildJsonObject {
        if (value.days.isNotEmpty())
            putJsonObject("days") {
                for (day in value.days.keys.sortedBy { it.ordinal }) put(
                    day.name,
                    day(value.days.getValue(day)),
                )
            }
        muscles(value.favour, value.spare)
        if (value.formats.isNotEmpty()) put("formats", names(value.formats))
    }

    internal fun week(value: JsonObject): TrainingWeek {
        known(value, "days", "favour", "spare", "formats")
        val days =
            if ("days" !in value) emptyMap()
            else
                child(value, "days").let { rows ->
                    rows.keys.associate { name ->
                        val day =
                            DayOfWeek.entries.firstOrNull { it.name == name } ?: invalid("days")
                        day to day(child(rows, name))
                    }
                }
        return TrainingWeek(
            days,
            set(value, "favour"),
            set(value, "spare"),
            set<WorkoutBlock.Kind>(value, "formats"),
        )
    }

    private fun day(value: TrainingDay): JsonObject = buildJsonObject {
        value.minutes?.let { put("minutes", it) }
        value.placeId?.let { put("placeId", it) }
        value.placeName?.let { put("placeName", it) }
        value.equipment?.let { put("equipment", names(it)) }
        muscles(value.favour, value.spare)
        value.format?.let { put("format", it.name) }
    }

    private fun day(value: JsonObject): TrainingDay {
        known(value, "minutes", "placeId", "placeName", "equipment", "favour", "spare", "format")
        return TrainingDay(
            if ("minutes" in value) integer(value, "minutes") else null,
            if ("placeId" in value) text(value, "placeId", 256) else null,
            if ("placeName" in value) text(value, "placeName", TrainingPlace.NAME_LENGTH) else null,
            if ("equipment" in value) set(value, "equipment") else null,
            set<BodyArea>(value, "favour"),
            set<BodyArea>(value, "spare"),
            if ("format" in value) choice<WorkoutBlock.Kind>(value, "format") else null,
        )
    }

    private fun JsonObjectBuilder.muscles(favour: Set<BodyArea>, spare: Set<BodyArea>) {
        if (favour.isNotEmpty()) put("favour", names(favour))
        if (spare.isNotEmpty()) put("spare", names(spare))
    }

    private fun known(value: JsonObject, vararg keys: String) =
        WorkoutStructureJson.fieldsWith(value, keys.toSet())

    private fun names(values: Collection<Enum<*>>): JsonArray = buildJsonArray {
        values.map { it.name }.sorted().forEach { add(it) }
    }

    /** Read in the enum's own order, whatever the order in the file. */
    private inline fun <reified T : Enum<T>> set(value: JsonObject, key: String): Set<T> {
        if (key !in value) return emptySet()
        val names =
            array(value, key, enumValues<T>().size).map {
                (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content ?: invalid(key)
            }
        val found = enumValues<T>().filter { it.name in names }
        if (found.size != names.size) invalid(key)
        return found.toSet()
    }
}
