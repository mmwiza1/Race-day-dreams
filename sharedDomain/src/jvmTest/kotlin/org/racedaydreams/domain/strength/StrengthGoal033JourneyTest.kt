package org.racedaydreams.domain.strength

import java.io.File
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.StrengthGoalCoaching.Stage
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor.Action
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/**
 * 0.33 17F: invented athletes training for 26 weeks, following every suggestion. The same person is
 * run twice over the same programme: with the progression rules as published in 0.32 ("before") and
 * with the goal's holds ("after"). Writes `build/goals033/journeys.tsv`.
 *
 * The body is a simple made-up model (it gains a little per workout, loses during breaks and is
 * tired around races). It shows how the rules behave, not what real people would achieve.
 */
class StrengthGoal033JourneyTest {
    private val start = LocalDate.of(2027, 1, 4)

    private fun at(day: Int) = start.plusDays(day.toLong()).atTime(18, 0).toInstant(ZoneOffset.UTC)

    private fun date(day: Int) = start.plusDays(day.toLong())

    private class Scenario(
        val name: String,
        val races: List<Triple<Int, RacePriority, Int>> = emptyList(),
        val missed: (Int) -> Boolean = { false },
        val effort: Boolean = true,
        val gain: Double = 0.004,
        val feeling: (Int) -> CheckIn? = { null },
        val caution: Boolean = false,
        val equipmentChange: Int? = null,
        val pausedFrom: Int = Int.MAX_VALUE,
    )

    private fun checkIn(day: Int, feeling: Feeling, factor: FeelingFactor) =
        CheckIn("c$day", at(day), date(day), feeling, setOf(factor))

    private val scenarios by lazy {
        listOf(
            Scenario("steady training"),
            Scenario(
                "three half marathons in May",
                listOf(
                    Triple(118, RacePriority.A, 21),
                    Triple(132, RacePriority.B, 21),
                    Triple(146, RacePriority.A, 21),
                ),
            ),
            Scenario("taper for one race", listOf(Triple(90, RacePriority.A, 21))),
            Scenario("every third workout missed", missed = { it / 3 % 3 == 2 }),
            Scenario("five weeks away", missed = { it in 60..95 }),
            Scenario("effort never recorded", effort = false),
            Scenario("no further gains", gain = 0.0),
            Scenario("losing strength", gain = -0.003),
            Scenario(
                "heavy legs for ten weeks",
                feeling = {
                    if (it in 40..110) checkIn(it, Feeling.MILD, FeelingFactor.HEAVY_LEGS) else null
                },
            ),
            Scenario(
                "unwell for a week",
                feeling = {
                    if (it in 50..57) checkIn(it, Feeling.UNWELL, FeelingFactor.GENERAL) else null
                },
            ),
            Scenario("health readings differ", caution = true),
            Scenario("leg press instead from week 12", equipmentChange = 84),
            Scenario("goal paused after week 10", pausedFrom = 70),
        )
    }

    /** Weight, repetitions, whole-set best and the goal for one lift. */
    private class Lift(
        val name: String,
        val id: String,
        val kg: Double,
        val reps: Int,
        val capacity: Double,
        val target: Double,
        val targetReps: Int,
    )

    private val lifts =
        listOf(
            Lift("squat 87x10 to 100x10", "back-squat", 87.0, 10, 122.0, 100.0, 10),
            Lift("bench 60x8 to 70x8", "bench-press", 60.0, 8, 80.0, 70.0, 8),
            Lift("goblet 20x12 to 28x12", "goblet-squat", 20.0, 12, 31.0, 28.0, 12),
        )

    /** The published app, the goal programme read by the old rules, and 0.33 as a whole. */
    private enum class Rules(val label: String) {
        PUBLISHED("0.32"),
        PROGRAMME_ONLY("0.33 programme, 0.32 progression"),
        GOAL("0.33"),
    }

    private class Totals {
        var stepUps = 0
        var stepUpsHeld = 0
        var veryHard = 0
        var missedReps = 0
        var achieved: Int? = null
        var trueAchieved: Int? = null
        var best = 0.0
        var workouts = 0
        val stages = sortedMapOf<Stage, Int>()
        val advice = sortedMapOf<Action, Int>()
    }

