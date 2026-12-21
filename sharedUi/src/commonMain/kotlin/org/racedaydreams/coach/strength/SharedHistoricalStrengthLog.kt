package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone

/**
 * Log or edit a past strength workout (0.24 Part 7D, iOS history parity). Android keeps its own
 * established form; this shared form gives iOS the same rules: the same set parsing and 0.24 set
 * details as Gym Now ([SharedGymNowCoordinator.gymDraftSet]), the same timing rule
 * ([HistoricalStrengthTiming]), explicit Save exercise and Finish workout actions, and a confirmed
 * delete. Sets of an edited workout keep their stored values and bases unless re-entered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedHistoricalStrengthLog(
    exercises: List<StrengthExercise>,
    unit: MassUnit,
    editing: StrengthSession?,
    today: LocalDate,
    dateField: @Composable (value: String, change: (String) -> Unit) -> Unit,
    dateLabel: (LocalDate) -> String,
    decimal: (Double) -> String,
    newId: () -> String,
    now: () -> Instant,
    busy: Boolean,
    save: (StrengthSession) -> Unit,
    delete: (() -> Unit)?,
    back: () -> Unit,
    /** 0.25 Part 8G.2 (F25-21): where the unsaved form is kept; null keeps it in memory only. */
    draft: HistoricalLogDraft? = null,
) {
    val existingDay = editing?.let { CalendarDates.atOffset(it.startedAt(), it.offset()) }
    val baseline = remember {
        HistoricalLogDraft.Snapshot(
            (existingDay ?: today).toString(),
            editing
                ?.takeIf { it.hasRecordedDuration() }
                ?.let { (it.duration().getSeconds() / 60).toString() }
                .orEmpty(),
            editing?.notes().orEmpty(),
            editing?.exercises().orEmpty(),
            null,
            emptyList(),
        )
    }
    val restored = remember { draft?.read(exercises)?.takeIf { it != baseline } }
    val start = restored ?: baseline
    var date by remember { mutableStateOf(start.date) }
    var minutes by remember { mutableStateOf(start.minutes) }
    var notes by remember { mutableStateOf(start.notes) }
    var groups by remember { mutableStateOf(start.groups) }
    var current by remember { mutableStateOf(start.current) }
    var currentSets by remember { mutableStateOf(start.currentSets) }
    var showRestored by remember { mutableStateOf(restored != null) }
    if (draft != null)
        LaunchedEffect(date, minutes, notes, groups, current, currentSets) {
            val snapshot =
                HistoricalLogDraft.Snapshot(date, minutes, notes, groups, current, currentSets)
            if (snapshot == baseline) draft.clear() else draft.write(snapshot)
        }
    var form by remember { mutableStateOf(GymSetDraft(newId())) }
    var editingSet by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val inUse = remember(editing) { editing?.exercises().orEmpty().map { it.exercise().id() } }
    val choices =
        remember(exercises, inUse) {
            ExerciseCatalog.selectable(exercises, inUse).sortedBy { it.name() }
        }

    fun saveExercise() {
        val exercise = current ?: return
        if (editingSet != null) {
            message = "Save or cancel the set edit first."
            return
        }
        if (currentSets.isEmpty()) {
            message = "Add at least one set before saving this exercise."
            return
        }
        groups = groups + StrengthSession.ExerciseSets(exercise, currentSets)
        current = null
        currentSets = emptyList()
        message = "${exercise.name()} saved to this workout."
    }

    CoachPage {
        if (!LocalHostProvidesNavigation.current) CoachButton("Back", back)
        CoachHeading(if (editing == null) "Log a past workout" else "Edit workout")
        if (showRestored)
            CoachCard {
                Text(
                    "Your unsaved entries were restored.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                TextButton(
                    onClick = {
                        date = baseline.date
                        minutes = baseline.minutes
                        notes = baseline.notes
                        groups = baseline.groups
                        current = null
                        currentSets = emptyList()
                        showRestored = false
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Discard unsaved entries")
                }
            }
        dateField(date) { date = it }
        CoachTextInput("Duration in minutes (optional)", minutes, { minutes = it })
        groups.forEachIndexed { index, group ->
            CoachCard {
                Text(group.exercise().name(), style = MaterialTheme.typography.titleSmall)
                group.sets().forEach {
                    Text(historicalSetText(it, unit, group.exercise().id(), decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                    TextButton(
                        onClick = {
                            if (current == null) {
                                current = group.exercise()
                                currentSets = group.sets()
                                form = GymSetDraft(newId())
                                editingSet = null
                                groups = groups.filterIndexed { i, _ -> i != index }
                                message = null
                            } else message = "Save or clear the current exercise first."
                        },
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Edit ${group.exercise().name()}")
                    }
                    TextButton(
                        onClick = { groups = groups.filterIndexed { i, _ -> i != index } },
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Remove ${group.exercise().name()}")
                    }
                }
            }
        }
        val exercise = current
        if (exercise == null) {
            CoachTextInput("Find an exercise", query, { query = it })
            val needle = query.trim().lowercase()
            if (needle.isNotEmpty())
                choices
                    .let {
                        org.racedaydreams.domain.strength.ExerciseSearch.search(
                            it,
                            needle,
                            emptySet(),
                            emptyList(),
                            emptySet(),
                        )
                    }
                    .take(8)
                    .forEach { choice ->
                        TextButton(
                            onClick = {
                                current = choice
                                currentSets = emptyList()
                                form = GymSetDraft(newId())
                                editingSet = null
                                query = ""
                                message = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                        ) {
                            Text(choice.name(), modifier = Modifier.fillMaxWidth())
                        }
                    }
        } else {
            CoachCard {
                Text(exercise.name(), style = MaterialTheme.typography.titleMedium)
                currentSets.forEachIndexed { index, set ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "Set ${index + 1}: ${historicalSetText(set, unit, exercise.id(), decimal)}",
                            modifier = Modifier.weight(1f).padding(top = 12.dp),
                        )
                        if (
                            org.racedaydreams.domain.strength.ExerciseConfigurations.of(
                                    exercise.id()
                                )
                                .isNotEmpty()
                        ) {
                            TextButton(
                                onClick = {
                                    editingSet = index
                                    form =
                                        GymSetDraft(
                                            id = set.id(),
                                            kilograms =
                                                unit.fromKilograms(set.kilograms()).toString(),
                                            repetitions = set.reps().toString(),
                                            effort =
                                                (set.repetitionsInReserve() ?: set.rpe())
                                                    ?.toString()
                                                    .orEmpty(),
                                            rir = set.repetitionsInReserve() != null,
                                            warmUp = set.warmUp(),
                                            setting = set.setting().orEmpty(),
                                            dropSet = set.dropSet(),
                                            loadBasis = set.loadBasis()?.name.orEmpty(),
                                            configuration = set.configuration(),
                                        )
                                },
                                enabled = editingSet == null && !busy,
                                modifier = Modifier.heightIn(min = CoachSpace.Touch),
                            ) {
                                Text("Edit set ${index + 1}")
                            }
                        }
                        TextButton(
                            onClick = {
                                currentSets = currentSets.filterIndexed { i, _ -> i != index }
                            },
                            enabled = editingSet == null && !busy,
                            modifier = Modifier.heightIn(min = CoachSpace.Touch),
                        ) {
                            Text("Remove set ${index + 1}")
                        }
                    }
                }
                val profile = exercise.measurement()
                val hasLoad =
                    profile.usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
                SetEquipmentChoice(exercise.id(), form, !busy, editing = editingSet != null) {
                    change ->
                    form = change(form)
                }
                if (hasLoad)
                    CoachTextInput(
                        "Load" +
                            (SetDetailsPolicy.loadEntryQualifier(
                                    exercise.id(),
                                    form.loadBasis,
                                    form.configuration,
                                )
                                ?.let { ", $it" }
                                .orEmpty()) +
                            " (${unit.name.lowercase()})",
                        form.kilograms,
                        { v -> form = form.copy(kilograms = v) },
                        decimal = true,
                    )
                if (profile.usesReps())
                    CoachTextInput(
                        repetitionsLabel(exercise.id()),
                        form.repetitions,
                        { v -> form = form.copy(repetitions = v) },
                    )
                if (profile.usesDuration())
                    CoachTextInput(
                        "Duration in seconds",
                        form.seconds,
                        { v -> form = form.copy(seconds = v) },
                    )
                if (profile.usesDistance())
                    CoachTextInput(
                        if (SetDetailsPolicy.distancePerDirection(exercise.id()))
                            "Distance in metres per direction"
                        else "Distance in metres",
                        form.metres,
                        { v -> form = form.copy(metres = v) },
                        decimal = true,
                    )
                CoachTextInput(
                    "Effort, RPE (optional)",
                    form.effort,
                    { v -> form = form.copy(effort = v) },
                    decimal = true,
                )
                CheckRow("Warm-up set", form.warmUp) { v -> form = form.copy(warmUp = v) }
                GymSetOptions(exercise.id(), hasLoad, form, enabled = !busy) { change ->
                    form = change(form)
                }
                OutlinedButton(
                    onClick = {
                        try {
                            val index = editingSet
                            val original = index?.let { currentSets[it] }
                            val revised =
                                SharedGymNowCoordinator.gymDraftSet(exercise, form, unit, original)
                            currentSets =
                                if (index == null) currentSets + revised
                                else
                                    currentSets.mapIndexed { i, set ->
                                        if (i == index) revised else set
                                    }
                            editingSet = null
                            // The band or machine setting and the load basis carry to the next set.
                            form =
                                GymSetDraft(newId())
                                    .copy(
                                        setting = form.setting,
                                        loadBasis = form.loadBasis,
                                        configuration = form.configuration,
                                    )
                            message = null
                        } catch (e: IllegalArgumentException) {
                            message = e.message ?: "Check the set values."
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text(if (editingSet == null) "Add set" else "Save set changes")
                }
                if (editingSet != null)
                    TextButton(
                        onClick = {
                            editingSet = null
                            form = GymSetDraft(newId())
                        },
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Cancel set edit")
                    }
                Button(
                    onClick = ::saveExercise,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Save exercise")
                }
                TextButton(
                    onClick = {
                        current = null
                        currentSets = emptyList()
                    },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Clear exercise")
                }
            }
        }
        CoachTextInput("Notes (optional)", notes, { notes = it })
        message?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Button(
            onClick = {
                try {
                    require(current == null) { "Save or clear the current exercise first." }
                    require(groups.isNotEmpty()) { "Add at least one completed set." }
                    val day =
                        parseIsoDate(date)
                            ?: throw IllegalArgumentException("Choose a valid session date.")
                    val timing =
                        HistoricalStrengthTiming.resolve(
                            day,
                            minutes,
                            editing,
                            now(),
                            LocalZone.SYSTEM,
                        )
                    save(
                        StrengthSession(
                            editing?.id() ?: newId(),
                            timing.start,
                            timing.offset,
                            timing.duration,
                            editing?.rpe(),
                            notes,
                            groups,
                        )
                    )
                } catch (e: IllegalArgumentException) {
                    message = e.message ?: "Check workout values."
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text("Finish workout")
        }
        if (delete != null)
            TextButton(
                onClick = { confirmDelete = true },
                enabled = !busy,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Delete workout", color = MaterialTheme.colorScheme.error)
            }
        Text(
            "Session date: ${parseIsoDate(date)?.let(dateLabel) ?: date}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (confirmDelete && delete != null)
        DestructiveConfirmation(
            "Delete this workout?",
            "Its sets are removed from history and personal bests. This cannot be undone.",
            "Delete",
            "Keep",
            onConfirm = {
                confirmDelete = false
                delete()
            },
            onCancel = { confirmDelete = false },
        ) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this workout?") },
                text = {
                    Text(
                        "Its sets are removed from history and personal bests. This cannot be undone."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            delete()
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
            )
        }
}

/** "YYYY-MM-DD" to a date, or null. */
internal fun parseIsoDate(text: String): LocalDate? {
    val parts = text.trim().split('-')
    if (parts.size != 3) return null
    val (y, m, d) = parts.map { it.toIntOrNull() ?: return null }
    return runCatching { CalendarDates.of(y, m, d) }.getOrNull()
}

/** A saved set as text, with the 0.24 count, load and detail labels only where stamped. */
internal fun historicalSetText(
    set: StrengthSession.SetEntry,
    unit: MassUnit,
    exerciseId: String? = null,
    decimal: (Double) -> String,
): String {
    val load =
        if (set.kilograms() > 0)
            "${decimal(unit.fromKilograms(set.kilograms()))} ${unit.name.lowercase()}" +
                SetDetailsPolicy.loadSuffix(set, exerciseId) +
                " × "
        else ""
    val measure =
        set.durationSeconds()?.let { StrengthMeasurementPolicy.duration(it) }
            ?: set.distanceMetres()?.let {
                "${decimal(it)} m" +
                    if (SetDetailsPolicy.distancePerDirection(exerciseId)) " per direction" else ""
            }
            ?: "${set.reps()} reps${SetDetailsPolicy.countSuffix(set)}"
    val extras = SetDetailsPolicy.extras(set, exerciseId)
    return (if (set.warmUp()) "Warm-up · " else "") +
        load +
        measure +
        if (extras.isNullOrEmpty()) "" else " · $extras"
}
