package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Kind
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option

/**
 * 0.30 13B: sixteen weeks of running, strength and climbing together, day by day, on synthetic
 * athletes. Writes `sharedDomain/build/hybrid030/hybrid-matrix.tsv` and `hybrid-examples.md`.
 */
class HybridSeason030Test {
    private val start = CalendarDates.of(2027, 1, 4)
    private val weeks = 16

    private data class Athlete(
        val name: String,
        val experience: GymProgramme.Experience,
        val weekly: Double,
        val long: Double,
        val runs: Int,
        val lifts: Int,
        val climbs: Int,
        val distance: RaceDistance,
        /** Week of each race, with its priority. */
        val races: List<Pair<Int, RacePriority>>,
    )

    private val athletes = buildList {
        val levels =
            listOf(
                Triple(GymProgramme.Experience.BEGINNER, 14.0, 6.0),
                Triple(GymProgramme.Experience.INTERMEDIATE, 30.0, 13.0),
                Triple(GymProgramme.Experience.EXPERIENCED, 50.0, 20.0),
            )
        for ((level, weekly, long) in levels) for ((lifts, climbs) in
            listOf(0 to 0, 2 to 0, 3 to 0, 0 to 2, 2 to 1, 2 to 2)) for ((label, races) in
            listOf(
                "one race" to listOf(15 to RacePriority.A),
                "three halves" to
                    listOf(7 to RacePriority.B, 11 to RacePriority.B, 15 to RacePriority.A),
            )) for (runs in listOf(3, 4)) add(
            Athlete(
                "${level.name.lowercase()}, $runs runs, $lifts strength, $climbs climbing, $label",
                level,
                weekly,
                long,
                runs,
                lifts,
                climbs,
                RaceDistance.HALF_MARATHON,
                races,
            )
        )
    }

    private class World(
        val season: RaceSeason,
        val plan: TrainingPlan,
        val strength: StrengthProgramme?,
        val climbs: List<PlannedClimb>,
    ) {
        val sessions: List<Session> =
            plan.workouts().map(HybridCoordination::run) +
                strength?.workouts().orEmpty().map(HybridCoordination::strength) +
                climbs.map(HybridCoordination::climb)
    }

    private fun build(a: Athlete): World {
        val runDays =
            listOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
                .take(a.runs)
                .toSet()
        val liftDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val climbDays = listOf(DayOfWeek.FRIDAY, DayOfWeek.WEDNESDAY)
        val races =
            a.races.mapIndexed { i, (week, priority) ->
                SeasonRace(
                    "race-$i",
                    RaceGoal(
                        a.distance,
                        "Race ${i + 1}",
                        start.plusWeeks(week.toLong()).minusDays(1),
                        GoalMode.FINISH,
                        null,
                    ),
                    priority,
                )
            }
        val season = RaceSeason(races)
        val request =
            PlanRequest(
                UserProfile(
                    races.last().goal,
                    CoachingFixtures.prefs(runDays, long = DayOfWeek.SUNDAY),
                    false,
                ),
                CoachingFixtures.manual(start, a.weekly, a.runs.toDouble(), a.long),
                start,
                emptySet(),
                emptyList(),
                null,
                "BALANCED",
                a.long,
                null,
            )
        val plan = RaceSeasonPlanner.build(request, season).plan
        val recovery =
            races
                .flatMap { r ->
                    (1..PostRaceRecovery.window(r.distance)!!.easyOnlyDays).map {
                        r.date.plusDays(it.toLong())
                    }
                }
                .toSet()
        val strength =
            if (a.lifts == 0) null
            else
                StrengthProgrammeGenerator()
                    .generate(
                        StrengthProgrammeGenerator.Request(
                            "strength",
                            CoachingFixtures.instant(start),
                            "Strength",
                            StrengthProgramme.Settings(
                                GymProgramme.Goal.SUPPORT_RUNNING,
                                GymProgramme.Priority.BALANCED,
                                a.experience,
                                liftDays.take(a.lifts).toSet(),
                                a.lifts,
                                45,
                                ExerciseMetadata.Equipment.entries.toSet(),
                            ),
                            start,
                            weeks,
                            null,
                            PrimaryFocus.HYBRID,
                            plan
                                .workouts()
                                .filter {
                                    org.racedaydreams.domain.recovery.TrainingRecovery.demanding(it)
                                }
                                .map { it.date() }
                                .toSet(),
                            races.last().date,
                            emptySet(),
                            emptySet(),
                            false,
                            races.dropLast(1).associate {
                                it.date to if (it.priority == RacePriority.B) 4L else 2L
                            },
                            recovery,
                        )
                    )
        val climbs =
            (0 until weeks).flatMap { w ->
                climbDays.take(a.climbs).map { d ->
                    PlannedClimb("climb-$w-$d", start.plusDays(w * 7L + d.getValue() - 1))
                }
            }
        return World(season, plan, strength, climbs)
    }

