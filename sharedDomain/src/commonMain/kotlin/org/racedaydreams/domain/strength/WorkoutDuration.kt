package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * 0.28 PA26-001: the one estimator for how long a strength workout is likely to take.
 *
 * It reuses [ProgrammeTime] (work, rest, ramp-up sets and transitions per exercise) and replaces
 * the time [ProgrammeTime] reserves for the general warm-up and ramp-ups with the preparation plan
 * the person actually chose, so preparation is never counted twice. It is an estimate, never a
 * guaranteed finishing time; surfaces say "about" and keep it separate from the requested length
 * and from the actual recorded duration.
 */
object WorkoutDuration {
    /** Estimated seconds for [slots], with [preparationSeconds] when a preparation plan applies. */
    @JvmStatic
    @JvmOverloads
    fun estimatedSeconds(
        slots: List<GymWorkoutDefinition.Slot>,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int {
        val minutes = requestedMinutes ?: 45
        val work = slots.sumOf(::slotSeconds)
        val generalWarmUp = ProgrammeTime.warmUpSeconds(minutes)
        if (preparationSeconds == null) return generalWarmUp + work
        val reservedRampUps =
            org.racedaydreams.domain.preparation.StrengthPreparation.reservedSeconds(
                slots,
                minutes,
            ) - generalWarmUp
        return maxOf(0, work - reservedRampUps) + preparationSeconds
    }

    /** Estimated whole minutes, rounded to the nearest minute and never below one. */
    @JvmStatic
    @JvmOverloads
    fun estimatedMinutes(
        slots: List<GymWorkoutDefinition.Slot>,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int = maxOf(1, (estimatedSeconds(slots, requestedMinutes, preparationSeconds) + 30) / 60)

    private fun slotSeconds(slot: GymWorkoutDefinition.Slot): Int {
        val target = slot.target()
        val measurement = slot.exercise().measurement()
        val minReps = target?.minimumReps() ?: if (measurement.usesReps()) 8 else 0
        val maxReps = maxOf(minReps, target?.maximumReps() ?: minReps)
        val seconds =
            target?.seconds()?.toInt()
                ?: if (target?.minimumReps() == null && measurement.usesDuration()) 30 else null
        val metres =
            target?.metres()
                ?: if (target?.minimumReps() == null && measurement.usesDistance()) 30.0 else null
        return ProgrammeTime.exerciseSeconds(
            slot.exercise().id(),
            maxOf(1, target?.sets() ?: 3),
            minReps,
            maxReps,
            seconds,
            metres,
            target?.restSeconds() ?: 90,
        )
    }
}
