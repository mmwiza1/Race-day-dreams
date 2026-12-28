package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.time.*

/**
 * Existing workout UI and manual-entry flow. Actual coordinators and OS presentation remain
 * required bindings.
 */
@Composable
fun SharedWorkoutCard(
    state: CoachUiState,
    workout: PlannedWorkout,
    completed: Boolean,
    presentation: HomePresentation,
    dates: CoachCalendarDates,
    open: () -> Unit,
) =
    SemanticCard(if (completed) Tile.Progress else Tile.Planned) {
        Text(
            "${dates.label(workout.date())} · ${if (completed) "Completed" else if (workout.date().toEpochDay() < dates.today().toEpochDay()) "Workout not completed" else "Planned"}"
        )
        Text(presentation.workoutName(workout), style = MaterialTheme.typography.titleMedium)
        Text(
            workout.distanceKm()?.let { presentation.distance(it * 1000) }
                ?: workout.duration()?.let { "${it.getSeconds() / 60} min" }
                ?: "Prescription in detail"
        )
        TextButton(onClick = open, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("View workout and purpose")
        }
    }

@Composable
fun SharedPlannedWorkoutScreen(
    state: CoachUiState,
    runningPlan: org.racedaydreams.coach.application.RunningPlanCoordinator,
    runningEvidence: org.racedaydreams.coach.application.RunningEvidenceCoordinator,
    id: String?,
    presentation: HomePresentation,
    dates: CoachCalendarDates,
    canonicalTime: (String) -> String,
    openActivity: (String) -> Unit,
    startRun: (String, String) -> Unit,
    routine: (String, String?) -> Unit,
    warmup: @Composable (String, String, () -> Unit) -> Unit,
    preparation: org.racedaydreams.coach.application.PreparationSettingsCoordinator? = null,
    openExercise: ((String) -> Unit)? = null,
) {
    val version = state.currentPlan
    val workout = version?.plan()?.workouts()?.firstOrNull { it.id() == id }
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val paceFactor = if (imperial) 1.609344 else 1.0
    var recording by rememberSaveable { mutableStateOf(false) }
    // What the last move or skip did. Not every host has a message bar, so the page says it.
    var skipped by rememberSaveable(id) { mutableStateOf(false) }
    var moved by rememberSaveable(id) { mutableStateOf(false) }
    var refused by rememberSaveable(id) { mutableStateOf<String?>(null) }
    CoachPage {
        if (workout == null && skipped) {
            CoachHeading("Session skipped")
            Text(
                "It is no longer in your plan. Your other sessions stay as they are.",
                Modifier.testTag("session-skipped").semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else if (workout == null) {
            CoachHeading("Workout unavailable")
            Text(
                "The current programme no longer contains this workout. Completed prescriptions remain linked to their preserved version."
            )
        } else {
            val goal = version.goalFor(workout, state.races)
            val target =
                workout.distanceKm()?.let { presentation.distance(it * 1000) }
                    ?: workout.duration()?.let { "${it.getSeconds() / 60} min" }
                    ?: "Runner-owned race"
            val estimatedDistance =
                workout.distanceKm() != null &&
                    workout.segments().any {
                        it.kind() == WorkoutSegment.Kind.RECOVERY &&
                            it.distanceKm() == null &&
                            it.duration() != null
                    }
            val briefing =
                org.racedaydreams.domain.coaching.WorkoutContext.briefing(
                    workout,
                    state.plannedWorkouts,
                    state.activities,
                    state.strengthSessions,
                    state.weeklyReview,
                )
            HeroSurface(Discipline.RUNNING, Glyph.RUN, dates.label(workout.date())) {
                HeroTitle(presentation.workoutName(workout))
                StatRow(listOf(Stat("Planned target", target)))
                Text(requireNotNull(briefing.title()), style = MaterialTheme.typography.bodyLarge)
                if (estimatedDistance)
                    Text(
                        "The total includes an estimate for timed recoveries. Recover by time.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
            }
            WhyDetails("Before you run") {
                Text(requireNotNull(briefing.observations()).joinToString("\n"))
                Text(
                    "Plan version ${version.version()}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (
                workout.date().toEpochDay() >= dates.today().toEpochDay() &&
                    state.activities.none { it.plannedWorkoutId() == workout.id() }
            )
                PlannedRecovery(state, workout, dates.today(), runningPlan::chooseEasy)
            // Phones are not allowed during a HYROX race, and its stations are not a run.
            if (goal.distance() == RaceDistance.HYROX && workout.category() == WorkoutCategory.RACE)
                QuietNote(
                    "Your race. Open Race Day for the plan; phones are not allowed on the course."
                )
            else
                HeroPrimaryAction(Discipline.RUNNING, "Start with Live Coach") {
                    startRun(version.id(), workout.id())
                }
            val warm =
                org.racedaydreams.domain.support.RunningRoutines.warmup(
                    workout.category(),
                    goal.distance().kilometres(),
                )
            val upcoming =
                PlannedRunPreparationGate.upcoming(workout, dates.today(), state.activities)
            if (preparation != null && upcoming)
                RunningPreparationPanel(
                    preparation,
                    workout,
                    goal.distance().kilometres(),
                    state.activities,
                    state.strengthSessions,
                    onGuide = openExercise,
                )
            else warmup(warm, workout.id()) { routine(warm, workout.id()) }
            TextButton(
                onClick = {
                    routine(
                        if (
                            workout.category() == WorkoutCategory.LONG_RUN ||
                                org.racedaydreams.domain.coaching.AdaptiveCoaching.isQuality(
                                    workout.category()
                                ) ||
                                workout.category() == WorkoutCategory.RACE
                        )
                            "cool-demanding"
                        else "cool-easy",
                        workout.id(),
                    )
                }
            ) {
                Text("View optional cool-down")
            }
            Text(
                org.racedaydreams.domain.presentation.AthleteLanguage.runningPurpose(
                    workout.category()
                )
            )
            CoachHeading("Workout structure")
            workout.segments().forEachIndexed { index, segment ->
                CoachCard {
                    val strides = segment.strideText()
                    // The easy running and the strides after it are both runs; name them apart.
                    Text(
                        "${index + 1}. ${if (strides != null) "Strides" else segment.kind().name.lowercase().replace('_',' ').replaceFirstChar{it.uppercase()}}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    // Strides are counted and timed; their distance is only an estimate.
                    if (strides != null) Text(strides)
                    else segment.distanceKm()?.let { Text(presentation.distance(it * 1000)) }
                    segment.duration()?.let {
                        val seconds = it.getSeconds()
                        val minutes = seconds / 60
                        val remainder = seconds % 60
                        Text(
                            when {
                                minutes == 0L -> "$seconds sec"
                                remainder == 0L -> "$minutes min"
                                else -> "$minutes min $remainder sec"
                            }
                        )
                    }
                    segment.rpe()?.let {
                        Text(
                            "How hard it should feel: ${org.racedaydreams.domain.presentation.StrengthPrescriptionText.effortDescription(it)}."
                        )
                        WhyDetails(
                            "RPE (rating of perceived effort): ${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)}/10. This is the effort target saved in this plan.",
                            "Exact effort target",
                        )
                    }
                    val minimumPace = segment.minimumSecondsPerKm()
                    val maximumPace = segment.maximumSecondsPerKm()
                    if (minimumPace != null && maximumPace != null)
                        Text(
                            "Pace: ${presentation.paceSeconds(minimumPace * paceFactor)}–${presentation.paceSeconds(maximumPace * paceFactor)}/${if (imperial) "mi" else "km"}; effort takes precedence"
                        )
                    Text(segment.guidance() ?: "Adjust to conditions and how you feel.")
                }
            }
            GlossaryLink(
                org.racedaydreams.domain.presentation.TrainingGlossary.forRun(workout.category())
            )
            CoachHeading("Why this workout?")
            var moving by rememberSaveable { mutableStateOf(false) }
            var moveDate by rememberSaveable { mutableStateOf(workout.date().toString()) }
            if (
                workout.category() != WorkoutCategory.RACE &&
                    state.runResponses.none { it.plannedWorkoutId() == workout.id() }
            ) {
                TextButton(
                    onClick = {
                        moving = !moving
                        moved = false
                        refused = null
                    }
                ) {
                    Text("Move or skip this session")
                }
                if (moved)
                    Text(
                        "Moved to ${dates.label(workout.date())}.",
                        Modifier.testTag("session-moved").semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                    )
                if (moving) {
                    if (workout.date().toEpochDay() > dates.today().toEpochDay())
                        TextButton(onClick = { moveDate = dates.today().toString() }) {
                            Text("Use today's date")
                        }
                    CoachDateField("Move to", moveDate, { moveDate = it }, earliest = dates.today())
                    val proposed = runCatching { dates.parse(moveDate) }.getOrNull()
                    org.racedaydreams.domain.coaching.WorkoutContext.moveWarnings(
                            workout,
                            proposed,
                            state.plannedWorkouts,
                            state.strengthSessions,
                            state.gymProgramme,
                        )
                        .forEach { Text(it) }
                    if (
                        proposed != null &&
                            state.profile
                                ?.preferences()
                                ?.runningDays()
                                ?.contains(proposed.getDayOfWeek()) == false
                    )
                        Text(
                            "Outside your normal running days. This one-off move will not change your regular routine."
                        )
                    CoachButton(
                        "Move this workout only",
                        {
                            refused = null
                            if (proposed == null) refused = "Choose a date."
                            else if (proposed == workout.date())
                                refused = "Choose a different date."
                            else
                                runningPlan.changeWorkout(
                                    workout.id(),
                                    proposed,
                                    onSuccess = {
                                        moved = true
                                        moving = false
                                    },
                                    onFailure = { refused = it },
                                )
                        },
                    )
                    OutlinedButton(
                        onClick = {
                            refused = null
                            runningPlan.changeWorkout(
                                workout.id(),
                                onSuccess = { skipped = true },
                                onFailure = { refused = it },
                            )
                        }
                    ) {
                        Text("Skip this session")
                    }
                    refused?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            modifier =
                                Modifier.testTag("session-refused").semantics {
                                    liveRegion = LiveRegionMode.Assertive
                                },
                        )
                    }
                }
            }
            WhyDetails(workout.note() ?: "No explanation was recorded.", "Why this workout?")
            Text("Goal: ${goal.distance().label()} · ${goal.mode().label()}")
            Text(
                "You can run a different workout, take it easy or rest. Record what actually happened; your original prescription is retained. No session is blocked by a recommendation."
            )
            val counted = PhysicalRunSessions.reviewedEvidence(state.activities)
            val actual = counted.firstOrNull { it.plannedWorkoutId() == workout.id() }
            if (actual != null)
                CoachButton("View completed run and feedback") { openActivity(actual.id()) }
            else if (workout.date().toEpochDay() <= dates.today().toEpochDay()) {
                CoachButton(if (recording) "Hide completion form" else "Record actual run") {
                    recording = !recording
                }
                if (recording)
                    SharedCompletionForm(
                        state,
                        runningEvidence,
                        dates,
                        canonicalTime,
                        version.id(),
                        workout.id(),
                        openActivity,
                    )
                var linking by rememberSaveable { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { linking = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Link completed activity")
                }
                if (linking)
                    AlertDialog(
                        onDismissRequest = { linking = false },
                        title = { Text("Choose recorded run") },
                        text = {
                            androidx.compose.foundation.lazy.LazyColumn(
                                Modifier.heightIn(max = 320.dp)
                            ) {
                                val candidates =
                                    counted
                                        .filter { a -> a.plannedWorkoutId() == null }
                                        .sortedByDescending { it.start() }
                                        .take(100)
                                if (candidates.isEmpty())
                                    item {
                                        Text(
                                            "No unlinked activities. Import or record a run first."
                                        )
                                    }
                                items(candidates.size) { i ->
                                    val a = candidates[i]
                                    TextButton(
                                        onClick = {
                                            runningEvidence.linkRun(
                                                a.id(),
                                                version.id(),
                                                workout.id(),
                                            )
                                            linking = false
                                            openActivity(a.id())
                                        }
                                    ) {
                                        Text(
                                            "${presentation.activityDate(a)} · ${a.distanceMetres()?.let{presentation.distance(it)}?:"Distance unavailable"}"
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { linking = false }) { Text("Cancel") }
                        },
                    )
            } else
                Text(
                    "Record completion after the workout takes place. Phone GPS recording is available from Home → Record a run."
                )
        }
    }
}

/**
 * Indoor entry shares the established actuals form and repository. No location action is called.
 */
@Composable
fun SharedTreadmillEntry(
    state: CoachUiState,
    runningEvidence: org.racedaydreams.coach.application.RunningEvidenceCoordinator,
    dates: CoachCalendarDates,
    canonicalTime: (String) -> String,
    versionId: String?,
    workoutId: String?,
    done: (String) -> Unit,
    startOpen: Boolean = false,
) {
    var open by rememberSaveable(versionId, workoutId) { mutableStateOf(startOpen) }
    // An indoor run is the alternative to GPS recording: an outlined pill with the timer glyph,
    // quieter than Start, that opens the form in place.
    OutlinedButton(
        onClick = { open = !open },
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        GlyphIcon(Glyph.TIMER, MaterialTheme.colorScheme.primary, 20.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            if (open) "Hide treadmill form" else "Log an indoor treadmill run",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
    if (open)
        SharedCompletionForm(
            state,
            runningEvidence,
            dates,
            canonicalTime,
            versionId,
            workoutId,
            done,
            treadmillOnly = true,
        )
}

private const val START_TIME = "Start time (24-hour, HH:MM)"
private const val EFFORT = "Effort 0–10 (optional)"
private const val EFFORT_RANGE = "Enter effort as a number from 0 to 10, or leave it empty."

@Composable
private fun SharedCompletionForm(
    state: CoachUiState,
    runningEvidence: org.racedaydreams.coach.application.RunningEvidenceCoordinator,
    dates: CoachCalendarDates,
    canonicalTime: (String) -> String,
    versionId: String?,
    workoutId: String?,
    done: (String) -> Unit,
    treadmillOnly: Boolean = false,
) {
    var treadmill by rememberSaveable { mutableStateOf(treadmillOnly) }
    var details by rememberSaveable { mutableStateOf(!treadmillOnly) }
    var km by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableStateOf("") }
    var rpe by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(dates.today().toString()) }
    var time by rememberSaveable { mutableStateOf("08:00") }
    var notes by rememberSaveable { mutableStateOf("") }
    val form = rememberFormState()
    val distanceLabel =
        if (state.profile?.preferences()?.units() == UnitSystem.IMPERIAL) "Distance (miles)"
        else "Distance (km)"
    val durationLabel = "Duration"
    var completionAttempt by
        rememberSaveable(versionId, workoutId) { mutableStateOf<String?>(null) }
    var submitting by remember(versionId, workoutId) { mutableStateOf(false) }
    CoachForm(form) {
        Panel(contentPadding = PaddingValues(CoachSpace.Inset)) {
            Text(
                if (treadmill) "Indoor treadmill run" else "Actual workout — manually entered",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            if (!treadmillOnly)
                FilterChip(
                    selected = treadmill,
                    onClick = { treadmill = !treadmill },
                    label = { Text("Indoor treadmill run") },
                )
            if (treadmill) {
                Text(
                    "Use your treadmill’s distance and duration. No GPS route is recorded.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (treadmillOnly && workoutId != null)
                Text("Saving will complete the selected planned workout.")
            CoachTextInput(distanceLabel, km, { km = it }, decimal = true)
            CoachTextInput(
                durationLabel,
                duration,
                { duration = it },
                supporting = "For example, 33:30 or 1:05:00",
            )
            if (treadmillOnly) {
                Text(
                    if (details) "Enter the start time to match an earlier recording."
                    else "The run will be logged as finishing now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { details = !details },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text(
                        if (details) "Use the current finish time"
                        else "Set start time or add notes"
                    )
                }
            }
            if (details) {
                CoachDateField("Start date", date, { date = it }, latest = dates.today())
                CoachTextInput(START_TIME, time, { time = it }, false)
                CoachTextInput(EFFORT, rpe, { rpe = it }, decimal = true)
                CoachTextInput("Notes (optional)", notes, { notes = it }, false)
            }
            FormMessage(form)
            PrimaryAction(
                Discipline.RUNNING,
                if (treadmill) "Save treadmill run" else "Save actual run",
                Glyph.CHECK,
                enabled = !state.busy && !submitting,
                onClick = {
                    if (!submitting) {
                        try {
                            val distance =
                                numberIn(
                                    distanceLabel,
                                    km,
                                    "Enter the distance you ran, for example 5.2.",
                                ) *
                                    (if (
                                        state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
                                    )
                                        1.609344
                                    else 1.0)
                            val elapsed =
                                inField(durationLabel) { PaceCalculator.parseTime(duration) }
                            val startDate = if (details) dateIn("Start date", date) else null
                            val startTime =
                                if (details)
                                    inField(START_TIME) {
                                        try {
                                            canonicalTime(time)
                                        } catch (_: Exception) {
                                            throw IllegalArgumentException(
                                                "Enter the time as hours and minutes, for example 08:00."
                                            )
                                        }
                                    }
                                else null
                            val effort =
                                optionalNumberIn(EFFORT, rpe, EFFORT_RANGE)?.also {
                                    if (it !in 0.0..10.0) throw FieldProblem(EFFORT, EFFORT_RANGE)
                                }
                            val attempt =
                                completionAttempt
                                    ?: runningEvidence.newCompletionAttempt().also {
                                        completionAttempt = it
                                    }
                            form.clear()
                            submitting = true
                            runningEvidence.completeRun(
                                versionId,
                                workoutId,
                                distance,
                                elapsed,
                                startDate,
                                startTime,
                                effort,
                                notes,
                                done,
                                treadmill = treadmill,
                                attemptId = attempt,
                                onFailure = {
                                    submitting = false
                                    form.show(it)
                                },
                            )
                        } catch (e: Exception) {
                            submitting = false
                            form.show(e.message ?: "Check the values.", (e as? FieldProblem)?.field)
                        }
                    }
                },
            )
        }
    }
}

/**
 * 0.27 PA26-024: whether a planned run shows the optional preparation panel (upcoming and not yet
 * recorded) or the routine link. Pure, so both states are tested on fixed dates.
 */
object PlannedRunPreparationGate {
    fun upcoming(
        workout: PlannedWorkout,
        today: org.racedaydreams.domain.time.LocalDate,
        activities: List<org.racedaydreams.domain.activity.ActivityRecord>,
    ): Boolean =
        workout.date().toEpochDay() >= today.toEpochDay() &&
            activities.none { it.plannedWorkoutId() == workout.id() }
}
