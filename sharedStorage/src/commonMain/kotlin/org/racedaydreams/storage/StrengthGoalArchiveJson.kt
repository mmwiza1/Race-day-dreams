package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.isNull
import org.racedaydreams.storage.GymStoredJson.nullableInteger
import org.racedaydreams.storage.GymStoredJson.nullableLong
import org.racedaydreams.storage.GymStoredJson.nullableNumber
import org.racedaydreams.storage.GymStoredJson.nullableText
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/**
 * Strength goal payloads (schema 23) and the backup "strengthGoals" section (root backup 16+). A
 * goal links to a workout and set by identity only; no health reading is ever stored in one.
 */
object StrengthGoalArchiveJson {
    fun decode(input: JsonObject?): StrengthGoals {
        if (input == null) return StrengthGoals.EMPTY
        fields(input, "version", "goals")
        version(input, 1)
        return StrengthGoals(array(input, "goals", StrengthGoals.MAX_GOALS).map { goal(row(it)) })
    }

    fun element(goals: StrengthGoals): JsonObject =
        buildJsonObject {
                put("version", 1)
                put("goals", buildJsonArray { goals.all.forEach { add(goal(it)) } })
            }
            .also { decode(it) }

    fun goal(value: StrengthGoal): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("kind", value.kind.name)
        put("target", target(value.target))
        put("priority", value.priority.name)
        put("createdAt", value.createdAt.toString())
        put("offset", value.offset.toString())
        put("targetDate", value.targetDate?.toString())
        put("status", value.status.name)
        put("sessionsPerWeek", value.sessionsPerWeek)
        put("note", value.note)
        put(
            "changes",
            buildJsonArray {
                for (c in value.changes) add(
                    buildJsonObject {
                        put("at", c.at.toString())
                        put("kind", c.kind.name)
                        put("target", c.target?.let { target(it) } ?: JsonNull)
                        put("targetDate", c.targetDate?.toString())
                        put("priority", c.priority?.name)
                    }
                )
            },
        )
        put("result", value.result?.let { result(it) } ?: JsonNull)
    }

    fun goal(r: JsonObject): StrengthGoal {
        fields(
            r,
            "version",
            "id",
            "kind",
            "target",
            "priority",
            "createdAt",
            "offset",
            "targetDate",
            "status",
            "sessionsPerWeek",
            "note",
            "changes",
            "result",
        )
        version(r, 1)
        return StrengthGoal(
            text(r, "id", 200),
            choice<StrengthGoalKind>(r, "kind"),
            target(child(r, "target")),
            choice<StrengthGoal.Priority>(r, "priority"),
            instant(r, "createdAt"),
            StoredOffset.parse(text(r, "offset", 32)),
            date(r, "targetDate"),
            choice<StrengthGoal.Status>(r, "status"),
            nullableInteger(r, "sessionsPerWeek"),
            text(r, "note", StrengthGoal.MAX_NOTE),
            array(r, "changes", StrengthGoal.MAX_CHANGES).map {
                val c = row(it)
                fields(c, "at", "kind", "target", "targetDate", "priority")
                StrengthGoal.Change(
                    instant(c, "at"),
                    choice<StrengthGoal.ChangeKind>(c, "kind"),
                    if (isNull(c, "target")) null else target(child(c, "target")),
                    date(c, "targetDate"),
                    if (isNull(c, "priority")) null
                    else choice<StrengthGoal.Priority>(c, "priority"),
                )
            },
            if (isNull(r, "result")) null else result(child(r, "result")),
        )
    }

    /** "type" names the target, so a later release can add another one. */
    private fun target(value: StrengthGoalTarget): JsonObject = buildJsonObject {
        when (value) {
            is StrengthGoalTarget.Performance -> {
                put("type", "PERFORMANCE")
                put("exercise", value.exerciseId)
                put("kilograms", value.kilograms)
                put("loadBasis", value.loadBasis.name)
                put("repetitions", value.repetitions)
                put("seconds", value.seconds)
                put("configuration", value.configuration)
            }
            is StrengthGoalTarget.Consistency -> {
                put("type", "CONSISTENCY")
                put("sessionsPerWeek", value.sessionsPerWeek)
                put("weeks", value.weeks)
            }
            is StrengthGoalTarget.Muscles -> {
                put("type", "MUSCLES")
                put("areas", buildJsonArray { value.areas.map { it.name }.sorted().forEach(::add) })
            }
            StrengthGoalTarget.None -> put("type", "NONE")
        }
    }

    private fun target(r: JsonObject): StrengthGoalTarget =
        when (text(r, "type", 32)) {
            "PERFORMANCE" -> {
                fields(
                    r,
                    "type",
                    "exercise",
                    "kilograms",
                    "loadBasis",
                    "repetitions",
                    "seconds",
                    "configuration",
                )
                StrengthGoalTarget.Performance(
                    text(r, "exercise", 200),
                    nullableNumber(r, "kilograms"),
                    choice<ExerciseConventions.Load>(r, "loadBasis"),
                    nullableInteger(r, "repetitions"),
                    nullableLong(r, "seconds"),
                    nullableText(r, "configuration", 40),
                )
            }
            "CONSISTENCY" -> {
                fields(r, "type", "sessionsPerWeek", "weeks")
                StrengthGoalTarget.Consistency(integer(r, "sessionsPerWeek"), integer(r, "weeks"))
            }
            "MUSCLES" -> {
                fields(r, "type", "areas")
                val names =
                    array(r, "areas", ExerciseMetadata.BodyArea.entries.size).map {
                        val name = it as? JsonPrimitive
                        if (name == null || !name.isString) GymStoredJson.invalid("areas text")
                        enumValueOf<ExerciseMetadata.BodyArea>(name.content)
                    }
                StrengthGoalTarget.Muscles(names.toSet())
            }
            "NONE" -> {
                fields(r, "type")
                StrengthGoalTarget.None
            }
            else -> GymStoredJson.invalid("goal target")
        }

    private fun result(value: StrengthGoalResult): JsonObject = buildJsonObject {
        put("at", value.at.toString())
        put("date", value.date.toString())
        put("workout", value.workoutId)
        put("set", value.setId)
        put("kilograms", value.kilograms)
        put("repetitions", value.repetitions)
        put("seconds", value.seconds)
    }

    private fun result(r: JsonObject): StrengthGoalResult {
        fields(r, "at", "date", "workout", "set", "kilograms", "repetitions", "seconds")
        return StrengthGoalResult(
            instant(r, "at"),
            StoredDate.parse(text(r, "date", 32)),
            nullableText(r, "workout", 256),
            nullableText(r, "set", 256),
            nullableNumber(r, "kilograms"),
            nullableInteger(r, "repetitions"),
            nullableLong(r, "seconds"),
        )
    }

    private fun instant(r: JsonObject, key: String): Instant =
        StoredInstant.parse(text(r, key, 128))

    private fun date(r: JsonObject, key: String): LocalDate? =
        nullableText(r, key, 32)?.let { StoredDate.parse(it) }
}
