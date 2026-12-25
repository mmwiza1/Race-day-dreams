package org.racedaydreams.audit

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.coaching.AdaptiveSimulation
import org.racedaydreams.domain.coaching.AdaptiveSimulation.Outcome
import org.racedaydreams.domain.coaching.CoachingFixtures
import org.racedaydreams.domain.coaching.CoachingFixtures.allDays
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.time.*

/**
 * Post-0.26 audit journeys R1–R3 (development only). The production plan generator, weekly review,
 * session adaptation and readiness code run through [AdaptiveSimulation] with deterministic dates.
 * The outcome is recorded to build/audit026/journeys-running.txt; nothing is asserted, so the audit
 * records what the app does rather than what it should do.
 */
class Audit026RunningJourneysTest {
    private val start = CalendarDates.of(2027, 1, 4) // Monday

    private fun days(vararg names: String) =
        names.map { n -> allDays.first { it.name.startsWith(n) } }.toSet()

    private fun profile(
        distance: RaceDistance,
        race: LocalDate,
        running: Set<DayOfWeek>,
        long: DayOfWeek,
        target: Duration? = null,
        gym: Set<DayOfWeek> = emptySet(),
        name: String = "Race",
    ) =
        UserProfile(
            RaceGoal(
                distance,
                name,
                race,
                if (target == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                target,
            ),
            CoachingFixtures.prefs(running, running.size, long, TrainingStrategy.BALANCED, gym),
            false,
        )

    private val out = StringBuilder()

    private fun firstWeek(sim: AdaptiveSimulation, monday: LocalDate) =
        sim.current()
            .plan()
            .workouts()
            .filter { it.date().toEpochDay() in monday.toEpochDay()..monday.toEpochDay() + 6 }
            .joinToString(", ") {
                "${it.date()} ${it.category()} ${it.distanceKm()?.let { k -> "%.1f".format(k) } ?: "-"} km"
            }

    private fun phases(sim: AdaptiveSimulation) =
        sim.current().plan().phases().joinToString("; ") {
            "${it.kind()} ${it.startDate()}..${it.endDate()}"
        }

    private fun AdaptiveSimulation.categories() =
        weeks.joinToString("; ") { w -> "wk${w.index + 1} ${w.plannedSessions}" }

    private fun AdaptiveSimulation.record(extra: String = "") {
        out.appendLine("=== JOURNEY $name")
        out.appendLine(report())
        out.appendLine("PLAN VERSIONS ${versions.size}")
        out.appendLine("EVENTS")
        weeks.forEach { w ->
            if (w.events.isNotEmpty()) out.appendLine("  wk${w.index + 1}: ${w.events}")
        }
        out.appendLine("FINDINGS ${findings.ifEmpty { listOf("none") }}")
        if (extra.isNotEmpty()) out.appendLine(extra)
        out.appendLine()
    }

    private fun write() {
        File("build/audit026").mkdirs()
        File("build/audit026/journeys-running.txt").appendText(out.toString())
        out.clear()
    }

    /** R1: age 29, no running history, 3 days, first 5K in 12 weeks. */
    @Test
    fun r1BeginnerFirst5K() {
        val race = start.plusWeeks(12).minusDays(1)
        val sim =
            AdaptiveSimulation(
                "R1 beginner first 5K (12 weeks, 3 days)",
                profile(
                    RaceDistance.FIVE_K,
                    race,
                    days("TU", "TH", "SA"),
                    DayOfWeek.SATURDAY,
                    name = "First 5K",
                ),
                start,
                paceSecondsPerKm = 450.0,
            )
        sim.generate(start, "Runner requested initial programme")
        val first = sim.current().plan()
        sim.run(
            14,
            behaviour = { week, w ->
                when {
                    week == 1 && w.date().getDayOfWeek() == DayOfWeek.THURSDAY -> Outcome.Skip
                    week == 5 -> Outcome.Skip // a one-week break (travel)
                    week in 6..7 -> Outcome.Done(.8, rpe = 5.0)
                    else -> Outcome.Done(rpe = 4.0)
                }
            },
            weekStart = { week, monday ->
                if (week == 6)
                    sim.interruption =
                        WeeklyCoaching.Interruption(monday.minusDays(7), monday, "Travel")
            },
        )
        val firstWeeks =
            first
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .take(6)
                .joinToString("; ") {
                    "${it.date()} ${it.category()} ${it.distanceKm() ?: "-"} km ${it.duration()?.getSeconds()?.div(60) ?: "-"} min"
                }
        val categories = sim.weeks.flatMap { it.plannedSessions }.toSet()
        sim.record("FIRST WORKOUTS $firstWeeks\nQUALITY CATEGORIES $categories")
        write()
    }

    /** R2: age 35, 10K 56:00, 20–25 km/week, 3 runs + 3 gym, three half marathons in a month. */
    @Test
    fun r2HybridThreeHalfMarathons() {
        val history = CoachingFixtures.history(start.minusDays(1), 8, 22.0, 9.0, runsPerWeek = 3)
        val half1 = start.plusWeeks(16).minusDays(1)
        val half2 = start.plusWeeks(18).minusDays(1)
        val half3 = start.plusWeeks(20).minusDays(1)
        val gymDays = days("TU", "WE", "FR")
        val running = days("MO", "TH", "SA")
        val sim =
            AdaptiveSimulation(
                "R2 hybrid, three half marathons (20 weeks)",
                profile(
                    RaceDistance.HALF_MARATHON,
                    half1,
                    running,
                    DayOfWeek.SATURDAY,
                    Durations.ofMinutes(119),
                    gymDays,
                    "Half 1",
                ),
                start,
                paceSecondsPerKm = 345.0,
                history = history,
            )
        sim.results +=
            RecordedResult(
                "R2-10k",
                PerformanceDistance.TEN_K,
                Durations.ofMinutes(56),
                start.minusDays(20),
                "10K",
                ResultSource.MANUAL,
                null,
                null,
            )
        fun gymWeek(monday: LocalDate) {
            sim.gym(monday.plusDays(1), hardLegs = true)
            sim.gym(monday.plusDays(2), hardLegs = false, upper = true)
            sim.gym(monday.plusDays(4), hardLegs = false, upper = false)
        }
        for (w in 1..4) gymWeek(start.minusDays(7L * w))
        sim.generate(start, "Runner requested initial programme")
        val goals = mutableListOf<String>()
        sim.run(
            21,
            behaviour = { week, w ->
                val quality = w.category() !in CoachingFixtures.easy
                when {
                    week in 2..3 && w.category() == WorkoutCategory.LONG_RUN ->
                        Outcome.Done(rpe = 4.0, duplicateImport = true)
                    week == 8 && w.date().getDayOfWeek() == DayOfWeek.THURSDAY -> Outcome.Skip
                    week == 10 -> Outcome.Skip // short interruption (one week)
                    else -> Outcome.Done(rpe = if (quality) 7.0 else 4.0)
                }
            },
            weekStart = { week, monday ->
                if (week !in 16..20 || week % 2 == 0) gymWeek(monday)
                if (week == 11)
                    sim.interruption =
                        WeeklyCoaching.Interruption(monday.minusDays(7), monday, "Work trip")
                // Only one race goal exists, so after each half the runner sets the next one.
                if (week == 16) {
                    sim.profile =
                        profile(
                            RaceDistance.HALF_MARATHON,
                            half2,
                            running,
                            DayOfWeek.SATURDAY,
                            Durations.ofMinutes(119),
                            gymDays,
                            "Half 2",
                        )
                    sim.generate(monday, "Runner changed race goal")
                    goals += "wk17: goal -> Half 2 on $half2; new plan: " + firstWeek(sim, monday)
                }
                if (week == 18) {
                    sim.profile =
                        profile(
                            RaceDistance.HALF_MARATHON,
                            half3,
                            running,
                            DayOfWeek.SATURDAY,
                            Durations.ofMinutes(119),
                            gymDays,
                            "Half 3",
                        )
                    sim.generate(monday, "Runner changed race goal")
                    goals += "wk19: goal -> Half 3 on $half3; new plan: " + firstWeek(sim, monday)
                }
            },
        )
        val between =
            sim.current()
                .plan()
                .workouts()
                .filter { it.date().toEpochDay() >= start.plusWeeks(18).toEpochDay() }
                .joinToString("; ") { "${it.date()} ${it.category()} ${it.distanceKm() ?: "-"} km" }
        sim.record(
            "GOAL CHANGES $goals\nPLAN AFTER HALF 2 $between\nQUALITY BY WEEK ${sim.categories()}"
        )
        write()
    }

    /** R3: age 38, 5 days, 50–60 km/week, marathon improvement in 18 weeks. */
    @Test
    fun r3ExperiencedMarathon() {
        val history = CoachingFixtures.history(start.minusDays(1), 12, 56.0, 24.0, runsPerWeek = 5)
        val race = start.plusWeeks(18).minusDays(1)
        val five = days("TU", "WE", "TH", "SA", "SU")
        val sim =
            AdaptiveSimulation(
                "R3 experienced marathon (18 weeks, 5 days)",
                profile(
                    RaceDistance.MARATHON,
                    race,
                    five,
                    DayOfWeek.SUNDAY,
                    Durations.ofMinutes(210),
                    name = "Spring marathon",
                ),
                start,
                paceSecondsPerKm = 310.0,
                history = history,
            )
        sim.results +=
            RecordedResult(
                "R3-half",
                PerformanceDistance.HALF_MARATHON,
                Durations.ofMinutes(98),
                start.minusDays(30),
                "Half marathon",
                ResultSource.OFFICIAL_CHIP,
                null,
                null,
            )
        sim.generate(start, "Runner requested initial programme")
        val changes = mutableListOf<String>()
        var skippedQuality = false
        sim.run(
            20,
            behaviour = { week, w ->
                val quality = w.category() !in CoachingFixtures.easy
                when {
                    week == 5 && quality && !skippedQuality -> {
                        skippedQuality = true
                        Outcome.Skip
                    }
                    week in 15..16 -> Outcome.Done(.95, rpe = if (quality) 8.0 else 5.0)
                    else -> Outcome.Done(rpe = if (quality) 7.0 else 3.5)
                }
            },
            weekStart = { week, monday ->
                if (week == 7) {
                    sim.profile =
                        profile(
                            RaceDistance.MARATHON,
                            race,
                            days("TU", "TH", "SA", "SU"),
                            DayOfWeek.SUNDAY,
                            Durations.ofMinutes(210),
                            name = "Spring marathon",
                        )
                    sim.generate(monday, "Runner changed running days")
                    changes += "wk8: availability 5 -> 4 days; phases " + phases(sim)
                }
                if (week == 9) {
                    sim.profile =
                        profile(
                            RaceDistance.MARATHON,
                            race,
                            days("TU", "TH", "SA", "SU"),
                            DayOfWeek.SUNDAY,
                            Durations.ofMinutes(205),
                            name = "Spring marathon",
                        )
                    sim.generate(monday, "Runner changed target time")
                    changes += "wk10: target 3:30 -> 3:25; phases " + phases(sim)
                }
            },
        )
        sim.record("CHANGES $changes\nQUALITY BY WEEK ${sim.categories()}")
        write()
    }

    /** R3 control: the same runner and goal with no availability or target change. */
    @Test
    fun r3ControlWithoutChanges() {
        val sim =
            AdaptiveSimulation(
                "R3 control (no changes)",
                profile(
                    RaceDistance.MARATHON,
                    start.plusWeeks(18).minusDays(1),
                    days("TU", "WE", "TH", "SA", "SU"),
                    DayOfWeek.SUNDAY,
                    Durations.ofMinutes(210),
                    name = "Spring marathon",
                ),
                start,
                paceSecondsPerKm = 310.0,
                history =
                    CoachingFixtures.history(start.minusDays(1), 12, 56.0, 24.0, runsPerWeek = 5),
            )
        sim.generate(start, "Runner requested initial programme")
        val phases =
            sim.current().plan().phases().joinToString("; ") {
                "${it.kind()} ${it.startDate()}..${it.endDate()}"
            }
        sim.run(
            18,
            behaviour = { _, w ->
                Outcome.Done(rpe = if (w.category() in CoachingFixtures.easy) 3.5 else 7.0)
            },
        )
        sim.record("PHASES $phases\nQUALITY BY WEEK ${sim.categories()}")
        write()
    }
}
