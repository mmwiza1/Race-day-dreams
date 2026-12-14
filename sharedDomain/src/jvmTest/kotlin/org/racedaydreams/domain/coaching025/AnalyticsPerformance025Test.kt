package org.racedaydreams.domain.coaching025

import java.io.File
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertTrue
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthCoachingNotes
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.strength.ExerciseAnalytics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthVolume

/**
 * 0.25 Part 8C (6.6) benchmark. Three years of four weekly sessions (624 workouts, about 15,000
 * sets) through the record, weekly volume and dashboard calculations. Prints median milliseconds of
 * five runs after two warm-up runs to docs/strength-coaching-0.25/analytics-benchmark.txt when
 * RECORD_ANALYTICS_BENCHMARK names a label; otherwise only checks a generous ceiling so ordinary
 * test runs stay fast and stable.
 */
class AnalyticsPerformance025Test {
    private val history: List<StrengthSession> by lazy { history(156) }

    /** [weeks] weeks of four sessions (80 sets a week), ending the week before [start]. */
    private fun history(weeks: Int): List<StrengthSession> {
        val each = ExerciseConventions.Load.EACH_IMPLEMENT
        val total = ExerciseConventions.Load.TOTAL
        return (0 until weeks).flatMap { week ->
            val base = start.minusWeeks(weeks.toLong() - week)
            val kg = 60.0 + week * 0.25
            listOf(
                session(
                    "w$week-a",
                    base,
                    null,
                    sets("back-squat", 5, 5, kg + 20, load = total),
                    sets("bench-press", 5, 5, kg, load = total),
                    sets("barbell-row", 4, 8, kg - 10, load = total),
                    sets("dumbbell-curl", 3, 10, 12.0, load = each),
                    sets("calf-raise", 3, 15, 40.0, load = total),
                    sets("hanging-leg-raise", 3, 12, 0.0),
                ),
                session(
                    "w$week-b",
                    base.plusDays(1),
                    null,
                    sets("deadlift", 4, 5, kg + 40, load = total),
                    sets("overhead-press", 5, 5, kg / 2, load = total),
                    sets("pull-up", 4, 8, 0.0),
                    sets("dumbbell-walking-lunge", 3, 10, 16.0, load = each),
                    sets("dumbbell-bench-press", 3, 10, kg / 3, load = each),
                ),
                session(
                    "w$week-c",
                    base.plusDays(3),
                    null,
                    sets("front-squat", 5, 5, kg, load = total),
                    sets("incline-dumbbell-press", 4, 10, kg / 3, load = each),
                    sets("seated-cable-row", 4, 10, kg / 2, load = total),
                    sets("lateral-raise", 3, 15, 8.0, load = each),
                    sets("hip-thrust", 4, 10, kg + 20, load = total),
                ),
                session(
                    "w$week-d",
                    base.plusDays(5),
                    null,
                    sets("romanian-deadlift", 4, 8, kg + 10, load = total),
                    sets("dumbbell-shoulder-press", 4, 10, kg / 4, load = each),
                    sets("lat-pulldown", 4, 10, kg, load = total),
                    sets("triceps-pressdown", 3, 12, 25.0, load = total),
                    sets("leg-extension", 3, 12, 40.0, load = total),
                ),
            )
        }
    }

    private fun median(block: () -> Unit): Double {
        repeat(2) { block() }
        val times =
            (1..5).map {
                val t = System.nanoTime()
                block()
                (System.nanoTime() - t) / 1e6
            }
        return times.sorted()[2]
    }

    @Test
    fun analyticsStayWithinBudget() {
        val asOf: Instant = start.atTime(23, 0).toInstant(Fixtures025.utc)
        val records = median { StrengthRecords.progression(history, asOf) }
        val legacy = median { StrengthAnalytics.progression(history) }
        val weekly = median { StrengthVolume.weekly(history, start.minusWeeks(51), 52, asOf) }
        val dashboard = median {
            DashboardAnalytics.strength(history, start, asOf, DashboardAnalytics.Period.ONE_YEAR)
        }
        val sets = history.sumOf { s -> s.exercises().sumOf { it.sets().size } }
        val label = System.getenv("RECORD_ANALYTICS_BENCHMARK")
        if (label != null) {
            val dir =
                listOf("../docs", "docs")
                    .map { File(it, "strength-coaching-0.25") }
                    .first { it.parentFile.isDirectory }
            File(dir, "analytics-benchmark.txt")
                .appendText(
                    "$label: ${history.size} workouts, $sets sets; median ms — records %.1f, legacy progression %.1f, weekly volume (52 weeks) %.1f, dashboard strength (1 year) %.1f\n"
                        .format(records, legacy, weekly, dashboard)
                )
        }
        assertTrue(records + legacy + weekly + dashboard < 20_000.0)
    }

