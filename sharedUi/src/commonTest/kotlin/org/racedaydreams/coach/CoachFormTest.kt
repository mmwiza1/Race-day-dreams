package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.racedaydreams.coach.body.bodyWeightIn
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.body.MeasurementPlausibility

class CoachFormTest {
    @Test
    fun aProblemNamesItsFieldAndClearsWhenThatFieldChanges() {
        val form = FormState()
        form.submit("Check.") { numberIn("Distance (km)", "abc", "Enter a number.") }
        assertEquals("Distance (km)" to "Enter a number.", form.field to form.message)
        form.edited("Notes")
        assertEquals("Enter a number.", form.message)
        form.edited("Distance (km)")
        assertNull(form.message)
        form.submit("Check.") { error("Storage is full.") }
        assertEquals(null to "Storage is full.", form.field to form.message)
        form.submit("Check.") {}
        assertNull(form.message)
    }

    @Test
    fun typedNumbersAreReadOrRefusedAndNeverBecomeZero() {
        assertEquals(82.5, numberIn("Load", "82,5", "No."))
        assertNull(optionalNumberIn("Effort", " ", "No."))
        for (text in listOf("", "ten", "1.2.3", "NaN")) assertEquals(
            "Load",
            assertFailsWith<FieldProblem> { numberIn("Load", text, "No.") }.field,
        )
        assertFailsWith<FieldProblem> { wholeIn("Rounds", "2.5", "No.") }
        assertFailsWith<FieldProblem> { clockIn("Start", "25:10") }
        assertFailsWith<FieldProblem> { dateIn("Race date", "2027-02-30") }
    }

    @Test
    fun theInnermostFieldNameIsKept() {
        val problem =
            assertFailsWith<FieldProblem> {
                inField("Outer") { inField("Inner") { require(false) { "Wrong." } } }
            }
        assertEquals("Inner" to "Wrong.", problem.field to problem.message)
    }

    /** DATA-03: 900 kg was saved without a word. */
    @Test
    fun anUnusualBodyWeightIsAskedAboutAndAnImpossibleOneRefused() {
        fun ask(kg: Double, last: Double? = null) =
            MeasurementPlausibility.weightQuestion(kg, last, MassUnit.KG)
        assertNull(ask(72.5))
        assertNull(ask(30.0))
        assertNull(ask(300.0))
        assertNull(ask(75.0, last = 72.0))
        assertEquals(
            "You entered 900 kg. That is unusual for a body weight. Is it right?",
            ask(900.0, last = 72.0),
        )
        // Pounds typed as kilograms.
        assertEquals(
            "You entered 160 kg. Your last weight was 72.5 kg. Is it right?",
            ask(160.0, last = 72.5),
        )
        for (text in listOf("0", "-5", "1001", "seventy", "")) assertFailsWith<FieldProblem> {
            bodyWeightIn("Weight (kg)", text, MassUnit.KG)
        }
        assertEquals(900.0, bodyWeightIn("Weight (kg)", "900", MassUnit.KG))
        assertNull(MeasurementPlausibility.heightQuestion(1.78, "178 cm"))
        assertEquals(
            "You entered 17.8 cm. That is unusual for an adult's height. Is it right?",
            MeasurementPlausibility.heightQuestion(0.178, "17.8 cm"),
        )
    }
}
