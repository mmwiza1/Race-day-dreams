package org.racedaydreams.health

import android.test.AndroidTestCase
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ChangesResponse
import androidx.health.connect.client.response.ReadRecordResponse
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Length
import java.lang.reflect.Proxy
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.health.HealthImportRepository

/** Actual SDK availability/denied-access checks; no provider writes or fabricated records. */
@Suppress("DEPRECATION")
class HealthConnectGatewayTest : AndroidTestCase() {
    fun testAvailabilityDoesNotTouchTheApplicationStore() {
        val gateway = HealthConnectGateway(context)
        assertNotNull(gateway.availability())
        if (gateway.availability() != HealthAvailability.AVAILABLE) {
            assertFalse(gateway.extendedHistoryAvailable())
            assertTrue(runBlocking { gateway.grantedPermissions() }.isEmpty())
        }
    }

    fun testUnavailableOrDeniedAccessCannotCommitAnImport() = runBlocking {
        val gateway = HealthConnectGateway(context)
        val grants = gateway.grantedPermissions()
        // This condition holds on fresh CI installs. Never revoke a developer's existing access.
        if (HealthConnectGateway.EXERCISE_PERMISSION !in grants) {
            val store = RejectingStore()
            val result = gateway.sync(store)
            assertTrue(
                result.status in
                    setOf(
                        HealthSyncStatus.UNAVAILABLE,
                        HealthSyncStatus.UPDATE_REQUIRED,
                        HealthSyncStatus.PERMISSION_REQUIRED,
                    )
            )
            assertEquals(0, result.importedCount)
            assertNull(result.windowStart)
            assertNull(result.windowEnd)
            assertEquals(0, store.calls)
        }
    }

    fun testRequestedRecordsMatchImplementedReadOnlyFeatures() {
        assertEquals(
            setOf(
                "android.permission.health.READ_EXERCISE",
                "android.permission.health.READ_DISTANCE",
            ),
            HealthConnectGateway.BASELINE_PERMISSIONS,
        )
        assertEquals(
            setOf("android.permission.health.READ_HEART_RATE"),
            HealthConnectGateway.OPTIONAL_PERMISSIONS,
        )
        assertEquals(
            "android.permission.health.READ_HEALTH_DATA_HISTORY",
            HealthConnectGateway.HISTORY_PERMISSION,
        )
        assertTrue(
            HealthConnectGateway.ALL_PERMISSIONS.none {
                it.contains("WRITE_") || it.contains("BACKGROUND")
            }
        )
    }

    fun testCoverageCanBeRestoredWithoutReadingHealthRecords() {
        val checkpoint =
            """{"version":1,"token":"opaque-test-token","permissions":[],"windowStart":"2030-01-01T00:00:00Z","windowEnd":"2030-01-30T00:00:00Z"}"""
        val window = HealthConnectGateway.importWindow(checkpoint)
        assertEquals(Instant.parse("2030-01-01T00:00:00Z"), window?.first)
        assertEquals(Instant.parse("2030-01-30T00:00:00Z"), window?.second)
        assertNull(HealthConnectGateway.importWindow(null))
        assertNull(HealthConnectGateway.importWindow("not JSON"))
        assertNull(
            HealthConnectGateway.importWindow(checkpoint.replace("\"version\":1", "\"version\":99"))
        )
    }

    fun testMalformedCheckpointCannotAdvertiseFalseCoverage() {
        val checkpoint =
            """{"version":1,"token":"opaque-test-token","permissions":[],"windowStart":"2030-01-01T00:00:00Z","windowEnd":"2030-01-30T00:00:00Z"}"""
        assertNull(HealthConnectGateway.importWindow(checkpoint.replace("opaque-test-token", "")))
        assertNull(
            HealthConnectGateway.importWindow(
                checkpoint.replace("2030-01-30T00:00:00Z", "2029-01-01T00:00:00Z")
            )
        )
        assertNull(
            HealthConnectGateway.importWindow(
                checkpoint.replace("\"version\":1", "\"version\":1.5")
            )
        )
        assertNull(
            HealthConnectGateway.importWindow(
                """{"version":1,"token":"opaque-test-token","permissions":[]}"""
            )
        )
    }

    fun testWeightPermissionIsSeparate() {
        assertEquals(
            "android.permission.health.READ_WEIGHT",
            HealthConnectGateway.WEIGHT_PERMISSION,
        )
        assertFalse(
            HealthConnectGateway.BASELINE_PERMISSIONS.contains(
                HealthConnectGateway.WEIGHT_PERMISSION
            )
        )
    }

