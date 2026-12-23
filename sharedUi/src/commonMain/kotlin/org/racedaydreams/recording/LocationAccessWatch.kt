package org.racedaydreams.recording

/**
 * What a change to location access means for a run being recorded. Time always continues; distance
 * stops with the access and continues with it, and the gap is never filled in.
 */
internal class LocationAccessWatch {
    enum class Change {
        NONE,
        LOST,
        RESTORED,
    }

    private var lost = false

    /** Call when a run starts, which needs access. */
    fun recordingStarted() {
        lost = false
    }

    fun changed(granted: Boolean, recording: Boolean): Change =
        when {
            !recording -> Change.NONE
            !granted && !lost -> Change.LOST.also { lost = true }
            granted && lost -> Change.RESTORED.also { lost = false }
            else -> Change.NONE
        }

    companion object {
        const val LOST_NOTICE =
            "Location access is off, so distance has stopped. Your time is still being recorded. Allow location for this app in iPhone Settings to continue the route."
    }
}
