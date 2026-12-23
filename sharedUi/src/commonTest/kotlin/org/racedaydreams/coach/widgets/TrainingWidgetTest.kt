package org.racedaydreams.coach.widgets

import kotlin.test.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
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
    fun hybridTodayKeepsEverySessionAndNamesTheNext() {
        val run =
            plan(easy("today-a", date), easy("today-b", date), easy("tomorrow", date.plusDays(1)))
        val state = CoachUiState(loading = false, currentPlan = run, gymProgramme = gym(date))
        val load = today(state)
        assertEquals(listOf("today-a", "today-b", "lift"), load.items.map { it.id })
        assertEquals("tomorrow", load.next?.id)
        assertEquals("Tomorrow", load.next?.day(day))
        assertEquals(listOf(WidgetPage.DAY), snapshot(state).left)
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
        assertTrue(today(state).items.all { it.mark == WidgetMark.DONE })
        assertEquals("future", today(state).next?.id)
        // An early-finished lift shows as partly done, consistent with the calendar, and the
        // snapshot is rebuilt when only the partial status changes.
        val partial = state.copy(partialStrengthSessions = setOf("actual"))
        assertFalse(WidgetSnapshot.sameEvidence(state, partial))
        val yesterday = partial.copy(strengthPlannedDates = mapOf("actual" to date))
        assertEquals(
            WidgetMark.PARTLY,
            today(yesterday).items.single { it.sport == WidgetSport.GYM }.mark,
        )
        // Deleting the linked run and workout re-opens the day.
        val deleted = state.copy(activities = emptyList(), strengthSessions = emptyList())
        assertFalse(WidgetSnapshot.sameEvidence(state, deleted))
        assertTrue(today(deleted).left.any { it.id == "linked" })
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
        assertTrue(today(unrelated).left.any { it.id == "lift" })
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
        val time = TrainingWidget.running(easy, false)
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
        val metric = TrainingWidget.running(run, false)
        assertEquals("6 × 800 m", metric.principal)
        assertEquals("4:20–4:35 /km", metric.detail)
        val imperial = TrainingWidget.running(run, true)
        assertEquals("6 × 0.5 mi", imperial.principal)
        assertEquals("6:58–7:23 /mi", imperial.detail)
        val race = PlannedWorkout("race", date, WorkoutCategory.RACE, null, null, emptyList(), "")
        assertEquals("Race", TrainingWidget.running(race, false).title)
    }

    @Test
    fun signaturePrefersFocusedCompoundAndUpdatesAfterSubstitution() {
        val original = gym(date, prescription("plank", seconds = 35), prescription("bench-press"))
        val state = CoachUiState(loading = false, gymProgramme = original)
        val card = today(state).items.single()
        assertEquals(exercise("bench-press").name(), card.title)
        assertEquals("Upper body", card.context)
        assertEquals("3 × 6–8 reps", card.figure)
        assertTrue(card.detail.startsWith("2 exercises · ~"))
        assertNotEquals("2 exercises · ~45 min", card.detail)
        val changed = state.copy(gymProgramme = gym(date, prescription("push-up")))
        assertEquals(exercise("push-up").name(), today(changed).items.single().title)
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
        assertEquals("Set up your training", today(blank).message)
        assertEquals("No active programme", today(blank.copy(startingPath = "record")).message)
        assertEquals("Nothing scheduled", today(blank.copy(currentPlan = plan())).message)
        assertEquals(
            "No active programme",
            today(blank.copy(profile = plan().goalSnapshot())).message,
        )
        val tomorrow = easy("tomorrow", date.plusDays(1))
        val state = blank.copy(currentPlan = plan(tomorrow))
        val cache = WidgetSnapshot.build(state, day, zone)
        val read = WidgetSnapshot.decode(cache.encode())
        assertEquals(cache, read)
        assertTrue(read.day(day, zone).idle.rest)
        assertEquals("tomorrow", read.day(day, zone).idle.next?.id)
        assertEquals("Today", read.day(day + 1, zone).idle.items.single().day(day + 1))
        for (missing in
            listOf(read.day(day + 1, "Asia/Tokyo"), read.day(day + 8, zone))) assertEquals(
            "Training unavailable",
            missing.idle.message,
        )
        assertEquals("Nothing scheduled", read.day(day + 2, zone).idle.message)
        assertEquals(
            Destination(Discipline.RUNNING),
            TrainingWidget.resolve(state, Destination(Discipline.RUNNING, "missing")),
        )
        assertEquals(
            Destination(Discipline.RUNNING, "tomorrow"),
            TrainingWidget.resolve(state, Destination(Discipline.RUNNING, "tomorrow")),
        )
        assertFails {
            WidgetSnapshot.decode(cache.encode().replace("\"version\":2", "\"version\":3"))
        }
    }

    @Test
    fun aFileWrittenBefore031StillOpensAsToday() {
        val old =
            """{"version":1,"zone":"$zone","days":[""" +
                (0L..2L).joinToString(",") {
                    """{"date":${day + it},"status":"${if (it == 0L) "UPCOMING" else "REST"}","cards":[{"discipline":"STRENGTH","id":"lift","date":${day + it},"day":"Today","title":"Upper body","principal":"3 × 8 reps","detail":"","signature":"Bench press"}]}"""
                } +
                "]}"
        val item = WidgetSnapshot.decode(old).day(day, zone).idle.items.single()
        assertEquals(listOf("Bench press", "Upper body"), listOf(item.title, item.context))
        assertEquals("lift", item.id)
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
        assertTrue(today(state).items.isEmpty())
        assertEquals("moved", today(state).next?.id)
        assertTrue(WidgetSnapshot.sameEvidence(state, state.copy(busy = true, message = "Saved")))
        assertFalse(WidgetSnapshot.sameEvidence(state, state.copy(currentPlan = null)))
    }

    private fun snapshot(state: CoachUiState) =
        WidgetSnapshot.build(state, day, zone).day(day, zone)

    private fun today(state: CoachUiState) = snapshot(state).idle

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
