package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.WorkoutBlock.Kind
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.GymExecutionSnapshotJson
import org.racedaydreams.storage.StrengthEvidenceJson

/**
 * 0.34: four real gym sessions, each built, done, stored, corrected and repeated, and logged
 * afterwards. Loads are examples of what one athlete recorded, not advice.
 */
class OwnerSessions034Test {
    private val today = CalendarDates.of(2026, 12, 20)
    private val now = Instants.ofEpochSecond(today.toEpochDay() * 86_400 + 20 * 3600)
    private var next = 0
    private val newId = { "id-${++next}" }

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun tick(seconds: Long, clock: String = "clock") =
        GymExecution.Tick(
            clock,
            seconds * 1000,
            Instants.ofEpochSecond(now.getEpochSecond() + seconds, 0),
        )

    private data class Station(
        val id: String,
        val reps: Int,
        val kilograms: Double = 0.0,
        val ladder: String = "",
    )

    private fun build(preset: SessionPlan.Preset, vararg blocks: List<Station>): WorkoutLayout {
        var layout = WorkoutLayout(emptyList()).with(SessionPlan.preset(preset, null, newId))
        blocks.forEachIndexed { index, stations ->
            val id = layout.structure!!.blocks[index].id
            for (row in stations) layout =
                layout.put(
                    gymSlotFromInput(
                        null,
                        exercise(row.id),
                        GymSlotInput(
                            sets = "1",
                            minimumReps = if (row.ladder.isEmpty()) "${row.reps}" else "",
                            maximumReps = if (row.ladder.isEmpty()) "${row.reps}" else "",
                            referenceKilograms =
                                row.kilograms
                                    .takeIf { it > 0 && row.ladder.isEmpty() }
                                    ?.toString()
                                    .orEmpty(),
                            ladder = row.ladder,
                        ),
                        newId = newId,
                    ),
                    id,
                )
        }
        return layout
    }

    private fun entry(id: String, slot: GymWorkoutDefinition.Slot, step: Int) =
        StrengthSession.SetEntry(
            id,
            slot.target()!!.step(step)?.repetitions ?: slot.target()!!.minimumReps()!!,
            slot.target()!!.step(step)?.kilograms ?: slot.target()!!.referenceLoadKg() ?: 0.0,
            null,
            false,
            null,
            null,
            null,
        )

    /** Does every block: [rounds] whole rounds, then one exercise more, and the time runs out. */
    private fun execute(definition: GymWorkoutDefinition, rounds: Int): GymExecution {
        var clock = 0L
        val engine =
            GymExecutionEngine.start(
                "done",
                GymExecution.Origin.CUSTOM,
                definition,
                null,
                Offsets.ofTotalSeconds(0),
                tick(0),
            )
        for (block in definition.structure()!!.blocks) {
            engine.startBlock(block.id, tick(++clock))
            val own = definition.slots().filter { it.id() in block.slotIds }
            repeat(rounds) { round ->
                engine.saveRound(
                    own.map { GymExecutionSet(it.id(), it.exercise(), entry(newId(), it, round)) },
                    tick(clock + 60L * (round + 1)),
                )
            }
            engine.saveSet(own[0].id(), entry(newId(), own[0], rounds), tick(clock + 150))
            clock += block.seconds!! + 5
            engine.endBlock(BlockOutcome.COMPLETED, null, tick(clock))
        }
        return engine.finish(tick(clock + 10), null, null, false)
    }

    /** Built, done, stored, corrected and repeated. */
    private fun wholeLife(layout: WorkoutLayout, minutes: Int): StrengthSession {
        val ready = layout.ready()
        val plan = ready.structure!!
        assertEquals(minutes * 60, plan.blocks.sumOf { it.seconds!! })
        val definition = GymWorkoutDefinition("w", 1, now, "Session", ready.slots, plan)
        val done = execute(definition, 2)
        assertEquals(done, GymExecutionSnapshotJson.decode(GymExecutionSnapshotJson.encode(done)))
        val session = done.completedSession()!!
        assertEquals(
            session,
            StrengthEvidenceJson.decodeSession(StrengthEvidenceJson.encodeSession(session)),
        )
        assertEquals(plan.blocks, session.blocks().map { it.block })
        session.blocks().forEach {
            assertEquals(2, it.rounds)
            assertEquals(it.block.seconds!!.toDouble(), it.elapsedSeconds)
            assertEquals(it.stations.size * 2 + 1, it.setIds.size)
        }

        // Corrected afterwards: a set removed and a result changed. The prescription stays.
        val form = form(session)
        val group = form.groups[form.active]
        val gone = group.sets().last().id()
        form.removeSet(group.sets().lastIndex)
        assertTrue(form.saveExercise(false))
        val first = form.reconciledBlocks()[0]
        assertNull(
            form.saveBlock(
                first.block.id,
                HistoricalBlocks.entry(first, form.groups)
                    .copy(outcome = BlockOutcome.PARTIAL, rounds = "1"),
            )
        )
        val corrected =
            form.finish(
                session.id(),
                Instants.ofEpochSecond(now.getEpochSecond() + 20000, 0),
                LocalZone.SYSTEM,
            )
        assertEquals(1, corrected.blocks()[0].rounds)
        assertEquals(BlockOutcome.PARTIAL, corrected.blocks()[0].outcome)
        assertEquals(session.blocks().map { it.block }, corrected.blocks().map { it.block })
        assertEquals(session.blocks().map { it.stations }, corrected.blocks().map { it.stations })
        assertTrue(corrected.blocks().none { gone in it.setIds })
        assertEquals(
            session.blocks().drop(1).map { it.rounds },
            corrected.blocks().drop(1).map { it.rounds },
        )

        // Repeated: the same blocks and targets, nothing recorded.
        val again = GymWorkoutAdapter.repeatExecution("again", 1, now, "Again", done).definition()
        assertEquals(plan, again.structure())
        return corrected
    }

