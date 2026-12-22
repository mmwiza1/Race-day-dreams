package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.*
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.30: a programme may contain several races, while its snapshot holds the goal it was created
 * for. Once that race has passed, coaching follows the next race the programme contains.
 */
internal fun PlanVersion.goalAt(date: LocalDate): RaceGoal {
    val saved = goalSnapshot().raceGoal()
    val day = saved.raceDate() ?: return saved
    if (day.toEpochDay() >= date.toEpochDay()) return saved
    return racesPlanned()
        .filter { it.date().toEpochDay() >= date.toEpochDay() }
        .minByOrNull { it.date().toEpochDay() }
        ?.let { race ->
            race.raceDistance()?.let { RaceGoal(it, "", race.date(), GoalMode.FINISH, null) }
        } ?: saved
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
