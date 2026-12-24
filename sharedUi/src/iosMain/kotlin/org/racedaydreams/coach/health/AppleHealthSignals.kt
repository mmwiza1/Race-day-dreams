package org.racedaydreams.coach.health

import kotlinx.coroutines.CoroutineScope
import org.racedaydreams.domain.health.HealthMeasure
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.health.signals.HealthKitSignalSource
import org.racedaydreams.health.signals.HealthSignalImport
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteHealthSignals
import platform.Foundation.NSUserDefaults
import platform.HealthKit.HKHealthStore

/** The optional Apple Health readings: what the person asked for, and the shared import. */
class AppleHealthSignals(
    database: SqlDatabase,
    scope: CoroutineScope,
    now: () -> Instant,
    imported: () -> Unit,
) {
    private val preferences = NSUserDefaults.standardUserDefaults
    private val store = SqliteHealthSignals(database)
    private val source = HealthKitSignalSource(now, ::asked)
    val coordinator =
        SharedHealthSignalsCoordinator(
            store,
            { HealthSignalImport(source, it, now, LocalZone.SYSTEM) },
            { HKHealthStore.isHealthDataAvailable() },
            scope,
            now,
            LocalZone.SYSTEM,
            imported = imported,
        )

    /** Kept on this iPhone only: a restored backup must ask Apple Health again. */
    fun asked(): Set<HealthMeasure> {
        val names = preferences.stringForKey(KEY)?.split(',').orEmpty().toSet()
        return HealthMeasure.entries.filter { it.name in names }.toSet()
    }

    suspend fun choose(chosen: Set<HealthMeasure>) {
        source.requestAccess(chosen - asked())
        preferences.setObject(chosen.joinToString(",") { it.name }, KEY)
        coordinator.accessChanged()
    }

    fun recent(today: LocalDate) = store.recent(today)

    private companion object {
        const val KEY = "healthkit.signals"
    }
}
