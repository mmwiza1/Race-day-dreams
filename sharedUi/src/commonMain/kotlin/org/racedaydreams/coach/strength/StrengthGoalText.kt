package org.racedaydreams.coach.strength

import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.StrengthFormat
import org.racedaydreams.coach.plural
import org.racedaydreams.coach.season
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.33: goals in the athlete's words and units. Nothing here decides or calculates a result. */
internal class StrengthGoalText(
    private val state: CoachUiState,
    private val format: StrengthFormat,
) {
    fun exercise(id: String): StrengthExercise? =
        state.exercises.firstOrNull { it.id() == id }
            ?: ExerciseCatalog.definition(id)?.exercise()
            ?: state.strengthSessions.firstNotNullOfOrNull { session ->
                session.exercises().firstOrNull { it.exercise().id() == id }?.exercise()
            }

    fun name(id: String) = exercise(id)?.name() ?: "Removed exercise"

    fun title(goal: StrengthGoal): String =
        when (val target = goal.target) {
            is StrengthGoalTarget.Performance -> name(target.exerciseId)
            is StrengthGoalTarget.Muscles ->
                if (target.areas.isEmpty()) goal.kind.label
                else "Build " + target.areas.sorted().joinToString(", ") { it.label().lowercase() }
            else -> goal.kind.label
        }

    /** "100 kg for 10 repetitions": the load and the count are one target, never two scores. */
    fun target(target: StrengthGoalTarget): String =
        when (target) {
            is StrengthGoalTarget.Performance -> {
                val count =
                    target.repetitions?.let { plural(it, "repetition") + each(target.exerciseId) }
                        ?: StrengthMeasurementPolicy.duration(target.seconds!!)
                val setup =
                    target.configuration?.let { id ->
                        ExerciseConfigurations.find(target.exerciseId, id)?.let { " · ${it.label}" }
                    }
                (target.kilograms?.let { load(it, target.loadBasis) + " for " } ?: "") +
                    count +
                    setup.orEmpty()
            }
            is StrengthGoalTarget.Consistency ->
                "${plural(target.sessionsPerWeek, "session")} a week for ${plural(target.weeks, "week")}"
            is StrengthGoalTarget.Muscles ->
                if (target.areas.isEmpty()) "All muscles" else "More attention for these muscles"
            StrengthGoalTarget.None -> "No number to reach"
        }

    fun set(set: StrengthSession.SetEntry, target: StrengthGoalTarget.Performance): String =
        values(
            set.kilograms().takeIf { it > 0 },
            set.reps().takeIf { it > 0 },
            set.durationSeconds(),
            target,
        )

    fun result(result: StrengthGoalResult, target: StrengthGoalTarget): String? =
        (target as? StrengthGoalTarget.Performance)?.let {
            values(result.kilograms, result.repetitions, result.seconds, it)
        }

    private fun values(
        kilograms: Double?,
        reps: Int?,
        seconds: Long?,
        target: StrengthGoalTarget.Performance,
    ): String =
        listOfNotNull(
                kilograms?.let { load(it, target.loadBasis) },
                reps?.let { plural(it, "repetition") + each(target.exerciseId) }
                    ?: seconds?.let(StrengthMeasurementPolicy::duration),
            )
            .joinToString(" for ")

    private fun load(kilograms: Double, basis: ExerciseConventions.Load) =
        format.mass(kilograms) +
            if (basis == ExerciseConventions.Load.EACH_IMPLEMENT) " each" else ""

    private fun each(id: String) =
        when (ExerciseConventions.count(id)) {
            ExerciseConventions.Count.EACH_SIDE -> " each side"
            ExerciseConventions.Count.EACH_DIRECTION -> " each direction"
            else -> ""
        }

    fun change(change: StrengthGoal.Change): String {
        val before =
            when (change.kind) {
                StrengthGoal.ChangeKind.TARGET ->
                    change.target?.let { target ->
                        val exercise = (target as? StrengthGoalTarget.Performance)?.exerciseId
                        "Before: " +
                            listOfNotNull(exercise?.let(::name), target(target)).joinToString(", ")
                    }
                StrengthGoal.ChangeKind.DATE ->
                    "Before: " + (change.targetDate?.let(format.friendlyDate) ?: "no date")
                StrengthGoal.ChangeKind.PRIORITY ->
                    change.priority?.let { "Before: ${it.label.lowercase()}" }
                else -> null
            }
        return listOfNotNull(change.kind.label, before).joinToString(". ")
    }
}

