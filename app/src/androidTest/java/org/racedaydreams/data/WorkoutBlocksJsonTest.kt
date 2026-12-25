package org.racedaydreams.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.portability.BackupManager
import org.racedaydreams.storage.GymExecutionSnapshotJson
import org.racedaydreams.storage.SqliteStructureTemplates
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

    @Test
    fun aCompleteBackupRestoresTemplatesBlocksPartRoundsAndEveryMeasurement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        TestDatabase.reset(context)
        try {
            val gym = SqliteGymExecutionRepository(context)
            val templates = SqliteStructureTemplates(AndroidSqlConnection.forApplication(context))
            fun slot(id: String) =
                GymWorkoutDefinition.Slot(
                    id,
                    ExerciseCatalog.definition(id)!!.exercise(),
                    null,
                    null,
                )
            val machine =
                ExerciseMeasurements.recordedBy(
                    ExerciseCatalog.definition("ski-erg")!!.exercise(),
                    StrengthExercise.MeasurementProfile.DISTANCE,
                )
            val slots =
                listOf(GymWorkoutDefinition.Slot("ski-erg", machine, null, null), slot("push-up"))
            val block =
                WorkoutBlock(
                    "r",
                    "Machine and floor",
                    WorkoutBlock.Kind.TIMED,
                    slotIds = slots.map { it.id() },
                    seconds = 600,
                )
            val structure = WorkoutStructure(1800, 300, 300, listOf(block))
            val definition = GymWorkoutDefinition("w", 1, at, "Mixed", slots, structure)
            gym.saveWorkout(definition, null)
            val template =
                StructureTemplate("t", "Ten minutes", StructureTemplate.emptied(structure), at, at)
            templates.save(template)
            val engine =
                GymExecutionEngine.start(
                    "blocks",
                    GymExecution.Origin.CUSTOM,
                    definition,
                    null,
                    ZoneOffset.UTC,
                    tick(0),
                )
            var stored = gym.start(engine.snapshot())!!
            fun keep() {
                stored = gym.save(engine.snapshot(), stored.revision())!!
            }
            fun ski(calories: Int) =
                GymExecutionSet(
                    "ski-erg",
                    slots[0].exercise(),
                    StrengthSession.SetEntry("ski", 0, 0.0, null, false, null, 250.0, null)
                        .withMeasures(SetMeasures(seconds = 60, calories = calories)),
                )
            engine.startBlock("r", tick(1))
            keep()
            engine.saveRound(
                listOf(
                    ski(14),
                    GymExecutionSet(
                        "push-up",
                        slots[1].exercise(),
                        StrengthSession.SetEntry("push", 12, 0.0, null, false, null, null, null),
                    ),
                ),
                tick(90),
            )
            keep()
            engine.editSet(ski(15), tick(100))
            keep()
            engine.endBlock(BlockOutcome.PARTIAL, 5, tick(400))
            keep()
            val done = gym.finish(engine.finish(tick(410), null, null, true), stored.revision())!!

            val manager = BackupManager(context, SqliteBackupRepository(context))
            val file = ByteArrayOutputStream()
            manager.exportTo(file)
            templates.delete("t")
            manager.restoreFrom(ByteArrayInputStream(file.toByteArray()))

            assertEquals(listOf(template), templates.all())
            assertEquals(definition, gym.workout("w", 1))
            assertEquals(done.execution(), gym.load("blocks")!!.execution())
            val session = CoachingStore(context).strength().single()
            assertEquals(done.execution().completedSession(), session)
            val record = session.blocks().single()
            assertEquals(BlockOutcome.PARTIAL, record.outcome)
            assertEquals(1, record.rounds)
            val effort = session.exercises().first().sets().single()
            assertEquals(15, effort.measures()!!.calories)
            assertEquals(250.0, effort.distanceMetres()!!, 0.0)
        } finally {
            TestDatabase.reset(context)
        }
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
