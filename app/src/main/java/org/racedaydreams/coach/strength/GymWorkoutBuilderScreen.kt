package org.racedaydreams.coach.strength

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.racedaydreams.coach.gymExerciseContext
import org.racedaydreams.domain.strength.*

/** Android lifecycle and original numeric labels for the shared production builder/editor. */
@Composable
fun GymWorkoutBuilderScreen(model: GymNowViewModel, onWorkout: () -> Unit, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    SharedGymWorkoutBuilderScreen(
        model.shared,
        state,
        onWorkout,
        onBack,
        ::gymExerciseContext,
        { slot -> gymTargetDescription(slot, state.massUnit) },
        ::gymNumber,
    )
}

@JvmOverloads
internal fun gymTargetDescription(
    slot: GymWorkoutDefinition.Slot,
    unit: org.racedaydreams.domain.body.MassUnit = org.racedaydreams.domain.body.MassUnit.KG,
): String {
    val target = slot.target() ?: return "Open · record the sets you choose"
    val measurement =
        target
            .ladder()
            .takeIf { it.isNotEmpty() }
            ?.let { org.racedaydreams.domain.presentation.StrengthPrescriptionText.task(target) }
            ?: target.calories()?.let { "$it calories" }
            ?: target.minimumReps()?.let { minimum ->
                val maximum = target.maximumReps()
                if (minimum == maximum) "$minimum reps" else "$minimum–$maximum reps"
            }
            ?: target.seconds()?.let { "${it}s per set" }
            ?: target.metres()?.let {
                val basis =
                    if (SetDetailsPolicy.distancePerDirection(slot.exercise().id())) "per direction"
                    else "per set"
                "${gymNumber(it)} m $basis"
            }
            ?: ""
    val effort =
        target.effort()?.let {
            " · ${it.scale().name} ${gymNumber(it.minimum())}–${gymNumber(it.maximum())}"
        } ?: ""
    val rest = target.restSeconds()?.let { " · ${it}s rest" } ?: ""
    val reference =
        target.referenceLoadKg()?.let {
            if (unit == org.racedaydreams.domain.body.MassUnit.KG)
                " · ${gymNumber(it)} kg reference"
            else " · ${org.racedaydreams.domain.presentation.MassText.label(it, unit)} reference"
        } ?: ""
    val count = if (target.ladder().isEmpty()) "${target.sets()} × " else ""
    return "$count$measurement$effort$rest$reference"
}

private fun gymNumber(value: Double): String =
    java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
