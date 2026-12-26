package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.PlanFeasibility
import org.racedaydreams.domain.time.DayOfWeek

/**
 * UX-08: the guided goal steps (goal, approach, week, review with a verdict), as Android's setup
 * has had since 0.29. The iPhone used one long form that forgot what the person had just chosen.
 *
 * Android still draws its own native view of the same steps; 0.38 replaces it with this one. The
 * answers, rules and saved goal are already the same (see [GoalSetup]).
 */
@Composable
fun SharedGoalSetup(
    state: CoachUiState,
    dates: CoachCalendarDates,
    changed: (GoalFormDraft) -> Unit,
    preview: suspend (UserProfile) -> PlanFeasibility.Assessment?,
    save: (UserProfile, onFailure: (String) -> Unit) -> Unit,
    /** Leaves the form; first-time setup keeps its answers. */
    leave: () -> Unit,
    discard: () -> Unit,
    dateInput: @Composable (String, String, (String) -> Unit) -> Unit,
) {
    val saved = state.profile
    val editing = saved != null
    val restored = remember { GoalFormDraft.decode(state.draft) }
    val start = remember { restored ?: saved?.let(GoalSetup::from) ?: GoalSetup.first() }
    var answers by remember { mutableStateOf(start) }
    var problem by remember { mutableStateOf<String?>(null) }
    // UX26-034: kept after each change; opening the form without changing it keeps nothing.
    LaunchedEffect(answers) { if (answers != start || restored != null) changed(answers) }
    val setup =
        GoalSetup(
            answers,
            state.performanceEligible,
            saved?.preferences()?.strategy() == TrainingStrategy.PERFORMANCE,
        )
    val step = answers.step
    fun change(next: GoalFormDraft) {
        problem = null
        answers = next
    }
    fun attempt(action: () -> Unit) {
        problem = null
        try {
            action()
        } catch (invalid: IllegalArgumentException) {
            problem = invalid.message ?: "Check your answers."
        }
    }
    // Each step opens at its top.
    key(step) {
        CoachPage {
            CoachHeading(
                if (editing) "Update your goals and routine" else "Your running, your way"
            )
            Text(
                "Step ${step + 1} of 4 · ${GoalSetup.stepNames[step]}",
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.testTag("goal-step").semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
            )
            if (restored != null && answers == restored)
                SemanticCard(Tile.Insight) {
                    Column {
                        Text("Your unsaved answers are back.")
                        TextButton(
                            discard,
                            Modifier.heightIn(min = 48.dp),
                            enabled = !state.busy,
                        ) {
                            Text("Discard these answers")
                        }
                    }
                }
            when (step) {
                0 -> GoalStep(setup, editing, ::change, dateInput)
                1 -> ApproachStep(setup, ::change)
                2 -> WeekStep(answers, ::change)
                else -> ReviewStep(setup, dates, preview) { change(answers.copy(step = 0)) }
            }
            problem?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier =
                        Modifier.testTag("goal-problem").semantics {
                            liveRegion = LiveRegionMode.Assertive
                        },
                )
            }
            Button(
                onClick = {
                    attempt {
                        setup.check(dates.today())
                        if (step < 3) change(answers.copy(step = step + 1))
                        else save(setup.profile(dates.today())) { problem = it }
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("goal-next"),
            ) {
                Text(
                    when {
                        step < 3 -> "Continue"
                        editing -> "Save goal"
                        answers.distance == RaceDistance.HYROX && !answers.event ->
                            "Save and add my race"
                        else -> "Create my programme"
                    }
                )
            }
            if (step > 0)
                OutlinedButton(
                    onClick = { change(answers.copy(step = step - 1)) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Back")
                }
            TextButton(
                onClick = { if (editing) discard() else leave() },
                enabled = !state.busy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (editing) "Cancel editing" else "Finish later")
            }
        }
    }
}

