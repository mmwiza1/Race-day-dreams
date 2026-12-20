package org.racedaydreams.coach.widgets

import kotlin.test.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.TrainingWidget.Status
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

class TrainingWidgetTest {
    private val date = CalendarDates.of(2026, 11, 18)
    private val day = date.toEpochDay()
    private val now = Instants.ofEpochSecond(day * 86_400 + 3600)
    private val utc = Offsets.ofTotalSeconds(0)
    private val zone = "America/Chicago"

    @Test
    fun hybridTodayTakesPriorityAndTomorrowFillsSpaceOnlyWhenNeeded() {
        val run =
            plan(easy("today-a", date), easy("today-b", date), easy("tomorrow", date.plusDays(1)))
        val state = CoachUiState(loading = false, currentPlan = run, gymProgramme = gym(date))
        val load = snapshot(state)
        assertEquals(
            listOf(Discipline.RUNNING, Discipline.STRENGTH),
            load.cards.map { it.discipline },
        )
        assertEquals(listOf("Today", "Today"), load.cards.map { it.day })
        assertEquals(
            listOf("today-a", "tomorrow"),
            snapshot(
                    state.copy(
                        gymProgramme = null,
                        currentPlan =
                            plan(easy("today-a", date), easy("tomorrow", date.plusDays(1))),
                    )
                )
                .cards
                .map { it.id },
        )
    }

    @Test
    fun earlyLinkedImportAndStrengthAssociationRemoveTheirScheduledRows() {
        val run = easy("linked", date)
        val future = easy("future", date.plusDays(1))
        val early =
            ActivityRecord(
                "imported",
                SourceIdentity("health-connect", "external", null),
                Instants.ofEpochSecond(now.getEpochSecond() - 3600 * 24),
                Instants.ofEpochSecond(now.getEpochSecond() - 3600 * 23),
                utc,
                utc,
                8000.0,
                Durations.ofMinutes(40),
                null,
                null,
                null,
                null,
                null,
                "",
                emptyList(),
                emptyList(),
                run.id(),
                null,
            )
        val record =
            StrengthSession(
                "actual",
                Instants.ofEpochSecond(now.getEpochSecond() - 3600 * 24),
                utc,
                Durations.ofMinutes(30),
                null,
                null,
                listOf(
                    StrengthSession.ExerciseSets(
                        exercise("bench-press"),
                        listOf(StrengthSession.SetEntry("actual-set", 6, 27.0, null, false)),
                    )
                ),
            )
        val state =
            CoachUiState(
                loading = false,
                currentPlan = plan(run, future),
                activities = listOf(early),
                gymProgramme = gym(date),
                strengthSessions = listOf(record),
                gymLinks =
                    mapOf("actual" to StrengthTodaySummary.Association("actual", "gym:v1", "lift")),
            )
        assertEquals(Status.COMPLETE, snapshot(state).status)
        assertEquals(listOf("future"), snapshot(state).cards.map { it.id })
        // 0.27 10C: an early-finished lift shows as partly done, consistent with the calendar,
        // and the snapshot is rebuilt when only the partial status changes.
        val partial = state.copy(partialStrengthSessions = setOf("actual"))
        assertEquals(Status.PARTIAL, snapshot(partial).status)
        assertEquals(listOf("future"), snapshot(partial).cards.map { it.id })
        assertFalse(TrainingWidget.sameEvidence(state, partial))
        val decoded =
            TrainingWidget.decode(TrainingWidget.build(partial, date.toEpochDay(), "UTC").encode())
        assertEquals(Status.PARTIAL, decoded.days.first().status)
        // 0.27 10C: deleting the linked run and workout re-opens the day in the widget snapshot.
        val deleted = state.copy(activities = emptyList(), strengthSessions = emptyList())
        assertFalse(TrainingWidget.sameEvidence(state, deleted))
        assertNotEquals(Status.COMPLETE, snapshot(deleted).status)
        assertTrue(snapshot(deleted).cards.any { it.id == "linked" })
        // The Strength screen's adherence figure counts the same partial session for its week.
        val monday = date.minusDays((date.getDayOfWeek().getValue() - 1).toLong())
        assertEquals(1, org.racedaydreams.coach.StrengthPartialWeek.count(partial, monday))
        assertEquals(0, org.racedaydreams.coach.StrengthPartialWeek.count(state, monday))
        assertEquals(
            0,
            org.racedaydreams.coach.StrengthPartialWeek.count(partial, monday.plusWeeks(1)),
        )
        val unrelated =
            state.copy(
                gymLinks =
                    mapOf(
                        "actual" to StrengthTodaySummary.Association("actual", "old-gym:v1", "lift")
                    )
            )
        assertEquals(listOf("lift", "future"), snapshot(unrelated).cards.map { it.id })
    }

