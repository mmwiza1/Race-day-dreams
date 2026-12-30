package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.coaching.AdaptiveSimulation.Outcome
import org.racedaydreams.domain.coaching.CoachingFixtures.allDays
import org.racedaydreams.domain.time.*

/**
 * Part 3: focused regression tests for each coaching-intelligence policy. Synthetic athletes;
 * software outcomes only (docs/coaching-0.20/COACHING_POLICY.md).
 */
class CoachingIntelligenceTest {
    private val start = CalendarDates.of(2027, 1, 4) // a Monday
    private val race = start.plusWeeks(26).minusDays(1)
    private val lastSunday = CalendarDates.of(2026, 12, 13)

    private fun days(vararg names: String) =
        names.map { n -> allDays.first { it.name.startsWith(n) } }.toSet()

    private fun profile(
        distance: RaceDistance,
        running: Set<DayOfWeek>,
        long: DayOfWeek,
        end: LocalDate? = race,
        strategy: TrainingStrategy = TrainingStrategy.BALANCED,
        gym: Set<DayOfWeek> = emptySet(),
    ) =
        CoachingFixtures.profile(
            distance,
            end,
            CoachingFixtures.prefs(running, running.size, long, strategy, gym),
        )

    private fun weekKm(plan: TrainingPlan, monday: LocalDate) =
        plan
            .workouts()
            .filter {
                it.category() != WorkoutCategory.RACE &&
                    it.date().toEpochDay() in monday.toEpochDay()..monday.plusDays(6).toEpochDay()
            }
            .sumOf { it.distanceKm() ?: 0.0 }

    private fun longIn(plan: TrainingPlan, monday: LocalDate) =
        plan
            .workouts()
            .filter {
                it.category() == WorkoutCategory.LONG_RUN &&
                    it.date().toEpochDay() in monday.toEpochDay()..monday.plusDays(6).toEpochDay()
            }
            .maxOfOrNull { it.distanceKm()!! }

    private val five = days("MO", "TU", "TH", "SA", "SU")

    // Returning runners and current tolerance

