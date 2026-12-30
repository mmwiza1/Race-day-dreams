package org.racedaydreams.coach.strength

import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.season
import org.racedaydreams.coach.trainingSessions
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.CheckInGuidance
import org.racedaydreams.domain.wellbeing.Feeling
import org.racedaydreams.storage.*

/** 0.33: the facts goal guidance reads, gathered once for screens that hold the app state. */
internal fun CoachUiState.goalContext(today: LocalDate, now: Instant) =
    StrengthGoalCoaching.Context(
        now,
        today,
        season,
        trainingSessions(today),
        CheckInGuidance.current(checkIns, today),
        recoverySignals?.askHowTheyFeel == true,
    )

/** What an active goal adds to an exercise's progression, or null without one. */
fun CoachUiState.goalGuide(
    exerciseId: String,
    today: LocalDate,
    now: Instant,
): StrengthGoalCoaching.Guide? =
    if (strengthGoals.all.none { it.exerciseId == exerciseId }) null
    else
        StrengthGoalCoaching.guide(
            exerciseId,
            strengthGoals,
            strengthSessions,
            goalContext(today, now),
        )

/** The same facts for the strength screens that read storage themselves. Call off the UI thread. */
internal class GoalInputs(
    private val database: SqlDatabase,
    private val recentActual: (Int) -> List<StrengthSession>,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
) {
    private val store = SqliteStrengthGoals(database)
    private val season = SqliteSeason(database)

    fun goals(): StrengthGoals = store.goals()

    /** 0.42: whether a level result needs a word: not when keeping it is the aim or explained. */
    fun levelNotes(programme: StrengthProgramme?): Boolean =
        programme?.settings()?.goal() != GymProgramme.Goal.MAINTAIN &&
            season.season().races.none {
                it.date.toEpochDay() - today().toEpochDay() in -14L..14L
            } &&
            CheckInGuidance.current(season.checkIns(), today()).let {
                it == null || it.feeling == Feeling.GOOD
            }

    private fun history() = recentActual(HISTORY)

    private fun context(
        nearby: List<org.racedaydreams.domain.recovery.HybridCoordination.Session> = emptyList()
    ) =
        StrengthGoalCoaching.Context(
            now(),
            today(),
            season.season(),
            nearby,
            CheckInGuidance.current(season.checkIns(), today()),
        )

    fun policy(): StrengthGoalPolicy {
        val goals = goals()
        return if (goals.active.isEmpty()) StrengthGoalPolicy.NONE
        else StrengthGoalPolicy.of(goals, history(), now(), today())
    }

    fun guide(exerciseId: String): StrengthGoalCoaching.Guide? {
        val goals = goals()
        return if (goals.all.none { it.exerciseId == exerciseId }) null
        else StrengthGoalCoaching.guide(exerciseId, goals, history(), context())
    }

    /** Goals that suit a one-off workout now. The programme is only read. */
    fun today(
        planned: Map<LocalDate, Set<String>>,
        nearby: List<org.racedaydreams.domain.recovery.HybridCoordination.Session>,
    ): StrengthGoalCoaching.Today {
        val goals = goals()
        return if (goals.active.isEmpty())
            StrengthGoalCoaching.Today(StrengthGoalPolicy.NONE, emptyList())
        else StrengthGoalCoaching.today(goals, history(), planned, context(nearby))
    }

    /** 0.34: the same facts for a suggested conditioning workout. */
    fun conditioning(
        nearby: List<org.racedaydreams.domain.recovery.HybridCoordination.Session>
    ): ConditioningCoach.Context =
        ConditioningCoach.Context.of(context(nearby), history(), policy())

    private companion object {
        /** The most storage gives, and never more than it allows. */
        const val HISTORY = org.racedaydreams.storage.RECENT_LIMIT
    }
}
