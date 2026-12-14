package org.racedaydreams.coach

/*
 * The V3 exercise-progression and muscle-group workload cards were replaced in 0.25 Part 8F by
 * the shared report cards in StrengthInsights.kt (trend, progression, muscle coverage) and the
 * per-exercise Progress tab. Only the set-count wording they shared remains here.
 */

/**
 * Working-set counts as people say them: "279 sets", "1 set", and one decimal only where a count is
 * genuinely fractional (e.g. split secondary credit). Presentation only.
 */
internal fun setCount(value: Double, decimal: (Double) -> String): String {
    val whole = value == kotlin.math.floor(value) && !value.isInfinite()
    val number = if (whole) value.toLong().toString() else decimal(value)
    return if (whole && value.toLong() == 1L) "$number set" else "$number sets"
}
