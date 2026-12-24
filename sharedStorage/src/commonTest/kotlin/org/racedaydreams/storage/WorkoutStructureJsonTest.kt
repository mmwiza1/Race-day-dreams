package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

class WorkoutStructureJsonTest {
    private val at = Instants.ofEpochSecond(1768039200, 0)

    private fun tick(seconds: Long) =
        GymExecution.Tick(
            "c",
            seconds * 1000,
            Instants.ofEpochSecond(at.getEpochSecond() + seconds, 0),
        )

    private fun slot(id: String, exercise: String, target: GymWorkoutDefinition.Target) =
        GymWorkoutDefinition.Slot(
            id,
            ExerciseCatalog.definition(exercise)!!.exercise(),
            target,
            null,
        )

    private fun execution(): GymExecution {
        val slots =
            listOf(
                slot(
                    "a",
                    "back-squat",
                    GymWorkoutDefinition.Target.ladder(
                        listOf(10, 8, 6).map { GymWorkoutDefinition.LadderStep(it, 65.0) }
                    ),
                ),
                slot(
                    "b",
                    "push-up",
                    GymWorkoutDefinition.Target(1, 10, 10, null, null, null, null, null),
                ),
            )
        val structure =
            WorkoutStructure(
                1800,
                300,
                120,
                listOf(
                    WorkoutBlock("s", "Strength", WorkoutBlock.Kind.SETS, slotIds = listOf("a")),
                    WorkoutBlock(
                        "e",
                        "EMOM",
                        WorkoutBlock.Kind.EMOM,
                        WorkoutBlock.Purpose.FINISHER,
                        listOf("b"),
                        rounds = 3,
                        workSeconds = 60,
                        optional = true,
                    ),
                ),
            )
        val engine =
            GymExecutionEngine.start(
                "x",
                GymExecution.Origin.CUSTOM,
                GymWorkoutDefinition("w", 1, at, "Mixed", slots, structure),
                null,
                Offsets.ofTotalSeconds(0),
                tick(0),
            )
        engine.startBlock("e", tick(5))
        engine.saveSet(
            "b",
            StrengthSession.SetEntry("1", 10, 0.0, null, false, null, null, null),
            tick(20),
        )
        engine.changeBlock(
            engine
                .snapshot()
                .openBlock()!!
                .copy(intervals = listOf(IntervalResult(0, IntervalResult.Outcome.COMPLETED))),
            tick(25),
        )
        return engine.snapshot()
    }

    @Test
    fun openAndFinishedWorkoutsSurviveStorage() {
        val open = execution()
        assertEquals(open, GymExecutionSnapshotJson.decode(GymExecutionSnapshotJson.encode(open)))
        val engine = GymExecutionEngine.recover(open, tick(0))
        engine.resume(tick(1))
        engine.endBlock(BlockOutcome.ABANDONED, 4, tick(2))
        val done = engine.finish(tick(3), 7.0, "Notes", true)
        assertEquals(done, GymExecutionSnapshotJson.decode(GymExecutionSnapshotJson.encode(done)))
        val session = done.completedSession()!!
        val text = StrengthEvidenceJson.encodeAcceptedSession(session)
        assertEquals(session, StrengthEvidenceJson.decodeAcceptedSession(text))
        assertEquals(session, StrengthEvidenceJson.decodeSession(text))
        assertNotEquals(
            PortableLegacyStrengthFingerprint.fingerprint(session),
            PortableLegacyStrengthFingerprint.fingerprint(session.copy(blocks = emptyList())),
        )
    }

    @Test
    fun anOrdinaryWorkoutKeepsItsOriginalFields() {
        val slot =
            slot("a", "push-up", GymWorkoutDefinition.Target(3, 8, 12, null, null, null, 60, null))
        val text =
            FrozenGymWorkoutJson.encode(GymWorkoutDefinition("w", 1, at, "Plain", listOf(slot)))
        for (key in listOf("structure", "ladder", "calories")) assertFalse(key in text)
    }

    @Test
    fun unknownOrIncompleteBlocksAreRefused() {
        val text = WorkoutStructureJson.writeStructure(execution().prescription()!!.structure()!!)
        assertFailsWith<IllegalArgumentException> {
            WorkoutStructureJson.readStructure(text.replaceFirst("\"locked\":false", "\"other\":1"))
        }
        assertFailsWith<IllegalArgumentException> {
            WorkoutStructureJson.readStructure(
                text.replace("EMOM\",\"purpose", "OTHER\",\"purpose")
            )
        }
    }
}