    @Test
    fun timeBasedIntervalsRaceAndImperialDisplayUseOnlyPrescriptions() {
        val easy =
            PlannedWorkout(
                "easy",
                date,
                WorkoutCategory.RECOVERY_RUN,
                null,
                Durations.ofMinutes(30),
                emptyList(),
                "Private note",
            )
        val time = TrainingWidget.running(easy, false, null)
        assertEquals("30 min", time.principal)
        assertEquals("", time.detail)
        val segment =
            WorkoutSegment(WorkoutSegment.Kind.RUN, 0.8, null, 260.0, 275.0, null, null, null)
        val run =
            PlannedWorkout(
                "intervals",
                date,
                WorkoutCategory.INTERVALS,
                8.0,
                null,
                List(6) { segment },
                "",
            )
        val metric = TrainingWidget.running(run, false, null)
        assertEquals("6 × 800 m", metric.principal)
        assertEquals("4:20–4:35 /km", metric.detail)
        val imperial = TrainingWidget.running(run, true, null)
        assertEquals("6 × 0.5 mi", imperial.principal)
        assertEquals("6:58–7:23 /mi", imperial.detail)
        val race = PlannedWorkout("race", date, WorkoutCategory.RACE, null, null, emptyList(), "")
        assertEquals(
            "Race day · Half marathon",
            TrainingWidget.running(race, false, "Half marathon").title,
        )
    }

    @Test
    fun signaturePrefersFocusedCompoundAndUpdatesAfterSubstitution() {
        val original = gym(date, prescription("plank", seconds = 35), prescription("bench-press"))
        val state = CoachUiState(loading = false, gymProgramme = original)
        val card = snapshot(state).cards.single()
        assertEquals(exercise("bench-press").name(), card.signature)
        assertEquals("3 × 6–8 reps", card.principal)
        assertTrue(card.detail.startsWith("2 exercises · ~"))
        assertNotEquals("2 exercises · ~45 min", card.detail)
        val changed = state.copy(gymProgramme = gym(date, prescription("push-up")))
        assertEquals(exercise("push-up").name(), snapshot(changed).cards.single().signature)
    }

    @Test
    fun timedBodyweightAndOpenExercisesDoNotInventLoadOrTime() {
        val timed =
            GymWorkoutDefinition.Slot(
                "working",
                exercise("plank"),
                GymWorkoutDefinition.Target(3, null, null, 35, null, null, null, null),
                null,
            )
        val drill =
            GymWorkoutDefinition.Slot(
                "auxiliary",
                exercise("a-march"),
                GymWorkoutDefinition.Target(2, null, null, 30, null, null, null, null),
                null,
            )
        val open = GymWorkoutDefinition.Slot("open", exercise("push-up"), null, null)
        val workout =
            StrengthProgramme.Workout(
                "authored",
                date,
                75,
                GymWorkoutDefinition("def", 1, now, "Core", listOf(drill, timed, open)),
                "Keep this note inside the app.",
            )
        val card = TrainingWidget.authoredStrength(workout)
        assertEquals(exercise("plank").name(), card.signature)
        assertEquals("3 × 35 s", card.principal)
        assertEquals("2 exercises", card.detail)
        assertFalse(card.toString().contains("kg"))
    }

