package org.racedaydreams.coach

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.application.CoachOperationRunner
import org.racedaydreams.coach.application.StrengthGoalCoordinator
import org.racedaydreams.coach.application.StrengthGoalCoordinator.Entry
import org.racedaydreams.coach.strength.GoalInputs
import org.racedaydreams.coach.strength.StrengthGoalText
import org.racedaydreams.coach.strength.goalGuide
import org.racedaydreams.coach.strength.goalNumber
import org.racedaydreams.coach.strength.weeksRacesComeFirst
import org.racedaydreams.domain.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseConventions.Load
import org.racedaydreams.domain.strength.StrengthGoal.Priority
import org.racedaydreams.domain.strength.StrengthGoal.Status
import org.racedaydreams.domain.strength.StrengthGoalTarget.Performance
import org.racedaydreams.storage.*

/** 0.33 17E over real SQLite: what the goal screens change, and what the coaching then reads. */
class StrengthGoals033Test {
    private val today = LocalDate.of(2027, 3, 1)
    private var now = Instant.parse("2027-03-01T09:00:00Z")
    private val ids = AtomicInteger()

    private inner class World(val db: SqlDatabase, scope: CoroutineScope) {
        val store = SqliteStrengthGoals(db)
        val season = SqliteSeason(db)
        var sessions = emptyList<StrengthSession>()
        val runner =
            CoachOperationRunner(
                scope,
                {
                    CoachUiState(
                        loading = false,
                        strengthGoals = store.goals(),
                        strengthSessions = sessions,
                        races = season.season().races,
                    )
                },
                Dispatchers.Unconfined,
            )
        val goals =
            StrengthGoalCoordinator(
                runner,
                store,
                { now.also { now = now.plusSeconds(1) } },
                { ZoneOffset.UTC },
                { "goal-${ids.incrementAndGet()}" },
            )

        fun ok(work: () -> Unit) {
            work()
            assertNull(runner.current.error)
        }
    }

