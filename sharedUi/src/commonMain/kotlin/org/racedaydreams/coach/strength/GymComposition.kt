package org.racedaydreams.coach.strength

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.ChartHue
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.Discipline
import org.racedaydreams.coach.Eyebrow
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.GlyphIcon
import org.racedaydreams.coach.accent
import org.racedaydreams.coach.buttonRole
import org.racedaydreams.coach.chartAccent
import org.racedaydreams.coach.container
import org.racedaydreams.coach.onAccent
import org.racedaydreams.coach.onContainer

/*
 * W4b gym composition: small, internal building blocks shared by Gym Now and the programme
 * screens. Strength colour (tertiary / plum) only; glyphs are decorative and hidden from screen
 * readers, so every meaning stays in text. Candidates for promotion to the shared design system.
 */

/** A decorative plum glyph disc, as used by [org.racedaydreams.coach.SectionLabel]. */
@Composable
internal fun GymGlyphDisc(glyph: Glyph, size: Dp = 40.dp) {
    val tones = chartAccent(ChartHue.PLUM)
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .background(tones.soft.copy(alpha = 0.22f))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, tones.strong, size * 0.55f)
    }
}

/**
 * The one prominent start action of a gym region: full width, strength accent, play glyph. Unlike
 * the frozen hero action it can be disabled while saving or while a workout is unfinished.
 */
@Composable
internal fun GymStartAction(
    label: String,
    enabled: Boolean,
    glyph: Glyph = Glyph.PLAY,
    onClick: () -> Unit,
) {
    val strength = Discipline.STRENGTH
    Button(
        onClick = onClick,
        enabled = enabled,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = strength.accent(),
                contentColor = strength.onAccent(),
            ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    ) {
        GlyphIcon(glyph, androidx.compose.material3.LocalContentColor.current, 22.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        )
    }
}

/** The one main action of a strength page that does not start a workout (UI-05). */
@Composable
internal fun StrengthPrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = Discipline.STRENGTH.accent(),
                contentColor = Discipline.STRENGTH.onAccent(),
            ),
        contentPadding =
            PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** A quieter, strength-tinted start for one row among several (e.g. one programme session). */
@Composable
internal fun GymRowAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(label)
    }
}

/**
 * A glyph-led choice: a borderless tonal tile with a plum glyph disc, a title, one line of detail
 * and a chevron. The whole tile is one 72 dp touch target whose label is its text.
 */
@Composable
internal fun GymOptionTile(
    title: String,
    detail: String,
    glyph: Glyph,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).buttonRole(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                .alpha(if (enabled) 1f else 0.38f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GymGlyphDisc(glyph)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 18.dp)
        }
    }
}

/** Option tiles stacked with consistent spacing. */
@Composable
internal fun GymOptionTiles(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/**
 * One programme session as a readable row: the date as a plum eyebrow, the session title, then a
 * short detail line (exercise count, expected time). Optional [content] holds the row's action.
 */
@Composable
internal fun GymSessionRow(
    date: String,
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Eyebrow(date, MaterialTheme.typography.labelMedium, chartAccent(ChartHue.PLUM).strong)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (detail != null)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        content()
    }
}

/** A [GymSessionRow] that opens the session: the whole row is one touch target with a chevron. */
@Composable
internal fun GymSessionLink(date: String, title: String, detail: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).buttonRole(),
    ) {
        Row(
            Modifier.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GymSessionRow(date, title, detail, Modifier.weight(1f))
            GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 18.dp)
        }
    }
}

/** A one-line session link whose label is fixed text (kept exactly for existing journeys). */
@Composable
internal fun GymTextLink(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            Modifier.padding(vertical = 8.dp).alpha(if (enabled) 1f else 0.38f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 18.dp)
        }
    }
}

/** Exercise count with correct plural, e.g. "1 exercise", "5 exercises". */
internal fun exerciseCount(count: Int) = if (count == 1) "1 exercise" else "$count exercises"

/** "3 × 8–10" with its caption, from the prescription; null for an open target. */
internal fun prescriptionBadge(
    target: org.racedaydreams.domain.strength.GymWorkoutDefinition.Target?
): Pair<String, String>? {
    target ?: return null
    val sets = target.sets()
    return when {
        target.ladder().isNotEmpty() ->
            org.racedaydreams.domain.presentation.StrengthPrescriptionText.ladder(target) to
                "Ladder · reps"
        target.calories() != null -> "$sets × ${target.calories()} cal" to "Sets × calories"
        target.mostInSeconds() != null ->
            "$sets × ${target.mostInSeconds()}s" to "Sets × most reps in"
        target.minimumReps() != null -> {
            val low = target.minimumReps()!!
            val high = target.maximumReps() ?: low
            "$sets × ${if (low == high) "$low" else "$low–$high"}" to "Sets × reps"
        }
        target.seconds() != null -> "$sets × ${target.seconds()}s" to "Sets × time"
        target.metres() != null ->
            "$sets × ${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(target.metres()!!)} m" to
                "Sets × distance"
        else -> null
    }
}

