package org.racedaydreams.domain.presentation

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/**
 * 0.37 (DATA-01): what running plans asked for, day by day. Each day belongs to the version in
 * force on it, so a new or rebuilt plan never asks for days before it existed, and never hides what
 * the plan before it asked for.
 */
data class PlanSchedule(
    val workouts: List<PlannedWorkout>,
    /** When each version began and the last day it plans, oldest first. */
    private val periods: List<Period>,
) {
    data class Period(val since: Instant, val from: LocalDate, val until: LocalDate)

    /** The moment plans began inside the week from [start], or null when they cover all of it. */
    fun beganInWeek(start: LocalDate): Period? {
        val used = periods.filter { it.until.toEpochDay() >= start.toEpochDay() }
        val first = used.minByOrNull { it.from.toEpochDay() } ?: return null
        return first.takeIf {
            it.from.toEpochDay() > start.toEpochDay() &&
                it.from.toEpochDay() <= start.toEpochDay() + 6
        }
    }

    companion object {
        /** [current] is used as it is when no version was ever saved. */
        fun of(
            versions: List<PlanVersion>,
            current: List<PlannedWorkout>,
            linked: Set<String>,
            dateAt: (Instant) -> LocalDate = ActivityDates::deviceDate,
        ): PlanSchedule {
            if (versions.isEmpty()) return PlanSchedule(current, emptyList())
            val ordered = versions.sortedBy { it.createdAt() }
            val starts = ordered.map { dateAt(it.createdAt()) }
            val asked = LinkedHashMap<String, PlannedWorkout>()
            ordered.forEachIndexed { index, version ->
                val from = starts[index].toEpochDay()
                val until = starts.getOrNull(index + 1)?.toEpochDay() ?: Long.MAX_VALUE
                for (workout in version.plan().workouts()) {
                    val day = workout.date().toEpochDay()
                    // A run the athlete linked counts for its workout on any day.
                    if (day in from until until || workout.id() in linked)
                        asked[workout.id()] = workout
                }
            }
            return PlanSchedule(
                asked.values.toList(),
                ordered.mapIndexed { index, version ->
                    Period(version.createdAt(), starts[index], version.plan().endDate())
                },
            )
        }
    }
}

/** 0.37 (UX-02): training done in one week, for when there is no plan to compare it with. */
data class RecordedTraining(val runs: Int, val metres: Double?, val strength: Int) {
    val any: Boolean
        get() = runs + strength > 0

    /** "4 runs (35.1 km) and 2 strength workouts", or null when nothing is recorded. */
    fun text(distance: (Double) -> String): String? {
        fun count(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"
        return listOfNotNull(
                runs
                    .takeIf { it > 0 }
                    ?.let { count(it, "run") + (metres?.let { m -> " (${distance(m)})" } ?: "") },
                strength.takeIf { it > 0 }?.let { count(it, "strength workout") },
            )
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" and ")
    }

    companion object {
        fun of(
            activities: List<ActivityRecord>,
            strength: List<StrengthSession>,
            window: DashboardAnalytics.Window,
        ): RecordedTraining {
            val runs =
                org.racedaydreams.domain.activity.PhysicalRunSessions.counted(activities).filter {
                    window.contains(ActivityDates.localDate(it))
                }
            return RecordedTraining(
                runs.size,
                runs
                    .mapNotNull(DashboardAnalytics::countedDistance)
                    .takeIf { it.isNotEmpty() }
                    ?.sum(),
                strength
                    .distinctBy { it.id() }
                    .count { window.contains(CalendarDates.atOffset(it.startedAt(), it.offset())) },
            )
        }
    }
}
