package org.racedaydreams.coach

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.application.*
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.createAndroidSchemaFixture
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/** Real common operations and SQLite actual/projection boundary; no prescription becomes a set. */
@RunWith(AndroidJUnit4::class)
class SharedStrengthCoordinatorTest {
    private val now = Instant.parse("2026-11-17T09:00:00Z")
    private val today = LocalDate.of(2026, 11, 17)
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val exercise =
        StrengthExercise(
            "custom-original",
            "Original exercise",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            false,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
        )

    private fun historical(id: String, date: LocalDate? = null) =
        HistoricalStrengthRecord(
            id,
            exercise,
            82.25,
            6,
            date,
            if (date == null) HistoricalStrengthRecord.DatePrecision.UNKNOWN
            else HistoricalStrengthRecord.DatePrecision.EXACT,
            "Actual prior evidence",
            null,
            null,
        )

    private fun session() =
        StrengthSession(
            "actual-session",
            now.minusSeconds(3600),
            ZoneOffset.UTC,
            Duration.ofMinutes(30),
            null,
            "User-entered session",
            listOf(
                StrengthSession.ExerciseSets(
                    exercise,
                    listOf(StrengthSession.SetEntry("actual-set", 6, 82.25, null, false)),
                )
            ),
        )

    private class Fixture(
        val db: SqlDatabase,
        val service: StrengthCoordinator,
        val runner: CoachOperationRunner,
        val coaching: SqliteCoachingRepository,
        val context: SqliteCoachingContext,
        val choices: SqliteStrengthChoices,
        val exclusions: SqliteExerciseExclusions,
        val programmes: SqliteStrengthProgramming,
    )

