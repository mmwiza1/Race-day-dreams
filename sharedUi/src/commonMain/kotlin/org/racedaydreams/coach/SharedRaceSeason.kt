package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.hyrox.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.coaching.RaceSeasonPlanner
import org.racedaydreams.domain.hyrox.HyroxDivision
import org.racedaydreams.domain.hyrox.HyroxRace
import org.racedaydreams.domain.hyrox.isHyrox
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.LocalDate

/** What the season screen can change. Saving a race never changes the programme by itself. */
class RaceSeasonActions(
    val newId: () -> String,
    val save: (SeasonRace, onSaved: () -> Unit, onFailure: (String) -> Unit) -> Unit,
    val remove: (String) -> Unit,
    /** Fits smaller changes into the current programme. */
    val updateProgramme: () -> Unit,
    val rebuildProgramme: () -> Unit,
) {
    constructor(
        plan: org.racedaydreams.coach.application.RunningPlanCoordinator
    ) : this(
        plan::newRaceId,
        plan::saveRace,
        { plan.removeRace(it) },
        { plan.updateForRaces() },
        { plan.generatePlan() },
    )
}

/** Plain words for how a race shapes the programme that is saved now. */
internal fun raceInfluence(state: CoachUiState, race: SeasonRace): String {
    val plan = state.currentPlan?.plan() ?: return "No programme yet"
    val planned =
        plan.workouts().any {
            it.category() == WorkoutCategory.RACE &&
                it.date() == race.date &&
                it.distanceKm() == race.distance.kilometres()
        }
    val builtFor =
        plan.phases().any { it.kind() == TrainingPhase.Kind.RACE && it.startDate() == race.date }
    return when {
        !planned -> "Not in your programme yet"
        builtFor -> "Your programme builds towards this race"
        else -> "Easier days before it and recovery after it, inside your main training"
    }
}

/** "3 days to go", used beside each race. */
internal fun daysAway(days: Long): String =
    when (days) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> "In $days days"
    }

/** 0.30 (PA26-007): every race in one place, with what each one does to the training. */
@Composable
fun SharedRaceSeason(
    state: CoachUiState,
    dates: CoachCalendarDates,
    actions: RaceSeasonActions,
    openRaceDay: (String) -> Unit,
    setUpGoal: () -> Unit,
) {
    val today = dates.today()
    val season = remember(state.races) { state.season }
    // FUNC-01: someone who chose HYROX as the first goal continues with the race itself.
    val hyroxFirst =
        state.profile?.needsHyroxRace() == true && season.ahead(today).none { it.isHyrox }
    var editing by rememberSaveable {
        mutableStateOf(
            if (hyroxFirst && state.currentPlan == null && season.races.isEmpty()) actions.newId()
            else null
        )
    }
    val open = editing
    if (open != null) {
        RaceForm(
            state,
            season,
            season.races.firstOrNull { it.id == open },
            open,
            dates,
            state.busy,
            actions.save,
            actions.remove,
        ) {
            editing = null
        }
        return
    }
    var confirmRebuild by rememberSaveable { mutableStateOf(false) }
    CoachPage {
        ScreenHeader(Discipline.RUNNING, Glyph.FLAG, "Your season", "Your races")
        if (state.profile == null) {
            QuietNote(
                "Choose your goal and running days first. Then add as many races as you like."
            )
            CoachButton("Set goal and running days", setUpGoal)
            return@CoachPage
        }
        val ahead = season.ahead(today)
        season.unresolved(today).forEach { race ->
            RaceOutcome(race, state, dates, state.busy, actions.save)
        }
        val version = state.currentPlan
        val update =
            remember(version, season, today) {
                version?.let { RaceSeasonPlanner.update(it, season, today) }
            }
        when {
            state.busy || ahead.isEmpty() && version == null -> Unit
            version == null -> CoachButton("Create my programme", actions.rebuildProgramme)
            update is RaceSeasonPlanner.Update.Adjust ->
                SemanticCard(Tile.Insight) {
                    UpdateText(
                        "Update your programme?",
                        "Only the days around the changed race change. Everything else stays as it is.",
                    )
                    CoachButton("Update programme", actions.updateProgramme)
                }
            update is RaceSeasonPlanner.Update.Rebuild ->
                SemanticCard(Tile.Insight) {
                    UpdateText(
                        "Your main races have changed",
                        "Your programme still follows your earlier races. Rebuilding plans the rest of the season from today; completed training stays in your history.",
                    )
                    CoachButton("Rebuild programme…") { confirmRebuild = true }
                }
        }
        val conflicts = remember(season, today) { RaceSeasonPlanner.conflicts(season, today) }
        conflicts.forEach { ConflictCard(it) }
        val primary = season.primary(today)
        SectionLabel(
            "Coming up",
            Glyph.CALENDAR,
            ChartHue.BLUE,
            when (ahead.size) {
                0 -> "No races planned"
                1 -> "1 race"
                else -> "${ahead.size} races, in date order"
            },
        )
        ahead.forEach { race ->
            RaceCard(
                race,
                race.id == primary?.id && ahead.size > 1,
                state,
                dates,
                openRaceDay,
                { editing = race.id },
            )
        }
        if (hyroxFirst && !state.busy)
            QuietNote("Your goal is HYROX. Add the race to get your category and equipment right.")
        CoachButton(if (hyroxFirst) "Add my HYROX race" else "Add a race") {
            editing = actions.newId()
        }
        val past = season.races.filter { !it.isAhead(today) && !it.isUnresolved(today) }.reversed()
        if (past.isNotEmpty())
            ExpandableSection(
                "Past and cancelled races",
                past.size.let { if (it == 1) "1 race" else "$it races" },
                "past-races",
            ) {
                past.forEach { race ->
                    ActionRow(race.title, "${dates.label(race.date)} · ${race.state.label}") {
                        // A HYROX result and its splits have their own screen.
                        if (race.isHyrox && race.state == RaceState.COMPLETED) openRaceDay(race.id)
                        else editing = race.id
                    }
                }
            }
        WhyDetails("What A, B and C mean") {
            RacePriority.entries.forEach {
                Text(it.label, fontWeight = FontWeight.SemiBold)
                Text(it.explanation)
            }
            Text(
                "Priorities shape training only. A programme supports your preparation; it cannot promise a finishing time."
            )
        }
    }
    if (confirmRebuild)
        AlertDialog(
            onDismissRequest = { confirmRebuild = false },
            title = { Text("Rebuild your remaining programme?") },
            text = {
                Text(
                    "Sessions from today onward are planned again around your races. Completed training and earlier versions stay in your history. No catch-up mileage is added."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRebuild = false
                        actions.rebuildProgramme()
                    }
                ) {
                    Text("Rebuild")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRebuild = false }) { Text("Keep current plan") }
            },
        )
}

