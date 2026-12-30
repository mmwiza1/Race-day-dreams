package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.CheckIn
import org.racedaydreams.domain.wellbeing.Feeling

/**
 * 0.42: how the runs of the last four weeks compare with the runs the plan asked for. A runner who
 * misses one now and then still runs the others at their usual length, so the next plan starts from
 * that length and not from the smaller total; otherwise every new plan shrinks and is missed again.
 *
 * This covers occasional misses only. More missed runs, an empty week, pain, illness or strong
 * tiredness leave the plan to start from what was really run. A changed number of running days is
 * the runner's own choice and is handled by their days.
 */
data class RunFollowThrough(
    val asked: Int,
    val done: Int,
    val usualRunKm: Double,
    val bestWeekKm: Double,
) {

    /**
     * The week to plan from instead of the recorded [averageKm], or null when nothing was missed:
     * what the average would be without the misses, and never more than [days] runs of the usual
     * length. So missing runs never leads to more than doing them all.
     */
    internal fun weeklyKm(averageKm: Double, days: Int): Double? =
        if (done >= asked) null
        else minOf(averageKm * asked / done, usualRunKm * days, bestWeekKm * MOST_ABOVE)

    companion object {
        const val DAYS = 28L
        /** At least three in four; three of four runs every week is the most that counts. */
        internal const val SHARE = .7
        private const val ASKED = 8
        /** One more run of the same length in a three-run week, and no more than that. */
        private const val MOST_ABOVE = 1.34

        internal fun occasional(asked: Int, done: Int): Boolean =
            asked >= ASKED && done >= asked * SHARE

        /** Null when too little was asked, too much was missed, or the runner did not feel well. */
        fun of(
            planned: List<PlannedWorkout>,
            activities: List<ActivityRecord>,
            checkIns: List<CheckIn>,
            today: LocalDate,
        ): RunFollowThrough? {
            val from = today.toEpochDay() - DAYS
            fun week(date: LocalDate) =
                (date.toEpochDay() - from).takeIf { it in 0 until DAYS }?.let { (it / 7).toInt() }
            if (
                checkIns.any {
                    week(it.date) != null &&
                        (it.feeling == Feeling.PAIN ||
                            it.feeling == Feeling.UNWELL ||
                            it.feeling == Feeling.SIGNIFICANT)
                }
            )
                return null
            val asked = IntArray(4)
            planned
                .filter { it.category() != WorkoutCategory.RACE }
                .distinctBy { it.id() }
                .forEach { w -> week(w.date())?.let { asked[it]++ } }
            val runs = List(4) { mutableListOf<Double>() }
            for (run in PhysicalRunSessions.counted(activities)) {
                val week = week(ActivityDates.localDate(run)) ?: continue
                // An unknown distance would make the usual run look shorter than it is.
                if (!RecordingEvidence.countsDistance(run)) return null
                runs[week] += (run.distanceMetres() ?: return null) / 1000
            }
            val done = (0 until 4).sumOf { minOf(asked[it], runs[it].size) }
            if (!occasional(asked.sum(), done)) return null
            // Never an empty week, and never more than one missed in a week.
            if ((0 until 4).any { runs[it].isEmpty() || runs[it].size < asked[it] - 1 }) return null
            // The middle weeks, so one lighter week in four does not lower it.
            val lengths = runs.map { it.average() }.sorted()
            return RunFollowThrough(
                asked.sum(),
                done,
                (lengths[1] + lengths[2]) / 2,
                runs.maxOf { it.sum() },
            )
        }
    }
}
