package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.strength.StrengthGoalCoaching.Stage
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/** 0.33 17D: what a goal advises next, and what it must never do. */
class StrengthGoalCoaching033Test {
    private val start = Instants.ofEpochSecond(1_798_000_000)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun day(n: Int) = Instants.ofEpochSecond(start.getEpochSecond() + n * 86400L)

    private fun date(n: Int) = CalendarDates.atOffset(day(n), utc)

    private fun workout(
        day: Int,
        id: String,
        kg: Double,
        reps: Int,
        sets: Int = 3,
        rpe: Double? = 7.0,
    ) =
        StrengthSession(
            "d$day-$id",
            day(day),
            utc,
            Durations.ofMinutes(40),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(id)!!.exercise(),
                    (1..sets).map {
                        StrengthSession.SetEntry(
                            "$day-$it",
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
                            null,
                            null,
                        )
                    },
                )
            ),
        )

    private fun squats(vararg rows: Triple<Int, Double, Int>, rpe: Double? = 7.0) =
        rows.map { (d, kg, reps) -> workout(d, "back-squat", kg, reps, rpe = rpe) }

    private val squat =
        StrengthGoal(
            "g",
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            StrengthGoalTarget.Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10),
            StrengthGoal.Priority.PRIMARY,
            start,
            utc,
        )

    private val pullUps =
        StrengthGoal(
            "p",
            StrengthGoalKind.BODYWEIGHT_REPETITIONS,
            StrengthGoalTarget.Performance("pull-up", repetitions = 10),
            StrengthGoal.Priority.SECONDARY,
            start,
            utc,
        )

    private fun context(
        day: Int,
        races: List<SeasonRace> = emptyList(),
        near: List<HybridCoordination.Session> = emptyList(),
        checkIn: CheckIn? = null,
        caution: Boolean = false,
    ) = StrengthGoalCoaching.Context(day(day), date(day), RaceSeason(races), near, checkIn, caution)

    private fun race(day: Int, priority: RacePriority, state: RaceState = RaceState.UPCOMING) =
        SeasonRace(
            "r$day",
            RaceGoal(RaceDistance.HALF_MARATHON, "Race $day", date(day), GoalMode.FINISH, null),
            priority,
            state,
        )

    private fun stage(
        sessions: List<StrengthSession>,
        context: StrengthGoalCoaching.Context,
        goal: StrengthGoal = squat,
    ) = StrengthGoalCoaching.read(goal, sessions, context).stage

    @Test
    fun readingTheSameGoalsAgainIsNotAChange() {
        assertEquals(StrengthGoals(listOf(squat, pullUps)), StrengthGoals(listOf(pullUps, squat)))
        assertEquals(StrengthGoals.EMPTY, StrengthGoals(emptyList()))
        assertNotEquals(StrengthGoals(listOf(squat)), StrengthGoals(listOf(squat.paused(day(2)))))
    }

    @Test
    fun nothingRecordedAsksForAComfortableStart() {
        val reading = StrengthGoalCoaching.read(squat, emptyList(), context(1))
        assertEquals(Stage.BASELINE, reading.stage)
        assertTrue("no maximum" in reading.why)
        assertNull(reading.latest)
    }

    @Test
    fun oneBadWorkoutIsNotAPlateauAndLongLevelSpellsAre() {
        val rising = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8), Triple(9, 85.0, 8))
        assertNotEquals(Stage.PLATEAU, stage(rising + squats(Triple(12, 80.0, 6)), context(13)))
        val level =
            rising +
                squats(
                    Triple(13, 85.0, 8),
                    Triple(20, 85.0, 8),
                    Triple(27, 85.0, 7),
                    Triple(35, 85.0, 8),
                )
        assertEquals(Stage.PLATEAU, stage(level, context(36)))
        // Four workouts inside ten days are too close together to say anything.
        val quick =
            rising +
                squats(
                    Triple(10, 85.0, 8),
                    Triple(13, 85.0, 8),
                    Triple(16, 85.0, 8),
                    Triple(19, 85.0, 8),
                )
        assertNotEquals(Stage.PLATEAU, stage(quick, context(20)))
        // More repetitions at a lighter weight than ever before is still progress.
        assertNotEquals(Stage.PLATEAU, stage(level + squats(Triple(38, 80.0, 11)), context(39)))
        // Training twice a week reaches the same answer; it only takes more workouts.
        val often = (0..9).map { workout(it * 4 + 1, "back-squat", 85.0, 8) }
        assertEquals(Stage.PLATEAU, stage(often, context(38)))
        assertNotEquals(Stage.PLATEAU, stage(often.take(5), context(18)))
        val options = StrengthGoalCoaching.read(squat, level, context(36)).options
        assertTrue(
            options.none { "more sets" in it.lowercase() || "extra session" in it.lowercase() }
        )
    }

    @Test
    fun aBreakMeansRebuildingAndMissedSessionsAddNothing() {
        val before = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8), Triple(9, 85.0, 8))
        val away = StrengthGoalCoaching.read(squat, before, context(40))
        assertEquals(Stage.RETURNING, away.stage)
        assertTrue(away.holds)
        assertEquals(Stage.RETURNING, stage(before + squats(Triple(40, 70.0, 8)), context(41)))
    }

    @Test
    fun twoVeryHardWorkoutsEaseBack() {
        val hard = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8), rpe = 9.5)
        assertEquals(Stage.EASE, stage(hard, context(6)))
        // Missing effort is neither easy nor hard.
        assertNotEquals(
            Stage.EASE,
            stage(squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8), rpe = null), context(6)),
        )
    }

    @Test
    fun racesHoldLegStrengthByPriorityAndNotUpperBody() {
        val sets = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8), Triple(9, 85.0, 8))
        assertEquals(Stage.RACE, stage(sets, context(10, listOf(race(20, RacePriority.A)))))
        assertNotEquals(Stage.RACE, stage(sets, context(10, listOf(race(20, RacePriority.C)))))
        assertNotEquals(
            Stage.RACE,
            stage(emptyList(), context(10, listOf(race(12, RacePriority.A))), pullUps),
        )
        val close =
            StrengthGoalCoaching.read(
                squat,
                sets,
                context(10, listOf(race(20, RacePriority.A), race(34, RacePriority.A))),
            )
        assertTrue("Another race" in close.why)
        assertEquals(
            Stage.RACE,
            stage(sets, context(10, listOf(race(6, RacePriority.A, RaceState.COMPLETED)))),
        )
        assertNotEquals(
            Stage.RACE,
            stage(sets, context(20, listOf(race(6, RacePriority.A, RaceState.COMPLETED)))),
        )
    }

    @Test
    fun aCheckInComesFirstAndPainIsNeverTrainedThrough() {
        val sets = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8))
        fun with(feeling: Feeling, vararg factors: FeelingFactor) =
            StrengthGoalCoaching.read(
                squat,
                sets,
                context(6, checkIn = CheckIn("c", day(6), date(6), feeling, factors.toSet())),
            )
        assertEquals(Stage.RECOVERING, with(Feeling.PAIN).stage)
        assertTrue("health professional" in with(Feeling.PAIN).why)
        assertEquals(Stage.RECOVERING, with(Feeling.MILD, FeelingFactor.HEAVY_LEGS).stage)
        assertNotEquals(Stage.RECOVERING, with(Feeling.MILD, FeelingFactor.GRIP).stage)
        assertNotEquals(Stage.RECOVERING, with(Feeling.GOOD).stage)
    }

    @Test
    fun reachingTheTargetIsReportedButNeverChangesTheGoal() {
        val reading = StrengthGoalCoaching.read(squat, squats(Triple(3, 100.0, 10)), context(4))
        assertEquals(Stage.REACHED, reading.stage)
        assertEquals("d3-back-squat", reading.reached?.workoutId)
        assertEquals(StrengthGoal.Status.ACTIVE, squat.status)
        // A higher estimate from a lighter set is progress evidence, not an achievement.
        assertNotEquals(Stage.REACHED, stage(squats(Triple(3, 95.0, 14)), context(4)))
    }

    @Test
    fun aHoldStopsAStepUpOnlyForAnActiveGoalExercise() {
        val prescription =
            GymProgramme.Prescription("back-squat", 3, 6, 8, null, null, 6, 8, 120, "x")
        val sets = squats(Triple(1, 80.0, 8), Triple(5, 80.0, 8))
        val races = context(6, listOf(race(12, RacePriority.A)))
        val goals = StrengthGoals(listOf(squat))
        val hold = StrengthGoalCoaching.guide("back-squat", goals, sets, races)
        assertNotNull(hold?.hold)
        val usual = StrengthProgressionAdvisor.review(prescription, sets, day(6))
        assertEquals(StrengthProgressionAdvisor.Action.CONSIDER_INCREASE, usual.action())
        val held = StrengthProgressionAdvisor.review(prescription, sets, day(6), hold)
        assertEquals(StrengthProgressionAdvisor.Action.HOLD, held.action())
        assertNull(held.suggestedKilograms())
        assertNull(StrengthGoalCoaching.holdReason("back-squat", StrengthGoals.EMPTY, sets, races))
        assertNull(StrengthGoalCoaching.holdReason("bench-press", goals, sets, races))
        assertEquals(usual, StrengthProgressionAdvisor.review(prescription, sets, day(6), null))
    }

    @Test
    fun goodOrMissingHealthReadingsNeverRaiseTheWork() {
        val sets = squats(Triple(1, 80.0, 8), Triple(5, 82.5, 8))
        assertEquals(
            StrengthGoalCoaching.read(squat, sets, context(6)),
            StrengthGoalCoaching.read(squat, sets, context(6, caution = true)),
        )
        val today =
            StrengthGoalCoaching.today(
                StrengthGoals(listOf(squat)),
                sets,
                emptyMap(),
                context(9, caution = true),
            )
        assertEquals(1, today.policy.goals.size)
        assertTrue(today.notes.single().contains("nothing has been changed"))
    }

    @Test
    fun gymNowLeavesOutWhatTheWeekAlreadyCovers() {
        val goals = StrengthGoals(listOf(squat, pullUps))
        fun kept(
            sessions: List<StrengthSession> = emptyList(),
            planned: Map<LocalDate, Set<String>> = emptyMap(),
            context: StrengthGoalCoaching.Context = context(9),
        ) = StrengthGoalCoaching.today(goals, sessions, planned, context).policy.goals.map { it.id }
        assertEquals(listOf("g", "p"), kept())
        assertEquals(listOf("p"), kept(squats(Triple(8, 80.0, 8))))
        assertEquals(listOf("p"), kept(planned = mapOf(date(10) to setOf("back-squat"))))
        assertEquals(listOf("g", "p"), kept(planned = mapOf(date(12) to setOf("back-squat"))))
        val run =
            HybridCoordination.Session(
                Sport.RUN,
                "r",
                date(10),
                "Long run",
                setOf(Demand.LOWER_BODY),
            )
        assertEquals(listOf("p"), kept(context = context(9, near = listOf(run))))
        val climb =
            HybridCoordination.Session(
                Sport.CLIMB,
                "c",
                date(8),
                "Bouldering",
                setOf(Demand.GRIP),
                done = true,
            )
        assertEquals(listOf("g"), kept(context = context(9, near = listOf(climb))))
    }

    @Test
    fun aPausedGoalIsLeftOutEverywhere() {
        val goals = StrengthGoals(listOf(squat.paused(day(2))))
        assertTrue(StrengthGoalPolicy.of(goals, emptyList(), day(3), date(3)).isEmpty)
        assertEquals(Stage.PAUSED, stage(emptyList(), context(3), goals.all.single()))
    }

    @Test
    fun theOtherGoalDayIsNeitherAFailureNorProgress() {
        fun day(low: Int, high: Int) =
            GymProgramme.Prescription("back-squat", 3, low, high, null, null, 6, 8, 120, "x")
        val volume = day(8, 10)
        val heavy = day(5, 7)
        fun review(
            p: GymProgramme.Prescription,
            sets: List<StrengthSession>,
            guided: Boolean = true,
        ) =
            StrengthProgressionAdvisor.review(
                p,
                sets,
                day(20),
                if (guided)
                    StrengthGoalCoaching.guide(
                        "back-squat",
                        StrengthGoals(listOf(squat)),
                        sets,
                        context(20),
                    )
                else null,
            )
        val alternating =
            squats(
                Triple(3, 85.0, 10),
                Triple(7, 95.0, 7),
                Triple(10, 85.0, 10),
                Triple(14, 95.0, 7),
            )
        assertEquals(
            StrengthProgressionAdvisor.Action.REDUCE_OR_SIMPLIFY,
            review(volume, alternating, guided = false).action(),
        )
        assertEquals(87.5, review(volume, alternating).suggestedKilograms())
        assertEquals(97.5, review(heavy, alternating).suggestedKilograms())
        // Too hard still counts on either day.
        val hard = alternating + squats(Triple(17, 95.0, 6), rpe = 9.5)
        assertEquals(
            StrengthProgressionAdvisor.Action.REDUCE_OR_SIMPLIFY,
            review(volume, hard).action(),
        )
        // Short at the same weight without effort could be either, so the weight stays.
        val short = squats(Triple(3, 85.0, 10), Triple(10, 85.0, 6), rpe = null)
        assertEquals(StrengthProgressionAdvisor.Action.HOLD, review(volume, short).action())
        assertNull(review(volume, short).suggestedKilograms())
        // A paused goal keeps its programme's two days, and no longer holds anything.
        val paused = StrengthGoals(listOf(squat.paused(day(15))))
        val guide = StrengthGoalCoaching.guide("back-squat", paused, alternating, context(20))
        assertNotNull(guide)
        assertNull(guide.hold)
    }
}
