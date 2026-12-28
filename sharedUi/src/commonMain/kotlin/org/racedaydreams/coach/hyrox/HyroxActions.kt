package org.racedaydreams.coach.hyrox

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.RaceEffort
import org.racedaydreams.domain.race.RaceState
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.GymNowWorkouts
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate

/** What the HYROX screen can do outside itself. Each host gives what it supports. */
class HyroxActions(
    /** Opens a workout in the builder, or says why not. Nothing starts and nothing is saved. */
    val review: ((GymWorkoutDefinition, refused: (String) -> Unit) -> Unit)? = null,
    val save: ((SeasonRace, onSaved: () -> Unit, onFailure: (String) -> Unit) -> Unit)? = null,
    val openExercise: ((String) -> Unit)? = null,
)

/** The HYROX race someone is preparing for, or raced in the last six weeks. */
internal fun CoachUiState.currentHyrox(today: LocalDate): SeasonRace? {
    val all = season.races.filter { it.isHyrox }
    return all.firstOrNull { it.isAhead(today) }
        ?: all.lastOrNull {
            (it.isUnresolved(today) || it.state == RaceState.COMPLETED) &&
                today.toEpochDay() - it.date.toEpochDay() in 0..42
        }
}

/** The way in from Strength and Progress. People without a HYROX race never see it. */
@Composable
internal fun HyroxCard(state: CoachUiState, today: LocalDate, open: (String) -> Unit) {
    val race = remember(state.races, today) { state.currentHyrox(today) } ?: return
    val days = race.date.toEpochDay() - today.toEpochDay()
    ActionGroup("HYROX", glyph = Glyph.FLAG, hue = ChartHue.VIOLET) {
        ActionRow(
            race.title,
            when {
                days >= 0 -> "${daysAway(days)} · stations, pacing and practice"
                race.hyrox?.result == null -> "Add your result"
                else -> "Your result and recovery"
            },
            tag = "hyrox-card",
        ) {
            open(race.id)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HyroxPracticeForm(
    state: CoachUiState,
    race: SeasonRace,
    today: LocalDate,
    actions: HyroxActions,
) {
    val review = actions.review ?: return
    val details = race.hyrox!!
    val situation =
        remember(state.strengthSessions, state.races, state.checkIns, race, today) {
            HyroxSimulations.Situation(
                today,
                race,
                state.strengthSessions,
                state.season.races
                    .filter {
                        it.id != race.id && (it.isAhead(today) || it.state == RaceState.COMPLETED)
                    }
                    .map { it.title to it.date },
                state.isTired(today),
                HyroxRecovery.after(state.season, today, false)?.stage == HyroxRecovery.Stage.EASY,
            )
        }
    val fits = remember(situation) { HyroxSimulations.fits(situation) }
    var type by rememberSaveable(race.id) { mutableStateOf(fits.first { it.suggested }.type) }
    var stations by
        rememberSaveable(race.id) { mutableStateOf(HyroxStation.entries.take(4).map { it.name }) }
    var run by rememberSaveable(race.id) { mutableIntStateOf(1000) }
    var share by rememberSaveable(race.id) { mutableIntStateOf(50) }
    var error by remember { mutableStateOf<String?>(null) }
    val fit = fits.first { it.type == type }
    ExpressiveSection(
        "Practise for the race",
        Glyph.PLAY,
        ChartHue.PLUM,
        caption = "You review the workout before anything starts",
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            fits.forEach {
                CoachFilterChip(
                    type == it.type,
                    {
                        type = it.type
                        error = null
                    },
                    { Text(it.type.label + if (it.suggested) " · suggested" else "") },
                )
            }
        }
        Text(type.explanation)
        if (type == HyroxSimulations.Type.PART) {
            Text("Stations, up to four", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HyroxStation.entries.forEach { station ->
                    val on = station.name in stations
                    CoachFilterChip(
                        on,
                        { stations = if (on) stations - station.name else stations + station.name },
                        { Text(station.label) },
                        enabled = on || stations.size < 4,
                    )
                }
            }
        }
        if (type == HyroxSimulations.Type.PART || type == HyroxSimulations.Type.REDUCED) {
            Text("Each run", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(400, 600, 800, 1000).forEach {
                    CoachFilterChip(run == it, { run = it }, { Text("$it m") })
                }
            }
            Text("Station work", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(25 to "A quarter", 50 to "Half", 75 to "Three quarters", 100 to "All")
                    .forEach { (value, label) ->
                        CoachFilterChip(share == value, { share = value }, { Text(label) })
                    }
            }
        }
        if (fit.cautions.isNotEmpty())
            SemanticCard(Tile.Warning) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Think about this first", fontWeight = FontWeight.SemiBold)
                    Points(fit.cautions)
                    Text("You decide.")
                }
            }
        FormMessage(error)
        Button(
            onClick = {
                error = null
                try {
                    val chosen =
                        HyroxStation.entries.filter {
                            type == HyroxSimulations.Type.REDUCED || it.name in stations
                        }
                    review(
                        HyroxSimulations.build(
                                type,
                                if (
                                    type == HyroxSimulations.Type.PART ||
                                        type == HyroxSimulations.Type.REDUCED
                                )
                                    HyroxSimulations.Setup(chosen, run, share / 100.0)
                                else null,
                                details.sessionMinutes,
                                situation,
                                state.gymProgramme?.settings()?.equipment()
                                    ?: GymNowWorkouts.capabilities(setOf("full gym")),
                                state.exerciseExclusions.map { it.exerciseId() }.toSet(),
                                "hyrox-practice",
                                Instants.ofEpochSecond(today.toEpochDay() * 86_400),
                            )
                            .definition
                    ) {
                        error = it
                    }
                } catch (invalid: IllegalArgumentException) {
                    error = invalid.message ?: "Check your choices."
                }
            },
            modifier =
                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hyrox-review-practice"),
        ) {
            Text("Review this workout")
        }
    }
}

