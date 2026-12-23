package org.racedaydreams.coach

import java.time.Instant
import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.datetime.Instant as HealthInstant
import org.racedaydreams.coach.application.CoachOperationRunner
import org.racedaydreams.coach.application.HealthCoordinator
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.diagnostics.*
import org.racedaydreams.health.*
import org.racedaydreams.health.body.*
import org.racedaydreams.health.workouts.HealthKitRun
import org.racedaydreams.storage.*

/** 0.31: Apple Health imports over real SQLite; only what the SDK returns is supplied. */
class AppleHealth031Test {
    private var now = Instant.parse("2026-11-17T09:00:00Z")
    private val window =
        BodyReadWindow(
            HealthInstant.parse("2026-08-25T00:00:00Z"),
            HealthInstant.parse("2026-11-17T09:00:00Z"),
        )

    private class Attempts : HealthSyncAttemptStore {
        var saved: HealthSyncAttempt? = null
        var failing = false

        override fun load() = saved

        override fun save(attempt: HealthSyncAttempt) {
            check(!failing) { "preferences unavailable" }
            saved = attempt
        }
    }

    private class Source : AppleHealthReadSource {
        var runs = AppleWorkoutRead(emptyList())
        var weights = emptyList<Double>()
        var failure: Exception? = null
        val windows = mutableListOf<BodyReadWindow>()

        override fun available() = true

        override suspend fun workouts(window: BodyReadWindow): AppleWorkoutRead {
            windows += window
            failure?.let { throw it }
            return runs
        }

        override suspend fun body(window: BodyReadWindow, metrics: Set<BodyMetric>) =
            BodyReadSnapshot(
                window,
                metrics,
                weights.mapIndexed { index, value ->
                    BodyObservation(
                        BodyMetric.WEIGHT_KILOGRAMS,
                        value,
                        HealthInstant.parse("2026-11-16T08:00:00Z"),
                        null,
                        "health-kit",
                        "weight-$index",
                        "scales",
                    )
                },
                ReadCompleteness.VISIBLE_RECORDS_ONLY,
            )
    }

    private inner class World(val db: SqlDatabase, scope: CoroutineScope) {
        val source = Source()
        val attempts = Attempts()
        var metrics = emptySet<BodyMetric>()
        val activities = SqliteActivities(db) { now }

        fun gateway() =
            SharedAppleHealthGateway(
                db,
                activities,
                "own.app",
                source,
                { window },
                { true },
                { metrics },
                { now },
                { error("Imports never allocate athlete decisions.") },
                attempts,
            )

        val gateway = gateway()
        val runner =
            CoachOperationRunner(
                scope,
                { CoachUiState(loading = false, activities = activities.activities()) },
                Dispatchers.Unconfined,
            )
        val coordinator =
            HealthCoordinator(runner, gateway, activities, emptySet(), { "" }, scope, { now })

        fun sync() = runBlocking { gateway.sync(activities) }

        fun importAndWait() = runBlocking {
            coordinator.syncHealth()
            withTimeout(10_000) { while (runner.current.busy) delay(5) }
        }

        fun ids() = activities.activities().map { it.source().recordId() }.sorted()
    }

    private val events = mutableListOf<DiagnosticEvent>()

