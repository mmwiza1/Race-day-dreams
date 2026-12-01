package org.racedaydreams.data

import android.Manifest
import android.test.AndroidTestCase
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.racedaydreams.domain.activity.RecordingEvidence
import org.racedaydreams.domain.activity.RecordingQualityLevel
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.recording.AndroidLocationSource

/** Part 1C on Android: quality at finish, time only, retention, backup JSON and provider setup. */
class RecordingQualityAndroidTest : AndroidTestCase() {
    private val start = Instant.parse("2026-12-01T07:00:00Z")

    override fun setUp() {
        super.setUp()
        ProfileDatabase.get(context).writableDatabase.apply {
            delete("recording_sessions", null, null)
            delete("activities", null, null)
        }
    }

    override fun tearDown() {
        SqliteUserPreferencesRepository(context).clear()
        super.tearDown()
    }

    /** Stages fixes each second over [from, to] seconds, then a session ending at [last] ms. */
    private fun stage(id: String, from: Long, to: Long, last: Long): RecordingStore.Session {
        val engine = RunMetricsEngine(0, start)
        for (s in from..to) engine.accept(
            RunMetricsEngine.Fix(start.plusSeconds(s), s * 1000, 0.0, s * 0.00003, 4.0, null, null, 3.0)
        )
        val store = RecordingStore(context)
        store.start(id, start, 0)
        store.flush(id, engine.points(), engine.events(), 0, 0, last, "ACTIVE")
        return store.unfinished()!!
    }

    fun testPartialRecordingHasNoCountedDistanceAndKeepsItsDecisionThroughEditsAndBackup() {
        // 60 s of fixes in a 70 minute run: the 30 November shape.
        val id = RecordingStore(context).finish(stage("partial", 10, 70, 4_223_000), null, "rdd", false)
        val features = FeatureStore(context)
        val saved = features.activities().single { it.id() == id }
        assertNull(saved.distanceMetres())
        assertEquals(RecordingQualityLevel.PARTIAL, saved.recordingQuality()!!.level)
        assertEquals(10_000L, saved.recordingQuality()!!.acquisitionMillis)
        assertEquals(61, RecordingStore(context).points("partial").size)
        // Editing notes and the shoe rebuilds the record: the decision must survive.
        features.saveActivityNotes(id, "Phone in pocket", 6.0)
        val edited = features.activities().single { it.id() == id }
        assertEquals(saved.recordingQuality(), edited.recordingQuality())
        assertEquals(RecordingEvidence.Evidence.PARTIAL, RecordingEvidence.of(edited))
        // The backup JSON carries it, and parses back unchanged.
        val json = FeatureJson.activity(edited)
        assertTrue(json.has("recordingQuality"))
        assertEquals(edited.recordingQuality(), FeatureJson.activity(json).recordingQuality())
        assertTrue(features.exportUserData().toString().contains("\"recordingQuality\""))
    }

    fun testMeasuredRecordingCountsItsDistance() {
        val id = RecordingStore(context).finish(stage("measured", 0, 600, 600_000), null, "rdd", false)
        val saved = FeatureStore(context).activities().single { it.id() == id }
        assertEquals(RecordingQualityLevel.MEASURED, saved.recordingQuality()!!.level)
        assertTrue(saved.distanceMetres()!! > 1900)
    }

    fun testTimeOnlyRequiresTheRunnersChoiceAndReattachesNoRoute() {
        val session = stage("timeonly", 5, 5, 1_800_000)
        try {
            RecordingStore(context).finish(session, null, "rdd", false)
            fail("A run without a route must not be saved without the runner's choice")
        } catch (_: IllegalArgumentException) {}
        assertNotNull(RecordingStore(context).unfinished())
        val id = RecordingStore(context).finish(session, 1_800_000, "rdd", false, true)
        // Finishing again returns the same activity: persisted exactly once.
        assertEquals(id, RecordingStore(context).finish(session, 1_800_000, "rdd", false, true))
        val saved = FeatureStore(context).activities().single { it.id() == id }
        assertNull(saved.distanceMetres())
        assertTrue(saved.samples().isEmpty())
        assertEquals(RecordingQualityLevel.TIME_ONLY, saved.recordingQuality()!!.level)
        assertEquals(1_800_000L, saved.movingTime()!!.toMillis())
        val db = ProfileDatabase.get(context).readableDatabase
        assertTrue(RecordingStore.withRetainedSamples(db, saved).samples().isEmpty())
    }

    fun testFusedChoiceFallsBackToGpsOnApi28AndFlushNeverWaits() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        val events = mutableListOf<String>()
        val source = AndroidLocationSource(context) { AndroidLocationSource.FUSED }
        var provider: String? = null
        instrumentation.runOnMainSync {
            provider = source.start({ _, _ -> }, { _ -> }, { events += it })
        }
        try {
            if (android.os.Build.VERSION.SDK_INT < 31) {
                assertEquals(AndroidLocationSource.GPS, provider)
                assertTrue(events.toString(), "location_fused_unavailable" in events)
                assertTrue(events.toString(), "location_registered_gps" in events)
                // No flush API before 31: Finish continues at once.
                val begin = System.nanoTime()
                assertFalse(runBlocking { source.flush(3_000) })
                assertTrue(System.nanoTime() - begin < 1_000_000_000L)
            } else assertNotNull(provider)
        } finally {
            instrumentation.runOnMainSync { source.stop() }
        }
        // Stopping twice is harmless.
        instrumentation.runOnMainSync { source.stop() }
    }
}
