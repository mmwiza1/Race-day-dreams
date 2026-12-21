package org.racedaydreams.coach

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.28 UX26-021: the move picker never offers the session's own date or a past date. */
class MoveDate028Test {
    private val today = LocalDate.of(2026, 12, 15)
    private val session = LocalDate.of(2026, 12, 16)

    @Test
    fun currentDateAndPastDatesAreNotSelectable() {
        assertFalse(selectableDate(session, today, null, session))
        assertFalse(selectableDate(today.minusDays(1), today, null, session))
        assertTrue(selectableDate(today, today, null, session))
        assertTrue(selectableDate(session.plusDays(1), today, null, session))
    }

    @Test
    fun unboundedPickerStillAcceptsAnyDate() {
        assertTrue(selectableDate(today.minusYears(5), null, null, null))
    }
}
