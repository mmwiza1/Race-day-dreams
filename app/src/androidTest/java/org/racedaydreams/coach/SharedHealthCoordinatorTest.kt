package org.racedaydreams.coach

import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.application.*
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.createAndroidSchemaFixture
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.health.HealthImportPolicy
import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.health.*
import org.racedaydreams.storage.*

@RunWith(AndroidJUnit4::class)
class SharedHealthCoordinatorTest {
    private val now = Instant.parse("2026-11-17T09:00:00Z")
    private val provider = "health-connect"

    private data class Response(
        val rows: List<ActivityRecord> = emptyList(),
        val failed: Boolean = false,
    )

    private class Fetch(val grants: Set<String>) {
        val response = CompletableDeferred<Response>()
        val validating = CompletableDeferred<Unit>()
        val started = System.nanoTime()
        var providerNanos = 0L
        var sqlNanos = 0L
        var publicationNanos = 0L
    }

    private inner class Gateway : ForegroundHealthGateway {
        @Volatile var available = HealthAvailability.AVAILABLE
        @Volatile var granted = setOf("exercise")
        override val exercisePermission = "exercise"
        val calls = AtomicInteger()
        val requests = Channel<Fetch>(Channel.UNLIMITED)
        val triggers = java.util.Collections.synchronizedList(mutableListOf<String>())
        private var active = false

        override fun availability() = available

        override suspend fun grantedPermissions() = granted

        override suspend fun sync(store: HealthImportRepository): HealthSyncResult =
            error("Foreground work must stage its writes")

        override suspend fun syncRuns(
            store: HealthImportRepository,
            permissions: Set<String>,
            onRecovery: () -> Unit,
            trigger: String,
            commit: suspend (suspend () -> Unit, () -> RunningImportChanges) -> RunningImportChanges,
        ): HealthSyncResult {
            triggers.add(trigger)
            check(!active)
            active = true
            val call = calls.incrementAndGet()
            try {
                val (previous, existing) =
                    withContext(Dispatchers.IO) {
                        store.importToken(provider) to
                            store.providerActivities(provider).associateBy {
                                it.source().recordId()
                            }
                    }
                val fetch = Fetch(permissions)
                if (previous == null) onRecovery()
                requests.send(fetch)
                val response = fetch.response.await()
                fetch.providerNanos = System.nanoTime() - fetch.started
                if (response.failed) return HealthSyncResult(HealthSyncStatus.FAILED, message = "")
                val began = System.nanoTime()
                val changes =
                    commit(
                        {
                            fetch.validating.complete(Unit)
                            if (permissions != granted) throw SecurityException("Grant changed")
                        },
                        {
                            val sqlStart = System.nanoTime()
                            val changed =
                                HealthImportPolicy.commitIncremental(
                                    store,
                                    HealthImportPolicy.Batch(
                                        provider,
                                        response.rows,
                                        emptyList(),
                                        "cursor-$call",
                                        now.minusSeconds(86400),
                                        now,
                                        false,
                                    ),
                                    existing,
                                    previous,
                                )
                            fetch.sqlNanos = System.nanoTime() - sqlStart
                            RunningImportChanges(changed.added, changed.edited, changed.removed)
                        },
                    )
                fetch.publicationNanos = System.nanoTime() - began
                return HealthSyncResult(HealthSyncStatus.SUCCESS, message = "", changes = changes)
            } catch (_: SecurityException) {
                return HealthSyncResult(HealthSyncStatus.PERMISSION_REQUIRED, message = "")
            } catch (_: IllegalStateException) {
                return HealthSyncResult(HealthSyncStatus.FAILED, message = "")
            } finally {
                active = false
            }
        }
    }

