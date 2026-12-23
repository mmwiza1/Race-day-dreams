package org.racedaydreams.domain.coaching025

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.*
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthReport.Range
import org.racedaydreams.domain.strength.*

/** 0.31.1 15C: Strength headline measures, region drill-down and PB recognition. */
class StrengthWeek0311Test {
    private val total = ExerciseConventions.Load.TOTAL
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val today: LocalDate = start.plusWeeks(3).plusDays(2)
    private val asOf: Instant = today.atTime(23, 0).toInstant(utc)

    private fun report(range: Range, vararg sessions: StrengthSession) =
        StrengthReport.build(
            StrengthAnalyticsEngine.snapshot(sessions.toList(), asOf),
            today,
            range,
        )

    private fun timed(session: StrengthSession, minutes: Long) =
        StrengthSession(
            session.id(),
            session.startedAt(),
            session.offset(),
            Duration.ofMinutes(minutes),
            session.rpe(),
            session.notes(),
            session.exercises(),
        )

    private fun untimed(session: StrengthSession) =
        StrengthSession(
            session.id(),
            session.startedAt(),
            session.offset(),
            StrengthSession.UNRECORDED_DURATION,
            session.rpe(),
            session.notes(),
            session.exercises(),
        )

    private fun bench(id: String, day: LocalDate, kg: Double) =
        session(id, day, null, sets("bench-press", 3, 5, kg, load = total))

    @Test
    fun trainingTimeAveragesOnlyRecordedDurations() {
        val report =
            report(
                Range.FOUR_WEEKS,
                timed(bench("a", start, 60.0), 40),
                timed(bench("b", today.minusDays(1), 60.0), 60),
                untimed(bench("c", today, 60.0)),
            )
        assertEquals(100, report.recordedMinutes)
        assertEquals(50, report.averageMinutes)
        assertEquals(1, report.workoutsWithoutDuration())
        val none = report(Range.WEEK, untimed(bench("c", today, 60.0)))
        assertNull(none.recordedMinutes)
        assertNull(none.averageMinutes)
    }

    @Test
    fun trainingTimeIsComparedOnlyWhenBothPeriodsAreFullyTimed() {
        val old = timed(bench("old", start, 50.0), 30)
        val last = bench("last", today.minusDays(7), 60.0)
        val now = timed(bench("now", today, 60.0), 45)
        assertEquals(30, report(Range.WEEK, old, timed(last, 30), now).previousMinutes)
        assertNull(report(Range.WEEK, old, untimed(last), now).previousMinutes)
    }

    @Test
    fun effortAveragesRecordedWorkingSetsOnly() {
        val blocks =
            exercise("bench-press") to
                listOf(
                    set("1", 5, 60.0, load = total, rpe = 8.0),
                    set("2", 5, 60.0, load = total, rpe = 9.0),
                    set("3", 5, 60.0, load = total),
                )
        val report = report(Range.WEEK, session("a", today, null, blocks))
        assertEquals(8.5, report.averageEffort)
        assertEquals(2, report.effortSets)
        assertNull(report(Range.WEEK, bench("b", today, 60.0)).averageEffort)
    }

    @Test
    fun consecutiveWeeksSurviveAnUnfinishedWeekAndEndAtAGap() {
        val twoWeeks =
            report(Range.WEEK, bench("gap", start, 60.0), bench("b", start.plusWeeks(2), 60.0))
        // Weeks 1 and 3 trained, week 2 missed, nothing yet in week 4.
        assertEquals(1, twoWeeks.consecutiveWeeks)
        val through =
            report(Range.WEEK, bench("b", start.plusWeeks(2), 60.0), bench("c", today, 60.0))
        assertEquals(2, through.consecutiveWeeks)
        assertEquals(0, report(Range.WEEK, bench("a", start, 60.0)).consecutiveWeeks)
    }

    @Test
    fun aRegionNamesTheExercisesBehindItsSets() {
        val report = report(Range.WEEK, bench("a", today, 60.0))
        for (row in report.regions) {
            assertEquals(
                row.directSets,
                row.contributions.filter { it.direct }.sumOf { it.workingSets },
                row.region.name,
            )
            assertEquals(
                row.indirectSets,
                row.contributions.filter { !it.direct }.sumOf { it.workingSets },
                row.region.name,
            )
        }
        val chest = report.regions.first { it.directSets > 0 }
        assertEquals("bench-press", chest.contributions.first().exerciseId)
        assertEquals(900.0, chest.contributions.first().volumeKg)
    }

    @Test
    fun aFirstResultIsABenchmarkAndABetterOneIsASinglePb() {
        val first = bench("a", start, 60.0)
        val benchmark = StrengthAchievements.recognise(listOf(first), first).single()
        assertFalse(benchmark.improvement())
        val better =
            session(
                "b",
                today,
                null,
                exercise("bench-press") to
                    listOf(
                        set("b1", 5, 62.5, load = total),
                        set("b2", 5, 65.0, load = total),
                        set("b3", 5, 65.0, load = total),
                    ),
            )
        val pb = StrengthAchievements.recognise(listOf(first, better), better).single()
        assertTrue(pb.improvement())
        assertEquals(60.0, pb.previous)
        assertEquals("b2", pb.setId())
        // The live answer is the one every dashboard and history badge gives.
        val stored = StrengthAchievements.achievementsByWorkout(listOf(first, better))
        assertEquals(listOf("b2"), stored.getValue("b").map { it.point.actual()!!.id() })
        assertNull(stored["a"])
        // Removing the better sets removes the PB.
        val bests = StrengthAchievements.earlierBests(listOf(first), "b", better.startedAt())
        assertEquals(
            emptyList(),
            StrengthAchievements.recognise(
                bests,
                bench("b", today, 60.0).exercises(),
                "b",
                better.startedAt(),
                better.offset(),
            ),
        )
    }

    @Test
    fun differentMovementsAndLoadBasesNeverCompete() {
        val barbell = bench("a", start, 100.0)
        val dumbbell =
            session("b", today, null, sets("dumbbell-bench-press", 1, 5, 30.0, load = each))
        val found = StrengthAchievements.recognise(listOf(barbell, dumbbell), dumbbell)
        assertTrue(found.isNotEmpty() && found.none { it.improvement() })
    }

    @Test
    fun moreRepetitionsAtAKnownLoadAreProgressButNotAPb() {
        val eight = session("b", today, null, sets("bench-press", 1, 8, 60.0, load = total))
        val report = report(Range.WEEK, bench("a", start, 60.0), eight)
        assertTrue(report.achievements.isEmpty())
        assertEquals(listOf("bench-press"), report.repetitionGains.map { it.exerciseId })
    }
}
