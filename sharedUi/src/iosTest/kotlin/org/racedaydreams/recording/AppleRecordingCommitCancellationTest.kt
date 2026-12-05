package org.racedaydreams.recording

import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.activity.RecordingQualityLevel
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.storage.AppleApplicationDatabase
import org.racedaydreams.storage.SqliteActivities

/** Native SQLite and coroutine handoff probe, independent of Core Location authorization. */
class AppleRecordingCommitCancellationTest {
    private class HeldIo : CoroutineDispatcher() {
        private var work: Runnable? = null

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            check(work == null)
            work = block
        }

        fun release() {
            val block = checkNotNull(work)
            work = null
            block.run()
        }
    }

    @Test
    fun cancellationBeforeAndAfterCommitDistinguishesStagedEvidenceFromTheDurableResult() =
        runBlocking {
            val database = AppleApplicationDatabase.open(":memory:")
            try {
                val now = Instants.ofEpochSecond(1_800_000_000L)
                val repository = SqliteRecordingStageRepository(database, { now }, { "unused" })
                val activities = SqliteActivities(database) { now }
                repository.start("cancel-probe", now, 1_000L, null, null)
                val staged = assertNotNull(repository.unfinished())

                // The caller suspends at the same IO dispatch used by AppleRunRecorder.finish.
                val beforeIo = HeldIo()
                var finished = false
                val before =
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        withContext(beforeIo) { repository.finishTimeOnly(staged, 0L, false) }
                        finished = true
                    }
                before.cancel()
                beforeIo.release()
                before.join()
                assertFalse(finished)
                assertEquals(staged, repository.unfinished())
                assertTrue(activities.activitySummaries().isEmpty())

                val afterIo = HeldIo()
                val after =
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        withContext(afterIo) { repository.finishTimeOnly(staged, 0L, false) }
                        finished = true
                    }
                afterIo.release()
                // IO returned the value to the blocked caller's loop, but it has not resumed yet.
                val committed = activities.activitySummaries().single()
                assertFalse(finished)
                after.cancel()
                after.join()
                assertFalse(finished)
                assertNull(repository.unfinished())
                assertEquals(committed.id(), repository.finishTimeOnly(staged, 0L, false))
                assertEquals(listOf(committed.id()), activities.activitySummaries().map { it.id() })
                assertEquals(RecordingQualityLevel.TIME_ONLY, committed.recordingQuality()?.level)
                assertNull(committed.distanceMetres())
            } finally {
                database.close()
            }
        }
}
