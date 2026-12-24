package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.WorkoutBlock.Kind
import org.racedaydreams.domain.time.*

class WorkoutStructure034Test {
    private val start = Instants.ofEpochSecond(1768039200, 0)

    private fun tick(seconds: Long, clock: String = "clock") =
        GymExecution.Tick(
            clock,
            seconds * 1000,
            Instants.ofEpochSecond(start.getEpochSecond() + seconds, 0),
        )

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun reps(id: String, slot: String, reps: Int, sets: Int = 1) =
        GymWorkoutDefinition.Slot(
            slot,
            exercise(id),
            GymWorkoutDefinition.Target(sets, reps, reps, null, null, null, null, null),
            null,
        )

    private fun workout(slots: List<GymWorkoutDefinition.Slot>, vararg blocks: WorkoutBlock) =
        GymWorkoutDefinition(
            "w",
            1,
            start,
            "Circuit",
            slots,
            WorkoutStructure(null, 0, 0, blocks.toList()),
        )

    private fun engine(workout: GymWorkoutDefinition) =
        GymExecutionEngine.start(
            "e",
            GymExecution.Origin.CUSTOM,
            workout,
            null,
            Offsets.ofTotalSeconds(0),
            tick(0),
        )

    private fun row(slot: GymWorkoutDefinition.Slot, id: String, reps: Int) =
        GymExecutionSet(
            slot.id(),
            slot.exercise(),
            StrengthSession.SetEntry(id, reps, 0.0, null, false, null, null, null),
        )

    private val a = reps("push-up", "a", 10)
    private val b = reps("bodyweight-squat", "b", 15)

    @Test
    fun aBlockChecksItsOwnShape() {
        assertFailsWith<IllegalArgumentException> { WorkoutBlock("x", "AMRAP", Kind.AMRAP) }
        assertFailsWith<IllegalArgumentException> { WorkoutBlock("x", "EMOM", Kind.EMOM) }
        assertFailsWith<IllegalArgumentException> {
            WorkoutBlock("x", "Time", Kind.TIMED, seconds = 60, alternating = true)
        }
        val block = WorkoutBlock("x", "One", Kind.TIMED, slotIds = listOf("a"), seconds = 60)
        // An exercise outside every block, or a block without exercises, is refused.
        assertFailsWith<IllegalArgumentException> { workout(listOf(a, b), block) }
        assertFailsWith<IllegalArgumentException> {
            workout(listOf(a), block.copy(slotIds = emptyList()))
        }
    }

    @Test
    fun intervalClockIsAPureFunctionOfTime() {
        val block =
            WorkoutBlock(
                "x",
                "Intervals",
                Kind.INTERVALS,
                slotIds = listOf("a", "b"),
                rounds = 4,
                workSeconds = 30,
                restSeconds = 15,
            )
        assertEquals(165, block.fixedSeconds())
        val first = BlockClock.at(block, 10_000)
        assertEquals(BlockClock.Phase.WORK, first.phase)
        assertEquals(20_000, first.remainingMillis)
        assertEquals("a", first.slotId)
        assertEquals(BlockClock.Phase.REST, BlockClock.at(block, 30_000).phase)
        val second = BlockClock.at(block, 45_000)
        assertEquals(1, second.interval)
        assertEquals("b", second.slotId)
        assertEquals(BlockClock.Phase.TIME_UP, BlockClock.at(block, 165_000).phase)
        // Added time continues the same pattern: the easy part, then another interval.
        assertEquals(BlockClock.Phase.REST, BlockClock.at(block, 165_000, 30).phase)
        assertEquals(BlockClock.Phase.WORK, BlockClock.at(block, 180_000, 30).phase)
    }

