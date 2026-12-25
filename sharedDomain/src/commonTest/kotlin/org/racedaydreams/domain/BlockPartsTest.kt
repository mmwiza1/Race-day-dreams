package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.health.HealthExports
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.GymWorkoutDefinition.*
import org.racedaydreams.domain.strength.StrengthSession.SetEntry
import org.racedaydreams.domain.time.*

/** 0.35: runs and stations done one at a time. */
class BlockPartsTest {
    private val at = Instants.ofEpochSecond(1767607200, 0)
    private var millis = 0L

    private fun tick() = GymExecution.Tick("p", millis, at)

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private val run =
        Slot("run", RunSegment.exercise, Target(2, null, null, null, 400.0, null, null, null), null)
    private val lunge =
        Slot(
            "lunge",
            exercise("sandbag-walking-lunge"),
            Target(2, null, null, null, 20.0, null, null, null),
            null,
        )
    private val block =
        WorkoutBlock(
            "b",
            "Runs and stations",
            WorkoutBlock.Kind.ROUNDS,
            WorkoutBlock.Purpose.RUN_AND_STATIONS,
            listOf("run", "lunge"),
            rounds = 2,
        )

    private fun engine() =
        GymExecutionEngine.start(
            "w",
            GymExecution.Origin.FREE,
            GymWorkoutDefinition(
                "d",
                1,
                at,
                "Mixed",
                listOf(run, lunge),
                WorkoutStructure(null, 0, 0, listOf(block)),
            ),
            null,
            Offsets.ofTotalSeconds(0),
            tick(),
        )

    private fun metres(id: String, slot: Slot, metres: Double, seconds: Long) =
        GymExecutionSet(
            slot.id(),
            slot.exercise(),
            SetEntry(id, 0, if (slot == lunge) 20.0 else 0.0, null, false, null, metres, null)
                .withMeasures(
                    SetMeasures(
                        seconds = seconds,
                        distanceSource = DistanceSource.TRACK.takeIf { slot == run },
                    )
                ),
        )

    private fun pass(seconds: Int) {
        millis += seconds * 1000L
    }

    @Test
    fun timeAloneNeverCompletesAPart() {
        val engine = engine()
        engine.startBlock("b", tick())
        engine.startPart("run", 0, tick())
        pass(4000)
        val open = engine.observe(tick()).openBlock()!!
        assertNull(open.segments.single().outcome)
        assertEquals(0, open.rounds)
        engine.saveSet("run", metres("x", run, 400.0, 100).actual(), tick())
        val ended = engine.finish(tick(), null, null, true)
        val record = ended.completedSession()!!.blocks().single()
        assertEquals(BlockOutcome.PARTIAL, record.outcome)
        assertEquals(BlockPart.Outcome.PARTIAL, record.segments.single().outcome)
        assertNull(record.segments.single().setId)
    }

    @Test
    fun everySecondIsAccountedForAndPausesAreOutside() {
        val engine = engine()
        engine.startBlock("b", tick())
        pass(5)
        engine.startPart("run", 0, tick())
        pass(60)
        engine.pause(tick())
        pass(500)
        engine.resume(tick())
        pass(40)
        engine.finishPart(metres("r1", run, 400.0, 100), BlockPart.Outcome.COMPLETED, null, tick())
        pass(10)
        engine.startPart("lunge", 0, tick())
        pass(50)
        // The clock stopped at the tap; eight seconds of typing are between parts.
        val stopped = 165_000L
        pass(8)
        engine.finishPart(
            metres("l1", lunge, 20.0, 50),
            BlockPart.Outcome.COMPLETED,
            stopped,
            tick(),
        )
        engine.startRest(tick())
        pass(30)
        engine.startPart("run", 1, tick())
        pass(110)
        engine.finishPart(metres("r2", run, 400.0, 110), BlockPart.Outcome.COMPLETED, null, tick())
        engine.skipPart("lunge", 1, tick())
        val open = engine.snapshot().openBlock()!!
        assertEquals(1, open.rounds)
        assertNull(BlockParts.next(block, open))
        engine.endBlock(BlockOutcome.COMPLETED, null, tick())
        val session = engine.finish(tick(), null, null, true).completedSession()!!
        val record = session.blocks().single()
        // A part was left out, so whatever button was pressed the block is not complete.
        assertEquals(BlockOutcome.PARTIAL, record.outcome)
        val time = BlockParts.time(record, session)
        assertEquals(313.0, time.total)
        assertEquals(210.0, time.running)
        assertEquals(50.0, time.stations)
        assertEquals(18.0, time.transitions)
        assertEquals(30.0, time.rest)
        assertEquals(5.0, time.unknown)
        assertTrue(WorkoutBlockText.partTimes(time).first().startsWith("Running 3:30"))
        // Lunges are metres too, but they are never running and never strength sets here.
        assertEquals(.8, BlockParts.extraKilometres(listOf(session, session), emptyList()), 1e-9)
        assertTrue(StrengthSetFacts.facts(session).none { it.working })
        val export = HealthExports.strength(listOf(session)).single()
        assertTrue(export.mixed)
        assertNull(export.distanceMetres)
    }

