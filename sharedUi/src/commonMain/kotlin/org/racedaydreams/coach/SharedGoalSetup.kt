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
import org.racedaydreams.domain.race.AfterRace
import org.racedaydreams.domain.time.DayOfWeek

/**
 * The guided goal steps (goal, approach, week, review with a verdict) on both platforms (UX-08,
 * ARCH-01). The answers and rules are in [GoalSetup]; unfinished ones keep the draft format they
 * have always had, so a form left open in an earlier version continues here.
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
    /** Saving an edited goal also builds its programme (Android); otherwise Plan offers it. */
    updatesPlan: Boolean = false,
    /** Where the system has a Back: goes to the previous step, then leaves. */
    backHandler: @Composable (onBack: () -> Unit) -> Unit = {},
) {
    val saved = state.profile
    val editing = saved != null
    val restored = remember { GoalFormDraft.decode(state.draft) }
    val start = remember { restored ?: saved?.let(GoalSetup::from) ?: GoalSetup.first() }
    var answers by remember { mutableStateOf(start) }
    val form = rememberFormState()
    // Only this form's own save holds it; unrelated work, such as a health import, does not.
    var saving by remember { mutableStateOf(false) }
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
        form.clear()
        answers = next
    }
    fun back() = change(answers.copy(step = step - 1))
    fun exit() = if (editing) discard() else leave()
    backHandler { if (!saving) if (step > 0) back() else exit() }
    // Each step opens at its top.
    key(step) {
        CoachForm(form) {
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
                            TextButton(discard, Modifier.heightIn(min = 48.dp), enabled = !saving) {
                                Text("Discard these answers")
                            }
                        }
                    }
                val raced =
                    remember(state.season, saved) {
                        AfterRace.of(state.season, saved?.raceGoal()?.distance(), dates.today())
                    }
                if (step == 0 && raced != null)
                    AfterRaceChoices(raced) {
                        if (it == AfterRace.Choice.RECOVER) exit() else change(setup.next(it))
                    }
                when (step) {
                    0 -> GoalStep(setup, editing, ::change, dates.today())
                    1 -> ApproachStep(setup, ::change)
                    2 -> WeekStep(answers, ::change)
                    else -> ReviewStep(setup, dates, preview) { change(answers.copy(step = 0)) }
                }
                FormMessage(form, Modifier.testTag("goal-problem"))
                Button(
                    onClick = {
                        form.submit("Check your answers.") {
                            setup.check(dates.today())
                            if (step < 3) change(answers.copy(step = step + 1))
                            else {
                                val profile = setup.profile(dates.today())
                                saving = true
                                save(profile) {
                                    saving = false
                                    form.show(
                                        "Your goal was not saved: $it Your answers are kept, so you can check them and try again."
                                    )
                                }
                            }
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("goal-next"),
                ) {
                    Text(
                        when {
                            saving -> "Saving…"
                            step < 3 -> "Continue"
                            editing && updatesPlan -> "Save and update my programme"
                            editing -> "Save goal"
                            answers.distance == RaceDistance.HYROX && !answers.event ->
                                "Save and add my race"
                            else -> "Create my programme"
                        }
                    )
                }
                if (step > 0)
                    OutlinedButton(
                        onClick = ::back,
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Back")
                    }
                TextButton(
                    onClick = ::exit,
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (editing) "Cancel editing" else "Finish later")
                }
            }
        }
    }
}

@Composable
private fun GoalStep(
    setup: GoalSetup,
    editing: Boolean,
    change: (GoalFormDraft) -> Unit,
    today: org.racedaydreams.domain.time.LocalDate,
) {
    val answers = setup.answers
    QuietNote(
        "No account needed. Your settings stay on this device. There are no ads, subscriptions or analytics."
    )
    Choices(
        "What are you working toward?",
        setup.distances(editing),
        answers.distance,
        ::distanceName,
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
            DistanceConflict(answers)
            CoachDateField(
                GoalSetup.RACE_DATE,
                answers.raceDate,
                { change(answers.copy(raceDate = it)) },
                earliest = today,
            )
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
                GoalSetup.TARGET_TIME,
                answers.targetTime,
                { change(answers.copy(targetTime = it)) },
                supporting = "H:MM:SS or MM:SS, for example 1:59:59",
                keyboard = ClockKeyboard,
            )
            pacePreview(answers)?.let { QuietNote(it) }
        }
        Explanation(
            "What do these mean?",
            "Finish: focus on completing the distance comfortably.",
            "Maximum performance: work toward your strongest realistic performance without a fixed finishing time.",
        )
    } else if (answers.distance == RaceDistance.HYROX)
        QuietNote("You can set a target time when you add your race.")
    StepLabel("Training strategy")
    // Beginners can keep the suggested strategy; the choice is one tap away.
    Panel {
        Text(answers.strategy.label(), style = MaterialTheme.typography.titleSmall)
        Text(answers.strategy.description())
    }
    val mustReview = setup.keepsPerformanceWithoutEvidence
    if (mustReview) PerformanceKept()
    ExpandableSection(
        "Change training strategy",
        "Compare the choices",
        "goal-strategy",
        initiallyExpanded = mustReview,
    ) {
        Choices(
            null,
            TrainingStrategy.entries.filter {
                it != TrainingStrategy.PERFORMANCE || setup.canSelectPerformance
            },
            answers.strategy,
            { it.label() },
        ) {
            change(answers.copy(strategy = it))
        }
        Explanation(
            "Compare strategies",
            "Distance First: build the endurance foundation for your distance before gradually adding more race-specific speed work.",
            "Balanced: develop endurance and speed together, with room for recovery.",
            "Performance: more threshold, interval and race-pace work. Choosing it for the first time needs recent training that supports it.",
            "Zone 2: lower-intensity training that builds aerobic endurance while limiting unnecessary hard work.",
        )
        if (!setup.canSelectPerformance)
            Explanation(
                "Why is Performance unavailable?",
                "Your recent training does not yet support a new Performance selection. Choose another strategy or review your baseline. You can still choose Maximum Performance as your race goal.",
            )
    }
}

