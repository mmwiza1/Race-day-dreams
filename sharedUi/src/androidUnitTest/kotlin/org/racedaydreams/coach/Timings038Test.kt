package org.racedaydreams.coach

import java.io.File
import java.time.*
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.BaselineEngine
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.NoteLifecycle

/**
 * 0.38 24G: what the shared notes, history filters and forms cost with five years of training.
 * Median of many repeats after a long warm-up. Desktop Java, not a phone.
 */
class Timings038Test {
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
    fun everydayWork() {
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
        val remembered =
            List(40) {
                val day = today.toEpochDay()
                NoteLifecycle.Record(
                    "LEGS_AND_RUN:weekly:$it",
                    day,
                    day,
                    NoteLifecycle.Standing.OPEN,
                    setOf("a", "b"),
                )
            }
        val results =
            linkedMapOf(
                "Home notes, rules only" to median { state.hybridAdvice(today) },
                "Home notes with 40 remembered" to
                    median { state.copy(seenNotes = remembered).coachingNotes(today) },
                "Remembering what Home showed" to
                    median {
                        NoteLifecycle.encode(
                            NoteLifecycle.seen(
                                state.coachingNotes(today),
                                remembered,
                                emptySet(),
                                today,
                            )
                        )
                    },
                "History, a kind" to
                    median { WorkoutHistoryFilter(WorkoutHistoryQuery.Kind.RUNNING).apply(state) },
                "History, a month" to
                    median {
                        WorkoutHistoryFilter(from = "2027-01-01", through = "2027-01-31")
                            .apply(state)
                    },
                "History, a run type" to
                    median { WorkoutHistoryFilter(type = WorkoutCategory.EASY_RUN).apply(state) },
            )
        val folder = File("build/usability038").apply { mkdirs() }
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
