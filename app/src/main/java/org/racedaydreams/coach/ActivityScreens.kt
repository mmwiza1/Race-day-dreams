@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.activity.*
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SplitAnalysis
import org.racedaydreams.domain.activity.SplitCalculator

@Composable
fun ActivityHistoryScreen(
    state: CoachUiState,
    open: (String) -> Unit,
    openStrength: (String) -> Unit = {},
    openClimb: (String) -> Unit = {},
    loadSummaryPage: (suspend (java.time.Instant?, String?, Int) -> List<ActivityRecord>)? = null,
    refreshHealth: (() -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    SharedActivityHistoryScreen(
        state,
        open,
        openStrength,
        openClimb,
        loadSummaryPage
            ?: { instant, id, limit ->
                withContext(Dispatchers.IO) {
                    org.racedaydreams.data
                        .FeatureStore(context)
                        .activitySummaryPage(instant, id, limit)
                }
            },
        ::displayActivityDate,
        { instant, offset -> friendlyDate(instant.atOffset(offset).toLocalDate()) },
        { formatDistance(it, state) },
        ::recordedElapsedPace,
        "No completed workouts have been added. Connect Health Connect or enter an optional completed assessment to begin your history.",
        movingPace = ::recordedMovingPace,
        syncStatus = refreshHealth?.let { refresh -> { HealthActivityStatus(state, refresh) } },
    )
}

@Composable
fun ActivityDetailScreen(state: CoachUiState, model: CoachViewModel, id: String?) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val retained by
        produceState<ActivityRecord?>(null, id, state.activities) {
            value =
                withContext(Dispatchers.IO) {
                    id?.let { org.racedaydreams.data.FeatureStore(context).activityDetail(it) }
                }
        }
    val activity = retained ?: state.activities.firstOrNull { it.id() == id }
    var deleted by rememberSaveable(id) { mutableStateOf(false) }
    if (deleted) {
        CoachPage {
            CoachHeading("Run deleted")
            Text("Weekly totals, personal bests and shoe distance no longer include this run.")
        }
        return
    }
    if (activity == null) {
        CoachPage {
            CoachHeading("Activity unavailable")
            Text(
                "This activity is no longer in local history. A source may have updated or removed it."
            )
        }
        return
    }
    var imperial by
        rememberSaveable(activity.id()) {
            mutableStateOf(state.profile?.preferences()?.units() == UnitSystem.IMPERIAL)
        }
    val splitUnits = if (imperial) UnitSystem.IMPERIAL else UnitSystem.METRIC
    val analysis by
        produceState<SplitAnalysis?>(null, activity, splitUnits) {
            value =
                withContext(Dispatchers.Default) { SplitCalculator.calculate(activity, splitUnits) }
        }
    var chooseShoe by rememberSaveable { mutableStateOf(false) }
    val assessment = state.assessments.firstOrNull { it.activityId() == activity.id() }
    CoachPage {
        // A compact running header: the start date and time as the eyebrow, the title as heading.
        ScreenHeader(
            Discipline.RUNNING,
            Glyph.RUN,
            localStartLabel(activity.start(), context),
            if (assessment != null) "Assessment run" else "Run detail",
        )
        if (activity.startOffset() == null)
            Text(
                "The source did not provide a time-zone offset; this time is shown in your device's time zone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        // UX26-006: the figures people open a run for come first; everything else is one tap
        // away and nothing has been removed.
        RecordedRunSummary(activity, state)
        Text(
            "Source: ${org.racedaydreams.domain.activity.ActivitySources.friendly(activity.source())}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RecordedHeartRateSummary(activity)
        // A distance correction removes the GPS samples (UX26-002): GPS kilometres no longer apply.
        RecordedRouteCard(
            activity,
            gpsDistanceStands = retained?.let { it.samples().isNotEmpty() } ?: true,
        )
        // UX26-006: a run with no usable samples has one line here, not an empty chart.
        val splitAnalysis = analysis
        SharedRunSplits(activity.id(), analysis, imperial) { imperial = it }
        SharedRunLaps(activity) { formatDistance(it, state) }
        StructuredRunSection(state, model, activity)
        SharedPlannedAndActual(state, activity) { formatDistance(it, state) }
        SharedLinkedResults(state, activity)
        SharedRunComparison(
            activity,
            state.activities,
            imperial,
            state.busy,
            { localStartLabel(it.start(), context) },
            model.runningEvidence::reviewDuplicate,
            model.runningEvidence::removeLocalDuplicate,
        )
        SpontaneousAssociation(state, model, activity)
        RunFeedbackSection(state, model, activity)
        SharedAssessmentFindings(state, activity)
        SharedRunDurabilityCard(
            activity,
            state.profile?.preferences()?.units() == org.racedaydreams.domain.UnitSystem.IMPERIAL,
            ::formatPaceSeconds,
            ::decimal,
        )
        ExpandableSection(
            "Compare and look back",
            "Similar runs and your Dream Route",
            "run-detail-compare",
            glyph = Glyph.TREND,
        ) {
            RunComparisonSection(state, activity)
            DreamRouteSection(activity)
        }
        ExpandableSection(
            "Shoe and your notes",
            "Shoe, comfort, effort and notes",
            "run-detail-notes",
            glyph = Glyph.LIST,
        ) {
            val shoe = state.shoes.firstOrNull { it.id() == activity.shoeId() }
            ExpressiveSection("Shoe and your notes", Glyph.LIST, ChartHue.BLUE) {
                Text(
                    shoe?.let {
                        "Shoe: ${it.brand()} ${it.model()}${if (it.retired()) " · retired" else ""}"
                    } ?: "No shoe assigned",
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedButton(
                    onClick = { chooseShoe = true },
                    enabled = !state.busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Change shoe assignment")
                }
                org.racedaydreams.coach.activity.SharedRunNotes(activity, state.busy) {
                    notes,
                    effort ->
                    model.runningEvidence.saveNotes(activity.id(), notes, effort)
                }
            }
            if (activity.shoeId() != null)
                CheckRow(
                    "I noted discomfort while wearing this shoe (no cause inferred)",
                    activity.id() in state.shoeDiscomfort,
                ) {
                    model.runningEvidence.shoeDiscomfort(activity.id(), it)
                }
        }
        ExpandableSection(
            "Manage and source",
            "Correct or delete, and where this run came from",
            "run-detail-manage",
            glyph = Glyph.TUNE,
        ) {
            SharedRunManagement(
                activity,
                state.profile?.preferences()?.units() == UnitSystem.IMPERIAL,
                state.busy,
                { metres, moving ->
                    model.runningEvidence.correctRun(activity.id(), metres, moving)
                },
                { model.runningEvidence.deleteRun(activity.id()) { deleted = true } },
            )
            ExpressiveSection("Source and measurements", Glyph.LIST, ChartHue.TEAL) {
                SharedRunSource(activity)
            }
        }
    }
    if (chooseShoe)
        AlertDialog(
            onDismissRequest = { chooseShoe = false },
            title = { Text("Assign a shoe") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                chooseShoe = false
                                model.runningEvidence.assignShoe(activity.id(), null)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("No shoe")
                        }
                    }
                    items(state.shoes, key = { it.id() }) { shoe ->
                        TextButton(
                            onClick = {
                                chooseShoe = false
                                model.runningEvidence.assignShoe(activity.id(), shoe.id())
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(
                                "${shoe.brand()} ${shoe.model()}${if (shoe.retired()) " · retired" else ""}"
                            )
                        }
                    }
                    if (state.shoes.isEmpty())
                        item { Text("Add shoes from Progress or Settings first.") }
                }
            },
            confirmButton = { TextButton(onClick = { chooseShoe = false }) { Text("Close") } },
        )
}

/**
 * The run's start for display only: the device's time zone and locale, the weekday and full date,
 * then the time in the system's 12- or 24-hour setting (for example "Monday 23 November 2026 ·
 * 12:08"). The stored instant and offset are unchanged.
 */
private fun localStartLabel(start: java.time.Instant, context: android.content.Context): String {
    val locale = java.util.Locale.getDefault()
    val local = start.atZone(java.time.ZoneId.systemDefault())
    val date =
        java.time.format.DateTimeFormatter.ofPattern(
            android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMMMyyyy")
                .replace(",", ""),
            locale,
        )
    val time =
        java.time.format.DateTimeFormatter.ofPattern(
            android.text.format.DateFormat.getBestDateTimePattern(
                locale,
                if (android.text.format.DateFormat.is24HourFormat(context)) "Hm" else "hma",
            ),
            locale,
        )
    return "${local.format(date)} · ${local.format(time)}"
}
