package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.30 review: half marathons on 9 May (B), 16 May (A) and 30 May (B) for athletes who arrive at
 * about 22, 32 and 43 km a week, from recorded histories rather than a stated baseline. Writes
 * `sharedDomain/build/hybrid030/season-review.md`.
 */
class SeasonReview030Test {
    private data class Athlete(
        val name: String,
        val experience: GymProgramme.Experience,
        val weekly: Double,
        val long: Double,
        val runs: Int,
    )

    private val athletes =
        listOf(
            Athlete("22 km a week", GymProgramme.Experience.BEGINNER, 22.0, 9.0, 3),
            Athlete("32 km a week", GymProgramme.Experience.INTERMEDIATE, 32.0, 14.0, 4),
            Athlete("43 km a week", GymProgramme.Experience.EXPERIENCED, 43.0, 17.0, 4),
        )
    private val start = day(2, 1)

    private fun day(m: Int, d: Int) = CalendarDates.of(2027, m, d)

    private fun half(id: String, date: LocalDate, priority: RacePriority) =
        SeasonRace(
            id,
            RaceGoal(RaceDistance.HALF_MARATHON, "Race $id", date, GoalMode.FINISH, null),
            priority,
        )

    private val races =
        listOf(
            half("9 May", day(5, 9), RacePriority.B),
            half("16 May", day(5, 16), RacePriority.A),
            half("30 May", day(5, 30), RacePriority.B),
        )

    private fun prefs(runs: Int) =
        CoachingFixtures.prefs(
            listOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
                .take(runs)
                .toSet(),
            long = DayOfWeek.SUNDAY,
        )

    private fun plan(a: Athlete, season: List<SeasonRace>): TrainingPlan {
        val history =
            CoachingFixtures.history(day(1, 31), 12, a.weekly, a.long, runsPerWeek = a.runs)
        val request =
            PlanRequest(
                UserProfile(season.first().goal, prefs(a.runs), false),
                CoachingFixtures.derive(start, history),
                start,
                emptySet(),
                emptyList(),
                null,
                "BALANCED",
                a.long,
                null,
            )
        return RaceSeasonPlanner.build(request, RaceSeason(season)).plan
    }