@Composable
private fun UpdateText(title: String, text: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ConflictCard(conflict: RaceSeasonPlanner.Conflict) =
    // Close races are a planning choice; only one inside another's recovery is a warning.
    SemanticCard(if (conflict.inRecovery) Tile.Warning else Tile.Insight) {
        UpdateText(conflict.headline, conflict.tradeOff)
        WhyDetails("Your options") {
            conflict.alternatives.forEach { Text("• $it") }
            Text("Nothing changes unless you change it.")
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceCard(
    race: SeasonRace,
    main: Boolean,
    state: CoachUiState,
    dates: CoachCalendarDates,
    openRaceDay: (String) -> Unit,
    edit: () -> Unit,
) =
    Panel(Modifier.testTag("race-card")) {
        Column(
            Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FigureTag(race.priority.label, ChartHue.BLUE)
                if (main) FigureTag("Main race", ChartHue.VIOLET)
            }
            Text(
                race.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                listOfNotNull(
                        race.distance.label().takeIf { race.goal.raceName().isNotEmpty() },
                        dates.label(race.date),
                        daysAway(race.date.toEpochDay() - dates.today().toEpochDay()),
                    )
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "Goal: " +
                    (race.goal.targetTime()?.let(PaceCalculator::formatTime)
                        ?: race.goal.mode().label()),
                style = MaterialTheme.typography.bodyMedium,
            )
            race.hyroxLine()?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                raceInfluence(state, race),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton({ openRaceDay(race.id) }, Modifier.heightIn(min = 48.dp)) {
                Text(if (race.isHyrox) "HYROX plan" else "Race Day plan")
            }
            TextButton(edit, Modifier.heightIn(min = 48.dp)) { Text("Edit race") }
        }
    }

/** A race whose date has passed is never completed for the runner; they say what happened. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceOutcome(
    race: SeasonRace,
    state: CoachUiState,
    dates: CoachCalendarDates,
    busy: Boolean,
    save: (SeasonRace, () -> Unit, (String) -> Unit) -> Unit,
) {
    var effort by rememberSaveable(race.id) { mutableStateOf<RaceEffort?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val runs = remember(state.activities, race) { state.activities.filter { it.on(race.date) } }
    var linked by rememberSaveable(race.id) { mutableStateOf(runs.singleOrNull()?.id()) }
    ExpressiveSection(
        "How did ${race.title} go?",
        Glyph.FLAG,
        ChartHue.VIOLET,
        caption = dates.label(race.date),
    ) {
        Text("How hard was it? This sets how much recovery is protected.")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RaceEffort.entries.forEach {
                CoachFilterChip(effort == it, { effort = it }, { Text(it.label) })
            }
        }
        if (runs.isNotEmpty() && !race.isHyrox) {
            Text("Which run was it?")
            runs.forEach { run ->
                CheckRow(
                    run.distanceMetres()?.let {
                        val imperial = DisplayUnits.imperial(state)
                        val shown =
                            kotlin.math.round(DisplayUnits.distance(it / 1000, imperial) * 10) / 10
                        "Recorded run · $shown ${DisplayUnits.distanceUnit(imperial)}"
                    } ?: "Recorded run",
                    linked == run.id(),
                ) {
                    linked = if (it) run.id() else null
                }
            }
        }
        FormMessage(error)
        val failed: (String) -> Unit = { error = it }
        Button(
            onClick = {
                save(
                    race.copy(
                        state = RaceState.COMPLETED,
                        activityId = linked.takeIf { !race.isHyrox },
                        effort = effort ?: RaceEffort.UNKNOWN,
                    ),
                    {},
                    failed,
                )
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(if (race.isHyrox) "I raced it" else "I ran it")
        }
        TextButton(
            onClick = { save(race.copy(state = RaceState.MISSED), {}, failed) },
            enabled = !busy,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(if (race.isHyrox) "I didn't race" else "I didn't run it")
        }
    }
}

private fun org.racedaydreams.domain.activity.ActivityRecord.on(date: LocalDate) =
    ActivityDates.localDate(this) == date

private const val TARGET_TIME = "Target time (HH:MM:SS)"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceForm(
    state: CoachUiState,
    season: RaceSeason,
    existing: SeasonRace?,
    id: String,
    dates: CoachCalendarDates,
    busy: Boolean,
    save: (SeasonRace, () -> Unit, (String) -> Unit) -> Unit,
    remove: (String) -> Unit,
    close: () -> Unit,
) {
    val today = dates.today()
    var distance by
        rememberSaveable(id) {
            mutableStateOf(
                existing?.distance
                    ?: if (state.profile?.needsHyroxRace() == true) RaceDistance.HYROX
                    else RaceDistance.TEN_K
            )
        }
    var name by rememberSaveable(id) { mutableStateOf(existing?.goal?.raceName().orEmpty()) }
    var date by rememberSaveable(id) { mutableStateOf(existing?.date?.toString().orEmpty()) }
    var mode by rememberSaveable(id) { mutableStateOf(existing?.goal?.mode() ?: GoalMode.FINISH) }
    var target by
        rememberSaveable(id) {
            mutableStateOf(existing?.goal?.targetTime()?.let(PaceCalculator::formatTime).orEmpty())
        }
    var priority by
        rememberSaveable(id) {
            mutableStateOf(
                existing?.priority
                    // Another main goal is the runner's choice, never an assumption.
                    ?: if (season.ahead(today).isEmpty()) RacePriority.A else RacePriority.B
            )
        }
    var hyrox by
        rememberSaveable(id, stateSaver = HyroxRaceSaver) {
            mutableStateOf(existing?.hyrox ?: HyroxRace.starting(HyroxDivision.WOMEN))
        }
    // A new HYROX race never assumes a category: the athlete picks one before saving.
    var chosen by rememberSaveable(id) { mutableStateOf(existing?.hyrox != null) }
    val isHyrox = distance == RaceDistance.HYROX
    val form = rememberFormState()
    var removing by rememberSaveable(id) { mutableStateOf(false) }

    /** Throws a readable message while the answers are incomplete. */
    fun entered(): SeasonRace {
        require(!isHyrox || chosen) { "Choose your category." }

        val goal =
            RaceGoal(
                distance,
                name,
                isoDateOrNull(date) ?: throw FieldProblem("Race date", "Choose the race date."),
                mode,
                if (mode == GoalMode.TARGET_TIME)
                    inField(TARGET_TIME) { PaceCalculator.parseTime(target) }
                else null,
            )
        val race =
            (existing ?: SeasonRace(id, goal, priority, hyrox = hyrox.takeIf { isHyrox })).copy(
                goal = goal,
                priority = priority,
                hyrox = hyrox.takeIf { isHyrox },
            )
        inField("Race date") {
            require(
                race.state != RaceState.UPCOMING || race.date.toEpochDay() >= today.toEpochDay()
            ) {
                "Choose today or a later date."
            }
            season.requireFreeDate(race)
        }
        return race
    }
    val candidate = runCatching { entered() }.getOrNull()
    val conflicts =
        remember(candidate, season) {
            if (candidate == null) emptyList()
            else
                RaceSeasonPlanner.conflicts(
                        RaceSeason(season.races.filter { it.id != id } + candidate),
                        today,
                    )
                    .filter { it.earlier.id == id || it.later.id == id }
        }
    CoachForm(form) {
        CoachPage {
            ScreenHeader(
                Discipline.RUNNING,
                Glyph.FLAG,
                "Your races",
                if (existing == null) "Add a race" else "Edit race",
            )
            Panel {
                Text(
                    if (isHyrox) "Race" else "Distance",
                    style = MaterialTheme.typography.titleMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RaceDistance.entries
                        .filter { it != RaceDistance.GENERAL_FITNESS }
                        .forEach {
                            CoachFilterChip(distance == it, { distance = it }, { Text(it.label()) })
                        }
                }
                CoachDateField(
                    "Race date",
                    date,
                    { date = it },
                    earliest = today.takeIf { existing == null },
                )
                CoachTextInput("Race name (optional)", name, { name = it })
                Text("Goal", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GoalMode.entries.forEach {
                        CoachFilterChip(mode == it, { mode = it }, { Text(it.label()) })
                    }
                }
                if (mode == GoalMode.TARGET_TIME)
                    CoachTextInput(
                        TARGET_TIME,
                        target,
                        { target = it },
                        supporting = "For example, 1:55:00",
                        keyboard = ClockKeyboard,
                    )
            }
            if (isHyrox) {
                HyroxDetailsForm(hyrox, chosen) {
                    hyrox = it
                    chosen = true
                    form.clear()
                }
                val known = candidate
                if (known != null)
                    HyroxFeasibilityCard(
                        remember(known, state.strengthSessions, state.baseline) {
                            state.hyroxFeasibility(
                                id,
                                hyrox,
                                known.date,
                                known.goal.targetTime()?.getSeconds(),
                                today,
                            )
                        }
                    )
            }
            SectionLabel("How important is it?", Glyph.FLAG, ChartHue.VIOLET)
            Panel(contentPadding = PaddingValues(vertical = 8.dp)) {
                Column(Modifier.selectableGroup()) {
                    RacePriority.entries.forEach {
                        PriorityRow(it, priority == it) { priority = it }
                    }
                }
            }
            conflicts.forEach { ConflictCard(it) }
            FormMessage(form)
            Button(
                onClick = {
                    form.submit("Check the race.") { save(entered(), close) { form.show(it) } }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Save race")
            }
            TextButton(close, Modifier.heightIn(min = 48.dp)) { Text("Close without saving") }
            if (existing != null) {
                if (existing.isAhead(today))
                    TextButton(
                        {
                            save(existing.copy(state = RaceState.CANCELLED), close) {
                                form.show(it)
                            }
                        },
                        Modifier.heightIn(min = 48.dp),
                        enabled = !busy,
                    ) {
                        Text("Cancel this race")
                    }
                if (
                    existing.state == RaceState.CANCELLED &&
                        existing.date.toEpochDay() >= today.toEpochDay()
                )
                    TextButton(
                        {
                            save(existing.copy(state = RaceState.UPCOMING), close) { form.show(it) }
                        },
                        Modifier.heightIn(min = 48.dp),
                        enabled = !busy,
                    ) {
                        Text("Put this race back")
                    }
                TextButton({ removing = true }, Modifier.heightIn(min = 48.dp), enabled = !busy) {
                    Text("Remove this race…", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (removing)
        RemoveRace({ removing = false }) {
            remove(id)
            close()
        }
}

@Composable
private fun RemoveRace(dismiss: () -> Unit, remove: () -> Unit) =
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Remove this race?") },
        text = {
            Text(
                "It is deleted from your season. Your other races, runs and training history stay. To keep a record of it, cancel it instead."
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    dismiss()
                    remove()
                }
            ) {
                Text("Remove race")
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Keep race") } },
    )

@Composable
private fun PriorityRow(priority: RacePriority, selected: Boolean, choose: () -> Unit) =
    Row(
        Modifier.fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = choose)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected, null)
        Column(Modifier.weight(1f)) {
            Text(priority.label, style = MaterialTheme.typography.titleMedium)
            Text(
                priority.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
