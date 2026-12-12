package org.racedaydreams.domain.strength

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.domain.time.Offsets

class HistoricalStrengthTimingTest {
    private val zone = LocalZone.fixed(Offsets.ofTotalSeconds(3600))
    // 2026-12-05T18:00:00+01:00
    private val now =
        Instants.ofEpochSecond(CalendarDates.of(2026, 12, 5).toEpochDay() * 86_400 + 17 * 3600)

    private fun session(startEpoch: Long, minutes: Long?) =
        StrengthSession(
            "w",
            Instants.ofEpochSecond(startEpoch),
            Offsets.ofTotalSeconds(3600),
            minutes?.let { Durations.ofMinutes(it) } ?: StrengthSession.UNRECORDED_DURATION,
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.exercises().first(),
                    listOf(StrengthSession.SetEntry("s", 5, 20.0, null, false, null, null, null)),
                )
            ),
        )

    @Test
    fun earlierDayStartsAtLocalNoon() {
        val t =
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 1), "45", null, now, zone)
        assertEquals(
            CalendarDates.of(2026, 12, 1).toEpochDay() * 86_400 + 11 * 3600,
            t.start.getEpochSecond(),
        )
        assertEquals(3600, t.offset.getTotalSeconds())
        assertEquals(45 * 60L, t.duration.getSeconds())
    }

    @Test
    fun todayEndsNoLaterThanNow() {
        val t =
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 5), "60", null, now, zone)
        assertEquals(now.getEpochSecond() - 3600, t.start.getEpochSecond())
    }

    @Test
    fun blankDurationIsUnrecorded() {
        val t =
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 1), " ", null, now, zone)
        assertEquals(StrengthSession.UNRECORDED_DURATION, t.duration)
    }

    @Test
    fun futureDatesAndBadDurationsAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 6), "", null, now, zone)
        }
        assertFailsWith<IllegalArgumentException> {
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 1), "0", null, now, zone)
        }
        assertFailsWith<IllegalArgumentException> {
            HistoricalStrengthTiming.resolve(CalendarDates.of(2026, 12, 1), "abc", null, now, zone)
        }
    }

    @Test
    fun editingTheSameDayKeepsStartAndUnchangedDuration() {
        val start = CalendarDates.of(2026, 12, 2).toEpochDay() * 86_400 + 7 * 3600 + 13
        val editing = session(start, 50)
        val t =
            HistoricalStrengthTiming.resolve(
                CalendarDates.of(2026, 12, 2),
                "50",
                editing,
                now,
                zone,
            )
        assertEquals(start, t.start.getEpochSecond())
        assertSame(editing.duration(), t.duration)
        val moved =
            HistoricalStrengthTiming.resolve(
                CalendarDates.of(2026, 12, 3),
                "50",
                editing,
                now,
                zone,
            )
        assertEquals(
            CalendarDates.of(2026, 12, 3).toEpochDay() * 86_400 + 11 * 3600,
            moved.start.getEpochSecond(),
        )
    }
}
