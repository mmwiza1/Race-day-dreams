@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.DayOfWeek

/** 0.41: ways of training as plain text a form can keep: "ALL=AMRAP" or "MONDAY=EMOM". */
internal object FormatChoices {
    private const val EVERY_DAY = "ALL"

    fun of(week: TrainingWeek?): List<String> =
        week?.formats.orEmpty().map { "$EVERY_DAY=${it.name}" } +
            week?.days.orEmpty().mapNotNull { (day, own) ->
                own.format?.let { "${day.name}=${it.name}" }
            }

    fun preferred(from: List<String>): Set<WorkoutFormat> = read(from, EVERY_DAY).toSet()

    fun on(from: List<String>, day: DayOfWeek): WorkoutFormat? = read(from, day.name).firstOrNull()

    private fun read(from: List<String>, key: String): List<WorkoutFormat> =
        from.filter { it.startsWith("$key=") }.map { WorkoutFormat.valueOf(it.substringAfter('=')) }

    fun toggle(from: List<String>, format: WorkoutFormat): List<String> {
        val key = "$EVERY_DAY=${format.name}"
        return if (key in from) from - key else from + key
    }

    fun with(from: List<String>, day: DayOfWeek, format: WorkoutFormat?): List<String> =
        from.filterNot { it.startsWith("${day.name}=") } +
            listOfNotNull(format?.let { "${day.name}=${it.name}" })

    fun onto(week: TrainingWeek?, from: List<String>, training: Set<DayOfWeek>): TrainingWeek? {
        val base = week ?: TrainingWeek.NONE
        return base
            .copy(
                days =
                    (training + base.days.keys)
                        .associateWith { day ->
                            (base.days[day] ?: TrainingDay.NONE).copy(
                                format = if (day in training) on(from, day) else null
                            )
                        }
                        .filterValues { !it.isEmpty() },
                formats = preferred(from),
            )
            .takeIf { !it.isEmpty() }
    }
}

/** The part of the programme form about how to train: in general, and day by day when wanted. */
@Composable
internal fun FormatSection(
    chosen: List<String>,
    days: List<DayOfWeek>,
    dayLabel: (DayOfWeek) -> String,
    enabled: Boolean,
    onChange: (List<String>) -> Unit,
) {
    val preferred = FormatChoices.preferred(chosen)
    ExpandableSection(
        title = "How you like to train",
        summary =
            (listOfNotNull(
                    preferred.takeIf { it.isNotEmpty() }?.joinToString { it.label }
                ) +
                    days.mapNotNull { day ->
                        FormatChoices.on(chosen, day)?.let { "${dayLabel(day)}: ${it.label}" }
                    })
                .joinToString(" · ")
                .ifEmpty { "Strength sets. Circuits, EMOM, AMRAP and more are here" },
        tag = "programme-formats",
    ) {
        Text("Use these in my week", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        ) {
            WorkoutFormat.entries.forEach { format ->
                CoachFilterChip(
                    format in preferred,
                    { onChange(FormatChoices.toggle(chosen, format)) },
                    enabled = enabled,
                    label = { Text(format.label) },
                )
            }
        }
        preferred
            .sortedBy { it.ordinal }
            .forEach {
                Text(
                    "${it.label}: ${it.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        Text(
            "The coach spreads these over the week and keeps the strength days your goal needs. You can also decide for a single day.",
            style = MaterialTheme.typography.bodySmall,
        )
        days.forEach { day ->
            val own = FormatChoices.on(chosen, day)
            Text(dayLabel(day), style = MaterialTheme.typography.titleSmall)
            ChoiceChips(
                listOf("" to "Coach decides") + WorkoutFormat.entries.map { it.name to it.label },
                own?.name.orEmpty(),
                enabled,
            ) { name ->
                onChange(
                    FormatChoices.with(
                        chosen,
                        day,
                        name.takeIf { it.isNotEmpty() }?.let(WorkoutFormat::valueOf),
                    )
                )
            }
            own?.let { Text(it.explanation, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
