package org.racedaydreams.coach

import java.io.File
import java.time.*
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.BaselineEngine
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*

/**
 * 0.37 23F: what the season costs to plan and to read, with five years of runs. Also run unchanged
 * against 0.36. Each figure is the median of many repeats after a long warm-up, because single runs
 * of the widget snapshot differed by half. Desktop Java, not a phone.
 */
class Timings037Test {
    private val today = LocalDate.of(2027, 3, 1)
    private val now = Instant.parse("2027-03-01T09:00:00Z")

    private val runs =
        (1L..900L).map { i ->
            val start = today.minusDays(i * 2).atTime(8, 0).toInstant(ZoneOffset.UTC)
            ActivityRecord(
                "run-$i",
                SourceIdentity("manual", "run-$i", null),
                start,
                start.plusSeconds(3000),
                ZoneOffset.UTC,
                ZoneOffset.UTC,
                8000.0,
                Duration.ofSeconds(3000),
                null,
                null,
                null,
                null,
                null,
                null,
                emptyList(),
                emptyList(),
                null,
                null,
            )
        }

    private fun race(id: String, date: LocalDate, priority: RacePriority) =
        SeasonRace(
            id,
            RaceGoal(RaceDistance.HALF_MARATHON, id, date, GoalMode.FINISH, null),
            priority,
        )

    private val races =
        listOf(
            race("first", LocalDate.of(2027, 5, 9), RacePriority.B),
            race("main", LocalDate.of(2027, 5, 16), RacePriority.A),
            race("third", LocalDate.of(2027, 5, 30), RacePriority.B),
        )

    private val profile =
        UserProfile(
            races[1].goal,
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                4,
                DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun request() =
        PlanRequest(
            profile,
            BaselineEngine.derive(runs, now.minus(Duration.ofDays(84)), now),
            today,
            emptySet(),
            emptyList(),
            null,
            "BALANCED",
            14.0,
            null,
        )

    private fun median(work: () -> Unit): List<Double> {
        repeat(150) { work() }
        val ms =
            List(101) {
                    val from = System.nanoTime()
                    work()
                    (System.nanoTime() - from) / 1e6
                }
                .sorted()
        return listOf(ms[50], ms[95])
    }

    @Test
    fun seasonWork() {
        val request = request()
        val plan = RaceSeasonPlanner.build(request, RaceSeason(races)).plan
        // Rebuilt every other week for a year, as an athlete who adapts often would have it.
        val versions =
            (0L until 26).map {
                PlanVersion(
                    "v$it",
                    plan.id(),
                    (it + 1).toInt(),
                    now.minus(Duration.ofDays(it * 14)),
                    "",
                    profile,
                    "",
                    plan,
                )
            }
        val state =
            CoachUiState(
                loading = false,
                profile = profile,
                activities = runs,
                plannedWorkouts = plan.workouts(),
                currentPlan = versions.first(),
                planVersions = versions,
                races = races,
            )
        fun date(at: Instant) = at.atOffset(ZoneOffset.UTC).toLocalDate()
        val results =
            linkedMapOf(
                "Season of three halves planned" to
                    median { RaceSeasonPlanner.build(request, RaceSeason(races)) },
                "Home notes" to median { state.hybridAdvice(today) },
                "Home week" to
                    median { WeekAtAGlance.nextSevenDays(state, today, ::date) { "Run" } },
                "Weekly review" to
                    median {
                        WeeklyCoaching.review(
                            versions.first(),
                            versions,
                            runs,
                            emptyList(),
                            emptyList(),
                            emptyList(),
                            today,
                            null,
                        )
                    },
                "Widget snapshot" to
                    median { WidgetSnapshot.build(state, today.toEpochDay(), "UTC").encode() },
            )
        val folder = File("build/hybrid037").apply { mkdirs() }
        File(folder, "timings.tsv")
            .writeText(
                results.entries.joinToString("\n", "work\tmedian ms\t95th percentile ms\n", "\n") {
                    (name, ms) ->
                    "$name\t" + ms.joinToString("\t") { "%.2f".format(Locale.ROOT, it) }
                }
            )
        assertTrue(results.values.all { it[0] < 5_000 }, "$results")
    }
}
