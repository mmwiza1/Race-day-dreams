package org.racedaydreams.domain.health

import org.racedaydreams.domain.time.*

/**
 * 0.32: the measurements the app reads from Health Connect or Apple Health, apart from runs, height
 * and weight. One entry is one kind of record with one unit and one method; two kinds are never
 * added together or compared. The names are stored, so they must not change.
 */
enum class HealthMeasure(
    val label: String,
    val unit: String,
    /** Why the app asks, shown beside the choice. */
    val reason: String,
    /** Identifies stored records; the first four are those written since schema 7. */
    val prefix: String,
    /** Values outside this are measurement or unit mistakes, left out and counted. */
    val plausible: ClosedFloatingPointRange<Double>,
    /** A whole-day total worked out by the phone, which already removes phone and watch overlap. */
    val dailyTotal: Boolean = false,
) {
    SLEEP_MINUTES(
        "Sleep",
        "min",
        "Shows how long and when you slept, and lets coaching notice several short nights.",
        "sleep",
        1.0..1440.0,
    ),
    RESTING_HR(
        "Resting heart rate",
        "bpm",
        "Shows your usual resting heart rate and changes that last.",
        "rhr",
        20.0..150.0,
    ),
    HRV_RMSSD(
        "Heart rate variability (RMSSD)",
        "ms",
        "Shows your usual range and changes that last.",
        "hrv",
        1.0..400.0,
    ),
    /** Apple's method. It is a different calculation from RMSSD, so it is a different measure. */
    HRV_SDNN(
        "Heart rate variability (SDNN)",
        "ms",
        "Shows your usual range and changes that last.",
        "sdnn",
        1.0..400.0,
    ),
    VO2_MAX(
        "VO₂ max",
        "ml/kg/min",
        "Shows the fitness estimate made by your watch.",
        "vo2",
        10.0..100.0,
    ),
    STEPS("Steps", "steps", "Shows your activity outside training.", "steps", 0.0..200_000.0, true),
    ACTIVE_ENERGY(
        "Active energy",
        "kcal",
        "Shows your watch's estimate of energy used by moving. It is not food advice.",
        "energy",
        0.0..20_000.0,
        true,
    ),
    EXERCISE_MINUTES(
        "Exercise time",
        "min",
        "Shows the minutes counted by your watch as exercise.",
        "exercise",
        0.0..1440.0,
        true,
    ),
    BODY_FAT("Body fat", "%", "Shows the estimate from your scale or watch.", "fat", 2.0..75.0),
    LEAN_MASS(
        "Lean body mass",
        "kg",
        "Shows the estimate from your scale or watch.",
        "lean",
        10.0..200.0,
    );

    val variability: Boolean
        get() = this == HRV_RMSSD || this == HRV_SDNN
}

enum class SleepStage {
    AWAKE,
    LIGHT,
    DEEP,
    REM,
    /** Asleep, without saying which stage. */
    ASLEEP,
    /** In bed only; says nothing about being asleep. */
    IN_BED,
}

/** Minutes in each stage as estimated by the wearable. Zero means none was recorded. */
data class SleepStages(
    val awake: Double,
    val light: Double,
    val deep: Double,
    val rem: Double,
    val asleep: Double,
) {
    /** Light, deep and REM were told apart; otherwise only time asleep is known. */
    val detailed: Boolean
        get() = light + deep + rem > 0

    fun encode(): String = listOf(awake, light, deep, rem, asleep).joinToString(";")

    companion object {
        fun decode(text: String?): SleepStages? {
            val parts = text?.split(';')?.map { it.toDoubleOrNull() ?: return null } ?: return null
            if (parts.size != 5 || parts.any { !it.isFinite() || it < 0 }) return null
            return SleepStages(parts[0], parts[1], parts[2], parts[3], parts[4])
        }
    }
}

