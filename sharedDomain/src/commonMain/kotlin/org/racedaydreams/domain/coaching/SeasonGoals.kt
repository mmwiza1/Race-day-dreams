package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.30: a programme may contain several races, while its snapshot holds the goal it was created
 * for. Once that race has passed, coaching follows the next race the programme contains.
 */
fun PlanVersion.goalAt(date: LocalDate, races: List<SeasonRace> = emptyList()): RaceGoal {
    val saved = goalSnapshot().raceGoal()
    val day = saved.raceDate() ?: return saved
    if (day.toEpochDay() >= date.toEpochDay()) return saved
    return racesPlanned()
        .filter { it.date().toEpochDay() >= date.toEpochDay() }
        .minByOrNull { it.date().toEpochDay() }
        ?.let { goalFor(it, races) } ?: saved
}

/**
 * The goal a workout belongs to. A race workout is its own race: the saved goal, the matching race
 * in the season, or at least its distance and date. Other workouts follow [goalAt] their date.
 */
fun PlanVersion.goalFor(workout: PlannedWorkout, races: List<SeasonRace> = emptyList()): RaceGoal {
    val saved = goalSnapshot().raceGoal()
    if (workout.category() != WorkoutCategory.RACE) return goalAt(workout.date(), races)
    if (saved.raceDate() == workout.date()) return saved
    val distance = workout.raceDistance() ?: return saved
    return races
        .firstOrNull {
            it.date == workout.date() && it.distance == distance && it.state != RaceState.CANCELLED
        }
        ?.goal ?: RaceGoal(distance, "", workout.date(), GoalMode.FINISH, null)
}

/** The most recent race before [date], whether it was the main goal or part of the training. */
internal fun PlanVersion.lastRaceBefore(date: LocalDate): Pair<LocalDate, RaceDistance>? {
    val saved = goalSnapshot().raceGoal()
    val planned = racesPlanned().mapNotNull { w -> w.raceDistance()?.let { w.date() to it } }
    return (planned + listOfNotNull(saved.raceDate()?.let { it to saved.distance() }))
        .filter { it.first.toEpochDay() < date.toEpochDay() }
        .maxByOrNull { it.first.toEpochDay() }
}

private fun PlanVersion.racesPlanned() =
    plan().workouts().filter { it.category() == WorkoutCategory.RACE }

internal fun PlannedWorkout.raceDistance(): RaceDistance? =
    RaceDistance.entries.firstOrNull {
        it != RaceDistance.GENERAL_FITNESS && it.kilometres() == distanceKm()
    }
