package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.37: a whole training season for one invented athlete, made by the production planners in the
 * order the app uses them: running for the season, then strength around it, then HYROX workouts
 * week by week from recorded results. Nothing here writes a schedule by hand. The same file runs
 * against published 0.36, so the tables in docs/hybrid-coaching-0.37/data are like for like.
 */
internal class Season037(val who: Athlete) {
    class Lift(val id: String, val kg: Double, val reps: Int)

    data class Athlete(
        val name: String,
        val weeks: Int,
        val weeklyKm: Double,
        val longKm: Double,
        val runDays: Set<DayOfWeek>,
        val gymDays: Set<DayOfWeek>,
        val minutes: Int = 60,
        val goal: GymProgramme.Goal = GymProgramme.Goal.GENERAL,
        val priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
        val level: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        val kit: Set<String> = setOf("full gym"),
        val races: List<SeasonRace> = emptyList(),
        val lifts: List<Lift> = emptyList(),
        val climbDays: Set<DayOfWeek> = emptySet(),
        /** Weeks of the regular history before the start; fewer means a recent return. */
        val history: Int = 12,
        val focus: PrimaryFocus = PrimaryFocus.HYBRID,
        /** Weeks (from 0) of illness, after which running is planned again from what was done. */
        val illWeek: Int? = null,
        val longDay: DayOfWeek? = DayOfWeek.SUNDAY,
        /** Fewer gym sessions than [gymDays], so the coach picks among them. */
        val gymSessions: Int = gymDays.size,
    )

    class Day(
        val date: LocalDate,
        val run: PlannedWorkout?,
        val gym: StrengthProgramme.Workout?,
        val climb: Boolean,
        val race: SeasonRace?,
    ) {
        private val slots = gym?.definition()?.slots().orEmpty()

        private fun sets(keep: (StrengthExercise) -> Boolean) =
            slots.filter { keep(it.exercise()) }.sumOf { it.target()?.sets() ?: 0 }

        private fun lower(e: StrengthExercise) =
            !RunSegment.matches(e.id()) &&
                ExerciseCatalog.countsTowardsStrengthAnalytics(e.id()) &&
                TrainingExposure.lowerBody(e)

        val lowerSets = sets { lower(it) }
        val hardLowerSets = sets { lower(it) && TrainingExposure.demand(it) == RecoveryDemand.HIGH }
        val lightLowerSets = sets { lower(it) && TrainingExposure.demand(it) == RecoveryDemand.LOW }
        val otherSets = sets {
            !lower(it) && ExerciseCatalog.countsTowardsStrengthAnalytics(it.id())
        }
        val oneLegSets = sets {
            lower(it) &&
                ExerciseMetadata.Role.UNILATERAL in
                    (ExerciseMetadataCatalog.find(it.id())?.roles() ?: emptySet())
        }
        val session = gym?.let(HybridCoordination::strength)
        val hyrox = gym?.definition()?.isHyrox == true
        val conditioning = !hyrox && gym?.definition()?.structure() != null
        val hardRun = run != null && TrainingRecovery.demanding(run)
        val hardLegs = session != null && Demand.LOWER_BODY in session.demands
        /** Hard on the legs, whichever sport asks for it. */
        val demandingLegs = hardRun || hardLegs || race != null
        val rest = run == null && gym == null && !climb && race == null
        val runMetres =
            gym?.definition()
                ?.structure()
                ?.blocks
                .orEmpty()
                .filter { it.purpose.hyrox }
                .sumOf { b ->
                    slots
                        .filter { it.id() in b.slotIds && RunSegment.matches(it.exercise().id()) }
                        .sumOf { (it.target()!!.metres() ?: 0.0) * it.target()!!.sets() }
                }
                .toInt()

        fun sets(exerciseId: String) = sets { it.id() == exerciseId }

        val kind: String
            get() =
                when {
                    race != null -> "race"
                    rest -> "complete rest"
                    demandingLegs && gym != null && run != null -> "run and gym, demanding"
                    hardRun ->
                        if (run!!.category() == WorkoutCategory.LONG_RUN) "long run" else "hard run"
                    hyrox -> if (hardLegs) "HYROX, demanding legs" else "HYROX, easier legs"
                    hardLegs -> "gym, demanding legs"
                    conditioning -> "conditioning"
                    gym != null -> "gym, upper body or light legs"
                    climb -> "climbing"
                    run!!.category() == WorkoutCategory.RECOVERY_RUN -> "recovery run"
                    else -> "easy run"
                }
    }

