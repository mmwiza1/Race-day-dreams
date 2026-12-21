package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * 0.28 UX26-024: the single source for equipment chip labels and selection state, shared by Gym Now
 * and the programme wizard. Bodyweight is always available, so an otherwise empty selection is
 * shown — and kept — as "Bodyweight" selected rather than nothing.
 */
object EquipmentChoices {
    const val BODYWEIGHT = "bodyweight"

    /** Sentence-case label: "Dumbbells", "Pull-up bar", "Q-Rope". */
    @JvmStatic
    fun label(value: String): String =
        when (value) {
            "q-rope" -> "Q-Rope"
            else -> value.replaceFirstChar { it.uppercaseChar() }
        }

    /** The selection actually used: an empty choice means bodyweight only. */
    @JvmStatic
    fun effective(selection: Collection<String>): List<String> =
        if (selection.isEmpty()) listOf(BODYWEIGHT) else selection.distinct()

    @JvmStatic
    fun selected(value: String, selection: Collection<String>): Boolean =
        value in effective(selection)

    /** Toggles [value]; removing the last item leaves bodyweight selected, matching the summary. */
    @JvmStatic
    fun toggle(selection: Collection<String>, value: String): List<String> {
        val current = effective(selection)
        return effective(if (value in current) current - value else current + value)
    }

    @JvmStatic
    fun bodyweightOnly(selection: Collection<String>): Boolean =
        effective(selection) == listOf(BODYWEIGHT)
}
