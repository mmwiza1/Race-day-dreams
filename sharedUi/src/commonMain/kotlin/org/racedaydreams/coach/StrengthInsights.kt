@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.anatomy.MuscleMapFigure
import org.racedaydreams.coach.anatomy.MuscleMapLegend
import org.racedaydreams.coach.strength.RecordText
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.StrengthCoachingNotes
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthReport.Range
import org.racedaydreams.domain.strength.ExerciseAnalytics
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.MuscleRole
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthMeasurementPolicy
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/*
 * 0.25 Parts 8F.2–8F.4: the Strength dashboard, the Progress Strength view and the exercise Progress
 * tab. Every figure comes from one StrengthAnalyticsEngine snapshot through StrengthReport,
 * StrengthCoachingNotes or ExerciseAnalytics; nothing here calculates a metric of its own.
 */

/**
 * The shared analytics snapshot for the Strength tab, Progress and every exercise page, or null
 * while it is being built (0.25 Part 8G, F25-33).
 * - A snapshot for exactly these workouts, body weights and day is reused at once, so moving
 *   between screens or switching periods never rebuilds it.
 * - A small history (at most [SYNC_SET_LIMIT] recorded sets) is built during composition, as
 *   before: it costs about a millisecond on desktop and keeps the first frame complete.
 * - A larger history is built on a background thread. The screen shows a loading row, never the
 *   empty state and never an older snapshot, so a deleted or edited workout cannot reappear.
 * - One build runs at a time for one input. A newer input cancels the older build, and a result is
 *   cached only while its input is still the current one.
 */
@Composable
internal fun rememberStrengthSnapshot(
    state: CoachUiState,
    today: LocalDate,
    asOf: Instant,
): StrengthAnalyticsEngine.Snapshot? {
    val sessions = state.strengthSessions
    val weights = state.weights
    val build = {
        StrengthAnalyticsEngine.snapshot(
            sessions,
            asOf,
            weights.mapNotNull {
                runCatching { StrengthAnalyticsEngine.BodyMass.from(it) }.getOrNull()
            },
        )
    }
    val ready =
        remember(sessions, weights, today) {
            SnapshotCache.peek(sessions, weights, today)
                ?: if (recordedSets(sessions) <= SYNC_SET_LIMIT)
                    build().also { SnapshotCache.store(sessions, weights, today, it) }
                else null
        }
    if (ready != null) return ready
    val loaded by
        produceState<StrengthAnalyticsEngine.Snapshot?>(null, sessions, weights, today) {
            value = SnapshotCache.load(sessions, weights, today, build)
        }
    return loaded
}

/**
 * Histories up to this many recorded sets build during composition. On the desktop benchmark
 * (analytics-benchmark.txt, 8G lines) 960 sets cost about 0.4 ms for the snapshot and 1.7 ms for
 * the all-history report, so 600 sets leaves a wide margin for a phone several times slower; device
 * profiling in 8H checks that assumption. Anything larger is built in the background.
 */
internal const val SYNC_SET_LIMIT = 600

internal fun recordedSets(sessions: List<StrengthSession>): Int {
    var count = 0
    for (session in sessions) for (block in session.exercises()) count += block.sets().size
    return count
}

/**
 * The single shared snapshot entry. Reads and writes happen on the main thread (composition and its
 * effects); only the build runs on [Dispatchers.Default].
 */
internal object SnapshotCache {
    private var sessions: Any? = null
    private var weights: Any? = null
    private var day: LocalDate? = null
    private var value: StrengthAnalyticsEngine.Snapshot? = null
    private var pending: Pending? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Background builds started, for tests: requests for one input share one build. */
    internal var builds = 0
        private set

    private class Pending(
        val sessions: Any,
        val weights: Any,
        val day: LocalDate,
        val result: Deferred<StrengthAnalyticsEngine.Snapshot>,
    )

    /**
     * A refreshed read of the repository returns new list objects with the same workouts, so the
     * inputs match by identity first and then by content; content equality costs far less than a
     * rebuild.
     */
    private fun same(a: Any?, b: Any?): Boolean = a === b || a == b

    fun peek(sessions: Any, weights: Any, day: LocalDate): StrengthAnalyticsEngine.Snapshot? {
        val cached = value ?: return null
        return if (same(sessions, this.sessions) && same(weights, this.weights) && day == this.day)
            cached
        else null
    }

    fun store(
        sessions: Any,
        weights: Any,
        day: LocalDate,
        snapshot: StrengthAnalyticsEngine.Snapshot,
    ) {
        this.sessions = sessions
        this.weights = weights
        this.day = day
        value = snapshot
    }

    /**
     * The snapshot for this input, from the cache, from a build already running for it, or from a
     * new background build. A build superseded by a newer input is cancelled and its waiting
     * callers are cancelled too (their screen has already moved to the newer input), so an old
     * build is never restarted and never cached.
     */
    suspend fun load(
        sessions: Any,
        weights: Any,
        day: LocalDate,
        build: () -> StrengthAnalyticsEngine.Snapshot,
    ): StrengthAnalyticsEngine.Snapshot {
        peek(sessions, weights, day)?.let {
            return it
        }
        val current = pending
        val job =
            if (
                current != null &&
                    same(sessions, current.sessions) &&
                    same(weights, current.weights) &&
                    day == current.day
            )
                current
            else {
                current?.result?.cancel()
                builds++
                Pending(sessions, weights, day, scope.async { build() }).also { pending = it }
            }
        val snapshot = job.result.await()
        if (pending === job) {
            store(sessions, weights, day, snapshot)
            pending = null
        }
        return snapshot
    }

    /** Test isolation only. */
    internal fun clear() {
        pending?.result?.cancel()
        pending = null
        value = null
        sessions = null
        weights = null
        day = null
        builds = 0
    }
}

/**
 * The period report from a snapshot. A small history computes it during composition; a larger one
 * computes on a background thread and is null until the report for the selected period is ready, so
 * figures from the previous period are never shown under the new period's label. Reports are kept
 * per period for the snapshot, so switching back is immediate.
 */
@Composable
internal fun rememberStrengthReport(
    snapshot: StrengthAnalyticsEngine.Snapshot,
    today: LocalDate,
    range: Range,
): StrengthReport.Report? {
    val reports = remember(snapshot, today) { mutableStateMapOf<Range, StrengthReport.Report>() }
    reports[range]?.let {
        return it
    }
    if (snapshot.facts.size <= SYNC_SET_LIMIT) {
        val report = StrengthReport.build(snapshot, today, range)
        reports[range] = report
        return report
    }
    LaunchedEffect(snapshot, today, range) {
        reports[range] =
            withContext(Dispatchers.Default) { StrengthReport.build(snapshot, today, range) }
    }
    return null
}

