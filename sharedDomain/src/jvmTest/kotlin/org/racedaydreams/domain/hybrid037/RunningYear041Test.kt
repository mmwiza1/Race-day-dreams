package org.racedaydreams.domain.coaching

import java.io.File
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*

/**
 * 0.41 L: a running year in which what was run reaches the next plan. Every four weeks the invented
 * runner asks for a new plan, made from the runs that were really done. The same file runs on
 * published 0.40. CLOSED_LOOP_OUT writes the results.
 */
class RunningYear041Test {
    private enum class Life {
        ALWAYS,
        /** One run in four is left out, never the same day of the week. */
        ONE_IN_FOUR_MISSED,
        /** Weeks 15 and 16 without running. */
        TWO_WEEKS_AWAY,
        /** From week 9 one training day fewer. */
        ONE_DAY_LESS,
    }

    private class Who(
        val name: String,
        val weeklyKm: Double,
        val longKm: Double,
        val days: Set<DayOfWeek>,
        val races: List<SeasonRace>,
        val life: Life = Life.ALWAYS,
        val weeks: Int = 52,
    )

    private val start = LocalDate.of(2027, 1, 4)

    private fun race(distance: RaceDistance, week: Int, priority: RacePriority, title: String) =
        SeasonRace(
            "race-$week",
            RaceGoal(distance, title, start.plusDays(week * 7L - 1), GoalMode.FINISH, null),
            priority,
        )

    private val three = setOf(TUESDAY, THURSDAY, SUNDAY)
    private val four = three + SATURDAY
    private val half = RaceDistance.HALF_MARATHON
    private val people =
        listOf(
            Who(
                "New runner, 5 km",
                6.0,
                3.0,
                three,
                listOf(race(RaceDistance.FIVE_K, 12, RacePriority.A, "5K")),
                weeks = 12,
            ),
            Who("No race", 20.0, 8.0, three, emptyList()),
            Who(
                "Half in week 24",
                25.0,
                10.0,
                four,
                listOf(race(half, 24, RacePriority.A, "Half")),
                weeks = 24,
            ),
            Who(
                "Half, misses one in four",
                25.0,
                10.0,
                four,
                listOf(race(half, 24, RacePriority.A, "Half")),
                Life.ONE_IN_FOUR_MISSED,
                24,
            ),
            Who(
                "Half, two weeks away",
                25.0,
                10.0,
                four,
                listOf(race(half, 24, RacePriority.A, "Half")),
                Life.TWO_WEEKS_AWAY,
                24,
            ),
            Who(
                "Half, one day less",
                25.0,
                10.0,
                four,
                listOf(race(half, 24, RacePriority.A, "Half")),
                Life.ONE_DAY_LESS,
                24,
            ),
            Who(
                "Several races in a year",
                35.0,
                14.0,
                four,
                listOf(
                    race(RaceDistance.TEN_K, 10, RacePriority.B, "10K"),
                    race(half, 22, RacePriority.A, "Half"),
                    race(RaceDistance.TEN_K, 34, RacePriority.C, "Second 10K"),
                    race(RaceDistance.MARATHON, 50, RacePriority.A, "Marathon"),
                ),
            ),
        )