    private inner class Fixture(val raw: SQLiteDatabase) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val db = AndroidSqlConnection { raw }
        val activities = SqliteActivities(db) { now }
        val staging = SqliteRecordingStaging(db)
        val coaching =
            SqliteCoachingRepository(
                db,
                { now },
                { "fixture-id" },
                PortableLegacyStrengthFingerprint,
            )
        val settings = SqliteSettings(db)
        val gateway = Gateway()
        val snapshots = AtomicInteger()
        val elapsed = AtomicLong(1)
        val bodyStarted = CompletableDeferred<Unit>()
        val bodyFailure = CompletableDeferred<Unit>()
        val runner =
            CoachOperationRunner(
                scope,
                {
                    withContext(Dispatchers.IO) {
                        snapshots.incrementAndGet()
                        CoachUiState(
                            loading = false,
                            activities = activities.activitySummaries(),
                            strengthSessions = coaching.strength(),
                            calendarView = settings.getSetting("calendar.view") ?: "List",
                        )
                    }
                },
                preserveHealthAccess = true,
            )
        val service =
            HealthCoordinator(
                runner,
                gateway,
                activities,
                setOf("body"),
                { error("Unstaged body read") },
                scope,
                { now.plusMillis(elapsed.get()) },
                stageBodyMeasurements = {
                    bodyStarted.complete(Unit)
                    bodyFailure.await()
                    error("Synthetic optional body failure")
                },
                elapsedMillis = elapsed::get,
            )
        val running =
            RunningEvidenceCoordinator(
                SqliteRunningSupportArchives(db),
                runner,
                activities,
                SqliteResults(db),
                SqliteShoes(db),
                coaching,
                { now },
                { LocalDate.of(2026, 11, 17) },
                { "run-id" },
                { _, _, _ -> error("No manual-run timing expected") },
            )

        suspend fun idle() = scope.coroutineContext.job.children.toList().joinAll()

