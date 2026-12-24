package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.StrengthExercise

/**
 * 0.28 UX26-011: one reading of typed numbers for set entry, and the message shown beside the entry
 * when a value cannot be saved. A comma decimal ("82,5") is read as 82.5; nothing is silently
 * rounded, converted or clamped, and no limit is added beyond those the stored set already
 * enforces.
 */
object EntryNumbers {
    /** The typed decimal, or null when it is not a number. Accepts one comma as the separator. */
    @JvmStatic
    fun decimal(text: String): Double? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val normalised =
            if (',' in trimmed && '.' !in trimmed && trimmed.count { it == ',' } == 1)
                trimmed.replace(',', '.')
            else trimmed
        return normalised.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    @JvmStatic fun whole(text: String): Int? = text.trim().toIntOrNull()

    /**
     * The first problem with a typed set, naming the field, or null when it can be saved. Empty
     * required fields are reported only when [requireComplete] is true, so a half-typed set is not
     * flagged while the person is still entering it.
     */
    @JvmStatic
    fun setProblem(
        profile: StrengthExercise.MeasurementProfile,
        loaded: Boolean,
        kilograms: String,
        repetitions: String,
        seconds: String,
        metres: String,
        effort: String,
        requireComplete: Boolean = false,
        calories: String = "",
    ): String? {
        if (loaded && profile.usesLoad() && kilograms.isNotBlank()) {
            val value = decimal(kilograms) ?: return "Load: enter a number, for example 22.5."
            if (value < 0) return "Load: enter zero or more."
        }
        if (profile.usesReps()) {
            if (repetitions.isBlank()) {
                if (requireComplete) return "Repetitions: enter how many you completed."
            } else {
                val value = whole(repetitions) ?: return "Repetitions: enter a whole number."
                if (value < 0) return "Repetitions: enter zero or more."
            }
        }
        if (profile.usesDuration()) {
            if (seconds.isBlank()) {
                if (requireComplete) return "Duration: enter the seconds completed."
            } else {
                val value = whole(seconds) ?: return "Duration: enter whole seconds."
                if (value <= 0) return "Duration: enter more than zero seconds."
            }
        }
        if (profile.usesDistance()) {
            if (metres.isBlank()) {
                if (requireComplete) return "Distance: enter the metres completed."
            } else {
                val value = decimal(metres) ?: return "Distance: enter a number of metres."
                if (value <= 0) return "Distance: enter more than zero metres."
            }
        }
        if (profile.usesCalories()) {
            if (calories.isBlank()) {
                if (requireComplete) return "Calories: enter the figure on the machine."
            } else if ((whole(calories) ?: -1) < 0) return "Calories: enter a whole number."
        }
        if (effort.isNotBlank()) {
            val value = decimal(effort) ?: return "Effort: enter a number from 0 to 10."
            if (value < 0 || value > 10) return "Effort: enter a number from 0 to 10."
        }
        return null
    }
}
