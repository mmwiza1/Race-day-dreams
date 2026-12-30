package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role

/**
 * Session time model for generated gym sessions (0.25 Part 8D, F25-11/F25-12).
 *
 * An estimate, not a timer. It counts what a session actually contains:
 * - a general warm-up: 5 minutes, 3 in a 20-minute session, 1 in a 10-minute one, 8 in one longer
 *   than an hour;
 * - for each main loaded lift, about 90 seconds of lighter ramp-up sets;
 * - working sets: about 3 seconds per repetition plus 15 seconds to set up each set, the hold time
 *   plus 15 seconds for timed work, or 60 seconds for a carry or distance set. Exercises counted on
 *   each side take twice as long, because both sides are done;
 * - rest between sets (not after the last one);
 * - a transition to the next exercise: 60 seconds, or 2 minutes when a barbell has to be loaded.
 *
 * Sessions are filled in slot order until the next exercise would exceed the chosen length. Slots
 * that do not fit are skipped rather than squeezed in, so a session is never padded to the minute.
 */
internal object ProgrammeTime {
    /** 0.41: about 10 and about 15 minutes; these get few exercises and little set-up. */
    const val SHORTEST = 12
    const val SHORT = 17

    /**
     * 0.28 PA26-002: the exercise limit grows with the session instead of a fixed eight, so a
     * 60–75-minute session is not capped at the content of a 45-minute one.
     */
    fun maxExercises(minutes: Int): Int =
        when {
            minutes <= SHORTEST -> 3
            minutes <= SHORT -> 4
            minutes <= 30 -> 6
            minutes <= 45 -> 8
            else -> 10
        }

    /**
     * Working sets per session by experience, priority and time (22B section 5). Product limits
     * inside broad research ranges: newer lifters progress on modest volume, and running first
     * keeps strength work small enough to protect running.
     */
    fun maxSessionSets(
        experience: GymProgramme.Experience,
        runningFirst: Boolean,
        minutes: Int,
    ): Int {
        val row =
            when {
                runningFirst -> listOf(14, 16, 18)
                experience == GymProgramme.Experience.BEGINNER -> listOf(16, 20, 20)
                experience == GymProgramme.Experience.INTERMEDIATE -> listOf(20, 24, 28)
                else -> listOf(22, 26, 32)
            }
        return row[if (minutes <= 45) 0 else if (minutes < 75) 1 else 2]
    }

    /** The most sets one exercise may reach. [first] is the session's leading main lift. */
    fun maxSetsPerExercise(
        experience: GymProgramme.Experience,
        runningFirst: Boolean,
        accessory: Boolean,
        minutes: Int = 45,
        first: Boolean = false,
    ): Int =
        when {
            runningFirst || experience == GymProgramme.Experience.BEGINNER -> 3
            accessory && minutes < 60 -> 3
            first && experience == GymProgramme.Experience.EXPERIENCED -> 5
            else -> 4
        }

    /** Direct sets for one muscle in a session. */
    fun maxMuscleSets(experience: GymProgramme.Experience, runningFirst: Boolean): Int =
        when {
            runningFirst || experience == GymProgramme.Experience.BEGINNER -> 6
            experience == GymProgramme.Experience.INTERMEDIATE -> 8
            else -> 10
        }

    /** Direct sets for one muscle in a week. */
    fun maxWeeklyMuscleSets(experience: GymProgramme.Experience, runningFirst: Boolean): Int =
        when {
            runningFirst -> 10
            experience == GymProgramme.Experience.BEGINNER -> 12
            experience == GymProgramme.Experience.INTERMEDIATE -> 16
            else -> 20
        }

    /** Longer sessions hold more and heavier work, so they start with a longer warm-up. */
    fun warmUpSeconds(minutes: Int): Int =
        when {
            minutes <= SHORTEST -> 60
            minutes <= 20 -> 180
            minutes <= 60 -> 300
            else -> 480
        }

    private val accessoryRoles =
        setOf(
            Role.ISOLATION,
            Role.CORE,
            Role.CALF,
            Role.HIP_STABILITY,
            Role.SCAPULAR_CONTROL,
            Role.CARRY,
            Role.GRIP,
            Role.EXTERNAL_ROTATION,
            Role.INTERNAL_ROTATION,
            Role.BALANCE,
            Role.ACTIVATION,
        )

    /**
     * Accessory work: an accessory role, or a low-demand exercise such as a face pull, push-up or
     * glute bridge. Accessories use higher repetition ranges, shorter rest and no ramp-up sets.
     */
    fun accessory(id: String): Boolean {
        val metadata = ExerciseMetadataCatalog.find(id) ?: return false
        if (metadata.primaryRole() in accessoryRoles) return true
        if (metadata.primaryRole() == Role.POWER) return false
        val demand = TrainingClassification.find(id)?.demand() ?: return false
        return demand <= RecoveryDemand.LOW
    }

    /** True when every equipment setup for [id] needs a barbell to be loaded. */
    fun barbell(id: String): Boolean =
        ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()?.all {
            Equipment.BARBELL in it
        } == true

    /** True when lighter sets come before the working ones. */
    fun rampUp(id: String): Boolean =
        ExerciseCatalog.definition(id)?.exercise()?.measurement()?.usesLoad() == true &&
            !accessory(id)

    fun power(id: String): Boolean = ExerciseMetadataCatalog.find(id)?.primaryRole() == Role.POWER

    fun exerciseSeconds(prescription: GymProgramme.Prescription): Int =
        exerciseSeconds(
            prescription.exerciseId(),
            prescription.sets(),
            prescription.minimumReps(),
            prescription.maximumReps(),
            prescription.seconds(),
            prescription.metres(),
            prescription.restSeconds(),
        )

    fun exerciseSeconds(lift: Lift): Int =
        exerciseSeconds(
            lift.id,
            lift.sets,
            lift.target.minimumReps() ?: 0,
            lift.target.maximumReps() ?: 0,
            lift.target.seconds()?.toInt(),
            lift.target.metres(),
            lift.target.restSeconds() ?: 90,
        )

    /** The same model for any target, including a saved workout's slot (0.28 PA26-001). */
    fun exerciseSeconds(
        id: String,
        sets: Int,
        minimumReps: Int,
        maximumReps: Int,
        seconds: Int?,
        metres: Double?,
        restSeconds: Int,
    ): Int {
        var work =
            when {
                seconds != null -> seconds + 15
                metres != null -> 60
                else -> (minimumReps + maximumReps) * 3 / 2 + 15
            }
        if (ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE) work *= 2
        val transition = if (barbell(id)) 120 else 60
        val rampUp = if (rampUp(id)) 90 else 0
        return sets * work + (sets - 1).coerceAtLeast(0) * restSeconds + transition + rampUp
    }
}
