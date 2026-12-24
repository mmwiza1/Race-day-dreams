package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.StrengthGoalFeasibility.State
import org.racedaydreams.domain.strength.StrengthGoalTarget.*
import org.racedaydreams.domain.time.*

/** 0.33 17B: goal targets, comparable evidence, achievement and feasibility. */
class StrengthGoal033Test {
    private val start = Instants.ofEpochSecond(1_798_000_000) // December 2026
    private val utc = Offsets.ofTotalSeconds(0)

    private fun day(n: Int) = Instants.ofEpochSecond(start.getEpochSecond() + n * 86400L)

    private val today = CalendarDates.atOffset(start, utc)

    private fun set(
        reps: Int = 0,
        kg: Double = 0.0,
        seconds: Long? = null,
        warmUp: Boolean = false,
        drop: Boolean = false,
        setting: String? = null,
        basis: ExerciseConventions.Load? = null,
        configuration: String? = null,
    ) =
        StrengthSession.SetEntry(
            "x$reps-$kg-$seconds-$drop",
            reps,
            kg,
            null,
            warmUp,
            seconds,
            null,
            null,
            setting,
            drop,
            null,
            basis,
            configuration,
        )

    private fun session(day: Int, exercise: String, vararg sets: StrengthSession.SetEntry) =
        StrengthSession(
            "d$day-$exercise",
            day(day),
            utc,
            Durations.ofMinutes(40),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    sets.toList(),
                )
            ),
        )

    private val squat = Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10)

    private fun goal(kind: StrengthGoalKind, target: StrengthGoalTarget) =
        StrengthGoal("g", kind, target, StrengthGoal.Priority.PRIMARY, start, utc)

    private fun reached(target: Performance, vararg sessions: StrengthSession) =
        StrengthGoalEvidence.achievement(
            goal(
                if (target.seconds != null) StrengthGoalKind.HOLD
                else if (target.kilograms == null) StrengthGoalKind.BODYWEIGHT_REPETITIONS
                else StrengthGoalKind.LOAD_AND_REPETITIONS,
                target,
            ),
            sessions.toList(),
            day(60),
        )

    @Test
    fun aCombinedTargetNeedsTheLoadAndTheRepetitionsInOneRealSet() {
        assertNull(reached(squat, session(1, "back-squat", set(1, 100.0), set(9, 100.0))))
        // 95 kg for 12 estimates well above 100 kg for 10, and still does not complete it.
        assertNull(reached(squat, session(1, "back-squat", set(12, 95.0))))
        assertNull(reached(squat, session(1, "back-squat", set(10, 100.0, warmUp = true))))
        val done = reached(squat, session(1, "back-squat", set(10, 102.5)))
        assertEquals("d1-back-squat", done?.workoutId)
        assertEquals(102.5, done?.kilograms)
    }

    @Test
    fun dropStagesAreNeverAddedTogether() {
        assertNull(
            reached(squat, session(1, "back-squat", set(6, 100.0), set(4, 90.0, drop = true)))
        )
    }

    @Test
    fun setsBeforeTheGoalOrItsNewTargetDoNotComplete() {
        assertNull(reached(squat, session(-3, "back-squat", set(10, 100.0))))
        val old = session(2, "back-squat", set(10, 100.0))
        val edited =
            goal(StrengthGoalKind.LOAD_AND_REPETITIONS, squat.copy(kilograms = 120.0))
                .edited(day(5), target = squat)
        assertNull(StrengthGoalEvidence.achievement(edited, listOf(old), day(60)))
        val new = session(6, "back-squat", set(10, 100.0))
        assertNotNull(StrengthGoalEvidence.achievement(edited, listOf(old, new), day(60)))
        assertNull(StrengthGoalEvidence.achievement(edited, listOf(new), day(5)))
    }

    @Test
    fun aPerDumbbellWeightIsNotATotalAndAssistanceIsNotUnassisted() {
        val press =
            Performance("incline-dumbbell-press", 30.0, ExerciseConventions.Load.EACH_IMPLEMENT, 10)
        fun press(basis: ExerciseConventions.Load?) =
            session(1, "incline-dumbbell-press", set(10, 30.0, basis = basis))
        assertNotNull(reached(press, press(ExerciseConventions.Load.EACH_IMPLEMENT)))
        assertNull(reached(press, press(ExerciseConventions.Load.TOTAL)))
        assertNull(reached(press, press(null)))
        val pullUps = Performance("pull-up", repetitions = 10)
        assertNull(reached(pullUps, session(1, "pull-up", set(10, setting = "Green band"))))
        assertNull(reached(pullUps, session(1, "chin-up", set(10))))
        assertNotNull(reached(pullUps, session(1, "pull-up", set(10))))
    }

    @Test
    fun holdsCompareOnlyTheSameLoading() {
        val plank = Performance("plank", seconds = 180)
        assertNull(reached(plank, session(1, "plank", set(seconds = 179))))
        assertNotNull(reached(plank, session(1, "plank", set(seconds = 180))))
        assertNull(reached(plank, session(1, "weighted-plank", set(kg = 10.0, seconds = 200))))
    }

    @Test
    fun incompatibleTargetsAreExplained() {
        fun why(t: Performance) =
            StrengthGoal.incompatibility(t, ExerciseCatalog.definition(t.exerciseId)?.exercise())
        assertNull(why(squat))
        assertNotNull(why(squat.copy(loadBasis = ExerciseConventions.Load.EACH_IMPLEMENT)))
        assertNotNull(why(Performance("back-squat", repetitions = 10)))
        assertNotNull(why(Performance("plank", repetitions = 10)))
        assertNotNull(why(Performance("pull-up", 10.0, ExerciseConventions.Load.TOTAL, 5)))
        assertNotNull(why(Performance("not-an-exercise", repetitions = 5)))
        assertNotNull(
            why(Performance("overhead-march", 10.0, ExerciseConventions.Load.EACH_IMPLEMENT, 10))
        )
        assertFails { goal(StrengthGoalKind.HOLD, squat) }
        assertFails { goal(StrengthGoalKind.MAXIMUM_STRENGTH, squat) }
    }

    @Test
    fun consistencyAddsUpWeeksAndNeverNeedsThemInARow() {
        val target = Consistency(2, 2)
        val goal = goal(StrengthGoalKind.CONSISTENCY, target)
        fun s(day: Int) = session(day, "back-squat", set(5, 60.0))
        val monday = 7 - today.getDayOfWeek().ordinal
        val sessions = listOf(s(monday), s(monday + 2), s(monday + 21), s(monday + 23))
        assertNull(StrengthGoalEvidence.achievement(goal, sessions.dropLast(1), day(80)))
        val done = StrengthGoalEvidence.achievement(goal, sessions, day(80))
        assertEquals(CalendarDates.atOffset(day(monday + 23), utc), done?.date)
        // Two workouts on one day are one training day.
        val same = listOf(s(monday), session(monday, "bench-press", set(5, 50.0)))
        assertEquals(1, StrengthGoalEvidence.weeks(goal, target, same, day(20))[1].sessions)
    }

    private fun assess(
        target: StrengthGoalTarget,
        date: LocalDate?,
        sessions: List<StrengthSession>,
        perWeek: Int = 3,
        equipment: Set<ExerciseMetadata.Equipment>? = null,
        easier: Int = 0,
    ) =
        StrengthGoalFeasibility.assess(
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            target,
            date,
            ExerciseCatalog.definition((target as? Performance)?.exerciseId)?.exercise(),
            sessions,
            StrengthGoalFeasibility.Context(today, start, perWeek, equipment, null, easier),
        )

    private val recent =
        listOf(
            session(-10, "back-squat", set(10, 85.0)),
            session(-3, "back-squat", set(10, 87.0), set(3, 110.0)),
        )

    @Test
    fun theOwnersSquatExampleHasRoomInAYearAndNotInAMonth() {
        val year = assess(squat, today.plusDays(340), recent, easier = 8)
        assertEquals(State.REASONABLE, year.state)
        assertEquals(87.0, year.current?.set?.kilograms())
        assertEquals(State.AMBITIOUS, assess(squat, today.plusDays(30), recent).state)
        assertEquals(State.BASELINE_READY, assess(squat, null, recent).state)
        for (a in listOf(year, assess(squat, today.plusDays(30), recent))) for (text in
            a.reasons + a.summary) assertFalse('%' in text, text)
    }

    @Test
    fun missingOldOrShortEvidenceIsNeverGuessedFrom() {
        assertEquals(State.BASELINE_NEEDED, assess(squat, null, emptyList()).state)
        assertEquals(State.BASELINE_NEEDED, assess(squat, null, recent.take(1)).state)
        val old = listOf(session(-200, "back-squat", set(10, 100.0)))
        val stale = assess(squat, null, old)
        assertEquals(State.BASELINE_NEEDED, stale.state)
        assertTrue(stale.alreadyDone)
        val short =
            listOf(
                session(-9, "back-squat", set(3, 120.0)),
                session(-2, "back-squat", set(3, 125.0)),
            )
        assertEquals(State.UNCERTAIN, assess(squat, null, short).state)
        assertTrue(assess(squat.copy(kilograms = 85.0), null, recent).alreadyDone)
        assertEquals(State.UNCERTAIN, assess(squat.copy(kilograms = 150.0), null, recent).state)
    }

    @Test
    fun missingEquipmentDaysOrAPastDateAreIncompatible() {
        assertEquals(State.INCOMPATIBLE, assess(squat, null, recent, equipment = emptySet()).state)
        assertEquals(State.INCOMPATIBLE, assess(squat, today, recent).state)
        assertEquals(State.INCOMPATIBLE, assess(Consistency(4, 8), null, emptyList()).state)
        assertEquals(State.REASONABLE, assess(Consistency(3, 8), null, emptyList()).state)
    }

    @Test
    fun aFinishedGoalKeepsItsEvidenceAndCannotBeEdited() {
        val g = goal(StrengthGoalKind.LOAD_AND_REPETITIONS, squat)
        val done = g.completed(day(3), reached(squat, session(1, "back-squat", set(10, 100.0))))
        assertEquals("d1-back-squat", done.result?.workoutId)
        assertFails { done.edited(day(4), note = "x") }
        assertEquals(done.result, done.archived(day(5)).result)
        assertEquals(StrengthGoal.Status.ACTIVE, g.paused(day(1)).resumed(day(2)).status)
    }
}
