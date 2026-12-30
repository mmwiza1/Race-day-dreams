package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.StoredJson.array
import org.racedaydreams.storage.StoredJson.bool
import org.racedaydreams.storage.StoredJson.exactLong
import org.racedaydreams.storage.StoredJson.number
import org.racedaydreams.storage.StoredJson.prose
import org.racedaydreams.storage.StoredJson.required
import org.racedaydreams.storage.StoredJson.requiredInteger
import org.racedaydreams.storage.StoredJson.requiredNumber
import org.racedaydreams.storage.StoredJson.row

/** Original CoachingJson actuals. Decode frozen definitions, never today's catalogue or targets. */
object StrengthEvidenceJson {
    fun encodeExercise(exercise: StrengthExercise): String = exercise(exercise).toString()

    fun decodeExercise(text: String): StrengthExercise = readExercise(StoredJson.objectValue(text))

    internal fun exercise(exercise: StrengthExercise): JsonObject = buildJsonObject {
        put("id", exercise.id())
        put("name", exercise.name())
        put("region", exercise.region().name)
        put("mode", exercise.mode().name)
        put("estimate", exercise.estimateOneRepMax())
        put("measurement", exercise.measurement().name)
    }

    internal fun readExercise(row: JsonObject): StrengthExercise {
        val mode = StrengthExercise.Mode.valueOf(row.required("mode"))
        val measurement =
            if (row.containsKey("measurement"))
                StrengthExercise.MeasurementProfile.valueOf(row.required("measurement"))
            else if (mode == StrengthExercise.Mode.BODYWEIGHT)
                StrengthExercise.MeasurementProfile.REPS_ONLY
            else StrengthExercise.MeasurementProfile.LOAD_REPS
        return StrengthExercise(
            row.required("id"),
            row.required("name"),
            StrengthExercise.Region.valueOf(row.required("region")),
            mode,
            row.bool("estimate"),
            measurement,
        )
    }

    fun encodeSession(session: StrengthSession): String = session(session).toString()

    internal fun session(session: StrengthSession): JsonObject = buildJsonObject {
        put("id", session.id())
        put("startedAt", session.startedAt().toString())
        put("offset", session.offset().toString())
        put("duration", session.duration().toString())
        put("rpe", StoredJson.nullable(session.rpe()))
        put("notes", session.notes())
        put(
            "exercises",
            buildJsonArray {
                for (exercise in session.exercises()) add(
                    buildJsonObject {
                        put("exercise", exercise(exercise.exercise()))
                        put("sets", buildJsonArray { exercise.sets().forEach { add(set(it)) } })
                    }
                )
            },
        )
        if (session.blocks().isNotEmpty())
            put(WorkoutStructureJson.BLOCKS, WorkoutStructureJson.records(session.blocks()))
        if (session.remembered().isNotEmpty()) put(REMEMBERED, remembered(session.remembered()))
    }

    internal fun set(set: StrengthSession.SetEntry): JsonObject = buildJsonObject {
        put("id", set.id())
        put("reps", set.reps())
        put("kg", set.kilograms())
        put("rpe", StoredJson.nullable(set.rpe()))
        put("warmUp", set.warmUp())
        put("seconds", set.durationSeconds()?.let { JsonPrimitive(it) } ?: JsonNull)
        put("metres", StoredJson.nullable(set.distanceMetres()))
        put("rir", StoredJson.nullable(set.repetitionsInReserve()))
        SetDetailsJson.write(this, set)
    }

    fun decodeSession(text: String): StrengthSession = readSession(StoredJson.objectValue(text))

    /** 0.25 Part 8G.2 (F25-21): exercise groups of an unsaved past-workout draft. */
    fun encodeExerciseSets(groups: List<StrengthSession.ExerciseSets>): String =
        buildJsonObject {
                put(
                    "exercises",
                    buildJsonArray {
                        for (group in groups) add(
                            buildJsonObject {
                                put("exercise", exercise(group.exercise()))
                                put(
                                    "sets",
                                    buildJsonArray { group.sets().forEach { add(set(it)) } },
                                )
                            }
                        )
                    },
                )
            }
            .toString()

    fun decodeExerciseSets(text: String): List<StrengthSession.ExerciseSets> =
        StoredJson.objectValue(text).array("exercises", 100).map {
            val item = it.row()
            StrengthSession.ExerciseSets(
                readExercise(item.getValue("exercise").row()),
                item.array("sets", 100).map { readSet(it.row()) },
            )
        }

