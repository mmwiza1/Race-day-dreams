package org.racedaydreams.coach

import androidx.compose.ui.graphics.vector.PathParser
import kotlin.test.*
import org.racedaydreams.coach.anatomy.MuscleMapGeometry
import org.racedaydreams.coach.anatomy.MuscleView
import org.racedaydreams.domain.strength.BodySide
import org.racedaydreams.domain.strength.MuscleRegion

/** The one shared anatomical master: every region is drawable, on both sides, from valid paths. */
class MuscleMapGeometryTest {
    private val shapes = MuscleMapGeometry.shapes

    @Test
    fun everyRegionIsDrawnAndEveryPathParses() {
        assertEquals(MuscleRegion.entries.toSet(), shapes.mapNotNull { it.region }.toSet())
        shapes.forEach { assertTrue(PathParser().parsePathString(it.path).toNodes().isNotEmpty()) }
    }

    @Test
    fun pairedRegionsHaveIndependentLeftAndRightShapes() {
        MuscleRegion.entries.forEach { region ->
            val sides = shapes.filter { it.region == region }.mapNotNull { it.side }.toSet()
            assertEquals(BodySide.entries.toSet(), sides, region.name)
        }
    }

    @Test
    fun frontAndBackShareOneCoordinateSpace() {
        assertTrue(shapes.any { it.view == MuscleView.FRONT })
        assertTrue(shapes.any { it.view == MuscleView.BACK })
        assertEquals(72f, MuscleMapGeometry.WIDTH)
        assertEquals(94f, MuscleMapGeometry.HEIGHT)
    }
}
