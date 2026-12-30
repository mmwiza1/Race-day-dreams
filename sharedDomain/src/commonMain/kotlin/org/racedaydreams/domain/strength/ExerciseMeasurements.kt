package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile

/**
 * 0.34: what else was measured during one effort, beside the measurement its exercise is recorded
 * by. A SkiErg effort recorded by distance may also hold its time and the calories shown.
 *
 * Every value is optional and null means "not recorded", which is never the same as zero. Seconds,
 * metres and repetitions here are never the main measurement, so nothing is stored twice.
 */
data class SetMeasures
    @JvmOverloads
    constructor(
    val seconds: Long? = null,
    val metres: Double? = null,
    val repetitions: Int? = null,
    /** Calories shown by the machine. A machine figure, never the athlete's energy use. */
    val calories: Int? = null,
    /** For a sled: true when the load includes the sled itself, false when it is added weight. */
    val sledIncluded: Boolean? = null,
    /** 0.35: height of a wall ball target, when the athlete recorded it. */
    val targetMetres: Double? = null,
    /** 0.35: how the distance of a run inside a workout is known. */
    val distanceSource: DistanceSource? = null,
    /** 0.41: help that made the exercise lighter. Never added weight and never a negative one. */
    val assistance: Assistance? = null,
) {
    init {
        require(seconds == null || seconds in 1..43200) { "Check the time." }
        require(metres == null || metres.isFinite() && metres > 0 && metres <= 100000) {
            "Check the distance."
        }
        require(repetitions == null || repetitions in 1..500) { "Check the repetitions." }
        require(targetMetres == null || targetMetres.isFinite() && targetMetres in 1.0..5.0) {
            "The target height is 1 to 5 metres."
        }
        require(calories == null || calories in 0..5000) { "Calories must be from 0 to 5000." }
    }

    fun isEmpty(): Boolean = this == NONE

    companion object {
        val NONE = SetMeasures()
    }
}

/** 0.41: how a bodyweight exercise was made easier. Unknown strength stays unknown. */
data class Assistance(
    val kind: Kind,
    /** The help set on a machine. Never given for a band, whose pull in kilograms is not known. */
    val kilograms: Double? = null,
    /** The athlete's own name for the band. */
    val band: String? = null,
) {
    enum class Kind(val label: String) {
        BAND("Band"),
        MACHINE("Machine"),
        OTHER("Other help"),
    }

    init {
        require(kilograms == null || kind == Kind.MACHINE && kilograms > 0 && kilograms <= 300) {
            "Enter the help set on the machine, up to 300 kg."
        }
        require(
            band == null ||
                kind == Kind.BAND &&
                    band == band.trim() &&
                    band.length in 1..40 &&
                    band.none { it < ' ' }
        ) {
            "Name the band in 1 to 40 characters."
        }
    }

    /**
     * Only the same named band, or the same kilograms on a machine, may be compared. A colour says
     * nothing about another maker's band, so a band without a name has no history of its own.
     */
    fun comparable(): Boolean = band != null || kilograms != null

    /** The same help however its name was typed. */
    fun identity(): Assistance = if (band == null) this else copy(band = band.lowercase())

    /** "with the green band", "with 20 kg of help". */
    fun words(): String =
        when {
            kilograms != null ->
                "with ${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(kilograms)} kg of help"
            band != null -> "with band: $band"
            kind == Kind.BAND -> "with a band"
            kind == Kind.MACHINE -> "with a machine's help"
            else -> "with help"
        }
}

/**
 * 0.34: which measurements an exercise supports. One exercise keeps one identity; the measurement
 * it was recorded by is kept with each recorded exercise, as it always was.
 */
object ExerciseMeasurements {
    enum class Extra {
        TIME,
        DISTANCE,
        REPETITIONS,
        CALORIES,
        SLED_INCLUDED,
        TARGET_HEIGHT,
        DISTANCE_SOURCE,
        /** 0.41: a band or machine that makes a bodyweight exercise easier. */
        ASSISTANCE,
    }

    private val timeDistanceCalories =
        listOf(
            MeasurementProfile.DURATION,
            MeasurementProfile.DISTANCE,
            MeasurementProfile.CALORIES,
        )
    private val timeCalories = listOf(MeasurementProfile.DURATION, MeasurementProfile.CALORIES)

    private val machines =
        mapOf(
            "ski-erg" to timeDistanceCalories,
            "rowing-machine" to timeDistanceCalories,
            "air-bike" to timeDistanceCalories,
            "stationary-bike" to timeDistanceCalories,
            "curved-treadmill" to timeDistanceCalories,
            "stair-climber" to timeCalories,
            "vertical-climber" to timeCalories,
            "arm-ergometer" to timeCalories,
        )

