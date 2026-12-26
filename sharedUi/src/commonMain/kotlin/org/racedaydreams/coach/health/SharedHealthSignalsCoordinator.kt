package org.racedaydreams.coach.health

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.health.signals.HealthSignalImport

data class HealthSignalsState(
    val loaded: Boolean = false,
    val busy: Boolean = false,
    /** The health app exists on this phone and can be used. */
    val available: Boolean = false,
    val today: LocalDate? = null,
    /** The last 400 days. */
    val readings: List<HealthReading> = emptyList(),
    val imports: Map<HealthMeasure, HealthImportState> = emptyMap(),
    val access: Map<HealthMeasure, HealthAccess> = emptyMap(),
) {
    /** Turned on for this app; on an iPhone that is what was asked for, not what was allowed. */
    val connected: Set<HealthMeasure>
        get() = access.filterValues { it == HealthAccess.ALLOWED || it == HealthAccess.HIDDEN }.keys
}

/** Owns the optional readings on both platforms. Runs are imported elsewhere and never wait. */
class SharedHealthSignalsCoordinator(
    private val store: HealthSignalStore,
    importer: (HealthSignalStore) -> HealthSignalImport,
    private val available: () -> Boolean,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val zone: LocalZone,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
    /** After an import, so that coaching reads the same readings. */
    private val imported: () -> Unit = {},
    /** False after all app data was deleted, until the person asks for readings again. */
    private val automatic: () -> Boolean = { true },
    private val asked: () -> Unit = {},
) {
    private val import = importer(store)
    private val mutable = MutableStateFlow(HealthSignalsState())
    val state: StateFlow<HealthSignalsState> = mutable.asStateFlow()
    val measures: List<HealthMeasure> = import.measures
    private var active: Job? = null

    /** Reads only what is already saved on the phone. */
    fun refresh() {
        scope.launch { load() }
    }

    /** Opening the app checks at most every [AUTOMATIC_MINUTES]; nothing runs in the background. */
    fun foreground() {
        if (automatic()) start("foreground", false) { it.values.none(::recent) }
    }

    /** After choosing measures: an earlier check, however recent, did not include them. */
    fun accessChanged() {
        asked()
        start("permission", false) { true }
    }

    fun sync(readAgain: Boolean = false) {
        asked()
        start("manual", readAgain) { true }
    }

    /** Deletes this app's copy of measures that are no longer turned on. */
    fun forgetTurnedOff() {
        scope.launch {
            val connected = withContext(io) { access() }.let(::connected)
            withContext(io) {
                for (measure in HealthMeasure.entries) if (measure !in connected)
                    store.forget(measure)
            }
            load()
        }
    }

    private fun recent(state: HealthImportState): Boolean =
        now().getEpochSecond() - state.lastAttempt.getEpochSecond() in
            0 until AUTOMATIC_MINUTES * 60

    private fun start(
        trigger: String,
        readAgain: Boolean,
        due: (Map<HealthMeasure, HealthImportState>) -> Boolean,
    ) {
        if (active?.isActive == true) return
        active =
            scope.launch {
                load()
                val current = mutable.value
                if (!current.available || current.connected.isEmpty() || !due(current.imports))
                    return@launch
                mutable.update { it.copy(busy = true) }
                try {
                    withContext(io) { import.run(measures.toSet(), readAgain, trigger) }
                } finally {
                    mutable.update { it.copy(busy = false) }
                }
                load()
                imported()
            }
    }

    private suspend fun access(): Map<HealthMeasure, HealthAccess> =
        measures.associateWith {
            try {
                import.access(it)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                HealthAccess.NOT_ALLOWED
            }
        }

    private fun connected(access: Map<HealthMeasure, HealthAccess>) =
        access.filterValues { it == HealthAccess.ALLOWED || it == HealthAccess.HIDDEN }.keys

    private suspend fun load() {
        val at = now()
        val today = CalendarDates.atOffset(at, zone.offsetAt(at))
        val next =
            withContext(io) {
                val usable = available()
                HealthSignalsState(
                    loaded = true,
                    available = usable,
                    today = today,
                    readings =
                        store.readings(today.minusDays(HealthSignalImport.HISTORY_DAYS), today),
                    imports = store.states().associateBy { it.measure },
                    access = if (usable) access() else emptyMap(),
                )
            }
        mutable.update { next.copy(busy = it.busy) }
    }

    companion object {
        const val AUTOMATIC_MINUTES = 60L
    }
}
