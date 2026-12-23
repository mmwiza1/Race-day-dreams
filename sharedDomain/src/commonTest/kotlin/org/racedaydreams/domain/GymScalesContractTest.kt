package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.time.*

/** 0.31: a gym's own grades keep their order and names, and are never converted. */
class GymScalesContractTest {
    private val today = CalendarDates.of(2026, 12, 20)
    private val yellow = GymGrade("y", "Yellow", GymColour.YELLOW)
    private val black = GymGrade("b", "Black", GymColour.BLACK)
    private val level = GymGrade("l", "Level 3", GymColour.BLUE)
    private val hall = GymScale("hall", "The Hall", listOf(yellow, black, level))
    // The same colours in the opposite order at another gym.
    private val barn = GymScale("barn", "The Barn", listOf(black, yellow))

    private fun problem(id: String, ref: GymGradeRef?, sent: Boolean = true) =
        ClimbingProblem(
            id,
            null,
            2,
            if (sent) ClimbOutcome.SEND else ClimbOutcome.NOT_SENT,
            "",
            ref,
        )

    private fun session(id: String, day: LocalDate, vararg problems: ClimbingProblem) =
        ClimbingSession(
            id,
            Instants.ofEpochSecond(day.toEpochDay() * 86_400 + 43_200),
            Offsets.ofTotalSeconds(0),
            3600,
            "",
            "",
            problems.toList(),
        )

    private fun report(scale: GymScale?, vararg sessions: ClimbingSession) =
        ClimbingAnalytics.report(
            sessions.toList(),
            ClimbingAnalytics.summary(
                sessions.toList(),
                today,
                Period.FOUR_WEEKS,
                GradeSystem.V_SCALE,
            ),
            scale,
        )

    @Test
    fun aScaleNeedsANameAndDifferentGrades() {
        assertFailsWith<IllegalArgumentException> { GymScale("x", " ", listOf(yellow)) }
        assertFailsWith<IllegalArgumentException> { GymScale("x", "Gym", emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            GymScale("x", "Gym", listOf(yellow, GymGrade("z", "yellow ")))
        }
        assertFailsWith<IllegalArgumentException> { GymGrade("x", "  ") }
        assertFailsWith<IllegalArgumentException> { GymScales(listOf(hall), "barn") }
    }

    @Test
    fun aProblemHasOneGradeOnly() {
        assertFailsWith<IllegalArgumentException> {
            ClimbingProblem(
                "p",
                ClimbingGrade(GradeSystem.V_SCALE, "V3"),
                1,
                ClimbOutcome.SEND,
                "",
                hall.ref(yellow),
            )
        }
    }

    @Test
    fun orderBelongsToEachGym() {
        assertTrue(hall.rank(hall.ref(black))!! > hall.rank(hall.ref(yellow))!!)
        assertTrue(barn.rank(barn.ref(black))!! < barn.rank(barn.ref(yellow))!!)
        assertNull(hall.rank(barn.ref(yellow)))
    }

    @Test
    fun screenReadersHearTheColourAndThePlace() {
        assertEquals("Yellow, grade 1 of 3, easiest first", hall.spoken(yellow))
        assertEquals("Level 3, Blue, grade 3 of 3, easiest first", hall.spoken(level))
    }

    @Test
    fun renamingFollowsButRemovingKeepsTheRecordedName() {
        val renamed = hall.copy(name = "New Hall", grades = listOf(yellow.copy(name = "Gold")))
        val scales = GymScales(listOf(hall), "hall").with(renamed)
        assertEquals("Gold", scales.current(hall.ref(yellow)).grade.name)
        assertEquals("New Hall", scales.current(hall.ref(yellow)).scaleName)
        assertEquals(hall.ref(black), scales.current(hall.ref(black)))
        val gone = scales.without("hall")
        assertNull(gone.preferredId)
        assertEquals(hall.ref(yellow), gone.current(hall.ref(yellow)))
    }

    @Test
    fun chartsUseOneGymAndSayWhatIsLeftOut() {
        val v5 =
            ClimbingProblem("v", ClimbingGrade(GradeSystem.V_SCALE, "V5"), 1, ClimbOutcome.SEND)
        val sessions =
            arrayOf(
                session("one", today, problem("a", hall.ref(yellow)), v5),
                session(
                    "two",
                    today.minusDays(8),
                    problem("a", hall.ref(level), sent = false),
                    problem("b", hall.ref(black)),
                    problem("c", barn.ref(yellow)),
                    problem("d", null),
                ),
            )
        val gym = report(hall, *sessions)
        assertEquals("The Hall", gym.label)
        assertEquals("Black", gym.hardest)
        assertEquals(listOf("Yellow", "Black", "Level 3"), gym.rows.map { it.label })
        assertEquals(listOf(1, 1, 0), gym.rows.map { it.sent })
        assertEquals(listOf(1, 0), gym.weeks.mapNotNull { it.rank })
        assertEquals(
            listOf(
                "1 problem with a V-scale or Fontainebleau grade",
                "1 problem graded at another gym",
                "1 ungraded problem",
            ),
            gym.leftOut,
        )
        val standard = report(null, *sessions)
        assertEquals("V5", standard.hardest)
        assertEquals(listOf("V5"), standard.rows.map { it.label })
        assertEquals(listOf("4 problems with a gym grade", "1 ungraded problem"), standard.leftOut)
        // A grade taken out of the scale still shows, but has no place in the order.
        val shorter = report(hall.copy(grades = listOf(yellow)), *sessions)
        assertEquals("Yellow", shorter.hardest)
        assertEquals(setOf("Yellow", "Black", "Level 3"), shorter.rows.map { it.label }.toSet())
    }
}
