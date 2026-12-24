package org.racedaydreams.domain.health

import kotlin.test.*
import org.racedaydreams.domain.health.HealthMeasure.*
import org.racedaydreams.domain.health.SleepNights.Segment
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.*

class HealthSignalsTest {
    private val now = Instants.ofEpochSecond(1_797_800_400) // Sunday 20 Dec 2026, 21:00 UTC
    private val utc = LocalZone { Offsets.ofTotalSeconds(0) }
    private val today = CalendarDates.atOffset(now, Offsets.ofTotalSeconds(0))

    private fun at(minutes: Int) =
        Instants.ofEpochSecond(now.getEpochSecond() - 86_400 + minutes * 60L)

    private fun part(from: Int, to: Int, stage: SleepStage) = Segment(at(from), at(to), stage)

    private fun reading(
        measure: HealthMeasure,
        daysAgo: Int,
        value: Double,
        source: String = "watch",
        id: String = "$source-$daysAgo",
        hoursBack: Int = 14,
        lengthMinutes: Int = 0,
    ): HealthReading {
        val end =
            Instants.ofEpochSecond(now.getEpochSecond() - daysAgo * 86_400L - hoursBack * 3600)
        val start = Instants.ofEpochSecond(end.getEpochSecond() - lengthMinutes * 60L)
        return HealthReading.orNull(measure, id, start, end, value, source, now, 0, utc)!!
    }

    @Test
    fun storedNamesAndPrefixesOfEarlierVersionsNeverChange() {
        assertEquals(
            listOf("SLEEP_MINUTES:sleep", "RESTING_HR:rhr", "HRV_RMSSD:hrv", "STEPS:steps"),
            listOf(SLEEP_MINUTES, RESTING_HR, HRV_RMSSD, STEPS).map { "${it.name}:${it.prefix}" },
        )
        assertEquals(
            HealthMeasure.entries.size,
            HealthMeasure.entries.map { it.prefix }.toSet().size,
        )
    }

    @Test
    fun impossibleRecordsAreLeftOutOnTheirOwn() {
        fun make(value: Double, start: Instant = at(0), end: Instant = at(1), id: String = "a") =
            HealthReading.orNull(RESTING_HR, id, start, end, value, "watch", now, 0, utc)
        assertNotNull(make(50.0))
        assertNull(make(0.0))
        assertNull(make(Double.NaN))
        assertNull(make(400.0))
        assertNull(make(50.0, at(2), at(1)))
        assertNull(make(50.0, id = " "))
        assertNull(make(50.0, end = Instants.ofEpochSecond(now.getEpochSecond() + 3600)))
    }

    @Test
    fun aNightBelongsToTheDayItEndedInItsOwnTimeZone() {
        val end = Instants.ofEpochSecond(now.getEpochSecond() - 2 * 3600) // 19:00 UTC
        val east =
            HealthReading.orNull(SLEEP_MINUTES, "a", end, end, 400.0, "w", now, 10 * 3600, utc)!!
        assertEquals(today.plusDays(1), east.date)
        val unknown =
            HealthReading.orNull(SLEEP_MINUTES, "a", end, end, 400.0, "w", now, null, utc)!!
        assertEquals(today, unknown.date)
        assertNull(unknown.offsetSeconds)
    }

    @Test
    fun overlappingStagesCountOnceAndAwakeTimeIsNotSleep() {
        val stages =
            SleepNights.stages(
                listOf(
                    part(0, 480, SleepStage.IN_BED),
                    part(0, 240, SleepStage.LIGHT),
                    part(60, 120, SleepStage.DEEP),
                    part(200, 220, SleepStage.AWAKE),
                    part(240, 300, SleepStage.REM),
                    part(0, 300, SleepStage.ASLEEP),
                    part(0, 300, SleepStage.ASLEEP),
                )
            )
        assertEquals(SleepStages(20.0, 160.0, 60.0, 60.0, 0.0), stages)
        assertEquals(280.0, SleepNights.asleepMinutes(stages))
        assertEquals(stages, SleepStages.decode(stages.encode()))
    }

    @Test
    fun timeInBedAloneIsNotSleep() {
        assertNull(
            SleepNights.asleepMinutes(SleepNights.stages(listOf(part(0, 480, SleepStage.IN_BED))))
        )
    }

    @Test
    fun aLongGapStartsAnotherSleepAndAShortOneDoesNot() {
        val parts =
            listOf(
                part(600, 640, SleepStage.ASLEEP),
                part(0, 200, SleepStage.LIGHT),
                part(260, 400, SleepStage.DEEP),
                part(500, 500, SleepStage.REM),
            )
        assertEquals(listOf(2, 1), SleepNights.split(parts).map { it.size })
    }

    @Test
    fun damagedStageTextIsIgnored() {
        for (text in listOf(null, "", "1;2", "1;2;3;4;x", "1;2;3;4;-5")) assertNull(
            SleepStages.decode(text)
        )
    }