    @Test
    fun aShortComebackRunHoldsTheRestartUntilAWeekHasBeenTolerated() {
        // The audit runner: 60 km, 20 days off, one 3 km run.
        val start = lastSunday.plusDays(22)
        val history =
            CoachingFixtures.history(lastSunday, 8, 60.0, 20.0, listOf(start.minusDays(1) to 3.0))
        val plan =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY, start.plusWeeks(24)),
                CoachingFixtures.derive(start, history),
                start,
            )
        val w1 = weekKm(plan, start)
        val w2 = weekKm(plan, start.plusWeeks(1))
        assertTrue(w1 in 33.0..38.0, "$w1")
        assertEquals(w1, w2, .3)
        assertEquals(longIn(plan, start), longIn(plan, start.plusWeeks(1)))
        assertTrue(longIn(plan, start)!! <= 12.5)
        assertTrue(plan.workouts().first().note()!!.contains("The first two weeks hold this level"))
        // The earlier level, from representative weeks before the break, stays the target.
        assertTrue(plan.workouts().first().note()!!.contains("averaged about 60.0 km"))
    }

    @Test
    fun representativeWeeksAfterAShortBreakShowReducedTolerance() {
        // 60 km a week, a 10-day break, then two complete four-run weeks of 20 km.
        val start = lastSunday.plusDays(1)
        val old =
            CoachingFixtures.history(lastSunday.minusDays(7L * (3)), 8, 60.0, 20.0).filter {
                it.start().getEpochSecond() <
                    CoachingFixtures.instant(lastSunday.minusDays(7L * (3)).minusDays(4))
                        .getEpochSecond()
            }
        val recent = CoachingFixtures.history(lastSunday, 2, 20.0, 7.0, runsPerWeek = 4)
        val plan =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                CoachingFixtures.derive(start, old + recent),
                start,
            )
        val first = weekKm(plan, start)
        // About the recent 20 km plus one 10% step, not 48 km.
        assertTrue(first in 20.0..24.0, "$first")
        assertTrue(
            plan.workouts().first().note()!!.contains("It starts from what you are running now")
        )
    }

    @Test
    fun oneLargeWeekAfterABreakCannotRestoreThePeak() {
        // 60 km, a 30-day break, then one complete 60 km week.
        val since = lastSunday.plusDays(29) // a Monday
        val comeback =
            listOf(0, 1, 3, 5, 6).map { since.plusDays(it.toLong()) to if (it == 6) 20.0 else 10.0 }
        val start = since.plusDays(7)
        val history = CoachingFixtures.history(lastSunday, 8, 60.0, 20.0, comeback)
        val plan =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY, start.plusWeeks(24)),
                CoachingFixtures.derive(start, history),
                start,
            )
        // 50% for 28–55 days, plus at most 15 points for a single week: at most 39 km.
        assertTrue(weekKm(plan, start) <= 39.5, "${weekKm(plan, start)}")
    }

    @Test
    fun recentBuildingAboveTheTwelveWeekAverageIsCreditedFromAnAverageNotTheBestWeek() {
        // Eight weeks at 20 km, then 30 and 34 km on the usual five runs.
        val start = lastSunday.plusDays(1)
        val old = CoachingFixtures.history(lastSunday.minusDays(7L * (2)), 8, 20.0, 7.0)
        val recent =
            CoachingFixtures.history(lastSunday.minusDays(7L * (1)), 1, 30.0, 10.0) +
                CoachingFixtures.history(lastSunday, 1, 34.0, 11.0)
        val plan =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                CoachingFixtures.derive(start, old + recent),
                start,
            )
        val first = weekKm(plan, start)
        // The average of the last three representative weeks (20, 30 and 34 km: 28 km), not the
        // 34 km best week, and above the 22 km twelve-week average.
        assertEquals(28.0, first, 1.0)
        assertTrue(plan.workouts().first().note()!!.contains("above your longer-term average"))
    }

    @Test
    fun longRunsGrowFromTheLongestRunOfTheLastThirtyDays() {
        // An established 40 km week whose 18 km long run was six weeks ago; the longest recent run
        // is 9 km. The first long run stays within about 10% of it.
        val baseline = CoachingFixtures.manual(start, 40.0, 5.0, 18.0, 10)
        val plan =
            OriginalTrainingPlanGenerator()
                .generate(
                    PlanRequest(
                        profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                        baseline,
                        start,
                        emptySet(),
                        emptyList(),
                        null,
                        "BALANCED",
                        9.0,
                    )
                )
        assertTrue(longIn(plan, start)!! <= 9.9 + .05, "${longIn(plan, start)}")
        // Without that evidence, the runner's 18 km is held as before (Piece 3 decision).
        val held =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                baseline,
                start,
            )
        assertTrue(longIn(held, start)!! >= 15.0)
    }

    // Two-day programmes

    @Test
    fun twoDayProgrammesGetControlledSessionsOnlyWhenJustified() {
        val two = days("MO", "TH")
        fun sessions(
            b: org.racedaydreams.domain.baseline.RunnerBaseline,
            strategy: TrainingStrategy = TrainingStrategy.PERFORMANCE,
        ) =
            CoachingFixtures.generate(
                    profile(RaceDistance.TEN_K, two, DayOfWeek.MONDAY, strategy = strategy),
                    b,
                    start,
                )
                .workouts()
                .filter { it.category() !in CoachingFixtures.easy }
        val established = sessions(CoachingFixtures.manual(start, 24.0, 2.0, 12.0, 10))
        assertTrue(established.isNotEmpty())
        val weeks = established.map { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
        for (i in 1 until weeks.size) assertTrue(weeks[i] - weeks[i - 1] >= 2)
        // Never the Performance dose: at most the controlled repetitions (3 × 1.6 km threshold,
        // 5 × 1 km intervals).
        for (s in established) assertTrue(
            s.segments().count { it.kind() == WorkoutSegment.Kind.RUN && (it.rpe() ?: 0.0) > 5 } <=
                5
        )
        // Too little consistent evidence, too little volume, Zone 2 or no evidence: easy.
        assertTrue(sessions(CoachingFixtures.manual(start, 24.0, 2.0, 12.0, 6)).isEmpty())
        assertTrue(sessions(CoachingFixtures.manual(start, 16.0, 2.0, 8.0, 12)).isEmpty())
        assertTrue(
            sessions(CoachingFixtures.manual(start, 24.0, 2.0, 12.0, 10), TrainingStrategy.ZONE_2)
                .isEmpty()
        )
        assertTrue(
            sessions(
                    org.racedaydreams.domain.baseline.RunnerBaseline.empty(
                        CoachingFixtures.instant(start.minusDays(84)),
                        CoachingFixtures.instant(start),
                    )
                )
                .isEmpty()
        )
    }

    // Long-run distribution and periodisation

    @Test
    fun longRunsAreAModestShareOfFourAndFiveDayWeeksButStillUseful() {
        for ((set, share) in listOf(days("TU", "TH", "SA", "SU") to .38, five to .33)) {
            val plan =
                CoachingFixtures.generate(
                    profile(RaceDistance.HALF_MARATHON, set, DayOfWeek.SUNDAY),
                    CoachingFixtures.manual(start, 30.0, set.size.toDouble(), 12.0, 8),
                    start,
                )
            val weeks = CoachingFixtures.weeks(plan)
            for ((index, week) in weeks.withIndex()) {
                val (km, long) = week
                // The share, or a useful 16 km half-marathon long run within 45% of the week. Since
                // 0.41 it may pass 16 km after the foundation, still within 45% and the phase's
                // part
                // of the 19 km ceiling.
                val useful = if (index < weeks.size / 2) 19.0 * .9 else 19.0
                if (long > 0 && km > 0)
                    assertTrue(
                        long <= maxOf(km * share, minOf(useful, km * .45)) + .15,
                        "$set $long of $km",
                    )
            }
            // Still a meaningful endurance build for a half marathon.
            assertTrue(CoachingFixtures.weeks(plan).maxOf { it.second } >= 15.5)
        }
        // Two days legitimately concentrate more of the week in the long run.
        val two =
            CoachingFixtures.generate(
                profile(RaceDistance.TEN_K, days("MO", "TH"), DayOfWeek.MONDAY),
                CoachingFixtures.manual(start, 24.0, 2.0, 12.0, 10),
                start,
            )
        assertTrue(CoachingFixtures.weeks(two).any { (km, long) -> long > km * .45 })
    }

    @Test
    fun theBusiestWeeksComeInTheRaceSpecificPhaseRatherThanOnePlateau() {
        val plan =
            CoachingFixtures.generate(
                profile(
                    RaceDistance.MARATHON,
                    days("TU", "WE", "TH", "SA", "SU"),
                    DayOfWeek.SUNDAY,
                ),
                CoachingFixtures.manual(start, 60.0, 5.0, 25.0, 8),
                start,
            )
        val weeks = CoachingFixtures.weeks(plan).map { it.first }
        val peak = weeks.maxOrNull()!!
        // Foundation and endurance weeks stay below the peak; it is reached in the last third.
        assertTrue(weeks.take(8).all { it <= peak * .93 + .5 }, "$weeks")
        assertTrue(weeks.indexOfFirst { it >= peak - .5 } >= 15, "$weeks")
        // The longest long runs also come late.
        val longs = CoachingFixtures.weeks(plan).map { it.second }
        assertTrue(longs.take(8).all { it <= 32.0 * .9 + .05 })
        // Constant weeks still progress by structure: session doses grow through the block.
        val reps =
            plan
                .workouts()
                .filter { it.category() == WorkoutCategory.TEMPO_THRESHOLD_RUN }
                .map { w ->
                    w.segments().count {
                        it.kind() == WorkoutSegment.Kind.RUN && (it.rpe() ?: 0.0) > 5
                    }
                }
        assertTrue(reps.isNotEmpty() && reps.last() > reps.first(), "$reps")
        // Aerobic progression runs before the session window, never in the distant foundation.
        val progression =
            plan.workouts().filter { it.category() == WorkoutCategory.PROGRESSION_RUN }
        assertTrue(progression.isNotEmpty())
        assertTrue(progression.all { race.toEpochDay() - it.date().toEpochDay() in 141..196 })
    }

    @Test
    fun theMarathonTaperReducesVolumeByAboutHalfOverItsLastTwoWeeks() {
        val plan =
            CoachingFixtures.generate(
                profile(
                    RaceDistance.MARATHON,
                    days("TU", "WE", "TH", "SA", "SU"),
                    DayOfWeek.SUNDAY,
                ),
                CoachingFixtures.manual(start, 60.0, 5.0, 25.0, 8),
                start,
            )
        val weeks = CoachingFixtures.weeks(plan).map { it.first }
        val peak = weeks.maxOrNull()!!
        val n = weeks.size
        assertTrue(weeks[n - 3] in peak * .75..peak * .85, "${weeks.takeLast(4)}")
        assertTrue(weeks[n - 2] in peak * .6..peak * .7)
        assertTrue(weeks[n - 1] <= peak * .5)
        assertTrue(plan.workouts().last().note()!!.contains("After the race"))
    }

    // Beginners

    @Test
    fun timeBasedPlansHaveLighterWeeksAndRealisticRunWalkProgression() {
        val empty =
            org.racedaydreams.domain.baseline.RunnerBaseline.empty(
                CoachingFixtures.instant(start.minusDays(84)),
                CoachingFixtures.instant(start),
            )
        val plan =
            CoachingFixtures.generate(
                profile(RaceDistance.TEN_K, days("TU", "TH", "SA"), DayOfWeek.SATURDAY),
                empty,
                start,
            )
        val minutes =
            plan
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                .entries
                .sortedBy { it.key }
                .map { it.value }
                .map { w -> w.sumOf { it.duration()!!.getSeconds() / 60 } }
        for (i in listOf(3, 7, 11)) assertTrue(minutes[i] < minutes[i - 1], "$minutes")
        // The week after a lighter week returns to the planned level, never above it.
        assertTrue(minutes[4] <= minutes[2] * 1.2 + 5)
        assertTrue(plan.workouts().none { it.category() !in CoachingFixtures.easy })
        val guidance = plan.workouts().first().segments()[1].guidance()!!
        assertTrue(guidance.contains("1 minute of running"), guidance)
        val later =
            plan
                .workouts()
                .first { it.date().toEpochDay() >= start.plusWeeks(20).toEpochDay() }
                .segments()[1]
                .guidance()!!
        assertTrue(
            later.contains("Run continuously") || later.contains("minutes of running"),
            later,
        )
    }

    // Hybrid athletes

    @Test
    fun loggedHardLegDaysShapePlacementButLoggedUpperBodyDaysDoNot() {
        val gymDays = days("TU", "WE")
        val running = days("MO", "WE", "TH", "SA")
        fun session(day: LocalDate, squat: Boolean) =
            org.racedaydreams.domain.strength.StrengthSession(
                "g-$day",
                CoachingFixtures.instant(day, 18),
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(60),
                8.0,
                null,
                listOf(
                    org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                        requireNotNull(
                                org.racedaydreams.domain.strength.ExerciseCatalog.definition(
                                    if (squat) "back-squat" else "bench-press"
                                )
                            )
                            .exercise(),
                        List(4) {
                            org.racedaydreams.domain.strength.StrengthSession.SetEntry(
                                "s$day$it",
                                6,
                                80.0,
                                8.5,
                                false,
                            )
                        },
                    )
                ),
            )
        fun plan(legsOnTuesday: Boolean) =
            CoachingFixtures.generate(
                profile(RaceDistance.HALF_MARATHON, running, DayOfWeek.SATURDAY, gym = gymDays),
                CoachingFixtures.manual(start, 35.0, 4.0, 14.0, 8),
                start,
                strength =
                    (1..4).map {
                        session(start.minusDays(7L * (it.toLong())).plusDays(1), legsOnTuesday)
                    },
            )
        val legs = plan(true)
        // Hard legs on Tuesdays: no structured session on Wednesday, or a shorter threshold one.
        val wednesday =
            legs.workouts().filter {
                it.date().getDayOfWeek() == DayOfWeek.WEDNESDAY &&
                    it.category() !in CoachingFixtures.easy
            }
        assertTrue(
            wednesday.all {
                it.category() == WorkoutCategory.TEMPO_THRESHOLD_RUN ||
                    it.category() == WorkoutCategory.PROGRESSION_RUN
            }
        )
        assertTrue(
            wednesday
                .filter { it.category() == WorkoutCategory.TEMPO_THRESHOLD_RUN }
                .all { it.note()!!.contains("hard lower-body training on Tuesdays") }
        )
        // Upper-body gym on the same days is recognised as light: no hard lower-body notes, and the
        // pattern itself distinguishes the two.
        val upper = plan(false)
        assertTrue(upper.workouts().none { it.note()!!.contains("hard lower-body training") })
        val legLogs = (1..4).map { session(start.minusDays(7L * (it.toLong())).plusDays(1), true) }
        val upperLogs =
            (1..4).map { session(start.minusDays(7L * (it.toLong())).plusDays(1), false) }
        assertEquals(
            setOf(DayOfWeek.TUESDAY),
            GymPattern.from(legLogs, start, gymDays).lowerBodyDays,
        )
        assertEquals(setOf(DayOfWeek.TUESDAY), GymPattern.from(upperLogs, start, gymDays).lightDays)
        assertTrue(GymPattern.from(upperLogs, start, gymDays).lowerBodyDays.isEmpty())
        // Gym days without logs stay unknown (neither).
        assertTrue(GymPattern.from(emptyList(), start, gymDays).lightDays.isEmpty())
    }

    // Adaptation

    private fun simulation(
        weeks: Int,
        behaviour: (Int, PlannedWorkout) -> Outcome,
        weekly: (Int, WeeklyCoaching.Review) -> String? = { _, r ->
            AdaptiveSimulation.defaultChoice(r)
        },
    ): AdaptiveSimulation {
        val sim =
            AdaptiveSimulation(
                "T",
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                start,
                330.0,
                CoachingFixtures.history(start.minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(weeks, behaviour, weekly = weekly)
        return sim
    }

    @Test
    fun holdIsOfferedOnlyWhileStrainIsStillReported() {
        val sim =
            simulation(
                8,
                { week, _ ->
                    if (week in 2..3) Outcome.Done(.75, rpe = 8.0) else Outcome.Done(rpe = 3.0)
                },
                { _, _ -> null },
            )
        val offered = sim.weeks.map { w -> w.events.any { it.contains("hold") } }
        assertTrue(offered[2] || offered[3])
        // Two weeks after the strain resolved, no further hold is offered.
        assertFalse(offered[5] || offered[6] || offered[7], "$offered")
        assertEquals(emptyList(), sim.findings)
    }

    @Test
    fun afterAHoldTheFollowingWeeksRebuildGraduallyRatherThanJumping() {
        val sim =
            simulation(
                10,
                { week, _ ->
                    if (week in 3..4) Outcome.Done(.7, rpe = 8.0) else Outcome.Done(rpe = 3.0)
                },
            )
        assertTrue(sim.events().any { it.contains("chose hold") })
        for (i in 2 until sim.weeks.size) {
            val ref = maxOf(sim.weeks[i - 1].plannedKm, sim.weeks[i - 2].plannedKm)
            assertTrue(
                sim.weeks[i].plannedKm <= ref * 1.15 + 1,
                "week ${i + 1}: ${sim.weeks.map { it.plannedKm }}",
            )
        }
        assertEquals(emptyList(), sim.findings)
    }

    private fun AdaptiveSimulation.events() = weeks.flatMap { it.events }

    @Test
    fun theReturnBridgeIsOfferedOncePerInterruption() {
        val sim =
            AdaptiveSimulation(
                "R",
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                start,
                330.0,
                CoachingFixtures.history(start.minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(
            9,
            { week, _ -> if (week in 2..3) Outcome.Skip else Outcome.Done(rpe = 3.0) },
            weekStart = { week, monday ->
                if (week == 4)
                    sim.interruption =
                        WeeklyCoaching.Interruption(
                            monday.minusDays(7L * (2)),
                            monday,
                            "Travel / life",
                        )
            },
        )
        assertEquals(1, sim.events().count { it.contains("chose return") }, "${sim.events()}")
        assertEquals(emptyList(), sim.findings)
    }

    @Test
    fun progressIsNotOfferedBeforeTheRunnerHasFollowedThePlanForFourWeeks() {
        // A runner whose history before the plan was higher than the first plan weeks.
        val sim =
            AdaptiveSimulation(
                "P",
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                start,
                330.0,
                CoachingFixtures.history(start.minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(3, { _, _ -> Outcome.Done(rpe = 3.0) }, weekly = { _, _ -> null })
        assertTrue(sim.events().none { it.contains("progress") }, "${sim.events()}")
    }

    @Test
    fun aSessionProposalIsNotRepeatedForTheSameWorkoutAfterTheRunnerDecides() {
        var proposals = 0
        val sim =
            AdaptiveSimulation(
                "S",
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                start.minusDays(7L * (18)),
                330.0,
                CoachingFixtures.history(start.minusDays(7L * (18)).minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start.minusDays(7L * (18)), "Runner requested initial programme")
        sim.run(
            12,
            { week, _ -> if (week >= 9) Outcome.Done(rpe = 8.0) else Outcome.Done(rpe = 3.0) },
            session = { _, _ ->
                proposals++
                null
            },
        )
        val byWorkout =
            sim.events()
                .filter { it.startsWith("session proposal") }
                .groupBy { it.substringBefore(":") }
        assertTrue(byWorkout.isNotEmpty())
        assertTrue(byWorkout.values.all { it.size == 1 }, "$byWorkout")
    }

    @Test
    fun theReviewAfterTheRaceGivesRecoveryGuidanceWithoutChangingThePlan() {
        val sim =
            AdaptiveSimulation(
                "Z",
                profile(
                    RaceDistance.TEN_K,
                    five,
                    DayOfWeek.SUNDAY,
                    start.plusWeeks(6).minusDays(1),
                ),
                start,
                330.0,
                CoachingFixtures.history(start.minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(8, { _, _ -> Outcome.Done(rpe = 3.0) })
        val after = sim.weeks[6].events + sim.weeks[7].events
        assertTrue(after.any { it.startsWith("Your race was") }, "$after")
        assertTrue(sim.events().none { it.contains("chose return") })
    }

    // Readiness, explanations and evidence provenance

    @Test
    fun limitedSessionTimeLowersTheReadinessRatingAndSaysWhy() {
        val baseline =
            org.racedaydreams.domain.baseline.BaselineEngine.applyManualOverlay(
                CoachingFixtures.manual(start, 40.0, 4.0, 18.0, 10),
                org.racedaydreams.domain.baseline.ManualBaselineInput(
                    40.0,
                    4.0,
                    18.0,
                    null,
                    null,
                    null,
                    360.0,
                    10,
                ),
                CoachingFixtures.instant(start, 0),
            )
        val p = profile(RaceDistance.HALF_MARATHON, days("TU", "TH", "SA", "SU"), DayOfWeek.SUNDAY)
        val plan =
            OriginalTrainingPlanGenerator()
                .generate(PlanRequest(p, baseline, start, emptySet(), emptyList(), 30, "BALANCED"))
        val a = PlanFeasibility.assess(plan, p.raceGoal(), p.preferences())!!
        assertNotEquals(PlanFeasibility.Level.SUPPORTED, a.level())
        assertTrue(a.reasons().any { it.contains("usual session time") }, "${a.reasons()}")
        assertTrue(a.alternatives().any { it.contains("Allow more time") })
    }

    @Test
    fun startingVolumeSaysWhetherItIsConfirmedManualOlderManualOrRecorded() {
        val p = profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY)
        val confirmed =
            CoachingFixtures.generate(p, CoachingFixtures.manual(start, 30.0, 5.0, 12.0, 8), start)
        assertTrue(
            confirmed.workouts().first().note()!!.contains("you confirmed in the last 21 days")
        )
        val recorded =
            CoachingFixtures.generate(
                p,
                CoachingFixtures.derive(
                    start,
                    CoachingFixtures.history(start.minusDays(1), 8, 30.0, 10.0),
                ),
                start,
            )
        assertTrue(recorded.workouts().first().note()!!.contains("from your recorded runs"))
        // A week holding a partial GPS recording is not counted as less running.
        val partial =
            CoachingFixtures.history(start.minusDays(1), 8, 30.0, 10.0) +
                CoachingFixtures.run(
                    start.minusDays(3),
                    null,
                    provider = "rdd",
                    quality =
                        RecordingQuality(
                            RecordingQualityLevel.PARTIAL,
                            3000.0,
                            1_800_000,
                            10_000,
                            600_000,
                            1_200_000,
                            900_000,
                            false,
                        ),
                )
        val withPartial =
            CoachingFixtures.generate(p, CoachingFixtures.derive(start, partial), start)
        assertTrue(
            withPartial.workouts().first().note()!!.contains("incomplete or time-only recordings")
        )
    }

    // Owner policy decisions after Part 3 review

    @Test
    fun fourToFiveKilometreDaysGetAShortControlledThresholdSession() {
        val none = QualityWorkouts.paces(null)
        val short =
            QualityWorkouts.build(
                QualityWorkouts.Template.THRESHOLD,
                4.5,
                QualityWorkouts.Readiness.CONTROLLED,
                none,
                false,
            )!!
        val reps = short.segments.filter { it.kind() == WorkoutSegment.Kind.RUN }
        assertEquals(listOf(1.0, 1.0), reps.map { it.distanceKm() })
        assertTrue(short.segments.first().distanceKm()!! >= 1.0, "warm-up")
        assertEquals(.8, short.segments.last().distanceKm())
        assertEquals(
            90L,
            short.segments
                .single { it.kind() == WorkoutSegment.Kind.RECOVERY }
                .duration()!!
                .getSeconds(),
        )
        assertTrue(short.explanation.contains("short format"))
        // Too short for a proper warm-up and cool-down: the day stays easy.
        assertNull(
            QualityWorkouts.build(
                QualityWorkouts.Template.THRESHOLD,
                4.0,
                QualityWorkouts.Readiness.CONTROLLED,
                none,
                false,
            )
        )
        // Longer days keep the usual 1.6 km repetitions; strides-only readiness gets nothing.
        val usual =
            QualityWorkouts.build(
                QualityWorkouts.Template.THRESHOLD,
                6.5,
                QualityWorkouts.Readiness.CONTROLLED,
                none,
                false,
            )!!
        assertTrue(
            usual.segments
                .filter { it.kind() == WorkoutSegment.Kind.RUN }
                .all { it.distanceKm() == 1.6 }
        )
        assertNull(
            QualityWorkouts.build(
                QualityWorkouts.Template.THRESHOLD,
                4.5,
                QualityWorkouts.Readiness.STRIDES,
                none,
                false,
            )
        )
    }

    @Test
    fun theSeventyPercentLongRunExceptionNeedsRecentReliableEvidence() {
        // 30 km a week on four days with 18 km long runs (60% of the week).
        val history = CoachingFixtures.history(start.minusDays(1), 8, 30.0, 18.0, runsPerWeek = 4)
        val baseline = CoachingFixtures.derive(start, history)
        val p = profile(RaceDistance.HALF_MARATHON, days("TU", "TH", "SA", "SU"), DayOfWeek.SUNDAY)
        fun first(recentLongest: Double?) =
            longIn(
                OriginalTrainingPlanGenerator()
                    .generate(
                        PlanRequest(
                            p,
                            baseline,
                            start,
                            emptySet(),
                            emptyList(),
                            null,
                            "BALANCED",
                            recentLongest,
                        )
                    ),
                start,
            )!!
        // A counted 18 km run in the last 30 days: held, within 70% of the week.
        assertTrue(first(18.0) >= 17.5, "${first(18.0)}")
        // No reliable recent evidence of that run: growth limit (50% on four days) applies.
        assertTrue(first(null) <= 30.0 * .5 + .1, "${first(null)}")
        // A returning runner never gets the exception from historical mileage.
        val lastSunday = start.minusDays(22)
        val returning =
            CoachingFixtures.derive(
                start,
                CoachingFixtures.history(
                    lastSunday,
                    8,
                    30.0,
                    18.0,
                    listOf(start.minusDays(1) to 4.0),
                    runsPerWeek = 4,
                ),
            )
        val plan =
            OriginalTrainingPlanGenerator()
                .generate(
                    PlanRequest(
                        p,
                        returning,
                        start,
                        emptySet(),
                        emptyList(),
                        null,
                        "BALANCED",
                        18.0,
                    )
                )
        val week = weekKm(plan, start)
        assertTrue(longIn(plan, start)!! <= week * .5 + .1, "${longIn(plan, start)} of $week")
    }

    @Test
    fun holdShortensRunWalkMinutesToWhatWasRecorded() {
        val empty =
            org.racedaydreams.domain.baseline.RunnerBaseline.empty(
                CoachingFixtures.instant(start.minusDays(84)),
                CoachingFixtures.instant(start),
            )
        val sim =
            AdaptiveSimulation(
                "H",
                profile(RaceDistance.TEN_K, days("TU", "TH", "SA"), DayOfWeek.SATURDAY),
                start,
                450.0,
            )
        sim.generate(start, "Runner requested initial programme")
        val generated = sim.current().plan()
        var hold: List<PlannedWorkout> = emptyList()
        sim.run(
            6,
            { week, _ ->
                if (week in 3..4) Outcome.Done(.6, rpe = 7.0) else Outcome.Done(rpe = 3.0)
            },
            weekly = { _, r ->
                r.choices()
                    .firstOrNull { it.id() == "hold" }
                    ?.let { if (hold.isEmpty()) hold = it.replacements() }
                null
            },
        )
        assertTrue(empty.weeklyHistory().isEmpty())
        assertTrue(hold.isNotEmpty(), "hold offered with replacements")
        for (w in hold) {
            val original = generated.workouts().first { it.id() == w.id() }
            assertTrue(w.duration()!! <= original.duration()!!)
            assertNull(w.distanceKm())
        }
        assertTrue(
            hold.any { w ->
                w.duration()!! < generated.workouts().first { it.id() == w.id() }.duration()!!
            }
        )
    }

    @Test
    fun aOneOffReductionStopsAtSixtyPercentButContinuedStrainCanGoFurtherOrRest() {
        val reviews = mutableListOf<WeeklyCoaching.Review>()
        val sim =
            AdaptiveSimulation(
                "F",
                profile(RaceDistance.HALF_MARATHON, five, DayOfWeek.SUNDAY),
                start,
                330.0,
                CoachingFixtures.history(start.minusDays(1), 10, 40.0, 15.0),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(
            6,
            { week, _ ->
                if (week in 2..3) Outcome.Done(.4, rpe = 8.0) else Outcome.Done(rpe = 3.0)
            },
            weekly = { _, r ->
                reviews += r
                if (r.choices().any { it.id() == "reduce" }) "reduce" else null
            },
        )
        val first = reviews.first { r -> r.choices().any { it.id() == "reduce" } }
        val second =
            reviews.drop(reviews.indexOf(first) + 1).first { r ->
                r.choices().any { it.id() == "reduce" }
            }
        fun lowest(r: WeeklyCoaching.Review) =
            r.choices()
                .first { it.id() == "reduce" }
                .replacements()
                .filter { it.note()!!.startsWith("Runner-selected") }
                .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                .values
                .minOf { w -> w.sumOf { it.distanceKm() ?: 0.0 } }
        // One-off: never below the lower of what was recorded and 60% of the original 40 km week.
        assertTrue(
            lowest(first) >= minOf(first.kilometres(), 40.0 * .6) - 1,
            "${lowest(first)} of ${first.kilometres()}",
        )
        assertTrue(first.choices().none { it.id() == "easy-week" })
        // Continued strain after a reduction: a further reduction (80% of what was recorded, with
        // no
        // floor), and an easy week or rest is suggested.
        assertTrue(lowest(second) < lowest(first), "${lowest(second)} vs ${lowest(first)}")
        assertTrue(lowest(second) <= second.kilometres() * .8 + .5)
        assertTrue(second.choices().any { it.id() == "easy-week" })
        assertTrue(second.recommendation()!!.contains("easy week or rest"))
    }
}
