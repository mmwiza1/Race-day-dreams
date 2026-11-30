package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period

class ProgressComparisonTest {
    private val period = Period.TWELVE_WEEKS

    @Test
    fun noEarlierValueMeansNoPercentageRatherThanAnInfiniteOne() {
        assertNull(percentComparison(42_000.0, 0.0, period))
        assertNull(percentComparison(0.0, 0.0, period))
    }

    @Test
    fun percentagesAreRoundedAndWordedInFullWithACompactForm() {
        val rise = requireNotNull(percentComparison(156.0, 100.0, period))
        assertEquals("+56% vs previous 12 weeks", rise.text)
        assertEquals("+56%", rise.short)
        assertEquals(1, rise.direction)
        val fall = requireNotNull(percentComparison(80.0, 100.0, period))
        assertEquals("-20% vs previous 12 weeks", fall.text)
        assertEquals(-1, fall.direction)
        val level = requireNotNull(percentComparison(100.2, 100.0, period))
        assertEquals("Level with previous 12 weeks", level.text)
        assertEquals("Level", level.short)
        assertEquals(0, level.direction)
    }

    @Test
    fun volumeAndCountChangesCarryNoVerdict() {
        // More mileage, sets or sessions is not automatically better, nor less worse.
        assertNull(requireNotNull(percentComparison(150.0, 100.0, period)).better)
        assertNull(requireNotNull(percentComparison(50.0, 100.0, period)).better)
        assertNull(countComparison(9, 4, period).better)
        assertNull(countComparison(2, 4, period).better)
    }

    @Test
    fun countsCompareAgainstZeroWithoutAPercentage() {
        val first = countComparison(3, 0, period)
        assertEquals("+3 vs previous 12 weeks", first.text)
        assertEquals("+3", first.short)
        val fewer = countComparison(1, 4, period)
        assertEquals("-3", fewer.short)
        assertEquals("Level", countComparison(2, 2, period).short)
    }
}
