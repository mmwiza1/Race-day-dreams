package org.racedaydreams.domain.recording

import kotlin.test.*
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.activity.RecordingQualityAssessor.Observation
import org.racedaydreams.domain.activity.RecordingQualityAssessor.Pause
import org.racedaydreams.domain.execution.RecordingCueCoordinator
import org.racedaydreams.domain.execution.WorkoutExecutionCoordinator
import org.racedaydreams.domain.execution.WorkoutExecutionEngine
import org.racedaydreams.domain.time.*

/** Part 1C: quality thresholds, eligibility, live coaching separation and boundaries. */
class RecordingQualityTest {
    private val second = 1_000L
    private val minute = 60_000L

    /** Fixes every second over [from, to], one continuous segment starting at [from]. */
    private fun covered(from: Long, to: Long): List<Observation> =
        (from..to step second).mapIndexed { i, t -> Observation(t, i == 0) }

    private fun assess(
        end: Long,
        observations: List<Observation>,
        pauses: List<Pause> = emptyList(),
    ) = RecordingQualityAssessor.assess(0, end, observations, pauses, 1000.0, false)

    // --- Thresholds -------------------------------------------------------------------------

    @Test
    fun aContinuousRunIsMeasuredAndAcquisitionIsKeptSeparate() {
        val q = assess(30 * minute, covered(20 * second, 30 * minute))
        assertEquals(RecordingQualityLevel.MEASURED, q.level)
        assertEquals(20 * second, q.acquisitionMillis)
        assertEquals(0L, q.uncoveredMillis)
        assertEquals(30 * minute - 20 * second, q.coveredMillis)
    }

    @Test
    fun aShortRunMissingTwoMinutesIsNotMeasured() {
        // Five minutes, the last two without evidence: never covered by a fixed 120 s tolerance.
        val q = assess(5 * minute, covered(0, 3 * minute))
        assertEquals(RecordingQualityLevel.PARTIAL, q.level)
        assertEquals(2 * minute, q.uncoveredMillis)
    }

    @Test
    fun theShortRunAllowanceIsThirtySeconds() {
        assertEquals(
            RecordingQualityLevel.MEASURED,
            assess(5 * minute, covered(0, 5 * minute - 30 * second)).level,
        )
        assertEquals(
            RecordingQualityLevel.PARTIAL,
            assess(5 * minute, covered(0, 5 * minute - 31 * second)).level,
        )
    }

    @Test
    fun anHourAllowsFivePercentInShortGapsButNoLongInterruption() {
        fun withGaps(gap: Long, count: Int): RecordingQuality {
            val out = mutableListOf<Observation>()
            var t = 0L
            repeat(count) {
                out +=
                    covered(t, t + 10 * minute).mapIndexed { i, o ->
                        o.copy(discontinuity = i == 0)
                    }
                t += 10 * minute + gap
            }
            out += covered(t, 60 * minute)
            return assess(60 * minute, out)
        }
        // Three gaps of 59 s = 177 s, under 5% of an hour (180 s).
        assertEquals(RecordingQualityLevel.MEASURED, withGaps(59 * second, 3).level)
        // Four gaps of 59 s = 236 s: over the allowance.
        assertEquals(RecordingQualityLevel.PARTIAL, withGaps(59 * second, 4).level)
        // One interruption just over two minutes is partial however long the run.
        val long =
            assess(
                120 * minute,
                covered(0, 60 * minute) + covered(60 * minute + 121 * second, 120 * minute),
            )
        assertEquals(RecordingQualityLevel.PARTIAL, long.level)
        assertEquals(121 * second, long.longestGapMillis)
        val fine =
            assess(
                120 * minute,
                covered(0, 60 * minute) + covered(60 * minute + 119 * second, 120 * minute),
            )
        assertEquals(RecordingQualityLevel.MEASURED, fine.level)
    }

