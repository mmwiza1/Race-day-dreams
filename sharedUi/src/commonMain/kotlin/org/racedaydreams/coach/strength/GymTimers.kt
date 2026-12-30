package org.racedaydreams.coach.strength

import org.racedaydreams.domain.strength.GymRestTimer
import org.racedaydreams.domain.strength.GymWorkoutDefinition

/** 0.41: what the one workout timer means for the exercise it belongs to. */
internal object GymTimers {
    /** The time an exercise asks for, which can be counted down. */
    fun planned(slot: GymWorkoutDefinition.Slot): Int? =
        slot.target()?.let {
            it.seconds()?.toInt() ?: it.mostInSeconds() ?: it.withinSeconds()
        }?.takeIf { it in 1..GymRestTimer.LONGEST_SECONDS }

    /** Whole seconds measured so far, once stopped or finished; null while it runs or without any. */
    fun recorded(timer: GymRestTimer): Int? =
        (timer.elapsedMillis() / 1000)
            .toInt()
            .takeIf {
                it > 0 &&
                    (timer.purpose() == GymRestTimer.Purpose.EXERCISE ||
                        timer.purpose() == GymRestTimer.Purpose.STOPWATCH) &&
                    (timer.phase() == GymRestTimer.Phase.PAUSED ||
                        timer.phase() == GymRestTimer.Phase.COMPLETE)
            }
}
