package org.racedaydreams.domain.activity

import kotlin.math.abs
import kotlin.math.max
import org.racedaydreams.domain.polish.RoutePresentation
import org.racedaydreams.domain.polish.RouteRenderGeometry
import org.racedaydreams.domain.recording.RunMetricsEngine

/**
 * What the analysis cards of a recorded run draw (0.40, Checkpoint G). Everything here is derived
 * from readings the run already holds and nothing is stored. A pause, a gap in GPS or a missing
 * reading always ends a line; no value is drawn across one.
 */
object RunAnalysis {
    /** One place on a line: distance into the run, and the value there. */
    data class Place(val metres: Double, val value: Double)

    /** Continuous stretches of one measurement, against distance. */
    data class Curve(val stretches: List<List<Place>>) {
        private val values = stretches.flatten().map { it.value }
        val low: Double = values.min()
        val high: Double = values.max()
        val from: Double = stretches.first().first().metres
        val to: Double = stretches.last().last().metres
        val hasGaps: Boolean = stretches.size > 1
    }

    /** Pace is averaged over this distance: shorter than this, GPS scatter looks like running. */
    const val PACE_WINDOW_METRES = 200.0

    /** Most positions a chart needs; more cannot be seen on a phone. */
    private const val PLACES = 240

    /** A heart-rate reading older than this says nothing about the present place. */
    private const val READING_GAP_SECONDS = 30.0

    /** Seconds per kilometre along the run, or null when no stretch is long enough. */
    fun pace(activity: ActivityRecord): Curve? {
        val series = SampleSeries(activity)
        if (!series.usable()) return null
        val samples = series.samples
        val track =
            Track(
                samples.map { it.distanceMetres() },
                samples.map { ActivityChecks.seconds(it.elapsed()) },
                series.segments.map { it.first()..it.last() },
            )
        val step = step(samples.last().distanceMetres())
        return curve(
            track.stretches.map { stretch ->
                val half = PACE_WINDOW_METRES / 2
                val start = track.metres[stretch.first] + half
                val end = track.metres[stretch.last] - half
                if (end < start) emptyList()
                else
                    generateSequence(0) { it + 1 }
                        .map { start + it * step }
                        .takeWhile { it <= end }
                        .mapNotNull { at -> track.pace(stretch, at)?.let { Place(at, it) } }
                        .toList()
            }
        )
    }

    /** Recorded heart rate along the run: means of the readings in each short stretch. */
    fun heartRate(activity: ActivityRecord): Curve? {
        val series = SampleSeries(activity)
        if (!series.usable()) return null
        return averages(
            series.samples.map {
                Reading(
                    it.distanceMetres(),
                    ActivityChecks.seconds(it.elapsed()),
                    it.heartRate(),
                    it.discontinuity(),
                )
            }
        )
    }

    /**
     * Height along the run. A phone recording keeps how accurate each height was, and is only drawn
     * when most were good to 10 m. An imported run is drawn when most samples carry a height.
     */
    fun elevation(activity: ActivityRecord, points: List<RunMetricsEngine.Point>): Curve? {
        if (points.isNotEmpty()) {
            if (RecordingEvidence.limited(activity) || !RoutePresentation.reliableAltitude(points))
                return null
            return averages(
                points.mapIndexed { index, point ->
                    val accurate = point.fix().verticalAccuracy()?.let { it <= 10 } == true
                    Reading(
                        point.cumulativeMetres(),
                        point.activeMillis() / 1000.0,
                        point.fix().altitude()?.takeIf { accurate },
                        broken(points, index),
                    )
                }
            )
        }
        if (activity.source().provider() in setOf("rdd", "gpx")) return null
        val series = SampleSeries(activity)
        if (!series.usable()) return null
        val samples = series.samples
        if (samples.count { it.elevationMetres() != null } < samples.size * 0.8) return null
        return averages(
            samples.map {
                Reading(
                    it.distanceMetres(),
                    ActivityChecks.seconds(it.elapsed()),
                    it.elevationMetres(),
                    it.discontinuity(),
                )
            }
        )
    }

    enum class Tint {
        PLAIN,
        PACE,
        HEART_RATE,
    }

