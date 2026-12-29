package org.racedaydreams.coach

import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.*
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.createAndroidSchemaFixture
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * Actual shared operations and real SQL; clocks/alerts are explicitly controlled platform effects.
 */
@RunWith(AndroidJUnit4::class)
class SharedGymNowCoordinatorTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val now = Instant.parse("2026-11-17T12:00:00.123456789Z")

    private class Retained : GymNowRetainedState {
        val values = mutableMapOf<String, Any?>()

        override fun get(key: String): Any? = values[key]

        override fun set(key: String, value: Any?) {
            values[key] = value
        }

        override fun remove(key: String) {
            values.remove(key)
        }

        override fun strings(key: String): List<String>? =
            (values[key] as? List<*>)?.map { it as String }
    }

    private inner class Fixture(val raw: SQLiteDatabase, val scope: CoroutineScope) {
        val calls = AtomicInteger()
        val db = AndroidSqlConnection {
            check(Looper.myLooper() != Looper.getMainLooper()) { "Gym SQL must stay off Main." }
            calls.incrementAndGet()
            raw
        }
        val millis = AtomicLong(1000)
        val epoch = AtomicReference("original-boot")
        val ids = AtomicInteger()
        val retained = Retained()
        /** Movable, so a second workout can start on a later day. */
        var now: Instant = this@SharedGymNowCoordinatorTest.now
        val gym = SqliteGymExecutions(db, { now }, PortableLegacyStrengthFingerprint)
        var failSaveBeforeWrite: Exception? = null
        var loseSaveAcknowledgement = false
        val writes =
            object : GymExecutionRepository by gym {
                override fun save(
                    snapshot: GymExecution,
                    expectedRevision: Long,
                ): GymExecutionRepository.Stored {
                    failSaveBeforeWrite?.let { failure ->
                        failSaveBeforeWrite = null
                        throw failure
                    }
                    val saved = gym.save(snapshot, expectedRevision)
                    if (loseSaveAcknowledgement) {
                        loseSaveAcknowledgement = false
                        throw IllegalStateException("Saved, but acknowledgement interrupted.")
                    }
                    return saved
                }
            }
        val alerts = mutableListOf<GymRestTimer?>()
        lateinit var model: SharedGymNowCoordinator

        fun construct(): SharedGymNowCoordinator {
            val result = AtomicReference<SharedGymNowCoordinator>()
            instrumentation.runOnMainSync {
                result.set(
                    SharedGymNowCoordinator(
                        db,
                        writes,
                        SqliteGymAssociations(db) { now },
                        SqliteStrengthProgramming(
                            db,
                            { now },
                            { java.time.LocalDate.of(2026, 11, 17) },
                        ),
                        SqliteCoachingRepository(
                            db,
                            { now },
                            { "coaching-${ids.incrementAndGet()}" },
                            PortableLegacyStrengthFingerprint,
                        ),
                        { _, _ -> null },
                        gym::favourites,
                        gym::recentActual,
                        gym::finishedActualIds,
                        retained,
                        scope,
                        GymWorkoutSessionCoordinator.TickSource {
                            GymExecution.Tick("process", millis.get(), now)
                        },
                        { GymRestTimer.Clock(epoch.get(), millis.get()) },
                        { timer, _ -> alerts.add(timer) },
                        { now },
                        { ZoneOffset.ofHours(14) },
                        { "gym-event-${ids.incrementAndGet()}" },
                    )
                )
            }
            return result.get()
        }
    }

    private fun fixture(block: (Fixture) -> Unit) {
        val raw = SQLiteDatabase.create(null)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            createAndroidSchemaFixture(raw)
            val f = Fixture(raw, scope)
            f.model = f.construct()
            assertEquals(0, f.calls.get())
            block(f)
        } finally {
            instrumentation.runOnMainSync { scope.cancel() }
            raw.close()
        }
    }

    private fun command(f: Fixture, action: () -> Unit): GymNowState {
        instrumentation.runOnMainSync { action() }
        runBlocking { withTimeout(20000) { f.model.state.first { !it.busy && !it.loading } } }
        instrumentation.waitForIdleSync()
        return f.model.state.value
    }

    @Test
    fun lostAcknowledgementRetainsFormAndExactRetryDoesNotDuplicateActual() = fixture { f ->
        command(f) { f.model.refresh() }
        var ready = false
        val started = command(f) { f.model.startFree { ready = true } }
        assertTrue(ready)
        assertEquals(ZoneOffset.ofHours(14), started.view!!.observed()!!.offset())
        val exercise = ExerciseCatalog.exercises().first { it.id() == "bench-press" }
        command(f) { f.model.addExercise(exercise) }
        command(f) { f.model.updateForm { it.copy(kilograms = "invalid", repetitions = "6") } }
        val invalid = command(f) { f.model.saveSet() }
        assertNotNull(invalid.error)
        assertEquals("invalid", invalid.form.kilograms)
        assertTrue(invalid.view!!.observed()!!.actualSets().isEmpty())
        command(f) {
            f.model.updateForm { it.copy(kilograms = "80", repetitions = "6", effort = "7") }
        }
        val entered = f.model.state.value.form
        f.loseSaveAcknowledgement = true
        val pending = command(f) { f.model.saveSet() }
        assertNotNull(pending.view!!.pending())
        assertEquals(entered, pending.form)
        assertEquals(
            1,
            f.gym.load(pending.view!!.observed()!!.id())!!.execution().actualSets().size,
        )
        val saved = command(f) { f.model.retry() }
        assertNull(saved.view!!.pending())
        assertEquals(1, saved.view!!.observed()!!.actualSets().size)
        assertEquals("", saved.form.kilograms)
        assertNotEquals(entered.id, saved.form.id)
        assertTrue(f.db.query("SELECT * FROM strength_sessions").isEmpty())
    }

    @Test
    fun appleStorageExceptionKeepsPendingWriteAndInputUntilExplicitRetry() = fixture { f ->
        command(f) { f.model.refresh() }
        command(f) { f.model.startFree {} }
        command(f) {
            f.model.addExercise(ExerciseCatalog.exercises().first { it.id() == "bench-press" })
        }
        command(f) {
            f.model.updateForm { it.copy(kilograms = "60", repetitions = "8", effort = "7") }
        }
        val entered = f.model.state.value.form
        f.failSaveBeforeWrite = StorageException("Local database operation failed; files retained.")
        val failed = command(f) { f.model.saveSet() }
        assertNotNull(failed.error)
        assertNotNull(failed.view!!.pending())
        assertEquals(entered, failed.form)
        assertTrue(f.gym.load(failed.view!!.observed()!!.id())!!.execution().actualSets().isEmpty())
        val retry = command(f) { f.model.retry() }
        assertNull(retry.error)
        assertNull(retry.view!!.pending())
        assertEquals(1, retry.view!!.observed()!!.actualSets().size)
        assertEquals("", retry.form.kilograms)
        assertNotEquals(entered.id, retry.form.id)
        assertTrue(f.db.query("SELECT * FROM strength_sessions").isEmpty())
    }

    @Test
    fun builderSupersetRetainsIdentityAndTimerEpochDoesNotInventElapsedRest() = fixture { f ->
        command(f) { f.model.refresh() }
        val exercises =
            ExerciseCatalog.exercises().filter { it.id() in setOf("bench-press", "dumbbell-row") }
        assertEquals(2, exercises.size)
        command(f) { f.model.builder.builderTitle("Original grouped workout") }
        for (exercise in exercises) command(f) {
            assertTrue(
                f.model.builder.builderPutSlot(
                    null,
                    exercise,
                    GymSlotInput(
                        sets = "2",
                        minimumReps = "6",
                        maximumReps = "8",
                        restSeconds = "90",
                    ),
                )
            )
        }
        val id = f.model.state.value.builder.id
        val first = f.model.state.value.builder.slots.first().id()
        command(f) { f.model.builder.builderPair(first) }
        val grouped = f.model.state.value.builder.slots
        assertNotNull(grouped.first().supersetGroup())
        assertEquals(grouped[0].supersetGroup(), grouped[1].supersetGroup())
        command(f) { f.model.builder.saveBuilderFavourite() }
        f.model = f.construct()
        assertEquals(id, f.model.state.value.builder.id)
        assertEquals(grouped, f.model.state.value.builder.slots)
        command(f) { f.model.builder.startBuilder {} }
        val running = command(f) { f.model.restAction("start") }
        assertEquals(90000L, running.restTimer!!.remainingMillis())
        f.millis.addAndGet(30000)
        val paused = command(f) { f.model.restAction("pause") }
        assertEquals(60000L, paused.restTimer!!.remainingMillis())
        command(f) { f.model.restAction("resume") }
        f.epoch.set("new-boot")
        val unknown = command(f) { f.model.refresh() }
        assertEquals(GymRestTimer.Phase.INTERRUPTED, unknown.restTimer!!.phase())
        assertTrue(unknown.view!!.observed()!!.actualSets().isEmpty())
        assertTrue(f.db.query("SELECT * FROM strength_sessions").isEmpty())
        assertTrue(f.alerts.isNotEmpty())
    }

    /**
     * UX26-001: a live workout with a loaded barbell lift must deliver preparation for that workout
     * (the section's render condition) together with Back Squat ramp-up sets.
     */
    @Test
    fun liveWorkoutDeliversStrengthPreparationWithRampUpSets() = fixture { f ->
        val squat = ExerciseCatalog.exercises().first { it.id() == "back-squat" }
        command(f) { f.model.refresh() }
        // An earlier Back Squat session gives the working load the ramp-up builds towards.
        command(f) { f.model.startFree {} }
        command(f) { f.model.addExercise(squat) }
        command(f) {
            f.model.updateForm { it.copy(kilograms = "100", repetitions = "5", effort = "8") }
        }
        command(f) { f.model.saveSet() }
        f.millis.addAndGet(600_000)
        val finished = command(f) { f.model.finish(early = true) }
        assertNull(finished.error, finished.error)
        assertEquals(GymExecution.Status.FINISHED, finished.view?.observed()?.status())
        // UX26-013: the early finish is visible to Calendar as partially completed.
        assertEquals(setOf(finished.view!!.observed()!!.id()), GymPartialFinishes.ids(f.db))
        command(f) { f.model.startFree {} }
        command(f) { f.model.addExercise(squat) }
        val id = f.model.state.value.view!!.observed()!!.id()
        val slot = f.model.state.value.view!!.observed()!!.slots().single()
        // Preparation follows the open workout: wait for the result that includes Back Squat.
        val prepared = runBlocking {
            withTimeoutOrNull(20000) {
                f.model.state.first {
                    it.preparation?.workoutKey == id &&
                        it.preparation?.warmUpFor(slot.id())?.steps?.isNotEmpty() == true
                }
            }
        }
        val view = f.model.state.value.preparation
        assertNotNull(
            "Back Squat ramp-up never delivered for the open workout: key=${view?.workoutKey} " +
                view?.options?.plans?.entries?.joinToString { (k, v) -> "$k=${v.items.size}" },
            prepared,
        )
        assertTrue(prepared!!.preparation!!.activePlan()!!.items.isNotEmpty())
        // Stays delivered after further state updates (no cancel/discard loop).
        val later = command(f) { f.model.refresh() }
        assertEquals(id, later.preparation?.workoutKey)
    }

    /**
     * 0.31.1: a first result is a benchmark; a better later one is a new PB while still logging,
     * follows a correction and survives finishing.
     */
    @Test
    fun liveSetsAreRecognisedAsBenchmarksThenPbsAndFollowCorrections() = fixture { f ->
        val bench = ExerciseCatalog.exercises().first { it.id() == "bench-press" }
        fun recognised(expected: (List<StrengthAchievements.Recognition>) -> Boolean) {
            val found = runBlocking {
                withTimeoutOrNull(20000) { f.model.state.first { expected(it.recognised) } }
            }
            assertNotNull("Recognised: ${f.model.state.value.recognised}", found)
        }
        fun log(kg: String) {
            command(f) {
                f.model.updateForm { it.copy(kilograms = kg, repetitions = "5", effort = "8") }
            }
            command(f) { f.model.saveSet() }
        }
        command(f) { f.model.refresh() }
        command(f) { f.model.startFree {} }
        command(f) { f.model.addExercise(bench) }
        log("60")
        recognised { it.size == 1 && !it.single().improvement() }
        f.millis.addAndGet(600_000)
        command(f) { f.model.finish(early = true) }

        f.now = f.now.plusSeconds(86_400)
        command(f) { f.model.startFree {} }
        command(f) { f.model.addExercise(bench) }
        log("60")
        log("65")
        recognised {
            it.size == 1 && it.single().previous == 60.0 && it.single().point.value() == 65.0
        }
        val best = f.model.state.value.recognised.single().setId()
        command(f) { f.model.beginEditSet(best) }
        command(f) { f.model.updateForm { it.copy(kilograms = "55") } }
        command(f) { f.model.saveSet() }
        recognised { it.isEmpty() }
        log("70")
        recognised { it.singleOrNull()?.point?.value() == 70.0 }
        f.millis.addAndGet(600_000)
        command(f) { f.model.finish(early = true) }
        recognised { it.singleOrNull()?.improvement() == true }
    }

    /** 0.34: suggested, swapped, opened in the builder and started, with its blocks throughout. */
    private fun goal(now: org.racedaydreams.domain.time.Instant) =
        StrengthGoal(
            "goal",
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            StrengthGoalTarget.Performance("bench-press", 80.0, ExerciseConventions.Load.TOTAL, 8),
            StrengthGoal.Priority.PRIMARY,
            now,
            ZoneOffset.UTC,
        )

    /** 0.33 asked storage for more history than it allows, so a goal stopped every suggestion. */
    @Test
    fun anActiveGoalStillGetsASuggestion() = fixture { f ->
        SqliteStrengthGoals(f.db).save(goal(now), now)
        command(f) { f.model.refresh() }
        val made =
            command(f) {
                f.model.suggestions.generate(
                    GymNowWorkouts.Request(
                        45,
                        setOf("full gym"),
                        GymNowWorkouts.Focus.FULL_BODY,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    )
                )
            }
        assertNull(made.error)
        assertNotNull(made.generated)
    }

    @Test
    fun conditioningSuggestionKeepsItsBlocksUntilItIsDone() = fixture { f ->
        command(f) { f.model.refresh() }
        val made =
            command(f) {
                f.model.suggestions.generateConditioning(
                    ConditioningCoach.Request(
                        45,
                        setOf("dumbbells", "bench"),
                        GymProgramme.Experience.INTERMEDIATE,
                    )
                )
            }
        assertNotNull(made.error, made.generated)
        val before = made.generated!!.definition()
        val blocks = before.structure()!!.blocks
        assertTrue(made.generatedEstimateMinutes!! in 20..45)
        val slot = before.slots().first()
        val open = command(f) { f.model.suggestions.openGeneratedAlternatives(slot.id()) }
        val other = open.generatedSwap!!.choices.first().exercise()
        val swapped = command(f) { f.model.suggestions.replaceGenerated(slot.id(), other) }
        val after = swapped.generated!!.definition()
        assertEquals(other, after.slots().first().exercise())
        assertEquals(blocks, after.structure()!!.blocks)
        f.model.suggestions.editGenerated()
        assertEquals(blocks, f.model.state.value.builder.structure!!.blocks)
        val live = command(f) { f.model.suggestions.startGenerated {} }
        assertEquals(
            blocks.map { it.id },
            live.view!!.observed()!!.prescription()!!.structure()!!.blocks.map { it.id },
        )
    }

    @Test
    fun finishedGeneratedWorkoutDoesNotLeaveAnActionablePreview() = fixture { f ->
        command(f) { f.model.refresh() }
        val generated =
            command(f) {
                f.model.suggestions.generate(
                    GymNowWorkouts.Request(
                        30,
                        setOf("bodyweight", "dumbbells"),
                        GymNowWorkouts.Focus.FULL_BODY,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.BEGINNER,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                    )
                )
            }
        assertNotNull(generated.error, generated.generated)
        val live = command(f) { f.model.suggestions.startGenerated {} }
        // A workout finishes only with recorded evidence, so log one set on the first exercise.
        val observed = live.view!!.observed()!!
        val first = observed.slots().first { it.id() == observed.selectedSlotId() }.exercise()
        command(f) {
            f.model.updateForm {
                it.copy(
                    kilograms = if (first.measurement().usesLoad()) "10" else "",
                    repetitions = if (first.measurement().usesReps()) "10" else "",
                    seconds = if (first.measurement().usesDuration()) "30" else "",
                    effort = "7",
                )
            }
        }
        val logged = command(f) { f.model.saveSet() }
        assertNull(logged.error, logged.error)
        assertEquals(1, logged.view!!.observed()!!.actualSets().size)
        f.millis.addAndGet(300_000)
        val finished = command(f) { f.model.finish(early = true) }
        assertNull(finished.error, finished.error)
        assertEquals(GymExecution.Status.FINISHED, finished.view?.observed()?.status())
        // UX26-014: Done returns to Gym Now without a preview that would start a duplicate.
        assertNull(finished.generated)
        assertNull(finished.generatedEstimateMinutes)
    }

    @Test
    fun liveSetCorrectionEditsAndRemovesSavedSets() = fixture { f ->
        command(f) { f.model.refresh() }
        command(f) { f.model.startFree {} }
        command(f) {
            f.model.addExercise(ExerciseCatalog.exercises().first { it.id() == "bench-press" })
        }
        command(f) {
            f.model.updateForm { it.copy(kilograms = "60", repetitions = "8", effort = "7") }
        }
        command(f) { f.model.saveSet() }
        command(f) {
            f.model.updateForm { it.copy(kilograms = "62,5", repetitions = "6", effort = "8") }
        }
        val two = command(f) { f.model.saveSet() }
        val sets = two.view!!.observed()!!.actualSets()
        assertEquals(2, sets.size)
        command(f) { f.model.beginEditSet(sets[0].actual().id()) }
        assertEquals(sets[0].actual().id(), f.model.state.value.editingSetId)
        command(f) { f.model.updateForm { it.copy(kilograms = "65", repetitions = "8") } }
        val edited = command(f) { f.model.saveSet() }
        assertNull(edited.error, edited.error)
        assertNull(edited.editingSetId)
        val after = edited.view!!.observed()!!.actualSets()
        assertEquals(2, after.size)
        assertEquals(
            65.0,
            after.first { it.actual().id() == sets[0].actual().id() }.actual().kilograms(),
            0.001,
        )
        assertEquals(
            62.5,
            after.first { it.actual().id() == sets[1].actual().id() }.actual().kilograms(),
            0.001,
        )
        val removed = command(f) { f.model.removeSet(sets[1].actual().id()) }
        assertEquals(
            listOf(sets[0].actual().id()),
            removed.view!!.observed()!!.actualSets().map { it.actual().id() },
        )
        // The correction survives a reload from storage.
        assertEquals(
            1,
            f.gym.load(removed.view!!.observed()!!.id())!!.execution().actualSets().size,
        )
    }
}