    fun testPagedInitialReadAndStableFeedAvoidsProviderAndRepositoryWork() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val initial = (0..1).map { provider.run("initial-$it", it + 1L) }
        provider.pages[null] = ReadRecordsResponse(listOf(initial[0]), "page-2")
        provider.pages["page-2"] = ReadRecordsResponse(listOf(initial[1]), null)
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(listOf("anchor", "window", "window", "aggregate", "aggregate"), provider.calls)
        assertEquals(2, store.upsertCount)
        assertEquals(2, store.projections)
        assertEquals(
            initial.first().startTime.plusSeconds(86400),
            provider.gateway().lastCompletedRunCheck(store),
        )
        val before = store.rows.toMap()
        val cursor = store.token
        provider.calls.clear()
        provider.changes["anchor"] = feed("next-page", more = true)
        provider.changes["next-page"] = feed("same-snapshot")
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(listOf("changes:anchor", "changes:next-page"), provider.calls)
        assertEquals(before, store.rows)
        assertEquals(2, store.upsertCount)
        assertEquals(3, store.projections)
        assertFalse(cursor == store.token)
    }

    fun testOneTenAndFiftyNewRunsOnlyAggregateNewExactWriterWindows() = runBlocking {
        for (count in listOf(1, 10, 50)) {
            val provider = Provider()
            val store = ImportStore()
            provider.pages[null] = ReadRecordsResponse(listOf(provider.run("existing", 70)), null)
            provider.gateway().sync(store)
            provider.calls.clear()
            provider.aggregations.clear()
            val newRuns = (1..count).map { provider.run("new-$it", it.toLong()) }
            provider.changes["anchor"] = feed("after-new", changes = newRuns.map(::UpsertionChange))
            val result = provider.gateway().sync(store)
            assertEquals(HealthSyncStatus.SUCCESS, result.status)
            assertEquals(count + 1, result.importedCount)
            assertEquals(count + 1, store.rows.size)
            assertEquals(count + 1, store.upsertCount)
            assertEquals(0, provider.calls.count { it == "window" })
            assertEquals(count, provider.aggregations.size)
            newRuns.zip(provider.aggregations).forEach { (run, request) ->
                assertEquals(run.startTime, request.timeRangeFilter.startTime)
                assertEquals(run.endTime, request.timeRangeFilter.endTime)
                assertEquals(setOf(run.metadata.dataOrigin), request.dataOriginFilter)
                assertEquals(5100.0, store.rows.getValue(run.metadata.id).distanceMetres()!!, 0.0)
            }

            provider.aggregations.clear()
            provider.changes["after-new"] =
                feed("after-replay", changes = newRuns.map(::UpsertionChange))
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertEquals(count + 1, store.upsertCount)
            assertTrue(provider.aggregations.isEmpty())
        }
    }

    fun testMovedSessionUpdatesItsExactBoundsWhileMissingHeartRateRetainsPreviousValue() =
        runBlocking {
            val provider = Provider()
            val store = ImportStore()
            val old = provider.run("walk-or-run", 5)
            provider.pages[null] = ReadRecordsResponse(listOf(old), null)
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertEquals(140.0, store.rows.getValue("walk-or-run").averageHeartRate()!!, 0.0)

            provider.permissions -= HealthConnectGateway.HEART_RATE_PERMISSION
            provider.pages[null] = ReadRecordsResponse(listOf(old), null)
            provider.newToken = "new-scope"
            assertEquals(HealthSyncStatus.PARTIAL, provider.gateway().sync(store).status)
            val moved = provider.run("walk-or-run", 6)
            provider.calls.clear()
            provider.aggregations.clear()
            provider.distance = 6000.0
            provider.changes["new-scope"] = feed("active", changes = listOf(UpsertionChange(moved)))
            assertEquals(HealthSyncStatus.PARTIAL, provider.gateway().sync(store).status)
            assertEquals(listOf("changes:new-scope", "aggregate"), provider.calls)
            val request = provider.aggregations.single()
            assertEquals(moved.startTime, request.timeRangeFilter.startTime)
            assertEquals(moved.endTime, request.timeRangeFilter.endTime)
            assertEquals(setOf(DistanceRecord.DISTANCE_TOTAL), request.metrics)
            assertEquals(moved.startTime, store.rows.getValue("walk-or-run").start())
            assertEquals(6000.0, store.rows.getValue("walk-or-run").distanceMetres()!!, 0.0)
            assertEquals(140.0, store.rows.getValue("walk-or-run").averageHeartRate()!!, 0.0)
        }

    fun testFutureSessionIsFetchedByIdAfterEndWithoutAnotherWindowRead() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val future = provider.run("future", 0)
        provider.pages[null] = ReadRecordsResponse(listOf(future), null)
        provider.singleRuns["future"] = future
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertTrue(store.rows.isEmpty())
        assertEquals(
            future.endTime,
            HealthConnectRunCheckpoint.decode(store.token)?.deferredSessions?.get("future"),
        )

        provider.now = future.endTime.plusSeconds(1)
        provider.changes["anchor"] = feed("next")
        provider.calls.clear()
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(listOf("changes:anchor", "by-id:future", "aggregate"), provider.calls)
        assertEquals(setOf("future"), store.rows.keys)
        assertTrue(HealthConnectRunCheckpoint.decode(store.token)!!.deferredSessions.isEmpty())
    }

    fun testMetricMoveAndDeletionRepairExactOldAndNewWindowsWithoutForeignWriter() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val old = provider.run("old", 4)
        val overlap = provider.run("overlap", 4, offset = 120)
        val newer = provider.run("newer", 2)
        val other = provider.run("other", 4, writer = "other.writer")
        provider.pages[null] = ReadRecordsResponse(listOf(old, overlap, newer, other), null)
        provider.gateway().sync(store)

        provider.changes["anchor"] =
            feed("move", changes = listOf(UpsertionChange(provider.distance("d1", old))))
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)

        provider.aggregations.clear()
        provider.distance = 4300.0
        provider.changes["move"] =
            feed("delete", changes = listOf(UpsertionChange(provider.distance("d1", newer))))
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(
            setOf(old.startTime, overlap.startTime, newer.startTime),
            provider.aggregations.map { it.timeRangeFilter.startTime }.toSet(),
        )
        assertTrue(
            provider.aggregations.all { it.dataOriginFilter == setOf(DataOrigin("watch.writer")) }
        )
        assertTrue(provider.aggregations.all { it.metrics == setOf(DistanceRecord.DISTANCE_TOTAL) })
        assertEquals(5100.0, store.rows.getValue("other").distanceMetres()!!, 0.0)
        assertEquals(4300.0, store.rows.getValue("old").distanceMetres()!!, 0.0)
        assertEquals(140.0, store.rows.getValue("old").averageHeartRate()!!, 0.0)
        assertEquals(173.0, store.rows.getValue("old").maxHeartRate()!!, 0.0)

        provider.aggregations.clear()
        provider.distance = null
        provider.changes["delete"] = feed("finished", changes = listOf(DeletionChange("d1")))
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(
            listOf(newer.startTime),
            provider.aggregations.map { it.timeRangeFilter.startTime },
        )
        assertNull(store.rows.getValue("newer").distanceMetres())
        assertEquals(4300.0, store.rows.getValue("old").distanceMetres()!!, 0.0)
    }

    fun testUnknownDeletePersistsUnrepairableOlderEvidenceAcrossRestartUntilPermissionReturns() =
        runBlocking {
            val provider = Provider()
            val store = ImportStore()
            val recent = provider.run("recent", 2)
            val old = provider.run("old", 75)
            provider.pages[null] = ReadRecordsResponse(listOf(recent, old), null)
            provider.gateway().sync(store)
            val saved = HealthConnectRunCheckpoint.decode(store.token)!!
            store.token =
                saved
                    .copy(permissions = saved.permissions - HealthConnectGateway.HISTORY_PERMISSION)
                    .encode()
            provider.permissions -= HealthConnectGateway.HISTORY_PERMISSION
            provider.changes["anchor"] = feed("later", changes = listOf(DeletionChange("unknown")))
            provider.distance = 2000.0
            provider.aggregations.clear()
            assertEquals(HealthSyncStatus.PARTIAL, provider.gateway().sync(store).status)
            assertEquals(
                setOf(recent.startTime),
                provider.aggregations.map { it.timeRangeFilter.startTime }.toSet(),
            )
            assertEquals(5100.0, store.rows.getValue("old").distanceMetres()!!, 0.0)
            val pending = HealthConnectRunCheckpoint.decode(store.token)!!
            assertEquals("later", pending.token)
            assertTrue(RunMetric.DISTANCE in pending.pendingMetrics)
            assertEquals(0, store.deleteCount)

            provider.changes["later"] = feed("restarted")
            provider.aggregations.clear()
            assertEquals(HealthSyncStatus.PARTIAL, provider.gateway().sync(store).status)
            assertTrue(provider.aggregations.isEmpty())
            assertEquals(
                pending.pendingMetrics,
                HealthConnectRunCheckpoint.decode(store.token)!!.pendingMetrics,
            )

            provider.permissions += HealthConnectGateway.HISTORY_PERMISSION
            provider.pages[null] = ReadRecordsResponse(listOf(recent), null)
            provider.calls.clear()
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertEquals(listOf("anchor", "window", "aggregate", "aggregate"), provider.calls)
            assertEquals(2000.0, store.rows.getValue("old").distanceMetres()!!, 0.0)
            assertTrue(HealthConnectRunCheckpoint.decode(store.token)!!.pendingMetrics.isEmpty())
            assertEquals(0, store.deleteCount)
        }

    fun testPublishedCheckpointRescopesWithoutDeletingOmittedObservations() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.pages[null] = ReadRecordsResponse(listOf(provider.run("retained", 3)), null)
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        store.token = HealthConnectRunCheckpoint.decode(store.token)!!.copy(version = 1).encode()
        provider.calls.clear()
        provider.pages.clear()
        provider.newToken = "v2"
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(listOf("anchor", "window", "aggregate"), provider.calls)
        assertEquals(setOf("retained"), store.rows.keys)
        assertEquals(0, store.deleteCount)
        assertEquals(1, store.upsertCount)
        assertEquals(2, HealthConnectRunCheckpoint.decode(store.token)?.version)
    }

    fun testExpiryAndRescopeRetainOmittedRowsThenReplayConfirmedDeletion() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val kept = provider.run("kept", 4)
        val removed = provider.run("removed", 3)
        provider.pages[null] = ReadRecordsResponse(listOf(kept, removed), null)
        provider.gateway().sync(store)
        provider.changes["anchor"] = ChangesResponse(emptyList(), "", false, true)
        provider.newToken = "replacement"
        provider.pages[null] = ReadRecordsResponse(listOf(kept), null)
        provider.calls.clear()
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(
            listOf("changes:anchor", "anchor", "window", "aggregate", "aggregate"),
            provider.calls,
        )
        assertEquals(setOf("kept", "removed"), store.rows.keys)
        assertEquals("replacement", HealthConnectRunCheckpoint.decode(store.token)!!.token)
        provider.changes["replacement"] = feed("end", changes = listOf(DeletionChange("removed")))
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, result.status)
        assertEquals(setOf("kept"), store.rows.keys)
        assertEquals(1, store.deleteCount)
        assertTrue(result.message.contains("Other recordings are retained"))
    }

    fun testNewerCheckpointCannotBeOverwrittenByStagedFeed() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        provider.changes["anchor"] =
            feed("stale", changes = listOf(UpsertionChange(provider.run("new-run", 1))))
        provider.onAggregate = { store.token = "newer-local-cursor" }
        assertEquals(HealthSyncStatus.FAILED, provider.gateway().sync(store).status)
        assertEquals("newer-local-cursor", store.token)
        assertTrue(store.rows.isEmpty())
        assertEquals(0, store.upsertCount)
    }

    fun testPageFailurePermissionChangeCancellationAndTransactionFailureKeepLastGoodCursor() =
        runBlocking {
            val provider = Provider()
            val store = ImportStore()
            provider.gateway().sync(store)
            val before = store.token
            val run = provider.run("pending-run", 1)
            provider.changes["anchor"] =
                feed("missing", more = true, changes = listOf(UpsertionChange(run)))
            assertEquals(HealthSyncStatus.FAILED, provider.gateway().sync(store).status)
            assertEquals(before, store.token)
            assertTrue(store.rows.isEmpty())

            provider.changes["missing"] = feed("complete")
            provider.onAggregate = {
                provider.permissions -= HealthConnectGateway.DISTANCE_PERMISSION
            }
            assertEquals(
                HealthSyncStatus.PERMISSION_REQUIRED,
                provider.gateway().sync(store).status,
            )
            assertEquals(before, store.token)
            assertTrue(store.rows.isEmpty())
            provider.permissions += HealthConnectGateway.DISTANCE_PERMISSION

            provider.onAggregate = { throw CancellationException("Synthetic cancellation") }
            try {
                provider.gateway().sync(store)
                fail("Cancellation must propagate")
            } catch (_: CancellationException) {
                assertEquals(before, store.token)
            }
            provider.onAggregate = {}
            store.failCommit = true
            assertEquals(HealthSyncStatus.FAILED, provider.gateway().sync(store).status)
            assertEquals(before, store.token)
            assertTrue(store.rows.isEmpty())

            store.failCommit = false
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertEquals("complete", HealthConnectRunCheckpoint.decode(store.token)!!.token)
            assertEquals(setOf("pending-run"), store.rows.keys)
        }

    // --- 0.26.1 USER-BUG-001 regressions -------------------------------------------------------

    /** Reproduction: 0.21–0.26 failed every check after one instantaneous heart-rate record. */
    fun testInstantaneousHeartRateRecordNoLongerBlocksLaterRuns() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.pages[null] = ReadRecordsResponse(listOf(provider.run("before", 3)), null)
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        val newRun = provider.run("after", 1)
        val spot = provider.instantHeartRate("hr-spot", newRun.startTime.plusSeconds(600))
        provider.changes["anchor"] =
            feed("advanced", changes = listOf(UpsertionChange(spot), UpsertionChange(newRun)))
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, result.status)
        assertEquals(1, result.changes.added)
        assertEquals(setOf("before", "after"), store.rows.keys)
        assertEquals("advanced", HealthConnectRunCheckpoint.decode(store.token)!!.token)
        val report = provider.state.read().lastReport!!
        assertEquals(1, report.getJSONObject("counts").getInt("instantHeartRate"))
        assertFalse(report.has("rejected"))
        assertEquals(0, provider.state.read().consecutiveFailures)
    }

    fun testMalformedProviderRecordsAreSkippedAndCountedInsteadOfFailingTheImport() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val good = provider.run("good", 1)
        val anonymous = provider.runWithWriter("anonymous", 2, "")
        val orphanDistance =
            provider.distance("orphan-distance", provider.runWithWriter("x", 2, ""))
        provider.changes["anchor"] =
            feed(
                "after-bad",
                changes =
                    listOf(
                        UpsertionChange(anonymous),
                        UpsertionChange(orphanDistance),
                        UpsertionChange(good),
                    ),
            )
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, result.status)
        assertEquals(setOf("good"), store.rows.keys)
        val rejected = provider.state.read().lastReport!!.getJSONObject("rejected")
        assertEquals(1, rejected.getInt("session-without-writer"))
        assertEquals(1, rejected.getInt("metric-without-writer"))
        assertEquals("after-bad", HealthConnectRunCheckpoint.decode(store.token)!!.token)
    }

    fun testOversizedChangeFeedFallsBackToFullReReadWithoutDuplicates() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val existing = provider.run("existing", 5)
        provider.pages[null] = ReadRecordsResponse(listOf(existing), null)
        provider.gateway().sync(store)
        val missed = provider.run("missed", 1)
        // An endless feed (always hasMore) previously failed forever without advancing.
        provider.changes["anchor"] = feed("anchor", more = true)
        provider.newToken = "fresh-anchor"
        provider.pages[null] = ReadRecordsResponse(listOf(missed, existing), null)
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, result.status)
        assertEquals(setOf("existing", "missed"), store.rows.keys)
        assertEquals(1, result.changes.added)
        assertEquals("fresh-anchor", HealthConnectRunCheckpoint.decode(store.token)!!.token)
        val report = provider.state.read().lastReport!!
        assertEquals("too-many-pages", report.getString("feedEndedEarly"))
        assertTrue(report.getString("mode").startsWith("snapshot-feed"))
    }

    fun testSuccessfulFallbackReturnsToIncrementalSyncOnTheNextCheck() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        val existing = provider.run("existing", 5)
        provider.pages[null] = ReadRecordsResponse(listOf(existing), null)
        provider.gateway().sync(store)
        provider.changes["anchor"] = feed("anchor", more = true)
        provider.newToken = "fresh-anchor"
        provider.pages[null] =
            ReadRecordsResponse(listOf(provider.run("missed", 1), existing), null)
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)

        // The next two checks read only the change feed: no window read, no repeated full import.
        val later = provider.run("later", 2)
        provider.changes["fresh-anchor"] = feed("steady", changes = listOf(UpsertionChange(later)))
        provider.changes["steady"] = feed("steady")
        repeat(2) {
            provider.calls.clear()
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertFalse(provider.calls.contains("window"))
            assertFalse(provider.calls.contains("anchor"))
            assertTrue(provider.calls.any { it.startsWith("changes:") })
            assertEquals("incremental", provider.state.read().lastReport!!.getString("mode"))
        }
        assertEquals(setOf("existing", "missed", "later"), store.rows.keys)
        assertEquals("steady", HealthConnectRunCheckpoint.decode(store.token)!!.token)
    }

    fun testFailedPersistenceDoesNotAdvanceCursorOrRecordSuccess() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val goodCursor = store.token
        val firstSuccess = provider.gateway().lastSyncAttempt()!!.lastSuccessAt
        provider.changes["anchor"] =
            feed("advanced", changes = listOf(UpsertionChange(provider.run("pending", 1))))
        store.failCommit = true
        val failed = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.FAILED, failed.status)
        assertEquals(goodCursor, store.token)
        assertTrue(store.rows.isEmpty())
        val state = provider.state.read()
        assertEquals(1, state.consecutiveFailures)
        assertEquals(firstSuccess, provider.gateway().lastSyncAttempt()!!.lastSuccessAt)

        store.failCommit = false
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(setOf("pending"), store.rows.keys)
        assertEquals(0, provider.state.read().consecutiveFailures)
    }

    fun testConcurrentStartupAndManualChecksImportEachRunOnce() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val baseline = store.upsertCount
        provider.changes["anchor"] =
            feed("advanced", changes = listOf(UpsertionChange(provider.run("shared", 1))))
        provider.changes["advanced"] = feed("advanced")
        val startup = provider.gateway()
        val manual = provider.gateway()
        val results =
            listOf(
                    async(Dispatchers.Default) { startup.sync(store) },
                    async(Dispatchers.Default) { manual.sync(store) },
                )
                .awaitAll()
        assertTrue(results.all { it.status == HealthSyncStatus.SUCCESS })
        assertEquals(1, results.sumOf { it.changes.added })
        assertEquals(baseline + 1, store.upsertCount)
        assertEquals(setOf("shared"), store.rows.keys)
        assertEquals(1, provider.calls.count { it == "changes:anchor" })
    }

    fun testBrokenDiagnosticSinkCannotAffectAnImport() = runBlocking {
        val previous = org.racedaydreams.domain.diagnostics.Diagnostics.sink
        org.racedaydreams.domain.diagnostics.Diagnostics.sink =
            object : org.racedaydreams.domain.diagnostics.DiagnosticSink {
                override fun nowMillis(): Long = error("clock unavailable")

                override fun record(event: org.racedaydreams.domain.diagnostics.DiagnosticEvent) =
                    error("disk full")
            }
        try {
            val provider = Provider()
            val store = ImportStore()
            provider.gateway().sync(store)
            provider.changes["anchor"] =
                feed("advanced", changes = listOf(UpsertionChange(provider.run("logged", 1))))
            assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
            assertEquals(setOf("logged"), store.rows.keys)
        } finally {
            org.racedaydreams.domain.diagnostics.Diagnostics.sink = previous
        }
    }

    fun testOptionalMetricFailureImportsRunThenRetriesOnNextCheck() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val run = provider.run("metric-later", 1)
        provider.changes["anchor"] = feed("after-run", changes = listOf(UpsertionChange(run)))
        provider.onAggregate = { throw IllegalStateException("aggregate unavailable") }
        val first = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.PARTIAL, first.status)
        assertEquals(1, first.metricRetries)
        assertEquals(1, first.changes.added)
        assertNull(store.rows.getValue("metric-later").distanceMetres())
        assertEquals(
            setOf("metric-later"),
            HealthConnectRunCheckpoint.decode(store.token)!!.metricRetry,
        )

        provider.onAggregate = {}
        provider.changes["after-run"] = feed("quiet")
        val second = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, second.status)
        assertEquals(0, second.metricRetries)
        assertEquals(5100.0, store.rows.getValue("metric-later").distanceMetres())
        assertTrue(HealthConnectRunCheckpoint.decode(store.token)!!.metricRetry.isEmpty())
        assertEquals(setOf("metric-later"), store.rows.keys)
    }

    fun testRepeatedFeedFailuresForceSafeFullReReadAndRecordAttempts() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.pages[null] = ReadRecordsResponse(listOf(provider.run("kept", 4)), null)
        provider.gateway().sync(store)
        val goodCursor = store.token
        provider.changesError = IllegalStateException("unprocessable feed")
        repeat(2) {
            val failed = provider.gateway().sync(store)
            assertEquals(HealthSyncStatus.FAILED, failed.status)
            assertEquals(HealthSyncFailure.UNEXPECTED, failed.failure)
            assertEquals(goodCursor, store.token)
        }
        val state = provider.state.read()
        assertEquals(2, state.consecutiveFailures)
        assertEquals(HealthConnectGateway.STAGE_CHANGES, state.lastFailureStage)
        assertEquals("IllegalStateException", state.lastFailureException)
        val attempt = provider.gateway().lastSyncAttempt()!!
        assertEquals(HealthSyncStatus.FAILED, attempt.status)
        assertNotNull(attempt.lastSuccessAt)

        // Third attempt skips the feed entirely: missed runs are recovered once, none duplicated.
        provider.calls.clear()
        provider.newToken = "recovered"
        provider.pages[null] =
            ReadRecordsResponse(listOf(provider.run("kept", 4), provider.run("missed", 1)), null)
        val recovered = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, recovered.status)
        assertFalse(provider.calls.any { it.startsWith("changes:") })
        assertEquals(setOf("kept", "missed"), store.rows.keys)
        assertEquals("recovered", HealthConnectRunCheckpoint.decode(store.token)!!.token)
        assertEquals(0, provider.state.read().consecutiveFailures)
        assertEquals(
            "snapshot-after-repeated-failures",
            provider.state.read().lastReport!!.getString("mode"),
        )
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().lastSyncAttempt()!!.status)
    }

    fun testRateLimitIsClassifiedSanitisedAndKeepsCursor() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val cursor = store.token
        provider.changesError =
            RuntimeException("Rate limited request quota has been exceeded for user@example.com")
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.FAILED, result.status)
        assertEquals(HealthSyncFailure.RATE_LIMITED, result.failure)
        assertEquals(cursor, store.token)
        val state = provider.state.read()
        assertEquals("RATE_LIMITED", state.lastFailureCategory)
        assertFalse(state.lastFailureMessage!!.contains("@"))
        assertFalse(state.toJson().toString().contains("opaque"))
        assertEquals(1, state.consecutiveFailures)
    }

    fun testUnreadableDeferredRunIsDroppedInsteadOfBlockingImports() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.gateway().sync(store)
        val future = provider.run("future", 0, offset = 3600)
        provider.changes["anchor"] = feed("deferred", changes = listOf(UpsertionChange(future)))
        assertEquals(HealthSyncStatus.SUCCESS, provider.gateway().sync(store).status)
        assertEquals(1, HealthConnectRunCheckpoint.decode(store.token)!!.deferredSessions.size)

        provider.now = provider.now.plusSeconds(7200)
        provider.readRecordError = IllegalStateException("record gone")
        provider.changes["deferred"] = feed("after-deferred")
        val result = provider.gateway().sync(store)
        assertEquals(HealthSyncStatus.SUCCESS, result.status)
        assertTrue(HealthConnectRunCheckpoint.decode(store.token)!!.deferredSessions.isEmpty())
        assertEquals(
            1,
            provider.state
                .read()
                .lastReport!!
                .getJSONObject("rejected")
                .getInt("deferred-unreadable"),
        )
    }

    fun testExportedSyncStateContainsNoRecordIdentifiersOrCursors() = runBlocking {
        val provider = Provider()
        val store = ImportStore()
        provider.pages[null] =
            ReadRecordsResponse(listOf(provider.run("secret-record-id", 2)), null)
        provider.gateway().sync(store)
        val exported = provider.state.read().toJson().toString()
        assertFalse(exported.contains("secret-record-id"))
        assertFalse(exported.contains("anchor"))
        assertFalse(exported.contains("watch.writer"))
        assertTrue(exported.contains("\"runsByProvider\""))
    }

    private fun feed(next: String, changes: List<Change> = emptyList(), more: Boolean = false) =
        ChangesResponse(changes, next, more, false)

    // The pinned SDK exposes these members only to its client implementation. The provider
    // double examines the actual request without weakening the writer and boundary assertions.
    private class ObservedAggregate(request: AggregateRequest) {
        private fun readField(request: AggregateRequest, name: String): Any =
            AggregateRequest::class
                .java
                .getDeclaredField(name)
                .apply { isAccessible = true }
                .get(request)

        val timeRangeFilter = readField(request, "timeRangeFilter") as TimeRangeFilter
        val dataOriginFilter =
            (readField(request, "dataOriginFilter") as Set<*>).map { it as DataOrigin }.toSet()
        val metrics =
            (readField(request, "metrics") as Set<*>).map { it as AggregateMetric<*> }.toSet()
    }

    private inner class Provider {
        var now = Instant.parse("2026-12-03T12:00:00Z")
        var permissions =
            HealthConnectGateway.ALL_PERMISSIONS + HealthConnectGateway.HISTORY_PERMISSION
        var newToken = "anchor"
        var distance: Double? = 5100.0
        var onAggregate: () -> Unit = {}
        val calls: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())
        val aggregations = mutableListOf<ObservedAggregate>()
        val changes = mutableMapOf<String, ChangesResponse>()
        val singleRuns = mutableMapOf<String, ExerciseSessionRecord>()
        val pages = mutableMapOf<String?, ReadRecordsResponse<ExerciseSessionRecord>>()
        val state = InMemoryHealthSyncStateStore()
        var changesError: RuntimeException? = null
        var readRecordError: RuntimeException? = null

        fun gateway() =
            HealthConnectGateway(
                context,
                Clock.fixed(now, ZoneOffset.UTC),
                { client },
                HealthAvailability.AVAILABLE,
                state,
            )

        private val permissionController =
            object : PermissionController {
                override suspend fun getGrantedPermissions() = permissions

                override suspend fun revokeAllPermissions() = error("Read-only test")
            }

        private val client =
            Proxy.newProxyInstance(
                HealthConnectClient::class.java.classLoader,
                arrayOf(HealthConnectClient::class.java),
            ) { _, method, arguments ->
                when (method.name) {
                    "getPermissionController" -> permissionController
                    "getChangesToken" -> {
                        calls.add("anchor")
                        newToken
                    }
                    "readRecords" -> {
                        calls.add("window")
                        pages[(arguments[0] as ReadRecordsRequest<*>).pageToken]
                            ?: ReadRecordsResponse(emptyList<ExerciseSessionRecord>(), null)
                    }
                    "readRecord" -> {
                        val id = arguments[1] as String
                        calls.add("by-id:$id")
                        readRecordError?.let { throw it }
                        ReadRecordResponse(singleRuns.getValue(id))
                    }
                    "getChanges" -> {
                        val token = arguments[0] as String
                        calls.add("changes:$token")
                        changesError?.let { throw it }
                        changes.getValue(token)
                    }
                    "aggregate" -> {
                        calls.add("aggregate")
                        val request = ObservedAggregate(arguments[0] as AggregateRequest)
                        aggregations.add(request)
                        onAggregate()
                        AggregationResult(
                            mapOf(
                                HeartRateRecord.BPM_AVG.metricKey to 140L,
                                HeartRateRecord.BPM_MAX.metricKey to 173L,
                            ),
                            distance
                                ?.let { mapOf(DistanceRecord.DISTANCE_TOTAL.metricKey to it) }
                                .orEmpty(),
                            request.dataOriginFilter,
                        )
                    }
                    else -> error("Unexpected provider operation: ${method.name}")
                }
            } as HealthConnectClient

        fun run(
            id: String,
            days: Long,
            writer: String = "watch.writer",
            offset: Long = 0L,
        ): ExerciseSessionRecord {
            val start = now.minusSeconds(days * 86400L).plusSeconds(offset)
            return ExerciseSessionRecord(
                start,
                ZoneOffset.UTC,
                start.plusSeconds(1800),
                ZoneOffset.UTC,
                metadata(id, writer),
                ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            )
        }

        fun distance(id: String, run: ExerciseSessionRecord) =
            DistanceRecord(
                run.startTime,
                ZoneOffset.UTC,
                run.endTime,
                ZoneOffset.UTC,
                Length.meters(5100.0),
                metadata(id, run.metadata.dataOrigin.packageName),
            )

        /** A single-sample series: Health Connect allows startTime == endTime for heart rate. */
        fun instantHeartRate(id: String, at: Instant, writer: String = "watch.writer") =
            HeartRateRecord(
                at,
                ZoneOffset.UTC,
                at,
                ZoneOffset.UTC,
                listOf(HeartRateRecord.Sample(at, 72L)),
                metadata(id, writer),
            )

        fun runWithWriter(id: String, days: Long, writer: String) = run(id, days, writer)

        // Public fixture factory methods are writer-side and leave origin blank. Construct
        // the SDK-shaped read response here without involving the installed health provider.
        private fun metadata(id: String, writer: String): Metadata =
            Metadata::class
                .java
                .getConstructor(
                    Int::class.javaPrimitiveType,
                    String::class.java,
                    DataOrigin::class.java,
                    Instant::class.java,
                    String::class.java,
                    Long::class.javaPrimitiveType,
                    Device::class.java,
                )
                .newInstance(0, id, DataOrigin(writer), now, null, 0L, null)
    }

    private class ImportStore : HealthImportRepository {
        val rows = linkedMapOf<String, ActivityRecord>()
        var token: String? = null
        var projections = 0
        var upsertCount = 0
        var deleteCount = 0
        var failCommit = false

        override fun activities(): List<ActivityRecord> =
            error("Sync hydrated full training history")

        override fun providerActivities(provider: String): List<ActivityRecord> {
            projections++
            return rows.values.toList()
        }

        override fun importToken(provider: String): String? = token

        override fun applyImport(
            provider: String,
            upserts: List<ActivityRecord>,
            deletedRecordIds: List<String>,
            nextToken: String?,
        ) {
            check(!failCommit)
            upsertCount += upserts.size
            deleteCount += deletedRecordIds.size
            deletedRecordIds.forEach(rows::remove)
            upserts.forEach { rows[it.source().recordId()] = it }
            token = nextToken
        }
    }

    private class RejectingStore : HealthImportRepository {
        var calls = 0

        override fun activities(): List<ActivityRecord> {
            calls++
            error("An unauthorized import touched storage")
        }

        override fun providerActivities(provider: String): List<ActivityRecord> = activities()

        override fun importToken(provider: String): String? {
            calls++
            error("An unauthorized import touched storage")
        }

        override fun applyImport(
            provider: String,
            upserts: List<ActivityRecord>,
            deletedRecordIds: List<String>,
            nextToken: String?,
        ) {
            calls++
            error("An unauthorized import committed data")
        }
    }

    fun testHeightAndWeightRemainExplicitIndependentReadPermissions() {
        org.junit.Assert.assertEquals(
            "android.permission.health.READ_HEIGHT",
            HealthConnectGateway.HEIGHT_PERMISSION,
        )
        org.junit.Assert.assertEquals(
            setOf(HealthConnectGateway.HEIGHT_PERMISSION, HealthConnectGateway.WEIGHT_PERMISSION),
            HealthConnectGateway.BODY_PERMISSIONS,
        )
        org.junit.Assert.assertFalse(
            HealthConnectGateway.BASELINE_PERMISSIONS.any {
                it in HealthConnectGateway.BODY_PERMISSIONS
            }
        )
        org.junit.Assert.assertTrue(
            HealthConnectGateway.BODY_PERMISSIONS.none {
                it.contains("WRITE_") || it.contains("BACKGROUND")
            }
        )
    }
}
