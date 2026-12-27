package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * Post-0.35 audit only. The hybrid season: three half marathons in May 2027 (9, 16 and 30), three
 * gym days, regular running, a squat goal of 100 kg x 10 from 87 kg x 10 and an invented HYROX on
 * 26 June. All dates and priorities are invented. Running, strength, goal and HYROX rules are the
 * production ones; the athlete misses some training. Set AUDIT_OUT_DIR to write the weeks as a
 * table.
 */
class AuditSeason035Test {
    private val start = LocalDate.of(2027, 1, 4)
    private val hyroxDay = LocalDate.of(2027, 6, 26)

    private fun half(day: LocalDate, priority: RacePriority) =
        SeasonRace(
            "half-$day",
            RaceGoal(RaceDistance.HALF_MARATHON, "Half $day", day, GoalMode.FINISH, null),
            priority,
        )

    private val halves =
        listOf(
            half(LocalDate.of(2027, 5, 9), RacePriority.B),
            half(LocalDate.of(2027, 5, 16), RacePriority.A),
            half(LocalDate.of(2027, 5, 30), RacePriority.B),
        )
    private val hyrox =
        SeasonRace(
            "hyrox",
            RaceGoal(RaceDistance.HYROX, "Invented HYROX", hyroxDay, GoalMode.FINISH, null),
            RacePriority.B,
            hyrox =
                HyroxRace.starting(HyroxDivision.MEN)
                    .copy(
                        experience = HyroxExperience.FIRST,
                        equipment = HyroxStation.entries.toSet(),
                        gymDays = 3,
                        fullSimulation = false,
                    ),
        )

    private fun instant(day: LocalDate) = CoachingFixtures.instant(day, 18)

    private fun monday(d: LocalDate) = d.toEpochDay() - (d.getDayOfWeek().getValue() - 1)

    private fun running(weekly: Double, long: Double, runs: Int): TrainingPlan {
        val days =
            listOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
                .take(runs)
                .toSet()
        val history =
            CoachingFixtures.history(start.minusDays(1), 12, weekly, long, runsPerWeek = runs)
        val season = RaceSeason(halves + hyrox)
        return RaceSeasonPlanner.build(
                PlanRequest(
                    UserProfile(
                        halves[1].goal,
                        CoachingFixtures.prefs(days, long = DayOfWeek.SUNDAY, gym = gymDays),
                        false,
                    ),
                    CoachingFixtures.derive(start, history),
                    start,
                    emptySet(),
                    emptyList(),
                    null,
                    "BALANCED",
                    long,
                    null,
                ),
                season,
            )
            .plan
    }

    private val gymDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    private fun record(w: StrengthProgramme.Workout, week: Int): StrengthSession {
        val d = w.definition()
        return StrengthSession(
            w.id(),
            instant(w.date()),
            ZoneOffset.UTC,
            Durations.ofMinutes(w.estimatedMinutes().toLong()),
            7.0,
            null,
            d.slots().map { slot ->
                val t = slot.target()!!
                val metres = t.metres()
                val load =
                    when {
                        HyroxStation.of(slot.exercise().id()) != null ->
                            (hyrox.hyrox!!
                                .prescription(HyroxStation.of(slot.exercise().id())!!)
                                .loadKg ?: 0.0) * .8
                        slot.exercise().id() == "back-squat" -> 87.0 + week / 2.0
                        slot.exercise().measurement().usesLoad() -> 20.0
                        else -> 0.0
                    }
                StrengthSession.ExerciseSets(
                    slot.exercise(),
                    (0 until t.sets()).map { n ->
                        val seconds =
                            t.seconds() ?: metres?.let { (it * .4).toLong().coerceAtLeast(5) }
                        StrengthSession.SetEntry(
                            "${w.id()}-${slot.id()}-$n",
                            if (metres != null || t.seconds() != null) 0 else t.minimumReps() ?: 0,
                            load,
                            null,
                            false,
                            if (metres == null) seconds else null,
                            metres,
                            null,
                            measures = metres?.let { SetMeasures(seconds = seconds) },
                        )
                    },
                )
            },
            d.structure()?.blocks.orEmpty().map { b ->
                BlockRecord(
                    b,
                    d.slots().filter { it.id() in b.slotIds },
                    BlockOutcome.COMPLETED,
                    1200.0,
                    b.rounds,
                )
            },
        )
    }

