@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Expressive screen composition (owner-requested visual pass): a tonal hero header that gives each
 * tab its identity and primary action, section labels with a small coloured glyph above
 * borderless, large-radius panels, and generous section spacing. Layout only; no data.
 */

/** Small decorative glyphs drawn from paths (no icon dependency). Hidden from screen readers. */
enum class Glyph(internal val path: String) {
    DUMBBELL(
        "M1,9 L3,9 L3,6 L6,6 L6,10 L18,10 L18,6 L21,6 L21,9 L23,9 L23,15 L21,15 L21,18 L18,18 L18,14 L6,14 L6,18 L3,18 L3,15 L1,15 Z"
    ),
    TREND(
        "M3,3 L5,3 L5,19 L22,19 L22,21 L3,21 Z M7,15 L11,10 L15,12 L20,5 L22,6 L16,15 L12,13 L9,17 Z"
    ),
    VOLUME("M3,20 L3,13 L7,13 L7,20 Z M10,20 L10,6 L14,6 L14,20 Z M17,20 L17,9 L21,9 L21,20 Z"),
    BODY(
        "M9.5,1.5 L14.5,1.5 L14.5,6.5 L9.5,6.5 Z M5,8 L19,8 L19,10.5 L15,10.5 L15,22 L12.8,22 L12.8,15 L11.2,15 L11.2,22 L9,22 L9,10.5 L5,10.5 Z"
    ),
    LIST(
        "M3,4 L21,4 L21,6.5 L3,6.5 Z M3,10.75 L21,10.75 L21,13.25 L3,13.25 Z M3,17.5 L15,17.5 L15,20 L3,20 Z"
    ),
    PLAY("M7,4 L20,12 L7,20 Z"),
    /** Running: motion lines and a forward chevron. */
    RUN(
        "M2,7 L9,7 L9,9 L2,9 Z M4,11 L11,11 L11,13 L4,13 Z M2,15 L9,15 L9,17 L2,17 Z M13,5 L20,12 L13,19 L11.5,17.5 L17,12 L11.5,6.5 Z"
    ),
    CALENDAR(
        "M3,5 L21,5 L21,21 L3,21 Z M5,10 L5,19 L19,19 L19,10 Z M7,2 L9,2 L9,6 L7,6 Z M15,2 L17,2 L17,6 L15,6 Z M7,12 L10,12 L10,15 L7,15 Z"
    ),
    FLAG("M5,2 L7,2 L7,22 L5,22 Z M8,3 L20,3 L17,7.5 L20,12 L8,12 Z"),
    SPARK("M12,2 L14.2,9.8 L22,12 L14.2,14.2 L12,22 L9.8,14.2 L2,12 L9.8,9.8 Z"),
    CHEVRON("M9,5 L16,12 L9,19 L7.5,17.5 L13,12 L7.5,6.5 Z"),
    /** Move earlier: an upward arrow. */
    ARROW_UP("M11,20 L11,7.83 L5.41,13.42 L4,12 L12,4 L20,12 L18.59,13.41 L13,7.83 L13,20 Z"),
    /** Move later: a downward arrow. */
    ARROW_DOWN("M13,4 L13,16.17 L18.59,10.58 L20,12 L12,20 L4,12 L5.41,10.59 L11,16.17 L11,4 Z"),
    /** Navigation back: a left arrow. */
    BACK("M20,11 L7.83,11 L13.42,5.41 L12,4 L4,12 L12,20 L13.41,18.59 L7.83,13 L20,13 Z"),
    /** Settings: a gear with an open centre. */
    SETTINGS(
        "M19.14,12.94 C19.18,12.64 19.2,12.33 19.2,12 C19.2,11.68 19.18,11.36 19.13,11.06 L21.16,9.48 C21.34,9.34 21.39,9.07 21.28,8.87 L19.36,5.55 C19.24,5.33 18.99,5.26 18.77,5.33 L16.38,6.29 C15.88,5.91 15.35,5.59 14.76,5.35 L14.4,2.81 C14.36,2.57 14.16,2.4 13.92,2.4 L10.08,2.4 C9.84,2.4 9.65,2.57 9.61,2.81 L9.25,5.35 C8.66,5.59 8.12,5.92 7.63,6.29 L5.24,5.33 C5.02,5.25 4.77,5.33 4.65,5.55 L2.74,8.87 C2.62,9.08 2.66,9.34 2.86,9.48 L4.89,11.06 C4.84,11.36 4.8,11.69 4.8,12 C4.8,12.31 4.82,12.64 4.87,12.94 L2.84,14.52 C2.66,14.66 2.61,14.93 2.72,15.13 L4.64,18.45 C4.76,18.67 5.01,18.74 5.23,18.67 L7.62,17.71 C8.12,18.09 8.65,18.41 9.24,18.65 L9.6,21.19 C9.65,21.43 9.84,21.6 10.08,21.6 L13.92,21.6 C14.16,21.6 14.36,21.43 14.39,21.19 L14.75,18.65 C15.34,18.41 15.88,18.09 16.37,17.71 L18.76,18.67 C18.98,18.75 19.23,18.67 19.35,18.45 L21.27,15.13 C21.39,14.91 21.34,14.66 21.15,14.52 Z M12,15.6 C10.02,15.6 8.4,13.98 8.4,12 C8.4,10.02 10.02,8.4 12,8.4 C13.98,8.4 15.6,10.02 15.6,12 C15.6,13.98 13.98,15.6 12,15.6 Z"
    ),
    /** Completion tick. */
    CHECK("M9,16.17 L4.83,12 L3.41,13.41 L9,19 L21,7 L19.59,5.59 Z"),
    PLUS("M19,13 L13,13 L13,19 L11,19 L11,13 L5,13 L5,11 L11,11 L11,5 L13,5 L13,11 L19,11 Z"),
    /** Swap or replace: opposed vertical arrows. */
    SWAP(
        "M16,17.01 L16,10 L14,10 L14,17.01 L11,17.01 L15,21 L19,17.01 Z M9,3 L5,6.99 L8,6.99 L8,14 L10,14 L10,6.99 L13,6.99 Z"
    ),
    PAUSE("M6,5 L10,5 L10,19 L6,19 Z M14,5 L18,5 L18,19 L14,19 Z"),
    STOP("M6,6 L18,6 L18,18 L6,18 Z"),
    /** Elapsed time: a stopwatch. */
    TIMER(
        "M9,1 L15,1 L15,3 L9,3 Z M11,8 L13,8 L13,14 L11,14 Z M19.03,7.39 L20.45,5.97 C20.02,5.46 19.55,4.98 19.04,4.56 L17.62,5.98 C16.07,4.74 14.12,4 12,4 C7.03,4 3,8.03 3,13 C3,17.97 7.02,22 12,22 C16.98,22 21,17.97 21,13 C21,10.88 20.26,8.93 19.03,7.39 Z M12,20 C8.13,20 5,16.87 5,13 C5,9.13 8.13,6 12,6 C15.87,6 19,9.13 19,13 C19,16.87 15.87,20 12,20 Z"
    ),
    /** Pace: a gauge with its needle. */
    GAUGE(
        "M12,4 C6.48,4 2,8.48 2,14 C2,15.85 2.5,17.58 3.38,19.06 L5.12,18.06 C4.41,16.87 4,15.48 4,14 C4,9.58 7.58,6 12,6 C16.42,6 20,9.58 20,14 C20,15.48 19.59,16.87 18.88,18.06 L20.62,19.06 C21.5,17.58 22,15.85 22,14 C22,8.48 17.52,4 12,4 Z M16.6,8.6 L18,10 L13.4,14.6 C13.48,15.12 13.32,15.68 12.91,16.09 C12.2,16.8 11.05,16.8 10.34,16.09 C9.63,15.38 9.63,14.23 10.34,13.52 C10.75,13.11 11.31,12.95 11.83,13.03 Z"
    ),
    HEART(
        "M12,21.35 L10.55,20.03 C5.4,15.36 2,12.28 2,8.5 C2,5.42 4.42,3 7.5,3 C9.24,3 10.91,3.81 12,5.09 C13.09,3.81 14.76,3 16.5,3 C19.58,3 22,5.42 22,8.5 C22,12.28 18.6,15.36 13.45,20.04 Z"
    ),
    /** Not completed: a cross. */
    CROSS(
        "M19,6.41 L17.59,5 L12,10.59 L6.41,5 L5,6.41 L10.59,12 L5,17.59 L6.41,19 L12,13.41 L17.59,19 L19,17.59 L13.41,12 Z"
    ),
    /** Bouldering: a rock face with two peaks. */
    PEAK("M14,6 L10.25,11 L13.1,14.8 L11.5,16 C9.81,13.75 7,10 7,10 L1,18 L23,18 Z"),
    /** Personal record: a cup with open handles. */
    TROPHY(
        "M19,5 L17,5 L17,3 L7,3 L7,5 L5,5 C3.9,5 3,5.9 3,7 L3,8 C3,10.55 4.92,12.63 7.39,12.94 C8.02,14.44 9.37,15.57 11,15.9 L11,19 L7,19 L7,21 L17,21 L17,19 L13,19 L13,15.9 C14.63,15.57 15.98,14.44 16.61,12.94 C19.08,12.63 21,10.55 21,8 L21,7 C21,5.9 20.1,5 19,5 Z M5,8 L5,7 L7,7 L7,10.82 C5.84,10.4 5,9.3 5,8 Z M19,8 C19,9.3 18.16,10.4 17,10.82 L17,7 L19,7 Z"
    ),
    /** Notes: a page with ruled lines. */
    NOTES(
        "M14,2 L6,2 C4.9,2 4,2.9 4,4 L4,20 C4,21.1 4.9,22 6,22 L18,22 C19.1,22 20,21.1 20,20 L20,8 Z M16,18 L8,18 L8,16 L16,16 Z M16,14 L8,14 L8,12 L16,12 Z M13,9 L13,3.5 L18.5,9 Z"
    ),
    /** Advanced options: three sliders. */
    TUNE(
        "M3,17 L3,19 L9,19 L9,17 Z M3,5 L3,7 L13,7 L13,5 Z M13,21 L13,19 L21,19 L21,17 L13,17 L13,15 L11,15 L11,21 Z M7,9 L7,11 L3,11 L3,13 L7,13 L7,15 L9,15 L9,9 Z M21,13 L21,11 L11,11 L11,13 Z M15,9 L17,9 L17,7 L21,7 L21,5 L17,5 L17,3 L15,3 Z"
    ),
    /** Home-screen widgets: tiles of different sizes. */
    GRID(
        "M3,3 L13,3 L13,11 L3,11 Z M15,3 L21,3 L21,11 L15,11 Z M3,13 L9,13 L9,21 L3,21 Z M11,13 L21,13 L21,21 L11,21 Z"
    ),
    /** Explanations: an open book. */
    BOOK(
        "M2,4 L9,4 L11,5.5 L11,21 L9,19.5 L2,19.5 Z M13,5.5 L15,4 L22,4 L22,19.5 L15,19.5 L13,21 Z"
    ),
    /** Privacy and safety: a shield with a tick cut out. */
    SHIELD(
        "M12,1.5 L21,5 L21,11 C21,16.5 17.2,21.3 12,22.5 C6.8,21.3 3,16.5 3,11 L3,5 Z M10.5,16.5 L17.5,9.5 L16,8 L10.5,13.5 L8,11 L6.5,12.5 Z"
    ),
    /** App updates: a download arrow above its tray. */
    UPDATE(
        "M10.5,3 L13.5,3 L13.5,10 L18,10 L12,16 L6,10 L10.5,10 Z M4,18.5 L20,18.5 L20,21 L4,21 Z"
    );

