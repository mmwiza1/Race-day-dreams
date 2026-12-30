package org.racedaydreams.coach

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.race.AfterRace
import org.racedaydreams.domain.time.LocalDate

/** Home, after the last race: recovery now, and one way to the choices. */
@Composable
internal fun AfterRaceCard(
    after: AfterRace,
    friendlyDate: (LocalDate) -> String,
    choose: () -> Unit,
) =
    Panel(Modifier.testTag("after-race")) {
        Text(
            "What comes next?",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        AfterRaceWords(after, friendlyDate)
        OutlinedButton(onClick = choose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Choose what comes next")
        }
    }

/** The same words on the card and, without a programme, in the day's own tile. */
@Composable
internal fun AfterRaceWords(after: AfterRace, friendlyDate: (LocalDate) -> String) {
    after.easyUntil?.let {
        Text("Recover first: rest, or easy running only, until ${friendlyDate(it)}.")
    }
    Text("No race is ahead. Nothing new is planned until you choose it.")
}

/** The choices, above the goal form they fill in. Nothing is saved before its last step. */
@Composable
internal fun AfterRaceChoices(after: AfterRace, choose: (AfterRace.Choice) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val choice = AfterRace.Choice.entries.firstOrNull { it.name == chosen }
    if (choice == null)
        ActionGroup("After ${after.race.title}") {
            AfterRace.Choice.entries.forEach {
                ActionRow(it.label, it.detail, tag = "after-race-${it.name}") {
                    if (it != AfterRace.Choice.RECOVER) chosen = it.name
                    choose(it)
                }
            }
        }
    else
    // Without this the page looked unchanged: the answer it filled in is further down.
    SemanticCard(Tile.Insight) {
            Text(
                "Your choice: ${choice.label}",
                Modifier.testTag("after-race-chosen").semantics {
                    liveRegion = LiveRegionMode.Polite
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Text("Check the answers in these steps. Nothing changes until you save the last one.")
            TextButton({ chosen = null }, Modifier.heightIn(min = 48.dp)) { Text("Choose again") }
        }
}
