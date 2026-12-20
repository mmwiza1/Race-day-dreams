package org.racedaydreams.domain.coaching025

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.strength.ExerciseAnalytics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine

/** 0.27 PA26-006: hidden legacy twins share history and e1RM with the visible exercise. */
class LegacyTwinAnalytics027Test {
    @Test
    fun visibleTwinsEstimateOneRepMax() {
        for (id in listOf("barbell-lunge", "barbell-row", "standing-calf-raise"))
            assertTrue(Fixtures025.exercise(id).estimateOneRepMax(), id)
    }

    @Test
    fun legacyRowHistoryAppearsUnderBarbellRowWithOneBest() {
        val total = ExerciseConventions.Load.TOTAL
        val today = start.plusWeeks(2)
        val old = session("old", start, null, sets("row", 3, 5, 80.0, load = total))
        val new = session("new", start.plusWeeks(1), null, sets("barbell-row", 3, 5, 70.0, load = total))
        val snap =
            StrengthAnalyticsEngine.snapshot(listOf(old, new), today.atTime(23, 0).toInstant(utc))
        val row = Fixtures025.exercise("barbell-row")
        val model = ExerciseAnalytics.build(snap, "barbell-row", row, null, today)
        assertEquals(setOf("old", "new"), model.sessions.map { it.workoutId }.toSet())
        assertEquals(80.0, model.best.maxOf { it.value() })
        assertEquals(model.best.size, model.best.map { it.key() }.toSet().size)
        assertNotNull(model.bestEstimate)
    }
}
