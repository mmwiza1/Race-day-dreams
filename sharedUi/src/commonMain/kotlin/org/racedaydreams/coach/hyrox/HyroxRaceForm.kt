package org.racedaydreams.coach.hyrox

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.coach.WeekAtAGlance
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.storage.HyroxRaceJson

/** Keeps unsaved answers when the screen is recreated, in the same strict format as storage. */
internal val HyroxRaceSaver =
    Saver<HyroxRace, String>({ HyroxRaceJson.encode(it) }, { HyroxRaceJson.decode(it) })

/** What the app knows about [details] for a race on [date]; nothing is saved by asking. */
internal fun CoachUiState.hyroxFeasibility(
    id: String?,
    details: HyroxRace,
    date: LocalDate,
    targetSeconds: Long?,
    today: LocalDate,
): HyroxFeasibility.Assessment =
    HyroxFeasibility.assess(
        details,
        HyroxAssessment.of(details, strengthSessions, today),
        HyroxFeasibility.Inputs(
            today,
            date,
            targetSeconds,
            baseline.weeklyDistanceKm(),
            baseline.longestRunKm(),
            profile?.preferences()?.runsPerWeek(),
            strengthGoals.active.map { it.exerciseName() },
            season
                .ahead(today)
                .filter { it.id != id }
                .map { it.title to it.date.toEpochDay() - date.toEpochDay() },
            HyroxTimePlan.outlook(
                    HyroxTimePlan.Inputs(today, details, strengthSessions, season.races)
                )
                .estimate
                ?.let { it.low..it.high },
        ),
    )

private fun org.racedaydreams.domain.strength.StrengthGoal.exerciseName(): String =
    exerciseId?.let {
        org.racedaydreams.domain.strength.ExerciseCatalog.definition(it)?.exercise()?.name()
    } ?: kind.label

/** The work of one station as the rulebook gives it. */
internal fun HyroxPrescription.summary(): String =
    listOfNotNull(
            metres?.let { "$it m" } ?: "$repetitions reps",
            loadLabel,
            targetMetres?.let { "to ${if (it == 3.0) "3.00" else "2.70"} m" }
                ?: "each to your own target (3.00 m men, 2.70 m women)"
                    .takeIf { station == HyroxStation.WALL_BALL },
        )
        .joinToString(" · ")