    private fun world(block: World.() -> Unit) {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val previous = Diagnostics.sink
        Diagnostics.sink =
            object : DiagnosticSink {
                override fun nowMillis() = now.toEpochMilli()

                override fun record(event: DiagnosticEvent) {
                    synchronized(events) { events += event }
                }
            }
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "health")
            }
            World(db, scope).block()
        } finally {
            Diagnostics.sink = previous
            scope.cancel()
            db.close()
        }
    }

    private fun run(id: String, day: Int = 16, distance: Double? = 5000.0) =
        HealthKitRun(
            id,
            "watch",
            HealthInstant.parse("2026-11-${day}T09:00:00Z"),
            HealthInstant.parse("2026-11-${day}T09:30:00Z"),
            distance,
        )

    @Test
    fun anUnusualRecordNeverBlocksTheValidOnesNowOrLater() = world {
        source.runs = AppleWorkoutRead(listOf(run("kept")))
        sync()
        val original = activities.activities().single()
        // The same identity now claims other times, and one record was unreadable in the SDK.
        val contradiction = run("kept", day = 15)
        source.runs = AppleWorkoutRead(listOf(contradiction, run("new", 14)), skipped = 1)
        val result = sync()
        assertEquals(listOf("kept", "new"), ids())
        assertEquals(original, activities.activities().single { it.id() == original.id() })
        assertEquals(1, result.changes.added)
        assertContains(result.message, "2 unusual records were left out")
        source.runs = AppleWorkoutRead(listOf(contradiction, run("new", 14), run("later", 13)))
        sync()
        assertEquals(listOf("kept", "later", "new"), ids())
        val import = events.last { it.operation == "import" }
        assertEquals(DiagnosticOutcome.PARTIAL, import.outcome)
        assertEquals("1", import.context["skippedRecords"])
    }

    @Test
    fun anImplausibleMeasurementIsLeftOutAndRunsStillArrive() = world {
        metrics = setOf(BodyMetric.WEIGHT_KILOGRAMS)
        source.runs = AppleWorkoutRead(listOf(run("run")))
        source.weights = listOf(5_000.0, 70.0)
        sync()
        assertEquals(listOf("run"), ids())
        val weights = SqliteCoachingContext(db, { now }, { "id" }).weights()
        assertEquals(listOf(70.0), weights.map { it.kilograms() })
    }

    @Test
    fun repeatedAndFullHistoryImportsNeverDuplicateOrDeleteRuns() = world {
        source.runs = AppleWorkoutRead(listOf(run("a"), run("b", 15)))
        sync()
        assertEquals(0, sync().changes.added)
        // The full read starts long before the usual window and finds one older run.
        val old =
            HealthKitRun(
                "old",
                "watch",
                HealthInstant.parse("2019-03-01T09:00:00Z"),
                HealthInstant.parse("2019-03-01T10:00:00Z"),
                10_000.0,
            )
        source.runs = AppleWorkoutRead(listOf(old, run("a"), run("b", 15)))
        val full = runBlocking { gateway.syncFullHistory(activities) }
        assertEquals(1, full.changes.added)
        assertTrue(source.windows.last().contains(old.start))
        assertFalse(source.windows.first().contains(old.start))
        // Nothing visible (or access withdrawn) is never treated as a deletion.
        source.runs = AppleWorkoutRead(emptyList())
        sync()
        assertEquals(listOf("a", "b", "old"), ids())
    }

    @Test
    fun aRunTheAthleteDeletedStaysDeletedAfterBothKindsOfImport() = world {
        source.runs = AppleWorkoutRead(listOf(run("a"), run("b", 15)))
        sync()
        val removed = activities.activities().first { it.source().recordId() == "a" }
        activities.deleteRun(removed.id())
        assertEquals(0, sync().changes.added, "a deleted run is not reported as new")
        runBlocking { gateway.syncFullHistory(activities) }
        assertEquals(listOf("b"), ids())
    }

    @Test
    fun aReadFailureIsExplainedRememberedAndRecoveredFrom() = world {
        source.runs = AppleWorkoutRead(listOf(run("a")))
        sync()
        val success = now
        now = now.plusSeconds(3_600)
        source.failure =
            HealthReadFailure(HealthSyncFailure.PROVIDER_UNAVAILABLE, "Unlock the iPhone.")
        importAndWait()
        assertEquals("Unlock the iPhone.", runner.current.error, "not blamed on local data")
        assertEquals(listOf("a"), ids())
        val failed = gateway.lastAttempt.value!!
        assertEquals(HealthSyncStatus.FAILED, failed.status)
        assertEquals(success, failed.lastSuccessAt)
        // A restart still shows it.
        assertEquals(failed, gateway().lastAttempt.value)
        val text = appleHealthStatusText(failed) { it.toString() }!!
        assertContains(text, "did not finish")
        assertContains(text, success.toString())
        val local = events.last { it.operation == "local_command" }
        assertEquals("health-read", local.errorCategory)

        source.failure = null
        now = now.plusSeconds(60)
        importAndWait()
        assertNull(runner.current.error)
        assertEquals(now, gateway.lastAttempt.value!!.lastSuccessAt)
        val import = events.last { it.operation == "import" }
        assertEquals("succeeded-after-failure", import.recoveryOutcome)
    }

    @Test
    fun losingTheStatusNoteNeverFailsAnImport() = world {
        attempts.failing = true
        source.runs = AppleWorkoutRead(listOf(run("a")))
        sync()
        assertEquals(listOf("a"), ids())
        assertEquals(HealthSyncStatus.PARTIAL, gateway.lastAttempt.value!!.status)
    }

    @Test
    fun eventsCarryCountsAndNeverRecordsOrIdentities() = world {
        metrics = setOf(BodyMetric.WEIGHT_KILOGRAMS)
        source.weights = listOf(71.25)
        source.runs = AppleWorkoutRead(listOf(run("private-identity", distance = 5123.0)))
        sync()
        val text = events.joinToString { DiagnosticEventJson.encode(it).toString() }
        for (private in listOf("private-identity", "5123", "71.25", "watch", "scales")) assertFalse(
            text.contains(private),
            private,
        )
    }
}