@Composable
private fun GoalStep(
    setup: GoalSetup,
    editing: Boolean,
    change: (GoalFormDraft) -> Unit,
    dateInput: @Composable (String, String, (String) -> Unit) -> Unit,
) {
    val answers = setup.answers
    QuietNote(
        "No account needed. Your settings stay on this device. There are no ads, subscriptions or analytics."
    )
    Choices(
        "What are you working toward?",
        setup.distances(editing),
        answers.distance,
        { it.label() },
    ) {
        change(setup.choose(it))
    }
    if (answers.distance == RaceDistance.GENERAL_FITNESS)
        QuietNote(
            "General Fitness / Zone 2 focuses on easy, conversational running. It does not need a race or finishing-time target."
        )
    if (answers.distance == RaceDistance.HYROX && !answers.event)
        QuietNote(
            "Eight 1 km runs, each followed by a station. First choose your running days. Then add your race: date, category and the equipment you can use."
        )
    if (setup.canNameRace) {
        CheckRow("I have a specific race in mind", answers.event) {
            change(answers.copy(event = it))
        }
        if (!answers.event) QuietNote("A race date will anchor your future training plan.")
    }
    if (answers.event)
        Panel {
            CoachTextInput(
                "Race name (optional)",
                answers.raceName,
                { change(answers.copy(raceName = it)) },
            )
            RaceNameDistanceCheck.conflict(answers.raceName, answers.distance)?.let {
                Text(
                    "“${answers.raceName.trim()}” sounds like a ${it.label()}, but you chose ${answers.distance.label()}. Check it before you continue."
                )
            }
            dateInput("Race date", answers.raceDate) { change(answers.copy(raceDate = it)) }
        }
    QuietNote(
        "Fitness guidance, not medical care. If you experience chest pain, fainting, severe difficulty breathing or serious injury symptoms, stop exercise and seek appropriate medical advice."
    )
}

@Composable
private fun ApproachStep(setup: GoalSetup, change: (GoalFormDraft) -> Unit) {
    val answers = setup.answers
    if (setup.canChooseMode) {
        Choices(
            "How would you like to approach your goal?",
            GoalMode.entries,
            answers.mode,
            { it.label() },
        ) {
            change(answers.copy(mode = it))
        }
        if (answers.mode == GoalMode.TARGET_TIME) {
            CoachTextInput(
                "Target finishing time (H:MM:SS)",
                answers.targetTime,
                { change(answers.copy(targetTime = it)) },
            )
            pacePreview(answers)?.let { QuietNote(it) }
        }
    } else if (answers.distance == RaceDistance.HYROX)
        QuietNote("You can set a target time when you add your race.")
    Choices(
        "Training strategy",
        TrainingStrategy.entries.filter {
            it != TrainingStrategy.PERFORMANCE || setup.canSelectPerformance
        },
        answers.strategy,
        { it.label() },
    ) {
        change(answers.copy(strategy = it))
    }
    QuietNote(answers.strategy.description())
}

private fun pacePreview(answers: GoalFormDraft): String? =
    if (answers.targetTime.isBlank()) "Enter a target time to calculate average race pace."
    else
        try {
            "Target race pace: ${PaceCalculator.targetPace(PaceCalculator.parseTime(answers.targetTime), answers.distance, answers.units)}"
        } catch (invalid: IllegalArgumentException) {
            invalid.message
        }

@Composable
private fun WeekStep(answers: GoalFormDraft, change: (GoalFormDraft) -> Unit) {
    Chips("Runs per week", (1..7).toList(), { answers.runsPerWeek.trim() == "$it" }, { "$it" }) {
        change(answers.copy(runsPerWeek = "$it"))
    }
    Chips(
        "Preferred running days",
        DayOfWeek.values().toList(),
        { it in answers.runningDays },
        ::dayName,
        "Preferred running day",
    ) {
        val days =
            if (it in answers.runningDays) answers.runningDays - it else answers.runningDays + it
        change(
            answers.copy(
                runningDays = days,
                longRunDay = answers.longRunDay?.takeIf { day -> day in days },
            )
        )
    }
    QuietNote(
        "Choose the days that usually work for you. Select at least as many days as your planned runs per week."
    )
    Chips(
        "Gym days",
        DayOfWeek.values().toList(),
        { it in answers.gymDays },
        ::dayName,
        "Gym day",
    ) {
        change(
            answers.copy(
                gymDays = if (it in answers.gymDays) answers.gymDays - it else answers.gymDays + it
            )
        )
    }
    QuietNote("Running and gym training can share a day. Gym days do not replace running days.")
    ExpandableSection(
        "More options",
        "Long-run day, schedule and units",
        "goal-week-options",
    ) {
        Chips(
            "Preferred long-run day",
            listOf<DayOfWeek?>(null) + answers.runningDays.sortedBy { it.getValue() },
            { it == answers.longRunDay },
            { it?.let(::dayName) ?: "No preference" },
        ) {
            change(answers.copy(longRunDay = it))
        }
        Chips(
            "Weekly schedule",
            ScheduleType.entries,
            { it == answers.schedule },
            { it.label() },
        ) {
            change(answers.copy(schedule = it))
        }
        Chips("Distance units", UnitSystem.entries, { it == answers.units }, { it.label() }) {
            change(answers.copy(units = it))
        }
    }
}

