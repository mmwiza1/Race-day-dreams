package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.WorkoutBlock.Kind

class WorkoutLayout034Test {
    private var next = 0
    private val newId = { "n${++next}" }

    private fun slot(id: String, exercise: String = "push-up") =
        GymWorkoutDefinition.Slot(
            id,
            ExerciseCatalog.definition(exercise)!!.exercise(),
            GymWorkoutDefinition.Target(1, 10, 10, null, null, null, null, null),
            null,
        )

    private fun timed(id: String) = WorkoutBlock(id, "Block $id", Kind.TIMED, seconds = 300)

    private fun two() =
        WorkoutLayout(emptyList())
            .add(timed("x"))
            .add(timed("y"))
            .put(slot("a"), "x")
            .put(slot("b"), "x")
            .put(slot("c"), "y")

    private fun WorkoutLayout.ids() = structure!!.blocks.map { it.slotIds }

    @Test
    fun exercisesMoveWithinAndBetweenBlocks() {
        assertEquals(listOf(listOf("b", "a"), listOf("c")), two().move("a", 1).ids())
        assertEquals(listOf(listOf("a"), listOf("b", "c")), two().move("b", 1).ids())
        assertEquals(listOf(listOf("a", "b", "c"), listOf()), two().move("c", -1).ids())
        assertFalse(two().canMove("a", -1))
        assertFalse(two().canMove("c", 1))
        assertEquals(two(), two().move("a", -1))
    }

    @Test
    fun blocksAreDuplicatedMovedAndRemovedWithTheirExercises() {
        val copy = two().duplicateBlock("x", newId)
        assertEquals(3, copy.structure!!.blocks.size)
        assertEquals(5, copy.slots.size)
        assertEquals(5, copy.slots.map { it.id() }.toSet().size)
        assertEquals(listOf(listOf("c"), listOf("a", "b")), two().moveBlock("y", -1).ids())
        assertEquals(listOf("c"), two().removeBlock("x").slots.map { it.id() })
        assertNull(two().removeBlock("x").removeBlock("y").structure)
    }

    @Test
    fun aNewStructureKeepsEveryExerciseAndPlainKeepsThemToo() {
        val three = WorkoutStructure(null, 0, 0, listOf(timed("p"), timed("q"), timed("r")))
        assertEquals(listOf(listOf("a", "b"), listOf("c"), listOf()), two().with(three).ids())
        val one = WorkoutStructure(null, 0, 0, listOf(timed("p")))
        assertEquals(listOf(listOf("a", "b", "c")), two().with(one).ids())
        assertEquals(listOf("a", "b", "c"), two().plain().slots.map { it.id() })
        assertEquals(
            listOf(listOf("a"), listOf(), listOf()),
            WorkoutLayout(listOf(slot("a"))).with(three).ids(),
        )
    }

    @Test
    fun onlyEmptyOptionalBlocksAreLeftOut() {
        val finisher = timed("f").copy(purpose = WorkoutBlock.Purpose.FINISHER, optional = true)
        assertEquals(2, two().add(finisher).ready().structure!!.blocks.size)
        val error = assertFailsWith<IllegalArgumentException> { two().add(timed("z")).ready() }
        assertTrue("Block z" in error.message!!)
        assertFailsWith<IllegalArgumentException> {
            WorkoutLayout(emptyList()).add(finisher).ready()
        }
    }

    @Test
    fun textNamesTheClockTheRoundsAndTheLadder() {
        assertEquals("0:01", WorkoutBlockText.countdown(1))
        assertEquals("0:00", WorkoutBlockText.countdown(0))
        assertEquals("5:00", WorkoutBlockText.countdown(299_001))
        val ladder =
            GymWorkoutDefinition.Target.ladder(
                listOf(10, 8, 6).map { GymWorkoutDefinition.LadderStep(it, 65.0) }
            )
        assertTrue("10" in StrengthPrescriptionText.compactTarget(ladder, "back-squat"))
        for (kind in Kind.entries) assertTrue(WorkoutBlockText.explanation(kind).isNotBlank())
    }

    @Test
    fun aLiveBlockGainsWholeIntervals() {
        val block =
            WorkoutBlock(
                "e",
                "EMOM",
                Kind.EMOM,
                slotIds = listOf("a"),
                rounds = 10,
                workSeconds = 60,
            )
        val progress = BlockProgress("e", 0, adjustmentSeconds = 120)
        assertEquals(12, WorkoutBlocks.adjusted(block, progress).rounds)
        assertEquals(11, BlockClock.at(block, 700_000, 120).interval)
    }

    /** Pauses, a locked phone, a restart and a changed clock: the block's time stays honest. */
    @Test
    fun severalIntervalsPassUnseenAndNoneIsCredited() {
        val block =
            WorkoutBlock(
                "e",
                "EMOM",
                Kind.EMOM,
                slotIds = listOf("a"),
                rounds = 5,
                workSeconds = 60,
            )
        val progress = BlockProgress("e", 10_000)
        // Back after 3½ minutes away: the fourth interval, half gone, and nothing marked done.
        val clock = BlockClock.at(block, progress.elapsedMillis(220_000))
        assertEquals(3, clock.interval)
        assertEquals(30_000, clock.remainingMillis)
        assertTrue(progress.intervals.isEmpty())
        // Back after the end: time is up, and it still waits for the athlete.
        assertEquals(
            BlockClock.Phase.TIME_UP,
            BlockClock.at(block, progress.elapsedMillis(9_000_000)).phase,
        )
        assertNull(progress.outcome)
        // Active time that did not move (a pause) leaves the clock where it was.
        assertEquals(clock, BlockClock.at(block, progress.elapsedMillis(220_000)))
    }
}