/** Shown while analytics for a large history are prepared; announced politely. */
@Composable
internal fun AnalyticsLoading(label: String = "Preparing your strength analytics…") {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("strength-analytics-loading")
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Platform formatting for the strength analytics screens. */
internal class StrengthFormat(
    val unit: MassUnit,
    val shortDate: (LocalDate) -> String,
    val friendlyDate: (LocalDate) -> String,
    val decimal: (Double) -> String,
) {
    val unitLabel: String = unit.name.lowercase()
    val records = RecordText(unit, friendlyDate, decimal)

    fun mass(kilograms: Double) = "${decimal(unit.fromKilograms(kilograms))} $unitLabel"

    /** Whole-number volume with thousands separators ("12,450 kg"). */
    fun volume(kilograms: Double) =
        "${grouped(round(unit.fromKilograms(kilograms)).toLong())} $unitLabel"

    fun minutes(total: Long) =
        if (total >= 60) "${total / 60} h ${total % 60} min" else "$total min"

    fun oneDecimal(value: Double): String = (round(value * 10) / 10).toString().removeSuffix(".0")

    fun bucket(bucket: StrengthReport.Bucket, interval: StrengthReport.Interval): String =
        when (interval) {
            StrengthReport.Interval.DAY -> friendlyDate(bucket.start)
            StrengthReport.Interval.WEEK -> "Week of ${shortDate(bucket.start)}"
            StrengthReport.Interval.MONTH ->
                "${months[bucket.start.getMonthValue() - 1]} ${bucket.start.getYear()}"
            StrengthReport.Interval.QUARTER ->
                "Q${(bucket.start.getMonthValue() - 1) / 3 + 1} ${bucket.start.getYear()}"
        }

    fun axis(bucket: StrengthReport.Bucket, interval: StrengthReport.Interval): String =
        when (interval) {
            StrengthReport.Interval.DAY -> WeekAtAGlance.weekday(bucket.start)
            StrengthReport.Interval.WEEK -> shortDate(bucket.start)
            StrengthReport.Interval.MONTH ->
                months[bucket.start.getMonthValue() - 1].take(3) +
                    " " +
                    (bucket.start.getYear() % 100).toString().padStart(2, '0')
            StrengthReport.Interval.QUARTER ->
                "Q${(bucket.start.getMonthValue() - 1) / 3 + 1} " +
                    (bucket.start.getYear() % 100).toString().padStart(2, '0')
        }

    /** A record's earlier best, in the record's own unit. */
    fun recordValue(kind: StrengthRecords.Kind, value: Double): String =
        when (kind) {
            StrengthRecords.Kind.HEAVIEST_LOAD,
            StrengthRecords.Kind.EXACT_REPETITIONS_LOAD -> mass(value)
            StrengthRecords.Kind.REPETITIONS_AT_LOAD,
            StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> plural(value.toInt(), "repetition")
            StrengthRecords.Kind.DURATION -> StrengthMeasurementPolicy.duration(value.toLong())
            StrengthRecords.Kind.DISTANCE -> "${decimal(value)} m"
            StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX -> "~${mass(value)}"
            StrengthRecords.Kind.FASTEST_DISTANCE,
            StrengthRecords.Kind.FASTEST_REPETITIONS ->
                StrengthMeasurementPolicy.duration(value.toLong())
            StrengthRecords.Kind.DISTANCE_IN_TIME -> "${decimal(value)} m"
            StrengthRecords.Kind.REPETITIONS_IN_TIME -> plural(value.toInt(), "repetition")
            StrengthRecords.Kind.LOAD_FOR_DISTANCE -> mass(value)
        }

    fun day(date: LocalDate, today: LocalDate): String =
        when (date.toEpochDay() - today.toEpochDay()) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> friendlyDate(date)
        }

    private companion object {
        val months =
            listOf(
                "January",
                "February",
                "March",
                "April",
                "May",
                "June",
                "July",
                "August",
                "September",
                "October",
                "November",
                "December",
            )
    }
}

internal fun grouped(value: Long): String {
    val digits = abs(value).toString().reversed().chunked(3).joinToString(",").reversed()
    return if (value < 0) "−$digits" else digits
}

internal fun previousLabel(range: Range): String =
    if (range == Range.WEEK) "same days last week" else "previous ${range.label.lowercase()}"

/** Whole-number change against the equivalent earlier period, or null when there is none. */
internal fun rangeCount(current: Int, previous: Int?, range: Range): Comparison? {
    if (previous == null) return null
    val change = current - previous
    val sign = if (change > 0) "+" else ""
    return Comparison(
        if (change == 0) "Level with ${previousLabel(range)}"
        else "$sign$change vs ${previousLabel(range)}",
        change.compareTo(0),
        null,
        if (change == 0) "Level" else "$sign$change",
    )
}

/** Percentage change, only when the earlier period had something to compare with. */
internal fun rangePercent(current: Double, previous: Double?, range: Range): Comparison? {
    if (previous == null || previous <= 0.0) return null
    val rounded = round((current - previous) / previous * 100).toInt()
    val sign = if (rounded > 0) "+" else ""
    return Comparison(
        if (rounded == 0) "Level with ${previousLabel(range)}"
        else "$sign$rounded% vs ${previousLabel(range)}",
        rounded.compareTo(0),
        null,
        if (rounded == 0) "Level" else "$sign$rounded%",
    )
}

/** Reporting periods as tonal capsules; the selected one carries a checkmark, not colour alone. */
@Composable
internal fun StrengthRangeSelector(
    selected: Range,
    options: List<Range>,
    discipline: Discipline,
    select: (Range) -> Unit,
) =
    TonalPills(
        options.map { it to it.label },
        selected,
        select,
        selectedContainer = discipline.container(),
        selectedContent = discipline.onContainer(),
        unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
        unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
        tag = { "range-${it.name}" },
        modifier = Modifier.semantics { contentDescription = "Reporting period" },
    )

/** How many of the period's workouts have a recorded time, in words. */
internal fun durationCoverage(report: StrengthReport.Report): String =
    when {
        report.workouts == 0 -> "No workouts"
        report.workoutsWithDuration == 0 -> "No workout has a recorded time"
        report.workoutsWithDuration == report.workouts -> "Recorded on every workout"
        else ->
            "Recorded on ${report.workoutsWithDuration} of ${plural(report.workouts, "workout")}"
    }

/** Workouts, working sets, training time and new PBs for the selected period (0.31.1). */
@Composable
internal fun StrengthReportKpis(
    report: StrengthReport.Report,
    format: StrengthFormat,
    openRecords: (() -> Unit)?,
) =
    KpiGrid(
        listOf(
            Kpi(
                "Workouts",
                report.workouts.toString(),
                if (report.range == Range.WEEK) "Recorded this week"
                else
                    report.perWeek().value?.let { "${format.oneDecimal(it)} per week" }
                        ?: "Recorded",
                comparison = rangeCount(report.workouts, report.previousWorkouts, report.range),
            ),
            Kpi(
                "Working sets",
                report.workingSets.toString(),
                if (report.dropStages > 0) "Plus ${plural(report.dropStages, "drop stage")}"
                else "Warm-ups not counted",
                comparison =
                    rangeCount(report.workingSets, report.previousWorkingSets, report.range),
            ),
            Kpi(
                "Training time",
                report.recordedMinutes?.let(format::minutes)
                    ?: if (report.workouts == 0) "None yet" else "Not recorded",
                durationCoverage(report),
                comparison =
                    report.recordedMinutes?.let { now ->
                        rangePercent(
                            now.toDouble(),
                            report.previousMinutes?.toDouble(),
                            report.range,
                        )
                    },
            ),
            Kpi(
                "New PBs",
                report.achievements.size.toString(),
                if (report.improved.isEmpty()) "Earlier bests beaten"
                else "Across ${plural(report.improved.size, "exercise")}",
                openRecords,
                comparison =
                    rangeCount(report.achievements.size, report.previousAchievements, report.range),
            ),
        )
    )