        suspend fun start(): Fetch {
            onMain {
                service.foregroundChanged(true)
                runner.refresh()
            }
            return gateway.requests.receive()
        }
    }

    private fun fixture(block: suspend (Fixture) -> Unit) {
        val raw = SQLiteDatabase.create(null)
        createAndroidSchemaFixture(raw)
        val f = Fixture(raw)
        try {
            runBlocking { withTimeout(75_000) { block(f) } }
        } finally {
            runBlocking { f.scope.coroutineContext.job.cancelAndJoin() }
            raw.close()
        }
    }

    private suspend fun onMain(action: () -> Unit) =
        withContext(Dispatchers.Main.immediate) { action() }

    @Test
    fun foregroundWaitsForCacheAndCoalescesManualRequests() = fixture { f ->
        f.activities.upsertManualActivity(run("cached", "rdd"))
        onMain { f.service.foregroundChanged(true) }
        assertEquals(0, f.gateway.calls.get())
        onMain { f.runner.refresh() }
        val initial = f.gateway.requests.receive()
        assertEquals("cached", f.runner.current.activities.single().id())
        assertFalse(f.runner.current.busy)
        assertTrue(f.runner.current.activitySync.recovering)
        onMain {
            f.service.foregroundChanged(false)
            f.service.foregroundChanged(true)
            repeat(4) { f.service.syncHealth() }
        }
        initial.response.complete(Response())
        f.idle()
        onMain {
            f.service.foregroundChanged(false)
            f.service.foregroundChanged(true)
        }
        f.idle()
        assertEquals(1, f.gateway.calls.get())
        val snapshots = f.snapshots.get()
        f.elapsed.addAndGet(20)
        onMain { f.service.syncHealth() }
        f.gateway.requests.receive().response.complete(Response())
        f.idle()
        assertEquals(now.plusMillis(21), f.runner.current.activitySync.lastChecked)
        assertEquals(snapshots, f.snapshots.get())
        assertEquals("cursor-2", f.activities.importToken(provider))
        onMain { f.service.foregroundChanged(false) }
        f.elapsed.addAndGet(30_000)
        assertEquals(2, f.gateway.calls.get())
        onMain { f.service.foregroundChanged(true) }
        f.gateway.requests.receive().response.complete(Response())
        f.idle()
        assertEquals(3, f.gateway.calls.get())
        // 0.26.1: each executed check carries its trigger into the import report.
        assertEquals(listOf("startup", "manual", "foreground"), f.gateway.triggers.toList())
        assertNotNull(f.runner.current.activitySync.lastAttempted)
    }

    @Test
    fun delayedProviderKeepsLocalSavesAndPublishesBeforeOptionalBodyFailure() {
        for (delayMillis in listOf(5000L, 30_000L)) fixture { f ->
            val watch = run("watch", provider, 5100.0)
            val native = run("native", "rdd", 1500.0)
            f.activities.upsertManualActivity(native)
            f.activities.applyImport(provider, listOf(watch), emptyList(), "initial")
            SqliteShoes(f.db)
                .saveShoe(Shoe("trainer", "Brand", "Daily", null, 0.0, false, "", true))
            f.activities.reviewDuplicateRun(watch.id(), native.id(), DuplicateRunChoice.COUNT_THIS)
            f.gateway.granted = setOf("exercise", "body")
            val started = System.nanoTime()
            val fetch = f.start()
            val cache = System.nanoTime() - started
            val timed =
                InstrumentationRegistry.getArguments().getString("healthDelayBenchmark") == "true"
            val wait =
                if (timed) f.scope.async(Dispatchers.Default) { delay(delayMillis) } else null
            val localStart = System.nanoTime()
            assertEquals(2, f.activities.activitySummaryPage(null, null, 30).size)
            assertEquals(5100.0, f.activities.activityDetail("watch")!!.distanceMetres()!!, 0.0)
            val saved = CompletableDeferred<Unit>()
            onMain {
                f.runner.submit { f.settings.putSetting("calendar.view", "Week") }
                f.running.saveNotes("watch", "Kept my note", 6.0)
                f.running.assignShoe("watch", "trainer")
                f.running.reviewDuplicate("native", "watch", DuplicateRunChoice.COUNT_THIS)
                f.runner.submit(onSuccess = { saved.complete(Unit) }) {
                    val exercise =
                        requireNotNull(ExerciseCatalog.definition("back-squat")).exercise()
                    f.coaching.saveStrength(
                        StrengthSession(
                            "session",
                            now.minusSeconds(3600),
                            ZoneOffset.UTC,
                            Duration.ofMinutes(25),
                            null,
                            "",
                            listOf(
                                StrengthSession.ExerciseSets(
                                    exercise,
                                    listOf(StrengthSession.SetEntry("set", 5, 40.0, null, false)),
                                )
                            ),
                        )
                    )
                    f.staging.start("during-sync", now.minusSeconds(90), 1000, null, null)
                    f.staging.append(
                        "during-sync",
                        emptyList(),
                        emptyList(),
                        0,
                        0,
                        91000,
                        "ACTIVE",
                        null,
                    )
                    SqliteRecordingFinalisation(f.db, { now }, { "finalised-id" })
                        .finish(
                            requireNotNull(f.staging.unfinished()),
                            null,
                            false,
                            allowTimeOnly = true,
                        )
                }
                f.service.syncHealth()
            }
            saved.await()
            val local = System.nanoTime() - localStart
            assertEquals("Week", f.runner.current.calendarView)
            assertTrue(f.runner.current.activitySync.checking)
            assertEquals(1, f.coaching.strength().size)
            assertNull(f.activities.activityDetail("rdd:during-sync")!!.distanceMetres())
            wait?.await()
            f.elapsed.addAndGet(delayMillis)
            fetch.response.complete(
                Response(
                    listOf(
                        watch
                            .copy(distanceMetres = 5200.0)
                            .withDuplicateChoices(
                                mapOf(native.id() to DuplicateRunChoice.COUNT_THIS)
                            ),
                        run("new", provider, 3000.0, -7200),
                    )
                )
            )
            f.bodyStarted.await()
            val state = f.runner.current
            assertTrue(state.activities.any { it.id() == "new" })
            val retained = state.activities.single { it.id() == "watch" }
            assertEquals("Kept my note", retained.notes())
            assertEquals("trainer", retained.shoeId())
            assertEquals(DuplicateRunChoice.COUNT_OTHER, retained.duplicateChoices()["native"])
            assertEquals(3, PhysicalRunSessions.counted(state.activities).size)
            assertEquals(1, state.activitySync.changes.added)
            assertEquals(1, f.gateway.calls.get())
            f.bodyFailure.complete(Unit)
            f.idle()
            assertTrue(f.runner.current.activitySync.bodyFailed)
            assertEquals(HealthSyncStatus.SUCCESS, f.runner.current.activitySync.result)
            assertNull(f.runner.current.error)
            if (timed)
                Log.i(
                    "RDD4C",
                    "delay=$delayMillis cached=${cache / 1e6} local=${local / 1e6} " +
                        "provider=${fetch.providerNanos / 1e6} sql=${fetch.sqlNanos / 1e6} publish=${fetch.publicationNanos / 1e6}",
                )
        }
    }

    @Test
    fun permissionRevocationWhileWriteIsQueuedAndRestoration() = fixture { f ->
        val first = f.start()
        val hold = CompletableDeferred<Unit>()
        val locked = CompletableDeferred<Unit>()
        onMain {
            f.runner.submit {
                locked.complete(Unit)
                hold.await()
            }
        }
        locked.await()
        first.response.complete(Response(listOf(run("revoked", provider))))
        first.validating.await()
        f.gateway.granted = emptySet()
        hold.complete(Unit)
        f.idle()
        assertEquals(HealthSyncStatus.PERMISSION_REQUIRED, f.runner.current.activitySync.result)
        assertTrue(f.runner.current.healthPermissions.isEmpty())
        assertNull(f.activities.importToken(provider))
        f.gateway.granted = setOf("exercise")
        onMain { repeat(3) { f.service.permissionResult(setOf("exercise")) } }
        f.gateway.requests.receive().response.complete(Response(listOf(run("restored", provider))))
        f.idle()
        assertEquals(2, f.gateway.calls.get())
        assertEquals("restored", f.runner.current.activities.single().id())
    }

    @Test
    fun newerScopeGetsOneFollowUpBeforeOptionalBodyWork() = fixture { f ->
        f.gateway.granted += "body"
        val first = f.start()
        f.gateway.granted += "heart"
        onMain { repeat(3) { f.service.permissionResult(setOf("heart")) } }
        first.response.complete(Response(listOf(run("old-scope", provider))))
        val follow = f.gateway.requests.receive()
        assertEquals(setOf("exercise", "heart", "body"), follow.grants)
        assertNull(f.activities.importToken(provider))
        follow.response.complete(Response(listOf(run("new-scope", provider))))
        f.bodyStarted.await()
        assertEquals("new-scope", f.runner.current.activities.single().id())
        f.bodyFailure.complete(Unit)
        f.idle()
        assertEquals(2, f.gateway.calls.get())
    }

    @Test
    fun unavailableFailureCancellationAndResetKeepHistoryCoherent() = fixture { f ->
        f.activities.upsertManualActivity(run("cached", "manual"))
        f.gateway.available = HealthAvailability.UNAVAILABLE
        onMain {
            f.runner.refresh()
            f.service.foregroundChanged(true)
        }
        f.runner.state.first { it.activitySync.result == HealthSyncStatus.UNAVAILABLE }
        f.idle()
        assertEquals(0, f.gateway.calls.get())
        assertEquals("cached", f.runner.current.activities.single().id())
        f.gateway.available = HealthAvailability.AVAILABLE
        onMain { f.service.syncHealth() }
        f.gateway.requests.receive().response.complete(Response(failed = true))
        f.idle()
        assertEquals(HealthSyncStatus.FAILED, f.runner.current.activitySync.result)
        onMain { f.service.syncHealth() }
        val stale = f.gateway.requests.receive()
        val reset = CompletableDeferred<Unit>()
        onMain {
            f.runner.submit(onSuccess = { reset.complete(Unit) }, invalidatesExternalReads = true) {
                f.activities.deleteActivity("cached")
                f.activities.upsertManualActivity(run("restored", "manual"))
            }
        }
        reset.await()
        stale.response.complete(Response(listOf(run("stale", provider))))
        f.idle()
        assertNull(f.activities.importToken(provider))
        assertEquals("restored", f.runner.current.activities.single().id())
        onMain { f.service.syncHealth() }
        f.gateway.requests.receive()
        f.scope.coroutineContext.job.cancelAndJoin()
        assertNull(f.activities.importToken(provider))
        val restarted = Fixture(f.raw)
        try {
            val next = restarted.start()
            assertEquals("restored", restarted.runner.current.activities.single().id())
            next.response.complete(Response(listOf(run("retried", provider, offset = -7200))))
            restarted.idle()
            assertEquals(
                setOf("restored", "retried"),
                restarted.runner.current.activities.map { it.id() }.toSet(),
            )
        } finally {
            restarted.scope.coroutineContext.job.cancelAndJoin()
        }
    }

    private fun run(id: String, source: String, distance: Double = 5000.0, offset: Long = -3600) =
        ActivityRecord(
            id,
            SourceIdentity(source, id, "fixture.writer"),
            now.plusSeconds(offset),
            now.plusSeconds(offset + 1800),
            ZoneOffset.UTC,
            ZoneOffset.UTC,
            distance,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )
}
