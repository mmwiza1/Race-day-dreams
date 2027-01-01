package org.racedaydreams.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.activity.RunAnalysis.Tint
import org.racedaydreams.domain.polish.RoutePresentation
import org.racedaydreams.domain.polish.RouteRenderGeometry
import org.racedaydreams.domain.presentation.DreamRouteProgress
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.time.*

/** 0.40, Checkpoint G: what the run analysis cards may and may not draw. */
class RunAnalysis040Test {
    private val start = Instants.ofEpochSecond(1_798_000_000)

    /** A sample every 10 s at [pace] seconds per km for each metre reached. */
    private fun run(
        metres: Double = 4000.0,
        provider: String = "health-connect",
        breakAt: Double? = null,
        heartRate: (Double) -> Double? = { null },
        elevation: (Double) -> Double? = { null },
        pace: (Double) -> Double = { 300.0 },
    ): ActivityRecord {
        val samples = mutableListOf<DistanceSample>()
        var at = 0.0
        var time = 0L
        var broken = false
        while (at <= metres) {
            val gap = breakAt != null && at >= breakAt && !broken
            if (gap) {
                broken = true
                time += 120
            }
            samples +=
                DistanceSample(
                    Durations.ofSeconds(time),
                    at,
                    heartRate(at),
                    null,
                    elevation(at),
                    gap,
                )
            at += 10_000 / pace(at)
            time += 10
        }
        val offset = Offsets.ofTotalSeconds(0)
        return ActivityRecord(
            "run",
            SourceIdentity(provider, "run", null),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + time),
            offset,
            offset,
            samples.last().distanceMetres(),
            Durations.ofSeconds(time),
            null,
            null,
            null,
            null,
            null,
            "",
            samples,
            emptyList(),
            null,
            null,
        )
    }

    @Test
    fun aSteadyRunHasAFlatPaceLine() {
        val curve = assertNotNull(RunAnalysis.pace(run()))
        assertEquals(300.0, curve.low, 0.01)
        assertEquals(300.0, curve.high, 0.01)
        assertFalse(curve.hasGaps)
    }

    @Test
    fun aFasterSecondHalfIsFasterWhereItHappened() {
        val curve = assertNotNull(RunAnalysis.pace(run { if (it < 2000) 360.0 else 300.0 }))
        val places = curve.stretches.flatten()
        assertTrue(places.filter { it.metres < 1850 }.all { it.value > 355 })
        assertTrue(places.filter { it.metres > 2150 }.all { it.value < 305 })
    }

    @Test
    fun noLineCrossesAPauseOrGap() {
        val run = run(breakAt = 2000.0, heartRate = { 150.0 }, elevation = { 12.0 })
        for (curve in
            listOf(
                RunAnalysis.pace(run),
                RunAnalysis.heartRate(run),
                RunAnalysis.elevation(run, emptyList()),
            )) {
            assertEquals(2, assertNotNull(curve).stretches.size)
            assertTrue(curve.hasGaps)
            assertTrue(curve.stretches[0].last().metres <= 2000)
            assertTrue(curve.stretches[1].first().metres >= 2000)
        }
        // The two minutes stopped are not read as slow running.
        assertEquals(300.0, RunAnalysis.pace(run)!!.high, 0.01)
    }

    @Test
    fun missingReadingsLeaveAGapAndNoReadingsLeaveNoCard() {
        assertNull(RunAnalysis.heartRate(run()))
        assertNull(RunAnalysis.elevation(run(), emptyList()))
        val dropped = run(heartRate = { if (it in 1000.0..2000.0) null else 150.0 })
        assertEquals(2, assertNotNull(RunAnalysis.heartRate(dropped)).stretches.size)
    }

    @Test
    fun aShortStretchHasNoPaceAndSamplesAreNeededForAny() {
        assertNull(RunAnalysis.pace(run(metres = 150.0)))
        assertNull(RunAnalysis.pace(run(metres = 5.0)))
    }

    @Test
    fun phoneHeightsNeedTheirAccuracy() {
        val run = run(provider = "rdd", elevation = { 10.0 })
        assertNull(RunAnalysis.elevation(run, emptyList()))
        assertNotNull(RunAnalysis.elevation(run, route(vertical = 4.0)))
        assertNull(RunAnalysis.elevation(run, route(vertical = 25.0)))
    }

    /** 3.2 km round a loop, faster in the second half, with an optional heart-rate drop-out. */
    private fun route(
        vertical: Double = 4.0,
        steady: Boolean = false,
        pulseUntil: Double = 1e9,
    ): List<RunMetricsEngine.Point> {
        val engine = RunMetricsEngine(0, start)
        var metres = 0.0
        var time = 0L
        while (metres < 3200) {
            val angle = 2 * PI * metres / 1600
            if (metres < pulseUntil) engine.heartRate(140 + metres / 100, time)
            engine.accept(
                RunMetricsEngine.Fix(
                    Instants.ofEpochSecond(start.getEpochSecond() + time / 1000),
                    time,
                    0.0022 * sin(angle),
                    0.0022 * (1 - cos(angle)),
                    4.0,
                    20 + 6 * sin(angle),
                    vertical,
                    3.0,
                )
            )
            time += 1000
            metres += if (steady) 3.0 else if (metres < 1600) 2.6 else 3.4
        }
        return engine.points()
    }

    private fun edges(points: List<RunMetricsEngine.Point>) =
        RouteRenderGeometry.prepare(points, RoutePresentation.fit(points), 0.0015)

    @Test
    fun aRouteIsGradedByWhatWasRecordedThere() {
        val points = route()
        val edges = edges(points)
        val tints = RunAnalysis.tints(points, edges)
        assertEquals(setOf(Tint.PLAIN, Tint.PACE, Tint.HEART_RATE), tints.keys)
        for (tint in listOf(tints[Tint.PACE]!!, tints[Tint.HEART_RATE]!!)) {
            assertEquals(edges.size, tint.steps.size)
            assertEquals(0, tint.steps.first())
            assertEquals(RunAnalysis.STEPS - 1, tint.steps.last())
        }
        // The legend reads slower to faster, so its first pace is the longer one.
        assertTrue(tints[Tint.PACE]!!.low > tints[Tint.PACE]!!.high)
        assertTrue(tints[Tint.HEART_RATE]!!.low < tints[Tint.HEART_RATE]!!.high)
    }

    @Test
    fun aColouringThatWouldMisleadIsNotOffered() {
        val steady = route(steady = true)
        assertFalse(Tint.PACE in RunAnalysis.tints(steady, edges(steady)))
        val lost = route(pulseUntil = 1600.0)
        assertFalse(Tint.HEART_RATE in RunAnalysis.tints(lost, edges(lost)))
        assertEquals(setOf(Tint.PLAIN), RunAnalysis.tints(emptyList(), emptyList()).keys)
    }

    @Test
    fun kilometreMarkersLieOnTheRecordedLine() {
        val points = route()
        val markers = RunAnalysis.markers(points, 1000.0)
        assertEquals(
            (1..(points.last().cumulativeMetres() / 1000).toInt()).toList(),
            markers.map { it.number },
        )
        for (marker in markers) {
            assertTrue(marker.share in 0.0..1.0)
            assertTrue(points[marker.from].cumulativeMetres() <= marker.number * 1000)
            assertTrue(points[marker.from + 1].cumulativeMetres() >= marker.number * 1000)
        }
    }

    @Test
    fun axisValuesAreRoundAndHoldTheWholeLine() {
        val seconds = listOf(5.0, 10.0, 15.0, 30.0, 60.0, 120.0, 300.0)
        assertEquals(
            listOf(320.0, 330.0, 340.0, 350.0, 360.0),
            RunAnalysis.ticks(322.0, 357.0, seconds),
        )
        assertEquals(listOf(300.0, 305.0), RunAnalysis.ticks(300.0, 300.0, seconds))
    }

    @Test
    fun aCorrectedDistanceMovesTheDreamRouteButNotItsCourse() {
        val saved = DreamRoutes.Assignment(DreamRoutes.routes().first().id(), 40_000.0, 2_000.0)
        assertEquals(saved, DreamRouteProgress.shown(saved, 2_000.4))
        val longer = DreamRouteProgress.shown(saved, 5_000.0)
        assertEquals(saved.routeId(), longer.routeId())
        assertEquals(5_000.0, longer.coveredMetres())
        assertEquals(37_195.0, longer.startMetres())
        assertEquals(12, DreamRouteProgress.of(longer).percentage())
    }

    @Test
    fun routeStoryIgnoresTinyDifferencesAndOddMiddle() {
        fun compare(last: Double) =
            RoutePresentation.comparison(
                listOf(300.0, 300.0, 450.0, 300.0, last).mapIndexed { i, v ->
                    RoutePresentation.Section(i + 1, v)
                }
            )!!
        val small = compare(299.0)
        assertEquals(600.0, small.opening)
        assertEquals(599.0, small.closing)
        assertFalse(small.significant)
        assertTrue(compare(256.0).significant)
        assertNull(RoutePresentation.comparison(emptyList()))
    }
}
