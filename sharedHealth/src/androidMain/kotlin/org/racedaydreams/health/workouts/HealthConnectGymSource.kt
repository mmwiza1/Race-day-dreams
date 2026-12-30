package org.racedaydreams.health.workouts

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.ZoneId
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthExports
import org.racedaydreams.domain.health.HealthReadPolicy
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.domain.workouts.WorkoutMeasures.Kind

/** Gym sessions from Health Connect. Runs, walks and sports are left to their own places. */
class HealthConnectGymSource(
    private val client: () -> HealthConnectClient,
    private val now: () -> Instant = Instant::now,
    private val zoneId: () -> ZoneId = ZoneId::systemDefault,
) : GymWorkoutSource {
    override val subsystem = DiagnosticSubsystem.HEALTH_CONNECT

    private suspend fun granted() = client().permissionController.getGrantedPermissions()

    override suspend fun access(): HealthAccess =
        if (SESSIONS in granted()) HealthAccess.ALLOWED else HealthAccess.NOT_ALLOWED

    override suspend fun measures(): Map<Kind, HealthAccess> {
        val granted = granted()
        return permissions.mapValues {
            if (it.value in granted) HealthAccess.ALLOWED else HealthAccess.NOT_ALLOWED
        }
    }

    override suspend fun earliest(): Instant =
        HealthReadPolicy.windowStart(
            now(),
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted(),
        )

    override suspend fun read(from: Instant): GymRead {
        val client = client()
        val token = client.getChangesToken(ChangesTokenRequest(setOf(ExerciseSessionRecord::class)))
        val at = now()
        val measuring = Measuring(granted())
        val found = mutableListOf<SourceWorkout>()
        var skipped = 0
        for (record in records(ExerciseSessionRecord::class, from, at, emptySet())) {
            if (!wanted(record)) continue
            val workout = workout(record, at)
            if (workout == null) skipped++ else found += measuring.add(workout, record)
        }
        return GymRead(found, skipped, token)
    }

    override suspend fun changes(cursor: String): GymChanges {
        val client = client()
        val latest = linkedMapOf<String, ExerciseSessionRecord>()
        val removed = linkedSetOf<String>()
        var token = cursor
        do {
            val response = client.getChanges(token)
            if (response.changesTokenExpired) return GymChanges.Expired
            for (change in response.changes) when (change) {
                is DeletionChange -> {
                    latest.remove(change.recordId)
                    removed += change.recordId
                }
                is UpsertionChange -> {
                    val session = change.record as? ExerciseSessionRecord ?: continue
                    removed -= session.metadata.id
                    latest[session.metadata.id] = session
                }
            }
            check(latest.size + removed.size <= MOST) { "Too many changes." }
            token = response.nextChangesToken
        } while (response.hasMore)
        val at = now()
        val measuring = Measuring(granted())
        val found = mutableListOf<SourceWorkout>()
        var skipped = 0
        for ((id, session) in latest) {
            val workout = if (wanted(session)) workout(session, at) else null
            // Changed into a walk, or no longer usable: the old copy must not stay as it was.
            if (workout == null) {
                removed += id
                if (wanted(session)) skipped++
            } else found += measuring.add(workout, session)
        }
        return GymChanges.Records(found, removed, token, skipped)
    }

    override suspend fun again(recordIds: List<String>): List<SourceWorkout> {
        val at = now()
        val measuring = Measuring(granted())
        return recordIds.mapNotNull { id ->
            val record =
                try {
                    client().readRecord(ExerciseSessionRecord::class, id).record
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Only the change feed says that something was deleted.
                    null
                }
            record?.takeIf(::wanted)?.let { session ->
                workout(session, at)?.let { measuring.add(it, session) }
            }
        }
    }

    private suspend fun <T : Record> records(
        type: KClass<T>,
        from: Instant,
        to: Instant,
        writer: Set<DataOrigin>,
    ): List<T> {
        val all = mutableListOf<T>()
        var page: String? = null
        do {
            val response =
                client()
                    .readRecords(
                        ReadRecordsRequest(
                            type,
                            TimeRangeFilter.between(from, to),
                            dataOriginFilter = writer,
                            pageSize = 1000,
                            pageToken = page,
                        )
                    )
            all += response.records
            check(all.size <= MOST) { "Too many records." }
            page = response.pageToken?.takeIf { it.isNotEmpty() }
        } while (page != null)
        return all
    }

    /**
     * Reads the measurements the same app wrote during the workout. A refused or broken one is left
     * out alone. After several failures in a row the rest waits for the next import.
     */
    private inner class Measuring(private val granted: Set<String>) {
        private var failures = 0

        suspend fun add(workout: ImportedWorkout, record: ExerciseSessionRecord): SourceWorkout {
            val unread = mutableSetOf<Kind>()
            var interrupted = false
            val writer = setOf(DataOrigin(record.metadata.dataOrigin.packageName))
            val from = record.startTime
            val to = record.endTime
            suspend fun <T> read(kind: Kind, get: suspend () -> T): T? {
                if (permissions.getValue(kind) !in granted) {
                    unread += kind
                    return null
                }
                if (failures < GIVE_UP)
                    try {
                        return get().also { failures = 0 }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failures++
                    }
                unread += kind
                interrupted = true
                return null
            }
            fun amount(start: Instant, end: Instant, value: Double) =
                WorkoutMeasures.Companion.Amount(start.epochSecond, end.epochSecond, value)
            fun inside(amounts: List<WorkoutMeasures.Companion.Amount>) =
                WorkoutMeasures.within(from.epochSecond, to.epochSecond, amounts)
            val heart =
                read(Kind.HEART_RATE) {
                    records(HeartRateRecord::class, from, to, writer)
                        .flatMap { it.samples }
                        .map {
                            HeartSample(
                                (it.time.epochSecond - from.epochSecond).toInt(),
                                it.beatsPerMinute.toInt(),
                            )
                        }
                }
            // Read as written, not as Health Connect's own sum: that one fills gaps with an
            // estimate.
            val active =
                read(Kind.ACTIVE_CALORIES) {
                    inside(
                        records(ActiveCaloriesBurnedRecord::class, from, to, writer).map {
                            amount(it.startTime, it.endTime, it.energy.inKilocalories)
                        }
                    )
                }
            val total =
                read(Kind.TOTAL_CALORIES) {
                    inside(
                        records(TotalCaloriesBurnedRecord::class, from, to, writer).map {
                            amount(it.startTime, it.endTime, it.energy.inKilocalories)
                        }
                    )
                }
            val metres =
                read(Kind.DISTANCE) {
                    inside(
                        records(DistanceRecord::class, from, to, writer).map {
                            amount(it.startTime, it.endTime, it.distance.inMeters)
                        }
                    )
                }
            val measures =
                WorkoutMeasures.of(
                    workout.seconds,
                    activeSeconds(record),
                    active,
                    total,
                    metres,
                    heart.orEmpty(),
                    record.segments.mapNotNull { part(it, from) },
                )
            return SourceWorkout(workout.copy(measures = measures), unread, interrupted)
        }
    }

    internal fun wanted(record: ExerciseSessionRecord): Boolean =
        record.exerciseType in kinds &&
            record.metadata.dataOrigin.packageName != OWN_PACKAGE &&
            !HealthExports.owns(record.metadata.clientRecordId)

    /** Null for a record no person could have made, so that it is left out on its own. */
    internal fun workout(record: ExerciseSessionRecord, at: Instant): ImportedWorkout? {
        val (kind, name) = kinds[record.exerciseType] ?: return null
        val id = record.metadata.id
        val app = record.metadata.dataOrigin.packageName
        val seconds = record.endTime.epochSecond - record.startTime.epochSecond
        if (id.isBlank() || id.length > 200 || app.isBlank()) return null
        if (seconds !in ImportedWorkouts.SHORTEST_SECONDS..ImportedWorkouts.LONGEST_SECONDS)
            return null
        if (record.endTime.epochSecond > at.epochSecond + 300) return null
        val offset = record.startZoneOffset ?: zoneId().rules.getOffset(record.startTime)
        val device = record.metadata.device
        return ImportedWorkout(
            ImportedWorkouts.id(PROVIDER, id),
            PROVIDER,
            id,
            app.take(200),
            listOfNotNull(device?.manufacturer, device?.model)
                .joinToString(" ")
                .trim()
                .take(80)
                .ifEmpty { null },
            kind,
            name,
            record.title?.trim()?.take(120)?.ifEmpty { null },
            record.startTime,
            record.endTime,
            offset.totalSeconds,
        )
    }

    private fun activeSeconds(record: ExerciseSessionRecord): Long? {
        val pauses =
            record.segments.filter { it.segmentType == ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE }
        if (pauses.isEmpty()) return null
        return record.endTime.epochSecond -
            record.startTime.epochSecond -
            pauses.sumOf { it.endTime.epochSecond - it.startTime.epochSecond }
    }

    private fun part(segment: ExerciseSegment, from: Instant): SourcePart? {
        val name = parts[segment.segmentType] ?: return null
        return SourcePart(
            name,
            (segment.startTime.epochSecond - from.epochSecond).toInt(),
            (segment.endTime.epochSecond - from.epochSecond).toInt(),
            segment.repetitions.takeIf { it > 0 },
        )
    }

    companion object {
        const val PROVIDER = "hc"
        private const val OWN_PACKAGE = "org.racedaydreams"
        private const val MOST = 50_000
        private const val GIVE_UP = 3

        val SESSIONS = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

        /** What each measurement needs. All are optional. */
        val permissions: Map<Kind, String> =
            linkedMapOf(
                Kind.HEART_RATE to HealthPermission.getReadPermission(HeartRateRecord::class),
                Kind.TOTAL_CALORIES to
                    HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
                Kind.ACTIVE_CALORIES to
                    HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
                Kind.DISTANCE to HealthPermission.getReadPermission(DistanceRecord::class),
            )

        /** Everything else, from walking to tennis, is not gym training and is left alone. */
        private val kinds: Map<Int, Pair<ImportedKind, String>> =
            mapOf(
                ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING to
                    (ImportedKind.STRENGTH to "STRENGTH_TRAINING"),
                ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING to
                    (ImportedKind.WEIGHTLIFTING to "WEIGHTLIFTING"),
                ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS to
                    (ImportedKind.CALISTHENICS to "CALISTHENICS"),
                ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING to
                    (ImportedKind.INTERVALS to "HIGH_INTENSITY_INTERVAL_TRAINING"),
                ExerciseSessionRecord.EXERCISE_TYPE_BOOT_CAMP to
                    (ImportedKind.BOOT_CAMP to "BOOT_CAMP"),
                ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE to
                    (ImportedKind.MACHINE to "ROWING_MACHINE"),
                ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL to
                    (ImportedKind.MACHINE to "ELLIPTICAL"),
                ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE to
                    (ImportedKind.MACHINE to "STAIR_CLIMBING_MACHINE"),
                ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY to
                    (ImportedKind.MACHINE to "BIKING_STATIONARY"),
                ExerciseSessionRecord.EXERCISE_TYPE_EXERCISE_CLASS to
                    (ImportedKind.OTHER to "EXERCISE_CLASS"),
                ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT to
                    (ImportedKind.OTHER to "OTHER_WORKOUT"),
            )

        /** Rest, pause and unnamed parts say nothing about an exercise. */
        private val parts: Map<Int, String> =
            mapOf(
                1 to "Arm curl",
                2 to "Back extension",
                3 to "Ball slam",
                4 to "Barbell shoulder press",
                5 to "Bench press",
                6 to "Bench sit-up",
                8 to "Stationary bike",
                9 to "Burpee",
                10 to "Crunch",
                11 to "Deadlift",
                12 to "Two-arm triceps extension",
                13 to "Dumbbell curl, left arm",
                14 to "Dumbbell curl, right arm",
                15 to "Dumbbell front raise",
                16 to "Dumbbell lateral raise",
                17 to "Dumbbell row",
                18 to "Dumbbell triceps extension, left arm",
                19 to "Dumbbell triceps extension, right arm",
                20 to "Dumbbell triceps extension, two arms",
                21 to "Elliptical",
                22 to "Forward twist",
                23 to "Front raise",
                25 to "Hip thrust",
                27 to "Jumping jack",
                28 to "Jump rope",
                29 to "Kettlebell swing",
                30 to "Lateral raise",
                31 to "Lat pull-down",
                32 to "Leg curl",
                33 to "Leg extension",
                34 to "Leg press",
                35 to "Leg raise",
                36 to "Lunge",
                37 to "Mountain climber",
                41 to "Plank",
                42 to "Pull-up",
                45 to "Rowing machine",
                47 to "Treadmill",
                48 to "Shoulder press",
                49 to "One-arm triceps extension",
                50 to "Sit-up",
                51 to "Squat",
                53 to "Stair machine",
                63 to "Upper twist",
            )
    }
}
