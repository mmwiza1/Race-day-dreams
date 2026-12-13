package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.*

/** 0.24 Part 7C: mobility entries and the approved per-exercise analytics policy. */
class MobilityCatalogue024ContractTest {
    private val ids = MobilityCatalogue024.ids()
    private val at = Instants.ofEpochSecond(1794218400)

    @Test
    fun mobilityEntriesKeepTheirPublishedOrderWithGuidesMapsAndArt() {
        val all = ExerciseCatalog.definitions().map { it.exercise().id() }
        assertEquals(9, ids.size)
        assertEquals(375, all.size)
        assertEquals(ids.toList(), all.subList(302, 311))
        for (id in ids) {
            assertNotNull(ExerciseInstructionCatalog.find(id), id)
            assertNotNull(MuscleTargetCatalog.find(id), id)
            assertTrue(TechniqueIllustrations.forExercise(id)!!.asset().startsWith("guide_"), id)
        }
    }

    @Test
    fun analyticsExclusionIsExplicitAndNeverTouchesEarlierExercises() {
        val excluded = MobilityCatalogue024.analyticsExcluded()
        assertEquals(8, excluded.size)
        assertTrue("bodyweight-tibialis-raise" !in excluded)
        val earlier = ExerciseCatalog.definitions().take(302).map { it.exercise().id() }
        assertTrue(earlier.all { ExerciseCatalog.countsTowardsStrengthAnalytics(it) })
        assertTrue(excluded.none { ExerciseCatalog.countsTowardsStrengthAnalytics(it) })
        assertTrue(ExerciseCatalog.countsTowardsStrengthAnalytics("my-custom-move"))
    }

    @Test
    fun stretchesAreDrawnAsStretchedNotTrained() {
        for (id in MobilityCatalogue024.analyticsExcluded()) {
            val targets = MuscleTargetCatalog.find(id)!!
            assertTrue(targets.stretched().isNotEmpty(), id)
            assertTrue(targets.accessibleDescription(id).contains("not strength work"), id)
        }
        assertEquals(
            setOf(MuscleRegion.HIP_FLEXORS, MuscleRegion.QUADRICEPS),
            MuscleTargetCatalog.find("half-kneeling-hip-flexor-stretch")!!.stretched(),
        )
        assertEquals(MuscleRegion.NECK.broadArea(), ExerciseMetadata.BodyArea.NECK)
    }

    @Test
    fun countingRulesMatchTheIntendedConventions() {
        for (entry in MobilityCatalogue024.entries) {
            val id = entry.definition.exercise().id()
            assertEquals(entry.count, ExerciseConventions.count(id), id)
            assertEquals(entry.load, ExerciseConventions.load(id), id)
        }
        assertEquals(
            StrengthExercise.MeasurementProfile.DURATION,
            ExerciseCatalog.definition("straight-knee-calf-stretch")!!.exercise().measurement(),
        )
        assertTrue(ExerciseLoggingGuidance.forExercise("standing-quad-stretch")!!.isNotBlank())
    }

    @Test
    fun mobilitySetsChangeNoPbVolumeWorkloadOrProgression() {
        val squat = ExerciseCatalog.definition("back-squat")!!.exercise()
        val squatSets =
            StrengthSession.ExerciseSets(
                squat,
                listOf(StrengthSession.SetEntry("s1", 5, 100.0, null, false)),
            )
        val stretch =
            StrengthSession.ExerciseSets(
                ExerciseCatalog.definition("straight-knee-calf-stretch")!!.exercise(),
                listOf(StrengthSession.SetEntry("m1", 0, 0.0, null, false, 45L, null)),
            )
        val swing =
            StrengthSession.ExerciseSets(
                ExerciseCatalog.definition("forward-leg-swing")!!.exercise(),
                listOf(StrengthSession.SetEntry("m2", 12, 0.0, null, false)),
            )
        fun session(vararg blocks: StrengthSession.ExerciseSets) =
            StrengthSession(
                "w",
                at,
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(40),
                null,
                null,
                blocks.toList(),
            )
        val plain = session(squatSets)
        val mixed = session(squatSets, stretch, swing)
        val day = CalendarDates.atOffset(at, Offsets.ofTotalSeconds(0))
        val later = Instants.ofEpochSecond(at.getEpochSecond() + 86400)
        assertEquals(
            StrengthVolume.weekly(listOf(plain), day, 1, later).map {
                it.workingSets() to it.primarySetShares()
            },
            StrengthVolume.weekly(listOf(mixed), day, 1, later).map {
                it.workingSets() to it.primarySetShares()
            },
        )
        assertEquals(
            StrengthRecords.progression(listOf(plain), later).map { it.key() to it.value() },
            StrengthRecords.progression(listOf(mixed), later).map { it.key() to it.value() },
        )
        // The mobility sets are still part of the saved workout.
        assertEquals(3, mixed.exercises().size)
    }

    @Test
    fun mobilityIsNeverGeneratedAndRoutinesLinkToRealEntries() {
        // Mobility is never generated as strength work. The bodyweight tibialis raise is the one
        // strengthening entry, approved for running-support calf slots by the issue #65 review.
        assertTrue(
            (ids - "bodyweight-tibialis-raise").all {
                ExerciseCatalog.excludedFromAutomaticGeneration(it)
            }
        )
        assertFalse(ExerciseCatalog.excludedFromAutomaticGeneration("bodyweight-tibialis-raise"))
        for ((_, id) in MobilityCatalogue024.routineLinks) assertNotNull(
            ExerciseCatalog.definition(id),
            id,
        )
        assertEquals(
            "guide_bodyweight_walking_lunge",
            TechniqueIllustrations.forRoutine("lunge")!!.asset(),
        )
    }
}
