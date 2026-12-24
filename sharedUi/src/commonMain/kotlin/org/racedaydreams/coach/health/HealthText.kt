package org.racedaydreams.coach.health

import kotlin.math.round
import org.racedaydreams.coach.grouped
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.health.*

/** The words and units for imported readings, the same on both platforms. */
internal class HealthText(private val unit: MassUnit, private val decimal: (Double) -> String) {
    fun value(measure: HealthMeasure, value: Double): String =
        when (measure) {
            HealthMeasure.SLEEP_MINUTES,
            HealthMeasure.EXERCISE_MINUTES -> duration(value)
            HealthMeasure.VO2_MAX -> decimal(round(value * 10) / 10)
            HealthMeasure.BODY_FAT -> "${decimal(round(value * 10) / 10)}%"
            HealthMeasure.LEAN_MASS -> mass(value)
            HealthMeasure.STEPS -> grouped(round(value).toLong())
            else -> "${grouped(round(value).toLong())} ${measure.unit}"
        }

    fun mass(kilograms: Double): String =
        "${decimal(round(unit.fromKilograms(kilograms) * 10) / 10)} ${unit.name.lowercase()}"

    fun coverage(summary: HealthAnalytics.Summary): String {
        val days = summary.daysRecorded
        val noun =
            when {
                summary.measure == HealthMeasure.SLEEP_MINUTES ->
                    if (days == 1) "night" else "nights"
                else -> if (days == 1) "day" else "days"
            }
        return "$days $noun recorded"
    }

    companion object {
        fun duration(minutes: Double): String {
            val total = round(minutes).toLong()
            return if (total < 60) "$total min" else "${total / 60} h ${total % 60} min"
        }

        fun clock(minutes: Int): String =
            "${(minutes / 60).toString().padStart(2, '0')}:${(minutes % 60).toString().padStart(2, '0')}"

        /** Plain comparison with the person's own past. It never says good, bad or recovered. */
        fun standing(summary: HealthAnalytics.Summary): String =
            when (summary.standing) {
                PersonalRange.Standing.USUAL -> "Around your usual"
                PersonalRange.Standing.ABOVE -> "Above your usual"
                PersonalRange.Standing.BELOW -> "Below your usual"
                PersonalRange.Standing.UNKNOWN ->
                    if (summary.sourceChanged) "New source, no comparison yet"
                    else "Not enough days to compare yet"
            }

        /** The app name where we know it; otherwise the identifier the health app gave. */
        fun source(id: String): String =
            when {
                id == "Health Connect aggregate" -> "Health Connect daily total"
                id == "Apple Health total" -> "Apple Health daily total"
                id == "com.sec.android.app.shealth" -> "Samsung Health"
                id == "com.google.android.apps.fitness" -> "Google Fit"
                id == "com.fitbit.FitbitMobile" -> "Fitbit"
                id == "com.garmin.android.apps.connectmobile" ||
                    id == "com.garmin.connect.mobile" -> "Garmin Connect"
                id.startsWith("com.apple.health") -> "Apple Health"
                else -> id
            }

        fun status(
            measure: HealthMeasure,
            state: HealthSignalsState,
            hidesRefusal: Boolean,
        ): String {
            if (measure !in state.connected)
                return if (state.access[measure] == HealthAccess.UNSUPPORTED)
                    "Not available on this phone"
                else "Off"
            return when (state.imports[measure]?.outcome) {
                null -> "Waiting for the first update"
                HealthImportOutcome.IMPORTED -> "Up to date"
                HealthImportOutcome.NO_DATA ->
                    if (hidesRefusal) "Nothing found. Check access in the Health app"
                    else "On, but nothing recorded"
                HealthImportOutcome.NOT_ALLOWED -> "Off"
                HealthImportOutcome.UNSUPPORTED -> "Not available on this phone"
                HealthImportOutcome.FAILED -> "Last update failed. Saved readings are kept"
            }
        }

        fun about(measure: HealthMeasure): String =
            when (measure) {
                HealthMeasure.SLEEP_MINUTES ->
                    "Time asleep, without time awake when your device records it. If a source gives only the length of the session, that length is used. Sleep stages are estimates by a watch or ring. Naps are kept separate and not added to the night."
                HealthMeasure.RESTING_HR ->
                    "Your heart rate at rest, worked out by your watch. It varies with sleep, heat, stress, alcohol, illness and training, so look at several days rather than one."
                HealthMeasure.HRV_RMSSD ->
                    "The variation in time between heartbeats, measured as RMSSD. It varies a lot from day to day and differs between devices. It cannot be compared with SDNN values."
                HealthMeasure.HRV_SDNN ->
                    "The variation in time between heartbeats, measured by Apple as SDNN. It varies a lot from day to day and differs between devices. It cannot be compared with RMSSD values."
                HealthMeasure.VO2_MAX ->
                    "An estimate of aerobic fitness made by your watch from outdoor activity, not a laboratory test. Change over months says more than single values."
                HealthMeasure.STEPS ->
                    "The daily total from your phone's health app, which counts overlapping phone and watch steps once. Today is left out of averages until it is over."
                HealthMeasure.ACTIVE_ENERGY ->
                    "Your watch's estimate of energy used by moving. Estimates can be far from the true value. This is not advice about eating or weight."
                HealthMeasure.EXERCISE_MINUTES ->
                    "Minutes your Apple Watch counted as brisk activity. This differs from the training time you record here."
                HealthMeasure.BODY_FAT,
                HealthMeasure.LEAN_MASS ->
                    "An estimate from a scale or watch. It changes with hydration, food and time of day. Compare readings from the same device over weeks; lower is not automatically better."
            }
    }
}
