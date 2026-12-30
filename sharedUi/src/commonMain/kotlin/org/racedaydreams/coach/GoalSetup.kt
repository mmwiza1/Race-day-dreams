package org.racedaydreams.coach

import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.AfterRace
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.LocalDate

/**
 * The rules of the four goal steps: what each step needs before the next one, and the profile the
 * answers describe. Both platforms use them with the same domain validation, the same saved draft
 * and the same profile, so there is one kind of goal.
 */
data class GoalSetup(
    val answers: GoalFormDraft,
    val performanceEligible: Boolean,
    /** The saved strategy is Performance, which stays available when evidence has aged. */
    val keepsPerformance: Boolean = false,
) {
    /** The distances to offer: a HYROX race is a first goal, or the goal someone already has. */
    fun distances(editing: Boolean): List<RaceDistance> =
        RaceDistance.running() +
            listOf(RaceDistance.HYROX).filter { !editing || answers.distance == it }

    fun choose(distance: RaceDistance): GoalFormDraft =
        when (distance) {
            answers.distance -> answers
            RaceDistance.GENERAL_FITNESS ->
                answers.copy(
                    distance = distance,
                    event = false,
                    mode = GoalMode.FINISH,
                    strategy = TrainingStrategy.ZONE_2,
                )
            // The race form asks for the date, category and target together.
            RaceDistance.HYROX ->
                answers.copy(distance = distance, event = false, mode = GoalMode.FINISH)
            else -> answers.copy(distance = distance)
        }

    /** Answers for what comes after the last race; the person still reviews and saves them. */
    fun next(choice: AfterRace.Choice): GoalFormDraft {
        val fitness =
            choose(RaceDistance.GENERAL_FITNESS).copy(raceName = "", raceDate = "", targetTime = "")
        return when (choice) {
            AfterRace.Choice.RECOVER -> answers
            AfterRace.Choice.MAINTAIN -> fitness
            // The generator holds general fitness level unless Distance First is chosen.
            AfterRace.Choice.FITNESS -> fitness.copy(strategy = TrainingStrategy.DISTANCE_FIRST)
            AfterRace.Choice.NEW_RACE ->
                answers.copy(event = true, raceName = "", raceDate = "", targetTime = "")
        }
    }

    val canNameRace: Boolean
        get() = answers.distance.isRunningRace() || answers.event

    val canChooseMode: Boolean
        get() = canNameRace

    /** Performance stays the saved choice although recent training no longer supports it. */
    val keepsPerformanceWithoutEvidence: Boolean
        get() =
            keepsPerformance &&
                !performanceEligible &&
                answers.strategy == TrainingStrategy.PERFORMANCE

    val canSelectPerformance: Boolean
        get() = performanceEligible || keepsPerformance

    private fun goal(mode: GoalMode): RaceGoal {
        if (answers.event && answers.raceDate.isBlank())
            throw FieldProblem(
                RACE_DATE,
                "Choose a race date, or turn off the specific-race option.",
            )
        return RaceGoal(
            answers.distance,
            answers.raceName.takeIf { answers.event },
            if (answers.event) dateIn(RACE_DATE, answers.raceDate) else null,
            mode,
            if (mode == GoalMode.TARGET_TIME)
                inField(TARGET_TIME) { PaceCalculator.parseTime(answers.targetTime) }
            else null,
        )
    }

    private fun preferences(): TrainingPreferences =
        TrainingPreferences(
            answers.strategy,
            answers.runningDays,
            requireNotNull(answers.runsPerWeek.trim().toIntOrNull()) {
                "Choose between 1 and 7 runs per week."
            },
            answers.longRunDay,
            answers.gymDays,
            answers.schedule,
            answers.units,
        )

    private fun requireStrategy() =
        require(answers.strategy != TrainingStrategy.PERFORMANCE || canSelectPerformance) {
            "Your recent running does not support Performance yet. Choose another strategy or review your running baseline. Your race goal is unchanged."
        }

    /** Throws a readable message while the answers are incomplete. */
    fun profile(today: LocalDate): UserProfile {
        requireStrategy()
        val goal = goal(answers.mode)
        GoalValidation.validateRaceGoal(goal, today)
        return UserProfile(goal, preferences(), performanceEligible)
    }

    /** Throws a readable message while [GoalFormDraft.step] still needs an answer. */
    fun check(today: LocalDate) {
        when (answers.step) {
            0 -> GoalValidation.validateRaceGoal(goal(GoalMode.FINISH), today)
            1 -> {
                GoalValidation.validateRaceGoal(goal(answers.mode), today)
                requireStrategy()
            }
            2 -> preferences()
            else -> profile(today)
        }
    }

    companion object {
        const val RACE_DATE = "Race date"
        const val TARGET_TIME = "Target finishing time"

        val stepNames = listOf("Your goal", "Your approach", "Your week", "Review")

        /** The same starting answers as Android: a race distance, never General Fitness. */
        fun first() =
            GoalFormDraft(
                RaceDistance.FIVE_K,
                "",
                "",
                GoalMode.FINISH,
                "",
                TrainingStrategy.DISTANCE_FIRST,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
                "3",
                DayOfWeek.SATURDAY,
                emptySet(),
                ScheduleType.FLEXIBLE,
                UnitSystem.METRIC,
            )

        fun from(profile: UserProfile): GoalFormDraft {
            val goal = profile.raceGoal()
            val week = profile.preferences()
            return GoalFormDraft(
                goal.distance(),
                goal.raceName().orEmpty(),
                goal.raceDate()?.toString().orEmpty(),
                goal.mode(),
                goal.targetTime()?.let(PaceCalculator::formatTime).orEmpty(),
                week.strategy(),
                week.runningDays(),
                week.runsPerWeek().toString(),
                week.longRunDay(),
                week.gymDays(),
                week.scheduleType(),
                week.units(),
                event = goal.raceDate() != null,
            )
        }
    }
}

/**
 * HYROX was chosen as the goal, but the race itself (date, category, equipment) is not there yet.
 * The next step is the race form, not a programme.
 */
fun UserProfile.needsHyroxRace(): Boolean =
    raceGoal().distance() == RaceDistance.HYROX && raceGoal().raceDate() == null

/** Setup chose a race, or running with strength, and no goal has been saved yet. */
internal fun CoachUiState.goalSetupWaiting(): Boolean =
    !loading && profile == null && (startingPath == "race" || startingPath == "hybrid")
