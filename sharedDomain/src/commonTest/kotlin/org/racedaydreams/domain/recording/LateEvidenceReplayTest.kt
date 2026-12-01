package org.racedaydreams.domain.recording

import kotlin.test.*
import org.racedaydreams.domain.time.*

/**
 * Replays of delivery shapes seen on devices (issue #54): late batches, starvation, duplicate
 * redelivery and pauses. Each fix goes through the same receipt qualification as the Android and
 * iOS recorders, and the one-second ticker is simulated with missingFix.
 */
class LateEvidenceReplayTest {
    private fun wall(t: Long) = Instants.ofEpochSecond(t / 1000, t % 1000 * 1000000)

    /** Runs east along the equator at [metres]; 3 m/s unless told otherwise. */
    private fun fix(t: Long, metres: Double, accuracy: Double? = 4.0, speed: Double? = 3.0) =
        RunMetricsEngine.Fix(
            wall(t),
            t,
            0.0,
            metres / 111194.92664455874,
            accuracy,
            null,
            null,
            speed,
        )

    private class Replay(start: Long = 0) {
        val engine = RunMetricsEngine(start, Instants.ofEpochSecond(start / 1000))
        var now = start
        var accepted = 0
        val rejected = mutableListOf<String?>()
        val late = mutableListOf<Long>()

        /** The service's one-second ticker until [until]. */
        fun silence(until: Long) {
            while (now + 1000 <= until) {
                now += 1000
                engine.missingFix(now, Instants.ofEpochSecond(now / 1000))
            }
        }

        fun deliver(received: Long, fixes: List<RunMetricsEngine.Fix>) {
            silence(received)
            now = received
            for (f in fixes) {
                if (!engine.qualifyDelivery(f, received, Instants.ofEpochSecond(received / 1000))) {
                    rejected += engine.deliveryRejection()
                    continue
                }
                if (engine.lastDeliveryWasLate()) late += f.monotonicMillis()
                if (engine.accept(f)) accepted++
            }
        }

        fun live(
            from: Long,
            to: Long,
            metresAt: (Long) -> Double,
            fix: (Long, Double) -> RunMetricsEngine.Fix,
        ) {
            var t = from
            while (t <= to) {
                deliver(t, listOf(fix(t, metresAt(t))))
                t += 1000
            }
        }
    }

    @Test
    fun lateBatchAfterScreenOffKeepsTheWholeRouteWithoutAnAgeLimit() {
        // 25 Nov mechanism: one minute live, then ten minutes of silence, then one batch with every
        // fix observed during the silence. The old receipt barrier discarded all of them.
        val r = Replay()
        r.live(0, 60_000, { it * 0.003 }) { t, m -> fix(t, m) }
        r.silence(660_000)
        assertTrue(r.engine.status(660_000).gps()!!.contains("temporarily lost"))
        val batch = (61..660).map { fix(it * 1000L, it * 3.0) }
        r.deliver(660_500, batch)
        assertEquals(661, r.accepted)
        assertTrue(r.rejected.isEmpty(), "${r.rejected}")
        assertEquals(1980.0, r.engine.status(660_500).metres(), 1e-6)
        assertEquals(1, r.engine.points().count { it.discontinuity() }) // only the first fix
        assertTrue(r.engine.events().none { it.type() == "GPS_LOST" })
        // Only the batch's final ten seconds count as live evidence.
        assertEquals(590, r.late.size)
        assertEquals("GPS ready", r.engine.status(660_500).gps())
    }

    @Test
    fun aBatchThatIsEntirelyOldNeverMakesTheLiveStateFreshOrInventsPace() {
        val r = Replay()
        r.live(0, 20_000, { it * 0.003 }) { t, m -> fix(t, m) }
        r.deliver(300_000, (21..240).map { fix(it * 1000L, it * 3.0) })
        assertEquals(240 * 3.0, r.engine.status(300_000).metres(), 1e-6)
        val status = r.engine.status(300_000)
        assertTrue(status.gps()!!.contains("temporarily lost"))
        assertNull(status.secondsPerKm())
        assertFalse(status.hasReliablePace())
        assertEquals(220, r.late.size)
    }

