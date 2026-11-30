package org.racedaydreams.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.racedaydreams.domain.climbing.ClimbingAnalytics
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.climbing.GradeSystem
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.LocalDate

/**
 * A change against the equivalent previous period, worded in full ("+12% vs previous 4 weeks").
 * [better] says whether the change is an improvement for this metric (lower pace is better); null
 * when the direction carries no judgement.
 */
internal class Comparison(
    val text: String,
    val direction: Int,
    val better: Boolean?,
    /** The change alone ("+24%", "−0:11 /km") for compact tiles; [text] stays the full sentence. */
    val short: String = text,
)

/** Percentage change, or null when there is nothing earlier to compare with. */
internal fun percentComparison(current: Double, previous: Double, period: Period): Comparison? {
    if (previous <= 0.0) return null
    val change = (current - previous) / previous * 100
    val rounded = kotlin.math.round(change).toInt()
    val direction = if (rounded > 0) 1 else if (rounded < 0) -1 else 0
    val sign = if (rounded > 0) "+" else ""
    return Comparison(
        if (rounded == 0) "Level with previous ${period.label}"
        else "$sign$rounded% vs previous ${period.label}",
        direction,
        // More is not inherently better (mileage, sets, sessions), so the change stays neutral.
        null,
        if (rounded == 0) "Level" else "$sign$rounded%",
    )
}

/** A whole-number change, e.g. "+3 vs previous 12 weeks". */
internal fun countComparison(current: Int, previous: Int, period: Period): Comparison {
    val change = current - previous
    val direction = change.compareTo(0)
    return Comparison(
        if (change == 0) "Level with previous ${period.label}"
        else "${if (change > 0) "+" else ""}$change vs previous ${period.label}",
        direction,
        null,
        if (change == 0) "Level" else "${if (change > 0) "+" else ""}$change",
    )
}

/** A small arrow and words; colour reinforces, never replaces, the direction. */
@Composable
internal fun ComparisonPill(comparison: Comparison, compact: Boolean = false) {
    val colours = MaterialTheme.colorScheme
    val good = comparison.better == true
    Surface(
        shape = RoundedCornerShape(50),
        color = if (good) Discipline.PROGRESS.container() else colours.surfaceContainerHighest,
        contentColor = if (good) Discipline.PROGRESS.onContainer() else colours.onSurfaceVariant,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when (comparison.direction) {
                    1 -> "▲"
                    -1 -> "▼"
                    else -> "■"
                },
                style = MaterialTheme.typography.labelSmall,
                // The words carry the direction for screen readers.
                modifier = Modifier.clearAndSetSemantics {},
            )
            Text(
                if (compact) comparison.short else comparison.text,
                style = MaterialTheme.typography.labelMedium,
                // Compact tile pills stay on one line; the headline's full sentence may wrap.
                maxLines = if (compact) 1 else 3,
                // The compact pill is read in full: "+24% vs previous 12 weeks".
                modifier =
                    if (compact) Modifier.semantics { contentDescription = comparison.text }
                    else Modifier,
            )
        }
    }
}

/** "2 Nov – 29 Nov 2026 · compared with 5 Oct – 1 Nov" for the selected period. */
internal fun periodRange(
    window: DashboardAnalytics.Window,
    previous: DashboardAnalytics.Window?,
    shortDate: (LocalDate) -> String,
): String =
    "${shortDate(window.start)} – ${shortDate(window.end)}" +
        (previous?.let { " · compared with ${shortDate(it.start)} – ${shortDate(it.end)}" } ?: "")

/**
 * The period's headline figure: a Progress accent bar, the metric, its value large, the change
 * against the previous period and the date range it covers.
 */
@Composable
internal fun PeriodHeadline(
    label: String,
    value: String,
    detail: String,
    comparison: Comparison?,
    range: String,
    tag: String,
) {
    val colours = MaterialTheme.colorScheme
    val accent = Discipline.PROGRESS.accent()
    Column(
        Modifier.fillMaxWidth()
            .testTag(tag)
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                drawRoundRect(
                    accent,
                    size = Size(6.dp.toPx(), size.height),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            .padding(start = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colours.onSurfaceVariant)
        Text(
            value,
            style =
                MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    fontFeatureSettings = "tnum",
                ),
        )
        Text(detail, style = MaterialTheme.typography.bodyLarge)
        comparison?.let { ComparisonPill(it) }
        Text(range, style = MaterialTheme.typography.bodySmall, color = colours.onSurfaceVariant)
    }
}

