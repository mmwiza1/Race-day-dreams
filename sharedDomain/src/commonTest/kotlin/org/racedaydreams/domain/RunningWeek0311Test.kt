package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.*

/** 0.31.1 15C: "How am I doing this week?" for running, with nothing invented. */
class RunningWeek0311Test {
    private val utc = Offsets.ofTotalSeconds(0)
    // Wednesday 18 November 2026; the week starts Monday 16 November.
    private val today = CalendarDates.of(2026, 11, 18)
    private val monday = CalendarDates.of(2026, 11, 16)

    private fun at(date: LocalDate) = Instants.ofEpochSecond(date.toEpochDay() * 86_400 + 7 * 3600L)

    private fun run(
        id: String,
        date: LocalDate,
        metres: Double?,
        elapsed: Long = 3_600,
        moving: Long? = null,
        heart: Double? = null,
        climb: Double? = null,
        planned: String? = null,
        provider: String = "rdd",
    ) =
        ActivityRecord(
            id,
            SourceIdentity(provider, id, null),
            at(date),
            Instants.ofEpochSecond(at(date).getEpochSecond() + elapsed),
            utc,
            utc,
            metres,
            moving?.let { Durations.ofSeconds(it) },
            heart,
            null,
            climb,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    private fun running(vararg runs: ActivityRecord, period: Period = Period.THIS_WEEK) =
        DashboardAnalytics.running(runs.toList(), today, period) { CalendarDates.atOffset(it, utc) }

    private fun plan(id: String, date: LocalDate, km: Double? = 5.0) =
        PlannedWorkout(
            id,
            date,
            WorkoutCategory.EASY_RUN,
            km,
            if (km == null) Durations.ofMinutes(30) else null,
            emptyList(),
            "",
        )

    private fun decision(id: String, kind: WorkoutDecision.Kind, to: LocalDate? = null) =
        WorkoutDecision("d-$id", id, "v1", monday, to, kind, at(monday))

    @Test
    fun thisWeekRunsFromMondayAndComparesTheSameDaysLastWeek() {
        val window = DashboardAnalytics.window(Period.THIS_WEEK, today)
        assertEquals(monday, window.start)
        assertEquals(today, window.end)
        val before = DashboardAnalytics.previousWindow(Period.THIS_WEEK, today)
        assertEquals(CalendarDates.of(2026, 11, 9), before.start)
        assertEquals(CalendarDates.of(2026, 11, 11), before.end)
        assertEquals("same days last week", Period.THIS_WEEK.previousLabel)
        assertFalse(Period.THIS_WEEK in Period.trends)
    }

    @Test
    fun theHeadlineEqualsTheWeeklyChartWhenAnImportedDistanceIsImpossible() {
        // 60 km in ten minutes cannot be a run, so neither figure may count it (PA26-017).
        val overview =
            running(
                run("real", monday, 8_000.0),
                run(
                    "impossible",
                    CalendarDates.of(2026, 11, 17),
                    60_000.0,
                    elapsed = 600,
                    provider = "health",
                ),
            )
        assertEquals(8_000.0, overview.current.distanceMetres)
        assertEquals(8_000.0, overview.weeklyTrend.last().distanceMetres())
        assertEquals(8_000.0, overview.current.longestMetres)
        assertEquals(1, overview.current.distanceGaps.implausible)
        assertEquals(1, overview.current.distanceGaps.total())
    }

    @Test
    fun aRunWithoutDistanceIsExplainedAndNeverZero() {
        val overview = running(run("a", today, null))
        assertEquals(1, overview.current.distanceGaps.notSupplied)
        val day = overview.weekByDay[2]
        assertEquals(1, day.runs)
        assertNull(day.distanceMetres)
        // A day without a run is a real zero, and a day to come is neither.
        assertEquals(0.0, overview.weekByDay[0].distanceMetres)
        assertFalse(overview.weekByDay[2].upcoming)
        assertTrue(overview.weekByDay[3].upcoming)
        assertEquals(7, overview.weekByDay.size)
    }

    @Test
    fun averagePaceUsesTotalsAndNeverMixesMovingAndWholeTime() {
        val mixed =
            running(
                    run("moving", monday, 10_000.0, elapsed = 4_000, moving = 3_600),
                    run("short", today, 2_000.0, elapsed = 1_000, moving = 600),
                    run("no-moving", today, 5_000.0, elapsed = 3_000),
                )
                .current
        val pace = assertNotNull(mixed.averagePace)
        // 4,200 s over 12 km, not the mean of 6:00 and 5:00.
        assertEquals(350.0, pace.secondsPerKm, 1e-9)
        assertEquals(2, pace.runs)
        assertFalse(pace.includesPauses)
        assertEquals(1, mixed.wholeDurationRuns)
        assertEquals(3_600.0 + 600 + 3_000, mixed.runningSeconds)

        val whole =
            assertNotNull(running(run("x", today, 5_000.0, elapsed = 3_000)).current.averagePace)
        assertTrue(whole.includesPauses)
        assertEquals(600.0, whole.secondsPerKm, 1e-9)
        assertNull(running(run("y", today, null)).current.averagePace)
    }

    @Test
    fun heartRateAndElevationCoverOnlyRunsThatRecordedThem() {
        val totals =
            running(
                    run("long", monday, 10_000.0, elapsed = 3_600, heart = 140.0, climb = 0.0),
                    run("short", today, 3_000.0, elapsed = 1_200, heart = 160.0),
                    run("bare", today, 3_000.0),
                )
                .current
        // Weighted by time: (140 × 3600 + 160 × 1200) ÷ 4800.
        assertEquals(145.0, requireNotNull(totals.averageHeartRate), 1e-9)
        assertEquals(2, totals.heartRateRuns)
        // A recorded flat run is zero climb; unrecorded climb is not.
        assertEquals(0.0, totals.elevationGainMetres)
        assertEquals(1, totals.elevationRuns)
        val none = running(run("bare", today, 3_000.0)).current
        assertNull(none.averageHeartRate)
        assertNull(none.elevationGainMetres)
        assertNull(running().current.runningSeconds)
    }

    @Test
    fun thePlannedWeekHonoursLinksMovesAndSkips() {
        val sunday = CalendarDates.of(2026, 11, 22)
        val plans =
            listOf(
                plan("done", monday),
                plan("missed", CalendarDates.of(2026, 11, 17)),
                plan("today", today),
                plan("skipped", CalendarDates.of(2026, 11, 20)),
                plan("moved-in", CalendarDates.of(2026, 11, 25)),
                plan("moved-out", CalendarDates.of(2026, 11, 21)),
                plan("next", CalendarDates.of(2026, 11, 24)),
            )
        val week =
            assertNotNull(
                DashboardAnalytics.plannedWeek(
                    plans,
                    listOf(run("r", monday, 5_000.0, planned = "done")),
                    listOf(
                        decision("skipped", WorkoutDecision.Kind.SKIPPED),
                        decision("moved-in", WorkoutDecision.Kind.MOVED, sunday),
                        decision(
                            "moved-out",
                            WorkoutDecision.Kind.MOVED,
                            CalendarDates.of(2026, 11, 23),
                        ),
                    ),
                    today,
                )
            )
        assertEquals(4, week.sessions)
        assertEquals(1, week.completed)
        assertEquals(2, week.remaining)
        assertEquals(20_000.0, week.targetMetres)
    }

    @Test
    fun aTimedRunLeavesNoPlannedDistanceAndAnEmptyWeekHasNoPlan() {
        val timed =
            assertNotNull(
                DashboardAnalytics.plannedWeek(
                    listOf(plan("km", monday), plan("time", today, null)),
                    emptyList(),
                    emptyList(),
                    today,
                )
            )
        assertEquals(2, timed.sessions)
        assertNull(timed.targetMetres)
        assertNull(DashboardAnalytics.plannedWeek(emptyList(), emptyList(), emptyList(), today))
    }
}
