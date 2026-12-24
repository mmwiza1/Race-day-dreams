package org.racedaydreams.coach

import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.racedaydreams.coach.health.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.health.signals.HealthExportTarget
import org.racedaydreams.storage.*

/** Turning adding on and off, against the real database. */
class HealthExport032Test {
    private var clock = 1_766_000_000L
    private val now = { Instants.ofEpochSecond(clock) }

    private class App : HealthExportTarget {
        override val subsystem = "health_connect"
        val saved = mutableSetOf<String>()

        override suspend fun canWrite(kind: HealthExportKind) = kind == HealthExportKind.RUN

        override suspend fun write(workout: HealthExportWorkout, version: Long) {
            saved += workout.id
        }

        override suspend fun remove(id: String, kind: HealthExportKind) {
            saved -= id
        }
    }

    private fun run(id: String, start: Long) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            Instants.ofEpochSecond(start),
            Instants.ofEpochSecond(start + 1800),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            5_000.0,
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

    @Test
    fun nothingIsAddedUntilChosenAndEverythingCanBeTakenBack() {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        ApplicationSchema.open(db) {
            ApplicationSchema.NewInstallation("2025-12-01T00:00:00Z", "export")
        }
        val activities = SqliteActivities(db, now)
        val app = App()
        var choice: String? = null
        val coordinator =
            SharedHealthExportCoordinator(
                SqliteHealthExports(db, now),
                app,
                { choice },
                { choice = it },
                { true },
                CoroutineScope(Dispatchers.Unconfined),
                now,
                Dispatchers.Unconfined,
            )
        activities.upsertManualActivity(run("before", clock - 9_000))
        coordinator.refresh()
        assertTrue(app.saved.isEmpty())

        coordinator.choose(setOf(HealthExportKind.RUN, HealthExportKind.STRENGTH))
        clock += 86_400
        activities.upsertManualActivity(run("after", clock - 7_200))
        coordinator.refresh()
        assertEquals(setOf("rdd:manual:after"), app.saved)
        with(coordinator.state.value) {
            assertEquals(1, added)
            assertEquals(setOf(HealthExportKind.RUN), allowed)
            assertFalse(busy)
            assertNull(problem)
        }

        activities.deleteRun("after")
        coordinator.refresh()
        assertTrue(app.saved.isEmpty())

        activities.upsertManualActivity(run("last", clock - 3_600))
        coordinator.refresh()
        assertEquals(1, app.saved.size)
        coordinator.removeAll()
        coordinator.refresh()
        assertTrue(app.saved.isEmpty())
        assertTrue(coordinator.state.value.chosen.isEmpty())
        db.close()
    }

    @Test
    fun theChoiceIsReadBackAndDamageMeansOff() {
        val choice = mapOf(HealthExportKind.CLIMB to now())
        assertEquals(choice, HealthExportChoice.read(HealthExportChoice.write(choice)))
        for (text in listOf(null, "", "RUN", "SWIM:5", "RUN:x")) assertTrue(
            HealthExportChoice.read(text).isEmpty()
        )
    }
}
