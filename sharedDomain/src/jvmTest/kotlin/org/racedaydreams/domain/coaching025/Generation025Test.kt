package org.racedaydreams.domain.coaching025

import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GenerationReview
import org.racedaydreams.domain.strength.GymNowWorkouts
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.ProgrammeTime
import org.racedaydreams.domain.strength.RecoveryDemand
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.TrainingClassification

/** 0.25 Part 8D: catalogue-driven generation, durations, history, races and hybrid notes. */
class Generation025Test {
    private val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    private val fullGym = setOf("full gym")

    private fun settings(
        goal: GymProgramme.Goal = GymProgramme.Goal.GENERAL,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
        days: Set<DayOfWeek> = mwf,
        frequency: Int = 3,
        equipment: Set<String> = fullGym,
        minutes: Int = 60,
    ) =
        GymProgramme.Settings(
            goal,
            priority,
            experience,
            days,
            frequency,
            equipment,
            minutes,
            GymProgramme.Effort.RPE,
        )

    private fun generate(
        settings: GymProgramme.Settings,
        runs: List<PlannedWorkout> = emptyList(),
        actual: List<StrengthSession> = emptyList(),
    ) =
        SixWeeks()
            .generate(
                "p",
                1,
                start.atStartOfDay().toInstant(utc),
                "test",
                settings,
                start,
                runs,
                actual,
            )

    private fun run(day: LocalDate, category: WorkoutCategory) =
        PlannedWorkout("run-$day", day, category, null, null, emptyList(), null)

    private fun roles(programme: StrengthProgramme): Set<Role> =
        programme
            .sessions()
            .flatMap { s ->
                s.exercises().flatMap { ExerciseMetadataCatalog.require(it.exerciseId()).roles() }
            }
            .toSet()

    private fun week(programme: StrengthProgramme, index: Int) =
        programme.sessions().filter {
            it.date() >= start.plusWeeks(index.toLong()) && it.date() < start.plusWeeks(index + 1L)
        }

    @Test
    fun everyProfileWithPullingEquipmentCoversBothPullPlanesAndAHinge() {
        val equipments =
            listOf(
                fullGym,
                setOf("dumbbells", "bench", "pull-up bar"),
                setOf("barbell", "squat rack", "bench", "pull-up bar"),
            )
        for (equipment in equipments) for (frequency in listOf(2, 3, 4)) for (experience in
            GymProgramme.Experience.entries) {
            val days = DayOfWeek.entries.take(frequency + 1).toSet()
            val programme =
                generate(
                    settings(
                        experience = experience,
                        days = days,
                        frequency = frequency,
                        equipment = equipment,
                    )
                )
            val covered = roles(programme)
            val label = "$equipment f=$frequency $experience"
            assertTrue(Role.HORIZONTAL_PULL in covered || Role.VERTICAL_PULL in covered, label)
            // 0.36 (COACH-06): full pull-ups are the only vertical pull without a gym, and they are
            // not planned for beginners. The programme says so instead.
            if (experience == GymProgramme.Experience.BEGINNER && "full gym" !in equipment)
                assertTrue(
                    programme.tradeoffs().any { "full pull-ups are not planned" in it.lowercase() },
                    "pull-up note $label",
                )
            else assertTrue(Role.VERTICAL_PULL in covered, "vertical pull $label")
            assertTrue(Role.HINGE in covered || Role.HIP_EXTENSION in covered, "hinge $label")
            assertTrue(Role.SQUAT in covered || Role.UNILATERAL in covered, "squat $label")
        }
    }

    @Test
    fun beginnersOnlyGetSuitableExercisesWhenTheEquipmentAllowsIt() {
        for (equipment in listOf(fullGym, setOf("dumbbells", "bench"), setOf("bodyweight"))) {
            val programme =
                generate(
                    settings(experience = GymProgramme.Experience.BEGINNER, equipment = equipment)
                )
            for (s in programme.sessions()) for (p in s.exercises()) assertTrue(
                ExerciseMetadataCatalog.require(p.exerciseId())
                    .suitability()
                    .appropriateFor(GymProgramme.Experience.BEGINNER) ||
                    programme.tradeoffs().any { it.contains("more complex variation") },
                "${p.exerciseId()} for $equipment",
            )
        }
        // Gym Now and the programme apply the same rule, so a beginner one-off needs no warning.
        val oneOff =
            GymNowWorkouts.generate(
                "one-off",
                start.atStartOfDay().toInstant(utc),
                GymNowWorkouts.Request(
                    45,
                    fullGym,
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.BEGINNER,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                ),
            )
        assertTrue(oneOff.limitations().none { it.contains("more complex variation") })
    }

