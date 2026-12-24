package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.ExerciseMeasurements.Extra
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile

/** 0.34 18B: which measurements an exercise supports, and what one effort may hold. */
class ExerciseMeasurements034Test {
    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun effort(
        reps: Int = 0,
        kg: Double = 0.0,
        seconds: Long? = null,
        metres: Double? = null,
        also: SetMeasures? = null,
    ) = StrengthSession.SetEntry.measured("s", reps, kg, null, false, seconds, metres, null, also)

    @Test
    fun aMachineHasOneIdentityRecordedInDifferentWays() {
        val usual = exercise("ski-erg")
        for (profile in ExerciseMeasurements.profiles("ski-erg")) {
            val chosen = ExerciseMeasurements.recordedBy(usual, profile)
            assertEquals("ski-erg", chosen.id())
            assertTrue(ExerciseCatalog.recognises(chosen), "$profile")
        }
        assertFalse(
            ExerciseCatalog.recognises(
                StrengthExercise(
                    "ski-erg",
                    usual.name(),
                    usual.region(),
                    usual.mode(),
                    false,
                    MeasurementProfile.REPS_ONLY,
                )
            )
        )
        assertFailsWith<IllegalArgumentException> {
            ExerciseMeasurements.recordedBy(exercise("bench-press"), MeasurementProfile.DISTANCE)
        }
    }

    @Test
    fun theUsualMeasurementComesFirstForEveryExercise() {
        for (item in ExerciseCatalog.exercises()) assertEquals(
            item.measurement(),
            ExerciseMeasurements.profiles(item.id()).first(),
            item.id(),
        )
    }

    @Test
    fun theOwnersEffortsCanAllBeRecorded() {
        val ski = exercise("ski-erg")
        val byDistance = ExerciseMeasurements.recordedBy(ski, MeasurementProfile.DISTANCE)
        val byCalories = ExerciseMeasurements.recordedBy(ski, MeasurementProfile.CALORIES)
        val efforts =
            listOf(
                ski to effort(seconds = 30, also = SetMeasures(metres = 140.0, calories = 9)),
                byDistance to effort(metres = 100.0, also = SetMeasures(seconds = 21)),
                byCalories to effort(also = SetMeasures(calories = 20, seconds = 65)),
                exercise("farmers-carry") to
                    effort(kg = 24.0, metres = 100.0, also = SetMeasures(seconds = 75)),
                exercise("sled-push") to
                    effort(kg = 102.0, metres = 50.0, also = SetMeasures(sledIncluded = true)),
                exercise("burpee-broad-jump") to
                    effort(metres = 80.0, also = SetMeasures(repetitions = 40, seconds = 240)),
            )
        for ((exercise, set) in efforts) assertEquals(
            set,
            StrengthSession.ExerciseSets(exercise, listOf(set)).sets().single(),
        )
        assertEquals(20, efforts[2].second.mainCalories())
        assertNull(efforts[0].second.mainCalories())
    }

    @Test
    fun missingIsNotZeroAndNothingIsRecordedTwice() {
        assertNull(effort(seconds = 30).calories())
        assertEquals(0, effort(seconds = 30, also = SetMeasures(calories = 0)).calories())
        val ski = exercise("ski-erg")
        assertFailsWith<IllegalArgumentException> {
            StrengthSession.ExerciseSets(
                ski,
                listOf(effort(seconds = 30, also = SetMeasures(seconds = 30))),
            )
        }
        assertFailsWith<IllegalArgumentException> { effort() }
        assertFailsWith<IllegalArgumentException> { effort(also = SetMeasures(seconds = 30)) }
        assertFailsWith<IllegalArgumentException> { SetMeasures(calories = -1) }
        assertFailsWith<IllegalArgumentException> { SetMeasures(metres = Double.NaN) }
    }

    @Test
    fun detailsKeepTheOtherMeasurements() {
        val set = effort(seconds = 30, also = SetMeasures(metres = 140.0))
        assertEquals(
            SetMeasures(metres = 140.0),
            set.withDetails("Damper 5", false, null, null).withConfiguration(null).measures(),
        )
        assertEquals("140 m", SetDetailsPolicy.extras(set, "ski-erg"))
        assertNull(set.withMeasures(SetMeasures.NONE).measures())
    }

    @Test
    fun onlySuitableMeasurementsAreOffered() {
        assertEquals(setOf(Extra.TIME), ExerciseMeasurements.extras(exercise("bench-press")))
        assertEquals(
            setOf(Extra.DISTANCE, Extra.CALORIES),
            ExerciseMeasurements.extras(exercise("rowing-machine")),
        )
        assertEquals(setOf(Extra.CALORIES), ExerciseMeasurements.extras(exercise("stair-climber")))
        assertEquals(emptySet(), ExerciseMeasurements.extras(exercise("plank")))
        assertTrue(Extra.SLED_INCLUDED in ExerciseMeasurements.extras(exercise("sled-pull")))
        assertFalse(Extra.SLED_INCLUDED in ExerciseMeasurements.extras(exercise("farmers-carry")))
    }
}
