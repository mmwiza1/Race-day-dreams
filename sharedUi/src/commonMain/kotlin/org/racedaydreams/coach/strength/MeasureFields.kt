package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import org.racedaydreams.coach.ClockKeyboard
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMeasurements.Extra

/** 0.34: typed additional measurements of one effort. Blank means "not recorded", never zero. */
data class MeasureDraft(
    val time: String = "",
    val distance: String = "",
    val repetitions: String = "",
    val calories: String = "",
    val sledIncluded: Boolean? = null,
    /** Height of a wall ball target in metres. */
    val target: String = "",
    /** How the distance of a run is known. */
    val source: DistanceSource? = null,
) {
    fun isBlank(): Boolean = this == MeasureDraft()

    /** The equipment, which usually stays the same for the next set; never a result. */
    fun equipment(): MeasureDraft =
        MeasureDraft(sledIncluded = sledIncluded, target = target, source = source)

    /** The typed values, or an [IllegalArgumentException] that names the field to correct. */
    fun parse(exercise: StrengthExercise, yards: Boolean = false): SetMeasures? {
        val offered = ExerciseMeasurements.extras(exercise)
        val main = exercise.measurement().usesCalories()
        fun <T> read(extra: Extra, text: String, value: (String) -> T): T? =
            if (extra !in offered || text.isBlank()) null else value(text.trim())
        return SetMeasures(
                read(Extra.TIME, time) { StrengthMeasurementPolicy.seconds(it) },
                read(Extra.DISTANCE, distance) {
                    val typed =
                        requireNotNull(EntryNumbers.decimal(it)) { "Distance: enter a number." }
                    require(typed > 0) { "Distance: enter more than zero, or leave it blank." }
                    typed * (if (yards) METRES_PER_YARD else 1.0)
                },
                read(Extra.REPETITIONS, repetitions) {
                    val typed =
                        requireNotNull(EntryNumbers.whole(it)) {
                            "Repetitions: enter a whole number."
                        }
                    require(typed > 0) { "Repetitions: enter more than zero, or leave it blank." }
                    typed
                },
                if (calories.isBlank() || !main && Extra.CALORIES !in offered) null
                else
                    requireNotNull(EntryNumbers.whole(calories)) {
                        "Calories: enter a whole number."
                    },
                sledIncluded.takeIf { Extra.SLED_INCLUDED in offered },
                read(Extra.TARGET_HEIGHT, target) {
                    requireNotNull(EntryNumbers.decimal(it)) { "Target height: enter a number." }
                },
                source.takeIf { Extra.DISTANCE_SOURCE in offered },
            )
            .takeUnless { it.isEmpty() }
    }

    fun problem(exercise: StrengthExercise): String? =
        try {
            parse(exercise)
            null
        } catch (wrong: IllegalArgumentException) {
            wrong.message
        }

    fun strings(): List<String> =
        listOf(
            time,
            distance,
            repetitions,
            calories,
            sledIncluded?.toString().orEmpty(),
            target,
            source?.name.orEmpty(),
        )

    companion object {
        const val METRES_PER_YARD = 0.9144

        fun of(values: List<String>): MeasureDraft =
            if (values.size !in 5..7) MeasureDraft()
            else
                MeasureDraft(
                    values[0],
                    values[1],
                    values[2],
                    values[3],
                    values[4].toBooleanStrictOrNull(),
                    values.getOrElse(5) { "" },
                    DistanceSource.entries.firstOrNull { it.name == values.getOrNull(6) },
                )

        fun of(measures: SetMeasures?, yards: Boolean = false): MeasureDraft =
            if (measures == null) MeasureDraft()
            else
                MeasureDraft(
                    measures.seconds?.let(::clock).orEmpty(),
                    measures.metres
                        ?.let {
                            StrengthPrescriptionText.number(if (yards) it / METRES_PER_YARD else it)
                        }
                        .orEmpty(),
                    measures.repetitions?.toString().orEmpty(),
                    measures.calories?.toString().orEmpty(),
                    measures.sledIncluded,
                    measures.targetMetres?.let { StrengthPrescriptionText.number(it) }.orEmpty(),
                    measures.distanceSource,
                )

        /** "75" stays readable as "1:15"; the entry accepts both. */
        private fun clock(seconds: Long): String =
            if (seconds < 60) seconds.toString()
            else "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }
}

internal fun measurementName(profile: StrengthExercise.MeasurementProfile): String =
    when {
        profile.usesDuration() -> "Time"
        profile.usesDistance() -> "Distance"
        profile.usesCalories() -> "Calories"
        else -> "Repetitions"
    }

/** Chooses how a machine effort is measured. Nothing is shown for exercises with one way. */
@Composable
internal fun MeasuredByChoice(
    exercise: StrengthExercise,
    enabled: Boolean,
    onSelect: (StrengthExercise.MeasurementProfile) -> Unit,
) {
    val options = ExerciseMeasurements.profiles(exercise.id())
    if (options.size < 2) return
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny)) {
        Text("Measured by", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            Modifier.selectableGroup().testTag("measured-by"),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        ) {
            options.forEach { option ->
                CoachFilterChip(
                    selected = option == exercise.measurement(),
                    onClick = { if (option != exercise.measurement()) onSelect(option) },
                    label = { Text(measurementName(option)) },
                    enabled = enabled,
                )
            }
        }
    }
}