    @Test
    fun roundsArePersistedWithTheirSetsAndRetriesDoNotRepeatThem() {
        val block =
            WorkoutBlock("x", "AMRAP", Kind.AMRAP, slotIds = listOf("a", "b"), seconds = 300)
        val engine = engine(workout(listOf(a, b), block))
        engine.startBlock("x", tick(10))
        val rows = listOf(row(a, "1", 10), row(b, "2", 15))
        engine.saveRound(rows, tick(60))
        engine.saveRound(rows, tick(61))
        assertEquals(1, engine.snapshot().openBlock()!!.rounds)
        assertEquals(2, engine.snapshot().actualSets().size)
        // A wrong row leaves neither its sets nor the round behind.
        assertFailsWith<IllegalArgumentException> {
            engine.saveRound(listOf(row(a, "3", 10), row(b, "1", 15)), tick(62))
        }
        assertEquals(2, engine.snapshot().actualSets().size)
        engine.endBlock(BlockOutcome.COMPLETED, 7, tick(900))
        val done = engine.finish(tick(910), null, null, false)
        assertFalse(done.partial())
        val record = done.completedSession()!!.blocks().single()
        assertEquals(300.0, record.elapsedSeconds)
        assertEquals(1, record.rounds)
        assertEquals(7, record.partialRepetitions)
        assertEquals(listOf("1", "2"), record.setIds)
    }

    @Test
    fun elapsedIntervalsAreNeverCredited() {
        val block =
            WorkoutBlock(
                "x",
                "EMOM",
                Kind.EMOM,
                slotIds = listOf("a"),
                rounds = 5,
                workSeconds = 60,
            )
        val engine = engine(workout(listOf(a), block))
        engine.startBlock("x", tick(0))
        engine.saveSet(row(a, "1", 10), tick(20))
        engine.changeBlock(
            engine
                .snapshot()
                .openBlock()!!
                .copy(intervals = listOf(IntervalResult(0, IntervalResult.Outcome.COMPLETED))),
            tick(21),
        )
        val done = engine.finish(tick(400), null, null, false)
        assertTrue(done.partial())
        val record = done.completedSession()!!.blocks().single()
        assertEquals(1, record.intervals.size)
        assertEquals(BlockOutcome.PARTIAL, record.outcome)
    }

    @Test
    fun pausesAndLostTimeAreNotBlockTime() {
        val block = WorkoutBlock("x", "For time", Kind.FOR_TIME, slotIds = listOf("a"), rounds = 1)
        val engine = engine(workout(listOf(a), block))
        engine.startBlock("x", tick(0))
        engine.pause(tick(30))
        engine.resume(tick(130))
        engine.observe(tick(140))
        val recovered = GymExecutionEngine.recover(engine.snapshot(), tick(5, "restart"))
        recovered.resume(tick(6, "restart"))
        recovered.saveSet(row(a, "1", 10), tick(16, "restart"))
        recovered.endBlock(BlockOutcome.COMPLETED, null, tick(16, "restart"))
        val done = recovered.finish(tick(20, "restart"), null, null, false)
        assertEquals(50.0, done.completedSession()!!.blocks().single().elapsedSeconds)
    }

    @Test
    fun aCappedAttemptCannotBeCompletedLate() {
        val block =
            WorkoutBlock(
                "x",
                "For time",
                Kind.FOR_TIME,
                slotIds = listOf("a"),
                rounds = 1,
                seconds = 60,
            )
        val engine = engine(workout(listOf(a), block))
        engine.startBlock("x", tick(0))
        engine.saveSet(row(a, "1", 10), tick(50))
        assertFailsWith<IllegalArgumentException> {
            engine.endBlock(BlockOutcome.COMPLETED, null, tick(61))
        }
        engine.endBlock(BlockOutcome.CAP_REACHED, 4, tick(61))
        assertEquals(60_000, engine.snapshot().blocks().single().endedAtMillis)
        assertTrue(engine.finish(tick(70), null, null, false).partial())
    }

