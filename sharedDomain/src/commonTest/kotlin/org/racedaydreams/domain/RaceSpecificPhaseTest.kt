package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.time.*

/**
 * PA26-026: regenerating an 18-week marathon plan mid-block (audit R3: week 8 with fewer days, week
 * 10 with a faster target) keeps a race-specific block before the taper.
 */
class RaceSpecificPhaseTest {
    private val start = CalendarDates.of(2027, 1, 4)
    private val race = start.plusWeeks(18).minusDays(1)

    private fun baseline(at: LocalDate): RunnerBaseline {
        val instant = Instants.ofEpochSecond(at.toEpochDay() * 86400)
        return BaselineEngine.applyManualOverlay(
            RunnerBaseline.empty(
                Instants.ofEpochSecond(instant.getEpochSecond() - 84 * 86400),
                instant,
            ),
            ManualBaselineInput(55.0, 5.0, 24.0, null, null, null, null, 8),
            instant,
        )
    }

    private fun plan(from: LocalDate, days: Set<DayOfWeek>, target: Duration): TrainingPlan =
        OriginalTrainingPlanGenerator()
            .generate(
                PlanRequest(
                    UserProfile(
                        RaceGoal(
                            RaceDistance.MARATHON,
                            "Marathon",
                            race,
                            GoalMode.TARGET_TIME,
                            target,
                        ),
                        TrainingPreferences(
                            TrainingStrategy.BALANCED,
                            days,
                            days.size,
                            DayOfWeek.SUNDAY,
                            emptySet(),
                            ScheduleType.FIXED,
                            UnitSystem.METRIC,
                        ),
                        false,
                    ),
                    baseline(from),
                    from,
                    emptySet(),
                    emptyList(),
                    null,
                    "BALANCED",
                    24.0,
                )
            )

    private fun raceSpecificDays(plan: TrainingPlan) =
        plan
            .phases()
            .filter { it.kind() == TrainingPhase.Kind.RACE_SPECIFIC }
            .sumOf { it.endDate().toEpochDay() - it.startDate().toEpochDay() + 1 }

    private val five =
        setOf(
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )
    private val four = five - DayOfWeek.WEDNESDAY

    @Test
    fun midBlockRegenerationKeepsTheRaceSpecificBlock() {
        val control = plan(start, five, Durations.ofMinutes(210))
        val week8 = plan(start.plusWeeks(7), four, Durations.ofMinutes(210))
        val week10 = plan(start.plusWeeks(9), four, Durations.ofMinutes(205))
        val controlDays = raceSpecificDays(control)
        assertTrue(controlDays >= 28, "control $controlDays")
        for ((label, p) in listOf("week 8" to week8, "week 10" to week10)) {
            val days = raceSpecificDays(p)
            assertTrue(days >= 28, "$label race-specific only $days days: ${p.phases()}")
            // The block ends where the taper begins.
            val specific = p.phases().last { it.kind() == TrainingPhase.Kind.RACE_SPECIFIC }
            val taper = p.phases().first { it.kind() == TrainingPhase.Kind.TAPER }
            assertEquals(taper.startDate().toEpochDay() - 1, specific.endDate().toEpochDay())
        }
        val controlRacePace =
            control.workouts().count { it.category() == WorkoutCategory.RACE_PACE_RUN }
        if (controlRacePace > 0)
            for (p in listOf(week8, week10)) assertTrue(
                p.workouts().any { it.category() == WorkoutCategory.RACE_PACE_RUN },
                "Race-pace sessions lost after regeneration",
            )
    }

    @Test
    fun theFullLengthInitialPlanIsUnchangedByTheMinimum() {
        // The proportional allocation already exceeds the minimum, so the reserve is a no-op.
        val control = plan(start, five, Durations.ofMinutes(210))
        val specific = control.phases().first { it.kind() == TrainingPhase.Kind.RACE_SPECIFIC }
        val horizon = race.toEpochDay() - start.toEpochDay() + 1
        assertEquals(
            start.toEpochDay() + kotlin.math.ceil(horizon * .6).toLong(),
            specific.startDate().toEpochDay(),
        )
    }
}