    @Test
    fun twentyMinuteSessionsHoldLegsPushAndPullWithinTheirLength() {
        val programme = generate(settings(minutes = 20))
        for (s in week(programme, 0)) {
            val roles =
                s.exercises()
                    .flatMap { ExerciseMetadataCatalog.require(it.exerciseId()).roles() }
                    .toSet()
            assertTrue(
                roles.any { it == Role.SQUAT || it == Role.HINGE || it == Role.HIP_EXTENSION },
                s.title(),
            )
            assertTrue(
                roles.any { it == Role.HORIZONTAL_PUSH || it == Role.VERTICAL_PUSH },
                s.title(),
            )
            assertTrue(
                roles.any { it == Role.HORIZONTAL_PULL || it == Role.VERTICAL_PULL },
                s.title(),
            )
            assertTrue(s.estimatedMinutes() <= 20, s.title())
            assertTrue(s.exercises().all { it.sets() <= 2 })
        }
    }

    @Test
    fun longSessionsAreFilledButNeverPadded() {
        for (goal in GymProgramme.Goal.entries) for (frequency in listOf(3, 4, 5)) {
            val days = DayOfWeek.entries.take(frequency + 1).toSet()
            val programme =
                generate(settings(goal = goal, days = days, frequency = frequency, minutes = 75))
            for (s in week(programme, 0)) {
                val estimate = s.estimatedMinutes()
                assertTrue(estimate <= 75, "${s.title()} $goal $estimate")
                assertTrue(
                    estimate * 10 >= 75 * 7 ||
                        programme.tradeoffs().any { it.contains("Estimated about") },
                    "${s.title()} $goal $estimate",
                )
                assertTrue(
                    s.exercises().sumOf { it.sets() } <=
                        ProgrammeTime.maxSessionSets(GymProgramme.Experience.EXPERIENCED, false, 75)
                )
                assertEquals(s.exercises().size, s.exercises().map { it.exerciseId() }.toSet().size)
            }
        }
    }

    @Test
    fun accessoriesUseAccessoryTargetsAndMainLiftsKeepTheGoalRange() {
        val programme =
            generate(
                settings(
                    goal = GymProgramme.Goal.STRENGTH,
                    frequency = 4,
                    days = DayOfWeek.entries.take(5).toSet(),
                    minutes = 75,
                )
            )
        for (s in programme.sessions()) for (p in s.exercises()) {
            if (p.minimumReps() == 0) continue
            if (ProgrammeTime.accessory(p.exerciseId()))
                assertEquals(8, p.minimumReps(), p.exerciseId())
            // The first lift is the heaviest; the others use a slightly higher range.
            else assertTrue(p.minimumReps() in 3..5, p.exerciseId())
        }
    }

    private fun history(
        weeks: Int,
        endDaysBefore: Long,
        rpe: Double? = null,
    ): List<StrengthSession> =
        (0 until weeks).map { w ->
            val day = start.minusDays(endDaysBefore + 7L * w)
            session(
                "h$w",
                day,
                null,
                exercise("back-squat") to List(3) { i -> set("h$w-$i", 5, 100.0, rpe = rpe) },
            )
        }

    @Test
    fun returningAthletesGetARebuildingWeekAndNoAssumedLoads() {
        val base = settings()
        val none = generate(base)
        val returning = generate(base, actual = history(12, endDaysBefore = 70))
        val week1 = week(returning, 0).flatMap { it.exercises() }
        val week3 = week(returning, 2).flatMap { it.exercises() }
        // Never more sets than the usual week, and clearly fewer over the whole week.
        val usual = week(returning, 2).flatMap { w -> w.exercises().map { w.title() to it } }
        for (w in week(returning, 0)) for (e in w.exercises()) {
            assertTrue(e.maximumRpe() <= 6)
            val later =
                usual.firstOrNull { (t, u) -> t == w.title() && u.exerciseId() == e.exerciseId() }
            if (later != null) assertTrue(e.sets() <= later.second.sets(), e.exerciseId())
        }
        assertTrue(week1.sumOf { it.sets() } * 10 <= week3.sumOf { it.sets() } * 7)
        assertTrue(week(returning, 1).flatMap { it.exercises() }.all { it.maximumRpe() <= 7 })
        assertTrue(returning.tradeoffs().any { it.contains("10 weeks before this programme") })
        assertTrue(
            returning.sessions().all { s -> s.exercises().all { it.referenceLoadKg() == null } }
        )
        // No history means nothing to return from, so no rebuilding week.
        assertEquals(
            week(none, 2).flatMap { it.exercises() }.map { it.sets() },
            week3.map { it.sets() },
        )
        // A four-week gap rebuilds week 1 only.
        val shortGap = generate(base, actual = history(6, endDaysBefore = 28))
        assertTrue(week(shortGap, 1).flatMap { it.exercises() }.all { it.maximumRpe() == 8 })
    }

