package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.body.MassUnit

/** 0.31: plates are exact, the same on both sides, and never silently rounded. */
class PlateCalculatorTest {
    private val kg = PlateSetup.starting(MassUnit.KG).plates

    private fun stock(vararg plates: Pair<Int, Int>) =
        plates.map { PlateStock(it.first, it.second) }

    @Test
    fun aHundredKilogramsOnATwentyKilogramBar() {
        val answer = PlateCalculator.solve(10_000, 2000, kg)
        assertEquals(listOf(2500, 1500), answer.exact!!.side)
        assertEquals(10_000, answer.exact!!.total)
        assertNull(answer.lighter)
        assertNull(answer.heavier)
    }

    @Test
    fun poundsUseTheirOwnPlates() {
        val pounds = PlateSetup.starting(MassUnit.LB).plates
        assertEquals(listOf(4500, 4500), PlateCalculator.solve(22_500, 4500, pounds).exact!!.side)
    }

    @Test
    fun noBarWeightIsAssumed() {
        assertNull(PlateSetups().kilograms.bar)
        assertNull(PlateSetups().pounds.bar)
    }

    @Test
    fun anImpossibleTargetGivesTheNearestEachWay() {
        val answer = PlateCalculator.solve(10_100, 2000, kg)
        assertNull(answer.exact)
        assertEquals(10_000, answer.lighter!!.total)
        assertEquals(10_250, answer.heavier!!.total)
        // Half a hundredth on each side is not loadable either.
        assertNull(PlateCalculator.solve(10_001, 2000, kg).exact)
    }

    @Test
    fun onlyPairsAreUsedAndQuantitiesAreRespected() {
        val answer = PlateCalculator.solve(8000, 2000, stock(2000 to 3, 1000 to 2, 500 to 1))
        assertEquals(listOf(2000, 1000), answer.exact!!.side)
        val most = PlateCalculator.solve(20_000, 2000, stock(2000 to 3, 1000 to 2, 500 to 1))
        assertEquals(8000, most.lighter!!.total)
        assertNull(most.heavier)
    }

    @Test
    fun aTargetBelowTheBarIsTheEmptyBar() {
        val answer = PlateCalculator.solve(1500, 2000, kg)
        assertNull(answer.exact)
        assertNull(answer.lighter)
        assertEquals(PlateCalculator.Loading(2000, emptyList()), answer.heavier)
        assertEquals(emptyList(), PlateCalculator.solve(2000, 2000, kg).exact!!.side)
        assertEquals(2000, PlateCalculator.solve(6000, 2000, emptyList()).lighter!!.total)
    }

    @Test
    fun everyAnswerIsLoadableAndNothingCloserExists() {
        val plates = stock(1500 to 4, 700 to 6, 330 to 2)
        val sums = buildSet {
            for (a in 0..2) for (b in 0..3) for (c in 0..1) add(
                1000 + 2 * (a * 1500 + b * 700 + c * 330)
            )
        }
        for (target in 1000..12_000 step 7) {
            val answer = PlateCalculator.solve(target, 1000, plates)
            for (loading in listOfNotNull(answer.exact, answer.lighter, answer.heavier)) {
                assertEquals(loading.total, 1000 + 2 * loading.side.sum())
                loading.side
                    .groupBy { it }
                    .forEach { (weight, same) ->
                        assertTrue(same.size * 2 <= plates.first { it.weight == weight }.count)
                    }
            }
            assertEquals(target in sums, answer.exact != null)
            if (answer.exact == null) {
                assertEquals(sums.filter { it < target }.maxOrNull(), answer.lighter?.total)
                assertEquals(sums.filter { it > target }.minOrNull(), answer.heavier?.total)
            }
        }
    }

    @Test
    fun textAndEntryAreExact() {
        assertEquals("102.5", PlateCalculator.text(10_250))
        assertEquals("1.25", PlateCalculator.text(125))
        assertEquals("60", PlateCalculator.text(6000))
        assertEquals(10_250, PlateCalculator.hundredths(102.5))
        assertEquals(1010, PlateCalculator.hundredths(10.1))
        assertNull(PlateCalculator.hundredths(10.125))
    }

    @Test
    fun offeredOnlyWhereAWholeBarIsLoaded() {
        assertTrue(PlateCalculator.applies("back-squat", ""))
        assertTrue(PlateCalculator.applies("a-custom-exercise", ""))
        assertFalse(PlateCalculator.applies("goblet-squat", ""))
        val landmine = ExerciseCatalog.exercises().map { it.id() }.filter { "landmine" in it }
        assertTrue(landmine.isNotEmpty())
        assertTrue(landmine.none { PlateCalculator.applies(it, "") })
    }
}
