package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.Assistance
import org.racedaydreams.domain.strength.DistanceSource
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.SetMeasures
import org.racedaydreams.domain.strength.StrengthSession

/**
 * 0.24 Part 7D optional set details. Keys are written only when a set carries the detail, so a set
 * without details encodes exactly as it did before 0.24 and older payloads read unchanged.
 */
internal object SetDetailsJson {
    const val SETTING = "setting"
    const val DROP_SET = "dropSet"
    const val COUNT_BASIS = "countBasis"
    const val LOAD_BASIS = "loadBasis"
    /** 0.25 Part 8C: equipment configuration identifier, written only when present. */
    const val CONFIGURATION = "configuration"
    /** 0.34: other measurements of the same effort, written only when present. */
    const val MEASURES = "measures"
    val keys = setOf(SETTING, DROP_SET, COUNT_BASIS, LOAD_BASIS, CONFIGURATION, MEASURES)
    private val measureKeys =
        setOf(
            "seconds",
            "metres",
            "reps",
            "calories",
            "sledIncluded",
            "targetMetres",
            "distanceSource",
            "assistance",
        )

    fun write(builder: JsonObjectBuilder, set: StrengthSession.SetEntry) {
        set.setting()?.let { builder.put(SETTING, it) }
        if (set.dropSet()) builder.put(DROP_SET, true)
        set.countBasis()?.let { builder.put(COUNT_BASIS, it.name) }
        set.loadBasis()?.let { builder.put(LOAD_BASIS, it.name) }
        set.configuration()?.let { builder.put(CONFIGURATION, it) }
        set.measures()?.let { also ->
            builder.putJsonObject(MEASURES) {
                also.seconds?.let { put("seconds", it) }
                also.metres?.let { put("metres", it) }
                also.repetitions?.let { put("reps", it) }
                also.calories?.let { put("calories", it) }
                also.sledIncluded?.let { put("sledIncluded", it) }
                also.targetMetres?.let { put("targetMetres", it) }
                also.distanceSource?.let { put("distanceSource", it.name) }
                also.assistance?.let { help ->
                    putJsonObject("assistance") {
                        put("kind", help.kind.name)
                        help.kilograms?.let { put("kg", it) }
                        help.band?.let { put("band", it) }
                    }
                }
            }
        }
    }

    /** Strict guard: exactly [base] plus any subset of the optional detail keys. */
    fun fields(row: JsonObject, vararg base: String) {
        val required = base.toSet()
        if (!row.keys.containsAll(required) || !(row.keys - required).all { it in keys })
            GymStoredJson.invalid("required/unknown fields")
    }

    fun measures(row: JsonObject): SetMeasures? {
        val value = row[MEASURES] ?: return null
        val also = value as? JsonObject ?: GymStoredJson.invalid(MEASURES)
        if (also.isEmpty() || !measureKeys.containsAll(also.keys)) GymStoredJson.invalid(MEASURES)
        fun <T> read(key: String, convert: (JsonPrimitive) -> T?): T? =
            also[key]?.let {
                (it as? JsonPrimitive)?.takeUnless { p -> p.isString }?.let(convert)
                    ?: GymStoredJson.invalid(key)
            }
        return SetMeasures(
            read("seconds") { it.longOrNull },
            read("metres") { it.doubleOrNull },
            read("reps") { it.intOrNull },
            read("calories") { it.intOrNull },
            read("sledIncluded") { it.booleanOrNull },
            read("targetMetres") { it.doubleOrNull },
            also["distanceSource"]?.let { choice<DistanceSource>(it, "distanceSource") },
            also["assistance"]?.let(::assistance),
        )
    }

    private fun assistance(value: JsonElement): Assistance {
        val row = value as? JsonObject ?: GymStoredJson.invalid("assistance")
        WorkoutStructureJson.fieldsWith(row, setOf("kg", "band"), "kind")
        return Assistance(
            choice<Assistance.Kind>(row.getValue("kind"), "assistance"),
            if ("kg" in row) GymStoredJson.number(row, "kg") else null,
            if ("band" in row) GymStoredJson.text(row, "band", 40) else null,
        )
    }

    /** [set] must already carry its [measures], because calories may be its main measurement. */
    fun read(row: JsonObject, set: StrengthSession.SetEntry): StrengthSession.SetEntry {
        if (keys.none { it in row }) return set
        val setting =
            row[SETTING]?.let {
                (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content
                    ?: GymStoredJson.invalid(SETTING)
            }
        val drop =
            row[DROP_SET]?.let {
                (it as? JsonPrimitive)?.booleanOrNull ?: GymStoredJson.invalid(DROP_SET)
            } ?: false
        val configuration =
            row[CONFIGURATION]?.let {
                (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content
                    ?: GymStoredJson.invalid(CONFIGURATION)
            }
        return set.withDetails(
                setting,
                drop,
                row[COUNT_BASIS]?.let { choice<ExerciseConventions.Count>(it, COUNT_BASIS) },
                row[LOAD_BASIS]?.let { choice<ExerciseConventions.Load>(it, LOAD_BASIS) },
            )
            .withConfiguration(configuration)
    }

    private inline fun <reified T : Enum<T>> choice(value: JsonElement, key: String): T {
        val text =
            (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: GymStoredJson.invalid(key)
        return enumValues<T>().firstOrNull { it.name == text } ?: GymStoredJson.invalid(key)
    }
}