    private fun form(editing: StrengthSession? = null) =
        HistoricalStrengthForm(
            editing,
            today,
            ExerciseCatalog.exercises(),
            MassUnit.KG,
            false,
            newId,
        )

    private val pushUps = listOf(Station("push-up", 10), Station("bodyweight-squat", 15))

    @Test
    fun fiveFiveMinuteBlocks() {
        val layout = build(SessionPlan.Preset.FIVE_BY_FIVE, *Array(5) { pushUps })
        // The finisher is optional: left empty, it is simply not part of the workout.
        assertTrue(layout.structure!!.blocks.last().optional)
        assertEquals(5, wholeLife(layout, 25).blocks().size)
    }

    @Test
    fun threeTenMinuteBlocks() {
        assertEquals(
            3,
            wholeLife(build(SessionPlan.Preset.THREE_BY_TEN, pushUps, pushUps, pushUps), 30)
                .blocks()
                .size,
        )
    }

    @Test
    fun twoFourteenMinuteBlocks() {
        assertEquals(
            2,
            wholeLife(build(SessionPlan.Preset.TWO_BY_FOURTEEN, pushUps, pushUps), 28).blocks().size,
        )
    }

    private fun mixed(): WorkoutLayout {
        fun block(title: String, minutes: Int) =
            WorkoutBlock(newId(), title, Kind.TIMED, seconds = minutes * 60)
        val blocks =
            listOf(
                block("Block 1", 14),
                block("Block 2", 7),
                block("Block 3", 7),
                block("Block 4", 3),
            )
        var layout = WorkoutLayout(emptyList(), WorkoutStructure(null, 0, 0, blocks))
        fun put(block: Int, id: String, reps: Int, kg: Double = 0.0, ladder: String = "") {
            layout =
                layout.put(
                    gymSlotFromInput(
                        null,
                        exercise(id),
                        GymSlotInput(
                            sets = "1",
                            minimumReps = if (ladder.isEmpty()) "$reps" else "",
                            maximumReps = if (ladder.isEmpty()) "$reps" else "",
                            referenceKilograms = if (kg > 0) "$kg" else "",
                            ladder = ladder,
                        ),
                        newId = newId,
                    ),
                    blocks[block].id,
                )
        }
        put(0, "back-squat", 0, ladder = "10x65, 8x65, 6x65, 8x65, 10x65")
        put(0, "single-arm-kettlebell-gorilla-row", 8, 32.0)
        put(0, "medicine-ball-slam", 10, 20.0)
        put(1, "stationary-split-squat", 8, 28.0)
        put(1, "single-arm-dumbbell-bench-press", 8, 28.0)
        put(1, "kettlebell-swing", 10, 32.0)
        put(2, "foot-elevated-single-leg-glute-bridge", 10, 12.0)
        put(2, "arnold-press", 8, 12.0)
        put(3, "plank-shoulder-tap", 0, ladder = "10, 8, 6")
        put(3, "jumping-jack", 0, ladder = "10, 8, 6")
        put(3, "v-up", 0, ladder = "10, 8, 6")
        return layout
    }

    @Test
    fun mixedDurationFunctionalSession() {
        val session = wholeLife(mixed(), 31)
        assertEquals(listOf(14, 7, 7, 3), session.blocks().map { it.block.seconds!! / 60 })
        val squats = session.exercises().first { it.exercise().id() == "back-squat" }.sets()
        // Only what was done: two rounds and one more set, less the one taken out.
        assertEquals(listOf(10, 8), squats.map { it.reps() })
        assertTrue(squats.all { it.kilograms() == 65.0 })
        assertEquals(
            listOf(10, 8, 6, 8, 10),
            session.blocks()[0].stations[0].target()!!.ladder().map { it.repetitions },
        )
    }

