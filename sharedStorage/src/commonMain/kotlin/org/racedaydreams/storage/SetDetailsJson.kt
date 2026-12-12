package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.ExerciseConventions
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
    val keys = setOf(SETTING, DROP_SET, COUNT_BASIS, LOAD_BASIS)

    fun write(builder: JsonObjectBuilder, set: StrengthSession.SetEntry) {
        set.setting()?.let { builder.put(SETTING, it) }
        if (set.dropSet()) builder.put(DROP_SET, true)
        set.countBasis()?.let { builder.put(COUNT_BASIS, it.name) }
        set.loadBasis()?.let { builder.put(LOAD_BASIS, it.name) }
    }

    /** Strict guard: exactly [base] plus any subset of the optional detail keys. */
    fun fields(row: JsonObject, vararg base: String) {
        val required = base.toSet()
        if (!row.keys.containsAll(required) || !(row.keys - required).all { it in keys })
            GymStoredJson.invalid("required/unknown fields")
    }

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
        return set.withDetails(
            setting,
            drop,
            row[COUNT_BASIS]?.let { choice<ExerciseConventions.Count>(it, COUNT_BASIS) },
            row[LOAD_BASIS]?.let { choice<ExerciseConventions.Load>(it, LOAD_BASIS) },
        )
    }

    private inline fun <reified T : Enum<T>> choice(value: JsonElement, key: String): T {
        val text =
            (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: GymStoredJson.invalid(key)
        return enumValues<T>().firstOrNull { it.name == text } ?: GymStoredJson.invalid(key)
    }
}
