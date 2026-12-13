package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * Effort-independent training exposure of a logged or planned workout (0.25 Part 8B, F25-07).
 *
 * Counting conventions, shared by recovery, running coordination and analytics:
 * - a **working set** is a set that is not a warm-up, not a drop-set stage and belongs to an
 *   exercise that counts towards strength analytics. A drop-set stage continues the set before it,
 *   so it adds its completed work but never an extra set (0.25 decision 3.1);
 * - **weighted sets** sum [RecoveryDemand.weight] over working sets, so three sets of a demanding
 *   compound lift count 3.0 and three sets of a light accessory count 0.75 (decision 3.3);
 * - a session is **substantial lower-body work** when its lower-body weighted sets reach
 *   [SUBSTANTIAL_LOWER]: for example six sets of squats and deadlifts, or twelve moderate sets such
 *   as lunges and hip thrusts. Light accessory work alone needs 24 sets, so it cannot trigger a
 *   running warning in practice.
 *
 * This describes what was logged or planned. It is not a measurement of fatigue and it is used only
 * when no effort was recorded; recorded effort, when present, is used instead.
 */
object TrainingExposure {
    const val SUBSTANTIAL_LOWER: Double = 6.0
    const val SUBSTANTIAL_TOTAL: Double = 10.0

    /** A planned workout's lower-body weighted sets that make a run conflict worth showing. */
    const val PLANNED_LOWER_CONFLICT: Double = 2.0

    class Summary(
        private val workingSets: Int,
        private val lowerWeightedSets: Double,
        private val totalWeightedSets: Double,
        private val effortRecorded: Boolean,
        private val demandingExercises: List<String>,
    ) {
        fun workingSets(): Int = workingSets

        fun lowerWeightedSets(): Double = lowerWeightedSets

        fun totalWeightedSets(): Double = totalWeightedSets

        /** True when the session or any working set has a perceived effort or reps in reserve. */
        fun effortRecorded(): Boolean = effortRecorded

        /** Names of the moderate- and high-demand exercises, in session order, for explanations. */
        fun demandingExercises(): List<String> = demandingExercises

        fun substantialLower(): Boolean = lowerWeightedSets >= SUBSTANTIAL_LOWER

        fun substantial(): Boolean = substantialLower() || totalWeightedSets >= SUBSTANTIAL_TOTAL

        override fun toString(): String =
            "Exposure[sets=$workingSets lower=$lowerWeightedSets total=$totalWeightedSets effort=$effortRecorded]"
    }

    /** True when [set] counts as a working set of [exerciseId] under the shared convention. */
    @JvmStatic
    fun workingSet(exerciseId: String?, set: StrengthSession.SetEntry): Boolean =
        !set.warmUp() &&
            !set.dropSet() &&
            ExerciseCatalog.countsTowardsStrengthAnalytics(exerciseId)

    /**
     * Demand of an exercise, including custom exercises: those have no reviewed classification, so
     * a lower-body custom exercise counts as moderate and any other as low. Nothing more is
     * inferred.
     */
    @JvmStatic
    fun demand(exercise: StrengthExercise): RecoveryDemand =
        TrainingClassification.find(exercise.id())
            ?.takeIf { ExerciseCatalog.recognises(exercise) }
            ?.demand()
            ?: if (exercise.region() == StrengthExercise.Region.LOWER) RecoveryDemand.MODERATE
            else RecoveryDemand.LOW

    @JvmStatic
    fun lowerBody(exercise: StrengthExercise): Boolean =
        TrainingClassification.find(exercise.id())
            ?.takeIf { ExerciseCatalog.recognises(exercise) }
            ?.lowerBody() ?: (exercise.region() == StrengthExercise.Region.LOWER)

    @JvmStatic
    fun session(session: StrengthSession): Summary {
        var working = 0
        var lower = 0.0
        var total = 0.0
        var effort = session.rpe() != null
        val names = linkedSetOf<String>()
        for (block in session.exercises()) {
            val exercise = block.exercise()
            val demand = demand(exercise)
            val isLower = lowerBody(exercise)
            for (set in block.sets()) {
                if (!workingSet(exercise.id(), set)) continue
                working++
                if (set.rpe() != null || set.repetitionsInReserve() != null) effort = true
                total += demand.weight
                if (isLower) lower += demand.weight
                if (demand >= RecoveryDemand.MODERATE) names += exercise.name()
            }
        }
        return Summary(working, lower, total, effort, names.toList())
    }

    /** Lower-body weighted sets of a planned workout, from its prescribed sets. */
    @JvmStatic
    fun plannedLower(definition: GymWorkoutDefinition): Double {
        var lower = 0.0
        for (slot in definition.slots()) {
            val sets = slot.target()?.sets() ?: continue
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(slot.exercise().id())) continue
            if (lowerBody(slot.exercise())) lower += sets * demand(slot.exercise()).weight
        }
        return lower
    }
}
