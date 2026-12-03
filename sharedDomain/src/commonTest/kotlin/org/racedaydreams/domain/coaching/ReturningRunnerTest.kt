package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.coaching.CoachingFixtures.allDays
import org.racedaydreams.domain.time.*

/**
 * Part 2: returning runners restart from current, not historical, volume. Original defect
 * (independent engineering audit): 8 weeks at about 60 km, longest 20 km, about 20 days without
 * running and one 3 km comeback run produced a first week of about 60 km and a 20 km long run.
 */
class ReturningRunnerTest {
    // History always ends on a Sunday; the plan starts [gap + 1] days later.
    private val lastSunday = CalendarDates.of(2026, 12, 13)

    private fun days(vararg names: String) =
        names.map { n -> allDays.first { it.name.startsWith(n) } }.toSet()

    private fun half(
        start: LocalDate,
        running: Set<DayOfWeek> = days("MO", "TU", "TH", "SA", "SU"),
        long: DayOfWeek = DayOfWeek.SUNDAY,
        gym: Set<DayOfWeek> = emptySet(),
        frequency: Int = minOf(5, running.size),
    ) =
        CoachingFixtures.profile(
            RaceDistance.HALF_MARATHON,
            start.plusWeeks(24),
            CoachingFixtures.prefs(running, frequency, long, TrainingStrategy.BALANCED, gym),
        )

    /** The first complete Monday–Sunday week of the plan: total and long run. */
    private fun firstFullWeek(plan: TrainingPlan): Pair<Double, Double> {
        val monday =
            plan.startDate().let { d ->
                if (d.getDayOfWeek() == DayOfWeek.MONDAY) d
                else d.plusDays((8 - d.getDayOfWeek().getValue()).toLong())
            }
        val week =
            plan.workouts().filter {
                it.date().toEpochDay() in monday.toEpochDay()..monday.plusDays(6).toEpochDay() &&
                    it.category() != WorkoutCategory.RACE
            }
        return week.sumOf { it.distanceKm() ?: 0.0 } to
            (week
                .filter { it.category() == WorkoutCategory.LONG_RUN }
                .maxOfOrNull { it.distanceKm()!! } ?: 0.0)
    }

    private fun scenario(gap: Int, comeback: List<Pair<Int, Double>> = listOf(1 to 3.0)) =
        lastSunday.plusDays(gap.toLong() + 1).let { start ->
            val history =
                CoachingFixtures.history(
                    lastSunday,
                    8,
                    60.0,
                    20.0,
                    comeback.map { (before, km) -> start.minusDays(before.toLong()) to km },
                )
            start to CoachingFixtures.derive(start, history)
        }

    @Test
    fun theOriginalAuditScenarioRestartsBelowHistoricalMileageAndRebuilds() {
        val (start, baseline) = scenario(20)
        assertEquals(60.0, baseline.weeklyDistanceKm()!!, 0.01)
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        val (week, long) = firstFullWeek(plan)
        // Was 63 km and a 21 km long run.
        assertTrue(week in 33.0..42.0, "first week $week")
        assertTrue(long in 11.0..14.5, "first long run $long")
        // It rebuilds with bounded growth and keeps the earlier level as the target.
        val weeks = CoachingFixtures.weeks(plan).drop(1)
        for (i in 1 until 6) if (i % 4 != 3)
            assertTrue(weeks[i].first <= weeks[i - 1].first * 1.1 + 0.6)
        assertTrue(weeks.maxOf { it.first } >= 60.0, "${weeks.map { it.first }}")
        // Quality stays off while returning, as before.
        val firstWeeks =
            plan.workouts().filter { it.date().toEpochDay() < start.plusDays(21).toEpochDay() }
        assertTrue(firstWeeks.all { it.category() in CoachingFixtures.easy })
        // The plan says why, and how to correct missing records.
        val note = plan.workouts().first().note()!!
        assertTrue(
            note.contains(
                "You averaged about 60.0 km a week before 20 days without a recorded run"
            ),
            note,
        )
        assertTrue(note.contains("earlier level stays the target"))
        assertTrue(note.contains("If you kept running without recording it"))
    }

