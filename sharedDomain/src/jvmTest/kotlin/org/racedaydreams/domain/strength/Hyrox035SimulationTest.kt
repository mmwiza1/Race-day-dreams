package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/**
 * 0.35: whole preparations, week by week. Each Monday the plan is updated from what was recorded
 * before it, then that week is trained and recorded. This reads how the rules behave over time; it
 * cannot show what training achieves. The sequences are written to build/hyrox035/ to be read by a
 * person. Every athlete, race and date is invented.
 */
class Hyrox035SimulationTest {
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val home = GymNowWorkouts.capabilities(setOf("dumbbells", "kettlebells", "bench"))

    private class Athlete(
        val name: String,
        val weeks: Int,
        val days: Int,
        val minutes: Int,
        val level: GymProgramme.Experience,
        val experience: HyroxExperience,
        val division: HyroxDivision = HyroxDivision.WOMEN,
        val kit: Set<Equipment>? = null,
        val km: Double? = 20.0,
        val priority: RacePriority = RacePriority.A,
        /** The part of race weight lifted in the first week, and gained each week. */
        val share: Double = .6,
        val gain: Double = .03,
        val full: Boolean = false,
        val qualityRuns: Boolean = false,
        val goal: StrengthGoalTarget.Performance? = null,
        val halfMarathons: List<Long> = emptyList(),
        /** The plan starts this many weeks before the first Monday, with this history. */
        val before: Int = 0,
        val missed: Set<Int> = emptySet(),
        val hard: Set<Int> = emptySet(),
        val tired: Set<Int> = emptySet(),
        val target: Long? = null,
        val start: LocalDate = LocalDate.of(2027, 3, 1),
    )

