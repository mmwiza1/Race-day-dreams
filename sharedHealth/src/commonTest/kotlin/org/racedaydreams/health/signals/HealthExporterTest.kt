package org.racedaydreams.health.signals

import kotlin.test.*
import kotlinx.coroutines.test.runTest
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.health.HealthExportKind.*
import org.racedaydreams.domain.health.HealthExportRecord.State
import org.racedaydreams.domain.time.*

/** Adding workouts to a health app: opt-in, once each, corrected and removed with the original. */
class HealthExporterTest {
    private var clock = Instants.ofEpochSecond(1_766_000_000)
    private val on = clock
    private val ledger = Ledger()
    private val app = App()
    private val exporter = HealthExporter(app, ledger) { clock }

    private class Ledger : HealthExportLedger {
        val rows = linkedMapOf<String, HealthExportRecord>()

        override fun records() = rows.values.toList()

        override fun save(record: HealthExportRecord) {
            rows[record.id] = record
        }
    }

    /** Like both providers: one record for an identifier, replaced only by a higher version. */
    private class App : HealthExportTarget {
        override val subsystem = "health_connect"
        val saved = linkedMapOf("other-app" to (null as HealthExportWorkout? to 1L))
        val allowed = HealthExportKind.entries.toMutableSet()
        val broken = mutableSetOf<String>()
        var writes = 0

        override suspend fun canWrite(kind: HealthExportKind) = kind in allowed

        override suspend fun write(workout: HealthExportWorkout, version: Long) {
            if (workout.id in broken) throw IllegalStateException("private detail")
            writes++
            val before = saved[workout.id]
            if (before == null || version > before.second) saved[workout.id] = workout to version
        }

        override suspend fun remove(id: String, kind: HealthExportKind) {
            if (id in broken) throw IllegalStateException("private detail")
            saved.remove(id)
        }
    }

    private fun run(
        id: String,
        after: Long,
        metres: Double? = 5_000.0,
        kind: HealthExportKind = RUN,
    ) =
        Instants.ofEpochSecond(on.getEpochSecond() + after).let {
            HealthExportWorkout(
                "rdd:$id",
                kind,
                it,
                Instants.ofEpochSecond(it.getEpochSecond() + 1800),
                0,
                metres,
            )
        }

    private suspend fun export(
        vararg workouts: HealthExportWorkout,
        chosen: Map<HealthExportKind, Instant> = mapOf(RUN to on),
    ) = exporter.run(workouts.toList(), chosen, "test")

    @Test
    fun onlyChosenKindsFromWhenTheyWereTurnedOnAreAddedOnce() = runTest {
        val all = arrayOf(run("old", -9_000), run("new", 60), run("gym", 60, null, STRENGTH))
        assertEquals(HealthExportResult(), export(*all, chosen = emptyMap()))
        assertEquals(1, export(*all).written)
        assertEquals(HealthExportResult(), export(*all))
        // A restarted app has only its saved notes.
        assertEquals(
            HealthExportResult(),
            HealthExporter(app, ledger) { clock }.run(all.toList(), mapOf(RUN to on), "restart"),
        )
        assertEquals(setOf("other-app", "rdd:new"), app.saved.keys)
        assertEquals(1, app.writes)
    }

    @Test
    fun aCorrectionReplacesTheSameRecordEvenWithinOneSecond() = runTest {
        export(run("a", 60))
        assertEquals(1, export(run("a", 60, 6_000.0)).corrected)
        assertEquals(1, export(run("a", 60, null)).corrected)
        assertEquals(2, app.saved.size)
        assertNull(app.saved.getValue("rdd:a").first?.distanceMetres)
    }

    @Test
    fun aDeletedWorkoutIsRemovedAndNeverComesBackByItself() = runTest {
        export(run("a", 60))
        ledger.rows["rdd:a"] = ledger.rows.getValue("rdd:a").copy(state = State.DELETING)
        app.broken += "rdd:a"
        assertEquals(1, export().failed)
        assertEquals(State.DELETING, ledger.rows.getValue("rdd:a").state)
        app.broken.clear()
        // Still removed after adding was turned off.
        assertEquals(1, export(chosen = emptyMap()).removed)
        assertEquals(setOf("other-app"), app.saved.keys)
        // An older backup brings the workout back here, not there.
        assertEquals(HealthExportResult(), export(run("a", 60)))
    }

    @Test
    fun aWorkoutMissingAfterARestoreIsLeftAloneAndLostNotesNeverDuplicate() = runTest {
        export(run("a", 60), run("b", 120))
        assertEquals(HealthExportResult(), export(run("b", 120)))
        assertEquals(3, app.saved.size)
        ledger.rows.clear()
        clock = Instants.ofEpochSecond(clock.getEpochSecond() + 5)
        export(run("a", 60), run("b", 120, 5_100.0))
        assertEquals(3, app.saved.size)
        assertEquals(5_100.0, app.saved.getValue("rdd:b").first?.distanceMetres)
    }

    @Test
    fun oneRefusedWorkoutOrPermissionNeverStopsTheOthers() = runTest {
        app.broken += "rdd:a"
        app.allowed -= STRENGTH
        val result =
            export(
                run("a", 60),
                run("b", 120),
                run("c", 180, null, STRENGTH),
                chosen = mapOf(RUN to on, STRENGTH to on),
            )
        assertEquals(1, result.written)
        assertEquals(1, result.failed)
        assertEquals("IllegalStateException", result.failure)
        assertEquals(setOf(STRENGTH), result.notAllowed)
        app.broken.clear()
        assertEquals(1, export(run("a", 60), run("b", 120)).written)
    }

    @Test
    fun onePastRunCanBeAddedAndEverythingCanBeTakenBack() = runTest {
        exporter.one(run("old", -9_000))
        exporter.one(run("old", -9_000))
        assertEquals(1, app.writes)
        // It now follows corrections like any other.
        assertEquals(1, export(run("old", -9_000, 4_900.0)).corrected)
        assertEquals(1, exporter.removeAll().removed)
        assertEquals(setOf("other-app"), app.saved.keys)
        app.allowed.clear()
        assertFailsWith<IllegalStateException> { exporter.one(run("x", 0)) }
    }
}