/** One stored measurement exactly as supplied: nothing is combined or corrected here. */
data class HealthReading(
    /** Stable and unique: the measure's prefix and the platform's own record identity. */
    val id: String,
    val measure: HealthMeasure,
    /** The person's calendar day; a night belongs to the day it ended. */
    val date: LocalDate,
    val start: Instant,
    val end: Instant,
    val value: Double,
    /** The app that wrote it, or the platform for a daily total. */
    val source: String,
    val importedAt: Instant,
    /** The time zone offset recorded with it; null when the source gave none. */
    val offsetSeconds: Int? = null,
    val device: String? = null,
    val stages: SleepStages? = null,
) {
    fun observation(): HealthIntelligence.Observation? {
        val metric =
            when (measure) {
                HealthMeasure.SLEEP_MINUTES -> HealthIntelligence.Metric.SLEEP_MINUTES
                HealthMeasure.RESTING_HR -> HealthIntelligence.Metric.RESTING_HR
                HealthMeasure.HRV_RMSSD -> HealthIntelligence.Metric.HRV_RMSSD
                HealthMeasure.HRV_SDNN -> HealthIntelligence.Metric.HRV_SDNN
                HealthMeasure.STEPS -> HealthIntelligence.Metric.STEPS
                else -> return null
            }
        return HealthIntelligence.Observation(
            id,
            metric,
            date,
            start,
            end,
            value,
            source,
            importedAt,
        )
    }

    companion object {
        /** Today's running total is left out: a part of a day would look like a quiet day. */
        fun observations(
            readings: List<HealthReading>,
            today: LocalDate,
        ): List<HealthIntelligence.Observation> =
            readings
                .filterNot { it.measure.dailyTotal && it.date == today }
                .mapNotNull { it.observation() }

        /** Null for a value no person could have, so one bad record is left out on its own. */
        fun orNull(
            measure: HealthMeasure,
            recordId: String,
            start: Instant,
            end: Instant,
            value: Double,
            source: String,
            importedAt: Instant,
            offsetSeconds: Int?,
            fallback: LocalZone,
            device: String? = null,
            stages: SleepStages? = null,
        ): HealthReading? {
            if (recordId.isBlank() || source.isBlank() || !value.isFinite()) return null
            if (value !in measure.plausible || end.isBefore(start)) return null
            // Tolerates a watch clock that is slightly ahead, never a date in the future.
            if (end.getEpochSecond() > importedAt.getEpochSecond() + 300) return null
            val offset =
                offsetSeconds?.takeIf { it in -64_800..64_800 }?.let { Offsets.ofTotalSeconds(it) }
                    ?: fallback.offsetAt(end)
            return HealthReading(
                "${measure.prefix}:$recordId",
                measure,
                CalendarDates.atOffset(end, offset),
                start,
                end,
                value,
                source.take(200),
                importedAt,
                offsetSeconds,
                device?.trim()?.take(80)?.ifEmpty { null },
                stages,
            )
        }
    }
}

/** Turns stage records into nights. Overlapping records count once. */
object SleepNights {
    data class Segment(val start: Instant, val end: Instant, val stage: SleepStage)

    /** Longer than any usual time awake in the night, shorter than the gap before a nap. */
    const val NEW_SLEEP_GAP_SECONDS = 2 * 3600L

    /**
     * Minutes per stage for one sleep. A moment covered by two records is counted once, in this
     * order: awake, deep, REM, light, asleep.
     */
    fun stages(segments: List<Segment>): SleepStages {
        val counted = mutableListOf<LongRange>()
        fun take(stage: SleepStage): Double {
            var seconds = 0L
            for (range in merge(segments.filter { it.stage == stage })) {
                var pieces = listOf(range)
                for (used in counted) pieces = pieces.flatMap { subtract(it, used) }
                seconds += pieces.sumOf { it.last - it.first }
                counted += pieces
            }
            return seconds / 60.0
        }
        val awake = take(SleepStage.AWAKE)
        val deep = take(SleepStage.DEEP)
        val rem = take(SleepStage.REM)
        val light = take(SleepStage.LIGHT)
        return SleepStages(awake, light, deep, rem, take(SleepStage.ASLEEP))
    }

