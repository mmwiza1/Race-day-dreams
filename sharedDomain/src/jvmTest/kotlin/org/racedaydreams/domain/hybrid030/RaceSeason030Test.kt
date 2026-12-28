package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*

/**
 * PA26-007: the brief's season scenarios A–H on synthetic athletes. Writes readable plans to
 * `sharedDomain/build/hybrid030/seasons.md`.
 */
class RaceSeason030Test {
    private val prefs =
        CoachingFixtures.prefs(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            long = DayOfWeek.SUNDAY,
        )

    private fun day(m: Int, d: Int) = CalendarDates.of(2027, m, d)

    private fun race(
        id: String,
        distance: RaceDistance,
        date: LocalDate,
        priority: RacePriority,
        state: RaceState = RaceState.UPCOMING,
        effort: RaceEffort = RaceEffort.UNKNOWN,
    ) =
        SeasonRace(
            id,
            RaceGoal(distance, "Race $id", date, GoalMode.FINISH, null),
            priority,
            state,
            effort = effort,
            hyrox =
                if (distance == RaceDistance.HYROX)
                    org.racedaydreams.domain.hyrox.HyroxRace.starting(
                        org.racedaydreams.domain.hyrox.HyroxDivision.WOMEN
                    )
                else null,
        )

    /** 0.35: HYROX races use the same season rules as running races. */
    @Test
    fun hyroxRacesFitTheSameSeason() {
        val start = day(1, 4)
        for ((hyrox, half) in
            listOf(
                day(4, 24) to day(5, 16),
                day(4, 24) to day(4, 11),
                day(5, 29) to day(5, 9),
                day(3, 20) to day(6, 13),
            )) for ((a, b) in
            listOf(
                RacePriority.A to RacePriority.B,
                RacePriority.B to RacePriority.A,
                RacePriority.A to RacePriority.A,
            )) {
            val races =
                listOf(
                    race("hyrox", RaceDistance.HYROX, hyrox, a),
                    race("half", RaceDistance.HALF_MARATHON, half, b),
                )
            val season = RaceSeason(races)
            check(RaceSeasonPlanner.build(request(start, season.races.first()), season).plan, races)
        }
        val only = race("hyrox", RaceDistance.HYROX, day(4, 24), RacePriority.A)
        val plan = RaceSeasonPlanner.build(request(start, only), RaceSeason(listOf(only))).plan
        check(plan, listOf(only))
        // The running stays 10K-like, and is never judged against a finishing time.
        assertTrue(plan.workouts().mapNotNull { it.distanceKm() }.max() <= 14.01)
        val timed =
            RaceGoal(
                RaceDistance.HYROX,
                "",
                only.date,
                GoalMode.TARGET_TIME,
                Durations.ofSeconds(4000),
            )
        val text = PlanFeasibility.assess(plan, timed, prefs)!!
        assertFalse("race time" in (text.reasons() + text.headline()).joinToString())
    }

    private fun request(
        start: LocalDate,
        first: SeasonRace,
        weekly: Double = 32.0,
        long: Double = 14.0,
        completed: PostRaceRecovery.CompletedRace? = null,
    ) =
        PlanRequest(
            UserProfile(first.goal, prefs, false),
            CoachingFixtures.manual(start, weekly, 4.0, long),
            start,
            emptySet(),
            emptyList(),
            null,
            "BALANCED",
            long,
            completed,
        )

    private fun hard(w: PlannedWorkout) =
        AdaptiveCoaching.isQuality(w.category()) && w.category() != WorkoutCategory.RACE

    /** The invariants every season must hold, whatever the races. */
    private fun check(plan: TrainingPlan, races: List<SeasonRace>) {
        val w = plan.workouts()
        assertEquals(w.size, w.map { it.date() }.toSet().size, "two runs on one day")
        assertEquals(w.size, w.map { it.id() }.toSet().size, "duplicate ids")
        assertEquals(
            races.map { it.date to it.distance.kilometres() }.sortedBy { it.first.toEpochDay() },
            w.filter { it.category() == WorkoutCategory.RACE }
                .map { it.date() to it.distanceKm()!! },
        )
        for ((a, b) in plan.phases().zipWithNext()) assertTrue(
            a.endDate().toEpochDay() < b.startDate().toEpochDay(),
            "overlapping phases",
        )
        for ((_, week) in
            w.groupBy { it.date().toEpochDay() - it.date().getDayOfWeek().getValue() }) assertTrue(
            week.size <= prefs.runsPerWeek()
        )
        for (r in races) {
            val window = PostRaceRecovery.window(r.distance)!!
            for (x in w) {
                val since = x.date().toEpochDay() - r.date.toEpochDay()
                if (since in 1..window.noHardDays.toLong())
                    assertFalse(hard(x), "${x.date()} hard after ${r.id}")
                if (
                    since in 1..window.easyOnlyDays.toLong() && x.category() != WorkoutCategory.RACE
                )
                    assertTrue((x.distanceKm() ?: 0.0) <= window.easyCapKm + .01)
                if (since in -2..-1)
                    assertFalse(
                        hard(x) || x.category() == WorkoutCategory.LONG_RUN,
                        "${x.date()} before ${r.id}",
                    )
            }
        }
    }

