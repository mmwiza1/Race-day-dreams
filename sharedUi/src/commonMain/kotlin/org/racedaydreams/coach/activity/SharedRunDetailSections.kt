package org.racedaydreams.coach.activity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.AssessmentAnalyzer
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.time.*

/*
 * The run-detail sections Android and iPhone share (0.31, PA26-023). They were Android's; the
 * iPhone page had none of laps, planned and actual, proposals or measurements.
 */

object RunDetailText {
    fun decimal(value: Double): String {
        val tenths = kotlin.math.round(kotlin.math.abs(value) * 10).toLong()
        return (if (value < 0 && tenths > 0) "-" else "") + "${tenths / 10}.${tenths % 10}"
    }

    fun pace(seconds: Double): String {
        val rounded = kotlin.math.round(seconds).toLong()
        return "${rounded / 60}:${(rounded % 60).toString().padStart(2, '0')}"
    }
}

/** Distance splits with the fastest and slowest named; no usable samples is said in words. */
@Composable
fun SharedRunSplits(
    activityId: String,
    splitAnalysis: SplitAnalysis?,
    imperial: Boolean,
    onImperial: (Boolean) -> Unit,
) {
    val units = if (imperial) "mi" else "km"
    SectionLabel("Distance splits", Glyph.VOLUME, ChartHue.BLUE)
    if (splitAnalysis?.splits()?.isNotEmpty() == true)
        CheckRow(
            "Show mile splits instead of kilometre splits",
            imperial,
            onCheckedChange = onImperial,
        )
    if (splitAnalysis == null) Text("Working out your splits…")
    else {
        if (splitAnalysis.splits().isEmpty())
            Text("This run has no detailed distance and time, so splits cannot be shown.")
        // The last reason is how splits are worked out; the ones before it are about this run.
        splitAnalysis.reasons().dropLast(1).forEach {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        var selectedSplit by rememberSaveable(activityId, imperial) { mutableIntStateOf(1) }
        val fastestPace = splitAnalysis.splits().minOfOrNull { it.secondsPerKilometre() }
        // Fastest and slowest are named among complete splits only (as the route card does),
        // and only when there are at least two to compare. Values are the recorded ones.
        val complete = splitAnalysis.splits().filterNot { it.partial() }
        val fastestNumber =
            complete.takeIf { it.size > 1 }?.minByOrNull { it.secondsPerKilometre() }?.number()
        val slowestNumber =
            complete
                .takeIf { it.size > 1 }
                ?.maxByOrNull { it.secondsPerKilometre() }
                ?.number()
                ?.takeIf { it != fastestNumber }
        if (splitAnalysis.splits().isNotEmpty()) {
            Text(
                "Tap a split for its details · a longer bar means a faster recorded pace",
                style = MaterialTheme.typography.bodySmall,
            )
            Panel(contentPadding = PaddingValues(8.dp)) {
                splitAnalysis.splits().forEach { split ->
                    SplitRow(
                        split,
                        selected = selectedSplit == split.number(),
                        fastest = split.number() == fastestNumber,
                        slowest = split.number() == slowestNumber,
                        fastestPace = fastestPace,
                        imperial = imperial,
                        units = units,
                    ) {
                        selectedSplit = split.number()
                    }
                }
            }
            splitAnalysis.reasons().lastOrNull()?.let {
                WhyDetails(it, "How splits are worked out")
            }
        }
    }
}

@Composable
fun SharedRunLaps(activity: ActivityRecord, distance: (Double) -> String) {
    if (activity.laps().isNotEmpty()) {
        SectionLabel("Recorded laps / intervals", Glyph.LIST, ChartHue.TEAL)
        Panel {
            activity.laps().forEachIndexed { index, lap ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surface)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        lap.label()?.takeIf { it.isNotBlank() } ?: "Lap ${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Elapsed: ${PaceCalculator.formatTime(Durations.between(lap.start(), lap.end()))}"
                    )
                    lap.distanceMetres()?.let { Text(distance(it)) }
                    lap.plannedSegmentId()?.let { Text("Linked planned segment: $it") }
                }
            }
        }
    }
}