/**
 * Bouldering in Progress: the period's sends against the previous period, the supporting figures,
 * the grade distribution and the hardest send by week, all from the existing climbing analytics.
 */
@Composable
internal fun BoulderingProgress(
    sessions: List<ClimbingSession>,
    today: LocalDate,
    period: Period,
    system: GradeSystem,
    shortDate: (LocalDate) -> String,
    friendlyDate: (LocalDate) -> String,
    openBouldering: (() -> Unit)?,
    /** False on the hybrid overview: the headline and figures only, charts stay on the tab. */
    charts: Boolean = true,
) {
    val summary =
        remember(sessions, today, period, system) {
            ClimbingAnalytics.summary(sessions, today, period, system)
        }
    val previous =
        remember(sessions, today, period, system) {
            ClimbingAnalytics.summary(sessions, today.plusDays(-period.weeks * 7L), period, system)
        }
    val comparable = sessions.any { it.date().toEpochDay() < summary.window.start.toEpochDay() }
    PeriodHeadline(
        "Sends · ${period.label}",
        summary.sends.toString(),
        listOfNotNull(
                plural(summary.problems, "problem"),
                plural(summary.attempts, "attempt"),
                if (comparable) null else "no earlier ${period.label} to compare",
            )
            .joinToString(" · "),
        if (comparable) countComparison(summary.sends, previous.sends, period) else null,
        periodRange(summary.window, if (comparable) previous.window else null, shortDate),
        "progress-bouldering-headline",
    )
    val highest = summary.highestSend[system]
    val other = GradeSystem.values().first { it != system }
    val otherHighest = summary.highestSend[other]
    KpiGrid(
        listOf(
            Kpi(
                "Sessions",
                summary.sessions.toString(),
                "Recorded · ${period.label}",
                comparison =
                    if (comparable) countComparison(summary.sessions, previous.sessions, period)
                    else null,
            ),
            Kpi(
                "Highest send",
                highest?.label ?: otherHighest?.label ?: "None yet",
                when {
                    highest != null -> system.label
                    otherHighest != null -> "${other.label} (as entered)"
                    else -> "Sent problems with a grade"
                },
            ),
            Kpi(
                "Flashes",
                summary.flashes.toString(),
                "Sent on the first attempt",
                comparison =
                    if (comparable) countComparison(summary.flashes, previous.flashes, period)
                    else null,
            ),
            Kpi(
                "Send rate",
                if (summary.problems == 0) "None"
                else "${kotlin.math.round(summary.sends * 100.0 / summary.problems).toInt()}%",
                "Problems sent of ${plural(summary.problems, "problem")} tried",
            ),
        )
    )
    if (charts)
        ExpressiveSection(
            "Grade distribution",
            Glyph.VOLUME,
            ChartHue.PLUM,
            caption = "${system.label} problems tried and sent · ${period.label}",
        ) {
            if (summary.distribution.isEmpty()) Text("No ${system.label} problems in this period.")
            else org.racedaydreams.coach.climbing.GradeDistributionChart(summary.distribution)
        }
    if (charts)
        ExpressiveSection(
            "Hardest send by week",
            Glyph.TREND,
            ChartHue.PLUM,
            caption = "${system.label} · ${period.label} · this week in progress",
        ) {
            if (summary.progression.none { it.highestSend != null })
                Text("Send a graded problem to see your progression.")
            else
                org.racedaydreams.coach.climbing.GradeProgressionChart(
                    summary.progression,
                    system,
                    friendlyDate,
                )
        }
    if (openBouldering != null)
        OutlinedButton(
            onClick = openBouldering,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Open bouldering sessions")
        }
}

/** A useful empty state: what is missing, what to do, and what will appear once it exists. */
@Composable
internal fun ProgressEmptyState(glyph: Glyph, title: String, action: String, promise: String) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colours.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("progress-empty-state"),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        ) {
            Box(
                Modifier.size(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Discipline.PROGRESS.container())
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(glyph, Discipline.PROGRESS.onContainer(), 24.dp)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(action, style = MaterialTheme.typography.bodyLarge)
            Text(
                promise,
                style = MaterialTheme.typography.bodyMedium,
                color = colours.onSurfaceVariant,
            )
        }
    }
}
