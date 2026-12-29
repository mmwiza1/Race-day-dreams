package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * One entered set from a form draft, stamped with its 0.24 details. Shared by Gym Now and the
 * shared past-workout log so both read a typed set the same way.
 */
internal fun gymDraftSet(
    exercise: StrengthExercise,
    draft: GymSetDraft,
    unit: MassUnit,
    original: StrengthSession.SetEntry? = null,
): StrengthSession.SetEntry {
    val profile = exercise.measurement()
    val effort = optionalNumber(draft.effort, "effort")
    val useRir = profile.usesReps() && draft.rir
    if (profile.usesCalories())
        require(draft.measures.calories.isNotBlank()) {
            "Calories: enter the figure on the machine."
        }
    val base =
        StrengthSession.SetEntry.measured(
            draft.id,
            if (profile.usesReps()) whole(draft.repetitions, "repetitions") else 0,
            if (profile.usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT)
                gymLoadKilograms(draft.kilograms, unit)
            else 0.0,
            if (useRir) null else effort,
            draft.warmUp,
            if (profile.usesDuration()) wholeLong(draft.seconds, "duration in seconds") else null,
            if (profile.usesDistance()) number(draft.metres, "distance in metres") else null,
            if (useRir) effort else null,
            draft.measures.parse(exercise),
        )
    val load = ExerciseConventions.Load.entries.firstOrNull { it.name == draft.loadBasis }
    if (original != null)
        return SetDetailsPolicy.edit(
            exercise.id(),
            base,
            original,
            draft.setting,
            draft.dropSet,
            load,
            draft.configuration,
        )
    return SetDetailsPolicy.stamp(
        exercise.id(),
        base,
        draft.setting,
        draft.dropSet,
        load,
        draft.configuration,
    )
}

private fun number(value: String, label: String): Double =
    org.racedaydreams.domain.presentation.EntryNumbers.decimal(value)
        ?: throw IllegalArgumentException("Enter $label as a number.")

private fun whole(value: String, label: String): Int =
    value.trim().toIntOrNull() ?: throw IllegalArgumentException("Enter $label as a whole number.")

private fun wholeLong(value: String, label: String): Long =
    value.trim().toLongOrNull() ?: throw IllegalArgumentException("Enter $label as a whole number.")

private fun optionalNumber(value: String, label: String): Double? =
    if (value.isBlank()) null else number(value, label)

internal fun enteredWhole(value: String, label: String): Int? =
    if (value.isBlank()) null else whole(value, label)
