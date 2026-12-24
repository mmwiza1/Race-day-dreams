@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.health.signals

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.datetime.toKotlinInstant
import kotlinx.datetime.toNSDate
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.health.healthReadFailure
import platform.Foundation.*
import platform.HealthKit.*
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** HealthKit samples as shared readings. Apple never says whether reading was refused. */
class HealthKitSignalSource(
    private val now: () -> Instant,
    /** Measures the person has asked the app to read. */
    private val asked: () -> Set<HealthMeasure>,
    private val store: HKHealthStore = HKHealthStore(),
) : HealthSignalSource {
    override val subsystem = DiagnosticSubsystem.APPLE_HEALTH
    override val measures =
        listOf(
            HealthMeasure.SLEEP_MINUTES,
            HealthMeasure.RESTING_HR,
            HealthMeasure.HRV_SDNN,
            HealthMeasure.VO2_MAX,
            HealthMeasure.STEPS,
            HealthMeasure.ACTIVE_ENERGY,
            HealthMeasure.EXERCISE_MINUTES,
            HealthMeasure.BODY_FAT,
            HealthMeasure.LEAN_MASS,
        )

    private val zone = LocalZone.SYSTEM

    override suspend fun access(measure: HealthMeasure): HealthAccess =
        when {
            !HKHealthStore.isHealthDataAvailable() -> HealthAccess.UNSUPPORTED
            measure in asked() -> HealthAccess.HIDDEN
            else -> HealthAccess.NOT_ALLOWED
        }

    override suspend fun earliestDay(today: LocalDate): LocalDate =
        today.minusDays(HealthSignalImport.HISTORY_DAYS)

    /** Finishing means only that Apple's sheet closed, never that reading was allowed. */
    @Throws(Exception::class)
    suspend fun requestAccess(chosen: Set<HealthMeasure>) =
        withContext(Dispatchers.Main) {
            val types = chosen.filter { it in measures }.map(::sampleType).toSet()
            if (types.isEmpty() || !HKHealthStore.isHealthDataAvailable()) return@withContext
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

    override suspend fun read(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
        mark: Boolean,
    ): SignalRead {
        val at = now()
        if (measure.dailyTotal) return totals(measure, from, at)
        val (samples, _, anchor) = anchored(measure, midnight(from), null)
        val (readings, skipped) = readings(measure, samples, at)
        return SignalRead(readings, skipped, if (mark) anchor?.let(::encode) else null)
    }

    override suspend fun changes(measure: HealthMeasure, cursor: String): SignalChanges {
        val anchor = decode(cursor) ?: return SignalChanges.Expired
        val at = now()
        val from =
            CalendarDates.atOffset(at, zone.offsetAt(at)).minusDays(HealthSignalImport.HISTORY_DAYS)
        val (samples, deleted, next) = anchored(measure, midnight(from), anchor)
        val marker = next?.let(::encode) ?: cursor
        // One night is many samples, and a deleted one has no date, so nights are built again.
        if (
            measure == HealthMeasure.SLEEP_MINUTES && (samples.isNotEmpty() || deleted.isNotEmpty())
        )
            return SignalChanges.ReadAgain(marker)
        val (readings, skipped) = readings(measure, samples, at)
        return SignalChanges.Records(readings, deleted, marker, skipped)
    }

    private data class Anchored(
        val samples: List<HKSample>,
        val deleted: List<String>,
        val anchor: HKQueryAnchor?,
    )

    private suspend fun anchored(
        measure: HealthMeasure,
        from: NSDate,
        anchor: HKQueryAnchor?,
    ): Anchored = run { continuation ->
        HKAnchoredObjectQuery(
            type = sampleType(measure),
            predicate =
                HKQuery.predicateForSamplesWithStartDate(from, null, HKQueryOptionStrictStartDate),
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

    /** HealthKit's own daily totals, which remove overlap between an iPhone and a watch. */
    private suspend fun totals(measure: HealthMeasure, from: LocalDate, at: Instant): SignalRead {
        val start = midnight(from)
        val unit = unit(measure)
        return run { continuation ->
            HKStatisticsCollectionQuery(
                    quantityType = sampleType(measure) as HKQuantityType,
                    quantitySamplePredicate =
                        HKQuery.predicateForSamplesWithStartDate(
                            start,
                            null,
                            HKQueryOptionStrictStartDate,
                        ),
                    options = HKStatisticsOptionCumulativeSum,
                    anchorDate = start,
                    intervalComponents = NSDateComponents().apply { day = 1 },
                )
                .apply {
                    initialResultsHandler = { _, collection, error ->
                        continuation.finish(error) {
                            val readings = mutableListOf<HealthReading>()
                            var skipped = 0
                            collection?.enumerateStatisticsFromDate(start, instant(at)) { day, _ ->
                                val total = day?.sumQuantity()?.doubleValueForUnit(unit)
                                if (day != null && total != null) {
                                    val begin = moment(day.startDate)
                                    val last =
                                        Instants.ofEpochSecond(
                                            minOf(
                                                moment(day.endDate).getEpochSecond() - 1,
                                                at.getEpochSecond(),
                                            )
                                        )
                                    val date = CalendarDates.atOffset(begin, zone.offsetAt(begin))
                                    val reading =
                                        HealthReading.orNull(
                                            measure,
                                            date.toString(),
                                            begin,
                                            last,
                                            total,
                                            TOTAL_SOURCE,
                                            at,
                                            null,
                                            zone,
                                        )
                                    if (reading == null) skipped++ else readings += reading
                                }
                            }
                            SignalRead(readings, skipped)
                        }
                    }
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

    private fun readings(
        measure: HealthMeasure,
        samples: List<HKSample>,
        at: Instant,
    ): Pair<List<HealthReading>, Int> {
        if (measure == HealthMeasure.SLEEP_MINUTES) return nights(samples, at)
        var skipped = 0
        val unit = unit(measure)
        val scale = if (measure == HealthMeasure.BODY_FAT) 100.0 else 1.0
        val readings =
            samples.mapNotNull { sample ->
                val quantity = (sample as? HKQuantitySample)?.quantity
                val reading =
                    if (quantity == null || !quantity.isCompatibleWithUnit(unit)) null
                    else
                        HealthReading.orNull(
                            measure,
                            sample.UUID.UUIDString,
                            moment(sample.startDate),
                            moment(sample.endDate),
                            quantity.doubleValueForUnit(unit) * scale,
                            sample.sourceRevision.source.bundleIdentifier,
                            at,
                            offset(sample),
                            zone,
                            sample.sourceRevision.productType,
                        )
                if (reading == null) skipped++
                reading
            }
        return readings to skipped
    }

    /** Apple stores a night as many samples; each source's samples become its own nights. */
    private fun nights(samples: List<HKSample>, at: Instant): Pair<List<HealthReading>, Int> {
        var skipped = 0
        val readings = mutableListOf<HealthReading>()
        for ((source, owned) in samples.groupBy { it.sourceRevision.source.bundleIdentifier }) {
            val byEnd = owned.associateBy { moment(it.endDate).getEpochSecond() }
            val segments =
                owned.mapNotNull { sample ->
                    val stage =
                        when ((sample as? HKCategorySample)?.value) {
                            HKCategoryValueSleepAnalysisAwake -> SleepStage.AWAKE
                            HKCategoryValueSleepAnalysisAsleepCore -> SleepStage.LIGHT
                            HKCategoryValueSleepAnalysisAsleepDeep -> SleepStage.DEEP
                            HKCategoryValueSleepAnalysisAsleepREM -> SleepStage.REM
                            HKCategoryValueSleepAnalysisAsleepUnspecified -> SleepStage.ASLEEP
                            HKCategoryValueSleepAnalysisInBed -> SleepStage.IN_BED
                            else -> null
                        }
                    if (stage == null) skipped++
                    stage?.let {
                        SleepNights.Segment(moment(sample.startDate), moment(sample.endDate), it)
                    }
                }
            for (night in SleepNights.split(segments)) {
                val stages = SleepNights.stages(night)
                // Time in bed alone does not say that anyone slept.
                val minutes = SleepNights.asleepMinutes(stages) ?: continue
                val asleep = night.filter { it.stage != SleepStage.IN_BED }
                val start = asleep.minOf { it.start }
                val end = asleep.maxOf { it.end }
                val last = byEnd[end.getEpochSecond()]
                val reading =
                    HealthReading.orNull(
                        HealthMeasure.SLEEP_MINUTES,
                        "$source:${start.getEpochSecond()}",
                        start,
                        end,
                        minutes,
                        source,
                        at,
                        last?.let(::offset),
                        zone,
                        last?.sourceRevision?.productType,
                        stages,
                    )
                if (reading == null) skipped++ else readings += reading
            }
        }
        return readings to skipped
    }

    private fun sampleType(measure: HealthMeasure): HKSampleType =
        checkNotNull(
            if (measure == HealthMeasure.SLEEP_MINUTES)
                HKObjectType.categoryTypeForIdentifier(HKCategoryTypeIdentifierSleepAnalysis)
            else
                HKObjectType.quantityTypeForIdentifier(
                    when (measure) {
                        HealthMeasure.RESTING_HR -> HKQuantityTypeIdentifierRestingHeartRate
                        HealthMeasure.HRV_SDNN -> HKQuantityTypeIdentifierHeartRateVariabilitySDNN
                        HealthMeasure.VO2_MAX -> HKQuantityTypeIdentifierVO2Max
                        HealthMeasure.STEPS -> HKQuantityTypeIdentifierStepCount
                        HealthMeasure.ACTIVE_ENERGY -> HKQuantityTypeIdentifierActiveEnergyBurned
                        HealthMeasure.EXERCISE_MINUTES -> HKQuantityTypeIdentifierAppleExerciseTime
                        HealthMeasure.BODY_FAT -> HKQuantityTypeIdentifierBodyFatPercentage
                        HealthMeasure.LEAN_MASS -> HKQuantityTypeIdentifierLeanBodyMass
                        else -> error("Apple Health does not have this measure.")
                    }
                )
        ) {
            "Apple Health does not have this measure on this iPhone."
        }

    private fun unit(measure: HealthMeasure): HKUnit =
        when (measure) {
            HealthMeasure.RESTING_HR -> HKUnit.unitFromString("count/min")
            HealthMeasure.HRV_SDNN -> HKUnit.unitFromString("ms")
            HealthMeasure.VO2_MAX -> HKUnit.unitFromString("ml/kg*min")
            HealthMeasure.STEPS -> HKUnit.unitFromString("count")
            HealthMeasure.ACTIVE_ENERGY -> HKUnit.unitFromString("kcal")
            HealthMeasure.BODY_FAT -> HKUnit.unitFromString("%")
            HealthMeasure.LEAN_MASS -> HKUnit.unitFromString("kg")
            else -> HKUnit.unitFromString("min")
        }

    /** The time zone recorded with the sample, when its source supplied one. */
    private fun offset(sample: HKSample): Int? {
        val name = sample.metadata?.get(HKMetadataKeyTimeZone) as? String ?: return null
        val recorded = NSTimeZone.timeZoneWithName(name) ?: return null
        return recorded.secondsFromGMTForDate(sample.endDate).toInt()
    }

    private fun moment(date: NSDate): Instant =
        date.toKotlinInstant().let {
            Instants.ofEpochSecond(it.epochSeconds, it.nanosecondsOfSecond.toLong())
        }

    private fun instant(at: Instant): NSDate =
        kotlinx.datetime.Instant.fromEpochSeconds(at.getEpochSecond(), at.getNano()).toNSDate()

    private fun midnight(date: LocalDate): NSDate {
        val parts =
            NSDateComponents().apply {
                year = date.getYear().toLong()
                month = date.getMonthValue().toLong()
                day = date.getDayOfMonth().toLong()
            }
        val calendar = NSCalendar(NSCalendarIdentifierGregorian)
        return checkNotNull(calendar.dateFromComponents(parts))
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
        const val TOTAL_SOURCE = "Apple Health total"
    }
}
