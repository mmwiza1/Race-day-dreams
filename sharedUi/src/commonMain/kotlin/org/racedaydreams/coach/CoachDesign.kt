package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

/** Shared 4/8dp rhythm. Keep text and control heights intrinsic at large font sizes. */
object CoachSpace {
    val Tiny = 4.dp
    val Chip = 8.dp
    val Related = 8.dp
    val Card = 12.dp
    val Inset = 16.dp
    val Screen = 16.dp
    val Section = 24.dp
    val Touch = 48.dp
}

/** Official selectable chip; selection is both semantic and visible without colour. */
@Composable
fun CoachFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier.heightIn(min = CoachSpace.Touch),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        leadingIcon =
            if (selected) {
                { Text("✓", modifier = Modifier.clearAndSetSemantics {}) }
            } else null,
    )
}

/** Section tabs whose full labels always show, at any width and text size. */
@Composable
fun CoachSectionTabs(
    options: List<String>,
    selected: String,
    spoken: (String) -> String = { it },
    tag: (String) -> String? = { null },
    choose: (String) -> Unit,
) {
    // Tabs wrap to another line instead of running off a narrow screen or large text (UI-07).
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
    ) {
        options.forEach { option ->
            val chosen = option == selected
            Column(
                Modifier.width(IntrinsicSize.Max)
                    .heightIn(min = CoachSpace.Touch)
                    .then(tag(option)?.let { Modifier.testTag(it) } ?: Modifier)
                    .selectable(chosen, role = Role.Tab, onClick = { choose(option) }),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    option,
                    Modifier.padding(horizontal = 10.dp, vertical = 10.dp).semantics {
                        text = AnnotatedString(spoken(option))
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color =
                        if (chosen) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(
                    thickness = 3.dp,
                    color = if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent,
                )
            }
        }
    }
}
