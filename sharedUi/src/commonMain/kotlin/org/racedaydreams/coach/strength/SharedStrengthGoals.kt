@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.application.StrengthGoalCoordinator
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.TrainingGlossary
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.StrengthGoalCoaching.Stage
import org.racedaydreams.domain.time.*

/*
 * 0.33: strength goals inside the Strength tab. Recorded sets, estimates and advice are always
 * named as what they are, and no screen turns a weight-and-repetitions goal into a percentage.
 */

/** Platform formatting shared by the goal screens. */
class GoalPresentation(
    val dates: CoachCalendarDates,
    val now: () -> Instant,
    val shortDate: (LocalDate) -> String,
) {
    internal fun format(state: CoachUiState) =
        StrengthFormat(state.massUnit, shortDate, dates::label, ::goalNumber)
}

@Composable
private fun rememberReading(
    state: CoachUiState,
    goal: StrengthGoal,
    today: LocalDate,
    now: () -> Instant,
): StrengthGoalCoaching.Reading =
    remember(
        goal,
        state.strengthSessions,
        state.races,
        state.checkIns,
        state.currentPlan,
        state.climbingSessions,
        state.recoverySignals,
        today,
    ) {
        val at = now()
        StrengthGoalCoaching.read(goal, state.strengthSessions, state.goalContext(today, at))
    }

private fun hue(stage: Stage): ChartHue =
    when (stage) {
        Stage.REACHED,
        Stage.PROGRESSING -> ChartHue.TEAL
        Stage.RACE -> ChartHue.BLUE
        Stage.RECOVERING,
        Stage.EASE -> ChartHue.CORAL
        else -> ChartHue.PLUM
    }

private fun reachedText(goal: StrengthGoal, reading: StrengthGoalCoaching.Reading) =
    if (goal.status == StrengthGoal.Status.ACTIVE && reading.reached != null) "Reached"
    else if (goal.status != StrengthGoal.Status.ACTIVE) goal.status.label else reading.stage.label

/** What is recorded now, said plainly when nothing comparable is. */
private fun current(
    goal: StrengthGoal,
    reading: StrengthGoalCoaching.Reading,
    text: StrengthGoalText,
    state: CoachUiState,
    now: Instant,
): String? =
    when (val target = goal.target) {
        is StrengthGoalTarget.Performance ->
            reading.latest?.let { "Latest recorded: ${text.set(it.set, target)}" }
                ?: "No comparable set recorded yet"
        is StrengthGoalTarget.Consistency -> {
            val met =
                StrengthGoalEvidence.weeks(goal, target, state.strengthSessions, now).count {
                    it.met
                }
            "Weeks so far: $met of ${target.weeks}"
        }
        else -> null
    }