/** In a block the exercise returns every round, so a number of sets would mislead. */
internal fun slotBadge(
    slot: org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot,
    inBlock: Boolean,
): Pair<String, String>? =
    slot
        .target()
        ?.takeIf { inBlock && it.ladder().isEmpty() }
        ?.let {
            org.racedaydreams.domain.presentation.StrengthPrescriptionText.task(
                it,
                slot.exercise().id(),
            ) to "Each round"
        } ?: prescriptionBadge(slot.target())

@Composable
internal fun PrescriptionBadge(value: String, caption: String, spoken: String? = null) {
    Surface(
        // Read as the plain instruction ("Complete 2 sets of 4–6 repetitions."), not "2 × 4–6".
        modifier =
            if (spoken != null) Modifier.clearAndSetSemantics { contentDescription = spoken }
            else Modifier,
        shape = RoundedCornerShape(14.dp),
        color = Discipline.STRENGTH.container(),
        contentColor = Discipline.STRENGTH.onContainer(),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
            Text(caption, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * A compact chip action whose screen-reader name is the full action ("Move Bench Press up"), so a
 * row of short chips stays unambiguous.
 */
@Composable
internal fun NamedChipAction(
    label: String,
    fullLabel: String,
    glyph: org.racedaydreams.coach.Glyph,
    enabled: Boolean,
    onClick: () -> Unit,
) =
    StrengthChipAction(
        label,
        glyph,
        onClick,
        enabled,
        Modifier.clearAndSetSemantics {
            text = androidx.compose.ui.text.AnnotatedString(fullLabel)
            role = Role.Button
            onClick {
                onClick()
                true
            }
            if (!enabled) disabled()
        },
    )

/**
 * Arranging an exercise (move earlier, move later, remove) as one compact cluster of 48 dp icon
 * buttons beside the card's main actions: the same single tap as before, with less visual weight.
 * Each button is named in full for screen readers ("Move Bench Press up").
 */
@Composable
internal fun ArrangeActions(
    name: String,
    enabled: Boolean,
    up: (() -> Unit)?,
    down: (() -> Unit)?,
    remove: (() -> Unit)?,
) {
    if (up == null && down == null && remove == null) return
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row {
            listOf(
                    Triple(up, org.racedaydreams.coach.Glyph.ARROW_UP, "Move $name up"),
                    Triple(down, org.racedaydreams.coach.Glyph.ARROW_DOWN, "Move $name down"),
                    Triple(remove, org.racedaydreams.coach.Glyph.CROSS, "Remove $name"),
                )
                .forEach { (action, glyph, label) ->
                    if (action != null)
                        androidx.compose.material3.IconButton(
                            onClick = action,
                            enabled = enabled,
                            modifier =
                                Modifier.size(48.dp).clearAndSetSemantics {
                                    text = androidx.compose.ui.text.AnnotatedString(label)
                                    role = Role.Button
                                    onClick {
                                        action()
                                        true
                                    }
                                    if (!enabled) disabled()
                                },
                        ) {
                            org.racedaydreams.coach.GlyphIcon(
                                glyph,
                                if (enabled) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            )
                        }
                }
        }
    }
}

/**
 * An exercise card's header: a strength number tile, the bold name and, when the exercise has a
 * target, the sets × reps badge read as its full instruction.
 */
@Composable
internal fun NumberedExerciseHeader(
    number: Int,
    name: String,
    slot: org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot,
    /** 0.34: inside a circuit or timed block the badge shows one round, not sets. */
    inBlock: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(org.racedaydreams.coach.CoachSpace.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Discipline.STRENGTH.container())
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = Discipline.STRENGTH.onContainer(),
            )
        }
        Text(
            name,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        )
        slotBadge(slot, inBlock)?.let { (value, caption) ->
            PrescriptionBadge(
                value,
                caption,
                if (inBlock) null
                else
                    org.racedaydreams.domain.presentation.StrengthPrescriptionText.instructions(
                            slot
                        )
                        .first(),
            )
        }
    }
}
