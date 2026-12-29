package org.racedaydreams.coach

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.gymExerciseContext
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.coach.theme.*
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.createAndroidSchemaFixture
import org.racedaydreams.domain.GoalMode
import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * 0.34: conditioning on the real screens with real storage and a clock the test moves. The workouts
 * are invented examples. Each step also saves a picture in the app's files for review.
 */
@RunWith(AndroidJUnit4::class)
class Conditioning034ScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 12, 21)
    private var start = today.atTime(18, 0).toInstant(ZoneOffset.UTC)
    private val millis = AtomicLong(0)
    private val ids = AtomicInteger()
    private val raw = SQLiteDatabase.create(null).also(::createAndroidSchemaFixture)
    private val db = AndroidSqlConnection { raw }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gym = SqliteGymExecutions(db, ::now, PortableLegacyStrengthFingerprint)

    private var page by mutableStateOf("hub")
    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)

    private fun now(): Instant = start.plusMillis(millis.get())

    private val model by lazy {
        SharedGymNowCoordinator(
            db,
            gym,
            SqliteGymAssociations(db, ::now),
            SqliteStrengthProgramming(db, ::now) { today },
            SqliteCoachingRepository(
                db,
                ::now,
                { "c-${ids.incrementAndGet()}" },
                PortableLegacyStrengthFingerprint,
            ),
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
            { GymExecution.Tick("process", millis.get(), now()) },
            { GymRestTimer.Clock("boot", millis.get()) },
            { _, _ -> },
            ::now,
            { ZoneOffset.UTC },
            { "id-${ids.incrementAndGet()}" },
        )
    }

    @After
    fun close() {
        compose.runOnIdle { scope.cancel() }
        compose.waitForIdle()
        raw.close()
    }

    private val state
        get() = model.state.value

    private fun settle() {
        compose.waitUntil(30_000) { !state.busy && !state.loading }
        compose.waitForIdle()
    }

    private fun act(action: () -> Unit) {
        compose.runOnIdle(action)
        settle()
        assertNull(state.error, state.error)
    }

    /** Moves the workout clock on and waits until the screen's own ticker has seen it. */
    private fun pass(seconds: Int) {
        val target = state.view!!.observed()!!.activeMillis() + seconds * 1000L
        millis.addAndGet(seconds * 1000L)
        compose.waitUntil(30_000) { state.view!!.observed()!!.activeMillis() >= target }
        compose.waitForIdle()
    }

    private fun install() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.STRENGTH) {
                        Surface(
                            Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            val seen by model.state.collectAsState()
                            when (page) {
                                "hub" ->
                                    SharedGymNowScreen(
                                        model,
                                        { page = "workout" },
                                        { page = "builder" },
                                        {},
                                        seen,
                                        today,
                                        ::shortDate,
                                        { shortDate(it.atZone(ZoneOffset.UTC).toLocalDate()) },
                                        { gymTargetDescription(it) },
                                        backHandler = { _, _ -> },
                                        exerciseThumbnail = { ExerciseLibraryThumbnail(it) },
                                    )
                                "builder" ->
                                    SharedGymWorkoutBuilderScreen(
                                        model,
                                        seen,
                                        { page = "workout" },
                                        { page = "hub" },
                                        ::gymExerciseContext,
                                        { gymTargetDescription(it) },
                                        ::decimal,
                                    )
                                "workout" ->
                                    SharedGymWorkoutScreen(
                                        model,
                                        seen,
                                        { page = "hub" },
                                        ::gymElapsed,
                                        { set, exercise -> gymActualDescription(set, exercise) },
                                        ::gymExerciseContext,
                                        { gymTargetDescription(it) },
                                        ::shortDate,
                                        { _, _ -> },
                                        exerciseThumbnail = { ExerciseLibraryThumbnail(it) },
                                    )
                            }
                        }
                    }
                }
            }
        }
        act { model.refresh() }
        // The app's own wrapper does this while the screen is on.
        compose.runOnIdle { model.setWorkoutVisible(true) }
    }

    private var folderName = "conditioning-0.34"

    private fun capture(
        name: String,
        take: () -> Bitmap = { compose.onRoot().captureToImage().asAndroidBitmap() },
    ) {
        compose.waitForIdle()
        val image = take()
        val folder = File(context.filesDir, folderName).apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** A dialog is its own window, so this is a picture of the whole screen. */
    private fun captureDialog(name: String) {
        compose.onNodeWithTag("round-dialog").assertIsDisplayed()
        capture(name) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        }
    }

    private fun text(value: String) = compose.onAllNodesWithText(value, substring = true).onFirst()

    private fun click(value: String) {
        compose.onAllNodesWithText(value).onFirst().performScrollTo().performClick()
        settle()
    }

    /** A machine is recorded by distance here, as a class often sets it. */
    private fun exercise(id: String): StrengthExercise {
        val found = ExerciseCatalog.definition(id)!!.exercise()
        return if (id != "ski-erg") found
        else
            ExerciseMeasurements.recordedBy(
                found,
                StrengthExercise.MeasurementProfile.DISTANCE,
            )
    }

    private fun put(id: String, block: Int, input: GymSlotInput) =
        act {
            val added =
            model.builder.builderPutSlot(
                null,
                exercise(id),
                input,
                state.builder.structure!!.blocks[block].id,
            )
        assertTrue("$id: ${state.error}", added)
        }

    private fun reps(count: Int, kg: String = "") =
        GymSlotInput(sets = "1", minimumReps = "$count", maximumReps = "$count", referenceKilograms = kg)

    /** Records one round with what the targets already say. */
    private fun round() {
        act { model.blocks.openRound() }
        act { model.blocks.saveRound() }
    }

    private fun startBlock() {
        val open = state.view!!.observed()!!
        val next =
            open.prescription()!!.structure()!!.blocks.first { block ->
                open.blocks().none { it.blockId == block.id }
            }
        act { model.blocks.startBlock(next.id) }
    }

    /** Three 10-minute blocks: a circuit with a ladder, a SkiErg station and trunk work. */
    private fun threeBlocks() {
        page = "builder"
        act { model.builder.newBuilder() }
        act { assertTrue(model.builder.builderPreset(SessionPlan.Preset.THREE_BY_TEN, 60 * 60)) }
        act { model.builder.builderTitle("Three-block class") }
        val exerciseSets =
            listOf(
                listOf(
                    "goblet-squat" to
                        GymSlotInput(sets = "1", ladder = "10x16, 8x20, 6x24"),
                    "push-up" to reps(10),
                    "dead-bug" to reps(8),
                ),
                listOf(
                    "ski-erg" to GymSlotInput(sets = "1", metres = "250"),
                    "kettlebell-swing" to reps(15, "16"),
                ),
                listOf("reverse-lunge-bodyweight" to reps(8), "plank" to GymSlotInput(sets = "1", seconds = "30")),
            )
        exerciseSets.forEachIndexed { index, stations ->
            for ((id, input) in stations) put(id, index, input)
        }
    }

    /** 0.35: a run, a station, and the split between them, with real storage and a restart. */
    @Test
    fun runsAndStationsAreDoneOneAtATime() {
        folderName = "hyrox-0.35"
        install()
        val made =
            HyroxSimulations.build(
                HyroxSimulations.Type.PART,
                HyroxSimulations.Setup(listOf(HyroxStation.SKI, HyroxStation.SLED_PUSH), 400, .5),
                60,
                HyroxSimulations.Situation(
                    today,
                    SeasonRace(
                        "race",
                        RaceGoal(
                            RaceDistance.HYROX,
                            "City HYROX",
                            today.plusWeeks(6),
                            GoalMode.FINISH,
                            null,
                        ),
                        RacePriority.A,
                        hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
                    ),
                ),
                GymNowWorkouts.capabilities(setOf("full gym")),
                emptySet(),
                "practice",
                now(),
            )
        act { model.suggestions.review(made.definition, { throw AssertionError(it) }) {} }
        page = "builder"
        compose.waitForIdle()
        capture("30-simulation-review")
        act { model.builder.startBuilder { page = "workout" } }
        val block =
            state.view!!.observed()!!.prescription()!!.structure()!!.blocks.single {
                it.purpose.hyrox
            }
        while (state.view!!.observed()!!.openBlock()?.blockId != block.id) startBlock()
        fun next() = BlockParts.next(block, state.view!!.observed()!!.openBlock()!!)!!
        act { model.blocks.startPart(next()) }
        pass(110)
        compose.onNodeWithTag("live-parts").performScrollTo()
        capture("31-live-run")
        compose.onNodeWithTag("live-part-done").performScrollTo().performClick()
        settle()
        assertEquals(1, state.view!!.observed()!!.openBlock()!!.segments.size)
        act { model.blocks.startPart(next()) }
        pass(125)
        compose.onNodeWithTag("live-parts").performScrollTo()
        capture("32-live-station")
        dark = true
        scale = 2f
        compose.onNodeWithTag("live-parts").performScrollTo()
        capture("33-live-large-dark")
        dark = false
        scale = 1f
        act { model.blocks.confirmPart(model.blocks.readyPart()!!) }
        act { model.blocks.endBlock(BlockOutcome.PARTIAL) }
        act { model.finish(early = true) }
        val stored = gym.recentActual(5).single().blocks().single { it.block.purpose.hyrox }
        assertEquals(BlockOutcome.PARTIAL, stored.outcome)
        assertEquals(2, stored.segments.count { it.setId != null })
        capture("34-summary")

        // Android's own backup screen: its reader must accept everything 0.35 stores.
        val workout = gym.recentActual(5).single()
        val race =
            SeasonRace(
                "race",
                RaceGoal(
                    RaceDistance.HYROX,
                    "City HYROX",
                    today.plusWeeks(6),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
            )
        runBlocking(Dispatchers.IO) {
            val preferences = org.racedaydreams.data.SqliteUserPreferencesRepository(context)
            preferences.clear()
            try {
                val season = SqliteSeason(AndroidSqlConnection.forApplication(context))
                val store = org.racedaydreams.data.CoachingStore(context)
                season.saveRace(race, today)
                store.saveStrength(workout)
                val backups =
                    org.racedaydreams.data.BackupManager(context)
                val file = java.io.ByteArrayOutputStream()
                backups.exportTo(file)
                assertEquals(
                    BackupEnvelopeJson.VERSION,
                    org.json.JSONObject(file.toString("UTF-8")).getInt("version"),
                )
                preferences.clear()
                assertTrue(season.season().races.isEmpty())
                backups.restoreFrom(file.toByteArray().inputStream())
                assertEquals(listOf(race), season.season().races)
                assertEquals(listOf(workout), store.strength())
            } finally {
                preferences.clear()
            }
        }
    }

    @Test
    fun aSessionIsPlannedByTimeAndItsStructureIsReused() {
        install()
        page = "builder"
        act { model.builder.newBuilder() }
        compose.onNodeWithTag("builder-plan-by-time").performScrollTo().performClick()
        settle()
        // Ready-made structures stay closed until they are wanted.
        assertEquals(
            0,
            compose
                .onAllNodesWithText(SessionPlan.Preset.THREE_BY_TEN.label)
                .fetchSemanticsNodes()
                .size,
        )
        compose.onNodeWithText("Ready-made structures").performScrollTo().performClick()
        compose.onNodeWithText(SessionPlan.Preset.THREE_BY_TEN.label).performScrollTo()
        capture("01-structures")
        threeBlocks()
        val planned = state.builder.structure!!
        assertEquals(3, planned.blocks.count { it.purpose != WorkoutBlock.Purpose.FINISHER })
        compose.onNodeWithTag("builder-budget").performScrollTo()
        capture("02-time")
        compose.onNodeWithTag("builder-block-1").performScrollTo()
        capture("03-blocks")
        text("Kettlebell Swing").performScrollTo()
        capture("06-filled-block")
        // One locked block keeps its time; the others share what is left.
        val locked = planned.blocks[0].copy(seconds = 720, locked = true)
        act { assertTrue(model.builder.builderChangeBlock(locked)) }
        act { assertTrue(model.builder.builderShareTime()) }
        assertEquals(720, state.builder.structure!!.blocks[0].seconds)
        act { model.builder.builderTimes(20 * 60, 300, 300) }
        text("over").assertExists()
        capture("04-over")
        act { model.builder.builderTimes(60 * 60, 300, 300) }
        // A finisher left empty is not part of the workout.
        state.builder.structure!!.blocks.filter { it.slotIds.isEmpty() }.forEach { empty ->
            act { model.builder.builderRemoveBlock(empty.id) }
        }
        act { model.builder.saveStructure("Gym class") }
        act { model.builder.saveBuilderFavourite() }
        assertEquals(1, state.favourites.size)
        page = "hub"
        click("Favourite workouts")
        text("Three-block class").performScrollTo()
        capture("07-saved")
        page = "builder"
        dark = true
        scale = 2f
        compose.onNodeWithTag("builder-budget").performScrollTo()
        capture("05-time-large-dark")
    }

    @Test
    fun aTimedCircuitKeepsWholeAndPartRoundsAndSummarisesOnce() {
        install()
        threeBlocks()
        state.builder.structure!!.blocks.filter { it.slotIds.isEmpty() }.forEach { empty ->
            act { model.builder.builderRemoveBlock(empty.id) }
        }
        act { model.builder.startBuilder { page = "workout" } }
        capture("10-ready")
        startBlock()
        pass(95)
        round()
        capture("11-circuit")
        act { model.blocks.openRound() }
        // The second rung of the ladder is offered for the second round.
        assertEquals("8", state.round!!.first().form.repetitions)
        captureDialog("12-ladder-round")
        // Before the time is up this block can only be stopped early.
        assertEquals(0, compose.onAllNodesWithTag("live-finish-block").fetchSemanticsNodes().size)
        act { model.blocks.saveRound() }
        pass(510)
        text("Time is up").assertExists()
        act { model.blocks.endBlock(BlockOutcome.COMPLETED) }
        startBlock()
        pass(120)
        act { model.blocks.openRound() }
        val ski = state.round!!.first()
        act {
            model.blocks.changeRound(
                ski.copy(
                    form =
                        ski.form.copy(
                            metres = "250",
                            measures = ski.form.measures.copy(time = "58", calories = "14"),
                        )
                )
            )
        }
        captureDialog("13-ski-erg")
        act { model.blocks.saveRound() }
        dark = true
        scale = 2f
        capture("14-large-dark")
        dark = false
        scale = 1f
        pass(100)
        act { model.blocks.endBlock(BlockOutcome.PARTIAL) }
        act { model.blocks.skipBlock(state.view!!.observed()!!.prescription()!!.structure()!!.blocks[2].id) }
        act { model.finish() }
        // Work was left out, so the app asks before it finishes.
        assertTrue(state.finishEarlyRequired)
        act { model.finish(early = true) }
        val session = gym.recentActual(5).single()
        assertEquals(
            listOf(BlockOutcome.COMPLETED, BlockOutcome.PARTIAL, BlockOutcome.SKIPPED),
            session.blocks().map { it.outcome },
        )
        assertEquals(2, session.blocks()[0].rounds)
        val effort =
            session.exercises().single { it.exercise().id() == "ski-erg" }.sets().single()
        assertEquals(250.0, effort.anyMetres()!!, 0.0)
        assertEquals(58L, effort.anySeconds())
        assertEquals(14, effort.measures()!!.calories)
        compose.onNodeWithText("Efforts").assertExists()
        compose.onNodeWithText("Working sets").assertDoesNotExist()
        compose.onNodeWithTag("block-results").performScrollTo()
        capture("15-summary")
        click("Where the time went")
        text("Pauses are not counted").performScrollTo()
        capture("16-time")
    }

    @Test
    fun emomAmrapAndSupersetsRunOnTheirOwnClocks() {
        install()
        page = "builder"
        act { model.builder.newBuilder() }
        act {
            model.builder.builderAddBlock(WorkoutBlock.Kind.SETS, WorkoutBlock.Purpose.STRENGTH)
        }
        act { model.builder.builderAddBlock(WorkoutBlock.Kind.EMOM, WorkoutBlock.Purpose.CONDITIONING) }
        act { model.builder.builderAddBlock(WorkoutBlock.Kind.AMRAP, WorkoutBlock.Purpose.CONDITIONING) }
        act { model.builder.builderTitle("Supersets, EMOM and AMRAP") }
        put("dumbbell-bench-press", 0, GymSlotInput(sets = "3", minimumReps = "8", maximumReps = "10"))
        put("dumbbell-row", 0, GymSlotInput(sets = "3", minimumReps = "8", maximumReps = "10"))
        act { assertTrue(model.builder.builderPair(state.builder.slots[0].id())) }
        put("kettlebell-swing", 1, reps(12, "16"))
        put("push-up", 1, reps(8))
        put("goblet-squat", 2, reps(10, "16"))
        put("dead-bug", 2, reps(8))
        act { model.builder.startBuilder { page = "workout" } }
        startBlock()
        capture("20-superset")
        act { model.updateForm { it.copy(kilograms = "20", repetitions = "10") } }
        act { model.saveSet() }
        capture("21-superset-next")
        assertEquals(1, state.view!!.observed()!!.actualSets().size)
        act { model.blocks.endBlock(BlockOutcome.PARTIAL) }
        startBlock()
        pass(75)
        text("Interval 2 of").assertExists()
        capture("22-emom")
        // Time passing credits nothing by itself.
        assertTrue(state.view!!.observed()!!.actualSets().size == 1)
        act { model.blocks.endBlock(BlockOutcome.PARTIAL) }
        startBlock()
        pass(200)
        round()
        round()
        capture("23-amrap")
        pass(500)
        act { model.blocks.endBlock(BlockOutcome.COMPLETED, "4") }
        act { model.finish(early = true) }
        val amrap = gym.recentActual(5).single().blocks().last()
        assertEquals(2, amrap.rounds)
    }

    @Test
    fun gymNowSuggestsConditioningOnlyWhenItIsChosen() {
        install()
        click("Generate a workout")
        assertEquals(0, compose.onAllNodesWithText("Blocks and finisher").fetchSemanticsNodes().size)
        click("Conditioning")
        capture("30-choices")
        click("60 min")
        click("Full gym")
        click("Intermediate")
        capture("31-choices")
        compose.onNodeWithText("Review suggested workout").performScrollTo().performClick()
        compose.waitUntil(30_000) { (state.generated != null || state.error != null) && !state.busy }
        assertNull(state.error, state.error)
        val structure = state.generated!!.definition().structure()!!
        assertEquals(3, structure.blocks.size)
        assertTrue(state.generatedEstimateMinutes!! <= 60)
        capture("32-suggestion")
        text("Block 2").performScrollTo()
        capture("33-suggestion")
        dark = true
        scale = 2f
        capture("34-suggestion-large-dark")
        dark = false
        scale = 1f
        click("Change in the builder")
        assertEquals(structure.blocks, state.builder.structure!!.blocks)
        capture("35-builder")
    }

    /** 0.34.1: a self-paced session made by Gym Now, with rounds confirmed by one tap. */
    @Test
    fun gymNowMakesTimedBlocksAndARoundTakesOneTap() {
        install()
        click("Generate a workout")
        click("Conditioning")
        click("45 min")
        click("Dumbbells")
        click("Intermediate")
        click("Blocks and finisher")
        click(SessionPlan.Preset.FIVE_BY_FIVE.label)
        text("at a pace you can keep").performScrollTo()
        capture("50-timed-choice")
        compose.onNodeWithText("Review suggested workout").performScrollTo().performClick()
        compose.waitUntil(30_000) { (state.generated != null || state.error != null) && !state.busy }
        assertNull(state.error, state.error)
        val blocks = state.generated!!.definition().structure()!!.blocks
        assertEquals(List(5) { 300 }, blocks.take(5).map { it.seconds })
        assertTrue(blocks.take(5).all { it.kind == WorkoutBlock.Kind.TIMED })
        text("Block 2").performScrollTo()
        capture("51-timed-suggestion")
        act { model.suggestions.startGenerated { page = "workout" } }
        startBlock()
        pass(60)
        // The first weight is the athlete's own; after that a round is one tap.
        if (model.blocks.readyRound() == null) {
            act { model.blocks.openRound() }
            for (row in state.round!!) if (
                row.exercise.measurement().usesLoad() && row.form.kilograms.isBlank()
            )
                act { model.blocks.changeRound(row.copy(form = row.form.copy(kilograms = "12"))) }
            act { model.blocks.saveRound() }
        } else compose.onNodeWithTag("live-confirm-round").performScrollTo().performClick()
        settle()
        pass(60)
        compose.onNodeWithTag("live-confirm-round").performScrollTo()
        capture("52-one-tap")
        val before = state.view!!.observed()!!.actualSets().size
        compose.onNodeWithTag("live-confirm-round").performClick()
        settle()
        val open = state.view!!.observed()!!
        assertEquals(2, open.openBlock()!!.rounds)
        assertEquals(before * 2, open.actualSets().size)
        dark = true
        scale = 2f
        capture("53-large-dark")
        dark = false
        scale = 1f
        pass(200)
        compose.onNodeWithTag("live-part-round").performScrollTo()
        capture("54-time-up")
        act { model.blocks.endBlock(BlockOutcome.COMPLETED, "6") }
        val done = state.view!!.observed()!!.blocks().first()
        assertEquals(BlockOutcome.COMPLETED, done.outcome)
        assertEquals(6, done.partialRepetitions)
    }

    // ---- Progress ----

    private fun benchmark(day: Long, rounds: Int, skiSeconds: Long): StrengthSession {
        val squat = ExerciseCatalog.definition("goblet-squat")!!.exercise()
        val push = ExerciseCatalog.definition("push-up")!!.exercise()
        val ski = exercise("ski-erg")
        val stations =
            listOf(squat, push).mapIndexed { index, exercise ->
                GymWorkoutDefinition.Slot(
                    "s$index",
                    exercise,
                    GymWorkoutDefinition.Target(1, 10, 10, null, null, null, null, null),
                    null,
                )
            }
        val block =
            WorkoutBlock(
                "amrap",
                "Twelve-minute AMRAP",
                WorkoutBlock.Kind.AMRAP,
                WorkoutBlock.Purpose.CONDITIONING,
                stations.map { it.id() },
                seconds = 720,
            )
        fun set(id: String, reps: Int, kg: Double, seconds: Long? = null, metres: Double? = null) =
            StrengthSession.SetEntry("$day-$id", reps, kg, null, false, null, metres, null)
                .let { if (seconds == null) it else it.withMeasures(SetMeasures(seconds = seconds)) }
        val squats = (1..rounds).map { set("squat-$it", 10, 16.0) }
        val pushes = (1..rounds).map { set("push-$it", 10, 0.0) }
        return StrengthSession(
            "conditioning-$day",
            LocalDate.now().minusDays(day).atTime(18, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC,
            java.time.Duration.ofMinutes(35),
            6.0,
            null,
            listOf(
                StrengthSession.ExerciseSets(squat, squats),
                StrengthSession.ExerciseSets(push, pushes),
                StrengthSession.ExerciseSets(ski, listOf(set("ski", 0, 0.0, skiSeconds, 500.0))),
            ),
            listOf(
                BlockRecord(
                    block,
                    stations,
                    BlockOutcome.COMPLETED,
                    720.0,
                    rounds,
                    setIds = (squats + pushes).map { it.id()!! },
                )
            ),
        )
    }

    @Test
    fun progressShowsConditioningAndItsBests() {
        val sessions =
            listOf(benchmark(1, 9, 112), benchmark(6, 8, 116), benchmark(12, 8, 119), benchmark(18, 7, 124))
        var shown by mutableStateOf(CoachUiState(loading = false, strengthSessions = sessions))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.PROGRESS) {
                        Surface(
                            Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            SharedProgressDashboard(
                                shown,
                                androidHomePresentation(shown),
                                { it.atZone(ZoneOffset.UTC).toLocalDate() },
                                ProgressLink.entries.toList(),
                                {},
                                Instant.now(),
                                {},
                                climbing = emptyList(),
                                openBouldering = {},
                            ) {}
                        }
                    }
                }
            }
        }
        compose.waitUntil(30_000) {
            compose.onAllNodesWithText("Conditioning").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("Conditioning").onFirst().performScrollTo().performClick()
        compose.waitUntil(30_000) {
            compose.onAllNodesWithText("Conditioning time", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("4 weeks").performClick()
        compose.waitUntil(30_000) {
            compose.onAllNodesWithText("4 workouts", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("40-progress")
        text("Twelve-minute AMRAP").performScrollTo()
        capture("41-benchmark")
        dark = true
        scale = 2f
        capture("42-large-dark")
        // The tab is offered only to people who have done some conditioning.
        dark = false
        scale = 1f
        shown = CoachUiState(loading = false)
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithText("Conditioning").fetchSemanticsNodes().size)
    }
}
