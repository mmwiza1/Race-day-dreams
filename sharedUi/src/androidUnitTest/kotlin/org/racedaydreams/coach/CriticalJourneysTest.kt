package org.racedaydreams.coach

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.storage.*

/**
 * The journeys that must work from end to end, with the storage the app ships: the real schema, the
 * real repositories and their real limits. Only the clock and the ids are replaced. 0.33 failed
 * here because a stand-in repository accepted what the real one refuses.
 */
class CriticalJourneysTest {
    private val start = Instant.parse("2027-03-01T09:00:00Z")
    private val ids = AtomicInteger()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var seconds = 0L

    private fun now(): Instant = start.plusSeconds(seconds)

    private fun today(): LocalDate = now().atZone(ZoneOffset.UTC).toLocalDate()

    private fun id() = "id-${ids.incrementAndGet()}"

    @AfterTest fun close() = scope.cancel()

    private inner class App(val db: SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")) {
        init {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(start.toString(), "journeys")
            }
        }

        val gym = SqliteGymExecutions(db, ::now, PortableLegacyStrengthFingerprint)
        val programmes = SqliteStrengthProgramming(db, ::now) { today() }
        val drafts = SqliteConcreteStrengthProgrammes(db, ::now) { today() }
        val coaching = SqliteCoachingRepository(db, ::now, ::id, PortableLegacyStrengthFingerprint)
        val goals = SqliteStrengthGoals(db)
        val model =
            SharedGymNowCoordinator(
                db,
                gym,
                SqliteGymAssociations(db, ::now),
                programmes,
                coaching,
                { null },
                { _, _ -> null },
                gym::favourites,
                gym::recentActual,
                gym::finishedActualIds,
                object : GymNowRetainedState {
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
                },
                scope,
                { GymExecution.Tick("process", seconds * 1000, now()) },
                { GymRestTimer.Clock("boot", seconds * 1000) },
                { _, _ -> },
                ::now,
                { ZoneOffset.UTC },
                ::id,
                Dispatchers.Unconfined,
            )
        val lifecycle =
            SqliteDataLifecycle(
                db,
                java.nio.file.Files.createTempDirectory("journeys").toString(),
                ::id,
                ::id,
            )
        val state
            get() = model.state.value

        fun act(action: () -> Unit) {
            action()
            runBlocking { withTimeout(20_000) { while (state.busy || state.loading) delay(5) } }
            assertNull(state.error, state.error)
        }

        fun activeGoal() =
            goals.save(
                StrengthGoal(
                    "goal",
                    StrengthGoalKind.LOAD_AND_REPETITIONS,
                    StrengthGoalTarget.Performance(
                        "bench-press",
                        80.0,
                        ExerciseConventions.Load.TOTAL,
                        8,
                    ),
                    StrengthGoal.Priority.PRIMARY,
                    now(),
                    ZoneOffset.UTC,
                ),
                now(),
            )

        fun suggest(pattern: SessionPlan.Preset?, minutes: Int = 45) {
            act {
                model.generateConditioning(
                    ConditioningCoach.Request(
                        minutes,
                        setOf("dumbbells", "bench"),
                        GymProgramme.Experience.INTERMEDIATE,
                        pattern = pattern,
                    )
                )
            }
            assertNotNull(state.generated)
        }

        val execution
            get() = state.view!!.observed()!!

        /**
         * Weights are the athlete's to choose, so a first round is typed and later ones confirmed.
         */
        fun round() {
            val ready = model.readyRound()
            if (ready != null) return act { model.confirmRound(ready) }
            act { model.openRound() }
            for (row in state.round!!) if (
                row.exercise.measurement().usesLoad() && row.form.kilograms.isBlank()
            )
                act { model.changeRound(row.copy(form = row.form.copy(kilograms = "12"))) }
            act { model.saveRound() }
        }

