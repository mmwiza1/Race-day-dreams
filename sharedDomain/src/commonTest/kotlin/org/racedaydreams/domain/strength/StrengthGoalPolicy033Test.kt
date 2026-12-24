package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

class StrengthGoalPolicy033Test {
    private val now = Instants.ofEpochSecond(1798102800L)
    private val today = CalendarDates.of(2026, 12, 24)
    private val days =
        listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.TUESDAY,
        )

    private fun goal(
        kind: StrengthGoalKind,
        target: StrengthGoalTarget,
        priority: StrengthGoal.Priority = StrengthGoal.Priority.PRIMARY,
        id: String = kind.name,
    ) = StrengthGoal(id, kind, target, priority, now, Offsets.ofTotalSeconds(0))

    private fun lift(id: String, kg: Double, reps: Int) =
        StrengthGoalTarget.Performance(id, kg, ExerciseConventions.load(id)!!, reps)

    private val squat = goal(StrengthGoalKind.LOAD_AND_REPETITIONS, lift("back-squat", 100.0, 10))

    private fun policy(vararg goals: StrengthGoal) =
        StrengthGoalPolicy.of(StrengthGoals(goals.toList()), emptyList(), now, today)

    private fun settings(
        frequency: Int = 3,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        equipment: Set<String> = setOf("full gym"),
        minutes: Int = 60,
        priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
    ) =
        GymProgramme.Settings(
            GymProgramme.Goal.GENERAL,
            priority,
            experience,
            days.take(frequency).toSet(),
            frequency,
            equipment,
            minutes,
            GymProgramme.Effort.RPE,
        )

    private fun block(
        goals: StrengthGoalPolicy,
        settings: GymProgramme.Settings = settings(),
        excluded: Set<String> = emptySet(),
    ) =
        GymProgrammeGenerator()
            .generate(
                "p",
                1,
                now,
                "test",
                settings,
                CalendarDates.of(2026, 12, 28),
                emptyList(),
                emptyList(),
                emptySet(),
                excluded,
                goals,
            )

    private fun GymProgramme.week(n: Int) = sessions().take(n).map { it.exercises() }

    private fun exposures(week: List<List<GymProgramme.Prescription>>, id: String) =
        week.count { session -> session.any { it.exerciseId() == id } }

    @Test
    fun noGoalAndAnEmptyPolicyGiveTheSameProgramme() {
        for (frequency in 1..5) assertEquals(
            GymProgrammeGenerator()
                .generate(
                    "p",
                    1,
                    now,
                    "test",
                    settings(frequency),
                    CalendarDates.of(2026, 12, 28),
                    emptyList(),
                    emptyList(),
                )
                .toString(),
            block(policy(), settings(frequency)).toString(),
        )
    }

    @Test
    fun theMainGoalExerciseIsPractisedTwiceAWeekAndFirst() {
        for (frequency in 2..5) {
            val week = block(policy(squat), settings(frequency)).week(frequency)
            assertEquals(2, exposures(week, "back-squat"), "$frequency sessions")
            for (session in
                week.filter { s -> s.any { it.exerciseId() == "back-squat" } }) assertEquals(
                "back-squat",
                session.first().exerciseId(),
            )
        }
        assertEquals(1, exposures(block(policy(squat), settings(1)).week(1), "back-squat"))
    }

    @Test
    fun aWeightForRepetitionsGoalPractisesItsOwnCountAndAHeavierShorterSet() {
        val sets = block(policy(squat)).week(3).flatten().filter { it.exerciseId() == "back-squat" }
        assertEquals(listOf(8 to 10, 5 to 7), sets.map { it.minimumReps() to it.maximumReps() })
        assertTrue(sets.all { it.maximumRpe() <= 8 && it.referenceLoadKg() == null })
    }

    @Test
    fun maximumStrengthNeverPrescribesASingle() {
        val goals = policy(goal(StrengthGoalKind.MAXIMUM_STRENGTH, lift("deadlift", 140.0, 1)))
        val dated = dated(goals, 12)
        val targets =
            dated
                .blocks()
                .flatMap { it.workouts() }
                .flatMap { it.definition().slots() }
                .filter { it.exercise().id() == "deadlift" }
                .map { it.target()!! }
        assertTrue(targets.isNotEmpty())
        assertTrue(
            targets.all {
                it.minimumReps()!! >= 2 &&
                    it.effort()!!.maximum() <= 8.0 &&
                    it.referenceLoadKg() == null
            }
        )
    }

    private fun dated(goals: StrengthGoalPolicy, weeks: Int, frequency: Int = 3) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "d",
                    now,
                    "Test",
                    StrengthProgramme.Settings(
                        GymProgramme.Goal.STRENGTH,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        days.take(frequency).toSet(),
                        frequency,
                        60,
                        GymNowWorkouts.capabilities(setOf("full gym")),
                    ),
                    CalendarDates.of(2026, 12, 28),
                    weeks,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    true,
                    goals = goals,
                )
            )

    @Test
    fun theDatedBuilderPractisesTheTargetInEveryWeek() {
        for (frequency in 1..5) {
            val programme = dated(policy(squat), 8, frequency)
            val weeks = programme.blocks().flatMap { it.workouts() }.chunked(frequency)
            for (week in weeks) assertEquals(
                // Push, pull, legs over five days has one leg day.
                if (frequency == 1 || frequency == 5) 1 else 2,
                week.count { w ->
                    w.definition().slots().any { it.exercise().id() == "back-squat" }
                },
            )
            assertTrue(weeks.flatten().all { w -> w.expectedMinutes() <= 60 })
        }
    }

    @Test
    fun aSecondGoalGetsOneSessionAndTheMainGoalKeepsTwo() {
        val bench =
            goal(
                StrengthGoalKind.MAXIMUM_STRENGTH,
                lift("bench-press", 90.0, 1),
                StrengthGoal.Priority.SECONDARY,
            )
        val week = block(policy(squat, bench)).week(3)
        assertEquals(2, exposures(week, "back-squat"))
        assertTrue(exposures(week, "bench-press") >= 1)
    }

    @Test
    fun aGoalThatCannotBeEquippedIsExplainedAndNothingIsSubstituted() {
        val programme = block(policy(squat), settings(equipment = setOf("dumbbells")))
        assertEquals(0, exposures(programme.week(3), "back-squat"))
        assertTrue(programme.tradeoffs().any { "does not fit this equipment" in it })
        val excluded = block(policy(squat), excluded = setOf("back-squat"))
        assertEquals(0, exposures(excluded.week(3), "back-squat"))
    }

    @Test
    fun repetitionAndHoldGoalsStayShortOfTheLimit() {
        val pullUps =
            goal(
                StrengthGoalKind.BODYWEIGHT_REPETITIONS,
                StrengthGoalTarget.Performance("pull-up", repetitions = 10),
            )
        val plank =
            goal(
                StrengthGoalKind.HOLD,
                StrengthGoalTarget.Performance("plank", seconds = 180),
                StrengthGoal.Priority.SECONDARY,
            )
        val week = block(policy(pullUps, plank)).week(3).flatten()
        assertTrue(
            week
                .filter { it.exerciseId() == "pull-up" }
                .let { s -> s.isNotEmpty() && s.all { it.maximumReps() in 1..5 } }
        )
        assertTrue(week.filter { it.exerciseId() == "plank" }.any { it.seconds() == 30 })
    }

    @Test
    fun maintenanceUsesTwoSetsAtTheSameEffort() {
        val usual = block(StrengthGoalPolicy.NONE).week(3).flatten()
        val kept =
            block(policy(goal(StrengthGoalKind.MAINTENANCE, StrengthGoalTarget.None)))
                .week(3)
                .flatten()
        assertTrue(kept.all { it.sets() <= 2 })
        assertEquals(usual.maxOf { it.maximumRpe() }, kept.maxOf { it.maximumRpe() })
    }

    @Test
    fun climbingSupportLeavesOutGripAndBicepsButKeepsAPull() {
        val week =
            block(
                    policy(goal(StrengthGoalKind.BOULDERING_SUPPORT, StrengthGoalTarget.None)),
                    settings(4, minutes = 75),
                )
                .week(4)
        val roles = week.flatten().map { ExerciseMetadataCatalog.require(it.exerciseId()) }
        assertTrue(
            roles.none {
                it.primaryRole() == ExerciseMetadata.Role.CARRY ||
                    it.primaryRole() == ExerciseMetadata.Role.GRIP
            }
        )
        assertTrue(
            roles.any {
                it.primaryRole() == ExerciseMetadata.Role.HORIZONTAL_PULL ||
                    it.primaryRole() == ExerciseMetadata.Role.VERTICAL_PULL
            }
        )
    }

    @Test
    fun aBeginnerGetsNoOverheadPressAboveTheirLevel() {
        for (equipment in listOf(setOf("dumbbells"), setOf("kettlebells"))) {
            val programme =
                block(
                    StrengthGoalPolicy.NONE,
                    settings(3, GymProgramme.Experience.BEGINNER, equipment),
                )
            for (row in programme.week(3).flatten()) {
                val metadata = ExerciseMetadataCatalog.require(row.exerciseId())
                assertTrue(
                    metadata.suitability().appropriateFor(GymProgramme.Experience.BEGINNER) ||
                        metadata.primaryRole() == ExerciseMetadata.Role.HORIZONTAL_PULL,
                    row.exerciseId(),
                )
            }
        }
    }

    @Test
    fun gymNowUsesTheGoalOnlyWhenItFitsTheFocus() {
        fun now(focus: GymNowWorkouts.Focus) =
            GymNowWorkouts.generate(
                    "g",
                    now,
                    GymNowWorkouts.Request(
                        45,
                        setOf("full gym"),
                        focus,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    ),
                    goals = policy(squat),
                )
                .definition()
                .slots()
                .map { it.exercise().id() }
        assertEquals("back-squat", now(GymNowWorkouts.Focus.FULL_BODY).first())
        assertEquals("back-squat", now(GymNowWorkouts.Focus.LOWER).first())
        assertFalse("back-squat" in now(GymNowWorkouts.Focus.UPPER))
    }

    @Test
    fun conflictsAreExplainedAndNeverChangeAGoal() {
        val deadlift =
            goal(
                StrengthGoalKind.MAXIMUM_STRENGTH,
                lift("romanian-deadlift", 140.0, 1),
                StrengthGoal.Priority.SECONDARY,
            )
        val goals = StrengthGoals(listOf(squat, deadlift))
        assertTrue(StrengthGoalConflicts.find(StrengthGoals(listOf(squat)), 3, today).isEmpty())
        val race = StrengthGoalConflicts.find(goals, 3, today, races = listOf(today.plusDays(20)))
        assertTrue(race.any { "race" in it.summary })
        assertTrue(
            StrengthGoalConflicts.find(StrengthGoals(listOf(squat)), 3, today, runningFirst = true)
                .single()
                .summary
                .contains("running first")
        )
        val pull =
            goal(
                StrengthGoalKind.BODYWEIGHT_REPETITIONS,
                StrengthGoalTarget.Performance("pull-up", repetitions = 10),
            )
        assertTrue(
            StrengthGoalConflicts.find(StrengthGoals(listOf(pull)), 3, today, climbsPerWeek = 2)
                .any { "Climbing" in it.summary }
        )
    }
}
