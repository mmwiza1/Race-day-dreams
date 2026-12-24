package org.racedaydreams.domain.health

import kotlin.math.abs
import kotlin.math.max
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.32: the one definition of "your usual range", for screens and coaching. It compares a person
 * only with their own earlier readings, never with other people.
 *
 * Reference: the 28 days before the last 7. Middle value, not average, so one odd reading does not
 * move it. The range is twice the usual day-to-day difference, and never narrower than a share of
 * the middle value that ordinary measurement noise can reach.
 */
data class PersonalRange(val centre: Double, val margin: Double, val days: Int) {
    val low: Double
        get() = centre - margin

    val high: Double
        get() = centre + margin

    enum class Standing {
        /** Too few comparable days: this is unknown, not good and not bad. */
        UNKNOWN,
        USUAL,
        ABOVE,
        BELOW,
    }

    fun standing(recent: Double): Standing =
        when {
            abs(recent - centre) <= margin -> Standing.USUAL
            recent > centre -> Standing.ABOVE
            else -> Standing.BELOW
        }

    companion object {
        const val RECENT_DAYS = 7
        const val REFERENCE_DAYS = 28
        const val MINIMUM_RECENT = 4
        const val MINIMUM_REFERENCE = 14

        fun noise(measure: HealthMeasure): Double =
            when (measure) {
                HealthMeasure.HRV_RMSSD,
                HealthMeasure.HRV_SDNN -> 0.15
                HealthMeasure.STEPS,
                HealthMeasure.ACTIVE_ENERGY,
                HealthMeasure.EXERCISE_MINUTES -> 0.25
                // Watches misjudge a night by more than the 8% used for steadier readings.
                HealthMeasure.SLEEP_MINUTES -> 0.10
                else -> 0.08
            }

        /** Null until there are enough reference days. */
        fun of(reference: List<Double>, noise: Double): PersonalRange? {
            if (reference.size < MINIMUM_REFERENCE) return null
            val centre = requireNotNull(median(reference))
            if (centre <= 0) return null
            val spread = requireNotNull(median(reference.map { abs(it - centre) }))
            return PersonalRange(centre, max(2 * spread, noise * centre), reference.size)
        }

        fun median(values: List<Double>): Double? {
            if (values.isEmpty()) return null
            val sorted = values.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[middle]
            else (sorted[middle - 1] + sorted[middle]) / 2
        }

        /**
         * One source is used, never a mixture: the one with the most recorded days in the last five
         * weeks, then the most recent, then by name. So a single reading from another app cannot
         * replace a watch that is worn every night.
         */
        fun source(days: Map<String, Collection<LocalDate>>, today: LocalDate): String? =
            days.entries
                .filter { it.value.isNotEmpty() }
                .sortedWith(
                    compareByDescending<Map.Entry<String, Collection<LocalDate>>> { entry ->
                            entry.value
                                .map { it.toEpochDay() }
                                .distinct()
                                .count { it in today.toEpochDay() - 34..today.toEpochDay() }
                        }
                        .thenByDescending { entry -> entry.value.maxOf { it.toEpochDay() } }
                        .thenBy { it.key }
                )
                .firstOrNull()
                ?.key
    }
}
