package org.racedaydreams.coach.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.diagnostics.*
import org.racedaydreams.domain.preparation.PreparationDiscipline
import org.racedaydreams.domain.preparation.PreparationPreference
import org.racedaydreams.domain.preparation.PreparationPreferences
import org.racedaydreams.domain.preparation.PreparationProgress
import org.racedaydreams.domain.preparation.PreparationProgressStore
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.time.Instant

/**
 * Owns the global preparation preference and running preparation progress (0.26 Part 9E). Both live
 * in the existing settings table, so they are already part of backups. All reads and writes run on
 * the IO dispatcher; screens only observe [preference] and call [load]/[save].
 *
 * Strength progress belongs to the Gym Now coordinator, which ties it to the live workout.
 */
class PreparationSettingsCoordinator(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    /** The application clock, used to read recent history for the running context. */
    val now: () -> Instant,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
) {
    private val mutex = Mutex()
    private val mutablePreference = MutableStateFlow<PreparationPreference?>(null)
    val preference: StateFlow<PreparationPreference?> = mutablePreference.asStateFlow()

    fun refresh() {
        attempt("read") {
            mutablePreference.value = withContext(io) { PreparationPreferences.read(settings) }
        }
    }

    fun setPreference(value: PreparationPreference) {
        mutablePreference.value = value
        attempt("save_preference") {
            withContext(io) { mutex.withLock { PreparationPreferences.write(settings, value) } }
        }
    }

    /**
     * Reads the preference and this workout's running progress; other workouts' progress is
     * ignored.
     */
    suspend fun load(workoutKey: String): Pair<PreparationPreference, PreparationProgress> =
        withContext(io) {
            mutex.withLock {
                val preference = PreparationPreferences.read(settings)
                mutablePreference.value = preference
                preference to
                    PreparationProgressStore.read(
                        settings,
                        PreparationDiscipline.RUNNING,
                        workoutKey,
                    )
            }
        }

    fun save(progress: PreparationProgress) {
        attempt("save_progress") {
            withContext(io) {
                mutex.withLock { PreparationProgressStore.write(settings, progress) }
            }
        }
    }

    /**
     * Keeps running progress only for a workout that can still be run ([liveKeys]); a completed,
     * removed or past workout's progress is dropped. Bounded: at most one record exists.
     */
    fun cleanup(liveKeys: Set<String>) {
        attempt("tidy") {
            withContext(io) {
                mutex.withLock {
                    PreparationProgressStore.clearUnless(
                        settings,
                        PreparationDiscipline.RUNNING,
                        liveKeys,
                    )
                }
            }
        }
    }

    /**
     * These are conveniences that run behind the screens. The database can close under them while
     * the app's data is being reset, so a failure is recorded and must never end the app.
     */
    private fun attempt(stage: String, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Diagnostics.record(
                    DiagnosticSubsystem.PREPARATION,
                    "settings",
                    DiagnosticOutcome.FAILED,
                    stage = stage,
                    error = error,
                )
            }
        }
    }
}