    @Test
    fun oneOddReadingDoesNotMoveTheRangeOrTheTrend() {
        val steady = (0..34).map { reading(RESTING_HR, it, 50.0 + it % 2) }
        val odd = steady.map { if (it.date == today.minusDays(3)) it.copy(value = 95.0) else it }
        val a = HealthAnalytics.summary(steady, RESTING_HR, today, Period.FOUR_WEEKS)!!
        val b = HealthAnalytics.summary(odd, RESTING_HR, today, Period.FOUR_WEEKS)!!
        assertEquals(a.range, b.range)
        assertEquals(PersonalRange.Standing.USUAL, b.standing)
        val raised =
            steady.map {
                if (it.date.toEpochDay() > today.toEpochDay() - 7) it.copy(value = 60.0) else it
            }
        assertEquals(
            PersonalRange.Standing.ABOVE,
            HealthAnalytics.summary(raised, RESTING_HR, today, Period.FOUR_WEEKS)!!.standing,
        )
    }

    @Test
    fun screensAndCoachingAgreeAboutTheUsualRange() {
        val rows = (0..34).map { reading(RESTING_HR, it, if (it < 7) 60.0 else 50.0 + it % 3) }
        val summary = HealthAnalytics.summary(rows, RESTING_HR, today, Period.FOUR_WEEKS)!!
        val trend =
            HealthIntelligence.evaluate(HealthReading.observations(rows, today), today).single {
                it.metric() == HealthIntelligence.Metric.RESTING_HR
            }
        assertEquals(summary.range!!.centre, trend.baseline())
        assertEquals(summary.recent, trend.recent())
        assertEquals("Above recent personal baseline", trend.interpretation())
    }

    @Test
    fun tooFewDaysIsUnknownRatherThanPoor() {
        val rows = (0..12).map { reading(RESTING_HR, it, 50.0) }
        val summary = HealthAnalytics.summary(rows, RESTING_HR, today, Period.FOUR_WEEKS)!!
        assertNull(summary.range)
        assertEquals(PersonalRange.Standing.UNKNOWN, summary.standing)
        assertNull(HealthAnalytics.summary(rows, VO2_MAX, today, Period.FOUR_WEEKS))
    }

    @Test
    fun sourcesAreNeverMixedAndOneStrayReadingDoesNotTakeOver() {
        val watch = (1..30).map { reading(STEPS, it, 8000.0) }
        val phone = (0..0).map { reading(STEPS, it, 200.0, "phone") }
        val summary = HealthAnalytics.summary(watch + phone, STEPS, today, Period.FOUR_WEEKS)!!
        assertEquals("watch", summary.source)
        assertEquals(8000.0, summary.typical)
        assertEquals(1, summary.otherSources)
    }

    @Test
    fun theTwoVariabilityMethodsStaySeparate() {
        val rows =
            (0..30).flatMap { listOf(reading(HRV_RMSSD, it, 40.0), reading(HRV_SDNN, it, 80.0)) }
        for ((measure, value) in listOf(HRV_RMSSD to 40.0, HRV_SDNN to 80.0)) assertEquals(
            value,
            HealthAnalytics.summary(rows, measure, today, Period.FOUR_WEEKS)!!.typical,
        )
    }

    @Test
    fun todaysUnfinishedTotalIsShownButNeverAveraged() {
        val rows = (0..10).map { reading(STEPS, it, if (it == 0) 300.0 else 9000.0) }
        val summary = HealthAnalytics.summary(rows, STEPS, today, Period.THIS_WEEK)!!
        assertEquals(300.0, summary.latest.value)
        assertEquals(9000.0, summary.typical)
        assertEquals(6, summary.daysRecorded)
        assertTrue(HealthReading.observations(rows, today).none { it.date() == today })
    }

    @Test
    fun longPeriodsUseWeeksAndGapsStayEmpty() {
        val rows = (0..200).filter { it !in 14..27 }.map { reading(RESTING_HR, it, 50.0) }
        val year = HealthAnalytics.summary(rows, RESTING_HR, today, Period.ONE_YEAR)!!
        assertEquals(52, year.points.size)
        assertTrue(year.weekly)
        assertNull(year.points[48].value)
        assertEquals(7, year.points[51].days)
        val week = HealthAnalytics.summary(rows, RESTING_HR, today, Period.THIS_WEEK)!!
        assertEquals(7, week.points.size)
    }

    @Test
    fun napsAreNotAddedAndMidnightDoesNotUpsetTiming() {
        val nights =
            (0..9).map {
                reading(
                    SLEEP_MINUTES,
                    it,
                    420.0,
                    hoursBack = 14,
                    lengthMinutes = if (it % 2 == 0) 415 else 425,
                )
            }
        val nap = reading(SLEEP_MINUTES, 0, 40.0, id = "nap", hoursBack = 6, lengthMinutes = 40)
        val summary =
            HealthAnalytics.summary(nights + nap, SLEEP_MINUTES, today, Period.FOUR_WEEKS)!!
        assertEquals(420.0, summary.latest.value)
        val sleep = HealthAnalytics.sleep(nights + nap, "watch", summary.window, utc)
        assertEquals(10, sleep.nights)
        assertTrue(sleep.timingMinutes!! <= 5.0, "timing ${sleep.timingMinutes}")
        assertEquals(420, sleep.usualEnd)
        assertTrue(sleep.usualStart in listOf(5, 1435))
        assertNull(sleep.stages)
    }
}
