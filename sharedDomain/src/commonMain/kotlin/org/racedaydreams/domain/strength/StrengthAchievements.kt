package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/**
 * New personal bests, counted one way everywhere (0.25 Part 8F).
 *
 * Today, the Strength dashboard, Progress and per-exercise analytics all read new bests through
 * this object so their counts cannot disagree.
 * - Only a **headline** record ([StrengthRecords.headline]: heaviest load, bodyweight repetitions,
 *   duration, distance) is a new PB. Estimates and repetition-specific records are detail.
 * - Only an **improvement** counts: the first point of a history is a starting record, not a PB.
 * - Successive better sets of one history in one workout are one new PB, reported with the best
 *   value of that workout.
 * - Histories never compete ([StrengthRecords.Key]), so a per-dumbbell best and a barbell best are
 *   separate achievements.
 */
object StrengthAchievements {
    data class Achievement(
        val point: StrengthRecords.Point,
        /** The best value of the same history before this workout. */
        val previous: Double,
    ) {
        fun exerciseId(): String = point.key()!!.exerciseId()!!

        fun exerciseName(): String = point.exercise()?.name() ?: exerciseId()

        fun kind(): StrengthRecords.Kind = point.key()!!.kind()!!

        fun date(): LocalDate? = point.date()

        fun workoutId(): String? = point.workoutId()

        fun qualifiers(): List<String> = StrengthRecords.qualifiers(point.key()!!)
    }

    /**
     * Every headline improvement, oldest first. [points] come from [StrengthRecords.progression]
     * (workout order). A workout's best point in a history is a new PB only when it beats the best
     * of an **earlier** workout in that history; better sets within a first workout are a starting
     * record.
     */
    @JvmStatic
    fun all(points: List<StrengthRecords.Point>): List<Achievement> {
        val best = mutableMapOf<StrengthRecords.Key, Double>()
        val out = mutableListOf<Achievement>()
        var index = 0
        while (index < points.size) {
            val workout = points[index].workoutId()
            var end = index
            while (end < points.size && points[end].workoutId() == workout) end++
            // The best point of each history in this workout, in first-seen order.
            val top = linkedMapOf<StrengthRecords.Key, StrengthRecords.Point>()
            for (i in index until end) {
                val point = points[i]
                val key = point.key() ?: continue
                if (!StrengthRecords.headline(key.kind())) continue
                val current = top[key]
                if (current == null || point.value() > current.value()) top[key] = point
            }
            for ((key, point) in top) {
                val earlier = best[key]
                if (earlier != null && point.value() > earlier) out += Achievement(point, earlier)
                if (earlier == null || point.value() > earlier) best[key] = point.value()
            }
            index = end
        }
        return out
    }

    /** Headline improvements dated [start]..[end] inclusive. */
    @JvmStatic
    fun between(
        points: List<StrengthRecords.Point>,
        start: LocalDate,
        end: LocalDate,
    ): List<Achievement> =
        all(points).filter {
            val date = it.date() ?: return@filter false
            date.toEpochDay() >= start.toEpochDay() && date.toEpochDay() <= end.toEpochDay()
        }

    /** Headline improvements performed after [from] and no later than [to]. */
    @JvmStatic
    fun performedBetween(
        points: List<StrengthRecords.Point>,
        from: Instant,
        to: Instant,
    ): List<Achievement> =
        all(points).filter {
            val at = it.point.at() ?: return@filter false
            !at.isBefore(from) && !at.isAfter(to)
        }

    /**
     * The number of exercises with a new personal best in each workout, keyed by workout id: the
     * workout-history badge (0.25 Part 8G, F25-31). Each workout is judged only against the
     * workouts recorded before it, so adding, editing or deleting a later workout never changes an
     * earlier badge, and an older workout is never compared with today's best. Manually entered
     * records do not create or suppress a badge, exactly as on the dashboards.
     */
    @JvmStatic
    fun byWorkout(sessions: List<StrengthSession>): Map<String, Int> {
        if (sessions.isEmpty()) return emptyMap()
        val asOf = sessions.map { it.startedAt() }.reduce { a, b -> if (b.isAfter(a)) b else a }
        return all(StrengthRecords.progression(sessions, asOf))
            .groupBy { it.workoutId() ?: "" }
            .mapValues { (_, list) -> exercises(list) }
    }

    /** Distinct exercises among [achievements], the unit Today shows. */
    @JvmStatic
    fun exercises(achievements: List<Achievement>): Int =
        achievements.map { it.exerciseId() }.distinct().size
}
