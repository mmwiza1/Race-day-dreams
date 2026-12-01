package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.ManualBaselineInput
import org.racedaydreams.domain.coaching.AdaptiveSimulation.Outcome
import org.racedaydreams.domain.coaching.CoachingFixtures.allDays
import org.racedaydreams.domain.time.*

/**
 * Part 3: three permanent six-month adaptive athlete simulations (synthetic athletes). Completed,
 * missed and incomplete workouts are fed through the production weekly review, readiness and
 * adaptation code; see [AdaptiveSimulation]. The printed tables are recorded in
 * docs/coaching-0.20/ADAPTIVE_SIMULATION_RESULTS.md. Software outcomes only: not predictions of
 * physiological adaptation, performance or injury risk.
 */
class AdaptiveAthleteSimulationTest {
    private val start = CalendarDates.of(2027, 1, 4) // a Monday

    private fun days(vararg names: String) =
        names.map { n -> allDays.first { it.name.startsWith(n) } }.toSet()

    private fun profile(
        distance: RaceDistance,
        race: LocalDate,
        running: Set<DayOfWeek>,
        long: DayOfWeek,
        target: Duration? = null,
        gym: Set<DayOfWeek> = emptySet(),
    ) =
        UserProfile(
            RaceGoal(
                distance,
                "Athlete's race",
                race,
                if (target == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                target,
            ),
            CoachingFixtures.prefs(running, running.size, long, TrainingStrategy.BALANCED, gym),
            false,
        )

    private fun AdaptiveSimulation.print() {
        println("SIMULATION $name\n${report()}\nFINDINGS ${findings.ifEmpty { listOf("none") }}\n")
    }

    private fun AdaptiveSimulation.events() = weeks.flatMap { it.events }

    /**
     * Athlete A: a beginner (100 kg, no structured exercise) aiming to run a first 5K in about six
     * months. Starts with run/walk sessions; misses some, shortens early longer sessions, has an
     * incomplete GPS recording, two weeks ill, then establishes consistency and rebuilds the plan
     * from recorded running.
     */
    @Test
    fun athleteABeginnerFirst5K() {
        val race = start.plusWeeks(24).minusDays(1)
        val sim =
            AdaptiveSimulation(
                "A-beginner",
                profile(RaceDistance.FIVE_K, race, days("TU", "TH", "SA"), DayOfWeek.SATURDAY),
                start,
                paceSecondsPerKm = 450.0,
            )
        sim.generate(start, "Runner requested initial programme")
        val first = sim.current().plan()
        sim.run(
            26,
            behaviour = { week, w ->
                when {
                    week in 8..9 -> Outcome.Skip // ill
                    week == 1 && w.date().getDayOfWeek() == DayOfWeek.THURSDAY -> Outcome.Skip
                    week == 6 && w.date().getDayOfWeek() == DayOfWeek.TUESDAY ->
                        Outcome.Done(rpe = 4.0, partialGps = true)
                    week < 4 && w.category() == WorkoutCategory.LONG_RUN ->
                        Outcome.Done(.75, rpe = 6.0)
                    week in 10..11 -> Outcome.Done(.7, rpe = 5.0)
                    else -> Outcome.Done(rpe = 4.0)
                }
            },
            weekStart = { week, monday ->
                if (week == 10) {
                    sim.interruption =
                        WeeklyCoaching.Interruption(monday.minusDays(7L * (2)), monday, "Illness")
                }
                // After about three months of running, the runner rebuilds the plan from what
                // they have recorded (the app's "Rebuild remaining programme").
                if (week == 14)
                    sim.generate(monday, "Runner explicitly requested remaining programme rebuild")
            },
        )
        sim.print()
        assertEquals(emptyList(), sim.findings)
        // The first plan is time-based run/walk with no fabricated distance or intensity.
        assertTrue(
            first
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .all { it.distanceKm() == null }
        )
        // Time-based plans now have lighter weeks (as generated; holds also shorten minutes).
        val minutes =
            first
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                .entries
                .sortedBy { it.key }
                .map { e -> e.value.sumOf { it.duration()!!.getSeconds() / 60 } }
        assertTrue(minutes[3] < minutes[2] && minutes[7] < minutes[6], "$minutes")
        // No structured sessions are ever introduced to this beginner before the rebuild, and no
        // interval or threshold session at all within the first 20 weeks.
        assertTrue(sim.weeks.take(14).all { it.plannedSessions.isEmpty() })
        assertTrue(
            sim.weeks
                .take(20)
                .flatMap { it.plannedSessions }
                .none {
                    it == WorkoutCategory.INTERVALS || it == WorkoutCategory.TEMPO_THRESHOLD_RUN
                }
        )
        // The illness is answered by a return bridge, not catch-up.
        assertTrue(sim.events().any { it.contains("chose return") }, "${sim.events()}")
        // The race is anchored and recovery guidance follows it.
        assertTrue(sim.weeks[23].events.contains("race"))
        assertTrue(sim.events().any { it.startsWith("Your race was") })
    }

    /**
     * Athlete B: a hybrid runner (87 kg) aiming for a sub-two-hour half marathon, with three gym
     * sessions a week (hard legs on Tuesday, upper body on Wednesday, moderate full body on
     * Friday), returning after about three weeks away from running. Monday long run and Thursday
     * easy or quality; two running days at first, then a flexible Saturday is added. Includes watch
     * duplicates, gym fatigue and an improved 10K result.
     */
    @Test
    fun athleteBHybridHalfMarathon() {
        val lastSunday = start.minusDays(22)
        val history =
            CoachingFixtures.history(
                lastSunday,
                8,
                30.0,
                13.0,
                listOf(start.minusDays(3) to 4.0),
                runsPerWeek = 3,
            )
        val race = start.plusWeeks(24).minusDays(1)
        val gymDays = days("TU", "WE", "FR")
        val sim =
            AdaptiveSimulation(
                "B-hybrid",
                profile(
                    RaceDistance.HALF_MARATHON,
                    race,
                    days("MO", "TH"),
                    DayOfWeek.MONDAY,
                    Durations.ofMinutes(119),
                    gymDays,
                ),
                start,
                paceSecondsPerKm = 360.0,
                history = history,
            )
        fun gymWeek(monday: LocalDate) {
            sim.gym(monday.plusDays(1), hardLegs = true)
            sim.gym(monday.plusDays(2), hardLegs = false, upper = true)
            sim.gym(monday.plusDays(4), hardLegs = false, upper = false)
        }
        for (w in 1..4) gymWeek(start.minusDays(7L * (w.toLong())))
        // An earlier 10K before the break (53:00), so a later result can show improvement.
        sim.results +=
            RecordedResult(
                "B-10k-earlier",
                PerformanceDistance.TEN_K,
                Durations.ofMinutes(53),
                start.minusDays(45),
                "10K",
                ResultSource.MANUAL,
                null,
                null,
            )
        sim.generate(start, "Runner requested initial programme")
        val first = sim.current().plan()
        sim.run(
            26,
            behaviour = { week, w ->
                val quality = w.category() !in CoachingFixtures.easy
                when {
                    week in 10..11 && !quality -> Outcome.Done(.85, rpe = 7.0) // gym fatigue
                    week in 3..5 && w.category() == WorkoutCategory.LONG_RUN ->
                        Outcome.Done(rpe = 4.0, duplicateImport = true)
                    week == 16 && w.date().getDayOfWeek() == DayOfWeek.THURSDAY -> Outcome.Skip
                    else -> Outcome.Done(rpe = if (quality) 7.0 else 4.0)
                }
            },
            weekStart = { week, monday ->
                gymWeek(monday)
                if (week == 6) {
                    // Initially two runs, progressing to three: a flexible Saturday is added.
                    sim.profile =
                        profile(
                            RaceDistance.HALF_MARATHON,
                            race,
                            days("MO", "TH", "SA"),
                            DayOfWeek.MONDAY,
                            Durations.ofMinutes(119),
                            gymDays,
                        )
                    sim.generate(monday, "Runner changed running days")
                }
                // After the review suggests it, the runner rebuilds to get pace guides from the
                // new result; completed workouts are kept.
                if (week == 17 && sim.events().any { it.contains("pace guides") })
                    sim.generate(monday, "Runner explicitly requested remaining programme rebuild")
                if (week == 14) {
                    // An improved 10K (a local race on Sunday): 49:00, recorded as a manual result.
                    val run = sim.extraRun(monday.plusDays(6), 10.0, 8.0)
                    sim.results +=
                        RecordedResult(
                            "B-10k",
                            PerformanceDistance.TEN_K,
                            Durations.ofMinutes(49),
                            monday.plusDays(6),
                            "10K",
                            ResultSource.OFFICIAL_CHIP,
                            run.id(),
                            null,
                        )
                }
            },
            session = { week, p ->
                if (week in 10..11)
                    p.options()
                        .firstOrNull { it.action() == AdjustmentProposal.Action.REPLACE }
                        ?.id()
                else null
            },
        )
        sim.print()
        assertEquals(emptyList(), sim.findings)
        // Returning: the first full weeks start well below the earlier 20 km (30 km on 3 runs,
        // scaled to 2), and stay easy.
        assertTrue(sim.weeks[0].plannedKm in 8.0..16.0, "${sim.weeks[0].plannedKm}")
        assertTrue(sim.weeks.take(3).all { it.plannedSessions.isEmpty() })
        // Two days: a session every other week once the returning weeks are over.
        val twoDay = first.workouts().filter { it.category() !in CoachingFixtures.easy }
        assertTrue(twoDay.isNotEmpty())
        assertTrue(twoDay.none { it.date().getDayOfWeek() == DayOfWeek.MONDAY })
        // Three days from week 7: sessions once the easy days are long enough to hold one (about
        // 5.5 km with warm-up and cool-down), never forced into shorter runs. The gym-fatigue
        // holds delay this; growth after them is gradual.
        assertTrue(sim.weeks.subList(8, 23).count { it.plannedSessions.isNotEmpty() } >= 2)
        // Gym fatigue is noticed by the weekly review.
        assertTrue(
            sim.weeks.subList(10, 13).any { w ->
                w.events.any { it.contains("hold") || it.contains("reduce") }
            },
            "${sim.weeks.subList(10, 13).map { it.events }}",
        )
        // Watch duplicates never double the recorded distance.
        assertTrue(sim.weeks.subList(3, 6).all { it.doneKm <= it.plannedKm + .5 })
        // The improved 10K is recognised. Sessions were effort-guided, so the review explains how
        // to get pace guides; after the rebuild, sessions carry paces from the 49:00 result (about
        // 4:55/km at 10K effort), never from the 1:59 half-marathon target.
        assertTrue(sim.events().any { it.contains("pace guides") }, "${sim.events()}")
        val paced =
            sim.current().plan().workouts().filter {
                it.date().toEpochDay() >= start.plusWeeks(17).toEpochDay() &&
                    it.segments().any { s -> s.minimumSecondsPerKm() != null }
            }
        assertTrue(paced.isNotEmpty())
        assertTrue(paced.all { w -> w.segments().any { it.guidance()!!.contains("10K (49:00)") } })
    }

    /**
     * Athlete C: an experienced marathon runner (70 kg) with an established 65 km week and a 1:32
     * half. Includes a missed travel week, an incomplete GPS long run, a race date moved one week
     * later, accumulated fatigue, the taper and post-race recovery.
     */
    @Test
    fun athleteCExperiencedMarathon() {
        val history = CoachingFixtures.history(start.minusDays(1), 12, 65.0, 26.0)
        var race = start.plusWeeks(24).minusDays(1)
        val running = days("TU", "WE", "TH", "SA", "SU")
        val sim =
            AdaptiveSimulation(
                "C-marathon",
                profile(
                    RaceDistance.MARATHON,
                    race,
                    running,
                    DayOfWeek.SUNDAY,
                    Durations.ofMinutes(195),
                ),
                start,
                paceSecondsPerKm = 300.0,
                history = history,
                manual =
                    ManualBaselineInput(
                        null,
                        null,
                        null,
                        null,
                        null,
                        Durations.ofMinutes(92),
                        null,
                        null,
                    ),
            )
        sim.generate(start, "Runner requested initial programme")
        sim.run(
            27,
            behaviour = { week, w ->
                val quality = w.category() !in CoachingFixtures.easy
                when {
                    week == 7 -> Outcome.Skip // travel week
                    week == 11 && w.category() == WorkoutCategory.LONG_RUN ->
                        Outcome.Done(rpe = 5.0, partialGps = true)
                    week in 15..16 -> Outcome.Done(.9, rpe = if (quality) 9.0 else 6.5)
                    week == 18 && w.category() == WorkoutCategory.LONG_RUN ->
                        Outcome.Done(.7, rpe = 6.0)
                    else -> Outcome.Done(rpe = if (quality) 7.0 else 3.5)
                }
            },
            weekStart = { week, monday ->
                if (week == 12) {
                    race = race.plusWeeks(1)
                    sim.profile =
                        profile(
                            RaceDistance.MARATHON,
                            race,
                            running,
                            DayOfWeek.SUNDAY,
                            Durations.ofMinutes(195),
                        )
                    sim.generate(monday, "Race date moved one week later")
                }
            },
            weekly = { _, r ->
                val ids = r.choices().map { it.id() }
                if ("reduce" in ids) "reduce" else AdaptiveSimulation.defaultChoice(r)
            },
            session = { week, p ->
                if (week in 15..16)
                    p.options()
                        .firstOrNull { it.action() == AdjustmentProposal.Action.REPLACE }
                        ?.id()
                else null
            },
        )
        sim.print()
        assertEquals(emptyList(), sim.findings)
        val planned = sim.weeks.map { it.plannedKm }
        val peak = planned.maxOrNull()!!
        // A higher-volume build from 65 km. As generated (before adaptations), the busiest weeks
        // come in the race-specific phase rather than early in the build.
        assertTrue(peak in 75.0..95.0, "$peak")
        val generated = CoachingFixtures.weeks(sim.versions.first().plan()).map { it.first }
        val generatedPeak = generated.maxOrNull()!!
        val peakWeek = generated.indexOfFirst { it >= generatedPeak - .5 }
        assertTrue(peakWeek >= 12, "first generated peak week ${peakWeek + 1} of $generated")
        // Long runs build to a marathon-specific peak.
        val longest =
            sim.versions
                .first()
                .plan()
                .workouts()
                .filter { it.category() == WorkoutCategory.LONG_RUN }
                .maxOf { it.distanceKm()!! }
        assertTrue(longest in 29.0..33.0, "$longest")
        // As generated: structured sessions most weeks, including marathon-pace work.
        assertTrue(
            sim.versions.first().plan().workouts().any {
                it.category() == WorkoutCategory.RACE_PACE_RUN
            }
        )
        // Strain that continues after a reduction may be reduced further, and an easy week is
        // offered (owner decision); close to race day the review warns about readiness.
        assertTrue(sim.events().any { it.contains("easy-week") }, "${sim.events()}")
        assertTrue(sim.events().any { it.contains("reduced more than once") }, "${sim.events()}")
        // The missed travel week is not made up.
        assertTrue(planned[8] <= planned[6] * 1.10 + 1)
        // Accumulated fatigue is answered by reduce or hold.
        assertTrue(
            sim.weeks.subList(15, 18).any { w ->
                w.events.any { it.contains("chose reduce") || it.contains("chose hold") }
            },
            "${sim.weeks.subList(15, 18).map { it.events }}",
        )
        // Taper: the last full week before the race is well below the peak; race in week 25.
        assertTrue(sim.weeks[24].events.contains("race"))
        assertTrue(sim.weeks[23].plannedKm < peak * .8)
        assertTrue(sim.events().any { it.startsWith("Your race was") })
    }
}
