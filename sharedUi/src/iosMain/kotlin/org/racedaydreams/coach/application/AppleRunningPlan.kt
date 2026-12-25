package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.LocalDate

@Composable
internal fun AppleRunningPlan(
    session: AppleCoachSession<*>,
    openWorkout: (String) -> Unit,
    openStrength: (LocalDate) -> Unit,
    openRaces: () -> Unit,
    createStrength: () -> Unit,
) {
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    var editing by rememberSaveable { mutableStateOf(false) }
    var routineId by rememberSaveable { mutableStateOf<String?>(null) }
    // Decided once, when the saved state is known, so closing the form keeps it closed.
    var resumeChecked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.loading) {
        if (!state.loading && !resumeChecked) {
            resumeChecked = true
            if (state.goalSetupUnfinished()) editing = true
        }
    }
    val routine = routineId
    if (editing) {
        AppleGoalForm(session, state) { editing = false }
        return
    }
    if (routine != null) {
        CoachPage {
            CoachButton("Back to plan") { routineId = null }
            val definition = RunningRoutines.get(routine)
            CoachHeading(requireNotNull(definition.title()))
            definition.movements().orEmpty().forEach { move ->
                CoachCard {
                    Text(requireNotNull(move.title()))
                    Text(requireNotNull(move.dose()))
                    Text(requireNotNull(move.instructions()))
                }
            }
        }
        return
    }
    SharedTrainingPlanScreen(
        state = state,
        dates = AppleCalendarDates,
        weekRangeLabel = {
            "${AppleCalendarDates.label(it)} – ${AppleCalendarDates.label(it.plusDays(6))}"
        },
        distanceLabel = { distanceLabel(it, imperial) },
        generate = {
            if (state.profile == null) editing = true
            else session.services.runningPlan.generatePlan()
        },
        decide = { proposal, choice -> session.services.runningPlan.decide(proposal, choice) },
        open = openWorkout,
        editGoal = { editing = true },
        strength = openStrength,
        routine = { id, _ -> routineId = id },
        warmup = { _, _, open -> TextButton(onClick = open) { Text("View warm-up") } },
        mobility = {
            Text("Optional movement support", style = MaterialTheme.typography.titleMedium)
            RunningRoutines.all().forEach { item ->
                TextButton(onClick = { routineId = requireNotNull(item.id()) }) {
                    Text(requireNotNull(item.title()))
                }
            }
        },
        races = openRaces,
        createStrength = createStrength,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppleGoalForm(session: AppleCoachSession<*>, state: CoachUiState, back: () -> Unit) {
    val profile = state.profile
    val goal = profile?.raceGoal()
    val prior = profile?.preferences()
    val restored = remember { GoalFormDraft.decode(state.draft) }
    // Every answer comes from one place: the unsaved draft, else the saved goal, else defaults.
    val start = remember {
        restored
            ?: GoalFormDraft(
                distance = goal?.distance() ?: RaceDistance.GENERAL_FITNESS,
                raceName = goal?.raceName().orEmpty(),
                raceDate = goal?.raceDate()?.toString().orEmpty(),
                mode = goal?.mode() ?: GoalMode.FINISH,
                targetTime = goal?.targetTime()?.let(PaceCalculator::formatTime).orEmpty(),
                strategy = prior?.strategy() ?: TrainingStrategy.DISTANCE_FIRST,
                runningDays = prior?.runningDays().orEmpty(),
                runsPerWeek = prior?.runsPerWeek()?.toString() ?: "3",
                longRunDay = prior?.longRunDay(),
                gymDays = prior?.gymDays().orEmpty(),
                schedule = prior?.scheduleType() ?: ScheduleType.FLEXIBLE,
                units = prior?.units() ?: UnitSystem.METRIC,
            )
    }
    var distance by remember { mutableStateOf(start.distance) }
    var name by remember { mutableStateOf(start.raceName) }
    var date by remember { mutableStateOf(start.raceDate) }
    var mode by remember { mutableStateOf(start.mode) }
    var target by remember { mutableStateOf(start.targetTime) }
    var strategy by remember { mutableStateOf(start.strategy) }
    var days by remember { mutableStateOf(start.runningDays) }
    var gym by remember { mutableStateOf(start.gymDays) }
    var longDay by remember { mutableStateOf(start.longRunDay) }
    var runs by remember { mutableStateOf(start.runsPerWeek) }
    var schedule by remember { mutableStateOf(start.schedule) }
    var units by remember { mutableStateOf(start.units) }
    var validation by remember { mutableStateOf<String?>(null) }
    val current =
        GoalFormDraft(
            distance,
            name,
            date,
            mode,
            target,
            strategy,
            days,
            runs,
            longDay,
            gym,
            schedule,
            units,
        )
    // UX26-034: kept after each change; opening the form without changing it keeps nothing.
    LaunchedEffect(current) {
        if (current != start || restored != null) session.goalDraft.changed(current.encode())
    }

    /** The profile these answers describe; throws a readable message while they are incomplete. */
    fun entered(): UserProfile {
        val hasRace = distance != RaceDistance.GENERAL_FITNESS
        val selectedMode = if (hasRace) mode else GoalMode.FINISH
        return UserProfile(
            RaceGoal(
                distance,
                name.takeIf { hasRace },
                date.takeIf { hasRace && it.isNotBlank() }?.let(AppleCalendarDates::parse),
                selectedMode,
                if (selectedMode == GoalMode.TARGET_TIME) PaceCalculator.parseTime(target) else null,
            ),
            TrainingPreferences(strategy, days, runs.toInt(), longDay, gym, schedule, units),
            state.performanceEligible,
        )
    }
    // UX26-003: the Plan screen's readiness check, shown before the goal is saved.
    val readiness by
        produceState<org.racedaydreams.domain.coaching.PlanFeasibility.Assessment?>(
            null,
            listOf(distance, date, mode, target, strategy, days, longDay, runs, gym, schedule),
        ) {
            value = null
            kotlinx.coroutines.delay(400)
            value =
                try {
                    session.services.runningPlan.previewFeasibility(entered())
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Incomplete answers have no verdict yet; saving explains what is missing.
                    null
                }
        }

    CoachPage {
        CoachHeading("Goal and availability")
        if (restored != null) {
            Text("Your unsaved answers are back. Save them below, or discard them.")
            TextButton(onClick = { session.goalDraft.discard(back) }, enabled = !state.busy) {
                Text("Discard these answers")
            }
        }
        options(
            "Distance",
            (RaceDistance.running() + distance).distinct(),
            distance,
            { it.label() },
        ) {
            distance = it
        }
        if (distance != RaceDistance.GENERAL_FITNESS) {
            field("Race name (optional)", name) { name = it }
            AppleDateField(
                "Race date (optional)",
                "Race date (optional, YYYY-MM-DD)",
                date,
                { date = it },
                optional = true,
            )
            options("Goal", GoalMode.entries, mode, { it.label() }) { mode = it }
            if (mode == GoalMode.TARGET_TIME)
                field("Target time (HH:MM:SS)", target) { target = it }
        }
        options(
            "Training strategy",
            TrainingStrategy.entries.filter {
                it != TrainingStrategy.PERFORMANCE ||
                    state.performanceEligible ||
                    prior?.strategy() == it
            },
            strategy,
            { it.label() },
        ) {
            strategy = it
        }
        Text(strategy.description())
        Text("Available running days")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.values().forEach { day ->
                FilterChip(
                    day in days,
                    {
                        days = if (day in days) days - day else days + day
                        if (longDay !in days) longDay = null
                    },
                    label = { Text(weekday(day)) },
                )
            }
        }
        field("Runs per week", runs) { runs = it }
        options(
            "Preferred long-run day",
            listOf(null) + days.toList(),
            longDay,
            { it?.let(::weekday) ?: "Any day" },
        ) {
            longDay = it
        }
        Text("Gym days (optional)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.values().forEach { day ->
                FilterChip(
                    day in gym,
                    { gym = if (day in gym) gym - day else gym + day },
                    label = { Text(weekday(day)) },
                )
            }
        }
        options("Schedule", ScheduleType.entries, schedule, { it.label() }) { schedule = it }
        options("Units", UnitSystem.entries, units, { it.label() }) { units = it }
        readiness?.let { PlanFeasibilityCard(it, editGoal = null) }
        (validation ?: state.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            enabled = !state.busy,
            onClick = {
                try {
                    validation = null
                    val updated = entered()
                    session.goalDraft.save(updated, state.performanceEligible, onSuccess = back)
                } catch (failure: IllegalArgumentException) {
                    validation = failure.message ?: "Check the goal and availability."
                }
            },
        ) {
            Text("Save goal")
        }
        // First-time setup keeps its answers on Back; editing a saved goal discards them.
        TextButton(
            onClick = { if (profile == null) back() else session.goalDraft.discard(back) },
            enabled = !state.busy,
        ) {
            Text("Back to plan")
        }
    }
}

@Composable
private fun field(label: String, value: String, update: (String) -> Unit) {
    OutlinedTextField(
        value,
        update,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> options(
    label: String,
    values: List<T>,
    selected: T,
    name: (T) -> String,
    select: (T) -> Unit,
) {
    Text(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { item ->
            FilterChip(item == selected, { select(item) }, label = { Text(name(item)) })
        }
    }
}

private fun weekday(day: DayOfWeek): String =
    day.name.lowercase().replaceFirstChar { it.uppercase() }