/** One labelled figure with its context, for supporting measures that need no tile. */
@Composable
internal fun FigureRow(label: String, value: String, detail: String?) =
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("figure-$label"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1.4f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            detail?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }

/** The measures behind the headlines. Each says what it covers; none is a readiness score. */
@Composable
internal fun StrengthDetailCard(
    report: StrengthReport.Report,
    format: StrengthFormat,
    programme: org.racedaydreams.domain.presentation.DashboardAnalytics.PlanCompletion?,
) =
    ExpressiveSection(
        "Consistency and effort",
        Glyph.CALENDAR,
        ChartHue.PLUM,
        caption = report.range.label,
    ) {
        if (report.range != Range.WEEK)
            FigureRow(
                "Workouts per week",
                report.perWeek().value?.let(format::oneDecimal) ?: "—",
                "Trained in ${report.activeWeeks} of ${plural(report.weeks, "week")}",
            )
        FigureRow(
            "Weeks in a row",
            report.consecutiveWeeks.toString(),
            "Weeks with a workout, up to now",
        )
        if (programme != null)
            FigureRow(
                "Planned sessions",
                if (programme.due == 0) "None due" else "${programme.completed} / ${programme.due}",
                "Programme sessions due and done",
            )
        if (report.workouts > 0) {
            FigureRow(
                "Sets per workout",
                report.setsPerWorkout().value?.let(format::oneDecimal) ?: "—",
                "Working sets",
            )
            FigureRow(
                "Average workout",
                report.averageMinutes?.let(format::minutes) ?: "Not recorded",
                durationCoverage(report),
            )
            FigureRow(
                "Average effort",
                report.averageEffort?.let { "RPE ${format.oneDecimal(it)}" } ?: "Not recorded",
                if (report.effortSets == 0) "Add RPE or RIR to a set to see this"
                else
                    "Recorded on ${report.effortSets} of ${plural(report.workingSets, "working set")}",
            )
            FigureRow("Exercises used", report.exercises.size.toString(), "Different exercises")
            FigureRow(
                "Comparable volume",
                report.volumeKg.value?.let(format::volume) ?: "—",
                listOfNotNull(
                        report.volumeKg.value?.let { "Known loads × repetitions" }
                            ?: "No sets with a known load",
                        report.volumeKg.value
                            ?.let { rangePercent(it, report.previousVolumeKg?.value, report.range) }
                            ?.text,
                    )
                    .joinToString(" · "),
            )
        }
        Text(
            "Volume depends on which exercises you do, so it doesn't rate your training on its own.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** The next programme session, or the ways to train without one. */
@Composable
internal fun NextStrengthSessionCard(
    next: StrengthCoachingNotes.NextSession?,
    hasProgramme: Boolean,
    today: LocalDate,
    format: StrengthFormat,
    links: List<StrengthLink>,
    open: (StrengthLink) -> Unit,
    /** Opens [next] itself. */
    openSession: (String) -> Unit,
) =
    Panel(Modifier.testTag("strength-next-session")) {
        Text(
            "Next strength session",
            style = MaterialTheme.typography.labelLarge,
            color = Discipline.STRENGTH.accent(),
            modifier = Modifier.semantics { heading() },
        )
        when {
            next != null -> {
                Text(
                    next.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    listOfNotNull(
                            format.day(next.date, today),
                            next.minutes?.let { "about $it min" },
                            next.focus,
                        )
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (next.exercises.isNotEmpty())
                    Text(
                        next.exercises.take(4).joinToString(", ") +
                            if (next.exercises.size > 4) " +${next.exercises.size - 4} more"
                            else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
            }
            hasProgramme ->
                Text(
                    "Nothing left to do in your programme. Use Gym now above for an extra workout, or adjust the programme.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            else ->
                Text(
                    "No strength programme. Gym now above builds a workout from your equipment and recent training. A programme plans your sessions ahead.",
                    style = MaterialTheme.typography.bodyLarge,
                )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Gym now and Log workout already lead the hero above, so this card only offers the
            // programme action that fits: open the session, adjust or create the programme.
            if (next != null)
                Button(
                    onClick = { openSession(next.id) },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Open session")
                }
            if (StrengthLink.PROGRAMME in links) {
                val label = if (hasProgramme) "Open programme" else "Create gym programme"
                val openProgramme = {
                    open(if (hasProgramme) StrengthLink.PROGRAMME else StrengthLink.CREATE)
                }
                if (next == null)
                    Button(openProgramme, Modifier.heightIn(min = CoachSpace.Touch)) { Text(label) }
                else
                    OutlinedButton(openProgramme, Modifier.heightIn(min = CoachSpace.Touch)) {
                        Text(label)
                    }
            }
        }
    }

/** Recorded-training observations from the coaching engines; never recovery measurements. */
@Composable
internal fun CoachingNotesCard(notes: StrengthCoachingNotes.Notes) =
    ExpressiveSection("Training notes", Glyph.SPARK, ChartHue.PLUM) {
        val focus = notes.suggestedFocus
        if (focus != null)
            Surface(
                color = Discipline.STRENGTH.container(),
                contentColor = Discipline.STRENGTH.onContainer(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("strength-suggested-focus"),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Worth considering next: $focus",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    notes.focusReason?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        for (note in notes.observations) Column(
            Modifier.fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("strength-note-${note.id}"),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                note.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(note.detail, style = MaterialTheme.typography.bodyMedium)
        }
        if (notes.observations.isEmpty())
            Text(
                if (notes.limited) "Record a few workouts to see notes about what you have trained."
                else "Nothing to flag from your recent training.",
                style = MaterialTheme.typography.bodyMedium,
            )
        Text(
            StrengthCoachingNotes.SCOPE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/**
 * Direct and supporting muscle-region exposure on the shared 23-region map, with the same figures
 * as text. Counts overlap and are never summed into a total.
 */
@Composable
internal fun MuscleCoverageCard(
    report: StrengthReport.Report,
    title: String,
    compare: Boolean,
    format: StrengthFormat? = null,
    openExercise: ((String) -> Unit)? = null,
) =
    ExpressiveSection(
        title,
        Glyph.BODY,
        ChartHue.PLUM,
        caption = "${report.range.label} · working sets",
    ) {
        val trained = report.trained()
        val supporting = report.indirectOnly()
        if (trained.isEmpty() && supporting.isEmpty()) {
            Text(
                "No strength working sets in this period.",
                style = MaterialTheme.typography.bodyMedium,
            )
            return@ExpressiveSection
        }
        val byRegion = report.regions.associateBy { it.region }
        val description = buildString {
            append("Body map, ${report.range.label}. ")
            append(
                "Trained directly: " +
                    trained.joinToString(", ") {
                        "${it.region.label()} ${plural(it.directSets, "set")}"
                    } +
                    ". "
            )
            if (supporting.isNotEmpty())
                append(
                    "Supporting only: " + supporting.joinToString(", ") { it.region.label() } + ". "
                )
        }
        MuscleMapFigure(
            description,
            { region, _ ->
                byRegion[region]?.let {
                    when {
                        it.directSets > 0 -> MuscleRole.PRIMARY
                        it.indirectSets > 0 -> MuscleRole.SECONDARY
                        else -> null
                    }
                }
            },
            Modifier.align(Alignment.CenterHorizontally).testTag("strength-muscle-map"),
            width = 200.dp,
        )
        MuscleMapLegend(
            listOf(MuscleRole.PRIMARY, MuscleRole.SECONDARY),
            Modifier.align(Alignment.CenterHorizontally),
            label = { if (it == MuscleRole.PRIMARY) "Trained directly" else "Supporting only" },
        )
        var all by rememberSaveable(title) { mutableStateOf(false) }
        val most = trained.maxOfOrNull { it.directSets } ?: 1
        val accent = chartAccent(ChartHue.PLUM)
        var opened by rememberSaveable(title) { mutableStateOf<String?>(null) }
        for (row in if (all) trained else trained.take(6)) Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val open = opened == row.region.name
            Column(
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) { opened = if (open) null else row.region.name }
                    .heightIn(min = CoachSpace.Touch)
                    .testTag("muscle-${row.region.name}")
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (open) "Exercises shown" else "Exercises hidden"
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.region.label(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        plural(row.directSets, "set"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (open) " ▴" else " ▾",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                Box(
                    Modifier.fillMaxWidth()
                        .height(6.dp)
                        .background(accent.soft.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                ) {
                    Box(
                        Modifier.fillMaxWidth(row.directSets.toFloat() / most)
                            .fillMaxHeight()
                            .background(accent.strong, RoundedCornerShape(3.dp))
                    )
                }
                Text(
                    listOfNotNull(
                            "in ${plural(row.directWorkouts, "workout")}",
                            if (compare)
                                row.previousDirectSets?.let { before ->
                                    val change = row.directSets - before
                                    when {
                                        change == 0 -> "level with ${previousLabel(report.range)}"
                                        change > 0 -> "+$change vs ${previousLabel(report.range)}"
                                        else -> "$change vs ${previousLabel(report.range)}"
                                    }
                                }
                            else null,
                        )
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (open) RegionExercises(row, report.workouts, format, openExercise)
        }
        if (trained.size > 6)
            TextButton(
                onClick = { all = !all },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(if (all) "Show fewer regions" else "Show all ${trained.size} regions")
            }
        if (supporting.isNotEmpty())
            Text(
                "Supporting only: " + supporting.joinToString(", ") { it.region.label() },
                style = MaterialTheme.typography.bodyMedium,
            )
        val untrained = report.untrained().filter { it != MuscleRegion.NECK }
        if (untrained.isNotEmpty())
            Text(
                "No direct sets: " + untrained.joinToString(", ") { it.label() },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        Text(
            "One set can train several regions, so these counts overlap and do not add up to your " +
                "${plural(report.workingSets, "working set")}. They show where recorded work went, " +
                "not measured muscle activation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** The exercises behind one region's sets, with what each contributed. */
@Composable
private fun RegionExercises(
    row: StrengthReport.RegionExposure,
    workouts: Int,
    format: StrengthFormat?,
    openExercise: ((String) -> Unit)?,
) =
    Column(Modifier.padding(start = 12.dp).testTag("muscle-exercises")) {
        for (item in row.contributions.filter { it.direct }) DashboardRow(
            title = item.name,
            detail = plural(item.workingSets, "working set"),
            value = "",
            secondary =
                item.volumeKg
                    ?.takeIf { it > 0 }
                    ?.let { kg -> format?.let { "${it.volume(kg)} volume" } },
            onClick = openExercise?.let { open -> { open(item.exerciseId) } },
        )
        val assisting = row.contributions.filter { !it.direct }
        if (assisting.isNotEmpty())
            Text(
                "Also assisted in ${plural(row.indirectSets, "set")}: " +
                    assisting.take(4).joinToString(", ") { it.name } +
                    if (assisting.size > 4) " +${assisting.size - 4} more" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        Text(
            "Trained directly in ${row.directWorkouts} of ${plural(workouts, "workout")}.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** New personal bests, newest first, each opening its exercise's Progress page. */
@Composable
internal fun AchievementsCard(
    title: String,
    achievements: List<StrengthAchievements.Achievement>,
    format: StrengthFormat,
    openExercise: ((String) -> Unit)?,
    limit: Int,
    seeAll: (() -> Unit)?,
    empty: String =
        "No new personal bests in this period. A PB appears when you beat your best from an earlier workout; the first result of an exercise is its starting benchmark.",
    showExercise: Boolean = true,
) =
    ExpressiveSection(
        title,
        Glyph.TROPHY,
        ChartHue.PLUM,
        trailing = seeAll?.let { { TextButton(onClick = it) { Text("See all") } } },
    ) {
        if (achievements.isEmpty()) Text(empty, style = MaterialTheme.typography.bodyMedium)
        var all by rememberSaveable(title) { mutableStateOf(false) }
        val newest = achievements.asReversed()
        for (achievement in if (all) newest else newest.take(limit)) DashboardRow(
            // Inside one exercise's page the name is already the heading, so the record leads.
            title =
                if (showExercise) achievement.exerciseName()
                else format.records.label(achievement.point),
            detail =
                if (showExercise)
                    format.records.label(achievement.point) +
                        (achievement.date()?.let { " · ${format.friendlyDate(it)}" } ?: "")
                else achievement.date()?.let { format.friendlyDate(it) } ?: "Date unknown",
            value = format.records.compactValue(achievement.point),
            secondary = "was ${format.recordValue(achievement.kind(), achievement.previous)}",
            onClick = openExercise?.let { open -> { open(achievement.exerciseId()) } },
        )
        if (achievements.size > limit)
            TextButton(
                onClick = { all = !all },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(if (all) "Show fewer" else "Show all ${achievements.size}")
            }
    }

/** The period's most recent workouts. */
@Composable
internal fun ReportRecentWorkouts(
    report: StrengthReport.Report,
    format: StrengthFormat,
    seeAll: (() -> Unit)?,
    openWorkout: ((String) -> Unit)?,
) =
    ExpressiveSection(
        "Recent workouts",
        Glyph.LIST,
        ChartHue.PLUM,
        trailing = seeAll?.let { { TextButton(onClick = it) { Text("See all") } } },
    ) {
        if (report.recent.isEmpty())
            Text(
                "No strength workouts in this period.",
                style = MaterialTheme.typography.bodyMedium,
            )
        for (workout in report.recent) DashboardRow(
            title =
                workout.exerciseNames.take(3).joinToString(", ").ifEmpty { "Strength workout" } +
                    if (workout.exerciseNames.size > 3) " +${workout.exerciseNames.size - 3}"
                    else "",
            detail =
                listOfNotNull(
                        format.friendlyDate(workout.date),
                        if (workout.workingSets == 0) "No sets recorded"
                        else plural(workout.workingSets, "working set"),
                        workout.durationMinutes?.let(format::minutes),
                    )
                    .joinToString(" · "),
            value = if (workout.newRecords > 0) "★ ${plural(workout.newRecords, "new PB")}" else "",
            secondary = workout.volumeKg?.let { "${format.volume(it)} volume" },
            onClick = openWorkout?.let { open -> { open(workout.workoutId) } },
        )
    }

/** One bar of a [SelectableBars] chart. A null value is missing data, drawn as a hollow stub. */
internal class BarDatum(
    val label: String,
    val axisLabel: String,
    val value: Double?,
    val valueText: String,
    val note: String? = null,
    val workoutId: String? = null,
    /**
     * A day that has not happened yet: nothing is drawn, because it is neither zero nor missing.
     */
    val upcoming: Boolean = false,
)

/**
 * Bars from zero (never a truncated axis) with a selected bar whose exact value is shown above the
 * chart. Previous/next buttons give a 48 dp way to move the selection; the whole chart has a spoken
 * summary. Missing values are hollow stubs, never zero-height bars.
 */
@Composable
internal fun SelectableBars(
    data: List<BarDatum>,
    summary: String,
    hue: ChartHue,
    tag: String,
    maxText: (Double) -> String,
    openWorkout: ((String) -> Unit)? = null,
    height: Dp = 132.dp,
    /** The bar selected at first; by default the latest with a value. */
    initial: Int? = null,
) {
    if (data.isEmpty()) return
    var selected by
        rememberSaveable(tag, data.size) {
            mutableIntStateOf(
                initial
                    ?: data
                        .indexOfLast { it.value != null && !it.upcoming }
                        .let { if (it < 0) data.size - 1 else it }
            )
        }
    val index = selected.coerceIn(0, data.size - 1)
    val chosen = data[index]
    val accent = chartAccent(hue)
    val colours = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            }
        ) {
            Text(chosen.label, style = MaterialTheme.typography.labelLarge)
            Text(
                chosen.valueText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            chosen.note?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colours.onSurfaceVariant,
                )
            }
        }
        IconButton(
            onClick = { selected = (index - 1).coerceAtLeast(0) },
            enabled = index > 0,
            modifier = Modifier.semantics { contentDescription = "Previous" }.testTag("$tag-prev"),
        ) {
            Text("‹", style = MaterialTheme.typography.headlineSmall)
        }
        IconButton(
            onClick = { selected = (index + 1).coerceAtMost(data.size - 1) },
            enabled = index < data.size - 1,
            modifier = Modifier.semantics { contentDescription = "Next" }.testTag("$tag-next"),
        ) {
            Text("›", style = MaterialTheme.typography.headlineSmall)
        }
    }
    val most = data.mapNotNull { it.value }.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Text(
        "Highest ${maxText(most)}",
        style = MaterialTheme.typography.labelSmall,
        color = colours.onSurfaceVariant,
        modifier = Modifier.clearAndSetSemantics {},
    )
    Row(
        Modifier.fillMaxWidth().height(height).testTag(tag).clearAndSetSemantics {
            contentDescription = summary
        },
        verticalAlignment = Alignment.Bottom,
    ) {
        data.forEachIndexed { i, datum ->
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .clickable { selected = i }
                    .padding(horizontal = if (data.size > 30) 0.5.dp else 2.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val value = datum.value
                if (datum.upcoming) Unit
                else if (value == null)
                    Box(
                        Modifier.fillMaxWidth()
                            .height(6.dp)
                            .background(colours.outlineVariant, RoundedCornerShape(2.dp))
                    )
                else if (value > 0)
                    Box(
                        Modifier.fillMaxWidth()
                            .fillMaxHeight((value / most).toFloat().coerceIn(0.02f, 1f))
                            .background(
                                if (i == index) accent.strong else accent.soft,
                                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                            )
                    )
            }
        }
    }
    HorizontalDivider(color = colours.outlineVariant)
    // Up to a week of bars names every bar; longer charts name the first and last.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (
            data.size <= 7 &&
                wordsFit(
                    maxWidth / data.size,
                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    data.map { it.axisLabel },
                )
        )
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                data.forEachIndexed { i, datum ->
                    Text(
                        datum.axisLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (i == index) FontWeight.Bold else null,
                        color = if (i == index) colours.onSurface else colours.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        else
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                Text(
                    data.first().axisLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colours.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    data.last().axisLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colours.onSurfaceVariant,
                )
            }
    }
    if (data.any { it.value == null && !it.upcoming })
        Row(
            Modifier.clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(12.dp, 6.dp)
                    .background(colours.outlineVariant, RoundedCornerShape(2.dp))
            )
            Text("Not recorded", style = MaterialTheme.typography.labelSmall)
        }
    val id = chosen.workoutId
    if (openWorkout != null && id != null)
        TextButton(
            onClick = { openWorkout(id) },
            modifier = Modifier.heightIn(min = CoachSpace.Touch),
        ) {
            Text("Open this workout")
        }
}

internal enum class TrendMetric(val label: String) {
    WORKOUTS("Workouts"),
    SETS("Working sets"),
    TIME("Training time"),
    PBS("New PBs"),
    EFFORT("Average effort"),
    VOLUME("Comparable volume"),
}

/** One measure at a time over the period, per day, week, month or quarter. */
@Composable
internal fun StrengthTrendCard(report: StrengthReport.Report, format: StrengthFormat) =
    ExpressiveSection(
        "Training over time",
        Glyph.TREND,
        ChartHue.PLUM,
        caption = "${report.range.label} · by ${report.interval.noun}",
    ) {
        var metricName by rememberSaveable { mutableStateOf(TrendMetric.SETS.name) }
        val metric = TrendMetric.valueOf(metricName)
        TonalPills(
            TrendMetric.entries.map { it to it.label },
            metric,
            { metricName = it.name },
            selectedContainer = Discipline.PROGRESS.container(),
            selectedContent = Discipline.PROGRESS.onContainer(),
            unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
            unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
            tag = { "trend-${it.name}" },
            modifier = Modifier.semantics { contentDescription = "Chart measure" },
        )
        val recorded =
            report.buckets.map { bucket ->
                val label = format.bucket(bucket, report.interval)
                val axis = format.axis(bucket, report.interval)
                when (metric) {
                    TrendMetric.WORKOUTS ->
                        BarDatum(
                            label,
                            axis,
                            bucket.workouts.toDouble(),
                            plural(bucket.workouts, "workout"),
                            if (bucket.newRecords > 0) plural(bucket.newRecords, "new PB") else null,
                        )
                    TrendMetric.SETS ->
                        BarDatum(
                            label,
                            axis,
                            bucket.workingSets.toDouble(),
                            plural(bucket.workingSets, "working set"),
                        )
                    TrendMetric.VOLUME ->
                        BarDatum(
                            label,
                            axis,
                            bucket.volumeKg ?: if (bucket.workouts == 0) 0.0 else null,
                            bucket.volumeKg?.let(format::volume)
                                ?: if (bucket.workouts == 0) "No workouts"
                                else "No sets with a known load",
                        )
                    TrendMetric.TIME ->
                        BarDatum(
                            label,
                            axis,
                            bucket.recordedMinutes?.toDouble()
                                ?: if (bucket.workouts == 0) 0.0 else null,
                            bucket.recordedMinutes?.let(format::minutes)
                                ?: if (bucket.workouts == 0) "No workouts" else "Time not recorded",
                            if (bucket.workoutsWithoutDuration > 0)
                                "${plural(bucket.workoutsWithoutDuration, "workout")} without a recorded time"
                            else null,
                        )
                    TrendMetric.PBS ->
                        BarDatum(
                            label,
                            axis,
                            bucket.newRecords.toDouble(),
                            plural(bucket.newRecords, "new PB"),
                        )
                    TrendMetric.EFFORT ->
                        BarDatum(
                            label,
                            axis,
                            bucket.averageEffort ?: if (bucket.workouts == 0) 0.0 else null,
                            bucket.averageEffort?.let { "RPE ${format.oneDecimal(it)}" }
                                ?: if (bucket.workouts == 0) "No workouts"
                                else "Effort not recorded",
                            if (bucket.effortSets in 1 until bucket.workingSets)
                                "Recorded on ${bucket.effortSets} of ${plural(bucket.workingSets, "working set")}"
                            else null,
                        )
                }
            }
        // "This week" always shows Monday to Sunday; days to come are neither zero nor missing.
        val data =
            if (report.interval != StrengthReport.Interval.DAY) recorded
            else
                recorded +
                    (recorded.size until 7).map { offset ->
                        val day = report.start.plusDays(offset.toLong())
                        BarDatum(
                            format.friendlyDate(day),
                            WeekAtAGlance.weekday(day),
                            null,
                            "Still to come",
                            upcoming = true,
                        )
                    }
        val text: (Double) -> String =
            when (metric) {
                TrendMetric.VOLUME -> format::volume
                TrendMetric.TIME -> { minutes -> format.minutes(minutes.toLong()) }
                TrendMetric.EFFORT -> { value -> "RPE ${format.oneDecimal(value)}" }
                else -> { value -> value.toInt().toString() }
            }
        val peak = data.filter { it.value != null }.maxByOrNull { it.value!! }
        SelectableBars(
            data,
            "${metric.label} per ${report.interval.noun}, ${report.range.label}. " +
                (peak?.let { "Highest ${it.valueText} in ${it.label}. " } ?: "") +
                "Latest ${recorded.last().label}: ${recorded.last().valueText}." +
                if (recorded.any { it.value == null })
                    " Some periods have no data for this measure."
                else "",
            ChartHue.PLUM,
            "strength-trend-chart",
            text,
        )
        if (metric == TrendMetric.TIME && report.workoutsWithoutDuration() > 0)
            Text(
                "${plural(report.workoutsWithoutDuration(), "workout")} without a recorded time " +
                    "${if (report.workoutsWithoutDuration() == 1) "is" else "are"} left out, not counted as zero.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("duration-coverage"),
            )
    }

/** Comparable volume per exercise; pre-0.24 loads of unknown meaning are reported separately. */
@Composable
internal fun VolumeByExerciseCard(
    report: StrengthReport.Report,
    format: StrengthFormat,
    openExercise: ((String) -> Unit)?,
) =
    ExpressiveSection(
        "Volume by exercise",
        Glyph.VOLUME,
        ChartHue.PLUM,
        caption = "${report.range.label} · known loads × repetitions",
    ) {
        val known =
            report.exercises
                .filter { (it.loadVolumeKg ?: 0.0) > 0.0 }
                .sortedByDescending { it.loadVolumeKg }
        if (known.isEmpty())
            Text(
                "No sets with a known load in this period.",
                style = MaterialTheme.typography.bodyMedium,
            )
        val most = known.firstOrNull()?.loadVolumeKg ?: 1.0
        val accent = chartAccent(ChartHue.PLUM)
        var all by rememberSaveable { mutableStateOf(false) }
        for (exercise in if (all) known else known.take(8)) {
            val row: @Composable () -> Unit = {
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(min = CoachSpace.Touch)
                        .padding(vertical = 6.dp)
                        .readAsOne(insideButton = openExercise != null),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            exercise.name,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            format.volume(exercise.loadVolumeKg!!),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth()
                            .height(6.dp)
                            .background(accent.soft.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            Modifier.fillMaxWidth((exercise.loadVolumeKg!! / most).toFloat())
                                .fillMaxHeight()
                                .background(accent.strong, RoundedCornerShape(3.dp))
                        )
                    }
                    Text(
                        "${plural(exercise.workingSets, "working set")} · " +
                            plural(exercise.workouts, "workout"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (openExercise != null)
                Surface(
                    onClick = { openExercise(exercise.exerciseId) },
                    modifier = Modifier.buttonRole(),
                    color = androidx.compose.ui.graphics.Color.Transparent,
                ) {
                    row()
                }
            else row()
        }
        if (known.size > 8)
            TextButton(
                onClick = { all = !all },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(if (all) "Show fewer" else "Show all ${known.size} exercises")
            }
        val other = report.exercises.filter { (it.loadVolumeKg ?: 0.0) <= 0.0 }
        if (other.isNotEmpty())
            Text(
                "Also trained without a comparable load: " +
                    other.take(6).joinToString(", ") { it.name } +
                    if (other.size > 6) " +${other.size - 6} more" else "",
                style = MaterialTheme.typography.bodyMedium,
            )
        report.asRecordedVolumeKg.value
            ?.takeIf { it > 0 }
            ?.let {
                Text(
                    "Sets saved before 0.24: ${format.volume(it)} as entered. Whether those " +
                        "weights were each dumbbell or the total is unknown, so they are not added.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        Text(
            "Bodyweight, machine-setting, band and mobility work has no kilogram value here. " +
                "Volume is one view of work done, not a full measure of training.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** Exercises with new PBs in the period, then the PB history. */
@Composable
internal fun StrengthProgressionCard(
    report: StrengthReport.Report,
    format: StrengthFormat,
    openExercise: ((String) -> Unit)?,
) =
    ExpressiveSection(
        "Strength progression",
        Glyph.ARROW_UP,
        ChartHue.PLUM,
        caption = "${report.range.label} · recorded bests",
    ) {
        if (report.improved.isEmpty())
            Text(
                "No new personal bests in this period.",
                style = MaterialTheme.typography.bodyMedium,
            )
        for (exercise in report.improved.take(6)) DashboardRow(
            title = exercise.name,
            detail = "Last on ${format.friendlyDate(exercise.lastDate)}",
            value = "★ ${plural(exercise.newRecords, "new PB")}",
            secondary = null,
            onClick = openExercise?.let { open -> { open(exercise.exerciseId) } },
        )
        if (report.repetitionGains.isNotEmpty())
            Text(
                "More repetitions at a load you had already lifted: " +
                    report.repetitionGains.take(5).joinToString(", ") { it.name } +
                    if (report.repetitionGains.size > 5) " +${report.repetitionGains.size - 5} more"
                    else "",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("repetition-gains"),
            )
        Text(
            "Open an exercise for its estimated maximum, best set at each repetition count and full history.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** Push and pull, upper and lower, single-limb share and movement patterns, in working sets. */
@Composable
internal fun MovementBalanceCard(report: StrengthReport.Report) =
    ExpressiveSection(
        "Movement balance",
        Glyph.SWAP,
        ChartHue.PLUM,
        caption = "${report.range.label} · working sets",
    ) {
        BalanceRow("Push", "Pull", report.pushPull)
        BalanceRow("Upper body", "Lower body", report.upperLower)
        report.unilateralShare.value?.let {
            Text(
                "Single-leg and single-arm work: ${round(it * 100).toInt()}% of working sets",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (report.roles.isNotEmpty()) {
            Text(
                "By movement pattern",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (role in report.roles) Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        "${role.label} ${role.workingSets}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Text(
            "Sets that are neither (such as core or carries) are left out of each pair. There is " +
                "no single right ratio; it depends on what you are training for.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

@Composable
private fun BalanceRow(first: String, second: String, balance: StrengthAnalyticsEngine.Balance) {
    val share = balance.firstShare()
    val accent = chartAccent(ChartHue.PLUM)
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            if (share == null) "$first / $second: no sets"
            else "$first ${balance.first} · $second ${balance.second}",
            style = MaterialTheme.typography.titleSmall,
        )
        if (share != null)
            Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
                if (balance.first > 0)
                    Box(
                        Modifier.weight(balance.first.toFloat())
                            .fillMaxHeight()
                            .background(accent.strong)
                    )
                if (balance.second > 0)
                    Box(
                        Modifier.weight(balance.second.toFloat())
                            .fillMaxHeight()
                            .background(accent.soft)
                    )
            }
    }
}

/**
 * One exercise's performance history (Part 8F.4), adapted to how it is logged. Variants are never
 * mixed; estimates are labelled; machine and band settings stay labels.
 */
@Composable
internal fun ExerciseAnalyticsContent(
    model: ExerciseAnalytics.Model,
    format: StrengthFormat,
    selectVariant: (String) -> Unit,
    openWorkout: ((String) -> Unit)?,
) {
    if (!model.hasHistory()) {
        ProgressEmptyState(
            Glyph.DUMBBELL,
            "No workouts with ${model.name} yet",
            "Log a workout with this exercise to start its history.",
            "Your best sets, records and trends will appear here.",
        )
        return
    }
    val selected = model.selected
    if (model.variants.size > 1 && selected != null) {
        Text(
            "History",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TonalPills(
            model.variants.map { it.id to it.label },
            selected.id,
            selectVariant,
            selectedContainer = Discipline.STRENGTH.container(),
            selectedContent = Discipline.STRENGTH.onContainer(),
            unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
            unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
            tag = { "variant-$it" },
            modifier = Modifier.semantics { contentDescription = "Equipment or load history" },
        )
        Text(
            "Each history is kept separate; results are only compared within one.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val tiles = mutableListOf<Kpi>()
    for (point in model.best) tiles +=
        Kpi(
            shortRecordTitle(point, format),
            format.records.compactValue(point),
            point.date()?.let { format.friendlyDate(it) } ?: "Date unknown",
        )
    model.bestEstimate?.let {
        tiles += Kpi("Estimated max", "~${format.mass(it.value())}", "Estimate, not a lift")
    }
    tiles +=
        Kpi(
            if (model.profile == ExerciseAnalytics.Profile.MOBILITY) "Sessions" else "Workouts",
            model.workouts.toString(),
            "${model.workoutsLast12Weeks} in the last 12 weeks",
        )
    model.volumeKg.value
        ?.takeIf { it > 0 }
        ?.let { tiles += Kpi("Volume", format.volume(it), "Known loads × repetitions") }
    model.relative.value?.let {
        tiles += Kpi("Relative", "${format.oneDecimal(it)} × body weight", "Best set ÷ body weight")
    }
    model.lastDate?.let {
        if (tiles.size % 2 == 1) tiles += Kpi("Last done", format.friendlyDate(it), "Most recent")
    }
    KpiGrid(tiles)
    if (model.settingLabels.isNotEmpty())
        Text(
            "Settings used: ${model.settingLabels.joinToString(", ")}. Compare results only at " +
                "the same setting on the same machine.",
            style = MaterialTheme.typography.bodyMedium,
        )
    ExerciseTrend(model, format, openWorkout)
    if (model.repRecords.isNotEmpty())
        ExpressiveSection(
            "Best load at each repetition count",
            Glyph.LIST,
            ChartHue.PLUM,
            caption = "Only counts you have done",
        ) {
            for (record in model.repRecords) DashboardRow(
                title = plural(record.repetitions, "repetition"),
                detail = record.date?.let(format.friendlyDate) ?: "Date unknown",
                value = format.mass(record.loadKg),
                secondary = null,
                onClick = record.workoutId?.let { id -> openWorkout?.let { { it(id) } } },
            )
        }
    if (model.profile != ExerciseAnalytics.Profile.MOBILITY)
        AchievementsCard(
            "PB history",
            model.improvements,
            format,
            null,
            limit = 5,
            seeAll = null,
            empty = "No PBs beaten yet. Your first workout sets the starting record.",
            showExercise = false,
        )
    ExpressiveSection("Recent workouts", Glyph.CALENDAR, ChartHue.PLUM) {
        val mobility = model.profile == ExerciseAnalytics.Profile.MOBILITY
        for (session in model.sessions.takeLast(6).asReversed()) DashboardRow(
            title = format.friendlyDate(session.date),
            detail =
                listOfNotNull(
                        // Stretches are not working sets, so their rows count what was done.
                        if (mobility) plural(session.sets.count { !it.warmUp() }, "set")
                        else plural(session.workingSets, "working set"),
                        if (session.dropStages > 0) plural(session.dropStages, "drop stage")
                        else null,
                        session.settings.takeIf { it.isNotEmpty() }?.joinToString(", "),
                    )
                    .joinToString(" · "),
            value =
                if (mobility)
                    session.sets
                        .mapNotNull { it.durationSeconds() }
                        .maxOrNull()
                        ?.let { "${StrengthMeasurementPolicy.duration(it)} longest" }
                        ?: session.sets
                            .maxOfOrNull { it.reps() }
                            ?.takeIf { it > 0 }
                            ?.let { plural(it, "rep") }
                        ?: ""
                else sessionHeadline(session, format),
            secondary = session.volumeKg?.let { "${format.volume(it)} volume" },
            onClick = openWorkout?.let { open -> { open(session.workoutId) } },
        )
    }
    if (model.conventions.isNotEmpty() || model.limitations.isNotEmpty())
        WhyDetails(
            (model.conventions + model.limitations).joinToString("\n"),
            "About these figures",
        )
}

private fun shortRecordTitle(point: StrengthRecords.Point, format: StrengthFormat): String =
    when (point.key()!!.kind()!!) {
        StrengthRecords.Kind.HEAVIEST_LOAD -> "Best set"
        StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "Most repetitions"
        StrengthRecords.Kind.DURATION -> "Longest hold"
        StrengthRecords.Kind.DISTANCE -> "Furthest"
        StrengthRecords.Kind.FASTEST_DISTANCE,
        StrengthRecords.Kind.FASTEST_REPETITIONS -> "Fastest ${format.records.over(point.key()!!)}"
        StrengthRecords.Kind.DISTANCE_IN_TIME -> "Furthest in ${format.records.over(point.key()!!)}"
        StrengthRecords.Kind.REPETITIONS_IN_TIME ->
            "Most reps in ${format.records.over(point.key()!!)}"
        StrengthRecords.Kind.LOAD_FOR_DISTANCE ->
            "Heaviest over ${format.records.over(point.key()!!)}"
        else -> "Record"
    }

private fun sessionHeadline(session: ExerciseAnalytics.Session, format: StrengthFormat): String {
    session.topLoadKg?.let {
        return "${format.mass(it)} × ${session.topLoadReps ?: 0}"
    }
    session.longestSeconds?.let {
        return StrengthMeasurementPolicy.duration(it)
    }
    session.longestMetres?.let {
        return "${format.decimal(it)} m"
    }
    session.bestReps?.let {
        return plural(it, "rep")
    }
    return ""
}

private enum class ExerciseMeasure(val label: String) {
    TOP("Top set"),
    ESTIMATE("Estimated max"),
    REPS("Repetitions"),
    TIME("Time"),
    DISTANCE("Distance"),
}

@Composable
private fun ExerciseTrend(
    model: ExerciseAnalytics.Model,
    format: StrengthFormat,
    openWorkout: ((String) -> Unit)?,
) {
    // Mobility has no performance trend: a longer stretch is not necessarily better mobility.
    if (model.profile == ExerciseAnalytics.Profile.MOBILITY) return
    val sessions = model.sessions.takeLast(24)
    if (sessions.size < 2) return
    val measures = buildList {
        if (sessions.any { it.topLoadKg != null }) add(ExerciseMeasure.TOP)
        if (sessions.any { it.estimateKg != null }) add(ExerciseMeasure.ESTIMATE)
        if (sessions.any { it.longestSeconds != null }) add(ExerciseMeasure.TIME)
        if (sessions.any { it.longestMetres != null }) add(ExerciseMeasure.DISTANCE)
        if (isEmpty() || sessions.any { it.topLoadKg == null && it.bestReps != null })
            add(ExerciseMeasure.REPS)
    }
    var measureName by rememberSaveable(model.exerciseId) { mutableStateOf(measures.first().name) }
    val measure =
        ExerciseMeasure.entries.firstOrNull { it.name == measureName && it in measures }
            ?: measures.first()
    ExpressiveSection(
        "Trend",
        Glyph.TREND,
        ChartHue.PLUM,
        caption = "Last ${plural(sessions.size, "workout")} in this history",
    ) {
        if (measures.size > 1)
            TonalPills(
                measures.map { it to it.label },
                measure,
                { measureName = it.name },
                selectedContainer = Discipline.STRENGTH.container(),
                selectedContent = Discipline.STRENGTH.onContainer(),
                unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
                unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                tag = { "exercise-measure-${it.name}" },
                modifier = Modifier.semantics { contentDescription = "Chart measure" },
            )
        val data =
            sessions.map { session ->
                val value: Double? =
                    when (measure) {
                        ExerciseMeasure.TOP -> session.topLoadKg
                        ExerciseMeasure.ESTIMATE -> session.estimateKg
                        ExerciseMeasure.REPS -> session.bestReps?.toDouble()
                        ExerciseMeasure.TIME -> session.longestSeconds?.toDouble()
                        ExerciseMeasure.DISTANCE -> session.longestMetres
                    }
                BarDatum(
                    format.friendlyDate(session.date),
                    format.shortDate(session.date),
                    value,
                    when {
                        value == null -> "Not recorded in this workout"
                        measure == ExerciseMeasure.TOP ->
                            "${format.mass(value)} × ${session.topLoadReps ?: 0}"
                        measure == ExerciseMeasure.ESTIMATE -> "~${format.mass(value)} (estimate)"
                        measure == ExerciseMeasure.REPS -> plural(value.toInt(), "repetition")
                        measure == ExerciseMeasure.TIME ->
                            StrengthMeasurementPolicy.duration(value.toLong())
                        else -> "${format.decimal(value)} m"
                    },
                    session.settings
                        .takeIf { it.isNotEmpty() }
                        ?.let { "Setting ${it.joinToString(", ")}" },
                    session.workoutId,
                )
            }
        val maxText: (Double) -> String =
            when (measure) {
                ExerciseMeasure.TOP,
                ExerciseMeasure.ESTIMATE -> format::mass
                ExerciseMeasure.REPS -> { it -> plural(it.toInt(), "rep") }
                ExerciseMeasure.TIME -> { it -> StrengthMeasurementPolicy.duration(it.toLong()) }
                ExerciseMeasure.DISTANCE -> { it -> "${format.decimal(it)} m" }
            }
        val first = data.firstOrNull { it.value != null }
        val last = data.lastOrNull { it.value != null }
        SelectableBars(
            data,
            "${measure.label} for each of the last ${data.size} workouts. " +
                (first?.let { "First ${it.valueText} on ${it.label}. " } ?: "") +
                (last?.let { "Latest ${it.valueText} on ${it.label}." } ?: ""),
            ChartHue.PLUM,
            "exercise-trend-chart",
            maxText,
            openWorkout,
        )
        if (measure == ExerciseMeasure.ESTIMATE)
            Text(
                "Estimated from sets of 2–10 repetitions. An estimate, not a lift you have done.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        GlossaryLink(
            org.racedaydreams.domain.presentation.TrainingGlossary.Term.entries.filter {
                it.group == org.racedaydreams.domain.presentation.TrainingGlossary.Group.STRENGTH
            }
        )
    }
}
