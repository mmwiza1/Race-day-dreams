@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.application.StrengthGoalCoordinator
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseConventions.Load
import org.racedaydreams.domain.time.LocalDate

private const val TARGET_DATE = "Date you hope for (optional)"

/** Create, edit or replace a goal. The type of an existing goal is changed by replacing it. */
@Composable
fun SharedStrengthGoalForm(
    state: CoachUiState,
    goalId: String?,
    replaces: String?,
    presentation: GoalPresentation,
    actions: StrengthGoalCoordinator,
    close: () -> Unit,
) {
    val existing = goalId?.let(state.strengthGoals::find)
    if (goalId != null && existing == null) {
        CoachPage {
            if (state.loading) CoachLoading("Opening your goal…")
            else QuietNote("This goal is no longer here.")
        }
        return
    }
    val today = presentation.dates.today()
    val now = presentation.now()
    val format = presentation.format(state)
    val text = StrengthGoalText(state, format)
    val saved = existing?.target as? StrengthGoalTarget.Performance
    val savedWeeks = existing?.target as? StrengthGoalTarget.Consistency

    var kind by rememberSaveable {
        mutableStateOf(existing?.kind ?: StrengthGoalKind.LOAD_AND_REPETITIONS)
    }
    var exerciseId by rememberSaveable { mutableStateOf(saved?.exerciseId.orEmpty()) }
    var weight by rememberSaveable {
        mutableStateOf(
            saved?.kilograms?.let { goalNumber(state.massUnit.fromKilograms(it)) }.orEmpty()
        )
    }
    var pair by rememberSaveable { mutableStateOf(saved?.loadBasis == Load.EACH_IMPLEMENT) }
    var configuration by rememberSaveable { mutableStateOf(saved?.configuration) }
    var timed by rememberSaveable { mutableStateOf(saved?.seconds != null) }
    var reps by rememberSaveable { mutableStateOf(saved?.repetitions?.toString().orEmpty()) }
    var seconds by rememberSaveable { mutableStateOf(saved?.seconds?.toString().orEmpty()) }
    var perWeek by rememberSaveable {
        mutableIntStateOf(savedWeeks?.sessionsPerWeek ?: state.strengthDaysPerWeek(today))
    }
    var weeks by rememberSaveable { mutableStateOf((savedWeeks?.weeks ?: 8).toString()) }
    var areas by rememberSaveable {
        mutableStateOf(
            (existing?.target as? StrengthGoalTarget.Muscles)
                ?.areas
                ?.sorted()
                ?.joinToString(",") { it.name }
                .orEmpty()
        )
    }
    var date by rememberSaveable { mutableStateOf(existing?.targetDate?.toString().orEmpty()) }
    var main by rememberSaveable {
        mutableStateOf(
            existing?.let { it.priority == StrengthGoal.Priority.PRIMARY }
                ?: (state.strengthGoals.primary == null ||
                    state.strengthGoals.primary?.id == replaces)
        )
    }
    var frequency by rememberSaveable { mutableStateOf(existing?.sessionsPerWeek ?: 0) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    val form = rememberFormState()

    val exercise = exerciseId.takeIf { it.isNotEmpty() }?.let(text::exercise)
    val setups = ExerciseConfigurations.of(exerciseId)
    val loaded =
        when (kind) {
            StrengthGoalKind.MAXIMUM_STRENGTH,
            StrengthGoalKind.LOAD_AND_REPETITIONS -> true
            StrengthGoalKind.HOLD,
            StrengthGoalKind.MUSCULAR_ENDURANCE -> exercise?.measurement()?.usesLoad() == true
            else -> false
        }
    val byTime =
        when {
            kind == StrengthGoalKind.HOLD -> true
            kind != StrengthGoalKind.MUSCULAR_ENDURANCE -> false
            exercise == null -> timed
            !exercise.measurement().usesReps() -> true
            !exercise.measurement().usesDuration() -> false
            else -> timed
        }
    // Only ask what the exercise does not already settle.
    val askPair =
        exercise != null &&
            setups.isEmpty() &&
            (SetDetailsPolicy.loadBasisChoice(exerciseId) ||
                ExerciseCatalog.definition(exerciseId) == null)
    val basis =
        ExerciseConfigurations.find(exerciseId, configuration)?.load
            ?: if (askPair) (if (pair) Load.EACH_IMPLEMENT else Load.TOTAL)
            else ExerciseConventions.load(exerciseId)?.takeIf { it != Load.NONE } ?: Load.TOTAL

    val weightLabel =
        (if (basis == Load.EACH_IMPLEMENT) "Weight of each one" else "Total weight") +
            " (${format.unitLabel}" +
            if (
                kind == StrengthGoalKind.MAXIMUM_STRENGTH ||
                    kind == StrengthGoalKind.LOAD_AND_REPETITIONS
            )
                ")"
            else ", optional)"

    fun target(): StrengthGoalTarget =
        when {
            kind == StrengthGoalKind.CONSISTENCY ->
                StrengthGoalTarget.Consistency(
                    perWeek,
                    wholeIn("Number of weeks", weeks, "Choose 1 to 52 weeks."),
                )
            kind == StrengthGoalKind.MUSCLE ->
                StrengthGoalTarget.Muscles(
                    areas
                        .split(',')
                        .filter { it.isNotEmpty() }
                        .map { ExerciseMetadata.BodyArea.valueOf(it) }
                        .toSet()
                )
            !kind.performance -> StrengthGoalTarget.None
            else -> {
                require(exercise != null) { "Choose an exercise." }
                require(setups.isEmpty() || configuration != null) {
                    "Choose which equipment you will use."
                }
                val optional =
                    kind == StrengthGoalKind.HOLD || kind == StrengthGoalKind.MUSCULAR_ENDURANCE
                val kilograms =
                    if (!loaded || optional && weight.isBlank()) null
                    else
                        state.massUnit.toKilograms(
                            numberIn(weightLabel, weight, "Enter the weight.")
                        )
                StrengthGoalTarget.Performance(
                    exerciseId,
                    kilograms,
                    if (kilograms == null) Load.NONE else basis,
                    if (byTime) null
                    else wholeIn("Repetitions in one set", reps, "Enter the repetitions."),
                    if (byTime)
                        wholeIn("Time (seconds)", seconds, "Enter the time in seconds.").toLong()
                    else null,
                    configuration,
                )
            }
        }

    fun day(): LocalDate? = if (date.isBlank()) null else dateIn(TARGET_DATE, date)

    CoachForm(form) {
        CoachPage {
            ScreenHeader(
                Discipline.STRENGTH,
                Glyph.FLAG,
                "Your goals",
                when {
                    existing != null -> "Edit goal"
                    replaces != null -> "Replace goal"
                    else -> "New goal"
                },
            )
            if (existing == null)
                ExpressiveSection("What would you like?", Glyph.FLAG, ChartHue.PLUM) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StrengthGoalKind.entries.forEach { option ->
                            CoachFilterChip(
                                kind == option,
                                {
                                    kind = option
                                    form.clear()
                                    if (exercise != null && !StrengthGoal.suits(option, exercise)) {
                                        exerciseId = ""
                                        configuration = null
                                    }
                                },
                                { Text(option.label) },
                            )
                        }
                    }
                    Text(
                        kind.explanation,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            else QuietNote("${existing.kind.label}. To change the type, replace this goal instead.")

            if (kind.performance)
                ExpressiveSection("Your target", Glyph.DUMBBELL, ChartHue.PLUM) {
                    ExercisePicker(
                        state,
                        exerciseId,
                        {
                            exerciseId = it
                            configuration = null
                            pair = false
                            form.clear()
                        },
                        buttonLabel = exercise?.name() ?: "Choose exercise",
                        eligible = { StrengthGoal.suits(kind, it) },
                    )
                    if (setups.isNotEmpty()) {
                        Text("Equipment", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            setups.forEach { setup ->
                                CoachFilterChip(
                                    configuration == setup.id,
                                    { configuration = setup.id },
                                    { Text(setup.label) },
                                )
                            }
                        }
                    }
                    if (loaded) {
                        if (askPair)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CoachFilterChip(!pair, { pair = false }, { Text("Total weight") })
                                CoachFilterChip(
                                    pair,
                                    { pair = true },
                                    { Text("Weight of each one") },
                                )
                            }
                        CoachTextInput(weightLabel, weight, { weight = it }, decimal = true)
                    }
                    if (
                        kind == StrengthGoalKind.MUSCULAR_ENDURANCE &&
                            (exercise == null ||
                                exercise.measurement().usesReps() &&
                                    exercise.measurement().usesDuration())
                    )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CoachFilterChip(!timed, { timed = false }, { Text("Repetitions") })
                            CoachFilterChip(timed, { timed = true }, { Text("Time") })
                        }
                    if (byTime)
                        CoachTextInput("Time (seconds)", seconds, { seconds = it }, decimal = true)
                    else
                        CoachTextInput(
                            "Repetitions in one set",
                            reps,
                            { reps = it },
                            decimal = true,
                        )
                    QuietNote("One recorded set must reach all of this together.")
                }
            if (kind == StrengthGoalKind.CONSISTENCY)
                ExpressiveSection("Your target", Glyph.CALENDAR, ChartHue.PLUM) {
                    Text("Sessions a week", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (1..6).forEach { n ->
                            CoachFilterChip(perWeek == n, { perWeek = n }, { Text("$n") })
                        }
                    }
                    CoachTextInput("Number of weeks", weeks, { weeks = it }, decimal = true)
                    QuietNote("Weeks add up. A week off for illness, a race or rest loses nothing.")
                }
            if (kind == StrengthGoalKind.MUSCLE)
                ExpressiveSection("Which muscles?", Glyph.BODY, ChartHue.PLUM) {
                    val chosen = areas.split(',').filter { it.isNotEmpty() }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CoachFilterChip(chosen.isEmpty(), { areas = "" }, { Text("All of them") })
                        ExerciseMetadata.BodyArea.entries.forEach { area ->
                            CoachFilterChip(
                                area.name in chosen,
                                {
                                    areas =
                                        (if (area.name in chosen) chosen - area.name
                                            else chosen + area.name)
                                            .joinToString(",")
                                },
                                { Text(area.label()) },
                            )
                        }
                    }
                }
            ExpressiveSection("Planning", Glyph.CALENDAR, ChartHue.PLUM, caption = "All optional") {
                CoachDateField(
                    TARGET_DATE,
                    date,
                    { date = it },
                    optional = true,
                    earliest = today.plusDays(1),
                )
                CheckRow("This is my main goal", main) { main = it }
                val previous = state.strengthGoals.primary
                if (main && previous != null && previous.id != goalId && previous.id != replaces)
                    QuietNote("${text.title(previous)} will move to “Also working on”.")
                if (kind != StrengthGoalKind.CONSISTENCY) {
                    Text("Sessions a week for it", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CoachFilterChip(
                            frequency == 0,
                            { frequency = 0 },
                            { Text("As my programme") },
                        )
                        (1..6).forEach { n ->
                            CoachFilterChip(frequency == n, { frequency = n }, { Text("$n") })
                        }
                    }
                }
                CoachTextInput("Note, such as equipment limits (optional)", note, { note = it })
            }
            val entered = runCatching { target() }.getOrNull()
            val enteredDate = runCatching { day() }.getOrNull()
            if (entered != null && (kind.performance || kind == StrengthGoalKind.CONSISTENCY))
                AssessmentCard(
                    remember(
                        entered,
                        enteredDate,
                        frequency,
                        state.strengthSessions,
                        state.races,
                        today,
                    ) {
                        state.goalAssessment(
                            kind,
                            entered,
                            enteredDate,
                            frequency.takeIf { it > 0 },
                            exercise,
                            today,
                            now,
                        )
                    }
                )
            FormMessage(form, Modifier.testTag("goal-error"))
            Button(
                onClick = {
                    form.submit("Check the goal.") {
                        val chosenDate = day()
                        inField(TARGET_DATE) {
                            require(
                                chosenDate == null ||
                                    chosenDate == existing?.targetDate ||
                                    chosenDate.toEpochDay() > today.toEpochDay()
                            ) {
                                "Choose a date after today, or no date."
                            }
                        }
                        actions.save(
                            StrengthGoalCoordinator.Entry(
                                kind,
                                target(),
                                if (main) StrengthGoal.Priority.PRIMARY
                                else StrengthGoal.Priority.SECONDARY,
                                chosenDate,
                                frequency.takeIf { it > 0 && kind != StrengthGoalKind.CONSISTENCY },
                                note.trim(),
                            ),
                            goalId,
                            replaces,
                            close,
                        ) {
                            form.show(it)
                        }
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("goal-save"),
            ) {
                Text("Save goal")
            }
            TextButton(close, Modifier.heightIn(min = 48.dp)) { Text("Close without saving") }
        }
    }
}