    @Test
    fun theThirtiethOfNovemberShapeIsPartialAndKeepsItsObservedDistance() {
        val q = assess(4223 * second, covered(10 * second, 70 * second))
        assertEquals(RecordingQualityLevel.PARTIAL, q.level)
        assertEquals(1000.0, q.observedMetres)
        assertEquals(60 * second, q.coveredMillis)
        assertEquals((4223L - 70) * second, q.longestGapMillis)
    }

    @Test
    fun longAcquisitionCountsBeyondItsGraceAndATrailingGapCounts() {
        // GPS found after three minutes of a 30 minute run: two minutes uncounted distance.
        val late = assess(30 * minute, covered(3 * minute, 30 * minute))
        assertEquals(RecordingQualityLevel.PARTIAL, late.level)
        assertEquals(3 * minute, late.acquisitionMillis)
        // Within the 60 s grace it is normal acquisition.
        assertEquals(
            RecordingQualityLevel.MEASURED,
            assess(30 * minute, covered(50 * second, 30 * minute)).level,
        )
        // Three minutes with no positions before Finish.
        assertEquals(
            RecordingQualityLevel.PARTIAL,
            assess(30 * minute, covered(0, 27 * minute)).level,
        )
    }

    @Test
    fun pausesAreNeitherCoveredNorUncovered() {
        val q =
            assess(
                40 * minute,
                covered(0, 15 * minute) + covered(25 * minute, 40 * minute),
                listOf(Pause(15 * minute, 25 * minute)),
            )
        assertEquals(RecordingQualityLevel.MEASURED, q.level)
        assertEquals(30 * minute, q.activeMillis)
        assertEquals(0L, q.uncoveredMillis)
    }

    @Test
    fun timeOnlyNeedsAlmostNoRouteButAShortCoveredRecordingIsMeasured() {
        assertEquals(RecordingQualityLevel.TIME_ONLY, assess(5 * minute, emptyList()).level)
        assertEquals(
            RecordingQualityLevel.TIME_ONLY,
            assess(5 * minute, listOf(Observation(10 * second, true))).level,
        )
        val thin = assess(5 * minute, covered(0, 20 * second))
        assertEquals(RecordingQualityLevel.TIME_ONLY, thin.level)
        assertNull(thin.observedMetres)
        assertEquals(
            RecordingQualityLevel.MEASURED,
            assess(10 * second, covered(0, 10 * second)).level,
        )
    }

    @Test
    fun slowWalkingWithContinuousFixesIsMeasured() {
        // Quality is coverage, never pace: 15 min/km for 45 minutes.
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        for (t in 0..2700L) assertTrue(e.accept(fix(t * second, t * 1.11, speed = 1.11)))
        e.event("FINISH", 2700 * second, Instants.ofEpochSecond(2700))
        val q = RecordingTimeline.quality(0, 2700 * second, e.points(), e.events(), false)
        assertEquals(RecordingQualityLevel.MEASURED, q.level)
    }

    @Test
    fun aLateBatchThatFillsTheSilenceKeepsTheRunMeasured() {
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        for (t in 0..60L) deliver(e, t * second, t * 3.0, t * second)
        for (t in 61..660L) e.missingFix(t * second, Instants.ofEpochSecond(t))
        for (t in 61..660L) deliver(e, t * second, t * 3.0, 660_500)
        val q = RecordingTimeline.quality(0, 661 * second, e.points(), e.events(), false)
        assertEquals(RecordingQualityLevel.MEASURED, q.level)
        assertEquals(1980.0, q.observedMetres!!, 1e-6)
    }

    // --- Eligibility --------------------------------------------------------------------------

    private val start = Instants.ofEpochSecond(1_800_000_000)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun samples(seconds: Long, gapAfter: Long? = null) =
        (0..seconds).map { t ->
            DistanceSample(
                Durations.ofMillis(t * 1000),
                t * 3.0,
                null,
                null,
                null,
                t == 0L || t == gapAfter,
            )
        }

