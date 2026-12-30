package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.GymProgramme.Goal
import org.racedaydreams.domain.time.*

/** 0.41 F: any length from ten minutes, its own for each day, and less time on the day itself. */
class SessionTimes041Test {
    private val at =
        Instants.ofEpochSecond(CalendarDates.of(2026, 12, 30).toEpochDay() * 86400 + 10 * 3600)
    private val start = CalendarDates.of(2027, 1, 4)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val days = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    private fun settings(
        minutes: Int,
        goal: Goal = Goal.GENERAL,
        level: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        equipment: Set<ExerciseMetadata.Equipment> = gym,
        week: TrainingWeek? = null,
        priority: GymProgramme.Priority = GymProgramme.Priority.STRENGTH_FIRST,
    ) = StrengthProgramme.Settings(goal, priority, level, days.toSet(), 3, minutes, equipment, week)

    private fun programme(settings: StrengthProgramme.Settings) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Times",
                    settings,
                    start,
                    4,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    private fun areas(workout: GymWorkoutDefinition) = MuscleWishes.coverage(workout).first.toSet()

    @Test
    fun everyLengthIsALimitAndAShortWorkoutIsStillAWorkout() {
        val wrong = mutableListOf<String>()
        fun check(right: Boolean, what: String) {
            if (!right) wrong += what
        }
        val legs = setOf(BodyArea.QUADS, BodyArea.GLUTES, BodyArea.HAMSTRINGS)
        val upper = setOf(BodyArea.CHEST, BodyArea.SHOULDERS, BodyArea.UPPER_BACK, BodyArea.LATS)
        for (minutes in (10..60 step 5) + listOf(17, 75, 90, 150, 180)) for (goal in
            Goal.entries) for (level in GymProgramme.Experience.entries) for (equipment in
            listOf(gym, emptySet())) {
            val made = programme(settings(minutes, goal, level, equipment))
            for (w in made.workouts()) {
                val label =
                    "$minutes $goal $level ${equipment.size} ${w.definition().slots().map { it.exercise().id() }}"
                val slots = w.definition().slots()
                check(w.estimatedMinutes() <= minutes, "$label ${w.estimatedMinutes()}")
                check(
                    w.estimatedMinutes() == WorkoutDuration.estimatedMinutes(slots, minutes),
                    "estimate $label",
                )
                check(slots.size >= 2, label)
                // Said whenever clearly less than the time is used; never filled up with more.
                if (w.estimatedMinutes() * 100 < minutes * 85)
                    check(
                        "of $minutes minutes" in w.notes().orEmpty() ||
                            "week" in w.notes().orEmpty().lowercase(),
                        "$label ${w.notes()}",
                    )
                if (minutes <= 15 && goal != Goal.MOBILITY) {
                    check(areas(w.definition()).any { it in legs || it in upper }, label)
                    check(slots.none { ProgrammeTime.barbell(it.exercise().id()!!) }, label)
                }
            }
            // Over the week a short programme still trains legs and upper body.
            // Balance is legs and trunk, and climbing support is the upper body, when time is
            // short.
            if (minutes <= 15 && goal != Goal.BALANCE && goal != Goal.SUPPORT_CLIMBING) {
                val week = made.workouts().take(3).flatMap { areas(it.definition()) }.toSet()
                check(
                    week.any { it in legs } && week.any { it in upper },
                    "$minutes $goal $level $week",
                )
            }
        }
        assertEquals(emptyList(), wrong.distinct().take(25))
    }

    @Test
    fun eachDayHasItsOwnLength() {
        val week =
            TrainingWeek(
                mapOf(
                    DayOfWeek.MONDAY to TrainingDay(minutes = 20),
                    DayOfWeek.FRIDAY to TrainingDay(minutes = 35),
                )
            )
        val made = programme(settings(60, week = week))
        val limit = mapOf(DayOfWeek.MONDAY to 20, DayOfWeek.WEDNESDAY to 60, DayOfWeek.FRIDAY to 35)
        for ((day, minutes) in limit) {
            val workouts = made.workouts().filter { it.date().getDayOfWeek() == day }
            assertTrue(workouts.all { it.estimatedMinutes() <= minutes })
            assertTrue(workouts.any { it.estimatedMinutes() * 100 >= minutes * 85 }, "$day")
        }
        assertEquals(20, made.settings().on(DayOfWeek.MONDAY).sessionMinutes())
        assertNotNull(ProgrammeOverview.of(made, emptyList()))
    }