    /**
     * How each drawn piece of a route is graded: 0 lowest speed or heart rate to 3 highest, null
     * where there is no value. [low] and [high] are the values at the two ends of the legend.
     */
    data class RouteTint(
        val steps: List<Int?>,
        val low: Double,
        val high: Double,
        val values: List<Double?>,
    ) {
        /**
         * Same clipped scale for route, profile and legend. Values remain unclipped for inspection.
         */
        fun fraction(index: Int): Float? =
            values[index]?.let { ((it - low) / (high - low)).coerceIn(0.0, 1.0).toFloat() }
    }

    const val STEPS = 4

    /** Which colourings this route supports. Plain is always one of them. */
    fun tints(
        points: List<RunMetricsEngine.Point>,
        edges: List<RouteRenderGeometry.Edge>,
    ): Map<Tint, RouteTint?> = buildMap {
        put(Tint.PLAIN, null)
        paceTint(points, edges)?.let { put(Tint.PACE, it) }
        heartRateTint(points, edges)?.let { put(Tint.HEART_RATE, it) }
    }

    private fun paceTint(
        points: List<RunMetricsEngine.Point>,
        edges: List<RouteRenderGeometry.Edge>,
    ): RouteTint? {
        val track =
            Track(
                points.map { it.cumulativeMetres() },
                points.map { it.activeMillis() / 1000.0 },
                stretches(points),
            )
        val values =
            edges.map { edge ->
                track.stretches
                    .getOrNull(
                        track.stretches.binarySearch { range ->
                            when {
                                range.last < edge.from() -> -1
                                range.first > edge.from() -> 1
                                else -> 0
                            }
                        }
                    )
                    ?.takeIf { edge.to() in it }
                    ?.let { stretch ->
                        track.pace(
                            stretch,
                            (track.metres[edge.from()] + track.metres[edge.to()]) / 2,
                        )
                    }
            }
        // Fewer seconds per kilometre is faster, so the scale runs the other way.
        return grade(
            values.map {
                it?.takeIf { v ->
                    v.isFinite() &&
                        v >= 1000.0 / RecordingEvidence.MAX_RUNNING_SPEED_METRES_PER_SECOND
                }
            },
            smallest = 10.0,
            reversed = true,
        )
    }

    private fun heartRateTint(
        points: List<RunMetricsEngine.Point>,
        edges: List<RouteRenderGeometry.Edge>,
    ): RouteTint? {
        // Each reading was stored with the position it was taken at. With many positions missing
        // one, colours would be guesses for much of the route, so the view is not offered.
        if (
            points.isEmpty() ||
                points.count { it.heartRate()?.let { bpm -> bpm in 25.0..250.0 } == true } <
                    points.size * 0.8
        )
            return null
        val values =
            edges.map { edge ->
                (edge.from()..edge.to())
                    .mapNotNull { points[it].heartRate()?.takeIf { bpm -> bpm in 25.0..250.0 } }
                    .takeIf { it.size == edge.to() - edge.from() + 1 }
                    ?.average()
            }
        return grade(values, smallest = 4.0, reversed = false)
    }

    /**
     * Four equal steps between the 5th and 95th of 100 ordered values, so one odd reading does not
     * use up the scale. Null when the whole run lies within [smallest]: colour would only show
     * noise.
     */
    private fun grade(values: List<Double?>, smallest: Double, reversed: Boolean): RouteTint? {
        val sorted = values.filterNotNull().sorted()
        if (sorted.size < 2) return null
        val low = sorted[((sorted.size - 1) * 0.05).toInt()]
        val high = sorted[((sorted.size - 1) * 0.95).toInt()]
        if (high - low < smallest) return null
        val steps =
            values.map { value ->
                value?.let {
                    val step = ((it - low) / (high - low) * STEPS).toInt().coerceIn(0, STEPS - 1)
                    if (reversed) STEPS - 1 - step else step
                }
            }
        return if (reversed) RouteTint(steps, high, low, values)
        else RouteTint(steps, low, high, values)
    }

    /** Where a whole kilometre or mile falls: a share of the way from one point to the next. */
    data class Marker(val number: Int, val from: Int, val share: Double)

