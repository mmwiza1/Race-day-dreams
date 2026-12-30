package org.racedaydreams.coach.health

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.health.workouts.GymWorkoutImport
import org.racedaydreams.storage.SqliteImportedWorkouts

data class GymImportState(
    val loaded: Boolean = false,
    val busy: Boolean = false,
    /** The health app exists on this phone and can be used. */
    val available: Boolean = false,
    /** The person chose to import gym workouts. */
    val on: Boolean = false,
    val access: HealthAccess = HealthAccess.NOT_ALLOWED,
    val measures: Map<WorkoutMeasures.Kind, HealthAccess> = emptyMap(),
    val progress: WorkoutImportState? = null,
    /** Newest first, including those taken out of the history. */
    val workouts: List<ImportedWorkout> = emptyList(),
    /** Imports that count as training. */
    val counted: Set<String> = emptySet(),
    val questions: List<TwinQuestion> = emptyList(),
    val failed: String? = null,
) {
    val connected: Boolean
        get() = on && (access == HealthAccess.ALLOWED || access == HealthAccess.HIDDEN)

    fun workout(id: String): ImportedWorkout? = workouts.firstOrNull { it.id == id }
}

/** 0.42: gym workouts from the health app, on both phones. Off until the person turns it on. */
class SharedGymImportCoordinator(
    private val store: SqliteImportedWorkouts,
    private val import: GymWorkoutImport,
    private val isOn: () -> Boolean,
    private val setOn: (Boolean) -> Unit,
    private val available: () -> Boolean,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
    /** After any change, so that history and coaching show the same workouts. */
    private val changed: () -> Unit = {},
    /** False after all app data was deleted, until the person asks for an import again. */
    private val automatic: () -> Boolean = { true },
    private val asked: () -> Unit = {},
) {
    private val mutable = MutableStateFlow(GymImportState())
    val state: StateFlow<GymImportState> = mutable.asStateFlow()
    private var active: Job? = null

    /** Reads only what is already saved on the phone. */
    fun refresh() {
        scope.launch { load() }
    }

    /** Opening the app checks at most once an hour, or sooner after an interrupted import. */
    fun foreground() {
        if (automatic()) start("foreground", false) { !recent(it) }
    }

    /** Also after the permission question: whatever was allowed is used, nothing is demanded. */
    fun turnOn() {
        asked()
        scope.launch {
            withContext(io) { setOn(true) }
            start("permission", false) { true }
        }
    }

    /** Stops importing. The copies stay unless [forget] is chosen as well. */
    fun turnOff(forget: Boolean) {
        scope.launch {
            active?.cancelAndJoin()
            withContext(io) {
                setOn(false)
                if (forget) store.forget()
            }
            load()
            if (forget) changed()
        }
    }

    fun sync(readAgain: Boolean = false) {
        asked()
        start("manual", readAgain) { true }
    }

    fun answer(id: String, answers: ImportedAnswers) {
        scope.launch {
            val failure =
                withContext(io) {
                    try {
                        store.answer(id, answers)
                        null
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        "Could not save your answer. Nothing was changed. Try again."
                    }
                }
            load()
            mutable.update { it.copy(failed = failure) }
            if (failure == null) changed()
        }
    }

    private fun recent(state: WorkoutImportState?): Boolean {
        if (state == null) return false
        val again =
            if (state.outcome == HealthImportOutcome.FAILED || state.failure != null) RETRY_MINUTES
            else AUTOMATIC_MINUTES
        return now().getEpochSecond() - state.lastAttempt.getEpochSecond() in 0 until again * 60
    }

    private fun start(trigger: String, readAgain: Boolean, due: (WorkoutImportState?) -> Boolean) {
        if (active?.isActive == true) return
        active =
            scope.launch {
                load()
                val current = mutable.value
                if (!current.available || !current.on || !due(current.progress)) return@launch
                val before = current.workouts
                mutable.update { it.copy(busy = true) }
                try {
                    withContext(io) { import.run(readAgain, trigger) }
                } finally {
                    mutable.update { it.copy(busy = false) }
                }
                load()
                if (mutable.value.workouts != before) changed()
            }
    }

    private suspend fun load() {
        val next =
            withContext(io) {
                val usable = available()
                val on = isOn()
                val workouts = store.all()
                val reading = if (workouts.isEmpty()) null else store.reading(workouts)
                GymImportState(
                    loaded = true,
                    available = usable,
                    on = on,
                    access =
                        if (usable) quietly(HealthAccess.NOT_ALLOWED) { import.access() }
                        else HealthAccess.UNSUPPORTED,
                    measures =
                        if (usable) quietly(emptyMap()) { import.measures() } else emptyMap(),
                    progress = store.state(),
                    workouts = workouts,
                    counted = reading?.counted.orEmpty(),
                    questions = reading?.questions.orEmpty(),
                )
            }
        mutable.update { next.copy(busy = it.busy) }
    }

    private suspend fun <T> quietly(otherwise: T, read: suspend () -> T): T =
        try {
            read()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            otherwise
        }

    companion object {
        const val AUTOMATIC_MINUTES = 60L
        const val RETRY_MINUTES = 2L
    }
}
