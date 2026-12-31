package org.racedaydreams.coach.journeys

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.support.*

/** Everything about a course that does not change while a journey moves on. */
private class PreparedCourse(
    val route: DreamRoutes.Route,
    val whole: Path,
    val frame: Rect,
    val places: List<DreamRoutes.Vertex>,
    /** A place and the direction of running there. */
    val arrows: List<Pair<DreamRoutes.Vertex, Float>>,
    val map: Map<DreamBasemap.Kind, Path>?,
)

private fun path(vertices: List<DreamRoutes.Vertex>) =
    Path().apply {
        vertices.forEachIndexed { index, v ->
            if (index == 0) moveTo(v.x().toFloat(), v.y().toFloat())
            else lineTo(v.x().toFloat(), v.y().toFloat())
        }
    }

private suspend fun prepare(course: DreamCourses.Course, city: CityMap): PreparedCourse {
    val route = DreamRoutes.forId(course.routeId)
    val map = city(DreamRoutes.basemapId(route))
    return withContext(Dispatchers.Default) {
        val vertices =
            route.vertices() +
                DreamRoutes.landmarks(route).map { DreamRoutes.Vertex(it.x(), it.y()) }
        val margin = 0.75f
        PreparedCourse(
            route,
            path(route.vertices()),
            Rect(
                vertices.minOf { it.x() }.toFloat() - margin,
                vertices.minOf { it.y() }.toFloat() - margin,
                vertices.maxOf { it.x() }.toFloat() + margin,
                vertices.maxOf { it.y() }.toFloat() + margin,
            ),
            course.landmarks.map { DreamRoutes.at(route, it.metres) },
            (3_000..39_000 step 6_000).map { metres ->
                val a = DreamRoutes.at(route, metres - 150.0)
                val b = DreamRoutes.at(route, metres + 150.0)
                DreamRoutes.at(route, metres.toDouble()) to
                    atan2(b.y() - a.y(), b.x() - a.x()).toFloat()
            },
            map,
        )
    }
}

private class MapColours(
    val paper: Color,
    val green: Color,
    val water: Color,
    val road: Color,
    val remaining: Color,
    val halo: Color,
    val done: Color,
    val ink: Color,
)

private val Day =
    MapColours(
        Color(0xffF4F5EC),
        Color(0xffDCEACF),
        Color(0xffA7D9ED),
        Color(0xffDDE0D8),
        Color(0xff52636E),
        Color.White,
        Color(0xff0063D1),
        Color(0xff173C61),
    )
private val Night =
    MapColours(
        Color(0xff142C39),
        Color(0xff28483F),
        Color(0xff2D5973),
        Color(0xff2A424E),
        Color(0xffA9BBC5),
        Color(0xff0E212B),
        Color(0xff80BFFF),
        Color(0xffECF5FF),
    )

/**
 * A course with a covered part (0.44). Covered is thick and solid, the rest thin and dashed, so it
 * reads without colour. [from] is above zero only for one run's part. Numbers stand for the
 * landmarks listed under it. Nothing here is where the athlete ran.
 */
