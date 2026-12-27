@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Low-emphasis navigation: plain rows on one borderless tonal panel instead of a stack of buttons,
 * so secondary destinations stay one tap away without competing with the screen's primary action.
 * With a glyph, the title becomes an expressive section label in that hue.
 */
@Composable
fun ActionGroup(
    title: String?,
    emphasised: Boolean = false,
    glyph: Glyph? = null,
    hue: ChartHue = ChartHue.BLUE,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
        if (title != null && glyph != null) SectionLabel(title, glyph, hue)
        else if (title != null)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color =
                if (emphasised) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 8.dp), content = content)
        }
    }
}

/** A full-width row: title, optional one-line context and a chevron. At least 56dp tall. */
@Composable
fun ActionRow(
    title: String,
    supporting: String? = null,
    value: String? = null,
    tag: String? = null,
    onClick: () -> Unit,
) {
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val enlarged = LocalDensity.current.fontScale > 1f
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier =
            Modifier.fillMaxWidth().buttonRole().let { if (tag != null) it.testTag(tag) else it },
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (supporting != null)
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (enlarged) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                if (largeText && value != null)
                    Text(value, style = MaterialTheme.typography.titleMedium)
            }
            if (!largeText && value != null)
                Text(value, style = MaterialTheme.typography.titleMedium)
            Text(
                "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/**
 * Two equal secondary actions side by side (stacked at very large text), for spontaneous training
 * that must stay reachable without competing with the day's planned primary action.
 */
@Composable
fun QuickStartRow(actions: List<Pair<String, () -> Unit>>) {
    if (actions.isEmpty()) return
    val stacked = LocalDensity.current.fontScale >= 1.5f || actions.size == 1
    if (stacked)
        Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            actions.forEach { (label, action) ->
                FilledTonalButton(action, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(label)
                }
            }
        }
    else
        Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
            actions.forEach { (label, action) ->
                FilledTonalButton(action, Modifier.weight(1f).heightIn(min = 56.dp)) { Text(label) }
            }
        }
}

/**
 * A collapsible group of settings or detail. The header states what is inside, so people can find a
 * control without reading every disclosure; content is composed only when expanded.
 */
@Composable
fun ExpandableSection(
    title: String,
    summary: String,
    tag: String,
    initiallyExpanded: Boolean = false,
    lastOpened: MutableState<String?>? = null,
    /** An optional leading mark, tinted with the screen's own colour, for scannable groups. */
    glyph: Glyph? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // [lastOpened] is held by the host for the current app session only (never saved to disk),
    // so returning to the screen reopens the section the person last opened.
    var expanded by
        rememberSaveable(tag) { mutableStateOf(initiallyExpanded || lastOpened?.value == tag) }
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
        SectionHeaderCard(title, summary, tag, glyph, expanded) {
            expanded = !expanded
            lastOpened?.let {
                if (expanded) it.value = tag else if (it.value == tag) it.value = null
            }
        }
        if (expanded)
            Column(
                Modifier.fillMaxWidth().padding(start = CoachSpace.Related),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                content = content,
            )
    }
}

/**
 * The one header of a group: mark, title, what is inside, and where it leads. A group that opens in
 * place points down, or up while open; one that opens a page ([expanded] null) points right.
 */
@Composable
internal fun SectionHeaderCard(
    title: String,
    summary: String,
    tag: String,
    glyph: Glyph?,
    expanded: Boolean?,
    onClick: () -> Unit,
) {
    val open = expanded == true
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color =
            if (open) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor =
            if (open) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier.fillMaxWidth().testTag(tag).semantics {
                role = androidx.compose.ui.semantics.Role.Button
                if (expanded != null) stateDescription = if (open) "Expanded" else "Collapsed"
            },
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (glyph != null)
                Box(
                    Modifier.size(40.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        // An open section has the circle's own colour behind it, so they change
                        // places.
                        .background(
                            if (open) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(
                        glyph,
                        if (open) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        22.dp,
                    )
                }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(summary, style = MaterialTheme.typography.bodyMedium)
            }
            Box(
                Modifier.rotate(if (expanded == null) 0f else if (open) -90f else 90f)
                    .clearAndSetSemantics {}
            ) {
                GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 24.dp)
            }
        }
    }
}

/** Short facts on one wrapping line, e.g. "12.8 km · Light effort · 6:10–6:40/km". */
@Composable
fun MetaLine(items: List<String>) {
    if (items.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0)
                Text(
                    "·",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            Text(item, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