/** True when the programme gives effort as repetitions in reserve, so forms ask for the same. */
internal fun CoachUiState.plansEffortAsRir(): Boolean =
    gymProgramme?.workouts()?.any { workout ->
        workout.definition().slots().any {
            it.target()?.effort()?.scale() == GymWorkoutDefinition.EffortScale.RIR
        }
    } == true

/** Strength days a week: the programme's, or what was really trained in the last four weeks. */
internal fun CoachUiState.strengthDaysPerWeek(today: LocalDate): Int =
    gymProgramme?.settings()?.frequency()
        ?: strengthSessions
            .map { CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay() }
            .distinct()
            .count { today.toEpochDay() - it in 0..27 }
            .let { ((it + 2) / 4).coerceIn(1, 6) }

internal fun CoachUiState.goalAssessment(
    entry: StrengthGoalKind,
    target: StrengthGoalTarget,
    date: LocalDate?,
    sessionsPerWeek: Int?,
    exercise: StrengthExercise?,
    today: LocalDate,
    now: Instant,
): StrengthGoalFeasibility.Assessment {
    val lower =
        (target as? StrengthGoalTarget.Performance)?.let {
            StrengthGoalPolicy.lowerBody(it.exerciseId)
        } == true
    return StrengthGoalFeasibility.assess(
        entry,
        target,
        date,
        exercise,
        strengthSessions,
        StrengthGoalFeasibility.Context(
            today,
            now,
            sessionsPerWeek ?: strengthDaysPerWeek(today),
            gymProgramme?.settings()?.equipment(),
            gymProgramme?.settings()?.experience(),
            if (lower) weeksRacesComeFirst(today, date) else 0,
            goalContext(today, now)
                .checkIn
                ?.takeIf { it.feeling != org.racedaydreams.domain.wellbeing.Feeling.GOOD }
                ?.let { listOf("Your last check-in asks for recovery first.") } ?: emptyList(),
        ),
    )
}

/** Calendar weeks before [date] with a race, its last easier days or its recovery. */
internal fun CoachUiState.weeksRacesComeFirst(today: LocalDate, date: LocalDate?): Int {
    if (date == null) return 0
    val weeks = mutableSetOf<Long>()
    for (race in season.ahead(today)) {
        val before =
            when (race.priority) {
                RacePriority.A -> 14L
                RacePriority.B -> 7L
                RacePriority.C -> 3L
            }
        val after = PostRaceRecovery.window(race.distance)?.easyOnlyDays?.toLong() ?: 0L
        for (day in race.date.toEpochDay() - before..race.date.toEpochDay() + after)
        // Epoch day 4 was a Monday.
        if (day in today.toEpochDay()..date.toEpochDay()) weeks += (day - 4).floorDiv(7L)
    }
    return weeks.size
}

internal fun CoachUiState.goalConflicts(today: LocalDate): List<StrengthGoalConflicts.Conflict> =
    StrengthGoalConflicts.find(
        strengthGoals,
        strengthDaysPerWeek(today),
        today,
        season.ahead(today).map { it.date },
        climbingSessions.count { today.toEpochDay() - it.date().toEpochDay() in 0..27 } / 4,
        primaryFocus == PrimaryFocus.RUNNING,
    )

/**
 * A weight exactly as it can be entered: up to two decimals and no trailing zeros, the same on both
 * platforms. Rounding harder would change a 61.25 kg target when the goal is edited.
 */
internal fun goalNumber(value: Double): String {
    val hundredths = kotlin.math.round(kotlin.math.abs(value) * 100).toLong()
    val decimals = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    return (if (value < 0 && hundredths > 0) "-" else "") +
        "${hundredths / 100}" +
        if (decimals.isEmpty()) "" else ".$decimals"
}
