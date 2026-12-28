package org.racedaydreams.coach.hyrox

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.CheckInGuidance
import org.racedaydreams.domain.wellbeing.Feeling

/** The parts of a HYROX race's screen. Nothing here is meant for use during the race. */
internal enum class HyroxPage(val label: String) {
    OVERVIEW("Overview"),
    STATIONS("Stations"),
    PACING("Pacing"),
    PRACTICE("Practice"),
    RACE_DAY("Race day"),
    RESULT("Result"),
}

/** Everything the pages show, worked out once away from the screen. */
private class HyroxView(
    val race: SeasonRace,
    val overview: HyroxProgress.Overview,
    val stations: List<HyroxAssessment.Station>,
    val benchmarks: Map<HyroxStation, List<HyroxBenchmarks.Benchmark>>,
    val splits: Map<HyroxStation, List<HyroxBenchmarks.Split>>,
    val allocation: HyroxTimePlan.Allocation?,
    val outlook: HyroxTimePlan.Outlook,
    val analysis: HyroxResults.Analysis?,
    val recovery: HyroxRecovery.Guide?,
)

private fun CoachUiState.hyroxView(race: SeasonRace, today: LocalDate): HyroxView {
    val details = race.hyrox!!
    val asOf = Instants.ofEpochSecond((today.toEpochDay() + 2) * 86_400)
    val stations = HyroxAssessment.of(details, strengthSessions, today)
    val inputs = HyroxTimePlan.Inputs(today, details, strengthSessions, season.races)
    return HyroxView(
        race,
        HyroxProgress.overview(
            race,
            strengthSessions,
            gymProgramme,
            programmeLinks(this).keys,
            today,
            baseline.weeklyDistanceKm(),
            asOf,
        ),
        stations,
        HyroxStation.entries.associateWith {
            HyroxBenchmarks.of(it, details, strengthSessions, asOf)
        },
        HyroxStation.entries.associateWith {
            HyroxBenchmarks.splits(it, details, strengthSessions, season.races)
        },
        race.goal.targetTime()?.let { HyroxTimePlan.allocate(it.getSeconds(), inputs) },
        HyroxTimePlan.outlook(inputs),
        HyroxResults.analyse(race, season.races, strengthSessions),
        HyroxRecovery.after(season, today, isTired(today))?.takeIf { it.race.id == race.id },
    )
}

