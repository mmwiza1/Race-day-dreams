package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.GymProgramme.Goal
import org.racedaydreams.domain.time.*

/** 0.41 E: muscles to favour or spare, by day or always, and what each aim really changes. */
class MuscleWishes041Test {
    private val at =
        Instants.ofEpochSecond(CalendarDates.of(2026, 12, 30).toEpochDay() * 86400 + 10 * 3600)
    private val start = CalendarDates.of(2027, 1, 4)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val monday = DayOfWeek.MONDAY
    private val wednesday = DayOfWeek.WEDNESDAY
    private val friday = DayOfWeek.FRIDAY

    private fun settings(
        week: TrainingWeek? = null,
        goal: Goal = Goal.GENERAL,
        days: Set<DayOfWeek> = setOf(monday, wednesday, friday),
        minutes: Int = 45,
        priority: GymProgramme.Priority = GymProgramme.Priority.STRENGTH_FIRST,
    ) =
        StrengthProgramme.Settings(
            goal,
            priority,
            GymProgramme.Experience.INTERMEDIATE,
            days,
            days.size,
            minutes,
            gym,
            week,
        )

    private fun programme(
        settings: StrengthProgramme.Settings,
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Wishes",
                    settings,
                    start,
                    8,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                    goals = goals,
                )
            )

    private fun StrengthProgramme.on(day: DayOfWeek) =
        workouts().filter { it.date().getDayOfWeek() == day }

    private fun StrengthProgramme.Workout.main() =
        definition().slots().map { ExerciseMetadataCatalog.require(it.exercise().id()) }

    private fun StrengthProgramme.sets(area: BodyArea) =
        workouts().sumOf { w ->
            w.definition().slots().sumOf {
                if (area in ExerciseMetadataCatalog.require(it.exercise().id()).primaryAreas())
                    it.target()!!.sets()
                else 0
            }
        }

    @Test
    fun aFavouriteGetsMoreAndTheWholeBodyStays() {
        for (area in
            listOf(BodyArea.CHEST, BodyArea.CALVES, BodyArea.BICEPS, BodyArea.HAMSTRINGS)) {
            val usual = programme(settings())
            val more = programme(settings(TrainingWeek(favour = setOf(area))))
            assertTrue(more.sets(area) > usual.sets(area), "$area ${usual.sets(area)}")
            // The bigger movements stay in every session.
            for (workout in more.workouts()) {
                val roles = workout.main().map { it.primaryRole() }
                assertTrue(roles.any { it == Role.HORIZONTAL_PULL || it == Role.VERTICAL_PULL })
                assertTrue(roles.any { it == Role.HORIZONTAL_PUSH || it == Role.VERTICAL_PUSH })
                assertTrue(workout.estimatedMinutes() <= 45)
            }
        }
    }

    @Test
    fun aSparedMuscleIsNeverAMainOne() {
        for (spare in
            listOf(
                setOf(BodyArea.SHOULDERS),
                setOf(BodyArea.QUADS, BodyArea.HAMSTRINGS, BodyArea.GLUTES),
                setOf(BodyArea.FOREARMS, BodyArea.BICEPS),
            )) for (days in listOf(setOf(monday, friday), DayOfWeek.entries.take(4).toSet())) {
            val made = programme(settings(TrainingWeek(spare = spare), days = days))
            assertTrue(
                made.workouts().all { w ->
                    w.main().none { m -> m.primaryAreas().any { it in spare } }
                }
            )
            assertTrue(made.workouts().all { it.definition().slots().size >= 2 })
            assertTrue(made.tradeoffs().any { "not a rest for an injury" in it })
        }
    }

    @Test
    fun eachDayTrainsWhatWasChosenForIt() {
        val week =
            TrainingWeek(
                mapOf(
                    monday to TrainingDay(favour = MuscleWishes.Preset.LOWER.areas),
                    wednesday to TrainingDay(favour = setOf(BodyArea.CHEST, BodyArea.TRICEPS)),
                    friday to TrainingDay(spare = setOf(BodyArea.QUADS)),
                )
            )
        val made = programme(settings(week))
        for (w in made.on(monday)) {
            assertEquals("Lower body", w.definition().title())
            assertTrue(
                w.main().none {
                    it.primaryAreas().any { a -> a == BodyArea.CHEST || a == BodyArea.LATS }
                }
            )
        }
        for (w in made.on(wednesday)) {
            assertEquals("Chest + Triceps", w.definition().title())
            assertTrue(w.main().any { BodyArea.CHEST in it.primaryAreas() })
            assertTrue(w.main().any { BodyArea.TRICEPS in it.primaryAreas() })
            assertTrue(w.main().none { it.primaryRole() == Role.SQUAT })
        }
        assertTrue(
            made.on(friday).all { w -> w.main().none { BodyArea.QUADS in it.primaryAreas() } }
        )
        assertTrue(
            made.on(friday).all { w ->
                w.main().any {
                    BodyArea.CHEST in it.primaryAreas() || BodyArea.SHOULDERS in it.primaryAreas()
                }
            }
        )
    }

    @Test
    fun aReadyChoiceForADayNeverCancelsWhatIsSparedEveryDay() {
        val spare = setOf(BodyArea.SHOULDERS)
        for (preset in MuscleWishes.Preset.entries) {
            val week =
                TrainingWeek(mapOf(friday to TrainingDay(favour = preset.areas)), spare = spare)
            val made = programme(settings(week))
            assertTrue(made.on(friday).all { it.definition().slots().size >= 2 })
            for (w in made.workouts()) assertTrue(
                w.main().none { m -> m.primaryAreas().any { it in spare } },
                "$preset",
            )
        }
        val legs = setOf(BodyArea.QUADS, BodyArea.HAMSTRINGS, BodyArea.GLUTES)
        val clash =
            TrainingWeek(
                mapOf(friday to TrainingDay(favour = MuscleWishes.Preset.LOWER.areas)),
                spare = legs,
            )
        assertTrue(programme(settings(clash)).on(friday).all { it.definition().slots().size >= 2 })
    }

    @Test
    fun aSparedGoalIsExplainedAndNotPlanned() {
        val goal =
            StrengthGoal(
                "squat",
                StrengthGoalKind.LOAD_AND_REPETITIONS,
                StrengthGoalTarget.Performance(
                    "back-squat",
                    100.0,
                    ExerciseConventions.Load.TOTAL,
                    10,
                ),
                StrengthGoal.Priority.PRIMARY,
                at,
                Offsets.ofTotalSeconds(0),
            )
        val goals = StrengthGoalPolicy.of(StrengthGoals(listOf(goal)), emptyList(), at, start)
        val spare = settings(TrainingWeek(spare = setOf(BodyArea.QUADS)))
        val made = programme(spare, goals)
        assertTrue(
            made.workouts().none { w ->
                w.definition().slots().any { it.exercise().id() == "back-squat" }
            }
        )
        assertTrue(made.tradeoffs().any { "a muscle you want to spare" in it })
        val missing =
            MissingGoal.of(
                listOf(goal),
                emptyList(),
                gym,
                emptySet(),
                spared = { MuscleWishes.sparedAlways(it, spare) },
            )
        assertEquals(MissingGoal.Reason.SPARED, missing.single().reason)
        // Spared on one day only, the goal keeps the others.
        val once =
            programme(
                settings(TrainingWeek(mapOf(friday to TrainingDay(spare = setOf(BodyArea.QUADS))))),
                goals,
            )
        assertTrue(
            once.workouts().any { w ->
                w.definition().slots().any { it.exercise().id() == "back-squat" }
            }
        )
    }

    @Test
    fun everyAimMakesASensibleAndDifferentWeek() {
        val seen = mutableMapOf<Any, Goal>()
        for (goal in Goal.entries) for (minutes in listOf(20, 45, 60)) for (experience in
            GymProgramme.Experience.entries) {
            val made =
                programme(
                    settings(goal = goal, minutes = minutes).let {
                        StrengthProgramme.Settings(
                            goal,
                            it.priority(),
                            experience,
                            it.days(),
                            3,
                            minutes,
                            gym,
                        )
                    }
                )
            for (w in made.workouts()) {
                assertTrue(w.estimatedMinutes() <= minutes, "$goal $minutes")
                assertTrue(
                    w.definition().slots().size >= 2,
                    "$goal $minutes $experience ${w.definition().slots().map { it.exercise().id() }}",
                )
            }
            if (minutes == 45 && experience == GymProgramme.Experience.INTERMEDIATE) {
                val week =
                    made.workouts().drop(9).take(3).map { w ->
                        w.definition().slots().map { it.exercise().id() to it.target() }
                    }
                assertNull(seen.put(week, goal), "$goal is the same as another aim")
                val roles = made.workouts().map { w -> w.main().map { it.primaryRole() } }
                when (goal) {
                    Goal.SUPPORT_CLIMBING ->
                        assertTrue(
                            roles.all { r ->
                                Role.CORE in r &&
                                    r.count {
                                        it == Role.HORIZONTAL_PULL || it == Role.VERTICAL_PULL
                                    } == 1 &&
                                    r.any {
                                        it == Role.SCAPULAR_CONTROL || it == Role.EXTERNAL_ROTATION
                                    }
                            },
                            "$roles",
                        )
                    Goal.SUPPORT_HYROX -> {
                        // Every week, not every workout: heavier weeks may leave one out.
                        assertTrue(
                            roles.chunked(3).all { w -> w.any { Role.CARRY in it } },
                            "$roles",
                        )
                        assertTrue(roles.count { Role.CARRY in it } * 3 >= roles.size * 2, "$roles")
                    }
                    Goal.BALANCE -> assertTrue(roles.all { Role.HIP_STABILITY in it }, "$roles")
                    Goal.MOBILITY ->
                        assertTrue(
                            roles.all { r -> r.count { it == Role.DYNAMIC_MOBILITY } >= 3 },
                            "$roles",
                        )
                    else -> {}
                }
            }
        }
    }

    @Test
    fun oneWorkoutCanSpareMusclesToo() {
        for (groups in listOf(emptySet(), setOf(GymNowWorkouts.MuscleGroup.BACK))) {
            val made =
                GymNowWorkouts.generate(
                    "now",
                    at,
                    GymNowWorkouts.Request(
                        45,
                        setOf("full gym"),
                        GymNowWorkouts.Focus.FULL_BODY,
                        Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                        groups,
                        spare = setOf(BodyArea.FOREARMS, BodyArea.BICEPS),
                    ),
                )
            assertTrue(
                made.definition().slots().none {
                    MuscleWishes.spared(
                        it.exercise().id(),
                        setOf(BodyArea.FOREARMS, BodyArea.BICEPS),
                    )
                }
            )
            assertTrue(made.limitations().any { "as you asked" in it })
        }
    }

    @Test
    fun readyChoicesPickTheSmallestSessionThatHoldsThem() {
        assertEquals("Push", MuscleWishes.template(setOf(BodyArea.CHEST, BodyArea.TRICEPS)))
        assertEquals("Upper", MuscleWishes.template(setOf(BodyArea.BICEPS, BodyArea.TRICEPS)))
        assertEquals("Lower", MuscleWishes.template(setOf(BodyArea.CALVES)))
        assertEquals("Full body", MuscleWishes.template(setOf(BodyArea.CALVES, BodyArea.CHEST)))
        assertEquals("Full body", MuscleWishes.template(setOf(BodyArea.TRUNK)))
        for (preset in MuscleWishes.Preset.entries) {
            assertEquals(preset.template, MuscleWishes.template(preset.areas))
            assertEquals(emptySet(), MuscleWishes.emphasis(preset.areas))
        }
    }
}
