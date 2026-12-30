@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.coach.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentGroup
import org.racedaydreams.storage.*

/** 0.41: the athlete's places, read and changed from wherever a form needs one. */
class TrainingPlaces(
    database: SqlDatabase,
    private val scope: CoroutineScope,
    private val newId: () -> String,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
) {
    data class State(val places: List<TrainingPlace> = emptyList(), val error: String? = null)

    private val store = SqliteTrainingPlaces(database)
    private val mutable = MutableStateFlow(State())
    val state: StateFlow<State> = mutable.asStateFlow()

    fun reload() = change {}

    fun save(
        id: String?,
        name: String,
        kind: TrainingPlace.Kind,
        equipment: Set<Equipment>,
        done: (TrainingPlace) -> Unit,
    ) {
        val place =
            try {
                TrainingPlace(id ?: newId(), name.trim(), kind, equipment)
            } catch (problem: IllegalArgumentException) {
                mutable.update { it.copy(error = problem.message) }
                return
            }
        change({ done(place) }) { store.save(place) }
    }

    fun remove(id: String, done: () -> Unit = {}) = change(done) { store.delete(id) }

    fun clearError() = mutable.update { it.copy(error = null) }

    private fun change(done: () -> Unit = {}, work: () -> Unit) {
        scope.launch {
            try {
                val places =
                    withContext(io) {
                        work()
                        store.all()
                    }
                mutable.value = State(places)
                done()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (problem: IllegalArgumentException) {
                mutable.update { it.copy(error = problem.message) }
            } catch (_: Exception) {
                mutable.update {
                    it.copy(error = "Your places could not be read or saved. Try again.")
                }
            }
        }
    }
}

/** What each kind of place often has, as a start the athlete corrects. */
internal fun usualEquipment(kind: TrainingPlace.Kind): Set<Equipment> =
    when (kind) {
        TrainingPlace.Kind.GYM -> GymNowWorkouts.capabilities(setOf("full gym"))
        TrainingPlace.Kind.PARK ->
            setOf(Equipment.PULL_UP_BAR, Equipment.PARALLEL_BARS, Equipment.BENCH)
        TrainingPlace.Kind.HOTEL -> setOf(Equipment.DUMBBELLS, Equipment.BENCH)
        TrainingPlace.Kind.HOME,
        TrainingPlace.Kind.TRAVEL,
        TrainingPlace.Kind.OWN -> emptySet()
    }

internal fun equipmentSummary(equipment: Set<Equipment>): String =
    when {
        equipment.isEmpty() -> "Bodyweight only"
        equipment.size <= 4 -> equipment.joinToString { programmeLabel(it.name) }
        else ->
            equipment.take(3).joinToString { programmeLabel(it.name) } +
                " and ${equipment.size - 3} more"
    }

/** Chips for the athlete's places, with a way to add or change one. */
@Composable
internal fun PlaceChoice(
    places: TrainingPlaces,
    chosen: String?,
    enabled: Boolean,
    /** The chip for no particular place. */
    none: String,
    choose: (TrainingPlace?) -> Unit,
) {
    val state by places.state.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(places) { places.reload() }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        CoachFilterChip(
            state.places.none { it.id == chosen },
            { choose(null) },
            enabled = enabled,
            label = { Text(none) },
        )
        state.places.forEach { place ->
            CoachFilterChip(
                place.id == chosen,
                { choose(place) },
                enabled = enabled,
                label = { Text(place.name) },
            )
        }
    }
    TextButton(onClick = { editing = true }, enabled = enabled) {
        Text(if (state.places.isEmpty()) "Add a place" else "Add or change places")
    }
    if (editing) PlacesDialog(places) { editing = false }
}

/** The Settings row, the same on both phones. */
@Composable
fun TrainingPlacesRow(places: TrainingPlaces) {
    var open by rememberSaveable { mutableStateOf(false) }
    ActionGroup(null) {
        ActionRow("Training places", "Gym, home, park and what each one has") { open = true }
    }
    if (open) PlacesDialog(places) { open = false }
}