    /** Markers lie on recorded line only; one that falls in a gap is left out, not placed. */
    fun markers(points: List<RunMetricsEngine.Point>, unitMetres: Double): List<Marker> {
        val out = mutableListOf<Marker>()
        var number = 1
        for (index in 1 until points.size) {
            val before = points[index - 1].cumulativeMetres()
            val after = points[index].cumulativeMetres()
            while (after >= number * unitMetres) {
                if (!broken(points, index) && after > before)
                    out +=
                        Marker(number, index - 1, (number * unitMetres - before) / (after - before))
                number++
            }
        }
        return out
    }

    /** Round values that divide a scale into two to five parts and contain both ends. */
    fun ticks(low: Double, high: Double, choices: List<Double>): List<Double> {
        val span = max(high - low, 1e-9)
        val step = choices.firstOrNull { span / it <= 4 } ?: choices.last()
        val first = kotlin.math.floor(low / step) * step
        val out = mutableListOf(first)
        while (out.last() < high - 1e-9) out += out.last() + step
        if (out.size == 1) out += first + step
        return out
    }

    private data class Reading(
        val metres: Double,
        val seconds: Double,
        val value: Double?,
        val breakBefore: Boolean,
    )

    private fun averages(readings: List<Reading>): Curve? {
        val total = readings.lastOrNull()?.metres ?: return null
        val step = step(total)
        val stretches = mutableListOf<MutableList<Place>>()
        var current = mutableListOf<Place>()
        var bin = mutableListOf<Reading>()
        var last: Reading? = null
        fun closeBin() {
            if (bin.isNotEmpty())
                current += Place(bin.map { it.metres }.average(), bin.map { it.value!! }.average())
            bin = mutableListOf()
        }
        fun closeStretch() {
            closeBin()
            if (current.isNotEmpty()) stretches += current
            current = mutableListOf()
        }
        for (reading in readings) {
            if (reading.breakBefore) closeStretch()
            if (reading.value == null) continue
            val previous = last
            if (previous != null && reading.seconds - previous.seconds > READING_GAP_SECONDS)
                closeStretch()
            if (bin.isNotEmpty() && reading.metres - bin.first().metres >= step) closeBin()
            bin += reading
            last = reading
        }
        closeStretch()
        return curve(stretches)
    }

    private fun curve(stretches: List<List<Place>>): Curve? {
        val drawn = stretches.filter { it.size >= 2 }
        return if (drawn.isEmpty()) null else Curve(drawn)
    }

    private fun step(total: Double) = max(20.0, total / PLACES)

    private fun broken(points: List<RunMetricsEngine.Point>, index: Int) =
        index > 0 &&
            (points[index].discontinuity() ||
                points[index].segment() != points[index - 1].segment())

    private fun stretches(points: List<RunMetricsEngine.Point>): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var first = 0
        for (index in 1 until points.size) if (broken(points, index)) {
            out += first until index
            first = index
        }
        if (points.isNotEmpty()) out += first..points.lastIndex
        return out
    }

    private class Track(
        val metres: List<Double>,
        val seconds: List<Double>,
        val stretches: List<IntRange>,
    ) {
        /** Average pace over the window round [at], moved inside the stretch near its ends. */
        fun pace(stretch: IntRange, at: Double): Double? {
            val first = metres[stretch.first]
            val last = metres[stretch.last]
            if (last - first < PACE_WINDOW_METRES) return null
            val from = (at - PACE_WINDOW_METRES / 2).coerceIn(first, last - PACE_WINDOW_METRES)
            val time = secondsAt(stretch, from + PACE_WINDOW_METRES) - secondsAt(stretch, from)
            return if (time > 0) time / (PACE_WINDOW_METRES / 1000) else null
        }

        private fun secondsAt(stretch: IntRange, target: Double): Double {
            var low = stretch.first
            var high = stretch.last
            while (low < high) {
                val middle = (low + high) / 2
                if (metres[middle] < target) low = middle + 1 else high = middle
            }
            if (low == stretch.first || abs(metres[low] - target) < 1e-6) return seconds[low]
            val before = metres[low - 1]
            val share = (target - before) / (metres[low] - before)
            return seconds[low - 1] + share * (seconds[low] - seconds[low - 1])
        }
    }
}
