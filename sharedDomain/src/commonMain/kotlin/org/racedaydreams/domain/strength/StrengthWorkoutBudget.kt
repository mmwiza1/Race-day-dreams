package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.ceil
import kotlin.math.floor

/**
 * The time saved with a planned workout. Since 0.36 it is [WorkoutDuration]'s estimate, the one
 * every screen shows. The earlier formula stays only to recognise workouts saved with it.
 */
object StrengthWorkoutBudget {
    /** Minutes for [slots]; [requested] is the session length asked for, when there is one. */
    @JvmStatic
    @JvmOverloads
    fun workoutMinutes(slots: List<GymWorkoutDefinition.Slot>, requested: Int? = null): Int =
        WorkoutDuration.estimatedMinutes(slots, requested)

    private fun exerciseMinutesBefore036(target: GymWorkoutDefinition.Target?): Int {
        require(target != null) { "An open exercise has no calculable time budget." }
        target.calories()?.let { calories ->
            // About ten calories a minute at a steady effort.
            val rest = target.restSeconds() ?: 60
            return ceil((target.sets() * calories * 6 + (target.sets() - 1) * rest + 60) / 60.0)
                .toInt()
        }
        val metres = target.metres()
        val working =
            target.seconds()
                ?: target.mostInSeconds()?.toLong()
                ?: if (metres != null) {
                    val value = metres * 2
                    val whole = floor(value)
                    whole.toLong() + if (value - whole >= 0.5) 1 else 0
                } else target.maximumReps()!!.toLong() * 4
        val rest = target.restSeconds()?.toLong() ?: 60L
        return ceil((target.sets() * working + maxOf(0, target.sets() - 1) * rest + 60) / 60.0)
            .toInt()
    }

    private fun minutesBefore036(slots: List<GymWorkoutDefinition.Slot>): Int? =
        if (slots.any { it.target() == null }) null
        else 4 + slots.sumOf { exerciseMinutesBefore036(it.target()) }

    /** 0.34: a workout in blocks is timed by its blocks, never by adding their exercises again. */
    internal fun workoutMinutes(
        slots: List<GymWorkoutDefinition.Slot>,
        structure: WorkoutStructure?,
    ): Int =
        if (structure == null) workoutMinutes(slots)
        else maxOf(1, (WorkoutDuration.structuredSeconds(slots, structure) + 30) / 60)

    /**
     * Whether a workout still carries its own time estimate: today's, with the warm-up for its
     * session length, or the one from before 0.36. Workouts in blocks saved before 0.35 were
     * rounded in two ways, so those may differ by one minute.
     */
    @JvmStatic
    fun isCurrent(workout: StrengthProgramme.Workout): Boolean {
        val definition = workout.definition()
        val structure = definition.structure()
        if (structure != null)
            return workout.expectedMinutes() - workoutMinutes(definition.slots(), structure) in
                -1..1
        return isEstimate(workout) ||
            workout.expectedMinutes() == minutesBefore036(definition.slots())
    }

    /** True when the saved minutes are today's estimate for one of the warm-up lengths. */
    internal fun isEstimate(workout: StrengthProgramme.Workout): Boolean =
        workout.expectedMinutes().let { saved ->
            val slots = workout.definition().slots()
            // Before 0.41 a very small workout kept the warm-up of the length asked for.
            listOf(10, 20, 45, 75).any {
                saved == workoutMinutes(slots, it) ||
                    it >= 20 && saved == WorkoutDuration.minutesWithWarmUpOf(slots, it)
            }
        }

    @JvmStatic
    fun explanation(): String =
        "Planning estimate: a warm-up, about three seconds a repetition, the planned holds and rest, and time to change exercises. Actual time varies."
}