internal fun CoachUiState.isTired(today: LocalDate): Boolean =
    CheckInGuidance.current(checkIns, today)?.let { it.feeling != Feeling.GOOD } == true

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.HyroxRaceDay(
    state: CoachUiState,
    race: SeasonRace,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    decimal: (Double) -> String,
    allRaces: (() -> Unit)?,
    actions: HyroxActions,
    checklist: @Composable () -> Unit,
) {
    val details = race.hyrox ?: return
    val before = race.date.toEpochDay() - today.toEpochDay()
    val pages =
        HyroxPage.entries.filter {
            when (it) {
                HyroxPage.RESULT -> before <= 0
                HyroxPage.RACE_DAY,
                HyroxPage.PRACTICE -> before >= 0
                else -> true
            }
        }
    var chosen by
        rememberSaveable(race.id) {
            mutableStateOf(
                when {
                    before < 0 -> HyroxPage.RESULT
                    before <= 7 -> HyroxPage.RACE_DAY
                    else -> HyroxPage.OVERVIEW
                }
            )
        }
    val page = chosen.takeIf { it in pages } ?: HyroxPage.OVERVIEW
    HeroSurface(Discipline.STRENGTH, Glyph.FLAG, "HYROX", Modifier) {
        HeroTitle(race.title)
        Text(
            raceCountdown(before),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(dateLabel(race.date))
        StatRow(
            listOf(
                Stat(
                    "Your goal",
                    race.goal.targetTime()?.let { PaceCalculator.formatTime(it) }
                        ?: race.goal.mode().label(),
                ),
                Stat("Category", details.division.label),
            )
        )
    }
    FlowRow(
        Modifier.testTag("hyrox-pages"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pages.forEach {
            CoachFilterChip(
                page == it,
                { chosen = it },
                { Text(it.label) },
                Modifier.testTag("hyrox-page-${it.name}"),
            )
        }
    }
    val format = StrengthFormat(state.massUnit, dateLabel, dateLabel, decimal)
    val view by
        produceState<HyroxView?>(
            null,
            race,
            state.strengthSessions,
            state.gymProgramme,
            state.gymLinks,
            state.races,
            state.checkIns,
            today,
        ) {
            value = withContext(Dispatchers.Default) { state.hyroxView(race, today) }
        }
    // A result just saved is never shown with the figures from before it.
    val shown = view?.takeIf { it.race == race }
    if (shown == null) {
        QuietNote("Reading your training…")
        return
    }
    when (page) {
        HyroxPage.OVERVIEW -> OverviewPage(state, race, shown, today, dateLabel) { chosen = it }
        HyroxPage.STATIONS -> StationsPage(details, shown, format, actions)
        HyroxPage.PACING -> PacingPage(race, shown)
        HyroxPage.PRACTICE -> PracticePage(state, race, shown, today, dateLabel, actions)
        HyroxPage.RACE_DAY -> RaceDayPage(state, race, shown, today, checklist)
        HyroxPage.RESULT -> ResultPage(state, race, shown, dateLabel, actions)
    }
    allRaces?.let { open ->
        ActionGroup(null) { ActionRow("Your races", "Add, edit or reprioritise", onClick = open) }
    }
}

@Composable internal fun Points(points: List<String>) = points.forEach { Text("• $it") }

@Composable
internal fun Tips(tips: List<HyroxRehearsal.Tip>) =
    tips.forEach {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(it.title, fontWeight = FontWeight.SemiBold)
            Text(it.text)
        }
    }

/** One label with its value; wraps below each other when text is large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Fact(label: String, value: String, note: String? = null) =
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(label, Modifier.padding(end = 12.dp))
            Text(value, fontWeight = FontWeight.SemiBold)
        }
        note?.let { QuietNote(it) }
    }

@Composable
private fun OverviewPage(
    state: CoachUiState,
    race: SeasonRace,
    view: HyroxView,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    open: (HyroxPage) -> Unit,
) {
    val o = view.overview
    if (o.priorities.isNotEmpty())
        ExpressiveSection("What helps most now", Glyph.TREND, ChartHue.VIOLET) {
            Points(o.priorities)
            WhyDetails(
                "These come from your recorded training, your category and the days left. There is no readiness score: nobody has shown that one number can tell you that you are ready."
            )
        }
    if (race.isAhead(today))
        ExpressiveSection("Your programme", Glyph.CALENDAR, ChartHue.BLUE) {
            o.phase?.let {
                Text(
                    "${it.phase.label} · until ${dateLabel(it.end)}",
                    fontWeight = FontWeight.SemiBold,
                )
                Text(it.phase.aim)
            }
            val next = o.nextWorkout
            if (next != null)
                Fact("Next HYROX workout", next.definition().title(), dateLabel(next.date()))
            else
                QuietNote(
                    "No HYROX workout is planned. Create or update your strength programme and turn on HYROX workouts there."
                )
            if (o.planned > 0)
                Fact("Last four weeks", "${o.done} of ${o.planned} HYROX workouts done")
        }
    ExpressiveSection(
        "Week by week",
        Glyph.VOLUME,
        ChartHue.PLUM,
        caption = "Recorded station efforts",
    ) {
        if (o.weeks.all { it.workouts == 0 })
            QuietNote("Your recorded HYROX workouts will show here.")
        else
            SelectableBars(
                o.weeks.map { week ->
                    BarDatum(
                        "Week of ${dateLabel(week.start)}",
                        "${week.start.getDayOfMonth()}/${week.start.getMonthValue()}",
                        week.stations.toDouble(),
                        plural(week.stations, "station effort"),
                        "${plural(week.workouts, "workout")}" +
                            if (week.runMetres > 0)
                                " · ${(week.runMetres / 100).roundToLong() / 10.0} km inside them"
                            else "",
                    )
                },
                "Station efforts in each of the last eight weeks",
                ChartHue.PLUM,
                "hyrox-weeks",
                { "${it.roundToLong()}" },
            )
    }
    ExpressiveSection("What is known", Glyph.LIST, ChartHue.TEAL) {
        Fact(
            "Running",
            state.baseline.weeklyDistanceKm()?.let {
                val imperial = DisplayUnits.imperial(state)
                "${(DisplayUnits.distance(it, imperial) * 10).roundToLong() / 10.0} ${DisplayUnits.distanceUnit(imperial)} a week"
            } ?: "Not enough recorded runs",
        )
        Fact("Stations recorded", "${o.recorded} of 8")
        Fact("Race work done in one effort", "${o.raceWork} of 8 stations")
        if (o.missing.isNotEmpty())
            QuietNote("Not recorded yet: ${o.missing.joinToString { it.label }}.")
        val d = o.difference
        Fact(
            "Runs after a station",
            d?.let { slower(it.typical) } ?: "Not enough yet",
            d?.let {
                "Compared with the first run of the same workout, over ${plural(it.runs, "run")} in ${plural(it.workouts, "workout")}. Range: ${slower(it.least)} to ${slower(it.most)}."
            } ?: "Needs three timed runs in at least two workouts.",
        )
        TextButton({ open(HyroxPage.STATIONS) }, Modifier.heightIn(min = 48.dp)) {
            Text("See every station")
        }
    }
    if (o.lifts.isNotEmpty())
        ExpressiveSection(
            "Strength that helps",
            Glyph.DUMBBELL,
            ChartHue.PLUM,
            caption = "Estimated one-rep best, last eight weeks",
        ) {
            o.lifts.forEach {
                val unit = state.massUnit
                fun show(kg: Double) =
                    "${(unit.fromKilograms(kg) * 10).roundToLong() / 10.0} ${unit.name.lowercase()}"
                Fact(it.name, "+${show(it.change)}", "Now about ${show(it.now)}")
            }
        }
    Simulations(o.simulations.take(3), dateLabel)
}

@Composable
private fun Simulations(rows: List<HyroxSimulations.Completed>, dateLabel: (LocalDate) -> String) {
    if (rows.isEmpty()) return
    ExpressiveSection("Recent simulations", Glyph.FLAG, ChartHue.VIOLET) {
        rows.forEach { row ->
            Fact(
                dateLabel(row.date),
                row.time.total?.let { HyroxResults.clock(it.roundToLong()) } ?: "No time",
                row.outcome.label +
                    if (row.differences.isEmpty()) ""
                    else ". Different from the race: ${row.differences.joinToString("; ")}.",
            )
        }
        QuietNote("A simulation is training. It is never counted as a race result.")
    }
}

internal fun slower(secondsPerKm: Double): String {
    val rounded = abs(secondsPerKm).roundToLong()
    return when {
        rounded == 0L -> "the same pace"
        secondsPerKm > 0 -> "$rounded s/km slower"
        else -> "$rounded s/km faster"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StationsPage(
    details: HyroxRace,
    view: HyroxView,
    format: StrengthFormat,
    actions: HyroxActions,
) {
    QuietNote(
        "Only the real station counts here. Substitute exercises train similar strength and stay in their own history."
    )
    view.stations.forEach { row ->
        val station = row.station
        val times = view.benchmarks.getValue(station)
        val best = times.firstOrNull { it.raceStandard }
        ExpandableSection(
            station.label,
            when {
                best != null -> "Race work: ${format.point(best.best)}"
                row.state == HyroxAssessment.State.KNOWN ->
                    "Recorded ${row.efforts.first().let { format.friendlyDate(it.date) }}"
                else -> row.state.label + (row.confidence?.let { " · ${it.label}" } ?: "")
            },
            "hyrox-station-${station.name}",
        ) {
            Fact("Race work", row.prescription.summary(), "${details.standard.season} rules")
            Fact(
                "Best at race work",
                best?.let { format.point(it.best) } ?: "Not done yet",
                best?.let { "${it.label.text}, ${format.friendlyDate(it.best.date()!!)}" },
            )
            val last = row.efforts.firstOrNull()
            Fact(
                "Latest effort",
                last?.let { format.effort(it) } ?: "Nothing recorded",
                last?.let {
                    listOfNotNull(format.friendlyDate(it.date), it.loadProblem).joinToString(" · ")
                },
            )
            HyroxProgress.trend(row)?.let { Text(it.text, fontWeight = FontWeight.SemiBold) }
            val same =
                last?.let { newest ->
                    row.efforts.filter {
                        it.seconds != null &&
                            it.work != null &&
                            it.work == newest.work &&
                            it.loadKg == newest.loadKg &&
                            it.loadProblem == newest.loadProblem
                    }
                }
            if (same != null && same.size >= 3)
                SelectableBars(
                    same.take(8).reversed().map {
                        BarDatum(
                            format.friendlyDate(it.date),
                            "${it.date.getDayOfMonth()}/${it.date.getMonthValue()}",
                            it.seconds!!.toDouble(),
                            HyroxResults.clock(it.seconds!!),
                            format.effort(it),
                        )
                    },
                    "Time for the same work and weight. Shorter bars are faster.",
                    ChartHue.TEAL,
                    "hyrox-trend-${station.name}",
                    { HyroxResults.clock(it.roundToLong()) },
                )
            val training = times.filter { !it.raceStandard }.take(3)
            if (training.isNotEmpty()) {
                Text("Your other bests", style = MaterialTheme.typography.titleMedium)
                training.forEach { Fact(it.label.text, format.point(it.best)) }
            }
            val splits = view.splits.getValue(station).take(3)
            if (splits.isNotEmpty()) {
                Text("In races and simulations", style = MaterialTheme.typography.titleMedium)
                splits.forEach {
                    Fact(
                        it.title,
                        HyroxResults.clock(it.seconds),
                        listOfNotNull(
                                format.friendlyDate(it.date),
                                if (it.race) "Race" else "Simulation",
                                "not your race amount or weight".takeIf { _ -> !it.standard },
                            )
                            .joinToString(" · "),
                    )
                }
            }
            if (!row.equipment)
                QuietNote(
                    "You said you cannot use the real equipment, so your programme uses another exercise."
                )
            val coaching = HyroxStationCoaching.of(station)
            WhyDetails("How to train it") {
                Text("Training target", fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        row.raceWorkDone -> coaching.advanced
                        row.new -> coaching.starting
                        else -> coaching.developing
                    }
                )
                Text("Technique", fontWeight = FontWeight.SemiBold)
                Points(coaching.technique)
                Text("Rule", fontWeight = FontWeight.SemiBold)
                Text(coaching.rule)
                Text("Without the equipment", fontWeight = FontWeight.SemiBold)
                Text("${coaching.substitute} ${coaching.cannotReplace}")
                Text("What these numbers cannot say", fontWeight = FontWeight.SemiBold)
                Text(coaching.limits)
            }
            actions.openExercise?.let { open ->
                TextButton({ open(station.exerciseId) }, Modifier.heightIn(min = 48.dp)) {
                    Text("Exercise guide")
                }
            }
        }
    }
}

private fun StrengthFormat.point(point: StrengthRecords.Point): String {
    val key = point.key()!!
    val work =
        listOfNotNull(
                key.metres()?.let { "${it.roundToLong()} m" },
                key.repetitions()?.let { "$it reps" },
                key.load()?.takeIf { it > 0 }?.let(::mass),
            )
            .joinToString(" · ")
    return when (key.kind()) {
        StrengthRecords.Kind.FASTEST_DISTANCE,
        StrengthRecords.Kind.FASTEST_REPETITIONS ->
            "${HyroxResults.clock(point.value().roundToLong())} for $work"
        StrengthRecords.Kind.LOAD_FOR_DISTANCE -> "${mass(point.value())} for $work"
        StrengthRecords.Kind.DISTANCE_IN_TIME -> "${point.value().roundToLong()} m"
        else -> "${point.value().roundToLong()} reps"
    }
}

private fun StrengthFormat.effort(effort: StationEffort): String =
    listOfNotNull(
            effort.work?.let {
                "${it.roundToLong()} ${if (effort.station == HyroxStation.WALL_BALL) "reps" else "m"}"
            },
            effort.loadKg?.let(::mass),
            effort.seconds?.let { HyroxResults.clock(it) },
            HyroxBenchmarks.paceFor500(effort.metres, effort.seconds)
                ?.takeIf {
                    effort.station == HyroxStation.SKI || effort.station == HyroxStation.ROW
                }
                ?.let { "${HyroxResults.clock(it.roundToLong())} per 500 m" },
        )
        .joinToString(" · ")
        .ifEmpty { "Recorded without amount or time" }

@Composable
private fun PacingPage(race: SeasonRace, view: HyroxView) {
    val estimate = view.outlook.estimate
    ExpressiveSection("What your training suggests", Glyph.TREND, ChartHue.TEAL) {
        if (estimate != null) {
            Text(
                "About ${HyroxResults.clock(estimate.low)} to ${HyroxResults.clock(estimate.high)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Points(estimate.reasons)
            QuietNote("A rough range, not a promise. Course, crowding and the day all matter.")
        } else {
            Text("There is not enough to estimate a time yet.")
            Points(view.outlook.missing)
        }
    }
    val allocation = view.allocation
    ExpressiveSection(
        "Your target, divided",
        Glyph.LIST,
        ChartHue.BLUE,
        caption = race.goal.targetTime()?.let { "Target ${PaceCalculator.formatTime(it)}" },
    ) {
        val plan = allocation?.plan
        when {
            allocation == null ->
                QuietNote("Add a target time to the race to see it divided over runs and stations.")
            plan == null -> QuietNote(allocation.why.orEmpty())
            else -> {
                Text(plan.basis.label, fontWeight = FontWeight.SemiBold)
                Fact(
                    "Eight runs",
                    HyroxResults.clock(plan.total(HyroxTimePlan.Kind.RUN)),
                    "${HyroxResults.clock(plan.runPace)} for each km",
                )
                Fact("Stations", HyroxResults.clock(plan.total(HyroxTimePlan.Kind.STATION)))
                Fact("Between them", HyroxResults.clock(plan.total(HyroxTimePlan.Kind.TRANSITION)))
                WhyDetails("Every part") {
                    plan.parts.forEach {
                        Fact(
                            it.label,
                            HyroxResults.clock(it.seconds),
                            "Room: ${HyroxResults.clock(it.low)} to ${HyroxResults.clock(it.high)}" +
                                (it.recorded?.let { own ->
                                    " · your best ${HyroxResults.clock(own)}"
                                } ?: ""),
                        )
                    }
                }
                plan.notes.forEach { QuietNote(it) }
            }
        }
    }
    ExpressiveSection("Pacing by effort", Glyph.RUN, ChartHue.VIOLET) {
        Tips(HyroxPacing.advice(race.hyrox!!, view.stations))
    }
}

@Composable
private fun RaceDayPage(
    state: CoachUiState,
    race: SeasonRace,
    view: HyroxView,
    today: LocalDate,
    checklist: @Composable () -> Unit,
) {
    val details = race.hyrox!!
    val days = race.date.toEpochDay() - today.toEpochDay()
    ExpressiveSection("Before the race", Glyph.CALENDAR, ChartHue.BLUE) {
        val weeks =
            state.gymProgramme?.let { (race.date.toEpochDay() - it.start().toEpochDay()) / 7 }
                ?: (days / 7)
        Points(
            HyroxTaper.advice(
                race,
                HyroxTaper.days(weeks, details.beginner, race.priority),
                view.overview.weeks.takeLast(4).sumOf { it.workouts },
                state.baseline.weeklyDistanceKm(),
                state.strengthGoals.active.isNotEmpty(),
                state.season.ahead(today).firstOrNull {
                    it.date.toEpochDay() - race.date.toEpochDay() in 1..28
                },
            )
        )
    }
    ExpressiveSection("The race, in order", Glyph.FLAG, ChartHue.VIOLET) {
        HyroxStandardsTable(details)
    }
    ExpressiveSection("Remember", Glyph.RUN, ChartHue.TEAL) {
        Tips(HyroxPacing.advice(details, view.stations).take(4))
        view.allocation?.plan?.let {
            QuietNote("Your target asks for about ${HyroxResults.clock(it.runPace)} for each run.")
        }
    }
    checklist()
    SemanticCard(Tile.Insight) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("On the course", style = MaterialTheme.typography.titleMedium)
            Text(
                "Plan to race without your phone. What you may carry, wear or listen to is decided by the rulebook and your event, so check both. Learn the order before you start; the event times you."
            )
            Text("Afterwards, come back here to add your result.")
        }
    }
}

@Composable
private fun PracticePage(
    state: CoachUiState,
    race: SeasonRace,
    view: HyroxView,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    actions: HyroxActions,
) {
    HyroxPracticeForm(state, race, today, actions)
    Simulations(view.overview.simulations.take(5), dateLabel)
    ExpressiveSection("What practice teaches", Glyph.LIST, ChartHue.TEAL) {
        Tips(HyroxRehearsal.tips)
    }
}

@Composable
private fun ResultPage(
    state: CoachUiState,
    race: SeasonRace,
    view: HyroxView,
    dateLabel: (LocalDate) -> String,
    actions: HyroxActions,
) {
    var editing by rememberSaveable(race.id) { mutableStateOf(false) }
    val analysis = view.analysis
    if (editing || analysis == null) {
        HyroxResultForm(race, state.busy, actions, { editing = false }.takeIf { analysis != null })
    } else {
        val result = race.hyrox!!.result!!
        ExpressiveSection("Your result", Glyph.FLAG, ChartHue.VIOLET) {
            Text(
                result.finishSeconds?.let(HyroxResults::clock)
                    ?: if (result.finished) "No finishing time" else "Did not finish",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            QuietNote(
                "${race.hyrox!!.division.label} · ${race.hyrox!!.standard.season} rules, kept as they were."
            )
            Points(analysis.findings)
            if (result.notes.isNotEmpty()) Text("Your notes: ${result.notes}")
            TextButton({ editing = true }, Modifier.heightIn(min = 48.dp)) {
                Text("Correct this result")
            }
        }
        ExpressiveSection("Where the time went", Glyph.VOLUME, ChartHue.BLUE) {
            val unknown = "Not known"
            Fact("Eight runs", analysis.running?.let(HyroxResults::clock) ?: unknown)
            Fact("Stations", analysis.stations?.let(HyroxResults::clock) ?: unknown)
            Fact("Between them", analysis.transitions?.let(HyroxResults::clock) ?: unknown)
            WhyDetails("Every part") {
                analysis.rows.forEach { row ->
                    Fact(
                        row.label,
                        row.seconds?.let(HyroxResults::clock) ?: unknown,
                        listOfNotNull(
                                row.planned?.let { "plan ${HyroxResults.clock(it)}" },
                                row.previous?.let { "race before ${HyroxResults.clock(it)}" },
                            )
                            .takeIf { it.isNotEmpty() }
                            ?.joinToString(" · ")
                            ?.replaceFirstChar { it.uppercase() },
                    )
                }
                analysis.plan?.let {
                    QuietNote("The plan is your target, divided. ${it.basis.label}.")
                }
            }
        }
        analysis.simulation?.let {
            ExpressiveSection("Your last simulation", Glyph.TREND, ChartHue.TEAL) {
                Fact(
                    dateLabel(it.date),
                    it.time.total?.let { s -> HyroxResults.clock(s.roundToLong()) } ?: "No time",
                    it.outcome.label,
                )
                QuietNote(
                    if (it.outcome == HyroxSimulations.Outcome.STANDARD)
                        "The same work as the race, but in training conditions. Compare with care."
                    else "It was not the same work as the race, so the times cannot be compared."
                )
            }
        }
    }
    view.recovery?.let { guide ->
        ExpressiveSection("After the race: ${guide.stage.label}", Glyph.BODY, ChartHue.TEAL) {
            Points(guide.steps)
        }
    }
}