    private fun run(lift: Lift, scenario: Scenario, rules: Rules, days: Int = 182): Totals {
        val load = ExerciseConventions.load(lift.id)
        val exercise = ExerciseCatalog.definition(lift.id)!!.exercise()
        val base =
            StrengthGoal(
                "g",
                StrengthGoalKind.LOAD_AND_REPETITIONS,
                StrengthGoalTarget.Performance(lift.id, lift.target, load!!, lift.targetReps),
                StrengthGoal.Priority.PRIMARY,
                at(0),
                ZoneOffset.UTC,
            )
        val season =
            RaceSeason(
                scenario.races.map { (day, priority, _) ->
                    SeasonRace(
                        "r$day",
                        RaceGoal(
                            RaceDistance.HALF_MARATHON,
                            "Race $day",
                            date(day),
                            GoalMode.FINISH,
                            null,
                        ),
                        priority,
                        RaceState.UPCOMING,
                    )
                }
            )
        val totals = Totals()
        val sessions = mutableListOf<StrengthSession>()
        // The recorded start.
        fun entry(id: String, reps: Int, kg: Double, rpe: Double?) =
            StrengthSession.SetEntry(
                id,
                reps,
                kg,
                rpe,
                false,
                null,
                null,
                null,
                null,
                false,
                null,
                load,
                null,
            )
        val machine = ExerciseCatalog.definition("leg-press")!!.exercise()
        fun record(day: Int, sets: List<StrengthSession.SetEntry>, other: Boolean = false) {
            sessions +=
                StrengthSession(
                    "w$day",
                    at(day),
                    ZoneOffset.UTC,
                    Duration.ofMinutes(45),
                    null,
                    "",
                    listOf(StrengthSession.ExerciseSets(if (other) machine else exercise, sets)),
                )
        }
        record(-7, (1..3).map { entry("s$it", lift.reps, lift.kg, 8.0) })
        var capacity = lift.capacity
        val ceiling = lift.capacity * 1.25
        var last = -7
        val goalAware = rules == Rules.GOAL
        val planned = programme(base, sessions, rules != Rules.PUBLISHED)
        if (planned.isEmpty()) return totals
        // Days with the same count share a weight, as a person would.
        val ranges = planned.map { it.minimumReps() to it.maximumReps() }
        val weights = ranges.associateWith { lift.kg }.toMutableMap()
        for (day in 0 until days) {
            val slot = listOf(0, 2, 4).indexOf(day % 7)
            if (slot !in planned.indices) continue
            if (scenario.missed(day)) continue
            if (scenario.races.any { (race, _, _) -> race == day }) continue
            if (scenario.equipmentChange?.let { day >= it } == true) {
                // Far heavier than the target, but on a machine: it must never count.
                record(day, (1..3).map { entry("m$day-$it", 12, 180.0, 7.0) }, other = true)
                assertNull(StrengthGoalEvidence.achievement(base, sessions, at(day)))
                continue
            }
            val prescription = planned[slot]
            val range = ranges[slot]
            val goal = if (day >= scenario.pausedFrom) base.paused(at(day)) else base
            // Races already run are completed, as the athlete would mark them.
            val known =
                RaceSeason(
                    season.races.map {
                        if (it.date.isBefore(date(day))) it.copy(state = RaceState.COMPLETED)
                        else it
                    }
                )
            val context =
                StrengthGoalCoaching.Context(
                    at(day),
                    date(day),
                    known,
                    emptyList(),
                    scenario.feeling(day),
                    scenario.caution,
                )
            val reading = StrengthGoalCoaching.read(goal, sessions, context)
            totals.stages.merge(reading.stage, 1, Int::plus)
            val guide =
                if (goalAware)
                    StrengthGoalCoaching.guide(
                        lift.id,
                        StrengthGoals(listOf(goal)),
                        sessions,
                        context,
                    )
                else null
            val advice =
                StrengthProgressionAdvisor.review(
                    prescription.prescription(),
                    sessions,
                    at(day),
                    guide,
                )
            val plain =
                StrengthProgressionAdvisor.review(prescription.prescription(), sessions, at(day))
            totals.advice.merge(advice.action()!!, 1, Int::plus)
            // Without a goal nothing changes; a hold always wins.
            if (guide == null) assertEquals(plain, advice)
            if (guide?.hold != null) assertNotEquals(Action.CONSIDER_INCREASE, advice.action())
            if (advice.action() == Action.CONSIDER_INCREASE) {
                totals.stepUps++
                if (reading.holds && goal.status == StrengthGoal.Status.ACTIVE) totals.stepUpsHeld++
                val next = advice.suggestedKilograms()!!
                assertTrue(next > advice.previousKilograms()!!)
                weights[range] = next
            } else if (advice.action() == Action.REDUCE_OR_SIMPLIFY)
                weights[range] = max(2.5, floor(weights.getValue(range) * 0.95 / 2.5) * 2.5)
            val gap = day - last
            if (gap > 14) capacity *= 1 - 0.004 * (gap - 14) / 7
            val tired =
                scenario.races.any { (race, _, _) -> day - race in 0..7 } ||
                    scenario.feeling(day) != null
            val able = capacity * (if (tired) 0.93 else 1.0)
            val kg = weights.getValue(range)
            val limit = max(1, floor(30 * (able / kg - 1)).toInt())
            val reps = min(prescription.maximumReps(), limit)
            val rpe = (10.0 - (limit - reps)).coerceIn(5.0, 10.0)
            if (rpe >= 9.5) totals.veryHard++
            if (reps < prescription.minimumReps()) totals.missedReps++
            record(
                day,
                (1..prescription.sets()).map {
                    entry("d$day-$it", reps, kg, if (scenario.effort) rpe else null)
                },
            )
            totals.workouts++
            totals.best = max(totals.best, kg)
            if (kg >= lift.target && reps >= lift.targetReps && totals.trueAchieved == null)
                totals.trueAchieved = day
            val done = StrengthGoalEvidence.achievement(base, sessions, at(day))
            if (done != null && totals.achieved == null) totals.achieved = day
            capacity = min(ceiling, capacity * (1 + scenario.gain))
            last = day
        }
        assertEquals(totals.trueAchieved, totals.achieved, "${lift.name}, ${scenario.name}")
        return totals
    }

