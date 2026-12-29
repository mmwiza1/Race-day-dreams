package org.racedaydreams.data

import android.content.Context
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.Optional
import java.util.UUID
import org.racedaydreams.domain.activity.ActivityRepository
import org.racedaydreams.domain.activity.ResultRepository
import org.racedaydreams.domain.activity.RunnerDataRepository
import org.racedaydreams.domain.activity.ShoeRepository
import org.racedaydreams.domain.baseline.BaselineRepository
import org.racedaydreams.domain.body.BodyMeasurementsRepository
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.PlannedWorkoutRepository
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.settings.PrimaryFocusRepository
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.ConcreteStrengthProgrammeDraftRepository
import org.racedaydreams.domain.strength.GymAssociationRepository
import org.racedaydreams.domain.strength.GymExecutionRepository
import org.racedaydreams.domain.strength.StrengthProgrammingRepository
import org.racedaydreams.storage.PortableLegacyStrengthFingerprint
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteActivities
import org.racedaydreams.storage.SqliteBaselines
import org.racedaydreams.storage.SqliteBodyMeasurements
import org.racedaydreams.storage.SqliteCoachingRepository
import org.racedaydreams.storage.SqliteConcreteStrengthProgrammes
import org.racedaydreams.storage.SqliteGymAssociations
import org.racedaydreams.storage.SqliteGymExecutions
import org.racedaydreams.storage.SqlitePlannedWorkouts
import org.racedaydreams.storage.SqlitePrimaryFocus
import org.racedaydreams.storage.SqliteResults
import org.racedaydreams.storage.SqliteSettings
import org.racedaydreams.storage.SqliteShoes
import org.racedaydreams.storage.SqliteStrengthProgramming

/**
 * ARCH-03 (0.39): Android's names for the storage classes that both platforms share. Every rule
 * about what is saved, checked or restored lives in `sharedStorage`. These classes only connect it
 * to the application's database, which refuses to be used on the UI thread. Do not add a rule here.
 */
private fun database(context: Context): SqlDatabase = AndroidSqlConnection.forApplication(context)

private fun newId(): String = UUID.randomUUID().toString()

class SqliteActivityRepository(context: Context) :
    ActivityRepository by SqliteActivities(database(context), Instant::now)

class SqliteResultRepository(context: Context) :
    ResultRepository by SqliteResults(database(context))

class SqliteShoeRepository(context: Context) : ShoeRepository by SqliteShoes(database(context))

class SqliteBaselineRepository(context: Context) :
    BaselineRepository by SqliteBaselines(database(context), Instant::now)

class SqliteSettingsRepository(context: Context) :
    SettingsRepository by SqliteSettings(database(context))

class SqlitePlannedWorkoutRepository(context: Context) :
    PlannedWorkoutRepository by SqlitePlannedWorkouts(database(context))

class SqliteBodyMeasurementsRepository(context: Context) :
    BodyMeasurementsRepository by SqliteBodyMeasurements(database(context), Instant::now, ::newId)

class CoachingStore(context: Context) :
    CoachingRepository by SqliteCoachingRepository(
        database(context),
        Instant::now,
        ::newId,
        PortableLegacyStrengthFingerprint,
    )

class SqliteGymAssociationRepository(context: Context) :
    GymAssociationRepository by SqliteGymAssociations(database(context), Instant::now)

class SqliteStrengthProgrammingRepository
@JvmOverloads
constructor(context: Context, clock: Clock = Clock.systemDefaultZone()) :
    StrengthProgrammingRepository by SqliteStrengthProgramming(
        database(context),
        clock::instant,
        { LocalDate.now(clock) },
    )

class SqliteConcreteStrengthProgrammeDraftRepository
@JvmOverloads
constructor(context: Context, clock: Clock = Clock.systemDefaultZone()) :
    ConcreteStrengthProgrammeDraftRepository by SqliteConcreteStrengthProgrammes(
        database(context),
        clock::instant,
        { LocalDate.now(clock) },
    )

class SqliteGymExecutionRepository private constructor(private val shared: SqliteGymExecutions) :
    GymExecutionRepository by shared {
    constructor(
        context: Context
    ) : this(
        SqliteGymExecutions(database(context), Instant::now, PortableLegacyStrengthFingerprint)
    )

    @JvmOverloads
    fun favouriteWorkouts(limit: Int, offset: Int = 0) = shared.favourites(limit, offset)

    fun recentActual(limit: Int) = shared.recentActual(limit)

    fun finishedActualIds(candidates: List<String>) = shared.finishedActualIds(candidates)
}

class SqlitePrimaryFocusRepository(settings: SettingsRepository) : PrimaryFocusRepository {
    constructor(context: Context) : this(SqliteSettingsRepository(context))

    private val shared = SqlitePrimaryFocus(settings)

    override fun load(): Optional<PrimaryFocus> = Optional.ofNullable(shared.load())

    override fun save(focus: PrimaryFocus) = shared.save(focus)
}

/** The repositories that screens and the health import use together. */
class FeatureStore
private constructor(
    private val context: Context,
    private val activities: ActivityRepository,
    private val results: ResultRepository,
    private val shoes: ShoeRepository,
    private val baseline: BaselineRepository,
    private val settings: SettingsRepository,
    private val planned: PlannedWorkoutRepository,
) :
    RunnerDataRepository,
    ActivityRepository by activities,
    ResultRepository by results,
    ShoeRepository by shoes,
    BaselineRepository by baseline,
    SettingsRepository by settings,
    PlannedWorkoutRepository by planned,
    AutoCloseable {
    constructor(
        context: Context
    ) : this(
        context.applicationContext,
        SqliteActivityRepository(context),
        SqliteResultRepository(context),
        SqliteShoeRepository(context),
        SqliteBaselineRepository(context),
        SqliteSettingsRepository(context),
        SqlitePlannedWorkoutRepository(context),
    )

    fun activityRepository() = activities

    fun resultRepository() = results

    fun shoeRepository() = shoes

    fun baselineRepository() = baseline

    fun settingsRepository() = settings

    fun plannedWorkoutRepository() = planned

    override fun close() = ProfileDatabase.get(context).close()
}
