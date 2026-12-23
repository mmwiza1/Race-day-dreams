package org.racedaydreams.coach.activity

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.coach.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.execution.WorkoutExecutionEngine.Step
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.SqliteRunningSupportArchives.StructuredRun

/** One planned step beside what was observed of it. Nothing unobserved is assumed. */
data class StructuredStepReview(
    val step: Step,
    val outcome: String,
    /** Active milliseconds and metres, when both ends of the step were recorded. */
    val observed: Pair<Long, Double>?,
    val pace: Double?,
    val comparison: String?,
) {
    companion object {
        fun of(run: StructuredRun, activity: ActivityRecord): List<StructuredStepReview> {
            val continuous =
                activity.samples().isNotEmpty() &&
                    activity.samples().drop(1).none { it.discontinuity() }
            return run.steps.mapIndexed { index, step ->
                val events = run.events.filter { it.step == index }
                val start = events.lastOrNull { it.type == "STEP_STARTED" }
                val end =
                    events.lastOrNull {
                        it.type in
                            listOf("STEP_COMPLETED", "STEP_SKIPPED", "WORKOUT_FINISHED_EARLY")
                    }
                val observed =
                    if (start == null || end == null) null
                    else end.activeMillis - start.activeMillis to end.metres - start.metres
                val pace =
                    observed
                        ?.takeIf { (_, metres) -> metres > 0 && continuous }
                        // Milliseconds a metre are seconds a kilometre.
                        ?.let { (millis, metres) -> millis / metres }
                StructuredStepReview(
                    step,
                    when (end?.type) {
                        "STEP_COMPLETED" -> "Completed"
                        "STEP_SKIPPED" -> "Skipped by runner"
                        else -> "Not completed in retained evidence"
                    },
                    observed,
                    pace,
                    compared(pace, step.fastPace(), step.slowPace()),
                )
            }
        }

        private fun compared(pace: Double?, fast: Double?, slow: Double?): String? =
            when {
                pace == null || fast == null || slow == null -> null
                pace in fast..slow -> "Within intended pace range"
                pace < fast ->
                    "Approximately ${(fast - pace).toInt()} sec/km faster than target. Faster is not always better."
                else ->
                    "Approximately ${(pace - slow).toInt()} sec/km slower than target; conditions and effort matter"
            }
    }
}

/** Planned-step review of a structured run or race, on Android and iPhone (0.31, PM31-04). */
@Composable
fun SharedStructuredRunSection(
    run: StructuredRun,
    activity: ActivityRecord,
    state: CoachUiState,
    newId: () -> String,
    saveResult: (RecordedResult) -> Unit,
) {
    val rows = remember(run, activity) { StructuredStepReview.of(run, activity) }
    val race = run.mode == "race"
    SemanticCard(Tile.Progress) {
        Text(
            if (race) "Race execution" else "Structured execution",
            style = MaterialTheme.typography.titleLarge,
        )
        WhyDetails(
            "Compared with the exact preserved prescription; later plan edits do not change this record. Recovery averages are never compared with work targets.",
            "About this analysis",
        )
        val work =
            state.runResponses
                .firstOrNull { it.activityId() == activity.id() }
                ?.steps()
                ?.filter {
                    it.kind() == WorkoutSegment.Kind.RUN &&
                        it.reliablePace() &&
                        it.metres() > 0 &&
                        it.fastPace() != null &&
                        it.slowPace() != null
                }
        if (!work.isNullOrEmpty()) {
            val within =
                work.count {
                    it.activeMillis() / it.metres() in
                        requireNotNull(it.fastPace())..requireNotNull(it.slowPace())
                }
            Text("$within of ${work.size} qualified work intervals inside the intended pace range.")
        }
        if (run.interrupted)
            Text("Recovered partial recording. Unobserved running and completion are not assumed.")
        rows.forEachIndexed { index, row ->
            val step = row.step
            Text("${index + 1}. ${step.label()}", style = MaterialTheme.typography.titleMedium)
            Text(
                step.metres()?.let { "Target ${RunDetailText.decimal(it)} m" }
                    ?: step.millis()?.let { "Target ${it / 1000} sec" }
                    ?: "Open step · manual advance"
            )
            step.rpe()?.let { Text("Target RPE ${RunDetailText.decimal(it)}") }
            val fast = step.fastPace()
            val slow = step.slowPace()
            if (fast != null && slow != null)
                Text("Target ${RunDetailText.pace(fast)}–${RunDetailText.pace(slow)}/km")
            Text(row.outcome)
            row.observed?.let { (millis, metres) ->
                Text(
                    "${PaceCalculator.formatTime(Durations.ofMillis(millis))} active · ${RunDetailText.decimal(metres)} m"
                )
                if (row.pace == null)
                    Text("Step pace needs uninterrupted detailed distance evidence.")
                else Text("Step average ${RunDetailText.pace(row.pace)}/km")
                row.comparison?.let { Text(it) }
            }
        }
        if (race) RaceResult(run, activity, state, newId, saveResult)
    }
}

private fun time(seconds: Long) = PaceCalculator.formatTime(Durations.ofSeconds(seconds))

@Composable
private fun RaceResult(
    run: StructuredRun,
    activity: ActivityRecord,
    state: CoachUiState,
    newId: () -> String,
    saveResult: (RecordedResult) -> Unit,
) {
    val target = run.targetSeconds
    target?.let { Text("Preserved goal: ${time(it)}") }
    val low = run.predictionLow
    val high = run.predictionHigh
    if (low != null && high != null) Text("Pre-race estimate: ${time(low)}–${time(high)}")
    val official =
        state.results.firstOrNull {
            it.activityId() == activity.id() && it.source() == ResultSource.OFFICIAL_CHIP
        }
    if (official != null) {
        Text(
            "Official result: ${PaceCalculator.formatTime(official.duration())} · ${official.distance().label()}"
        )
        if (target != null) {
            val seconds = official.duration().getSeconds()
            Text(
                if (seconds <= target) "You achieved your goal by ${time(target-seconds)}."
                else
                    "Official result was ${time(seconds-target)} beyond the selected target. Your GPS evidence is unchanged."
            )
        }
        return
    }
    var entered by rememberSaveable(activity.id()) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    OutlinedTextField(
        value = entered,
        onValueChange = { entered = it },
        label = { Text("Official chip time (h:mm:ss or m:ss)") },
        isError = error != null,
    )
    TextButton(
        enabled = !state.busy,
        onClick = {
            try {
                saveResult(
                    RecordedResult(
                        newId(),
                        PerformanceDistance.CORE.first {
                            kotlin.math.abs(it.metres() - requireNotNull(run.goalMetres)) < 1
                        },
                        PaceCalculator.parseTime(entered),
                        ActivityDates.localDate(activity),
                        run.raceName.orEmpty(),
                        ResultSource.OFFICIAL_CHIP,
                        activity.id(),
                        "Official result entered separately from GPS evidence.",
                    )
                )
                error = null
            } catch (_: Exception) {
                error = "Check the official result time."
            }
        },
    ) {
        Text("Save separate official result")
    }
    error?.let {
        Text(
            it,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error,
        )
    }
}
