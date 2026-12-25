package org.racedaydreams.storage

import kotlin.jvm.JvmStatic
import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.invalid
import org.racedaydreams.storage.GymStoredJson.nullableInteger
import org.racedaydreams.storage.GymStoredJson.nullableLong
import org.racedaydreams.storage.GymStoredJson.nullableNumber
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.whole

/**
 * 0.34: the one encoder for blocks, used by both platforms. Every key it adds elsewhere is written
 * only when present, so workouts without blocks keep exactly the bytes they always had.
 */
object WorkoutStructureJson {
    const val STRUCTURE = "structure"
    const val BLOCKS = "blocks"
    const val BLOCK_ID = "blockId"
    const val CALORIES = "calories"
    const val LADDER = "ladder"
    /** 0.35: parts of a block done one by one, and the time between them entered later. */
    const val SEGMENTS = "segments"
    const val TRANSITIONS = "transitionSeconds"

    /** Exactly [base], plus any of [optional]. */
    internal fun fieldsWith(row: JsonObject, optional: Set<String>, vararg base: String) {
        val required = base.toSet()
        if (!row.keys.containsAll(required) || !optional.containsAll(row.keys - required))
            invalid("required/unknown fields")
    }

    @JvmStatic fun writeStructure(value: WorkoutStructure): String = structure(value).toString()

    @JvmStatic
    fun readStructure(text: String): WorkoutStructure = readStructure(GymStoredJson.read(text))

    internal fun structure(value: WorkoutStructure): JsonObject = buildJsonObject {
        put("totalSeconds", number(value.totalSeconds))
        put("preparationSeconds", value.preparationSeconds)
        put("cooldownSeconds", value.cooldownSeconds)
        put(BLOCKS, buildJsonArray { value.blocks.forEach { add(block(it)) } })
    }

    internal fun readStructure(row: JsonObject): WorkoutStructure {
        fields(row, "totalSeconds", "preparationSeconds", "cooldownSeconds", BLOCKS)
        return WorkoutStructure(
            nullableInteger(row, "totalSeconds"),
            integer(row, "preparationSeconds"),
            integer(row, "cooldownSeconds"),
            array(row, BLOCKS, 20).map { readBlock(row(it)) },
        )
    }

    private fun block(value: WorkoutBlock): JsonObject = buildJsonObject {
        put("id", value.id)
        put("title", value.title)
        put("kind", value.kind.name)
        put("purpose", value.purpose.name)
        put("slotIds", buildJsonArray { value.slotIds.forEach { add(it) } })
        put("seconds", number(value.seconds))
        put("rounds", number(value.rounds))
        put("workSeconds", number(value.workSeconds))
        put("restSeconds", number(value.restSeconds))
        put("stationRestSeconds", number(value.stationRestSeconds))
        put("alternating", value.alternating)
        put("transitionSeconds", value.transitionSeconds)
        put("optional", value.optional)
        put("locked", value.locked)
    }

    private fun readBlock(row: JsonObject): WorkoutBlock {
        fields(
            row,
            "id",
            "title",
            "kind",
            "purpose",
            "slotIds",
            "seconds",
            "rounds",
            "workSeconds",
            "restSeconds",
            "stationRestSeconds",
            "alternating",
            "transitionSeconds",
            "optional",
            "locked",
        )
        return WorkoutBlock(
            text(row, "id", 256),
            text(row, "title", 60),
            choice(row, "kind"),
            choice(row, "purpose"),
            ids(row, "slotIds", 20),
            nullableInteger(row, "seconds"),
            nullableInteger(row, "rounds"),
            nullableInteger(row, "workSeconds"),
            nullableInteger(row, "restSeconds"),
            nullableInteger(row, "stationRestSeconds"),
            bool(row, "alternating"),
            integer(row, "transitionSeconds"),
            bool(row, "optional"),
            bool(row, "locked"),
        )
    }

    @JvmStatic fun writeProgress(values: List<BlockProgress>): String = progress(values).toString()

    @JvmStatic fun readProgress(text: String): List<BlockProgress> = readProgress(list(text))

    internal fun progress(values: List<BlockProgress>): JsonArray = buildJsonArray {
        for (value in values) add(
            buildJsonObject {
                put(BLOCK_ID, value.blockId)
                put("startedAtMillis", value.startedAtMillis)
                put("endedAtMillis", number(value.endedAtMillis))
                put("outcome", value.outcome?.let { JsonPrimitive(it.name) } ?: JsonNull)
                put("rounds", value.rounds)
                put("partialRepetitions", number(value.partialRepetitions))
                put("intervals", intervals(value.intervals))
                put("adjustmentSeconds", value.adjustmentSeconds)
                if (value.segments.isNotEmpty()) put(SEGMENTS, segments(value.segments))
            }
        )
    }

    internal fun readProgress(values: JsonArray): List<BlockProgress> {
        if (values.size > 20) invalid("block limit")
        return values.map {
            val row = row(it)
            fieldsWith(
                row,
                setOf(SEGMENTS),
                BLOCK_ID,
                "startedAtMillis",
                "endedAtMillis",
                "outcome",
                "rounds",
                "partialRepetitions",
                "intervals",
                "adjustmentSeconds",
            )
            BlockProgress(
                text(row, BLOCK_ID, 256),
                whole(row, "startedAtMillis"),
                nullableLong(row, "endedAtMillis"),
                if (GymStoredJson.isNull(row, "outcome")) null
                else choice<BlockOutcome>(row, "outcome"),
                integer(row, "rounds"),
                nullableInteger(row, "partialRepetitions"),
                readIntervals(row),
                integer(row, "adjustmentSeconds"),
                readSegments(row),
            )
        }
    }