private val EntrySaver: Saver<HyroxResults.Entry, Any> =
    listSaver(
        {
            listOf(it.finish, it.roxzone, it.penalty, it.finished.toString(), it.notes) +
                it.runs +
                it.stations
        },
        {
            HyroxResults.Entry(
                it[0],
                it.subList(5, 13).toList(),
                it.subList(13, 21).toList(),
                it[1],
                it[2],
                it[3].toBoolean(),
                it[4],
            )
        },
    )

/** Typed in by the athlete, once or to correct it. A part left empty stays unknown. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HyroxResultForm(
    race: SeasonRace,
    busy: Boolean,
    actions: HyroxActions,
    close: (() -> Unit)?,
) {
    val save = actions.save
    val details = race.hyrox!!
    if (save == null) {
        QuietNote("Add the result from Your races.")
        return
    }
    var entry by
        rememberSaveable(race.id, stateSaver = EntrySaver) {
            mutableStateOf(HyroxResults.Entry.of(details.result))
        }
    var effort by rememberSaveable(race.id) { mutableStateOf(race.effort) }
    val form = rememberFormState()
    ExpressiveSection(
        if (details.result == null) "Add your result" else "Correct your result",
        Glyph.FLAG,
        ChartHue.VIOLET,
        caption = "${details.division.label} · ${details.standard.season} rules",
    ) {
        QuietNote(
            "Copy it from the official results. Leave out what you do not know; the app never fills it in."
        )
        CheckRow("I finished the race", entry.finished) { entry = entry.copy(finished = it) }
        if (entry.finished)
            CoachTextInput(
                "Finishing time, such as 1:25:07",
                entry.finish,
                { entry = entry.copy(finish = it) },
            )
        Text("How hard was it?", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RaceEffort.entries.forEach {
                CoachFilterChip(effort == it, { effort = it }, { Text(it.label) })
            }
        }
        ExpandableSection("Splits", "Optional, minutes and seconds", "hyrox-splits") {
            HyroxStation.entries.forEach { station ->
                val i = station.ordinal
                CoachTextInput(
                    "Run ${station.number}",
                    entry.runs[i],
                    { text ->
                        entry =
                            entry.copy(
                                runs = entry.runs.mapIndexed { n, v -> if (n == i) text else v }
                            )
                    },
                )
                CoachTextInput(
                    station.label,
                    entry.stations[i],
                    { text ->
                        entry =
                            entry.copy(
                                stations =
                                    entry.stations.mapIndexed { n, v -> if (n == i) text else v }
                            )
                    },
                )
            }
            CoachTextInput(
                "Roxzone, all transitions together",
                entry.roxzone,
                { entry = entry.copy(roxzone = it) },
            )
            CoachTextInput("Penalties", entry.penalty, { entry = entry.copy(penalty = it) })
        }
        CoachTextInput(
            "Notes (optional)",
            entry.notes,
            { entry = entry.copy(notes = it.take(2000)) },
        )
        FormMessage(form)
        Button(
            onClick = {
                form.submit("Check the result.") {
                    save(
                        race.copy(
                            state = RaceState.COMPLETED,
                            effort = effort,
                            hyrox = details.copy(result = entry.result()),
                        ),
                        { close?.invoke() },
                        { form.show(it) },
                    )
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hyrox-save-result"),
        ) {
            Text("Save result")
        }
        close?.let {
            TextButton(it, Modifier.heightIn(min = 48.dp)) { Text("Close without saving") }
        }
    }
}