    private val report = StringBuilder()

    private fun show(
        title: String,
        plan: TrainingPlan,
        roles: Map<String, *>,
        from: LocalDate? = null,
    ) {
        report.appendLine(
            "## $title\n\nRoles: ${roles.entries.joinToString { "${it.key} ${it.value}" }}\n\n| Week from | Runs |\n| --- | --- |"
        )
        plan
            .workouts()
            .filter { from == null || it.date().toEpochDay() >= from.toEpochDay() }
            .groupBy { it.date().minusDays(it.date().getDayOfWeek().getValue() - 1L) }
            .forEach { (m, ws) ->
                report.appendLine(
                    "| $m | ${ws.joinToString("; ") { "${it.date().getDayOfWeek().name.take(3)} ${it.category().name.lowercase().replace('_', ' ')} ${it.distanceKm() ?: "${it.duration()!!.getSeconds() / 60} min"}" }} |"
                )
            }
        report.appendLine()
    }

    @Test
    fun scenarios() {
        val start = day(2, 1)
        // A: three half marathons.
        val a =
            listOf(
                race("9 May", RaceDistance.HALF_MARATHON, day(5, 9), RacePriority.B),
                race("16 May", RaceDistance.HALF_MARATHON, day(5, 16), RacePriority.A),
                race("30 May", RaceDistance.HALF_MARATHON, day(5, 30), RacePriority.B),
            )
        val seasonA = RaceSeason(a)
        val planA = RaceSeasonPlanner.build(request(start, a[1]), seasonA)
        check(planA.plan, a)
        assertEquals(RaceSeasonPlanner.Role.WITHIN_TRAINING, planA.roles["9 May"])
        assertEquals(RaceSeasonPlanner.Role.KEY, planA.roles["16 May"])
        assertEquals(RaceSeasonPlanner.Role.KEY_AFTER_RECOVERY, planA.roles["30 May"])
        // Between the second and third race: no long build and nothing hard.
        val between =
            planA.plan.workouts().filter {
                it.date().toEpochDay() in day(5, 10).toEpochDay()..day(5, 29).toEpochDay() &&
                    it.category() != WorkoutCategory.RACE
            }
        assertTrue(between.isNotEmpty() && between.none(::hard))
        assertTrue(between.all { (it.distanceKm() ?: 0.0) <= 12.0 })
        assertEquals("16 May", seasonA.primary(start)!!.id)
        assertEquals(2, RaceSeasonPlanner.conflicts(seasonA, start).size)
        assertTrue(RaceSeasonPlanner.conflicts(seasonA, start).first().inRecovery)
        val monthApart =
            listOf(
                race("first", RaceDistance.HALF_MARATHON, day(5, 9), RacePriority.A),
                race("second", RaceDistance.HALF_MARATHON, day(6, 6), RacePriority.B),
            )
        assertFalse(RaceSeasonPlanner.conflicts(RaceSeason(monthApart), start).single().inRecovery)
        show(
            "A. Three half marathons: 9 May (B), 16 May (A), 30 May (B)",
            planA.plan,
            planA.roles,
            day(4, 12),
        )

        // B: marathon with tune-ups keeps the 0.27 marathon phase.
        val marathon = race("marathon", RaceDistance.MARATHON, day(6, 6), RacePriority.A)
        val b =
            listOf(
                race("10K", RaceDistance.TEN_K, day(3, 21), RacePriority.C),
                race("half", RaceDistance.HALF_MARATHON, day(4, 25), RacePriority.B),
                marathon,
            )
        val alone =
            RaceSeasonPlanner.build(
                request(start, marathon, 45.0, 20.0),
                RaceSeason(listOf(marathon)),
            )
        val planB = RaceSeasonPlanner.build(request(start, marathon, 45.0, 20.0), RaceSeason(b))
        check(planB.plan, b)
        assertEquals(
            OriginalTrainingPlanGenerator().generate(request(start, marathon, 45.0, 20.0)),
            alone.plan,
        )
        assertEquals(alone.plan.phases(), planB.plan.phases())
        fun pace(p: TrainingPlan) =
            p.workouts().count { it.category() == WorkoutCategory.RACE_PACE_RUN }
        assertTrue(
            pace(alone.plan) - pace(planB.plan) <= 2,
            "${pace(alone.plan)} vs ${pace(planB.plan)}",
        )
        // Training away from the tune-ups is untouched. Since 0.37 running returns in steps in the
        // four weeks after a race: easy and long runs may be shorter, never longer or harder.
        val later =
            planB.plan.workouts().filter {
                it.date().toEpochDay() > day(5, 6).toEpochDay() &&
                    it.category() != WorkoutCategory.RACE
            }
        val usual = alone.plan.workouts().associateBy { it.date() }
        for (w in later) {
            val planned = usual.getValue(w.date())
            if (w == planned) continue
            assertTrue(w.date().toEpochDay() <= day(5, 30).toEpochDay(), "${w.date()}")
            assertEquals(planned.category(), w.category())
            assertTrue(w.category() in setOf(WorkoutCategory.EASY_RUN, WorkoutCategory.LONG_RUN))
            assertTrue(w.distanceKm()!! < planned.distanceKm()!!)
        }
        assertTrue(later.any { it == usual[it.date()] })
        show("B. Marathon (A) with a 10K (C) and a half marathon (B)", planB.plan, planB.roles)

        // C: well separated main races each get a build.
        val c =
            listOf(
                race("spring", RaceDistance.HALF_MARATHON, day(5, 2), RacePriority.A),
                race("autumn", RaceDistance.HALF_MARATHON, day(9, 26), RacePriority.A),
            )
        val planC = RaceSeasonPlanner.build(request(start, c[0]), RaceSeason(c))
        check(planC.plan, c)
        assertTrue(planC.roles.values.all { it == RaceSeasonPlanner.Role.KEY })
        assertTrue(RaceSeasonPlanner.conflicts(RaceSeason(c), start).isEmpty())
        assertTrue(
            planC.plan.workouts().any {
                hard(it) && it.date().toEpochDay() > day(6, 1).toEpochDay()
            }
        )
        val firstPeak = weekKm(planC.plan, day(2, 1), day(5, 2))
        val restart = weekKm(planC.plan, day(5, 31), day(6, 7))
        assertTrue(restart <= firstPeak, "$restart > $firstPeak")
        show("C. Two well-separated main half marathons", planC.plan, planC.roles, day(4, 26))

        // D: conflicting main races stay as the runner set them and are explained.
        val d =
            listOf(
                race("one", RaceDistance.MARATHON, day(5, 9), RacePriority.A),
                race("two", RaceDistance.MARATHON, day(5, 30), RacePriority.A),
            )
        val planD = RaceSeasonPlanner.build(request(start, d[0], 45.0, 20.0), RaceSeason(d))
        check(planD.plan, d)
        val conflict = RaceSeasonPlanner.conflicts(RaceSeason(d), start).single()
        assertTrue(conflict.alternatives.size >= 2)
        show("D. Two main marathons three weeks apart", planD.plan, planD.roles, day(4, 26))

        // E: a secondary race added mid-programme keeps every other session.
        val main = race("main", RaceDistance.HALF_MARATHON, day(5, 30), RacePriority.A)
        val original = RaceSeasonPlanner.build(request(start, main), RaceSeason(listOf(main))).plan
        val added = race("added", RaceDistance.TEN_K, day(4, 18), RacePriority.C)
        val seasonE = RaceSeason(listOf(main, added))
        assertFalse(RaceSeasonPlanner.matches(original, seasonE, day(3, 20)))
        val withAdded = RaceSeasonPlanner.adjust(original, seasonE, prefs, day(3, 20))!!
        check(withAdded, seasonE.races)
        assertTrue(RaceSeasonPlanner.matches(withAdded, seasonE, day(3, 20)))
        assertEquals(original.id(), withAdded.id())
        for (w in withAdded.workouts()) if (
            w.date().toEpochDay() !in day(4, 12).toEpochDay()..day(4, 23).toEpochDay()
        )
            assertTrue(w in original.workouts(), "${w.date()} changed")
        show(
            "E. A 10K (C) added to a half-marathon programme already under way",
            withAdded,
            mapOf("main" to "KEY", "added" to "WITHIN_TRAINING"),
            day(4, 5),
        )

        // F: cancelling or moving a race leaves the others.
        val cancelled = RaceSeason(listOf(main, added.copy(state = RaceState.CANCELLED)))
        assertEquals(listOf("main"), cancelled.ahead(start).map { it.id })
        assertFalse(RaceSeasonPlanner.matches(withAdded, cancelled, day(3, 20)))
        assertTrue(RaceSeasonPlanner.matches(original, cancelled, day(3, 20)))
        val without = RaceSeasonPlanner.adjust(withAdded, cancelled, prefs, day(3, 20))!!
        assertTrue(RaceSeasonPlanner.matches(without, cancelled, day(3, 20)))
        // Losing or gaining a race the programme builds towards needs a rebuild instead.
        for (races in
            listOf(
                listOf(main.copy(state = RaceState.CANCELLED), added),
                listOf(main, race("later", RaceDistance.TEN_K, day(8, 1), RacePriority.A)),
            )) assertNull(RaceSeasonPlanner.adjust(withAdded, RaceSeason(races), prefs, day(3, 20)))
        val moved =
            RaceSeason(
                listOf(
                    main,
                    added.copy(
                        goal =
                            RaceGoal(
                                RaceDistance.TEN_K,
                                "Race added",
                                day(4, 25),
                                GoalMode.FINISH,
                                null,
                            )
                    ),
                )
            )
        assertFalse(RaceSeasonPlanner.matches(withAdded, moved, day(3, 20)))

        // G: a passed race is unresolved, never completed; missed needs no recovery.
        val today = day(4, 20)
        val g = RaceSeason(listOf(main, added))
        assertEquals(listOf("added"), g.unresolved(today).map { it.id })
        assertFalse(PostRaceRecovery.recent(g, emptyList(), today)!!.confirmed)
        for (state in listOf(RaceState.MISSED, RaceState.CANCELLED)) assertNull(
            PostRaceRecovery.recent(
                RaceSeason(listOf(main, added.copy(state = state))),
                emptyList(),
                today,
            )
        )

        // H: a much harder race than expected extends recovery and only ever eases the plan.
        val half = race("tune", RaceDistance.HALF_MARATHON, day(4, 18), RacePriority.B)
        val planH =
            RaceSeasonPlanner.build(request(start, main), RaceSeason(listOf(half, main))).plan
        val after =
            RaceSeasonPlanner.afterRace(
                planH,
                half.copy(state = RaceState.COMPLETED, effort = RaceEffort.VERY_HARD),
            )
        for ((x, y) in planH.workouts().zip(after.workouts())) {
            assertTrue((y.distanceKm() ?: 0.0) <= (x.distanceKm() ?: 0.0))
            assertTrue(!hard(y) || hard(x))
            if (y.date().toEpochDay() in day(4, 19).toEpochDay()..day(5, 1).toEpochDay())
                assertFalse(hard(y))
        }
        show(
            "H. B half marathon reported harder than expected",
            after,
            mapOf("tune" to "WITHIN_TRAINING", "main" to "KEY"),
            day(4, 12),
        )
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/seasons.md")
            .writeText(
                "# Season scenarios\n\nSynthetic athletes, production planner. Distances in km.\n\n$report"
            )
    }

