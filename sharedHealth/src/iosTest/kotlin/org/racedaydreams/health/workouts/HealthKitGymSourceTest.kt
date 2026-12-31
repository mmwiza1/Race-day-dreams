package org.racedaydreams.health.workouts

import kotlin.test.*
import org.racedaydreams.domain.workouts.ImportedKind
import platform.HealthKit.*

/** Which Apple workouts count as gym training. Reading them needs a person's permission. */
class HealthKitGymSourceTest {
    @Test
    fun onlyGymTrainingIsTaken() {
        fun kind(type: HKWorkoutActivityType, indoor: Boolean? = null) =
            HealthKitGymSource.kind(type, indoor)?.first
        assertEquals(ImportedKind.STRENGTH, kind(HKWorkoutActivityTypeTraditionalStrengthTraining))
        assertEquals(ImportedKind.FUNCTIONAL, kind(HKWorkoutActivityTypeFunctionalStrengthTraining))
        assertEquals(
            ImportedKind.INTERVALS,
            kind(HKWorkoutActivityTypeHighIntensityIntervalTraining),
        )
        assertEquals(ImportedKind.OTHER, kind(HKWorkoutActivityTypeOther))
        assertEquals(ImportedKind.MACHINE, kind(HKWorkoutActivityTypeRowing, indoor = true))
        assertNull(kind(HKWorkoutActivityTypeRowing))
        assertNull(kind(HKWorkoutActivityTypeCycling, indoor = false))
        for (other in
            listOf(
                HKWorkoutActivityTypeRunning,
                HKWorkoutActivityTypeWalking,
                HKWorkoutActivityTypeYoga,
                HKWorkoutActivityTypeClimbing,
            )) assertNull(kind(other))
    }
}