@Composable
internal fun JourneyCourseMap(
    course: DreamCourses.Course,
    from: Double,
    to: Double,
    imperial: Boolean,
    city: CityMap,
    modifier: Modifier = Modifier,
) {
    val prepared by
        produceState<PreparedCourse?>(null, course.routeId) { value = prepare(course, city) }
    val ready = prepared?.takeIf { it.route.id() == course.routeId }
    val done =
        remember(ready, from, to) {
            if (ready == null || to <= from) null
            else path(DreamRoutes.section(ready.route, from, to))
        }
    val colours = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Night else Day
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Marks grow a little with the text size; the full words are beside the map.
    val scaleText = density.fontScale.coerceAtMost(1.4f)
    val description = JourneyText.map(course, from, to, imperial)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Canvas(
            Modifier.widthIn(max = 560.dp)
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .clip(MaterialTheme.shapes.large)
                .background(colours.paper)
                .testTag("journey-map")
                .semantics { contentDescription = description }
        ) {
            val data = ready ?: return@Canvas
            val scale = minOf(size.width / data.frame.width, size.height / data.frame.height)
            if (scale <= 0f) return@Canvas
            val left = (size.width - data.frame.width * scale) / 2 - data.frame.left * scale
            val top = (size.height - data.frame.height * scale) / 2 - data.frame.top * scale
            fun at(v: DreamRoutes.Vertex) =
                Offset(left + v.x().toFloat() * scale, top + v.y().toFloat() * scale)
            fun line(width: Float, dashes: PathEffect? = null) =
                Stroke(
                    width / scale,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = dashes,
                )
            withTransform({
                translate(left, top)
                scale(scale, scale, Offset.Zero)
            }) {
                data.map?.get(DreamBasemap.Kind.GREEN)?.let { drawPath(it, colours.green) }
                data.map?.get(DreamBasemap.Kind.WATER)?.let { drawPath(it, colours.water) }
                data.map?.get(DreamBasemap.Kind.ROAD)?.let {
                    drawPath(it, colours.road, style = line(0.7.dp.toPx()))
                }
                drawPath(data.whole, colours.halo, style = line(4.5.dp.toPx()))
                drawPath(
                    data.whole,
                    colours.remaining,
                    style =
                        line(
                            2.dp.toPx(),
                            PathEffect.dashPathEffect(
                                floatArrayOf(5.dp.toPx() / scale, 4.dp.toPx() / scale)
                            ),
                        ),
                )
                // Last, so that a street used twice shows as covered once it is.
                done?.let {
                    drawPath(it, colours.halo, style = line(8.dp.toPx()))
                    drawPath(it, colours.done, style = line(5.dp.toPx()))
                }
            }
            for ((place, angle) in data.arrows) arrow(at(place), angle, colours)
            val taken = mutableListOf<Offset>()
            val radius = 9.dp.toPx() * scaleText
            fun mark(where: Offset, text: String, filled: Boolean) {
                // Beside an earlier mark instead of over it, with a line to its own place.
                val centre =
                    listOf(0f to 0f, 1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f, 1f to 1f, -1f to -1f)
                        .map { (x, y) -> where + Offset(x * radius * 2.2f, y * radius * 2.2f) }
                        .map {
                            Offset(
                                it.x.coerceIn(radius, size.width - radius),
                                it.y.coerceIn(radius, size.height - radius),
                            )
                        }
                        .firstOrNull { c -> taken.none { (it - c).getDistance() < radius * 2.1f } }
                        ?: where
                taken += centre
                if (centre != where) drawLine(colours.ink, where, centre, 1.5.dp.toPx())
                drawCircle(if (filled) colours.ink else colours.paper, radius, centre)
                drawCircle(colours.ink, radius, centre, style = Stroke(1.5.dp.toPx()))
                val layout =
                    measurer.measure(
                        text,
                        TextStyle(
                            color = if (filled) colours.paper else colours.ink,
                            fontSize = 11.sp * scaleText,
                            fontWeight = FontWeight.Bold,
                        ),
                        density = Density(density.density, 1f),
                    )
                drawText(
                    layout,
                    topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f),
                )
            }
            mark(at(DreamRoutes.at(data.route, 0.0)), "S", true)
            mark(at(DreamRoutes.at(data.route, DreamCourses.METRES)), "F", true)
            data.places.forEachIndexed { index, place -> mark(at(place), "${index + 1}", false) }
            if (to > from && to < DreamCourses.METRES) {
                val here = at(DreamRoutes.at(data.route, to))
                drawCircle(colours.halo, 9.dp.toPx(), here)
                drawCircle(colours.done, 8.dp.toPx(), here, style = Stroke(3.dp.toPx()))
                drawCircle(colours.done, 2.5.dp.toPx(), here)
            }
        }
    }
}

private fun DrawScope.arrow(at: Offset, angle: Float, colours: MapColours) =
    withTransform({
        translate(at.x, at.y)
        rotateRad(angle, Offset.Zero)
    }) {
        val s = 5.dp.toPx()
        val head =
            Path().apply {
                moveTo(-s * 0.6f, -s)
                lineTo(s * 0.8f, 0f)
                lineTo(-s * 0.6f, s)
            }
        val round = StrokeCap.Round
        drawPath(head, colours.halo, style = Stroke(4.5.dp.toPx(), cap = round))
        drawPath(head, colours.ink, style = Stroke(2.dp.toPx(), cap = round))
    }
