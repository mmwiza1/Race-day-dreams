package org.racedaydreams.coach.journeys

import androidx.compose.ui.graphics.Path
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.journeys.*
import org.racedaydreams.domain.support.DreamBasemap
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.storage.*

/** The offline city map under a course, prepared by each phone; null when it cannot be read. */
typealias CityMap = suspend (basemapId: String) -> Map<DreamBasemap.Kind, Path>?

/** 0.44: virtual journeys, read and changed the same way on both phones. */
class Journeys(
    database: SqlDatabase,
    private val scope: CoroutineScope,
    now: () -> Instant,
    private val newId: () -> String,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
) {
    data class State(
        val journeys: List<JourneyProgress> = emptyList(),
        val loaded: Boolean = false,
        val busy: Boolean = false,
        val error: String? = null,
    ) {
        fun of(id: String): JourneyProgress? = journeys.firstOrNull { it.journey.id == id }

        val main: JourneyProgress?
            get() = journeys.firstOrNull { it.journey.primary }
    }

    private val store = SqliteDreamJourneys(database, now)
    private val mutable = MutableStateFlow(State())
    val state: StateFlow<State> = mutable.asStateFlow()

    /** Reads the runs again, so that a new or corrected run shows. */
    fun reload() = change { store.progress() }

    fun begin(routeId: String, start: Boolean, done: (String) -> Unit) {
        val id = newId()
        change({ done(id) }) { store.create(id, routeId, start) }
    }

    fun start(id: String) = change { store.start(id) }

    fun pause(id: String) = change { store.pause(id) }

    fun resume(id: String) = change { store.resume(id) }

    fun carryOn(id: String) = change { store.carryOn(id) }

    fun archive(id: String) = change { store.archive(id) }

    fun unarchive(id: String) = change { store.unarchive(id) }

    fun primary(id: String) = change { store.primary(id) }

    fun automatic(id: String, value: Boolean) = change { store.automatic(id, value) }

    fun remove(id: String, done: () -> Unit) = change(done) { store.remove(id) }

    fun include(id: String, activityId: String, move: Boolean, done: () -> Unit = {}) =
        change(done) { store.include(id, activityId, move) }

    fun exclude(id: String, activityId: String, done: () -> Unit = {}) =
        change(done) { store.exclude(id, activityId) }

    fun clearError() = mutable.update { it.copy(error = null) }

    /** Runs that could be added; null when they cannot be read. */
    suspend fun available(id: String): List<SqliteDreamJourneys.Available>? =
        withContext(io) {
            try {
                store.available(id, MOST_OFFERED)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }

    private fun change(done: () -> Unit = {}, work: () -> List<JourneyProgress>) {
        mutable.update { it.copy(busy = true) }
        scope.launch {
            try {
                val journeys = withContext(io) { work() }
                mutable.value = State(journeys, loaded = true)
                done()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (problem: IllegalArgumentException) {
                mutable.update { it.copy(busy = false, error = problem.message) }
            } catch (_: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error = "Your journeys could not be read or saved. Your runs are safe.",
                    )
                }
            }
        }
    }

    companion object {
        const val MOST_OFFERED = 100
    }
}
