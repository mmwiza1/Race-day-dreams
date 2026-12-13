package org.racedaydreams.domain.coaching025

import java.time.Instant
import kotlin.test.*
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.planned
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.TrainingExposure

/** 0.25 Part 8B: effort-independent exposure (F25-07) and lower-body workload (decision 3.3). */
class Recovery025Test {
    private val heavyLower =
        session(
            "heavy",
            start,
            null,
            sets("back-squat", 5, 5, 120.0),
            sets("deadlift", 4, 5, 150.0),
        )

    private fun review(vararg s: org.racedaydreams.domain.strength.StrengthSession) =
        TrainingRecovery.review(
            s.toList(),
            emptyList(),
            emptyList(),
            start.plusDays(1).atTime(12, 0).toInstant(utc),
            utc,
        )

    @Test
    fun anUnratedHeavyLowerSessionIsNoLongerInvisible() {
        val exposure = TrainingExposure.session(heavyLower)
        assertFalse(exposure.effortRecorded())
        assertEquals(9, exposure.workingSets())
        assertTrue(exposure.substantialLower())
        assertEquals(setOf(start), StrengthAnalytics.hardLowerBodyDates(listOf(heavyLower)))
        val review = review(heavyLower)
        assertTrue(review.reviewToday())
        assertTrue(review.evidence().single().explanation()!!.contains("No effort was recorded"))
    }

    @Test
    fun recordedLowEffortIsRespectedRatherThanOverridden() {
        val easy =
            session(
                "easy",
                start,
                4.0,
                sets("back-squat", 5, 5, 120.0),
                sets("deadlift", 4, 5, 150.0),
            )
        assertTrue(TrainingExposure.session(easy).effortRecorded())
        assertTrue(StrengthAnalytics.hardLowerBodyDates(listOf(easy)).isEmpty())
        assertFalse(review(easy).reviewToday())
    }

    @Test
    fun unratedUpperBodyWorkDoesNotRestrictRunning() {
        val upper =
            session(
                "upper",
                start,
                null,
                sets("bench-press", 5, 5, 100.0),
                sets("barbell-row", 5, 5, 80.0),
                sets("overhead-press", 4, 6, 50.0),
            )
        assertFalse(TrainingExposure.session(upper).substantialLower())
        assertTrue(StrengthAnalytics.hardLowerBodyDates(listOf(upper)).isEmpty())
    }

    @Test
    fun lightAdductorAndCalfAccessoryWorkCountsButDoesNotTriggerWarnings() {
        val accessory =
            session(
                "accessory",
                start,
                null,
                sets("hip-adductor-machine", 4, 12, 40.0),
                Fixtures025.timed("copenhagen-plank-short-lever", 3, 30),
                sets("calf-raise", 4, 15, 60.0),
            )
        val exposure = TrainingExposure.session(accessory)
        assertEquals(11 * 0.25, exposure.lowerWeightedSets(), 1e-9)
        assertFalse(exposure.substantialLower())
        assertTrue(StrengthAnalytics.hardLowerBodyDates(listOf(accessory)).isEmpty())
        // Planned: light adductor work alone is not a run conflict; a demanding adductor lift is.
        assertFalse(TrainingExposure.plannedLower(planned("hip-adductor-machine" to 3)) >= 2.0)
        assertFalse(TrainingExposure.plannedLower(planned("calf-raise" to 4)) >= 2.0)
        assertTrue(TrainingExposure.plannedLower(planned("sumo-deadlift" to 3)) >= 2.0)
        assertTrue(
            TrainingExposure.plannedLower(
                planned("lateral-lunge" to 3, "hip-adductor-machine" to 3)
            ) >= 2.0
        )
    }

    @Test
    fun dropSetStagesAddWorkButNotWorkingSets() {
        val drop =
            session(
                "drop",
                start,
                null,
                exercise("dumbbell-curl") to
                    listOf(
                        set("a", 10, 14.0),
                        set("b", 8, 10.0, drop = true),
                        set("c", 6, 6.0, drop = true),
                    ),
            )
        assertEquals(1, TrainingExposure.session(drop).workingSets())
    }

    @Test
    fun warmUpsAndMobilityAreNotWorkingSets() {
        val s =
            session(
                "mix",
                start,
                null,
                exercise("back-squat") to
                    listOf(set("w", 5, 60.0, warm = true), set("x", 5, 100.0)),
                Fixtures025.timed("standing-quad-stretch", 2, 30),
            )
        assertEquals(1, TrainingExposure.session(s).workingSets())
    }

    @Test
    fun customLowerBodyExercisesAreModerateWithoutInventedTargets() {
        val custom =
            org.racedaydreams.domain.strength.StrengthExercise(
                "custom-sled-drag",
                "Sled drag",
                org.racedaydreams.domain.strength.StrengthExercise.Region.LOWER,
                org.racedaydreams.domain.strength.StrengthExercise.Mode.WEIGHTED,
                false,
            )
        assertEquals(
            org.racedaydreams.domain.strength.RecoveryDemand.MODERATE,
            TrainingExposure.demand(custom),
        )
        assertNull(
            org.racedaydreams.domain.strength.TrainingClassification.find("custom-sled-drag")
        )
        assertNotNull(Instant.EPOCH)
    }
}
