package org.racedaydreams.domain.recording

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.*

class RecordingCoverageTest {
    private val start = Instants.ofEpochSecond(1_800_000_000)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun sample(seconds: Long, metres: Double, gap: Boolean = false) =
        DistanceSample(Durations.ofMillis(seconds * 1000), metres, null, null, null, gap)

    private fun run(elapsedSeconds: Long, movingSeconds: Long, samples: List<DistanceSample>) =
        ActivityRecord(
            "run",
            SourceIdentity("local", "run", null),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + elapsedSeconds),
            utc,
            utc,
            samples.last().distanceMetres(),
            Durations.ofMillis(movingSeconds * 1000),
            null,
            null,
            null,
            null,
            null,
            null,
            samples,
            emptyList(),
            null,
            null,
        )

    @Test
    fun aContinuousRunIsCoveredAndAcquisitionIsNotCountedAgainstIt() {
        val samples = (20L..1800L).map { sample(it, (it - 20) * 3.0, it == 20L) }
        val activity = run(1800, 1800, samples)
        assertEquals(0L, RecordingCoverage.uncoveredMillis(activity))
        assertFalse(RecordingCoverage.isPartial(activity))
    }

    @Test
    fun theThirtiethOfNovemberShapeIsPartial() {
        // 60 s of fixes, then nothing for the rest of a 70 minute run.
        val samples = (10L..70L).map { sample(it, (it - 10) * 3.0, it == 10L) }
        val activity = run(4223, 4223, samples)
        assertEquals((4223L - 10 - 60) * 1000, RecordingCoverage.uncoveredMillis(activity))
        assertTrue(RecordingCoverage.isPartial(activity))
    }

    @Test
    fun aShortGapIsToleratedButALongOneIsNot() {
        fun withGap(seconds: Long): ActivityRecord {
            val before = (0L..600L).map { sample(it, it * 3.0, it == 0L) }
            val after =
                (600L + seconds..1800L).map {
                    sample(it, 1800.0 + (it - 600 - seconds) * 3.0, it == 600L + seconds)
                }
            return run(1800, 1800, before + after)
        }
        assertFalse(RecordingCoverage.isPartial(withGap(90)))
        assertTrue(RecordingCoverage.isPartial(withGap(300)))
    }

    @Test
    fun aPauseIsNotAGapBecauseMovingTimeExcludesIt() {
        val before = (0L..900L).map { sample(it, it * 3.0, it == 0L) }
        val after = (1500L..2400L).map { sample(it, 2700.0 + (it - 1500) * 3.0, it == 1500L) }
        val activity = run(2400, 1800, before + after)
        assertFalse(RecordingCoverage.isPartial(activity))
    }

    @Test
    fun runsWithoutSamplesAreNeverJudgedPartial() {
        val manual =
            run(1800, 1800, listOf(sample(0, 0.0), sample(1800, 5000.0)))
                .copy(samples = emptyList())
        assertNull(RecordingCoverage.uncoveredMillis(manual))
        assertFalse(RecordingCoverage.isPartial(manual))
    }
}
