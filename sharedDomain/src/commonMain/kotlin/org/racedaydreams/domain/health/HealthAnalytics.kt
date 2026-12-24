package org.racedaydreams.domain.health

import kotlin.math.abs
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.presentation.DashboardAnalytics.Window
import org.racedaydreams.domain.time.*

/**
 * 0.32: read-only summaries of imported readings for Progress. A null always means "not enough
 * recorded" and is never shown as zero. Nothing here scores or diagnoses anyone.
 */
object HealthAnalytics {
    data class Day(val date: LocalDate, val value: Double, val reading: HealthReading)

    /** One bar or point: a day in "This week" and "4 weeks", otherwise a week. */
    data class Point(val start: LocalDate, val value: Double?, val days: Int)

    data class Summary(
        val measure: HealthMeasure,
        val window: Window,
        val source: String,
        /** Other sources with readings in the period, kept but not mixed in. */
        val otherSources: Int,
        val latest: Day,
        /** [average] or middle value over the period; null when nothing was recorded in it. */
        val typical: Double?,
        val earlier: Double?,
        val daysRecorded: Int,
        val points: List<Point>,
        val weekly: Boolean,
        val range: PersonalRange?,
        val standing: PersonalRange.Standing,
        /** The last 7 days, as compared with [range]. */
        val recent: Double?,
        /** The newest reading came from another source, so nothing is compared for now. */
        val sourceChanged: Boolean,
        val lastImported: Instant,
    ) {
        /** Totals and sleep are averaged; heart, fitness and body readings use the middle value. */
        val average: Boolean
            get() = averaged(measure)
    }

    data class Sleep(
        val nights: Int,
        /** Typical distance of the middle of a night from its usual time; null below 4 nights. */
        val timingMinutes: Double?,
        /** Usual times as minutes after midnight. */
        val usualStart: Int?,
        val usualEnd: Int?,
        /** Average minutes per night, over nights where the wearable told stages apart. */
        val stages: SleepStages?,
        val stagedNights: Int,
    )

    fun averaged(measure: HealthMeasure): Boolean =
        measure.dailyTotal || measure == HealthMeasure.SLEEP_MINUTES

    /** Null when the measure has no readings at all, so the screen can leave it out. */
    fun summary(
        readings: List<HealthReading>,
        measure: HealthMeasure,
        today: LocalDate,
        period: Period,
    ): Summary? {
        val own =
            readings.filter { it.measure == measure && it.date.toEpochDay() <= today.toEpochDay() }
        val source =
            PersonalRange.source(
                own.groupBy { it.source }.mapValues { (_, rows) -> rows.map { it.date } },
                today,
            ) ?: return null
        val days = days(own.filter { it.source == source })
        val window = DashboardAnalytics.window(period, today)
        // Today's total is still growing, so it is shown as the latest but not averaged.
        val complete = days.filterNot { measure.dailyTotal && it.date == today }
        val inside = complete.filter { window.contains(it.date) }
        val before = DashboardAnalytics.previousWindow(period, today)
        val recent = complete.filter { it.date.toEpochDay() > today.toEpochDay() - 7 }
        val reference = complete.filter { today.toEpochDay() - it.date.toEpochDay() in 7L..34L }
        val range = PersonalRange.of(reference.map { it.value }, PersonalRange.noise(measure))
        val middle =
            PersonalRange.median(recent.map { it.value })?.takeIf {
                recent.size >= PersonalRange.MINIMUM_RECENT
            }
        val weekly = period.weeks > 4
        // As in coaching: after a change of device there is nothing fair to compare with yet.
        val newest = own.maxWith(compareBy({ it.start }, { it.id })).source
        return Summary(
            measure,
            window,
            source,
            own.filter { window.contains(it.date) && it.source != source }
                .map { it.source }
                .distinct()
                .size,
            days.last(),
            typical(measure, inside),
            typical(measure, complete.filter { before.contains(it.date) }),
            inside.size,
            points(measure, inside, window, weekly),
            weekly,
            range,
            if (range == null || middle == null || newest != source) PersonalRange.Standing.UNKNOWN
            else range.standing(middle),
            middle,
            newest != source,
            own.maxOf { it.importedAt },
        )
    }