    private fun mark(sessions: List<Session>, today: LocalDate) =
        sessions.map { if (it.date.toEpochDay() < today.toEpochDay()) it.copy(done = true) else it }

    @Test
    fun everyWeekHoldsTheCoordinationRules() {
        val rows =
            StringBuilder(
                "athlete\tsessions\tdays Home asks when kept\tdistinct notes\t" +
                    Kind.entries.joinToString("\t") { it.name.lowercase().replace('_', ' ') } +
                    "\n"
            )
        val examples = StringBuilder()
        val shown = mutableSetOf<Kind>()
        for (a in athletes) {
            val world = build(a)
            val keys = mutableMapOf<String, Kind>()
            val kept = mutableSetOf<String>()
            var days = 0
            for (d in 0 until weeks * 7) {
                val today = start.plusDays(d.toLong())
                val sessions = mark(world.sessions, today)
                val advice = HybridCoordination.review(sessions, world.season, today)
                assertEquals(advice, HybridCoordination.review(sessions, world.season, today))
                // What Home shows to someone who answers "keep" the day a note first appears.
                val home =
                    advice.firstOrNull {
                        it.key !in kept &&
                            it.date.toEpochDay() - today.toEpochDay() < HybridCoordination.HOME_DAYS
                    }
                if (home != null) {
                    days++
                    kept += home.key
                }
                if (a.lifts + a.climbs == 0) assertTrue(advice.isEmpty(), "${a.name} $today")
                for (x in advice) {
                    keys[x.key] = x.kind
                    val subject = x.sessions.first()
                    // It speaks only about real sessions ahead, never tells anyone to change a
                    // race,
                    // and keeping the plan is always offered.
                    assertTrue(x.sessions.all { it in sessions })
                    assertTrue(!subject.done && !subject.race)
                    // Since 0.37 a run may be the one to ease, when a rest day or hard legs ask.
                    if (subject.sport == Sport.RUN)
                        assertTrue(
                            x.kind == Kind.NO_REST_DAY ||
                                x.kind == Kind.LEG_DAYS_IN_A_ROW ||
                                x.kind == Kind.LEGS_AND_RUN && x.sessions.last().done
                        )
                    assertTrue(x.choices.none { it.session.done || it.session.race })
                    assertTrue(x.options.last().startsWith("Keep"))
                    assertTrue(x.date.toEpochDay() - today.toEpochDay() in 0..6)
                    if (shown.add(x.kind))
                        examples.appendLine(
                            "- **${x.headline}** (${x.date}; ${a.name}). ${x.why} Choices: ${x.options.joinToString("; ")}."
                        )
                }
            }
            rows.append(
                "${a.name}\t${world.sessions.size}\t$days\t${keys.size}\t" +
                    Kind.entries.joinToString("\t") { k ->
                        keys.values.count { it == k }.toString()
                    } +
                    "\n"
            )
            // A note is the exception: most sessions are left alone.
            val other = world.sessions.count { it.sport != Sport.RUN }
            assertTrue(keys.size <= other, a.name)
            // Three races and three lifting days a week is the busiest case: about once a week.
            assertTrue(days <= weeks, "${a.name} is asked on $days days")
            strengthHolds(a, world)
        }
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/hybrid-matrix.tsv").writeText(rows.toString())
        File("build/hybrid030/hybrid-examples.md").writeText(examples.toString())
    }