    @Test
    fun threeHalvesSquatGoalAndHyrox() {
        val plan = running(32.0, 14.0, 4)
        val races =
            plan.workouts().filter { it.category() == WorkoutCategory.RACE }.map { it.date() }
        for (h in halves) assertTrue(h.date in races, "half on ${h.date} missing from $races")
        val demanding =
            plan
                .workouts()
                .filter { org.racedaydreams.domain.recovery.TrainingRecovery.demanding(it) }
                .map { it.date() }
                .toSet()
        val goals =
            StrengthGoalPolicy.of(
                StrengthGoals(
                    listOf(
                        StrengthGoal(
                            "squat",
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                "back-squat",
                                100.0,
                                ExerciseConventions.Load.TOTAL,
                                10,
                            ),
                            StrengthGoal.Priority.PRIMARY,
                            instant(start),
                            ZoneOffset.UTC,
                        )
                    )
                ),
                emptyList(),
                instant(start),
                start,
            )
        var programme =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "p",
                        instant(start),
                        "Gym",
                        StrengthProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            GymProgramme.Priority.BALANCED,
                            GymProgramme.Experience.INTERMEDIATE,
                            gymDays,
                            3,
                            System.getenv("AUDIT_GYM_MINUTES")?.toInt() ?: 60,
                            GymNowWorkouts.capabilities(setOf("full gym")),
                        ),
                        start,
                        26,
                        null,
                        PrimaryFocus.HYBRID,
                        demanding,
                        halves[1].date,
                        emptySet(),
                        emptySet(),
                        false,
                        listOf(halves[0], halves[2], hyrox).associate {
                            it.date to RaceSeasonPlanner.easingDays(it)
                        },
                        (halves + hyrox)
                            .flatMap { r ->
                                val days =
                                    PostRaceRecovery.window(
                                            PostRaceRecovery.CompletedRace(
                                                r.date,
                                                r.distance,
                                                r.effort,
                                            )
                                        )
                                        ?.easyOnlyDays ?: 0
                                (1..days).map { r.date.plusDays(it.toLong()) }
                            }
                            .toSet(),
                        goals,
                    )
                )
        val history = mutableListOf<StrengthSession>()
        val out =
            StringBuilder(
                "week\tmonday\trun km\trace km\truns\tquality\tlongest\tgym\tsets\tsquat sets\thyrox\tin-workout run m\tgym minutes\tdays trained\tlongest streak\tmissed gym\n"
            )
        val notes = linkedSetOf<String>()
        val daily =
            StringBuilder(
                "date\tday\trun\trun km\tgym\tgym minutes\tlower-body sets\tgrip sets\tkind of day\n"
            )
        var streak = 0
        for (week in 0L..25L) {
            val mon = start.plusWeeks(week)
            if (hyrox.isAhead(mon)) {
                val made =
                    HyroxProgramme.apply(
                        programme,
                        hyrox,
                        HyroxProgramme.Inputs(
                            instant(mon),
                            mon,
                            history.toList(),
                            32.0,
                            setOf("back-squat"),
                            demanding,
                            emptySet(),
                            halves.map { it.date }.toSet(),
                            history.map { it.id() }.toSet(),
                            emptySet(),
                            false,
                            null,
                        ),
                    )
                programme = made.programme
                notes += made.notes
            }
            val runs = plan.workouts().filter { monday(it.date()) == mon.toEpochDay() }
            val gym = programme.workouts().filter { monday(it.date()) == mon.toEpochDay() }
            // One week of illness and one missed gym day in every third week.
            val done =
                gym.filterIndexed { i, _ -> week != 9L && !(week % 3 == 2L && i == gym.size - 1) }
                    .filter { it.date() != hyroxDay }
            for (w in done) history += record(w, week.toInt())
            var longest = 0
            val days = (runs.map { it.date() } + gym.map { it.date() }).toSet()
            for (d in 0L..6L) {
                val day = mon.plusDays(d)
                val run = runs.filter { it.date() == day }
                val lift = gym.filter { it.date() == day }
                val slots = lift.flatMap { it.definition().slots() }
                val lower =
                    slots
                        .filter { slot ->
                            // A run inside a mixed workout has no exercise entry; it loads the
                            // legs.
                            ExerciseMetadataCatalog.find(slot.exercise().id())?.let {
                                GymNowWorkouts.MuscleGroup.LEGS.matches(it)
                            } ?: true
                        }
                        .sumOf { it.target()!!.sets() }
                val grip =
                    slots
                        .filter { ConditioningCoach.grip(it.exercise().id()) }
                        .sumOf { it.target()!!.sets() }
                val hard = run.any { it.date() in demanding }
                daily.append(
                    listOf(
                            day,
                            day.getDayOfWeek(),
                            run.joinToString("+") { it.category().name },
                            "%.1f".format(run.sumOf { it.distanceKm() ?: 0.0 }),
                            lift.joinToString("+") { it.definition().title() },
                            lift.sumOf { it.estimatedMinutes() },
                            lower,
                            grip,
                            when {
                                run.any { it.category() == WorkoutCategory.RACE } ||
                                    lift.any { it.date() == hyroxDay } -> "race"
                                run.isEmpty() && lift.isEmpty() -> "rest"
                                run.isNotEmpty() && lift.isNotEmpty() -> "run and gym"
                                hard -> "demanding run"
                                run.isNotEmpty() -> "easy run"
                                lift.any { it.definition().isHyrox } -> "HYROX gym"
                                else -> "strength gym"
                            },
                        )
                        .joinToString("\t") + "\n"
                )
                streak = if (mon.plusDays(d) in days) streak + 1 else 0
                longest = maxOf(longest, streak)
            }
            val h = gym.filter { it.definition().isHyrox }
            val quality =
                runs.count {
                    AdaptiveCoaching.isQuality(it.category()) &&
                        it.category() != WorkoutCategory.RACE
                }
            fun sets(w: StrengthProgramme.Workout) =
                w.definition().slots().sumOf { it.target()!!.sets() }
            out.append(
                listOf(
                        week + 1,
                        mon,
                        "%.1f"
                            .format(
                                runs
                                    .filter { it.category() != WorkoutCategory.RACE }
                                    .sumOf { it.distanceKm() ?: 0.0 }
                            ),
                        "%.1f"
                            .format(
                                runs
                                    .filter { it.category() == WorkoutCategory.RACE }
                                    .sumOf { it.distanceKm() ?: 0.0 }
                            ),
                        runs.size,
                        quality,
                        "%.1f".format(runs.maxOfOrNull { it.distanceKm() ?: 0.0 } ?: 0.0),
                        gym.size,
                        gym.filter { !it.definition().isHyrox }.sumOf(::sets),
                        gym.sumOf { w ->
                            w.definition()
                                .slots()
                                .filter { it.exercise().id() == "back-squat" }
                                .sumOf { it.target()!!.sets() }
                        },
                        h.joinToString("+") { it.definition().title() },
                        h.sumOf { w ->
                                val rounds =
                                    w.definition().structure()?.blocks?.firstOrNull {
                                        it.purpose.hyrox
                                    }
                                w.definition()
                                    .slots()
                                    .filter {
                                        rounds != null &&
                                            it.id() in rounds.slotIds &&
                                            RunSegment.matches(it.exercise().id())
                                    }
                                    .sumOf {
                                        (it.target()!!.metres() ?: 0.0) * it.target()!!.sets()
                                    }
                            }
                            .toInt(),
                        gym.sumOf { it.estimatedMinutes() },
                        days.size,
                        longest,
                        gym.size - done.size,
                    )
                    .joinToString("\t") + "\n"
            )
            for (r in halves + hyrox) assertTrue(
                gym.none { it.date() == r.date },
                "gym on ${r.date}",
            )
        }
        System.getenv("AUDIT_OUT_DIR")?.let {
            File(it).mkdirs()
            File(it, "season-hybrid.tsv").writeText(out.toString())
            File(it, "season-hybrid-days.tsv").writeText(daily.toString())
            File(it, "season-hybrid-notes.txt")
                .writeText(
                    (notes +
                            RaceSeasonPlanner.conflicts(RaceSeason(halves + hyrox), start).map { c
                                ->
                                "${c.headline}: ${c.tradeOff}"
                            })
                        .joinToString("\n")
                )
        }
        println(out)
    }

    /** What the running planner gives at each horizon to a runner with the same history. */
    @Test
    fun horizons() {
        val out =
            StringBuilder(
                "weeks\tdistance\truns\tfirst week km\tpeak km\tlongest km\tquality\tlast week km\tlargest weekly rise\n"
            )
        for (weeks in listOf(4, 8, 12, 16, 24)) for (distance in
            listOf(RaceDistance.TEN_K, RaceDistance.HALF_MARATHON, RaceDistance.MARATHON)) {
            val race = start.plusDays(weeks * 7L - 1)
            val history =
                CoachingFixtures.history(start.minusDays(1), 12, 25.0, 10.0, runsPerWeek = 4)
            val plan =
                OriginalTrainingPlanGenerator()
                    .generate(
                        PlanRequest(
                            CoachingFixtures.profile(
                                distance,
                                race,
                                CoachingFixtures.prefs(
                                    setOf(
                                        DayOfWeek.SUNDAY,
                                        DayOfWeek.TUESDAY,
                                        DayOfWeek.THURSDAY,
                                        DayOfWeek.SATURDAY,
                                    ),
                                    long = DayOfWeek.SUNDAY,
                                ),
                            ),
                            CoachingFixtures.derive(start, history),
                            start,
                            emptySet(),
                            emptyList(),
                            null,
                            "BALANCED",
                            10.0,
                            null,
                        )
                    )
            val training = plan.workouts().filter { it.category() != WorkoutCategory.RACE }
            val by =
                training
                    .groupBy { monday(it.date()) }
                    .toSortedMap()
                    .values
                    .map { w -> w.sumOf { it.distanceKm() ?: 0.0 } }
            out.append(
                "$weeks\t$distance\t${training.size}\t${"%.1f".format(by.first())}\t${"%.1f".format(by.max())}\t${"%.1f".format(training.maxOf { it.distanceKm() ?: 0.0 })}\t${training.count { AdaptiveCoaching.isQuality(it.category()) }}\t${"%.1f".format(by.last())}\t${"%.0f%%".format((by.zipWithNext { a, b -> if (a > 0) b / a - 1 else 0.0 }.maxOrNull() ?: 0.0) * 100)}\n"
            )
        }
        System.getenv("AUDIT_OUT_DIR")?.let {
            File(it, "running-horizons.tsv").writeText(out.toString())
        }
        println(out)
    }
}
