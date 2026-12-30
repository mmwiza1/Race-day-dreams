package org.racedaydreams.domain.workouts

import kotlin.math.abs
import org.racedaydreams.domain.activity.RunAnalysis
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.42: how much is known about a finished gym workout. */
enum class WorkoutDetail(val label: String) {
    /** It happened, and that is all. */
    NONE("No exercise details yet"),
    SOME("Some exercise details"),
    CONDITIONING("Conditioning results"),
    FULL("Exercises recorded");

    companion object {
        fun of(session: StrengthSession): WorkoutDetail =
            when {
                session.remembered().isNotEmpty() -> SOME
                session.exercises().isEmpty() && session.blocks().isEmpty() -> NONE
                ConditioningAnalytics.strengthOnly(listOf(session)).all {
                    it.exercises().isEmpty()
                } -> CONDITIONING
                else -> FULL
            }
    }
}

/** 0.42: what one gym workout can show, from the same calculations as Progress. */
object WorkoutAnalysis {
    /** Heart rate against seconds since the start; a silence in the readings stays a gap. */
    fun heartRate(heart: List<HeartSample>): RunAnalysis.Curve? {
        if (heart.size < 2) return null
        val apart = heart.zipWithNext { a, b -> b.secondsIn - a.secondsIn }
        val gap = maxOf(SHORTEST_GAP, apart.sorted()[apart.size / 2] * 3)
        val stretches = mutableListOf(mutableListOf<RunAnalysis.Place>())
        heart.forEachIndexed { index, sample ->
            if (index > 0 && apart[index - 1] > gap) stretches += mutableListOf<RunAnalysis.Place>()
            stretches.last() +=
                RunAnalysis.Place(sample.secondsIn.toDouble(), sample.beats.toDouble())
        }
        val drawn = stretches.filter { it.size >= 2 }
        return if (drawn.isEmpty()) null else RunAnalysis.Curve(drawn)
    }

    data class TimedPart(val part: SourcePart, val averageHeartRate: Double?)

    /**
     * Parts the watch itself timed. Exercises typed in afterwards have no times, so they never get
     * a heart rate.
     */
    fun parts(measures: WorkoutMeasures): List<TimedPart> =
        measures.parts.map { part ->
            val own = measures.heart.filter { it.secondsIn in part.fromSeconds..part.toSeconds }
            TimedPart(part, own.takeIf { it.size >= 3 }?.map { it.beats }?.average())
        }

    data class MuscleShare(val group: DashboardAnalytics.MuscleGroup, val sets: Double)

    /** Working sets by main muscle group, exactly as Progress counts them for a week. */
    fun muscles(session: StrengthSession): List<MuscleShare> {
        val day = CalendarDates.atOffset(session.startedAt(), session.offset())
        val after = Instants.ofEpochSecond(session.startedAt().getEpochSecond() + 7 * 86_400L)
        val shares = mutableMapOf<DashboardAnalytics.MuscleGroup, Double>()
        for (week in StrengthVolume.weekly(listOf(session), day, 1, after)) for ((area, share) in
            week.primarySetShares()) {
            val group = DashboardAnalytics.muscleGroup(area)
            shares[group] = (shares[group] ?: 0.0) + (share ?: 0.0)
        }
        return shares
            .filterValues { it > 0 }
            .map { MuscleShare(it.key, it.value) }
            .sortedWith(compareByDescending<MuscleShare> { it.sets }.thenBy { it.group.ordinal })
    }

    private const val SHORTEST_GAP = 120
}

/** 0.42: planned sessions an imported workout could have been. The athlete always decides. */
object ImportedPlanMatch {
    const val MOST_DAYS_APART = 3L

    data class Suggestion(
        val workout: StrengthProgramme.Workout,
        val daysApart: Long,
        val sameKind: Boolean,
    )

    fun suggestions(
        item: ImportedWorkout,
        programme: StrengthProgramme,
        done: Set<String>,
    ): List<Suggestion> {
        val day = CalendarDates.atOffset(item.start, Offsets.ofTotalSeconds(item.offsetSeconds))
        val minutes = item.seconds / 60
        return programme
            .workouts()
            .filter { it.id() !in done }
            .map { workout ->
                val conditioned =
                    workout.definition().structure()?.blocks.orEmpty().any {
                        it.kind != WorkoutBlock.Kind.SETS
                    }
                Suggestion(
                    workout,
                    abs(workout.date().toEpochDay() - day.toEpochDay()),
                    item.chosenKind.conditioning == conditioned,
                )
            }
            .filter { it.daysApart <= MOST_DAYS_APART }
            .sortedWith(
                compareBy<Suggestion> { it.daysApart }
                    .thenByDescending { it.sameKind }
                    .thenBy { abs(it.workout.expectedMinutes() - minutes) }
                    .thenBy { it.workout.date().toEpochDay() }
            )
    }
}