    @Test
    fun aSessionLoggedAfterwardsKeepsTheUnknownUnknown() {
        val form = form()
        fun log(id: String, vararg sets: Pair<String, String>) {
            form.openExercise(id)
            for ((load, amount) in sets) {
                if (load.isNotEmpty()) form.enterLoad(load)
                form.enterMeasure(amount)
                assertTrue(form.commitSet(false), form.setError)
            }
            assertTrue(form.saveExercise(false), form.setError)
        }
        log("back-squat", "65" to "10", "65" to "8")
        log("single-arm-kettlebell-gorilla-row", "32" to "8")
        log("v-up", "" to "10")
        assertNotNull(form.saveBlock(null, PastBlockEntry("Block 1", length = "14:00")))
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry(
                    "Block 1",
                    length = "14:00",
                    outcome = BlockOutcome.PARTIAL,
                    exercises = setOf(0, 1),
                ),
            )
        )
        // An exercise is in one block only.
        assertNotNull(
            form.saveBlock(
                null,
                PastBlockEntry("Block 2", length = "3:00", exercises = setOf(1, 2)),
            )
        )
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry(
                    "Block 2",
                    Kind.AMRAP,
                    "3:00",
                    rounds = "2",
                    partial = "7",
                    elapsed = "3:00",
                    exercises = setOf(2),
                ),
            )
        )
        // The draft survives leaving the screen, blocks included.
        val copy = form().also { it.restore(form.snapshot()) }
        assertEquals(form.reconciledBlocks(), copy.reconciledBlocks())
        val saved = copy.finish("past", now, LocalZone.SYSTEM)
        val (one, two) = saved.blocks()
        assertNull(one.rounds)
        assertNull(one.elapsedSeconds)
        assertEquals(3, one.setIds.size)
        assertEquals("AMRAP", two.block.kind.label)
        assertEquals("Completed · 2 rounds + 7 reps · 3:00", WorkoutBlockText.result(two))

        // A set added later joins the block its exercise is in; without the block, sets stay.
        val edit = form(saved)
        edit.enterLoad("65")
        edit.enterMeasure("6")
        assertTrue(edit.commitSet(false), edit.setError)
        assertTrue(edit.saveExercise(false))
        assertEquals(4, edit.reconciledBlocks()[0].setIds.size)
        edit.removeBlock(one.block.id)
        val plain = edit.finish("past", now, LocalZone.SYSTEM)
        assertEquals(1, plain.blocks().size)
        assertEquals(5, plain.exercises().sumOf { it.sets().size })
        // It can be done again with its blocks.
        val again = GymWorkoutAdapter.recordedBlocks("r", now, "Again", saved)!!
        assertEquals(listOf("Block 1", "Block 2"), again.structure()!!.blocks.map { it.title })
    }

    @Test
    fun machineAndCarryEffortsKeepEachMeasurement() {
        fun one(id: String, profile: String?, amount: String, load: String?, more: MeasureDraft) =
            form().run {
                openExercise(id)
                profile?.let { measureBy(StrengthExercise.MeasurementProfile.valueOf(it)) }
                load?.let(::enterLoad)
                enterMeasure(amount)
                enterMeasures(more)
                assertTrue(commitSet(false), setError)
                assertTrue(saveExercise(false), setError)
                finish("m-$id", now, LocalZone.SYSTEM).exercises().single().sets().single()
            }
        val sprint =
            one("ski-erg", null, "30", null, MeasureDraft(distance = "150", calories = "9"))
        assertEquals(30L, sprint.durationSeconds())
        assertEquals(150.0, sprint.measures()!!.metres)
        assertEquals(9, sprint.measures()!!.calories)
        val fixed = one("ski-erg", "DISTANCE", "100", null, MeasureDraft(time = "20"))
        assertEquals(100.0, fixed.distanceMetres())
        assertEquals(20L, fixed.measures()!!.seconds)
        assertEquals(30L, one("air-bike", null, "30", null, MeasureDraft()).durationSeconds())
        val carry = one("farmers-carry", null, "40", "24", MeasureDraft(time = "32"))
        assertEquals(24.0, carry.kilograms())
        assertEquals(40.0, carry.distanceMetres())
    }

    @Test
    fun anOrdinaryWorkoutHasNoBlocks() {
        val bench =
            gymSlotFromInput(
                null,
                exercise("bench-press"),
                GymSlotInput(sets = "5", minimumReps = "5", maximumReps = "5"),
                newId = newId,
            )
        val layout = WorkoutLayout(listOf(bench)).ready()
        assertNull(layout.structure)
        // Five sets of five is not five blocks of five minutes.
        assertEquals(5, bench.target()!!.sets())
        assertTrue(
            SessionPlan.preset(SessionPlan.Preset.FIVE_BY_FIVE, null, newId).blocks.take(5).all {
                it.seconds == 300 && it.rounds == null
            }
        )
    }
}
