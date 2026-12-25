package org.racedaydreams.audit

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.coaching.CoachingFixtures
import org.racedaydreams.domain.time.*

/** Post-0.26 audit (development only): week-by-week detail for selected generated running plans. */
class Audit026RunningPlanDetailTest {
    private val start = CalendarDates.of(2027, 1, 4)

    @Test
    fun detail() {
        val sb = StringBuilder()
        val d3 = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)
        val d5 =
            setOf(
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
            )
        data class C(
            val name: String,
            val dist: RaceDistance,
            val base: RunnerBaseline?,
            val days: Set<DayOfWeek>,
            val weeks: Int,
        )
        val cases =
            listOf(
                C("5K none 3d 12w", RaceDistance.FIVE_K, null, d3, 12),
                C(
                    "HALF int22 5d 8w",
                    RaceDistance.HALF_MARATHON,
                    CoachingFixtures.manual(start, 22.0, 3.0, 10.0),
                    d5,
                    8,
                ),
                C(
                    "HALF int22 3d 8w",
                    RaceDistance.HALF_MARATHON,
                    CoachingFixtures.manual(start, 22.0, 3.0, 10.0),
                    d3,
                    8,
                ),
                C(
                    "HALF int22 3d 20w",
                    RaceDistance.HALF_MARATHON,
                    CoachingFixtures.manual(start, 22.0, 3.0, 10.0),
                    d3,
                    20,
                ),
                C(
                    "10K exp55 3d 12w",
                    RaceDistance.TEN_K,
                    CoachingFixtures.manual(start, 55.0, 5.0, 24.0),
                    d3,
                    12,
                ),
                C(
                    "MAR exp55 5d 18w",
                    RaceDistance.MARATHON,
                    CoachingFixtures.manual(start, 55.0, 5.0, 24.0),
                    d5,
                    18,
                ),
                C(
                    "MAR int22 3d 18w",
                    RaceDistance.MARATHON,
                    CoachingFixtures.manual(start, 22.0, 3.0, 10.0),
                    d3,
                    18,
                ),
            )
        for (c in cases) {
            val race = start.plusWeeks(c.weeks.toLong()).minusDays(1)
            val plan =
                CoachingFixtures.generate(
                    CoachingFixtures.profile(
                        c.dist,
                        race,
                        CoachingFixtures.prefs(c.days, c.days.size, DayOfWeek.SUNDAY),
                    ),
                    c.base ?: CoachingFixtures.derive(start, emptyList()),
                    start,
                )
            sb.appendLine(
                "== ${c.name}  phases=${plan.phases().joinToString { it.toString().take(60) }}"
            )
            plan
                .workouts()
                .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                .toSortedMap()
                .forEach { (w, ws) ->
                    sb.appendLine(
                        "wk${w + 1}: " +
                            ws.joinToString(" | ") {
                                "${it.date().getDayOfWeek().name.take(2)} ${it.category()} ${it.distanceKm()?.let { "%.1fkm".format(it) } ?: ""}${it.duration()?.let { " ${it.getSeconds() / 60}min" } ?: ""}"
                            }
                    )
                }
        }
        File("build/audit026").mkdirs()
        File("build/audit026/running-plan-detail.txt").writeText(sb.toString())
    }
}
