package org.racedaydreams.coach

import android.test.AndroidTestCase
import org.racedaydreams.domain.support.DreamBasemap
import org.racedaydreams.domain.support.DreamRoutes

/** Parses every shipped extract on each API, independently of screenshot assertions. */
class DreamBasemapAssetTest: AndroidTestCase() {
    fun testEveryGeographicCityHasBoundedReadableBundledContext() {
        val assets=context.assets.list("dream-basemaps")!!.toSet()
        assertEquals(6,assets.size) // Five current city frames plus immutable legacy Paris frame.
        assertTrue(assets.contains("paris-2024-olympic-geo-v1.rddmap"))
        for(city in DreamRoutes.routes()) {
            val route=DreamRoutes.currentGeometry(city)
            // Editions of one course can share a city map; London 2026 uses the earlier frame.
            val basemap=DreamRoutes.basemapId(route)
            assertTrue(assets.contains("$basemap.rddmap"))
            val map=context.assets.open("dream-basemaps/$basemap.rddmap").use { DreamBasemap.read(it,basemap) }
            assertEquals(basemap,map.routeId())
            assertTrue(map.features().size>100)
            for(kind in DreamBasemap.Kind.values())assertTrue(map.features().any{it.kind()==kind})
            assertTrue(DreamRoutes.attribution(route).contains("OpenStreetMap"))
        }
    }
}
