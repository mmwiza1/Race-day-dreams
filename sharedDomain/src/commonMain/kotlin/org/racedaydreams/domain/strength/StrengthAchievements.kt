package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.ZoneOffset

/**
 * New personal bests, counted one way everywhere (0.25 Part 8F).
 *
 * Today, the Strength dashboard, Progress and per-exercise analytics all read new bests through
 * this object so their counts cannot disagree.
 * - Only a **headline** record ([StrengthRecords.headline]: heaviest load, bodyweight repetitions,
 *   duration, distance, and since 0.34 efforts over one exact distance or time) is a new PB.
 *   Estimates and repetition-specific records are detail.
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
    fun all(points: List<StrengthRecords.Point>): List<Achievement> =
        improvements(points) { StrengthRecords.headline(it) }

    /**
     * More repetitions at a load already lifted in an earlier workout (0.31.1). Real progress, but
     * a detail record: never counted as a new PB.
     */
    @JvmStatic
    fun repetitionGains(
        points: List<StrengthRecords.Point>,
        start: LocalDate,
        end: LocalDate,
    ): List<Achievement> =
        improvements(points) { it == StrengthRecords.Kind.REPETITIONS_AT_LOAD }
            .filter { dated(it, start, end) }

    private fun improvements(
        points: List<StrengthRecords.Point>,
        counts: (StrengthRecords.Kind?) -> Boolean,
    ): List<Achievement> {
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
                if (!counts(key.kind())) continue
                val current = top[key]
                if (current == null || better(key, point.value(), current.value())) top[key] = point
            }
            for ((key, point) in top) {
                val earlier = best[key]
                if (earlier != null && better(key, point.value(), earlier))
                    out += Achievement(point, earlier)
                if (earlier == null || better(key, point.value(), earlier))
                    best[key] = point.value()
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
    ): List<Achievement> = all(points).filter { dated(it, start, end) }

    private fun better(key: StrengthRecords.Key, value: Double, than: Double): Boolean =
        StrengthRecords.better(key.kind(), value, than)

    private fun dated(achievement: Achievement, start: LocalDate, end: LocalDate): Boolean {
        val date = achievement.date() ?: return false
        return date.toEpochDay() >= start.toEpochDay() && date.toEpochDay() <= end.toEpochDay()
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
    fun byWorkout(sessions: List<StrengthSession>): Map<String, Int> =
        achievementsByWorkout(sessions).mapValues { (_, list) -> exercises(list) }

    /** Every new PB by the workout it was set in, for badges on past workouts (0.31.1). */
    @JvmStatic
    fun achievementsByWorkout(sessions: List<StrengthSession>): Map<String, List<Achievement>> {
        if (sessions.isEmpty()) return emptyMap()
        val asOf = sessions.map { it.startedAt() }.reduce { a, b -> if (b.isAfter(a)) b else a }
        return all(StrengthRecords.progression(sessions, asOf)).groupBy { it.workoutId() ?: "" }
    }

    /**
     * What a workout's sets achieved, for the workout itself (0.31.1): one entry per history, on
     * the set holding that workout's best value. [previous] is the best of earlier workouts, or
     * null when this is the first result of its history: a first benchmark, not a PB.
     */
    data class Recognition(val point: StrengthRecords.Point, val previous: Double?) {
        fun improvement(): Boolean = previous != null

        fun setId(): String = point.actual()!!.id()

        fun exerciseId(): String = point.key()!!.exerciseId()!!
    }

    /**
     * The best headline value of every history in workouts before [workoutId], which started at
     * [startedAt]. Kept for the length of a workout so each saved set is judged without reading the
     * history again.
     */
    @JvmStatic
    fun earlierBests(
        sessions: List<StrengthSession>,
        workoutId: String,
        startedAt: Instant,
    ): Map<StrengthRecords.Key, Double> {
        val earlier = sessions.filter { it.id() != workoutId && it.startedAt().isBefore(startedAt) }
        val best = mutableMapOf<StrengthRecords.Key, Double>()
        for (point in StrengthRecords.progression(earlier, startedAt)) {
            val key = point.key() ?: continue
            if (!StrengthRecords.headline(key.kind())) continue
            val current = best[key]
            if (current == null || better(key, point.value(), current)) best[key] = point.value()
        }
        return best
    }

    /**
     * New PBs and first benchmarks among [blocks], judged by the same engine, keys and rule as
     * [all]. A better set later in the workout replaces the earlier one, so nothing is announced
     * twice, and correcting or removing a set recalculates it.
     */
    @JvmStatic
    fun recognise(
        earlierBests: Map<StrengthRecords.Key, Double>,
        blocks: List<StrengthSession.ExerciseSets>,
        workoutId: String,
        startedAt: Instant,
        offset: ZoneOffset,
    ): List<Recognition> {
        if (blocks.isEmpty()) return emptyList()
        val session =
            StrengthSession(
                workoutId,
                startedAt,
                offset,
                StrengthSession.UNRECORDED_DURATION,
                null,
                null,
                blocks,
            )
        val top = linkedMapOf<StrengthRecords.Key, StrengthRecords.Point>()
        for (point in StrengthRecords.progression(listOf(session), startedAt)) {
            val key = point.key() ?: continue
            if (StrengthRecords.headline(key.kind())) top[key] = point
        }
        return top.mapNotNull { (key, point) ->
            val previous = earlierBests[key]
            if (previous != null && !better(key, point.value(), previous)) null
            else Recognition(point, previous)
        }
    }

    /** [recognise] for a workout already saved among [sessions]. */
    @JvmStatic
    fun recognise(sessions: List<StrengthSession>, workout: StrengthSession): List<Recognition> =
        recognise(
            earlierBests(sessions, workout.id(), workout.startedAt()),
            workout.exercises(),
            workout.id(),
            workout.startedAt(),
            workout.offset(),
        )

    /** Distinct exercises among [achievements], the unit Today shows. */
    @JvmStatic
    fun exercises(achievements: List<Achievement>): Int =
        achievements.map { it.exerciseId() }.distinct().size
}
