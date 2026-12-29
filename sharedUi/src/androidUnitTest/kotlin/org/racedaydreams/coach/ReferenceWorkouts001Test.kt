package org.racedaydreams.coach

import java.io.File
import java.time.*
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.WorkoutBlock.Kind
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.storage.*

/**
 * Assurance campaign 001 only: the six real gym sessions of docs/assurance/REFERENCE_WORKOUTS.md,
 * each made with the app's own builder, done, stopped, stored, corrected, repeated and restored
 * through real storage. Weights and rounds are invented test input, never the owner's results.
 * CAMPAIGN_OUT writes what the app could not hold.
 */
class ReferenceWorkouts001Test {
    private val start = Instant.parse("2026-12-01T09:00:00Z")
    private val ids = AtomicInteger()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var seconds = 0L
    private var process = "process"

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
                { GymExecution.Tick(process, seconds * 1000, now()) },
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

        val execution
            get() = state.view!!.observed()!!

        /**
         * Weights are the athlete's to choose, so a first round is typed and later ones confirmed.
         */
        fun round() {
            val ready = model.blocks.readyRound()
            if (ready != null) return act { model.blocks.confirmRound(ready) }
            act { model.blocks.openRound() }
            for (row in state.round!!) if (
                row.exercise.measurement().usesLoad() && row.form.kilograms.isBlank()
            )
                act { model.blocks.changeRound(row.copy(form = row.form.copy(kilograms = "12"))) }
            act { model.blocks.saveRound() }
        }

