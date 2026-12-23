@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.datetime.TimeZone
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.presentation.StrengthCoachingNotes
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** Existing Progress destinations; each platform shows the ones it supports. */
enum class ProgressLink(val title: String, val summary: String) {
    HISTORY("Run history", "Every recorded run, newest first"),
    TRENDS("Training trends", "Distance, pace and time by week"),
    PBS("Running PBs", "Ranked results and recorded pace"),
    WEEKLY_REVIEW("Weekly coaching review", "Evidence and your decisions"),
    MILESTONES("Recorded milestones", "Running and strength evidence"),
    BODY_WEIGHT("Body weight", "Recorded measurements"),
    BODY_GUIDANCE("Body & protein guidance", "Optional, source-labelled"),
    STRENGTH_ANALYTICS("Strength analytics", "Working sets and muscle areas"),
}

/** Existing Strength destinations; each platform shows the ones it supports. */
enum class StrengthLink(val title: String, val summary: String) {
    GYM_NOW("Gym now", "Start a planned or spontaneous workout"),
    LOG("Log workout", "Record what you actually did"),
    PROGRAMME("Gym programme", "Your strength programme"),
    ANALYTICS("Strength trends", "Working sets and exercise frequency"),
    PBS("PBs & progression", "Recorded bests and history"),
    MILESTONES("Recorded milestones", "Recognition from genuine training"),
    HISTORY("Workout history", "Every recorded strength session"),
    EXERCISES("Exercises", "Search, favourite and manage"),
    RECOVERY("Recovery & training balance", "Optional guidance"),
    BOULDERING("Bouldering", "Log climbs, grades and sends"),
}