    /** Time asleep, or null when the records only say "in bed" or "awake". */
    fun asleepMinutes(stages: SleepStages): Double? =
        (stages.light + stages.deep + stages.rem + stages.asleep).takeIf { it > 0 }

    /** Splits one source's records into separate sleeps. */
    fun split(segments: List<Segment>): List<List<Segment>> {
        val result = mutableListOf<MutableList<Segment>>()
        var end = Long.MIN_VALUE
        for (segment in segments.sortedBy { it.start }) {
            if (!segment.end.isAfter(segment.start)) continue
            val start = segment.start.getEpochSecond()
            if (result.isEmpty() || start - end > NEW_SLEEP_GAP_SECONDS)
                result += mutableListOf<Segment>()
            result.last() += segment
            end = maxOf(end, segment.end.getEpochSecond())
        }
        return result
    }

    private fun merge(segments: List<Segment>): List<LongRange> {
        val out = mutableListOf<LongRange>()
        for (s in segments.sortedBy { it.start }) {
            val start = s.start.getEpochSecond()
            val end = s.end.getEpochSecond()
            val last = out.lastOrNull()
            if (last != null && start <= last.last)
                out[out.lastIndex] = last.first..maxOf(last.last, end)
            else out += start..end
        }
        return out
    }

    private fun subtract(range: LongRange, used: LongRange): List<LongRange> {
        if (used.last <= range.first || used.first >= range.last) return listOf(range)
        return listOf(range.first..used.first, used.last..range.last).filter { it.last > it.first }
    }
}

/** What the platform says about reading one measure. Apple never says that access was refused. */
enum class HealthAccess {
    ALLOWED,
    NOT_ALLOWED,
    /** Apple Health: asked for, but the answer is hidden from the app. */
    HIDDEN,
    /** This phone or version does not have the measure. */
    UNSUPPORTED,
}

enum class HealthImportOutcome {
    IMPORTED,
    /** Read without a problem, but there was nothing to read. */
    NO_DATA,
    NOT_ALLOWED,
    UNSUPPORTED,
    FAILED,
}

/** How far one measure has been imported. Saved together with the readings it describes. */
data class HealthImportState(
    val measure: HealthMeasure,
    val outcome: HealthImportOutcome,
    val lastAttempt: Instant,
    val lastSuccess: Instant? = null,
    /** The platform's own marker for "changes since"; null when there is none. */
    val cursor: String? = null,
    /** The first day that has been read. */
    val coveredFrom: LocalDate? = null,
    val imported: Int = 0,
    val removed: Int = 0,
    val skipped: Int = 0,
    /** Times an expired marker made the app read the period again. */
    val recovered: Int = 0,
    /** Category only; never the platform's message or a value. */
    val failure: String? = null,
)

interface HealthSignalStore {
    fun state(measure: HealthMeasure): HealthImportState?

    fun states(): List<HealthImportState>

    /** Saves readings and the state that describes them together, or not at all. */
    fun commit(change: HealthSignalChange, state: HealthImportState)

    /** A failed or refused attempt: every reading and marker already saved stays. */
    fun note(state: HealthImportState)

    fun readings(from: LocalDate, until: LocalDate): List<HealthReading>

    /** Removes the imported copy only; the health app keeps its own records. */
    fun forget(measure: HealthMeasure)
}

data class HealthSignalChange(
    val measure: HealthMeasure,
    val readings: List<HealthReading> = emptyList(),
    val removedIds: List<String> = emptyList(),
    /** When set, everything stored for these days is replaced by [readings]. */
    val replaceFrom: LocalDate? = null,
    val replaceUntil: LocalDate? = null,
)
