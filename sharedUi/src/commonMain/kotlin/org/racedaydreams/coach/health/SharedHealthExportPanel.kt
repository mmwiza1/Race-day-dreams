package org.racedaydreams.coach.health

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.health.HealthExportKind

/** What the panel needs from the phone. */
class HealthExportActions(
    val state: HealthExportState,
    /** Asks the system for write access to these, then remembers the choice. */
    val choose: (Set<HealthExportKind>) -> Unit,
    val removeAll: () -> Unit,
)

/** Off until chosen, and separate from what the app may read. */
@Composable
fun HealthExportPanel(provider: String, actions: HealthExportActions) {
    val state = actions.state
    if (!state.available) return
    var choosing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val refused = state.chosen - state.allowed
    ExpressiveSection("Add workouts to $provider", Glyph.PLUS, ChartHue.BLUE) {
        Text(
            when {
                state.busy -> "Updating $provider…"
                state.chosen.isEmpty() -> "Off. Nothing is being added."
                else ->
                    "On for ${state.chosen.joinToString { it.label.lowercase() }}. ${state.added} added."
            },
            Modifier.testTag("health-export-status").semantics {
                liveRegion = LiveRegionMode.Polite
            },
        )
        if (refused.isNotEmpty())
            Text(
                "$provider has not allowed ${refused.joinToString { it.label.lowercase() }}, so these are not added."
            )
        state.problem?.let { Text(it) }
        if (choosing)
            Choices(state) {
                choosing = false
                actions.choose(it)
            }
        else
            OutlinedButton(
                { choosing = true },
                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("health-export-choose"),
                enabled = !state.busy,
            ) {
                Text("Choose workouts to add")
            }
        if (state.added > 0)
            TextButton(
                { confirming = true },
                Modifier.heightIn(min = 48.dp),
                enabled = !state.busy,
            ) {
                Text("Remove what this app added")
            }
        WhyDetails(
            "Only workouts you finish after turning this on are added: the type, start and end, and a run's distance. Heart rate, calories and routes are never added. " +
                "If you correct or delete a workout here, its copy in $provider is corrected or deleted too. Imported runs are never added back, and this app never changes what other apps saved. " +
                "If a watch also records the same strength or climbing session, $provider will show both, unless you imported it here first and said it is the same workout.",
            "How this works",
        )
    }
    if (confirming)
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Remove from $provider?") },
            text = {
                Text(
                    "This removes the ${state.added} ${if (state.added == 1) "workout" else "workouts"} this app added and turns adding off. Your workouts stay in Race Day Dreams."
                )
            },
            confirmButton = {
                TextButton({
                    confirming = false
                    actions.removeAll()
                }) {
                    Text("Remove")
                }
            },
            dismissButton = { TextButton({ confirming = false }) { Text("Cancel") } },
        )
}

@Composable
private fun Choices(state: HealthExportState, confirm: (Set<HealthExportKind>) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(state.chosen.map { it.name }) }
    for (kind in HealthExportKind.entries) {
        val on = kind.name in chosen
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = Role.Checkbox) {
                chosen = if (it) chosen + kind.name else chosen - kind.name
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(on, null)
            Text(kind.label, Modifier.weight(1f))
        }
    }
    Button(
        { confirm(chosen.map(HealthExportKind::valueOf).toSet()) },
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("health-export-continue"),
    ) {
        Text("Save choice")
    }
}
