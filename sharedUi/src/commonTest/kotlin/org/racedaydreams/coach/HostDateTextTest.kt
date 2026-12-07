package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.racedaydreams.domain.time.CalendarDates

/** The ISO bridge used by native date fields: exact calendar days, no time zones. */
class HostDateTextTest {
    @Test
    fun isoTextIsZeroPaddedAndRoundTrips() {
        val dates =
            listOf(
                CalendarDates.of(2026, 1, 5),
                CalendarDates.of(2024, 2, 29),
                CalendarDates.of(2026, 3, 29),
                CalendarDates.of(2026, 10, 25),
                CalendarDates.of(2026, 12, 31),
            )
        assertEquals("2026-01-05", dates.first().isoDateText())
        dates.forEach { assertEquals(it, isoDateOrNull(it.isoDateText())) }
    }

    @Test
    fun onlyOneExactValidDateIsAccepted() {
        assertEquals(CalendarDates.of(2026, 12, 7), isoDateOrNull(" 2026-12-07 "))
        listOf(
                "",
                "2026-2-03",
                "07/12/2026",
                "2026-02-30",
                "2025-02-29",
                "2026-13-01",
                "2026-12-07T00",
            )
            .forEach { assertNull(isoDateOrNull(it), it) }
    }
}
