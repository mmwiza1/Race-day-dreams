package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.*

/** Part 1C: summaries explain quality from observed facts and never show a misleading pace. */
class RecordingQualityPresentationTest {
    private val start = Instants.ofEpochSecond(1_800_000_000)

    private fun run(distance: Double?, seconds: Long, quality: RecordingQuality?) =
        ActivityRecord(
            "rdd:r",
            SourceIdentity("rdd", "r", "org.racedaydreams"),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + seconds),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            distance,
            Durations.ofMillis(seconds * 1000),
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
            recordingQuality = quality,
        )

    private val km: (Double) -> String = { "${(it / 10).toLong() / 100.0} km" }

    @Test
    fun aValidSlowWalkStillShowsItsAveragePace() {
        // 2 km in 70 minutes: 35 min/km is a real walking pace, not an error.
        val walk =
            run(
                2000.0,
                4200,
                RecordingQuality(
                    RecordingQualityLevel.MEASURED,
                    2000.0,
                    4_200_000,
                    5_000,
                    4_195_000,
                    0,
                    0,
                    false,
                ),
            )
        assertEquals("2100/km", sharedRecordedElapsedPace(walk, false) { it.toLong().toString() })
        assertNull(sharedRecordingQualityNotice(walk, km))
    }

    @Test
    fun aPartialRunShowsWhatWasObservedAndNoPace() {
        val partial =
            run(
                null,
                4223,
                RecordingQuality(
                    RecordingQualityLevel.PARTIAL,
                    180.0,
                    4_223_000,
                    10_000,
                    60_000,
                    4_153_000,
                    4_153_000,
                    false,
                ),
            )
        assertNull(sharedRecordedElapsedPace(partial, false) { it.toString() })
        val notice = assertNotNull(sharedRecordingQualityNotice(partial, km))
        assertTrue("No positions were received" in notice, notice)
        assertTrue("0.18 km was observed by GPS" in notice, notice)
        assertTrue("Possible duplicate runs" in notice, notice)
        // States the fact; never guesses a cause such as Battery Saver or the operating system.
        assertFalse(notice.contains("Battery") || notice.contains("Android"), notice)
    }

    @Test
    fun timeOnlyAndLateAcquisitionAreExplained() {
        val timeOnly =
            run(
                null,
                1800,
                RecordingQuality(
                    RecordingQualityLevel.TIME_ONLY,
                    null,
                    1_800_000,
                    1_800_000,
                    0,
                    0,
                    0,
                    false,
                ),
            )
        assertTrue(sharedRecordingQualityNotice(timeOnly, km)!!.startsWith("Time-only run."))
        val lateFix =
            run(
                5000.0,
                1800,
                RecordingQuality(
                    RecordingQualityLevel.MEASURED,
                    5000.0,
                    1_800_000,
                    75_000,
                    1_725_000,
                    15_000,
                    15_000,
                    false,
                ),
            )
        assertTrue(
            sharedRecordingQualityNotice(lateFix, km)!!.contains(
                "distance before that was not recorded"
            )
        )
        // Imported and legacy runs are never given a quality note.
        assertNull(sharedRecordingQualityNotice(run(5000.0, 1800, null), km))
    }
}