/** The Strength tab's goal card: the main goal and its next step, or a quiet way to set one. */
@Composable
internal fun StrengthGoalsCard(
    state: CoachUiState,
    today: LocalDate,
    asOf: Instant,
    dashboard: StrengthFormat,
    openGoals: () -> Unit,
    openGoal: (String) -> Unit,
) {
    val format =
        StrengthFormat(state.massUnit, dashboard.shortDate, dashboard.friendlyDate, ::goalNumber)
    val text = StrengthGoalText(state, format)
    val goals = state.strengthGoals
    val goal = goals.primary ?: goals.active.firstOrNull()
    ExpressiveSection(
        "Your goals",
        Glyph.FLAG,
        ChartHue.PLUM,
        caption =
            when (goals.active.size) {
                0 -> if (goals.all.isEmpty()) "Optional" else "No active goal"
                1 -> "1 active goal"
                else -> "${goals.active.size} active goals"
            },
    ) {
        if (goal == null) {
            Text(
                "Choose something to work towards, such as a weight for repetitions, a first pull-up or a longer plank.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val reading = rememberReading(state, goal, today) { asOf }
            GoalSummary(goal, reading, text, format, state, asOf)
            TextButton(
                { openGoal(goal.id) },
                Modifier.heightIn(min = 48.dp).testTag("strength-goal-open"),
            ) {
                Text("Open this goal")
            }
        }
        OutlinedButton(
            openGoals,
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("strength-goals-open"),
        ) {
            Text(if (goals.all.isEmpty()) "Set a goal" else "All goals")
        }
    }
}

@Composable
private fun GoalSummary(
    goal: StrengthGoal,
    reading: StrengthGoalCoaching.Reading,
    text: StrengthGoalText,
    format: StrengthFormat,
    state: CoachUiState,
    now: Instant,
) =
    Column(
        Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FigureTag(reachedText(goal, reading), hue(reading.stage))
            if (goal.priority == StrengthGoal.Priority.PRIMARY && goal.isOpen)
                FigureTag(goal.priority.label, ChartHue.VIOLET)
        }
        Text(
            text.title(goal),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (goal.target != StrengthGoalTarget.None)
            Text("Target: ${text.target(goal.target)}", style = MaterialTheme.typography.bodyLarge)
        current(goal, reading, text, state, now)?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge)
        }
        goal.targetDate?.let {
            Text(
                "Hoped-for date: ${format.friendlyDate(it)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (goal.status == StrengthGoal.Status.ACTIVE && reading.reached == null)
            Text(
                "Next: ${reading.headline}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }

/** Every goal: the main one first, then the others, what competes, and the history. */
@Composable
fun SharedStrengthGoals(
    state: CoachUiState,
    presentation: GoalPresentation,
    openGoal: (String) -> Unit,
    addGoal: () -> Unit,
) {
    val today = presentation.dates.today()
    val now = presentation.now()
    val format = presentation.format(state)
    val text = StrengthGoalText(state, format)
    val goals = state.strengthGoals
    CoachPage {
        ScreenHeader(Discipline.STRENGTH, Glyph.FLAG, "Strength", "Your goals")
        if (goals.open.isEmpty())
            ProgressEmptyState(
                Glyph.FLAG,
                if (goals.finished.isEmpty()) "Goals are optional" else "No current goal",
                "Set one and your programme and Gym now will make room for it.",
                "Your training works the same without a goal.",
            )
        val conflicts =
            remember(goals, state.races, state.climbingSessions, today) {
                state.goalConflicts(today)
            }
        goals.open.forEach { goal ->
            val reading = rememberReading(state, goal, today, presentation.now)
            Panel(Modifier.testTag("goal-card")) {
                GoalSummary(goal, reading, text, format, state, now)
                TextButton({ openGoal(goal.id) }, Modifier.heightIn(min = 48.dp)) {
                    Text("Open ${text.title(goal)}")
                }
            }
        }
        CoachButton("Add a goal", addGoal)
        if (conflicts.isNotEmpty()) {
            SectionLabel("Worth knowing", Glyph.LIST, ChartHue.CORAL, "Where goals compete")
            conflicts.forEach { conflict ->
                Panel {
                    Text(conflict.summary, fontWeight = FontWeight.SemiBold)
                    Text(conflict.effect, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (goals.finished.isNotEmpty())
            ExpandableSection(
                "Goal history",
                plural(goals.finished.size, "goal"),
                "goal-history",
                glyph = Glyph.CALENDAR,
            ) {
                goals.finished
                    .sortedByDescending { it.changes.lastOrNull()?.at ?: it.createdAt }
                    .forEach { goal ->
                        ActionRow(
                            text.title(goal),
                            listOfNotNull(
                                    goal.status.label +
                                        (goal.result?.let { " on ${format.friendlyDate(it.date)}" }
                                            ?: ""),
                                    text.target(goal.target),
                                )
                                .joinToString(" · "),
                        ) {
                            openGoal(goal.id)
                        }
                    }
            }
        GlossaryLink(goalTerms)
    }
}

private val goalTerms =
    listOf(
        TrainingGlossary.Term.WORKING_SET,
        TrainingGlossary.Term.OVERLOAD,
        TrainingGlossary.Term.PLATEAU,
        TrainingGlossary.Term.ESTIMATED_MAX,
        TrainingGlossary.Term.RIR,
        TrainingGlossary.Term.RPE,
    )

/** One goal: what is recorded, what the app suggests, where it is trained and what changed. */
@Composable
fun SharedStrengthGoalDetail(
    state: CoachUiState,
    goalId: String,
    presentation: GoalPresentation,
    actions: StrengthGoalCoordinator,
    edit: () -> Unit,
    replace: () -> Unit,
    openExercise: (String) -> Unit,
    openWorkout: (String) -> Unit,
    close: () -> Unit,
) {
    val goal = state.strengthGoals.find(goalId)
    if (goal == null) {
        CoachPage {
            ScreenHeader(Discipline.STRENGTH, Glyph.FLAG, "Your goals", "Goal")
            if (state.loading) CoachLoading("Opening your goal…")
            else QuietNote("This goal is no longer here.")
        }
        return
    }
    val today = presentation.dates.today()
    val now = presentation.now()
    val format = presentation.format(state)
    val text = StrengthGoalText(state, format)
    val reading = rememberReading(state, goal, today, presentation.now)
    val target = goal.target
    var deleting by rememberSaveable { mutableStateOf(false) }
    CoachPage {
        ScreenHeader(Discipline.STRENGTH, Glyph.FLAG, goal.kind.label, text.title(goal))
        Panel(Modifier.testTag("goal-summary")) {
            GoalSummary(goal, reading, text, format, state, now)
            if (goal.note.isNotBlank()) QuietNote(goal.note)
        }
        if (goal.status == StrengthGoal.Status.ACTIVE && reading.reached != null)
            SemanticCard(Tile.Achievement) {
                Text(
                    "You reached this goal",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    listOfNotNull(
                            text.result(reading.reached!!, target),
                            format.friendlyDate(reading.reached!!.date),
                        )
                        .joinToString(" on ")
                )
                CoachButton("Mark as completed") { actions.complete(goal.id) }
                reading.reached?.workoutId?.let { id ->
                    TextButton({ openWorkout(id) }, Modifier.heightIn(min = 48.dp)) {
                        Text("Open the workout")
                    }
                }
            }
        else if (goal.isOpen)
            ExpressiveSection(
                "What to do next",
                Glyph.PLAY,
                hue(reading.stage),
                caption = reading.stage.label,
            ) {
                Text(
                    reading.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(reading.why, style = MaterialTheme.typography.bodyMedium)
                if (reading.options.isNotEmpty())
                    WhyDetails("Your options") {
                        reading.options.forEach { Text("• $it") }
                        Text("Nothing changes unless you change it.")
                    }
            }
        else
            goal.result?.let { result ->
                Panel {
                    Text("Completed ${format.friendlyDate(result.date)}")
                    text.result(result, target)?.let { Text("Recorded: $it") }
                    result.workoutId
                        ?.takeIf { id -> state.strengthSessions.any { it.id() == id } }
                        ?.let { id ->
                            TextButton({ openWorkout(id) }, Modifier.heightIn(min = 48.dp)) {
                                Text("Open the workout")
                            }
                        }
                }
            }
        when (target) {
            is StrengthGoalTarget.Performance ->
                PerformanceProgress(
                    state,
                    goal,
                    target,
                    reading,
                    text,
                    format,
                    today,
                    now,
                    openExercise,
                    openWorkout,
                )
            is StrengthGoalTarget.Consistency ->
                ConsistencyProgress(state, goal, target, format, now)
            else -> TrainingProgress(state, today, now)
        }
        if (goal.isOpen) {
            Feasibility(state, goal, text, today, now)
            InYourProgramme(state, goal, text, format, today, now)
        }
        SectionLabel("Change this goal", Glyph.LIST, ChartHue.PLUM)
        ActionGroup(null) {
            if (goal.isOpen) {
                ActionRow(
                    "Edit goal",
                    "Target, date, priority and note",
                    tag = "goal-edit",
                    onClick = edit,
                )
                if (goal.priority != StrengthGoal.Priority.PRIMARY)
                    ActionRow("Make this my main goal", "It is planned first") {
                        actions.makeMain(goal.id)
                    }
                if (goal.status == StrengthGoal.Status.ACTIVE)
                    ActionRow("Pause", "Keeps everything; planning ignores it for now") {
                        actions.pause(goal.id)
                    }
                else ActionRow("Resume", "Planning uses it again") { actions.resume(goal.id) }
                if (reading.reached == null)
                    ActionRow("Mark as completed", "Even without a recorded set") {
                        actions.complete(goal.id)
                    }
                ActionRow(
                    "Replace with a new goal",
                    "This one moves to your history",
                    onClick = replace,
                )
            }
            if (goal.status != StrengthGoal.Status.ARCHIVED)
                ActionRow("Archive", "Moves it to your goal history") { actions.archive(goal.id) }
            ActionRow("Delete…", "Removes the goal, never your workouts") { deleting = true }
        }
        if (goal.changes.isNotEmpty())
            ExpandableSection(
                "What changed",
                plural(goal.changes.size, "change"),
                "goal-changes",
                glyph = Glyph.CALENDAR,
            ) {
                Text(
                    "Set on ${format.friendlyDate(CalendarDates.atOffset(goal.createdAt, goal.offset))}"
                )
                goal.changes.reversed().forEach { change ->
                    Text(
                        "${format.friendlyDate(CalendarDates.atOffset(change.at, goal.offset))}: ${text.change(change)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        GlossaryLink(goalTerms)
    }
    if (deleting)
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete this goal?") },
            text = {
                Text(
                    "Its target and changes are removed. Your workouts, records and programme stay. To keep a record of it, archive it instead."
                )
            },
            confirmButton = {
                TextButton({
                    deleting = false
                    actions.delete(goal.id, close)
                }) {
                    Text("Delete goal")
                }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Keep goal") } },
        )
}

private enum class GoalMeasure(val label: String) {
    LOAD("Weight"),
    COUNT("Repetitions"),
    TIME("Time"),
    ESTIMATE("Estimated max"),
}

/** Recorded comparable sets beside the target; the estimate is a separate, labelled view. */
@Composable
private fun PerformanceProgress(
    state: CoachUiState,
    goal: StrengthGoal,
    target: StrengthGoalTarget.Performance,
    reading: StrengthGoalCoaching.Reading,
    text: StrengthGoalText,
    format: StrengthFormat,
    today: LocalDate,
    now: Instant,
    openExercise: (String) -> Unit,
    openWorkout: (String) -> Unit,
) {
    val sets =
        remember(target, state.strengthSessions, today) {
            StrengthGoalEvidence.comparable(target, state.strengthSessions, now)
        }
    val snapshot = rememberStrengthSnapshot(state, today, now)
    val exercise = text.exercise(target.exerciseId)
    val model =
        remember(snapshot, target, today) {
            if (snapshot == null || exercise == null || target.kilograms == null) null
            else
                ExerciseAnalytics.build(
                    snapshot,
                    target.exerciseId,
                    exercise,
                    target.configuration,
                    today,
                )
        }
    ExpressiveSection(
        "Your recorded sets",
        Glyph.TREND,
        ChartHue.PLUM,
        caption = "Only sets that can be compared with this goal",
    ) {
        if (sets.isEmpty()) {
            Text(
                "None yet. Warm-ups, drop sets and sets with other equipment are not compared.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val workouts = sets.groupBy { it.workoutId }.values.toList().takeLast(12)
            val estimates =
                model
                    ?.sessions
                    ?.mapNotNull { s -> s.estimateKg?.let { s.workoutId to it } }
                    ?.toMap() ?: emptyMap()
            val measures = buildList {
                if (target.kilograms != null) add(GoalMeasure.LOAD)
                add(if (target.seconds != null) GoalMeasure.TIME else GoalMeasure.COUNT)
                if (workouts.any { it[0].workoutId in estimates }) add(GoalMeasure.ESTIMATE)
            }
            var chosen by rememberSaveable { mutableStateOf(measures.first().name) }
            val measure = measures.firstOrNull { it.name == chosen } ?: measures.first()
            if (measures.size > 1)
                TonalPills(
                    measures.map { it to it.label },
                    measure,
                    { chosen = it.name },
                    selectedContainer = Discipline.STRENGTH.container(),
                    selectedContent = Discipline.STRENGTH.onContainer(),
                    unselectedContainer = MaterialTheme.colorScheme.surfaceContainerLow,
                    unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                    tag = { "goal-measure-${it.name}" },
                )
            val data =
                workouts.map { workout ->
                    // The heaviest set, and the most repetitions at that weight, are one real set.
                    val best =
                        when (measure) {
                            GoalMeasure.COUNT -> workout.maxBy { it.set.reps() }
                            GoalMeasure.TIME -> workout.maxBy { it.set.durationSeconds() ?: 0 }
                            else ->
                                workout.maxWith(
                                    compareBy({ it.set.kilograms() }, { it.set.reps() })
                                )
                        }
                    val estimate = estimates[best.workoutId]
                    val value =
                        when (measure) {
                            GoalMeasure.LOAD -> state.massUnit.fromKilograms(best.set.kilograms())
                            GoalMeasure.COUNT -> best.set.reps().toDouble()
                            GoalMeasure.TIME -> best.set.durationSeconds()?.toDouble()
                            GoalMeasure.ESTIMATE -> estimate?.let(state.massUnit::fromKilograms)
                        }
                    BarDatum(
                        format.friendlyDate(best.date),
                        format.shortDate(best.date),
                        value,
                        if (measure == GoalMeasure.ESTIMATE)
                            estimate?.let { "About ${format.mass(it)}, estimated" }
                                ?: "No estimate for this workout"
                        else text.set(best.set, target),
                        plural(workout.size, "comparable set"),
                        best.workoutId,
                    )
                }
            SelectableBars(
                data,
                "${measure.label} per workout. Latest ${data.last().label}: ${data.last().valueText}. Target ${text.target(target)}.",
                ChartHue.PLUM,
                "goal-chart",
                { value ->
                    when (measure) {
                        GoalMeasure.COUNT -> value.toInt().toString()
                        GoalMeasure.TIME -> StrengthMeasurementPolicy.duration(value.toLong())
                        else ->
                            "${format.decimal(kotlin.math.round(value * 10) / 10)} ${format.unitLabel}"
                    }
                },
                openWorkout,
            )
            Text(
                if (measure == GoalMeasure.ESTIMATE)
                    "Estimated from recorded sets, not lifted. An estimate never completes a goal."
                else "Target: ${text.target(target)}, together in one set.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            reading.lastImprovement?.let {
                FigureRow(
                    "Latest improvement",
                    text.set(it.set, target),
                    format.friendlyDate(it.date),
                )
            }
            val recent = sets.filter { today.toEpochDay() - it.date.toEpochDay() in 0..27 }
            FigureRow(
                "Last 4 weeks",
                plural(recent.map { it.workoutId }.distinct().size, "workout"),
                plural(recent.size, "comparable working set"),
            )
            val effort = recent.mapNotNull { it.set.coachingRpe() }
            FigureRow(
                "Effort",
                if (effort.isEmpty()) "Not recorded"
                else "RPE ${format.oneDecimal(effort.average())}",
                if (effort.isEmpty()) "Recording it helps the app judge your next step"
                else "Average of ${plural(effort.size, "set")} in the last 4 weeks",
            )
            model
                ?.improvements
                ?.filter {
                    it.date()?.let { d ->
                        d.toEpochDay() >=
                            CalendarDates.atOffset(goal.createdAt, goal.offset).toEpochDay()
                    } == true
                }
                ?.size
                ?.takeIf { it > 0 }
                ?.let {
                    FigureRow(
                        "New PBs since you set this goal",
                        it.toString(),
                        "From your recorded sets",
                    )
                }
        }
        if (exercise != null)
            TextButton({ openExercise(target.exerciseId) }, Modifier.heightIn(min = 48.dp)) {
                Text("All ${exercise.name()} history")
            }
    }
}

@Composable
private fun ConsistencyProgress(
    state: CoachUiState,
    goal: StrengthGoal,
    target: StrengthGoalTarget.Consistency,
    format: StrengthFormat,
    now: Instant,
) =
    ExpressiveSection(
        "Your weeks",
        Glyph.CALENDAR,
        ChartHue.PLUM,
        caption = "Weeks add up; they never need to be in a row",
    ) {
        val weeks = StrengthGoalEvidence.weeks(goal, target, state.strengthSessions, now)
        FigureRow(
            "Weeks with ${plural(target.sessionsPerWeek, "session")} or more",
            "${weeks.count { it.met }} of ${target.weeks}",
            null,
        )
        val data =
            weeks.takeLast(12).map {
                BarDatum(
                    "Week of ${format.friendlyDate(it.start)}",
                    format.shortDate(it.start),
                    it.sessions.toDouble(),
                    plural(it.sessions, "session"),
                    if (it.met) "Counts towards your goal" else null,
                )
            }
        SelectableBars(
            data,
            "Strength sessions a week. Latest: ${data.last().valueText}.",
            ChartHue.PLUM,
            "goal-weeks-chart",
            { it.toInt().toString() },
        )
    }

/** Goals without one number use the training figures the Strength tab already has. */
@Composable
private fun TrainingProgress(state: CoachUiState, today: LocalDate, now: Instant) {
    val range = StrengthReport.Range.FOUR_WEEKS
    val report =
        rememberStrengthSnapshot(state, today, now)?.let {
            rememberStrengthReport(it, today, range)
        }
    if (report == null) AnalyticsLoading()
    else if (report.workouts == 0)
        QuietNote("Log strength workouts to see which muscles they train.")
    else MuscleCoverageCard(report, "Muscles trained", compare = true)
}

@Composable
private fun Feasibility(
    state: CoachUiState,
    goal: StrengthGoal,
    text: StrengthGoalText,
    today: LocalDate,
    now: Instant,
) {
    val exercise = goal.exerciseId?.let(text::exercise)
    // A date that has passed is shown as passed, never as a goal that needs correcting.
    val date = goal.targetDate?.takeIf { it.toEpochDay() > today.toEpochDay() }
    val view =
        remember(goal, state.strengthSessions, state.races, today) {
            state.goalAssessment(
                goal.kind,
                goal.target,
                date,
                goal.sessionsPerWeek,
                exercise,
                today,
                now,
            )
        }
    AssessmentCard(
        view,
        if (goal.targetDate != null && date == null)
            "The date you hoped for has passed. Your goal stays as it is; change the date if you like."
        else null,
    )
}

@Composable
internal fun AssessmentCard(view: StrengthGoalFeasibility.Assessment, extra: String? = null) =
    ExpressiveSection(
        "How realistic it looks",
        Glyph.LIST,
        ChartHue.PLUM,
        caption = view.state.label,
    ) {
        extra?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text(view.summary, style = MaterialTheme.typography.bodyMedium)
        if (view.reasons.isNotEmpty())
            WhyDetails("What this is based on") {
                view.reasons.forEach { Text("• $it") }
                Text("This is guidance from your records, not a prediction.")
            }
    }

/** Which planned sessions train the goal, and why each of their exercises is there. */
@Composable
private fun InYourProgramme(
    state: CoachUiState,
    goal: StrengthGoal,
    text: StrengthGoalText,
    format: StrengthFormat,
    today: LocalDate,
    now: Instant,
) {
    val policy =
        remember(goal, state.strengthSessions, today) {
            StrengthGoalPolicy.of(
                StrengthGoals(listOf(goal.copy(priority = StrengthGoal.Priority.PRIMARY))),
                state.strengthSessions,
                now,
                today,
            )
        }
    val planned =
        state.authoredGymProgramme?.workouts()?.map { workout ->
            Triple(
                workout.date(),
                workout.definition().title(),
                workout.definition().slots().map { it.exercise().id() },
            )
        }
            ?: state.gymProgramme?.sessions()?.map { session ->
                Triple(session.date(), session.title(), session.exercises().map { it.exerciseId() })
            }
    ExpressiveSection("In your programme", Glyph.CALENDAR, ChartHue.PLUM) {
        if (planned == null) {
            Text(
                "You have no strength programme. Gym now can use this goal for a single workout.",
                style = MaterialTheme.typography.bodyMedium,
            )
            return@ExpressiveSection
        }
        val next =
            planned
                .filter { it.first.toEpochDay() >= today.toEpochDay() }
                .sortedBy { it.first.toEpochDay() }
                .map { session -> session to session.third.groupBy { policy.purpose(it) } }
                .filter {
                    StrengthGoalPolicy.Purpose.TARGET in it.second ||
                        StrengthGoalPolicy.Purpose.SUPPORTING in it.second
                }
        if (goal.status == StrengthGoal.Status.PAUSED)
            QuietNote("This goal is paused, so new programmes ignore it.")
        if (next.isEmpty())
            Text(
                "Your current programme was made without this goal. Create a new one when you are ready; your present one never changes by itself.",
                style = MaterialTheme.typography.bodyMedium,
            )
        next.take(3).forEach { (session, purposes) ->
            Column(
                Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "${format.day(session.first, today)} · ${session.second}",
                    fontWeight = FontWeight.SemiBold,
                )
                for (purpose in StrengthGoalPolicy.Purpose.entries) purposes[purpose]?.let { ids ->
                    Text(
                        "${purpose.label}: ${ids.joinToString(", ", transform = text::name)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        WhyDetails("How the plan uses a goal") {
            policy.notes(state.strengthDaysPerWeek(today)).forEach { Text("• $it") }
            Text(
                "The app adds weight or repetitions only after several workouts support it. Around races, in recovery and after a break it holds instead."
            )
        }
    }
}
