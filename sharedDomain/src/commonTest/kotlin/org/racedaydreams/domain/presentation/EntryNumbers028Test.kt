package org.racedaydreams.domain.presentation

import kotlin.test.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile

/** 0.28 UX26-011: typed values are read predictably and problems are named, never hidden. */
class EntryNumbers028Test {
    @Test
    fun commaAndPointDecimalsAreBothRead() {
        assertEquals(82.5, EntryNumbers.decimal("82,5"))
        assertEquals(82.5, EntryNumbers.decimal(" 82.5 "))
        assertNull(EntryNumbers.decimal("8,2,5"))
        assertNull(EntryNumbers.decimal("1,000.5"))
        assertNull(EntryNumbers.decimal("abc"))
        assertEquals(82.5, MassText.parse("82,5", MassUnit.KG))
    }

    @Test
    fun problemsNameTheFieldAndNothingIsConvertedSilently() {
        val p = MeasurementProfile.LOAD_REPS
        assertEquals(null, EntryNumbers.setProblem(p, true, "22,5", "8", "", "", ""))
        assertTrue(EntryNumbers.setProblem(p, true, "22kg", "8", "", "", "")!!.startsWith("Load"))
        assertTrue(
            EntryNumbers.setProblem(p, true, "20", "8.5", "", "", "")!!.startsWith("Repetitions")
        )
        assertTrue(EntryNumbers.setProblem(p, true, "20", "8", "", "", "11")!!.startsWith("Effort"))
        assertNull(EntryNumbers.setProblem(p, true, "20", "", "", "", ""))
        assertNotNull(
            EntryNumbers.setProblem(p, true, "20", "", "", "", "", requireComplete = true)
        )
        assertNull(EntryNumbers.setProblem(p, true, "350", "1", "", "", ""))
        assertTrue(
            EntryNumbers.setProblem(MeasurementProfile.DURATION, false, "", "", "0", "", "")!!
                .startsWith("Duration")
        )
    }
}