@Composable
fun SharedProgressDashboard(
    state: CoachUiState,
    presentation: HomePresentation,
    dateAt: (Instant) -> LocalDate,
    links: List<ProgressLink>,
    openRun: (String) -> Unit,
    asOf: Instant? = null,
    openWorkout: ((String) -> Unit)? = null,
    climbing: List<org.racedaydreams.domain.climbing.ClimbingSession> = emptyList(),
    climbingGradeSystem: org.racedaydreams.domain.climbing.GradeSystem =
        org.racedaydreams.domain.climbing.GradeSystem.V_SCALE,
    climbingScales: org.racedaydreams.domain.climbing.GymScales =
        org.racedaydreams.domain.climbing.GymScales(),
    openBouldering: (() -> Unit)? = null,
    /** Opens an exercise's Progress page; null hides those links. */
    openExercise: ((String) -> Unit)? = null,
    open: (ProgressLink) -> Unit,
) = CoachPage {
    val today = presentation.currentDate()
    var periodName by rememberSaveable { mutableStateOf(Period.FOUR_WEEKS.name) }
    val period = Period.valueOf(periodName)
    val overview =
        remember(state.activities, today, period, dateAt, TimeZone.currentSystemDefault().id) {
            DashboardAnalytics.running(state.activities, today, period, dateAt)
        }
    val planned = state.currentPlan?.plan()?.workouts() ?: state.plannedWorkouts
    val completion =
        remember(planned, state.activities, state.workoutDecisions, today, period) {
            DashboardAnalytics.planCompletion(
                planned,
                state.activities,
                state.workoutDecisions,
                overview.window,
                today,
            )
        }
    val distance = presentation.distance
    val imperial = DisplayUnits.imperial(state)
    val focus = state.primaryFocus
    var exerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    val unit = state.massUnit
    fun mass(kilograms: Double) =
        "${presentation.decimal(unit.fromKilograms(kilograms))} ${unit.name.lowercase()}"

    val sameDays = overview.sameDaysLastWeek
    val sameDaysDistance = sameDays.distanceMetres
    val comparison =
        "Same days last week: " +
            when {
                sameDays.runs == 0 -> "no runs"
                sameDaysDistance == null -> "distance unavailable"
                else ->
                    distance(sameDaysDistance) +
                        (overview.weekToDate.distanceMetres?.let {
                            " (${change(it - sameDaysDistance, distance)})"
                        } ?: "")
            }
    val explorer: @Composable () -> Unit = {
        // Nothing to chart yet: say what will appear rather than drawing an empty chart.
        if (!overview.hasAnyRun())
            ProgressEmptyState(
                Glyph.RUN,
                "No runs yet",
                "Record or import runs to see your trend.",
                "Distance, pace, consistency and your longest run will appear here, week by week, compared with the previous period.",
            )
        else
            RunningTrendExplorer(
                overview.weeklyTrend,
                state.activities,
                today,
                dateAt,
                state.profile?.preferences()?.units() == UnitSystem.IMPERIAL,
                distance,
                presentation.decimal,
                presentation.paceSeconds,
                presentation.shortDate,
                presentation.friendlyDate,
                comparison,
                openRun,
                if (ProgressLink.HISTORY in links) ({ open(ProgressLink.HISTORY) }) else null,
                if (ProgressLink.TRENDS in links) ({ open(ProgressLink.TRENDS) }) else null,
            )
    }
    // The period's distance leads, with its change against the equivalent previous period.
    val runningHeadline: @Composable () -> Unit = {
        val current = overview.current
        val currentDistance = current.distanceMetres
        val previousDistance = overview.previous.distanceMetres
        val previousNote =
            when {
                !overview.comparable -> "no earlier ${period.label} to compare"
                currentDistance != null && previousDistance != null -> null
                else -> "previous ${period.label}: ${plural(overview.previous.runs, "run")}"
            }
        PeriodHeadline(
            "Distance · ${period.label}",
            if (current.runs == 0) "No runs" else currentDistance?.let(distance) ?: "Unavailable",
            listOfNotNull(
                    plural(current.runs, "run"),
                    plural(current.runningDays, "running day"),
                    previousNote,
                )
                .joinToString(" · "),
            if (overview.comparable && currentDistance != null && previousDistance != null)
                percentComparison(currentDistance, previousDistance, period)
            else null,
            periodRange(
                overview.window,
                if (overview.comparable) overview.previousWindow else null,
                presentation.shortDate,
            ),
            "kpi-Distance",
        )
    }
    val runningKpis: @Composable () -> Unit = {
        val current = overview.current
        val previous = overview.previous
        val currentPace = current.movingSecondsPerKm
        val previousPace = previous.movingSecondsPerKm
        // Consistency from the existing weekly series: weeks of the period with a recorded run.
        val weeks = overview.weeklyTrend
        val activeWeeks = weeks.count { it.activityCount() > 0 }
        KpiGrid(
            listOf(
                Kpi(
                    "Average pace",
                    currentPace?.let {
                        "${presentation.paceSeconds(DisplayUnits.pace(it, imperial))} /${DisplayUnits.distanceUnit(imperial)}"
                    } ?: "Not enough data",
                    // An average from part of the period says how many runs qualified.
                    when {
                        current.pacedRuns == 0 -> "Needs distance and moving time"
                        current.pacedRuns < current.runs ->
                            "Moving pace · based on ${current.pacedRuns} of ${plural(current.runs, "run")}"
                        else -> "Moving pace · ${plural(current.runs, "run")}"
                    },
                    comparison =
                        if (overview.comparable && currentPace != null && previousPace != null) {
                            // Shown in the person's unit; a faster or slower average is a change,
                            // not a verdict, because run mix and intent vary between periods.
                            val unit = DisplayUnits.distanceUnit(imperial)
                            val change =
                                kotlin.math
                                    .round(
                                        DisplayUnits.pace(currentPace, imperial) -
                                            DisplayUnits.pace(previousPace, imperial)
                                    )
                                    .toInt()
                            val direction = change.compareTo(0)
                            val amount =
                                "${if (change > 0) "+" else "−"}${presentation.paceSeconds(kotlin.math.abs(change).toDouble())}"
                            Comparison(
                                if (change == 0) "Level with previous ${period.label}"
                                else
                                    "$amount per ${if (imperial) "mile" else "kilometre"} vs previous ${period.label}",
                                direction,
                                null,
                                if (change == 0) "Level" else "$amount /$unit",
                            )
                        } else null,
                ),
                Kpi(
                    "Longest run",
                    current.longestMetres?.let(distance) ?: "No runs",
                    current.longestDate?.let { presentation.shortDate(it) } ?: period.label,
                    current.longestActivityId?.let { id -> { openRun(id) } },
                    comparison =
                        current.longestMetres?.let { now ->
                            previous.longestMetres
                                ?.takeIf { overview.comparable }
                                ?.let { percentComparison(now, it, period) }
                        },
                ),
                Kpi(
                    "Consistency",
                    if (weeks.isEmpty()) "No weeks" else "$activeWeeks / ${weeks.size}",
                    "Weeks with at least one run",
                ),
                Kpi(
                    "Plan completion",
                    if (completion.due > 0) "${completion.completed} / ${completion.due}"
                    else "Nothing due",
                    buildList {
                            add(
                                if (completion.due > 0) "Planned runs due"
                                else "No planned runs due"
                            )
                            if (completion.skipped > 0) add("${completion.skipped} skipped")
                        }
                        .joinToString(" · "),
                ),
            )
        )
    }
    val runningLinks = listOf(ProgressLink.TRENDS, ProgressLink.PBS, ProgressLink.WEEKLY_REVIEW)
    val bodyLinks =
        listOf(ProgressLink.MILESTONES, ProgressLink.BODY_WEIGHT, ProgressLink.BODY_GUIDANCE)
    val strengthLinks = listOf(ProgressLink.STRENGTH_ANALYTICS)

    // Tabs per discipline (Strava/Garmin-style). The person's focus opens first; every analytic
    // stays one tab away. Without strength data (no asOf), Progress is running-only, as before.
    val tabs =
        when {
            asOf == null -> emptyList()
            focus == org.racedaydreams.domain.settings.PrimaryFocus.HYBRID ->
                listOf(ProgressTab.OVERVIEW, ProgressTab.RUNNING, ProgressTab.STRENGTH)
            focus == org.racedaydreams.domain.settings.PrimaryFocus.STRENGTH ->
                listOf(ProgressTab.STRENGTH, ProgressTab.RUNNING)
            else -> listOf(ProgressTab.RUNNING, ProgressTab.STRENGTH)
        } +
            if (asOf != null && climbing.isNotEmpty()) listOf(ProgressTab.BOULDERING)
            else emptyList()
    var tabName by rememberSaveable(tabs) { mutableStateOf(tabs.firstOrNull()?.name) }
    val tab = tabName?.let { ProgressTab.valueOf(it) } ?: ProgressTab.RUNNING
    // The page accent identifies Progress. The charts retain their own metric colours.
    CompactScreenHeader(
        Discipline.PROGRESS,
        when (tab) {
            ProgressTab.STRENGTH -> Glyph.DUMBBELL
            ProgressTab.BOULDERING -> Glyph.PEAK
            else -> Glyph.TREND
        },
        eyebrow = if (tabs.size > 1) tab.label else "Running",
        title = "Progress",
    )
    if (tabs.size > 1) ProgressTabs(tabs, tab) { tabName = it.name }
    val moreLinks =
        when (tab) {
            ProgressTab.STRENGTH ->
                listOf(
                    ProgressLinkGroup.STRENGTH to strengthLinks,
                    ProgressLinkGroup.RUNNING to listOf(ProgressLink.HISTORY) + runningLinks,
                    ProgressLinkGroup.BODY to bodyLinks,
                )
            else ->
                listOf(
                    ProgressLinkGroup.RUNNING to runningLinks,
                    ProgressLinkGroup.BODY to bodyLinks,
                    ProgressLinkGroup.STRENGTH to strengthLinks,
                )
        }
    val strengthRecords: (() -> Unit)? =
        if (ProgressLink.STRENGTH_ANALYTICS in links) ({ open(ProgressLink.STRENGTH_ANALYTICS) })
        else null
    val periodSelector: @Composable () -> Unit = {
        PeriodSelector(period, Discipline.PROGRESS) { periodName = it.name }
    }
    when (tab) {
        // Strength (V3): exercise progression with actual lifts first, then volume, workload,
        // supporting figures and recent workouts.
        // 0.25 Part 8F.3: historical strength analytics from the shared snapshot, with its own
        // reporting periods (including this week and all history).
        ProgressTab.STRENGTH -> {
            var rangeName by rememberSaveable {
                mutableStateOf(StrengthReport.Range.TWELVE_WEEKS.name)
            }
            val range = StrengthReport.Range.valueOf(rangeName)
            val snapshot = rememberStrengthSnapshot(state, today, requireNotNull(asOf))
            val report = snapshot?.let { rememberStrengthReport(it, today, range) }
            val format =
                StrengthFormat(
                    unit,
                    presentation.shortDate,
                    presentation.friendlyDate,
                    presentation.decimal,
                )
            StrengthRangeSelector(range, StrengthReport.Range.entries, Discipline.PROGRESS) {
                rangeName = it.name
            }
            if (snapshot == null || report == null) AnalyticsLoading()
            else if (snapshot.workouts.isEmpty())
                ProgressEmptyState(
                    Glyph.DUMBBELL,
                    "No strength workouts yet",
                    "Log a workout or start Gym now from the Strength tab.",
                    "Volume, PBs, muscles trained and movement balance will build up here.",
                )
            else {
                SectionLabel(
                    "At a glance",
                    Glyph.DUMBBELL,
                    ChartHue.PLUM,
                    if (report.comparable())
                        "${range.label} · compared with ${previousLabel(range)}"
                    else "${range.label} · recorded",
                )
                StrengthReportKpis(report, format, strengthRecords)
                StrengthTrendCard(report, format)
                StrengthProgressionCard(report, format, openExercise)
                AchievementsCard(
                    "PB history",
                    report.achievements,
                    format,
                    openExercise,
                    limit = 5,
                    seeAll = strengthRecords,
                )
                VolumeByExerciseCard(report, format, openExercise)
                MuscleCoverageCard(report, "Muscle training", compare = true)
                MovementBalanceCard(report)
                ReportRecentWorkouts(report, format, null, openWorkout)
            }
        }
        // Hybrid: one split summary, then the running chart, then both sets of figures.
        ProgressTab.OVERVIEW -> {
            val strength = rememberStrengthPeriod(state, today, requireNotNull(asOf), period, null)
            SplitSummary(state, overview, today, dateAt, presentation, climbing)
            periodSelector()
            // Each discipline at the same depth: a headline or figures and its main evidence.
            // Running's detailed figures stay on its own tab so it does not dominate.
            SectionLabel("Running", Glyph.RUN, ChartHue.BLUE, "${period.label} · recorded")
            runningHeadline()
            explorer()
            SectionLabel("Strength", Glyph.DUMBBELL, ChartHue.PLUM, "${period.label} · recorded")
            StrengthKpis(strength, strengthRecords)
            RecentWorkoutsCard(strength, presentation.friendlyDate, ::mass, null, openWorkout)
            if (climbing.isNotEmpty()) {
                SectionLabel("Bouldering", Glyph.PEAK, ChartHue.PLUM, "${period.label} · recorded")
                BoulderingProgress(
                    climbing,
                    today,
                    period,
                    climbingGradeSystem,
                    climbingScales,
                    presentation.shortDate,
                    presentation.friendlyDate,
                    openBouldering,
                    charts = false,
                )
            }
        }
        // Running: the period's distance and its change, the weekly chart with the week's runs as
        // its drill-down, then the supporting figures.
        ProgressTab.RUNNING -> {
            periodSelector()
            runningHeadline()
            explorer()
            SectionLabel(
                "At a glance",
                Glyph.RUN,
                ChartHue.BLUE,
                "${period.label} · changes compare with the previous ${period.label}",
            )
            runningKpis()
        }
        ProgressTab.BOULDERING -> {
            periodSelector()
            BoulderingProgress(
                climbing,
                today,
                period,
                climbingGradeSystem,
                climbingScales,
                presentation.shortDate,
                presentation.friendlyDate,
                openBouldering,
            )
        }
    }
    ProgressDrillDowns(
        moreLinks
            .map { (group, items) -> group to items.filter { it in links } }
            .filter { it.second.isNotEmpty() },
        open,
    )
}

