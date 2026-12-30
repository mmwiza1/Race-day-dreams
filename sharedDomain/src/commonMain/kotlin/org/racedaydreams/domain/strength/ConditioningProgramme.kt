package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.*

/**
 * 0.34: an athlete who asks for it can make one workout a week of a programme preview conditioning.
 * Every other dated workout stays exactly as it was, and nothing is added for people who do not
 * ask. Goal lifts, the day before demanding running and recovery blocks are left alone.
 */
object ConditioningProgramme {
    data class Result(val programme: StrengthProgramme, val changed: Int, val kept: Int)

    data class Inputs(
        val now: Instant,
        val today: LocalDate,
        val context: ConditioningCoach.Context = ConditioningCoach.Context(),
        val demandingRuns: Set<LocalDate> = emptySet(),
        val climbs: Set<LocalDate> = emptySet(),
        val races: Set<LocalDate> = emptySet(),
        /** Workouts that are already done, open or preserved. */
        val protectedIds: Set<String> = emptySet(),
        val excluded: Set<String> = emptySet(),
        val favourites: Set<String> = emptySet(),
    )

    /** Ordinary strength workouts that must remain each week. */
    private fun remaining(programme: StrengthProgramme, inputs: Inputs): Int =
        if (
            programme.settings().goal() != GymProgramme.Goal.GENERAL ||
                inputs.context.goals.goals.isNotEmpty()
        )
            2
        else 1

    @JvmStatic
    fun weekly(
        programme: StrengthProgramme,
        objective: ConditioningCoach.Objective,
        inputs: Inputs,
    ): Result {
        val settings = programme.settings()
        val keep = remaining(programme, inputs)
        require(settings.frequency() > keep) {
            "Keep at least ${if (keep == 1) "one strength workout" else "two strength workouts"} a week for this programme. Add a training day first, or use Gym now for conditioning."
        }
        val goalLifts = inputs.context.goals.goals.mapNotNull { it.exerciseId }.toSet()
        var changed = 0
        var kept = 0
        val blocks =
            programme.blocks().mapIndexed { number, block ->
                if (block.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT)
                    return@mapIndexed block
                val chosen =
                    block
                        .workouts()
                        .groupBy { (it.date().toEpochDay() - block.start().toEpochDay()) / 7 }
                        .values
                        .mapNotNull { week ->
                            val already = week.any { it.definition().structure() != null }
                            val open =
                                week.filter { workout ->
                                    val day = workout.date()
                                    !already &&
                                        week.size > keep &&
                                        workout.id() !in inputs.protectedIds &&
                                        day.toEpochDay() >= inputs.today.toEpochDay() &&
                                        day.toEpochDay() >=
                                            programme.effectiveFrom().toEpochDay() &&
                                        workout.definition().slots().none {
                                            it.exercise().id() in goalLifts
                                        } &&
                                        day.plusDays(1) !in inputs.demandingRuns &&
                                        inputs.races.none {
                                            it.toEpochDay() - day.toEpochDay() in -7..7
                                        }
                                }
                            // The last one leaves the main strength days early in the week.
                            open
                                .maxByOrNull { it.date().toEpochDay() }
                                .also { if (it == null) kept++ }
                        }
                        .associateBy { it.id() }
                val rows =
                    block.workouts().map { workout ->
                        if (workout.id() !in chosen) workout
                        else {
                            val day = workout.date()
                            val suggestion =
                                ConditioningCoach.suggest(
                                    workout.definition().id(),
                                    inputs.now,
                                    ConditioningCoach.Request(
                                        settings.on(day.getDayOfWeek()).sessionMinutes(),
                                        emptySet(),
                                        settings.experience(),
                                        objective,
                                        // A new version each block, the same one within it.
                                        variant = number,
                                        capabilities = settings.on(day.getDayOfWeek()).equipment(),
                                        spare = settings.on(day.getDayOfWeek()).spare(),
                                    ),
                                    // Today's tiredness says nothing about a workout weeks ahead.
                                    ConditioningCoach.Context(
                                        inputs.context.history,
                                        inputs.context.asOf,
                                        inputs.context.goals,
                                        spareLegs =
                                            if (day in inputs.demandingRuns)
                                                "A demanding run is on the same day"
                                            else null,
                                        spareGrip =
                                            if (
                                                day in inputs.climbs ||
                                                    day.plusDays(1) in inputs.climbs
                                            )
                                                "Climbing is close"
                                            else null,
                                    ),
                                    inputs.excluded,
                                    inputs.favourites,
                                )
                            val made = suggestion.definition()
                            if (made.slots().size > MOST) workout
                            else {
                                changed++
                                StrengthProgramme.Workout(
                                    workout.id(),
                                    day,
                                    WorkoutDuration.estimatedMinutes(made),
                                    GymWorkoutDefinition(
                                        workout.definition().id(),
                                        workout.definition().revision() + 1,
                                        inputs.now,
                                        made.title(),
                                        made.slots(),
                                        made.structure(),
                                    ),
                                    (listOf(suggestion.explanation()) + suggestion.limitations())
                                        .joinToString(" ")
                                        .take(2000),
                                )
                            }
                        }
                    }
                block.copy(workouts = rows)
            }
        require(changed > 0) {
            "No workout can become conditioning without moving a goal lift, a race week or a hard run. Nothing changed."
        }
        return Result(programme.copy(blocks = blocks), changed, kept)
    }

    /** A programme workout holds at most this many exercises. */
    private const val MOST = 12
}