    private fun weekKm(p: TrainingPlan, from: LocalDate, until: LocalDate) =
        p.workouts()
            .filter {
                it.category() != WorkoutCategory.RACE &&
                    it.date().toEpochDay() in from.toEpochDay() until until.toEpochDay()
            }
            .groupBy { it.date().toEpochDay() - it.date().getDayOfWeek().getValue() }
            .values
            .maxOf { w -> w.sumOf { it.distanceKm() ?: 0.0 } }

    @Test
    fun everyRacePairingHoldsTheInvariants() {
        val start = day(2, 1)
        val distances =
            listOf(
                RaceDistance.FIVE_K,
                RaceDistance.TEN_K,
                RaceDistance.HALF_MARATHON,
                RaceDistance.MARATHON,
            )
        for (d1 in distances) for (d2 in distances) for (gap in
            listOf(1, 7, 14, 21, 28, 42, 70, 140)) for (p1 in RacePriority.entries) for (p2 in
            listOf(RacePriority.A, RacePriority.C)) {
            val races =
                listOf(
                    race("a", d1, day(4, 25), p1),
                    race("b", d2, day(4, 25).plusDays(gap.toLong()), p2),
                )
            for ((km, long) in listOf(32.0 to 14.0, 5.0 to 2.0)) {
                val plan =
                    RaceSeasonPlanner.build(request(start, races[1], km, long), RaceSeason(races))
                        .plan
                try {
                    check(plan, races)
                } catch (e: Throwable) {
                    throw AssertionError("$d1/$p1 $d2/$p2 gap $gap km $km: ${e.message}", e)
                }
            }
        }
    }
}