    /** Timed exercises whose repetitions can sensibly be counted as well. */
    private val timedRepetitions =
        setOf("high-knees", "butt-kicks", "a-march", "seated-shadow-boxing")

    /** Distance exercises with countable repetitions. */
    private val distanceRepetitions =
        setOf(
            "burpee-broad-jump",
            "standing-broad-jump",
            "single-leg-broad-jump",
            "sandbag-walking-lunge",
        )

    /** 0.41: bodyweight exercises commonly done with a band, a machine or a hand taking weight. */
    private val assistable =
        setOf(
            "pull-up",
            "chin-up",
            "neutral-grip-pull-up",
            "dip",
            "push-up",
            "pistol-squat",
            "shrimp-squat",
            "sissy-squat",
            "nordic-hamstring-curl",
            "reverse-nordic",
        )

    @JvmStatic fun canBeAssisted(id: String?): Boolean = id in assistable

    @JvmStatic fun isMachine(id: String?): Boolean = id in machines

    /** Every measurement [id] can be recorded by, the usual one first. */
    @JvmStatic
    fun profiles(id: String?): List<MeasurementProfile> =
        machines[id]
            ?: if (org.racedaydreams.domain.hyrox.RunSegment.matches(id))
                listOf(MeasurementProfile.DISTANCE, MeasurementProfile.DURATION)
            else listOfNotNull(ExerciseCatalog.definition(id)?.exercise()?.measurement())

    /** [exercise] recorded by [profile] instead; the identity, name and body area stay the same. */
    @JvmStatic
    fun recordedBy(exercise: StrengthExercise, profile: MeasurementProfile): StrengthExercise {
        if (exercise.measurement() == profile) return exercise
        require(profile in profiles(exercise.id())) {
            "${exercise.name()} cannot be recorded that way."
        }
        return StrengthExercise(
            exercise.id(),
            exercise.name(),
            exercise.region(),
            exercise.mode(),
            false,
            profile,
        )
    }

    /** What may be added to an effort of [exercise], given how it is being recorded. */
    @JvmStatic
    fun extras(exercise: StrengthExercise): Set<Extra> {
        val id = exercise.id()
        val profile = exercise.measurement()
        val out = linkedSetOf<Extra>()
        if (!profile.usesDuration()) out += Extra.TIME
        // A person's own exercise is not known, so it may always say what helped.
        if (
            exercise.mode() == StrengthExercise.Mode.BODYWEIGHT &&
                profile.usesReps() &&
                (canBeAssisted(id) || ExerciseCatalog.definition(id) == null)
        )
            out += Extra.ASSISTANCE
        when {
            id in machines -> {
                if (MeasurementProfile.DISTANCE in profiles(id) && !profile.usesDistance())
                    out += Extra.DISTANCE
                if (profile != MeasurementProfile.CALORIES) out += Extra.CALORIES
            }
            org.racedaydreams.domain.hyrox.RunSegment.matches(id) -> {
                if (!profile.usesDistance()) out += Extra.DISTANCE
                out += Extra.DISTANCE_SOURCE
            }
            id == "wall-ball" -> out += Extra.TARGET_HEIGHT
            isSled(id) -> out += Extra.SLED_INCLUDED
            // The equipment of a person's own exercise is unknown, so a time may hold a distance.
            ExerciseCatalog.definition(id) == null && profile.usesDuration() ->
                out += Extra.DISTANCE
            id in distanceRepetitions || id in timedRepetitions -> out += Extra.REPETITIONS
            id.startsWith("battle-rope") || id.startsWith("timed-") -> out += Extra.REPETITIONS
        }
        return out
    }

    @JvmStatic
    fun isSled(id: String?): Boolean =
        ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()?.any {
            ExerciseMetadata.Equipment.SLED in it
        } == true

    /** Null when [measures] suits [exercise], otherwise why not. */
    @JvmStatic
    fun problem(exercise: StrengthExercise, measures: SetMeasures?): String? {
        val profile = exercise.measurement()
        if (profile == MeasurementProfile.CALORIES && measures?.calories == null)
            return "Enter the calories shown by the machine."
        if (measures == null) return null
        return when {
            measures.seconds != null && profile.usesDuration() -> "The time is already recorded."
            measures.metres != null && profile.usesDistance() -> "The distance is already recorded."
            measures.repetitions != null && profile.usesReps() ->
                "The repetitions are already recorded."
            measures.assistance != null &&
                (exercise.mode() != StrengthExercise.Mode.BODYWEIGHT || !profile.usesReps()) ->
                "Help is recorded on the bodyweight exercise, never beside added weight."
            else -> null
        }
    }
}
