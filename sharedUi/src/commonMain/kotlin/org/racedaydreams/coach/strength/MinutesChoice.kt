@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.DayOfWeek

/** 0.41: how long a workout may take: five-minute steps to an hour, longer ones, or your own. */
@Composable
internal fun MinutesChoice(
    minutes: Int?,
    enabled: Boolean,
    /** What choosing nothing means; null when a length is needed. */
    none: String? = "No limit",
    allowed: IntRange = 5..240,
    onChange: (Int?) -> Unit,
) {
    var custom by
        rememberSaveable(minutes) {
            mutableStateOf(
                minutes?.takeIf { it !in SessionPlan.PRESET_MINUTES }?.toString().orEmpty()
            )
        }
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (none != null)
            CoachFilterChip(
                minutes == null,
                { onChange(null) },
                { Text(none) },
                enabled = enabled,
            )
        (SessionPlan.PRESET_MINUTES + listOfNotNull(minutes)).distinct().sorted().forEach { value ->
            CoachFilterChip(
                minutes == value,
                { onChange(value) },
                { Text("$value min") },
                enabled = enabled,
            )
        }
    }
    val typed = EntryNumbers.whole(custom)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoachTextInput(
            "Other length · minutes",
            custom,
            { custom = it },
            keyboard = KeyboardType.Number,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = { onChange(typed) },
            enabled = enabled && typed != null && typed in allowed && typed != minutes,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Use")
        }
    }
}

/** 0.41: a length for single days, kept as "MONDAY=20". */
internal object DayMinutes {
    fun of(week: TrainingWeek?): List<String> =
        week?.days.orEmpty().mapNotNull { (day, own) -> own.minutes?.let { "${day.name}=$it" } }

    fun on(from: List<String>, day: DayOfWeek): Int? =
        from.firstOrNull { it.startsWith("${day.name}=") }?.substringAfter('=')?.toIntOrNull()

    fun with(from: List<String>, day: DayOfWeek, minutes: Int?): List<String> =
        from.filterNot { it.startsWith("${day.name}=") } +
            listOfNotNull(minutes?.let { "${day.name}=$it" })

    fun onto(week: TrainingWeek?, from: List<String>, training: Set<DayOfWeek>): TrainingWeek? {
        val base = week ?: TrainingWeek.NONE
        return base
            .copy(
                days =
                    (training + base.days.keys)
                        .associateWith { day ->
                            (base.days[day] ?: TrainingDay.NONE).copy(
                                minutes = if (day in training) on(from, day) else null
                            )
                        }
                        .filterValues { !it.isEmpty() }
            )
            .takeIf { !it.isEmpty() }
    }
}