    /** One value a day: the longest sleep, the middle variability reading, otherwise the latest. */
    fun days(readings: List<HealthReading>): List<Day> =
        readings
            .groupBy { it.date.toEpochDay() }
            .entries
            .sortedBy { it.key }
            .map { (_, rows) ->
                val ordered = rows.sortedWith(compareBy({ it.end }, { it.id }))
                val chosen =
                    if (rows.first().measure == HealthMeasure.SLEEP_MINUTES)
                        ordered.maxBy { it.value }
                    else ordered.last()
                val value =
                    if (chosen.measure.variability)
                        requireNotNull(PersonalRange.median(rows.map { it.value }))
                    else chosen.value
                Day(chosen.date, value, chosen)
            }

    private fun typical(measure: HealthMeasure, days: List<Day>): Double? =
        when {
            days.isEmpty() -> null
            averaged(measure) -> days.sumOf { it.value } / days.size
            else -> PersonalRange.median(days.map { it.value })
        }

    private fun points(
        measure: HealthMeasure,
        days: List<Day>,
        window: Window,
        weekly: Boolean,
    ): List<Point> {
        val step = if (weekly) 7L else 1L
        val byBucket = days.groupBy { (it.date.toEpochDay() - window.start.toEpochDay()) / step }
        return (0..(window.days() - 1) / step).map { index ->
            val own = byBucket[index].orEmpty()
            Point(window.start.plusDays(index * step), typical(measure, own), own.size)
        }
    }

    fun sleep(
        readings: List<HealthReading>,
        source: String,
        window: Window,
        zone: LocalZone,
    ): Sleep {
        val nights =
            days(
                    readings.filter {
                        it.measure == HealthMeasure.SLEEP_MINUTES &&
                            it.source == source &&
                            window.contains(it.date)
                    }
                )
                .map { it.reading }
        fun minute(at: Instant, night: HealthReading): Int {
            val offset = night.offsetSeconds ?: zone.offsetAt(at).getTotalSeconds()
            return ((at.getEpochSecond() + offset).mod(86_400L) / 60).toInt()
        }
        val starts = nights.map { minute(it.start, it) }
        val ends = nights.map { minute(it.end, it) }
        val middles =
            nights.map {
                minute(
                    Instants.ofEpochSecond(
                        (it.start.getEpochSecond() + it.end.getEpochSecond()) / 2
                    ),
                    it,
                )
            }
        val usual = clockMiddle(middles)
        val enough = nights.size >= PersonalRange.MINIMUM_RECENT
        val staged = nights.mapNotNull { it.stages }.filter { it.detailed }
        fun mean(part: (SleepStages) -> Double) = staged.sumOf(part) / staged.size
        return Sleep(
            nights.size,
            if (!enough || usual == null) null
            else middles.sumOf { abs(clockDistance(it, usual)).toDouble() } / middles.size,
            if (enough) clockMiddle(starts) else null,
            if (enough) clockMiddle(ends) else null,
            if (staged.isEmpty()) null
            else
                SleepStages(
                    mean { it.awake },
                    mean { it.light },
                    mean { it.deep },
                    mean { it.rem },
                    mean { it.asleep },
                ),
            staged.size,
        )
    }

    /** The recorded time nearest to all others round the clock, so 23:50 and 00:10 are close. */
    private fun clockMiddle(minutes: List<Int>): Int? =
        minutes.sorted().minByOrNull { candidate ->
            minutes.sumOf { abs(clockDistance(it, candidate)) }
        }

    private fun clockDistance(a: Int, b: Int): Int = (a - b + 720).mod(1440) - 720
}
