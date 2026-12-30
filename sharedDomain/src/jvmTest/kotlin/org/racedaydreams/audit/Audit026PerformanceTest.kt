package org.racedaydreams.audit

import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import kotlin.test.Test
import org.racedaydreams.domain.coaching025.Fixtures025
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.strength.*

/**
 * Post-0.26 audit (development only): desktop JVM timings for five strength-history sizes. Reports
 * median and slowest of nine runs after three warm-up runs. Never asserted; desktop only.
 */
class Audit026PerformanceTest {
    private val total = ExerciseConventions.Load.TOTAL
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val asOf: Instant = start.atTime(23, 0).toInstant(Fixtures025.utc)

    private fun history(weeks: Int, perWeek: Int): List<StrengthSession> =
        (0 until weeks).flatMap { week ->
            val base = start.minusWeeks(weeks.toLong() - week)
            val kg = 60.0 + week * 0.1
            (0 until perWeek).map { d ->
                when (d % 3) {
                    0 ->
                        session(
                            "w$week-$d",
                            base.plusDays(d.toLong()),
                            null,
                            sets("back-squat", 5, 5, kg + 20, load = total),
                            sets("bench-press", 5, 5, kg, load = total),
                            sets("barbell-row", 4, 8, kg - 10, load = total),
                            sets("dumbbell-curl", 3, 10, 12.0, load = each),
                        )
                    1 ->
                        session(
                            "w$week-$d",
                            base.plusDays(d.toLong()),
                            null,
                            sets("deadlift", 4, 5, kg + 40, load = total),
                            sets("overhead-press", 5, 5, kg / 2, load = total),
                            sets("pull-up", 4, 8, 0.0),
                            sets("dumbbell-walking-lunge", 3, 10, 16.0, load = each),
                        )
                    else ->
                        session(
                            "w$week-$d",
                            base.plusDays(d.toLong()),
                            null,
                            sets("front-squat", 5, 5, kg, load = total),
                            sets("lat-pulldown", 4, 10, kg, load = total),
                            sets("hip-thrust", 4, 10, kg + 20, load = total),
                            sets("lateral-raise", 3, 15, 8.0, load = each),
                        )
                }
            }
        }

    private fun timing(block: () -> Unit): String {
        repeat(3) { block() }
        val times =
            (1..9)
                .map {
                    val t = System.nanoTime()
                    block()
                    (System.nanoTime() - t) / 1e6
                }
                .sorted()
        return "%.2f / %.2f".format(times[4], times[8])
    }

    @Test
    fun benchmark() {
        val fixtures =
            listOf(
                "new user" to history(0, 0),
                "6 months, 3/wk" to history(26, 3),
                "2 years, 3/wk" to history(104, 3),
                "5 years, 4/wk" to history(260, 4),
                "stress 5 years, 6/wk" to history(260, 6),
            )
        val gymReq =
            GymNowWorkouts.Request(
                45,
                setOf("full gym"),
                GymNowWorkouts.Focus.FULL_BODY,
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Effort.RPE,
                emptySet(),
            )
        val slots = GymNowWorkouts.generate("now", asOf, gymReq).definition().slots()
        val out = StringBuilder()
        out.appendLine(
            "fixture | workouts | sets | snapshot | report 4w | report all | dashboard 1y | preparation | programme generate (ms median / slowest of 9)"
        )
        for ((name, h) in fixtures) {
            val sets = h.sumOf { s -> s.exercises().sumOf { it.sets().size } }
            val snapshot = StrengthAnalyticsEngine.snapshot(h, asOf)
            val snap = timing { StrengthAnalyticsEngine.snapshot(h, asOf) }
            val r4 = timing {
                StrengthReport.build(snapshot, start, StrengthReport.Range.FOUR_WEEKS)
            }
            val rAll = timing { StrengthReport.build(snapshot, start, StrengthReport.Range.ALL) }
            val dash = timing {
                DashboardAnalytics.strength(h, start, asOf, DashboardAnalytics.Period.ONE_YEAR)
            }
            val prep = timing {
                StrengthPreparation.options(
                        StrengthPreparationContext(
                            slots,
                            45,
                            GymProgramme.Experience.INTERMEDIATE,
                            h,
                            asOf,
                            availableEquipment = GymNowWorkouts.capabilities(setOf("full gym")),
                        )
                    )
                    .plan(PreparationLevel.STANDARD)
            }
            val gen = timing {
                GymProgrammeGenerator()
                    .generate(
                        "p",
                        1,
                        asOf,
                        "audit",
                        GymProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            GymProgramme.Priority.BALANCED,
                            GymProgramme.Experience.INTERMEDIATE,
                            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            3,
                            setOf("full gym"),
                            45,
                            GymProgramme.Effort.RPE,
                        ),
                        start,
                        emptyList(),
                        h,
                    )
            }
            out.appendLine("$name | ${h.size} | $sets | $snap | $r4 | $rAll | $dash | $prep | $gen")
        }
        File("build/audit026").mkdirs()
        File("build/audit026/performance.txt").writeText(out.toString())
    }
}
