package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.coachingMonday
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** Strength-first Home evidence. Prescriptions and actual workouts remain separate. */
data class StrengthTodaySummary
@JvmOverloads
constructor(
    private val today: StrengthProgramme.Workout?,
    private val todayCompleted: Boolean,
    private val weekStart: LocalDate?,
    private val plannedThisWeek: Int,
    private val completedThisWeek: Int,
    private val actualWorkoutsThisWeek: Int,
    private val recentPbExercises: Int,
    private val recommendation: Recommendation?,
    private val missed: MissedStrengthSessions.Advice? = null,
) {
    fun today(): StrengthProgramme.Workout? = today

    fun todayCompleted(): Boolean = todayCompleted

    fun weekStart(): LocalDate? = weekStart

    fun plannedThisWeek(): Int = plannedThisWeek

    fun completedThisWeek(): Int = completedThisWeek

    fun actualWorkoutsThisWeek(): Int = actualWorkoutsThisWeek

    fun recentPbExercises(): Int = recentPbExercises

    fun recommendation(): Recommendation? = recommendation

    /** 0.25 Part 8G (F25-13): advice about planned sessions missed earlier this week. */
    fun missed(): MissedStrengthSessions.Advice? = missed

    override fun toString(): String =
        "StrengthTodaySummary[today=$today, todayCompleted=$todayCompleted, weekStart=$weekStart, plannedThisWeek=$plannedThisWeek, completedThisWeek=$completedThisWeek, actualWorkoutsThisWeek=$actualWorkoutsThisWeek, recentPbExercises=$recentPbExercises, recommendation=$recommendation, missed=$missed]"

    /** Explicit actual/prescription association with preserved revision identity. */
    data class Association(
        private val actualSessionId: String,
        private val versionKey: String,
        private val prescribedSessionId: String,
    ) {
        fun actualSessionId(): String = actualSessionId

        fun versionKey(): String = versionKey

        fun prescribedSessionId(): String = prescribedSessionId

        override fun toString(): String =
            "Association[actualSessionId=$actualSessionId, versionKey=$versionKey, prescribedSessionId=$prescribedSessionId]"
    }

    data class Recommendation(
        private val exerciseId: String?,
        private val action: StrengthProgressionAdvisor.Action?,
        private val reason: String?,
    ) {
        fun exerciseId(): String? = exerciseId

        fun action(): StrengthProgressionAdvisor.Action? = action

        fun reason(): String? = reason

        override fun toString(): String =
            "Recommendation[exerciseId=$exerciseId, action=$action, reason=$reason]"
    }

    companion object {
        @JvmStatic
        @JvmOverloads
        fun from(
            programme: StrengthProgramme?,
            history: List<StrengthSession>,
            associations: List<Association>,
            today: LocalDate,
            asOf: Instant,
            runs: List<org.racedaydreams.domain.PlannedWorkout> = emptyList(),
            chosenRest: Set<String> = emptySet(),
            /** 0.33: what an active goal adds for an exercise. */
            guides: (String) -> StrengthGoalCoaching.Guide? = { null },
        ): StrengthTodaySummary {
            val actual = history.filter { !it.startedAt().isAfter(asOf) }
            val actualIds = actual.map { it.id() }.toSet()
            val completed =
                if (programme == null) emptySet()
                else
                    associations
                        .filter {
                            it.actualSessionId() in actualIds &&
                                OlderProgrammes.counts(
                                    it.versionKey(),
                                    programme.id(),
                                    programme.revision(),
                                )
                        }
                        .map { it.prescribedSessionId() }
                        .toSet()
            val weekStart = coachingMonday(today)
            val week = programme?.workouts()?.filter { inWeek(it.date(), weekStart) } ?: emptyList()
            val prescribed = programme?.workouts()?.firstOrNull { it.date() == today }
            val actualThisWeek =
                actual.count {
                    inWeek(CalendarDates.atOffset(it.startedAt(), it.offset()), weekStart)
                }
            // 0.25 Part 8C (F25-05): the same rule as the dashboard. Only an improvement on an
            // earlier comparable record counts as a new personal best; a first performance is a
            // starting record. Estimates and repetition-specific records are not headline PBs.
            val recentPbs =
                if (actual.isEmpty()) 0
                else
                    StrengthAchievements.exercises(
                        StrengthAchievements.performedBetween(
                            StrengthRecords.progression(
                                actual,
                                actual
                                    .map { it.startedAt() }
                                    .reduce { a, b -> if (b.isAfter(a)) b else a },
                            ),
                            Instants.ofEpochSecond(asOf.getEpochSecond() - 28 * 86400L),
                            asOf,
                        )
                    )
            return StrengthTodaySummary(
                prescribed,
                prescribed != null && prescribed.id() in completed,
                weekStart,
                week.size,
                week.count { it.id() in completed },
                actualThisWeek,
                recentPbs,
                recommendation(programme, actual, today, asOf, guides),
                programme?.let {
                    MissedStrengthSessions.review(it, completed, actual, runs, today, chosenRest)
                },
            )
        }

        private fun inWeek(date: LocalDate, start: LocalDate): Boolean =
            date.toEpochDay() >= start.toEpochDay() &&
                date.toEpochDay() < start.plusWeeks(1).toEpochDay()

        private fun actionable(action: StrengthProgressionAdvisor.Action?): Boolean =
            action == StrengthProgressionAdvisor.Action.CONSIDER_INCREASE ||
                action == StrengthProgressionAdvisor.Action.REDUCE_OR_SIMPLIFY

        private fun prioritise(advice: List<Recommendation>): Recommendation? =
            advice.firstOrNull {
                it.action() == StrengthProgressionAdvisor.Action.REDUCE_OR_SIMPLIFY
            } ?: advice.firstOrNull()

        private fun recommendation(
            programme: StrengthProgramme?,
            actual: List<StrengthSession>,
            today: LocalDate,
            asOf: Instant,
            guides: (String) -> StrengthGoalCoaching.Guide?,
        ): Recommendation? {
            if (programme == null) return null
            val considered = mutableSetOf<String>()
            val advice = mutableListOf<Recommendation>()
            for (workout in
                programme
                    .workouts()
                    .filter { it.date().toEpochDay() >= today.toEpochDay() }
                    .sortedBy { it.date().toEpochDay() }) for (slot in
                workout.definition().slots()) {
                val id = slot.exercise().id()!!
                if (!considered.add(id)) continue
                val result = StrengthTargetProgression.review(slot, actual, asOf, guides(id))
                if (actionable(result.action()))
                    advice.add(Recommendation(id, result.action(), result.reason()))
            }
            return prioritise(advice)
        }
    }
}
