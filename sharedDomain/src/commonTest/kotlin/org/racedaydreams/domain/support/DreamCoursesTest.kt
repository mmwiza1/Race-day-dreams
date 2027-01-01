package org.racedaydreams.domain.support

import kotlin.math.hypot
import kotlin.test.*

class DreamCoursesTest {
    @Test
    fun everyCityOffersOneCompleteCourse() {
        assertEquals(5, DreamCourses.current().size)
        for (course in DreamCourses.current()) {
            assertTrue(
                listOf(
                        course.name,
                        course.place,
                        course.edition,
                        course.start,
                        course.finish,
                        course.approximate,
                    )
                    .all { it.isNotBlank() }
            )
            assertTrue(course.landmarks.size in 3..6)
            assertEquals(course.landmarks.sortedBy { it.metres }, course.landmarks)
            assertTrue(course.landmarks.all { it.metres > 0 && it.metres < DreamCourses.METRES })
            assertTrue(
                DreamRoutes.attribution(DreamRoutes.forId(course.routeId)).contains("OpenStreetMap")
            )
        }
        assertNull(DreamCourses.of("london-historical-geo-v1"))
    }

    /**
     * First Avenue in New York is drawn straight for 3.8 km, as it is. London's old line jumped 1.4
     * km.
     */
    @Test
    fun noCurrentCourseHasALongJumpOrTurnsAround() {
        for (course in DreamCourses.current()) {
            val v = DreamRoutes.forId(course.routeId).vertices()
            val steps = v.zipWithNext { a, b -> hypot(a.x() - b.x(), a.y() - b.y()) }
            assertTrue(
                steps.max() / steps.sum() * 42.195 < 4,
                course.routeId + " " + steps.max() / steps.sum() * 42.195,
            )
        }
        val london = DreamRoutes.forId("london-2026-geo-v1").vertices()
        val steps = london.zipWithNext { a, b -> hypot(a.x() - b.x(), a.y() - b.y()) }
        assertTrue(steps.max() / steps.sum() * 42_195 < 600)
        assertTrue(london.first().x() > london.last().x(), "Greenwich to The Mall is westwards")
    }

    @Test
    fun positionsFollowTheDistanceExactlyAndEndsAreTheEnds() {
        for (course in DreamCourses.current()) {
            val route = DreamRoutes.forId(course.routeId)
            val v = route.vertices()
            assertEquals(v.first(), DreamRoutes.at(route, 0.0))
            assertEquals(v.last(), DreamRoutes.at(route, DreamCourses.METRES))
            assertEquals(v.last(), DreamRoutes.at(route, 50_000.0))
            val total = v.zipWithNext { a, b -> hypot(a.x() - b.x(), a.y() - b.y()) }.sum()
            for (km in 1..42) {
                val drawn =
                    DreamRoutes.section(route, 0.0, km * 1000.0)
                        .zipWithNext { a, b -> hypot(a.x() - b.x(), a.y() - b.y()) }
                        .sum()
                assertEquals(km * 1000.0, drawn / total * 42_195, 0.01, course.routeId)
            }
        }
    }

    @Test
    fun aSingleRunBeginsWhereTheAthleteChose() {
        val all = DreamRoutes.routes().map { it.id() }.toSet()
        fun start(metres: Double, begin: DreamRoutes.Begin) =
            DreamRoutes.assign(metres, DreamRandoms.seeded(3), all, begin).startMetres()
        assertEquals(0.0, start(5000.0, DreamRoutes.Begin.START))
        assertEquals(21_097.5, start(5000.0, DreamRoutes.Begin.HALFWAY))
        assertEquals(37_195.0, start(5000.0, DreamRoutes.Begin.FINISH))
        assertEquals(12_195.0, start(30_000.0, DreamRoutes.Begin.HALFWAY), "never past the finish")
        assertEquals(0.0, start(50_000.0, DreamRoutes.Begin.FINISH))
    }
}