internal enum class ProgressTab(val label: String) {
    OVERVIEW("Overview"),
    RUNNING("Running"),
    // Not "Strength": that exact label belongs to the bottom navigation destination.
    STRENGTH("Strength"),
    BOULDERING("Bouldering"),
}

@Composable
private fun ProgressTabs(
    tabs: List<ProgressTab>,
    selected: ProgressTab,
    choose: (ProgressTab) -> Unit,
) {
    val scrolling = tabs.size > 3
    val content: @Composable () -> Unit = {
        tabs.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { choose(tab) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("progress-tab-${tab.name}"),
                text = {
                    Text(
                        tab.label,
                        maxLines = if (scrolling) 1 else 2,
                        // Read as "Strength training" so it is distinct from the Strength
                        // destination in the bottom navigation.
                        modifier =
                            if (tab == ProgressTab.STRENGTH)
                                Modifier.clearAndSetSemantics {
                                    text = AnnotatedString("Strength training")
                                }
                            else Modifier,
                    )
                },
            )
        }
    }
    // Four disciplines do not fit side by side with full labels, so they scroll.
    if (scrolling)
        ScrollableTabRow(
            selectedTabIndex = tabs.indexOf(selected).coerceAtLeast(0),
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 0.dp,
        ) {
            content()
        }
    else
        TabRow(
            selectedTabIndex = tabs.indexOf(selected).coerceAtLeast(0),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            content()
        }
}

