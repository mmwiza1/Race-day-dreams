package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.time.*

/**
 * PA26-025: a plan regenerated just after a race follows the app's own post-race advice. The audit
 * scenario: a half marathon on 25 Apr, a new half on 9 May set and regenerated on 26 Apr.
 */
class PostRaceRecoveryTest {
    private val start = CalendarDates.of(2027, 4, 26)
    private val at = Instants.ofEpochSecond(start.toEpochDay() * 86400)
    private val empty =
        RunnerBaseline.empty(Instants.ofEpochSecond(at.getEpochSecond() - 84 * 86400), at)
    private val days =
        setOf(
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )
    private val structured =
        setOf(
            WorkoutCategory.STEADY_RUN,
            WorkoutCategory.PROGRESSION_RUN,
            WorkoutCategory.TEMPO_THRESHOLD_RUN,
            WorkoutCategory.INTERVALS,
            WorkoutCategory.RACE_PACE_RUN,
            WorkoutCategory.TIME_TRIAL,
        )

    private fun baseline() =
        BaselineEngine.applyManualOverlay(
            empty,
            ManualBaselineInput(45.0, 5.0, 21.1, null, null, null, null, 8),
            at,
        )

    private fun profile(distance: RaceDistance, race: LocalDate) =
        UserProfile(
            RaceGoal(distance, "Race", race, GoalMode.FINISH, null),
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                days,
                days.size,
                DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun plan(
        distance: RaceDistance,
        next: LocalDate,
        completed: PostRaceRecovery.CompletedRace?,
        from: LocalDate = start,
    ) =
        OriginalTrainingPlanGenerator()
            .generate(
                PlanRequest(
                    profile(distance, next),
                    baseline(),
                    from,
                    emptySet(),
                    emptyList(),
                    null,
                    "BALANCED",
                    21.1,
                    completed,
                )
            )

    private fun since(w: PlannedWorkout, race: LocalDate) =
        w.date().toEpochDay() - race.toEpochDay()

    @Test
    fun auditScenarioWithoutTheConstraintStillPrescribesHardWorkInsideTheWindow() {
        val race = CalendarDates.of(2027, 4, 25)
        val control = plan(RaceDistance.HALF_MARATHON, CalendarDates.of(2027, 5, 9), null)
        val early = control.workouts().filter { since(it, race) in 1..10 }
        assertTrue(
            early.any {
                it.category() in structured ||
                    it.category() == WorkoutCategory.LONG_RUN && (it.distanceKm() ?: 0.0) > 12.0
            },
            "Control should reproduce the audited defect: ${early.map { "${it.date()} ${it.category()} ${it.distanceKm()}" }}",
        )
    }

    @Test
    fun halfMarathonRecoveryIsEasyForAWeekAndHasNoHardSessionForTenDays() {
        val race = CalendarDates.of(2027, 4, 25)
        val next = CalendarDates.of(2027, 5, 9)
        val generated =
            plan(
                RaceDistance.HALF_MARATHON,
                next,
                PostRaceRecovery.CompletedRace(race, RaceDistance.HALF_MARATHON),
            )
        val window = generated.workouts().filter { since(it, race) in 1..10 }
        assertTrue(window.isNotEmpty())
        window.forEach { w ->
            assertFalse(w.category() in structured, "Hard session ${w.date()} ${w.category()}")
            if (since(w, race) <= 7) {
                assertTrue(
                    w.category() in setOf(WorkoutCategory.EASY_RUN, WorkoutCategory.RECOVERY_RUN),
                    "Not easy ${w.date()} ${w.category()}",
                )
                assertTrue((w.distanceKm() ?: 0.0) <= 8.0, "Too long ${w.date()} ${w.distanceKm()}")
            }
            if (w.category() == WorkoutCategory.LONG_RUN)
                assertTrue((w.distanceKm() ?: 0.0) <= 12.0, "Long run ${w.distanceKm()}")
        }
        // The next race itself is untouched.
        assertTrue(
            generated.workouts().any { it.category() == WorkoutCategory.RACE && it.date() == next }
        )
        // Explained, with the app's own advice.
        assertTrue(
            window.filter { it.note()?.startsWith("Post-race recovery") == true }.isNotEmpty()
        )
    }

    @Test
    fun eachDistanceUsesItsOwnWindowAndAnOldRaceIsIgnored() {
        for ((distance, noHard) in
            listOf(
                RaceDistance.FIVE_K to 3,
                RaceDistance.TEN_K to 5,
                RaceDistance.HALF_MARATHON to 10,
                RaceDistance.MARATHON to 21,
            )) {
            val race = start.minusDays(1)
            val generated =
                plan(
                    RaceDistance.HALF_MARATHON,
                    start.plusWeeks(16),
                    PostRaceRecovery.CompletedRace(race, distance),
                )
            generated
                .workouts()
                .filter { since(it, race) in 1..noHard }
                .forEach { assertFalse(it.category() in structured, "$distance ${it.date()}") }
        }
        val old = plan(RaceDistance.HALF_MARATHON, start.plusWeeks(8), null)
        val versions =
            listOf(
                PlanVersion(
                    "old",
                    old.id(),
                    1,
                    at,
                    "test",
                    profile(RaceDistance.HALF_MARATHON, start.minusDays(30)),
                    "evidence",
                    old,
                ),
                PlanVersion(
                    "recent",
                    old.id(),
                    2,
                    at,
                    "test",
                    profile(RaceDistance.HALF_MARATHON, start.minusDays(1)),
                    "evidence",
                    old,
                ),
            )
        assertEquals(start.minusDays(1), PostRaceRecovery.recent(versions, start)?.date)
        assertNull(PostRaceRecovery.recent(versions.take(1), start))
    }

    /** 10C: the constraint survives repeated regeneration, each one reading the saved history. */
    @Test
    fun recoveryHoldsAcrossRepeatedRegeneration() {
        val race = CalendarDates.of(2027, 4, 25)
        val next = CalendarDates.of(2027, 5, 23)
        val first = plan(RaceDistance.HALF_MARATHON, race, null, start.minusDays(70))
        val versions =
            mutableListOf(
                PlanVersion(
                    "v1",
                    first.id(),
                    1,
                    at,
                    "goal",
                    profile(RaceDistance.HALF_MARATHON, race),
                    "evidence",
                    first,
                )
            )
        for ((index, day) in listOf(start, start.plusDays(3), start.plusDays(6)).withIndex()) {
            val completed = PostRaceRecovery.recent(versions, day)
            assertEquals(race, completed?.date, "regeneration ${index + 1} on $day")
            val generated = plan(RaceDistance.HALF_MARATHON, next, completed, day)
            generated
                .workouts()
                .filter { since(it, race) in 1..10 }
                .forEach { w ->
                    assertFalse(
                        w.category() in structured,
                        "Regeneration ${index + 1}: ${w.date()} ${w.category()}",
                    )
                }
            versions.add(
                PlanVersion(
                    "v${index + 2}",
                    generated.id(),
                    index + 2,
                    at,
                    "regenerated",
                    profile(RaceDistance.HALF_MARATHON, next),
                    "evidence",
                    generated,
                )
            )
        }
        // Once the ten-day window has passed, regeneration is unconstrained again.
        assertNull(PostRaceRecovery.recent(versions, race.plusDays(10)))
    }

    /** 10C: the PA26-026 marathon block never displaces the taper or post-race recovery. */
    @Test
    fun marathonRaceSpecificBlockYieldsToTaperAndRecovery() {
        val race = CalendarDates.of(2027, 4, 25)
        val marathon = start.plusWeeks(7)
        val control = plan(RaceDistance.MARATHON, marathon, null)
        val generated =
            plan(
                RaceDistance.MARATHON,
                marathon,
                PostRaceRecovery.CompletedRace(race, RaceDistance.HALF_MARATHON),
            )
        fun taper(p: TrainingPlan) = p.phases().single { it.kind() == TrainingPhase.Kind.TAPER }
        assertEquals(taper(control).startDate(), taper(generated).startDate())
        assertEquals(taper(control).endDate(), taper(generated).endDate())
        assertTrue(generated.phases().any { it.kind() == TrainingPhase.Kind.RACE_SPECIFIC })
        generated
            .workouts()
            .filter { since(it, race) in 1..10 }
            .forEach { w ->
                assertFalse(w.category() in structured, "Hard session ${w.date()} ${w.category()}")
            }
        // Taper workouts are identical with and without the recent race.
        val inTaper = { p: TrainingPlan ->
            p.workouts()
                .filter { it.date().toEpochDay() >= taper(p).startDate().toEpochDay() }
                .map { "${it.date()} ${it.category()} ${it.distanceKm()}" }
        }
        assertEquals(inTaper(control), inTaper(generated))
    }
}
