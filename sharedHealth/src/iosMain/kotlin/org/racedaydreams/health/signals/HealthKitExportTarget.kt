@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.health.signals

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.datetime.toNSDate
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.HealthExportKind
import org.racedaydreams.domain.health.HealthExportWorkout
import org.racedaydreams.domain.time.Instant
import platform.Foundation.*
import platform.HealthKit.*

/** A write Apple Health refused. Only its number is kept; it holds no health information. */
class HealthWriteException(val code: Long) : Exception("Apple Health did not save the workout.")

/**
 * Writes workouts through HealthKit's own builder. Every sample carries the workout's identifier. A
 * correction removes this app's earlier samples first. HealthKit lets an app delete only its own.
 */
class HealthKitExportTarget(private val store: HKHealthStore = HKHealthStore()) :
    HealthExportTarget {
    override val subsystem = DiagnosticSubsystem.APPLE_HEALTH

    /** Unlike reading, Apple does tell an app whether it may write. */
    override suspend fun canWrite(kind: HealthExportKind): Boolean =
        HKHealthStore.isHealthDataAvailable() &&
            types(setOf(kind)).all {
                store.authorizationStatusForType(it) == HKAuthorizationStatusSharingAuthorized
            }

    @Throws(Exception::class)
    suspend fun requestAccess(kinds: Set<HealthExportKind>) {
        if (kinds.isEmpty() || !HKHealthStore.isHealthDataAvailable()) return
        call { done ->
            store.requestAuthorizationToShareTypes(types(kinds), emptySet<HKObjectType>()) {
                success,
                error ->
                done(success, error)
            }
        }
    }

    override suspend fun write(workout: HealthExportWorkout, version: Long) {
        remove(workout.id, workout.kind)
        // Another copy of this app, signed by someone else, may have added it already.
        if (present(workout.id)) return
        val configuration =
            HKWorkoutConfiguration().apply {
                activityType =
                    when (workout.kind) {
                        HealthExportKind.RUN -> HKWorkoutActivityTypeRunning
                        HealthExportKind.STRENGTH ->
                            if (workout.mixed) HKWorkoutActivityTypeCrossTraining
                            else HKWorkoutActivityTypeTraditionalStrengthTraining
                        HealthExportKind.CLIMB -> HKWorkoutActivityTypeClimbing
                    }
                if (workout.indoor) locationType = HKWorkoutSessionLocationTypeIndoor
            }
        val builder = HKWorkoutBuilder(store, configuration, HKDevice.localDevice())
        val start = date(workout.start)
        val end = date(workout.end)
        try {
            call { done -> builder.beginCollectionWithStartDate(start) { ok, e -> done(ok, e) } }
            call { done ->
                builder.addMetadata(metadata(workout, version, "session")) { ok, e -> done(ok, e) }
            }
            workout.distanceMetres?.let { metres ->
                val sample =
                    HKQuantitySample.quantitySampleWithType(
                        distanceType(),
                        HKQuantity.quantityWithUnit(HKUnit.meterUnit(), metres),
                        start,
                        end,
                        metadata(workout, version, "distance"),
                    )
                call { done -> builder.addSamples(listOf(sample)) { ok, e -> done(ok, e) } }
            }
            call { done -> builder.endCollectionWithEndDate(end) { ok, e -> done(ok, e) } }
            call { done ->
                builder.finishWorkoutWithCompletion { saved, e -> done(saved != null, e) }
            }
        } catch (failure: Throwable) {
            builder.discardWorkout()
            throw failure
        }
    }

    override suspend fun remove(id: String, kind: HealthExportKind) {
        val own =
            NSCompoundPredicate.andPredicateWithSubpredicates(
                listOf(HKQuery.predicateForObjectsFromSource(HKSource.defaultSource()), withId(id))
            )
        for (type in types(setOf(kind))) call { done ->
            store.deleteObjectsOfType(type, own) { ok, _, e ->
                done(ok || e?.code == HKErrorNoData, e?.takeIf { it.code != HKErrorNoData })
            }
        }
    }

    private suspend fun present(id: String): Boolean =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                store.executeQuery(
                    HKSampleQuery(HKObjectType.workoutType(), withId(id), 1u, null) { _, found, _ ->
                        // Without read access nothing is found, which is the safe answer here.
                        if (continuation.isActive) continuation.resume(!found.isNullOrEmpty())
                    }
                )
            }
        }

    private fun withId(id: String): NSPredicate =
        HKQuery.predicateForObjectsWithMetadataKey(HKMetadataKeyExternalUUID, listOf(id))

    private fun metadata(
        workout: HealthExportWorkout,
        version: Long,
        part: String,
    ): Map<Any?, Any> = buildMap {
        put(HKMetadataKeyExternalUUID, workout.id)
        put(HKMetadataKeySyncIdentifier, "${workout.id}:$part")
        put(HKMetadataKeySyncVersion, NSNumber(longLong = version))
        put(HKMetadataKeyWasUserEntered, NSNumber(bool = workout.typedIn))
        if (workout.kind == HealthExportKind.RUN)
            put(HKMetadataKeyIndoorWorkout, NSNumber(bool = workout.indoor))
    }

    private fun distanceType(): HKQuantityType =
        requireNotNull(
            HKObjectType.quantityTypeForIdentifier(HKQuantityTypeIdentifierDistanceWalkingRunning)
        )

    private fun types(kinds: Set<HealthExportKind>): Set<HKSampleType> = buildSet {
        add(HKObjectType.workoutType())
        if (HealthExportKind.RUN in kinds) add(distanceType())
    }

    private fun date(at: Instant): NSDate =
        kotlinx.datetime.Instant.fromEpochSeconds(at.getEpochSecond(), at.getNano()).toNSDate()

    private suspend fun call(work: ((Boolean, NSError?) -> Unit) -> Unit) =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                work { success, error ->
                    if (continuation.isActive) {
                        if (success && error == null) continuation.resume(Unit)
                        else
                            continuation.resumeWithException(HealthWriteException(error?.code ?: 0))
                    }
                }
            }
        }
}
