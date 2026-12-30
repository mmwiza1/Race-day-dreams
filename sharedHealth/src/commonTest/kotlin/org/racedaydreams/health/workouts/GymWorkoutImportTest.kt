package org.racedaydreams.health.workouts

import kotlin.test.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.domain.workouts.WorkoutMeasures.Kind

class GymWorkoutImportTest {
    private val clock = Instants.ofEpochSecond(1_797_800_400) // 20 Dec 2026, 21:00 UTC
    private val utc = LocalZone { Offsets.ofTotalSeconds(0) }

    private class Memory : ImportedWorkoutStore {
        var rows = listOf<ImportedWorkout>()
        var saved: WorkoutImportState? = null
        var full = false

        override fun state() = saved

        override fun all() = rows

        override fun commit(change: WorkoutChange, state: WorkoutImportState) {
            if (full) error("disk full")
            val touched = rows.filter { it.answers != ImportedAnswers.NONE }.map { it.id }.toSet()
            val result = ImportedWorkoutMerge.of(rows, change, touched)
            val changed = result.save.map { it.id }.toSet()
            rows = rows.filterNot { it.id in result.delete || it.id in changed } + result.save
            saved = state
        }

        override fun note(state: WorkoutImportState) {
            saved = state
        }

        override fun answer(id: String, answers: ImportedAnswers) {
            rows = rows.map { if (it.id == id) it.copy(answers = answers) else it }
        }

        override fun forget() = Unit
    }

    private inner class Provider : GymWorkoutSource {
        override val subsystem = "health_connect"
        var access = HealthAccess.ALLOWED
        val records = linkedMapOf<String, SourceWorkout>()
        var next: GymChanges? = null
        var changesError: Exception? = null
        var readError: Exception? = null
        var days = 29L
        var reads = 0
        var asked = listOf<String>()

        override suspend fun access() = access

        override suspend fun measures() = Kind.entries.associateWith { HealthAccess.ALLOWED }

        override suspend fun earliest() =
            Instants.ofEpochSecond(clock.getEpochSecond() - days * 86_400)

        override suspend fun read(from: Instant): GymRead {
            reads++
            readError?.let { throw it }
            return GymRead(records.values.toList(), 1, "marker-$reads")
        }

        override suspend fun changes(cursor: String): GymChanges {
            changesError?.let { throw it }
            return next ?: GymChanges.Records(emptyList(), emptySet(), "$cursor+")
        }

        override suspend fun again(recordIds: List<String>): List<SourceWorkout> {
            asked = recordIds
            return recordIds.mapNotNull { records[it] }
        }
    }

    private val store = Memory()
    private val provider = Provider()
    private val import = GymWorkoutImport(provider, store, { clock }, utc)

    private fun workout(
        record: String,
        hoursAgo: Long = 5,
        beats: Int? = null,
        unread: Set<Kind> = emptySet(),
        interrupted: Boolean = false,
    ): SourceWorkout {
        val start = clock.getEpochSecond() - hoursAgo * 3600
        return SourceWorkout(
            ImportedWorkout(
                ImportedWorkouts.id("hc", record),
                "hc",
                record,
                "org.example.watch",
                "Example watch",
                ImportedKind.STRENGTH,
                "STRENGTH_TRAINING",
                null,
                Instants.ofEpochSecond(start),
                Instants.ofEpochSecond(start + 2400),
                0,
                WorkoutMeasures.of(
                    2400,
                    heart = beats?.let { b -> (0..20).map { HeartSample(it * 60, b) } }.orEmpty(),
                ),
            ),
            unread,
            interrupted,
        )
    }

    private fun give(vararg workouts: SourceWorkout) =
        workouts.forEach { provider.records[it.workout.recordId] = it }

    @Test
    fun importingTwiceAddsNothing() = runTest {
        give(workout("a"), workout("b", 30))
        val first = import.run()
        assertEquals(HealthImportOutcome.IMPORTED, first.outcome)
        assertEquals(2 to 1, first.imported to first.skipped)
        import.run()
        import.run(readAgain = true)
        assertEquals(2, store.rows.size)
    }

    @Test
    fun withoutPermissionNothingIsReadAndNothingIsLost() = runTest {
        give(workout("a"))
        import.run()
        provider.access = HealthAccess.NOT_ALLOWED
        val refused = import.run()
        assertEquals(HealthImportOutcome.NOT_ALLOWED, refused.outcome)
        assertEquals("marker-1", refused.cursor)
        assertEquals(1, provider.reads)
        assertEquals(1, store.rows.size)
    }

