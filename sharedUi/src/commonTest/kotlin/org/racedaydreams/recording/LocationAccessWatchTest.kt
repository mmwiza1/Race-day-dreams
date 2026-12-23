package org.racedaydreams.recording

import kotlin.test.*
import org.racedaydreams.recording.LocationAccessWatch.Change

/** 0.31: access turned off and on again during a run used to end the route for good. */
class LocationAccessWatchTest {
    @Test
    fun accessLostAndGivenBackDuringARunRestartsLocationOnce() {
        val watch = LocationAccessWatch()
        watch.recordingStarted()
        assertEquals(Change.NONE, watch.changed(granted = true, recording = true))
        assertEquals(Change.LOST, watch.changed(granted = false, recording = true))
        assertEquals(Change.NONE, watch.changed(granted = false, recording = true))
        assertEquals(Change.RESTORED, watch.changed(granted = true, recording = true))
        assertEquals(Change.NONE, watch.changed(granted = true, recording = true))
    }

    @Test
    fun changesOutsideARunNeverStartLocationNowOrInTheNextRun() {
        val watch = LocationAccessWatch()
        assertEquals(Change.NONE, watch.changed(granted = false, recording = false))
        assertEquals(Change.NONE, watch.changed(granted = true, recording = false))
        watch.recordingStarted()
        assertEquals(Change.LOST, watch.changed(granted = false, recording = true))
        // That run ended without access; the next one starts afresh.
        watch.recordingStarted()
        assertEquals(Change.NONE, watch.changed(granted = true, recording = true))
    }
}
