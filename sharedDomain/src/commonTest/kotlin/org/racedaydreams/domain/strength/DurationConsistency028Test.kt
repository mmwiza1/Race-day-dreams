package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.*

/** 0.28: authored workouts show the shared execution estimate; the stored budget is kept. */
class DurationConsistency028Test {
    @Test
    fun authoredWorkoutShowsTheSharedEstimateAndKeepsItsStoredBudget() {
        val at = Instants.ofEpochSecond(1794218400)
        val bench = ExerciseCatalog.definition("bench-press")!!.exercise()
        val target =
            GymWorkoutDefinition.Target(
                3,
                6,
                8,
                null,
                null,
                GymWorkoutDefinition.EffortRange(GymWorkoutDefinition.EffortScale.RIR, 2.0, 3.0),
                120,
                80.0,
            )
        val slots = listOf(GymWorkoutDefinition.Slot("bench", bench, target, null))
        val budget = StrengthWorkoutBudget.workoutMinutes(slots)
        val workout =
            StrengthProgramme.Workout(
                "w",
                CalendarDates.of(2026, 11, 9),
                budget,
                GymWorkoutDefinition("w", 1, at, "Bench", slots),
                null,
            )
        assertEquals(budget, workout.expectedMinutes())
        assertEquals(WorkoutDuration.estimatedMinutes(slots), workout.estimatedMinutes())
    }
}
