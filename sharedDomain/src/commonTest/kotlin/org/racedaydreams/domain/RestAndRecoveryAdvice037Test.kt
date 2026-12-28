package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Kind
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option

class RestAndRecoveryAdvice037Test {
    private val today = CalendarDates.of(2027, 3, 8)
    private val none = RaceSeason(emptyList())
    private val legs = setOf(Demand.LOWER_BODY)
    private val hard = setOf(Demand.LOWER_BODY, Demand.HIGH_INTENSITY)

    private fun day(n: Int) = today.plusDays(n.toLong())

    private fun run(n: Int, demands: Set<Demand> = emptySet(), done: Boolean = n < 0) =
        Session(Sport.RUN, "run$n", day(n), "Easy run", demands, done)

    private fun gym(n: Int, demands: Set<Demand> = emptySet(), done: Boolean = n < 0) =
        Session(Sport.STRENGTH, "gym$n", day(n), "Full body", demands, done)

    /** Hard run, gym, easy run and so on, one session a day. */
    private fun everyDay(from: Int, to: Int) =
        (from..to).map { n ->
            when ((n + 700) % 7) {
                1 -> run(n, hard)
                2 -> gym(n, legs)
                4 -> gym(n, legs)
                0 -> gym(n, setOf(Demand.UPPER_BODY))
                6 -> run(n, setOf(Demand.LOWER_BODY, Demand.LONG_ENDURANCE))
                else -> run(n)
            }
        }

    private fun kinds(sessions: List<Session>, season: RaceSeason = none) =
        HybridCoordination.review(sessions, season, today).map { it.kind }

    @Test
    fun twoWeeksWithoutRestAreNamedOnceWithTheCheapestDayOff() {
        val note =
            HybridCoordination.review(everyDay(-7, 13), none, today).single {
                it.kind == Kind.NO_REST_DAY
            }
        // Key sessions are never the suggestion while something lighter exists.
        assertTrue(note.choices.isNotEmpty())
        assertTrue(note.choices.all { it.option == Option.REST })
        assertTrue(note.choices.none { Demand.LOWER_BODY in it.session.demands })
        assertEquals(
            setOf(Sport.RUN, Sport.STRENGTH),
            note.choices.map { it.session.sport }.toSet(),
        )
        // Kept once, it stays kept: the same answer covers every week.
        val later =
            HybridCoordination.review(
                everyDay(-7, 13).map { it.copy(id = it.id + "x") },
                none,
                today,
            )
        assertEquals(note.key, later.single { it.kind == Kind.NO_REST_DAY }.key)
    }

    @Test
    fun oneFreeDayAheadOrBehindIsEnough() {
        assertFalse(Kind.NO_REST_DAY in kinds(everyDay(-7, 13).filter { it.date != day(3) }))
        // Nothing recorded three days ago: unknown is never counted as training.
        assertFalse(Kind.NO_REST_DAY in kinds(everyDay(-7, 10).filter { it.date != day(-3) }))
        // Accepting the day off settles it.
        val note =
            HybridCoordination.review(everyDay(-7, 13), none, today).first {
                it.kind == Kind.NO_REST_DAY
            }
        val rested = everyDay(-7, 13).filter { it.id != note.choices.first().session.id }
        assertFalse(Kind.NO_REST_DAY in kinds(rested))
    }

    @Test
    fun mostlyEasyDailyTrainingIsAChoiceNotAProblem() {
        val easy = (-7..13).map { if (it % 3 == 0) gym(it) else run(it) }
        assertTrue(kinds(easy).isEmpty())
        // One sport alone keeps its own programme's spacing.
        assertTrue(kinds((-7..13).map { run(it, if (it % 2 == 0) hard else emptySet()) }).isEmpty())
    }

    @Test
    fun threeHardLegDaysInARowGiveOneNoteAndBothSportsAsChoices() {
        val row = listOf(run(1, hard), gym(2, legs), run(3, hard), run(5))
        val notes = HybridCoordination.review(row, none, today)
        assertEquals(listOf(Kind.LEG_DAYS_IN_A_ROW), notes.map { it.kind })
        assertEquals(
            listOf(Option.FEWER_SETS, Option.EASY_INSTEAD),
            notes.single().choices.map { it.option },
        )
        assertTrue(kinds(listOf(run(1, hard), gym(3, legs), run(5, hard))).isEmpty())
    }

    @Test
    fun recordedHardLegsBeforeAHardRunCountPlannedOrNot() {
        val note =
            HybridCoordination.review(listOf(gym(-1, legs), run(0, hard), run(3)), none, today)
                .single()
        assertEquals(Kind.LEGS_AND_RUN, note.kind)
        assertEquals(Option.EASY_INSTEAD, note.choices.single().option)
        // Unknown effort says nothing, in either direction.
        assertTrue(kinds(listOf(gym(-1, setOf(Demand.GENERAL)), run(0, hard), run(3))).isEmpty())
        // A kept weekly pattern covers the plan and the record alike.
        val planned =
            HybridCoordination.review(listOf(gym(6, legs), run(7, hard)), none, today).single()
        assertEquals(planned.key, note.key)
    }

    @Test
    fun theDayAfterALongRaceIsOfferedAsRest() {
        fun season(distance: RaceDistance, state: RaceState = RaceState.UPCOMING) =
            RaceSeason(
                listOf(
                    SeasonRace(
                        "r",
                        RaceGoal(distance, "Spring half", day(1), GoalMode.FINISH, null),
                        RacePriority.B,
                        state,
                    )
                )
            )
        val gym = listOf(gym(2, setOf(Demand.UPPER_BODY)))
        val note =
            HybridCoordination.review(gym, season(RaceDistance.HALF_MARATHON), today).single()
        assertEquals(Kind.AFTER_RACE, note.kind)
        assertEquals(Option.REST, note.choices.single().option)
        assertTrue(kinds(gym, season(RaceDistance.HALF_MARATHON, RaceState.CANCELLED)).isEmpty())
        assertFalse(note.choices.any { it.session.race })
    }
}
