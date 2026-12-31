package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.number
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version
import org.racedaydreams.storage.GymStoredJson.whole

/**
 * 0.42: gym workouts from a health app, and the backup "importedWorkouts" section (root 21+). The
 * backup says which workout it was and what the athlete answered. Heart rate, calories and distance
 * are left out, like every other health reading; the next import fills them in again.
 */
object ImportedWorkoutsJson {
    private const val MOST = 20_000

    fun decode(input: JsonObject?): List<ImportedWorkout> {
        if (input == null) return emptyList()
        fields(input, "version", "workouts")
        version(input, 1)
        val rows =
            array(input, "workouts", MOST).map {
                val value = row(it)
                WorkoutStructureJson.fieldsWith(value, setOf("answers"), "source")
                source(child(value, "source"))
                    .copy(
                        answers =
                            if ("answers" in value) answers(child(value, "answers"))
                            else ImportedAnswers.NONE
                    )
            }
        require(rows.map { it.id }.toSet().size == rows.size) { "Duplicate imported workout." }
        require(rows.map { it.provider to it.recordId }.toSet().size == rows.size) {
            "Duplicate imported workout."
        }
        return rows
    }

    fun element(values: List<ImportedWorkout>): JsonObject =
        buildJsonObject {
                put("version", 1)
                put(
                    "workouts",
                    buildJsonArray {
                        for (value in values) add(
                            buildJsonObject {
                                put("source", source(value))
                                if (value.answers != ImportedAnswers.NONE)
                                    put("answers", answers(value.answers))
                            }
                        )
                    },
                )
            }
            .also { decode(it) }

    /** Details saved under an import's id need the import they belong to. */
    fun requireOwners(imports: List<ImportedWorkout>, sessions: Set<String>) {
        val known = imports.map { it.id }.toSet()
        require(sessions.all { !ImportedWorkouts.owns(it) || it in known }) {
            "An imported workout is missing from this backup."
        }
    }

    internal fun source(value: ImportedWorkout): JsonObject = buildJsonObject {
        put("id", value.id)
        put("provider", value.provider)
        put("recordId", value.recordId)
        put("app", value.sourceApp)
        value.device?.let { put("device", it) }
        put("kind", value.kind.name)
        put("sourceKind", value.sourceKind)
        value.title?.let { put("title", it) }
        put("start", value.start.toString())
        put("end", value.end.toString())
        put("offset", value.offsetSeconds)
        if (value.goneAtSource) put("gone", true)
    }

    internal fun source(value: JsonObject): ImportedWorkout {
        WorkoutStructureJson.fieldsWith(
            value,
            setOf("device", "title", "gone"),
            "id",
            "provider",
            "recordId",
            "app",
            "kind",
            "sourceKind",
            "start",
            "end",
            "offset",
        )
        return ImportedWorkout(
            text(value, "id", 256),
            text(value, "provider", 20),
            text(value, "recordId", 200),
            text(value, "app", 200),
            if ("device" in value) text(value, "device", 80) else null,
            choice(value, "kind"),
            text(value, "sourceKind", 80),
            if ("title" in value) text(value, "title", 200) else null,
            StoredInstant.parse(text(value, "start", 64)),
            StoredInstant.parse(text(value, "end", 64)),
            integer(value, "offset"),
            goneAtSource = "gone" in value && bool(value, "gone"),
        )
    }

    internal fun answers(value: ImportedAnswers): JsonObject = buildJsonObject {
        value.kind?.let { put("kind", it.name) }
        value.focus?.let { put("focus", it.name) }
        value.placeId?.let { put("placeId", it) }
        value.placeName?.let { put("placeName", it) }
        value.sameAs?.let { put("sameAs", twin(it)) }
        if (value.separateFrom.isNotEmpty())
            put(
                "separateFrom",
                buildJsonArray {
                    value.separateFrom.sortedWith(compareBy({ it.kind }, { it.id })).forEach {
                        add(twin(it))
                    }
                },
            )
        if (value.removed) put("removed", true)
    }

    internal fun answers(value: JsonObject): ImportedAnswers {
        WorkoutStructureJson.fieldsWith(
            value,
            setOf("kind", "focus", "placeId", "placeName", "sameAs", "separateFrom", "removed"),
        )
        return ImportedAnswers(
            if ("kind" in value) choice<ImportedKind>(value, "kind") else null,
            if ("focus" in value) choice<WorkoutFocus>(value, "focus") else null,
            if ("placeId" in value) text(value, "placeId", 256) else null,
            if ("placeName" in value) text(value, "placeName", 200) else null,
            if ("sameAs" in value) twin(child(value, "sameAs")) else null,
            if ("separateFrom" in value)
                array(value, "separateFrom", 200).map { twin(row(it)) }.toSet()
            else emptySet(),
            "removed" in value && bool(value, "removed"),
        )
    }

    private fun twin(value: WorkoutTwin) = buildJsonObject {
        put("kind", value.kind.name)
        put("id", value.id)
    }

    private fun twin(value: JsonObject): WorkoutTwin {
        fields(value, "kind", "id")
        return WorkoutTwin(choice(value, "kind"), text(value, "id", 256))
    }

    internal fun measures(value: WorkoutMeasures): JsonObject = buildJsonObject {
        value.activeSeconds?.let { put("activeSeconds", it) }
        value.activeCalories?.let { put("activeCalories", it) }
        value.totalCalories?.let { put("totalCalories", it) }
        value.averageHeartRate?.let { put("averageHeart", it) }
        value.highestHeartRate?.let { put("highestHeart", it) }
        value.metres?.let { put("metres", it) }
        if (value.heart.isNotEmpty())
            put("heart", value.heart.joinToString(";") { "${it.secondsIn},${it.beats}" })
        if (value.parts.isNotEmpty())
            put(
                "parts",
                buildJsonArray {
                    for (part in value.parts) add(
                        buildJsonObject {
                            put("name", part.name)
                            put("from", part.fromSeconds)
                            put("to", part.toSeconds)
                            part.repetitions?.let { put("reps", it) }
                        }
                    )
                },
            )
    }

    internal fun measures(value: JsonObject): WorkoutMeasures {
        fun number(key: String) = if (key in value) number(value, key) else null
        return WorkoutMeasures(
            if ("activeSeconds" in value) whole(value, "activeSeconds") else null,
            number("activeCalories"),
            number("totalCalories"),
            number("averageHeart"),
            number("highestHeart"),
            number("metres"),
            if ("heart" in value)
                text(value, "heart", 100_000).split(';').map {
                    val (at, beats) = it.split(',')
                    HeartSample(at.toInt(), beats.toInt())
                }
            else emptyList(),
            if ("parts" in value)
                array(value, "parts", 200).map {
                    val part = row(it)
                    SourcePart(
                        text(part, "name", 80),
                        integer(part, "from"),
                        integer(part, "to"),
                        if ("reps" in part) integer(part, "reps") else null,
                    )
                }
            else emptyList(),
        )
    }
}
