package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.coach.strength.historicalPbRecord
import org.racedaydreams.coach.strength.historicalPbValue
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.HistoricalStrengthRecord.DatePrecision
import org.racedaydreams.domain.time.CalendarDates

/** 0.25 Part 8G.2 (F25-20): the iOS historical PB form follows Android's form rules. */
class HistoricalPbFormTest {
    private val today = CalendarDates.of(2026, 12, 13)
    private val loaded =
        ExerciseCatalog.exercises().first {
            it.measurement().name == "LOAD_REPS" && it.id() != "overhead-march"
        }
    private val timed = ExerciseCatalog.exercises().first { it.measurement().usesDuration() }
    private val march = ExerciseCatalog.definition("overhead-march")!!.exercise()

    private fun record(
        exercise: org.racedaydreams.domain.strength.StrengthExercise?,
        load: String = "100",
        measure: String = "5",
        precision: DatePrecision = DatePrecision.UNKNOWN,
        date: String = "",
        unit: MassUnit = MassUnit.KG,
    ) = historicalPbRecord("id", exercise, null, unit, load, measure, precision, date, " ", today)

    @Test
    fun loadIsStoredInKilogramsAndBlankNotesAreDropped() {
        val pounds = record(loaded, load = "220", unit = MassUnit.LB).getOrThrow()
        assertEquals(MassUnit.LB.toKilograms(220.0), pounds.kilograms())
        assertEquals(5, pounds.reps())
        assertNull(pounds.date())
        assertNull(pounds.notes())
        assertEquals(
            "220 lb × 5 reps",
            historicalPbValue(pounds, MassUnit.LB) { it.toString().removeSuffix(".0") },
        )
    }

    @Test
    fun durationsUseTheSharedParser() {
        val hold = record(timed, load = "", measure = "1:30").getOrThrow()
        assertEquals(90L, hold.durationSeconds())
    }

    @Test
    fun datesMustBeValidAndNotInTheFuture() {
        assertTrue(record(loaded, precision = DatePrecision.EXACT, date = "2026-13-01").isFailure)
        val future = record(loaded, precision = DatePrecision.EXACT, date = "2026-12-14")
        assertEquals("A historical PB cannot be in the future.", future.exceptionOrNull()?.message)
        val approx =
            record(loaded, precision = DatePrecision.APPROXIMATE, date = "2024-06-01").getOrThrow()
        assertEquals(CalendarDates.of(2024, 6, 1), approx.date())
    }

    @Test
    fun missingValuesAndConfigurationExercisesAreRejected() {
        assertEquals("Choose an exercise.", record(null).exceptionOrNull()?.message)
        assertEquals(
            "Enter the number of reps.",
            record(loaded, measure = "x").exceptionOrNull()?.message,
        )
        assertEquals(
            "Log a past workout to record the equipment configuration.",
            record(march).exceptionOrNull()?.message,
        )
    }
}
