package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals

/** C1-39: a time can be typed on a keyboard that has no colon. */
class ClockEntryTest {
    private fun typed(keys: String) =
        keys.fold("") { text, key -> if (key == '<') text.dropLast(1) else clockTyped(text + key) }

    @Test
    fun colonsAreWrittenAsTheDigitsArrive() {
        assertEquals("75", typed("75"))
        assertEquals("1:30", typed("130"))
        assertEquals("32:30", typed("3230"))
        assertEquals("1:05:00", typed("10500"))
        assertEquals("18:30", typed("1830"))
        assertEquals("0:45", typed("045"))
        assertEquals("4:30", typed("0430"))
    }

    @Test
    fun aTimeTypedOrPastedWithColonsIsLeftAlone() {
        assertEquals("32:30", typed("32:30"))
        assertEquals("1:05:00", typed("1:05:00"))
        assertEquals("1:05:00", clockTyped("1:05:00"))
        assertEquals("about 30", clockTyped("about 30"))
    }

    @Test
    fun aMistakeCanBeDeletedAndTypedAgain() {
        assertEquals("32:35", typed("3230<5"))
        assertEquals("3:25", typed("3:2<25"))
    }

    @Test
    fun anEarlyStartTimeIsReadAsMorning() {
        assertEquals("09:05", startClock(typed("0905")))
        assertEquals("18:30", startClock(typed("1830")))
        assertEquals("soon", startClock("soon"))
    }
}
