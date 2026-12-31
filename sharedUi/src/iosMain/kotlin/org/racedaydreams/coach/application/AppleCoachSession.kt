package org.racedaydreams.coach.application

import kotlinx.coroutines.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import org.racedaydreams.coach.body.SharedBodyMeasurementsCoordinator
import org.racedaydreams.coach.documents.AppleBackupDocuments
import org.racedaydreams.coach.health.AppleHealthGateway
import org.racedaydreams.coach.health.AppleHealthSignals
import org.racedaydreams.coach.reminders.AppleCoachReminders
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.Offsets
import org.racedaydreams.health.HealthAvailability
import org.racedaydreams.health.body.BodyMetric
import org.racedaydreams.health.body.BodyReadWindow
import org.racedaydreams.recording.AppleRecordingClock
import org.racedaydreams.recording.AppleRunRecorder
import org.racedaydreams.recording.SqliteRecordingStageRepository
import org.racedaydreams.reminders.KotlinxReminderCalendar
import org.racedaydreams.storage.*
import platform.Foundation.NSThread
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/** The app owns one database and one scope across navigation and scene changes. */
class AppleCoachSession<File>
private constructor(
    private val database: AppleSqliteDatabase,
    private val owner: CompletableJob,
    val services: SharedCoachApplicationServices<File>,
    val health: AppleHealthGateway,
    val healthSignals: AppleHealthSignals,
    val body: SharedBodyMeasurementsCoordinator,
    val activities: SqliteActivities,
    val recording: AppleRunRecorder,
    val gym: SharedGymNowCoordinator,
    val programming: SqliteStrengthProgramming,
    val authoring: SharedStrengthProgrammeCoordinator,
    val generation: SharedStrengthGenerationCoordinator,
    val trainingRecovery: SharedTrainingRecoveryCoordinator,
    val achievements: SharedAchievementsCoordinator,
    val reminders: AppleCoachReminders,
    val platform: AppleCoachPlatform<File>,
    val backupDocuments: AppleBackupDocuments,
    val raceChecklist: SqliteRaceChecklist,
    val runningSupport: SqliteRunningSupportArchives,
    val bouldering: org.racedaydreams.coach.climbing.SharedBoulderingCoordinator,
    val goalDraft: GoalDraftCoordinator,
) {
    private var closed = false

    suspend fun close() {
        check(NSThread.isMainThread)
        if (closed) return
        closed = true
        withContext(NonCancellable) {
            owner.cancelAndJoin()
            withContext(applicationIoDispatcher()) { database.close() }
        }
    }

    companion object {
        suspend fun <File> open(
            path: String,
            bundleIdentifier: String,
            readWindow: () -> BodyReadWindow,
            selectedWorkouts: () -> Boolean,
            selectedBodyMetrics: () -> Set<BodyMetric>,
            documents: (LocalBackupOperations) -> SettingsPlatform<File>,
            shortDate: (LocalDate) -> String,
        ): AppleCoachSession<File> {
            check(NSThread.isMainThread)
            val io = applicationIoDispatcher()
            var opened: AppleSqliteDatabase? = null
            val owner = SupervisorJob()
            try {
                withContext(io) { opened = AppleApplicationDatabase.open(path) }
                val database = checkNotNull(opened)
                val scope = CoroutineScope(owner + Dispatchers.Main.immediate)
                val now = AppleRecordingClock::now
                if (isUiTestLaunch()) withContext(io) { importForUiTest(database, now()) }
                val newId = { NSUUID().UUIDString }
                val today = {
                    KotlinxReminderCalendar.at(now(), TimeZone.currentSystemDefault().id).date
                }
                val activities = SqliteActivities(database, now)
                val health =
                    AppleHealthGateway(
                        database,
                        activities,
                        bundleIdentifier,
                        readWindow,
                        selectedWorkouts,
                        selectedBodyMetrics,
                        now,
                        newId,
                    )
                // Coaching reads the same readings; the services that refresh it are built below.
                var readingsImported = {}
                val healthSignals =
                    AppleHealthSignals(database, scope, now, bundleIdentifier) {
                        readingsImported()
                    }
                val body =
                    SharedBodyMeasurementsCoordinator(
                        SqliteBodyMeasurements(database, now, newId),
                        SqlitePrimaryFocus(SqliteSettings(database))::load,
                        { health.availability() == HealthAvailability.AVAILABLE },
                        health::grantedPermissions,
                        { health.syncBodyMeasurements().message },
                        scope,
                        now,
                        { at ->
                            val instant =
                                kotlinx.datetime.Instant.fromEpochSeconds(
                                    at.getEpochSecond(),
                                    at.getNano(),
                                )
                            Offsets.ofTotalSeconds(
                                TimeZone.currentSystemDefault().offsetAt(instant).totalSeconds
                            )
                        },
                        newId,
                    )
                val runningSupport = SqliteRunningSupportArchives(database)
                val recording =
                    AppleRunRecorder(
                        SqliteRecordingStageRepository(database, now, newId),
                        scope,
                        io,
                        newId,
                        runningSupport::recordingOrigin,
                    )
                val reminders = AppleCoachReminders(database, io)
                val exports = LocalBackupOperations(database, now, newId)
                val backupDocuments = AppleBackupDocuments(exports, io)
                val platform =
                    AppleCoachPlatform(
                        scope,
                        health,
                        recording,
                        reminders,
                        readWindow,
                        documents(exports),
                        shortDate,
                    )
                val programming = SqliteStrengthProgramming(database, now, today)
                val coaching =
                    SqliteCoachingRepository(
                        database,
                        now,
                        newId,
                        PortableLegacyStrengthFingerprint,
                    )
                val gym = appleGymCoordinator(database, scope, programming, coaching, newId)
                val defaults = NSUserDefaults.standardUserDefaults
                val executions =
                    SqliteGymExecutions(database, now, PortableLegacyStrengthFingerprint)
                val authoring =
                    SharedStrengthProgrammeCoordinator(
                        database,
                        programming,
                        coaching,
                        executions::recentActual,
                        scope,
                        { defaults.stringForKey("strength.manual.draft") },
                        { defaults.setObject(it, "strength.manual.draft") },
                        now,
                        today,
                        newId,
                    )
                val concrete = SqliteConcreteStrengthProgrammes(database, now, today)
                val generation =
                    SharedStrengthGenerationCoordinator(
                        database,
                        concrete,
                        programming,
                        coaching,
                        executions,
                        executions::recentActual,
                        scope,
                        { defaults.stringForKey("strength.concrete.draft") },
                        { defaults.setObject(it, "strength.concrete.draft") },
                        now,
                        today,
                        newId,
                    )
                val trainingRecovery =
                    SharedTrainingRecoveryCoordinator(
                        programming,
                        concrete,
                        executions,
                        coaching,
                        activities,
                        healthSignals::recent,
                        SqlitePrimaryFocus(SqliteSettings(database))::load,
                        scope,
                        now,
                        { at ->
                            val instant =
                                kotlinx.datetime.Instant.fromEpochSeconds(
                                    at.getEpochSecond(),
                                    at.getNano(),
                                )
                            Offsets.ofTotalSeconds(
                                TimeZone.currentSystemDefault().offsetAt(instant).totalSeconds
                            )
                        },
                        newId,
                    )
                var goalDraft: GoalDraftCoordinator? = null
                val services =
                    SharedCoachApplicationServices(
                        database,
                        scope,
                        { goalDraft?.retained },
                        CoachRepositories(
                            activities,
                            SqliteResults(database),
                            SqliteShoes(database),
                            SqliteBaselines(database, now),
                            SqliteSettings(database),
                            SqlitePlannedWorkouts(database),
                            coaching,
                            programming,
                        ),
                        platform.bindings(),
                        now,
                        today,
                        newId,
                    )
                val draft = GoalDraftCoordinator(scope, services.operations, services.profile)
                goalDraft = draft
                readingsImported = { services.operations.refresh() }
                healthSignals.export.follow(services.operations.state)
                recording.restoreInterrupted()
                services.operations.refresh()
                return AppleCoachSession(
                    database,
                    owner,
                    services,
                    health,
                    healthSignals,
                    body,
                    activities,
                    recording,
                    gym,
                    programming,
                    authoring,
                    generation,
                    trainingRecovery,
                    SharedAchievementsCoordinator(database, scope, coaching, activities, now, io),
                    reminders,
                    platform,
                    backupDocuments,
                    SqliteRaceChecklist(database),
                    runningSupport,
                    org.racedaydreams.coach.climbing
                        .SharedBoulderingCoordinator(
                            database,
                            scope,
                            now,
                            { at ->
                                val instant =
                                    kotlinx.datetime.Instant.fromEpochSeconds(
                                        at.getEpochSecond(),
                                        at.getNano(),
                                    )
                                Offsets.ofTotalSeconds(
                                    TimeZone.currentSystemDefault().offsetAt(instant).totalSeconds
                                )
                            },
                            newId,
                            io,
                        )
                        .also { it.onChanged = { services.operations.refresh() } },
                    draft,
                )
            } catch (failure: Throwable) {
                withContext(NonCancellable) {
                    owner.cancelAndJoin()
                    try {
                        withContext(io) { opened?.close() }
                    } catch (closeFailure: Throwable) {
                        failure.addSuppressed(closeFailure)
                    }
                }
                throw failure
            }
        }
    }
}
