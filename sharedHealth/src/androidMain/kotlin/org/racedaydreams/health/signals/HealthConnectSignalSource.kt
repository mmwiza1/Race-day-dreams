package org.racedaydreams.health.signals

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.reflect.KClass
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone

/**
 * Health Connect records as shared readings. One change token per record type, as Google advises.
 */
class HealthConnectSignalSource(
    private val client: () -> HealthConnectClient,
    private val now: () -> Instant = Instant::now,
    private val zoneId: () -> ZoneId = ZoneId::systemDefault,
) : HealthSignalSource {
    override val subsystem = DiagnosticSubsystem.HEALTH_CONNECT
    override val measures = types.keys.toList()

    private val zone = LocalZone { zoneId().rules.getOffset(it) }

    override suspend fun access(measure: HealthMeasure): HealthAccess {
        val permission = permission(measure) ?: return HealthAccess.UNSUPPORTED
        return if (permission in client().permissionController.getGrantedPermissions())
            HealthAccess.ALLOWED
        else HealthAccess.NOT_ALLOWED
    }

    override suspend fun earliestDay(today: LocalDate): LocalDate =
        if (
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in
                client().permissionController.getGrantedPermissions()
        )
            today.minusDays(HealthSignalImport.HISTORY_DAYS)
        // Health Connect refuses anything older than 30 days; one day is kept in hand.
        else today.minusDays(29)

    override suspend fun read(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
        mark: Boolean,
    ): SignalRead {
        val type = requireNotNull(types[measure])
        if (measure.dailyTotal) return totals(measure, from, today)
        val client = client()
        val token = if (mark) client.getChangesToken(ChangesTokenRequest(setOf(type))) else null
        val at = now()
        val range = TimeRangeFilter.between(from.atStartOfDay(zoneId()).toInstant(), at)
        val readings = mutableListOf<HealthReading>()
        var skipped = 0
        var page: String? = null
        do {
            val response =
                client.readRecords(
                    ReadRecordsRequest(type, range, pageSize = 1000, pageToken = page)
                )
            for (record in response.records) {
                val reading = reading(measure, record, at)
                if (reading == null) skipped++ else readings += reading
            }
            check(readings.size <= MAX_READINGS) { "Too many records." }
            page = response.pageToken?.takeIf { it.isNotEmpty() }
        } while (page != null)
        return SignalRead(readings, skipped, token)
    }

    override suspend fun changes(measure: HealthMeasure, cursor: String): SignalChanges {
        val client = client()
        val readings = linkedMapOf<String, HealthReading>()
        val removed = linkedSetOf<String>()
        var skipped = 0
        var token = cursor
        val at = now()
        do {
            val response = client.getChanges(token)
            if (response.changesTokenExpired) return SignalChanges.Expired
            for (change in response.changes) when (change) {
                is DeletionChange -> {
                    readings.remove(change.recordId)
                    removed += change.recordId
                }
                is UpsertionChange -> {
                    val id = change.record.metadata.id
                    val reading = reading(measure, change.record, at)
                    if (reading == null) {
                        // An edit that is no longer usable must not leave the old value behind.
                        skipped++
                        readings.remove(id)
                        removed += id
                    } else readings[id] = reading
                }
            }
            check(readings.size + removed.size <= MAX_READINGS) { "Too many changes." }
            token = response.nextChangesToken
        } while (response.hasMore)
        return SignalChanges.Records(readings.values.toList(), removed.toList(), token, skipped)
    }

    /** Health Connect's own daily totals, which remove overlap between a phone and a watch. */
    private suspend fun totals(
        measure: HealthMeasure,
        from: LocalDate,
        today: LocalDate,
    ): SignalRead {
        val steps = measure == HealthMeasure.STEPS
        val metric: AggregateMetric<*> =
            if (steps) StepsRecord.COUNT_TOTAL else ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
        val at = now()
        val zoneId = zoneId()
        var skipped = 0
        val rows =
            client()
                .aggregateGroupByPeriod(
                    AggregateGroupByPeriodRequest(
                        setOf(metric),
                        TimeRangeFilter.between(
                            from.atStartOfDay(),
                            today.plusDays(1).atTime(LocalTime.MIDNIGHT),
                        ),
                        Period.ofDays(1),
                    )
                )
                .mapNotNull { day ->
                    val value =
                        if (steps) day.result[StepsRecord.COUNT_TOTAL]?.toDouble()
                        else
                            day.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]
                                ?.inKilocalories
                    if (value == null) return@mapNotNull null
                    val date = day.startTime.toLocalDate()
                    val start = date.atStartOfDay(zoneId).toInstant()
                    val end = minOf(date.plusDays(1).atStartOfDay(zoneId).toInstant(), at)
                    HealthReading.orNull(
                            measure,
                            date.toString(),
                            start,
                            // The last second of the day, so the total belongs to that day.
                            if (end == at) end else end.minusSeconds(1),
                            value,
                            TOTAL_SOURCE,
                            at,
                            null,
                            zone,
                        )
                        .also { if (it == null) skipped++ }
                }
        return SignalRead(rows, skipped)
    }

    companion object {
        /** Unchanged since 0.10, so an earlier baseline for steps carries on. */
        const val TOTAL_SOURCE = "Health Connect aggregate"
        private const val MAX_READINGS = 50_000

        private val types: Map<HealthMeasure, KClass<out Record>> =
            linkedMapOf(
                HealthMeasure.SLEEP_MINUTES to SleepSessionRecord::class,
                HealthMeasure.RESTING_HR to RestingHeartRateRecord::class,
                HealthMeasure.HRV_RMSSD to HeartRateVariabilityRmssdRecord::class,
                HealthMeasure.VO2_MAX to Vo2MaxRecord::class,
                HealthMeasure.STEPS to StepsRecord::class,
                HealthMeasure.ACTIVE_ENERGY to ActiveCaloriesBurnedRecord::class,
                HealthMeasure.BODY_FAT to BodyFatRecord::class,
                HealthMeasure.LEAN_MASS to LeanBodyMassRecord::class,
            )

        fun permission(measure: HealthMeasure): String? =
            types[measure]?.let { HealthPermission.getReadPermission(it) }
    }

    internal fun reading(measure: HealthMeasure, record: Record, at: Instant): HealthReading? =
        when (record) {
            is SleepSessionRecord -> sleep(record, at)
            is RestingHeartRateRecord ->
                point(
                    measure,
                    record,
                    record.time,
                    record.zoneOffset,
                    record.beatsPerMinute.toDouble(),
                    at,
                )
            is HeartRateVariabilityRmssdRecord ->
                point(
                    measure,
                    record,
                    record.time,
                    record.zoneOffset,
                    record.heartRateVariabilityMillis,
                    at,
                )
            is Vo2MaxRecord ->
                point(
                    measure,
                    record,
                    record.time,
                    record.zoneOffset,
                    record.vo2MillilitersPerMinuteKilogram,
                    at,
                )
            is BodyFatRecord ->
                point(measure, record, record.time, record.zoneOffset, record.percentage.value, at)
            is LeanBodyMassRecord ->
                point(measure, record, record.time, record.zoneOffset, record.mass.inKilograms, at)
            else -> null
        }

    private fun point(
        measure: HealthMeasure,
        record: Record,
        time: Instant,
        offset: ZoneOffset?,
        value: Double,
        at: Instant,
    ) = value(measure, record.metadata, time, time, offset, value, at)

    private fun sleep(record: SleepSessionRecord, at: Instant): HealthReading? {
        val segments =
            record.stages.map {
                SleepNights.Segment(
                    it.startTime,
                    it.endTime,
                    when (it.stage) {
                        SleepSessionRecord.STAGE_TYPE_AWAKE,
                        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
                        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStage.AWAKE
                        SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStage.LIGHT
                        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.DEEP
                        SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.REM
                        else -> SleepStage.ASLEEP
                    },
                )
            }
        val stages = segments.takeIf { it.isNotEmpty() }?.let(SleepNights::stages)
        // Without stages only the length of the session is known, and the screen says so.
        val minutes =
            stages?.let(SleepNights::asleepMinutes)
                ?: ((record.endTime.epochSecond - record.startTime.epochSecond) / 60.0 -
                    (stages?.awake ?: 0.0))
        return value(
            HealthMeasure.SLEEP_MINUTES,
            record.metadata,
            record.startTime,
            record.endTime,
            record.endZoneOffset,
            minutes,
            at,
            stages?.takeIf { SleepNights.asleepMinutes(it) != null },
        )
    }

    private fun value(
        measure: HealthMeasure,
        metadata: Metadata,
        start: Instant,
        end: Instant,
        offset: ZoneOffset?,
        value: Double,
        at: Instant,
        stages: SleepStages? = null,
    ): HealthReading? =
        HealthReading.orNull(
            measure,
            metadata.id,
            start,
            end,
            value,
            metadata.dataOrigin.packageName,
            at,
            offset?.totalSeconds,
            zone,
            listOfNotNull(metadata.device?.manufacturer, metadata.device?.model).joinToString(" "),
            stages,
        )
}