@Composable
private fun ReviewStep(
    setup: GoalSetup,
    dates: CoachCalendarDates,
    preview: suspend (UserProfile) -> PlanFeasibility.Assessment?,
    changeGoal: () -> Unit,
) {
    val answers = setup.answers
    Text("Check your goals and weekly routine. You can change these later in Settings.")
    // UX26-003: the Plan screen's own verdict, before the goal is saved.
    val verdict by
        produceState<PlanFeasibility.Assessment?>(null, setup) {
            value =
                try {
                    preview(setup.profile(dates.today()))
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // A failed check never blocks the form; saving explains what is missing.
                    null
                }
        }
    // HYROX has its own verdict, in the race form, which also looks at the stations.
    verdict
        ?.takeIf { answers.distance != RaceDistance.HYROX }
        ?.let {
            if (it.level() == PlanFeasibility.Level.SUPPORTED)
                SemanticCard(Tile.Insight) {
                    Column {
                        Text(it.headline(), fontWeight = FontWeight.SemiBold)
                        Text(it.caveat(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            else {
                PlanFeasibilityCard(it, editGoal = null)
                OutlinedButton(changeGoal, Modifier.heightIn(min = 48.dp)) {
                    Text("Change my goal")
                }
            }
        }
    Panel {
        val rows = buildList {
            add("Goal" to answers.distance.label())
            if (answers.event) {
                add("Race" to answers.raceName.trim().ifEmpty { "Unnamed race" })
                add(
                    "Race date" to
                        (isoDateOrNull(answers.raceDate)?.let(dates::label) ?: "Not chosen")
                )
            }
            if (setup.canChooseMode) {
                add("Approach" to answers.mode.label())
                if (answers.mode == GoalMode.TARGET_TIME) add("Target" to answers.targetTime)
            }
            add("Strategy" to answers.strategy.label())
            add("Runs per week" to answers.runsPerWeek)
            add("Running days" to days(answers.runningDays))
            add("Long-run day" to (answers.longRunDay?.let(::dayName) ?: "No preference"))
            add("Gym days" to days(answers.gymDays))
            add("Schedule" to answers.schedule.label())
            add("Units" to answers.units.label())
        }
        rows.forEach { (label, value) ->
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(value, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private fun days(chosen: Set<DayOfWeek>) =
    chosen.sortedBy { it.getValue() }.joinToString { dayName(it).take(3) }.ifEmpty { "None" }

private fun dayName(day: DayOfWeek): String =
    day.name.lowercase().replaceFirstChar { it.uppercase() }

/** One choice of several, each a full-width row that grows with its text. */
@Composable
private fun <T> Choices(
    label: String,
    values: List<T>,
    selected: T,
    name: (T) -> String,
    choose: (T) -> Unit,
) {
    StepLabel(label)
    Panel(contentPadding = PaddingValues(vertical = 8.dp)) {
        Column(Modifier.selectableGroup()) {
            values.forEach { value ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(value == selected, role = Role.RadioButton) { choose(value) }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(value == selected, null)
                    Text(name(value), Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Chips(
    label: String,
    values: List<T>,
    selected: (T) -> Boolean,
    name: (T) -> String,
    /** Says which list a day belongs to, as both lists show the same names. */
    spoken: String? = null,
    choose: (T) -> Unit,
) {
    StepLabel(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            CoachFilterChip(
                selected(value),
                { choose(value) },
                { Text(name(value)) },
                if (spoken == null) Modifier
                else Modifier.semantics { contentDescription = "$spoken: ${name(value)}" },
            )
        }
    }
}

@Composable
private fun StepLabel(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