    internal val vector: ImageVector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .apply {
                addPath(
                    pathData = PathParser().parsePathString(path).toNodes(),
                    fill = SolidColor(Color.White),
                    pathFillType = PathFillType.EvenOdd,
                )
            }
            .build()
    }
}

@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, size: Dp = 20.dp) {
    Icon(glyph.vector, contentDescription = null, tint = tint, modifier = Modifier.size(size))
}

@Composable
private fun GlyphDisc(glyph: Glyph, background: Color, tint: Color, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(background).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, tint, size * 0.55f)
    }
}

/**
 * A letter-spaced capitalised label. Screen readers and tests get the natural-case words, so
 * "STRENGTH TRAINING" is read as "Strength training", not spelt out.
 */
@Composable
fun Eyebrow(text: String, style: TextStyle, color: Color) {
    Text(
        text.uppercase(),
        style = style.copy(letterSpacing = 1.2.sp),
        color = color,
        modifier = Modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
    )
}

/** Text colour that reads on a discipline accent fill. */
@Composable
fun Discipline.onAccent(): Color =
    customAccent()?.onPrimary
        ?: when (this) {
            Discipline.RUNNING -> org.racedaydreams.coach.theme.disciplineBaseScheme().onPrimary
            Discipline.STRENGTH,
            Discipline.BOULDERING -> org.racedaydreams.coach.theme.disciplineBaseScheme().onTertiary
            Discipline.PROGRESS,
            Discipline.RECOVERY -> org.racedaydreams.coach.theme.disciplineBaseScheme().onSecondary
        }