    @Test
    fun lighterWeeksAreAdaptiveNotUnconditional() {
        val base = settings()
        // A lighter week is one set fewer than the same exercise in a usual week, with the lower
        // effort ceiling. The first week is already gentler, so the second is the usual one.
        fun lighter(programme: StrengthProgramme, index: Int): Boolean {
            if (index <= 1) return false
            return week(programme, index).zip(week(programme, 1)).all { (light, usual) ->
                light.exercises().map { it.exerciseId() to it.sets() } ==
                    usual.exercises().map { it.exerciseId() to maxOf(1, it.sets() - 1) } &&
                    light.exercises().all { it.maximumRpe() == 7 }
            }
        }
        // 0.25 Part 8G (§10): continuity alone is calendar-based and no longer enough; it needs
        // sustained recorded effort (RPE 7.5+) or a demanding block.
        val comfortable = generate(base, actual = history(8, endDaysBefore = 2))
        assertTrue((0 until 6).none { lighter(comfortable, it) })
        val continuous = generate(base, actual = history(8, endDaysBefore = 2, rpe = 8.0))
        assertTrue(lighter(continuous, 5))
        assertFalse(lighter(continuous, 3))
        assertTrue(continuous.tradeoffs().any { it.contains("8 consecutive weeks") })
        assertTrue(continuous.tradeoffs().any { it.contains("averaging RPE 8") })
        val demanding =
            generate(
                settings(goal = GymProgramme.Goal.STRENGTH),
                actual = history(8, endDaysBefore = 2),
            )
        assertTrue(demanding.tradeoffs().any { it.contains("programme itself is demanding") })
        val hard = generate(base, actual = history(2, endDaysBefore = 2, rpe = 9.0))
        assertTrue(lighter(hard, 3))
        assertTrue(hard.tradeoffs().any { it.contains("not a measurement of fatigue") })
        // Missing effort is not low effort and short history earns no lighter week.
        val short = generate(base, actual = history(3, endDaysBefore = 2))
        assertTrue((0 until 6).none { lighter(short, it) })
        assertTrue((0 until 6).none { lighter(generate(base), it) })
    }

    @Test
    fun racesRemoveDemandingLowerWorkNearbyAndEachRaceIsHandled() {
        val firstRace = start.plusDays(18) // Friday of week 3
        val secondRace = start.plusDays(32) // Friday of week 5
        val runs =
            listOf(run(firstRace, WorkoutCategory.RACE), run(secondRace, WorkoutCategory.RACE))
        val programme = generate(settings(goal = GymProgramme.Goal.SUPPORT_RUNNING), runs)
        for (race in listOf(firstRace, secondRace)) {
            val near =
                programme.sessions().filter {
                    val before = race.toEpochDay() - it.date().toEpochDay()
                    before in -1L..2L
                }
            assertTrue(near.isNotEmpty())
            assertTrue(near.none { it.lowerBody() }, "$race")
            val raceWeek =
                programme.sessions().filter { race.toEpochDay() - it.date().toEpochDay() in 3L..6L }
            for (s in raceWeek) for (p in s.exercises()) assertTrue(p.maximumRpe() <= 7)
        }
        // Normal training resumes between races when there is room (week 4).
        assertTrue(week(programme, 3).any { it.lowerBody() })
        assertEquals(1, programme.tradeoffs().count { "before to the day after a race" in it })
    }

    @Test
    fun hybridAthletesKeepLowerWorkEachWeekAndNotesAreNotRepeated() {
        val runs =
            (0 until 42).mapNotNull { d ->
                val day = start.plusDays(d.toLong())
                when (day.dayOfWeek) {
                    DayOfWeek.TUESDAY -> run(day, WorkoutCategory.INTERVALS)
                    DayOfWeek.THURSDAY -> run(day, WorkoutCategory.TEMPO_THRESHOLD_RUN)
                    DayOfWeek.SATURDAY -> run(day, WorkoutCategory.LONG_RUN)
                    else -> null
                }
            }
        for (priority in GymProgramme.Priority.entries) {
            val programme =
                generate(
                    settings(
                        priority = priority,
                        days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                    ),
                    runs,
                )
            for (w in 0 until 6) assertTrue(
                week(programme, w).any { it.lowerBody() },
                "$priority week $w",
            )
            // Upper-emphasis days must not remove a whole lower pattern from the block.
            val covered = roles(programme)
            assertTrue(Role.SQUAT in covered && Role.HINGE in covered, "$priority $covered")
            assertEquals(programme.tradeoffs().size, programme.tradeoffs().toSet().size)
            assertTrue(programme.tradeoffs().size <= 8, "$priority ${programme.tradeoffs()}")
            if (priority == GymProgramme.Priority.STRENGTH_FIRST)
                // 0.41: one session may give way in a long row of hard leg days; two always stay.
                for (w in 0 until 6) {
                    val sessions = week(programme, w)
                    assertTrue(sessions.count { it.title().contains("upper emphasis") } <= 1)
                    assertTrue(sessions.count { it.lowerBody() } >= 2, "week $w")
                }
            else assertTrue(programme.sessions().any { it.title().contains("upper emphasis") })
        }
    }

