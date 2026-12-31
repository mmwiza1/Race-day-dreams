@file:OptIn(ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.RememberedExercise
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.time.LocalDate

/** 0.42: a planned, saved or earlier workout as a reminder; every exercise waits for an answer. */
@Composable
internal fun HistoricalReminderSection(
    form: HistoricalStrengthForm,
    starts: List<HistoricalStarts.Start>,
    enabled: Boolean,
    dateLabel: (LocalDate) -> String,
    open: (String) -> Unit,
) {
    val outline = form.outline
    if (outline == null) {
        if (starts.isEmpty()) return
        var choosing by rememberSaveable { mutableStateOf(false) }
        StrengthChipAction(
            "Use a planned or earlier workout as a reminder",
            Glyph.LIST,
            onClick = { choosing = true },
            modifier = Modifier.testTag("past-reminder"),
        )
        if (choosing)
            AlertDialog(
                onDismissRequest = { choosing = false },
                title = { Text("Which workout was it like?") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("This only lists the exercises. You say what you did.")
                        for (start in starts) TextButton(
                            onClick = {
                                choosing = false
                                form.startFrom(start.definition)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(start.definition.title())
                                Text(
                                    listOfNotNull(start.from.label, start.date?.let(dateLabel))
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                confirmButton = { TextButton({ choosing = false }) { Text("Cancel") } },
            )
        return
    }
    Panel(Modifier.testTag("past-reminder-list")) {
        Text(
            "From “${outline.title()}”",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        val waiting = form.unanswered
        Text(
            if (waiting.isEmpty()) "Every exercise has an answer."
            else "What did you do? The planned numbers are not saved."
        )
        for (slot in waiting) {
            val name = slot.exercise().name()
            Text(name, style = MaterialTheme.typography.titleSmall)
            if (slot.target() != null)
                Text(
                    "Planned: " + StrengthPrescriptionText.instructions(slot).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                for ((label, act) in
                    listOf<Pair<String, () -> Unit>>(
                        "Add sets" to { open(slot.exercise().id()) },
                        "Did it, not sure how much" to
                            {
                                form.remember(null, slot.exercise(), "", "", "", "")
                                Unit
                            },
                        "Did not do it" to { form.notDone(slot.id()) },
                    )) TextButton(
                    onClick = act,
                    enabled = enabled,
                    modifier =
                        Modifier.heightIn(min = CoachSpace.Touch).semantics {
                            contentDescription = "$label, $name"
                        },
                ) {
                    Text(label)
                }
            }
        }
        TextButton(
            onClick = form::forgetOutline,
            enabled = enabled,
            modifier = Modifier.heightIn(min = CoachSpace.Touch),
        ) {
            Text("Close reminder")
        }
    }
}

/** What is known about a remembered exercise, in a few words. */
fun rememberedText(entry: RememberedExercise, unit: MassUnit): String {
    val load =
        entry.kilograms?.let {
            val shown = kotlin.math.round(unit.fromKilograms(it) * 10) / 10
            "${shown.toString().removeSuffix(".0")} ${unit.name.lowercase()}"
        }
    val sets = entry.sets?.let { if (it == 1) "1 set" else "$it sets" }
    val reps = entry.repetitions?.let { if (it == 1) "1 rep" else "$it reps" }
    return listOfNotNull(sets, reps, load, entry.note.ifBlank { null })
        .joinToString(" · ")
        .ifEmpty { "Done, amount unknown" }
}

/** 0.42: exercises done without knowing every set. Shown in history, never used for records. */
@Composable
internal fun HistoricalRememberedSection(
    form: HistoricalStrengthForm,
    unit: MassUnit,
    picker: HistoricalExercisePicker,
    enabled: Boolean,
) {
    var open by rememberSaveable { mutableStateOf(form.remembered.isNotEmpty()) }
    LaunchedEffect(form.remembered.size) { if (form.remembered.isNotEmpty()) open = true }
    StrengthDetailsToggle("Don't remember every set?", open, Glyph.NOTES) { open = !open }
    if (!open) return
    // -1 adds [adding]; an index corrects that one.
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var adding by rememberSaveable { mutableStateOf("") }
    Panel(Modifier.testTag("past-remembered")) {
        Text(
            "Add the exercise with what you still know. It shows in this workout, but does not count for records, volume or progress."
        )
        form.remembered.forEachIndexed { index, entry ->
            val name = entry.exercise.name()
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(rememberedText(entry, unit), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    { editing = index },
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Correct $name"
                    },
                    enabled,
                ) {
                    Text("Correct")
                }
                TextButton(
                    { form.forgetRemembered(index) },
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Remove $name"
                    },
                    enabled,
                ) {
                    Text("Remove")
                }
            }
        }
        picker(adding, "Add an exercise you remember", false) {
            adding = it
            editing = -1
        }
    }
    val index = editing ?: return
    val original = form.remembered.getOrNull(index)
    val exercise = original?.exercise ?: form.definition(adding) ?: return
    RememberedDialog(form, index.takeIf { original != null }, original, exercise, unit) {
        editing = null
        adding = ""
    }
}

@Composable
private fun RememberedDialog(
    form: HistoricalStrengthForm,
    index: Int?,
    original: RememberedExercise?,
    exercise: StrengthExercise,
    unit: MassUnit,
    done: () -> Unit,
) {
    var sets by rememberSaveable { mutableStateOf(original?.sets?.toString().orEmpty()) }
    var reps by rememberSaveable { mutableStateOf(original?.repetitions?.toString().orEmpty()) }
    var load by rememberSaveable {
        mutableStateOf(
            original
                ?.kilograms
                ?.let { unit.fromKilograms(it).toString().removeSuffix(".0") }
                .orEmpty()
        )
    }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var problem by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = done,
        title = { Text(exercise.name()) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Leave empty what you don't know.")
                FormMessage(problem)
                CoachTextInput("Sets", sets, { sets = it }, keyboard = KeyboardType.Number)
                if (exercise.measurement().usesReps())
                    CoachTextInput(
                        "Reps in each set",
                        reps,
                        { reps = it },
                        keyboard = KeyboardType.Number,
                    )
                if (exercise.measurement().usesLoad())
                    CoachTextInput(
                        "Weight (${unit.name.lowercase()})",
                        load,
                        { load = it },
                        keyboard = KeyboardType.Decimal,
                    )
                CoachTextInput("Note", note, { note = it.take(200) })
            }
        },
        confirmButton = {
            TextButton({
                // An untouched weight keeps its exact stored value.
                val typed = EntryNumbers.decimal(load)
                val same =
                    original?.kilograms?.takeIf { typed != null && typed == unit.fromKilograms(it) }
                problem = form.remember(index, exercise, sets, reps, load, note, same)
                if (problem == null) done()
            }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(done) { Text("Cancel") } },
    )
}