/**
 * The tonal surface every hero shares: discipline container, 32 dp corners, a glyph disc and a
 * letter-spaced eyebrow, then the caller's content.
 */
@Composable
fun HeroSurface(
    discipline: Discipline,
    glyph: Glyph,
    eyebrow: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = discipline.container(),
        contentColor = discipline.onContainer(),
        shape = RoundedCornerShape(32.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlyphDisc(glyph, discipline.accent(), discipline.onAccent(), 36.dp)
                Eyebrow(eyebrow, MaterialTheme.typography.labelLarge, LocalContentColor.current)
            }
            content()
        }
    }
}

/** A hero's display title; the accessibility heading of its region. */
@Composable
fun HeroTitle(text: String) {
    // At very large text sizes the display style breaks single words such as "Strength" across
    // lines, so it steps down one level; the title still leads the screen.
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.5f
    Text(
        text,
        style =
            if (large) MaterialTheme.typography.headlineLarge
            else MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
}

/** The one prominent action of a hero: full-width, in the discipline accent, with a play glyph. */
@Composable
fun HeroPrimaryAction(discipline: Discipline, label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = discipline.accent(),
                contentColor = discipline.onAccent(),
            ),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Card),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    ) {
        GlyphIcon(Glyph.PLAY, discipline.onAccent(), 22.dp)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

/**
 * A screen's main action outside a hero: full width, pill-shaped, in the discipline accent (or the
 * route's own primary colour when [discipline] is null, as in Settings), with an optional leading
 * glyph and a bold label, matching [HeroPrimaryAction] at a calmer height.
 */
@Composable
fun PrimaryAction(
    discipline: Discipline?,
    label: String,
    glyph: Glyph? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors =
            if (discipline == null) ButtonDefaults.buttonColors()
            else
                ButtonDefaults.buttonColors(
                    containerColor = discipline.accent(),
                    contentColor = discipline.onAccent(),
                ),
        shape = RoundedCornerShape(50),
        contentPadding =
            PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        if (glyph != null) {
            GlyphIcon(glyph, LocalContentColor.current, 20.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/**
 * Quieter hero actions: translucent rows with a chevron, side by side when there are two and the
 * text is normal size, otherwise stacked full width.
 */
@Composable
fun HeroSecondaryActions(actions: List<Pair<String, () -> Unit>>) {
    if (actions.isEmpty()) return
    val large = LocalDensity.current.fontScale >= 1.5f
    val content: @Composable (Pair<String, () -> Unit>, Modifier) -> Unit = { (label, action), m ->
        Surface(
            onClick = action,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            shape = RoundedCornerShape(20.dp),
            modifier = m.heightIn(min = CoachSpace.Touch).buttonRole(),
        ) {
            Row(
                Modifier.padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 16.dp)
            }
        }
    }
    // Two per row only when every word fits half the width beside the chevron and padding;
    // otherwise full width. An odd last action takes the whole row.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val label = (maxWidth - 8.dp) / 2 - CoachSpace.Inset * 2 - 16.dp
        val paired =
            !large &&
                actions.size > 1 &&
                actions.none { it.first.length > 14 } &&
                wordsFit(label, MaterialTheme.typography.labelLarge, actions.map { it.first })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            actions.chunked(if (paired) 2 else 1).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { content(it, Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * A tab's hero: tonal discipline surface with an eyebrow, a large title, one line of context and,
 * where the tab has one, a prominent primary action with up to two quieter secondary actions.
 */
@Composable
fun ScreenHero(
    discipline: Discipline,
    glyph: Glyph,
    eyebrow: String,
    title: String,
    supporting: String?,
    primary: Pair<String, () -> Unit>? = null,
    secondary: List<Pair<String, () -> Unit>> = emptyList(),
) =
    HeroSurface(discipline, glyph, eyebrow, Modifier.testTag("screen-hero")) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HeroTitle(title)
            if (supporting != null)
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LocalContentColor.current.copy(alpha = 0.85f),
                )
        }
        if (primary != null) HeroPrimaryAction(discipline, primary.first, primary.second)
        HeroSecondaryActions(secondary)
    }

/**
 * A second session on the same day, nested inside the day's hero (hybrid days): a translucent panel
 * led by its own discipline glyph, so running and strength read as one day's training.
 */
@Composable
fun CompanionSession(
    discipline: Discipline,
    glyph: Glyph,
    label: String,
    title: String,
    detail: String?,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().testTag("companion-session"),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlyphDisc(glyph, discipline.accent(), discipline.onAccent(), 36.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (detail != null)
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                }
            }
            content()
        }
    }
}

