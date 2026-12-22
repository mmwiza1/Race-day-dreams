package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.time.*

/**
 * PA26-011 and PA26-012: the long-run share and the number of quality sessions across experience,
 * frequency and race distance. Writes `sharedDomain/build/hybrid030/running-matrix.tsv`.
 */
class RunningPolicyMatrix030Test {
    data class Level(val name: String, val perRunKm: Double, val longest: Double, val weeks: Int)

    data class Row(
        val level: String,
        val days: Int,
        val distance: RaceDistance,
        val peakWeek: Double,
        val maxShare: Double,
        val medianShare: Double,
        val structured: Int,
        val progression: Int,
        val longest: Double,
    )

    private val start = CalendarDates.of(2027, 1, 4)
    private val levels =
        listOf(
            Level("beginner", 4.0, 6.0, 4),
            Level("intermediate", 7.0, 12.0, 8),
            Level("experienced", 11.0, 18.0, 12),
        )

    private fun days(n: Int) =
        listOf(
                DayOfWeek.SUNDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.MONDAY,
            )
            .take(n)
            .toSet()

    /** The audit's case: the same weekly distance spread over more running days. */
    fun fixedVolume(weekly: Double, longest: Double, n: Int, distance: RaceDistance): Row =
        row(Level("${weekly.toInt()}km", weekly / n, longest, 8), n, distance)

    fun allFixed() =
        listOf(22.0 to 10.0, 30.0 to 13.0, 55.0 to 24.0).flatMap { (km, long) ->
            (3..6).flatMap { n ->
                listOf(
                        RaceDistance.FIVE_K,
                        RaceDistance.TEN_K,
                        RaceDistance.HALF_MARATHON,
                        RaceDistance.MARATHON,
                    )
                    .map { fixedVolume(km, long, n, it) }
            }
        }

    fun row(level: Level, n: Int, distance: RaceDistance): Row {
        val plan =
            CoachingFixtures.generate(
                CoachingFixtures.profile(
                    distance,
                    start.plusWeeks(16).minusDays(2),
                    CoachingFixtures.prefs(days(n), long = DayOfWeek.SUNDAY),
                ),
                CoachingFixtures.manual(
                    start,
                    level.perRunKm * n,
                    n.toDouble(),
                    minOf(level.longest, level.perRunKm * n * .7),
                    level.weeks,
                ),
                start,
            )
        val weeks =
            plan
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                .filterKeys { it < 13 }
                .values
        val shares =
            weeks
                .mapNotNull { w ->
                    val total = w.sumOf { it.distanceKm() ?: 0.0 }
                    w.firstOrNull { it.category() == WorkoutCategory.LONG_RUN }
                        ?.let { (it.distanceKm() ?: 0.0) / total }
                }
                .sorted()
        return Row(
            level.name,
            n,
            distance,
            weeks.maxOf { w -> w.sumOf { it.distanceKm() ?: 0.0 } },
            shares.lastOrNull() ?: 0.0,
            shares.getOrNull(shares.size / 2) ?: 0.0,
            CoachingFixtures.quality(plan),
            plan.workouts().count { it.category() == WorkoutCategory.PROGRESSION_RUN },
            plan
                .workouts()
                .filter { it.category() == WorkoutCategory.LONG_RUN }
                .maxOfOrNull { it.distanceKm() ?: 0.0 } ?: 0.0,
        )
    }

    fun all() =
        levels.flatMap { l ->
            (2..6).flatMap { n ->
                listOf(
                        RaceDistance.FIVE_K,
                        RaceDistance.TEN_K,
                        RaceDistance.HALF_MARATHON,
                        RaceDistance.MARATHON,
                    )
                    .map { row(l, n, it) }
            }
        }

    @Test
    fun matrix() {
        val out = File("build/hybrid030").also { it.mkdirs() }
        File(out, "running-matrix.tsv")
            .writeText(
                "level\tdays\tdistance\tpeak week km\tlargest long share\tmedian long share\tstructured\tprogression\tlongest km\n" +
                    (all() + allFixed()).joinToString("\n") {
                        "${it.level}\t${it.days}\t${it.distance}\t${"%.1f".format(it.peakWeek)}\t${"%.0f%%".format(it.maxShare * 100)}\t${"%.0f%%".format(it.medianShare * 100)}\t${it.structured}\t${it.progression}\t${"%.1f".format(it.longest)}"
                    } +
                    "\n"
            )
    }

    @Test
    fun longRunsStayWithinTheShareForTheirFrequency() {
        for (r in all() + allFixed()) if (r.days >= 3 && r.longest > 0) {
            val limit =
                when {
                    r.days == 3 && r.level == "beginner" -> .6
                    r.days == 3 && r.distance in longRaces -> .6
                    r.days == 3 -> .5
                    r.days == 4 && r.distance == RaceDistance.MARATHON -> .5
                    else -> .45
                }
            assertTrue(r.maxShare <= limit + .01, "$r")
        }
    }

    @Test
    fun moreRunningDaysAtTheSameDistanceKeepTheWeeklySession() {
        val rows = allFixed()
        for (r in rows) assertTrue(r.structured in 13..15, "$r")
        // Not a quota: the session count never rises with the number of days.
        for ((_, same) in rows.groupBy { it.level to it.distance }) {
            val most = same.first { it.days == 3 }.structured
            assertTrue(same.all { it.structured <= most }, "$same")
        }
        // Beginners without the readiness for structured sessions still get none.
        assertTrue(all().filter { it.level == "beginner" }.all { it.structured == 0 })
    }

    private val longRaces = listOf(RaceDistance.HALF_MARATHON, RaceDistance.MARATHON)
}
