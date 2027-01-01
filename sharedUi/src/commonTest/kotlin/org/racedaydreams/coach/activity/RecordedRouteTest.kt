package org.racedaydreams.coach.activity

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.activity.RunAnalysis.Tint
import org.racedaydreams.domain.recording.RunMetricsEngine.*
import org.racedaydreams.domain.time.*

class RecordedRouteTest {
    private val start = Instants.ofEpochSecond(1798000000)

    private fun trace(count: Int = 800, shape: (Int) -> Pair<Int, Int> = { it to 0 }): List<Point> =
        List(count) { i ->
            val (x, y) = shape(i)
            val ms = if (i < count / 2) i * 1600L else count / 2 * 1600L + (i - count / 2) * 1300L
            Point(
                Fix(
                    Instants.ofEpochSecond(start.getEpochSecond() + ms / 1000),
                    ms,
                    51.0 + y * .000045,
                    x * .000071,
                    3.0,
                    null,
                    null,
                    null,
                ),
                i * 5.0,
                ms,
                0,
                false,
                130.0 + i % 60,
                null,
            )
        }

    private fun prepare(points: List<Point>, corrected: Boolean = false): PreparedRunAnalysis {
        val seconds = points.lastOrNull()?.activeMillis()?.div(1000)?.coerceAtLeast(30L) ?: 1800L
        val activity =
            ActivityRecord(
                "synthetic",
                SourceIdentity("gpx", "synthetic", null),
                start,
                Instants.ofEpochSecond(start.getEpochSecond() + seconds),
                null,
                null,
                points.lastOrNull()?.cumulativeMetres() ?: 3000.0,
                Durations.ofSeconds(seconds),
                149.0,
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
        return PreparedRunAnalysis(activity, points, emptyList(), false, !corrected, false)
    }

    @Test
    fun noProfileFromAnAverageOrCorrectedDistance() {
        val average = prepare(trace().map { it.copy(heartRate = null) })
        assertFalse(Tint.HEART_RATE in average.tints)
        assertFalse(prepare(emptyList()).hasRoute)
        val edited = prepare(trace(), true)
        assertEquals(setOf(Tint.PLAIN), edited.tints.keys)
        assertTrue(edited.sections.isEmpty() && edited.markers.isEmpty())
        assertTrue(edited.hasRoute)
        assertFalse(Tint.PACE in prepare(trace(10)).tints)
    }

    @Test
    fun gapsAndInvalidReadingsNeverAcquireAColour() {
        val run =
            prepare(
                trace().mapIndexed { i, p ->
                    when (i) {
                        100 -> p.copy(heartRate = null)
                        200 -> p.copy(heartRate = 999.0)
                        400,
                        410 -> p.copy(discontinuity = true)
                        else -> p
                    }
                }
            )
        val pulse = assertNotNull(run.tints[Tint.HEART_RATE])
        val pace = assertNotNull(run.tints[Tint.PACE])
        assertEquals(2, run.gaps)
        for (boundary in listOf(400, 410)) assertFalse(
            run.edges.any { it.from() < boundary && it.to() >= boundary }
        )
        for (n in listOf(100, 200)) {
            val i = run.edges.indexOfFirst { n in it.from()..it.to() }
            assertTrue(i >= 0)
            assertNull(pulse.fraction(i))
        }
        assertNull(pace.fraction(run.edges.indexOfFirst { it.from() == 400 }))
        assertTrue(pace.fraction(0)!! < pace.fraction(run.edges.lastIndex)!!)
        assertTrue(pulse.high < 250)
        assertEquals(run.edges.size, pulse.values.size)
    }

    @Test
    fun projectedShapesPreserveEndpointsAndEveryProfileIndex() {
        val back = prepare(trace(801) { (400 - kotlin.math.abs(400 - it)) to 0 })
        assertEquals(back.xy.first(), back.xy.last())
        val cross =
            prepare(
                trace(801) { i ->
                    val t = i % 400
                    (if (i < 400) t else 400 - t) to (if (t < 200) t else 400 - t)
                }
            )
        val loop =
            prepare(
                trace(801) { i ->
                    when {
                        i < 200 -> i to 0
                        i < 400 -> 200 to i - 200
                        i < 600 -> 600 - i to 200
                        else -> 0 to 800 - i
                    }
                }
            )
        val long = prepare(trace(20001) { it to it % 31 })
        for (run in listOf(back, cross, loop, long)) {
            assertEquals(0, run.edges.first().from())
            assertEquals(run.points.lastIndex, run.edges.last().to())
            assertTrue(run.edges.zipWithNext().all { (a, b) -> a.to() == b.from() })
            assertTrue(run.tints.values.filterNotNull().all { it.steps.size == run.edges.size })
        }
    }
}