@Composable
fun SharedPlannedAndActual(
    state: CoachUiState,
    activity: ActivityRecord,
    distance: (Double) -> String,
) {
    val response = state.runResponses.firstOrNull { it.activityId() == activity.id() }
    val planned =
        state.planVersions
            .firstOrNull { it.id() == response?.planVersionId() }
            ?.plan()
            ?.workouts()
            ?.firstOrNull { it.id() == response?.plannedWorkoutId() }
            ?: state.plannedWorkouts.firstOrNull { it.id() == activity.plannedWorkoutId() }
    if (planned != null || activity.plannedWorkoutId() != null)
        SectionLabel("Planned and actual", Glyph.FLAG, ChartHue.BLUE)
    if (planned == null) {
        if (activity.plannedWorkoutId() != null)
            Text("The planned workout linked to this run is not available. Your result is safe.")
    } else
        Panel {
            Text(
                "Planned: ${CalendarData.label(planned)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            planned.distanceKm()?.let { Text("Planned distance: ${distance(it * 1000)}") }
            planned.duration()?.let { Text("Planned duration: ${PaceCalculator.formatTime(it)}") }
            activity.distanceMetres()?.let { actual ->
                Text("Actual distance: ${distance(actual)}")
                planned.distanceKm()?.let { target ->
                    Text("Distance difference: ${RunDetailText.decimal(actual / 1000 - target)} km")
                }
            }
            Text(
                "The planned workout is kept separately from what you did.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
}

@Composable
fun SharedLinkedResults(state: CoachUiState, activity: ActivityRecord) {
    val results = state.results.filter { it.activityId() == activity.id() }
    if (results.isNotEmpty())
        Panel {
            Text(
                "Linked performance results",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            results.forEach {
                Text(
                    "${it.distance().label()}: ${PaceCalculator.formatTime(it.duration())} · ${it.source().name.lowercase().replace('_', ' ')}"
                )
            }
            Text(
                "Compare it with your other results in Progress.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
}

@Composable
fun SharedAssessmentFindings(state: CoachUiState, activity: ActivityRecord) {
    val assessment = state.assessments.firstOrNull { it.activityId() == activity.id() }
    val assessmentSummary =
        remember(activity, assessment, state.baseline) {
            assessment?.let { AssessmentAnalyzer.analyze(it, activity, state.baseline) }
        }
    assessmentSummary?.let { summary ->
        ExpressiveSection("What this assessment tells us", Glyph.SPARK, ChartHue.BLUE) {
            Text("Mode: ${assessment!!.assessment().mode().name.lowercase().replace('_', ' ')}")
            summary.confidence()?.let { Text("Baseline confidence: ${it.name.lowercase()}") }
            summary.findings().forEach { Text(it) }
        }
    }
}

/** Measurements the source recorded. One it did not record is not shown as zero. */
@Composable
fun SharedRunSource(activity: ActivityRecord) {
    activity.elevationGainMetres()?.let {
        Text("Recorded elevation gain: ${RunDetailText.decimal(it)} m")
    }
    activity.cadence()?.let { Text("Recorded cadence: ${RunDetailText.decimal(it)} steps/min") }
    activity.rpe()?.let { Text("Manually entered effort: ${RunDetailText.decimal(it)}/10") }
    WhyDetails(
        "Provider: ${activity.source().provider()}\nOrigin: ${activity.source().originPackage() ?: "Unavailable"}\nRecord: ${activity.source().recordId()}",
        "Technical data source",
    )

    Text(
        "Values absent from the source remain unavailable. Elapsed time is not presented as moving time.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Run Score, any plan adjustment to decide on, and the link to a planned workout. */
@Composable
fun SharedRunPlanFeedback(
    state: CoachUiState,
    activity: ActivityRecord,
    today: LocalDate,
    date: (LocalDate) -> String,
    distance: (Double) -> String,
    decide: (AdjustmentProposal, String) -> Unit,
    link: (activity: String, version: String, workout: String) -> Unit,
) {
    val currentPlan = state.currentPlan
    val response = state.runResponses.firstOrNull { it.activityId() == activity.id() }
    val version = state.planVersions.firstOrNull { it.id() == response?.planVersionId() }
    val planned =
        version?.plan()?.workouts()?.firstOrNull { it.id() == response?.plannedWorkoutId() }
    val feedback by
        produceState<RunFeedback?>(null, activity, planned, response) {
            value =
                withContext(kotlinx.coroutines.Dispatchers.Default) {
                    runCatching { RunScoreEngine.analyse(planned, activity, response) }.getOrNull()
                }
        }
    SectionLabel(
        if (planned == null) "Run Analysis" else "Run Score and feedback",
        Glyph.SPARK,
        ChartHue.VIOLET,
    )
    feedback?.let { SharedRunFeedbackCard(it) }
    if (planned != null) {
        if (state.proposals.isEmpty())
            Text(
                "No change to your programme is suggested. This run still counts in later reviews."
            )
        else {
            Text(
                "Review the rest of your week. These suggestions use your recorded running and strength, not your Run Score."
            )
            state.proposals.forEach { proposal ->
                AdjustmentCard(proposal, state.busy) { decide(proposal, it) }
            }
        }
    }
    if (planned != null) {
        Panel {
            Text(
                "Planned workout · version ${version.version()}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text("${date(planned.date())} · ${CalendarData.label(planned)}")
            planned.distanceKm()?.let { Text("Planned distance: ${distance(it * 1000)}") }
            planned.duration()?.let { Text("Planned duration: ${it.getSeconds() / 60} min") }
            Text(planned.note() ?: "No recorded explanation.")
            Text(
                "What you did and how you felt are kept separately. One session cannot show that your fitness has improved."
            )
        }
    } else {
        var showLink by rememberSaveable { mutableStateOf(false) }
        if (currentPlan != null) {
            ActionGroup(null) {
                ActionRow(
                    if (showLink) "Hide planned workouts" else "Link to a planned workout…",
                    "Count this run as one of your recent planned sessions",
                ) {
                    showLink = !showLink
                }
            }
            if (showLink) {
                var others by rememberSaveable { mutableStateOf(false) }
                val choices =
                    linkChoices(
                        currentPlan.plan().workouts().filter { workout ->
                            workout.date().toEpochDay() <= today.toEpochDay() &&
                                state.activities.none { it.plannedWorkoutId() == workout.id() }
                        },
                        org.racedaydreams.domain.activity.ActivityDates.localDate(activity),
                    )
                if (choices.near.isEmpty())
                    Text("No unlinked session was planned within two days of this run.")
                (choices.near + if (others) choices.others else emptyList()).forEach { w ->
                    OutlinedButton(
                        onClick = {
                            link(activity.id(), currentPlan.id(), w.id())
                            showLink = false
                        },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            "${date(w.date())} · ${CalendarData.label(w)} · ${w.distanceKm()?.let { distance(it * 1000) } ?: "timed"}"
                        )
                    }
                }
                if (choices.others.isNotEmpty() && !others)
                    TextButton(
                        onClick = { others = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Show sessions from other days")
                    }
            }
        }
    }
}

/**
 * One distance split as a table row: number, recorded time and pace, a pace bar (longer means
 * faster) and sample-based extras. Fastest and slowest are named in words; the selected row is
 * tinted and labelled. Values are the existing split analysis, unchanged.
 */
@Composable
private fun SplitRow(
    split: org.racedaydreams.domain.activity.RunSplit,
    selected: Boolean,
    fastest: Boolean,
    slowest: Boolean,
    fastestPace: Double?,
    imperial: Boolean,
    units: String,
    select: () -> Unit,
) {
    val tones = chartAccent(ChartHue.BLUE)
    Surface(
        onClick = select,
        color = if (selected) tones.soft.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(20.dp),
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("run-split-${split.number()}")
                .semantics {
                    role = androidx.compose.ui.semantics.Role.Button
                    stateDescription = if (selected) "Selected split" else "Recorded split"
                },
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val length =
                if (imperial) split.distanceMetres() / 1609.344 else split.distanceMetres() / 1000.0
            val pace = split.secondsPerKilometre() * if (imperial) 1.609344 else 1.0
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (split.partial()) "Last ${RunDetailText.decimal(length)} $units"
                    else "$units ${split.number()}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (selected)
                    Text("✓", color = tones.strong, modifier = Modifier.clearAndSetSemantics {})
                if (fastest) FigureTag("Fastest", ChartHue.BLUE)
                if (slowest) FigureTag("Slowest", ChartHue.BLUE)
                Text(
                    "${RunDetailText.pace(pace)}/$units",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = {
                    ((fastestPace ?: split.secondsPerKilometre()) / split.secondsPerKilometre())
                        .toFloat()
                        .coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
                color = if (selected || fastest) tones.strong else tones.soft,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            if (!selected) return@Column
            Text(
                "${RunDetailText.decimal(length)} $units in ${PaceCalculator.formatTime(split.duration())}",
                style = MaterialTheme.typography.bodyMedium,
            )
            listOfNotNull(
                    split.averageHeartRate()?.let {
                        "Average heart rate: ${RunDetailText.decimal(it)} bpm"
                    },
                    split.elevationChangeMetres()?.let {
                        "Elevation change: ${RunDetailText.decimal(it)} m"
                    },
                    split.cadence()?.let { "Cadence: ${RunDetailText.decimal(it)} steps/min" },
                )
                .forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }
}

/** UX-12: the sessions a run most likely was come first; any other day must be asked for. */
internal class LinkChoices(val near: List<PlannedWorkout>, val others: List<PlannedWorkout>)

internal fun linkChoices(workouts: List<PlannedWorkout>, run: LocalDate): LinkChoices {
    fun away(workout: PlannedWorkout) = abs(workout.date().toEpochDay() - run.toEpochDay())
    val (near, others) =
        workouts.sortedWith(compareBy(::away, { it.date().toEpochDay() })).partition {
            away(it) <= 2
        }
    return LinkChoices(near, others.take(14))
}
