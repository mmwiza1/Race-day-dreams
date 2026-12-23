package org.racedaydreams.coach

import java.io.File
import java.time.*
import kotlin.test.*
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * The 0.31 baseline: what the main screens compute, and what storage costs, for ten years of
 * training. Medians on a development JVM. They compare one version with another on one machine;
 * they are not phone timings and the only assertion is a very loose one.
 */
class Timings031Test {
    private val today = LocalDate.of(2027, 3, 1)
    private val now = Instant.parse("2027-03-01T09:00:00Z")

    private fun at(days: Long): Instant =
        today.minusDays(days).atTime(8, 0).toInstant(ZoneOffset.UTC)

    private val runs =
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
    private val climbs =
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
    private val strength =
        (1L..1000L).map { i ->
            StrengthSession(
                "gym-$i",
                at(i * 2).plusSeconds(36_000),
                ZoneOffset.UTC,
                Duration.ofMinutes(50),
                null,
                null,
                listOf("bench-press", "back-squat", "romanian-deadlift", "lat-pulldown").map { e ->
                    StrengthSession.ExerciseSets(
                        ExerciseCatalog.definition(e)!!.exercise(),
                        (1..4).map { StrengthSession.SetEntry("$i-$e-$it", 8, 60.0, null, false) },
                    )
                },
            )
        }

    private fun state(): CoachUiState {
        val planned =
            (0L..120L).map {
                PlannedWorkout(
                    "w$it",
                    today.minusDays(30).plusDays(it),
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
            strengthSessions = strength,
            climbingSessions = climbs,
            races = listOf(SeasonRace("r", goal, RacePriority.A)),
            currentPlan =
                PlanVersion(
                    "v",
                    "plan",
                    1,
                    at(1),
                    "",
                    profile,
                    "",
                    TrainingPlan(
                        "plan",
                        today.minusDays(30),
                        today.plusDays(90),
                        emptyList(),
                        planned,
                    ),
                ),
        )
    }

    private fun median(warm: Int, runs: Int, work: () -> Unit): Double {
        repeat(warm) { work() }
        return List(runs) {
                val from = System.nanoTime()
                work()
                (System.nanoTime() - from) / 1e6
            }
            .sorted()[runs / 2]
    }

    @Test
    fun timings() {
        val state = state()
        val month = today.minusDays(28)
        val project =
            ClimbingProject(
                "p",
                "P",
                null,
                "",
                "",
                at(2400),
                false,
                climbs.map { ClimbingProblemRef(it.id, "p1") },
            )
        val catalogue = ExerciseCatalog.exercises()
        val results =
            linkedMapOf(
                "Home week" to
                    median(10, 15) {
                        WeekAtAGlance.nextSevenDays(
                            state,
                            today,
                            { it.atOffset(ZoneOffset.UTC).toLocalDate() },
                        ) {
                            "Run"
                        }
                    },
                "Home hybrid notes" to median(10, 15) { state.hybridAdvice(today) },
                "Calendar month grid (42 days)" to median(2, 5) { grid(state, month) },
                "Widget snapshot" to
                    median(10, 15) {
                        WidgetSnapshot.build(state, today.toEpochDay(), "UTC").encode()
                    },
                "Strength analytics snapshot" to
                    median(5, 9) { StrengthAnalyticsEngine.snapshot(strength, now) },
                "Exercise library search" to
                    median(10, 15) {
                        ExerciseSearch.search(
                            catalogue,
                            "press",
                            emptySet(),
                            emptyList(),
                            emptySet(),
                        )
                    },
                "Climbing project history" to
                    median(10, 15) { ClimbingProjectHistory.summary(project, climbs) },
            )
        val folder = File("build/product-maturity031").apply { mkdirs() }
        val file = File(folder, "timings.db").apply { delete() }
        val db = JdbcDatabase("jdbc:sqlite:${file.path}")
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "timings")
            }
            val coaching =
                SqliteCoachingRepository(db, { now }, { "id" }, PortableLegacyStrengthFingerprint)
            val activities = SqliteActivities(db) { now }
            val climbing = SqliteClimbing(db)
            db.transaction {
                runs.forEach(activities::upsertManualActivity)
                strength.forEach(coaching::saveStrength)
                climbs.forEach(climbing::saveNew)
            }
            results["Start: first read of history"] =
                median(1, 5) {
                    val reads = SqliteCoachSnapshotReads(db) { now }
                    reads.activities(today)
                    reads.strength()
                    climbing.sessions()
                }
            val reads = SqliteCoachSnapshotReads(db) { now }
            results["Refresh: later read of history"] =
                median(2, 5) {
                    reads.activities(today)
                    reads.strength()
                    climbing.sessions()
                }
            val backup = SqliteApplicationBackup(db)
            results["Backup created"] = median(1, 5) { backup.encode(now) }
            val bytes = backup.encode(now)
            var ids = 0
            val lifecycle =
                SqliteDataLifecycle(db, folder.path, { "epoch-${ids++}" }, { "restore-${ids++}" })
            results["Backup restored"] = median(1, 3) { lifecycle.restoreApplication(bytes) }
            assertEquals(runs.size, activities.activitySummaries().size)
        } finally {
            db.close()
            file.delete()
        }
        File(folder, "timings.txt")
            .writeText(
                results.entries.joinToString("\n") { "${it.key}: ${"%.2f".format(it.value)} ms" }
            )
        assertTrue(results.values.all { it < 30_000 }, "$results")
    }

    private fun grid(state: CoachUiState, start: LocalDate) =
        sharedCalendarDays(state, start, 42, today)
}
