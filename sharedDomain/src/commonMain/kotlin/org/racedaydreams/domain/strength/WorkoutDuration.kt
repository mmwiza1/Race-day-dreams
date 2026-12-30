package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * 0.28 PA26-001: the one estimator for how long a strength workout is likely to take.
 *
 * It reuses [ProgrammeTime] (work, rest, ramp-up sets and transitions per exercise) and replaces
 * the time [ProgrammeTime] reserves for the general warm-up and ramp-ups with the preparation plan
 * the person actually chose, so preparation is never counted twice. It is an estimate, never a
 * guaranteed finishing time; surfaces say "about" and keep it separate from the requested length
 * and from the actual recorded duration.
 */
object WorkoutDuration {
    /** Estimated seconds for [slots], with [preparationSeconds] when a preparation plan applies. */
    @JvmStatic
    @JvmOverloads
    fun estimatedSeconds(
        slots: List<GymWorkoutDefinition.Slot>,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int {
        val work = slots.sumOf(::slotSeconds)
        val minutes = warmUpLength(work, requestedMinutes)
        val generalWarmUp = ProgrammeTime.warmUpSeconds(minutes)
        if (preparationSeconds == null) return generalWarmUp + work
        val reservedRampUps =
            org.racedaydreams.domain.preparation.StrengthPreparation.reservedSeconds(
                slots,
                minutes,
            ) - generalWarmUp
        return maxOf(0, work - reservedRampUps) + preparationSeconds
    }

    /** The estimate as it was saved before 0.41: always with the warm-up of [length]. */
    internal fun minutesWithWarmUpOf(slots: List<GymWorkoutDefinition.Slot>, length: Int): Int =
        maxOf(1, (slots.sumOf(::slotSeconds) + ProgrammeTime.warmUpSeconds(length) + 30) / 60)

    /**
     * 0.41: the session length whose warm-up belongs to [work]. Ten minutes of content have a short
     * warm-up even when more time was asked for, so every screen names one time.
     */
    internal fun warmUpLength(work: Int, requested: Int?): Int {
        val natural = lengthOf(work)
        return if (requested == null || natural <= ProgrammeTime.SHORTEST)
            minOf(natural, requested ?: natural)
        else requested
    }

    /**
     * The length [work] was planned for, when a saved workout does not say. A short session has a
     * short warm-up, so a 20-minute workout is not shown as 22 (0.40).
     */
    private fun lengthOf(work: Int): Int =
        when {
            work + ProgrammeTime.warmUpSeconds(10) <= 10 * 60 -> 10
            work + ProgrammeTime.warmUpSeconds(20) <= 20 * 60 -> 20
            work + ProgrammeTime.warmUpSeconds(45) <= 60 * 60 -> 45
            else -> 75
        }

    /** Estimated whole minutes, rounded to the nearest minute and never below one. */
    @JvmStatic
    @JvmOverloads
    fun estimatedMinutes(
        slots: List<GymWorkoutDefinition.Slot>,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int = maxOf(1, (estimatedSeconds(slots, requestedMinutes, preparationSeconds) + 30) / 60)

    /** 0.34: the estimate for a workout, by its blocks when it has them. */
    @JvmStatic
    @JvmOverloads
    fun estimatedSeconds(
        definition: GymWorkoutDefinition,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int =
        definition.structure()?.let {
            structuredSeconds(definition.slots(), it, preparationSeconds)
        } ?: estimatedSeconds(definition.slots(), requestedMinutes, preparationSeconds)

    @JvmStatic
    @JvmOverloads
    fun estimatedMinutes(
        definition: GymWorkoutDefinition,
        requestedMinutes: Int? = null,
        preparationSeconds: Int? = null,
    ): Int =
        maxOf(1, (estimatedSeconds(definition, requestedMinutes, preparationSeconds) + 30) / 60)

    /**
     * Preparation, every block once, the set-up time between blocks, and cooldown. A block that
     * runs to a clock takes exactly that long, whatever its exercises are.
     */
    internal fun structuredSeconds(
        slots: List<GymWorkoutDefinition.Slot>,
        structure: WorkoutStructure,
        preparationSeconds: Int? = null,
    ): Int {
        val byId = slots.associateBy { it.id() }
        return (preparationSeconds ?: structure.preparationSeconds) +
            structure.cooldownSeconds +
            structure.blocks.withIndex().sumOf { (index, block) ->
                blockSeconds(block, block.slotIds.mapNotNull(byId::get)) +
                    if (index < structure.blocks.lastIndex) block.transitionSeconds else 0
            }
    }

    /** How long [block] is likely to take, without the set-up time after it. */
    @JvmStatic
    fun blockSeconds(block: WorkoutBlock, stations: List<GymWorkoutDefinition.Slot>): Int {
        block.fixedSeconds()?.let {
            return it
        }
        if (stations.isEmpty()) return block.seconds ?: 0
        if (block.kind == WorkoutBlock.Kind.SETS) return stations.sumOf(::slotSeconds)
        val round =
            stations.sumOf(::effortSeconds) +
                (stations.size - 1) * (block.stationRestSeconds ?: STATION_CHANGE)
        val rounds = block.rounds!!
        val total = rounds * round + (rounds - 1) * (block.restSeconds ?: 0)
        return if (block.kind == WorkoutBlock.Kind.FOR_TIME && block.seconds != null)
            minOf(total, block.seconds)
        else total
    }

    /** One continuous effort inside a circuit: no ramp-up sets and no separate set-up. */
    private fun effortSeconds(slot: GymWorkoutDefinition.Slot): Int {
        val target = slot.target()
        val sides =
            if (
                ExerciseConventions.count(slot.exercise().id()) ==
                    ExerciseConventions.Count.EACH_SIDE
            )
                2
            else 1
        val metres = target?.metres()
        return sides *
            when {
                target?.seconds() != null -> target.seconds()!!.toInt()
                target?.mostInSeconds() != null -> target.mostInSeconds()!!
                target?.calories() != null -> target.calories()!! * 6
                metres != null -> maxOf(10, (metres * secondsPerMetre(slot)).toInt())
                target?.minimumReps() != null ->
                    (target.minimumReps()!! + target.maximumReps()!!) *
                        (if (slot.exercise().id() in quick) 3 else 6) / 4
                else -> 30
            }
    }

    /** Light, continuous movements take about a second and a half a repetition, not three. */
    private val quick =
        setOf(
            "jumping-jack",
            "step-jack",
            "high-knees",
            "mountain-climber",
            "standing-cross-knee-drive",
            "kettlebell-swing",
        )

    /** Machines cover a metre in about 0.3 seconds; carries, sleds and lunges in about one. */
    private fun secondsPerMetre(slot: GymWorkoutDefinition.Slot): Double =
        when (slot.exercise().id()) {
            // 0.35: usual race-floor speeds, on the slow side.
            org.racedaydreams.domain.hyrox.RunSegment.ID -> 0.36
            "sled-push",
            "sled-rope-pull" -> 2.5
            "burpee-broad-jump" -> 4.0
            "sandbag-walking-lunge" -> 3.0
            else -> if (ExerciseMeasurements.isMachine(slot.exercise().id())) 0.3 else 1.0
        }

    private const val STATION_CHANGE = 10

    private fun slotSeconds(slot: GymWorkoutDefinition.Slot): Int {
        val target = slot.target()
        val measurement = slot.exercise().measurement()
        val minReps = target?.minimumReps() ?: if (measurement.usesReps()) 8 else 0
        val maxReps = maxOf(minReps, target?.maximumReps() ?: minReps)
        val seconds =
            target?.seconds()?.toInt()
                ?: target?.mostInSeconds()
                ?: target?.calories()?.let { it * 6 }
                ?: if (target?.minimumReps() == null && measurement.usesDuration()) 30 else null
        val metres =
            if (target?.calories() != null) null
            else
                target?.metres()
                    ?: if (target?.minimumReps() == null && measurement.usesDistance()) 30.0
                    else null
        return ProgrammeTime.exerciseSeconds(
            slot.exercise().id(),
            maxOf(1, target?.sets() ?: 3),
            minReps,
            maxReps,
            seconds,
            metres,
            target?.restSeconds() ?: 90,
        )
    }
}
