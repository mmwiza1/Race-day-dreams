@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * The actual programme configuration form; platform calendar/formatters are supplied explicitly.
 */
@Composable
fun ColumnScope.SharedGenerationConfiguration(
    templateId: String?,
    enabled: Boolean,
    initial: StrengthProgramme?,
    externalError: String?,
    today: () -> LocalDate,
    weekday: (Int) -> DayOfWeek,
    weekdayLabel: (DayOfWeek) -> String,
    formatLabel: (String) -> String,
    /** UX26-004: strength days chosen during setup; empty when none were. */
    chosenDays: Set<DayOfWeek> = emptySet(),
    /** 0.36: a goal exercise the last preview could not train; its equipment is offered here. */
    reconsider: MissingGoal? = null,
    /** 0.36 (UX-11): the current programme's choices, or what recent workouts show. */
    suggested: SuggestedSetup = SuggestedSetup(),
    /** 0.41: where the athlete trains; null leaves the choice out. */
    places: TrainingPlaces? = null,
    generate: (String, LocalDate, Int, StrengthProgramme.Settings, Boolean) -> Unit,
) {
    val template =
        remember(templateId) { templateId?.let { StrengthProgrammeTemplates.require(it) } }
    var name by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(initial?.name() ?: template?.name() ?: "My strength programme")
        }
    var date by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf((initial?.start() ?: today()).isoDateText())
        }
    var weeks by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf((initial?.blocks()?.sumOf { it.weeks() } ?: 12).toString())
        }
    var goal by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                (initial?.settings()?.goal()
                        ?: template?.defaultGoal()
                        ?: GymProgramme.Goal.GENERAL)
                    .name
            )
        }
    var experience by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                (initial?.settings()?.experience()
                        ?: suggested.experience
                        ?: GymProgramme.Experience.BEGINNER)
                    .name
            )
        }
    var priority by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf((initial?.settings()?.priority() ?: GymProgramme.Priority.BALANCED).name)
        }
    var frequency by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                initial?.settings()?.frequency()
                    ?: template?.frequency()
                    ?: chosenDays.size.takeIf { it in 1..6 }
                    ?: 3
            )
        }
    var minutes by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                (initial?.settings()?.sessionMinutes()
                        ?: suggested.minutes
                        ?: template?.suggestedMinutes()
                        ?: 45)
                    .toString()
            )
        }
    var days by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                (initial?.settings()?.days()
                        // A template that needs more days than were chosen keeps every day open.
                        ?: chosenDays.takeIf {
                            it.isNotEmpty() && it.size >= (template?.frequency() ?: 1)
                        }
                        ?: DayOfWeek.values().toSet())
                    .map { it.getValue() }
            )
        }
    var dayMinutes by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(DayMinutes.of(initial?.settings()?.week()))
        }
    var formats by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(FormatChoices.of(initial?.settings()?.week()))
        }
    var muscles by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(MuscleChoices.of(initial?.settings()?.week()))
        }
    var equipment by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                (initial?.settings()?.equipment() ?: suggested.equipment).map { it.name }
            )
        }
    /** Day and place, as "MONDAY=id". */
    var at by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                initial?.settings()?.week()?.days.orEmpty().mapNotNull { (day, own) ->
                    own.placeId?.let { "${day.name}=$it" }
                }
            )
        }
    val wanted = reconsider?.needs.orEmpty()
    var showEquipment by
        rememberSaveable(templateId, initial?.id()) { mutableStateOf(wanted.isNotEmpty()) }
    var recovery by
        rememberSaveable(templateId, initial?.id()) {
            mutableStateOf(
                initial?.blocks()?.any {
                    it.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT
                } == true
            )
        }
    val form = rememberFormState(templateId, initial?.id())
    template?.let {
        SemanticCard(Tile.Insight) {
            if (it.frequency() != frequency) {
                Text("Customised structure", style = MaterialTheme.typography.titleLarge)
                Text("A new $frequency-day split follows your goal instead of the template.")
            } else {
                Text(requireNotNull(it.name()), style = MaterialTheme.typography.titleLarge)
                Text(requireNotNull(it.emphasis()))
                Text(requireNotNull(it.tradeoff()))
            }
        }
    }
    if (initial == null)
        suggested.explanation()?.let {
            SemanticCard(Tile.Insight) { Text(it, Modifier.testTag("suggested-setup")) }
        }
    GenerationField(name, { name = it }, "Programme name", enabled)
    CoachDateField(
        "Start date",
        date,
        { date = it },
        // A regeneration keeps the original start: shown, never changed.
        enabled = enabled && (initial?.parentRevision() ?: 0) == 0,
    )
    if ((initial?.parentRevision() ?: 0) > 0)
        Text(
            "The start date stays. Only future workouts change; earlier and completed workouts stay as they are."
        )
    GenerationField(weeks, { weeks = it }, "Programme duration · weeks (1–26)", enabled, true)
    Text("Goal")
    GenerationChoices(GymProgramme.Goal.values().map { it.name }, goal, enabled, formatLabel) {
        goal = it
    }
    Text("Experience")
    GenerationChoices(
        GymProgramme.Experience.values().map { it.name },
        experience,
        enabled,
        formatLabel,
    ) {
        experience = it
    }
    Text("Priority")
    GenerationChoices(
        GymProgramme.Priority.values().map { it.name },
        priority,
        enabled,
        formatLabel,
    ) {
        priority = it
    }
    if (template == null || (initial?.parentRevision() ?: 0) > 0) {
        Text("Workouts per programme week")
        GenerationChoices(
            (1..6).map { it.toString() },
            frequency.toString(),
            enabled,
            formatLabel,
        ) {
            frequency = it.toInt()
        }
    } else Text("${template.frequency()} workouts per programme week · template structure")
    Text("Time for each workout")
    GenerationChoices(
        SessionPlan.PRESET_MINUTES.map { it.toString() },
        minutes,
        enabled,
        { "$it min" },
    ) {
        minutes = it
    }
    GenerationField(minutes, { minutes = it }, "Workout length · minutes (10–180)", enabled, true)
    Text("Available days · choose at least $frequency")
    if (initial == null && chosenDays.isNotEmpty())
        Text(
            "Starts from the strength days you chose during setup. Change them here if you like.",
            style = MaterialTheme.typography.bodySmall,
        )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        DayOfWeek.values().forEach { day ->
            CoachFilterChip(
                day.getValue() in days,
                {
                    days =
                        if (day.getValue() in days) days - day.getValue() else days + day.getValue()
                },
                enabled = enabled,
                label = { Text(weekdayLabel(day)) },
            )
        }
    }
    val training = days.sorted().map { weekday(it) }
    ExpandableSection(
        title = "Different times on different days",
        summary =
            training
                .mapNotNull { day ->
                    DayMinutes.on(dayMinutes, day)?.let { "${weekdayLabel(day)}: $it min" }
                }
                .joinToString()
                .ifEmpty { "Every day uses the length above" },
        tag = "programme-day-minutes",
    ) {
        training.forEach { day ->
            Text(weekdayLabel(day), style = MaterialTheme.typography.titleSmall)
            MinutesChoice(
                DayMinutes.on(dayMinutes, day),
                enabled,
                "Length above",
                TrainingWeek.MINUTES,
            ) {
                dayMinutes = DayMinutes.with(dayMinutes, day, it)
            }
        }
    }
    FormatSection(formats, training, weekdayLabel, enabled) {
        formats = it
    }
    MuscleSection(muscles, training, weekdayLabel, enabled) {
        muscles = it
    }
    if (wanted.isNotEmpty() && wanted.any { it.name !in equipment })
        SemanticCard(Tile.Insight) {
            Text(
                "${reconsider!!.name} needs ${wanted.joinToString(" and ") { MissingGoal.label(it) }}. Add this only if you can use it."
            )
            OutlinedButton(
                onClick = { equipment = (equipment + wanted.map { it.name }).distinct() },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
            ) {
                Text("I have this equipment")
            }
        }
    TextButton(onClick = { showEquipment = !showEquipment }, enabled = enabled) {
        Text(
            if (equipment.isEmpty()) "Equipment · bodyweight only"
            else "Equipment · ${equipment.size} selected"
        )
    }
    Text(
        "Choose what you can really use. Bodyweight exercises are always included, and nothing is planned that needs other equipment."
    )
    // Grouped under short headings (barbells, machines, benches and other) so the long list
    // scans quickly. Every option and its meaning are unchanged.
    if (showEquipment) {
        EquipmentGroups(equipment, enabled) { equipment = it }
    }
    places?.let { saved ->
        val known by saved.state.collectAsState()
        LaunchedEffect(saved) { saved.reload() }
        val shown = days.sorted().map { weekday(it) }
        ExpandableSection(
            title = "Different places on different days",
            summary =
                shown
                    .mapNotNull { day ->
                        val id = placeOf(at, day) ?: return@mapNotNull null
                        val name =
                            known.places.firstOrNull { it.id == id }?.name
                                ?: initial?.settings()?.week()?.days?.get(day)?.placeName
                        name?.let { "${weekdayLabel(day)}: $it" }
                    }
                    .joinToString()
                    .ifEmpty { "Every day uses the equipment above" },
            tag = "programme-places",
        ) {
            Text(
                "Exercises on a day fit the place you choose for it. Each exercise keeps its own weights and personal bests."
            )
            shown.forEach { day ->
                Text(weekdayLabel(day), style = MaterialTheme.typography.titleSmall)
                PlaceChoice(saved, placeOf(at, day), enabled, "Equipment above") { place ->
                    at =
                        at.filterNot { it.startsWith("${day.name}=") } +
                            listOfNotNull(place?.let { "${day.name}=${it.id}" })
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = recovery,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { recovery = it },
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(recovery, null, enabled = enabled)
        Text(
            "Include an easier recovery week when the programme is long enough",
            Modifier.weight(1f),
        )
    }
    Text(
        "Nothing starts yet. The plan keeps hard leg work away from your demanding runs and races, and never moves a run."
    )
    FormMessage(form.message ?: externalError)
    StrengthPrimaryButton("Show programme preview", enabled) {
        form.submit("Review these preferences.") {
            fun chosen(training: Set<DayOfWeek>): TrainingWeek? {
                val placed =
                    weekAt(
                        initial?.settings()?.week(),
                        training,
                        at,
                        places?.state?.value?.places.orEmpty(),
                    )
                val timed = DayMinutes.onto(placed, dayMinutes, training)
                val formed = FormatChoices.onto(timed, formats, training)
                return MuscleChoices.onto(formed, muscles, training)
            }
            val settings =
                StrengthProgramme.Settings(
                    GymProgramme.Goal.valueOf(goal),
                    GymProgramme.Priority.valueOf(priority),
                    GymProgramme.Experience.valueOf(experience),
                    days.map { weekday(it) }.toSet(),
                    frequency,
                    wholeIn("Workout length · minutes (10–180)", minutes, "Enter whole minutes."),
                    equipment.map { ExerciseMetadata.Equipment.valueOf(it) }.toSet(),
                    chosen(days.map { weekday(it) }.toSet()),
                )
            generate(
                name,
                dateIn("Start date", date),
                wholeIn(
                    "Programme duration · weeks (1–26)",
                    weeks,
                    "Enter a whole number of weeks.",
                ),
                settings,
                recovery,
            )
        }
    }
}

internal fun placeOf(at: List<String>, day: DayOfWeek): String? =
    at.firstOrNull { it.startsWith("${day.name}=") }?.substringAfter('=')

/**
 * The week with each day's chosen place as it is now. A place that was removed since keeps the copy
 * the programme already has; everything else about a day stays.
 */
internal fun weekAt(
    before: TrainingWeek?,
    training: Set<DayOfWeek>,
    at: List<String>,
    places: List<TrainingPlace>,
): TrainingWeek? {
    val days =
        training
            .associateWith { day ->
                val old = before?.days?.get(day) ?: TrainingDay.NONE
                val id = placeOf(at, day)
                val place = places.firstOrNull { it.id == id }
                when {
                    place != null -> old.at(place)
                    id != null && id == old.placeId -> old
                    old.placeId == null -> old
                    else -> old.copy(placeId = null, placeName = null, equipment = null)
                }
            }
            .filterValues { !it.isEmpty() }
    return (before ?: TrainingWeek.NONE).copy(days = days).takeIf { !it.isEmpty() }
}

@Composable
private fun GenerationField(
    value: String,
    change: (String) -> Unit,
    label: String,
    enabled: Boolean,
    number: Boolean = false,
    readOnly: Boolean = false,
) {
    CoachTextInput(
        label,
        value,
        change,
        keyboard = if (number) KeyboardType.Number else KeyboardType.Text,
        enabled = enabled,
        readOnly = readOnly,
    )
}

@Composable
private fun GenerationChoices(
    options: List<String>,
    selected: String,
    enabled: Boolean,
    formatLabel: (String) -> String,
    choose: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        options.forEach { value ->
            CoachFilterChip(
                value == selected,
                { choose(value) },
                enabled = enabled,
                label = { Text(formatLabel(value)) },
            )
        }
    }
}