    @Test
    fun anExpiredOrRejectedMarkerReadsThePeriodAgain() = runTest {
        give(workout("a"))
        import.run()
        give(workout("b", 3))
        provider.next = GymChanges.Expired
        assertEquals(1, import.run().recovered)
        assertEquals(2, store.rows.size)
        provider.changesError = IllegalArgumentException("bad token")
        give(workout("c", 1))
        assertEquals(2, import.run().recovered)
        assertEquals(3, store.rows.size)
    }

    @Test
    fun aFailureKeepsTheWorkoutsAndTheMarker() = runTest {
        give(workout("a"))
        import.run()
        // What Health Connect does when the app leaves the screen halfway.
        provider.changesError = IllegalStateException("must be in the foreground")
        provider.readError = provider.changesError
        val failed = import.run()
        assertEquals(HealthImportOutcome.FAILED, failed.outcome)
        assertEquals("IllegalStateException", failed.failure)
        assertEquals("marker-1", failed.cursor)
        assertEquals(1, store.rows.size)
        provider.changesError = null
        provider.readError = null
        assertEquals(HealthImportOutcome.IMPORTED, import.run().outcome)
    }

    @Test
    fun aFullDiskSavesNeitherWorkoutsNorMarker() = runTest {
        give(workout("a"))
        store.full = true
        assertEquals(HealthImportOutcome.FAILED, import.run().outcome)
        assertNull(store.saved?.cursor)
        assertTrue(store.rows.isEmpty())
    }

    @Test
    fun stoppingIsNotAFailure() = runTest {
        provider.readError = CancellationException("closed")
        assertFailsWith<CancellationException> { import.run() }
        assertNull(store.saved)
    }

    @Test
    fun aBrokenHeartRateDoesNotStopTheWorkoutAndIsTriedAgain() = runTest {
        give(workout("a", unread = setOf(Kind.HEART_RATE), interrupted = true))
        val first = import.run()
        assertEquals(HealthImportOutcome.IMPORTED, first.outcome)
        assertEquals(GymWorkoutImport.LATER, first.failure)
        assertNull(first.cursor)
        assertNull(store.rows.single().measures.averageHeartRate)
        give(workout("a", beats = 120))
        assertNull(import.run().failure)
        assertEquals(120.0, store.rows.single().measures.averageHeartRate)
    }

    @Test
    fun heartRateThatArrivesLaterIsAddedToARecentWorkoutOnly() = runTest {
        give(workout("new"), workout("old", 24 * 6))
        import.run()
        give(workout("new", beats = 118))
        import.run()
        assertEquals(listOf("new"), provider.asked)
        val rows = store.rows.associateBy { it.recordId }
        assertEquals(118.0, rows.getValue("new").measures.averageHeartRate)
    }

    @Test
    fun refusedHeartRateLaterKeepsWhatWasRead() = runTest {
        give(workout("a", beats = 120))
        import.run()
        give(workout("a", unread = setOf(Kind.HEART_RATE)))
        import.run(readAgain = true)
        assertEquals(120.0, store.rows.single().measures.averageHeartRate)
    }

    @Test
    fun aWorkoutDeletedAtTheSourceGoesUnlessSomethingWasAdded() = runTest {
        give(workout("plain"), workout("answered", 30))
        import.run()
        val answered = store.rows.first { it.recordId == "answered" }
        store.answer(answered.id, ImportedAnswers(kind = ImportedKind.CIRCUIT))
        provider.records.clear()
        provider.next = GymChanges.Records(emptyList(), setOf("plain", "answered"), "next")
        assertEquals(2, import.run().removed)
        assertEquals("answered", store.rows.single().recordId)
        assertTrue(store.rows.single().goneAtSource)
    }

    @Test
    fun whereRefusalIsHiddenAMissingWorkoutIsNotADeletedOne() = runTest {
        give(workout("a"))
        provider.access = HealthAccess.HIDDEN
        import.run()
        provider.records.clear()
        import.run(readAgain = true)
        assertEquals(1, store.rows.size)
        provider.access = HealthAccess.ALLOWED
        import.run(readAgain = true)
        assertTrue(store.rows.isEmpty())
    }

    @Test
    fun allowingOlderHistoryReadsFurtherBack() = runTest {
        import.run()
        provider.days = 84
        give(workout("older", 24 * 60))
        import.run()
        assertEquals(2, provider.reads)
        assertEquals(1, store.rows.size)
    }
}
