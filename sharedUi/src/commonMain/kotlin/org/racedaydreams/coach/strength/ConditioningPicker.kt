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
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.ExpandableSection
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningCoach
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.SessionPlan
import org.racedaydreams.domain.strength.WorkoutBlock

/** One question answered by a row of chips. */
@Composable
internal fun <T> ChoiceChips(
    choices: List<Pair<T, String>>,
    selected: T,
    enabled: Boolean,
    choose: (T) -> Unit,
) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        for ((value, label) in choices) CoachFilterChip(
            selected = value == selected,
            onClick = { choose(value) },
            enabled = enabled,
            label = { Text(label) },
        )
    }

/** 0.34: what the conditioning is for and who it is for; the shape is optional. */
@Composable
internal fun ConditioningChoices(
    objective: String,
    experience: String,
    style: String,
    blocks: Int,
    finisher: Boolean,
    enabled: Boolean,
    onObjective: (String) -> Unit,
    onExperience: (String) -> Unit,
    onStyle: (String) -> Unit,
    onBlocks: (Int) -> Unit,
    onFinisher: (Boolean) -> Unit,
    pattern: String,
    onPattern: (String) -> Unit,
    changed: () -> Unit,
) {
    Text("Goal", style = MaterialTheme.typography.titleMedium)
    ChoiceChips(
        ConditioningCoach.Objective.entries.map { it.name to it.label },
        objective,
        enabled,
    ) {
        onObjective(it)
        changed()
    }
    Text("Experience", style = MaterialTheme.typography.titleMedium)
    ChoiceChips(
        GymProgramme.Experience.entries.map { it.name to gymEnumLabel(it.name) },
        experience,
        enabled,
    ) {
        onExperience(it)
        changed()
    }
    ExpandableSection(
        title = "Blocks and finisher",
        summary = "Optional · Chosen for you unless you change them",
        tag = "gym-now-conditioning-blocks",
    ) {
        Text("Timed blocks", style = MaterialTheme.typography.titleMedium)
        ChoiceChips(
            listOf("" to "No fixed lengths") +
                SessionPlan.Preset.entries
                    .filter { it.minutes.isNotEmpty() }
                    .map { it.name to it.label },
            pattern,
            enabled,
        ) {
            onPattern(it)
            changed()
        }
        if (pattern.isNotEmpty())
            Text(
                "Repeat the exercises of each block at a pace you can keep until its time is up. Rest when you need to; there is no number of rounds to reach. " +
                    "At your level the blocks add up to at most ${ConditioningCoach.clockLimit(GymProgramme.Experience.valueOf(experience)) / 60} minutes, so a longer workout is not filled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        else {
            Text("Block type", style = MaterialTheme.typography.titleMedium)
            ChoiceChips(
                ConditioningCoach.Style.entries.map { it.name to it.label },
                style,
                enabled,
            ) {
                onStyle(it)
                changed()
            }
            ConditioningCoach.Style.valueOf(style).explanation()?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("Number of blocks", style = MaterialTheme.typography.titleMedium)
            ChoiceChips(
                listOf(0 to "Recommended") +
                    (1..ConditioningCoach.MAX_BLOCKS).map { it to it.toString() },
                blocks,
                enabled,
            ) {
                onBlocks(it)
                changed()
            }
        }
        Text("Finisher", style = MaterialTheme.typography.titleMedium)
        ChoiceChips(listOf(false to "None", true to "Add a short finisher"), finisher, enabled) {
            onFinisher(it)
            changed()
        }
    }
}

private fun ConditioningCoach.Style.explanation(): String? =
    when (this) {
        ConditioningCoach.Style.RECOMMENDED -> null
        ConditioningCoach.Style.CIRCUIT -> WorkoutBlock.Kind.ROUNDS
        ConditioningCoach.Style.TIMED -> WorkoutBlock.Kind.TIMED
        ConditioningCoach.Style.AMRAP -> WorkoutBlock.Kind.AMRAP
        ConditioningCoach.Style.EMOM -> WorkoutBlock.Kind.EMOM
        ConditioningCoach.Style.INTERVALS -> WorkoutBlock.Kind.INTERVALS
        ConditioningCoach.Style.FOR_TIME ->
            return "Finish the rounds at a steady, controlled effort. There is a time to stop at."
        ConditioningCoach.Style.EMOM_TOGETHER ->
            return "Two short exercises at the start of every minute. What is left of it is your rest."
        ConditioningCoach.Style.LADDER ->
            return "Rounds in which the main exercise has fewer repetitions each time."
        ConditioningCoach.Style.PYRAMID ->
            return "Rounds in which the repetitions of the main exercise go down and up again."
    }?.let(WorkoutBlockText::explanation)

/** The block's name and how it is done, above its first exercise. */
@Composable
internal fun GeneratedBlockHeading(block: WorkoutBlock) =
    Column(Modifier.fillMaxWidth().padding(top = CoachSpace.Related)) {
        Text(
            block.title + if (block.optional) " · optional" else "",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            WorkoutBlockText.summary(block),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/** 0.34: an athlete can make one workout a week of a preview conditioning. Nothing is assumed. */
/** 0.35: station and mixed days for the HYROX race ahead, inside the ordinary programme. */
@Composable
internal fun ProgrammeHyrox(
    race: org.racedaydreams.domain.race.SeasonRace,
    reasons: List<String>,
    planned: Boolean,
    enabled: Boolean,
    add: () -> Unit,
) {
    Text(
        if (planned) "Training for ${race.title}" else "Train for ${race.title}",
        style = MaterialTheme.typography.titleMedium,
    )
    reasons.forEach { Text("• $it") }
    Text(
        if (planned)
            "Update the station workouts from your latest results and race details. Workouts you changed, finished workouts and all other days stay as they are."
        else
            "Some gym days become station practice, or runs and stations together, building towards your race. Goal lifts and the day before a hard run are left alone, and at least one strength day stays."
    )
    OutlinedButton(
        onClick = add,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("programme-hyrox-add"),
    ) {
        Text(if (planned) "Update HYROX workouts" else "Add HYROX workouts")
    }
}

@Composable
internal fun ProgrammeConditioning(enabled: Boolean, add: (ConditioningCoach.Objective) -> Unit) {
    var objective by rememberSaveable { mutableStateOf(ConditioningCoach.Objective.GENERAL.name) }
    ExpandableSection(
        title = "Add conditioning",
        summary = "Optional · Make one workout a week conditioning",
        tag = "programme-conditioning",
    ) {
        Text(
            "One strength workout a week becomes a circuit or intervals. Goal lifts, race weeks, recovery weeks and the day before a hard run are left alone. You can still change or remove anything before you activate."
        )
        ChoiceChips(
            ConditioningCoach.Objective.entries
                .filter {
                    it != ConditioningCoach.Objective.EASY &&
                        it != ConditioningCoach.Objective.STRENGTH_AND_FITNESS
                }
                .map { it.name to it.label },
            objective,
            enabled,
        ) {
            objective = it
        }
        OutlinedButton(
            onClick = { add(ConditioningCoach.Objective.valueOf(objective)) },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag("programme-conditioning-add"),
        ) {
            Text("Make one workout a week conditioning")
        }
    }
}
