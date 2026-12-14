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
    const val MAX_EXERCISES: Int = 8

    /**
     * Working sets per session never exceed 21 (seven exercises of three sets), however long the
     * session: longer sessions gain rest and accessories, not unlimited volume.
     */
    const val MAX_SESSION_SETS: Int = 21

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

    fun exerciseSeconds(prescription: GymProgramme.Prescription): Int {
        val id = prescription.exerciseId()
        val definition = ExerciseCatalog.definition(id)
        var work =
            when {
                prescription.seconds() != null -> prescription.seconds()!! + 15
                prescription.metres() != null -> 60
                else -> (prescription.minimumReps() + prescription.maximumReps()) * 3 / 2 + 15
            }
        if (ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE) work *= 2
        val sets = prescription.sets()
        val transition = if (barbell(id)) 120 else 60
        val loaded = definition?.exercise()?.measurement()?.usesLoad() == true
        val rampUp = if (loaded && !accessory(id)) 90 else 0
        return sets * work + (sets - 1) * prescription.restSeconds() + transition + rampUp
    }

    fun sessionSeconds(minutes: Int, prescriptions: List<GymProgramme.Prescription>): Int =
        warmUpSeconds(minutes) + prescriptions.sumOf { exerciseSeconds(it) }

    /** Estimated minutes, rounded up, for explanations and tests. */
    fun sessionMinutes(minutes: Int, prescriptions: List<GymProgramme.Prescription>): Int =
        (sessionSeconds(minutes, prescriptions) + 59) / 60
}
