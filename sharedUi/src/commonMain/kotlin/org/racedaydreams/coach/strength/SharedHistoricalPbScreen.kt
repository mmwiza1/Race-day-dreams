package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.racedaydreams.coach.*
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.25 Part 8G.2 (F24-34 / F25-20): self-reported historical PBs on iOS, with the same rules as
 * Android's historical form. Lists every entry with edit and confirmed delete, and adds or edits
 * one. Self-reported entries stay separate from recorded workout evidence.
 */
@Composable
fun SharedHistoricalPbScreen(
    records: List<HistoricalStrengthRecord>,
    exercises: List<StrengthExercise>,
    unit: MassUnit,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    decimal: (Double) -> String,
    newId: () -> String,
    busy: Boolean,
    save: (HistoricalStrengthRecord, done: () -> Unit) -> Unit,
    delete: (String) -> Unit,
    onWorkoutHistory: () -> Unit,
    ownNames: Map<String, List<String>> = emptyMap(),
) {
    // null: no form; "": a new entry; otherwise the id of the entry being edited.
    var editing by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<HistoricalStrengthRecord?>(null) }
    CoachPage {
        CoachHeading("Historical PBs")
        Text(
            "Self-reported results from before you used the app. They count as personal bests but stay separate from your recorded workouts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val form = editing
        if (form == null) {
            CoachButton("Add historical PB") { editing = "" }
            TextButton(
                onClick = onWorkoutHistory,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Workout history")
            }
        } else
            key(form) {
                HistoricalPbForm(
                    existing = records.firstOrNull { it.id() == form },
                    exercises = exercises,
                    unit = unit,
                    today = today,
                    decimal = decimal,
                    newId = newId,
                    busy = busy,
                    save = { record -> save(record) { editing = null } },
                    cancel = { editing = null },
                    ownNames = ownNames,
                )
            }
        if (records.isEmpty()) Text("No historical PBs yet.")
        records
            .sortedWith(
                compareBy<HistoricalStrengthRecord> { it.exercise().name() }
                    .thenByDescending { it.date()?.toEpochDay() ?: Long.MIN_VALUE }
            )
            .forEach { record ->
                CoachCard {
                    Text(record.exercise().name(), style = MaterialTheme.typography.titleSmall)
                    Text(historicalPbValue(record, unit, decimal))
                    Text(
                        when (record.precision()) {
                            HistoricalStrengthRecord.DatePrecision.UNKNOWN ->
                                "Date unknown · not placed in chronology"
                            HistoricalStrengthRecord.DatePrecision.APPROXIMATE ->
                                "Around ${dateLabel(requireNotNull(record.date()))}"
                            HistoricalStrengthRecord.DatePrecision.EXACT ->
                                dateLabel(requireNotNull(record.date()))
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                    record.notes()?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                        TextButton(
                            onClick = { editing = record.id() },
                            enabled = editing == null,
                            modifier = Modifier.heightIn(min = CoachSpace.Touch),
                        ) {
                            Text("Edit")
                        }
                        TextButton(
                            onClick = { confirmDelete = record },
                            modifier = Modifier.heightIn(min = CoachSpace.Touch),
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
    }
    confirmDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete historical PB?") },
            text = {
                Text("${record.exercise().name()}: ${historicalPbValue(record, unit, decimal)}")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        delete(record.id())
                        if (editing == record.id()) editing = null
                        confirmDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Keep") } },
        )
    }
}

private const val PB_DATE = "PB date"
private const val REPS = "Reps"
private const val DURATION = "Duration (minutes:seconds)"
private const val DISTANCE = "Distance (metres)"

private fun loadLabel(unit: MassUnit) = "Load (${unit.name.lowercase()})"

/** One historical PB, with messages that say what is missing (UI-06). */
@Composable
fun HistoricalPbForm(
    existing: HistoricalStrengthRecord?,
    exercises: List<StrengthExercise>,
    unit: MassUnit,
    today: LocalDate,
    decimal: (Double) -> String,
    newId: () -> String,
    busy: Boolean,
    save: (HistoricalStrengthRecord) -> Unit,
    cancel: () -> Unit,
    ownNames: Map<String, List<String>> = emptyMap(),
) {
    var exercise by remember { mutableStateOf(existing?.exercise()) }
    var load by remember {
        mutableStateOf(
            existing?.kilograms()?.takeIf { it > 0 }?.let { decimal(unit.fromKilograms(it)) } ?: ""
        )
    }
    var measure by remember {
        mutableStateOf(
            existing?.let {
                it.durationSeconds()?.let { s -> StrengthMeasurementPolicy.duration(s) }
                    ?: it.distanceMetres()?.let { m -> decimal(m) }
                    ?: it.reps().toString()
            } ?: ""
        )
    }
    var precision by remember {
        mutableStateOf(existing?.precision() ?: HistoricalStrengthRecord.DatePrecision.UNKNOWN)
    }
    var date by remember { mutableStateOf((existing?.date() ?: today).toString()) }
    var notes by remember { mutableStateOf(existing?.notes().orEmpty()) }
    var choosing by remember { mutableStateOf(false) }
    val form = rememberFormState()
    val choices =
        remember(exercises, existing) {
            ExerciseCatalog.selectable(exercises, listOfNotNull(existing?.exercise()?.id()))
                .filter {
                    ExerciseCatalog.countsTowardsStrengthAnalytics(it.id()) ||
                        it.id() == existing?.exercise()?.id()
                }
                .sortedBy { it.name() }
        }
    CoachForm(form) {
        CoachCard {
            Text(
                if (existing == null) "New historical PB" else "Edit historical PB",
                style = MaterialTheme.typography.titleMedium,
            )
            val selected = exercise
            if (selected == null) {
                OutlinedButton(
                    onClick = { choosing = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Find an exercise")
                }
                if (choosing)
                    ExerciseChooserDialog(
                        "Choose exercise",
                        { ExerciseFindings(ExerciseSearch.find(choices, it, own = ownNames)) },
                        emptySet(),
                        { choosing = false },
                        key = listOf(choices, ownNames),
                    ) {
                        exercise = it
                        choosing = false
                        load = ""
                        measure = ""
                        form.clear()
                    }
            } else {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        selected.name(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { exercise = null },
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Change exercise")
                    }
                }
                val profile = selected.measurement()
                if (profile.usesLoad())
                    CoachTextInput(
                        loadLabel(unit),
                        load,
                        { load = it },
                        decimal = true,
                        supporting = "For weighted bodyweight exercises, the added load.",
                    )
                if (profile.usesReps()) CoachTextInput(REPS, measure, { measure = it }, true)
                if (profile.usesDuration())
                    CoachTextInput(DURATION, measure, { measure = it }, keyboard = ClockKeyboard)
                if (profile.usesDistance())
                    CoachTextInput(DISTANCE, measure, { measure = it }, true)
                if (needsWorkoutForConfiguration(selected, existing))
                    Text("Log this result as a past workout to record its equipment configuration.")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                HistoricalStrengthRecord.DatePrecision.entries.forEach { p ->
                    CoachFilterChip(
                        selected = precision == p,
                        onClick = { precision = p },
                        label = { Text(p.name.lowercase()) },
                    )
                }
            }
            if (precision != HistoricalStrengthRecord.DatePrecision.UNKNOWN)
                CoachDateField(PB_DATE, date, { date = it }, latest = today)
            CoachTextInput("Notes (optional)", notes, { notes = it })
            FormMessage(form)
            Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                Button(
                    onClick = {
                        historicalPbRecord(
                                existing?.id() ?: newId(),
                                exercise,
                                existing,
                                unit,
                                load,
                                measure,
                                precision,
                                date,
                                notes,
                                today,
                            )
                            .onSuccess {
                                form.clear()
                                save(it)
                            }
                            .onFailure {
                                form.show(
                                    it.message ?: "Check the values.",
                                    (it as? FieldProblem)?.field,
                                )
                            }
                    },
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Save historical PB")
                }
                TextButton(onClick = cancel, modifier = Modifier.heightIn(min = CoachSpace.Touch)) {
                    Text("Cancel")
                }
            }
        }
    }
}

/**
 * New configuration-dependent exercises need a past workout so the configuration is recorded; an
 * existing entry for the same exercise stays editable (Android parity).
 */
internal fun needsWorkoutForConfiguration(
    exercise: StrengthExercise,
    existing: HistoricalStrengthRecord?,
): Boolean =
    ExerciseConfigurations.of(exercise.id()).isNotEmpty() &&
        existing?.exercise()?.id() != exercise.id()

/** The form's values as a record, with Android's historical-form rules. */
internal fun historicalPbRecord(
    id: String,
    exercise: StrengthExercise?,
    existing: HistoricalStrengthRecord?,
    unit: MassUnit,
    load: String,
    measure: String,
    precision: HistoricalStrengthRecord.DatePrecision,
    date: String,
    notes: String,
    today: LocalDate,
): Result<HistoricalStrengthRecord> = runCatching {
    requireNotNull(exercise) { "Choose an exercise." }
    require(!needsWorkoutForConfiguration(exercise, existing)) {
        "Log a past workout to record the equipment configuration."
    }
    val profile = exercise.measurement()
    val day =
        if (precision == HistoricalStrengthRecord.DatePrecision.UNKNOWN) null
        else dateIn(PB_DATE, date)
    inField(PB_DATE) {
        require(day == null || day.toEpochDay() <= today.toEpochDay()) {
            "A historical PB cannot be in the future."
        }
    }
    val kilograms =
        if (profile.usesLoad()) unit.toKilograms(numberIn(loadLabel(unit), load, "Enter the load."))
        else 0.0
    val reps = if (profile.usesReps()) wholeIn(REPS, measure, "Enter the number of reps.") else 0
    HistoricalStrengthRecord(
        id,
        exercise,
        kilograms,
        reps,
        day,
        precision,
        notes.trim().ifEmpty { null },
        if (profile.usesDuration()) inField(DURATION) { StrengthMeasurementPolicy.seconds(measure) }
        else null,
        if (profile.usesDistance()) numberIn(DISTANCE, measure, "Enter the distance in metres.")
        else null,
    )
}

internal fun historicalPbValue(
    record: HistoricalStrengthRecord,
    unit: MassUnit,
    decimal: (Double) -> String,
): String {
    val load =
        if (record.kilograms() > 0)
            "${decimal(unit.fromKilograms(record.kilograms()))} ${unit.name.lowercase()} × "
        else ""
    return load +
        (record.durationSeconds()?.let { StrengthMeasurementPolicy.duration(it) }
            ?: record.distanceMetres()?.let { "${decimal(it)} m" }
            ?: "${record.reps()} reps")
}
