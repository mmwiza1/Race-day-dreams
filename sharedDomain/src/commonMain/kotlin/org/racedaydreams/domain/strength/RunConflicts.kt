package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.time.*

/** Which runs are demanding, and which strength sessions compete with them for the legs. */
object RunConflicts {
    @JvmStatic
    fun demanding(category: WorkoutCategory?): Boolean =
        category == WorkoutCategory.LONG_RUN ||
            category == WorkoutCategory.INTERVALS ||
            category == WorkoutCategory.TEMPO_THRESHOLD_RUN ||
            category == WorkoutCategory.RACE_PACE_RUN ||
            category == WorkoutCategory.PROGRESSION_RUN ||
            category == WorkoutCategory.RACE ||
            category == WorkoutCategory.TIME_TRIAL

    /** What to know before moving a session to [to]; null when the running plan has no clash. */
    fun moveNote(
        slots: List<GymWorkoutDefinition.Slot>,
        to: LocalDate,
        runs: List<PlannedWorkout>,
    ): String? {
        if (!lowerBody(slots)) return null
        val days = runs.filter { demanding(it.category()) }.map { it.date() }
        return when {
            to in days -> "A demanding run is planned that day, and this session works your legs."
            to.plusDays(1) in days ->
                "A demanding run is planned the day after, and this session works your legs."
            to.minusDays(1) in days ->
                "A demanding run is planned the day before, so your legs may still be tired."
            else -> null
        }
    }

    /**
     * True when planned lower-body work reaches [TrainingExposure.PLANNED_LOWER_CONFLICT] weighted
     * sets. Adductor work counts (decision 3.3); calf raises alone do not.
     */
    @JvmStatic
    fun lowerBody(slots: List<GymWorkoutDefinition.Slot>): Boolean =
        lowerDemand(slots.map { it.exercise() to (it.target()?.sets() ?: 0) })

    internal fun lowerBodyLifts(lifts: List<Lift>): Boolean =
        lowerDemand(lifts.map { it.exercise to it.sets })

    private fun lowerDemand(work: List<Pair<StrengthExercise, Int>>): Boolean =
        work
            .filter { (exercise, _) ->
                ExerciseCatalog.definition(exercise.id()) != null &&
                    ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id()) &&
                    TrainingExposure.lowerBody(exercise)
            }
            .sumOf { (exercise, sets) -> sets * TrainingExposure.demand(exercise).weight } >=
            TrainingExposure.PLANNED_LOWER_CONFLICT

    internal fun dayName(day: DayOfWeek): String =
        day.name.lowercase().replaceFirstChar { it.uppercaseChar() }

    /** "every week", "in week 3" or "in weeks 1, 2 and 4" of [total] weeks. */
    internal fun weekPhrase(weeks: Collection<Int>, total: Int): String {
        val distinct = weeks.distinct().sorted()
        if (distinct.size >= total) return "every week"
        val labels = distinct.map { (it + 1).toString() }
        return if (labels.size == 1) "in week ${labels[0]}"
        else "in weeks ${labels.dropLast(1).joinToString(", ")} and ${labels.last()}"
    }
}

internal expect fun formatGymProgrammeDate(day: LocalDate): String
