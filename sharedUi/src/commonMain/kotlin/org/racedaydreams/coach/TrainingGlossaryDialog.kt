package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.presentation.TrainingGlossary
import org.racedaydreams.domain.presentation.TrainingGlossary.Term

/** A quiet link to what the words nearby mean. */
@Composable
internal fun GlossaryLink(terms: List<Term>, label: String = "What do these words mean?") {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({ open = true }, Modifier.heightIn(min = 48.dp).testTag("glossary-link")) {
        Text(label)
    }
    if (open) TrainingGlossaryDialog(terms) { open = false }
}

/** The Settings row that opens every term. */
@Composable
fun GlossarySettingsRow() {
    var open by rememberSaveable { mutableStateOf(false) }
    ActionGroup(null) {
        ActionRow(
            "Training words",
            "What tempo, RIR, taper, flash and others mean",
            tag = "settings-glossary",
        ) {
            open = true
        }
    }
    if (open) TrainingGlossaryDialog(emptyList()) { open = false }
}

/** The given terms, with all the others a tap away; every term when none are given. */
@Composable
internal fun TrainingGlossaryDialog(terms: List<Term>, dismiss: () -> Unit) {
    var all by rememberSaveable { mutableStateOf(terms.isEmpty()) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Training words") },
        text = {
            // A new list starts at its top.
            key(all) {
                Column(
                    Modifier.testTag("glossary").verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (all)
                        TrainingGlossary.Group.entries.forEach { group ->
                            Text(
                                group.label,
                                Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Term.entries.filter { it.group == group }.forEach { GlossaryEntry(it) }
                        }
                    else terms.forEach { GlossaryEntry(it) }
                }
            }
        },
        confirmButton = { TextButton(dismiss, Modifier.heightIn(min = 48.dp)) { Text("Close") } },
        dismissButton =
            if (all) null
            else {
                {
                    TextButton(
                        { all = true },
                        Modifier.heightIn(min = 48.dp).testTag("glossary-all"),
                    ) {
                        Text("All words")
                    }
                }
            },
    )
}

@Composable
private fun GlossaryEntry(term: Term) =
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            term.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(term.text, style = MaterialTheme.typography.bodyMedium)
    }
