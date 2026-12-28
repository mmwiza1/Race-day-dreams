package org.racedaydreams.domain.body

import kotlin.jvm.JvmStatic
import kotlin.math.abs
import org.racedaydreams.domain.presentation.MassText

/**
 * 0.38 DATA-03: typed measurements worth a second look before they are kept. This only decides
 * whether to ask. A real but unusual value is saved once the athlete confirms it, and records
 * already stored, imported or restored are never judged, changed or removed.
 */
object MeasurementPlausibility {
    private val USUAL_KILOGRAMS = 30.0..300.0
    private val USUAL_METRES = 1.2..2.3

    /** A change from the last weight above this share is more often a slip or the wrong unit. */
    private const val LARGE_CHANGE = 0.2

    /** What to ask about a typed weight, or null when it needs no question. */
    @JvmStatic
    fun weightQuestion(kilograms: Double, previousKilograms: Double?, unit: MassUnit): String? {
        val typed = MassText.label(kilograms, unit)
        return when {
            kilograms !in USUAL_KILOGRAMS ->
                "You entered $typed. That is unusual for a body weight. Is it right?"
            previousKilograms != null &&
                previousKilograms > 0 &&
                abs(kilograms - previousKilograms) / previousKilograms > LARGE_CHANGE ->
                "You entered $typed. Your last weight was ${MassText.label(previousKilograms, unit)}. Is it right?"
            else -> null
        }
    }

    /** What to ask about a typed height, written as [typed], or null when it needs no question. */
    @JvmStatic
    fun heightQuestion(metres: Double, typed: String): String? =
        if (metres in USUAL_METRES) null
        else "You entered $typed. That is unusual for an adult's height. Is it right?"
}