    private fun strength(a: Athlete, plan: TrainingPlan) =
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
                        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                        2,
                        45,
                        ExerciseMetadata.Equipment.entries.toSet(),
                    ),
                    start,
                    18,
                    null,
                    PrimaryFocus.HYBRID,
                    plan
                        .workouts()
                        .filter { org.racedaydreams.domain.recovery.TrainingRecovery.demanding(it) }
                        .map { it.date() }
                        .toSet(),
                    races[1].date,
                    emptySet(),
                    emptySet(),
                    false,
                    mapOf(races[0].date to 4L, races[2].date to 4L),
                    races.flatMap { r -> (1L..7L).map { r.date.plusDays(it) } }.toSet(),
                )
            )

    private fun monday(d: LocalDate) = d.toEpochDay() - (d.getDayOfWeek().getValue() - 1)

    private fun hard(w: PlannedWorkout) =
        AdaptiveCoaching.isQuality(w.category()) && w.category() != WorkoutCategory.RACE

    @Test
    fun threeCloseHalvesSuitTheRunningEachAthleteActuallyDoes() {
        val report = StringBuilder("# Three half marathons, three athletes\n")
        for (a in athletes) {
            val plan = plan(a, races)
            val alone = plan(a, listOf(races[1]))
            val gym = strength(a, plan)
            val weeks =
                plan
                    .workouts()
                    .groupBy { monday(it.date()) }
                    .toSortedMap()
                    .mapValues { (_, w) ->
                        w.filter { it.category() != WorkoutCategory.RACE }
                            .sumOf { it.distanceKm() ?: 0.0 } to
                            w.filter { it.category() == WorkoutCategory.RACE }
                                .sumOf { it.distanceKm()!! }
                    }
            val usual =
                weeks
                    .filterKeys { it in monday(day(4, 5))..monday(day(4, 26)) }
                    .values
                    .map { it.first }
                    .average()
            val longs = plan.workouts().filter { it.category() == WorkoutCategory.LONG_RUN }
            report.append(
                "\n## ${a.name}\n\n${a.experience.name.lowercase()}; 12 recorded weeks of ${a.weekly} km over ${a.runs} runs, longest ${a.long} km; available ${a.runs} days, long run Sunday; aim: finish. Longest planned run ${longs.maxOf { it.distanceKm()!! }} km; usual week in April ${"%.1f".format(usual)} km.\n\n| Week from | Training km | Race km | Total | Of usual | Runs | Strength (day: hard sets) |\n| --- | --- | --- | --- | --- | --- | --- |\n"
            )
            for ((m, w) in weeks) if (m >= monday(day(4, 19))) {
                val from = CalendarDates.of(1970, 1, 1).plusDays(m)
                val runs =
                    plan
                        .workouts()
                        .filter { monday(it.date()) == m }
                        .joinToString("; ") {
                            "${it.date().getDayOfWeek().name.take(3)} ${it.category().name.lowercase().replace('_', ' ')} ${it.distanceKm()}"
                        }
                val lifts =
                    gym.workouts()
                        .filter { monday(it.date()) == m }
                        .joinToString("; ") { s ->
                            "${s.date().getDayOfWeek().name.take(3)}: ${s.definition().slots().sumOf { it.target()!!.sets() }}"
                        }
                report.append(
                    "| $from | ${"%.1f".format(w.first)} | ${"%.1f".format(w.second)} | ${"%.1f".format(w.first + w.second)} | ${"%.0f%%".format((w.first + w.second) / usual * 100)} | $runs | $lifts |\n"
                )
            }
            File("build/hybrid030").mkdirs()
            File("build/hybrid030/season-review.md").writeText(report.toString())
            // No build beyond what the athlete does, and no jump from the recorded weeks.
            assertTrue(
                weeks.values.first().first <= a.weekly * 1.1,
                "${a.name} ${weeks.values.first()}",
            )
            // Training is cut hard in each race week, because the race is part of its load.
            for (r in races) {
                val (training, _) = weeks[monday(r.date)]!!
                assertTrue(training <= usual * .75, "${a.name} ${r.id} $training of $usual")
                for (w in plan.workouts()) {
                    val before = r.date.toEpochDay() - w.date().toEpochDay()
                    if (before in 1..3 && hard(w)) fail("${a.name} hard ${w.date()}")
                    // Whatever is run before a race is no more than half as long as the race.
                    if (before in 1..6) assertTrue(w.distanceKm()!! <= 10.55, "$w")
                }
            }
            // Race distance counts: no race week is bigger than the biggest training week.
            val biggest = weeks.values.filter { it.second == 0.0 }.maxOf { it.first }
            for (w in weeks.values) assertTrue(w.first + w.second <= biggest + .1, "${a.name} $w")
            // Nothing hard, long or building from the first race until the last.
            assertTrue(
                plan.workouts().none {
                    it.date().toEpochDay() in day(5, 10).toEpochDay()..day(5, 29).toEpochDay() &&
                        (hard(it) || it.category() == WorkoutCategory.LONG_RUN)
                }
            )
            // The secondary races never add training for the main one.
            val until = day(5, 16).toEpochDay()
            fun km(p: TrainingPlan) =
                p.workouts()
                    .filter {
                        it.date().toEpochDay() < until && it.category() != WorkoutCategory.RACE
                    }
                    .sumOf { it.distanceKm()!! }
            assertTrue(km(plan) <= km(alone) + .1, "${a.name} ${km(plan)} > ${km(alone)}")
            // Both close pairs are explained.
            assertEquals(2, RaceSeasonPlanner.conflicts(RaceSeason(races), start).size)
            for (r in races) for (s in gym.workouts()) assertNotEquals(r.date, s.date())
        }
        File("build/hybrid030").mkdirs()
        File("build/hybrid030/season-review.md").writeText(report.toString())
    }

    @Test
    fun priorityChangesTheEasingAndEffortChangesTheRecovery() {
        val a = athletes[2]
        val main = half("main", day(6, 20), RacePriority.A)
        fun easing(p: RacePriority): Double {
            val plan = plan(a, listOf(half("tune", day(5, 2), p), main))
            return plan
                .workouts()
                .filter {
                    it.date().toEpochDay() in day(4, 26).toEpochDay() until day(5, 2).toEpochDay()
                }
                .sumOf { it.distanceKm()!! }
        }
        assertTrue(easing(RacePriority.B) < easing(RacePriority.C))
        val plan = plan(a, listOf(half("tune", day(5, 2), RacePriority.B), main))
        fun after(effort: RaceEffort) =
            RaceSeasonPlanner.afterRace(
                    plan,
                    half("tune", day(5, 2), RacePriority.B)
                        .copy(state = RaceState.COMPLETED, effort = effort),
                )
                .workouts()
        // Without an answer the ordinary recovery stands; it is not assumed to have been easy.
        assertEquals(after(RaceEffort.HARD), after(RaceEffort.UNKNOWN))
        assertEquals(after(RaceEffort.HARD), after(RaceEffort.EASY))
        assertNotEquals(after(RaceEffort.HARD), after(RaceEffort.VERY_HARD))
    }

    @Test
    fun severalMainRacesStayMainAndAreExplained() {
        val all =
            listOf(
                half("one", day(5, 9), RacePriority.A),
                half("two", day(5, 16), RacePriority.A),
                half("three", day(5, 30), RacePriority.A),
            )
        for (a in athletes) {
            val plan = plan(a, all)
            assertEquals(
                all.map { it.date },
                plan.workouts().filter { it.category() == WorkoutCategory.RACE }.map { it.date() },
            )
            assertTrue(
                plan.workouts().none { it.date().toEpochDay() > day(5, 9).toEpochDay() && hard(it) }
            )
        }
        val notes = RaceSeasonPlanner.conflicts(RaceSeason(all), start)
        assertEquals(2, notes.size)
        assertTrue(notes.all { it.alternatives.size >= 2 && it.tradeOff.isNotBlank() })
    }
}
