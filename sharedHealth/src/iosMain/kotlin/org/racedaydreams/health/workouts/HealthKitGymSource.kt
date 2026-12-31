@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.health.workouts

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.datetime.toKotlinInstant
import kotlinx.datetime.toNSDate
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthExports
import org.racedaydreams.domain.health.HealthReadPolicy
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.domain.workouts.WorkoutMeasures.Kind
import org.racedaydreams.health.healthReadFailure
import platform.Foundation.*
import platform.HealthKit.*
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Gym workouts from Apple Health. Apple never says whether reading was refused. */
class HealthKitGymSource(
    private val ownBundleIdentifier: String,
    private val now: () -> Instant,
    /** The person has asked the app to read gym workouts. */
    private val asked: () -> Boolean,
    private val store: HKHealthStore = HKHealthStore(),
) : GymWorkoutSource {
    override val subsystem = DiagnosticSubsystem.APPLE_HEALTH
    private val zone = LocalZone.SYSTEM

    override suspend fun access(): HealthAccess =
        when {
            !HKHealthStore.isHealthDataAvailable() -> HealthAccess.UNSUPPORTED
            asked() -> HealthAccess.HIDDEN
            else -> HealthAccess.NOT_ALLOWED
        }

    override suspend fun measures(): Map<Kind, HealthAccess> =
        access().let { access -> Kind.entries.associateWith { access } }

    override suspend fun earliest(): Instant = HealthReadPolicy.windowStart(now(), true)

    /** Finishing means only that Apple's sheet closed, never that reading was allowed. */
    @Throws(Exception::class)
    suspend fun requestAccess() =
        withContext(Dispatchers.Main) {
            if (!HKHealthStore.isHealthDataAvailable()) return@withContext
            val types = setOf<HKObjectType>(HKObjectType.workoutType()) + quantities
            suspendCancellableCoroutine { continuation ->
                store.requestAuthorizationToShareTypes(emptySet<HKSampleType>(), types) {
                    success,
                    error ->
                    if (continuation.isActive) {
                        if (success && error == null) continuation.resume(Unit)
                        else
                            continuation.resumeWithException(
                                IllegalStateException(
                                    "Apple Health did not finish the request. Nothing was changed."
                                )
                            )
                    }
                }
            }
        }

    override suspend fun read(from: Instant): GymRead {
        val (samples, _, anchor) = anchored(from, null)
        val (workouts, skipped, _) = workouts(samples)
        return GymRead(workouts, skipped, anchor?.let(::encode))
    }

    override suspend fun changes(cursor: String): GymChanges {
        val anchor = decode(cursor) ?: return GymChanges.Expired
        val (samples, deleted, next) = anchored(earliest(), anchor)
        val (workouts, skipped, unusable) = workouts(samples)
        return GymChanges.Records(
            workouts,
            deleted.toSet() + unusable,
            next?.let(::encode) ?: cursor,
            skipped,
        )
    }

    override suspend fun again(recordIds: List<String>): List<SourceWorkout> {
        val ids = recordIds.map { NSUUID(uUIDString = it) }.toSet()
        return workouts(
                samples(HKObjectType.workoutType(), HKQuery.predicateForObjectsWithUUIDs(ids))
            )
            .first
    }

    private suspend fun workouts(
        samples: List<HKSample>
    ): Triple<List<SourceWorkout>, Int, Set<String>> {
        val at = now()
        var skipped = 0
        val unusable = mutableSetOf<String>()
        val found = mutableListOf<SourceWorkout>()
        for (sample in samples) {
            val native = sample as? HKWorkout ?: continue
            val kind = kind(native)
            if (kind == null || own(native)) {
                unusable += native.UUID.UUIDString
                continue
            }
            val workout = workout(native, kind, at)
            if (workout == null) {
                skipped++
                unusable += native.UUID.UUIDString
            } else found += measured(workout, native)
        }
        return Triple(found, skipped, unusable)
    }

    private fun own(workout: HKWorkout): Boolean =
        workout.sourceRevision.source.bundleIdentifier == ownBundleIdentifier ||
            // A copy signed again by another Apple account has another identifier.
            HealthExports.owns(workout.metadata?.get(HKMetadataKeyExternalUUID) as? String)

    private fun workout(
        native: HKWorkout,
        kind: Pair<ImportedKind, String>,
        at: Instant,
    ): ImportedWorkout? {
        val id = native.UUID.UUIDString
        val start = moment(native.startDate)
        val end = moment(native.endDate)
        val seconds = end.getEpochSecond() - start.getEpochSecond()
        if (seconds !in ImportedWorkouts.SHORTEST_SECONDS..ImportedWorkouts.LONGEST_SECONDS)
            return null
        if (end.getEpochSecond() > at.getEpochSecond() + 300) return null
        val recorded =
            (native.metadata?.get(HKMetadataKeyTimeZone) as? String)
                ?.let { NSTimeZone.timeZoneWithName(it) }
                ?.secondsFromGMTForDate(native.startDate)
                ?.toInt()
        return ImportedWorkout(
            ImportedWorkouts.id(PROVIDER, id),
            PROVIDER,
            id,
            native.sourceRevision.source.bundleIdentifier.take(200),
            (native.device?.name ?: native.sourceRevision.productType)?.trim()?.take(80)?.ifEmpty {
                null
            },
            kind.first,
            kind.second,
            (native.metadata?.get(HKMetadataKeyWorkoutBrandName) as? String)
                ?.trim()
                ?.take(120)
                ?.ifEmpty { null },
            start,
            end,
            recorded ?: zone.offsetAt(start).getTotalSeconds(),
        )
    }

    private suspend fun measured(workout: ImportedWorkout, native: HKWorkout): SourceWorkout {
        val unread = mutableSetOf<Kind>()
        var interrupted = false
        val heart =
            try {
                heart(native, workout.start)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                interrupted = true
                emptyList()
            }
        // Apple hides a refusal, so nothing found may never wipe what was read before.
        if (heart.isEmpty()) unread += Kind.HEART_RATE
        fun sum(type: HKQuantityType?, unit: String): Double? =
            type
                ?.let { native.statisticsForType(it) }
                ?.sumQuantity()
                ?.doubleValueForUnit(HKUnit.unitFromString(unit))
        val active =
            sum(active, "kcal")
                ?: native.totalEnergyBurned?.doubleValueForUnit(HKUnit.unitFromString("kcal"))
        // Apple has no total of its own: it is the active and the resting part together.
        val resting = sum(resting, "kcal")
        val total = if (active != null && resting != null) active + resting else null
        val metres = native.totalDistance?.doubleValueForUnit(HKUnit.meterUnit())
        if (active == null) unread += Kind.ACTIVE_CALORIES
        if (total == null) unread += Kind.TOTAL_CALORIES
        if (metres == null) unread += Kind.DISTANCE
        // Apple's own duration already leaves out the pauses.
        val duration = native.duration.toLong()
        val measures =
            WorkoutMeasures.of(
                workout.seconds,
                duration.takeIf { it in 1 until workout.seconds },
                active,
                total,
                metres,
                heart,
            )
        return SourceWorkout(workout.copy(measures = measures), unread, interrupted)
    }

    /**
     * Heart rate saved with the workout, or written by the same source strictly during it. Other
     * readings of that day are never used.
     */
    private suspend fun heart(native: HKWorkout, start: Instant): List<HeartSample> {
        val type = heartRate ?: return emptyList()
        val during =
            NSCompoundPredicate.andPredicateWithSubpredicates(
                listOf(
                    HKQuery.predicateForSamplesWithStartDate(
                        native.startDate,
                        native.endDate,
                        HKQueryOptionStrictStartDate or HKQueryOptionStrictEndDate,
                    ),
                    HKQuery.predicateForObjectsFromSource(native.sourceRevision.source),
                )
            )
        val either =
            NSCompoundPredicate.orPredicateWithSubpredicates(
                listOf(HKQuery.predicateForObjectsFromWorkout(native), during)
            )
        val unit = HKUnit.unitFromString("count/min")
        return samples(type, either).mapNotNull { sample ->
            val quantity = (sample as? HKQuantitySample)?.quantity ?: return@mapNotNull null
            HeartSample(
                (moment(sample.startDate).getEpochSecond() - start.getEpochSecond()).toInt(),
                quantity.doubleValueForUnit(unit).toInt(),
            )
        }
    }

    private suspend fun samples(type: HKSampleType, predicate: NSPredicate): List<HKSample> =
        run { continuation ->
            HKSampleQuery(
                type,
                predicate,
                MOST.toULong(),
                listOf(NSSortDescriptor(HKSampleSortIdentifierStartDate, true)),
            ) { _, samples, error ->
                continuation.finish(error) { samples.orEmpty().filterIsInstance<HKSample>() }
            }
        }

    private data class Anchored(
        val samples: List<HKSample>,
        val deleted: List<String>,
        val anchor: HKQueryAnchor?,
    )

    private suspend fun anchored(from: Instant, anchor: HKQueryAnchor?): Anchored =
        run { continuation ->
            HKAnchoredObjectQuery(
                type = HKObjectType.workoutType(),
                predicate =
                    HKQuery.predicateForSamplesWithStartDate(
                        kotlinx.datetime.Instant.fromEpochSeconds(from.getEpochSecond()).toNSDate(),
                        null,
                        HKQueryOptionStrictStartDate,
                    ),
                anchor = anchor,
                limit = HKObjectQueryNoLimit,
            ) { _, samples, deleted, next, error ->
                continuation.finish(error) {
                    Anchored(
                        samples.orEmpty().filterIsInstance<HKSample>(),
                        deleted.orEmpty().mapNotNull { (it as? HKDeletedObject)?.UUID?.UUIDString },
                        next,
                    )
                }
            }
        }

    private suspend fun <T> run(query: (CancellableContinuation<T>) -> HKQuery): T =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val request = query(continuation)
                continuation.invokeOnCancellation {
                    dispatch_async(dispatch_get_main_queue()) { store.stopQuery(request) }
                }
                if (continuation.isActive) store.executeQuery(request)
            }
        }

    private fun <T> CancellableContinuation<T>.finish(error: NSError?, value: () -> T) {
        if (!isActive) return
        runCatching {
                error?.let { throw healthReadFailure(it.code) }
                value()
            }
            .fold(onSuccess = { resume(it) }, onFailure = { resumeWithException(it) })
    }

    private fun moment(date: NSDate): Instant =
        date.toKotlinInstant().let {
            Instants.ofEpochSecond(it.epochSeconds, it.nanosecondsOfSecond.toLong())
        }

    private fun encode(anchor: HKQueryAnchor): String? =
        NSKeyedArchiver.archivedDataWithRootObject(anchor, true, null)
            ?.base64EncodedStringWithOptions(0u)

    private fun decode(text: String): HKQueryAnchor? {
        val data = NSData.create(base64EncodedString = text, options = 0u) ?: return null
        return NSKeyedUnarchiver.unarchivedObjectOfClass(HKQueryAnchor.`class`()!!, data, null)
            as? HKQueryAnchor
    }

    companion object {
        const val PROVIDER = "hk"
        private const val MOST = 50_000

        private val heartRate =
            HKObjectType.quantityTypeForIdentifier(HKQuantityTypeIdentifierHeartRate)
        private val active =
            HKObjectType.quantityTypeForIdentifier(HKQuantityTypeIdentifierActiveEnergyBurned)
        private val resting =
            HKObjectType.quantityTypeForIdentifier(HKQuantityTypeIdentifierBasalEnergyBurned)
        private val quantities = listOfNotNull(heartRate, active, resting).toSet()

        /** Null for everything that is not gym training: running, swimming, yoga, team sports. */
        internal fun kind(workout: HKWorkout): Pair<ImportedKind, String>? =
            kind(
                workout.workoutActivityType,
                (workout.metadata?.get(HKMetadataKeyIndoorWorkout) as? NSNumber)?.boolValue,
            )

        internal fun kind(
            type: HKWorkoutActivityType,
            indoor: Boolean?,
        ): Pair<ImportedKind, String>? =
            when (type) {
                HKWorkoutActivityTypeTraditionalStrengthTraining ->
                    ImportedKind.STRENGTH to "TraditionalStrengthTraining"
                HKWorkoutActivityTypeFunctionalStrengthTraining ->
                    ImportedKind.FUNCTIONAL to "FunctionalStrengthTraining"
                HKWorkoutActivityTypeCoreTraining -> ImportedKind.CORE to "CoreTraining"
                HKWorkoutActivityTypeHighIntensityIntervalTraining ->
                    ImportedKind.INTERVALS to "HighIntensityIntervalTraining"
                HKWorkoutActivityTypeCrossTraining -> ImportedKind.CROSS_TRAINING to "CrossTraining"
                HKWorkoutActivityTypeMixedCardio -> ImportedKind.MIXED to "MixedCardio"
                HKWorkoutActivityTypeElliptical -> ImportedKind.MACHINE to "Elliptical"
                HKWorkoutActivityTypeStairClimbing -> ImportedKind.MACHINE to "StairClimbing"
                // Also used on water and on the road, so it must say that it was indoors.
                HKWorkoutActivityTypeRowing ->
                    (ImportedKind.MACHINE to "Rowing").takeIf { indoor == true }
                HKWorkoutActivityTypeCycling ->
                    (ImportedKind.MACHINE to "Cycling").takeIf { indoor == true }
                HKWorkoutActivityTypeOther -> ImportedKind.OTHER to "Other"
                else -> null
            }
    }
}
