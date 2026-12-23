package org.racedaydreams.domain.climbing

import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.LocalDate

/**
 * Bouldering statistics from saved sessions only. They are kept separate from weightlifting: no
 * working sets, estimated 1RM, lifting records or muscle-group workload are derived from climbing.
 *
 * Grade statistics use each problem's original grade. Distribution and progression cover the chosen
 * [GradeSystem]; problems graded in the other system or left ungraded are counted separately rather
 * than converted, so no difficulty is inferred. A gym's own grades have their own [GradeReport].
 */
object ClimbingAnalytics {
    data class GradeCount(val grade: ClimbingGrade, val attempted: Int, val sent: Int)

    /**
     * One week of the progression chart. [highestSend] is the hardest send in the chosen grading
     * system only; [sends] counts every send in the week, graded in either system or ungraded. No
     * screen shows [sends] beside the grade line today (audit B-R7); label it as all sends if it is
     * ever shown there.
     */
    data class WeekPoint(val weekStart: LocalDate, val highestSend: ClimbingGrade?, val sends: Int)

    data class Summary(
        val period: Period,
        val window: DashboardAnalytics.Window,
        val system: GradeSystem,
        val sessions: Int,
        val climbingSeconds: Long,
        val problems: Int,
        val attempts: Int,
        val sends: Int,
        val flashes: Int,
        /** Hardest actual send per grading system, in that system's own grades. */
        val highestSend: Map<GradeSystem, ClimbingGrade>,
        /** Grades of the chosen system that were tried in the period, easiest first. */
        val distribution: List<GradeCount>,
        val otherSystemProblems: Int,
        val ungradedProblems: Int,
        /** Problems with a gym's own grade, in any gym scale. */
        val gymProblems: Int,
        /** One point per week of the period; the last week is still in progress. */
        val progression: List<WeekPoint>,
        /** The three most recent sessions overall, newest first. */
        val recent: List<ClimbingSession>,
    ) {
        fun hasAnySession(): Boolean = sessions > 0 || recent.isNotEmpty()
    }

    fun summary(
        sessions: List<ClimbingSession>,
        today: LocalDate,
        period: Period,
        system: GradeSystem,
    ): Summary {
        val window = DashboardAnalytics.window(period, today)
        val unique = sessions.distinctBy { it.id }
        val inPeriod = unique.filter { window.contains(it.date()) }
        val problems = inPeriod.flatMap { it.problems }

        val highest = mutableMapOf<GradeSystem, ClimbingGrade>()
        for (problem in problems) {
            val grade = problem.grade ?: continue
            if (!problem.sent()) continue
            val best = highest[grade.system]
            if (best == null || grade.rank > best.rank) highest[grade.system] = grade
        }

        val counts = mutableMapOf<String, Pair<Int, Int>>()
        var other = 0
        var ungraded = 0
        var gym = 0
        for (problem in problems) {
            val grade = problem.grade
            when {
                problem.gym != null -> gym++
                grade == null -> ungraded++
                grade.system != system -> other++
                else -> {
                    val (tried, sent) = counts[grade.label] ?: (0 to 0)
                    counts[grade.label] = (tried + 1) to (sent + if (problem.sent()) 1 else 0)
                }
            }
        }
        val distribution =
            ClimbingGrade.labels(system).mapNotNull { label ->
                counts[label]?.let { (tried, sent) ->
                    GradeCount(ClimbingGrade(system, label), tried, sent)
                }
            }

        val progression =
            (0 until period.weeks).map { index ->
                val start = window.start.plusWeeks(index.toLong())
                val end = start.plusDays(6)
                val week =
                    inPeriod.filter {
                        val day = it.date().toEpochDay()
                        day >= start.toEpochDay() && day <= end.toEpochDay()
                    }
                val sent =
                    week.flatMap { it.problems }.filter { it.sent() && it.grade?.system == system }
                WeekPoint(
                    start,
                    sent.mapNotNull { it.grade }.maxByOrNull { it.rank },
                    week.sumOf { it.sends() },
                )
            }

        return Summary(
            period = period,
            window = window,
            system = system,
            sessions = inPeriod.size,
            climbingSeconds = inPeriod.sumOf { it.durationSeconds },
            problems = problems.size,
            attempts = problems.sumOf { it.attempts },
            sends = problems.count { it.sent() },
            flashes = problems.count { it.outcome == ClimbOutcome.FLASH },
            highestSend = highest,
            distribution = distribution,
            otherSystemProblems = other,
            ungradedProblems = ungraded,
            gymProblems = gym,
            progression = progression,
            recent =
                unique
                    .sortedWith(
                        compareByDescending<ClimbingSession> { it.startedAt }.thenBy { it.id }
                    )
                    .take(3),
        )
    }

