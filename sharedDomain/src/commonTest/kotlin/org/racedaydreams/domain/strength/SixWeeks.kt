package org.racedaydreams.domain.strength

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/**
 * Six weeks from the one programme generator, asked for with gym labels and planned runs. The
 * coaching checks written for the older six-week generator (0.25 to 0.33) run through this, so what
 * they assert still holds after it was removed in 0.36.
 */
class SixWeeks(private val weeks: Int = 6) {
    fun generate(
        id: String,
        @Suppress("UNUSED_PARAMETER") version: Int,
        at: Instant,
        name: String,
        settings: GymProgramme.Settings,
        start: LocalDate,
        runs: List<PlannedWorkout>,
        actual: List<StrengthSession>,
        favourites: Set<String> = emptySet(),
        excluded: Set<String> = emptySet(),
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
    ): StrengthProgramme =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    id,
                    at,
                    name,
                    StrengthProgramme.Settings(
                        settings.goal(),
                        settings.priority(),
                        settings.experience(),
                        settings.days(),
                        settings.frequency(),
                        settings.minutes(),
                        GymNowWorkouts.capabilities(settings.equipment()),
                    ),
                    start,
                    weeks,
                    null,
                    if (runs.isEmpty()) PrimaryFocus.STRENGTH else PrimaryFocus.HYBRID,
                    runs.filter { RunConflicts.demanding(it.category()) }.map { it.date() }.toSet(),
                    null,
                    excluded,
                    favourites,
                    false,
                    otherRaces =
                        runs
                            .filter { it.category() == WorkoutCategory.RACE }
                            .associate { it.date() to 6L },
                    goals = goals,
                    history = actual,
                )
            )

    companion object {
        fun available(id: String, equipment: Set<String>): Boolean =
            ExerciseMetadataCatalog.require(id)
                .equipment()
                .availableWith(GymNowWorkouts.capabilities(equipment))
    }
}

/** A planned exercise as those checks read it. */
class PlannedExercise(private val slot: GymWorkoutDefinition.Slot) {
    private val target = slot.target()!!

    fun exerciseId(): String = slot.exercise().id()!!

    fun sets(): Int = target.sets()

    fun minimumReps(): Int = target.minimumReps() ?: 0

    fun maximumReps(): Int = target.maximumReps() ?: 0

    fun seconds(): Int? = target.seconds()?.toInt()

    fun metres(): Double? = target.metres()

    fun minimumRpe(): Int = target.effort()!!.minimum().toInt()

    fun maximumRpe(): Int = target.effort()!!.maximum().toInt()

    fun restSeconds(): Int = target.restSeconds() ?: 0

    fun referenceLoadKg(): Double? = target.referenceLoadKg()

    /** The form [StrengthProgressionAdvisor] reads. */
    fun prescription() =
        GymProgramme.Prescription(
            exerciseId(),
            sets(),
            minimumReps(),
            maximumReps(),
            seconds(),
            metres(),
            minimumRpe(),
            maximumRpe(),
            restSeconds(),
            "Planned",
        )
}

fun StrengthProgramme.sessions(): List<StrengthProgramme.Workout> = workouts()

fun StrengthProgramme.Workout.exercises(): List<PlannedExercise> =
    definition().slots().map(::PlannedExercise)

fun StrengthProgramme.Workout.title(): String = definition().title()

fun StrengthProgramme.Workout.lowerBody(): Boolean = RunConflicts.lowerBody(definition().slots())