    @Test
    fun interruptionLengthSetsHowFarThePlanRestarts() {
        val consistent = scenario(0, emptyList())
        val active =
            firstFullWeek(
                CoachingFixtures.generate(
                    half(consistent.first),
                    consistent.second,
                    consistent.first,
                )
            )
        assertTrue(active.first >= 60.0, "consistently active: ${active.first}")
        assertTrue(
            CoachingFixtures.generate(half(consistent.first), consistent.second, consistent.first)
                .workouts()
                .none { it.note()!!.contains("days without a recorded run") }
        )
        fun first(gap: Int) =
            scenario(gap).let { (s, b) ->
                firstFullWeek(CoachingFixtures.generate(half(s), b, s)).first
            }
        // Short interruption (under two weeks): unchanged.
        assertTrue(first(9) >= 60.0, "${first(9)}")
        // Two and three weeks: about 60% of 60 km (a mid-week start adds the first growth step).
        assertTrue(first(15) in 30.0..42.0, "${first(15)}")
        assertTrue(first(21) in 30.0..42.0, "${first(21)}")
        // Four weeks: about 50%.
        assertTrue(first(29) in 28.0..35.0, "${first(29)}")
        // Eight weeks with one run since: about 35%.
        val eight = first(57)
        assertTrue(eight in 19.0..25.0, "$eight")
        // The restart itself (independent of which weekday the plan begins) falls with the
        // length of the interruption.
        fun restart(gap: Int) =
            scenario(gap).let { (st, b) ->
                Regex("restarts at about ([0-9.]+) km")
                    .find(CoachingFixtures.generate(half(st), b, st).workouts().first().note()!!)!!
                    .groupValues[1]
                    .toDouble()
            }
        assertTrue(
            restart(57) < restart(29) && restart(29) < restart(21),
            "${restart(57)} ${restart(29)} ${restart(21)}",
        )
        assertEquals(
            listOf(1.0, .6, .6, .5, .5, .35),
            listOf(13L, 14L, 27L, 28L, 55L, 56L).map { ReturningRunner.fraction(it) },
        )
    }

    @Test
    fun noRunsSinceTheBreakAlsoCountsAsAnInterruption() {
        // 16 days without a recorded run up to the plan's start, and no comeback run yet.
        val (start, baseline) = scenario(16, emptyList())
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        assertTrue(firstFullWeek(plan).first in 33.0..42.0, "${firstFullWeek(plan)}")
        assertTrue(plan.workouts().first().note()!!.contains("16 days without a recorded run"))
        // Longer silences without a comeback run are stale history: short run/walk sessions,
        // as before (missing evidence is never turned into a mileage prescription).
        val (stale, old) = scenario(30, emptyList())
        assertTrue(
            CoachingFixtures.generate(half(stale), old, stale).workouts().all {
                it.distanceKm() == null || it.category() == WorkoutCategory.RACE
            }
        )
    }

    @Test
    fun aSingleComebackRunCannotRestoreHistoricalMileageButRecentWeeksAreCounted() {
        val single = scenario(21, listOf(2 to 3.0))
        val singleWeek =
            firstFullWeek(
                    CoachingFixtures.generate(half(single.first), single.second, single.first)
                )
                .first
        assertTrue(singleWeek < 42.0, "$singleWeek")
        // A complete week of running since the break (five runs, 45 km) raises the restart.
        val since = lastSunday.plusDays(22) // the Monday after 21 days without a run
        val start = since.plusDays(7)
        val comeback = listOf(0, 1, 3, 5, 6).map { since.plusDays(it.toLong()) to 9.0 }
        val history = CoachingFixtures.history(lastSunday, 8, 60.0, 20.0, comeback)
        val baseline = CoachingFixtures.derive(start, history)
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        val week = firstFullWeek(plan).first
        assertTrue(week in 44.0..52.0, "$week")
        assertTrue(
            plan.workouts().first().note()!!.contains("your one complete week of running since")
        )
    }