    @Test
    fun aRetryKeepsOneResultAndACorrectionKeepsTheTime() {
        val engine = engine()
        engine.startBlock("b", tick())
        engine.startPart("run", 0, tick())
        pass(100)
        val result = metres("r1", run, 400.0, 100)
        engine.finishPart(result, BlockPart.Outcome.COMPLETED, null, tick())
        pass(5)
        val once = engine.snapshot()
        assertEquals(once, engine.finishPart(result, BlockPart.Outcome.COMPLETED, null, tick()))
        assertFailsWith<IllegalArgumentException> { engine.startPart("run", 0, tick()) }
        assertFailsWith<IllegalArgumentException> { engine.undoPart("run", 0, tick()) }
        engine.startPart("lunge", 0, tick())
        assertFailsWith<IllegalArgumentException> { engine.startPart("run", 1, tick()) }
        assertFailsWith<IllegalArgumentException> {
            engine.finishPart(null, BlockPart.Outcome.COMPLETED, null, tick())
        }
        pass(20)
        engine.finishPart(null, BlockPart.Outcome.PARTIAL, null, tick())
        assertEquals(0, engine.snapshot().openBlock()!!.rounds)
        // What was not known then can be added, and what was wrong corrected.
        engine.correctPart(
            "b",
            "lunge",
            0,
            metres("l1", lunge, 20.0, 20),
            BlockPart.Outcome.COMPLETED,
            tick(),
        )
        assertEquals(1, engine.snapshot().openBlock()!!.rounds)
        engine.correctPart(
            "b",
            "run",
            0,
            metres("r1", run, 380.0, 100),
            BlockPart.Outcome.PARTIAL,
            tick(),
        )
        val open = engine.snapshot().openBlock()!!
        assertEquals(0, open.rounds)
        assertEquals(100.0, open.segments[0].seconds)
        assertEquals(2, engine.snapshot().actualSets().size)
        // Removing a result keeps the measured time and nothing pretends it was finished.
        engine.removeSet("l1", tick())
        val part = engine.snapshot().openBlock()!!.segments[1]
        assertEquals(BlockPart.Outcome.PARTIAL to null, part.outcome to part.setId)
        engine.skipPart("run", 1, tick())
        engine.undoPart("run", 1, tick())
        assertEquals(
            BlockParts.Step(1, "run"),
            BlockParts.next(block, engine.snapshot().openBlock()!!),
        )
    }

    @Test
    fun adviceAfterAStationNeverPromisesAFreshPace() {
        val part = BlockPart(BlockPart.Kind.WORK, "lunge", 0, 0, 1000, BlockPart.Outcome.COMPLETED)
        val text =
            MixedWorkoutGuidance.forStep(
                BlockParts.Step(1, "run"),
                listOf(run, lunge),
                BlockProgress("b", 0, segments = listOf(part)),
                emptyList(),
            )!!
        assertTrue("Slower than a fresh run is expected" in text)
        assertTrue(text.none(Char::isDigit), "No pace is made up: $text")
        // The advice stays the same once the run has started.
        val started = BlockPart(BlockPart.Kind.WORK, "run", 1, 1500)
        fun during(vararg parts: BlockPart) =
            MixedWorkoutGuidance.forStep(
                BlockParts.Step(1, "run"),
                listOf(run, lunge),
                BlockProgress("b", 0, segments = parts.toList()),
                emptyList(),
            )
        assertEquals(text, during(part, started))
        assertEquals("Start easier than you feel able to, and hold that effort.", during(started))
        assertEquals("5:00 per km", MixedWorkoutGuidance.paceText(400.0, 120))
        assertNull(MixedWorkoutGuidance.paceText(null, 120))
    }
}
