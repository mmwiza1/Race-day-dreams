package org.racedaydreams.domain.coaching025

import kotlin.test.*
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.MuscleTargetCatalog
import org.racedaydreams.domain.strength.RecoveryDemand
import org.racedaydreams.domain.strength.TrainingClassification

/** 0.25 Part 8B: the maintained training classification (F24-23, decisions 3.3 and 3.5). */
class TrainingClassification025Test {
    private fun stimulus(id: String) = TrainingClassification.find(id)!!

    @Test
    fun everyBuiltInExerciseIsClassifiedConsistently() {
        assertEquals(ExerciseMetadataCatalog.entries().keys, TrainingClassification.all().keys)
        for ((id, value) in TrainingClassification.all()) {
            val targets = MuscleTargetCatalog.find(id)!!
            assertTrue((value.direct() intersect value.indirect()).isEmpty(), id)
            assertTrue((value.direct() intersect value.stretched()).isEmpty(), id)
            assertEquals(targets.stretched(), value.stretched(), id)
            assertTrue(value.coachingPrimary().isNotEmpty(), "$id has no coaching group")
            assertTrue((value.coachingPrimary() intersect value.coachingSecondary()).isEmpty(), id)
            assertEquals(
                value.coachingPrimary(),
                ExerciseMetadataCatalog.require(id).primaryAreas(),
            )
            if (value.direct().isEmpty())
                assertNotNull(
                    value.reviewNote() ?: id.takeIf { value.demand() == RecoveryDemand.NONE },
                    id,
                )
        }
    }

    @Test
    fun everyMainGroupChangeHasAReviewedReason() {
        for ((id, live) in ExerciseMetadataCatalog.entries()) {
            val old = ExerciseMetadataCatalog.frozen024(id) ?: continue
            if (old.primaryAreas() != live.primaryAreas())
                assertNotNull(stimulus(id).reviewNote(), "Unreviewed coaching change: $id")
        }
    }

    @Test
    fun reviewedDecisionsReferToRealExercises() {
        val ids = ExerciseMetadataCatalog.entries().keys
        for (id in TrainingClassification.REVIEWED_IDS) assertTrue(id in ids, id)
    }

    @Test
    fun deadliftAndSquatAreClassifiedAsTheirMainMovers() {
        val deadlift = stimulus("deadlift")
        assertEquals(
            setOf(MuscleRegion.GLUTE_MAX, MuscleRegion.HAMSTRINGS, MuscleRegion.LOWER_BACK),
            deadlift.direct(),
        )
        assertTrue(MuscleRegion.QUADRICEPS in deadlift.indirect())
        assertEquals(setOf(BodyArea.GLUTES, BodyArea.HAMSTRINGS), deadlift.coachingPrimary())
        // The lower back is credited, but a hinge is not a core exercise for Gym Now focus.
        assertFalse(BodyArea.TRUNK in deadlift.coachingPrimary())
        assertEquals(RecoveryDemand.HIGH, deadlift.demand())
        assertEquals(
            setOf(BodyArea.QUADS, BodyArea.GLUTES),
            stimulus("back-squat").coachingPrimary(),
        )
        assertTrue(BodyArea.HIP_ADDUCTORS in stimulus("sumo-deadlift").coachingPrimary())
    }

    @Test
    fun retainedCoachingChoicesStayAndUndrawnTargetsGetNoDirectCredit() {
        assertTrue(BodyArea.UPPER_BACK in stimulus("pull-up").coachingPrimary())
        assertEquals(setOf(MuscleRegion.LATISSIMUS), stimulus("pull-up").direct())
        assertTrue(BodyArea.TRUNK in stimulus("farmers-carry").coachingPrimary())
        assertFalse(BodyArea.BICEPS in stimulus("sandbag-carry").coachingPrimary())
        assertTrue(stimulus("cable-internal-rotation").direct().isEmpty())
        assertEquals(
            setOf(BodyArea.SHOULDERS),
            stimulus("cable-internal-rotation").coachingPrimary(),
        )
    }

    @Test
    fun adductorWorkIsLowerBodyButLightAccessoryIsLowDemand() {
        listOf("hip-adductor-machine", "cable-hip-adduction", "copenhagen-plank-short-lever")
            .forEach {
                assertTrue(stimulus(it).lowerBody(), it)
                assertEquals(RecoveryDemand.LOW, stimulus(it).demand(), it)
            }
        assertEquals(RecoveryDemand.HIGH, stimulus("sumo-deadlift").demand())
        assertEquals(RecoveryDemand.MODERATE, stimulus("lateral-lunge").demand())
        assertEquals(RecoveryDemand.LOW, stimulus("calf-raise").demand())
        assertEquals(RecoveryDemand.LOW, stimulus("bodyweight-squat").demand())
    }

    @Test
    fun mobilityKeepsStretchedTargetsSeparateFromTraining() {
        val stretch = stimulus("standing-quad-stretch")
        assertTrue(stretch.direct().isEmpty())
        assertEquals(RecoveryDemand.NONE, stretch.demand())
        assertFalse(stretch.lowerBody())
        assertTrue(BodyArea.QUADS in stretch.coachingPrimary())
    }
}
