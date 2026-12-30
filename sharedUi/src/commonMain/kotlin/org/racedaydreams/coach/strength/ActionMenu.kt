package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.coach.CoachSpace

internal class MenuAction(val label: String, val enabled: Boolean = true, val act: () -> Unit)

/** 0.41 (C1-28): everything that can be done with one thing, behind one button. */
@Composable
internal fun ActionMenu(
    label: String,
    /** Which thing it changes, for a screen reader. */
    subject: String,
    enabled: Boolean,
    actions: List<MenuAction>,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { open = true },
            enabled = enabled,
            modifier =
                Modifier.heightIn(min = CoachSpace.Touch).semantics {
                    contentDescription = "$label, $subject"
                },
        ) {
            Text("$label ▾")
        }
        DropdownMenu(open, { open = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    enabled = action.enabled,
                    onClick = {
                        open = false
                        action.act()
                    },
                )
            }
        }
    }
}
