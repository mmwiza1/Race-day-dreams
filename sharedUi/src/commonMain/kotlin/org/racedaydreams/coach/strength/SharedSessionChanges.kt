package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.application.StrengthCoordinator
import org.racedaydreams.coach.application.StrengthCoordinator.SessionChange
import org.racedaydreams.domain.strength.RunConflicts
import org.racedaydreams.domain.strength.StrengthProgramme
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.36: moving, shortening or skipping one planned session. Shown only while the session is ahead;
 * recorded and past sessions stay as they were.
 */
@Composable
fun SharedSessionChanges(
    state: CoachUiState,
    strength: StrengthCoordinator,
    workout: StrengthProgramme.Workout,
    today: LocalDate,
    formatDate: (LocalDate) -> String,
    parseDate: (String) -> LocalDate,
    dateInput: @Composable (String, String, (String) -> Unit) -> Unit,
    /** Logs the session by hand and links it to this one. */
    log: (LocalDate) -> Unit,
    /** The session has left the programme, so there is nothing more to show here. */
    skipped: () -> Unit,
) {
    val programme = state.gymProgramme ?: return
    if (workout.id() in programmeLinks(state)) return
    if (workout.date().toEpochDay() <= today.toEpochDay())
        TextButton(onClick = { log(workout.date()) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Log this workout by hand")
        }
    if (workout.date().toEpochDay() < today.toEpochDay()) return
    var moving by rememberSaveable(workout.id()) { mutableStateOf(false) }
    var date by rememberSaveable(workout.id()) { mutableStateOf(workout.date().toString()) }
    var confirm by remember { mutableStateOf<SessionChange?>(null) }
    var refused by remember { mutableStateOf<String?>(null) }
    val slots = workout.definition().slots()
    val fewer =
        workout.definition().structure() == null && slots.any { (it.target()?.sets() ?: 1) > 1 }

    ActionGroup("Change this session") {
        ActionRow("Move to another day", "Only this session moves") { moving = !moving }
        if (fewer)
            ActionRow("Do fewer sets", "One set fewer of each exercise") {
                confirm = SessionChange.FewerSets
            }
        ActionRow("Skip this session", "Nothing is added later to make up for it") {
            confirm = SessionChange.Skip
        }
    }
    if (moving) {
        dateInput("Move to", date) { date = it }
        val to = runCatching { parseDate(date) }.getOrNull()
        val taken =
            to != null && programme.workouts().any { it.id() != workout.id() && it.date() == to }
        if (to != null && !taken)
            RunConflicts.moveNote(slots, to, state.plannedWorkouts)?.let { Text(it) }
        if (taken) Text("Another strength session is already planned that day.")
        CoachButton("Move this session") {
            refused = null
            if (!state.busy)
                when (to) {
                    null -> refused = "Choose a date."
                    workout.date() -> refused = "Choose a different date."
                    else ->
                        strength.changeSession(
                            workout.id(),
                            SessionChange.Move(to),
                            onSuccess = { moving = false },
                            onFailure = { refused = it },
                        )
                }
        }
    }
    refused?.let {
        Text(
            it,
            Modifier.testTag("session-change-refused").semantics {
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
    confirm?.let { change ->
        val skip = change == SessionChange.Skip
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (skip) "Skip this session?" else "Do fewer sets?") },
            text = {
                Text(
                    if (skip)
                        "${workout.definition().title()} on ${formatDate(workout.date())} leaves your programme. The other sessions stay as they are, and the earlier version is kept."
                    else
                        "Every exercise in this session has one set fewer, but always at least one. The other sessions stay as they are."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = null
                        refused = null
                        strength.changeSession(
                            workout.id(),
                            change,
                            onSuccess = { if (skip) skipped() },
                            onFailure = { refused = it },
                        )
                    }
                ) {
                    Text(if (skip) "Skip session" else "Use fewer sets")
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Keep as planned") } },
        )
    }
}
