package org.racedaydreams.coach

import java.time.Instant
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.diagnostics.*
import org.racedaydreams.health.body.*
import org.racedaydreams.health.workouts.HealthKitRun
import org.racedaydreams.recording.*
import org.racedaydreams.storage.*

/** A broken diagnostic store must never cost a run, an import or a backup. */
class DiagnosticIsolation031Test {
    private val now = Instant.parse("2026-11-17T09:00:00Z")

    private object Full : DiagnosticFile {
        override fun read(): String = error("I/O error")

        override fun write(text: String) = throw OutOfMemoryError("disk full")

        override fun delete() = error("I/O error")

        override fun size(): Long = error("I/O error")
    }

    private class Refusing(private val refuse: Boolean) : DiagnosticQueue {
        override fun post(action: () -> Unit) = if (refuse) error("shut down") else action()

        override fun postDelayed(delayMillis: Long, action: () -> Unit) = post(action)

        override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? =
            if (refuse) error("shut down") else action()
    }

    @Test
    fun recordingImportAndBackupSucceedWhileDiagnosticsCannotBeStored() {
        for (refuse in listOf(false, true)) {
            val db = JdbcDatabase("jdbc:sqlite::memory:")
            val previous = Diagnostics.sink
            val store = DiagnosticStore(Full, Refusing(refuse), { now.toEpochMilli() })
            store.start()
            Diagnostics.sink = store
            try {
                ApplicationSchema.open(db) {
                    ApplicationSchema.NewInstallation(now.toString(), "x")
                }
                val activities = SqliteActivities(db) { now }

                // A run interrupted by a stopped process, then saved.
                val staging = SqliteRecordingStageRepository(db, { now }, { "saved" })
                Diagnostics.record("recording", "recording_started", DiagnosticOutcome.STARTED)
                staging.start("run", now.minusSeconds(600), 1_000, null, null)
                staging.markRecoverable()
                val saved =
                    Diagnostics.measure("recording", "interrupted_run_saved") {
                        staging.saveRecovery(staging.recovery()!!.session)
                    }
                assertEquals(listOf(saved), activities.activities().map { it.id() })

                // An import.
                val source =
                    object : AppleHealthReadSource {
                        override fun available() = true

                        override suspend fun workouts(window: BodyReadWindow) =
                            AppleWorkoutRead(
                                listOf(
                                    HealthKitRun(
                                        "a",
                                        "watch",
                                        kotlinx.datetime.Instant.parse("2026-11-16T09:00:00Z"),
                                        kotlinx.datetime.Instant.parse("2026-11-16T09:30:00Z"),
                                        5000.0,
                                    )
                                )
                            )

                        override suspend fun body(
                            window: BodyReadWindow,
                            metrics: Set<BodyMetric>,
                        ) = error("not selected")
                    }
                val gateway =
                    SharedAppleHealthGateway(
                        db,
                        activities,
                        "own.app",
                        source,
                        {
                            BodyReadWindow(
                                kotlinx.datetime.Instant.parse("2026-11-01T00:00:00Z"),
                                kotlinx.datetime.Instant.parse(now.toString()),
                            )
                        },
                        { true },
                        { emptySet() },
                        { now },
                        { "id" },
                    )
                runBlocking { gateway.sync(activities) }
                assertEquals(2, activities.activities().size)

                // A backup, which never contains the diagnostic history.
                val backup = StringBuilder()
                LocalBackupOperations(db, { now }, { "id" }).writeApp("unused") {
                    backup.append(it.decodeToString())
                }
                assertTrue(backup.isNotEmpty())
                assertFalse(backup.contains("recording_started"))
                assertFalse(backup.contains("interrupted_run_saved"))
            } finally {
                Diagnostics.sink = previous
                db.close()
            }
        }
    }
}
