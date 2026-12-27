package org.racedaydreams.coach

import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

internal fun plannedSet(
    id: String,
    sets: Int,
    reps: IntRange?,
    seconds: Int? = null,
    rest: Int = 90,
    effort: ClosedRange<Double> = 6.0..8.0,
) =
    GymWorkoutDefinition.Slot(
        "slot-$id",
        requireNotNull(ExerciseCatalog.definition(id)).exercise(),
        GymWorkoutDefinition.Target(
            sets,
            reps?.first,
            reps?.last,
            seconds?.toLong(),
            null,
            GymWorkoutDefinition.EffortRange(
                GymWorkoutDefinition.EffortScale.RPE,
                effort.start,
                effort.endInclusive,
            ),
            rest,
            null,
        ),
        null,
    )

internal fun plannedStrength(
    id: String,
    on: LocalDate,
    title: String,
    at: Instant,
    vararg slots: GymWorkoutDefinition.Slot,
) =
    StrengthProgramme.Workout(
        id,
        on,
        StrengthWorkoutBudget.workoutMinutes(slots.toList(), 45),
        GymWorkoutDefinition(id, 1, at, title, slots.toList()),
        null,
    )

/** An accepted programme of six weeks from [start], holding exactly [workouts]. */
internal fun strengthProgramme(
    id: String,
    start: LocalDate,
    at: Instant,
    vararg workouts: StrengthProgramme.Workout,
) =
    StrengthProgramme(
        id,
        1,
        0,
        at,
        "Accepted programme",
        StrengthProgramme.Origin.CUSTOM,
        null,
        StrengthProgramme.Settings(
            GymProgramme.Goal.GENERAL,
            GymProgramme.Priority.STRENGTH_FIRST,
            GymProgramme.Experience.INTERMEDIATE,
            DayOfWeek.entries.toSet(),
            1,
            45,
            GymNowWorkouts.capabilities(setOf("full gym")),
        ),
        listOf(
            StrengthProgramme.Block(
                "$id-weeks",
                StrengthProgramme.Phase.DEVELOPMENT,
                "Development",
                start,
                6,
                workouts.toList(),
                "Repeat and build",
            )
        ),
        start,
        "Accepted",
        emptyList(),
    )