    @JvmStatic fun writeRecords(values: List<BlockRecord>): String = records(values).toString()

    @JvmStatic fun readRecords(text: String): List<BlockRecord> = readRecords(list(text))

    internal fun records(values: List<BlockRecord>): JsonArray = buildJsonArray {
        for (value in values) add(
            buildJsonObject {
                put("block", block(value.block))
                put("stations", FrozenGymWorkoutJson.slots(value.stations))
                put("outcome", value.outcome.name)
                put("elapsedSeconds", StoredJson.nullable(value.elapsedSeconds))
                put("rounds", number(value.rounds))
                put("partialRepetitions", number(value.partialRepetitions))
                put("intervals", intervals(value.intervals))
                put("setIds", buildJsonArray { value.setIds.forEach { add(it) } })
                if (value.segments.isNotEmpty()) put(SEGMENTS, segments(value.segments))
                value.transitionSeconds?.let { put(TRANSITIONS, it) }
            }
        )
    }

    internal fun readRecords(values: JsonArray): List<BlockRecord> {
        if (values.size > 20) invalid("block limit")
        return values.map {
            val row = row(it)
            fieldsWith(
                row,
                setOf(SEGMENTS, TRANSITIONS),
                "block",
                "stations",
                "outcome",
                "elapsedSeconds",
                "rounds",
                "partialRepetitions",
                "intervals",
                "setIds",
            )
            BlockRecord(
                readBlock(child(row, "block")),
                FrozenGymWorkoutJson.readSlots(array(row, "stations", 20)),
                choice(row, "outcome"),
                nullableNumber(row, "elapsedSeconds"),
                nullableInteger(row, "rounds"),
                nullableInteger(row, "partialRepetitions"),
                readIntervals(row),
                ids(row, "setIds", 10000),
                readSegments(row),
                if (TRANSITIONS in row) integer(row, TRANSITIONS) else null,
            )
        }
    }

    /** Blocks of a stored workout, or none for one saved without them. */
    internal fun optionalRecords(row: JsonObject): List<BlockRecord> =
        if (BLOCKS in row) readRecords(array(row, BLOCKS, 20)) else emptyList()

    @JvmStatic
    fun writeLadder(steps: List<GymWorkoutDefinition.LadderStep>): String = ladder(steps).toString()

    @JvmStatic
    fun readLadder(text: String): List<GymWorkoutDefinition.LadderStep> = readLadder(list(text))

    internal fun ladder(steps: List<GymWorkoutDefinition.LadderStep>): JsonArray = buildJsonArray {
        for (step in steps) add(
            buildJsonObject {
                put("reps", step.repetitions)
                put("kg", StoredJson.nullable(step.kilograms))
            }
        )
    }

    internal fun readLadder(values: JsonArray): List<GymWorkoutDefinition.LadderStep> {
        if (values.size !in 2..30) invalid("ladder limit")
        return values.map {
            val row = row(it)
            fields(row, "reps", "kg")
            GymWorkoutDefinition.LadderStep(integer(row, "reps"), nullableNumber(row, "kg"))
        }
    }

    private fun segments(values: List<BlockPart>): JsonArray = buildJsonArray {
        for (value in values) add(
            buildJsonObject {
                put("kind", value.kind.name)
                put("slotId", value.slotId?.let { JsonPrimitive(it) } ?: JsonNull)
                put("round", value.round)
                put("startMillis", value.startMillis)
                put("endMillis", number(value.endMillis))
                put("outcome", value.outcome?.let { JsonPrimitive(it.name) } ?: JsonNull)
                put("setId", value.setId?.let { JsonPrimitive(it) } ?: JsonNull)
            }
        )
    }

    private fun readSegments(row: JsonObject): List<BlockPart> {
        if (SEGMENTS !in row) return emptyList()
        val rows = array(row, SEGMENTS, 500)
        if (rows.isEmpty()) invalid(SEGMENTS)
        return rows.map {
            val value = row(it)
            fields(value, "kind", "slotId", "round", "startMillis", "endMillis", "outcome", "setId")
            fun optional(key: String) =
                if (GymStoredJson.isNull(value, key)) null else text(value, key, 256)
            BlockPart(
                choice(value, "kind"),
                optional("slotId"),
                integer(value, "round"),
                whole(value, "startMillis"),
                nullableLong(value, "endMillis"),
                if (GymStoredJson.isNull(value, "outcome")) null
                else choice<BlockPart.Outcome>(value, "outcome"),
                optional("setId"),
            )
        }
    }

    private fun intervals(values: List<IntervalResult>): JsonArray = buildJsonArray {
        for (value in values) add(
            buildJsonObject {
                put("index", value.index)
                put("outcome", value.outcome.name)
            }
        )
    }

    private fun readIntervals(row: JsonObject): List<IntervalResult> =
        array(row, "intervals", 100).map {
            val value = row(it)
            fields(value, "index", "outcome")
            IntervalResult(integer(value, "index"), choice(value, "outcome"))
        }

    private fun ids(row: JsonObject, key: String, limit: Int): List<String> =
        array(row, key, limit).map {
            val value = it as? JsonPrimitive
            if (value == null || !value.isString || value.content.length > 256) invalid(key)
            value.content
        }

    private fun list(text: String): JsonArray =
        array(GymStoredJson.read("{\"rows\":$text}"), "rows", 100)

    private fun number(value: Number?): JsonElement = value?.let { JsonPrimitive(it) } ?: JsonNull
}