private fun pacePreview(answers: GoalFormDraft): String? =
    if (answers.targetTime.isBlank()) "Enter a target time to calculate average race pace."
    else
        try {
            "Target race pace: ${PaceCalculator.targetPace(PaceCalculator.parseTime(answers.targetTime), answers.distance, answers.units)} over ${distanceName(answers.distance)}"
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
    ExpandableSection("More options", "Long-run day, schedule and units", "goal-week-options") {
        Chips(
            "Preferred long-run day",
            listOf<DayOfWeek?>(null) + answers.runningDays.sortedBy { it.getValue() },
            { it == answers.longRunDay },
            { it?.let(::dayName) ?: "No preference" },
        ) {
            change(answers.copy(longRunDay = it))
        }
        Chips("Weekly schedule", ScheduleType.entries, { it == answers.schedule }, { it.label() }) {
            change(answers.copy(schedule = it))
        }
        QuietNote(
            "Fixed keeps your preferred days consistent. Flexible leaves room to move sessions around your week."
        )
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
    if (setup.keepsPerformanceWithoutEvidence) PerformanceKept()
    if (
        answers.event && RaceNameDistanceCheck.conflict(answers.raceName, answers.distance) != null
    ) {
        DistanceConflict(answers)
        OutlinedButton(changeGoal, Modifier.heightIn(min = 48.dp)) { Text("Change race distance") }
    }
    Panel {
        val rows = buildList {
            add("Goal" to distanceName(answers.distance))
            if (answers.event) {
                add("Race" to answers.raceName.trim().ifEmpty { "Unnamed race" })
                add(
                    "Race date" to
                        (isoDateOrNull(answers.raceDate)?.let(dates::label) ?: "Not chosen")
                )
            }
            if (setup.canChooseMode) {
                add("Approach" to answers.mode.label())
                if (answers.mode == GoalMode.TARGET_TIME) {
                    add("Target" to answers.targetTime)
                    pacePreview(answers)?.let {
                        add("Pace" to it.removePrefix("Target race pace: "))
                    }
                }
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
    label: String?,
    values: List<T>,
    selected: T,
    name: (T) -> String,
    choose: (T) -> Unit,
) {
    label?.let { StepLabel(it) }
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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

/** "Half marathon (21.1 km)": the name with the distance its pace is worked out over. */
private fun distanceName(distance: RaceDistance): String {
    if (!distance.isRunningRace()) return distance.label()
    val tenths = kotlin.math.round(distance.kilometres() * 10).toLong()
    val km = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    return "${distance.label()} ($km km)"
}

@Composable
private fun DistanceConflict(answers: GoalFormDraft) {
    RaceNameDistanceCheck.conflict(answers.raceName, answers.distance)?.let {
        Text(
            "“${answers.raceName.trim()}” sounds like a ${it.label()}, but the chosen distance is ${distanceName(answers.distance)}. Your target pace and programme use the chosen distance, so check it before you continue.",
            Modifier.testTag("goal-distance-conflict").semantics {
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

@Composable
private fun PerformanceKept() =
    QuietNote(
        "Your recent running does not support extra performance work yet. Performance is your saved preference: you can keep it or choose another strategy. Keeping it does not confirm training readiness, and nothing changes until you save."
    )

/** A button that shows its explanation in place. */
@Composable
private fun Explanation(label: String, vararg lines: String) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(label) { mutableStateOf(false) }
    TextButton({ open = !open }, Modifier.heightIn(min = 48.dp)) {
        Text(if (open) "Hide details" else label)
    }
    if (open) lines.forEach { Text(it) }
}

@Composable
private fun StepLabel(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