    @Test
    fun lessTimeTodayKeepsTheBigExercisesAndThePlannedTargets() {
        val planned = programme(settings(60, Goal.STRENGTH)).workouts()[5].definition()
        val same =
            TodayWorkout.within(TodayWorkout.Result(planned, emptyList(), planned.slots().size), 90)
        assertEquals(planned, same.definition)
        var before = Int.MAX_VALUE
        for (minutes in listOf(45, 30, 25, 20, 15, 10)) {
            val today =
                TodayWorkout.within(
                    TodayWorkout.Result(planned, emptyList(), planned.slots().size),
                    minutes,
                )
            assertTrue(today.minutes!! <= minutes)
            val slots = today.definition.slots()
            // The first lift is what the day is about.
            assertEquals(planned.slots()[0].exercise(), slots[0].exercise(), "$minutes")
            for (slot in slots) {
                val was = planned.slots().single { it.id() == slot.id() }
                assertEquals(was.exercise(), slot.exercise())
                assertEquals(was.target()!!.minimumReps(), slot.target()!!.minimumReps())
                assertEquals(was.target()!!.effort(), slot.target()!!.effort())
                assertTrue(slot.target()!!.sets() <= was.target()!!.sets())
                assertTrue(slot.target()!!.restSeconds()!! <= was.target()!!.restSeconds()!!)
            }
            val sets = slots.sumOf { it.target()!!.sets() }
            assertTrue(sets <= before)
            before = sets
            assertEquals(planned.slots().size - slots.size, today.changes.size)
        }
    }

    @Test
    fun verySmallWorkoutsSavedBefore041AreStillRecognised() {
        val definition = programme(settings(10)).workouts()[0].definition()
        val now = WorkoutDuration.estimatedMinutes(definition)
        // 3 and 5 minutes of warm-up, as 0.40 saved it for 20 and 45 minutes.
        for (saved in listOf(now, now + 2, now + 4)) assertTrue(
            StrengthWorkoutBudget.isCurrent(
                StrengthProgramme.Workout("w", start, saved, definition, null)
            ),
            "$saved",
        )
        assertFalse(
            StrengthWorkoutBudget.isCurrent(
                StrengthProgramme.Workout("w", start, now + 1, definition, null)
            )
        )
    }

    @Test
    fun timedBlocksAreNeverSquashed() {
        val made =
            ConditioningCoach.suggest(
                    "c",
                    at,
                    ConditioningCoach.Request(
                        60,
                        setOf("full gym"),
                        GymProgramme.Experience.INTERMEDIATE,
                    ),
                )
                .definition()
        val problem =
            assertFailsWith<IllegalArgumentException> {
                TodayWorkout.within(TodayWorkout.Result(made, emptyList(), made.slots().size), 30)
            }
        assertTrue("timed block" in problem.message!!)
    }

    @Test
    fun oneOffWorkoutsAndConditioningStartAtTenMinutes() {
        for (minutes in 10..60 step 5) for (level in GymProgramme.Experience.entries) for (kit in
            listOf("full gym", "bodyweight")) {
            for (objective in ConditioningCoach.Objective.entries) {
                val made =
                    ConditioningCoach.suggest(
                        "c",
                        at,
                        ConditioningCoach.Request(minutes, setOf(kit), level, objective),
                    )
                assertTrue(
                    WorkoutDuration.estimatedMinutes(made.definition()) <= minutes,
                    "$minutes $level $kit $objective",
                )
            }
            val made =
                GymNowWorkouts.generate(
                    "g",
                    at,
                    GymNowWorkouts.Request(
                        minutes,
                        setOf(kit),
                        GymNowWorkouts.Focus.FULL_BODY,
                        Goal.GENERAL,
                        level,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                    ),
                )
            assertTrue(WorkoutDuration.estimatedMinutes(made.definition(), minutes) <= minutes)
            assertTrue(made.definition().slots().size >= 2, "$minutes $level $kit")
        }
    }
}