    private fun world(block: World.() -> Unit) {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "goals-test")
            }
            World(db, scope).apply { runner.refresh() }.block()
        } finally {
            scope.cancel()
            db.close()
        }
    }

    private fun squat(kg: Double = 100.0, reps: Int = 10) =
        Performance("back-squat", kg, Load.TOTAL, reps)

    private fun entry(target: Performance = squat(), priority: Priority = Priority.PRIMARY) =
        Entry(StrengthGoalKind.LOAD_AND_REPETITIONS, target, priority)

    private val plank =
        Entry(StrengthGoalKind.HOLD, Performance("plank", seconds = 120), Priority.PRIMARY)

    private fun workout(at: Instant, kg: Double, reps: Int) =
        StrengthSession(
            "w-$at",
            at,
            ZoneOffset.UTC,
            Duration.ofMinutes(40),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition("back-squat")!!.exercise(),
                    listOf(StrengthSession.SetEntry("s-$at", reps, kg, 7.0, false)),
                )
            ),
        )

    @Test
    fun aSecondMainGoalMovesTheFirstDownAndKeepsIt() = world {
        ok { goals.save(entry()) }
        ok { goals.save(plank) }
        val saved = store.goals()
        assertEquals("plank", saved.primary?.exerciseId)
        assertEquals(2, saved.active.size)
        ok { goals.makeMain(saved.active.first { it.exerciseId == "back-squat" }.id) }
        assertEquals("back-squat", store.goals().primary?.exerciseId)
    }

    @Test
    fun editingKeepsTheEarlierTargetAndReplacingKeepsTheEarlierGoal() = world {
        ok { goals.save(entry()) }
        val id = store.goals().all.single().id
        ok { goals.save(entry(squat(110.0)).copy(targetDate = today.plusDays(90)), id) }
        val edited = store.goals().find(id)!!
        assertEquals(squat(), edited.changes.single { it.target != null }.target)
        ok { goals.save(plank, replaces = id) }
        val all = store.goals()
        assertEquals(Status.ARCHIVED, all.find(id)?.status)
        assertEquals(StrengthGoal.ChangeKind.REPLACED, all.find(id)?.changes?.last()?.kind)
        assertEquals("plank", all.primary?.exerciseId)
    }

    @Test
    fun anImpossibleGoalChangesNothingAndSaysWhy() = world {
        var said: String? = null
        goals.save(
            Entry(
                StrengthGoalKind.BODYWEIGHT_REPETITIONS,
                Performance("back-squat", repetitions = 10),
                Priority.PRIMARY,
            ),
            onFailure = { said = it },
        )
        assertTrue(said!!.contains("needs a weight"))
        assertTrue(store.goals().all.isEmpty())
    }

    @Test
    fun completingLinksTheRecordedSetAndNothingCompletesByItself() = world {
        ok { goals.save(entry()) }
        val id = store.goals().all.single().id
        sessions = listOf(workout(now.plusSeconds(60), 100.0, 10))
        now = now.plusSeconds(600)
        runner.refresh()
        assertEquals(Status.ACTIVE, runner.current.strengthGoals.find(id)?.status)
        ok { goals.complete(id) }
        val done = store.goals().find(id)!!
        assertEquals(Status.COMPLETED, done.status)
        assertEquals(sessions.single().id(), done.result?.workoutId)
        ok { goals.archive(id) }
        assertEquals(done.result, store.goals().find(id)?.result)
        ok { goals.delete(id) }
        assertTrue(store.goals().all.isEmpty())
        assertEquals(1, runner.current.strengthSessions.size)
    }

    @Test
    fun aPausedGoalIsIgnoredAndAnActiveOneHoldsBeforeARace() = world {
        ok { goals.save(entry()) }
        val id = store.goals().all.single().id
        sessions = listOf(1L, 5L, 9L).map { workout(now.minusSeconds(it * 86_400), 80.0, 8) }
        season.saveRace(
            SeasonRace(
                "r",
                RaceGoal(
                    RaceDistance.HALF_MARATHON,
                    "City",
                    today.plusDays(10),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.A,
            ),
            today,
        )
        runner.refresh()
        val inputs =
            GoalInputs(
                db,
                // Storage refuses to read more than this; asking for more broke goals in 0.33.
                { limit -> sessions.also { assertTrue(limit in 1..RECENT_LIMIT) } },
                { now },
                { today },
            )
        assertNotNull(inputs.guide("back-squat")?.hold)
        assertEquals(
            inputs.guide("back-squat")?.hold,
            runner.current.goalGuide("back-squat", today, now)?.hold,
        )
        assertNull(inputs.guide("bench-press")?.hold)
        assertEquals(1, inputs.policy().goals.size)
        assertTrue(inputs.today(emptyMap(), emptyList()).policy.goals.isEmpty())
        ok { goals.pause(id) }
        assertNull(inputs.guide("back-squat")?.hold)
        assertTrue(inputs.policy().isEmpty)
        ok { goals.resume(id) }
        assertNotNull(inputs.guide("back-squat")?.hold)
    }

    @Test
    fun raceWeeksAreCountedOnceEach() {
        fun race(id: String, day: LocalDate, priority: RacePriority) =
            SeasonRace(
                id,
                RaceGoal(RaceDistance.HALF_MARATHON, id, day, GoalMode.FINISH, null),
                priority,
            )
        val state =
            CoachUiState(
                races =
                    listOf(
                        race("a", LocalDate.of(2027, 5, 2), RacePriority.A),
                        race("b", LocalDate.of(2027, 5, 9), RacePriority.B),
                    )
            )
        assertEquals(0, state.weeksRacesComeFirst(today, null))
        assertEquals(0, state.weeksRacesComeFirst(today, LocalDate.of(2027, 4, 1)))
        // 18 April (a Sunday) to 16 May (a Sunday) touches five calendar weeks.
        assertEquals(5, state.weeksRacesComeFirst(today, LocalDate.of(2027, 12, 1)))
    }

    @Test
    fun targetsReadAsOneSetInTheAthletesUnits() {
        val format = StrengthFormat(MassUnit.LB, { "$it" }, { "$it" }, ::goalNumber)
        val text = StrengthGoalText(CoachUiState(), format)
        assertEquals("220.46 lb for 10 repetitions", text.target(squat()))
        assertEquals(listOf("100", "61.25", "102.5"), listOf(100.0, 61.25, 102.5).map(::goalNumber))
        assertEquals("2 min", text.target(plank.target))
        assertEquals(
            "3 sessions a week for 8 weeks",
            text.target(StrengthGoalTarget.Consistency(3, 8)),
        )
    }
}