/** Verified race work, kept apart from anything the athlete trains with. */
@Composable
internal fun HyroxStandardsTable(details: HyroxRace) {
    val standard = details.standard
    Column(Modifier.testTag("hyrox-standards"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        QuietNote("Eight 1 km runs, one before each station.")
        standard.prescriptions(details.division).forEach { row ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${row.station.number}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f)) {
                    Text(row.station.label, fontWeight = FontWeight.SemiBold)
                    Text(row.summary(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        QuietNote(
            "From the official ${standard.season} rulebook, checked in ${WeekAtAGlance.monthAndYear(standard.verifiedOn)}. These are race amounts, not where training starts. Rules can change: check your event's own information."
        )
    }
}

@Composable
internal fun HyroxFeasibilityCard(assessment: HyroxFeasibility.Assessment) =
    SemanticCard(
        if (assessment.state == HyroxFeasibility.State.LIMITED) Tile.Warning else Tile.Insight
    ) {
        Column(
            Modifier.testTag("hyrox-feasibility"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                assessment.state.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(assessment.summary)
            assessment.suggestions.forEach { Text("• $it") }
            WhyDetails("What this is based on") {
                assessment.findings.forEach { Text("${it.topic.label}: ${it.text}") }
                Text("This is not a prediction. It cannot promise a finish or a time.")
            }
        }
    }

/** The HYROX part of the race form: everything has a safe start and can be changed later. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HyroxDetailsForm(value: HyroxRace, chosen: Boolean, change: (HyroxRace) -> Unit) {
    @Composable
    fun chips(content: @Composable FlowRowScope.() -> Unit) =
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    SectionLabel("Your category", Glyph.FLAG, ChartHue.VIOLET)
    Panel {
        chips {
            HyroxFormat.entries.forEach { format ->
                CoachFilterChip(
                    value.division.format == format,
                    {
                        if (value.division.format != format)
                            change(
                                value.copy(
                                    division = HyroxDivision.entries.first { it.format == format }
                                )
                            )
                    },
                    { Text(format.label) },
                )
            }
        }
        chips {
            HyroxDivision.entries
                .filter { it.format == value.division.format }
                .forEach { division ->
                    CoachFilterChip(
                        chosen && value.division == division,
                        { change(value.copy(division = division)) },
                        { Text(division.label.removePrefix("Doubles ")) },
                    )
                }
        }
        if (value.division.format == HyroxFormat.DOUBLES)
            QuietNote(
                "You both run all 8 km and share the station work as you like. The programme prepares you, and assumes nothing about your partner."
            )
        if (!chosen) QuietNote("Choose the category you have entered or plan to enter.")
        else
            ExpandableSection("Race distances and weights", value.division.label, "hyrox-work") {
                HyroxStandardsTable(value)
            }
        QuietNote("Relay and adaptive races need different coaching and are not supported yet.")
    }
    SectionLabel("Your training", Glyph.CALENDAR, ChartHue.BLUE)
    Panel {
        Text("Experience", style = MaterialTheme.typography.titleMedium)
        chips {
            HyroxExperience.entries.forEach {
                CoachFilterChip(
                    value.experience == it,
                    {
                        change(
                            value.copy(
                                experience = it,
                                fullSimulation = value.fullSimulation && it != HyroxExperience.FIRST,
                            )
                        )
                    },
                    { Text(it.label) },
                )
            }
        }
        QuietNote(value.experience.explanation)
        Text("Gym days a week", style = MaterialTheme.typography.titleMedium)
        chips {
            (1..6).forEach { days ->
                CoachFilterChip(
                    value.gymDays == days,
                    { change(value.copy(gymDays = days)) },
                    { Text("$days") },
                )
            }
        }
        QuietNote("Runs use the running days you already chose.")
        Text("Minutes for a gym session", style = MaterialTheme.typography.titleMedium)
        chips {
            (listOf(20, 30, 45, 60, 75, 90) + value.sessionMinutes).distinct().sorted().forEach {
                CoachFilterChip(
                    value.sessionMinutes == it,
                    { change(value.copy(sessionMinutes = it)) },
                    { Text("$it min") },
                )
            }
        }
        if (value.experience != HyroxExperience.FIRST)
            CheckRow("Plan one full race simulation", value.fullSimulation) {
                change(value.copy(fullSimulation = it))
            }
    }
    SectionLabel(
        "Equipment you can use",
        Glyph.DUMBBELL,
        ChartHue.TEAL,
        "Untick what your gym does not have",
    )
    Panel {
        HyroxStation.entries.forEach { station ->
            CheckRow(
                if (station == HyroxStation.BURPEE_BROAD_JUMP) "Space for burpee broad jumps"
                else station.label,
                station in value.equipment,
            ) {
                change(
                    value.copy(
                        equipment = if (it) value.equipment + station else value.equipment - station
                    )
                )
            }
        }
    }
    ExpandableSection(
        "What can you already do?",
        "Optional. Recorded training always counts first.",
        "hyrox-confidence",
    ) {
        HyroxStation.entries.forEach { station ->
            Text(station.label, style = MaterialTheme.typography.titleSmall)
            chips {
                StationConfidence.entries.forEach { level ->
                    CoachFilterChip(
                        value.confidence[station] == level,
                        {
                            change(
                                value.copy(
                                    confidence =
                                        if (value.confidence[station] == level)
                                            value.confidence - station
                                        else value.confidence + (station to level)
                                )
                            )
                        },
                        { Text(level.label) },
                    )
                }
            }
        }
    }
    Panel {
        CoachTextInput(
            "Anything to remember? (optional)",
            value.constraints,
            { change(value.copy(constraints = it.take(1000))) },
        )
        QuietNote(
            "A note to yourself, such as travel or an old injury. The app does not act on it."
        )
        QuietNote("Race Day Dreams is independent and not connected with HYROX.")
    }
}

/** Shown on the race card, under the goal. */
internal fun SeasonRace.hyroxLine(): String? =
    hyrox?.let { "${it.division.label} · ${it.standard.season} rules" }
