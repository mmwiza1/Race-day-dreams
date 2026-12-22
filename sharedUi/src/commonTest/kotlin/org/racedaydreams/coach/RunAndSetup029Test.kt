package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.*

class RunAndSetup029Test {
    private val start = Instants.ofEpochSecond(1_800_000_000)

    private fun run(elapsed: Long, moving: Long?, metres: Double? = 1000.0) =
        ActivityRecord(
            "rdd:r",
            SourceIdentity("rdd", "r", "org.racedaydreams"),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + elapsed),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            metres,
            moving?.let { Durations.ofMillis(it * 1000) },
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

    private val pace: (Double) -> String = { "${it.toLong() / 60}:${it.toLong() % 60}" }

    @Test
    fun aPausedRunLeadsWithMovingPaceAndOthersKeepElapsed() {
        val paused = run(448, 366)
        assertTrue(runWasPaused(paused))
        assertEquals("6:6/km", sharedRecordedMovingPace(paused, false, pace))
        assertEquals("7:28/km", sharedRecordedElapsedPace(paused, false, pace))
        assertNull(sharedRecordedMovingPace(run(448, 448), false, pace))
        assertNull(sharedRecordedMovingPace(run(448, null), false, pace))
        assertNull(sharedRecordedMovingPace(run(448, 0), false, pace))
        // Time only: paused, but there is no distance to work a pace out from.
        assertNull(sharedRecordedMovingPace(run(448, 366, null), false, pace))
    }

    @Test
    fun countdownsReadAsAClock() {
        assertEquals("4:42", countdownClock(282_000))
        assertEquals("0:05", countdownClock(5_000))
        assertEquals("1:02:05", countdownClock(3_725_000))
    }

    @Test
    fun baselineDraftKeepsTextExactlyAsTypedAndIgnoresDamage() {
        val draft = BaselineDraft(true, "12.", "3", "", "24:", "", "", "6:30", "x\"y")
        assertEquals(draft, BaselineDraft.decode(draft.encode()))
        assertNull(BaselineDraft.decode(null))
        assertNull(BaselineDraft.decode("not json"))
    }
}
