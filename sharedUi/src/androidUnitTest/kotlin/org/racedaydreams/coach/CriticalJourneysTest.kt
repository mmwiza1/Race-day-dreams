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
import org.racedaydreams.domain.GoalMode
import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.SeasonRace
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

    private fun planner(app: App): SharedStrengthGenerationCoordinator {
        val retained = arrayOfNulls<String>(1)
        return SharedStrengthGenerationCoordinator(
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
    }

    private fun settle(
        model: SharedStrengthGenerationCoordinator,
        action: SharedStrengthGenerationCoordinator.() -> Unit,
    ): StrengthGenerationState {
        model.action()
        runBlocking {
            withTimeout(20_000) {
                while (model.state.value.busy || model.state.value.loading) delay(5)
            }
        }
        assertNull(model.state.value.error, model.state.value.error)
        return model.state.value
    }

    private fun plan(
        model: SharedStrengthGenerationCoordinator,
        weeks: Int,
        days: Set<DayOfWeek>,
        template: String?,
        equipment: Set<ExerciseMetadata.Equipment> = ExerciseMetadata.Equipment.entries.toSet(),
    ) =
        settle(model) {
            generate(
                "Journey",
                today(),
                weeks,
                StrengthProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Experience.INTERMEDIATE,
                    days,
                    days.size,
                    45,
                    equipment,
                ),
                template,
                false,
                {},
            )
        }

    /**
     * 0.35: a race, a plan for it, one workout of runs and stations, and the plan updated from the
     * result: all through real storage, with nothing done twice and nothing lost.
     */
    @Test
    fun aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate() {
        val app = App()
        val race =
            SeasonRace(
                "race",
                RaceGoal(
                    RaceDistance.HYROX,
                    "City race",
                    today().plusWeeks(6),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
            )
        SqliteSeason(app.db).saveRace(race, today())
        val model = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        // The programme never mentions a sled; the race says there is one.
        plan(
            model,
            7,
            days,
            null,
            ExerciseMetadata.Equipment.entries.filter { it.name != "SLED" }.toSet(),
        )
        val plain = model.state.value.draft!!.programme()
        settle(model) { addHyrox() }
        val draft = model.state.value.draft!!
        assertEquals(draft, app.drafts.get(draft.id()))
        val ours = draft.programme().workouts().filter { it.definition().isHyrox }
        assertTrue(ours.size >= 6)
        assertEquals(
            plain.workouts().filter { row -> ours.none { it.id() == row.id() } },
            draft.programme().workouts().filter { !it.definition().isHyrox },
        )
        settle(model) { activate(draft, "accept", {}) }

        val mixed =
            ours.first {
                it.definition().structure()!!.blocks.single().purpose ==
                    WorkoutBlock.Purpose.RUN_AND_STATIONS
            }
        seconds = 86400L * (mixed.date().toEpochDay() - today().toEpochDay())
        app.act { app.model.refresh() }
        app.act { app.model.startPlanned(mixed.id()) {} }
        val block = app.execution.prescription()!!.structure()!!.blocks.single()
        app.open(block)
        repeat(block.rounds!!) {
            seconds += 400
            app.round()
        }
        app.act { app.model.endBlock(BlockOutcome.COMPLETED) }
        app.act { app.model.finish() }
        assertFalse(app.state.finishEarlyRequired)

        val stored = app.gym.recentActual(5).single()
        assertEquals(WorkoutBlock.Purpose.RUN_AND_STATIONS, stored.blocks().single().block.purpose)
        val runs = stored.exercises().single { RunSegment.matches(it.exercise().id()) }
        assertEquals(block.rounds!!, runs.sets().size)
        assertTrue(runs.sets().all { it.distanceMetres() == 400.0 })
        // Running inside a workout is never strength work.
        assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(runs.exercise().id()))
        assertTrue(HyroxAssessment.efforts(listOf(stored)).isNotEmpty())

        // The plan is updated from this result only when asked, and the finished day stays.
        val accepted = app.programmes.currentReference()
        settle(model) { prepareFuture({}) }
        assertEquals(accepted, app.programmes.currentReference())
        settle(model) { addHyrox() }
        val update = model.state.value.draft!!
        assertEquals(mixed, update.programme().workouts().first { it.id() == mixed.id() })
        settle(model) { activate(update, "update", {}) }
        assertEquals(2, app.programmes.currentReference()!!.revision())

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(listOf(stored), restored.gym.recentActual(5))
        assertEquals(race, SqliteSeason(restored.db).season().races.single())
        assertEquals(update.programme(), restored.programmes.programme(update.programme().id(), 2))
    }

    /** 0.35: a programme with conditioning can be accepted, not only previewed. */
    @Test
    fun aProgrammeWithConditioningCanBeActivated() {
        val app = App()
        val model = planner(app)
        plan(model, 4, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), null)
        settle(model) { addConditioning(ConditioningCoach.Objective.GENERAL) }
        val draft = model.state.value.draft!!
        settle(model) { activate(draft, "accept", {}) }
        assertEquals(
            draft.programme(),
            app.programmes.programme(draft.programme().id(), draft.programme().revision()),
        )
        // Easing one day after a check-in keeps the rest of that workout, and can be accepted too.
        val block =
            draft.programme().workouts().first { row ->
                row.definition().structure() != null &&
                    row.definition().slots().any { it.target()!!.sets() > 1 }
            }
        val eased =
            org.racedaydreams.domain.recovery.RecoveryProgrammeProposal.fewerSets(
                    draft.programme(),
                    block.id(),
                    today(),
                    now(),
                    emptySet(),
                )
                .proposed()
                .workouts()
                .first { it.id() == block.id() }
        assertEquals(
            block.definition().structure()!!.blocks.map { it.id to it.slotIds },
            eased.definition().structure()!!.blocks.map { it.id to it.slotIds },
        )
        assertTrue(StrengthWorkoutBudget.isCurrent(eased))
    }

    @Test
    fun anActiveGoalWithALongHistoryStillGetsAProgramme() {
        val app = App()
        app.activeGoal()
        // More than one page of history, so the real limit on recent workouts is reached.
        repeat(120) { app.gym.saveActual(bench(it)) }
        val model = planner(app)
        plan(model, 4, setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY), "full-body-2")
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
