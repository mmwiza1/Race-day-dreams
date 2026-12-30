package org.racedaydreams.audit

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.coaching.CoachingFixtures
import org.racedaydreams.domain.time.*

/**
 * Post-0.26 audit (development only). Generates running plans with the production generator across
 * distance × baseline × frequency × lead time and records weekly volume, long run, intensity and
 * taper metrics. Flags are audit heuristics for review, not assertions of correctness.
 */
class Audit026RunningPlanMatrixTest {
    private val start = CalendarDates.of(2027, 1, 4) // Monday

    @Test
    fun matrix() {
        val sb =
            StringBuilder(
                "RUNPLAN\tdistance\tbaseline\tdays\tweeks\tweek1_km\tpeak_km\tpeak_long_km\tmax_long_share\tmax_wow_increase\tquality_per_wk\ttaper_weeks\tflags\n"
            )
        val dayMap =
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
        val baselines =
            linkedMapOf(
                "none" to { _: LocalDate -> null as RunnerBaseline? },
                "beginner-8km" to { s: LocalDate -> CoachingFixtures.manual(s, 8.0, 2.0, 4.0) },
                "intermediate-22km" to
                    { s: LocalDate ->
                        CoachingFixtures.manual(s, 22.0, 3.0, 10.0)
                    },
                "experienced-55km" to
                    { s: LocalDate ->
                        CoachingFixtures.manual(s, 55.0, 5.0, 24.0)
                    },
            )
        for (distance in
            listOf(
                RaceDistance.FIVE_K,
                RaceDistance.TEN_K,
                RaceDistance.HALF_MARATHON,
                RaceDistance.MARATHON,
            )) for ((bName, b) in baselines) for ((n, days) in dayMap) for (weeks in
            listOf(8, 12, 18)) {
            val race = start.plusWeeks(weeks.toLong()).minusDays(1)
            val profile =
                CoachingFixtures.profile(
                    distance,
                    race,
                    CoachingFixtures.prefs(days, n, DayOfWeek.SUNDAY),
                )
            val baseline = b(start) ?: CoachingFixtures.derive(start, emptyList())
            val plan =
                try {
                    CoachingFixtures.generate(profile, baseline, start)
                } catch (e: Exception) {
                    sb.appendLine(
                        "RUNPLAN\t$distance\t$bName\t$n\t$weeks\tERROR ${e::class.simpleName}: ${e.message}"
                    )
                    continue
                }
            val byWeek =
                plan
                    .workouts()
                    .filter { it.category() != WorkoutCategory.RACE }
                    .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                    .toSortedMap()
            val kms = byWeek.values.map { ws -> ws.sumOf { it.distanceKm() ?: 0.0 } }
            val longs =
                byWeek.values.map { ws ->
                    ws.filter { it.category() == WorkoutCategory.LONG_RUN }
                        .maxOfOrNull { it.distanceKm() ?: 0.0 } ?: 0.0
                }
            val share =
                kms.indices.filter { kms[it] > 0 }.maxOfOrNull { longs[it] / kms[it] } ?: 0.0
            val wow =
                (1 until kms.size)
                    .filter { kms[it - 1] > 0 }
                    .maxOfOrNull { kms[it] / kms[it - 1] - 1 } ?: 0.0
            val easy =
                setOf(
                    WorkoutCategory.EASY_RUN,
                    WorkoutCategory.RECOVERY_RUN,
                    WorkoutCategory.LONG_RUN,
                    WorkoutCategory.RACE,
                )
            val quality =
                plan.workouts().count { it.category() !in easy }.toDouble() /
                    byWeek.size.coerceAtLeast(1)
            val peak = kms.maxOrNull() ?: 0.0
            val peakIdx = kms.indexOf(peak)
            val taper = kms.size - 1 - peakIdx
            val flags = buildList {
                if (wow > 0.25 && kms.size > 1) add("wow>25%")
                if (share > 0.5) add("long>50%")
                if (distance == RaceDistance.MARATHON && (longs.maxOrNull() ?: 0.0) < 26)
                    add("marathon-long<26km")
                if (distance == RaceDistance.MARATHON && (longs.maxOrNull() ?: 0.0) > 35)
                    add("long>35km")
                if (plan.workouts().none { it.category() == WorkoutCategory.RACE })
                    add("no-race-day")
            }
            sb.appendLine(
                "RUNPLAN\t$distance\t$bName\t$n\t$weeks\t${"%.1f".format(kms.firstOrNull() ?: 0.0)}\t${"%.1f".format(peak)}\t${"%.1f".format(longs.maxOrNull() ?: 0.0)}\t${"%.2f".format(share)}\t${"%.2f".format(wow)}\t${"%.2f".format(quality)}\t$taper\t${flags.joinToString(",")}"
            )
        }
        File("build/audit026").mkdirs()
        File("build/audit026/running-plan-matrix.tsv").writeText(sb.toString())
    }
}
