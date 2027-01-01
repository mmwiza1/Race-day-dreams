package org.racedaydreams.coach.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.BaselineRepository
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.StrengthProgrammingRepository
import org.racedaydreams.domain.time.*
import org.racedaydreams.health.BodyImportCommit
import org.racedaydreams.health.ForegroundHealthGateway
import org.racedaydreams.health.HealthGateway
import org.racedaydreams.storage.*

/** Borrowed feature repositories for the application's ONE database, not a second storage owner. */
class CoachRepositories(
    val activities: ActivityRepository,
    val results: ResultRepository,
    val shoes: ShoeRepository,
    val baseline: BaselineRepository,
    val settings: SettingsRepository,
    val planned: PlannedWorkoutRepository,
    val coaching: CoachingRepository,
    val programming: StrengthProgrammingRepository,
)

/** Real platform facts/effects required by the existing application; there are no fake defaults. */
class CoachPlatformBindings<File>(
    val snapshot: CoachSnapshotPlatform,
    val healthGateway: HealthGateway,
    val bodyPermissions: Set<String>,
    val syncBodyMeasurements: suspend () -> String,
    val settings: SettingsPlatform<File>,
    val localNoon: (LocalDate) -> Pair<Instant, ZoneOffset>,
    val runTiming: (LocalDate, String, Duration) -> RunningEvidenceCoordinator.Timing,
    val shortDate: (LocalDate) -> String,
    val recordingActive: () -> Boolean,
    val stageBodyMeasurements: (suspend (BodyImportCommit) -> String)? = null,
)

/**
 * Actual cross-feature composition used by Android and available to the native app host. All
 * coordinators publish through ONE runner/snapshot; the host still owns lifecycle, IO and SDKs.
 * Constructing this root must not open/read storage or start services on the UI thread.
 */
class SharedCoachApplicationServices<File>(
    database: SqlDatabase,
    scope: CoroutineScope,
    savedDraft: () -> String?,
    repositories: CoachRepositories,
    platform: CoachPlatformBindings<File>,
    now: () -> Instant,
    today: () -> LocalDate,
    newId: () -> String,
) {
    private val profiles = SqliteAthleteProfile(database)
    private val context = SqliteCoachingContext(database, now, newId)
    private val support = SqliteRunningSupportArchives(database)
    private val season = org.racedaydreams.storage.SqliteSeason(database)
    private val snapshot =
        SharedCoachSnapshotReader(
            repositories.activities,
            repositories.results,
            repositories.shoes,
            repositories.baseline,
            repositories.settings,
            repositories.planned,
            SqliteCoachSnapshotSources(database, now, newId, platform.snapshot),
            repositories.coaching,
            savedDraft,
            repositories.programming,
            now,
            today,
            snapshotReads = SqliteCoachSnapshotReads(database, now),
        )
    /** UX26-005: unfinished runs, workouts and climbs. Reads storage: call off the main thread. */
    private val counts = SqliteHistoryCounts(database)
    private val unfinished = SqliteUnfinishedWork(database, platform.recordingActive)

    suspend fun unfinishedWork(): List<org.racedaydreams.domain.presentation.UnfinishedWork> =
        kotlinx.coroutines.withContext(applicationIoDispatcher()) { unfinished.read() }

    suspend fun historyCounts(): org.racedaydreams.domain.presentation.BackupText.Counts =
        kotlinx.coroutines.withContext(applicationIoDispatcher()) { counts.read() }

    private val deferredHealthAccess = platform.healthGateway is ForegroundHealthGateway
    /** 0.30: changes accepted after a check-in survive a rebuilt or edited programme. */
    private val carryOver =
        CheckInCarryOver(
            season,
            repositories.coaching,
            repositories.programming,
            context,
            now,
            today,
            newId,
        )
    val operations =
        CoachOperationRunner(
            scope,
            { snapshot.read(readHealthAccess = !deferredHealthAccess) },
            preserveHealthAccess = deferredHealthAccess,
            repair = carryOver::repair,
        )
    val profile = ProfileOperations(profiles, repositories.settings)
    val baseline =
        SharedBaselineCoordinator(
            operations,
            repositories.baseline,
            repositories.settings,
            now,
            newId,
        )
    val runningPlan =
        RunningPlanCoordinator(
            support,
            operations,
            repositories.activities,
            profiles,
            repositories.coaching,
            context,
            now,
            today,
            newId,
            platform.shortDate,
            season,
            carryOver,
        )
    /** 0.30: check-ins, the changes accepted after them, and planned climbs. */
    val checkIns =
        CheckInCoordinator(
            operations,
            season,
            repositories.coaching,
            repositories.programming,
            context,
            repositories.settings,
            now,
            today,
            newId,
        )
    /** 0.33: the athlete's strength goals. */
    val strengthGoals =
        StrengthGoalCoordinator(
            operations,
            SqliteStrengthGoals(database),
            now,
            LocalZone.SYSTEM::offsetAt,
            newId,
        )
    val runningEvidence =
        RunningEvidenceCoordinator(
            support,
            operations,
            repositories.activities,
            repositories.results,
            repositories.shoes,
            repositories.coaching,
            now,
            today,
            newId,
            platform.runTiming,
        )
    val strength =
        StrengthCoordinator(
            repositories.programming,
            SqliteStrengthChoices(database),
            SqliteExerciseExclusions(database),
            operations,
            repositories.coaching,
            context,
            now,
            today,
            newId,
        )
    val trainingPlaces = org.racedaydreams.coach.strength.TrainingPlaces(database, scope, newId)
    /** 0.44: virtual journeys over many runs. */
    val journeys = org.racedaydreams.coach.journeys.Journeys(database, scope, now, newId)
    val preparation = PreparationSettingsCoordinator(repositories.settings, scope, now)

    init {
        // 0.26 Part 9E: running preparation progress is dropped once its workout is recorded,
        // removed or past. At most one record exists, so this is cheap and bounded.
        scope.launch {
            operations.state
                .filter { !it.loading }
                .map {
                    org.racedaydreams.domain.preparation.RunningPreparationSignals.liveKeys(
                        it.currentPlan?.plan()?.workouts().orEmpty(),
                        it.activities,
                        today(),
                    )
                }
                .distinctUntilChanged()
                .collect { preparation.cleanup(it) }
        }
    }

    val progress = ProgressCoordinator(operations, context, today, platform.localNoon, newId)
    val health =
        HealthCoordinator(
            operations,
            platform.healthGateway,
            repositories.activities,
            platform.bodyPermissions,
            platform.syncBodyMeasurements,
            scope,
            now,
            platform.stageBodyMeasurements,
        )
    val settings =
        SettingsCoordinator(
            operations,
            repositories.settings,
            SqlitePrimaryFocus(repositories.settings),
            platform.settings,
            platform.recordingActive,
        )
}