    /**
     * "Keep" on set training days quiets only that repeated clash. Notes about a race, the days
     * after one and a week without an easier day still reach Home, each before its day.
     */
    @Test
    fun keepingAWeeklyPatternHidesNoRaceOrRecoveryNote() {
        val weekly =
            setOf(Kind.LEGS_AND_RUN, Kind.GRIP_AND_PULL, Kind.LEG_DAYS_IN_A_ROW, Kind.NO_REST_DAY)
        var raised = 0
        for (a in athletes) {
            val world = build(a)
            val kept = mutableSetOf<String>()
            val shown = mutableSetOf<String>()
            val due = mutableSetOf<String>()
            for (d in 0 until weeks * 7) {
                val today = start.plusDays(d.toLong())
                val ahead =
                    HybridCoordination.review(mark(world.sessions, today), world.season, today)
                        .filter {
                            it.date.toEpochDay() - today.toEpochDay() < HybridCoordination.HOME_DAYS
                        }
                assertTrue(ahead.none { it.weekly != (it.kind in weekly) })
                due += ahead.filter { !it.weekly && it.date == today }.map { it.key }
                // The next note appears as soon as one is answered.
                while (true) {
                    val home = ahead.firstOrNull { it.key !in kept } ?: break
                    shown += home.key
                    kept += home.key
                }
            }
            raised += due.size
            assertTrue(shown.containsAll(due), "${a.name}: ${due - shown}")
        }
        assertTrue(raised > 100, "$raised")
    }

    /**
     * Other sports, races, frequency and experience never bring extra demanding runs: at most one
     * structured run a week, never next to the long run's day before, and none after a race.
     */
    @Test
    fun demandingRunsStayWithinOneSessionAndALongRunAWeek() {
        for (a in athletes) {
            val plan = build(a).plan
            assertEquals(plan, build(a.copy(lifts = 0, climbs = 0)).plan, a.name)
            val hard = { w: PlannedWorkout ->
                AdaptiveCoaching.isQuality(w.category()) && w.category() != WorkoutCategory.RACE
            }
            val byWeek =
                plan.workouts().groupBy {
                    it.date().toEpochDay() - it.date().getDayOfWeek().getValue()
                }
            for (week in byWeek.values) {
                assertTrue(week.count(hard) <= 1, "${a.name} ${week.first().date()}")
                assertTrue(week.size <= a.runs)
            }
            val demanding =
                plan.workouts().filter {
                    hard(it) ||
                        it.category() == WorkoutCategory.LONG_RUN ||
                        it.category() == WorkoutCategory.RACE
                }
            for ((x, y) in demanding.zipWithNext()) assertTrue(
                y.date().toEpochDay() - x.date().toEpochDay() >= 2,
                "${a.name} ${x.date()} ${y.date()}",
            )
        }
    }

    /** Races ease the lifting near them and never remove it (0.25's policy, over a season). */
    private fun strengthHolds(a: Athlete, world: World) {
        val workouts = world.strength?.workouts() ?: return
        assertEquals(a.lifts * weeks, workouts.size, "strength sessions are kept")
        fun sets(w: StrengthProgramme.Workout) =
            w.definition().slots().sumOf { it.target()!!.sets() }
        val near = { w: StrengthProgramme.Workout ->
            world.season.races.any {
                it.date.toEpochDay() - w.date().toEpochDay() in
                    0..(if (it.priority == RacePriority.A) 7 else 4)
            }
        }
        val usual = workouts.filterNot(near).map(::sets).average()
        for (w in workouts.filter(near)) {
            assertTrue(sets(w) > 0)
            assertTrue(sets(w) <= usual + .01, "${a.name} ${w.date()} ${sets(w)} > $usual")
        }
    }

    @Test
    fun checkInsOverASeasonStayShortReversibleAndSafe() {
        val a =
            athletes.first { it.lifts == 2 && it.climbs == 2 && it.races.size == 3 && it.runs == 4 }
        val world = build(a)
        val runs = world.plan.workouts().associateBy { it.id() }
        for (d in 0 until weeks * 7) for (feeling in Feeling.entries) {
            val today = start.plusDays(d.toLong())
            val answer = CheckIn("c", CoachingFixtures.instant(today), today, feeling)
            val guidance = CheckInGuidance.review(answer, mark(world.sessions, today), today)
            if (feeling == Feeling.GOOD) assertTrue(guidance.proposals.isEmpty())
            assertEquals(
                feeling == Feeling.SIGNIFICANT ||
                    feeling == Feeling.UNWELL ||
                    feeling == Feeling.PAIN,
                guidance.medical != null,
            )
            for (p in guidance.proposals) {
                assertFalse(p.session.race || p.session.done)
                assertTrue(p.session.date.toEpochDay() - today.toEpochDay() in 0..1)
                if (feeling == Feeling.MILD) {
                    assertTrue(p.session.demanding && p.session.date == today)
                    assertFalse(Option.REST in p.options)
                }
                if (feeling == Feeling.UNWELL || feeling == Feeling.PAIN)
                    assertEquals(listOf(Option.REST), p.options)
                val run = runs[p.session.id] ?: continue
                for (option in p.options) {
                    val changed = CheckInGuidance.apply(run, option) ?: continue
                    assertEquals(run.id() to run.date(), changed.id() to changed.date())
                    assertFalse(AdaptiveCoaching.isQuality(changed.category()))
                    // Never more running than was planned.
                    val before = run.distanceKm()
                    val after = changed.distanceKm()
                    if (before != null && after != null) assertTrue(after <= before + 1e-9)
                }
            }
        }
    }