/** Every place, and the form for one of them. */
@Composable
internal fun PlacesDialog(places: TrainingPlaces, dismiss: () -> Unit) {
    val state by places.state.collectAsState()
    LaunchedEffect(places) { places.reload() }
    var form by rememberSaveable { mutableStateOf(false) }
    var id by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(TrainingPlace.Kind.GYM.name) }
    var equipment by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var removing by rememberSaveable { mutableStateOf(false) }

    fun open(place: TrainingPlace?) {
        places.clearError()
        id = place?.id
        name = place?.name ?: ""
        val start = place?.kind ?: TrainingPlace.Kind.GYM
        kind = start.name
        equipment = (place?.equipment ?: usualEquipment(start)).map { it.name }
        removing = false
        form = true
    }
    AlertDialog(
        onDismissRequest = { if (form) form = false else dismiss() },
        title = {
            Text(
                if (!form) "Training places" else if (id == null) "Add a place" else "Change place"
            )
        },
        text = {
            key(form) {
                Column(
                    Modifier.testTag("training-places").verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    FormMessage(state.error)
                    if (!form) {
                        Text(
                            "Say what each place really has. Then a programme can use the gym on one day and the park on another."
                        )
                        state.places.forEach { place ->
                            ActionRow(
                                place.name,
                                "${place.kind.label} · ${equipmentSummary(place.equipment)}",
                            ) {
                                open(place)
                            }
                        }
                        OutlinedButton(
                            onClick = { open(null) },
                            enabled = state.places.size < TrainingPlace.LIMIT,
                            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                        ) {
                            Text("Add a place")
                        }
                    } else {
                        CoachTextInput("Name", name, { name = it })
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        ) {
                            TrainingPlace.Kind.entries.forEach { value ->
                                CoachFilterChip(
                                    kind == value.name,
                                    {
                                        // A new place starts from what such a place often has.
                                        if (id == null)
                                            equipment = usualEquipment(value).map { it.name }
                                        kind = value.name
                                    },
                                    label = { Text(value.label) },
                                )
                            }
                        }
                        Text(
                            "What is there · ${equipmentSummary(equipment.map(Equipment::valueOf).toSet())}. Check it: only what you choose is used."
                        )
                        EquipmentGroups(equipment, true) { equipment = it }
                        if (id != null) {
                            Text(
                                "Programmes keep the equipment they were made with. To use a change, open the programme's settings and make a new preview.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (removing)
                                Text("Remove this place? Programmes and history stay as they are.")
                            TextButton(
                                onClick = {
                                    if (!removing) removing = true
                                    else places.remove(id!!) { form = false }
                                }
                            ) {
                                Text(if (removing) "Yes, remove it" else "Remove this place")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (form)
                Button(
                    onClick = {
                        places.save(
                            id,
                            name,
                            TrainingPlace.Kind.valueOf(kind),
                            equipment.map(Equipment::valueOf).toSet(),
                        ) {
                            form = false
                        }
                    }
                ) {
                    Text("Save place")
                }
            else TextButton(onClick = dismiss) { Text("Done") }
        },
        dismissButton = { if (form) TextButton(onClick = { form = false }) { Text("Cancel") } },
    )
}

/** Every kind of equipment under short headings, for programmes and places alike. */
@Composable
internal fun EquipmentGroups(
    equipment: List<String>,
    enabled: Boolean,
    change: (List<String>) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        OutlinedButton(
            onClick = { change(GymNowWorkouts.capabilities(setOf("full gym")).map { it.name }) },
            enabled = enabled,
        ) {
            Text("Select a full gym")
        }
        TextButton(onClick = { change(emptyList()) }, enabled = enabled) { Text("Clear equipment") }
    }
    Equipment.entries
        .groupBy { it.group() }
        .toList()
        .sortedBy { (group, _) -> EQUIPMENT_GROUP_ORDER.indexOf(group) }
        .forEach { (group, items) ->
            val chosen = items.count { it.name in equipment }
            Text(
                "${equipmentGroupTitle(group)} · $chosen of ${items.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                items.forEach { item ->
                    CoachFilterChip(
                        item.name in equipment,
                        {
                            change(
                                if (item.name in equipment) equipment - item.name
                                else equipment + item.name
                            )
                        },
                        enabled = enabled,
                        label = { Text(programmeLabel(item.name)) },
                    )
                }
            }
            if (group == EquipmentGroup.PULL_UP_BAR)
                Text(
                    "An overhead bar does not count for rows, because your body cannot hang under it at the right height.",
                    style = MaterialTheme.typography.bodySmall,
                )
            if (group == EquipmentGroup.RESISTANCE_BANDS)
                Text(
                    "Bands have no reliable weight in kilograms. Write the band's name or colour on a set to compare it later.",
                    style = MaterialTheme.typography.bodySmall,
                )
        }
}

private val EQUIPMENT_GROUP_ORDER =
    listOf(
        ExerciseMetadata.EquipmentGroup.BARBELL,
        ExerciseMetadata.EquipmentGroup.DUMBBELLS,
        ExerciseMetadata.EquipmentGroup.KETTLEBELLS,
        ExerciseMetadata.EquipmentGroup.PULL_UP_BAR,
        ExerciseMetadata.EquipmentGroup.CABLES,
        ExerciseMetadata.EquipmentGroup.SMITH_MACHINE,
        ExerciseMetadata.EquipmentGroup.MACHINES,
        ExerciseMetadata.EquipmentGroup.RESISTANCE_BANDS,
        ExerciseMetadata.EquipmentGroup.SLED,
        ExerciseMetadata.EquipmentGroup.OTHER,
    )

private fun equipmentGroupTitle(group: ExerciseMetadata.EquipmentGroup): String =
    when (group) {
        ExerciseMetadata.EquipmentGroup.BARBELL -> "Barbells"
        ExerciseMetadata.EquipmentGroup.DUMBBELLS -> "Dumbbells"
        ExerciseMetadata.EquipmentGroup.KETTLEBELLS -> "Kettlebells"
        ExerciseMetadata.EquipmentGroup.PULL_UP_BAR -> "Bars"
        ExerciseMetadata.EquipmentGroup.CABLES -> "Cables"
        ExerciseMetadata.EquipmentGroup.SMITH_MACHINE -> "Smith machine"
        ExerciseMetadata.EquipmentGroup.MACHINES -> "Machines"
        ExerciseMetadata.EquipmentGroup.RESISTANCE_BANDS -> "Bands"
        ExerciseMetadata.EquipmentGroup.SLED -> "Sled"
        ExerciseMetadata.EquipmentGroup.OTHER -> "Benches, racks and other"
    }
