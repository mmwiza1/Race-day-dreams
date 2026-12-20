package org.racedaydreams.domain.coaching025

import java.time.Instant
import kotlin.test.*
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.strength.StrengthSetFacts
import org.racedaydreams.domain.strength.StrengthVolume
import org.racedaydreams.domain.strength.TrainingExposure

/**
 * UX26-012 (0.27): the audited workout (three working sets and a drop set, after a warm-up) reads
 * 3 working sets everywhere, not 4 on the summary and "4 of 3" on the live card.
 */
class WorkingSetDefinition027Test {
    private val workout =
        session(
            "audit",
            start,
            null,
            exercise("dumbbell-curl") to
                listOf(
                    set("w", 10, 6.0, warm = true),
                    set("a", 10, 14.0),
                    set("b", 10, 14.0),
                    set("c", 8, 14.0),
                    set("d", 8, 10.0, drop = true),
                ),
        )

    @Test
    fun everyCounterUsesTheSameDefinition() {
        val sets = workout.exercises().single().sets()
        assertEquals(3, sets.count { it.countsAsWorkingSet() })
        assertEquals(3, TrainingExposure.session(workout).workingSets())
        assertEquals(3, StrengthSetFacts.facts(workout).count { it.working })
        val week =
            StrengthVolume.weekly(listOf(workout), start, 1, Instant.parse("2027-02-01T00:00:00Z"))
                .single()
        assertEquals(3, week.workingSets())
        assertEquals(1, week.dropStages())
    }

    @Test
    fun warmUpAndDropStagesAreNotWorkingSets() {
        assertFalse(set("x", 5, 20.0, warm = true).countsAsWorkingSet())
        assertFalse(set("y", 5, 20.0, drop = true).countsAsWorkingSet())
        assertTrue(set("z", 5, 20.0).countsAsWorkingSet())
    }
}
