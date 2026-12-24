package org.racedaydreams.testing

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.storage.SqliteHealthSignals

/** Invented readings for screenshots and tests: a year from one made-up watch, with gaps. */
object HealthFixture {
    private val zone = LocalZone { ZoneId.systemDefault().rules.getOffset(it) }

    fun readings(today: LocalDate, days: Int = 370): List<HealthReading> =
        (0 until days).flatMap { ago ->
            val day = today.minusDays(ago.toLong())
            val wave = kotlin.math.sin(ago / 9.0)
            val wobble = (ago * 7 % 11 - 5).toDouble()
            // Weekends off now and then, so the charts show honest gaps.
            if (ago % 13 == 5) return@flatMap emptyList()
            val wake = day.atTime(6, 30).plusMinutes((wobble * 5).toLong()).atZone(ZoneId.systemDefault()).toInstant()
            val asleep = 438 + wave * 18 + wobble * 6
            val start = wake.minusSeconds(((asleep + 24) * 60).toLong())
            listOfNotNull(
                one(HealthMeasure.SLEEP_MINUTES, day, start, wake, asleep, SleepStages(24.0, asleep * .56, asleep * .2, asleep * .24, 0.0)),
                one(HealthMeasure.RESTING_HR, day, wake, wake, 52 + wave * 1.5 + wobble / 5 + ago / 90.0),
                one(HealthMeasure.HRV_RMSSD, day, wake, wake, 46 - wave * 4 + wobble),
                if (ago % 6 == 0) one(HealthMeasure.VO2_MAX, day, wake, wake, 47.8 - ago / 130.0) else null,
                total(HealthMeasure.STEPS, day, 8600 + wobble * 420 + wave * 900),
                total(HealthMeasure.ACTIVE_ENERGY, day, 540 + wobble * 22 + wave * 60),
                if (ago % 7 == 1) one(HealthMeasure.BODY_FAT, day, wake, wake, 17.6 + ago / 260.0) else null,
                if (ago % 7 == 1) one(HealthMeasure.LEAN_MASS, day, wake, wake, 58.4 - ago / 500.0) else null,
            )
        }

    private fun total(measure: HealthMeasure, day: LocalDate, value: Double): HealthReading? {
        val start = day.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val end = minOf(day.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusSeconds(1), Instant.now())
        return HealthReading.orNull(measure, day.toString(), start, end, value, "Health Connect aggregate", Instant.now(), null, zone)
    }

    private fun one(measure: HealthMeasure, day: LocalDate, start: Instant, end: Instant, value: Double, stages: SleepStages? = null) =
        HealthReading.orNull(
            measure, "demo-$measure-$day", start, end, value, "com.example.demowatch", Instant.now(),
            null, zone, "Demo watch", stages,
        )

    fun save(context: Context, today: LocalDate) = runBlocking(Dispatchers.IO) {
        val store = SqliteHealthSignals(AndroidSqlConnection.forApplication(context))
        for ((measure, rows) in readings(today).groupBy { it.measure }) store.commit(
            HealthSignalChange(measure, rows),
            HealthImportState(measure, HealthImportOutcome.IMPORTED, Instant.now(), Instant.now(), "demo", today.minusDays(400), rows.size),
        )
    }
}
