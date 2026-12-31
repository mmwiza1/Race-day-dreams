package org.racedaydreams.data

import android.content.Context
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.json.JSONObject
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.polish.CustomWorkout
import org.racedaydreams.domain.race.RacePredictionEngine
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.recording.PlannedRecordingExecution
import org.racedaydreams.storage.SqliteRaceChecklist
import org.racedaydreams.storage.SqliteRunningSupportArchives
import org.racedaydreams.storage.SqliteSeason
import org.racedaydreams.storage.SupportArchiveJson

/** Android's handle on running support records; every rule is the shared one. Call from IO. */
class SupportStore(private val context: Context) {
    private val database = AndroidSqlConnection.forApplication(context)
    private val shared = SqliteRunningSupportArchives(database, dreamRoutesByDefault = true)

    companion object {
        /** The shared settings page reads and writes the choices itself. */
        fun archives(context: Context) =
            SqliteRunningSupportArchives(
                AndroidSqlConnection.forApplication(context.applicationContext),
                dreamRoutesByDefault = true,
            )
    }

    fun structuredRun(id: String) = shared.structuredRun(id)

    fun recordingMode(id: String) = shared.recordingMode(id)

    fun dream(activity: String, metres: Double): DreamRoutes.Assignment? =
        shared.dreamAssignment(activity, metres, Instant.now()) { distance, cities, begin ->
            DreamRoutes.assign(distance, SecureRandom(), cities, begin)
        }

    fun routineCount(from: Instant, routine: String? = null, related: String? = null) =
        shared.routineCount(from, routine, related)

    fun completeRoutine(id: String, related: String?) =
        shared.completeRoutine(UUID.randomUUID().toString(), id, Instant.now(), related)

    /** The prescription a recording follows, and for a race what was predicted beforehand. */
    fun prepare(versionId: String, workoutId: String, hilly: Boolean): JSONObject {
        val version = CoachingStore(context).versions().first { it.id() == versionId }
        val races = SqliteSeason(database).season().races
        val planned = PlannedRecordingExecution(version, workoutId, hilly, races)
        val snapshot = JSONObject(planned.snapshot())
        planned.raceTarget?.let { target ->
            val prediction =
                RacePredictionEngine.predict(
                    target.metres(),
                    SqliteResultRepository(context).results(),
                    SqliteActivityRepository(context).activitySummaries(),
                    LocalDate.now(),
                )
            snapshot
                .put("predictionLow", prediction.lowSeconds() as Any?)
                .put("predictionHigh", prediction.highSeconds() as Any?)
                .put("predictionConfidence", prediction.confidence())
        }
        return snapshot
    }
}

/** Saved run definitions and running preferences, by the same shared rules. Call from IO. */
class Release08Store(context: Context) {
    private val database = AndroidSqlConnection.forApplication(context)
    private val shared = SqliteRunningSupportArchives(database, dreamRoutesByDefault = true)
    private val checklist = SqliteRaceChecklist(database)

    fun workouts(offset: Int = 0, limit: Int = 20): List<CustomWorkout> =
        shared.favouriteRuns(offset, limit)

    fun save(workout: CustomWorkout) = shared.saveFavouriteRun(workout)

    fun previous(): List<CustomWorkout> = shared.previousStructuredRuns(limit = 50)

    fun removeWorkout(id: String) = shared.removeFavouriteRun(id)

    fun dreamPreferences() = shared.dreamPreferences()

    fun saveDreamPreferences(preferences: SqliteRunningSupportArchives.DreamPreferences) =
        shared.saveDreamPreferences(preferences)

    fun recordingOrigin(mode: String, at: Instant) = shared.recordingOrigin(mode, at)

    fun schedule() = shared.schedule()

    fun saveSchedule(preferences: SqliteRunningSupportArchives.SchedulePreferences) =
        shared.saveSchedule(preferences)

    fun checked(item: String) = checklist.checked(item)

    fun saveChecked(item: String, label: String, checked: Boolean) =
        checklist.save(item, label, checked)

    companion object {
        /** What the recorder follows for a run started from its own screen. */
        fun snapshot(workout: CustomWorkout, mode: String): JSONObject =
            JSONObject()
                .put("version", 1)
                .put("mode", mode)
                .put("title", workout.title())
                .put("customId", workout.id())
                .put(
                    "steps",
                    org.json.JSONArray(
                        SupportArchiveJson.executionSteps(workout.flattened()).toString()
                    ),
                )
    }
}
