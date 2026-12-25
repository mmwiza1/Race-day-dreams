package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningAnalytics
import org.racedaydreams.domain.strength.StrengthMeasurementPolicy
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.WorkoutBlock
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.34: conditioning in Progress. It is offered only to people who have done some, and shows time
 * and results, never tonnage or energy use.
 */
@Composable
internal fun ConditioningProgress(
    sessions: List<StrengthSession>,
    today: LocalDate,
    period: Period,
    format: StrengthFormat,
    openExercise: ((String) -> Unit)?,
    openWorkout: ((String) -> Unit)?,
) {
    val report by
        produceState<ConditioningAnalytics.Report?>(null, sessions, today, period) {
            value =
                withContext(Dispatchers.Default) {
                    ConditioningAnalytics.report(sessions, today, period)
                }
        }
    val found = report
    if (found == null) {
        AnalyticsLoading("Preparing your conditioning…")
        return
    }
    fun minutes(seconds: Double) = format.minutes(kotlin.math.round(seconds / 60).toLong())
    PeriodHeadline(
        "Conditioning time · ${period.label}",
        minutes(found.seconds),
        listOfNotNull(
                plural(found.sessions.size, "workout"),
                if (found.untimed > 0) "${plural(found.untimed, "workout")} without a time"
                else null,
                if (found.comparable) null else "no earlier ${period.earlierLabel} to compare",
            )
            .joinToString(" · "),
        if (found.comparable) percentComparison(found.seconds, found.previousSeconds, period)
        else null,
        periodRange(found.window, null, format.shortDate),
        "progress-conditioning-headline",
    )
    KpiGrid(
        listOf(
            Kpi(
                "Workouts",
                found.sessions.size.toString(),
                "With conditioning · ${period.label}",
                comparison =
                    if (found.comparable)
                        countComparison(found.sessions.size, found.previous.size, period)
                    else null,
            ),
            Kpi("Rounds", found.rounds.toString(), "Whole rounds recorded"),
            Kpi("Efforts", found.efforts.toString(), "Not counted as strength sets"),
            Kpi(
                "Active weeks",
                "${found.activeWeeks} of ${period.weeks}",
                "Weeks with conditioning",
            ),
        )
    )
    if (period.weeks > 1)
        ExpressiveSection(
            "Conditioning by week",
            Glyph.TREND,
            ChartHue.PLUM,
            caption = "${period.label} · this week in progress",
        ) {
            val bars =
                found.weeks.map {
                    BarDatum(
                        "Week of ${format.friendlyDate(it.start)}",
                        format.shortDate(it.start),
                        it.seconds / 60,
                        minutes(it.seconds),
                        plural(it.sessions, "workout"),
                    )
                }
            SelectableBars(
                bars,
                "Conditioning minutes for each of ${plural(found.weeks.size, "week")}. " +
                    "Latest ${bars.last().valueText}.",
                ChartHue.PLUM,
                "conditioning-weeks",
                { minutes(it * 60) },
            )
        }
    ExpressiveSection(
        "Repeated blocks",
        Glyph.TROPHY,
        ChartHue.PLUM,
        caption = "Only the same exercises, targets, loads and times are compared",
    ) {
        if (found.benchmarks.isEmpty())
            Text(
                "Repeat a timed block, an AMRAP or a block for time to see how it compares.",
                style = MaterialTheme.typography.bodyMedium,
            )
        for (item in found.benchmarks.take(8)) BenchmarkRow(item, format, openWorkout)
    }
    AchievementsCard(
        "Conditioning achievements",
        found.achievements,
        format,
        openExercise,
        limit = 5,
        seeAll = null,
        empty =
            "No new bests in this period. Record a distance and a time together to compare efforts of the same length.",
    )
    ExpressiveSection("Exercises", Glyph.LIST, ChartHue.PLUM, caption = period.label) {
        if (found.stations.isEmpty())
            Text(
                "No conditioning efforts in this period.",
                style = MaterialTheme.typography.bodyMedium,
            )
        for (station in found.stations.take(10)) DashboardRow(
            station.name,
            "${plural(station.workouts, "workout")} · last ${format.friendlyDate(station.lastDate)}",
            plural(station.efforts, "effort"),
            listOfNotNull(
                    station.seconds?.let { StrengthMeasurementPolicy.duration(it.toLong()) },
                    station.metres?.let { "${format.decimal(it)} m" },
                    station.machineCalories?.let { "$it machine calories" },
                )
                .takeIf { it.isNotEmpty() }
                ?.joinToString(" · "),
            openExercise?.let { open -> { open(station.exerciseId) } },
        )
    }
    WhyDetails(
        "A workout with strength and conditioning is one workout, shown in both places. " +
            "Rest you did not record is not counted as work. Machine calories are what the machine showed, not the energy you used.",
        "About these figures",
    )
}

@Composable
private fun BenchmarkRow(
    item: ConditioningAnalytics.Benchmark,
    format: StrengthFormat,
    openWorkout: ((String) -> Unit)?,
) {
    val latest = item.attempts.last()
    val best = item.best
    DashboardRow(
        item.title,
        "${item.block.kind.label} · ${WorkoutBlockText.summary(item.block)}\n" +
            item.stations.joinToString() +
            "\n${plural(item.attempts.size, "result")} · last ${format.friendlyDate(latest.date)}: " +
            WorkoutBlockText.result(latest.record),
        best?.let { "Best ${benchmarkValue(item, it)}" } ?: "",
        when {
            latest.improvement -> "New best"
            best == null -> "No complete result yet"
            item.attempts.count { it.value != null } == 1 -> "First benchmark"
            else -> null
        },
        openWorkout?.let { open -> { open(latest.workoutId) } },
    )
}

private fun benchmarkValue(
    item: ConditioningAnalytics.Benchmark,
    attempt: ConditioningAnalytics.Attempt,
): String =
    if (item.block.kind == WorkoutBlock.Kind.FOR_TIME)
        WorkoutBlockText.clock((attempt.value!! * 1000).toLong())
    else
        WorkoutBlockText.rounds(attempt.record.rounds ?: 0) +
            (attempt.record.partialRepetitions?.let { " + $it reps" } ?: "")
