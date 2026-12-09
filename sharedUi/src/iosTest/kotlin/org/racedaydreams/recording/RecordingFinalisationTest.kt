package org.racedaydreams.recording

import kotlin.coroutines.CoroutineContext
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.storage.AppleApplicationDatabase
import org.racedaydreams.storage.SqlValue
import org.racedaydreams.storage.SqliteActivities

/**
 * 6D, H22-05: the session-owned Finish & save on the real SQLite staging and finalisation path. The
 * IO hop is held and released by hand (no sleeps), so each test chooses exactly where the screen,
 * the session or the commit is interrupted.
 */
class RecordingFinalisationTest {
    /** The IO dispatcher AppleRunRecorder hops to, held until released. */
    private class HeldIo : CoroutineDispatcher() {
        private val work = ArrayDeque<Runnable>()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            work.addLast(block)
        }

        val waiting: Boolean
            get() = work.isNotEmpty()

        fun release() {
            work.removeFirst().run()
        }
    }

    private val database = AppleApplicationDatabase.open(":memory:")
    private val now = Instants.ofEpochSecond(1_800_000_000L)
    private val repository = SqliteRecordingStageRepository(database, { now }, { "unused" })
    private val activities = SqliteActivities(database) { now }
    private val io = HeldIo()
    /** The recording session's scope (AppleCoachSession's owner). */
    private val session = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val finalisation = RecordingFinalisation(session)
    private var commits = 0

    @AfterTest
    fun close() {
        session.cancel()
        database.close()
    }

    private fun staged(id: String = "run-1", execution: String? = null): RecordingStageSession {
        repository.start(id, now, 1_000L, execution, null)
        return assertNotNull(repository.unfinished())
    }

    /** The recorder's commit: the same IO hop and the repository's idempotent time-only finish. */
    private fun commit(staged: RecordingStageSession, fail: () -> Boolean = { false }) = suspend {
        commits++
        withContext(io) {
            check(!fail()) { "Disk full" }
            repository.finishTimeOnly(staged, 60_000L, false)
        }
    }

    private fun integrity() {
        assertEquals(
            listOf(listOf<SqlValue>(SqlValue.Text("ok"))),
            database.query("PRAGMA integrity_check"),
        )
        assertTrue(database.query("PRAGMA foreign_key_check").isEmpty())
    }

    @Test
    fun theScreenGoingAwayDuringAnAcceptedFinishNeitherCancelsNorRepeatsTheSave() = runBlocking {
        val run = staged()
        // The recording screen's own scope asks for the finish, then is disposed.
        val screen = Job()
        CoroutineScope(screen + Dispatchers.Unconfined).launch {
            assertTrue(finalisation.request(run.id, commit(run)))
        }
        assertIs<RecordingFinalisation.State.Finishing>(finalisation.state.value)
        screen.cancelAndJoin()
        // A recreated screen and repeated taps ask again while the save is held in IO.
        assertFalse(finalisation.request(run.id, commit(run)))
        assertFalse(finalisation.request(run.id, commit(run)))
        assertTrue(io.waiting)
        io.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        assertEquals(1, commits)
        assertEquals(listOf(saved.activityId), activities.activitySummaries().map { it.id() })
        assertNull(repository.unfinished())
        // Success then a recreated screen: the result is still there to open, and a finish for
        // the saved recording is refused rather than run again.
        assertFalse(finalisation.request(run.id, commit(run)))
        assertEquals(1, commits)
        finalisation.acknowledge(saved.activityId)
        assertEquals(RecordingFinalisation.State.Idle, finalisation.state.value)
        integrity()
    }

    @Test
    fun closingTheSessionBeforeTheCommitStillCompletesItOnceAndCloseWaitsForIt() = runBlocking {
        val run = staged()
        assertTrue(finalisation.request(run.id, commit(run)))
        // A restore or close cancels and joins the session scope while IO is held.
        val owner = checkNotNull(session.coroutineContext[Job])
        owner.cancel()
        assertFalse(owner.isCompleted, "Close must wait for the accepted finish")
        io.release()
        owner.join()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        assertEquals(listOf(saved.activityId), activities.activitySummaries().map { it.id() })
        assertNull(repository.unfinished())
        integrity()
    }

    @Test
    fun cancellationAfterTheCommitButBeforeTheResultStillReportsTheSavedRun() = runBlocking {
        val run = staged()
        var delivered: String? = null
        // The session's own dispatcher, held so the result waits after the commit.
        val main = HeldIo()
        val owner = SupervisorJob()
        val finishing = RecordingFinalisation(CoroutineScope(owner + main))
        assertTrue(finishing.request(run.id, commit(run), afterCommit = { id -> delivered = id }))
        io.release() // Commits; the result now waits to be delivered on the session dispatcher.
        val committed = activities.activitySummaries().single()
        assertIs<RecordingFinalisation.State.Finishing>(finishing.state.value)
        // The session is cancelled between the commit and the result.
        owner.cancel()
        main.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finishing.state.value)
        assertEquals(committed.id(), saved.activityId)
        assertEquals(committed.id(), delivered)
        assertNull(repository.unfinished())
        // A retry of the same staged run returns the same activity, never a second one.
        assertEquals(committed.id(), repository.finishTimeOnly(run, 60_000L, false))
        assertEquals(1, activities.activitySummaries().size)
        integrity()
    }

    @Test
    fun aFailedSaveKeepsTheEvidenceAndARetrySavesItOnce() = runBlocking {
        val run = staged()
        var failing = true
        assertTrue(finalisation.request(run.id, commit(run) { failing }))
        io.release()
        val failed = assertIs<RecordingFinalisation.State.Failed>(finalisation.state.value)
        assertEquals("Disk full", failed.message)
        assertEquals(run, repository.unfinished(), "The staged run must stay for a retry")
        assertTrue(activities.activitySummaries().isEmpty())

        failing = false
        assertTrue(finalisation.request(run.id, commit(run) { failing }), "Retry refused")
        io.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        assertEquals(listOf(saved.activityId), activities.activitySummaries().map { it.id() })
        integrity()
    }

    @Test
    fun aDiagnosticsFailureAfterTheDurableCommitIsNeverReportedAsAFailedSave() = runBlocking {
        val run = staged()
        assertTrue(
            finalisation.request(
                run.id,
                commit(run),
                afterCommit = { error("Diagnostics file unavailable") },
            )
        )
        io.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        assertEquals(listOf(saved.activityId), activities.activitySummaries().map { it.id() })
        integrity()
    }

    @Test
    fun aProcessEndingBeforeTheCommitLeavesTheRunRecoverable() = runBlocking {
        val run = staged()
        assertTrue(finalisation.request(run.id, commit(run)))
        // The process ends here: the held IO work never runs. The next launch's recovery finds
        // the staged run (AppleRunRecorder.restoreInterrupted does exactly this).
        repository.markRecoverable()
        val recovery = assertNotNull(repository.recovery())
        assertEquals(run.id, recovery.session.id)
        assertTrue(activities.activitySummaries().isEmpty())
        val recovered = repository.saveRecovery(recovery.session)
        assertEquals(listOf(recovered), activities.activitySummaries().map { it.id() })
        integrity()
    }

    @Test
    fun theWorkoutContextTravelsWithTheCommittedRunAndItsIdIsRecoverable() = runBlocking {
        val execution = QuickRecordingExecution(1_000.0, null)
        val run = staged(execution = execution.snapshot())
        assertTrue(finalisation.request(run.id, commit(run)))
        io.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        val linked =
            database
                .query(
                    "SELECT payload FROM coach_support WHERE kind='execution' AND id=?",
                    listOf(SqlValue.Text(run.id)),
                )
                .single()
                .single()
        val payload = (linked as SqlValue.Text).value
        assertTrue(
            "\"activityId\":\"${saved.activityId}\"" in payload,
            "The execution context is not linked to the saved run: $payload",
        )
        // The committed ID is recoverable from the staged identity by repeating the finish.
        assertEquals(saved.activityId, repository.finishTimeOnly(run, 60_000L, false))
        integrity()
    }

    @Test
    fun aDifferentRecordingIsAcceptedOnceThePreviousSaveIsAcknowledged() = runBlocking {
        val first = staged("run-1")
        assertTrue(finalisation.request(first.id, commit(first)))
        io.release()
        val saved = assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        finalisation.acknowledge("another-activity")
        assertIs<RecordingFinalisation.State.Saved>(finalisation.state.value)
        finalisation.acknowledge(saved.activityId)
        val second = staged("run-2")
        assertTrue(finalisation.request(second.id, commit(second)))
        io.release()
        assertEquals(2, activities.activitySummaries().size)
        integrity()
    }
}
