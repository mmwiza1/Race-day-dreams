package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.racedaydreams.domain.activity.ActivitySources
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.time.LocalDate

/*
 * 0.31.1: the running week. Every figure comes from DashboardAnalytics; nothing is calculated here.
 */

/** What stopped runs from adding distance, or null when every run did. */
internal fun distanceGapText(gaps: DashboardAnalytics.DistanceGaps): String? {
    fun has(count: Int) = if (count == 1) "has" else "have"
    val parts =
        listOfNotNull(
            gaps.notSupplied
                .takeIf { it > 0 }
                ?.let {
                    "${plural(it, "run")} ${has(it)} no distance from the app, watch or entry that added ${if (it == 1) "it" else "them"}."
                },
            gaps.incompleteGps
                .takeIf { it > 0 }
                ?.let { "${plural(it, "run")} ${has(it)} no distance because GPS was incomplete." },
            gaps.implausible
                .takeIf { it > 0 }
                ?.let {
                    "${plural(it, "imported run")} ${has(it)} a distance too long for ${if (it == 1) "its" else "their"} time, so it is left out."
                },
        )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
}

/** "Recorded on 2 of 3 runs", so an average or total from part of the period says so. */
internal fun runCoverage(measured: Int, runs: Int): String =
    if (measured >= runs) "Recorded on every run"
    else "Recorded on $measured of ${plural(runs, "run")}"

/** Distance so far against the plan's week, only when the plan gives a real distance. */
@Composable
internal fun PlannedDistance(
    planned: DashboardAnalytics.PlannedWeek?,
    distance: (Double) -> String,
    friendlyDate: (LocalDate) -> String,
) {
    val target = planned?.targetMetres?.takeIf { it > 0.0 } ?: return
    val metres = planned.metres
    val share = metres / target
    Column(
        Modifier.fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .testTag("week-planned-distance"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "${distance(metres)} of ${distance(target)} planned this week · ${(share * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium,
        )
        planned.since?.let {
            Text(
                "Your plan began on ${friendlyDate(it)}. Runs before that are not counted here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val tones = chartAccent(ChartHue.BLUE)
        LinearProgressIndicator(
            progress = { share.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
            color = tones.strong,
            trackColor = tones.soft.copy(alpha = 0.25f),
            drawStopIndicator = {},
        )
    }
}

/** Monday to Sunday, one bar a day. Days to come are empty; a run without distance is marked. */
@Composable
internal fun RunningWeekChart(
    running: DashboardAnalytics.Running,
    imperial: Boolean,
    distance: (Double) -> String,
    friendlyDate: (LocalDate) -> String,
) =
    ExpressiveSection(
        "Day by day",
        Glyph.CALENDAR,
        ChartHue.BLUE,
        caption = "Distance each day, ${if (imperial) "miles" else "kilometres"}",
    ) {
        val days = running.weekByDay
        val data =
            days.map { day ->
                val metres = day.distanceMetres
                BarDatum(
                    friendlyDate(day.date),
                    WeekAtAGlance.weekday(day.date),
                    metres,
                    when {
                        day.upcoming -> "Still to come"
                        day.runs == 0 -> "No run"
                        metres == null -> "Distance not recorded"
                        else -> distance(metres)
                    },
                    if (day.runs > 0) plural(day.runs, "run") else null,
                    upcoming = day.upcoming,
                )
            }
        SelectableBars(
            data,
            "Distance each day this week. " +
                data.filter { !it.upcoming }.joinToString(". ") { "${it.label}: ${it.valueText}" } +
                ".",
            ChartHue.BLUE,
            "running-week-chart",
            distance,
            height = 112.dp,
            // Today, not the last day with a run: the chart opens on where the week has got to.
            initial = days.indexOfLast { !it.upcoming },
        )
        distanceGapText(running.weekToDate.distanceGaps)?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("distance-gaps"),
            )
        }
    }

/** The runs behind a week's figures, one tap from each run. */
@Composable
internal fun WeekRunsSection(
    title: String,
    hue: ChartHue,
    runs: List<Pair<LocalDate, PhysicalRunSessions.Session>>,
    heart: Boolean,
    distance: (Double) -> String,
    friendlyDate: (LocalDate) -> String,
    openRun: (String) -> Unit,
    seeAll: (() -> Unit)?,
) {
    SectionLabel(
        title,
        Glyph.LIST,
        hue,
        trailing = seeAll?.let { { TextButton(onClick = it) { Text("See all") } } },
    )
    Panel(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.testTag("week-runs")) {
            if (runs.isEmpty())
                Text(
                    "No runs recorded in this week.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            runs.forEach { (date, session) ->
                val run = session.counted
                val metres = DashboardAnalytics.countedDistance(run)
                DashboardRow(
                    title = friendlyDate(date),
                    detail =
                        ActivitySources.friendly(run.source()) +
                            if (session.duplicates.isNotEmpty())
                                " · also from ${plural(session.duplicates.size, "other source")}"
                            else "",
                    value =
                        if (heart)
                            run.averageHeartRate()?.let { "${it.roundToInt()} bpm" }
                                ?: "No heart rate"
                        else metres?.let(distance) ?: "No distance",
                    secondary =
                        if (heart)
                            run.averageHeartRate()?.let { _ ->
                                "average" +
                                    (run.maxHeartRate()?.let { " · max ${it.roundToInt()}" } ?: "")
                            }
                        else if (metres == null && run.distanceMetres() != null)
                            "Too far for its time"
                        else null,
                    onClick = { openRun(run.id()) },
                )
            }
        }
    }
}
