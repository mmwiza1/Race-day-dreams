package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.SessionPlan.Preset

class SessionPlan034Test {
    private var next = 0

    private fun id() = "b${next++}"

    @Test
    fun presetsHoldTheOwnersFourStructures() {
        fun minutes(preset: Preset) =
            SessionPlan.preset(preset, 3600, ::id).blocks.map { (it.plannedSeconds() ?: 0) / 60 }
        assertEquals(listOf(5, 5, 5, 5, 5, 3), minutes(Preset.FIVE_BY_FIVE))
        assertEquals(listOf(10, 10, 10, 3), minutes(Preset.THREE_BY_TEN))
        assertEquals(listOf(14, 14, 3), minutes(Preset.TWO_BY_FOURTEEN))
        assertEquals(listOf(14, 7, 7, 3), minutes(Preset.MIXED))
        val strength = SessionPlan.preset(Preset.STRENGTH, null, ::id)
        assertEquals(WorkoutBlock.Kind.SETS, strength.blocks[0].kind)
        assertTrue(strength.blocks[1].optional)
    }

    @Test
    fun aNewTotalLeavesBlocksAloneAndSharingKeepsLockedOnes() {
        val start = SessionPlan.preset(Preset.THREE_BY_TEN, 45 * 60, ::id)
        val shorter = SessionPlan.withTotal(start, 20 * 60)
        assertEquals(start.blocks, shorter.blocks)
        assertTrue(SessionPlan.budget(shorter).over)
        val first = start.blocks[0].id
        val shared = SessionPlan.shareEqually(SessionPlan.withBlockSeconds(start, first, 15 * 60))
        assertEquals(900, shared.blocks[0].plannedSeconds())
        assertEquals(1, shared.blocks.drop(1).map { it.plannedSeconds() }.toSet().size)
        assertTrue(SessionPlan.budget(shared).remaining!! in 0..89)
        // Not enough time is refused, never turned into tiny or negative blocks.
        assertFailsWith<IllegalArgumentException> {
            SessionPlan.shareEqually(SessionPlan.withTotal(start, 10 * 60))
        }
    }

    @Test
    fun intervalsChangeInNumberNotInLength() {
        val block =
            WorkoutBlock(
                "x",
                "Intervals",
                WorkoutBlock.Kind.INTERVALS,
                rounds = 5,
                workSeconds = 30,
                restSeconds = 60,
            )
        assertEquals(7, SessionPlan.resized(block, 600).rounds)
        for (kind in WorkoutBlock.Kind.entries) {
            val converted = SessionPlan.converted(block, kind)
            assertEquals(kind, converted.kind)
            assertEquals(kind.label, converted.title)
        }
    }

    @Test
    fun aFinisherStaysLastAndMovingStopsAtTheEnds() {
        val start = SessionPlan.preset(Preset.TWO_BY_FOURTEEN, null, ::id)
        val added =
            SessionPlan.add(
                start,
                WorkoutBlock("new", "AMRAP", WorkoutBlock.Kind.AMRAP, seconds = 300),
            )
        assertEquals("new", added.blocks[2].id)
        assertEquals(added, SessionPlan.move(added, added.blocks[0].id, -1))
        assertEquals("new", SessionPlan.move(added, "new", -1).blocks[1].id)
    }

    @Test
    fun roundsSetHowOftenEachExerciseIsDone() {
        val slot =
            GymWorkoutDefinition.Slot(
                "a",
                ExerciseCatalog.definition("push-up")!!.exercise(),
                GymWorkoutDefinition.Target(3, 10, 10, null, null, null, null, null),
                null,
            )
        val block =
            WorkoutBlock(
                "x",
                "Circuit",
                WorkoutBlock.Kind.ROUNDS,
                slotIds = listOf("a"),
                rounds = 5,
            )
        val structure = WorkoutStructure(null, 0, 0, listOf(block))
        assertEquals(5, SessionPlan.arranged(structure, listOf(slot)).single().target()!!.sets())
    }
}
