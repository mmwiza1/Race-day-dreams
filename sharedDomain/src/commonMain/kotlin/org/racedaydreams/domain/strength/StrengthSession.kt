package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.ImportedWorkouts

/** Actual retained workout evidence. Prescriptions and recommendations do not create these sets. */
data class StrengthSession
@JvmOverloads
constructor(
    private val id: String?,
    private val startedAt: Instant?,
    private val offset: ZoneOffset?,
    private val duration: Duration?,
    private val rpe: Double?,
    private var notes: String?,
    private var exercises: List<ExerciseSets>?,
    /** 0.34: the blocks of a structured workout as they were done. Empty for an ordinary one. */
    private var blocks: List<BlockRecord>? = emptyList(),
    /** 0.42: exercises the athlete remembers without a full result. They are never sets. */
    private var remembered: List<RememberedExercise>? = emptyList(),
) {
    data class SetEntry
    @JvmOverloads
    constructor(
        private val id: String?,
        private val reps: Int,
        private val kilograms: Double,
        private val rpe: Double?,
        private val warmUp: Boolean,
        private val durationSeconds: Long?,
        private val distanceMetres: Double?,
        private val repetitionsInReserve: Double?,
        /**
         * 0.24 Part 7D. Optional band colour or machine setting, as the user wrote it. It is a
         * label only: never kilograms, never volume and never a personal best.
         */
        private val setting: String? = null,
        /** 0.24 Part 7D. This set followed the previous one immediately at a reduced load. */
        private val dropSet: Boolean = false,
        /**
         * 0.24 Part 7D. How the count was entered. Null for sets saved before 0.24, whose meaning
         * is "as recorded" and is never reinterpreted.
         */
        private val countBasis: ExerciseConventions.Count? = null,
        /**
         * 0.24 Part 7D. Whether [kilograms] is the whole load or one hand-held implement. Null for
         * sets saved before 0.24 (unknown, shown as before) and for unloaded sets.
         */
        private val loadBasis: ExerciseConventions.Load? = null,
        /**
         * 0.25 Part 8C. The equipment configuration of an exercise that declares several (see
         * [ExerciseConfigurations]), for example one or two dumbbells. Null when the exercise has a
         * single configuration and for every set saved before 0.25.
         */
        private val configuration: String? = null,
        /** 0.34: what else was measured in this effort. Null for every earlier set. */
        private val measures: SetMeasures? = null,
    ) {
        constructor(
            id: String?,
            reps: Int,
            kilograms: Double,
            rpe: Double?,
            warmUp: Boolean,
            durationSeconds: Long?,
            distanceMetres: Double?,
        ) : this(id, reps, kilograms, rpe, warmUp, durationSeconds, distanceMetres, null)

        constructor(
            id: String?,
            reps: Int,
            kilograms: Double,
            rpe: Double?,
            warmUp: Boolean,
        ) : this(id, reps, kilograms, rpe, warmUp, null, null, null)

        init {
            require(
                id != null &&
                    id.trim { it <= ' ' }.isNotEmpty() &&
                    reps in 0..500 &&
                    kilograms.isFinite() &&
                    kilograms >= 0 &&
                    kilograms <= 1500
            ) {
                "Check set ID, reps and load."
            }
            require(durationSeconds == null || durationSeconds > 0 && durationSeconds <= 43200) {
                "Check set duration."
            }
            require(
                distanceMetres == null ||
                    distanceMetres.isFinite() && distanceMetres > 0 && distanceMetres <= 100000
            ) {
                "Check set distance."
            }
            require(
                (if (reps > 0) 1 else 0) +
                    (if (durationSeconds != null) 1 else 0) +
                    (if (distanceMetres != null) 1 else 0) == 1 ||
                    reps == 0 &&
                        durationSeconds == null &&
                        distanceMetres == null &&
                        measures?.calories != null
            ) {
                "Record exactly one of repetitions, duration or distance."
            }
            require(measures == null || !measures.isEmpty()) {
                "Leave additional measurements out when there are none."
            }
            require(
                repetitionsInReserve == null ||
                    repetitionsInReserve.isFinite() &&
                        repetitionsInReserve >= 0 &&
                        repetitionsInReserve <= 10 &&
                        reps != 0 &&
                        rpe == null
            ) {
                "Record RPE or rep-based RIR, not both."
            }
            checkRpe(rpe)
            require(
                setting == null ||
                    setting.length in 1..40 &&
                        setting == setting.trim() &&
                        setting.none { it < ' ' }
            ) {
                "Write the band or machine setting in 1 to 40 characters."
            }
            require(!dropSet || !warmUp) { "A warm-up set cannot be a drop set." }
            require(
                loadBasis == null || loadBasis != ExerciseConventions.Load.NONE && kilograms > 0
            ) {
                "A load basis needs a recorded load."
            }
            require(
                configuration == null ||
                    configuration.length in 1..40 &&
                        configuration.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }
            ) {
                "An equipment configuration is a short lowercase identifier."
            }
        }

        fun configuration(): String? = configuration

        /** The same set with an equipment configuration; values and identity are unchanged. */
        fun withConfiguration(configuration: String?): SetEntry =
            SetEntry(
                id,
                reps,
                kilograms,
                rpe,
                warmUp,
                durationSeconds,
                distanceMetres,
                repetitionsInReserve,
                setting,
                dropSet,
                countBasis,
                loadBasis,
                configuration,
                measures,
            )

        fun measures(): SetMeasures? = measures

        /** The same set with other measurements; values and identity are unchanged. */
        fun withMeasures(measures: SetMeasures?): SetEntry =
            SetEntry(
                id,
                reps,
                kilograms,
                rpe,
                warmUp,
                durationSeconds,
                distanceMetres,
                repetitionsInReserve,
                setting,
                dropSet,
                countBasis,
                loadBasis,
                configuration,
                measures?.takeUnless { it.isEmpty() },
            )

        /** Time of the effort, whether it was the main measurement or an additional one. */
        fun anySeconds(): Long? = durationSeconds ?: measures?.seconds

        fun anyMetres(): Double? = distanceMetres ?: measures?.metres

        fun calories(): Int? = measures?.calories

        /** Calories when they are what the effort was recorded by, otherwise null. */
        fun mainCalories(): Int? =
            if (reps == 0 && durationSeconds == null && distanceMetres == null) calories() else null

        fun setting(): String? = setting

        fun dropSet(): Boolean = dropSet

        /**
         * UX26-012: the one definition of a working set used by every count (live card, summary,
         * targets, dashboard and analytics): not a warm-up and not a drop-set stage.
         */
        fun countsAsWorkingSet(): Boolean = !warmUp && !dropSet

        fun countBasis(): ExerciseConventions.Count? = countBasis

        fun loadBasis(): ExerciseConventions.Load? = loadBasis

        /** True when the set carries any 0.24 or later detail; older sets never do. */
        fun hasDetails(): Boolean =
            setting != null ||
                dropSet ||
                countBasis != null ||
                loadBasis != null ||
                configuration != null

        /** The same set with 0.24 details; values and identity are unchanged. */
        fun withDetails(
            setting: String?,
            dropSet: Boolean,
            countBasis: ExerciseConventions.Count?,
            loadBasis: ExerciseConventions.Load?,
        ): SetEntry =
            SetEntry(
                id,
                reps,
                kilograms,
                rpe,
                warmUp,
                durationSeconds,
                distanceMetres,
                repetitionsInReserve,
                setting,
                dropSet,
                countBasis,
                loadBasis,
                configuration,
                measures,
            )

        fun coachingRpe(): Double? = rpe ?: repetitionsInReserve?.let { 10 - it }

        fun id(): String = id!!

        fun reps(): Int = reps

        fun kilograms(): Double = kilograms

        fun rpe(): Double? = rpe

        fun warmUp(): Boolean = warmUp

        fun durationSeconds(): Long? = durationSeconds

        fun distanceMetres(): Double? = distanceMetres

        fun repetitionsInReserve(): Double? = repetitionsInReserve

        override fun toString(): String =
            "SetEntry[id=$id, reps=$reps, kilograms=$kilograms, rpe=$rpe, warmUp=$warmUp, durationSeconds=$durationSeconds, distanceMetres=$distanceMetres, repetitionsInReserve=$repetitionsInReserve" +
                (if (hasDetails())
                    ", setting=$setting, dropSet=$dropSet, countBasis=$countBasis, loadBasis=$loadBasis" +
                        (if (configuration != null) ", configuration=$configuration" else "")
                else "") +
                (if (measures != null) ", measures=$measures" else "") +
                "]"

        companion object {
            /** A set read with its other [measures], which may hold its main measurement. */
            @JvmStatic
            fun measured(
                id: String?,
                reps: Int,
                kilograms: Double,
                rpe: Double?,
                warmUp: Boolean,
                durationSeconds: Long?,
                distanceMetres: Double?,
                repetitionsInReserve: Double?,
                measures: SetMeasures?,
            ): SetEntry =
                SetEntry(
                    id,
                    reps,
                    kilograms,
                    rpe,
                    warmUp,
                    durationSeconds,
                    distanceMetres,
                    repetitionsInReserve,
                    measures = measures,
                )
        }
    }

    data class ExerciseSets(
        private val exercise: StrengthExercise?,
        private var sets: List<SetEntry>?,
    ) {
        init {
            if (exercise == null) throw NullPointerException()
            sets = Immutable.copyList(sets ?: throw NullPointerException())
            require(sets!!.size in 1..100) { "Record 1–100 sets per exercise." }
            for (set in sets!!) {
                val profile = exercise.measurement()
                require(
                    profile.usesReps() == (set.reps() > 0) &&
                        profile.usesDuration() == (set.durationSeconds() != null) &&
                        profile.usesDistance() == (set.distanceMetres() != null)
                ) {
                    "Set does not match the exercise measurement profile."
                }
                ExerciseMeasurements.problem(exercise, set.measures())?.let {
                    throw IllegalArgumentException(it)
                }
                require(profile.usesLoad() || set.kilograms() == 0.0) {
                    "This exercise does not use external load."
                }
                require(
                    exercise.mode() != StrengthExercise.Mode.BODYWEIGHT || set.kilograms() == 0.0
                ) {
                    "Use a weighted-bodyweight exercise for added load."
                }
            }
        }

        fun exercise(): StrengthExercise = exercise!!

        fun sets(): List<SetEntry> = sets!!

        override fun toString(): String = "ExerciseSets[exercise=$exercise, sets=$sets]"
    }

    init {
        require(id != null && id.trim { it <= ' ' }.isNotEmpty()) { "Session ID is required." }
        if (startedAt == null) throw NullPointerException()
        if (offset == null) throw NullPointerException()
        if (duration == null) throw NullPointerException()
        require(!duration.isNegative() && !duration.isZero() && duration <= Durations.ofHours(12)) {
            "Session duration must be positive and at most 12 hours."
        }
        checkRpe(rpe)
        notes = notes ?: ""
        require(notes!!.length <= 10000) { "Notes are too long." }
        exercises = Immutable.copyList(exercises ?: throw NullPointerException())
        remembered = Immutable.copyList(remembered ?: throw NullPointerException())
        require(exercises!!.size <= 100 && remembered!!.size <= 100) { "Record 1–100 exercises." }
        // 0.42: a workout from a health app is known to have happened, whatever is remembered.
        require(
            exercises!!.isNotEmpty() || remembered!!.isNotEmpty() || ImportedWorkouts.owns(id)
        ) {
            "Record 1–100 exercises."
        }
        val ids = mutableSetOf<String>()
        for (exercise in exercises!!) for (set in exercise.sets()) require(ids.add(set.id())) {
            "Set IDs must be unique within a workout."
        }
        blocks = Immutable.copyList(blocks ?: throw NullPointerException())
        require(blocks!!.size <= 20 && blocks!!.map { it.block.id }.toSet().size == blocks!!.size) {
            "Record each block once."
        }
        val owned = blocks!!.flatMap { it.setIds }
        require(owned.toSet().size == owned.size && ids.containsAll(owned)) {
            "Recorded blocks refer only to efforts of this workout, once each."
        }
    }

    fun id(): String = id!!

    fun startedAt(): Instant = startedAt!!

    fun offset(): ZoneOffset = offset!!

    fun duration(): Duration = duration!!

    fun hasRecordedDuration(): Boolean = duration != UNRECORDED_DURATION

    fun rpe(): Double? = rpe

    fun notes(): String = notes!!

    fun exercises(): List<ExerciseSets> = exercises!!

    fun blocks(): List<BlockRecord> = blocks!!

    fun remembered(): List<RememberedExercise> = remembered!!

    override fun toString(): String =
        "StrengthSession[id=$id, startedAt=$startedAt, offset=$offset, duration=$duration, rpe=$rpe, notes=$notes, exercises=$exercises" +
            (if (blocks!!.isNotEmpty()) ", blocks=$blocks" else "") +
            (if (remembered!!.isNotEmpty()) ", remembered=$remembered" else "") +
            "]"

    companion object {
        // The established archive requires a positive duration. Real live evidence is
        // millisecond-based.
        val UNRECORDED_DURATION: Duration = Durations.ofNanos(1)

        @JvmStatic
        fun checkRpe(rpe: Double?) {
            require(rpe == null || rpe.isFinite() && rpe >= 0 && rpe <= 10) {
                "RPE must be between 0 and 10."
            }
        }
    }
}