/**
 * Hybrid summary without stacked cards: running and strength this week side by side on one
 * borderless panel, from the existing week-to-date running summary and recorded strength sessions.
 */
@Composable
private fun SplitSummary(
    state: CoachUiState,
    overview: DashboardAnalytics.Running,
    today: LocalDate,
    dateAt: (Instant) -> LocalDate,
    presentation: HomePresentation,
    climbing: List<org.racedaydreams.domain.climbing.ClimbingSession> = emptyList(),
) {
    val start = WeekAtAGlance.weekStart(today)
    val dates =
        remember(state.strengthSessions) { state.strengthSessions.map { dateAt(it.startedAt()) } }
    val workouts =
        dates.count {
            it.toEpochDay() >= start.toEpochDay() && it.toEpochDay() <= today.toEpochDay()
        }
    val week = overview.weekToDate
    val running: @Composable (Modifier) -> Unit = { modifier ->
        SummaryColumn(
            Discipline.RUNNING,
            Glyph.RUN,
            "Running this week",
            // A compact count only: the chart directly below owns the large weekly figure.
            if (week.runs == 0) "No runs" else plural(week.runs, "run"),
            state.activities
                .map { ActivityDates.localDate(it, dateAt) }
                .filter { it.toEpochDay() <= today.toEpochDay() }
                .maxByOrNull { it.toEpochDay() }
                ?.let { "Last: ${presentation.shortDate(it)}" } ?: "No runs recorded",
            modifier.testTag("progress-running-summary"),
            compact = climbing.isNotEmpty(),
        )
    }
    val strength: @Composable (Modifier) -> Unit = { modifier ->
        SummaryColumn(
            Discipline.STRENGTH,
            Glyph.DUMBBELL,
            "Strength this week",
            if (workouts == 0) "None yet" else plural(workouts, "workout"),
            dates
                .filter { it.toEpochDay() <= today.toEpochDay() }
                .maxByOrNull { it.toEpochDay() }
                ?.let { "Last: ${presentation.shortDate(it)}" } ?: "No workouts recorded",
            modifier.testTag("progress-strength-hero"),
            compact = climbing.isNotEmpty(),
        )
    }
    // Climbers see bouldering alongside, with the same count and last date.
    val climbs = climbing.map { it.date() }.filter { it.toEpochDay() <= today.toEpochDay() }
    val climbedThisWeek = climbs.count { it.toEpochDay() >= start.toEpochDay() }
    val bouldering: (@Composable (Modifier) -> Unit)? =
        if (climbing.isEmpty()) null
        else
            { modifier ->
                SummaryColumn(
                    Discipline.BOULDERING,
                    Glyph.PEAK,
                    "Climbing this week",
                    if (climbedThisWeek == 0) "None yet" else plural(climbedThisWeek, "session"),
                    climbs
                        .maxByOrNull { it.toEpochDay() }
                        ?.let { "Last: ${presentation.shortDate(it)}" } ?: "No sessions recorded",
                    modifier.testTag("progress-bouldering-summary"),
                    compact = true,
                )
            }
    // One borderless panel holds both disciplines at the same depth, as Home's hybrid day does:
    // the same glyph disc, label, figure and last date for each, in its discipline colour.
    // Side by side on phones; stacked at very large text so neither figure is squeezed.
    val large = LocalDensity.current.fontScale >= 1.5f
    val figures =
        listOfNotNull(
            if (week.runs == 0) "No runs" else plural(week.runs, "run"),
            if (workouts == 0) "None yet" else plural(workouts, "workout"),
            (if (climbedThisWeek == 0) "None yet" else plural(climbedThisWeek, "session")).takeIf {
                bouldering != null
            },
        )
    Panel(
        Modifier.testTag("progress-hybrid-summary"),
        contentPadding = PaddingValues(vertical = 20.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // The words that must stay whole are the count, its unit and the discipline.
            val column = maxWidth / figures.size - (if (figures.size > 2) 24.dp else 40.dp) - 1.dp
            val whole =
                wordsFit(
                    column,
                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    figures,
                ) &&
                    wordsFit(
                        column,
                        MaterialTheme.typography.labelLarge,
                        listOf("Running", "Strength") +
                            if (figures.size > 2) listOf("Climbing") else emptyList(),
                    )
            if (large || !whole)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    running(Modifier.fillMaxWidth())
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    strength(Modifier.fillMaxWidth())
                    if (bouldering != null) {
                        HorizontalDivider(
                            Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        bouldering(Modifier.fillMaxWidth())
                    }
                }
            else
                Row(Modifier.height(IntrinsicSize.Min)) {
                    running(Modifier.weight(1f))
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    strength(Modifier.weight(1f))
                    if (bouldering != null) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        bouldering(Modifier.weight(1f))
                    }
                }
        }
    }
}