    private val squat =
        StrengthGoalTarget.Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10)

    private val owner =
        Athlete(
            "Three gym days, regular running, two half marathons and a squat goal",
            17,
            3,
            60,
            GymProgramme.Experience.INTERMEDIATE,
            HyroxExperience.SOME,
            HyroxDivision.MEN,
            km = 32.0,
            qualityRuns = true,
            goal = squat,
            // 9 and 23 May 2027. The HYROX on 26 June 2027 and its priority are invented too.
            halfMarathons = listOf(69, 83),
            full = true,
        )

    private val beginner = GymProgramme.Experience.BEGINNER
    private val middle = GymProgramme.Experience.INTERMEDIATE
    private val advanced = GymProgramme.Experience.EXPERIENCED

    private val athletes =
        listOf(
            Athlete("First race, beginner, 12 weeks", 12, 3, 45, beginner, HyroxExperience.FIRST),
            Athlete("Intermediate, 8 weeks", 8, 3, 60, middle, HyroxExperience.SOME, full = true),
            Athlete(
                "Experienced, 16 weeks",
                16,
                4,
                75,
                advanced,
                HyroxExperience.EXPERIENCED,
                HyroxDivision.MEN_PRO,
                share = .8,
                full = true,
                target = 4500,
            ),
            Athlete(
                "Running first, 12 weeks",
                12,
                2,
                45,
                middle,
                HyroxExperience.FIRST,
                km = 50.0,
                qualityRuns = true,
            ),
            Athlete(
                "Strength first, 12 weeks",
                12,
                4,
                60,
                advanced,
                HyroxExperience.SOME,
                HyroxDivision.MEN,
                km = 5.0,
                share = .9,
                before = 8,
            ),
            Athlete(
                "Functional fitness, 10 weeks",
                10,
                4,
                60,
                middle,
                HyroxExperience.SOME,
                HyroxDivision.WOMEN_PRO,
                km = 15.0,
                share = .75,
                before = 6,
                full = true,
            ),
            Athlete(
                "Home equipment only, 12 weeks",
                12,
                3,
                45,
                middle,
                HyroxExperience.FIRST,
                kit = home,
            ),
            Athlete("Short preparation, 4 weeks", 4, 3, 60, middle, HyroxExperience.FIRST),
            Athlete("Long preparation, 24 weeks", 24, 3, 60, middle, HyroxExperience.FIRST),
            Athlete(
                "Short sessions, 20 minutes",
                12,
                3,
                20,
                middle,
                HyroxExperience.FIRST,
                HyroxDivision.DOUBLES_WOMEN,
                priority = RacePriority.B,
            ),
            Athlete(
                "Squat goal, 12 weeks",
                12,
                3,
                60,
                middle,
                HyroxExperience.SOME,
                HyroxDivision.MEN,
                goal = squat,
            ),
            Athlete(
                "Weeks 4 to 6 missed",
                12,
                3,
                60,
                middle,
                HyroxExperience.SOME,
                missed = setOf(3, 4, 5),
            ),
            Athlete(
                "Very hard weeks 5 and 6, tired in week 7",
                12,
                3,
                60,
                middle,
                HyroxExperience.SOME,
                hard = setOf(4, 5),
                tired = setOf(6),
                full = true,
            ),
            owner,
        )

    private class Done(
        val week: Int,
        val date: LocalDate,
        val before: Long,
        val phase: HyroxPhase?,
        val workout: StrengthProgramme.Workout,
        val planned: Boolean,
        val record: StrengthSession?,
    ) {
        val definition = workout.definition()
        val hyrox = definition.isHyrox
        val block = definition.structure()?.blocks?.firstOrNull { it.purpose.hyrox }
        val slots = block?.let { b -> definition.slots().filter { it.id() in b.slotIds } }.orEmpty()

        fun amount(slot: GymWorkoutDefinition.Slot) =
            (slot.target()!!.metres() ?: slot.target()!!.minimumReps()?.toDouble() ?: 0.0) *
                slot.target()!!.sets()

        val run = slots.filter { RunSegment.matches(it.exercise().id()) }.sumOf(::amount)
        val stations = slots.mapNotNull { HyroxStation.of(it.exercise().id()) }.distinct()
    }

    private class Preparation(
        val athlete: Athlete,
        val race: SeasonRace,
        val sessions: List<Done>,
        val history: List<StrengthSession>,
        val notes: Set<String>,
        val halves: Set<LocalDate>,
        val demanding: Set<LocalDate>,
    )

    private fun instant(day: LocalDate) = Instants.ofEpochSecond(day.toEpochDay() * 86400 + 64800)

    private fun raceOf(a: Athlete, date: LocalDate = a.start.plusDays(a.weeks * 7L - 2)) =
        SeasonRace(
            "race-$date",
            RaceGoal(
                RaceDistance.HYROX,
                "Invented race",
                date,
                if (a.target == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                a.target?.let(Durations::ofSeconds),
            ),
            a.priority,
            hyrox =
                HyroxRace.starting(a.division)
                    .copy(
                        experience = a.experience,
                        equipment = if (a.kit == null) HyroxStation.entries.toSet() else emptySet(),
                        gymDays = a.days,
                        fullSimulation = a.full,
                    ),
        )

    private fun record(
        a: Athlete,
        w: StrengthProgramme.Workout,
        week: Int,
        details: HyroxRace,
    ): StrengthSession {
        val d = w.definition()
        val share = (a.share + a.gain * week).coerceAtMost(1.0)
        val sets =
            d.slots().map { slot ->
                val t = slot.target()!!
                val station = HyroxStation.of(slot.exercise().id())
                val prescribed = station?.let { details.prescription(it) }
                val metres = t.metres()
                val count = t.sets()
                StrengthSession.ExerciseSets(
                    slot.exercise(),
                    (0 until count).map { n ->
                        val load =
                            when {
                                prescribed?.loadKg != null -> prescribed.loadKg!! * share
                                slot.exercise().id() == a.goal?.exerciseId -> 87.0 + week
                                slot.exercise().measurement().usesLoad() -> 20.0
                                else -> 0.0
                            }
                        val seconds =
                            t.seconds()
                                ?: metres?.let {
                                    (it *
                                            if (RunSegment.matches(slot.exercise().id())) .33
                                            else if (load > 0) 1.6 else .29)
                                        .toLong()
                                        .coerceAtLeast(5)
                                }
                        StrengthSession.SetEntry(
                            "${w.id()}-${slot.id()}-$n",
                            if (metres != null || t.seconds() != null) 0 else t.minimumReps() ?: 0,
                            load,
                            null,
                            false,
                            if (metres == null) seconds else null,
                            metres,
                            null,
                            measures =
                                if (metres == null) null
                                else
                                    SetMeasures(
                                        seconds = seconds,
                                        sledIncluded =
                                            true.takeIf {
                                                station == HyroxStation.SLED_PUSH ||
                                                    station == HyroxStation.SLED_PULL
                                            },
                                    ),
                        )
                    },
                )
            }
        val hard = week in a.hard
        val blocks =
            d.structure()?.blocks.orEmpty().map { b ->
                BlockRecord(
                    b,
                    d.slots().filter { it.id() in b.slotIds },
                    if (hard) BlockOutcome.PARTIAL else BlockOutcome.COMPLETED,
                    1200.0,
                    b.rounds?.let { if (hard) (it - 1).coerceAtLeast(0) else it },
                )
            }
        return StrengthSession(
            w.id(),
            instant(w.date()),
            ZoneOffset.UTC,
            Durations.ofMinutes(w.estimatedMinutes().toLong()),
            if (hard) 10.0 else 7.0,
            null,
            sets,
            blocks,
        )
    }

    private fun follow(a: Athlete): Preparation {
        val race = raceOf(a)
        val kit = a.kit ?: gym
        val halves = a.halfMarathons.map { a.start.plusDays(it) }.toSet()
        val demanding =
            if (!a.qualityRuns) emptySet()
            else
                (0L..a.weeks)
                    .flatMap { w ->
                        listOf(a.start.plusDays(w * 7 + 1), a.start.plusDays(w * 7 + 6))
                    }
                    .filter { day -> halves.none { it.toEpochDay() - day.toEpochDay() in 1..6 } }
                    .toSet()
        val windows =
            halves.associateWith {
                PostRaceRecovery.window(
                        PostRaceRecovery.CompletedRace(
                            it,
                            RaceDistance.HALF_MARATHON,
                            RaceEffort.HARD,
                        )
                    )!!
                    .easyOnlyDays
                    .toLong()
            }
        val goals =
            a.goal?.let {
                StrengthGoalPolicy.of(
                    StrengthGoals(
                        listOf(
                            StrengthGoal(
                                "goal",
                                StrengthGoalKind.LOAD_AND_REPETITIONS,
                                it,
                                StrengthGoal.Priority.PRIMARY,
                                instant(a.start),
                                ZoneOffset.UTC,
                            )
                        )
                    ),
                    emptyList(),
                    instant(a.start),
                    a.start,
                )
            } ?: StrengthGoalPolicy.NONE
        var programme =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "p",
                        instant(a.start),
                        "Gym",
                        StrengthProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            GymProgramme.Priority.BALANCED,
                            a.level,
                            listOf(
                                    DayOfWeek.MONDAY,
                                    DayOfWeek.WEDNESDAY,
                                    DayOfWeek.FRIDAY,
                                    DayOfWeek.SATURDAY,
                                )
                                .take(a.days)
                                .toSet(),
                            a.days,
                            a.minutes,
                            kit,
                        ),
                        a.start,
                        minOf(26, a.weeks + 1),
                        null,
                        PrimaryFocus.HYBRID,
                        demanding,
                        race.date,
                        emptySet(),
                        emptySet(),
                        false,
                        halves.associateWith { 4L },
                        windows.flatMap { (day, n) -> (1..n).map { day.plusDays(it) } }.toSet(),
                        goals,
                    )
                )
        val history = mutableListOf<StrengthSession>()
        // Training before the plan: ordinary workouts, twice a week.
        for (n in 0 until a.before * 2) {
            val w = programme.workouts().first { it.definition().structure() == null }
            val date = a.start.minusDays(3L + n * 3)
            history += record(a, w.copy(id = "earlier-$n", date = date), 0, race.hyrox!!)
        }
        val out = mutableListOf<Done>()
        val notes = linkedSetOf<String>()
        for (week in 0..a.weeks) {
            val monday = a.start.plusWeeks(week.toLong())
            if (race.isAhead(monday)) {
                val result =
                    HyroxProgramme.apply(
                        programme,
                        race,
                        HyroxProgramme.Inputs(
                            instant(monday),
                            monday,
                            history.toList(),
                            a.km,
                            setOfNotNull(a.goal?.exerciseId),
                            demanding,
                            emptySet(),
                            halves,
                            history.map { it.id() }.toSet(),
                            emptySet(),
                            week in a.tired,
                            windows
                                .filter { it.key.toEpochDay() < monday.toEpochDay() }
                                .map { it.key.plusDays(it.value) }
                                .maxByOrNull { it.toEpochDay() },
                        ),
                    )
                programme = result.programme
                notes += result.notes
            }
            for (w in
                programme.workouts().filter {
                    it.date().toEpochDay() - monday.toEpochDay() in 0..6
                }) {
                val made =
                    if (week in a.missed || w.date() == race.date) null
                    else record(a, w, week, race.hyrox!!)
                made?.let { history += it }
                out +=
                    Done(
                        week,
                        w.date(),
                        race.date.toEpochDay() - w.date().toEpochDay(),
                        HyroxPhases.on(
                            w.date(),
                            a.start,
                            race.date,
                            race.hyrox!!.beginner,
                            race.priority,
                        ),
                        w,
                        true,
                        made,
                    )
            }
        }
        return Preparation(a, race, out, history, notes, halves, demanding)
    }

    private fun text(slot: GymWorkoutDefinition.Slot): String {
        val t = slot.target()!!
        val sets = ""
        val task =
            t.metres()?.let { "${it.toInt()} m" }
                ?: t.minimumReps()?.let { "$it" }
                ?: "${t.seconds()} s"
        val load = t.referenceLoadKg()?.let { " at ${it.toInt()} kg" }.orEmpty()
        return "${slot.exercise().name()} $sets$task$load"
    }

    private fun report(p: Preparation) = buildString {
        val a = p.athlete
        val ours = p.sessions.filter { it.hyrox && it.before > 0 }
        append("## ${a.name}\n\n")
        append(
            "${a.weeks} weeks · ${a.division.label} · ${a.days} × ${a.minutes} min · race on ${p.race.date} (${p.race.priority})\n\n"
        )
        p.notes.forEach { append("- $it\n") }
        append(
            "\n| Week | Phase | HYROX work | Strength workouts | Running in workouts |\n|---|---|---|---|---|\n"
        )
        for ((week, rows) in p.sessions.groupBy { it.week }) {
            val h = rows.filter { it.hyrox }
            append(
                "| ${week + 1} | ${rows.firstNotNullOfOrNull { it.phase }?.label ?: "After the race"} | "
            )
            append(
                h.joinToString("<br>") { s ->
                    "**${s.definition.title()}** ${s.workout.estimatedMinutes()} min, ${s.block?.rounds ?: 1} rounds: " +
                        s.slots.joinToString("; ", transform = ::text)
                }
            )
            append(" | ")
            append(
                rows
                    .filter { !it.hyrox }
                    .joinToString("; ") { s ->
                        "${s.definition.slots().sumOf { it.target()!!.sets() }} sets"
                    }
            )
            append(if (rows.any { it.record == null }) " _missed or race day_" else "")
            append(" | ${h.sumOf { it.run }.toInt()} m |\n")
        }
        append(
            "\n${ours.size} HYROX workouts, ${p.sessions.count { !it.hyrox && it.before > 0 }} strength workouts; stations: " +
                HyroxStation.entries.joinToString { s ->
                    "${s.label} ${ours.count { s in it.stations }}"
                } +
                ".\n\n"
        )
    }

    @Test
    fun wholePreparations() {
        val all = athletes.map(::follow)
        File("build/hyrox035").mkdirs()
        File("build/hyrox035/preparations.md").writeText(all.joinToString("", transform = ::report))
        for (p in all) {
            val a = p.athlete
            val name = a.name
            val ours = p.sessions.filter { it.hyrox }
            assertTrue(ours.isNotEmpty(), name)
            assertTrue(ours.none { it.before <= 0 }, "$name: nothing on or after race day")
            for (week in p.sessions.groupBy { it.week }.values) if (week.size > 1)
                assertTrue(week.any { !it.hyrox }, "$name: ordinary strength stays")
            for (s in ours) {
                val at = "$name, week ${s.week + 1}, ${s.definition.title()}"
                val whole = s.block!!.purpose == WorkoutBlock.Purpose.FULL_SIMULATION
                assertTrue(whole || s.workout.estimatedMinutes() <= a.minutes, at)
                assertTrue(s.date.plusDays(1) !in p.demanding, "$at before a demanding run")
                assertTrue(
                    p.halves.none { it.toEpochDay() - s.date.toEpochDay() in 1..2 },
                    "$at just before a half marathon",
                )
                if (
                    p.halves.any { it.toEpochDay() - s.date.toEpochDay() in -7..4 } || s.before <= 4
                )
                    assertEquals("Easy station practice", s.definition.title(), at)
                if (s.before <= 10)
                    assertNotEquals(WorkoutBlock.Purpose.PART_SIMULATION, s.block.purpose, at)
                if (whole) {
                    assertTrue(a.full && s.before in 21..28, at)
                    assertTrue(p.halves.none { it.toEpochDay() - s.date.toEpochDay() in -14..14 })
                }
            }
            assertTrue(
                ours.count { it.block!!.purpose == WorkoutBlock.Purpose.FULL_SIMULATION } <= 1,
                name,
            )
            // No week jumps: running inside workouts grows by at most one step of the plan.
            val runs = ours.groupBy { it.week }.mapValues { (_, w) -> w.maxOf { it.run } }
            val usual =
                ours
                    .filter { it.block!!.purpose == WorkoutBlock.Purpose.RUN_AND_STATIONS }
                    .map { it.run }
                    .filter { it > 0 }
            for ((x, y) in usual.zipWithNext()) assertTrue(
                y <= maxOf(x * 1.7, 1600.0),
                "$name: from $x m to $y m ($runs)",
            )
            // No station waits longer than the others, and work grows during a longer preparation.
            val seen = HyroxStation.entries.map { st -> ours.count { st in it.stations } }
            if (a.kit == null && a.weeks >= 8)
                assertTrue(seen.max() <= seen.min() * 2 + 1, "$name: $seen")
            if (a.kit == null && a.weeks >= 12 && a.minutes >= 45 && a.missed.isEmpty()) {
                fun amount(st: HyroxStation) =
                    ours
                        .filter {
                            it.block!!.purpose != WorkoutBlock.Purpose.FULL_SIMULATION &&
                                st in it.stations
                        }
                        .map { s ->
                            s.slots
                                .first { HyroxStation.of(it.exercise().id()) == st }
                                .target()!!
                                .let { it.metres() ?: it.minimumReps()!!.toDouble() }
                        }
                for (st in HyroxStation.entries) {
                    val rows = amount(st)
                    assertTrue(rows.max() > rows.first(), "$name: ${st.label} never grew: $rows")
                    val steps = rows.map { HyroxDose.ladder(st).indexOf(it.toInt()) }
                    // From the most done so far, as an easier workout in between is no step back.
                    for (n in 1 until steps.size) assertTrue(
                        steps[n] <= steps.take(n).max() + 1,
                        "$name: ${st.label} skipped a step: $rows",
                    )
                }
            }
            // The last week is lighter than the usual one.
            fun load(rows: List<Done>) =
                rows.sumOf { r -> r.definition.slots().sumOf { it.target()!!.sets() } }
            val weeks = p.sessions.filter { it.before > 0 }.groupBy { it.week }
            val normal = weeks.filterKeys { it in 1 until a.weeks - 3 }.values.map(::load)
            if (normal.isNotEmpty())
                assertTrue(load(weeks.getValue(a.weeks - 1)) < normal.average(), "$name: taper")
            if (a.kit == null && a.weeks >= 8 && a.minutes >= 45)
                assertEquals(
                    HyroxStation.entries.toSet(),
                    ours.flatMap { it.stations }.toSet(),
                    "$name: every station gets practice",
                )
            if (a.kit != null) assertTrue(ours.all { it.stations.isEmpty() }, name)
            // A workout is never one exercise again and again, and no simulation comes first.
            for ((n, s) in ours.withIndex()) {
                val exercises =
                    s.slots.map { it.exercise().id() }.filter { !RunSegment.matches(it) }.distinct()
                if (a.minutes >= 45) assertTrue(exercises.size >= 2, "$name: $exercises")
                if (s.block!!.purpose == WorkoutBlock.Purpose.PART_SIMULATION)
                    assertTrue(n >= 4, "$name: a part simulation in workout ${n + 1}")
            }
            a.goal?.let { goal ->
                for ((week, rows) in weeks) assertTrue(
                    rows.any { r ->
                        r.definition.slots().any { it.exercise().id() == goal.exerciseId }
                    },
                    "$name: the goal lift stays in week ${week + 1}",
                )
            }
        }
    }

    /** After missed or very hard weeks the next work is never larger than before them. */
    @Test
    fun badWeeksAreFollowedBySmallerSteps() {
        for (a in athletes.filter { it.missed.isNotEmpty() || it.hard.isNotEmpty() }) {
            val bad = a.missed + a.hard
            val rows =
                follow(a).sessions.filter {
                    it.block?.purpose == WorkoutBlock.Purpose.RUN_AND_STATIONS
                }
            val before = rows.filter { it.week < bad.min() }.maxOfOrNull { it.run } ?: 0.0
            val after = rows.first { it.week > bad.max() }.run
            assertTrue(after <= maxOf(before, 1600.0) * 1.3, "${a.name}: $before then $after")
        }
    }

    /** Two HYROX races: the second plan starts gently and learns from the first race. */
    @Test
    fun aSecondRaceFollowsTheFirst() {
        val a = athletes[1]
        val first = follow(a)
        val done = first.race.copy(state = RaceState.COMPLETED, effort = RaceEffort.HARD)
        val easy = done.date.plusDays(HyroxRecovery.window(done).easyOnlyDays.toLong())
        val second = raceOf(a, done.date.plusWeeks(7))
        val from = done.date.plusDays(2)
        val base =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "next",
                        instant(from),
                        "Gym",
                        StrengthProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            GymProgramme.Priority.BALANCED,
                            a.level,
                            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            3,
                            60,
                            gym,
                        ),
                        from,
                        8,
                        null,
                        PrimaryFocus.HYBRID,
                        emptySet(),
                        second.date,
                        emptySet(),
                        emptySet(),
                        false,
                    )
                )
        val made =
            HyroxProgramme.apply(
                base,
                second,
                HyroxProgramme.Inputs(
                    instant(from),
                    from,
                    first.history,
                    a.km,
                    otherRaces = setOf(done.date),
                    recoverUntil = easy,
                ),
            )
        val rows = made.programme.workouts().filter { it.definition().isHyrox }
        assertTrue(rows.any { it.date().toEpochDay() > easy.toEpochDay() })
        for (w in rows.filter { it.date().toEpochDay() <= easy.toEpochDay() }) assertEquals(
            "Easy station practice",
            w.definition().title(),
        )
    }

    /** Times on a development computer with three years of workouts. A phone is slower. */
    @Test
    fun largeHistoriesStayQuick() {
        val p = follow(athletes[2])
        val history =
            (0 until 25).flatMap { n ->
                p.history.map { s ->
                    s.copy(
                        id = "$n-${s.id()}",
                        startedAt = s.startedAt().minusSeconds(n * 45L * 86400),
                    )
                }
            }
        val today = p.race.date.minusWeeks(6)
        val known =
            history.filter { it.startedAt().getEpochSecond() < instant(today).getEpochSecond() }
        val base = StrengthProgrammeGenerator().generate(requestFor(today, p.race))
        val out = StringBuilder("${known.size} workouts\n")
        fun time(name: String, limit: Long, work: () -> Unit) {
            repeat(5) { work() }
            val times = (1..9).map { kotlin.system.measureNanoTime(work) / 1_000_000.0 }.sorted()
            out.append(
                "$name: ${"%.1f".format(times[4])} ms (slowest ${"%.1f".format(times[8])})\n"
            )
            assertTrue(times[4] < limit, "$name took ${times[4]} ms")
        }
        time("Add or update HYROX workouts", 2000) {
            HyroxProgramme.apply(base, p.race, HyroxProgramme.Inputs(instant(today), today, known))
        }
        time("Assess all stations", 1000) { HyroxAssessment.of(p.race.hyrox!!, known, today) }
        time("Overview", 1000) {
            HyroxProgress.overview(p.race, known, base, emptySet(), today, 20.0, instant(today))
        }
        time("Station bests", 2000) {
            for (station in HyroxStation.entries) HyroxBenchmarks.of(
                station,
                p.race.hyrox!!,
                known,
                instant(today),
            )
        }
        File("build/hyrox035/performance.txt").writeText(out.toString())
    }

    private fun requestFor(day: LocalDate, race: SeasonRace) =
        StrengthProgrammeGenerator.Request(
            "timing",
            instant(day),
            "Gym",
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                advanced,
                setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                3,
                60,
                gym,
            ),
            day,
            7,
            null,
            PrimaryFocus.HYBRID,
            emptySet(),
            race.date,
            emptySet(),
            emptySet(),
            false,
        )
}