        fun open(block: WorkoutBlock) = act { model.startBlock(block.id) }
    }

    @Test
    fun anActiveGoalWithALongHistoryStillGetsAProgramme() {
        val app = App()
        app.activeGoal()
        // More than one page of history, so the real limit on recent workouts is reached.
        repeat(120) { app.gym.saveActual(bench(it)) }
        val retained = arrayOfNulls<String>(1)
        val model =
            SharedStrengthGenerationCoordinator(
                app.db,
                app.drafts,
                app.programmes,
                app.coaching,
                app.gym,
                app.gym::recentActual,
                scope,
                { retained[0] },
                { retained[0] = it },
                ::now,
                ::today,
                ::id,
                Dispatchers.Unconfined,
            )
        model.generate(
            "With a goal",
            today(),
            4,
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
                2,
                45,
                ExerciseMetadata.Equipment.entries.toSet(),
            ),
            "full-body-2",
            false,
            {},
        )
        runBlocking {
            withTimeout(20_000) {
                while (model.state.value.busy || model.state.value.loading) delay(5)
            }
        }
        assertNull(model.state.value.error, model.state.value.error)
        val draft = model.state.value.draft!!
        assertEquals(draft, app.drafts.get(draft.id()))
        assertTrue(
            draft.programme().workouts().any { workout ->
                workout.definition().slots().any { it.exercise().id() == "bench-press" }
            }
        )
    }

    @Test
    fun anActiveGoalWithALongHistoryStillGetsGymNowSuggestions() {
        val app = App()
        app.activeGoal()
        repeat(120) { app.gym.saveActual(bench(it)) }
        app.act { app.model.refresh() }
        app.act {
            app.model.generate(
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
        assertNotNull(app.state.generated)
        for (pattern in
            listOf(null) + SessionPlan.Preset.entries.filter { it.minutes.isNotEmpty() }) app
            .suggest(pattern)
    }

    /** Suggested, done, stopped, stored, reopened, corrected, backed up and restored. */
    @Test
    fun aTimedWorkoutLivesFromSuggestionToRestoredBackup() {
        val app = App()
        app.act { app.model.refresh() }
        app.suggest(SessionPlan.Preset.THREE_BY_TEN)
        val planned = app.state.generated!!.definition().structure()!!
        assertEquals(
            listOf(600, 600, 600),
            planned.blocks
                .filter { it.kind == WorkoutBlock.Kind.TIMED && it.seconds!! >= 600 }
                .map { it.seconds },
        )
        app.act { app.model.startGenerated(true) {} }

        // Whole rounds, one counted only, and part of a round when the time is up.
        app.open(planned.blocks[0])
        repeat(3) {
            seconds += 150
            app.round()
        }
        val recorded = app.execution.actualSets().size
        app.act { app.model.countRound(1) }
        assertEquals(recorded, app.execution.actualSets().size, "A counted round invents no result")
        seconds += 150
        app.act { app.model.endBlock(BlockOutcome.COMPLETED, "7") }
        // A real gap between blocks, and a pause that is not part of the workout.
        seconds += 40
        app.act { app.model.pause() }
        seconds += 300
        app.act { app.model.resume() }

        // Ended after four of its ten minutes, whatever button was pressed.
        app.open(planned.blocks[1])
        seconds += 240
        app.round()
        app.act { app.model.endBlock(BlockOutcome.COMPLETED) }
        app.act { app.model.finish() }
        assertTrue(app.state.finishEarlyRequired)
        app.act { app.model.finish(early = true) }

        val stored = app.gym.recentActual(5).single()
        val (first, second) = stored.blocks()
        assertEquals(BlockOutcome.COMPLETED, first.outcome)
        assertEquals(4, first.rounds)
        assertEquals(7, first.partialRepetitions)
        assertEquals(600.0, first.elapsedSeconds!!, 1.0)
        assertEquals(BlockOutcome.PARTIAL, second.outcome)
        assertEquals(240.0, second.elapsedSeconds!!, 1.0)

        // Elapsed, blocks and the gap add up; the pause is nowhere; nothing is called active.
        val time = ConditioningAnalytics.timeUse(stored)!!
        assertEquals(880.0, time.workout, 1.0)
        assertEquals(840.0, time.inBlocks, 1.0)
        assertEquals(40.0, time.outside, 1.0)
        val timedEfforts =
            stored.exercises().sumOf { group ->
                group.sets().sumOf { (it.durationSeconds() ?: it.measures()?.seconds ?: 0L) }
            }
        assertEquals(timedEfforts.toDouble().takeIf { it > 0 }, time.measured)
        assertTrue(WorkoutBlockText.timeUse(time).size == 4)
        // Conditioning never raises the count of strength sets.
        assertEquals(
            0,
            ConditioningAnalytics.strengthOnly(listOf(stored)).sumOf { session ->
                session.exercises().sumOf { it.sets().size }
            },
        )

        // Reopened and corrected, as the history form does it.
        val form =
            HistoricalStrengthForm(
                stored,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        val record = form.reconciledBlocks()[0]
        assertNull(
            form.saveBlock(
                record.block.id,
                HistoricalBlocks.entry(record, form.groups).copy(rounds = "5", partial = "2"),
            )
        )
        app.coaching.saveStrength(form.finish(stored.id(), now(), LocalZone.SYSTEM))
        val corrected = app.gym.recentActual(5).single()
        assertEquals(5, corrected.blocks()[0].rounds)
        assertEquals(2, corrected.blocks()[0].partialRepetitions)
        assertEquals(stored.blocks().map { it.block }, corrected.blocks().map { it.block })
        assertEquals(second, corrected.blocks()[1])

        // Repeated later: the same blocks and targets, and nothing recorded yet.
        seconds += 86400
        app.act { app.model.refresh() }
        app.act { app.model.repeatPrevious(corrected.id()) {} }
        assertEquals(planned.blocks, app.execution.prescription()!!.structure()!!.blocks)
        assertTrue(app.execution.actualSets().isEmpty())

        // Through a real backup into a new installation, with the workout still open.
        app.activeGoal()
        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(app.gym.recentActual(5), restored.gym.recentActual(5))
        assertEquals(app.goals.goals(), restored.goals.goals())
    }

    @Test
    fun aTemplateIsReusedAndABetterResultIsRecognised() {
        val app = App()
        app.act { app.model.refresh() }
        app.act { app.model.newBuilder() }
        app.act {
            app.model.builderAddBlock(WorkoutBlock.Kind.AMRAP, WorkoutBlock.Purpose.CONDITIONING)
        }
        app.act { app.model.builderTitle("Benchmark") }
        val block = app.state.builder.structure!!.blocks.single()
        for (exercise in listOf("push-up", "bodyweight-squat")) app.act {
            assertTrue(
                app.model.builderPutSlot(
                    null,
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    GymSlotInput(sets = "1", minimumReps = "10", maximumReps = "10"),
                    block.id,
                )
            )
        }
        app.act { app.model.saveStructure("Benchmark structure") }
        app.act { app.model.saveBuilderFavourite() }
        val saved = app.gym.favourites(10, 0).single()

        fun attempt(rounds: Int, part: String?, whole: Boolean = true) {
            seconds += 3 * 86400
            app.act { app.model.refresh() }
            app.act { app.model.startFavourite(saved) {} }
            val open = app.execution.prescription()!!.structure()!!.blocks.single()
            app.open(open)
            repeat(rounds) {
                seconds += 30
                assertNotNull(app.model.readyRound(), "Bodyweight rounds need no typing")
                app.round()
            }
            seconds += if (whole) open.seconds!! - rounds * 30L else 10
            app.act { app.model.endBlock(BlockOutcome.COMPLETED, part.orEmpty()) }
            app.act { app.model.finish(early = !whole) }
        }
        attempt(4, "5")
        attempt(4, "12")
        // More rounds in a block that was cut short are not a comparable result.
        attempt(6, null, whole = false)
        val benchmark = ConditioningAnalytics.benchmarks(app.gym.recentActual(100)).single()
        assertEquals(3, benchmark.attempts.size)
        assertEquals(listOf(false, true, false), benchmark.attempts.map { it.improvement })
        assertNull(benchmark.attempts.last().value)
        assertEquals(12, benchmark.best!!.record.partialRepetitions)

        app.act { app.model.newBuilder() }
        app.act { app.model.builderTemplate(app.state.structures.single()) }
        val again = app.state.builder.structure!!.blocks.single()
        assertEquals(block.kind to block.seconds, again.kind to again.seconds)
        assertTrue(again.slotIds.isEmpty())
    }

    private fun bench(day: Int): StrengthSession =
        StrengthSession(
            "bench-$day",
            start.minusSeconds((day + 1) * 86400L),
            ZoneOffset.UTC,
            Duration.ofMinutes(30),
            7.0,
            null,
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition("bench-press")!!.exercise(),
                    (1..3).map {
                        StrengthSession.SetEntry("$day-$it", 8, 60.0, null, false, null, null, null)
                    },
                )
            ),
        )
}