        fun open(block: WorkoutBlock) = act { model.blocks.startBlock(block.id) }
    }

    /** One line of a board: the nearest exercise, its amount, and what the app cannot say. */
    private class Line(
        val id: String,
        val amount: String,
        val lost: String = "",
        val near: String = "",
        val profile: MeasurementProfile? = null,
    )

    private class Part(
        val title: String,
        val seconds: Int,
        val lines: List<Line>,
        val kind: Kind = Kind.TIMED,
        val work: Int? = null,
        val rounds: Int? = null,
        val optional: Boolean = false,
    )

    private class Session(val name: String, val total: Int, vararg val parts: Part)

    private val sessions =
        listOf(
            Session(
                "R3 5 December",
                30 * 60,
                Part(
                    "Block 1",
                    420,
                    listOf(
                        Line("incline-dumbbell-press", "10, 8, 6, 4"),
                        Line("rear-delt-fly", "12-14"),
                    ),
                ),
                Part(
                    "Block 2",
                    420,
                    listOf(
                        Line("slider-lateral-lunge", "6-8", near = "alias Adductor Slider"),
                        Line("clamshell", "12"),
                        Line("seated-rope-pull", "", "20 without a unit; optional exercise"),
                    ),
                ),
                Part(
                    "Block 3",
                    420,
                    listOf(Line("zottman-curl", "8-10"), Line("split-squat", "8-10")),
                ),
                Part(
                    "Block 4",
                    420,
                    listOf(
                        Line(
                            "kettlebell-tandem-around-the-body-pass",
                            "10",
                            near = "alias Tightrope Rotation",
                        ),
                        Line("tall-kneeling-overhead-press", "8-10"),
                    ),
                ),
                Part(
                    "Trial by Fire",
                    120,
                    listOf(
                        Line("single-leg-wall-sit", "60s", "choose one of four"),
                        Line("plank", "", "choose one of four"),
                        Line(
                            "anchored-band-flutter-kick",
                            "60s",
                            "flutter then hold; band set-up not known",
                        ),
                        Line("plate-squat-to-press", "", "minutes, not repetitions; two weights"),
                    ),
                    optional = true,
                ),
            ),
            Session(
                "R4 11 December",
                5 * 330 + 60,
                Part(
                    "Block 1",
                    330,
                    listOf(
                        Line("double-elevated-single-leg-hip-thrust", "10-12"),
                        Line("air-bike", "", "6-8 without a unit"),
                    ),
                ),
                Part(
                    "Block 2",
                    330,
                    listOf(
                        Line("medicine-ball-dead-bug", "16-20", "total or each side"),
                        Line(
                            "incline-dumbbell-press",
                            "3, 8",
                            "warm-up set; retest of the most weight for 8",
                        ),
                    ),
                ),
                Part(
                    "Block 3",
                    330,
                    listOf(Line("face-pull", "10-12"), Line("kettlebell-swing", "10-12")),
                ),
                Part(
                    "Block 4",
                    330,
                    listOf(Line("trap-bar-deadlift", "5-7"), Line("thruster", "10-12")),
                ),
                Part(
                    "Block 5",
                    330,
                    listOf(
                        Line("dumbbell-row", "6-8"),
                        Line("seated-rope-pull", "", "20 without a unit"),
                    ),
                ),
                Part(
                    "Finisher",
                    60,
                    listOf(
                        Line("overhead-march", "", "one or the other"),
                        Line("jumping-lunge-jump-squat-combination", "", "one or the other"),
                    ),
                    optional = true,
                ),
            ),
            Session(
                "R5 21 December",
                3 * 540 + 180 + 120,
                Part(
                    "Block 1",
                    540,
                    listOf(
                        Line("bench-bird-dog-row", "8", near = "on a bench"),
                        Line("kettlebell-sumo-deadlift", "8"),
                        Line("plate-weighted-dead-bug", "20", "total or each side"),
                    ),
                ),
                Part(
                    "Block 2",
                    540,
                    listOf(
                        Line("banded-pause-squat", "10"),
                        Line("standing-dumbbell-arnold-press", "10"),
                        Line("dumbbell-curl", "10"),
                    ),
                ),
                Part(
                    "Block 3",
                    540,
                    listOf(
                        Line("single-arm-dumbbell-bench-press", "8"),
                        Line("reverse-lunge", "8", "16 alternating becomes 8 each side"),
                        Line("ski-erg", "100m", profile = MeasurementProfile.DISTANCE),
                    ),
                ),
                Part(
                    "Core",
                    180,
                    listOf(
                        Line("dynamic-plank-leg-raise", "10"),
                        Line("side-v-up", "10"),
                        Line("bicycle-crunch", "10"),
                    ),
                ),
                Part(
                    "Finisher",
                    120,
                    listOf(Line("kettlebell-swing", ""), Line("medicine-ball-slam", "")),
                    Kind.EMOM,
                    30,
                    4,
                ),
            ),
            Session(
                "R1 23 December",
                31 * 60,
                Part(
                    "Block 1",
                    840,
                    listOf(
                        Line("back-squat", "10, 8, 6, 8, 10"),
                        Line("single-arm-kettlebell-gorilla-row", "8"),
                        Line("medicine-ball-slam", "10"),
                    ),
                ),
                Part(
                    "Block 2",
                    420,
                    listOf(
                        Line("stationary-split-squat", "8"),
                        Line("single-arm-dumbbell-bench-press", "8"),
                        Line("kettlebell-swing", "10"),
                    ),
                ),
                Part(
                    "Block 3",
                    420,
                    listOf(Line("single-leg-glute-bridge", "10"), Line("arnold-press", "8")),
                ),
                Part(
                    "Finisher",
                    180,
                    listOf("plank-shoulder-tap", "jumping-jack", "v-up").map {
                        Line(it, "2, 4, 6, 8, 6, 4, 2")
                    },
                ),
            ),
            Session(
                "R2 28 December",
                3 * 540 + 270,
                Part(
                    "Block 1",
                    540,
                    listOf(
                        Line(
                            "dumbbell-row",
                            "6-8",
                            near = "no row with a hand on a chest-height box",
                        ),
                        Line("stationary-split-squat", "8"),
                        Line("medicine-ball-slam", "10"),
                    ),
                ),
                Part(
                    "Block 2",
                    540,
                    listOf(
                        Line("trap-bar-deadlift", "8, 6, 4, 6, 8"),
                        Line("lateral-raise", "10"),
                        Line("timed-standing-rope-pull", "20s"),
                    ),
                ),
                Part(
                    "Block 3",
                    540,
                    listOf(
                        Line("thruster", "10"),
                        Line("pull-up", "6"),
                        Line("dumbbell-bench-press", "8"),
                    ),
                ),
                Part(
                    "Core HIIT",
                    270,
                    listOf(
                        Line("kettlebell-swing", ""),
                        Line("reverse-lunge-bodyweight", ""),
                        Line("plank", "30s"),
                    ),
                    Kind.EMOM,
                    30,
                    9,
                ),
            ),
            Session(
                "R6 29 December",
                30 * 60,
                Part(
                    "Block 1",
                    840,
                    listOf(
                        Line("bench-press", "10, 8, 6, 8, 10"),
                        Line("kettlebell-goblet-squat", "15", near = "no band around the knees"),
                        Line("medicine-ball-slam", "6", "optional exercise"),
                    ),
                ),
                Part(
                    "Block 2",
                    420,
                    listOf(
                        Line(
                            "split-squat",
                            "6-8",
                            near = "barbell split squat with both feet down is missing",
                        ),
                        Line("dumbbell-row", "10"),
                        Line("ski-erg", "20s", "bike, SkiErg or rope"),
                    ),
                ),
                Part(
                    "Block 3",
                    420,
                    listOf(
                        Line("romanian-deadlift", "8"),
                        Line("dumbbell-shoulder-press", "8", near = "variation not stated"),
                    ),
                ),
                Part(
                    "Finisher",
                    120,
                    listOf(
                        Line("plank", "20s"),
                        Line("bicycle-crunch", ""),
                        Line("heel-touch-crunch", ""),
                    ),
                    Kind.EMOM,
                    20,
                    6,
                ),
            ),
        )

    private fun input(line: Line) =
        when {
            line.amount.isEmpty() -> GymSlotInput(open = true, sets = "1")
            line.amount.endsWith("s") -> GymSlotInput(sets = "1", seconds = line.amount.dropLast(1))
            line.amount.endsWith("m") -> GymSlotInput(sets = "1", metres = line.amount.dropLast(1))
            "," in line.amount -> GymSlotInput(ladder = line.amount)
            else ->
                line.amount.split("-").let {
                    GymSlotInput(sets = "1", minimumReps = it.first(), maximumReps = it.last())
                }
        }

    private fun build(session: Session): GymWorkoutDefinition {
        val blocks =
            session.parts.map {
                WorkoutBlock(
                    id(),
                    it.title,
                    it.kind,
                    seconds = if (it.kind == Kind.TIMED) it.seconds else null,
                    rounds = it.rounds,
                    workSeconds = it.work,
                    alternating = it.kind == Kind.EMOM,
                    optional = it.optional,
                )
            }
        var layout = WorkoutLayout(emptyList(), WorkoutStructure(null, 0, 0, blocks))
        session.parts.forEachIndexed { i, part ->
            for (line in part.lines) {
                val plain = ExerciseCatalog.definition(line.id)!!.exercise()
                val exercise =
                    line.profile?.let { ExerciseMeasurements.recordedBy(plain, it) } ?: plain
                layout =
                    layout.put(
                        gymSlotFromInput(null, exercise, input(line), newId = ::id),
                        blocks[i].id,
                    )
            }
        }
        val ready = layout.ready()
        return GymWorkoutDefinition(id(), 1, now(), session.name, ready.slots, ready.structure)
    }

    @Test
    fun everyReferenceSessionLivesFromTheBuilderToARestoredBackup() {
        val out =
            StringBuilder(
                "session\tblock\tboard line kept as\tshown target\tnot kept\tnearest exercise\n"
            )
        val facts =
            StringBuilder(
                "session\tplanned seconds\tboard seconds\tfirst round typed\tladder steps recorded\tbests found\tequal after restore\n"
            )
        var app = App()
        var last = ByteArray(0)
        app.act { app.model.refresh() }
        for (session in sessions) {
            val definition = build(session)
            val plan = definition.structure()!!
            assertEquals(session.total, plan.blocks.sumOf { it.plannedSeconds()!! }, session.name)
            app.gym.saveWorkout(definition, null)
            app.gym.savePreference(GymExecutionRepository.Preference(definition.id(), 1, true))
            app.act { app.model.refresh() }
            app.act { app.model.startFavourite(definition) {} }
            // Every block but the last is done for two rounds; the last is stopped after one.
            plan.blocks.forEachIndexed { index, block ->
                app.open(block)
                repeat(if (index == plan.blocks.lastIndex) 1 else 2) {
                    seconds += 30
                    app.act { app.model.blocks.openRound() }
                    for (row in app.state.round!!) {
                        val f = row.form
                        app.act {
                            app.model.blocks.changeRound(
                                row.copy(
                                    form =
                                        f.copy(
                                            configuration =
                                                f.configuration
                                                    ?: ExerciseConfigurations.of(row.exercise.id())
                                                        .takeIf { it.size > 1 }
                                                        ?.first()
                                                        ?.id,
                                            kilograms =
                                                if (
                                                    row.exercise.measurement().usesLoad() &&
                                                        f.kilograms.isBlank()
                                                )
                                                    "12"
                                                else f.kilograms,
                                            repetitions =
                                                if (
                                                    row.exercise.measurement().usesReps() &&
                                                        f.repetitions.isBlank()
                                                )
                                                    "9"
                                                else f.repetitions,
                                            seconds =
                                                if (
                                                    row.exercise.measurement().usesDuration() &&
                                                        f.seconds.isBlank()
                                                )
                                                    "30"
                                                else f.seconds,
                                        )
                                )
                            )
                        }
                    }
                    app.act { app.model.blocks.saveRound() }
                }
                if (index < plan.blocks.lastIndex) seconds += block.plannedSeconds()!! - 60
                app.act {
                    app.model.blocks.endBlock(
                        if (index == plan.blocks.lastIndex) BlockOutcome.PARTIAL
                        else BlockOutcome.COMPLETED,
                        "3",
                    )
                }
                if (index == 0) {
                    // The app is stopped between two blocks and finds the workout again.
                    process = "after-${session.name}"
                    seconds += 20
                    val again = App(app.db)
                    again.act { again.model.refresh() }
                    again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
                    again.act { again.model.resume() }
                    app = again
                }
            }
            app.act { app.model.finish(early = true) }
            val stored = app.gym.recentActual(20).maxBy { it.startedAt() }
            assertEquals(plan.blocks, stored.blocks().map { it.block }, session.name)
            assertEquals(BlockOutcome.PARTIAL, stored.blocks().last().outcome)
            assertEquals(3, stored.blocks().last().partialRepetitions)
            session.parts.forEachIndexed { i, part ->
                part.lines.forEachIndexed { n, line ->
                    val slot = stored.blocks()[i].stations[n]
                    val t = slot.target()
                    val shown =
                        when {
                            t == null -> "no target"
                            t.ladder().isNotEmpty() ->
                                t.ladder().joinToString("/") { "${it.repetitions}" }
                            t.seconds() != null -> "${t.seconds()} s"
                            t.metres() != null -> "${t.metres()} m"
                            else ->
                                "${t.minimumReps()}-${t.maximumReps()} ${ExerciseConventions.count(line.id)}"
                        }
                    out.append(
                        "${session.name}\t${part.title}\t${slot.exercise().name()}\t$shown\t${line.lost}\t${line.near}\n"
                    )
                }
            }
            val ladder =
                stored.blocks()[0].stations.firstOrNull {
                    it.target()?.ladder()?.isNotEmpty() == true
                }
            val steps =
                ladder?.let { l ->
                    stored
                        .exercises()
                        .first { it.exercise().id() == l.exercise().id() }
                        .sets()
                        .map { it.reps() }
                }
            // Corrected, as the history form does it.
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
                    HistoricalBlocks.entry(record, form.groups).copy(rounds = "3"),
                )
            )
            app.coaching.saveStrength(form.finish(stored.id(), now(), LocalZone.SYSTEM))
            val corrected = app.gym.recentActual(20).first { it.id() == stored.id() }
            assertEquals(3, corrected.blocks()[0].rounds)
            assertEquals(stored.blocks().drop(1), corrected.blocks().drop(1))
            // Repeated: the same blocks, nothing recorded.
            seconds += 86400
            app.act { app.model.refresh() }
            app.act { app.model.repeatPrevious(corrected.id()) {} }
            assertEquals(plan.blocks, app.execution.prescription()!!.structure()!!.blocks)
            assertEquals(
                definition.slots().map { it.target() },
                app.execution.prescription()!!.slots().map { it.target() },
                session.name,
            )
            assertTrue(app.execution.actualSets().isEmpty())
            app.act { app.model.discard() }
            var bytes = ByteArray(0)
            app.lifecycle.withApplicationBackup(now()) { bytes = it }
            last = bytes
            val restored = App()
            restored.lifecycle.restoreApplication(bytes)
            assertEquals(app.gym.recentActual(20), restored.gym.recentActual(20))
            assertEquals(app.gym.favourites(20, 0), restored.gym.favourites(20, 0))
            val bests = StrengthRecords.best(StrengthRecords.progression(listOf(corrected), now()))
            facts.append(
                "${session.name}\t${plan.blocks.sumOf { it.plannedSeconds()!! }}\t${session.total}\tyes\t$steps\t${bests.size}\tyes\n"
            )
            seconds += 86400
        }
        System.getenv("CAMPAIGN_OUT")?.let {
            File(it).mkdirs()
            // The same data as a backup and as a database, for the walks through the real screens.
            File(it, "six-sessions.zip").writeBytes(last)
            val file = File(it, "six-sessions.sqlite").apply { delete() }
            App(JdbcDatabase("jdbc:sqlite:${file.path}")).lifecycle.restoreApplication(last)
            File(it, "reference-lines.tsv").writeText(out.toString())
            File(it, "reference-facts.tsv").writeText(facts.toString())
        }
    }
}