    private fun fixture(block: (Fixture) -> Unit) {
        val raw = SQLiteDatabase.create(null)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            createAndroidSchemaFixture(raw)
            val db = AndroidSqlConnection { raw }
            var identity = 0
            val next = { "explicit-choice-${++identity}" }
            val context = SqliteCoachingContext(db, { now }, next)
            val coaching =
                SqliteCoachingRepository(db, { now }, next, PortableLegacyStrengthFingerprint)
            val choices = SqliteStrengthChoices(db)
            val exclusions = SqliteExerciseExclusions(db)
            coaching.saveExercise(exercise)
            context.saveHistorical(historical("retained-pb"))
            val runner =
                CoachOperationRunner(
                    scope,
                    {
                        withContext(Dispatchers.IO) {
                            CoachUiState(
                                loading = false,
                                exercises = coaching.exercises(),
                                strengthSessions = coaching.strength(),
                                historicalStrength = context.historical(),
                                strengthPlannedDates = context.strengthLinks(),
                                exerciseChoices = choices.choices(),
                                exerciseExclusions = exclusions.exclusions(),
                            )
                        }
                    },
                )
            val programmes = SqliteStrengthProgramming(db, { now }, { today })
            val service =
                StrengthCoordinator(
                    programmes,
                    choices,
                    exclusions,
                    runner,
                    coaching,
                    context,
                    { now },
                    { today },
                    next,
                )
            block(Fixture(db, service, runner, coaching, context, choices, exclusions, programmes))
        } finally {
            instrumentation.runOnMainSync { scope.cancel() }
            raw.close()
        }
    }

    private fun execute(f: Fixture, action: () -> Unit): CoachUiState {
        instrumentation.runOnMainSync { action() }
        return runBlocking { withTimeout(20_000) { f.runner.state.first { !it.busy } } }
    }

    @Test
    fun savedActualAndGenericLinkRemainFrozenThroughRenameArchiveExclusionAndRestore() =
        fixture { f ->
            val actual = session()
            assertNull(execute(f) { f.service.saveStrength(actual, plannedDate = today) }.error)
            assertEquals(actual, f.coaching.strength().single())
            assertEquals(today, f.context.strengthLinks()[actual.id()])
            assertTrue(f.context.gymLinks().isEmpty())
            assertNull(
                execute(f) { f.service.saveExercise(exercise.copy(name = "Current exercise name")) }
                    .error
            )
            assertEquals(
                "Current exercise name",
                f.coaching.exercises().single { it.id() == exercise.id() }.name(),
            )
            assertNull(execute(f) { f.service.exerciseChoice(exercise.id(), true, true) }.error)
            assertNull(
                execute(f) {
                        f.service.exerciseExclusion(
                            exercise.id(),
                            ExerciseExclusionRepository.Reason.UNCOMFORTABLE,
                        )
                    }
                    .error
            )
            assertEquals(
                ExerciseExclusionRepository.Reason.UNCOMFORTABLE,
                f.exclusions.exclusions().single().reason(),
            )
            assertNull(execute(f) { f.service.exerciseExclusion(exercise.id(), null) }.error)
            assertTrue(f.exclusions.exclusions().isEmpty())
            assertEquals(actual, f.coaching.strength().single())
            assertEquals(historical("retained-pb"), f.context.historical().single())
            assertTrue(f.choices.choices().single().favourite())
            assertTrue(f.choices.choices().single().archived())
            assertNull(execute(f) { f.service.deleteStrength(actual.id()) }.error)
            assertTrue(f.coaching.strength().isEmpty())
            assertTrue(f.context.strengthLinks().isEmpty())
            assertEquals(historical("retained-pb"), f.context.historical().single())
        }

    @Test
    fun deleteCompletionRunsOnlyAfterCommittedEvidenceIsPublished() = fixture { f ->
        val actual = session()
        assertNull(execute(f) { f.service.saveStrength(actual, plannedDate = today) }.error)
        val completed = CompletableDeferred<CoachUiState>()
        f.db.execute(
            "CREATE TRIGGER reject_strength_deletion BEFORE DELETE ON strength_sessions BEGIN SELECT RAISE(ABORT,'injected deletion failure'); END"
        )
        assertNotNull(
            execute(f) {
                    f.service.deleteStrength(actual.id()) {
                        completed.complete(f.runner.state.value)
                    }
                }
                .error
        )
        assertFalse(completed.isCompleted)
        assertEquals(actual, f.coaching.strength().single())
        assertEquals(today, f.context.strengthLinks()[actual.id()])

        f.db.execute("DROP TRIGGER reject_strength_deletion")
        assertNull(
            execute(f) {
                    f.service.deleteStrength(actual.id()) {
                        completed.complete(f.runner.state.value)
                    }
                }
                .error
        )
        val published = runBlocking { withTimeout(5_000) { completed.await() } }
        assertTrue(published.strengthSessions.isEmpty())
        assertTrue(published.strengthPlannedDates.isEmpty())
        assertTrue(f.coaching.strength().isEmpty())
        assertEquals(historical("retained-pb"), f.context.historical().single())
    }

    @Test
    fun failedAssociationRollsBackActualAndLinkWhileRetainingHistoricalEvidence() = fixture { f ->
        f.db.execute(
            "CREATE TRIGGER reject_strength_projection BEFORE INSERT ON strength_association_targets BEGIN SELECT RAISE(ABORT,'injected association failure'); END"
        )
        assertTrue(
            execute(f) { f.service.saveStrength(session(), plannedDate = today) }
                .error!!
                .contains("left in place")
        )
        assertTrue(f.coaching.strength().isEmpty())
        assertTrue(f.context.strengthLinks().isEmpty())
        assertTrue(f.db.query("SELECT * FROM strength_association_targets").isEmpty())
        assertEquals(historical("retained-pb"), f.context.historical().single())
        assertTrue(f.db.query("PRAGMA foreign_key_check").isEmpty())
    }

    @Test
    fun historicalFutureGuardPreservesHistoryAndUnknownDateNeverCreatesAWorkout() = fixture { f ->
        assertTrue(
            execute(f) { f.service.saveHistorical(historical("future", today.plusDays(1))) }
                .error!!
                .contains("cannot be in the future")
        )
        assertEquals(listOf(historical("retained-pb")), f.context.historical())
        assertNull(execute(f) { f.service.saveHistorical(historical("unknown")) }.error)
        assertNull(f.context.historical().single { it.id() == "unknown" }.date())
        assertTrue(f.coaching.strength().isEmpty())
        assertTrue(f.context.strengthLinks().isEmpty())
        assertNull(execute(f) { f.service.deleteHistorical("unknown") }.error)
        assertEquals(listOf(historical("retained-pb")), f.context.historical())
    }

    private fun activate(f: Fixture): StrengthProgramme {
        val programme =
            strengthProgramme(
                "plan",
                today,
                now,
                plannedStrength("a", today, "Upper", now, plannedSet("bench-press", 3, 5..8)),
                plannedStrength(
                    "b",
                    today.plusDays(2),
                    "Lower",
                    now,
                    plannedSet("back-squat", 3, 5..8),
                ),
            )
        f.programmes.activate(programme, null, "accepted", emptyList())
        return programme
    }

    private fun current(f: Fixture) =
        f.programmes.currentReference()!!.let { f.programmes.programme(it.id(), it.revision()) }!!

    /** 0.36: each change is a new revision, touches one session and keeps the earlier revision. */
    @Test
    fun oneSessionCanMoveShortenAndSkipWithoutChangingTheOthers() = fixture { f ->
        val original = activate(f)
        val change = StrengthCoordinator.SessionChange.Move(today.plusDays(3))
        assertNull(execute(f) { f.service.changeSession("b", change) }.error)
        assertEquals(today.plusDays(3), current(f).workouts().single { it.id() == "b" }.date())
        assertNull(
            execute(f) { f.service.changeSession("b", StrengthCoordinator.SessionChange.FewerSets) }
                .error
        )
        val shorter = current(f).workouts().single { it.id() == "b" }
        assertEquals(2, shorter.definition().slots().single().target()!!.sets())
        assertNull(
            execute(f) { f.service.changeSession("b", StrengthCoordinator.SessionChange.Skip) }
                .error
        )
        assertEquals(4, current(f).revision())
        assertEquals(listOf(original.workouts().first()), current(f).workouts())
        assertEquals(original, f.programmes.programme("plan", 1))
        assertTrue(f.coaching.strength().isEmpty())
    }

    @Test
    fun aSessionCannotMoveOntoAnotherOrIntoThePast() = fixture { f ->
        val original = activate(f)
        for (day in listOf(today, today.minusDays(1))) {
            val change = StrengthCoordinator.SessionChange.Move(day)
            assertNotNull(execute(f) { f.service.changeSession("b", change) }.error)
        }
        assertEquals(original, current(f))
    }

    /** A workout logged by hand on a planned day counts for that session, and only that one. */
    @Test
    fun loggingByHandLinksThePlannedSessionAndProtectsItFromChanges() = fixture { f ->
        val original = activate(f)
        val actual = session()
        assertNull(execute(f) { f.service.saveStrength(actual, plannedDate = today) }.error)
        val link = f.context.gymLinks().getValue(actual.id())
        assertEquals("plan:v1" to "a", link.versionKey() to link.prescribedSessionId())
        assertNotNull(
            execute(f) { f.service.changeSession("a", StrengthCoordinator.SessionChange.Skip) }
                .error
        )
        assertEquals(original, current(f))
    }
}
