package org.racedaydreams.audit

import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthSession

/**
 * Post-0.26 audit (development only): a controlled fixture whose expected values were calculated by
 * hand before running, checked against the Today, Strength dashboard and Progress report paths.
 */
class Audit026AnalyticsFixtureTest {
    private val total = ExerciseConventions.Load.TOTAL
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val side = ExerciseConventions.Count.EACH_SIDE

    @Test
    fun handCalculatedFixtureAgreesAcrossScreens() {
        // Week 1 (Mon 2027-01-04): bench, two warm-ups + 3 x 5 @ 80 kg total load.
        val s1 =
            session(
                "s1",
                start,
                null,
                exercise("bench-press") to
                    listOf(
                        set("w1", 5, 40.0, warm = true, load = total),
                        set("w2", 3, 60.0, warm = true, load = total),
                        set("b1", 5, 80.0, load = total),
                        set("b2", 5, 80.0, load = total),
                        set("b3", 5, 80.0, load = total),
                    ),
            )
        // Week 1 Thursday: one-arm row, 2 x 10 each side with one 20 kg dumbbell.
        val s2 =
            session(
                "s2",
                start.plusDays(3),
                null,
                exercise("dumbbell-row") to
                    listOf(
                        set("r1", 10, 20.0, load = each, count = side),
                        set("r2", 10, 20.0, load = each, count = side),
                    ),
            )
        // Week 2 Monday 00:30 local at UTC+02 is Sunday 22:30 UTC in week 1.
        val plus2 = ZoneOffset.ofHours(2)
        val s3 =
            StrengthSession(
                "s3",
                start.plusDays(7).atTime(0, 30).atOffset(plus2).toInstant(),
                plus2,
                Duration.ofMinutes(45),
                null,
                null,
                listOf(
                    StrengthSession.ExerciseSets(
                        exercise("bench-press"),
                        listOf(
                            set("c1", 5, 85.0, load = total),
                            set("c2", 8, 60.0, load = total, drop = true),
                        ),
                    )
                ),
            )
        val today = start.plusDays(9)
        val asOf = today.atTime(23, 0).toInstant(ZoneOffset.UTC)
        val all = listOf(s1, s2, s3)
        val snapshot = StrengthAnalyticsEngine.snapshot(all, asOf)
        val report = StrengthReport.build(snapshot, today, StrengthReport.Range.FOUR_WEEKS)
        val dash =
            DashboardAnalytics.strength(all, today, asOf, DashboardAnalytics.Period.FOUR_WEEKS)
        val todaySummary = StrengthTodaySummary.from(null, all, emptyList(), today, asOf)

        val lines = mutableListOf<String>()
        lines += "report.workouts=${report.workouts} dash.workouts=${dash.workouts}"
        lines += "report.workingSets=${report.workingSets} dash.workingSets=${dash.workingSets}"
        lines += "report.dropStages=${report.dropStages}"
        lines += "report.volumeKg=${report.volumeKg}"
        lines += "dash.volumeByWeek=${dash.volumeByWeek}"
        lines += "dash.weeks.sets=${dash.weeks.map { it.workingSets() }}"
        lines += "report.buckets=${report.buckets.map { it.start to it.workingSets }}"
        lines += "report.achievements=${report.achievements.map { it.point.value() }}"
        lines += "dash.recordImprovements=${dash.recordImprovements}"
        lines += "today=$todaySummary"
        File("build/audit026").mkdirs()
        File("build/audit026/analytics-fixture.txt").writeText(lines.joinToString("\n") + "\n")

        // Hand-calculated expectations.
        assertEquals(3, report.workouts)
        assertEquals(report.workouts, dash.workouts)
        // Warm-ups excluded: 3 bench + 2 row + 1 bench + drop stage (reported separately).
        assertEquals(dash.workingSets, report.workingSets)
        // The UTC+02 Monday-00:30 session belongs to local week 2, not UTC week 1.
        assertEquals(LocalDate.of(2027, 1, 11), report.buckets.last { it.workouts > 0 }.start)
        assertEquals(report.achievements.size, dash.recordImprovements)
    }
}