    @Test
    fun mildTirednessTouchesOnlyWhatItNames() {
        val today = start
        val legs =
            Session(Sport.RUN, "r", today, "Tempo", setOf(Demand.LOWER_BODY, Demand.HIGH_INTENSITY))
        val climb =
            Session(Sport.CLIMB, "c", today, "Bouldering", setOf(Demand.UPPER_BODY, Demand.GRIP))
        fun offered(vararg factors: FeelingFactor) =
            CheckInGuidance.review(
                    CheckIn(
                        "x",
                        CoachingFixtures.instant(today),
                        today,
                        Feeling.MILD,
                        factors.toSet(),
                    ),
                    listOf(legs, climb),
                    today,
                )
                .proposals
                .map { it.session.id }
        assertEquals(listOf("r"), offered(FeelingFactor.HEAVY_LEGS))
        assertEquals(listOf("c"), offered(FeelingFactor.GRIP))
        assertEquals(listOf("r", "c"), offered(FeelingFactor.SLEEP))
        assertEquals(listOf("r", "c"), offered())
    }

    @Test
    fun missingEffortIsUnknownNotReadyAndClimbingClaimsNoLoad() {
        val day = start
        fun climb(id: String, offset: Long, done: Boolean) =
            Session(
                Sport.CLIMB,
                id,
                day.plusDays(offset),
                "Bouldering",
                setOf(Demand.UPPER_BODY, Demand.GRIP),
                done,
            )
        val pull = Session(Sport.STRENGTH, "s", day, "Pull", setOf(Demand.UPPER_BODY, Demand.GRIP))
        val note =
            HybridCoordination.review(
                    listOf(climb("c", -1, true), pull),
                    RaceSeason(emptyList()),
                    day,
                )
                .single()
        assertEquals(Kind.GRIP_AND_PULL, note.kind)
        assertTrue("not recorded" in note.why)
        // One sport and no race: no notes at all.
        assertTrue(
            HybridCoordination.review(
                    (0L..6L).map { climb("c$it", it, false) },
                    RaceSeason(emptyList()),
                    day,
                )
                .isEmpty()
        )
    }

    @Test
    fun upperBodyDaysThatPullUseTheGripAndLegDaysDoNot() {
        val programme =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "upper",
                        CoachingFixtures.instant(start),
                        "Upper and lower",
                        StrengthProgramme.Settings(
                            GymProgramme.Goal.MUSCLE,
                            GymProgramme.Priority.BALANCED,
                            GymProgramme.Experience.INTERMEDIATE,
                            DayOfWeek.entries.toSet(),
                            4,
                            60,
                            ExerciseMetadata.Equipment.entries.toSet(),
                        ),
                        start,
                        1,
                        null,
                        PrimaryFocus.HYBRID,
                        emptySet(),
                        null,
                        emptySet(),
                        emptySet(),
                        false,
                    )
                )
        val demands = programme.workouts().map { HybridCoordination.strength(it).demands }
        assertTrue(demands.any { Demand.GRIP in it && Demand.LOWER_BODY !in it }, "$demands")
        assertTrue(demands.any { Demand.LOWER_BODY in it && Demand.GRIP !in it }, "$demands")
    }

    /** Spot check on a development JVM, recorded with the evidence; not a phone and not a limit. */
    @Test
    fun timings() {
        val a = athletes.last { it.races.size == 3 }
        val world = build(a)
        fun median(work: () -> Unit): Double {
            repeat(30) { work() }
            return List(51) {
                    val from = System.nanoTime()
                    work()
                    (System.nanoTime() - from) / 1e6
                }
                .sorted()[25]
        }
        val build = median { build(a) }
        val notes = median { HybridCoordination.review(world.sessions, world.season, start) }
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/timings.txt")
            .writeText(
                "Season, strength programme and climbs for 16 weeks: ${"%.2f".format(build)} ms\n" +
                    "Hybrid notes over ${world.sessions.size} sessions: ${"%.3f".format(notes)} ms\n"
            )
        assertTrue(notes < 1_000)
    }
}
