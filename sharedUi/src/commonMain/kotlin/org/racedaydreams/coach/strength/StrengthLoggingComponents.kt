package org.racedaydreams.coach.strength

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.GlyphIcon

/**
 * The exercise in focus: icon, name and last performance lead, with progress and the exercise's own
 * compact actions (change, swap) inside the same card.
 */
@Composable
fun StrengthExerciseHeader(
    exercise: String,
    previous: String?,
    progress: String? = null,
    target: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colours.surfaceContainerHigh,
        border = BorderStroke(1.dp, colours.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colours.primaryContainer)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(Glyph.DUMBBELL, colours.onPrimaryContainer, 28.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        exercise,
                        style =
                            MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                        modifier = Modifier.semantics { heading() },
                    )
                    target?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (previous != null) {
                        val label: @Composable () -> Unit = {
                            Text(
                                "Last time",
                                style = MaterialTheme.typography.labelMedium,
                                color = colours.onSurfaceVariant,
                            )
                        }
                        val value: @Composable () -> Unit = {
                            Text(
                                previous,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // Side by side normally; stacked with enlarged text so neither part is
                        // squeezed.
                        if (LocalDensity.current.fontScale >= 1.5f)
                            Column {
                                label()
                                value()
                            }
                        else
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                label()
                                value()
                            }
                    }
                    progress?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelMedium,
                            color = colours.primary,
                        )
                    }
                }
            }
            content()
        }
    }
}

/** Fit adjacent inputs when their full labels have room. Keep both reachable with enlarged text. */
@Composable
fun StrengthSetFields(
    modifier: Modifier = Modifier,
    load: (@Composable (Modifier) -> Unit)?,
    amount: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (load != null && maxWidth >= 240.dp && LocalDensity.current.fontScale < 1.5f) {
            Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
                load(Modifier.weight(1f))
                amount(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
                load?.invoke(Modifier.fillMaxWidth())
                amount(Modifier.fillMaxWidth())
            }
        }
    }
}

/** A disclosure row with a leading icon, whose state can also be opened by editing a set. */
@Composable
fun StrengthDetailsToggle(
    title: String,
    expanded: Boolean,
    glyph: Glyph = Glyph.TUNE,
    onToggle: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    Surface(
        onClick = onToggle,
        modifier =
            Modifier.fillMaxWidth().semantics {
                role = Role.Button
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            },
        shape = MaterialTheme.shapes.large,
        color = colours.surfaceContainerLow,
    ) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(horizontal = CoachSpace.Inset),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.clearAndSetSemantics {}) { GlyphIcon(glyph, colours.onSurfaceVariant) }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(
                if (expanded) "▴" else "▾",
                Modifier.clearAndSetSemantics {},
                color = colours.onSurfaceVariant,
            )
        }
    }
}

/**
 * A compact page title with an optional caption line, such as the workout date or live status, and
 * an optional trailing control (a date button or the elapsed time).
 */
@Composable
fun StrengthWorkoutTitle(
    title: String,
    caption: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    // Beside a title in large text the time would leave it a narrow column of broken words.
    if (trailing != null && LocalDensity.current.fontScale >= 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            StrengthWorkoutTitle(title, caption)
            trailing()
        }
        return
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                modifier = Modifier.semantics { heading() },
            )
            if (caption != null)
            // Wraps under large text instead of squeezing the words into a column.
            FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    content = { caption() },
                )
        }
        trailing?.invoke()
    }
}

/** A small rounded status label: "In progress", "Paused" or "Recovered". */
@Composable
fun StrengthStatusPill(label: String, active: Boolean) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) colours.primaryContainer else colours.surfaceContainerHighest,
        contentColor = if (active) colours.onPrimaryContainer else colours.onSurfaceVariant,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) colours.primary else colours.outline)
            )
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A compact secondary action for an exercise card: icon and short label in a tonal pill. */
@Composable
fun StrengthChipAction(
    label: String,
    glyph: Glyph,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colours = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = CoachSpace.Touch),
    ) {
        Box(Modifier.clearAndSetSemantics {}) {
            GlyphIcon(
                glyph,
                if (enabled) colours.onSecondaryContainer else colours.onSurfaceVariant,
                18.dp,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** One headline figure of a summary row. */
@Composable
fun StrengthStat(value: String, label: String, modifier: Modifier = Modifier) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colours.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Shrinks to fit: a clipped "0:00:40" would read as a different time.
            BasicText(
                value,
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        color = LocalContentColor.current,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                maxLines = 1,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = MaterialTheme.typography.headlineSmall.fontSize,
                    ),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = colours.onSurfaceVariant,
            )
        }
    }
}

/** Two or three headline figures side by side, stacked when text is enlarged. */
@Composable
fun StrengthStatRow(stats: List<Pair<String, String>>) {
    if (LocalDensity.current.fontScale >= 1.5f)
        Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            stats.forEach { (value, label) -> StrengthStat(value, label, Modifier.fillMaxWidth()) }
        }
    else
        Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            stats.forEach { (value, label) -> StrengthStat(value, label, Modifier.weight(1f)) }
        }
}
