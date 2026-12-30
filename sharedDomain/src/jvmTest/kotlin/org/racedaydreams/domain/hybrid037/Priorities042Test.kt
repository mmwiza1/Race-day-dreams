package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.GymProgramme.Priority
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*

/** 0.42 (B4): what each priority really does with leg work beside hard runs. */
class Priorities042Test {
    private class Shape(val name: String, val runs: Set<DayOfWeek>, val gym: Set<DayOfWeek>)

    private val shapes =
        listOf(
            Shape("days apart", setOf(TUESDAY, THURSDAY, SUNDAY), setOf(MONDAY, WEDNESDAY, FRIDAY)),
            Shape(
                "four runs",
                setOf(TUESDAY, THURSDAY, SATURDAY, SUNDAY),
                setOf(MONDAY, WEDNESDAY, FRIDAY),
            ),
            Shape(
                "eve of the long run",
                setOf(TUESDAY, THURSDAY, SUNDAY),
                setOf(TUESDAY, SATURDAY),
            ),
            Shape(
                "room to choose",
                setOf(TUESDAY, THURSDAY, SUNDAY),
                setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY),
            ),
        )

    /** With free days to choose from, no priority puts leg work on the eve of a hard run. */
    private val forced = "eve of the long run"

    private fun season(shape: Shape, priority: Priority) =
        Season037(
            Season037.Athlete(
                "${shape.name} $priority",
                16,
                30.0,
                12.0,
                shape.runs,
                shape.gym,
                60,
                gymSessions = minOf(3, shape.gym.size),
                priority = priority,
                races =
                    listOf(
                        SeasonRace(
                            "half",
                            RaceGoal(
                                RaceDistance.HALF_MARATHON,
                                "Half",
                                LocalDate.of(2027, 1, 4).plusDays(111),
                                GoalMode.FINISH,
                                null,
                            ),
                            RacePriority.A,
                        )
                    ),
            )
        )

    @Test
    fun strengthFirstGivesMoreLegWorkAndSaysWhatItCosts() {
        val table =
            StringBuilder(
                "week\tpriority\tleg sets a week\teve of a hard run\tsame day\tmost in a row\n"
            )
        for (shape in shapes) {
            val sets = mutableMapOf<Priority, Double>()
            for (priority in Priority.entries) {
                val days = season(shape, priority).days
                fun hardRun(i: Int) = days.getOrNull(i)?.hardRun == true
                val eve = days.indices.count { days[it].hardLegs && hardRun(it + 1) }
                val same = days.indices.count { days[it].hardLegs && hardRun(it) }
                var row = 0
                val most =
                    days.maxOf { d -> (if (d.demandingLegs) row + 1 else 0).also { row = it } }
                if (shape.name != forced) assertEquals(0, eve, "${shape.name} $priority")
                sets[priority] = days.sumOf { it.lowerSets } / 16.0
                table.append(
                    "${shape.name}\t$priority\t${"%.1f".format(sets[priority])}\t$eve\t$same\t$most\n"
                )
            }
            assertTrue(
                sets.getValue(Priority.STRENGTH_FIRST) >= sets.getValue(Priority.RUNNING_FIRST),
                shape.name,
            )
        }
        System.getenv("CLOSED_LOOP_OUT")?.let {
            File(it, "priorities.tsv").writeText(table.toString())
        }
    }
}
