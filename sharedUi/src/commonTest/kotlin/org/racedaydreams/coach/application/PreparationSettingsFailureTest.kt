package org.racedaydreams.coach.application

import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.domain.preparation.PreparationPreference
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.time.Instants

class PreparationSettingsFailureTest {
    /** What a reader sees when the app's data is being reset (0.31 release CI, Android 16). */
    private object Closed : SettingsRepository {
        private fun closed(): Nothing = throw IllegalStateException("connection pool closed")

        override fun getSetting(key: String): String? = closed()

        override fun putSetting(key: String, value: String): Unit = closed()

        override fun removeSetting(key: String): Unit = closed()
    }

    @Test
    fun aClosedDatabaseNeverEndsTheApp() {
        var escaped: Throwable? = null
        val scope =
            CoroutineScope(
                SupervisorJob() +
                    Dispatchers.Unconfined +
                    CoroutineExceptionHandler { _, error -> escaped = error }
            )
        val model =
            PreparationSettingsCoordinator(
                Closed,
                scope,
                { Instants.ofEpochSecond(0) },
                Dispatchers.Unconfined,
            )
        model.refresh()
        model.cleanup(setOf("run"))
        model.setPreference(PreparationPreference.entries.first())
        assertNull(escaped)
        scope.cancel()
    }
}