    @Test
    fun lightAccessoryWorkDoesNotTriggerAConflictButAdductorWorkCounts() {
        fun p(id: String, sets: Int) =
            GymWorkoutDefinition.Slot(
                id,
                ExerciseCatalog.definition(id)!!.exercise(),
                if (id == "plank")
                    GymWorkoutDefinition.Target(sets, null, null, 30, null, null, 60, null)
                else GymWorkoutDefinition.Target(sets, 8, 12, null, null, null, 60, null),
                null,
            )
        fun lowerConflict(slots: List<GymWorkoutDefinition.Slot>) = RunConflicts.lowerBody(slots)
        assertFalse(lowerConflict(listOf(p("standing-calf-raise", 3), p("plank", 3))))
        assertTrue(lowerConflict(listOf(p("back-squat", 2))))
        // Light adductor accessory work counts as lower-body exposure but does not warn
        // like a demanding compound; a moderate adductor-led lift does.
        val light = TrainingClassification.find("cable-hip-adduction")!!
        assertTrue(MuscleRegion.ADDUCTORS in light.direct() && light.lowerBody())
        assertFalse(lowerConflict(listOf(p("cable-hip-adduction", 3))))
        val lateral = TrainingClassification.find("lateral-lunge")!!
        assertTrue(MuscleRegion.ADDUCTORS in lateral.direct())
        assertEquals(RecoveryDemand.MODERATE, lateral.demand())
        assertTrue(lowerConflict(listOf(p("lateral-lunge", 4))))
    }

    @Test
    fun gymOnlyUsersGetCompleteProgrammesWithoutRunningData() {
        for (goal in GymProgramme.Goal.entries) {
            val programme =
                generate(settings(goal = goal, priority = GymProgramme.Priority.STRENGTH_FIRST))
            assertEquals(18, programme.sessions().size)
            assertTrue(
                programme.tradeoffs().none { it.contains(" run") || it.contains("race") },
                "$goal",
            )
            assertTrue(Role.VERTICAL_PULL in roles(programme))
        }
    }

    /**
     * Tripwire for Part 8E.3 and later additions: the 311 exercises present when 8D closed each
     * have a generation decision (reviewed core list, approved or retained). A new built-in
     * exercise must be added to GenerationReview.approved or GenerationReview.retained, and
     * excluded() must cover it, before this count is raised (PART_8E_HANDOVER_CONTRACT.md §5).
     */
    @Test
    fun newBuiltInExercisesNeedAGenerationDecisionBeforeTheyCanBeGenerated() {
        assertEquals(
            516,
            ExerciseCatalog.definitions().size,
            "New exercises: record a GenerationReview decision, then update this count.",
        )
        val baseline = ExerciseCatalog.definitions().take(311).map { it.exercise().id() }.toSet()
        val added = ExerciseCatalog.exercises().map { it.id() }.toSet() - baseline
        for (id in added) {
            assertTrue((id in GenerationReview.approved) xor (id in GenerationReview.retained), id)
            assertEquals(
                id in GenerationReview.retained,
                ExerciseCatalog.excludedFromAutomaticGeneration(id),
                id,
            )
        }
    }

    @Test
    fun retainedAdditionsAreNeverGeneratedAndGenerationIsDeterministic() {
        for (goal in GymProgramme.Goal.entries) for (equipment in
            listOf(
                fullGym,
                setOf("dumbbells", "bench", "resistance bands", "band anchor", "stable step"),
                setOf("bodyweight"),
            )) {
            val s = settings(goal = goal, equipment = equipment, minutes = 75)
            val programme = generate(s)
            assertEquals(programme, generate(s))
            for (session in programme.sessions()) for (p in session.exercises()) assertTrue(
                // 0.41: mobility drills belong to the mobility aim, and only to that one.
                p.exerciseId() !in GenerationReview.retained ||
                    TrainingAims.mobility(p.exerciseId(), goal),
                p.exerciseId(),
            )
        }
    }

    /** Writes the issue #65 before/after eligibility report; fails when it is out of date. */
    @Test
    fun eligibilityReportMatchesRecordedOutput() {
        val report = EligibilityReport025.render()
        val file = File("../docs/strength-coaching-0.25/generation-eligibility.txt")
        if (System.getenv("REGENERATE_ELIGIBILITY_REPORT") == "1") file.writeText(report)
        assertEquals(file.readText(), report, "Regenerate ${file.path}")
    }
}
