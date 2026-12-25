package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import kotlin.math.ceil
import kotlin.math.floor

/** Original transparent planning estimate, not measured exercise speed or actual elapsed time. */
object StrengthWorkoutBudget {
    @JvmStatic
    fun exerciseMinutes(target: GymWorkoutDefinition.Target?): Int {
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
                ?: if (metres != null) {
                    val value = metres * 2
                    val whole = floor(value)
                    whole.toLong() + if (value - whole >= 0.5) 1 else 0
                } else target.maximumReps()!!.toLong() * 4
        val rest = target.restSeconds()?.toLong() ?: 60L
        return ceil((target.sets() * working + maxOf(0, target.sets() - 1) * rest + 60) / 60.0)
            .toInt()
    }

    @JvmStatic
    fun workoutMinutes(slots: List<GymWorkoutDefinition.Slot>): Int =
        4 + slots.sumOf { exerciseMinutes(it.target()) }

    /** 0.34: a workout in blocks is timed by its blocks, never by adding their exercises again. */
    internal fun workoutMinutes(
        slots: List<GymWorkoutDefinition.Slot>,
        structure: WorkoutStructure?,
    ): Int =
        if (structure == null) workoutMinutes(slots)
        else maxOf(1, (WorkoutDuration.structuredSeconds(slots, structure) + 30) / 60)

    /**
     * Whether a workout still carries its own time estimate. Workouts in blocks saved before 0.35
     * were rounded in two ways, so those may differ by one minute.
     */
    @JvmStatic
    fun isCurrent(workout: StrengthProgramme.Workout): Boolean {
        val definition = workout.definition()
        val minutes = workoutMinutes(definition.slots(), definition.structure())
        val difference = workout.expectedMinutes() - minutes
        return if (definition.structure() == null) difference == 0 else difference in -1..1
    }

    @JvmStatic
    fun explanation(): String =
        "Planning estimate: four minutes to prepare, four seconds per repetition or two seconds per metre, prescribed duration, rest between sets (one minute when unspecified), and one minute per exercise change. Actual time varies."
}
