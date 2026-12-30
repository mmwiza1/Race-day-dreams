@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.GymRestTimer
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.storage.BlockCues

/** Existing production controls. Permissions and alert delivery stay with the platform caller. */
@Composable
fun GymRestControls(
    prefs: GymRestTimer.Preferences,
    timer: GymRestTimer?,
    prescribedRestSeconds: Int?,
    enabled: Boolean,
    notificationExplanation: String,
    onAction: (String) -> Unit,
    onPreferencesChange: (GymRestTimer.Preferences) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    showVibrationPreference: Boolean = true,
    /** 0.41: the exercise being done; null hides its timer. */
    slot: GymWorkoutDefinition.Slot? = null,
    /** 0.41: puts the measured time in the form. */
    onUseTime: () -> Unit = {},
    /** 0.41: the signals on screen, shared with the timed blocks. */
    cues: BlockCues? = null,
    onCuesChange: (BlockCues) -> Unit = {},
) {
    var details by rememberSaveable { mutableStateOf(false) }
    // A compact neutral strip between sets: the countdown leads while resting, and the timer
    // never competes with the set table or the workout's finish action.
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colours.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Card),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        ) {
            val seconds = GymRestTimer.suggestedSeconds(prescribedRestSeconds, prefs)
            val idle =
                timer == null ||
                    timer.phase() in listOf(GymRestTimer.Phase.COMPLETE, GymRestTimer.Phase.SKIPPED)
            Row(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (idle) "Optional rest timer" else timerTitle(timer!!.purpose()),
                        style = MaterialTheme.typography.labelLarge,
                        color = colours.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (timer != null && !idle)
                        Text(
                            if (timer.phase() == GymRestTimer.Phase.INTERRUPTED) "Interrupted"
                            else if (timer.purpose() == GymRestTimer.Purpose.STOPWATCH)
                                restDuration(timer.elapsedMillis() / 1000)
                            else restDuration(timer.secondsRemaining()),
                            color =
                                timerColour(
                                    timer.secondsRemaining().takeIf {
                                        timer.phase() == GymRestTimer.Phase.RUNNING &&
                                            timer.purpose() != GymRestTimer.Purpose.STOPWATCH
                                    },
                                    cues ?: BlockCues(colour = false),
                                ),
                            style =
                                MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                        )
                    else if (prefs.suggestAfterSet())
                        Text(
                            if (seconds > 0)
                                "Suggested ${restDuration(seconds.toLong())} before your next set"
                            else "No timed rest. Continue when ready.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                }
                if (idle)
                    FilledTonalButton(
                        onClick = { onAction("start") },
                        enabled = enabled,
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Start rest timer")
                    }
            }
            val purpose = timer?.purpose() ?: GymRestTimer.Purpose.REST
            val word = if (purpose == GymRestTimer.Purpose.REST) "rest" else "timer"
            if (slot != null && (idle || purpose == GymRestTimer.Purpose.REST))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GymTimers.planned(slot)?.let { planned ->
                        OutlinedButton(onClick = { onAction("time") }, enabled = enabled) {
                            Text("Time ${restDuration(planned.toLong())}")
                        }
                    }
                    OutlinedButton(onClick = { onAction("stopwatch") }, enabled = enabled) {
                        Text("Stopwatch")
                    }
                }
            if (timer != null) {
                if (timer.phase() != GymRestTimer.Phase.RUNNING)
                    Text(
                        when (timer.phase()) {
                            GymRestTimer.Phase.RUNNING -> ""
                            GymRestTimer.Phase.PAUSED -> "Paused"
                            GymRestTimer.Phase.COMPLETE ->
                                when (purpose) {
                                    GymRestTimer.Purpose.REST ->
                                        "Rest complete — continue when ready"
                                    GymRestTimer.Purpose.SETUP ->
                                        "Set-up time is over. Start when you are ready."
                                    GymRestTimer.Purpose.EXERCISE -> "Time is up"
                                    GymRestTimer.Purpose.STOPWATCH ->
                                        "Stopped at 60 minutes, the longest it runs"
                                    else -> "Go"
                                }
                            GymRestTimer.Phase.SKIPPED ->
                                if (purpose == GymRestTimer.Purpose.REST) "Rest skipped"
                                else "Timer ended"
                            GymRestTimer.Phase.INTERRUPTED ->
                                "Reset it or resume the remaining time."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colours.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                GymTimers.recorded(timer)
                    ?.takeIf { slot != null && slot.id() == timer.slotId() }
                    ?.let { measured ->
                        FilledTonalButton(onClick = onUseTime, enabled = enabled) {
                            Text("Use ${restDuration(measured.toLong())} for this set")
                        }
                    }
                if (purpose == GymRestTimer.Purpose.REST || !idle)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (timer.phase() == GymRestTimer.Phase.RUNNING)
                            OutlinedButton(onClick = { onAction("pause") }, enabled = enabled) {
                                Text(
                                    if (purpose == GymRestTimer.Purpose.STOPWATCH) "Stop"
                                    else "Pause $word"
                                )
                            }
                        if (
                            timer.phase() in
                                listOf(GymRestTimer.Phase.PAUSED, GymRestTimer.Phase.INTERRUPTED)
                        )
                            OutlinedButton(onClick = { onAction("resume") }, enabled = enabled) {
                                Text("Resume $word")
                            }
                        OutlinedButton(onClick = { onAction("reset") }, enabled = enabled) {
                            Text("Reset $word")
                        }
                        if (purpose != GymRestTimer.Purpose.STOPWATCH) {
                            OutlinedButton(onClick = { onAction("+30") }, enabled = enabled) {
                                Text("Add 30 seconds")
                            }
                            OutlinedButton(onClick = { onAction("-30") }, enabled = enabled) {
                                Text("Remove 30 seconds")
                            }
                        }
                        if (purpose.ready())
                            TextButton(onClick = { onAction("ready-over") }, enabled = enabled) {
                                Text("Start now")
                            }
                        TextButton(onClick = { onAction("skip") }, enabled = enabled) {
                            Text(
                                if (purpose == GymRestTimer.Purpose.REST) "Skip rest"
                                else "End timer"
                            )
                        }
                    }
            }
            TextButton(
                onClick = { details = !details },
                modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        stateDescription = if (details) "Expanded" else "Collapsed"
                    },
            ) {
                Text(if (details) "Timer settings ▴" else "Timer settings ▾")
            }
            if (details) {
                Text("Default rest when the workout sets none")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 60, 90, 120, 180, 300).forEach { value ->
                        CoachFilterChip(
                            selected = prefs.defaultSeconds() == value,
                            enabled = enabled,
                            onClick = { onPreferencesChange(prefs.copy(defaultSeconds = value)) },
                            label = { Text(restDuration(value.toLong())) },
                        )
                    }
                }
                RestToggle("Use my rest instead of the workout's", prefs.ownRest(), enabled) {
                    onPreferencesChange(prefs.copy(ownRest = it))
                }
                RestToggle("Start rest when I save a set", prefs.startsItself(), enabled) {
                    onPreferencesChange(prefs.copy(startsItself = it))
                }
                Text("Get ready before a timed exercise")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 5, 10, 20).forEach { value ->
                        CoachFilterChip(
                            selected = prefs.readySeconds() == value,
                            enabled = enabled,
                            onClick = { onPreferencesChange(prefs.copy(readySeconds = value)) },
                            label = {
                                Text(if (value == 0) "None" else restDuration(value.toLong()))
                            },
                        )
                    }
                }
                if (cues != null) {
                    TimerCueChoices(cues, enabled, onCuesChange)
                }
                RestToggle("Show rest suggestions", prefs.suggestAfterSet(), enabled) {
                    onPreferencesChange(prefs.copy(suggestAfterSet = it))
                }
                RestToggle("Optional completion notifications", prefs.notifications(), enabled) {
                    value ->
                    onNotificationsChange(value)
                }
                if (showVibrationPreference) {
                    RestToggle(
                        "Vibrate at rest completion",
                        prefs.vibration(),
                        enabled && prefs.notifications(),
                    ) {
                        onPreferencesChange(prefs.copy(vibration = it))
                    }
                }
                RestToggle(
                    "Play a completion sound",
                    prefs.audio(),
                    enabled && prefs.notifications(),
                ) {
                    onPreferencesChange(prefs.copy(audio = it))
                }
                Text(notificationExplanation)
            }
        }
    }
}

