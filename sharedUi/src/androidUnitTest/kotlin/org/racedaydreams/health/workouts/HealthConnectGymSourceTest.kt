package org.racedaydreams.health.workouts

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.*
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ChangesResponse
import androidx.health.connect.client.response.ReadRecordResponse
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.units.Energy
import java.lang.reflect.Proxy
import java.time.Instant
import java.time.ZoneOffset
import kotlin.reflect.KClass
import kotlin.test.*
import kotlinx.coroutines.runBlocking
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.domain.workouts.WorkoutMeasures.Kind

/** Invented records in the shape Health Connect gives them; no real person's data. */
class HealthConnectGymSourceTest {
    private val now = Instant.parse("2026-12-20T21:00:00Z")
    private val start = Instant.parse("2026-12-20T18:00:00Z")
    private val watch = "com.example.watch"
    private val granted =
        (HealthConnectGymSource.permissions.values + HealthConnectGymSource.SESSIONS).toMutableSet()
    private val sessions = mutableListOf<ExerciseSessionRecord>()
    private val measured = mutableListOf<Record>()
    private val broken = mutableSetOf<KClass<*>>()
    private val requests = mutableListOf<ReadRecordsRequest<*>>()
    private var changes = listOf<Change>()
    private var expired = false

    private val permissions =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PermissionController::class.java)) {
            _,
            method,
            _ ->
            if (method.name == "getGrantedPermissions") granted else error(method.name)
        } as PermissionController

    private val client =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(HealthConnectClient::class.java)) {
            _,
            method,
            arguments ->
            when (method.name) {
                "getPermissionController" -> permissions
                "getChangesToken" -> "marker"
                "getChanges" -> ChangesResponse(changes, "next", false, expired)
                "readRecord" ->
                    ReadRecordResponse(sessions.first { it.metadata.id == arguments[1] })
                "readRecords" -> {
                    val request = arguments[0] as ReadRecordsRequest<*>
                    requests += request
                    val type = field(request, "recordType") as KClass<*>
                    val writers = field(request, "dataOriginFilter") as Set<*>
                    if (type in broken) throw SecurityException("not in the foreground")
                    ReadRecordsResponse(
                        (sessions + measured).filter {
                            type.isInstance(it) &&
                                (writers.isEmpty() || it.metadata.dataOrigin in writers)
                        },
                        null,
                    )
                }
                else -> error(method.name)
            }
        } as HealthConnectClient

    private fun field(request: Any, name: String): Any? =
        request.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(request)

    private val source = HealthConnectGymSource({ client }, { now }, { ZoneOffset.UTC })

    private fun metadata(id: String, app: String = watch, client: String? = null): Metadata {
        // The library lets only Health Connect itself fill in identifiers and writers.
        val constructor =
            Metadata::class.java.declaredConstructors.first {
                it.parameterCount == 7 && it.parameterTypes[1] == String::class.java
            }
        constructor.isAccessible = true
        return constructor.newInstance(
            Metadata.RECORDING_METHOD_ACTIVELY_RECORDED,
            id,
            DataOrigin(app),
            now,
            client,
            0L,
            Device(Device.TYPE_WATCH, "Example", "Watch"),
        ) as Metadata
    }

    private fun session(
        id: String,
        type: Int = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        app: String = watch,
        client: String? = null,
        minutes: Long = 40,
        from: Instant = start,
        segments: List<ExerciseSegment> = emptyList(),
    ) =
        ExerciseSessionRecord(
            startTime = from,
            startZoneOffset = ZoneOffset.ofHours(1),
            endTime = from.plusSeconds(minutes * 60),
            endZoneOffset = ZoneOffset.ofHours(1),
            metadata = metadata(id, app, client),
            exerciseType = type,
            title = null,
            notes = "not kept",
            segments = segments,
        )

    private fun heart(from: Long, app: String = watch, vararg beats: Long) =
        HeartRateRecord(
            startTime = start.plusSeconds(from),
            startZoneOffset = null,
            endTime = start.plusSeconds(from + beats.size * 60),
            endZoneOffset = null,
            samples =
                beats.mapIndexed { i, b ->
                    HeartRateRecord.Sample(start.plusSeconds(from + i * 60), b)
                },
            metadata = metadata("h$from$app", app),
        )

    private fun total(from: Long, to: Long, kilocalories: Double) =
        TotalCaloriesBurnedRecord(
            startTime = start.plusSeconds(from),
            startZoneOffset = null,
            endTime = start.plusSeconds(to),
            endZoneOffset = null,
            energy = Energy.kilocalories(kilocalories),
            metadata = metadata("t$from"),
        )

    @Test
    fun aWatchWorkoutArrivesWithItsMeasurements() =
        runBlocking<Unit> {
            sessions += session("a")
            measured += heart(0, watch, 100, 120, 140)
            measured += total(0, 2400, 310.0)
            val read = source.read(source.earliest())
            val workout = read.workouts.single().workout
            assertEquals("marker", read.cursor)
            assertEquals("import:hc:a", workout.id)
            assertEquals(ImportedKind.STRENGTH, workout.kind)
            assertEquals("STRENGTH_TRAINING", workout.sourceKind)
            assertEquals(watch, workout.sourceApp)
            assertEquals("Example Watch", workout.device)
            assertEquals(2400L, workout.seconds)
            assertEquals(3600, workout.offsetSeconds)
            assertEquals(310.0, workout.measures.totalCalories)
            assertEquals(140, workout.measures.highestHeartRate?.toInt())
            // Not measured is not zero.
            assertNull(workout.measures.activeCalories)
            assertNull(workout.measures.metres)
            assertTrue(read.workouts.single().unread.isEmpty())
        }

    @Test
    fun onlyGymTrainingIsTakenAndNeverThisAppsOwn() =
        runBlocking<Unit> {
            sessions += session("run", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING)
            sessions += session("walk", ExerciseSessionRecord.EXERCISE_TYPE_WALKING)
            sessions += session("yoga", ExerciseSessionRecord.EXERCISE_TYPE_YOGA)
            sessions += session("climb", ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING)
            sessions += session("own", app = "org.racedaydreams")
            sessions +=
                session(
                    "hiit",
                    ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING,
                )
            sessions += session("other", ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT)
            val read = source.read(source.earliest())
            assertEquals(
                mapOf("hiit" to ImportedKind.INTERVALS, "other" to ImportedKind.OTHER),
                read.workouts.associate { it.workout.recordId to it.workout.kind },
            )
            assertEquals(0, read.skipped)
        }

    @Test
    fun aRefusedOrBrokenMeasurementNeverCostsTheWorkout() =
        runBlocking<Unit> {
            sessions += session("a")
            measured += total(0, 2400, 310.0)
            granted -= HealthConnectGymSource.permissions.getValue(Kind.HEART_RATE)
            var result = source.read(source.earliest()).workouts.single()
            assertEquals(setOf(Kind.HEART_RATE), result.unread)
            assertFalse(result.interrupted)
            assertEquals(310.0, result.workout.measures.totalCalories)

            granted += HealthConnectGymSource.permissions.getValue(Kind.HEART_RATE)
            broken += HeartRateRecord::class
            result = source.read(source.earliest()).workouts.single()
            assertEquals(setOf(Kind.HEART_RATE), result.unread)
            assertTrue(result.interrupted)
            assertEquals(310.0, result.workout.measures.totalCalories)
        }

    @Test
    fun whenNothingCanBeReadAnyMoreItStopsAskingForEveryWorkout() =
        runBlocking<Unit> {
            repeat(30) { sessions += session("w$it", from = start.minusSeconds(it * 86_400L)) }
            broken +=
                setOf(
                    HeartRateRecord::class,
                    TotalCaloriesBurnedRecord::class,
                    ActiveCaloriesBurnedRecord::class,
                    DistanceRecord::class,
                )
            val read = source.read(source.earliest())
            assertEquals(30, read.workouts.size)
            assertTrue(read.workouts.all { it.interrupted })
            assertEquals(1 + 3, requests.size)
        }

    @Test
    fun anotherAppsHeartRateAndTheWholeDaysCaloriesAreNotTaken() =
        runBlocking<Unit> {
            sessions += session("a")
            measured += heart(0, "com.example.other", 180, 180)
            measured += total(-60_000, 20_000, 2300.0)
            val measures = source.read(source.earliest()).workouts.single().workout.measures
            assertNull(measures.averageHeartRate)
            assertNull(measures.totalCalories)
        }

    @Test
    fun unusualRecordsAreLeftOutAlone() =
        runBlocking<Unit> {
            sessions += session("long", minutes = 13 * 60, from = start.minusSeconds(86_400))
            sessions += session("future", from = now.plusSeconds(3600))
            sessions += session("good")
            val read = source.read(source.earliest())
            assertEquals(listOf("good"), read.workouts.map { it.workout.recordId })
            assertEquals(2, read.skipped)
        }

    @Test
    fun changesBringNewEditedAndDeletedWorkouts() =
        runBlocking<Unit> {
            val turned = session("turned", ExerciseSessionRecord.EXERCISE_TYPE_WALKING)
            changes =
                listOf(
                    UpsertionChange(session("new", minutes = 20)),
                    UpsertionChange(session("new", minutes = 30)),
                    UpsertionChange(turned),
                    DeletionChange("gone"),
                )
            val records = source.changes("marker") as GymChanges.Records
            assertEquals(1800L, records.workouts.single().workout.seconds)
            assertEquals(setOf("turned", "gone"), records.removed)
            assertEquals("next", records.cursor)
            expired = true
            assertEquals(GymChanges.Expired, source.changes("marker"))
        }

    @Test
    fun partsNamedByTheSourceAreKeptAndPausesAreNotExercise() =
        runBlocking<Unit> {
            fun part(type: Int, from: Long, to: Long, repetitions: Int = 0) =
                ExerciseSegment(start.plusSeconds(from), start.plusSeconds(to), type, repetitions)
            sessions +=
                session(
                    "a",
                    segments =
                        listOf(
                            part(ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT, 0, 60, 12),
                            part(ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE, 60, 360),
                            part(ExerciseSegment.EXERCISE_SEGMENT_TYPE_REST, 360, 400),
                        ),
                )
            val measures = source.read(source.earliest()).workouts.single().workout.measures
            assertEquals(listOf(SourcePart("Squat", 0, 60, 12)), measures.parts)
            assertEquals(2100L, measures.activeSeconds)
        }

    @Test
    fun permissionDecidesAccessAndHowFarBack() =
        runBlocking<Unit> {
            assertEquals(HealthAccess.ALLOWED, source.access())
            assertEquals(now.minusSeconds(29 * 86_400), source.earliest())
            granted += "android.permission.health.READ_HEALTH_DATA_HISTORY"
            assertEquals(now.minusSeconds(84 * 86_400), source.earliest())
            granted -= HealthConnectGymSource.SESSIONS
            assertEquals(HealthAccess.NOT_ALLOWED, source.access())
        }
}
