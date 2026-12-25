package org.racedaydreams.health.signals

import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Length
import java.time.ZoneOffset
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.HealthExportKind
import org.racedaydreams.domain.health.HealthExportWorkout

/**
 * Writes workouts with stable client identifiers. Health Connect keeps one record for each and
 * replaces it only when the version grows, and an app can delete only what it wrote itself.
 */
class HealthConnectExportTarget(private val client: () -> HealthConnectClient) :
    HealthExportTarget {
    override val subsystem = DiagnosticSubsystem.HEALTH_CONNECT

    override suspend fun canWrite(kind: HealthExportKind): Boolean =
        client().permissionController.getGrantedPermissions().containsAll(permissions(setOf(kind)))

    override suspend fun write(workout: HealthExportWorkout, version: Long) {
        val offset = ZoneOffset.ofTotalSeconds(workout.offsetSeconds)
        fun metadata(part: String): Metadata {
            val id = "${workout.id}:$part"
            return if (workout.typedIn) Metadata.manualEntry(id, version)
            else
                Metadata.activelyRecorded(
                    Device(Device.TYPE_PHONE, Build.MANUFACTURER, Build.MODEL),
                    id,
                    version,
                )
        }
        val rows =
            mutableListOf<Record>(
                ExerciseSessionRecord(
                    startTime = workout.start,
                    endTime = workout.end,
                    startZoneOffset = offset,
                    endZoneOffset = offset,
                    exerciseType =
                        when (workout.kind) {
                            HealthExportKind.RUN ->
                                if (workout.indoor)
                                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
                                else ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
                            // Health Connect has no type for runs and stations together.
                            HealthExportKind.STRENGTH ->
                                if (workout.mixed) ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
                                else ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                            HealthExportKind.CLIMB ->
                                ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING
                        },
                    title =
                        when (workout.kind) {
                            HealthExportKind.RUN -> "Race Day Dreams run"
                            HealthExportKind.STRENGTH ->
                                if (workout.mixed) "Race Day Dreams runs and stations"
                                else "Race Day Dreams strength"
                            HealthExportKind.CLIMB -> "Race Day Dreams bouldering"
                        },
                    metadata = metadata("session"),
                )
            )
        val distance = workout.distanceMetres
        if (distance != null)
            rows.add(
                DistanceRecord(
                    startTime = workout.start,
                    endTime = workout.end,
                    startZoneOffset = offset,
                    endZoneOffset = offset,
                    distance = Length.meters(distance),
                    metadata = metadata("distance"),
                )
            )
        client().insertRecords(rows)
        // A correction can take the distance away again.
        if (distance == null && workout.kind == HealthExportKind.RUN) removeDistance(workout.id)
    }

    override suspend fun remove(id: String, kind: HealthExportKind) {
        client().deleteRecords(ExerciseSessionRecord::class, emptyList(), listOf("$id:session"))
        if (kind == HealthExportKind.RUN) removeDistance(id)
    }

    private suspend fun removeDistance(id: String) =
        client().deleteRecords(DistanceRecord::class, emptyList(), listOf("$id:distance"))

    companion object {
        fun permissions(kinds: Set<HealthExportKind>): Set<String> = buildSet {
            if (kinds.isNotEmpty())
                add(HealthPermission.getWritePermission(ExerciseSessionRecord::class))
            if (HealthExportKind.RUN in kinds)
                add(HealthPermission.getWritePermission(DistanceRecord::class))
        }
    }
}
