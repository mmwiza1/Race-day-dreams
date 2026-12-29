package org.racedaydreams.coach

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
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
        after.easyUntil?.let {
            Text("Recover first: rest, or easy running only, until ${friendlyDate(it)}.")
        }
        Text("No race is ahead. Nothing new is planned until you choose it.")
        OutlinedButton(onClick = choose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Choose what comes next")
        }
    }

/** The choices, above the goal form they fill in. Nothing is saved before its last step. */
@Composable
internal fun AfterRaceChoices(after: AfterRace, choose: (AfterRace.Choice) -> Unit) =
    ActionGroup("After ${after.race.title}") {
        AfterRace.Choice.entries.forEach {
            ActionRow(it.label, it.detail, tag = "after-race-${it.name}") { choose(it) }
        }
    }
