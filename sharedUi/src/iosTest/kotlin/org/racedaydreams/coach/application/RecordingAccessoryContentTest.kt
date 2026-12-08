package org.racedaydreams.coach.application

import kotlin.test.Test
import kotlin.test.assertEquals
import org.racedaydreams.domain.recording.RunMetricsEngine

/** 6D: the accessory shows only the recorder's published time and recorded distance. */
class RecordingAccessoryContentTest {
    private fun status(metres: Double, elapsed: Long, paused: Boolean = false) =
        RunMetricsEngine.Status(metres, elapsed, elapsed, null, "GPS good", paused)

    @Test
    fun recordingShowsElapsedTimeAndTheRecordedDistance() {
        val content = RecordingAccessoryContent.of(status(2_437.0, 754_000), false, false)
        assertEquals("Recording", content.title)
        assertEquals("0:12:34 · 2.4 km", content.detail)
        assertEquals("Return to recording", content.accessibilityLabel)
        assertEquals("Recording, 0:12:34, 2.4 kilometres", content.accessibilityValue)
        assertEquals(
            "0:12:34 · 1.5 mi",
            RecordingAccessoryContent.of(status(2_437.0, 754_000), false, true).detail,
        )
    }

    @Test
    fun noDistanceIsShownBeforeAnyIsRecorded() {
        val content = RecordingAccessoryContent.of(status(0.0, 5_000), false, false)
        assertEquals("0:00:05", content.detail)
    }

    @Test
    fun pausedAndSavingAreStatedPlainly() {
        assertEquals(
            "Recording paused",
            RecordingAccessoryContent.of(status(100.0, 60_000, paused = true), false, false).title,
        )
        assertEquals(
            "Saving run",
            RecordingAccessoryContent.of(status(100.0, 60_000), true, false).title,
        )
        assertEquals("Return", RecordingAccessoryContent.of(null, false, false).detail)
    }
}