    @Test
    fun fewerAvailableDaysScaleTheRestartToo() {
        val (start, baseline) = scenario(21)
        val three =
            firstFullWeek(
                    CoachingFixtures.generate(half(start, days("TU", "TH", "SU")), baseline, start)
                )
                .first
        // 60 km on five runs, now three: 36 km, then 60% of that.
        assertTrue(three in 19.0..26.0, "$three")
    }

    @Test
    fun aRecentlyReviewedManualBaselineIsTheRunnersOwnCurrentNumber() {
        val (start, recorded) = scenario(21)
        val manual =
            org.racedaydreams.domain.baseline.BaselineEngine.applyManualOverlay(
                recorded,
                org.racedaydreams.domain.baseline.ManualBaselineInput(
                    55.0,
                    5.0,
                    18.0,
                    null,
                    null,
                    null,
                    null,
                    8,
                ),
                CoachingFixtures.instant(start.minusDays(2), 0),
            )
        val week = firstFullWeek(CoachingFixtures.generate(half(start), manual, start)).first
        assertTrue(week >= 55.0, "$week")
    }

    @Test
    fun incompleteGpsRecordingsAreRunningNotInactivity() {
        // The break is filled by runs whose GPS was partial or time only: the athlete ran, so
        // there is no interruption, and their missing distance is not counted as zero.
        val start = lastSunday.plusDays(22)
        val partial =
            RecordingQuality(
                RecordingQualityLevel.PARTIAL,
                2000.0,
                3_000_000,
                5_000,
                600_000,
                2_400_000,
                2_400_000,
                false,
            )
        val timeOnly =
            RecordingQuality(
                RecordingQualityLevel.TIME_ONLY,
                null,
                3_000_000,
                3_000_000,
                0,
                0,
                0,
                false,
            )
        val history =
            CoachingFixtures.history(lastSunday, 8, 60.0, 20.0) +
                listOf(
                    CoachingFixtures.run(lastSunday.plusDays(4), null, 50, "rdd", "rdd:a", partial),
                    CoachingFixtures.run(
                        lastSunday.plusDays(9),
                        null,
                        50,
                        "rdd",
                        "rdd:b",
                        timeOnly,
                    ),
                    CoachingFixtures.run(
                        lastSunday.plusDays(14),
                        null,
                        50,
                        "rdd",
                        "rdd:c",
                        partial,
                    ),
                    CoachingFixtures.run(lastSunday.plusDays(19), null, 50, "rdd", "rdd:d", partial),
                )
        val baseline = CoachingFixtures.derive(start, history)
        assertTrue(baseline.gaps().none { it.daysWithoutRecordedRun() >= 14 }, "${baseline.gaps()}")
        // Weeks containing an incomplete recording have unknown distance, so they do not drag
        // the weekly average down to a false low.
        assertTrue(baseline.weeklyDistanceKm()!! >= 59.0, "${baseline.weeklyDistanceKm()}")
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        assertTrue(plan.workouts().none { it.note()!!.contains("days without a recorded run") })
    }

    @Test
    fun aReconciledDuplicateDoesNotInflateVolume() {
        // Each long run was also imported by a second app: counted once.
        val start = lastSunday.plusDays(1)
        val history = CoachingFixtures.history(lastSunday, 8, 60.0, 20.0)
        val mirrors =
            history
                .filter { it.distanceMetres()!! >= 20000.0 }
                .map {
                    CoachingFixtures.run(
                        CalendarDates.atOffset(it.start(), Offsets.ofTotalSeconds(0)),
                        20.0,
                        120,
                        "apple-health",
                        "apple-health:${it.id()}",
                    )
                }
        val baseline = CoachingFixtures.derive(start, history + mirrors)
        assertEquals(60.0, baseline.weeklyDistanceKm()!!, 0.01)
    }

