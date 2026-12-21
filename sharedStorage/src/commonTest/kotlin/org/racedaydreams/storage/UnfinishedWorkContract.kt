package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.presentation.BackupText
import org.racedaydreams.domain.presentation.UnfinishedWork
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * UX26-005. Saves after every step as the app does, then reads through a new instance, so each
 * persistence boundary is checked rather than only the final state.
 */
abstract class UnfinishedWorkContract {
    protected abstract fun database(): SqlDatabase

    private val at = Instants.ofEpochSecond(1_795_000_000)
    private val utc = Offsets.ofTotalSeconds(0)
    private val flash =
        ClimbingProblem("p", ClimbingGrade(GradeSystem.V_SCALE, "V4"), 1, ClimbOutcome.FLASH)

    private fun tick(ms: Long) =
        GymExecution.Tick("boot", ms, Instants.ofEpochSecond(at.getEpochSecond() + ms / 1000))

    private fun storage(block: (SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "unfinished-test")
            }
            block(db)
        } finally {
            db.close()
        }
    }

    private fun read(db: SqlDatabase, recording: Boolean = false) =
        SqliteUnfinishedWork(db) { recording }.read()

    @Test fun nothingUnfinishedShowsNothing() = storage { assertEquals(emptyList(), read(it)) }

    @Test
    fun anInterruptedRunAppearsUntilItIsDiscarded() = storage { db ->
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 1_000, null, null)
        assertTrue(read(db, recording = true).single().live)
        staging.markRecoverable()
        val item = read(db).single()
        assertEquals(UnfinishedWork.Kind.RUN, item.kind)
        assertFalse(item.live)
        assertEquals("Unfinished run", item.heading())
        assertTrue(staging.discardRecovery(staging.unfinished()!!))
        assertEquals(emptyList(), read(db))
    }

    @Test
    fun aWorkoutCountsEachSavedSetAndClearsWhenFinished() = storage { db ->
        val store =
            SqliteGymExecutions(db, { tick(10_000).wallTime() }, PortableLegacyStrengthFingerprint)
        val engine =
            GymExecutionEngine.start("gym", GymExecution.Origin.FREE, null, null, utc, tick(0))
        var revision = store.start(engine.snapshot()).revision()
        assertEquals(0, read(db).single().items)
        val bench = ExerciseCatalog.definition("bench-press")!!.exercise()
        engine.addExercises(listOf(GymWorkoutDefinition.Slot("a", bench, null, null)), tick(10))
        revision = store.save(engine.snapshot(), revision).revision()
        for (n in 1..2) {
            engine.saveSet(
                "a",
                StrengthSession.SetEntry("s$n", 6, 80.0, null, false, null, null, null),
                tick(n * 1000L),
            )
            revision = store.save(engine.snapshot(), revision).revision()
            assertEquals(n, read(db).single().items)
        }
        store.finish(engine.finish(tick(5000), null, "", true), revision)
        assertEquals(emptyList(), read(db))
        assertEquals(BackupText.Counts(0, 1, 0), SqliteHistoryCounts(db).read())
    }

    @Test
    fun severalKindsKeepOneOrderAndLeaveOneAtATime() = storage { db ->
        val climbs = SqliteClimbing(db)
        val draft = ClimbingDraft("live", at, utc, null, "", "", listOf(flash))
        climbs.saveDraft(draft)
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 0, null, null)
        staging.markRecoverable()
        assertEquals(
            listOf(UnfinishedWork.Kind.RUN, UnfinishedWork.Kind.BOULDERING),
            read(db).map { it.kind },
        )
        climbs.finish(draft.toSession(3000))
        assertEquals(listOf(UnfinishedWork.Kind.RUN), read(db).map { it.kind })
        assertEquals(1, SqliteHistoryCounts(db).read().boulderingSessions)
    }

    /** UX26-034: typed text, including text that would not save yet, survives each write. */
    @Test
    fun aSetupDraftIsAnOrdinarySettingThatEachWriteReplaces() = storage { db ->
        for (text in listOf("1", "12", "12.")) {
            SqliteSettings(db).putSetting("baseline.draft", text)
            assertEquals(text, SqliteSettings(db).getSetting("baseline.draft"))
        }
        SqliteSettings(db).removeSetting("baseline.draft")
        assertNull(SqliteSettings(db).getSetting("baseline.draft"))
    }
}
