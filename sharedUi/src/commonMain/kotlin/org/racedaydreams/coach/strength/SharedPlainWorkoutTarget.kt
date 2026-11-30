package org.racedaydreams.coach.strength

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.racedaydreams.coach.WhyDetails
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.GymWorkoutDefinition

/** The existing structured text formatter, with the exact unchanged target available on demand. */
@Composable
fun SharedPlainWorkoutTarget(
    slot: GymWorkoutDefinition.Slot,
    formatTarget: (GymWorkoutDefinition.Slot) -> String,
) {
    StrengthPrescriptionText.instructions(slot).forEach { Text(it) }
    WhyDetails(
        if (slot.exercise().measurement().usesLoad()) "Training targets and weight reference"
        else "Exact training targets"
    ) {
        Text(formatTarget(slot))
        StrengthPrescriptionText.weight(slot, null).forEach { Text(it) }
        slot.target()?.effort()?.let { Text(StrengthPrescriptionText.effortDetails(it)) }
    }
}

/**
 * The target under a sets × reps badge on builder and programme cards: rest and effort as short
 * facts, with every full instruction, the exact target, the weight reference and the effort scale
 * behind "Training details". Nothing is dropped; only the always-visible text is shorter. A slot
 * without a target falls back to the full plain-language text.
 */
@Composable
fun SharedCompactWorkoutTarget(
    slot: GymWorkoutDefinition.Slot,
    formatTarget: (GymWorkoutDefinition.Slot) -> String,
) {
    if (slot.target() == null) {
        SharedPlainWorkoutTarget(slot, formatTarget)
        return
    }
    val facts = StrengthPrescriptionText.supportingFacts(slot)
    if (facts.isNotEmpty())
        Text(
            facts.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    WhyDetails("Training details") {
        StrengthPrescriptionText.instructions(slot).forEach { Text(it) }
        Text(formatTarget(slot))
        StrengthPrescriptionText.weight(slot, null).forEach { Text(it) }
        slot.target()?.effort()?.let { Text(StrengthPrescriptionText.effortDetails(it)) }
    }
}
