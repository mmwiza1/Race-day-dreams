package org.racedaydreams.domain.activity

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.31: how much running the current programme plans for one Monday-to-Sunday week. The workouts
 * already carry any accepted easing, so nothing is adjusted here.
 */
data class PlannedRunningWeek(
    val runs: Int,
    val completed: Int,
    /** Null when a run is planned by time only: a distance target would then be invented. */
    val kilometres: Double?,
) {
    companion object {
        fun of(
            workouts: List<PlannedWorkout>,
            monday: LocalDate,
            skipped: Set<String>,
            completed: Set<String>,
        ): PlannedRunningWeek {
            val first = monday.toEpochDay()
            val week =
                workouts.filter {
                    it.date().toEpochDay() in first..first + 6 && it.id() !in skipped
                }
            val distances = week.map { it.distanceKm()?.takeIf { km -> km > 0 } }
            return PlannedRunningWeek(
                week.size,
                week.count { it.id() in completed },
                if (week.isEmpty() || distances.any { it == null }) null
                else distances.sumOf { it!! },
            )
        }
    }
}