@Composable
private fun SummaryColumn(
    discipline: Discipline,
    glyph: Glyph,
    label: String,
    value: String,
    detail: String,
    modifier: Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier.padding(horizontal = if (compact) 12.dp else 20.dp).semantics(
            mergeDescendants = true
        ) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Decorative: the label names the discipline.
        Box(
            Modifier.size(36.dp)
                .background(discipline.accent(), CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph, discipline.onAccent(), 20.dp)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = discipline.accent(),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Scheduled programme sessions and those completed, using the calendar's gym link rules. */
internal fun programmeSchedule(s: CoachUiState): Pair<List<Pair<String, LocalDate>>, Set<String>>? {
    val sessions =
        s.authoredGymProgramme?.workouts()?.map { it.id() to it.date() }
            ?: s.gymProgramme?.sessions()?.map { it.id() to it.date() }
            ?: return null
    return sessions to programmeLinks(s).keys
}

/**
 * The recorded workout for each planned session of the current strength programme. A link to
 * another programme, a later version or a deleted workout does not count, as on Home.
 */
internal fun programmeLinks(s: CoachUiState): Map<String, String> {
    val authored = s.authoredGymProgramme
    val (id, version) =
        if (authored != null) authored.id() to authored.revision()
        else s.gymProgramme?.let { it.id() to it.version() } ?: return emptyMap()
    val recorded = s.strengthSessions.map { it.id() }.toSet()
    return s.gymLinks.values
        .filter { link ->
            val linked =
                link
                    .versionKey()
                    .takeIf { it.startsWith("$id:v") }
                    ?.removePrefix("$id:v")
                    ?.toIntOrNull()
            link.actualSessionId() in recorded && linked != null && linked in 1..version
        }
        .associate { it.prescribedSessionId() to it.actualSessionId() }
}

/** The recorded strength overview and programme completion for one period, shared by tabs. */
internal class StrengthPeriod(
    val period: Period,
    val overview: DashboardAnalytics.Strength,
    val programme: DashboardAnalytics.PlanCompletion?,
)

@Composable
internal fun rememberStrengthPeriod(
    state: CoachUiState,
    today: LocalDate,
    asOf: Instant,
    period: Period,
    exerciseId: String?,
): StrengthPeriod {
    val overview =
        remember(state.strengthSessions, today, asOf, period, exerciseId) {
            DashboardAnalytics.strength(state.strengthSessions, today, asOf, period, exerciseId)
        }
    val schedule =
        remember(
            state.authoredGymProgramme,
            state.gymProgramme,
            state.gymLinks,
            state.strengthSessions,
        ) {
            programmeSchedule(state)
        }
    val programme =
        schedule?.let { (scheduled, completed) ->
            DashboardAnalytics.programmeCompletion(scheduled, completed, overview.window, today)
        }
    return StrengthPeriod(period, overview, programme)
}

@Composable
internal fun StrengthKpis(data: StrengthPeriod, openRecords: (() -> Unit)?) {
    val overview = data.overview
    val period = data.period
    val programme = data.programme
    // Piece 2: plain answers first — what was done, what improved — then the programme.
    KpiGrid(
        listOf(
            Kpi("Workouts", overview.workouts.toString(), "Recorded · ${period.label}"),
            Kpi(
                "Working sets",
                overview.workingSets.toString(),
                overview.previousWorkingSets?.let {
                    "${signed(overview.workingSets - it)} vs previous ${period.label}"
                } ?: "No earlier ${period.label} to compare",
                comparison =
                    overview.previousWorkingSets?.let {
                        percentComparison(overview.workingSets.toDouble(), it.toDouble(), period)
                    },
            ),
            Kpi(
                "New records",
                overview.recordImprovements.toString(),
                "Recorded bests improved",
                openRecords,
            ),
            Kpi(
                "Programme",
                when {
                    programme == null -> "None"
                    programme.due == 0 -> "Nothing due"
                    else -> "${programme.completed} / ${programme.due}"
                },
                if (programme == null) "No gym programme scheduled"
                else "Scheduled sessions completed",
            ),
        )
    )
}

@Composable
internal fun RecentWorkoutsCard(
    data: StrengthPeriod,
    friendlyDate: (LocalDate) -> String,
    mass: (Double) -> String,
    seeAll: (() -> Unit)?,
    openWorkout: ((String) -> Unit)?,
) =
    ExpressiveSection(
        "Recent workouts",
        Glyph.LIST,
        ChartHue.PLUM,
        trailing = seeAll?.let { { TextButton(onClick = it) { Text("See all") } } },
    ) {
        if (data.overview.recentWorkouts.isEmpty()) Text("No strength workouts recorded yet.")
        for (workout in data.overview.recentWorkouts) {
            DashboardRow(
                title =
                    workout.exerciseNames.take(3).joinToString(", ") +
                        if (workout.exerciseNames.size > 3) " +${workout.exerciseNames.size - 3}"
                        else "",
                detail =
                    "${friendlyDate(workout.date)} · ${plural(workout.workingSets, "working set")}",
                // Piece 2: an actual set lifted (weight × reps), never a load × repetitions total.
                value = "",
                secondary =
                    workout.topSet?.let {
                        "Top set: ${it.exerciseName} · ${mass(it.kilograms)} × ${it.reps}"
                    },
                onClick = openWorkout?.let { open -> { open(workout.sessionId) } },
            )
        }
    }

@Composable
fun SharedStrengthDashboard(
    state: CoachUiState,
    today: LocalDate,
    asOf: Instant,
    shortDate: (LocalDate) -> String,
    friendlyDate: (LocalDate) -> String,
    decimal: (Double) -> String,
    links: List<StrengthLink>,
    open: (StrengthLink) -> Unit,
    openWorkout: (String) -> Unit,
    climbing: List<org.racedaydreams.domain.climbing.ClimbingSession> = emptyList(),
    climbingDraft: Boolean = false,
    gradeSystem: org.racedaydreams.domain.climbing.GradeSystem =
        org.racedaydreams.domain.climbing.GradeSystem.V_SCALE,
    climbingScales: org.racedaydreams.domain.climbing.GymScales =
        org.racedaydreams.domain.climbing.GymScales(),
    /** Opens an exercise's Progress page; null hides those links. */
    openExercise: ((String) -> Unit)? = null,
) = CoachPage {
    // 0.25 Part 8F.2: an action-oriented dashboard. What is next, what was trained and how it
    // went, where the work went, what to consider, then recent PBs and workouts. Every figure is
    // from one analytics snapshot shared with Progress and the exercise pages.
    var rangeName by rememberSaveable { mutableStateOf(StrengthReport.Range.FOUR_WEEKS.name) }
    val range = StrengthReport.Range.valueOf(rangeName)
    // 0.25 Part 8G (F25-33): null while a large history is analysed off the main thread.
    val snapshot = rememberStrengthSnapshot(state, today, asOf)
    val report = snapshot?.let { rememberStrengthReport(it, today, range) }
    val format = StrengthFormat(state.massUnit, shortDate, friendlyDate, decimal)
    val schedule =
        remember(
            state.authoredGymProgramme,
            state.gymProgramme,
            state.gymLinks,
            state.strengthSessions,
        ) {
            programmeSchedule(state)
        }
    val next =
        remember(schedule, today) {
            StrengthCoachingNotes.nextSession(
                state.authoredGymProgramme,
                state.gymProgramme,
                schedule?.second.orEmpty(),
                today,
            )
        }
    val hybrid = state.currentPlan != null || state.plannedWorkouts.isNotEmpty()
    val notes =
        remember(snapshot, today, state.plannedWorkouts, hybrid) {
            snapshot?.let { StrengthCoachingNotes.notes(it, today, state.plannedWorkouts, hybrid) }
        }
    val last = snapshot?.workouts?.maxByOrNull { it.date.toEpochDay() }
    // Hero: the tab's identity, one line of context from recorded workouts, Gym now as the
    // primary action and the two other frequent jobs as quieter secondary actions.
    ScreenHero(
        Discipline.STRENGTH,
        Glyph.DUMBBELL,
        eyebrow = "Strength training",
        title = "Strength",
        supporting =
            last?.let { "Last workout ${friendlyDate(it.date)}" }
                ?: "Start a workout or log one you've done.",
        primary =
            if (StrengthLink.GYM_NOW in links)
                StrengthLink.GYM_NOW.title to { open(StrengthLink.GYM_NOW) }
            else null,
        secondary =
            // UX26-026: the exercise library is one tap away, beside the programme.
            listOf(StrengthLink.LOG, StrengthLink.PROGRAMME, StrengthLink.EXERCISES)
                .filter { it in links }
                .map { link -> link.title to { open(link) } },
    )

    NextStrengthSessionCard(next, schedule != null, today, format, links, open)

    if (snapshot == null || report == null) {
        SectionLabel("Your training", Glyph.DUMBBELL, ChartHue.PLUM, range.label)
        AnalyticsLoading()
    } else if (last == null) {
        ProgressEmptyState(
            Glyph.DUMBBELL,
            "Your strength training will show here",
            "Start Gym now or log a workout you've already done.",
            "You'll see workouts, working sets, muscles trained and new PBs.",
        )
    } else {
        SectionLabel(
            "Your training",
            Glyph.DUMBBELL,
            ChartHue.PLUM,
            if (report.comparable()) "${range.label} · compared with ${previousLabel(range)}"
            else "${range.label} · recorded",
        )
        StrengthRangeSelector(
            range,
            listOf(
                StrengthReport.Range.WEEK,
                StrengthReport.Range.FOUR_WEEKS,
                StrengthReport.Range.TWELVE_WEEKS,
            ),
            Discipline.STRENGTH,
        ) {
            rangeName = it.name
        }
        StrengthReportKpis(
            report,
            format,
            if (StrengthLink.PBS in links) ({ open(StrengthLink.PBS) }) else null,
        )
        MuscleCoverageCard(report, "Muscles trained", compare = false)
        notes?.let { CoachingNotesCard(it) }
        AchievementsCard(
            "Recent PBs",
            report.achievements,
            format,
            openExercise,
            limit = 4,
            seeAll = if (StrengthLink.PBS in links) ({ open(StrengthLink.PBS) }) else null,
        )
        ReportRecentWorkouts(
            report,
            format,
            if (StrengthLink.HISTORY in links) ({ open(StrengthLink.HISTORY) }) else null,
            openWorkout,
        )
    }
    val period =
        if (range == StrengthReport.Range.TWELVE_WEEKS) Period.TWELVE_WEEKS else Period.FOUR_WEEKS

    // Bouldering stays separate from lifting metrics. The card is always here, so a first session
    // is as easy to find as the next one (PA26-009).
    if (StrengthLink.BOULDERING in links) {
        val climbs =
            remember(climbing, today, period, gradeSystem) {
                org.racedaydreams.domain.climbing.ClimbingAnalytics.summary(
                    climbing,
                    today,
                    period,
                    gradeSystem,
                )
            }
        val hardest =
            remember(climbs, climbing, climbingScales) {
                org.racedaydreams.domain.climbing.ClimbingAnalytics.report(
                        climbing,
                        climbs,
                        climbingScales.preferred,
                    )
                    .hardest
                    ?: (climbs.highestSend[gradeSystem] ?: climbs.highestSend.values.firstOrNull())
                        ?.label
            }
        Card(
            onClick = { open(StrengthLink.BOULDERING) },
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
            modifier = Modifier.fillMaxWidth().testTag("strength-bouldering-card"),
        ) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(44.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                        .background(Discipline.BOULDERING.container())
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(Glyph.PEAK, Discipline.BOULDERING.onContainer(), 24.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Bouldering",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                    Text(
                        if (climbingDraft) "Unsaved session · tap to resume"
                        else if (climbing.isEmpty()) "Time a session and log your climbs"
                        else
                            "${plural(climbs.sessions, "session")} · ${plural(climbs.sends, "send")}" +
                                (hardest?.let { " · hardest $it" } ?: "") +
                                " · ${period.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.foundation.layout.Box(Modifier.clearAndSetSemantics {}) {
                    GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    MoreDetail(
        listOf(
                "Train" to listOf(StrengthLink.BOULDERING),
                "Records & trends" to
                    listOf(StrengthLink.ANALYTICS, StrengthLink.PBS, StrengthLink.MILESTONES),
                "Recovery" to listOf(StrengthLink.RECOVERY),
            )
            .map { (name, group) -> name to group.filter { it in links } },
        { it.title },
        { it.summary },
        open,
    )
}

internal fun plural(count: Int, noun: String) = "$count $noun${if (count == 1) "" else "s"}"

private fun signed(value: Int) = if (value > 0) "+$value" else value.toString()

private fun change(metres: Double, distance: (Double) -> String): String =
    when {
        abs(metres) < 0.5 -> "no change"
        metres > 0 -> "+${distance(metres)}"
        else -> "−${distance(-metres)}"
    }

private val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private fun weekdaySpan(days: Int) = if (days <= 1) "Mon" else "Mon–${weekdays[days - 1]}"

/**
 * The reporting period. With a [discipline] (Progress and Training trends), the choices are
 * borderless tonal capsules and the selected one takes the discipline's container colour with a
 * checkmark, so the selection never relies on colour alone. Wraps at large text and on narrow
 * screens; every choice stays at least 48 dp tall.
 */
@Composable
internal fun PeriodSelector(selected: Period, discipline: Discipline, select: (Period) -> Unit) {
    // Every screen passes its discipline, so the selected period always carries the checkmark,
    // never colour alone (audit C-09: Strength and Bouldering used a plain chip fallback).
    // One row at normal text on phones; wraps at 150%+ text or on narrow screens.
    TonalPills(
        Period.values().map { it to it.label },
        selected,
        select,
        selectedContainer = discipline.container(),
        selectedContent = discipline.onContainer(),
        unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
        unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
        tag = { "period-${it.name}" },
        modifier = Modifier.semantics { contentDescription = "Reporting period" },
    )
}

internal class Kpi(
    val title: String,
    val value: String,
    val detail: String,
    val onClick: (() -> Unit)? = null,
    val comparison: Comparison? = null,
)

/** Four tiles: two per row on phones, one per row with very large text, four on wide screens. */
@Composable
internal fun KpiGrid(tiles: List<Kpi>) {
    val large = LocalDensity.current.fontScale >= 1.5f
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val figure =
            MaterialTheme.typography.headlineMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold,
            )
        val whole: @Composable (Int) -> Boolean = { count ->
            wordsFit((maxWidth - 12.dp * (count - 1)) / count, figure, tiles.map { it.value })
        }
        val columns =
            when {
                large -> 1
                maxWidth >= 600.dp && whole(4) -> 4
                whole(2) -> 2
                else -> 1
            }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in tiles.chunked(columns)) Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (tile in row) KpiTile(tile, Modifier.weight(1f).fillMaxHeight())
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun KpiTile(tile: Kpi, modifier: Modifier) {
    // Flat figures, not cards: a divider above, the figure leading, label and context receding.
    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            Text(
                tile.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                tile.value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
            Text(
                tile.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            tile.comparison?.let { ComparisonPill(it, compact = true) }
            if (tile.onClick != null)
                Text(
                    "Details ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clearAndSetSemantics {},
                )
        }
    }
    val tagged = modifier.semantics(mergeDescendants = true) {}.testTag("kpi-${tile.title}")
    val click = tile.onClick
    if (click != null)
        Surface(
            onClick = click,
            modifier = tagged.heightIn(min = 48.dp).buttonRole(),
            color = Color.Transparent,
        ) {
            content()
        }
    else Box(tagged) { content() }
}

@Composable
internal fun SectionHeader(title: String, seeAll: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (seeAll != null) TextButton(onClick = seeAll) { Text("See all") }
    }
}

@Composable
internal fun Explainer(label: String, text: String) {
    var shown by rememberSaveable(label) { mutableStateOf(false) }
    TextButton(
        onClick = { shown = !shown },
        modifier = Modifier.semantics { stateDescription = if (shown) "Expanded" else "Collapsed" },
    ) {
        Text(if (shown) "$label ▴" else "$label ▾")
    }
    if (shown) Text(text, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun DashboardRow(
    title: String,
    detail: String,
    value: String,
    secondary: String?,
    onClick: (() -> Unit)?,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp).semantics(
                mergeDescendants = true
            ) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1.4f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            // The value never takes more than its share, so long values wrap instead of
            // squeezing the exercise name into a narrow column.
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                if (value.isNotEmpty())
                    Text(
                        value,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.End,
                    )
                secondary?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                }
            }
        }
    }
    if (onClick != null) Surface(onClick = onClick, color = Color.Transparent) { content() }
    else content()
}