    internal fun readSession(row: JsonObject): StrengthSession =
        StrengthSession(
            row.required("id"),
            StoredInstant.parse(row.required("startedAt")),
            StoredOffset.parse(row.required("offset")),
            StoredDuration.parse(row.required("duration")),
            row.number("rpe"),
            row.prose("notes"),
            row.array("exercises", 100).map {
                val item = it.row()
                StrengthSession.ExerciseSets(
                    readExercise(item.getValue("exercise").row()),
                    item.array("sets", 100).map { readSet(it.row()) },
                )
            },
            WorkoutStructureJson.optionalRecords(row),
            if (REMEMBERED in row) readRemembered(GymStoredJson.array(row, REMEMBERED, 100))
            else emptyList(),
        )

    /** 0.42: written only when there is one, so every older workout keeps its exact bytes. */
    private const val REMEMBERED = "remembered"

    internal fun remembered(values: List<RememberedExercise>): JsonArray = buildJsonArray {
        for (value in values) add(
            buildJsonObject {
                put("exercise", exercise(value.exercise))
                value.sets?.let { put("sets", it) }
                value.repetitions?.let { put("reps", it) }
                value.kilograms?.let { put("kg", it) }
                if (value.note.isNotEmpty()) put("note", value.note)
            }
        )
    }

    internal fun readRemembered(values: JsonArray): List<RememberedExercise> =
        values.map {
            with(GymStoredJson) {
                val row = row(it)
                WorkoutStructureJson.fieldsWith(
                    row,
                    setOf("sets", "reps", "kg", "note"),
                    "exercise",
                )
                RememberedExercise(
                    readExercise(child(row, "exercise")),
                    if ("sets" in row) integer(row, "sets") else null,
                    if ("reps" in row) integer(row, "reps") else null,
                    if ("kg" in row) number(row, "kg") else null,
                    if ("note" in row) text(row, "note", 200) else "",
                )
            }
        }

    fun encodeRemembered(values: List<RememberedExercise>): String = remembered(values).toString()

    fun decodeRemembered(text: String): List<RememberedExercise> =
        readRemembered(Json.parseToJsonElement(text) as JsonArray)

    internal fun readSet(row: JsonObject): StrengthSession.SetEntry =
        SetDetailsJson.read(row, readBaseSet(row))

    private fun readBaseSet(row: JsonObject): StrengthSession.SetEntry =
        StrengthSession.SetEntry.measured(
            row.required("id"),
            row.requiredInteger("reps"),
            row.requiredNumber("kg"),
            row.number("rpe"),
            row.bool("warmUp"),
            if (row["seconds"] == null || row["seconds"] == JsonNull) null
            else row.exactLong("seconds"),
            row.number("metres"),
            row.number("rir"),
            SetDetailsJson.measures(row),
        )

    /** New engine/association sections require every field, unlike historical coaching payloads. */
    fun encodeAcceptedSession(actual: StrengthSession): String =
        GymStoredJson.write(session(actual)).also { decodeAcceptedSession(it) }

    fun decodeAcceptedSession(payload: String): StrengthSession =
        readAcceptedSession(GymStoredJson.read(payload))

    internal fun readAcceptedSession(value: JsonObject): StrengthSession {
        with(GymStoredJson) {
            WorkoutStructureJson.fieldsWith(
                value,
                setOf(WorkoutStructureJson.BLOCKS, REMEMBERED),
                "id",
                "startedAt",
                "offset",
                "duration",
                "rpe",
                "notes",
                "exercises",
            )
            text(value, "id", 256)
            text(value, "startedAt", 64)
            text(value, "offset", 16)
            text(value, "duration", 64)
            nullableNumber(value, "rpe")
            text(value, "notes", 10000)
            for (item in array(value, "exercises", 100)) {
                val block = row(item)
                fields(block, "exercise", "sets")
                val exercise = child(block, "exercise")
                fields(exercise, "id", "name", "region", "mode", "estimate", "measurement")
                text(exercise, "id", 256)
                text(exercise, "name", 120)
                choice<StrengthExercise.Region>(exercise, "region")
                choice<StrengthExercise.Mode>(exercise, "mode")
                bool(exercise, "estimate")
                choice<StrengthExercise.MeasurementProfile>(exercise, "measurement")
                for (item in array(block, "sets", 100)) {
                    val set = row(item)
                    SetDetailsJson.fields(
                        set,
                        "id",
                        "reps",
                        "kg",
                        "rpe",
                        "warmUp",
                        "seconds",
                        "metres",
                        "rir",
                    )
                    text(set, "id", 256)
                    integer(set, "reps")
                    number(set, "kg")
                    nullableNumber(set, "rpe")
                    bool(set, "warmUp")
                    nullableLong(set, "seconds")
                    nullableNumber(set, "metres")
                    nullableNumber(set, "rir")
                }
            }
        }
        return readSession(value)
    }
}
