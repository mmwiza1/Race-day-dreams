@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.time.DayOfWeek

/** 0.41: muscles to favour (+) and to spare (-), as plain text a form can keep. */
internal object MuscleChoices {
    const val EVERY_DAY = "ALL"
    /** Muscles with exercises of their own; the neck has none, so it is not offered. */
    val offered = BodyArea.entries - BodyArea.NECK

    fun of(week: TrainingWeek?): List<String> =
        week
            ?.let {
                keys(EVERY_DAY, it.favour, it.spare) +
                    it.days.flatMap { (day, own) -> keys(day.name, own.favour, own.spare) }
            }
            .orEmpty()

    private fun keys(day: String, favour: Set<BodyArea>, spare: Set<BodyArea>) =
        favour.map { "$day+${it.name}" } + spare.map { "$day-${it.name}" }

    fun areas(from: List<String>, day: String, sign: Char): Set<BodyArea> =
        from
            .filter { it.startsWith("$day$sign") }
            .map { BodyArea.valueOf(it.substringAfter(sign)) }
            .toSet()

    /** Adds or removes one muscle; it can never be favoured and spared on the same day. */
    fun toggle(from: List<String>, day: String, sign: Char, area: BodyArea): List<String> {
        val key = "$day$sign${area.name}"
        if (key in from) return from - key
        // A ready choice such as "Push" gives way to the muscles picked by hand.
        val ready = MuscleWishes.preset(areas(from, day, '+')) != null
        val kept = if (sign == '+' && ready) from.filterNot { it.startsWith("$day+") } else from
        return kept - "$day${if (sign == '+') '-' else '+'}${area.name}" + key
    }

    fun choose(from: List<String>, day: String, preset: MuscleWishes.Preset?): List<String> =
        from.filterNot { it.startsWith("$day+") || preset != null && it.startsWith("$day-") } +
            preset?.areas.orEmpty().map { "$day+${it.name}" }

    /** [week] with these wishes; days that are no longer trained lose theirs. */
    fun onto(week: TrainingWeek?, from: List<String>, training: Set<DayOfWeek>): TrainingWeek? {
        val base = week ?: TrainingWeek.NONE
        val days =
            (training + base.days.keys)
                .associateWith { day ->
                    (base.days[day] ?: TrainingDay.NONE).copy(
                        favour = if (day in training) areas(from, day.name, '+') else emptySet(),
                        spare = if (day in training) areas(from, day.name, '-') else emptySet(),
                    )
                }
                .filterValues { !it.isEmpty() }
        return base
            .copy(
                days = days,
                favour = areas(from, EVERY_DAY, '+'),
                spare = areas(from, EVERY_DAY, '-'),
            )
            .takeIf { !it.isEmpty() }
    }

    fun summary(from: List<String>, day: String): String? =
        listOfNotNull(
                areas(from, day, '+').takeIf { it.isNotEmpty() }?.let(MuscleWishes::title),
                areas(from, day, '-')
                    .takeIf { it.isNotEmpty() }
                    ?.let { "spare ${MuscleWishes.words(it)}" },
            )
            .joinToString(", ")
            .ifEmpty { null }
}

@Composable
internal fun MuscleChips(chosen: Set<BodyArea>, enabled: Boolean, onToggle: (BodyArea) -> Unit) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        MuscleChoices.offered.forEach { area ->
            CoachFilterChip(
                area in chosen,
                { onToggle(area) },
                enabled = enabled,
                label = { Text(area.label()) },
            )
        }
    }

/** The part of the programme form about muscles: for every day, and day by day when wanted. */
@Composable
internal fun MuscleSection(
    wishes: List<String>,
    days: List<DayOfWeek>,
    dayLabel: (DayOfWeek) -> String,
    enabled: Boolean,
    onChange: (List<String>) -> Unit,
) {
    val every = MuscleChoices.EVERY_DAY
    ExpandableSection(
        title = "Muscles to train more, or to spare",
        summary =
            (listOfNotNull(MuscleChoices.summary(wishes, every)) +
                    days.mapNotNull { day ->
                        MuscleChoices.summary(wishes, day.name)?.let { "${dayLabel(day)}: $it" }
                    })
                .joinToString(" · ")
                .ifEmpty { "The coach balances the whole body" },
        tag = "programme-muscles",
    ) {
        Text("Train these more", style = MaterialTheme.typography.titleSmall)
        MuscleChips(MuscleChoices.areas(wishes, every, '+'), enabled) {
            onChange(MuscleChoices.toggle(wishes, every, '+', it))
        }
        Text("Spare these for now", style = MaterialTheme.typography.titleSmall)
        MuscleChips(MuscleChoices.areas(wishes, every, '-'), enabled) {
            onChange(MuscleChoices.toggle(wishes, every, '-', it))
        }
        Text(
            "Spared muscles get no exercise of their own. Others can still use them a little.",
            style = MaterialTheme.typography.bodySmall,
        )
        days.forEach { day ->
            Text(dayLabel(day), style = MaterialTheme.typography.titleSmall)
            DayMuscles(wishes, day.name, enabled, onChange)
        }
    }
}

@Composable
private fun DayMuscles(
    wishes: List<String>,
    day: String,
    enabled: Boolean,
    onChange: (List<String>) -> Unit,
) {
    val favour = MuscleChoices.areas(wishes, day, '+')
    val spare = MuscleChoices.areas(wishes, day, '-')
    val preset = MuscleWishes.preset(favour)
    var picking by
        rememberSaveable(day) {
            mutableStateOf(favour.isNotEmpty() && preset == null || spare.isNotEmpty())
        }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        CoachFilterChip(
            favour.isEmpty() && !picking,
            {
                picking = false
                onChange(wishes.filterNot { it.startsWith("$day+") || it.startsWith("$day-") })
            },
            enabled = enabled,
            label = { Text("Coach decides") },
        )
        MuscleWishes.Preset.entries.forEach { choice ->
            CoachFilterChip(
                preset == choice,
                {
                    picking = false
                    onChange(MuscleChoices.choose(wishes, day, choice))
                },
                enabled = enabled,
                label = { Text(choice.label) },
            )
        }
        CoachFilterChip(
            picking,
            {
                picking = true
                if (preset != null) onChange(MuscleChoices.choose(wishes, day, null))
            },
            enabled = enabled,
            label = { Text("Choose muscles") },
        )
    }
    if (picking) {
        Text("Train on this day", style = MaterialTheme.typography.bodyMedium)
        MuscleChips(favour, enabled) { onChange(MuscleChoices.toggle(wishes, day, '+', it)) }
        Text("Spare on this day", style = MaterialTheme.typography.bodyMedium)
        MuscleChips(spare, enabled) { onChange(MuscleChoices.toggle(wishes, day, '-', it)) }
    }
}

/** Main and supporting muscles, apart: supporting work is never counted as main work. */
@Composable
internal fun MuscleCoverage(definition: GymWorkoutDefinition) {
    val (main, supporting) = MuscleWishes.coverage(definition)
    if (main.isEmpty()) return
    Text("Main muscles: ${main.joinToString { it.label().lowercase() }}")
    if (supporting.isNotEmpty())
        Text(
            "Also help: ${supporting.joinToString { it.label().lowercase() }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
}