/** True when the additional fields belong beside the set, not behind "optional details". */
internal fun measuresLead(exercise: StrengthExercise): Boolean =
    ExerciseMeasurements.isMachine(exercise.id()) || !exercise.measurement().usesReps()

@Composable
internal fun MeasureFields(
    exercise: StrengthExercise,
    draft: MeasureDraft,
    enabled: Boolean,
    yards: Boolean = false,
    update: (MeasureDraft) -> Unit,
) {
    val offered = ExerciseMeasurements.extras(exercise)
    if (offered.isEmpty()) return
    val fields =
        listOfNotNull<@Composable (Modifier) -> Unit>(
            if (Extra.TIME in offered)
                { modifier ->
                    StrengthEntryField(
                        "Time · minutes:seconds",
                        draft.time,
                        { update(draft.copy(time = it)) },
                        ClockKeyboard,
                        modifier.testTag("measure-time"),
                        enabled,
                    )
                }
            else null,
            if (Extra.DISTANCE in offered)
                { modifier ->
                    StrengthEntryField(
                        if (yards) "Distance · yards" else "Distance · metres",
                        draft.distance,
                        { update(draft.copy(distance = it)) },
                        KeyboardType.Decimal,
                        modifier.testTag("measure-distance"),
                        enabled,
                    )
                }
            else null,
            if (Extra.REPETITIONS in offered)
                { modifier ->
                    StrengthEntryField(
                        "Repetitions",
                        draft.repetitions,
                        { update(draft.copy(repetitions = it)) },
                        KeyboardType.Number,
                        modifier.testTag("measure-repetitions"),
                        enabled,
                    )
                }
            else null,
            if (Extra.CALORIES in offered)
                { modifier ->
                    StrengthEntryField(
                        "Machine calories",
                        draft.calories,
                        { update(draft.copy(calories = it)) },
                        KeyboardType.Number,
                        modifier.testTag("measure-calories"),
                        enabled,
                    )
                }
            else null,
            if (Extra.TARGET_HEIGHT in offered)
                { modifier ->
                    StrengthEntryField(
                        "Target height · metres",
                        draft.target,
                        { update(draft.copy(target = it)) },
                        KeyboardType.Decimal,
                        modifier.testTag("measure-target"),
                        enabled,
                    )
                }
            else null,
        )
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
        if (fields.isNotEmpty()) {
            Text("Also record (optional)", style = MaterialTheme.typography.labelLarge)
            fields.chunked(2).forEach { pair ->
                if (pair.size == 2) StrengthSetFields(load = pair[0], amount = pair[1])
                else pair[0](Modifier.fillMaxWidth())
            }
        }
        if (Extra.DISTANCE_SOURCE in offered)
            Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny)) {
                Text("How do you know the distance?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    Modifier.selectableGroup().testTag("measure-source"),
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    (DistanceSource.entries + null).forEach { value ->
                        CoachFilterChip(
                            selected = draft.source == value,
                            onClick = { update(draft.copy(source = value)) },
                            label = { Text(value?.label ?: "Not stated") },
                            enabled = enabled,
                        )
                    }
                }
            }
        if (Extra.SLED_INCLUDED in offered)
            Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny)) {
                Text("The weight entered is", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    listOf(
                            false to "Added weight only",
                            true to "Including the sled",
                            null to "Not stated",
                        )
                        .forEach { (value, label) ->
                            CoachFilterChip(
                                selected = draft.sledIncluded == value,
                                onClick = { update(draft.copy(sledIncluded = value)) },
                                label = { Text(label) },
                                enabled = enabled,
                            )
                        }
                }
                Text(
                    "Sleds and floors differ, so compare results only on the same equipment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
    }
}
