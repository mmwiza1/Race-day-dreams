@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.climbing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.racedaydreams.coach.*
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** "1 h 25 min" / "45 min". */
fun climbingTime(seconds: Long): String {
    val minutes = (seconds + 30) / 60
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
}

private fun gradeText(grade: ClimbingGrade?, preferred: GradeSystem): String =
    when {
        grade == null -> "Ungraded"
        grade.system == preferred -> grade.label
        else -> "${grade.label} (≈ ${ClimbingGrade.approximately(grade, preferred).label})"
    }

@Composable
internal fun BackRow(onBack: () -> Unit) {
    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
}

@Composable
internal fun Feedback(state: BoulderingState) {
    val error = state.error
    val message = error ?: state.message ?: return
    val colours = MaterialTheme.colorScheme
    Surface(
        color = if (error != null) colours.errorContainer else Discipline.BOULDERING.container(),
        contentColor =
            if (error != null) colours.onErrorContainer else Discipline.BOULDERING.onContainer(),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            message,
            Modifier.padding(CoachSpace.Related),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Bouldering overview: start or resume a session, period analytics and recent sessions. */
@Composable
fun SharedBoulderingHome(
    model: SharedBoulderingCoordinator,
    today: LocalDate,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    openSession: () -> Unit,
    openDetail: (String) -> Unit,
    openHistory: () -> Unit,
    /** Android shows Back in its app bar; iOS has none, so the page shows its own. */
    appBarBack: Boolean = false,
    openProjects: () -> Unit = {},
    openProject: (String) -> Unit = {},
) = CoachPage {
    val state by model.state.collectAsState()
    LaunchedEffect(model) { model.refresh() }
    var periodName by rememberSaveable { mutableStateOf(Period.FOUR_WEEKS.name) }
    val period = Period.valueOf(periodName)
    val summary =
        remember(state.sessions, today, period, state.gradeSystem) {
            ClimbingAnalytics.summary(state.sessions, today, period, state.gradeSystem)
        }
    if (!appBarBack) BackRow(onBack)
    val draft = state.draft
    // Same composition as the Strength tab: one hero carries starting or resuming a session.
    ScreenHero(
        Discipline.BOULDERING,
        Glyph.PEAK,
        "Climbing",
        "Bouldering",
        when {
            draft != null ->
                "Unsaved session · ${if (draft.live()) "In progress since" else "Logged for"} ${friendlyDate(draft.startedAt.let { org.racedaydreams.domain.time.CalendarDates.atOffset(it, draft.offset) })} · " +
                    plural(draft.problems.size, "problem")
            // Starting is only offered once an interrupted session on this device would be found.
            state.loading -> "Checking for an unsaved session…"
            else -> "Log grades, attempts and sends."
        },
        primary =
            when {
                draft != null -> "Resume session" to openSession
                state.loading -> null
                else ->
                    "Start bouldering session" to
                        {
                            model.startLive()
                            openSession()
                        }
            },
        secondary =
            if (draft == null && !state.loading)
                listOf(
                    "Log a past session" to
                        {
                            model.startPast(today)
                            openSession()
                        }
                )
            else emptyList(),
    )
    Feedback(state)

    PlannedClimbs(model, state, today, friendlyDate, openSession)
    SectionLabel(
        "Projects",
        Glyph.PEAK,
        ChartHue.PLUM,
        trailing = {
            TextButton(onClick = openProjects) {
                Text(if (state.projects.isEmpty()) "Start one" else "See all")
            }
        },
    )
    val active = state.projects.filterNot { it.archived }.sortedByDescending { it.createdAt }
    if (active.isEmpty()) Panel { Text("Follow one problem across sessions until you send it.") }
    else ProjectRows(active.take(3), state, openProject)

    ExpressiveSection(
        "Recent sessions",
        Glyph.LIST,
        ChartHue.PLUM,
        trailing =
            if (state.sessions.isNotEmpty()) {
                { TextButton(onClick = openHistory) { Text("See all") } }
            } else null,
        contentPadding = PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
    ) {
        if (summary.recent.isEmpty())
            Text("No bouldering sessions recorded yet.", Modifier.padding(vertical = 12.dp))
        for (session in summary.recent) SessionRow(session, state.gradeSystem, friendlyDate) {
            openDetail(session.id)
        }
    }

    val highest = summary.highestSend[state.gradeSystem]
    val otherSystem = GradeSystem.values().first { it != state.gradeSystem }
    val otherHighest = summary.highestSend[otherSystem]
    SectionLabel("Your climbing", Glyph.VOLUME, ChartHue.PLUM, period.label)
    PeriodSelector(period, Discipline.BOULDERING) { periodName = it.name }
    Panel {
        KpiGrid(
            listOf(
                Kpi("Sessions", summary.sessions.toString(), period.label),
                Kpi(
                    "Climbing time",
                    if (summary.sessions == 0) "None" else climbingTime(summary.climbingSeconds),
                    "Recorded session time",
                ),
                Kpi(
                    "Problems",
                    summary.problems.toString(),
                    "${plural(summary.attempts, "attempt")} in total",
                ),
                Kpi(
                    "Sends",
                    summary.sends.toString(),
                    "${summary.flashes} ${if (summary.flashes == 1) "flash" else "flashes"} included",
                ),
                Kpi(
                    "Highest send",
                    highest?.label ?: otherHighest?.label ?: "None yet",
                    when {
                        highest != null -> state.gradeSystem.label
                        otherHighest != null -> "${otherSystem.label} (as entered)"
                        else -> "Sent problems with a grade"
                    },
                ),
                Kpi("Flashes", summary.flashes.toString(), "Sent on the first attempt"),
            )
        )
    }

    ExpressiveSection(
        "Grade distribution",
        Glyph.VOLUME,
        ChartHue.PLUM,
        caption = "${state.gradeSystem.label} problems tried · ${period.label}",
    ) {
        if (summary.distribution.isEmpty())
            Text("No ${state.gradeSystem.label} problems in this period.")
        else GradeDistributionChart(summary.distribution)
        val excluded =
            listOfNotNull(
                summary.otherSystemProblems
                    .takeIf { it > 0 }
                    ?.let { "${plural(it, "problem")} graded in ${otherSystem.label}" },
                summary.ungradedProblems
                    .takeIf { it > 0 }
                    ?.let { "${plural(it, "ungraded problem")}" },
            )
        if (excluded.isNotEmpty())
            Text(
                "Not converted or shown here: ${excluded.joinToString(" and ")}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }

    ExpressiveSection(
        "Hardest send by week",
        Glyph.TREND,
        ChartHue.PLUM,
        caption = "${state.gradeSystem.label} · ${period.label} · this week in progress",
    ) {
        if (summary.progression.none { it.highestSend != null })
            Text("Send a graded problem to see your progression.")
        else GradeProgressionChart(summary.progression, state.gradeSystem, friendlyDate)
    }

    ExpressiveSection("Grades", Glyph.LIST, ChartHue.PLUM) {
        GradeSystemChooser(state.gradeSystem) { model.setGradeSystem(it) }
        Text(
            "Grades are always kept as you entered them. Conversions between V-scale and Fontainebleau are approximate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Explainer(
            "How bouldering is counted",
            "Bouldering is recorded separately from weightlifting. Problems are never counted as working sets, used for estimated 1RM or lifting records, or added to muscle-group workload. A send includes flashes; a flash is one successful try at a problem you had not tried before. The app only knows the tries you record: if you tried it another day, choose Sent. Projects never add extra attempts or sends, and problems are never joined because their names or grades match.",
        )
    }
}

@Composable
private fun GradeSystemChooser(selected: GradeSystem, choose: (GradeSystem) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (system in GradeSystem.values()) CoachFilterChip(
            selected = system == selected,
            onClick = { choose(system) },
            label = { Text(system.label) },
            modifier = Modifier.testTag("grade-system-${system.name}"),
        )
    }
}

@Composable
private fun SessionRow(
    session: ClimbingSession,
    preferred: GradeSystem,
    friendlyDate: (LocalDate) -> String,
    open: () -> Unit,
) {
    val hardest =
        session.problems
            .filter { it.sent() && it.grade != null }
            .mapNotNull { it.grade }
            .groupBy { it.system }
            .let { groups ->
                groups[preferred]?.maxByOrNull { it.rank }
                    ?: groups.values.flatten().maxByOrNull { it.rank }
            }
    Surface(
        onClick = open,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier =
            Modifier.fillMaxWidth().testTag("climbing-session-${session.id}").semantics(
                mergeDescendants = true
            ) {
                role = Role.Button
            },
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = CoachSpace.Touch)
                .padding(vertical = CoachSpace.Related),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The session's hardest send leads, as a grade tile; a peak marks none sent.
            Box(
                Modifier.size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (hardest != null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                if (hardest != null)
                    Text(
                        gradeText(hardest, preferred).substringBefore(" "),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                else GlyphIcon(Glyph.PEAK, MaterialTheme.colorScheme.onSurfaceVariant, 24.dp)
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
            ) {
                Text(
                    session.location.ifBlank { "Bouldering" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${friendlyDate(session.date())} · ${climbingTime(session.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "${session.sends()} / ${session.problems.size} sent · ${plural(session.attempts(), "attempt")}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                hardest?.let {
                    Text(
                        "Hardest ${gradeText(it, preferred)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun GradeDistributionChart(rows: List<ClimbingAnalytics.GradeCount>) {
    val most = rows.maxOf { it.attempted }.coerceAtLeast(1)
    val tones = chartAccent(ChartHue.PLUM)
    val tried = tones.soft.copy(alpha = 0.3f)
    val sent = tones.strong
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in rows) Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                    contentDescription =
                        "${row.grade.label}: ${row.sent} of ${plural(row.attempted, "problem")} sent"
                },
        ) {
            Text(row.grade.label, modifier = Modifier.widthIn(min = 44.dp))
            Canvas(Modifier.weight(1f).height(18.dp)) {
                val full = size.width * row.attempted / most
                drawRoundRect(tried, Offset.Zero, Size(full, size.height), CornerRadius(9f, 9f))
                drawRoundRect(
                    sent,
                    Offset.Zero,
                    Size(size.width * row.sent / most, size.height),
                    CornerRadius(9f, 9f),
                )
            }
            Text(
                "${row.sent}/${row.attempted}",
                modifier = Modifier.padding(start = 8.dp).widthIn(min = 40.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text("Filled: sent · light: tried but not sent", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun GradeProgressionChart(
    weeks: List<ClimbingAnalytics.WeekPoint>,
    system: GradeSystem,
    friendlyDate: (LocalDate) -> String,
) {
    val labels = ClimbingGrade.labels(system)
    val ranks = weeks.mapNotNull { it.highestSend?.rank }
    val top = (ranks.maxOrNull() ?: 0) + 1
    val bottom = ((ranks.minOrNull() ?: 0) - 1).coerceAtLeast(0)
    val bar = chartAccent(ChartHue.PLUM).strong
    val description =
        weeks
            .filter { it.highestSend != null }
            .joinToString("; ") {
                "Week of ${friendlyDate(it.weekStart)}: ${it.highestSend!!.label}"
            }
    Text(
        "Hardest: ${labels[(ranks.maxOrNull() ?: 0)]} · scale ${labels[bottom]}–${labels[top.coerceAtMost(labels.lastIndex)]}",
        style = MaterialTheme.typography.bodySmall,
    )
    Canvas(
        Modifier.fillMaxWidth()
            .height(120.dp)
            .testTag("climbing-progression")
            .clearAndSetSemantics { contentDescription = "Hardest send by week. $description" }
    ) {
        val cell = size.width / weeks.size
        val span = (top - bottom).coerceAtLeast(1)
        weeks.forEachIndexed { index, week ->
            val rank = week.highestSend?.rank ?: return@forEachIndexed
            val height = size.height * (rank - bottom + 1) / (span + 1)
            val width = (cell * 0.6f).coerceAtMost(28.dp.toPx())
            drawRoundRect(
                bar,
                Offset(cell * index + (cell - width) / 2, size.height - height),
                Size(width, height),
                CornerRadius(width / 2, width / 2),
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(friendlyDate(weeks.first().weekStart), style = MaterialTheme.typography.bodySmall)
        Text(friendlyDate(weeks.last().weekStart), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SessionFigures(problems: List<ClimbingProblem>) {
    Box(Modifier.fillMaxWidth().testTag("climbing-problem-summary")) {
        LiveSecondaryMetrics(
            listOf(
                LiveFigure(Glyph.LIST, "Attempts", problems.sumOf { it.attempts }.toString()),
                LiveFigure(Glyph.CHECK, "Sends", problems.count { it.sent() }.toString()),
                LiveFigure(
                    Glyph.SPARK,
                    "Flashes",
                    problems.count { it.outcome == ClimbOutcome.FLASH }.toString(),
                ),
            ),
            LocalDensity.current.fontScale >= 1.5f,
        )
    }
}

/** Activity identity and, for a session in progress, a live state pill. */
@Composable
private fun BoulderingSessionHeader(title: String, live: Boolean) {
    val colours = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale >= 1.5f
    val pill: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(50),
            color = colours.primaryContainer,
            contentColor = colours.onPrimaryContainer,
            border = BorderStroke(1.dp, colours.primary),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(colours.primary))
                Text(
                    "LIVE SESSION",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colours.primaryContainer)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(Glyph.PEAK, colours.onPrimaryContainer, 26.dp)
            }
            Text(
                title,
                Modifier.weight(1f).semantics { heading() },
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
            )
            if (live && !large) pill()
        }
        if (live && large) pill()
    }
}

/** One full-width outcome choice with its mark and name; the chosen one is filled and bordered. */
@Composable
private fun OutcomeOption(
    outcome: ClimbOutcome,
    selected: Boolean,
    enabled: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
    choose: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colours.primaryContainer else Color.Transparent,
        contentColor = if (selected) colours.onPrimaryContainer else colours.onSurface,
        border =
            BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) colours.primary else colours.outline,
            ),
        modifier =
            modifier
                .heightIn(min = if (compact) 72.dp else 56.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .testTag("outcome-${outcome.name}")
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = choose,
                ),
    ) {
        if (compact)
            Column(
                Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                OutcomeDisc(outcome, 30.dp)
                Text(
                    outcome.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        else
            Row(
                Modifier.padding(horizontal = CoachSpace.Card, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutcomeDisc(outcome, 36.dp)
                Text(
                    outcome.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
    }
}

/** A distinct mark per outcome: shape, glyph and words, never colour alone. */
@Composable
private fun OutcomeDisc(outcome: ClimbOutcome, size: androidx.compose.ui.unit.Dp = 48.dp) {
    val colours = MaterialTheme.colorScheme
    val (fill, tint, glyph) =
        when (outcome) {
            ClimbOutcome.FLASH -> Triple(colours.primary, colours.onPrimary, Glyph.SPARK)
            ClimbOutcome.SEND ->
                Triple(colours.primaryContainer, colours.onPrimaryContainer, Glyph.CHECK)
            ClimbOutcome.NOT_SENT ->
                Triple(Color.Transparent, colours.onSurfaceVariant, Glyph.CROSS)
        }
    Box(
        Modifier.size(size)
            .clip(RoundedCornerShape(50))
            .background(fill)
            .then(
                if (outcome == ClimbOutcome.NOT_SENT)
                    Modifier.border(1.5.dp, colours.outline, RoundedCornerShape(50))
                else Modifier
            )
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, tint, size * 0.5f)
    }
}

@Composable
private fun ClimbRow(problem: ClimbingProblem, preferred: GradeSystem, edit: (() -> Unit)? = null) {
    val colours = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale >= 1.5f
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutcomeDisc(problem.outcome)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    gradeText(problem.grade, preferred),
                    style =
                        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (problem.name.isNotBlank())
                    Text(problem.name, style = MaterialTheme.typography.bodyMedium)
                Text(
                    plural(problem.attempts, "attempt"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colours.onSurfaceVariant,
                )
                if (large)
                    Text(
                        problem.outcome.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (problem.sent()) colours.primary else colours.onSurfaceVariant,
                    )
            }
            if (!large)
                Text(
                    problem.outcome.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (problem.sent()) colours.primary else colours.onSurfaceVariant,
                )
            if (edit != null)
                Box(Modifier.clearAndSetSemantics {}) {
                    GlyphIcon(Glyph.CHEVRON, colours.onSurfaceVariant)
                }
        }
    }
    if (edit == null) content()
    else Surface(onClick = edit, color = Color.Transparent) { content() }
}

/** Logging problems for the unsaved session (live or past) or a saved session being corrected. */
@Composable
fun SharedBoulderingSession(
    model: SharedBoulderingCoordinator,
    now: () -> Instant,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    openReview: () -> Unit,
    /** Android shows Back in its app bar; iOS has none, so the page shows its own. */
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    val target = state.target()
    if (!appBarBack) BackRow(onBack)
    if (target == null) {
        CoachHeading("Bouldering session")
        Text("There is no session in progress.")
        return@CoachPage
    }
    val editing = state.editing != null
    BoulderingSessionHeader(if (editing) "Correct session" else "Bouldering session", target.live())
    Feedback(state)
    if (target.live()) {
        var elapsed by remember { mutableStateOf(target.elapsedSeconds(now())) }
        // Ticks only while this screen is shown; nothing runs in the background.
        LaunchedEffect(target.id, target.startedAt) {
            while (true) {
                elapsed = target.elapsedSeconds(now())
                delay(1_000)
            }
        }
        LiveHeroDistance(
            climbingTime(elapsed),
            paused = false,
            label = "Climbing for",
            tag = "climbing-elapsed",
        )
        Text(
            "Started ${friendlyDate(org.racedaydreams.domain.time.CalendarDates.atOffset(target.startedAt, target.offset))}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            "${friendlyDate(org.racedaydreams.domain.time.CalendarDates.atOffset(target.startedAt, target.offset))} · ${climbingTime(target.durationSeconds ?: 0)}",
            style = MaterialTheme.typography.titleMedium,
        )
    }
    var editingProblem by remember { mutableStateOf<ClimbingProblem?>(null) }
    var adding by remember { mutableStateOf(false) }
    SessionFigures(target.problems)
    Button(
        onClick = { adding = true },
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("climbing-add-problem"),
    ) {
        Box(Modifier.clearAndSetSemantics {}) {
            GlyphIcon(Glyph.PLUS, MaterialTheme.colorScheme.onPrimary, 24.dp)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "Add problem",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    OutlinedButton(
        onClick = {
            model.stopTimer()
            openReview()
        },
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(
            if (editing) "Review corrections" else "Finish and review",
            style = MaterialTheme.typography.titleSmall,
        )
    }
    ExpressiveSection(
        "Recent problems",
        Glyph.LIST,
        ChartHue.PLUM,
        caption = plural(target.problems.size, "problem"),
        contentPadding = PaddingValues(0.dp),
    ) {
        if (target.problems.isEmpty())
            Text("Add the first problem you tried.", Modifier.padding(CoachSpace.Inset))
        for (problem in target.problems.asReversed()) ClimbRow(problem, state.gradeSystem) {
            editingProblem = problem
        }
    }
    ExpandableSection(
        "Session details",
        target.location.ifBlank { "Location and notes" },
        "climbing-session-details",
    ) {
        CoachTextInput("Climbing gym or location (optional)", target.location, model::setLocation)
        OutlinedTextField(
            target.notes,
            model::setNotes,
            label = { Text("Notes (optional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
    }
    var confirmDiscard by remember { mutableStateOf(false) }
    if (editing)
        TextButton(
            onClick = {
                model.cancelEdit()
                onBack()
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Cancel corrections")
        }
    else
        TextButton(onClick = { confirmDiscard = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Discard session")
        }
    if (confirmDiscard) {
        val discard = {
            confirmDiscard = false
            model.discardDraft()
            onBack()
        }
        DestructiveConfirmation(
            "Discard this session?",
            "Its ${plural(target.problems.size, "problem")} will not be saved.",
            "Discard",
            "Keep",
            discard,
            { confirmDiscard = false },
        ) {
            AlertDialog(
                onDismissRequest = { confirmDiscard = false },
                title = { Text("Discard this session?") },
                text = {
                    Text("Its ${plural(target.problems.size, "problem")} will not be saved.")
                },
                confirmButton = { TextButton(onClick = discard) { Text("Discard") } },
                dismissButton = {
                    TextButton(onClick = { confirmDiscard = false }) { Text("Keep") }
                },
            )
        }
    }
    val shown = editingProblem
    if (adding || shown != null)
        ProblemEditor(
            initial = shown,
            preferred = state.gradeSystem,
            newId = model::newProblemId,
            projects =
                state.projects.filter {
                    !it.archived ||
                        it.id == shown?.let { p -> state.projectOf(target.id, p.id) }?.id
                },
            initialProject = shown?.let { state.projectOf(target.id, it.id)?.id },
            triedBefore = { state.triedBefore(it, shown?.id) },
            save = { problem, project ->
                model.saveProblem(problem, project)
                adding = false
                editingProblem = null
            },
            remove =
                shown?.let { p ->
                    {
                        model.removeProblem(p.id)
                        editingProblem = null
                    }
                },
            dismiss = {
                adding = false
                editingProblem = null
            },
        )
}

@Composable
internal fun GradePicker(
    system: GradeSystem,
    grade: String?,
    choose: (GradeSystem, String?) -> Unit,
) {
    Text("Grade", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (s in GradeSystem.values()) CoachFilterChip(
            selected = s == system,
            onClick = { if (s != system) choose(s, null) },
            label = { Text(s.label) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CoachFilterChip(
            selected = grade == null,
            onClick = { choose(system, null) },
            label = { Text("Ungraded") },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        for (label in ClimbingGrade.labels(system)) CoachFilterChip(
            selected = grade == label,
            onClick = { choose(system, label) },
            label = { Text(label) },
            modifier = Modifier.testTag("grade-$label"),
        )
    }
}

/** Accessible problem editor: grade (or ungraded), attempts and outcome, with validation. */
@Composable
private fun ProblemEditor(
    initial: ClimbingProblem?,
    preferred: GradeSystem,
    newId: () -> String,
    projects: List<ClimbingProject>,
    initialProject: String?,
    triedBefore: (String) -> Boolean,
    save: (ClimbingProblem, String?) -> Unit,
    remove: (() -> Unit)?,
    dismiss: () -> Unit,
) {
    var system by rememberSaveable { mutableStateOf(initial?.grade?.system ?: preferred) }
    var grade by rememberSaveable { mutableStateOf(initial?.grade?.label) }
    var attempts by rememberSaveable { mutableStateOf(initial?.attempts ?: 1) }
    // UX26-025: null until chosen, so one successful try at a new problem starts as a flash.
    var chosen by rememberSaveable { mutableStateOf(initial?.outcome) }
    var project by rememberSaveable { mutableStateOf(initialProject) }
    val known = project?.let(triedBefore) == true
    val outcome = climbOutcome(chosen, attempts, known)
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (initial == null) "Add problem" else "Edit problem") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = Discipline.BOULDERING.container(),
                    contentColor = Discipline.BOULDERING.onContainer(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                ) {
                    // One compact line: the choice stays prominent without pushing the grid down.
                    Row(
                        Modifier.padding(horizontal = CoachSpace.Inset, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Selected grade",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            grade ?: "Ungraded",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                GradePicker(system, grade) { s, g ->
                    system = s
                    grade = g
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Attempts", style = MaterialTheme.typography.labelLarge)
                    FilledTonalButton(
                        onClick = { attempts = (attempts - 1).coerceAtLeast(1) },
                        enabled = attempts > 1,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(0.dp),
                        modifier =
                            Modifier.size(48.dp).semantics { contentDescription = "Fewer attempts" },
                    ) {
                        Text("−", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        attempts.toString(),
                        style =
                            MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier =
                            Modifier.weight(1f).testTag("climbing-attempts").semantics {
                                contentDescription = plural(attempts, "attempt")
                            },
                    )
                    FilledTonalButton(
                        onClick = { attempts += 1 },
                        enabled = attempts < ClimbingProblem.MAX_ATTEMPTS,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(0.dp),
                        modifier =
                            Modifier.size(48.dp).semantics { contentDescription = "More attempts" },
                    ) {
                        Text("+", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                Text("Outcome", style = MaterialTheme.typography.labelLarge)
                // Side by side where width and text size allow; stacked otherwise.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val together = maxWidth >= 260.dp && LocalDensity.current.fontScale < 1.5f
                    if (together)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (o in ClimbOutcome.values()) OutcomeOption(
                                o,
                                selected = o == outcome,
                                enabled = o != ClimbOutcome.FLASH || (attempts == 1 && !known),
                                compact = true,
                                modifier = Modifier.weight(1f),
                            ) {
                                chosen = o
                            }
                        }
                    else
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (o in ClimbOutcome.values()) OutcomeOption(
                                o,
                                selected = o == outcome,
                                enabled = o != ClimbOutcome.FLASH || (attempts == 1 && !known),
                            ) {
                                chosen = o
                            }
                        }
                }
                val hint =
                    when {
                        known -> "You have tried this project before, so a send is not a flash."
                        attempts > 1 -> "A flash is a send on the first attempt."
                        outcome == ClimbOutcome.FLASH -> "Tried it before today? Choose Sent."
                        else -> null
                    }
                hint?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    name,
                    { if (it.length <= ClimbingProblem.MAX_NAME) name = it },
                    label = { Text("Name or colour (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (projects.isNotEmpty()) {
                    Text("Project (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachFilterChip(project == null, { project = null }, { Text("None") })
                        projects.forEach { p ->
                            CoachFilterChip(
                                project == p.id,
                                {
                                    project = p.id
                                    if (grade == null && initial == null)
                                        p.grade?.let {
                                            system = it.system
                                            grade = it.label
                                        }
                                },
                                { Text(p.title) },
                                modifier = Modifier.testTag("problem-project-${p.id}"),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    save(
                        ClimbingProblem(
                            initial?.id ?: newId(),
                            grade?.let { ClimbingGrade(system, it) },
                            attempts,
                            outcome,
                            name.trim(),
                        ),
                        project,
                    )
                },
                modifier =
                    Modifier.heightIn(min = CoachSpace.Touch).testTag("climbing-save-problem"),
            ) {
                Text("Save problem")
            }
        },
        dismissButton = {
            FlowRow {
                if (remove != null) TextButton(onClick = remove) { Text("Remove") }
                TextButton(onClick = dismiss) { Text("Cancel") }
            }
        },
    )
}

/**
 * One successful attempt at a problem not known from earlier is a flash unless the climber says
 * otherwise. More attempts, or a project already tried, can only be a send.
 */
internal fun climbOutcome(chosen: ClimbOutcome?, attempts: Int, known: Boolean): ClimbOutcome =
    (chosen ?: ClimbOutcome.FLASH).let {
        if (it == ClimbOutcome.FLASH && (attempts > 1 || known)) ClimbOutcome.SEND else it
    }

/** Review and correct date, time, location and notes before saving. */
@Composable
fun SharedBoulderingReview(
    model: SharedBoulderingCoordinator,
    now: () -> Instant,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    /** Android shows Back in its app bar; iOS has none, so the page shows its own. */
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    val target = state.target()
    if (!appBarBack) BackRow(onBack)
    CoachHeading("Review session")
    if (target == null) {
        Text("There is no session to review.")
        return@CoachPage
    }
    val date = org.racedaydreams.domain.time.CalendarDates.atOffset(target.startedAt, target.offset)
    Panel {
        Text("Date", style = MaterialTheme.typography.labelLarge)
        Text(
            friendlyDate(date),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("climbing-review-date"),
        )
        FlowRow {
            TextButton(
                onClick = { model.shiftDate(-1) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("‹ Earlier day")
            }
            TextButton(
                onClick = { model.shiftDate(1) },
                enabled =
                    date.toEpochDay() <
                        org.racedaydreams.domain.time.CalendarDates.atOffset(now(), target.offset)
                            .toEpochDay(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Later day ›")
            }
        }
        var minutes by
            remember(target.id) {
                mutableStateOf(
                    ((target.durationSeconds ?: target.elapsedSeconds(now())) / 60).toString()
                )
            }
        OutlinedTextField(
            minutes,
            { value ->
                val digits = value.filter { it.isDigit() }.take(4)
                minutes = digits
                digits.toLongOrNull()?.let { model.setDurationMinutes(it) }
            },
            label = { Text("Climbing time (minutes)") },
            singleLine = true,
            keyboardOptions =
                androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                ),
            modifier = Modifier.fillMaxWidth().testTag("climbing-minutes"),
        )
    }
    CoachTextInput("Climbing gym or location (optional)", target.location, model::setLocation)
    ExpressiveSection(
        "Problems",
        Glyph.LIST,
        ChartHue.PLUM,
        caption = plural(target.problems.size, "problem"),
    ) {
        SessionFigures(target.problems)
        for (problem in target.problems) ClimbRow(problem, state.gradeSystem)
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Change problems")
        }
    }
    OutlinedTextField(
        target.notes,
        model::setNotes,
        label = { Text("Notes (optional)") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
    )
    Feedback(state)
    Button(
        onClick = { model.save(onSaved) },
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("climbing-save-session"),
    ) {
        Text(if (state.editing != null) "Save corrections" else "Save session")
    }
}

/** A saved session with its problems; correct or delete it. */
@Composable
fun SharedBoulderingDetail(
    model: SharedBoulderingCoordinator,
    sessionId: String,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    openCorrection: () -> Unit,
    /** Android shows Back in its app bar; iOS has none, so the page shows its own. */
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    LaunchedEffect(model) { if (state.loading) model.refresh() }
    if (!appBarBack) BackRow(onBack)
    val session = state.sessions.firstOrNull { it.id == sessionId }
    if (session == null) {
        CoachHeading("Bouldering session")
        Text(if (state.loading) "Loading…" else "This session is no longer saved.")
        return@CoachPage
    }
    HeroSurface(Discipline.BOULDERING, Glyph.PEAK, "Saved session") {
        HeroTitle(session.location.ifBlank { "Bouldering session" })
        Text("${friendlyDate(session.date())} · ${climbingTime(session.durationSeconds)}")
    }
    Feedback(state)
    Panel { SessionFigures(session.problems) }
    ExpressiveSection("Problems", Glyph.LIST, ChartHue.PLUM) {
        if (session.problems.isEmpty()) Text("No problems were recorded.")
        for (problem in session.problems) ClimbRow(problem, state.gradeSystem)
        if (session.problems.any { it.grade != null && it.grade!!.system != state.gradeSystem })
            Text(
                "≈ values are approximate conversions; the original grade is kept.",
                style = MaterialTheme.typography.bodySmall,
            )
    }
    if (session.notes.isNotBlank())
        ExpressiveSection("Notes", Glyph.LIST, ChartHue.PLUM) { Text(session.notes) }
    OutlinedButton(
        onClick = {
            model.edit(session.id)
            openCorrection()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text("Correct session")
    }
    var confirm by remember { mutableStateOf(false) }
    TextButton(onClick = { confirm = true }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Delete session")
    }
    if (confirm) {
        val delete = {
            confirm = false
            model.delete(session.id)
            onBack()
        }
        DestructiveConfirmation(
            "Delete this session?",
            "This removes the session and its problems from this device.",
            "Delete",
            "Keep",
            delete,
            { confirm = false },
        ) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Delete this session?") },
                text = { Text("This removes the session and its problems from this device.") },
                confirmButton = { TextButton(onClick = delete) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep") } },
            )
        }
    }
}

/** Every saved session, newest first. */
@Composable
fun SharedBoulderingHistory(
    model: SharedBoulderingCoordinator,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    openDetail: (String) -> Unit,
    /** Android shows Back in its app bar; iOS has none, so the page shows its own. */
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    if (!appBarBack) BackRow(onBack)
    CoachHeading("Bouldering history")
    Feedback(state)
    if (state.sessions.isEmpty()) Panel { Text("No bouldering sessions recorded yet.") }
    else
        Panel(
            contentPadding =
                PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related)
        ) {
            for (session in state.sessions) SessionRow(session, state.gradeSystem, friendlyDate) {
                openDetail(session.id)
            }
        }
}