    private inner class Year(val who: Who) {
        val km = DoubleArray(who.weeks)
        val asked = DoubleArray(who.weeks)
        val long = DoubleArray(who.weeks)
        val refused = mutableListOf<String>()

        init {
            val runs = mutableListOf<ActivityRecord>()
            val askedFor = mutableListOf<PlannedWorkout>()
            runs +=
                CoachingFixtures.history(
                    start.minusDays(1),
                    12,
                    who.weeklyKm,
                    who.longKm,
                    runsPerWeek = who.days.size,
                )
            var plan: TrainingPlan? = null
            for (week in 0 until who.weeks) {
                val monday = start.plusWeeks(week.toLong())
                val days = if (who.life == Life.ONE_DAY_LESS && week >= 8) three else who.days
                if (week % 4 == 0)
                    plan =
                        runCatching { make(monday, days, runs, askedFor) }
                            .onFailure { refused += "week ${week + 1}: ${it.message}" }
                            .getOrNull()
                val planned =
                    plan?.workouts().orEmpty().filter {
                        it.date().toEpochDay() - monday.toEpochDay() in 0..6
                    }
                askedFor += planned
                planned.forEachIndexed { i, w ->
                    val km =
                        w.distanceKm()
                            ?: w.duration()?.let { it.toMinutes() / 6.5 }
                            ?: return@forEachIndexed
                    if (w.category() != WorkoutCategory.RACE) asked[week] += km
                    val skip =
                        when (who.life) {
                            Life.ONE_IN_FOUR_MISSED -> planned.size == 4 && i == week % 4
                            Life.TWO_WEEKS_AWAY -> week in 14..15
                            else -> false
                        }
                    if (skip) return@forEachIndexed
                    this.km[week] += km
                    if (w.category() != WorkoutCategory.RACE) long[week] = maxOf(long[week], km)
                    runs += CoachingFixtures.run(w.date(), km, (km * 6.3).toLong().coerceAtLeast(5))
                }
            }
        }

        private fun make(
            from: LocalDate,
            days: Set<DayOfWeek>,
            runs: List<ActivityRecord>,
            asked: List<PlannedWorkout>,
        ): TrainingPlan {
            val season = RaceSeason(who.races)
            val goal =
                RaceSeasonPlanner.focus(season, from)?.goal
                    ?: RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null)
            val request =
                PlanRequest(
                    UserProfile(goal, CoachingFixtures.prefs(days, long = SUNDAY), false),
                    CoachingFixtures.derive(from, runs),
                    from,
                    emptySet(),
                    emptyList(),
                    null,
                    "BALANCED",
                    PlanRequest.recentLongestKm(runs, from),
                    null,
                    followThrough = RunFollowThrough.of(asked, runs, emptyList(), from),
                )
            return if (who.races.none { it.isAhead(from) })
                OriginalTrainingPlanGenerator().generate(request)
            else RaceSeasonPlanner.build(request, season).plan
        }
    }

    private fun f(v: Double) = "%.1f".format(Locale.ROOT, v)

    @Test
    fun aYearForEveryRunner() {
        val table =
            StringBuilder(
                "runner\tweeks\tfirst week km\tmost in a week km\tlongest run km\tweek of the longest\tlargest rise over the best of the last four weeks %\trefused\tkm in each week\n"
            )
        val years = people.map(::Year)
        for (y in years) {
            val who = y.who
            for (n in listOf(4, 8, 12, 24, 52).filter { it <= who.weeks }) {
                val km = y.km.take(n)
                val rise =
                    (4 until n)
                        .filter { km[it] > 10 }
                        .maxOfOrNull { (km[it] / km.subList(it - 4, it).max() - 1) * 100 }
                val longest = y.long.take(n).max()
                table.append(
                    listOf(
                            who.name,
                            n,
                            f(km.first()),
                            f(km.max()),
                            f(longest),
                            y.long.indexOfFirst { it == longest } + 1,
                            rise?.let(::f) ?: "",
                            y.refused.joinToString(),
                            km.joinToString(" ") { f(it) },
                        )
                        .joinToString("\t") + "\n"
                )
            }
        }
        System.getenv("CLOSED_LOOP_OUT")?.let {
            File(it).mkdirs()
            File(it, "running-year.tsv").writeText(table.toString())
        }
        for (y in years) {
            val who = y.who
            assertEquals(emptyList(), y.refused, who.name)
            // 0.41: doing every run of a plan without a race keeps the weekly distance (20 became
            // 12).
            if (who.races.isEmpty())
                assertTrue(y.km.toList().takeLast(4).max() >= who.weeklyKm * .97, who.name)
            // Never more than a third above the most of the last four weeks, whatever was missed.
            for (w in 4 until who.weeks) if (y.km[w] > 15)
                assertTrue(
                    y.asked[w] <= (w - 4 until w).maxOf { y.km[it] } * 1.34 + 1 ||
                        (w - 4 until w).any { y.km[it] < 1 },
                    "${who.name} week ${w + 1}: ${y.asked[w]} after ${y.km.slice(w - 4 until w)}",
                )
        }
    }
}