/**
 * One compact card of grouped links instead of a stack of large cards. Group names must differ from
 * the bottom tab names so a tab label is never duplicated on screen.
 */
@Composable
private fun <T> MoreDetail(
    groups: List<Pair<String, List<T>>>,
    title: (T) -> String,
    summary: (T) -> String,
    open: (T) -> Unit,
) {
    val shown = groups.filter { it.second.isNotEmpty() }
    if (shown.isEmpty()) return
    Text(
        "More detail",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    OutlinedCard(Modifier.fillMaxWidth()) {
        shown.forEachIndexed { index, (name, links) ->
            if (index > 0) HorizontalDivider()
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            )
            for (link in links) Surface(
                onClick = { open(link) },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().buttonRole(),
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(title(link), style = MaterialTheme.typography.titleSmall)
                        Text(
                            summary(link),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines =
                                if (LocalDensity.current.fontScale > 1f) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("›", style = MaterialTheme.typography.titleLarge)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun ExerciseSelector(
    options: List<Pair<String, String>>,
    selected: String,
    select: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val name = options.firstOrNull { it.first == selected }?.second ?: ""
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = options.size > 1,
            modifier =
                Modifier.heightIn(min = 48.dp).testTag("exercise-selector").semantics {
                    contentDescription = "Exercise: $name. Choose exercise"
                },
        ) {
            Text(if (options.size > 1) "$name ▾" else name)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for ((id, label) in options) DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                    select(id)
                    expanded = false
                },
            )
        }
    }
}
