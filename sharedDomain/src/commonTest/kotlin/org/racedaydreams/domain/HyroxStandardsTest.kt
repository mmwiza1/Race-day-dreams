package org.racedaydreams.domain.hyrox

import kotlin.test.*
import org.racedaydreams.domain.strength.ExerciseCatalog

class HyroxStandardsTest {
    private val season = HyroxStandards.SEASON_2026_27

    private fun loads(division: HyroxDivision) =
        season.prescriptions(division).mapNotNull { it.loadKg }

    /** Copied from the tables of the 26/27 singles and doubles rulebooks. */
    @Test
    fun loadsMatchTheRulebook() {
        val women = listOf(102.0, 78.0, 16.0, 10.0, 4.0)
        val middle = listOf(152.0, 103.0, 24.0, 20.0, 6.0)
        val menPro = listOf(202.0, 153.0, 32.0, 30.0, 9.0)
        assertEquals(women, loads(HyroxDivision.WOMEN))
        assertEquals(women, loads(HyroxDivision.DOUBLES_WOMEN))
        for (d in
            listOf(
                HyroxDivision.MEN,
                HyroxDivision.WOMEN_PRO,
                HyroxDivision.DOUBLES_MEN,
                HyroxDivision.DOUBLES_WOMEN_PRO,
                HyroxDivision.DOUBLES_MIXED,
            )) assertEquals(middle, loads(d), d.name)
        assertEquals(menPro, loads(HyroxDivision.MEN_PRO))
        assertEquals(menPro, loads(HyroxDivision.DOUBLES_MEN_PRO))
    }

    @Test
    fun workAndOrderMatchTheRulebook() {
        for (division in HyroxDivision.entries) {
            val rows = season.prescriptions(division)
            assertEquals(HyroxStation.entries.toList(), rows.map { it.station })
            assertEquals(listOf(1000, 50, 50, 80, 1000, 200, 100, null), rows.map { it.metres })
            assertEquals(100, rows.last().repetitions)
        }
        assertEquals(8000, season.totalRunMetres)
    }

    @Test
    fun targetHeightFollowsTheThrower() {
        fun height(d: HyroxDivision) = season.prescription(HyroxStation.WALL_BALL, d).targetMetres
        assertEquals(2.7, height(HyroxDivision.WOMEN_PRO))
        assertEquals(3.0, height(HyroxDivision.MEN))
        assertNull(height(HyroxDivision.DOUBLES_MIXED))
    }

    @Test
    fun loadsAreLabelledTheWayTheyAreLifted() {
        fun label(s: HyroxStation) = season.prescription(s, HyroxDivision.MEN).loadLabel
        assertEquals("152 kg including the sled", label(HyroxStation.SLED_PUSH))
        assertEquals("2 × 24 kg", label(HyroxStation.FARMERS_CARRY))
        assertEquals("6 kg", label(HyroxStation.WALL_BALL))
        assertNull(label(HyroxStation.SKI))
    }

    @Test
    fun everyStationIsAnExistingExercise() {
        for (station in HyroxStation.entries) {
            assertNotNull(ExerciseCatalog.definition(station.exerciseId), station.label)
            assertEquals(station, HyroxStation.of(station.exerciseId))
        }
        // A backward drag and a rope pull are different movements.
        assertNull(HyroxStation.of("sled-pull"))
    }

    @Test
    fun savedStandardsAreFoundByTheirOwnIdentity() {
        assertSame(season, HyroxStandards.find("2026-27"))
        assertNull(HyroxStandards.find("2030-31"))
        assertEquals(HyroxStandards.all.size, HyroxStandards.all.map { it.id }.toSet().size)
    }
}
