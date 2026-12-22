package org.racedaydreams.coach

import java.io.File
import java.time.*
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.wellbeing.*

/**
 * Spot timings over a large synthetic history on a development JVM; not a phone and not a limit.
 */
class Timings030Test {
    private val today = LocalDate.of(2027, 3, 1)

    private fun at(days: Long): Instant =
        today.minusDays(days).atTime(8, 0).toInstant(ZoneOffset.UTC)

    private fun state(): CoachUiState {
        val runs =
            (1L..3000L).map { i ->
                ActivityRecord(
                    "run-$i",
                    SourceIdentity("manual", "run-$i", null),
                    at(i),
                    at(i).plusSeconds(3000),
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
        val climbs =
            (1L..800L).map { i ->
                ClimbingSession(
                    "climb-$i",
                    at(i * 3),
                    ZoneOffset.UTC,
                    3600,
                    "",
                    "",
                    (1..12).map { ClimbingProblem("p$it", null, 3, ClimbOutcome.NOT_SENT, "") },
                )
            }
        val planned =
            (0L..120L).map {
                PlannedWorkout(
                    "w$it",
                    today.plusDays(it),
                    WorkoutCategory.EASY_RUN,
                    8.0,
                    null,
                    emptyList(),
                    "",
                )
            }
        val goal = RaceGoal(RaceDistance.TEN_K, "R", today.plusDays(60), GoalMode.FINISH, null)
        val profile =
            UserProfile(
                goal,
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    DayOfWeek.values().toSet(),
                    7,
                    DayOfWeek.SUNDAY,
                    emptySet(),
                    ScheduleType.FIXED,
                    UnitSystem.METRIC,
                ),
                false,
            )
        return CoachUiState(
            loading = false,
            profile = profile,
            activities = runs,
            climbingSessions = climbs,
            races = listOf(SeasonRace("r", goal, RacePriority.A)),
            checkIns = listOf(CheckIn("c", at(0), today, Feeling.SIGNIFICANT)),
            currentPlan =
                PlanVersion(
                    "v",
                    "plan",
                    1,
                    at(1),
                    "",
                    profile,
                    "",
                    TrainingPlan("plan", today, today.plusDays(120), emptyList(), planned),
                ),
        )
    }

    @Test
    fun timings() {
        val state = state()
        val project =
            ClimbingProject(
                "p",
                "P",
                null,
                "",
                "",
                at(2400),
                false,
                state.climbingSessions.map { ClimbingProblemRef(it.id, "p1") },
            )
        fun median(work: () -> Unit): Double {
            repeat(20) { work() }
            return List(31) {
                    val from = System.nanoTime()
                    work()
                    (System.nanoTime() - from) / 1e6
                }
                .sorted()[15]
        }
        val results =
            linkedMapOf(
                "Home and hybrid notes, 3,000 runs and 800 climbing sessions" to
                    median { state.hybridAdvice(today) },
                "Check-in suggestions, same history" to median { state.checkInGuidance(today) },
                "Calendar month, same history" to
                    median { sharedCalendarEntries(state, today.minusDays(15), today) },
                "Project history over 800 sessions" to
                    median { ClimbingProjectHistory.summary(project, state.climbingSessions) },
            )
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/timings-large.txt")
            .writeText(
                results.entries.joinToString("\n") { "${it.key}: ${"%.2f".format(it.value)} ms" }
            )
        assertTrue(results.values.all { it < 2_000 }, "$results")
    }
}