    @Test
    fun starvationLeavesAnHonestGapAndNeverBridgesDistance() {
        // 30 Nov shape: fixes stop for 2,285 s and resume at a distant position.
        val r = Replay()
        r.live(0, 60_000, { it * 0.003 }) { t, m -> fix(t, m) }
        r.silence(2_345_000)
        assertTrue(r.engine.status(2_345_000).gps()!!.contains("temporarily lost"))
        r.live(2_345_000, 2_350_000, { 7000.0 + (it - 2_345_000) * 0.003 }) { t, m -> fix(t, m) }
        // 180 m before the gap and 15 m after it; the 6.8 km in between is not invented.
        assertEquals(195.0, r.engine.status(2_350_000).metres(), 1e-6)
        val lost = r.engine.events().single { it.type() == "GPS_LOST" }
        assertEquals(60_000L, lost.monotonicMillis())
        assertEquals(
            2_345_000L,
            r.engine.events().last { it.type() == "GPS_RETURNED" }.monotonicMillis(),
        )
        val resumed = r.engine.points().first { it.fix().monotonicMillis() == 2_345_000L }
        assertTrue(resumed.discontinuity())
        assertEquals("GPS recovered", r.engine.status(2_345_000).gps())
    }

    @Test
    fun aGapInsideALateBatchIsNotBridged() {
        val r = Replay()
        r.live(0, 10_000, { it * 0.003 }) { t, m -> fix(t, m) }
        val batch =
            (11..30).map { fix(it * 1000L, it * 3.0) } +
                (60..70).map { fix(it * 1000L, 500.0 + it) }
        r.deliver(71_000, batch)
        assertEquals(30 * 3.0 + 10, r.engine.status(71_000).metres(), 1e-6)
        assertEquals(
            30_000L,
            r.engine.events().single { it.type() == "GPS_LOST" }.monotonicMillis(),
        )
    }

    @Test
    fun duplicateRedeliveryOfABatchIsRejectedWithoutChangingTheRoute() {
        val r = Replay()
        r.live(0, 5_000, { it * 0.003 }) { t, m -> fix(t, m) }
        val batch = (6..40).map { fix(it * 1000L, it * 3.0) }
        r.deliver(41_000, batch)
        val metres = r.engine.status(41_000).metres()
        val points = r.engine.pointCount()
        r.deliver(42_000, batch)
        assertEquals(metres, r.engine.status(42_000).metres())
        assertEquals(points, r.engine.pointCount())
        assertEquals(List<String?>(35) { "GPS_FIX_ORDER" }, r.rejected)
    }

    @Test
    fun fixesObservedBeforeTheSessionStartedAreRejected() {
        val r = Replay(start = 10_000)
        r.deliver(10_500, listOf(fix(5_000, 0.0), fix(10_200, 1.0)))
        assertEquals(listOf<String?>("GPS_FIX_STALE"), r.rejected)
        assertEquals(1, r.engine.pointCount())
    }

    @Test
    fun lateFixesObservedBeforeAPauseStayInTheirSegmentAndPausedFixesAddNoDistance() {
        val r = Replay()
        r.live(0, 10_000, { it * 0.003 }) { t, m -> fix(t, m) }
        r.silence(40_000)
        // The runner pauses from the notification; waking the screen releases the batch.
        r.engine.pause(40_000, wall(40_000))
        val running = (11..39).map { fix(it * 1000L, it * 3.0) }
        val pausedWalk = (40..45).map { fix(it * 1000L, 117.0 + (it - 39) * 1.0, speed = 1.0) }
        r.deliver(46_000, running + pausedWalk)
        val paused = r.engine.status(46_000)
        assertTrue(paused.paused())
        assertEquals(117.0, paused.metres(), 1e-6)
        assertEquals(40_000L, paused.movingMillis())
        assertEquals(39_000L, r.engine.points().last().activeMillis())
        assertEquals("GPS ready · paused", paused.gps())
        r.now = 50_000
        r.engine.resume(50_000, wall(50_000))
        // Queued while paused, observed before the resume: not route evidence.
        r.deliver(50_500, listOf(fix(49_000, 130.0)))
        // Part 1C: the rejection names the committed boundary it crossed.
        assertEquals("GPS_FIX_BEFORE_RESUME", r.rejected.last())
        r.live(51_000, 53_000, { 200.0 + (it - 51_000) * 0.003 }) { t, m -> fix(t, m) }
        assertEquals(123.0, r.engine.status(53_000).metres(), 1e-6)
        assertEquals(43_000L, r.engine.status(53_000).movingMillis())
    }

    @Test
    fun anAutomaticPauseIsNotTriggeredByLateFixes() {
        // The service consults AutoPausePolicy only for fixes that are not late.
        val r = Replay()
        r.live(0, 5_000, { it * 0.003 }) { t, m -> fix(t, m) }
        r.deliver(100_000, (6..80).map { fix(it * 1000L, 15.0, speed = 0.0) })
        assertEquals((6..80).map { it * 1000L }, r.late)
    }
}