    val start: LocalDate = LocalDate.of(2027, 1, 4)
    val notes = linkedSetOf<String>()

    private fun instant(day: LocalDate) = CoachingFixtures.instant(day, 18)

    private fun runningPlan(
        from: LocalDate,
        history: List<org.racedaydreams.domain.activity.ActivityRecord>,
    ): TrainingPlan? {
        if (who.runDays.isEmpty()) return null
        val season = RaceSeason(who.races)
        val focus = RaceSeasonPlanner.focus(season, from)
        val goal =
            focus?.goal ?: RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null)
        val request =
            PlanRequest(
                UserProfile(
                    goal,
                    CoachingFixtures.prefs(who.runDays, long = who.longDay, gym = who.gymDays),
                    false,
                ),
                CoachingFixtures.derive(from, history),
                from,
                emptySet(),
                emptyList(),
                null,
                "BALANCED",
                PlanRequest.recentLongestKm(history, from),
                null,
            )
        return if (who.races.isEmpty()) OriginalTrainingPlanGenerator().generate(request)
        else RaceSeasonPlanner.build(request, season).plan
    }

    private val past =
        if (who.runDays.isEmpty() || who.weeklyKm == 0.0) emptyList()
        else
            CoachingFixtures.history(
                start.minusDays(1),
                who.history,
                who.weeklyKm,
                who.longKm,
                runsPerWeek = who.runDays.size.coerceAtLeast(2),
            )

    /** What running looks like once the ill week has passed and the runner asks for a new plan. */
    private fun plans(): List<PlannedWorkout> {
        val first = runningPlan(start, past) ?: return emptyList()
        val ill = who.illWeek ?: return first.workouts()
        val away = start.plusWeeks(ill.toLong())
        val back = away.plusWeeks(1)
        val done =
            first
                .workouts()
                .filter { it.date().toEpochDay() < away.toEpochDay() && it.distanceKm() != null }
                .map {
                    CoachingFixtures.run(
                        it.date(),
                        it.distanceKm(),
                        (it.distanceKm()!! * 6.2).toLong(),
                    )
                }
        val again = runningPlan(back, past + done)!!
        return first.workouts().filter { it.date().toEpochDay() < back.toEpochDay() } +
            again.workouts()
    }

    private val runs: List<PlannedWorkout> = plans()

    private val policy =
        if (who.lifts.isEmpty()) StrengthGoalPolicy.NONE
        else
            StrengthGoalPolicy.of(
                StrengthGoals(
                    who.lifts.mapIndexed { i, lift ->
                        StrengthGoal(
                            lift.id,
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                lift.id,
                                lift.kg,
                                ExerciseConventions.load(lift.id)!!,
                                lift.reps,
                            ),
                            if (i == 0) StrengthGoal.Priority.PRIMARY
                            else StrengthGoal.Priority.SECONDARY,
                            instant(start),
                            ZoneOffset.UTC,
                        )
                    }
                ),
                emptyList(),
                instant(start),
                start,
            )

    private fun strength(): StrengthProgramme? {
        if (who.gymDays.isEmpty()) return null
        val main = RaceSeasonPlanner.focus(RaceSeason(who.races), start)
        return StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    instant(start),
                    "Gym",
                    StrengthProgramme.Settings(
                        who.goal,
                        who.priority,
                        who.level,
                        who.gymDays,
                        who.gymSessions,
                        who.minutes,
                        GymNowWorkouts.capabilities(who.kit),
                    ),
                    start,
                    who.weeks,
                    null,
                    who.focus,
                    runs.filter { RunConflicts.demanding(it.category()) }.map { it.date() }.toSet(),
                    main?.date,
                    emptySet(),
                    emptySet(),
                    false,
                    who.races
                        .filter { it.date != main?.date }
                        .associate {
                            it.date to
                                when (it.priority) {
                                    RacePriority.A -> 7L
                                    RacePriority.B -> RaceSeasonPlanner.easingDays(it)
                                    RacePriority.C -> 2L
                                }
                        },
                    who.races
                        .flatMap { r ->
                            val days =
                                PostRaceRecovery.window(
                                        PostRaceRecovery.CompletedRace(r.date, r.distance, r.effort)
                                    )
                                    ?.easyOnlyDays ?: 0
                            (1..days).map { r.date.plusDays(it.toLong()) }
                        }
                        .toSet(),
                    policy,
                )
            )
    }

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
                val station = HyroxStation.of(slot.exercise().id())
                val goal = who.lifts.firstOrNull { it.id == slot.exercise().id() }
                val load =
                    when {
                        station != null ->
                            (competition?.hyrox?.prescription(station)?.loadKg ?: 0.0) * .8
                        goal != null -> goal.kg * .87 + week / 2.0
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

    private val competition = who.races.firstOrNull { it.hyrox != null }

    /** Which gym sessions are left out: a week of illness, else the last one every third week. */
    private fun missed(week: Int, index: Int, size: Int) =
        week == who.illWeek || size > 1 && week % 3 == 2 && index == size - 1

    val days: List<Day> = simulate()

    private fun simulate(): List<Day> {
        var programme = strength()
        programme?.let { notes += it.tradeoffs() }
        val history = mutableListOf<StrengthSession>()
        val hard = runs.filter { TrainingRecovery.demanding(it) }.map { it.date() }.toSet()
        for (week in 0 until who.weeks) {
            val monday = start.plusWeeks(week.toLong())
            val current = programme ?: break
            if (competition != null && competition.isAhead(monday)) {
                val made =
                    HyroxProgramme.apply(
                        current,
                        competition,
                        HyroxProgramme.Inputs(
                            instant(monday),
                            monday,
                            history.toList(),
                            who.weeklyKm,
                            who.lifts.map { it.id }.toSet(),
                            hard,
                            emptySet(),
                            who.races.filter { it.hyrox == null }.map { it.date }.toSet(),
                            history.map { it.id() }.toSet(),
                            emptySet(),
                            false,
                            null,
                        ),
                    )
                programme = made.programme
                notes += made.notes
            }
            val gym =
                programme!!.workouts().filter {
                    it.date().toEpochDay() - monday.toEpochDay() in 0..6
                }
            gym.forEachIndexed { i, w ->
                if (!missed(week, i, gym.size) && w.date() != competition?.date)
                    history += record(w, week)
            }
        }
        val byRun = runs.groupBy { it.date() }
        val byGym = programme?.workouts().orEmpty().associateBy { it.date() }
        return (0L until who.weeks * 7L).map { n ->
            val date = start.plusDays(n)
            Day(
                date,
                byRun[date]?.firstOrNull { it.category() != WorkoutCategory.RACE },
                byGym[date],
                date.getDayOfWeek() in who.climbDays,
                who.races.firstOrNull { it.date == date },
            )
        }
    }

    fun week(n: Int): List<Day> = days.subList(n * 7, n * 7 + 7)

    /** Working sets in a week for each muscle: trained directly, and involved without focus. */
    fun muscles(week: List<Day>, direct: Boolean): Map<MuscleRegion, Int> {
        val out = mutableMapOf<MuscleRegion, Int>()
        for (day in week) for (slot in day.gym?.definition()?.slots().orEmpty()) {
            val id = slot.exercise().id()
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(id)) continue
            val stimulus = TrainingClassification.find(id) ?: continue
            val regions = if (direct) stimulus.direct() else stimulus.indirect() - stimulus.direct()
            for (r in regions) out[r] = (out[r] ?: 0) + (slot.target()?.sets() ?: 0)
        }
        return out
    }
}