/**
 * Unplanned starts as two tonal tiles, each with its discipline's glyph and colour, so "run" and
 * "gym" are recognisable at a glance; stacked full width at large text or when there is one.
 */
@Composable
fun QuickStartTiles(actions: List<QuickStart>) {
    if (actions.isEmpty()) return
    val large = LocalDensity.current.fontScale >= 1.5f
    val tile: @Composable (QuickStart, Modifier) -> Unit = { action, m ->
        Surface(
            onClick = action.onClick,
            color = action.discipline.container(),
            contentColor = action.discipline.onContainer(),
            shape = RoundedCornerShape(24.dp),
            modifier = m.heightIn(min = 64.dp).buttonRole(),
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlyphDisc(
                    action.glyph,
                    action.discipline.accent(),
                    action.discipline.onAccent(),
                    36.dp,
                )
                Text(
                    action.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 36 dp glyph, 12 dp gap and 16 dp padding each side leave this much for the words.
        val label = (maxWidth - 10.dp * (actions.size - 1)) / actions.size - 80.dp
        val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        if (large || actions.size == 1 || !wordsFit(label, style, actions.map { it.label }))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.forEach { tile(it, Modifier.fillMaxWidth()) }
            }
        else
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.forEach { tile(it, Modifier.weight(1f)) }
            }
    }
}