    /** One bar of the grade distribution. */
    data class GradeRow(
        val label: String,
        val colour: GymColour?,
        val attempted: Int,
        val sent: Int,
    )

    /** The hardest send of one week, as a place in [GradeReport.ladder]. */
    data class WeekRank(val weekStart: LocalDate, val rank: Int?)

    /** What the grade charts show: one grading system, or one gym's own scale. */
    data class GradeReport(
        val label: String,
        /** Every grade of the scale, easiest first. */
        val ladder: List<String>,
        val hardest: String?,
        val rows: List<GradeRow>,
        val weeks: List<WeekRank>,
        /** Climbs left out of the charts, in words such as "2 ungraded problems". */
        val leftOut: List<String>,
    )

    /** The charts for the preferred gym scale when there is one, otherwise for [Summary.system]. */
    fun report(
        sessions: List<ClimbingSession>,
        summary: Summary,
        scale: GymScale? = null,
    ): GradeReport {
        val other = GradeSystem.entries.first { it != summary.system }
        val ungraded = counted(summary.ungradedProblems, "ungraded problem")
        if (scale == null)
            return GradeReport(
                summary.system.label,
                ClimbingGrade.labels(summary.system),
                summary.highestSend[summary.system]?.label,
                summary.distribution.map { GradeRow(it.grade.label, null, it.attempted, it.sent) },
                summary.progression.map { WeekRank(it.weekStart, it.highestSend?.rank) },
                listOfNotNull(
                    counted(summary.otherSystemProblems, "problem")?.let {
                        "$it graded in ${other.label}"
                    },
                    counted(summary.gymProblems, "problem")?.let { "$it with a gym grade" },
                    ungraded,
                ),
            )
        val inPeriod = sessions.distinctBy { it.id }.filter { summary.window.contains(it.date()) }
        val graded = inPeriod.flatMap { it.problems }.filter { it.gym?.scaleId == scale.id }
        fun hardest(problems: List<ClimbingProblem>): Int? =
            problems.filter { it.sent() }.mapNotNull { p -> p.gym?.let(scale::rank) }.maxOrNull()
        val byGrade = graded.groupBy { it.gym!!.grade.id }
        val standard = summary.problems - summary.gymProblems - summary.ungradedProblems
        return GradeReport(
            scale.name,
            scale.grades.map { it.name },
            hardest(graded)?.let { scale.grades[it].name },
            // Grades taken out of the scale since have no place in the order, so they come last.
            (scale.grades.map { it to byGrade[it.id].orEmpty() } +
                    byGrade
                        .filterKeys { scale.grade(it) == null }
                        .values
                        .map { it.first().gym!!.grade to it })
                .filter { it.second.isNotEmpty() }
                .map { (grade, problems) ->
                    GradeRow(grade.name, grade.colour, problems.size, problems.count { it.sent() })
                },
            summary.progression.map { week ->
                val start = week.weekStart.toEpochDay()
                WeekRank(
                    week.weekStart,
                    hardest(
                        inPeriod
                            .filter { it.date().toEpochDay() in start..start + 6 }
                            .flatMap { it.problems }
                    ),
                )
            },
            listOfNotNull(
                counted(standard, "problem")?.let { "$it with a V-scale or Fontainebleau grade" },
                counted(summary.gymProblems - graded.size, "problem")?.let {
                    "$it graded at another gym"
                },
                ungraded,
            ),
        )
    }

    private fun counted(count: Int, noun: String): String? =
        if (count == 0) null else "$count $noun${if (count == 1) "" else "s"}"
}
