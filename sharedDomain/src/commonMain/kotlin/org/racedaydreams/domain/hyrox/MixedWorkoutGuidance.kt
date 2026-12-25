package org.racedaydreams.domain.hyrox

import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*

/**
 * 0.35: what helps right now in a workout of runs and stations (19A §7). It never turns a fresh
 * personal best into a pace after a station: how much a station slows someone is different for
 * everybody, so effort leads, and the only pace shown is the athlete's own from this workout.
 */
object MixedWorkoutGuidance {
    /** Stations that load the legs heavily, so the next run feels different. */
    private val legs =
        setOf(
            HyroxStation.SLED_PUSH,
            HyroxStation.SLED_PULL,
            HyroxStation.BURPEE_BROAD_JUMP,
            HyroxStation.SANDBAG_LUNGE,
            HyroxStation.WALL_BALL,
        )

    fun forStep(
        step: BlockParts.Step,
        slots: List<GymWorkoutDefinition.Slot>,
        progress: BlockProgress,
        sets: List<GymExecutionSet>,
    ): String? {
        val slot = slots.firstOrNull { it.id() == step.slotId } ?: return null
        if (!BlockParts.isRun(slot))
            return HyroxStation.entries
                .firstOrNull { it.exerciseId == slot.exercise().id() }
                ?.let { HyroxStationCoaching.of(it).technique.first() }
        val before =
            progress.segments
                .lastOrNull {
                    // The part being done now is not the one before it.
                    it.kind == BlockPart.Kind.WORK &&
                        it.endMillis != null &&
                        it.outcome != BlockPart.Outcome.SKIPPED
                }
                ?.let { part -> slots.firstOrNull { it.id() == part.slotId } }
        val advice =
            when {
                before == null -> "Start easier than you feel able to, and hold that effort."
                BlockParts.isRun(before) -> "Hold the same effort as the run before."
                HyroxStation.entries.any {
                    it.exerciseId == before.exercise().id() && it in legs
                } ->
                    "Your legs may feel heavy after the ${before.exercise().name().lowercase()}. Take short steps until your breathing settles, then find an even effort. Slower than a fresh run is expected."
                else ->
                    "Let your breathing settle first, then find an even effort. Slower than a fresh run is expected."
            }
        return listOfNotNull(advice, pace(progress, sets)?.let { "Your last run here: $it." })
            .joinToString(" ")
    }

    /** The pace of the latest run of this block, when both its distance and time are recorded. */
    private fun pace(progress: BlockProgress, sets: List<GymExecutionSet>): String? {
        val last =
            progress.segments
                .mapNotNull { part -> sets.firstOrNull { it.actual().id() == part.setId } }
                .lastOrNull { RunSegment.matches(it.exercise().id()) } ?: return null
        val metres = last.actual().distanceMetres() ?: last.actual().measures()?.metres
        val seconds = last.actual().durationSeconds() ?: last.actual().measures()?.seconds
        return paceText(metres, seconds)
    }

    /** "5:20 per km", or null when either part is unknown. */
    fun paceText(metres: Double?, seconds: Long?): String? =
        if (metres == null || seconds == null || metres < 50) null
        else "${WorkoutBlockText.clock((seconds * 1000 / (metres / 1000)).toLong())} per km"
}
