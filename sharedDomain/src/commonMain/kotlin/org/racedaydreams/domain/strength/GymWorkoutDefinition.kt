package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.Instant

/** Date-free preserved intentions. No actual set is created from a workout definition. */
data class GymWorkoutDefinition
@JvmOverloads
constructor(
    private val id: String?,
    private val revision: Int,
    private val createdAt: Instant?,
    private val title: String?,
    private var slots: List<Slot>?,
    /** 0.34: how the exercises are arranged in blocks. Null for an ordinary workout. */
    private val structure: WorkoutStructure? = null,
) {
    enum class EffortScale {
        RPE,
        RIR,
    }

    data class EffortRange(
        private val scale: EffortScale?,
        private val minimum: Double,
        private val maximum: Double,
    ) {
        init {
            if (scale == null) throw NullPointerException("effort scale")
            require(
                minimum.isFinite() &&
                    maximum.isFinite() &&
                    minimum >= 0 &&
                    maximum <= 10 &&
                    maximum >= minimum
            ) {
                "Effort guidance needs an ordered 0–10 range."
            }
        }

        fun scale(): EffortScale = scale!!

        fun minimum(): Double = minimum

        fun maximum(): Double = maximum

        override fun toString(): String =
            "EffortRange[scale=$scale, minimum=$minimum, maximum=$maximum]"
    }

    /** 0.34: one step of a ladder: its repetitions and, when it changes, its load. */
    data class LadderStep(val repetitions: Int, val kilograms: Double? = null) {
        init {
            require(repetitions in 1..500) { "A ladder step has 1–500 repetitions." }
            require(kilograms == null || kilograms.isFinite() && kilograms in 0.0..1500.0) {
                "A ladder load is 0–1500 kg."
            }
        }
    }

    /** Exactly one measurement is prescribed. A slot with no target is explicitly open. */
    data class Target
    @JvmOverloads
    constructor(
        private val sets: Int,
        private val minimumReps: Int?,
        private val maximumReps: Int?,
        private val seconds: Long?,
        private val metres: Double?,
        private val effort: EffortRange?,
        private val restSeconds: Int?,
        private val referenceLoadKg: Double?,
        /** 0.34: calories shown by a cardio machine. */
        private val calories: Int? = null,
        /** 0.34: repetitions (and loads) that change from set to set; one step a set. */
        private val ladder: List<LadderStep> = emptyList(),
        /** 0.41: as many good repetitions as possible in this time. A measurement of its own. */
        private val mostInSeconds: Int? = null,
        /** 0.41: the time in which the repetitions, metres or calories are to be done. */
        private val withinSeconds: Int? = null,
    ) {
        init {
            require(sets in 1..100) { "Choose 1–100 target sets." }
            require(
                (minimumReps == null) == (maximumReps == null) &&
                    (minimumReps == null ||
                        minimumReps >= 1 && maximumReps!! >= minimumReps && maximumReps <= 500)
            ) {
                "Choose an ordered 1–500 repetition range."
            }
            require(
                (if (minimumReps != null) 1 else 0) +
                    (if (seconds != null) 1 else 0) +
                    (if (metres != null) 1 else 0) +
                    (if (calories != null) 1 else 0) +
                    (if (mostInSeconds != null) 1 else 0) == 1 &&
                    (calories == null || calories in 1..5000) &&
                    (seconds == null || seconds in 1..43200) &&
                    (metres == null || metres.isFinite() && metres > 0 && metres <= 100000)
            ) {
                "Choose one valid repetition, duration or distance target."
            }
            require(mostInSeconds == null || mostInSeconds in 5..3600) {
                "Count repetitions for 5 seconds to 1 hour."
            }
            require(
                withinSeconds == null ||
                    withinSeconds in 5..14400 && seconds == null && mostInSeconds == null
            ) {
                "A time to finish in belongs to repetitions, distance or calories."
            }
            require(restSeconds == null || restSeconds in 0..1800) {
                "Optional rest must be 0–1800 seconds."
            }
            require(
                referenceLoadKg == null ||
                    referenceLoadKg.isFinite() && referenceLoadKg >= 0 && referenceLoadKg <= 1500
            ) {
                "Optional load reference must be 0–1500 kg."
            }
            require(
                ladder.isEmpty() ||
                    ladder.size in 2..30 &&
                        ladder.size == sets &&
                        minimumReps == ladder.minOf { it.repetitions } &&
                        maximumReps == ladder.maxOf { it.repetitions }
            ) {
                "A ladder needs 2–30 steps, one for each set."
            }
        }

        fun calories(): Int? = calories

        fun ladder(): List<LadderStep> = ladder

        fun mostInSeconds(): Int? = mostInSeconds

        fun withinSeconds(): Int? = withinSeconds

        /** The ladder step for the set after [completed] sets, or null without a ladder. */
        fun step(completed: Int): LadderStep? = ladder.getOrNull(completed)

        fun sets(): Int = sets

        fun minimumReps(): Int? = minimumReps

        fun maximumReps(): Int? = maximumReps

        fun seconds(): Long? = seconds

        fun metres(): Double? = metres

        fun effort(): EffortRange? = effort

        fun restSeconds(): Int? = restSeconds

        fun referenceLoadKg(): Double? = referenceLoadKg

        fun withoutLoadReference(): Target =
            copy(referenceLoadKg = null, ladder = ladder.map { it.copy(kilograms = null) })

        /**
         * The same target with one set fewer; a ladder loses its last step. Never below one set.
         */
        fun oneSetFewer(): Target {
            if (sets <= 1) return this
            val steps = ladder.dropLast(1)
            return copy(
                sets = sets - 1,
                minimumReps = if (steps.isEmpty()) minimumReps else steps.minOf { it.repetitions },
                maximumReps = if (steps.isEmpty()) maximumReps else steps.maxOf { it.repetitions },
                ladder = steps.takeIf { it.size > 1 }.orEmpty(),
            )
        }

        override fun toString(): String =
            "Target[sets=$sets, minimumReps=$minimumReps, maximumReps=$maximumReps, seconds=$seconds, metres=$metres, effort=$effort, restSeconds=$restSeconds, referenceLoadKg=$referenceLoadKg" +
                (if (calories != null) ", calories=$calories" else "") +
                (if (ladder.isNotEmpty()) ", ladder=$ladder" else "") +
                (if (mostInSeconds != null) ", mostInSeconds=$mostInSeconds" else "") +
                (if (withinSeconds != null) ", withinSeconds=$withinSeconds" else "") +
                "]"

        companion object {
            /** A ladder of repetitions, with a load for each step when the load changes. */
            @JvmStatic
            fun ladder(
                steps: List<LadderStep>,
                effort: EffortRange? = null,
                restSeconds: Int? = null,
                referenceLoadKg: Double? = null,
            ): Target =
                Target(
                    steps.size,
                    steps.minOf { it.repetitions },
                    steps.maxOf { it.repetitions },
                    null,
                    null,
                    effort,
                    restSeconds,
                    referenceLoadKg,
                    null,
                    steps,
                )
        }
    }

    /** 0.41: how one exercise of a workout differs from "do it every time". */
    data class SlotRule(
        /** Stops after this many sets, while the rest of its block goes on. */
        val maximumSets: Int? = null,
        /** Leaving it out is never missing work. */
        val optional: Boolean = false,
        /** Exercises of one block with the same word are a choice: the athlete does one of them. */
        val oneOf: String? = null,
    ) {
        init {
            require(maximumSets == null || maximumSets in 1..100) { "Choose 1–100 sets at most." }
            require(oneOf == null || oneOf == oneOf.trim() && oneOf.length in 1..40) {
                "Name the choice in 1 to 40 characters."
            }
            require(this.maximumSets != null || optional || oneOf != null) { "An empty rule." }
        }
    }

    /** Frozen exercise definition, independently of the current catalogue or user rename. */
    data class Slot
    @JvmOverloads
    constructor(
        private val id: String?,
        private val exercise: StrengthExercise?,
        private val target: Target?,
        private val supersetGroup: String?,
        private val rule: SlotRule? = null,
    ) {
        init {
            requireId(id, "exercise slot")
            if (exercise == null) throw NullPointerException("exercise")
            if (supersetGroup != null) requireId(supersetGroup, "superset group")
            if (target != null) {
                val measurement = exercise.measurement()
                require(
                    measurement.usesReps() ==
                        (target.minimumReps() != null || target.mostInSeconds() != null) &&
                        measurement.usesDuration() == (target.seconds() != null) &&
                        measurement.usesDistance() == (target.metres() != null) &&
                        measurement.usesCalories() == (target.calories() != null)
                ) {
                    "Target does not match the frozen exercise measurement."
                }
                require(
                    target.referenceLoadKg() == null ||
                        measurement.usesLoad() &&
                            exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
                ) {
                    "This exercise does not support an external load reference."
                }
                require(
                    target.ladder().all { it.kilograms == null } ||
                        measurement.usesLoad() &&
                            exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
                ) {
                    "This exercise does not support a load for each step."
                }
                require(target.effort()?.scale() != EffortScale.RIR || measurement.usesReps()) {
                    "RIR guidance requires repetitions."
                }
            }
        }

        fun id(): String = id!!

        fun exercise(): StrengthExercise = exercise!!

        fun target(): Target? = target

        fun supersetGroup(): String? = supersetGroup

        fun rule(): SlotRule? = rule

        override fun toString(): String =
            "Slot[id=$id, exercise=$exercise, target=$target, supersetGroup=$supersetGroup" +
                (if (rule != null) ", rule=$rule" else "") +
                "]"
    }

    init {
        requireId(id, "workout")
        require(revision >= 1) { "Workout revision must be positive." }
        if (createdAt == null) throw NullPointerException("created at")
        require(title != null && title.trim { it <= ' ' }.isNotEmpty() && title.length <= 120) {
            "Workout needs a title of up to 120 characters."
        }
        slots = Immutable.copyList(slots ?: throw NullPointerException())
        validateSlots(slots!!, false)
        structure?.requireMatches(slots!!)
    }

    fun structure(): WorkoutStructure? = structure

    fun id(): String = id!!

    fun revision(): Int = revision

    fun createdAt(): Instant = createdAt!!

    fun title(): String = title!!

    fun slots(): List<Slot> = slots!!

    override fun toString(): String =
        "GymWorkoutDefinition[id=$id, revision=$revision, createdAt=$createdAt, title=$title, slots=$slots" +
            (if (structure != null) ", structure=$structure" else "") +
            "]"

    companion object {
        const val FORMAT_VERSION: Int = 1

        @JvmStatic
        fun validateSlots(slots: List<Slot>, allowEmpty: Boolean) {
            require((allowEmpty || slots.isNotEmpty()) && slots.size <= 100) {
                "A workout requires 1–100 exercise slots."
            }
            val ids = mutableSetOf<String>()
            val groupCounts = mutableMapOf<String, Int>()
            val finishedGroups = mutableSetOf<String>()
            var previous: String? = null
            for (slot in slots) {
                if (slot == null) throw NullPointerException("exercise slot")
                require(ids.add(slot.id())) { "Exercise slot IDs must be unique." }
                val group = slot.supersetGroup()
                if (group != previous) {
                    previous?.let { finishedGroups.add(it) }
                    require(group == null || group !in finishedGroups) {
                        "Superset exercises must stay together."
                    }
                }
                if (group != null) groupCounts[group] = (groupCounts[group] ?: 0) + 1
                previous = group
            }
            for (count in groupCounts.values) require(count >= 2) {
                "A superset needs at least two exercises."
            }
        }

        @JvmStatic
        fun requireId(value: String?, label: String) {
            require(value != null && value.trim { it <= ' ' }.isNotEmpty() && value.length <= 256) {
                "A stable $label ID is required."
            }
        }
    }
}