    @Test
    fun unknownHistoryStaysARunWalkStartNotAMileagePrescription() {
        val start = lastSunday.plusDays(1)
        val baseline = CoachingFixtures.derive(start, emptyList())
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        assertTrue(
            plan
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .all { it.distanceKm() == null }
        )
    }

    @Test
    fun theReturningHybridAthleteRebuildsWithoutLosingHalfMarathonAmbition() {
        // Sub-two-hour half, about three weeks away from running, three gym days; Monday long
        // run and Thursday at first (two days), then a flexible Saturday added (three days).
        val start = lastSunday.plusDays(22)
        val comeback = listOf(start.minusDays(2) to 4.0)
        val history = CoachingFixtures.history(lastSunday, 8, 32.0, 14.0, comeback, runsPerWeek = 3)
        val baseline = CoachingFixtures.derive(start, history)
        val gym = days("TU", "WE", "FR")
        fun profile(running: Set<DayOfWeek>) =
            UserProfile(
                RaceGoal(
                    RaceDistance.HALF_MARATHON,
                    "Athlete's race",
                    start.plusWeeks(20),
                    GoalMode.TARGET_TIME,
                    Durations.ofMinutes(119),
                ),
                CoachingFixtures.prefs(
                    running,
                    running.size,
                    DayOfWeek.MONDAY,
                    TrainingStrategy.BALANCED,
                    gym,
                ),
                false,
            )
        val two = CoachingFixtures.generate(profile(days("MO", "TH")), baseline, start)
        val three = CoachingFixtures.generate(profile(days("MO", "TH", "SA")), baseline, start)
        for (plan in listOf(two, three)) {
            val (week, long) = firstFullWeek(plan)
            // About 60% of the earlier week (fewer days scale it further).
            assertTrue(week in 8.0..22.0, "$week")
            assertTrue(long in 6.0..10.0, "$long")
            assertTrue(plan.workouts().first().note()!!.contains("days without a recorded run"))
            // Historical ability remains the target: the plan builds beyond the restart.
            assertTrue(CoachingFixtures.weeks(plan).maxOf { it.first } > week * 1.4)
            // Long runs stay on Monday where possible; demanding runs stay two days apart.
            val longs = plan.workouts().filter { it.category() == WorkoutCategory.LONG_RUN }
            assertTrue(
                longs.count { it.date().getDayOfWeek() == DayOfWeek.MONDAY } >= longs.size * 0.8
            )
        }
        // Part 3 (owner decision): two running days can hold a controlled session every other
        // week once the returning weeks are over, because this runner was established and
        // consistent before the break. Three days: one a week. Never on the long-run Monday.
        val twoSessions = two.workouts().filter { it.category() !in CoachingFixtures.easy }
        assertTrue(twoSessions.isNotEmpty())
        assertTrue(twoSessions.all { it.date().toEpochDay() - start.toEpochDay() >= 14 })
        val twoWeeks = twoSessions.map { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
        for (i in 1 until twoWeeks.size) assertTrue(twoWeeks[i] - twoWeeks[i - 1] >= 2)
        assertTrue(CoachingFixtures.quality(three) > 0)
        assertTrue(
            three
                .workouts()
                .filter { it.category() !in CoachingFixtures.easy }
                .all {
                    it.date().getDayOfWeek() != DayOfWeek.MONDAY &&
                        it.date().toEpochDay() >= start.plusDays(21).toEpochDay()
                }
        )
    }

    @Test
    fun aShortBreakNeitherCutsVolumeNorRemovesSessionsForTheWholePlan() {
        // Nine days without a run leave one empty calendar week. The baseline's consecutive-week
        // count restarts after it; before Part 2 that removed every structured session for the
        // whole 24-week plan.
        val (start, baseline) = scenario(9)
        val plan = CoachingFixtures.generate(half(start), baseline, start)
        assertTrue(firstFullWeek(plan).first >= 60.0)
        assertTrue(CoachingFixtures.quality(plan) >= 15, "${CoachingFixtures.quality(plan)}")
        assertTrue(plan.workouts().none { it.note()!!.contains("days without a recorded run") })
    }
}
