package org.racedaydreams.coach.strength

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import org.racedaydreams.coach.isoDateOrNull
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.ImportedWorkouts

/**
 * Everything the past-workout form knows and may do (0.31, PA26-018/019). Android and iPhone show
 * the same [SharedHistoricalStrengthForm] over this one set of rules; before, each had its own.
 *
 * Input only: nothing here is workout evidence until [finish] returns a session and the caller
 * saves it. Personal bests, working sets and volume are always derived from the saved session.
 */
class HistoricalStrengthForm(
    val editing: StrengthSession?,
    defaultDay: LocalDate,
    var exercises: List<StrengthExercise>,
    unit: MassUnit,
    effortAsReserve: Boolean,
    private val newId: () -> String,
) {
    private val existing = editing?.exercises().orEmpty()
    private val originalDate =
        (editing?.let { CalendarDates.atOffset(it.startedAt(), it.offset()) } ?: defaultDay)
            .toString()
    private val originalMinutes =
        editing
            ?.takeIf { it.hasRecordedDuration() }
            ?.let { (it.duration().getSeconds() / 60).toString() }
            .orEmpty()
    private val originalRpe = editing?.rpe()?.toString().orEmpty()
    private val originalNotes = editing?.notes().orEmpty()

    var date by mutableStateOf(originalDate)
    var minutes by mutableStateOf(originalMinutes)
    var rpe by mutableStateOf(originalRpe)
    var notes by mutableStateOf(originalNotes)

    /** Exercises kept in the draft. [active] is the one of them being worked on, or -1. */
    var groups by mutableStateOf(existing)
        private set

    /** 0.34: the blocks this workout was done in; empty for an ordinary one. */
    var blocks by mutableStateOf(editing?.blocks().orEmpty())
        private set

    /** 0.42: a workout from the health app, which already counts without any detail. */
    val imported: Boolean = editing != null && ImportedWorkouts.owns(editing.id())

    /** 0.42: exercises done, of which the sets are not fully known. */
    var remembered by mutableStateOf(editing?.remembered().orEmpty())
        private set

    /** 0.42: a saved or planned workout taken as a reminder. None of it is a result. */
    var outline by mutableStateOf<GymWorkoutDefinition?>(null)
        private set

    private var skipped by mutableStateOf(emptySet<String>())

    /** What the outline has that the athlete has not answered yet; it is never saved. */
    val unanswered: List<GymWorkoutDefinition.Slot>
        get() {
            val answered =
                (draftGroups().map { it.exercise().id() } + remembered.map { it.exercise.id() })
                    .toMutableList()
            return outline?.slots().orEmpty().filter {
                it.id() !in skipped && !answered.remove(it.exercise().id())
            }
        }

    fun startFrom(definition: GymWorkoutDefinition) {
        outline = definition
        skipped = emptySet()
        notice = "Nothing is filled in yet. Say for each exercise what you did."
    }

    fun forgetOutline() {
        outline = null
        skipped = emptySet()
    }

    fun notDone(slotId: String) {
        skipped = skipped + slotId
    }

    /** Adds one, or corrects the one at [index]. Returns what to correct, or null. */
    fun remember(
        index: Int?,
        exercise: StrengthExercise,
        sets: String,
        repetitions: String,
        load: String,
        note: String,
        kilograms: Double? = null,
    ): String? =
        try {
            fun whole(text: String) =
                text
                    .trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let {
                        requireNotNull(it.toIntOrNull()) {
                            "Enter whole numbers, or leave them empty."
                        }
                    }
            val entry =
                RememberedExercise(
                    exercise,
                    whole(sets),
                    whole(repetitions),
                    kilograms
                        ?: load
                            .trim()
                            .takeIf { it.isNotEmpty() }
                            ?.let {
                                enteredUnit.toKilograms(
                                    requireNotNull(EntryNumbers.decimal(it)) {
                                        "Enter the weight as a number, or leave it empty."
                                    }
                                )
                            },
                    note.trim(),
                )
            require(index != null || remembered.size < 50) { "Up to 50 exercises fit here." }
            remembered =
                if (index == null) remembered + entry
                else remembered.mapIndexed { i, old -> if (i == index) entry else old }
            null
        } catch (e: IllegalArgumentException) {
            e.message ?: "Check these values."
        }

    fun forgetRemembered(index: Int) {
        remembered = remembered.filterIndexed { i, _ -> i != index }
    }

    /** 0.42: puts the exercise at [index] one place earlier or later. */
    fun moveExercise(index: Int, later: Boolean) {
        val to = if (later) index + 1 else index - 1
        if (index !in groups.indices || to !in groups.indices) return
        groups =
            groups.toMutableList().also {
                val moved = it.removeAt(index)
                it.add(to, moved)
            }
        active =
            when (active) {
                index -> to
                to -> index
                else -> active
            }
    }

    private val withoutBlock =
        editing
            ?.let { session ->
                val owned = session.blocks().flatMap { it.setIds }.toSet()
                existing.flatMap { group -> group.sets().map { it.id() } }.filter { it !in owned }
            }
            .orEmpty()
            .toSet()

    // A set taken out of a removed block does not join another one by itself.
    private var released by mutableStateOf(emptySet<String>())

    fun reconciledBlocks(): List<BlockRecord> =
        HistoricalBlocks.reconciled(blocks, draftGroups(), withoutBlock + released)

    /** Those with sets first, then those only remembered; blocks count them in this order. */
    val blockExercises: List<StrengthExercise>
        get() = groups.map { it.exercise() } + remembered.map { it.exercise }

    /** Adds a block, or corrects the one with [id]. Returns what to correct, or null. */
    fun saveBlock(id: String?, entry: PastBlockEntry): String? =
        try {
            val now = reconciledBlocks()
            val record =
                HistoricalBlocks.record(
                    entry,
                    now.firstOrNull { it.block.id == id },
                    groups,
                    now.filter { it.block.id != id },
                    newId,
                    remembered.map { it.exercise },
                )
            blocks =
                if (id == null) now + record else now.map { if (it.block.id == id) record else it }
            null
        } catch (e: IllegalArgumentException) {
            e.message ?: "Check this block."
        }

    fun removeBlock(id: String) {
        val now = reconciledBlocks()
        released = released + now.filter { it.block.id == id }.flatMap { it.setIds }
        blocks = now.filter { it.block.id != id }
    }

    var active by mutableStateOf(if (existing.isEmpty()) -1 else 0)
        private set

    var exercise by mutableStateOf(existing.firstOrNull()?.exercise() ?: exercises.first())
        private set

    var sets by mutableStateOf(existing.firstOrNull()?.sets().orEmpty())
        private set

    var exerciseSaved by mutableStateOf(existing.isNotEmpty())
        private set

    // The set being entered, or edited in place when [editingSet] is not null.
    var load by mutableStateOf("")
        private set

    var measure by mutableStateOf("")
        private set

    var effort by mutableStateOf("")
        private set

    var rir by mutableStateOf(effortAsReserve)
        private set

    var warmUp by mutableStateOf(false)
        private set

    var dropSet by mutableStateOf(false)
        private set

    var setting by mutableStateOf("")
        private set

    var loadBasis by mutableStateOf("")
        private set

    var configuration by mutableStateOf<String?>(null)
        private set

    /** 0.34: other measurements typed for the set being entered. */
    var measures by mutableStateOf(MeasureDraft())
        private set

    var editingSet by mutableStateOf<Int?>(null)
        private set

    var dirty by mutableStateOf(false)
        private set

    var copied by mutableStateOf(false)
        private set

    var setDetails by mutableStateOf(false)
    var setError by mutableStateOf<String?>(null)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    private var enteredUnit by mutableStateOf(unit)

    private val profile
        get() = exercise.measurement()

    private val pendingEntry
        get() = dirty || editingSet != null

    fun definition(id: String): StrengthExercise? =
        existing.firstOrNull { it.exercise().id() == id }?.exercise()
            ?: exercises.firstOrNull { it.id() == id }
            ?: RunSegment.exercise.takeIf { RunSegment.matches(id) }

    /** Something would be lost by leaving. */
    val changed: Boolean
        get() =
            pendingEntry ||
                draftGroups() != existing ||
                blocks != editing?.blocks().orEmpty() ||
                remembered != editing?.remembered().orEmpty() ||
                outline != null ||
                date != originalDate ||
                notes != originalNotes ||
                rpe != originalRpe ||
                minutes != originalMinutes

    /** The most recent earlier (or same-day) sets of this exercise, never from this workout. */
    fun previous(history: List<StrengthSession>): List<StrengthSession.SetEntry> {
        val day = isoDateOrNull(date) ?: return emptyList()
        return history
            .asSequence()
            .filter {
                it.id() != editing?.id() &&
                    CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay() <=
                        day.toEpochDay()
            }
            .sortedByDescending { it.startedAt() }
            .mapNotNull { session ->
                session
                    .exercises()
                    .firstOrNull { ExerciseCatalog.sameDefinition(it.exercise(), exercise) }
                    ?.sets()
            }
            .firstOrNull()
            .orEmpty()
    }

    /** A changed weight unit converts what is typed; stored sets are always kilograms. */
    fun useUnit(unit: MassUnit) {
        if (enteredUnit == unit) return
        load =
            EntryNumbers.decimal(load)?.let {
                unit.fromKilograms(enteredUnit.toKilograms(it)).toString()
            } ?: load
        enteredUnit = unit
    }

    private fun typed(change: () -> Unit) {
        change()
        exerciseSaved = false
        dirty = true
    }

    fun enterLoad(value: String) = typed { load = value }

    fun enterMeasure(value: String) = typed { measure = value }

    fun enterMeasures(value: MeasureDraft) = typed { measures = value }

    /** 0.34: a machine effort recorded another way starts its own list of sets. */
    fun measureBy(profile: StrengthExercise.MeasurementProfile) {
        if (exercise.measurement() == profile) return
        if (sets.isNotEmpty() || pendingEntry) {
            setError = "Save or clear these sets before measuring another way."
            return
        }
        exercise = ExerciseMeasurements.recordedBy(exercise, profile)
        active = -1
        exerciseSaved = false
        clearEntry()
    }

    fun enterEffort(value: String) = typed { effort = value }

    fun chooseEffortScale(reserve: Boolean) = typed {
        rir = reserve
        effort = ""
    }

    fun markWarmUp(value: Boolean) = typed { warmUp = value }

    fun markDropSet(value: Boolean) = typed { dropSet = value }

    fun chooseLoadBasis(basis: ExerciseConventions.Load) = typed { loadBasis = basis.name }

    fun enterSetting(value: String) = typed { setting = value.take(40) }

    /** Another configuration has other weights, so a typed load never carries over to it. */
    fun chooseConfiguration(next: String?) {
        if (next == configuration) return
        if (configuration != null || editingSet != null) load = ""
        configuration = next
    }

    fun clearEntry() {
        setError = null
        load = ""
        measure = ""
        measures = MeasureDraft()
        effort = ""
        warmUp = false
        dropSet = false
        setDetails = false
        editingSet = null
        dirty = false
    }

    private fun readIntoEntry(set: StrengthSession.SetEntry, index: Int?, yards: Boolean) {
        setError = null
        load = if (profile.usesLoad()) enteredUnit.fromKilograms(set.kilograms()).toString() else ""
        measure =
            set.durationSeconds()?.toString()
                ?: set.distanceMetres()?.let { (it / metresPerUnit(yards)).toString() }
                ?: set.mainCalories()?.toString()
                ?: set.reps().toString()
        // An earlier effort's time or distance is never copied into a new one.
        measures =
            if (index == null) MeasureDraft.of(set.measures()).equipment()
            else MeasureDraft.of(set.measures(), yards)
        warmUp = index != null && set.warmUp()
        effort =
            if (index == null) ""
            else (set.repetitionsInReserve() ?: set.rpe())?.toString().orEmpty()
        if (index != null) rir = set.repetitionsInReserve() != null
        dropSet = index != null && set.dropSet()
        configuration = set.configuration()
        if (index != null) {
            setting = set.setting().orEmpty()
            loadBasis = set.loadBasis()?.name.orEmpty()
        } else {
            set.setting()?.let { setting = it }
            set.loadBasis()?.let { loadBasis = it.name }
        }
        setDetails = warmUp || effort.isNotEmpty() || dropSet
        editingSet = index
        dirty = index == null
    }

    fun editSet(index: Int, yards: Boolean) = readIntoEntry(sets[index], index, yards)

    /** Fills the entry from an earlier working set, for review before it is added. */
    fun fillFrom(set: StrengthSession.SetEntry, yards: Boolean) = readIntoEntry(set, null, yards)

    fun removeSet(index: Int) = changeSets(sets.filterIndexed { i, _ -> i != index })

    fun duplicateLastSet() = changeSets(sets + sets.last().copy(id = newId()))

    /** Copies an earlier workout's sets, each with an identity of its own. */
    fun copyAll(previous: List<StrengthSession.SetEntry>) {
        clearEntry()
        changeSets(previous.map { it.copy(id = newId()) })
        copied = true
    }

    private fun changeSets(next: List<StrengthSession.SetEntry>) {
        sets = next
        exerciseSaved = false
        notice = null
    }

    /** Adds the typed set, or updates the one being edited. False leaves [setError] to show. */
    fun commitSet(yards: Boolean): Boolean {
        val operation = editingSet
        try {
            val usingRir = rir && profile.usesReps()
            val effortValue = effort.takeIf { it.isNotBlank() }?.let(::typed)
            val original = operation?.let { sets[it] }
            val entered =
                StrengthSession.SetEntry.measured(
                    original?.id() ?: newId(),
                    if (profile.usesReps()) measure.toInt() else 0,
                    if (profile.usesLoad()) enteredUnit.toKilograms(typed(load)) else 0.0,
                    effortValue.takeUnless { usingRir },
                    warmUp,
                    if (profile.usesDuration()) StrengthMeasurementPolicy.seconds(measure)
                    else null,
                    if (profile.usesDistance()) typed(measure) * metresPerUnit(yards) else null,
                    effortValue.takeIf { usingRir },
                    (if (profile.usesCalories()) measures.copy(calories = measure) else measures)
                        .parse(exercise, yards),
                )
            val basis = ExerciseConventions.Load.entries.firstOrNull { it.name == loadBasis }
            // Editing keeps the basis a set was entered with (none for older sets); a new set is
            // stamped with the conventions it is entered under.
            val pending =
                if (original != null)
                    SetDetailsPolicy.edit(
                        exercise.id(),
                        entered,
                        original,
                        setting,
                        dropSet,
                        basis,
                        configuration,
                    )
                else
                    SetDetailsPolicy.stamp(
                        exercise.id(),
                        entered,
                        setting,
                        dropSet,
                        basis,
                        configuration,
                    )
            val revised =
                if (operation == null) sets + pending
                else sets.mapIndexed { i, set -> if (i == operation) pending else set }
            StrengthSession.ExerciseSets(exercise, revised)
            changeSets(revised)
            // The next effort has its own time and distance; only the equipment carries over.
            measures = measures.equipment()
            dirty = false
            editingSet = null
            setError = null
            return true
        } catch (_: NumberFormatException) {
            setError = "Enter a number for each set measurement."
        } catch (e: IllegalArgumentException) {
            setError = e.message ?: "Check the set measurements and effort."
        }
        return false
    }

    private fun draftGroups(): List<StrengthSession.ExerciseSets> =
        when {
            active >= 0 && sets.isEmpty() -> groups.filterIndexed { i, _ -> i != active }
            active >= 0 ->
                groups.mapIndexed { i, group ->
                    if (i == active) StrengthSession.ExerciseSets(exercise, sets) else group
                }
            sets.isNotEmpty() -> groups + StrengthSession.ExerciseSets(exercise, sets)
            else -> groups
        }

    fun saveExercise(yards: Boolean): Boolean {
        if (pendingEntry && !commitSet(yards)) return false
        if (sets.isEmpty()) {
            setError = "Add at least one set for this exercise."
            return false
        }
        keepExercise("${exercise.name()} saved to workout draft.")
        return true
    }

    private fun keepExercise(text: String) {
        groups = draftGroups()
        if (active < 0) active = groups.lastIndex
        exerciseSaved = true
        notice = text
    }

    /** True when choosing another exercise would lose sets not yet kept in the draft. */
    val switchNeedsChoice: Boolean
        get() = pendingEntry || (sets.isNotEmpty() && !exerciseSaved)

    /** The exercise already open; the caller has nothing to switch. */
    fun alreadyOpen(index: Int): Boolean =
        (index >= 0 && index == active).also {
            if (it) notice = "You are editing ${exercise.name()}."
        }

    /** Opens a kept exercise by [index], or starts [id] as another one. */
    fun openExercise(id: String, index: Int = -1) {
        exercise = groups.getOrNull(index)?.exercise() ?: definition(id) ?: return
        active = index
        configuration = null
        sets = groups.getOrNull(index)?.sets().orEmpty()
        clearEntry()
        copied = false
        exerciseSaved = index >= 0
        notice = null
    }

    fun removeExercise(index: Int) {
        groups = groups.filterIndexed { i, _ -> i != index }
        if (active == index) {
            active = -1
            sets = emptyList()
            exerciseSaved = false
            notice = null
            clearEntry()
        } else if (active > index) active--
    }

    /** True when Finish must first ask whether the exercise on screen belongs in the workout. */
    val finishNeedsChoice: Boolean
        get() = !exerciseSaved && (sets.isNotEmpty() || pendingEntry)

    fun includeExercise(yards: Boolean) {
        if (pendingEntry && !commitSet(yards)) return
        if (sets.isNotEmpty())
            keepExercise("Exercise included. Select Finish workout to save the session.")
    }

    /** The reviewed workout, or an [IllegalArgumentException] saying what to correct. */
    fun finish(workoutId: String, now: Instant, zone: LocalZone): StrengthSession {
        require(!pendingEntry) { "Add, update or clear the current set before saving." }
        val kept = draftGroups()
        require(kept.isNotEmpty() || remembered.isNotEmpty() || imported) {
            "Add at least one completed set."
        }
        val day = requireNotNull(isoDateOrNull(date)) { "Choose a valid session date." }
        val timing = HistoricalStrengthTiming.resolve(day, minutes, editing, now, zone)
        val sessionEffort =
            rpe.takeIf { it.isNotBlank() }
                ?.let {
                    requireNotNull(EntryNumbers.decimal(it)) {
                        "Enter the session RPE as a number from 0 to 10."
                    }
                }
        return StrengthSession(
            workoutId,
            timing.start,
            timing.offset,
            timing.duration,
            sessionEffort,
            notes,
            kept,
            reconciledBlocks(),
            remembered,
        )
    }

    fun snapshot() =
        HistoricalLogDraft.Snapshot(
            date,
            minutes,
            notes,
            groups,
            exercise,
            sets,
            rpe,
            active,
            exerciseSaved,
            if (!pendingEntry) emptyMap()
            else
                mapOf(
                    "load" to load,
                    "unit" to enteredUnit.name,
                    "measure" to measure,
                    "effort" to effort,
                    "measures" to measures.strings().joinToString("\n"),
                    "rir" to rir.toString(),
                    "warmUp" to warmUp.toString(),
                    "dropSet" to dropSet.toString(),
                    "setting" to setting,
                    "loadBasis" to loadBasis,
                    "configuration" to configuration.orEmpty(),
                    "editing" to editingSet?.toString().orEmpty(),
                    "dirty" to dirty.toString(),
                ),
            blocks,
            remembered,
            outline,
            skipped,
        )

    fun restore(saved: HistoricalLogDraft.Snapshot) {
        date = saved.date
        minutes = saved.minutes
        notes = saved.notes
        rpe = saved.rpe
        groups = saved.groups
        blocks = saved.blocks
        remembered = saved.remembered
        outline = saved.outline
        skipped = saved.skipped
        released = emptySet()
        val current = saved.current
        exercise = current ?: definition(exercise.id()) ?: exercises.first()
        active = saved.active.takeIf { current != null && it in groups.indices } ?: -1
        sets = if (current == null) emptyList() else saved.currentSets
        exerciseSaved = saved.exerciseSaved && active >= 0
        val entry = saved.entry
        if (current == null || entry.isEmpty()) return clearEntry()
        load = entry["load"].orEmpty()
        enteredUnit = MassUnit.entries.firstOrNull { it.name == entry["unit"] } ?: enteredUnit
        measure = entry["measure"].orEmpty()
        effort = entry["effort"].orEmpty()
        measures = MeasureDraft.of(entry["measures"].orEmpty().split("\n"))
        rir = entry["rir"] == "true"
        warmUp = entry["warmUp"] == "true"
        dropSet = entry["dropSet"] == "true"
        setting = entry["setting"].orEmpty()
        loadBasis = entry["loadBasis"].orEmpty()
        configuration = entry["configuration"]?.ifEmpty { null }
        editingSet = entry["editing"]?.toIntOrNull()?.takeIf { it in sets.indices }
        dirty = entry["dirty"] == "true"
        setDetails = warmUp || effort.isNotEmpty() || dropSet
    }

    /** Back to the saved workout, or to an empty one. */
    fun reset() {
        restore(
            HistoricalLogDraft.Snapshot(
                originalDate,
                originalMinutes,
                originalNotes,
                existing,
                existing.firstOrNull()?.exercise() ?: exercises.first(),
                existing.firstOrNull()?.sets().orEmpty(),
                originalRpe,
                if (existing.isEmpty()) -1 else 0,
                existing.isNotEmpty(),
                blocks = editing?.blocks().orEmpty(),
                remembered = editing?.remembered().orEmpty(),
            )
        )
        notice = null
        copied = false
    }

    companion object {
        private const val METRES_PER_YARD = 0.9144

        private fun metresPerUnit(yards: Boolean) = if (yards) METRES_PER_YARD else 1.0

        /** Saved-instance state in the same form as the stored draft. */
        fun saver(create: () -> HistoricalStrengthForm): Saver<HistoricalStrengthForm, Any> =
            Saver(
                save = { form ->
                    val store = Values()
                    HistoricalLogDraft(store, form.editing?.id()).write(form.snapshot())
                    ArrayList(store.values.flatMap { listOf(it.key, it.value) })
                },
                restore = { saved ->
                    val store = Values()
                    (saved as List<*>).filterIsInstance<String>().chunked(2).forEach {
                        store.values[it[0]] = it[1]
                    }
                    create().also { form ->
                        HistoricalLogDraft(store, form.editing?.id())
                            .read(form.definitions())
                            ?.let(form::restore)
                    }
                },
            )

        private class Values : GymNowRetainedState {
            val values = linkedMapOf<String, String>()

            override fun get(key: String): Any? = values[key]

            override fun set(key: String, value: Any?) {
                if (value is String) values[key] = value else values.remove(key)
            }

            override fun remove(key: String) {
                values.remove(key)
            }

            override fun strings(key: String): List<String>? = null
        }
    }

    /** Definitions as this workout recorded them first, then the current library. */
    fun definitions() = existing.map { it.exercise() } + exercises
}

/** A typed number, comma decimals included; the caller reports what cannot be read. */
private fun typed(text: String): Double =
    EntryNumbers.decimal(text) ?: throw NumberFormatException(text)
