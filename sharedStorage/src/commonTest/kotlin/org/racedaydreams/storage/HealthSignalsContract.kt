package org.racedaydreams.storage

import kotlin.test.*
import kotlin.time.TimeSource
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.health.HealthMeasure.*
import org.racedaydreams.domain.time.*

/** The imported-reading store against real SQLite on JDBC and Apple. */
abstract class HealthSignalsContract {
    abstract fun database(): SqlDatabase

    private val now = StoredInstant.parse("2026-12-20T21:00:00Z")
    private val today = StoredDate.parse("2026-12-20")
    private val utc = LocalZone { Offsets.ofTotalSeconds(0) }

    private fun <T> using(block: (SqlDatabase, SqliteHealthSignals) -> T): T {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation("2026-12-01T00:00:00Z", "health")
            }
            return block(db, SqliteHealthSignals(db))
        } finally {
            db.close()
        }
    }

    private fun reading(
        measure: HealthMeasure,
        id: String,
        daysAgo: Int,
        value: Double,
        stages: SleepStages? = null,
    ): HealthReading {
        val end = Instants.ofEpochSecond(now.getEpochSecond() - daysAgo * 86_400L - 3600)
        return HealthReading.orNull(
            measure,
            id,
            end,
            end,
            value,
            "watch",
            now,
            3600,
            utc,
            "Watch 7",
            stages,
        )!!
    }

    @Test
    fun deletingAWorkoutMarksItsCopyForRemovalAndOnlyOwnWorkoutsAreOffered() = using { db, _ ->
        val exports = SqliteHealthExports(db) { now }
        val activities = SqliteActivities(db) { now }
        fun run(id: String, provider: String, startHour: Int) =
            org.racedaydreams.domain.activity.ActivityRecord(
                id,
                org.racedaydreams.domain.activity.SourceIdentity(provider, id, null),
                Instants.ofEpochSecond(now.getEpochSecond() - startHour * 3600L),
                Instants.ofEpochSecond(now.getEpochSecond() - startHour * 3600L + 1800),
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
        activities.upsertManualActivity(run("typed", "manual", 4))
        activities.applyImport(
            "health-connect",
            listOf(run("import", "health-connect", 8)),
            emptyList(),
            null,
        )
        // A watch recorded this typed-in run as well.
        activities.upsertManualActivity(run("both", "manual", 8))
        assertEquals(listOf("rdd:manual:typed"), exports.workouts().map { it.id })
        val written =
            HealthExportRecord(
                "rdd:manual:typed",
                HealthExportKind.RUN,
                5,
                exports.workouts().single().fingerprint,
                HealthExportRecord.State.WRITTEN,
                now,
            )
        exports.save(written)
        assertEquals(listOf(written), exports.records())
        activities.deleteRun("typed")
        assertEquals(
            listOf(written.copy(state = HealthExportRecord.State.DELETING)),
            exports.records(),
        )
        val report = DiagnosticReportSections.healthReadings(emptyList(), exports.records())
        assertFalse("typed" in report.toString())
    }

    private fun state(measure: HealthMeasure, cursor: String? = "m1") =
        HealthImportState(
            measure,
            HealthImportOutcome.IMPORTED,
            now,
            now,
            cursor,
            today.minusDays(400),
            3,
            1,
            2,
            1,
        )

    @Test
    fun readingsMarkersAndStagesComeBackExactly() = using { _, store ->
        val night =
            reading(SLEEP_MINUTES, "n", 1, 420.0, SleepStages(20.0, 200.0, 90.0, 130.0, 0.0))
        store.commit(HealthSignalChange(SLEEP_MINUTES, listOf(night)), state(SLEEP_MINUTES))
        assertEquals(listOf(night), store.readings(today.minusDays(5), today))
        assertEquals(state(SLEEP_MINUTES), store.state(SLEEP_MINUTES))
        val failed =
            state(SLEEP_MINUTES)
                .copy(outcome = HealthImportOutcome.FAILED, failure = "RemoteException")
        store.note(failed)
        assertEquals(listOf(failed), store.states())
        assertEquals(listOf(night), store.readings(today.minusDays(5), today))
    }

    @Test
    fun replacingDaysAndRemovingIdsTouchOnlyThatMeasure() = using { db, store ->
        store.commit(
            HealthSignalChange(
                RESTING_HR,
                listOf(reading(RESTING_HR, "a", 1, 50.0), reading(RESTING_HR, "b", 40, 51.0)),
            ),
            state(RESTING_HR),
        )
        store.commit(
            HealthSignalChange(VO2_MAX, listOf(reading(VO2_MAX, "v", 1, 48.0))),
            state(VO2_MAX),
        )
        store.commit(
            HealthSignalChange(
                RESTING_HR,
                listOf(reading(RESTING_HR, "c", 1, 52.0)),
                listOf("vo2:v"),
                today.minusDays(10),
                today,
            ),
            state(RESTING_HR),
        )
        assertEquals(
            setOf("rhr:b", "rhr:c", "vo2:v"),
            store.readings(today.minusDays(400), today).map { it.id }.toSet(),
        )
        store.forget(RESTING_HR)
        assertNull(store.state(RESTING_HR))
        assertEquals(listOf("vo2:v"), store.readings(today.minusDays(400), today).map { it.id })
        assertEquals(
            1L,
            db.query("SELECT COUNT(*) FROM health_observation_details").single().single().sqlLong(),
        )
    }

    @Test
    fun readingsAndMarkerAreSavedTogetherOrNotAtAll() = using { db, store ->
        store.commit(
            HealthSignalChange(RESTING_HR, listOf(reading(RESTING_HR, "a", 1, 50.0))),
            state(RESTING_HR),
        )
        val broken =
            object : SqlDatabase by db {
                override fun execute(sql: String, arguments: List<SqlValue>) {
                    check(!sql.contains("INTO health_import_state")) { "interrupted" }
                    db.execute(sql, arguments)
                }
            }
        assertFails {
            SqliteHealthSignals(broken)
                .commit(
                    HealthSignalChange(
                        RESTING_HR,
                        listOf(reading(RESTING_HR, "b", 1, 60.0)),
                        replaceFrom = today.minusDays(9),
                        replaceUntil = today,
                    ),
                    state(RESTING_HR, "m2"),
                )
        }
        assertEquals(listOf("rhr:a"), store.readings(today.minusDays(9), today).map { it.id })
        assertEquals("m1", store.state(RESTING_HR)!!.cursor)
    }

    @Test
    fun rowsFromEarlierVersionsAndUnknownMeasuresAreRead() = using { db, store ->
        for ((id, metric) in listOf("rhr:old" to "RESTING_HR", "x:new" to "SOMETHING_LATER")) db
            .execute(
                "INSERT INTO health_observations(id,metric,day,start_time,end_time,value,source,imported_at) VALUES('$id','$metric','2026-12-19','2026-12-19T06:00:00Z','2026-12-19T06:00:00Z',52,'watch','2026-12-19T07:00:00Z')"
            )
        val row = store.readings(today.minusDays(3), today).single()
        assertEquals(52.0, row.value)
        assertNull(row.offsetSeconds)
        assertEquals(1, store.recent(today).size)
    }

    /** A person with every measure for the whole period: a bound on work and size, not a target. */
    @Test
    fun aFullHistoryStaysSmallAndQuick() = using { db, store ->
        fun pages() = db.query("PRAGMA page_count").single().single().sqlLong()
        val size = db.query("PRAGMA page_size").single().single().sqlLong()
        val empty = pages()
        val started = TimeSource.Monotonic.markNow()
        for (measure in HealthMeasure.entries) store.commit(
            HealthSignalChange(
                measure,
                (0 until 400).map {
                    reading(
                        measure,
                        "00000000-0000-0000-0000-${it.toString().padStart(12, '0')}",
                        it,
                        measure.plausible.start + 25,
                        if (measure == SLEEP_MINUTES) SleepStages(20.5, 200.5, 90.0, 130.0, 0.0)
                        else null,
                    )
                },
                replaceFrom = today.minusDays(400),
                replaceUntil = today,
            ),
            state(measure),
        )
        val imported = started.elapsedNow()
        val reading = TimeSource.Monotonic.markNow()
        val rows = store.readings(today.minusDays(400), today)
        val read = reading.elapsedNow()
        val summarising = TimeSource.Monotonic.markNow()
        for (measure in HealthMeasure.entries) HealthAnalytics.summary(
            rows,
            measure,
            today,
            org.racedaydreams.domain.presentation.DashboardAnalytics.Period.ONE_YEAR,
        )
        val summarised = summarising.elapsedNow()
        val grown = (pages() - empty) * size
        println(
            "HEALTH_STORE rows=${rows.size} import=$imported read=$read summaries=$summarised bytes=$grown"
        )
        assertEquals(400 * HealthMeasure.entries.size, rows.size)
        assertTrue(grown < 4_000_000, "database grew by $grown bytes")
    }
}
