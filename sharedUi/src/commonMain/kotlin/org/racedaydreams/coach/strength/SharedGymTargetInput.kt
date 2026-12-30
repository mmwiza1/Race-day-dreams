package org.racedaydreams.coach.strength

import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthMeasurementPolicy

data class GymSlotInput(
    val open: Boolean = false,
    val sets: String = "3",
    val minimumReps: String = "",
    val maximumReps: String = "",
    val seconds: String = "",
    val metres: String = "",
    val minimumEffort: String = "",
    val maximumEffort: String = "",
    val rir: Boolean = false,
    val restSeconds: String = "",
    val referenceKilograms: String = "",
    /** 0.34: machine calories for one effort. */
    val calories: String = "",
    /** 0.34: "10, 8, 6" or "10x65, 8x70"; blank for the same repetitions every set. */
    val ladder: String = "",
    /** 0.41: as many repetitions as possible in this time; blank for a number to do. */
    val mostIn: String = "",
    /** 0.41: the time to finish one set's work in; blank for none. */
    val within: String = "",
    /** 0.41: in a timed block, stop after this many sets; blank for no limit. */
    val maximumSets: String = "",
    val optional: Boolean = false,
    /** 0.41: exercises of a block with the same word are a choice. */
    val oneOf: String = "",
) {
    companion object {
        /** What the editor starts from for the parts of a slot that are written as text. */
        fun clock(seconds: Int?): String =
            when {
                seconds == null -> ""
                seconds < 60 -> seconds.toString()
                else -> "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
            }
    }
}

/** 0.34: the typed ladder, with any loads converted from [unit]. */
fun ladderSteps(text: String, unit: MassUnit): List<GymWorkoutDefinition.LadderStep> =
    text
        .split(',', ';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { step ->
            val parts = step.lowercase().split('x', '×', '@').map { it.trim() }
            val repetitions = parts[0].toIntOrNull()
            require(repetitions != null && parts.size <= 2) {
                "Ladder: write the repetitions of each set, such as 10, 8, 6."
            }
            GymWorkoutDefinition.LadderStep(
                repetitions,
                parts.getOrNull(1)?.let { MassText.parse(it, unit, "ladder load") },
            )
        }

fun ladderText(target: GymWorkoutDefinition.Target?, unit: MassUnit): String =
    target?.ladder().orEmpty().joinToString(", ") { step ->
        step.repetitions.toString() +
            step.kilograms?.let { "x${MassText.number(it, unit)}" }.orEmpty()
    }

/**
 * A reference load typed in [unit], as the kilogram text [gymSlotFromInput] parses (audit B-05).
 * Kilogram entries and anything that is not a number pass through unchanged, so the existing
 * validation message still names the field.
 */
fun referenceKilogramsText(typed: String, unit: MassUnit): String {
    if (unit == MassUnit.KG) return typed
    val value = EntryNumbers.decimal(typed) ?: return typed
    if (!value.isFinite() || value < 0) return typed
    return unit.toKilograms(value).toString()
}

/** A set load typed in [unit] converted to kilograms for storage (audit B-05). */
fun gymLoadKilograms(typed: String, unit: MassUnit): Double = MassText.parse(typed, unit, "load")

/** One parser for programme and one-off intentions; actual set entry remains separate. */
fun gymSlotFromInput(
    slotId: String?,
    exercise: StrengthExercise,
    input: GymSlotInput,
    unit: MassUnit = MassUnit.KG,
    newId: () -> String,
): GymWorkoutDefinition.Slot {
    val target =
        if (input.open) null
        else {
            val profile = exercise.measurement()
            val lower = optionalNumber(input.minimumEffort, "minimum effort")
            val upper = optionalNumber(input.maximumEffort, "maximum effort")
            require((lower == null) == (upper == null)) {
                "Complete both effort bounds, or leave both blank."
            }
            val steps =
                if (profile.usesReps() && input.ladder.isNotBlank())
                    ladderSteps(input.ladder, unit).also {
                        require(it.size in 2..30) { "A ladder has 2 to 30 sets." }
                    }
                else emptyList()
            val most =
                input.mostIn.takeIf { profile.usesReps() && steps.isEmpty() && it.isNotBlank() }
            GymWorkoutDefinition.Target(
                if (steps.isNotEmpty()) steps.size else whole(input.sets, "working sets"),
                if (steps.isNotEmpty()) steps.minOf { it.repetitions }
                else if (profile.usesReps() && most == null)
                    whole(input.minimumReps, "minimum repetitions")
                else null,
                if (steps.isNotEmpty()) steps.maxOf { it.repetitions }
                else if (profile.usesReps() && most == null)
                    whole(input.maximumReps, "maximum repetitions")
                else null,
                if (profile.usesDuration()) wholeLong(input.seconds, "duration in seconds")
                else null,
                if (profile.usesDistance()) number(input.metres, "distance in metres") else null,
                if (lower == null) null
                else
                    GymWorkoutDefinition.EffortRange(
                        if (input.rir) GymWorkoutDefinition.EffortScale.RIR
                        else GymWorkoutDefinition.EffortScale.RPE,
                        lower,
                        upper!!,
                    ),
                optionalWhole(input.restSeconds, "rest in seconds"),
                if (profile.usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT)
                    optionalNumber(input.referenceKilograms, "reference load")
                else null,
                if (profile.usesCalories()) whole(input.calories, "machine calories") else null,
                steps,
                most?.let { StrengthMeasurementPolicy.seconds(it.trim()).toInt() },
                input.within
                    .takeIf { most == null && !profile.usesDuration() && it.isNotBlank() }
                    ?.let { StrengthMeasurementPolicy.seconds(it.trim()).toInt() },
            )
        }
    val maximumSets = optionalWhole(input.maximumSets, "sets at most")
    val oneOf = input.oneOf.trim().ifEmpty { null }
    val rule =
        if (maximumSets == null && !input.optional && oneOf == null) null
        else GymWorkoutDefinition.SlotRule(maximumSets, input.optional, oneOf)
    return GymWorkoutDefinition.Slot(slotId ?: newId(), exercise, target, null, rule)
}

private fun number(value: String, label: String): Double =
    EntryNumbers.decimal(value) ?: throw IllegalArgumentException("Enter a valid $label.")

private fun whole(value: String, label: String): Int =
    value.trim().toIntOrNull() ?: throw IllegalArgumentException("Enter a whole number for $label.")

private fun wholeLong(value: String, label: String): Long =
    value.trim().toLongOrNull()
        ?: throw IllegalArgumentException("Enter a whole number for $label.")

private fun optionalNumber(value: String, label: String): Double? =
    if (value.isBlank()) null else number(value, label)

private fun optionalWhole(value: String, label: String): Int? =
    if (value.isBlank()) null else whole(value, label)
