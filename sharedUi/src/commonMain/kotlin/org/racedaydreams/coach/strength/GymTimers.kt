package org.racedaydreams.coach.strength

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import org.racedaydreams.domain.strength.BlockClock
import org.racedaydreams.domain.strength.GymExecution
import org.racedaydreams.domain.strength.GymRestTimer
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.storage.BlockCues

/** 0.41: what the one workout timer means for the exercise it belongs to. */
internal object GymTimers {
    /** The time an exercise asks for, which can be counted down. */
    fun planned(slot: GymWorkoutDefinition.Slot): Int? =
        slot
            .target()
            ?.let { it.seconds()?.toInt() ?: it.mostInSeconds() ?: it.withinSeconds() }
            ?.takeIf { it in 1..GymRestTimer.LONGEST_SECONDS }

    /** Set-up time planned between the block just ended and the one that waits; null for none. */
    fun setUpSeconds(execution: GymExecution): Int? {
        val plan = execution.prescription()?.structure() ?: return null
        if (execution.openBlock() != null) return null
        val next = plan.blocks.indexOfFirst { b -> execution.blocks().none { it.blockId == b.id } }
        return plan.blocks.getOrNull(next - 1)?.transitionSeconds?.takeIf { it > 0 }
    }

    /**
     * Whole seconds measured so far, once stopped or finished; null while it runs or without any.
     */
    fun recorded(timer: GymRestTimer): Int? =
        (timer.elapsedMillis() / 1000).toInt().takeIf {
            it > 0 &&
                (timer.purpose() == GymRestTimer.Purpose.EXERCISE ||
                    timer.purpose() == GymRestTimer.Purpose.STOPWATCH) &&
                (timer.phase() == GymRestTimer.Phase.PAUSED ||
                    timer.phase() == GymRestTimer.Phase.COMPLETE)
        }
}

/** 0.41: one planned signal of a timed block, for a phone that is locked. */
data class GymBlockAlert(
    /** The workout and block, and which change of it. */
    val id: String,
    val inMillis: Long,
    val title: String,
    val text: String,
    /** The last one: the block's time is over. */
    val end: Boolean,
)

internal object GymBlockAlerts {
    /** What can still be planned for the open block; none while paused, recovered or untimed. */
    fun of(execution: GymExecution?): List<GymBlockAlert> {
        if (execution == null || execution.status() != GymExecution.Status.ACTIVE)
            return emptyList()
        val open = execution.openBlock() ?: return emptyList()
        val block = execution.prescription()?.structure()?.block(open.blockId) ?: return emptyList()
        val names = execution.slots().associate { it.id() to it.exercise().name() }
        return BlockClock.changes(
                block,
                open.elapsedMillis(execution.activeMillis()),
                open.adjustmentSeconds,
                execution.slots(),
            )
            .mapIndexed { index, (wait, clock) ->
                val what = clock.choices.mapNotNull(names::get).joinToString(" or ")
                val end = clock.phase == BlockClock.Phase.TIME_UP
                GymBlockAlert(
                    "${execution.id()}/${block.id}/$index",
                    wait,
                    when {
                        end -> "Time is up"
                        clock.phase == BlockClock.Phase.REST -> "Easy"
                        what.isEmpty() -> "Interval ${clock.interval!! + 1}"
                        else -> what
                    },
                    if (end) "${block.title}. Record what you did when you are ready."
                    else "${block.title}, interval ${clock.interval!! + 1}",
                    end,
                )
            }
    }
}

/** Gives [onCue] at a change, and in the last three seconds when that is chosen. */
@Composable
internal fun TimerCues(
    /** What is being timed now; a new value is a change. */
    stage: Any?,
    /** Whole seconds left when something counts down. */
    left: Long?,
    cues: BlockCues,
    enabled: Boolean,
    onCue: ((BlockCues, Boolean) -> Unit)?,
    /** Whether going from one stage to the next deserves a signal. */
    signals: (Any?, Any?) -> Boolean = { before, after -> before != after },
) {
    var signalled by remember { mutableStateOf(stage) }
    LaunchedEffect(stage) {
        val before = signalled
        signalled = stage
        if (enabled && cues.any && signals(before, stage)) onCue?.invoke(cues, false)
    }
    val closing = left?.takeIf { it in 1..3 }
    LaunchedEffect(stage, closing) {
        if (closing != null && enabled && cues.any && cues.countdown) onCue?.invoke(cues, true)
    }
}

/** The clock's colour: it stands out in the last three seconds, when that is chosen. */
@Composable
internal fun timerColour(left: Long?, cues: BlockCues): Color =
    if (cues.colour && left != null && left in 0..3) MaterialTheme.colorScheme.error
    else LocalContentColor.current

/** One set of choices for every workout timer. */
@Composable
internal fun TimerCueChoices(cues: BlockCues, enabled: Boolean, change: (BlockCues) -> Unit) {
    BlockCheck("Sound when a timer changes", cues.sound, enabled) { change(cues.copy(sound = it)) }
    BlockCheck("Vibrate when a timer changes", cues.vibration, enabled) {
        change(cues.copy(vibration = it))
    }
    BlockCheck("Also count down the last three seconds", cues.countdown, enabled && cues.any) {
        change(cues.copy(countdown = it))
    }
    BlockCheck("Colour the last three seconds", cues.colour, enabled) {
        change(cues.copy(colour = it))
    }
    Text(
        "These work while the workout is on the screen.",
        style = MaterialTheme.typography.bodySmall,
    )
}
