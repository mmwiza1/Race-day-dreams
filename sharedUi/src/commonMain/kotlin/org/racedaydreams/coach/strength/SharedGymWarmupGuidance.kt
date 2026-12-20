package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.preparation.PreparationText
import org.racedaydreams.domain.preparation.WarmUpSets
import org.racedaydreams.domain.preparation.WarmUpStep

/**
 * The exercise's optional warm-up card (0.26 Part 9E). It shows the same warm-up sets as the
 * workout's preparation section, from the one authoritative planner ([WarmUpSets] from
 * `StrengthPreparation`), so the two can never disagree. "Use" only fills the editable set form as
 * a warm-up set; nothing is recorded until the user saves it.
 */
@Composable
fun GymWarmupGuidanceCard(
    slotId: String,
    exerciseId: String,
    sets: WarmUpSets?,
    recorded: Boolean,
    /** UX26-020: shown when [sets] is null, naming the actual cause. */
    unavailableReason: String? = null,
    enabled: Boolean,
    massUnit: MassUnit,
    onUse: (WarmUpSets, WarmUpStep) -> Unit,
    onOwn: () -> Unit,
) {
    var open by rememberSaveable(slotId, exerciseId) { mutableStateOf(false) }
    SemanticCard(Tile.Insight) {
        TextButton(
            onClick = { open = !open },
            modifier =
                Modifier.heightIn(min = CoachSpace.Touch).semantics {
                    stateDescription = if (open) "Expanded" else "Collapsed"
                },
        ) {
            Text(
                "Optional warm-up" +
                    when {
                        recorded -> " · warm-up set recorded"
                        sets == null -> ""
                        else -> " · ${sets.steps.size} suggested"
                    } +
                    if (open) " ▴" else " ▾"
            )
        }
        if (!open) return@SemanticCard
        if (sets == null)
            Text(
                (unavailableReason ?: "No warm-up sets are suggested for this exercise now.") +
                    " You can still enter your own warm-up set.",
                style = MaterialTheme.typography.bodyMedium,
            )
        else {
            Text(PreparationText.basis(sets), style = MaterialTheme.typography.bodyMedium)
            sets.steps.forEachIndexed { index, step ->
                val text = PreparationText.step(sets, step, massUnit)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            PreparationText.rest(sets.rest[index]),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { onUse(sets, step) },
                        enabled = enabled,
                        modifier =
                            Modifier.heightIn(min = CoachSpace.Touch).semantics {
                                contentDescription =
                                    "Fill the set form with warm-up step ${index + 1}: $text"
                            },
                    ) {
                        Text("Use")
                    }
                }
            }
            PreparationText.assumedIncrements(sets)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
        TextButton(
            onClick = onOwn,
            enabled = enabled,
            modifier = Modifier.heightIn(min = CoachSpace.Touch),
        ) {
            Text("Enter my own warm-up")
        }
        Text(
            "Warm-up sets do not count as working sets, PBs, volume or progression evidence. Suggested loads are practice ideas, not completed lifts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
