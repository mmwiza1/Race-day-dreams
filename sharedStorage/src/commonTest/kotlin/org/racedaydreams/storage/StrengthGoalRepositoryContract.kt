package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.StrengthGoal.Priority
import org.racedaydreams.domain.strength.StrengthGoal.Status
import org.racedaydreams.domain.time.*

/** 0.33 strength goals on each platform's real SQLite. */
abstract class StrengthGoalRepositoryContract {
    abstract fun database(): SqlDatabase

    private val at = Instants.ofEpochSecond(1_795_000_000)

    private fun later(n: Long) = Instants.ofEpochSecond(1_795_000_000 + n)

    private fun storage(block: (SqliteStrengthGoals, SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "goal-test")
            }
            block(SqliteStrengthGoals(db), db)
        } finally {
            db.close()
        }
    }

    private val squat =
        StrengthGoal(
            "squat",
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            StrengthGoalTarget.Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10),
            Priority.PRIMARY,
            at,
            Offsets.ofTotalSeconds(3600),
            CalendarDates.of(2027, 12, 1),
            sessionsPerWeek = 2,
            note = "Before the \"spring\" races",
        )

    private fun goal(
        id: String,
        kind: StrengthGoalKind,
        target: StrengthGoalTarget,
        priority: Priority = Priority.SECONDARY,
    ) = StrengthGoal(id, kind, target, priority, at, Offsets.ofTotalSeconds(0))

    private val muscle =
        goal(
            "muscle",
            StrengthGoalKind.MUSCLE,
            StrengthGoalTarget.Muscles(
                setOf(ExerciseMetadata.BodyArea.CHEST, ExerciseMetadata.BodyArea.LATS)
            ),
        )
    private val weeks =
        goal("weeks", StrengthGoalKind.CONSISTENCY, StrengthGoalTarget.Consistency(3, 12))
    private val hold =
        goal("hold", StrengthGoalKind.HOLD, StrengthGoalTarget.Performance("plank", seconds = 180))

    @Test
    fun everyKindStatusAndChangeReadsBackExactlyAndSurvivesABackup() = storage { store, _ ->
        store.save(squat, at)
        store.save(muscle, at)
        store.save(
            weeks.edited(later(5), target = StrengthGoalTarget.Consistency(2, 8)).paused(later(6)),
            at,
        )
        val result =
            StrengthGoalResult(later(9), CalendarDates.of(2026, 11, 19), "w", "s", null, null, 181)
        store.save(hold.completed(later(10), result), at)
        store.save(
            goal("general", StrengthGoalKind.GENERAL_STRENGTH, StrengthGoalTarget.None)
                .archived(later(11)),
            at,
        )
        val saved = store.goals()
        assertEquals(5, saved.all.size)
        assertEquals(squat, saved.find("squat"))
        assertEquals(result, saved.find("hold")!!.result)
        assertEquals(StrengthGoalTarget.Consistency(3, 12), saved.find("weeks")!!.changes[0].target)
        val section = StrengthGoalArchiveJson.element(saved)
        storage { other, _ ->
            other.replaceFromBackup(StrengthGoalArchiveJson.decode(section))
            assertEquals(saved.all, other.goals().all)
        }
    }

    @Test
    fun aNewMainGoalMovesTheOldOneDownAndKeepsItsHistory() = storage { store, _ ->
        store.save(squat, at)
        store.save(hold.copy(priority = Priority.PRIMARY), later(3))
        val goals = store.goals()
        assertEquals("hold", goals.primary?.id)
        val old = goals.find("squat")!!
        assertEquals(Priority.SECONDARY, old.priority)
        assertEquals(Priority.PRIMARY, old.changes.single().priority)
        assertEquals(squat.target, old.target)
    }

    @Test
    fun replacingAGoalArchivesItAndDeletingTouchesOnlyThatGoal() = storage { store, db ->
        store.save(squat, at)
        store.replaceGoal("squat", hold.copy(priority = Priority.PRIMARY), later(4))
        assertEquals(Status.ARCHIVED, store.goals().find("squat")!!.status)
        assertEquals(
            StrengthGoal.ChangeKind.REPLACED,
            store.goals().find("squat")!!.changes.last().kind,
        )
        store.delete("hold")
        assertEquals(listOf("squat"), store.goals().all.map { it.id })
        assertEquals(1, db.query("SELECT id FROM strength_goals").size)
    }

    @Test
    fun aRejectedSaveChangesNothing() = storage { store, _ ->
        for (n in 1..StrengthGoals.MAX_ACTIVE) store.save(hold.copy(id = "h$n"), at)
        val before = store.goals().all
        assertFailsWith<IllegalArgumentException> { store.save(muscle, at) }
        assertEquals(before, store.goals().all)
    }

    @Test
    fun aDamagedGoalIsRefusedRatherThanGuessed() {
        val good = StrengthGoalArchiveJson.goal(squat)
        assertEquals(squat, StrengthGoalArchiveJson.goal(good))
        for (bad in
            listOf(
                JsonObject(good - "note"),
                JsonObject(good + ("extra" to JsonPrimitive(1))),
                JsonObject(good + ("version" to JsonPrimitive(2))),
                JsonObject(good + ("kind" to JsonPrimitive("HYROX"))),
                JsonObject(good + ("kind" to JsonPrimitive("HOLD"))),
            )) assertFails { StrengthGoalArchiveJson.goal(bad) }
        assertTrue(StrengthGoalArchiveJson.decode(null).all.isEmpty())
    }
}