    private fun activity(
        id: String,
        provider: String,
        quality: RecordingQuality?,
        distance: Double?,
        samples: List<DistanceSample> = emptyList(),
        workout: String? = null,
        shoe: String? = null,
        seconds: Long = 1800,
    ) =
        ActivityRecord(
            id,
            SourceIdentity(
                provider,
                id,
                if (provider == "rdd") "org.racedaydreams" else "com.sec.android.app.shealth",
            ),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + seconds),
            utc,
            utc,
            distance,
            Durations.ofMillis(seconds * 1000),
            null,
            null,
            null,
            null,
            null,
            null,
            samples,
            emptyList(),
            workout,
            shoe,
            recordingQuality = quality,
        )

    private fun quality(level: RecordingQualityLevel) =
        RecordingQuality(
            level,
            if (level == RecordingQualityLevel.TIME_ONLY) null else 5400.0,
            1_800_000,
            5_000,
            1_000_000,
            795_000,
            700_000,
            false,
        )

    @Test
    fun incompleteRecordingsCarryNoCountedDistance() {
        assertFailsWith<IllegalArgumentException> {
            activity("rdd:x", "rdd", quality(RecordingQualityLevel.PARTIAL), 5400.0)
        }
        val partial =
            activity("rdd:x", "rdd", quality(RecordingQualityLevel.PARTIAL), null, samples(1800))
        assertEquals(RecordingEvidence.Evidence.PARTIAL, RecordingEvidence.of(partial))
        assertFalse(RecordingEvidence.countsDistance(partial))
        assertTrue(RecordingEvidence.countsDuration(partial))
        assertEquals(
            RecordingEvidence.Evidence.LEGACY,
            RecordingEvidence.of(activity("rdd:y", "rdd", null, 5400.0)),
        )
        assertEquals(
            RecordingEvidence.Evidence.EXTERNAL,
            RecordingEvidence.of(activity("hc:z", "health-connect", null, 5400.0)),
        )
    }

    @Test
    fun partialSamplesNeverBecomeBestEffortsOrSplits() {
        val measured =
            activity("rdd:m", "rdd", quality(RecordingQualityLevel.MEASURED), 5400.0, samples(1800))
        val partial =
            activity("rdd:p", "rdd", quality(RecordingQualityLevel.PARTIAL), null, samples(1800))
        assertTrue(BestEffortCalculator.calculate(measured).efforts().isNotEmpty())
        assertTrue(BestEffortCalculator.calculate(partial).efforts().isEmpty())
        assertEquals(SampleQuality.UNAVAILABLE, BestEffortCalculator.calculate(partial).quality())
        assertTrue(SplitCalculator.calculate(partial, 1000.0).splits().isEmpty())
    }

    @Test
    fun aReliableImportIsCountedInsteadOfAnIncompleteRecordingAndKeepsItsLinks() {
        val partial =
            activity(
                "rdd:p",
                "rdd",
                quality(RecordingQualityLevel.PARTIAL),
                null,
                samples(1800),
                "workout-1",
                "shoe-1",
            )
        val health = activity("hc:h", "health-connect", null, 11140.0)
        val session = PhysicalRunSessions.sessions(listOf(partial, health)).single()
        assertEquals("hc:h", session.counted.id())
        assertEquals("workout-1", session.counted.plannedWorkoutId())
        assertEquals("shoe-1", session.counted.shoeId())
        assertEquals(listOf("rdd:p"), session.duplicates.map { it.id() })
        // Shoe mileage counts the run once, with the import's distance.
        val shoe = Shoe("shoe-1", "Trainer", "Daily", null, null, false, null, false)
        assertEquals(
            11140.0,
            ShoeMileage.calculate(shoe, listOf(partial, health), CalendarDates.of(2027, 1, 1))
                .recordedDistanceMetres(),
            1e-6,
        )
        // The athlete can choose the native recording instead, and undo that choice.
        val chosen = partial.withDuplicateChoices(mapOf("hc:h" to DuplicateRunChoice.COUNT_THIS))
        assertEquals(
            "rdd:p",
            PhysicalRunSessions.sessions(listOf(chosen, health)).single().counted.id(),
        )
        val undone = chosen.withDuplicateChoices(emptyMap())
        assertEquals(
            "hc:h",
            PhysicalRunSessions.sessions(listOf(undone, health)).single().counted.id(),
        )
        // A measured native recording still wins by source priority, as before.
        val measured =
            activity(
                "rdd:m",
                "rdd",
                quality(RecordingQualityLevel.MEASURED),
                11000.0,
                samples(1800),
            )
        assertEquals(
            "rdd:m",
            PhysicalRunSessions.sessions(listOf(measured, health)).single().counted.id(),
        )
    }

    @Test
    fun partialRunsAreNotComparableOrScoredOnDistance() {
        val partial =
            activity("rdd:p", "rdd", quality(RecordingQualityLevel.PARTIAL), null, samples(1800))
        val earlier =
            activity("rdd:e", "rdd", quality(RecordingQualityLevel.MEASURED), 5400.0)
                .copy(
                    start = Instants.ofEpochSecond(start.getEpochSecond() - 7 * 86400),
                    end = Instants.ofEpochSecond(start.getEpochSecond() - 7 * 86400 + 1800),
                )
        assertTrue(ComparableRuns.find(partial, listOf(earlier), emptyList()).isEmpty())
        assertTrue(ComparableRuns.find(earlier, listOf(partial), emptyList()).isEmpty())
    }

    // --- Live coaching separation (3A) --------------------------------------------------------

    private fun fix(t: Long, metres: Double, speed: Double? = 3.0) =
        RunMetricsEngine.Fix(
            Instants.ofEpochSecond(t / 1000),
            t,
            0.0,
            metres / 111194.92664455874,
            4.0,
            null,
            null,
            speed,
        )

    private fun deliver(e: RunMetricsEngine, t: Long, metres: Double, received: Long): Boolean =
        e.qualifyDelivery(fix(t, metres), received, Instants.ofEpochSecond(received / 1000)) &&
            e.accept(fix(t, metres))

    @Test
    fun aLateBatchNeverReplaysSplitsOrRaceCuesAndFreshEvidenceDoesNotReleaseThem() {
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        val cues = RecordingCueCoordinator()
        fun cueIds(time: Long): List<String> {
            val update =
                cues.update(
                    e.status(time),
                    null,
                    emptyList(),
                    RecordingCueCoordinator.RaceTarget(4000.0, null),
                    false,
                    45000,
                    false,
                    true,
                )
            return listOfNotNull(update.selected()?.id())
        }
        for (t in 0..200L) deliver(e, t * second, t * 3.0, t * second)
        assertTrue(cueIds(200 * second).isEmpty())
        // 600 s observed while the phone held them, released at once: 1,800 m more.
        for (t in 201..800L) e.missingFix(t * second, Instants.ofEpochSecond(t))
        for (t in 201..800L) deliver(e, t * second, t * 3.0, 800_500)
        val status = e.status(800_500)
        assertEquals(2400.0, status.metres(), 1e-6)
        // The batch's last ten seconds are fresh, so they count as live (30 m).
        assertEquals(630.0, status.coachingMetres(), 1e-6)
        val replayed = cueIds(800_500)
        assertTrue(replayed.isEmpty(), "Cue replayed from history: $replayed")
        // Fresh evidence after the batch does not release the passed 1 km, 2 km or halfway cues.
        for (t in 801..900L) {
            deliver(e, t * second, t * 3.0, t * second)
            assertTrue(
                cueIds(t * second).none { it == "split-1" || it == "split-2" || it == "race-half" }
            )
        }
        // The next threshold reached live is announced.
        val next =
            (901..1100L).flatMap { t ->
                deliver(e, t * second, t * 3.0, t * second)
                cueIds(t * second)
            }
        assertTrue("split-3" in next, "$next")
    }

    @Test
    fun delayedDistanceNeverMovesTheWorkoutCursorButTimeStepsStillAdvance() {
        val steps =
            listOf(
                WorkoutExecutionEngine.Step(
                    "1 km",
                    WorkoutSegment.Kind.RUN,
                    1000.0,
                    null,
                    null,
                    null,
                    null,
                ),
                WorkoutExecutionEngine.Step(
                    "2 min",
                    WorkoutSegment.Kind.RECOVERY,
                    null,
                    120_000,
                    null,
                    null,
                    null,
                ),
            )
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        val workout = WorkoutExecutionCoordinator(steps)
        for (t in 0..60L) deliver(e, t * second, t * 3.0, t * second)
        workout.update(e.status(60 * second))
        for (t in 61..400L) e.missingFix(t * second, Instants.ofEpochSecond(t))
        for (t in 61..400L) deliver(e, t * second, t * 3.0, 400_500)
        val afterBatch = workout.update(e.status(400_500))
        // 1,200 m recorded, but only 180 m live: the 1 km step is not completed retrospectively.
        assertEquals(0, afterBatch.state()!!.index())
        assertTrue(afterBatch.newEvents().none { it.type() == "STEP_COMPLETED" })
        // Live distance completes it, then the time-based step advances on moving time.
        var t = 401L
        while (workout.update(e.status(t * second)).state()!!.index() == 0) {
            deliver(e, t * second, 1200.0 + (t - 400) * 3.0, t * second)
            t++
        }
        assertEquals(1, workout.update(e.status(t * second)).state()!!.index())
        val stepStart = t
        while (workout.update(e.status(t * second)).state()!!.index() == 1) {
            deliver(e, t * second, 1200.0 + (t - 400) * 3.0, t * second)
            t++
        }
        assertTrue(t - stepStart in 119..122, "${t - stepStart}")
        assertTrue(e.events().any { it.type() == RunMetricsEngine.LATE_DISTANCE })
    }

    // --- Finish and pause boundaries (3B, 3C) -------------------------------------------------

    @Test
    fun pendingFixesBeforeFinishAreKeptAndLaterOnesCannotExtendTheRun() {
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        for (t in 0..10L) deliver(e, t * second, t * 3.0, t * second)
        e.finishAt(15 * second)
        // A flush releases fixes observed before Finish.
        assertTrue(deliver(e, 12 * second, 36.0, 16 * second))
        assertTrue(deliver(e, 15 * second, 45.0, 16 * second))
        // Observed after Finish: rejected, with its own reason.
        assertFalse(
            e.qualifyDelivery(fix(16 * second, 48.0), 17 * second, Instants.ofEpochSecond(17))
        )
        assertEquals("GPS_FIX_AFTER_FINISH", e.deliveryRejection())
        assertFalse(e.accept(fix(17 * second, 51.0)))
        assertEquals(15 * second, e.points().last().fix().monotonicMillis())
        // A second finish boundary can only move earlier, never extend the run.
        e.finishAt(60 * second)
        assertFalse(e.accept(fix(20 * second, 60.0)))
    }

    @Test
    fun aFixFromBeforeACommittedResumeIsRejectedWithItsReason() {
        val e = RunMetricsEngine(0, Instants.ofEpochSecond(0))
        for (t in 0..10L) deliver(e, t * second, t * 3.0, t * second)
        e.pause(20 * second, Instants.ofEpochSecond(20))
        e.resume(60 * second, Instants.ofEpochSecond(60))
        assertFalse(
            e.qualifyDelivery(fix(15 * second, 45.0), 61 * second, Instants.ofEpochSecond(61))
        )
        assertEquals("GPS_FIX_BEFORE_RESUME", e.deliveryRejection())
        // Movement observed during the manual pause never counts.
        assertFalse(
            e.qualifyDelivery(fix(40 * second, 500.0), 62 * second, Instants.ofEpochSecond(62))
        )
        assertEquals(30.0, e.status(62 * second).metres(), 1e-6)
    }
}
