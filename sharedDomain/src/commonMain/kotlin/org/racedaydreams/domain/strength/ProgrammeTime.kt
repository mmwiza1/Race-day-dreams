package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role

/**
 * Session time model for generated gym sessions (0.25 Part 8D, F25-11/F25-12).
 *
 * An estimate, not a timer. It counts what a session actually contains:
 * - a general warm-up: 5 minutes, or 3 minutes in a 20-minute session;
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
    /**
     * 0.28 PA26-002: the exercise limit grows with the session instead of a fixed eight, so a
     * 60–75-minute session is not capped at the content of a 45-minute one.
     */
    fun maxExercises(minutes: Int): Int =
        when {
            minutes <= 30 -> 6
            minutes <= 45 -> 8
            else -> 10
        }

    /**
     * 0.28 PA26-002: working sets per session are bounded by experience and priority rather than a
     * single 21-set cap. Heuristic product limits, informed by (not derived from) the ACSM 2009
     * progression position stand and dose-response meta-analyses (Schoenfeld et al. 2017): newer
     * lifters progress on modest volume, so a beginner is never filled past 16 sets; running-first
     * athletes keep strength volume low to protect running quality.
     */
    fun maxSessionSets(experience: GymProgramme.Experience, runningFirst: Boolean): Int =
        when {
            runningFirst -> 16
            experience == GymProgramme.Experience.BEGINNER -> 16
            experience == GymProgramme.Experience.INTERMEDIATE -> 24
            else -> 28
        }

    /**
     * 0.28 PA26-002: the most sets the duration fill may give one exercise. Accessories stay at
     * three below 60 minutes; main lifts, and accessories in longer sessions, may reach four for
     * intermediate and experienced lifters.
     */
    fun maxSetsPerExercise(
        experience: GymProgramme.Experience,
        runningFirst: Boolean,
        accessory: Boolean,
        minutes: Int = 45,
    ): Int =
        when {
            runningFirst || experience == GymProgramme.Experience.BEGINNER -> 3
            accessory && minutes < 60 -> 3
            else -> 4
        }

    fun warmUpSeconds(minutes: Int): Int = if (minutes <= 20) 180 else 300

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
        val definition = ExerciseCatalog.definition(id)
        var work =
            when {
                seconds != null -> seconds + 15
                metres != null -> 60
                else -> (minimumReps + maximumReps) * 3 / 2 + 15
            }
        if (ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE) work *= 2
        val transition = if (barbell(id)) 120 else 60
        val loaded = definition?.exercise()?.measurement()?.usesLoad() == true
        val rampUp = if (loaded && !accessory(id)) 90 else 0
        return sets * work + (sets - 1).coerceAtLeast(0) * restSeconds + transition + rampUp
    }

    fun sessionSeconds(minutes: Int, prescriptions: List<GymProgramme.Prescription>): Int =
        warmUpSeconds(minutes) + prescriptions.sumOf { exerciseSeconds(it) }

    /** Estimated minutes, rounded up, for explanations and tests. */
    fun sessionMinutes(minutes: Int, prescriptions: List<GymProgramme.Prescription>): Int =
        (sessionSeconds(minutes, prescriptions) + 59) / 60
}