class QuickStart(
    val label: String,
    val glyph: Glyph,
    val discipline: Discipline,
    val onClick: () -> Unit,
)

/**
 * A compact tonal header for screens whose content, not an action, is the point (Progress): the
 * same discipline colour, glyph and bold title as [ScreenHero] in about a third of the height.
 */
/**
 * A compact page title for data-first screens: the glyph disc, an eyebrow and the title on one
 * short row without a container, so the content starts sooner.
 */
@Composable
fun CompactScreenHeader(discipline: Discipline, glyph: Glyph, eyebrow: String, title: String) {
    Row(
        Modifier.fillMaxWidth().testTag("screen-header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
    ) {
        GlyphDisc(glyph, discipline.accent(), discipline.onAccent(), 36.dp)
        Column(Modifier.weight(1f)) {
            Eyebrow(
                eyebrow,
                MaterialTheme.typography.labelMedium,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

@Composable
fun ScreenHeader(
    discipline: Discipline,
    glyph: Glyph,
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    val onContainer = discipline.onContainer()
    Surface(
        color = discipline.container(),
        contentColor = onContainer,
        shape = RoundedCornerShape(CoachSpace.Section),
        modifier = Modifier.fillMaxWidth().testTag("screen-header"),
    ) {
        Row(
            Modifier.padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        ) {
            GlyphDisc(glyph, discipline.accent(), discipline.onAccent(), 44.dp)
            Column(Modifier.weight(1f)) {
                Eyebrow(
                    eyebrow,
                    MaterialTheme.typography.labelMedium,
                    onContainer.copy(alpha = 0.85f),
                )
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = onContainer,
                    modifier = Modifier.semantics { heading() },
                )
            }
            trailing?.invoke()
        }
    }
}

/**
 * A section's label above its panel: a small glyph disc in the section's hue, a bold title (the
 * accessibility heading) and an optional one-line caption, with an optional trailing action.
 */
@Composable
fun SectionLabel(
    title: String,
    glyph: Glyph,
    hue: ChartHue,
    caption: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val tones = chartAccent(hue)
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlyphDisc(glyph, tones.soft.copy(alpha = 0.22f), tones.strong, 32.dp)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            if (caption != null)
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
        trailing?.invoke()
    }
}

/** A borderless, large-radius tonal panel that holds one section's content. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CoachSpace.Inset),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            content = content,
        )
    }
}

/** Label plus panel: the standard section of an expressive tab. */
@Composable
fun ExpressiveSection(
    title: String,
    glyph: Glyph,
    hue: ChartHue,
    caption: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(CoachSpace.Inset),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(title, glyph, hue, caption, trailing)
        Panel(contentPadding = contentPadding, content = content)
    }
}
