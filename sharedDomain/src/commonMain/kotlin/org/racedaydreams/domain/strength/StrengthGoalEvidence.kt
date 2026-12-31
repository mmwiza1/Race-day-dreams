package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.*

/**
 * 0.33: which recorded sets may be compared with a goal, and which one completes it. Every set is
 * read through [StrengthSetFacts] with the evidence rule progression uses, so a warm-up, a drop-set
 * stage, a set with a band or machine setting (which may be assistance) or a set whose weight or
 * count meaning is unknown never counts.
 */
object StrengthGoalEvidence {
    data class Comparable(
        val workoutId: String,
        val at: Instant,
        val date: LocalDate,
        val set: StrengthSession.SetEntry,
    ) {
        fun result() =
            StrengthGoalResult(
                at,
                date,
                workoutId,
                set.id(),
                set.kilograms().takeIf { it > 0 },
                set.reps().takeIf { it > 0 },
                set.durationSeconds(),
            )
    }

    /** Comparable working sets of the target's exercise, oldest first. */
    fun comparable(
        target: StrengthGoalTarget.Performance,
        sessions: List<StrengthSession>,
        asOf: Instant,
    ): List<Comparable> =
        sessions
            .distinctBy { it.id() }
            .filter { session ->
                !session.startedAt().isAfter(asOf) &&
                    session.exercises().any { it.exercise().id() == target.exerciseId }
            }
            .sortedWith(compareBy<StrengthSession> { it.startedAt() }.thenBy { it.id() })
            .flatMap { session ->
                StrengthSetFacts.facts(session)
                    .filter { matches(target, it) }
                    .map {
                        Comparable(
                            session.id(),
                            session.startedAt(),
                            CalendarDates.atOffset(session.startedAt(), session.offset()),
                            it.set,
                        )
                    }
            }

    private fun matches(
        target: StrengthGoalTarget.Performance,
        fact: StrengthSetFacts.SetFact,
    ): Boolean {
        val set = fact.set
        if (fact.exercise.id() != target.exerciseId) return false
        if (!fact.working || !fact.recordEligible) return false
        if (!StrengthProgressionAdvisor.evidence(fact.exercise, set)) return false
        if (
            fact.configuration !=
                ExerciseConfigurations.stored(target.exerciseId, target.configuration)
        )
            return false
        if (fact.countBasis == null) return false
        val catalogued = ExerciseCatalog.definition(target.exerciseId) != null
        if (
            catalogued &&
                set.reps() > 0 &&
                fact.countBasis != ExerciseConventions.count(target.exerciseId)
        )
            return false
        if ((target.repetitions != null) != (set.reps() > 0)) return false
        if ((target.seconds != null) != (set.durationSeconds() != null)) return false
        return when (target.loadBasis) {
            ExerciseConventions.Load.NONE -> set.kilograms() <= 0.0
            ExerciseConventions.Load.TOTAL ->
                fact.loadBasis == StrengthSetFacts.LoadBasis.TOTAL ||
                    !catalogued && set.kilograms() > 0
            ExerciseConventions.Load.EACH_IMPLEMENT ->
                fact.loadBasis == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT ||
                    !catalogued && set.kilograms() > 0
        }
    }

    /** The load **and** the count in the same set. Estimates never enter here. */
    fun reaches(target: StrengthGoalTarget.Performance, set: StrengthSession.SetEntry): Boolean =
        (target.kilograms == null || set.kilograms() >= target.kilograms - TOLERANCE_KG) &&
            (target.repetitions == null || set.reps() >= target.repetitions) &&
            (target.seconds == null || (set.durationSeconds() ?: 0) >= target.seconds)

    /** What completes [goal], from workouts started after its current target was chosen. */
    fun achievement(
        goal: StrengthGoal,
        sessions: List<StrengthSession>,
        asOf: Instant,
    ): StrengthGoalResult? =
        when (val target = goal.target) {
            is StrengthGoalTarget.Performance ->
                comparable(target, sessions, asOf)
                    .firstOrNull { !it.at.isBefore(goal.countsFrom) && reaches(target, it.set) }
                    ?.result()
            is StrengthGoalTarget.Consistency ->
                weeks(goal, target, sessions, asOf)
                    .filter { it.met }
                    .getOrNull(target.weeks - 1)
                    ?.let { StrengthGoalResult(it.metAt!!, it.metOn!!) }
            else -> null
        }

    /** The same performance already recorded before the goal: shown, never celebrated as new. */
    fun alreadyDone(
        target: StrengthGoalTarget.Performance,
        sessions: List<StrengthSession>,
        asOf: Instant,
    ): Comparable? = comparable(target, sessions, asOf).lastOrNull { reaches(target, it.set) }

    data class Week(
        val start: LocalDate,
        val sessions: Int,
        val met: Boolean,
        val metAt: Instant?,
        val metOn: LocalDate?,
    )

    /**
     * Calendar weeks (Monday first) from the one the target was chosen in. Weeks met are **added
     * up**, never required in a row, so resting when ill or before a race loses nothing.
     */
    fun weeks(
        goal: StrengthGoal,
        target: StrengthGoalTarget.Consistency,
        sessions: List<StrengthSession>,
        asOf: Instant,
    ): List<Week> {
        val first = monday(CalendarDates.atOffset(goal.countsFrom, goal.offset))
        val last = monday(CalendarDates.atOffset(asOf, goal.offset))
        val byWeek =
            sessions
                .distinctBy { it.id() }
                .filter { s ->
                    !s.startedAt().isAfter(asOf) && StrengthSetFacts.facts(s).any { it.working }
                }
                .groupBy {
                    monday(CalendarDates.atOffset(it.startedAt(), it.offset())).toEpochDay()
                }
        return (first.toEpochDay()..last.toEpochDay() step 7).map { day ->
            // One a day: two short workouts on one day are one training day.
            val days =
                byWeek[day]
                    .orEmpty()
                    .sortedBy { it.startedAt() }
                    .distinctBy { CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay() }
            val deciding = days.getOrNull(target.sessionsPerWeek - 1)
            Week(
                CalendarDates.ofEpochDay(day),
                days.size,
                deciding != null,
                deciding?.startedAt(),
                deciding?.let { CalendarDates.atOffset(it.startedAt(), it.offset()) },
            )
        }
    }

    private fun monday(date: LocalDate): LocalDate =
        date.minusDays(date.getDayOfWeek().ordinal.toLong())

    /** Pounds stored as kilograms may differ in the last digits; this is far below any plate. */
    private const val TOLERANCE_KG = 0.01
}