    /**
     * 0.25 Part 8F: what the new screens cost on the same history. The screens build one snapshot
     * per history change (remembered on the session list) and derive every card from it, so the
     * snapshot is the initial-load cost and each range switch or exercise page only re-reads it.
     */
    @Test
    fun screenAnalyticsReuseOneSnapshot() {
        val asOf: Instant = start.atTime(23, 0).toInstant(Fixtures025.utc)
        val snapshot = StrengthAnalyticsEngine.snapshot(history, asOf)
        val build = median { StrengthAnalyticsEngine.snapshot(history, asOf) }
        val dashboard = median {
            StrengthReport.build(snapshot, start, StrengthReport.Range.FOUR_WEEKS)
            StrengthCoachingNotes.notes(snapshot, start, emptyList(), false)
        }
        val ranges =
            StrengthReport.Range.entries.associateWith { range ->
                median { StrengthReport.build(snapshot, start, range) }
            }
        val squat = requireNotNull(ExerciseCatalog.definition("back-squat")).exercise()
        val curl = requireNotNull(ExerciseCatalog.definition("dumbbell-curl")).exercise()
        val exercise =
            median {
                ExerciseAnalytics.build(snapshot, squat.id(), squat, null, start)
                ExerciseAnalytics.build(snapshot, curl.id(), curl, null, start)
            } / 2
        val sets = history.sumOf { s -> s.exercises().sumOf { it.sets().size } }
        val label = System.getenv("RECORD_ANALYTICS_BENCHMARK")
        if (label != null) {
            val dir =
                listOf("../docs", "docs")
                    .map { File(it, "strength-coaching-0.25") }
                    .first { it.parentFile.isDirectory }
            File(dir, "analytics-benchmark.txt")
                .appendText(
                    "$label: ${history.size} workouts, $sets sets; median ms — snapshot (initial load) %.1f, Strength dashboard report + notes %.1f, Progress range switch %s, one exercise page %.1f\n"
                        .format(
                            build,
                            dashboard,
                            ranges.entries.joinToString(", ") { (r, ms) ->
                                "${r.label} %.1f".format(ms)
                            },
                            exercise,
                        )
                )
        }
        assertTrue(build + dashboard + ranges.values.sum() + exercise < 20_000.0)
    }

    /**
     * 0.25 Part 8G (F25-33): how the snapshot scales and what a cache check costs. The screens
     * build small histories during composition and larger ones in the background; a repeated visit
     * with the same workouts (even a freshly read, equal list) only compares the lists.
     */
    @Test
    fun snapshotScalingAndCacheChecks() {
        val asOf: Instant = start.atTime(23, 0).toInstant(Fixtures025.utc)
        val sizes = listOf(3, 12, 156, 520)
        val rows =
            sizes.map { weeks ->
                val sessions = history(weeks)
                val copy = sessions.map { it.copy() }
                val sets = sessions.sumOf { s -> s.exercises().sumOf { it.sets().size } }
                val snapshot = StrengthAnalyticsEngine.snapshot(sessions, asOf)
                val build = median { StrengthAnalyticsEngine.snapshot(sessions, asOf) }
                val equal = median { check(sessions == copy) }
                val notes = median {
                    StrengthCoachingNotes.notes(snapshot, start, emptyList(), false)
                }
                val all = median { StrengthReport.build(snapshot, start, StrengthReport.Range.ALL) }
                "$weeks weeks ($sets sets): snapshot %.1f, cache check on an equal re-read %.2f, notes %.1f, All-history report %.1f"
                    .format(build, equal, notes, all)
            }
        val label = System.getenv("RECORD_ANALYTICS_BENCHMARK")
        if (label != null) {
            val dir =
                listOf("../docs", "docs")
                    .map { File(it, "strength-coaching-0.25") }
                    .first { it.parentFile.isDirectory }
            File(dir, "analytics-benchmark.txt")
                .appendText("$label; median ms — ${rows.joinToString("; ")}\n")
        }
        assertTrue(rows.size == sizes.size)
    }
}