@Composable
private fun RestToggle(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    change: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Checkbox(
            checked = checked,
            onCheckedChange = change,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = label },
        )
        Text(label, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
    }
}

private fun restDuration(seconds: Long): String =
    when {
        seconds == 0L -> "0 seconds"
        seconds < 60 -> "$seconds seconds"
        seconds % 60 == 0L -> "${seconds / 60} ${if (seconds == 60L) "minute" else "minutes"}"
        else -> "${seconds / 60} min ${seconds % 60} sec"
    }

private fun timerTitle(purpose: GymRestTimer.Purpose): String =
    when (purpose) {
        GymRestTimer.Purpose.REST -> "Rest · time left"
        GymRestTimer.Purpose.READY,
        GymRestTimer.Purpose.READY_STOPWATCH -> "Get ready"
        GymRestTimer.Purpose.SETUP -> "Set up · time left"
        GymRestTimer.Purpose.EXERCISE -> "Exercise · time left"
        GymRestTimer.Purpose.STOPWATCH -> "Stopwatch"
    }

/** What a finished timer says in a notification: its title and one line. */
fun gymTimerAlert(purpose: GymRestTimer.Purpose): Pair<String, String> =
    when (purpose) {
        GymRestTimer.Purpose.REST ->
            "Rest time complete" to
                "Continue when you are ready. Rest is guidance, not a requirement."
        GymRestTimer.Purpose.READY,
        GymRestTimer.Purpose.READY_STOPWATCH -> "Go" to "Your exercise time is running."
        GymRestTimer.Purpose.SETUP ->
            "Set-up time is over" to "Start the next block when you are ready."
        else -> "Time is up" to "Record what you did when you are ready."
    }