    @Test
    fun anUnstartedOptionalFinisherIsNotMissingWork() {
        val main = WorkoutBlock("m", "Sets", Kind.SETS, slotIds = listOf("a"))
        val finisher =
            WorkoutBlock(
                "f",
                "Finisher",
                Kind.TIMED,
                WorkoutBlock.Purpose.FINISHER,
                listOf("b"),
                seconds = 180,
                optional = true,
            )
        fun finished(optional: Boolean): GymExecution {
            val engine = engine(workout(listOf(a, b), main, finisher.copy(optional = optional)))
            engine.saveSet(row(a, "1", 10), tick(30))
            return engine.finish(tick(40), null, null, false)
        }
        assertFalse(finished(true).partial())
        assertEquals(listOf("m"), finished(true).completedSession()!!.blocks().map { it.block.id })
        assertTrue(finished(false).partial())
    }

    @Test
    fun aSkippedRequiredBlockIsNotCompleted() {
        val block = WorkoutBlock("x", "Block", Kind.TIMED, slotIds = listOf("a"), seconds = 60)
        val extra = WorkoutBlock("y", "Sets", Kind.SETS, slotIds = listOf("b"))
        val engine = engine(workout(listOf(a, b), block, extra))
        engine.skipBlock("x", tick(5))
        engine.saveSet(row(b, "1", 15), tick(30))
        val done = engine.finish(tick(40), null, null, false)
        assertTrue(done.partial())
        assertEquals(BlockOutcome.SKIPPED, done.completedSession()!!.blocks()[0].outcome)
    }

    @Test
    fun ladderKeepsEachStepAndItsLoad() {
        val steps = listOf(10, 8, 6, 8, 10).map { GymWorkoutDefinition.LadderStep(it, 65.0) }
        val target = GymWorkoutDefinition.Target.ladder(steps)
        assertEquals(5, target.sets())
        assertEquals(6, target.step(2)!!.repetitions)
        assertNull(target.step(5))
        assertNull(target.withoutLoadReference().step(0)!!.kilograms)
        assertFailsWith<IllegalArgumentException> {
            GymWorkoutDefinition.Target(4, 6, 10, null, null, null, null, null, null, steps)
        }
        assertFailsWith<IllegalArgumentException> {
            GymWorkoutDefinition.Slot("a", exercise("push-up"), target, null)
        }
    }

    @Test
    fun clockedBlocksAreTimedOnceWhateverTheyHold() {
        val block =
            WorkoutBlock(
                "x",
                "Block",
                Kind.TIMED,
                slotIds = listOf("a", "b"),
                seconds = 300,
                transitionSeconds = 60,
            )
        val c = reps("push-up", "c", 10)
        val definition =
            GymWorkoutDefinition(
                "w",
                1,
                start,
                "Two blocks",
                listOf(a, b, c),
                WorkoutStructure(
                    900,
                    120,
                    60,
                    listOf(block, block.copy(id = "y", slotIds = listOf("c"))),
                ),
            )
        assertEquals(120 + 300 + 60 + 300 + 60, WorkoutDuration.estimatedSeconds(definition))
    }

    @Test
    fun repeatingKeepsBlocksAndAddsExtraExercisesAfterThem() {
        val block = WorkoutBlock("x", "Circuit", Kind.ROUNDS, slotIds = listOf("a"), rounds = 1)
        val engine = engine(workout(listOf(a), block))
        engine.startBlock("x", tick(0))
        engine.saveRound(listOf(row(a, "1", 10)), tick(20))
        engine.endBlock(BlockOutcome.COMPLETED, null, tick(20))
        engine.addExercises(listOf(b), tick(21))
        engine.saveSet(row(b, "2", 15), tick(40))
        val done = engine.finish(tick(50), null, null, false)
        assertFalse(done.partial())
        val again = GymWorkoutAdapter.repeatExecution("r", 1, start, "Again", done).definition()
        assertEquals(
            listOf("Circuit", "Added exercises"),
            again.structure()!!.blocks.map { it.title },
        )
        val recorded =
            GymWorkoutAdapter.recordedBlocks("r", start, "Again", done.completedSession()!!)
        assertEquals(block, recorded!!.structure()!!.blocks.single())
    }
}
