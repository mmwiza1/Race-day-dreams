@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.41: fewer sessions, less time or other equipment for a few weeks, reviewed before it starts.
 */
@Composable
internal fun TemporaryWeeksDialog(
    places: TrainingPlaces,
    state: StrengthGenerationState,
    dismiss: () -> Unit,
    preview: (TemporaryChange.Wish) -> Unit,
) {
    val enabled = !state.busy
    var weeks by rememberSaveable { mutableStateOf(1) }
    var sessions by rememberSaveable { mutableStateOf<Int?>(null) }
    var minutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var equipment by rememberSaveable { mutableStateOf<List<String>?>(null) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("A few different weeks") },
        text = {
            Column(
                Modifier.testTag("temporary-weeks").verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                Text(
                    "For a holiday or a busy time. Later weeks stay as planned, and you can put the original workouts back."
                )
                FormMessage(state.error)
                Text("How long, from today", style = MaterialTheme.typography.titleSmall)
                Choices {
                    (1..TemporaryChange.MOST_WEEKS).forEach { count ->
                        CoachFilterChip(
                            weeks == count,
                            { weeks = count },
                            { Text(if (count == 1) "1 week" else "$count weeks") },
                            enabled = enabled,
                        )
                    }
                }
                val usual = state.currentSessions ?: 1
                if (usual > 1) {
                    Text("Workouts a week", style = MaterialTheme.typography.titleSmall)
                    Choices {
                        CoachFilterChip(
                            sessions == null,
                            { sessions = null },
                            { Text("As planned · $usual") },
                            enabled = enabled,
                        )
                        (1 until usual).forEach { count ->
                            CoachFilterChip(
                                sessions == count,
                                { sessions = count },
                                { Text("$count") },
                                enabled = enabled,
                            )
                        }
                    }
                }
                Text("Time for each workout", style = MaterialTheme.typography.titleSmall)
                MinutesChoice(minutes, enabled, "As planned", TrainingWeek.MINUTES) { minutes = it }
                Text("Where", style = MaterialTheme.typography.titleSmall)
                PlaceChoice(places, place, enabled, "As planned") {
                    place = it?.id
                    equipment = it?.equipment?.map { item -> item.name }
                }
                ExpandableSection(
                    title = "Only this equipment",
                    summary =
                        equipment?.let { equipmentSummary(it.map(Equipment::valueOf).toSet()) }
                            ?: "As planned",
                    tag = "temporary-equipment",
                ) {
                    EquipmentGroups(equipment.orEmpty(), enabled) {
                        place = null
                        equipment = it
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    preview(
                        TemporaryChange.Wish(
                            weeks,
                            sessions,
                            minutes,
                            equipment?.map(Equipment::valueOf)?.toSet(),
                        )
                    )
                },
                enabled = enabled && (sessions != null || minutes != null || equipment != null),
            ) {
                Text("See these weeks")
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Choices(content: @Composable () -> Unit) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        content()
    }
