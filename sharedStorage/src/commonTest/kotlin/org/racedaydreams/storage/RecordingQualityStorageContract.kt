package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.time.*

/** Part 1C: the quality decision is made once at finish and survives storage and backup JSON. */
abstract class RecordingQualityStorageContract {
    abstract fun database(): SqlDatabase

    private val at = StoredInstant.parse("2026-12-01T09:00:00Z")

    private fun storage(block: (SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "quality-test")
            }
            block(db)
        } finally {
            db.close()
        }
    }

    private fun point(millis: Long, metres: Double, gap: Boolean = false) =
        RunMetricsEngine.Point(
            RunMetricsEngine.Fix(
                Instants.ofEpochSecond(at.getEpochSecond() + millis / 1000),
                millis,
                51.5,
                -0.1 + metres / 69_000.0,
                4.0,
                null,
                null,
                3.0,
            ),
            metres,
            millis,
            0,
            gap,
            null,
            null,
        )

    private fun finish(
        db: SqlDatabase,
        id: String,
        points: List<RunMetricsEngine.Point>,
        last: Long,
        allowTimeOnly: Boolean = false,
    ): ActivityRecord {
        val staging = SqliteRecordingStaging(db)
        staging.start(id, at, 0, null, null)
        staging.append(id, points, emptyList(), 0, 0, last, "ACTIVE", null)
        val session = assertNotNull(staging.unfinished())
        val activityId =
            SqliteRecordingFinalisation(db, { at }, { error("No ID") })
                .finish(session, last, false, allowTimeOnly)
        return SqliteActivities(db) { at }.activitySummaries().single { it.id() == activityId }
    }

    @Test
    fun aPartialRecordingKeepsItsRouteAndObservedDistanceButNoCountedDistance() = storage { db ->
        // 60 s of fixes in a 70 minute run (30 November shape).
        val points = (0..60).map { point(10_000L + it * 1000L, it * 3.0, it == 0) }
        val saved = finish(db, "partial", points, 4_223_000)
        assertNull(saved.distanceMetres())
        val quality = assertNotNull(saved.recordingQuality())
        assertEquals(RecordingQualityLevel.PARTIAL, quality.level)
        assertEquals(180.0, quality.observedMetres!!, 1e-6)
        assertEquals(10_000L, quality.acquisitionMillis)
        assertEquals(RecordingEvidence.Evidence.PARTIAL, RecordingEvidence.of(saved))
        // Raw evidence is untouched.
        assertEquals(
            61L,
            db.query(
                    "SELECT COUNT(*) FROM recording_points WHERE session_id='partial'",
                    emptyList(),
                )
                .single()
                .single()
                .sqlLong(),
        )
        // The decision survives the activity JSON used by backups, unchanged.
        val restored = ActivityJson.decode(ActivityJson.encode(saved))
        assertEquals(saved.recordingQuality(), restored.recordingQuality())
        assertNull(restored.distanceMetres())
    }

    @Test
    fun aMeasuredRecordingCountsItsDistance() = storage { db ->
        val points = (0..600).map { point(it * 1000L, it * 3.0, it == 0) }
        val saved = finish(db, "measured", points, 600_000)
        assertEquals(1800.0, saved.distanceMetres()!!, 1e-6)
        assertEquals(RecordingQualityLevel.MEASURED, saved.recordingQuality()!!.level)
    }

    @Test
    fun timeOnlyIsSavedOnlyWhenChosenAndKeepsNoRoute() = storage { db ->
        val staging = SqliteRecordingStaging(db)
        staging.start("timeonly", at, 0, null, null)
        staging.append(
            "timeonly",
            listOf(point(5_000, 0.0, true)),
            emptyList(),
            0,
            0,
            1_800_000,
            "ACTIVE",
            null,
        )
        val session = assertNotNull(staging.unfinished())
        val finalisation = SqliteRecordingFinalisation(db, { at }, { error("No ID") })
        // Without the runner's choice, a run with no route is refused and stays recoverable.
        assertFailsWith<IllegalArgumentException> { finalisation.finish(session, 1_800_000, false) }
        assertNotNull(staging.unfinished())
        val id = finalisation.finish(session, 1_800_000, false, allowTimeOnly = true)
        assertEquals(id, finalisation.finish(session, 1_800_000, false, allowTimeOnly = true))
        val saved = SqliteActivities(db) { at }.activitySummaries().single { it.id() == id }
        assertNull(saved.distanceMetres())
        assertTrue(saved.samples().isEmpty())
        assertEquals(1_800_000L, saved.movingTime()!!.toMillis())
        assertEquals(RecordingQualityLevel.TIME_ONLY, saved.recordingQuality()!!.level)
        // Finishing again returned the same activity: it is persisted exactly once.
        assertNull(staging.unfinished())
        assertEquals(
            1,
            SqliteActivities(db) { at }.activitySummaries().count { it.id() == "rdd:timeonly" },
        )
    }

    /** PA26-005: a recovered (interrupted) run with 0 or 1 GPS points saves as time only. */
    @Test
    fun recoveredRunWithFewerThanTwoPointsSavesAsTimeOnly() {
        for (count in 0..1) storage { db ->
            val staging = SqliteRecordingStaging(db)
            staging.start("rec$count", at, 0, null, null)
            staging.append(
                "rec$count",
                (0 until count).map { point(5_000, 0.0, true) },
                emptyList(),
                0,
                0,
                900_000,
                "ACTIVE",
                null,
            )
            staging.markRecoverable()
            val recovery = assertNotNull(staging.recovery())
            assertEquals(count.toLong(), recovery.pointCount)
            val id =
                SqliteRecordingFinalisation(db, { at }, { error("No ID") })
                    .finish(recovery.session, null, true, allowTimeOnly = true)
            val saved = SqliteActivities(db) { at }.activitySummaries().single { it.id() == id }
            assertNull(saved.distanceMetres())
            assertEquals(RecordingQualityLevel.TIME_ONLY, saved.recordingQuality()!!.level)
            assertNull(staging.unfinished())
        }
    }

    @Test
    fun olderPayloadsWithoutQualityStayLegacy() {
        val legacy =
            ActivityRecord(
                "rdd:old",
                SourceIdentity("rdd", "old", "org.racedaydreams"),
                at,
                Instants.ofEpochSecond(at.getEpochSecond() + 1800),
                Offsets.ofTotalSeconds(0),
                Offsets.ofTotalSeconds(0),
                5000.0,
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
        val text = ActivityJson.encode(legacy)
        assertFalse("recordingQuality" in text)
        val decoded = ActivityJson.decode(text)
        assertNull(decoded.recordingQuality())
        assertEquals(RecordingEvidence.Evidence.LEGACY, RecordingEvidence.of(decoded))
        assertEquals(5000.0, decoded.distanceMetres())
    }
}