    @Test
    fun emptyStatesDateBoundariesAndDanglingReferencesStaySafe() {
        val blank = CoachUiState(loading = false)
        assertEquals(Status.ONBOARDING, snapshot(blank).status)
        assertEquals(Status.NO_PLAN, snapshot(blank.copy(startingPath = "record")).status)
        assertEquals(Status.NO_UPCOMING, snapshot(blank.copy(currentPlan = plan())).status)
        assertEquals(Status.NO_PLAN, snapshot(blank.copy(profile = plan().goalSnapshot())).status)
        val tomorrow = easy("tomorrow", date.plusDays(1))
        val state = blank.copy(currentPlan = plan(tomorrow))
        val cache = TrainingWidget.build(state, day, zone)
        val read = TrainingWidget.decode(cache.encode())
        assertEquals(cache, read)
        assertEquals(Status.REST, read.day(day, zone).status)
        assertEquals("Tomorrow", read.day(day, zone).cards.single().day)
        assertEquals("Today", read.day(day + 1, zone).cards.single().day)
        assertEquals(Status.UNAVAILABLE, read.day(day + 1, "Asia/Tokyo").status)
        assertEquals(Status.UNAVAILABLE, read.day(day + 3, zone).status)
        assertTrue(read.day(day + 2, zone).cards.isEmpty())
        assertEquals(
            Destination(Discipline.RUNNING),
            TrainingWidget.resolve(state, Destination(Discipline.RUNNING, "missing")),
        )
        assertEquals(
            Destination(Discipline.RUNNING, "tomorrow"),
            TrainingWidget.resolve(state, Destination(Discipline.RUNNING, "tomorrow")),
        )
        assertFails {
            TrainingWidget.decode(cache.encode().replace("\"version\":1", "\"version\":2"))
        }
    }

    @Test
    fun movedAndSkippedPrescriptionsUseCurrentScheduleAndEarlierDatesStayHidden() {
        val off = easy("skip", date)
        val tomorrow = date.plusDays(1)
        val state =
            CoachUiState(
                loading = false,
                currentPlan = plan(easy("moved", tomorrow), off, easy("old", date.minusDays(1))),
                workoutDecisions =
                    listOf(
                        WorkoutDecision(
                            "a",
                            "skip",
                            "v",
                            date,
                            null,
                            WorkoutDecision.Kind.SKIPPED,
                            now,
                        ),
                        WorkoutDecision(
                            "b",
                            "moved",
                            "v",
                            date,
                            tomorrow,
                            WorkoutDecision.Kind.MOVED,
                            now,
                        ),
                    ),
            )
        assertEquals(listOf("moved"), snapshot(state).cards.map { it.id })
        assertEquals(listOf("Tomorrow"), snapshot(state).cards.map { it.day })
        assertTrue(TrainingWidget.sameEvidence(state, state.copy(busy = true, message = "Saved")))
        assertFalse(TrainingWidget.sameEvidence(state, state.copy(currentPlan = null)))
    }

    private fun snapshot(state: CoachUiState) =
        TrainingWidget.build(state, day, zone).day(day, zone)

    private fun easy(id: String, on: LocalDate) =
        PlannedWorkout(id, on, WorkoutCategory.EASY_RUN, 8.0, null, emptyList(), "")

    private fun plan(vararg workouts: PlannedWorkout) =
        PlanVersion(
            "version",
            "plan",
            1,
            now,
            "",
            UserProfile(
                RaceGoal(RaceDistance.HALF_MARATHON, "", null, GoalMode.FINISH, null),
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    DayOfWeek.entries.toSet(),
                    4,
                    DayOfWeek.SUNDAY,
                    emptySet(),
                    ScheduleType.FIXED,
                    UnitSystem.METRIC,
                ),
                false,
            ),
            "",
            TrainingPlan(
                "plan",
                date.minusDays(28),
                date.plusDays(28),
                emptyList(),
                workouts.toList(),
            ),
        )

    private fun exercise(id: String) = requireNotNull(ExerciseCatalog.definition(id)).exercise()

    private fun prescription(id: String, seconds: Int? = null) =
        GymProgramme.Prescription(
            id,
            3,
            if (seconds == null) 6 else 0,
            if (seconds == null) 8 else 0,
            seconds,
            null,
            6,
            8,
            90,
            "Working target",
        )

    private fun gym(on: LocalDate, vararg targets: GymProgramme.Prescription) =
        GymProgramme(
            "gym",
            1,
            now,
            "Accepted programme",
            GymProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(on.getDayOfWeek()),
                1,
                setOf("full gym"),
                45,
                GymProgramme.Effort.RPE,
            ),
            date.minusDays(7),
            date.plusDays(14),
            listOf(
                GymProgramme.Session(
                    "lift",
                    on,
                    "Upper body",
                    targets.toList().ifEmpty { listOf(prescription("bench-press")) },
                    "",
                )
            ),
            emptyList(),
        )
}
