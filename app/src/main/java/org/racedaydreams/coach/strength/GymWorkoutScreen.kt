package org.racedaydreams.coach.strength

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import org.racedaydreams.coach.gymExerciseContext
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.GymExecution
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/** The screen displays acknowledged evidence; the shared coordinator owns all workout timing. */
@Composable
fun GymWorkoutScreen(
    model: GymNowViewModel,
    openExercise: ((String) -> Unit)? = null,
    openRoutine: ((String) -> Unit)? = null,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val state by model.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    DisposableEffect(owner, model) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) model.setWorkoutVisible(true)
            if (event == Lifecycle.Event.ON_STOP) model.setWorkoutVisible(false)
        }
        owner.lifecycle.addObserver(observer)
        model.setWorkoutVisible(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose {
            owner.lifecycle.removeObserver(observer)
            model.setWorkoutVisible(false)
        }
    }
    SharedGymWorkoutScreen(
        model.shared,
        state,
        onBack,
        ::gymElapsed,
        { set, exercise -> gymActualDescription(set, exercise, state.massUnit) },
        ::gymExerciseContext,
        { slot -> gymTargetDescription(slot, state.massUnit) },
        { it.format(java.time.format.DateTimeFormatter.ofPattern("d MMM uuuu", Locale.UK)) },
        { slot, enabled -> GymRestCard(state, model, slot, enabled) },
        onGuide = openExercise,
        onMobility = openRoutine,
        exerciseThumbnail = { org.racedaydreams.coach.ExerciseLibraryThumbnail(it) },
        onCue = { cues, countdown -> GymBlockCue.play(context, cues, countdown) },
    )
}

internal fun gymActualDescription(
    actual: StrengthSession.SetEntry,
    exercise: StrengthExercise,
    unit: MassUnit = MassUnit.KG,
): String {
    val load =
        if (
            exercise.measurement().usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
        )
            (if (unit == MassUnit.KG) "${gymDecimal(actual.kilograms())} kg"
            else MassText.label(actual.kilograms(), unit)) +
                org.racedaydreams.domain.strength.SetDetailsPolicy.loadSuffix(
                    actual,
                    exercise.id(),
                ) +
                " × "
        else ""
    val measurement =
        if (exercise.measurement().usesReps())
            "${actual.reps()} reps" +
                org.racedaydreams.domain.strength.SetDetailsPolicy.countSuffix(actual)
        else
            actual.durationSeconds()?.let { "${it}s" }
                ?: actual.mainCalories()?.let { "$it cal" }
                ?: ("${gymDecimal(actual.distanceMetres()!!)} m" +
                    if (SetDetailsPolicy.distancePerDirection(exercise.id())) " per direction"
                    else "")
    val effort =
        actual.rpe()?.let { " · RPE ${gymDecimal(it)}" }
            ?: actual.repetitionsInReserve()?.let { " · RIR ${gymDecimal(it)}" }
            ?: ""
    val extras =
        org.racedaydreams.domain.strength.SetDetailsPolicy.extras(actual, exercise.id())
            ?.let { " · $it" }
            .orEmpty()
    return "$load$measurement$effort$extras" + if (actual.warmUp()) " · warm-up" else ""
}

internal fun gymElapsed(millis: Long): String {
    val total = millis / 1000
    return String.format(Locale.UK, "%d:%02d:%02d", total / 3600, total / 60 % 60, total % 60)
}

private fun gymDecimal(value: Double) =
    java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

internal fun gymOriginLabel(origin: GymExecution.Origin): String =
    when (origin) {
        GymExecution.Origin.PLANNED -> "Planned workout"
        GymExecution.Origin.QUICK -> "Quick workout"
        GymExecution.Origin.CUSTOM -> "Custom workout"
        GymExecution.Origin.REPEATED -> "Repeated workout"
        GymExecution.Origin.FAVOURITE -> "Favourite workout"
        GymExecution.Origin.GENERATED -> "Generated one-off workout"
        GymExecution.Origin.FREE -> "Spontaneous workout"
    }
