package org.racedaydreams.coach.strength

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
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

@Composable
internal fun GymSlotEditor(
    slot: GymWorkoutDefinition.Slot?,
    exercises: List<StrengthExercise>,
    favourites: Set<String>,
    recent: List<String>,
    archived: Set<String>,
    excluded: Set<String>,
    error: String?,
    allowOpen: Boolean = true,
    allowExerciseChange: Boolean = true,
    allowReferenceLoad: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (StrengthExercise, GymSlotInput) -> Unit,
) =
    SharedGymSlotEditor(
        slot,
        exercises,
        favourites,
        recent,
        archived,
        excluded,
        error,
        ::gymExerciseContext,
        ::gymNumber,
        allowOpen,
        allowExerciseChange,
        allowReferenceLoad,
        onDismiss,
        onSave,
    )

internal fun gymExerciseContext(exercise: StrengthExercise): String =
    ExerciseCatalog.definition(exercise.id())?.let { "${it.category()} · ${it.equipment()}" }
        ?: "Custom exercise · ${exercise.measurement().name.lowercase(Locale.UK).replace('_', ' ')}"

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
