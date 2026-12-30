package org.racedaydreams.coach.health

import kotlinx.coroutines.CoroutineScope
import org.racedaydreams.domain.health.HealthExportKind
import org.racedaydreams.domain.health.HealthMeasure
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.health.signals.HealthKitExportTarget
import org.racedaydreams.health.signals.HealthKitSignalSource
import org.racedaydreams.health.signals.HealthSignalImport
import org.racedaydreams.health.workouts.GymWorkoutImport
import org.racedaydreams.health.workouts.HealthKitGymSource
import org.racedaydreams.storage.DiagnosticReportSections
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteHealthExports
import org.racedaydreams.storage.SqliteHealthSignals
import org.racedaydreams.storage.SqliteImportedWorkouts
import platform.Foundation.NSUserDefaults
import platform.HealthKit.HKHealthStore

/** The optional Apple Health readings: what the person asked for, and the shared import. */
class AppleHealthSignals(
    database: SqlDatabase,
    scope: CoroutineScope,
    now: () -> Instant,
    ownBundleIdentifier: String,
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

    private val gymStore = SqliteImportedWorkouts(database)
    private val gymSource =
        HealthKitGymSource(ownBundleIdentifier, now, { preferences.boolForKey(GYM_KEY) })
    /** Opt-in: gym workouts recorded by a watch or another app (0.42). */
    val gym =
        SharedGymImportCoordinator(
            gymStore,
            GymWorkoutImport(gymSource, gymStore, now, LocalZone.SYSTEM),
            { preferences.boolForKey(GYM_KEY) },
            { preferences.setBool(it, GYM_KEY) },
            { HKHealthStore.isHealthDataAvailable() },
            scope,
            now,
            changed = imported,
        )

    suspend fun chooseGym() {
        gymSource.requestAccess()
        gym.turnOn()
    }

    private val exports = SqliteHealthExports(database, now)
    private val target = HealthKitExportTarget()
    /** Opt-in: finished workouts added to Apple Health, corrected and removed with this app. */
    val export =
        SharedHealthExportCoordinator(
            exports,
            target,
            { preferences.stringForKey(EXPORT_KEY) },
            { preferences.setObject(it, EXPORT_KEY) },
            { HKHealthStore.isHealthDataAvailable() },
            scope,
            now,
        )

    suspend fun chooseExport(kinds: Set<HealthExportKind>) {
        target.requestAccess(kinds)
        export.choose(kinds)
    }

    /** For the diagnostic report: counts, times and categories only. */
    fun diagnostics() =
        DiagnosticReportSections.healthReadings(store.states(), exports.records(), gymStore)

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
        const val GYM_KEY = "healthkit.gym"
        const val KEY = "healthkit.signals"
        const val EXPORT_KEY = "healthkit.export"
    }
}
