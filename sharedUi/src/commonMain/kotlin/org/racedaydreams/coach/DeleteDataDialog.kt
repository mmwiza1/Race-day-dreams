package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.presentation.DeletionText

/** The last control of Data and storage. */
@Composable
fun DeleteDataAction(enabled: Boolean, open: () -> Unit) =
    OutlinedButton(
        open,
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("delete-data"),
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Text(DeletionText.ACTION)
    }

/**
 * What deleting removes and what it leaves, before anything happens. Nothing is deleted until
 * [delete]; [backup] saves a copy first and leaves everything in place.
 */
@Composable
fun DeleteDataDialog(
    external: DeletionText.Platform,
    backup: (() -> Unit)?,
    delete: () -> Unit,
    cancel: () -> Unit,
) =
    AlertDialog(
        onDismissRequest = cancel,
        title = { Text(DeletionText.TITLE) },
        text = {
            Column(
                Modifier.testTag("delete-data-explanation").verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(DeletionText.SUMMARY)
                Group("What is deleted", DeletionText.REMOVED)
                Group("What stays", DeletionText.kept(external))
                Text(DeletionText.AFTERWARDS)
                if (backup != null)
                    FilledTonalButton(backup, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Save a backup first")
                    }
            }
        },
        confirmButton = {
            TextButton(
                delete,
                Modifier.heightIn(min = 48.dp).testTag("delete-data-confirm"),
                colors =
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Delete everything")
            }
        },
        dismissButton = { TextButton(cancel, Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
    )

@Composable
private fun Group(title: String, items: List<String>) =
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        for (item in items) Row(
            Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text("•", style = MaterialTheme.typography.bodyMedium)
            Text(item, style = MaterialTheme.typography.bodyMedium)
        }
    }
