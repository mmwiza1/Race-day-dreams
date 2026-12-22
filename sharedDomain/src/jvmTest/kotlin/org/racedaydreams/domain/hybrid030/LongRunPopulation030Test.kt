package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.time.*

/**
 * PA26-011 on the audit's own runners (post-0.26 audit, running-plan matrix): every training week
 * before the taper, so a smaller share can be told apart from displaced distance. Uses nothing
 * newer than the audit, so the same file also runs on the release before the change. Writes
 * `sharedDomain/build/hybrid030/long-run-population.tsv`.
 */
class LongRunPopulation030Test {
    private val start = CalendarDates.of(2027, 1, 4)
    private val distances =
        listOf(
            RaceDistance.FIVE_K,
            RaceDistance.TEN_K,
            RaceDistance.HALF_MARATHON,
            RaceDistance.MARATHON,
        )
    private val days =
        mapOf(
            3 to setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY),
            5 to
                setOf(
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.SATURDAY,
                    DayOfWeek.SUNDAY,
                ),
        )
    private val runners =
        linkedMapOf<String, RunnerBaseline>(
            "intermediate 22 km" to CoachingFixtures.manual(start, 22.0, 3.0, 10.0),
            "experienced 55 km" to CoachingFixtures.manual(start, 55.0, 5.0, 24.0),
        )

    /** Weekly total and long run, in km, for full training weeks. */
    private fun weeks(
        distance: RaceDistance,
        baseline: RunnerBaseline,
        n: Int,
        length: Int,
    ): List<Pair<Double, Double>> {
        val plan =
            CoachingFixtures.generate(
                CoachingFixtures.profile(
                    distance,
                    start.plusWeeks(length.toLong()).minusDays(1),
                    CoachingFixtures.prefs(days[n]!!, n, DayOfWeek.SUNDAY),
                ),
                baseline,
                start,
            )
        return CoachingFixtures.weeks(plan).dropLast(3).filter { it.first > 0 && it.second > 0 }
    }

    @Test
    fun longRunsNoLongerDominateTheWeekOfAnExperiencedThreeDayRunner() {
        val out =
            StringBuilder(
                "runner\tdays\tdistance\tweeks\tshare min\tshare median\tshare max\tweeks over 50%\tmean week km\tpeak week km\tlongest km\tmean other run km\n"
            )
        for ((name, baseline) in runners) for (n in days.keys) for (distance in distances) {
            val all = listOf(8, 12, 18).flatMap { weeks(distance, baseline, n, it) }
            val shares = all.map { it.second / it.first }.sorted()
            fun f(x: Double) = "%.1f".format(x)
            fun p(x: Double) = "%.0f%%".format(x * 100)
            out.append(
                "$name\t$n\t$distance\t${all.size}\t${p(shares.first())}\t${p(shares[shares.size / 2])}\t${p(shares.last())}\t${shares.count { it > .505 }}\t${f(all.map { it.first }.average())}\t${f(all.maxOf { it.first })}\t${f(all.maxOf { it.second })}\t${f(all.map { (it.first - it.second) / (n - 1) }.average())}\n"
            )
            if (n == 3 && distance in listOf(RaceDistance.FIVE_K, RaceDistance.TEN_K))
                assertTrue(shares.last() <= .51, "$name $distance ${shares.last()}")
            // Long races keep a reasonable exception with few days, still under the audit's 70 %.
            else assertTrue(shares.last() <= .61, "$name $n $distance ${shares.last()}")
        }
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/long-run-population.tsv").writeText(out.toString())
    }
}
