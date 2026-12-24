package org.racedaydreams.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.GymExecutionSnapshotJson
import org.racedaydreams.storage.StrengthEvidenceJson

/** 0.34: the Android backup encoder and the shared one read each other's workouts in blocks. */
@RunWith(AndroidJUnit4::class)
class WorkoutBlocksJsonTest {
    private val at = Instant.parse("2026-01-10T10:00:00Z")

    private fun tick(seconds: Long) = GymExecution.Tick("c", seconds * 1000, at.plusSeconds(seconds))

    @Test
    fun bothEncodersAgreeOnBlocksLaddersAndPartialRounds() {
        val steps = listOf(10, 8, 6).map { GymWorkoutDefinition.LadderStep(it, 62.5) }
        val slots =
            listOf(
                GymWorkoutDefinition.Slot(
                    "a",
                    ExerciseCatalog.definition("back-squat")!!.exercise(),
                    GymWorkoutDefinition.Target.ladder(steps),
                    null,
                ),
                GymWorkoutDefinition.Slot(
                    "b",
                    ExerciseCatalog.definition("push-up")!!.exercise(),
                    null,
                    null,
                ),
            )
        val structure =
            WorkoutStructure(
                1800,
                0,
                0,
                listOf(
                    WorkoutBlock("s", "Squats", WorkoutBlock.Kind.SETS, slotIds = listOf("a")),
                    WorkoutBlock(
                        "r",
                        "AMRAP",
                        WorkoutBlock.Kind.AMRAP,
                        slotIds = listOf("b"),
                        seconds = 300,
                    ),
                ),
            )
        val engine =
            GymExecutionEngine.start(
                "x",
                GymExecution.Origin.CUSTOM,
                GymWorkoutDefinition("w", 1, at, "Mixed", slots, structure),
                null,
                ZoneOffset.UTC,
                tick(0),
            )
        engine.startBlock("r", tick(1))
        engine.saveRound(
            listOf(
                GymExecutionSet(
                    "b",
                    slots[1].exercise(),
                    StrengthSession.SetEntry("1", 12, 0.0, null, false, null, null, null),
                )
            ),
            tick(30),
        )
        check(engine.snapshot())
        engine.endBlock(BlockOutcome.COMPLETED, 5, tick(400))
        val done = engine.finish(tick(410), null, null, true)
        check(done)
        val session = done.completedSession()!!
        val java = CoachingJson.strength(session).toString()
        assertEquals(session, StrengthEvidenceJson.decodeSession(java))
        assertEquals(
            session,
            GymAcceptedActualJson.read(
                JSONObject(StrengthEvidenceJson.encodeAcceptedSession(session))
            ),
        )
    }

    private fun check(execution: GymExecution) {
        assertEquals(
            execution,
            GymExecutionSnapshotJson.decode(GymExecutionJson.write(execution)),
        )
        assertEquals(
            execution,
            GymExecutionJson.read(GymExecutionSnapshotJson.encode(execution)),
        )
    }
}
