package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.StrengthProgrammingRepository.Owner
import org.racedaydreams.domain.strength.StrengthProgrammingRepository.Reference
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.SqliteStrengthProgramming.OlderBlock

/** 0.36: every kind of older block, on the real database, before and after conversion. */
abstract class OlderBlockConversionContract {
    protected abstract fun database(): SqlDatabase

    private val at = LegacyGymArchiveFixtures.at
    private val start = LegacyGymArchiveFixtures.start
    private val later = Instants.ofEpochSecond(at.getEpochSecond() + 86400, 0)

    private fun <T> storage(block: (SqlDatabase) -> T): T {
        val db = database()
        try {
            ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(at.toString(), "older") }
            return block(db)
        } finally {
            db.close()
        }
    }

    private fun older(db: SqlDatabase) = SqliteLegacyGymProgrammes(db, { at }, { "decision" })

    private fun current(db: SqlDatabase) = SqliteStrengthProgramming(db, { later }, { start })

    private fun lift(id: String, sets: Int = 3, load: Double? = null) =
        GymProgramme.Prescription(id, sets, 6, 8, null, null, 6, 8, 120, "Advice for $id", load)

    private fun session(id: String, day: Long, vararg lifts: GymProgramme.Prescription) =
        GymProgramme.Session(id, start.plusDays(day), "Session $id", lifts.toList(), "Why $id.")

    /** Moved to another weekday, one week skipped, one exercise twice, timed and carried work. */
    private fun edited(version: Int, id: String = "programme"): GymProgramme {
        val base = LegacyGymArchiveFixtures.programme(version, id)
        return base.copy(
            reason = "Runner moved one strength session",
            sessions =
                listOf(
                    session("a", 0, lift("bench-press", 3, 82.25), lift("plank").timed()),
                    session("b", 9, lift("back-squat", 4, 100.0), lift("push-up")),
                    session("c", 21, lift("dumbbell-row", 3, 24.0), lift("dumbbell-row", 2, 20.0)),
                    session("d", 28, lift("farmers-carry").carried()),
                ),
        )
    }

    private fun GymProgramme.Prescription.timed() =
        copy(minimumReps = 0, maximumReps = 0, seconds = 45)

    private fun GymProgramme.Prescription.carried() =
        copy(minimumReps = 0, maximumReps = 0, metres = 30.0)

    private fun saved(db: SqlDatabase, vararg versions: GymProgramme) {
        val store = older(db)
        versions.forEach(store::save)
    }

    private fun assertSame(before: GymProgramme, after: StrengthProgramme) {
        assertEquals(OlderProgrammes.convertedId(before.id()), after.id())
        assertEquals(before.createdAt(), after.createdAt())
        assertEquals(before.reason(), after.reason())
        assertEquals(before.tradeoffs(), after.tradeoffs())
        assertEquals(before.start(), after.start())
        assertTrue(after.end().toEpochDay() >= before.end().toEpochDay())
        val old = before.settings()
        val new = after.settings()
        assertEquals(
            listOf(old.goal(), old.priority(), old.experience(), old.days(), old.frequency()),
            listOf(new.goal(), new.priority(), new.experience(), new.days(), new.frequency()),
        )
        assertEquals(old.minutes(), new.sessionMinutes())
        assertEquals(before.sessions().map { it.id() }, after.workouts().map { it.id() })
        for ((from, to) in before.sessions().zip(after.workouts())) {
            assertEquals(from.date(), to.date())
            assertEquals(from.title(), to.definition().title())
            assertTrue(from.explanation() in to.notes().orEmpty())
            // The same workout the athlete would have started before the update.
            val started = GymWorkoutAdapter.fromProgramme(before, from.id()).definition()
            assertEquals(started.slots(), to.definition().slots())
            for (e in from.exercises()) assertTrue(e.intent() in to.notes().orEmpty())
        }
    }

    @Test
    fun anActiveBlockContinuesExactlyAndTheOriginalStays() = storage { db ->
        val block = LegacyGymArchiveFixtures.programme()
        saved(db, block)
        assertEquals(OlderBlock.CONVERTED, current(db).convertOlder())
        val reference = current(db).currentReference()!!
        assertEquals(Reference(Owner.AUTHORED, "converted:programme", 1), reference)
        assertSame(block, current(db).programme(reference.id(), 1)!!)
        assertNull(older(db).current())
        assertEquals(listOf(block), older(db).versions())
    }

    @Test
    fun editsSkippedWeeksAndUnusualSessionsAreKept() = storage { db ->
        val block = edited(2)
        saved(db, LegacyGymArchiveFixtures.programme(), block)
        assertEquals(OlderBlock.CONVERTED, current(db).convertOlder())
        assertSame(block, current(db).programme("converted:programme", 1)!!)
        assertEquals(2, older(db).versions().size)
    }

    @Test
    fun convertingAgainOrAfterARestartDoesNothing() = storage { db ->
        saved(db, edited(1))
        assertEquals(OlderBlock.CONVERTED, current(db).convertOlder())
        val after = db.query("SELECT * FROM strength_programme_sessions ORDER BY position")
        val decisions = current(db).decisions()
        repeat(2) { assertEquals(OlderBlock.NONE, current(db).convertOlder()) }
        assertEquals(after, db.query("SELECT * FROM strength_programme_sessions ORDER BY position"))
        assertEquals(decisions, current(db).decisions())
    }

    @Test
    fun theSameBlockAlwaysGivesTheSameProgramme() {
        fun converted() = storage { db ->
            saved(db, edited(1))
            current(db).convertOlder()
            current(db).programme("converted:programme", 1) to current(db).decisions()
        }
        assertEquals(converted(), converted())
    }

    @Test
    fun aBlockWithNothingLeftIsClosedAndAStoppedOneIsLeftAlone() = storage { db ->
        saved(db, LegacyGymArchiveFixtures.programme().copy(sessions = emptyList()))
        assertEquals(OlderBlock.CLOSED, current(db).convertOlder())
        assertNull(current(db).currentReference())
        assertEquals(1, older(db).versions().size)
        val stopped = LegacyGymArchiveFixtures.programme(id = "second")
        saved(db, stopped)
        older(db).disable()
        assertEquals(OlderBlock.NONE, current(db).convertOlder())
        assertNull(current(db).currentReference())
        assertTrue(stopped in older(db).versions())
    }

    @Test
    fun aFailureChangesNothingAndCanBeTriedAgain() = storage { db ->
        val block = edited(1)
        saved(db, block)
        db.execute(
            "CREATE TRIGGER full_disk BEFORE INSERT ON strength_programme_current BEGIN SELECT RAISE(ABORT,'disk'); END"
        )
        assertEquals(OlderBlock.KEPT, current(db).convertOlder())
        assertEquals(block, older(db).current())
        assertEquals(Owner.LEGACY, current(db).currentReference()!!.owner())
        for (table in listOf("revisions", "blocks", "sessions", "decisions", "current")) assertTrue(
            db.query("SELECT 1 FROM strength_programme_$table").isEmpty(),
            table,
        )
        db.execute("DROP TRIGGER full_disk")
        assertEquals(OlderBlock.CONVERTED, current(db).convertOlder())
        assertSame(block, current(db).programme("converted:programme", 1)!!)
    }

    @Test
    fun anExerciseThatNoLongerExistsLeavesTheBlockAsItWas() = storage { db ->
        val block =
            LegacyGymArchiveFixtures.programme()
                .copy(sessions = listOf(session("a", 0, lift("no-such-exercise"))))
        saved(db, block)
        assertEquals(OlderBlock.KEPT, current(db).convertOlder())
        assertEquals(block, older(db).current())
    }

    @Test
    fun finishedSessionsStayFinishedAndProtected() = storage { db ->
        val block = edited(3)
        saved(db, *listOf(1, 2).map(::edited).toTypedArray(), block)
        // Finished under the second version, before the update.
        db.execute("PRAGMA foreign_keys = OFF")
        db.execute(
            "INSERT INTO strength_association_targets(actual_id,programme_key,session_id,planned_date,decision_id) VALUES('done','programme:v2','a',?,NULL)",
            listOf(SqlValue.Text(start.toString())),
        )
        current(db).convertOlder()
        assertEquals(setOf("a"), completedGymSessions(db, "converted:programme"))
        assertEquals(setOf("a"), completedGymSessions(db, "programme"))
        assertTrue(completedGymSessions(db, "converted:programme", recordedOnly = true).isEmpty())
        assertTrue(OlderProgrammes.counts("programme:v2", "converted:programme", 1))
        assertFalse(OlderProgrammes.counts("other:v2", "converted:programme", 1))
        assertFalse(OlderProgrammes.counts("converted:programme:v2", "converted:programme", 1))
    }

    @Test
    fun aConvertedProgrammeCanBeChangedLikeAnyOther() = storage { db ->
        saved(db, edited(1))
        current(db).convertOlder()
        val reference = current(db).currentReference()!!
        val before = current(db).programme(reference.id(), 1)!!
        val block = before.blocks().single()
        // Moves one session. The others keep their days, even off the usual ones.
        val moved =
            block.workouts().map { if (it.id() == "d") it.copy(date = start.plusDays(35)) else it }
        val after =
            before.copy(
                revision = 2,
                parentRevision = 1,
                createdAt = later,
                blocks = listOf(block.copy(workouts = moved)),
                reason = "Moved",
            )
        current(db).activate(after, reference, "move", emptyList())
        assertEquals(2, current(db).currentReference()!!.revision())
        assertEquals(after, current(db).programme(reference.id(), 2))
    }

    @Test
    fun aBackupFromAnEarlierVersionIsConvertedWhenRestored() {
        val block = edited(2)
        val bytes = storage { db ->
            saved(db, LegacyGymArchiveFixtures.programme(), block)
            SqliteApplicationBackup(db).encode(at)
        }
        storage { target ->
            SqliteApplicationBackupRestore(target) { "epoch" }.replace(bytes)
            assertSame(block, current(target).programme("converted:programme", 1)!!)
            assertEquals(2, older(target).versions().size)
            // And the new backup, holding both, restores to the same thing.
            val again = SqliteApplicationBackup(target).encode(at)
            storage { third ->
                SqliteApplicationBackupRestore(third) { "epoch" }.replace(again)
                assertEquals(
                    current(target).programme("converted:programme", 1),
                    current(third).programme("converted:programme", 1),
                )
                assertEquals(current(target).decisions(), current(third).decisions())
                // A restore lists versions in the other order; the content is what matters.
                assertEquals(older(target).versions().toSet(), older(third).versions().toSet())
            }
        }
    }

    @Test
    fun someoneWithBothKindsKeepsBoth() = storage { db ->
        saved(db, LegacyGymArchiveFixtures.programme(id = "first"))
        current(db).convertOlder()
        current(db).stop(current(db).currentReference()!!, "stop")
        saved(db, edited(1, "second"))
        assertEquals(OlderBlock.CONVERTED, current(db).convertOlder())
        assertEquals("converted:second", current(db).currentReference()!!.id())
        assertEquals(2, current(db).versions(10, 0).size)
        SqliteApplicationBackup(db).snapshot()
        Unit
    }
}
