package org.racedaydreams.coach

import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.RecordedWeek
import org.racedaydreams.domain.activity.RecordedWeekAggregation
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

enum class RunningTrendMetric(val label: String, val heading: String, val hue: ChartHue) {
    DISTANCE("Distance", "Weekly recorded distance", ChartHue.BLUE),
    PACE("Pace", "Weekly elapsed average pace", ChartHue.VIOLET),
    TIME("Training time", "Weekly recorded running time", ChartHue.TEAL),
    HEART_RATE("Heart rate", "Recorded average heart rate per run", ChartHue.CORAL),
}

/**
 * Derived presentation only; this never replaces an activity's historical totals. For heart rate,
 * [value] is unused and [heartRates] lists each counted run's own recorded average (beats per
 * minute), unchanged: no weekly heart-rate figure is computed.
 */
data class RunningTrendPoint(
    val week: RecordedWeek,
    val value: Double?,
    val measuredRuns: Int,
    val heartRates: List<Double> = emptyList(),
)

fun sharedRunningTrendPoints(
    weeks: List<RecordedWeek>,
    activities: List<ActivityRecord>,
    metric: RunningTrendMetric,
    today: LocalDate,
    dateAt: (Instant) -> LocalDate,
): List<RunningTrendPoint> =
    PhysicalRunSessions.counted(activities).let { counted ->
        // Each run's display date is computed once and grouped by week, rather than scanning the
        // whole history for every week shown (52 times for a year). Order within a week is kept.
        val byWeek = RecordedWeekAggregation.byWeek(counted) { ActivityDates.localDate(it, dateAt) }
        weeks.map { week ->
            val weekStart =
                requireNotNull(week.weekStart()) {
                    "Generated week must retain its calendar identity."
                }
            val monday = RecordedWeekAggregation.mondayEpochDay(weekStart.toEpochDay())
            // Generated weeks start on Monday; any other start also spans the next ISO week.
            val candidates =
                byWeek[monday].orEmpty() +
                    if (monday == weekStart.toEpochDay()) emptyList()
                    else byWeek[monday + 7].orEmpty()
            val runs =
                candidates
                    .filter { (_, date) ->
                        date.toEpochDay() >= weekStart.toEpochDay() &&
                            date.toEpochDay() < weekStart.toEpochDay() + 7 &&
                            date.toEpochDay() <= today.toEpochDay()
                    }
                    .map { it.first }
            when (metric) {
                RunningTrendMetric.DISTANCE ->
                    RunningTrendPoint(
                        week,
                        week.distanceMetres(),
                        week.activityCount() - week.missingDistanceCount(),
                    )
                RunningTrendMetric.TIME ->
                    RunningTrendPoint(
                        week,
                        runs.takeIf { it.isNotEmpty() }?.sumOf { elapsedSeconds(it) },
                        runs.size,
                    )
                RunningTrendMetric.HEART_RATE -> {
                    val rates = runs.mapNotNull { it.averageHeartRate() }
                    RunningTrendPoint(week, null, rates.size, rates)
                }
                RunningTrendMetric.PACE -> {
                    val measured = runs.filter { (it.distanceMetres() ?: 0.0) > 0.0 }
                    val metres = measured.sumOf { it.distanceMetres()!! }
                    RunningTrendPoint(
                        week,
                        if (metres > 0) measured.sumOf { elapsedSeconds(it) } / (metres / 1000.0)
                        else null,
                        measured.size,
                    )
                }
            }
        }
    }

private fun elapsedSeconds(activity: ActivityRecord): Double {
    val elapsed = activity.elapsedTime()
    return elapsed.getSeconds() + (elapsed.getNano() / 1_000_000) / 1_000.0
}

/** For a week's Monday, the physical runs counted that week with their display dates. */
fun sharedWeekRuns(
    activities: List<ActivityRecord>,
    dateAt: (Instant) -> LocalDate,
): (LocalDate) -> List<Pair<LocalDate, PhysicalRunSessions.Session>> {
    val dated =
        PhysicalRunSessions.sessions(activities).map {
            ActivityDates.localDate(it.counted, dateAt) to it
        }
    return { weekStart ->
        dated.filter {
            it.first.toEpochDay() >= weekStart.toEpochDay() &&
                it.first.toEpochDay() < weekStart.toEpochDay() + 7
        }
    }
}