    /** The goal exercise's prescriptions in one week of the real three-day programme. */
    private fun programme(
        goal: StrengthGoal,
        sessions: List<StrengthSession>,
        withGoal: Boolean,
    ): List<PlannedExercise> {
        val policy =
            StrengthGoalPolicy.of(
                StrengthGoals(listOf(goal).filter { withGoal }),
                sessions,
                at(0),
                date(0),
            )
        val settings =
            GymProgramme.Settings(
                StrengthGoalPolicy.suggestedTrainingGoal(goal.kind) ?: GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.RUNNING_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                3,
                setOf("full gym"),
                45,
                GymProgramme.Effort.RPE,
            )
        return SixWeeks()
            .generate(
                "p",
                1,
                at(0),
                "sim",
                settings,
                start,
                emptyList(),
                sessions,
                emptySet(),
                emptySet(),
                policy,
            )
            .sessions()
            .take(3)
            .flatMap { it.exercises() }
            .filter { it.exerciseId() == goal.exerciseId }
            .also {
                println(
                    "${goal.exerciseId}: " +
                        it.map { p ->
                            "${p.sets()}x${p.minimumReps()}-${p.maximumReps()} RPE ${p.minimumRpe()}-${p.maximumRpe()}"
                        }
                )
            }
    }

    @Test
    fun journeys() {
        val out =
            StringBuilder(
                "lift\tscenario\trules\tworkouts\tstep_ups\tstep_ups_while_held\tvery_hard\tmissed_reps\tbest_kg\tachieved_day\tstages\tadvice\n"
            )
        for (lift in lifts) for (scenario in scenarios) for (rules in Rules.entries) {
            val t = run(lift, scenario, rules)
            if (rules == Rules.GOAL)
                assertEquals(0, t.stepUpsHeld, "${lift.name}, ${scenario.name}")
            out.append(
                    listOf(
                            lift.name,
                            scenario.name,
                            rules.label,
                            t.workouts,
                            t.stepUps,
                            t.stepUpsHeld,
                            t.veryHard,
                            t.missedReps,
                            t.best,
                            t.achieved ?: "-",
                            t.stages,
                            t.advice,
                        )
                        .joinToString("\t")
                )
                .append('\n')
        }
        File("build/goals033").apply { mkdirs() }.resolve("journeys.tsv").writeText(out.toString())
        print(out)
    }
}
