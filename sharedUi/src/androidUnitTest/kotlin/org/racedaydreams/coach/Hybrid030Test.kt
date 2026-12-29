package org.racedaydreams.coach

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.application.CheckInCarryOver
import org.racedaydreams.coach.application.CheckInCoordinator
import org.racedaydreams.coach.application.CoachOperationRunner
import org.racedaydreams.coach.climbing.SharedBoulderingCoordinator
import org.racedaydreams.coach.climbing.climbOutcome
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.storage.*

/** 0.30 13B over real SQLite: check-ins, accepted changes, planned climbs and projects. */
class Hybrid030Test {
    private val today = LocalDate.of(2027, 3, 1)
    private val now = Instant.parse("2027-03-01T09:00:00Z")
    private val ids = AtomicInteger()

    private inner class World(val db: SqlDatabase, val scope: CoroutineScope) {
        val season = SqliteSeason(db)
        val climbing = SqliteClimbing(db)
        val settings = SqliteSettings(db)
        val context = SqliteCoachingContext(db, ::tick, ::id)
        val coaching = SqliteCoachingRepository(db, ::tick, ::id, PortableLegacyStrengthFingerprint)
        val programming = SqliteStrengthProgramming(db, ::tick, { today })
        var day = today

        fun read() =
            CoachUiState(
                loading = false,
                currentPlan = coaching.current(),
                planVersions = coaching.versions(),
                gymProgramme =
                    programming.currentReference()?.let {
                        programming.programme(it.id(), it.revision())
                    },
                workoutDecisions = context.sessionDecisions(),
                checkIns = season.checkIns(),
                recoverySignals =
                    org.racedaydreams.domain.recovery.RecoverySignals.review(
                        SqliteHealthSignals(db).recent(day),
                        emptyList(),
                        emptyList(),
                        day.atTime(9, 0).toInstant(ZoneOffset.UTC),
                        day,
                    ),
                adjustments = season.adjustments(),
                climbingSessions = climbing.sessions(),
                plannedClimbs = season.climbs(),
                keptNotes =
                    settings
                        .getSetting(CheckInCoordinator.KEPT_NOTES)
                        ?.split('\n')
                        ?.toSet()
                        .orEmpty(),
                seenNotes = NoteLifecycle.decode(settings.getSetting(CheckInCoordinator.SEEN_NOTES)),
            )

        val carry = CheckInCarryOver(season, coaching, programming, context, ::tick, { day }, ::id)
        val runner =
            CoachOperationRunner(scope, { read() }, Dispatchers.Unconfined, repair = carry::repair)
        val checkIns =
            CheckInCoordinator(
                runner,
                season,
                coaching,
                programming,
                context,
                settings,
                ::tick,
                { day },
                ::id,
            )
        val boulders =
            SharedBoulderingCoordinator(
                db,
                scope,
                { now },
                { ZoneOffset.UTC },
                ::id,
                Dispatchers.Unconfined,
            )
        val state
            get() = runner.current

        fun ok(work: () -> Unit) {
            work()
            assertNull(state.error)
        }
    }

    /** One clock for every part; real choices are never made at the same instant. */
    private fun tick() = now.plusSeconds(ids.incrementAndGet().toLong())

    private fun id() = "id-${ids.incrementAndGet()}"

    private fun world(block: World.() -> Unit) {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "hybrid-test")
            }
            World(db, scope).block()
        } finally {
            scope.cancel()
            db.close()
        }
    }

    private fun run(id: String, days: Long, category: WorkoutCategory, km: Double) =
        PlannedWorkout(id, today.plusDays(days), category, km, null, emptyList(), "Planned")

    private fun World.plan(vararg runs: PlannedWorkout) {
        val profile =
            UserProfile(
                RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null),
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    DayOfWeek.values().toSet(),
                    3,
                    DayOfWeek.SUNDAY,
                    emptySet(),
                    ScheduleType.FLEXIBLE,
                    UnitSystem.METRIC,
                ),
                false,
            )
        coaching.saveCurrent(
            PlanVersion(
                "v1",
                "plan",
                1,
                now.minusSeconds(60),
                "Start",
                profile,
                "Evidence",
                TrainingPlan("plan", today, today.plusDays(13), emptyList(), runs.toList()),
            )
        )
        runner.refresh()
    }

    private fun World.runs() = coaching.current()!!.plan().workouts()

    @Test
    fun acceptedRunChangesAreSavedReversibleAndNeverTouchOtherSessions() = world {
        val hard = run("hard", 0, WorkoutCategory.INTERVALS, 8.0)
        val easy = run("easy", 1, WorkoutCategory.EASY_RUN, 6.0)
        val long = run("long", 5, WorkoutCategory.LONG_RUN, 15.0)
        plan(hard, easy, long)
        // An answer alone changes nothing.
        ok { checkIns.checkIn(Feeling.SIGNIFICANT, setOf(FeelingFactor.HEAVY_LEGS)) }
        assertEquals(listOf(hard, easy, long), runs())
        val offered = state.checkInGuidance(today)!!.proposals
        assertEquals(listOf("hard", "easy"), offered.map { it.session.id })
        ok { checkIns.accept("hard", Option.EASY_INSTEAD) }
        assertEquals(WorkoutCategory.EASY_RUN, runs().first { it.id() == "hard" }.category())
        ok { checkIns.accept("easy", Option.REST) }
        assertEquals(listOf("hard", "long"), runs().map { it.id() })
        assertEquals(long, runs().last())
        // Offered once: a changed session is not proposed again, and cannot be changed twice.
        assertEquals(emptyList(), state.checkInGuidance(today)!!.proposals)
        checkIns.accept("hard", Option.REST)
        assertNotNull(state.error)
        assertEquals(2, state.adjustments.size)
        // Both originals come back exactly, whatever the order.
        ok { checkIns.undo(state.adjustments.first { it.targetId == "hard" }.id) }
        ok { checkIns.undo(state.adjustments.first { it.targetId == "easy" }.id) }
        assertEquals(listOf(hard, easy, long), runs())
        assertTrue(state.adjustments.all { it.reversed })
        val shown = sharedCalendarEntries(state, today.plusDays(1), today).first()
        assertEquals(CalendarData.State.PLANNED, shown.state())
        // Every earlier version is still there.
        assertEquals(
            listOf(hard, easy, long),
            coaching.versions().minBy { it.version() }.plan().workouts(),
        )
    }

    @Test
    fun anExpiredAnswerOrAPastDayAllowsNoChange() = world {
        plan(
            run("a", 0, WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0),
            run("b", 4, WorkoutCategory.EASY_RUN, 5.0),
        )
        assertNull(state.recentCheckInNote(day))
        ok { checkIns.checkIn(Feeling.UNWELL, emptySet()) }
        // The weekly review steps back while the answer is current, and only then.
        assertNotNull(state.recentCheckInNote(day))
        ok { checkIns.accept("a", Option.REST) }
        day = today.plusDays(1)
        checkIns.undo(state.adjustments.single().id)
        assertNotNull(state.error)
        day = today.plusDays(4)
        assertNull(state.checkInGuidance(day))
        assertNull(state.recentCheckInNote(day))
        checkIns.accept("b", Option.REST)
        assertNotNull(state.error)
        assertEquals(listOf("b"), runs().map { it.id() })
        assertNotNull(CheckInGuidance.worthAsking(state.checkIns, day))
    }

    /**
     * 0.32: five weeks of readings; the last week can be shorter nights and a higher heart rate.
     */
    private fun World.readings(sleep: Double, heart: Double) {
        val utc = org.racedaydreams.domain.time.LocalZone { ZoneOffset.UTC }
        val signals = SqliteHealthSignals(db)
        for ((measure, usual, lately) in
            listOf(
                Triple(HealthMeasure.SLEEP_MINUTES, 440.0, sleep),
                Triple(HealthMeasure.RESTING_HR, 50.0, heart),
            )) signals.commit(
            HealthSignalChange(
                measure,
                (0L until 34).map { ago ->
                    val end = day.minusDays(ago).atTime(6, 0).toInstant(ZoneOffset.UTC)
                    HealthReading.orNull(
                        measure,
                        "$measure-$ago",
                        end.minusSeconds(if (measure == HealthMeasure.SLEEP_MINUTES) 27_000 else 0),
                        end,
                        if (ago < 6) lately else usual,
                        "watch",
                        end,
                        0,
                        utc,
                    )!!
                },
            ),
            HealthImportState(measure, HealthImportOutcome.IMPORTED, now),
        )
        runner.refresh()
    }

    @Test
    fun lastingReadingsOnlyAskAndTheAthletesAnswerDecides() = world {
        val hard = run("hard", 0, WorkoutCategory.INTERVALS, 8.0)
        val next = run("next", 1, WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0)
        plan(hard, next, run("later", 4, WorkoutCategory.LONG_RUN, 15.0))
        readings(440.0, 50.0)
        assertNull(state.signalPrompt(day))
        readings(330.0, 59.0)
        val prompt = assertNotNull(state.signalPrompt(day))
        assertEquals(2, prompt.insight.findings.size)
        assertEquals(listOf("hard", "next"), prompt.preview.map { it.session.id })
        // Reading, asking and refreshing leave the plan alone.
        assertEquals(hard, runs().first())
        assertEquals(1, coaching.versions().size)
        // Keeping the plan is respected for as long as an answer would be.
        ok { checkIns.keepAsPlanned(prompt.insight.key(day)) }
        assertNull(state.signalPrompt(day))
        assertNull(state.signalPrompt(day.plusDays(2)))
        assertNotNull(state.signalPrompt(day.plusDays(3)))
        // Feeling good is the last word.
        ok { checkIns.checkIn(Feeling.GOOD, emptySet()) }
        assertEquals(emptyList(), state.checkInGuidance(day)!!.proposals)
        // A bit tired, with readings that agree, also covers tomorrow; still reversible.
        ok { checkIns.checkIn(Feeling.MILD, emptySet()) }
        assertEquals(
            listOf("hard", "next"),
            state.checkInGuidance(day)!!.proposals.map { it.session.id },
        )
        ok { checkIns.accept("next", Option.EASY_INSTEAD) }
        ok { checkIns.undo(state.adjustments.single().id) }
        assertEquals(next, runs()[1])
    }

    @Test
    fun aGoalRaceIsNeverOfferedOrChanged() = world {
        val race = run("race", 1, WorkoutCategory.RACE, 21.1)
        plan(race)
        ok { checkIns.checkIn(Feeling.PAIN, emptySet()) }
        val guidance = state.checkInGuidance(today)!!
        assertEquals(emptyList(), guidance.proposals)
        assertNotNull(guidance.medical)
        checkIns.accept("race", Option.REST)
        assertNotNull(state.error)
        assertEquals(listOf(race), runs())
    }

    @Test
    fun strengthSetsAreReducedForOneSessionAndRestored() = world {
        val programme = programme(listOf(workout("w1", 0), workout("w2", 3)))
        programming.activate(programme, null, id(), emptyList())
        runner.refresh()
        ok { checkIns.checkIn(Feeling.SIGNIFICANT, emptySet()) }
        ok { checkIns.accept("w1", Option.FEWER_SETS) }
        fun sets() =
            state.gymProgramme!!.workouts().map {
                it.definition().slots().single().target()!!.sets()
            }
        assertEquals(listOf(3, 4), sets())
        ok { checkIns.undo(state.adjustments.single().id) }
        assertEquals(listOf(4, 4), sets())
        // Resting is a choice, not a missed session: the programme keeps it, shown as skipped.
        ok { checkIns.accept("w1", Option.REST) }
        assertEquals(listOf(4, 4), sets())
        val entry =
            sharedCalendarEntries(state, today, today).single {
                it.category() == CalendarData.Category.STRENGTH
            }
        assertEquals(CalendarData.State.SKIPPED, entry.state())
        assertFalse(state.trainingSessions(today).any { it.id == "w1" })
    }

    @Test
    fun fewerSetsAndARestedClimbSurviveARebuiltProgramme() = world {
        programming.activate(programme(listOf(workout("w1", 0))), null, id(), emptyList())
        boulders.planClimb(today, "")
        runner.refresh()
        ok { checkIns.checkIn(Feeling.SIGNIFICANT, emptySet()) }
        ok { checkIns.accept("w1", Option.FEWER_SETS) }
        ok { checkIns.accept(state.plannedClimbs.single().id, Option.REST) }
        fun sets() =
            state.gymProgramme!!.workouts().map {
                it.definition().slots().single().target()!!.sets()
            }
        fun choice() = state.adjustments.single { it.target == AcceptedAdjustment.Target.STRENGTH }
        // A newly generated programme with another session on the same day.
        val current = programming.currentReference()!!
        programming.activate(
            programme(listOf(workout("new", 0), workout("later", 3)), "rebuilt"),
            current,
            id(),
            emptyList(),
        )
        ok { runner.refresh() }
        assertEquals(listOf(3, 4), sets())
        assertEquals("new", choice().targetId)
        assertEquals(AcceptedAdjustment.Status.REAPPLIED, choice().status)
        ok { runner.refresh() }
        assertEquals(listOf(3, 4), sets())
        assertEquals(PlannedClimb.State.CANCELLED, state.plannedClimbs.single().state)
        ok { checkIns.undo(choice().id) }
        assertEquals(listOf(4, 4), sets())
        ok { runner.refresh() }
        assertEquals(listOf(4, 4), sets())
    }

    private fun workout(id: String, days: Long): StrengthProgramme.Workout {
        val slots =
            listOf(
                GymWorkoutDefinition.Slot(
                    "slot-$id",
                    ExerciseCatalog.definition("back-squat")!!.exercise(),
                    GymWorkoutDefinition.Target(4, 6, 8, null, null, null, 120, null),
                    null,
                )
            )
        return StrengthProgramme.Workout(
            id,
            today.plusDays(days),
            StrengthWorkoutBudget.workoutMinutes(slots),
            GymWorkoutDefinition("def-$id", 1, now, "Legs", slots),
            null,
        )
    }

    private fun programme(workouts: List<StrengthProgramme.Workout>, id: String = "strength") =
        StrengthProgramme(
            id,
            1,
            0,
            now,
            "Strength",
            StrengthProgramme.Origin.CUSTOM,
            null,
            StrengthProgramme.Settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                DayOfWeek.values().toSet(),
                2,
                45,
                ExerciseMetadata.Equipment.entries.toSet(),
            ),
            listOf(
                StrengthProgramme.Block(
                    "block",
                    StrengthProgramme.Phase.FOUNDATION,
                    "Block",
                    today,
                    1,
                    workouts,
                    "Block",
                )
            ),
            today,
            "Test",
            emptyList(),
        )

    @Test
    fun climbingIsPlannedRestedCompletedAndReopened() = world {
        ok { boulders.refresh() }
        boulders.planClimb(today, "Slabs")
        runner.refresh()
        assertEquals(
            CalendarData.Category.CLIMB,
            sharedCalendarEntries(state, today, today).single().category(),
        )
        ok { checkIns.checkIn(Feeling.UNWELL, emptySet()) }
        ok { checkIns.accept(state.plannedClimbs.single().id, Option.REST) }
        assertEquals(PlannedClimb.State.CANCELLED, state.plannedClimbs.single().state)
        ok { checkIns.undo(state.adjustments.single().id) }
        assertEquals(PlannedClimb.State.PLANNED, state.plannedClimbs.single().state)
        // Saving the day's session completes it; deleting that session opens it again.
        boulders.startPast(today)
        boulders.save()
        val session = boulders.state.value.sessions.single()
        assertEquals(session.id, season.climbs().single().sessionId)
        boulders.delete(session.id)
        assertEquals(PlannedClimb.State.PLANNED, season.climbs().single().state)
    }

    private fun World.log(
        day: LocalDate,
        attempts: Int,
        outcome: ClimbOutcome,
        project: String?,
    ): String {
        boulders.startPast(day)
        val problem = id()
        boulders.saveProblem(ClimbingProblem(problem, null, attempts, outcome, "Blue"), project)
        boulders.save()
        assertNull(boulders.state.value.error)
        return problem
    }

    @Test
    fun projectsLinkAcrossSessionsWithoutChangingThem() = world {
        boulders.refresh()
        val project = boulders.createProject("Blue arete", null, "Gym", "")
        log(today.minusDays(5), 4, ClimbOutcome.NOT_SENT, project)
        // The same name is never joined for the climber.
        log(today.minusDays(4), 2, ClimbOutcome.SEND, null)
        boulders.startPast(today)
        assertTrue(boulders.state.value.triedBefore(project, null))
        val sent = id()
        boulders.saveProblem(ClimbingProblem(sent, null, 1, ClimbOutcome.SEND, "Blue"), project)
        // An unsaved session keeps its links through a restart.
        assertEquals(
            project,
            boulders.state.value.projectOf(boulders.state.value.draft!!.id, sent)?.id,
        )
        boulders.refresh()
        assertEquals(
            project,
            boulders.state.value.projectOf(boulders.state.value.draft!!.id, sent)?.id,
        )
        boulders.save()
        val summary = {
            ClimbingProjectHistory.summary(season.projects().single(), climbing.sessions())
        }
        assertEquals(5, summary().attempts)
        assertEquals(5, summary().attemptsToSend)
        assertEquals(2, summary().sessions)
        val before = climbing.sessions()
        // A correction changes the link only when it is saved.
        val session = before.first { it.date() == today }
        boulders.edit(session.id)
        boulders.saveProblem(session.problems.single(), null)
        assertEquals(5, summary().attempts)
        boulders.cancelEdit()
        assertEquals(5, summary().attempts)
        boulders.edit(session.id)
        boulders.saveProblem(session.problems.single(), null)
        boulders.save()
        assertEquals(4, summary().attempts)
        boulders.deleteProject(project)
        assertEquals(before, climbing.sessions())
        assertEquals(emptyList(), season.projects())
    }

    @Test
    fun discardingOrDeletingASessionDropsOnlyItsOwnLinks() = world {
        boulders.refresh()
        val project = boulders.createProject("", null, "", "")
        log(today.minusDays(5), 1, ClimbOutcome.NOT_SENT, project)
        boulders.startPast(today)
        boulders.saveProblem(ClimbingProblem("p", null, 1, ClimbOutcome.NOT_SENT, ""), project)
        assertEquals(2, season.projects().single().problems.size)
        // Deleting another session keeps the links of the one still being logged.
        boulders.delete(boulders.state.value.sessions.single().id)
        assertEquals(listOf("p"), season.projects().single().problems.map { it.problemId })
        boulders.discardDraft()
        assertEquals(emptyList(), season.projects().single().problems)
    }

    @Test
    fun aClimberWithoutAnyProgrammeKeepsAnArchivedProjectAndItsHistoryThroughABackup() = world {
        boulders.refresh()
        val project = boulders.createProject("Blue arete", null, "Gym", "")
        log(today.minusDays(5), 3, ClimbOutcome.NOT_SENT, project)
        log(today.minusDays(2), 2, ClimbOutcome.SEND, project)
        boulders.planClimb(today, "Easy")
        boulders.saveProject(season.projects().single().copy(archived = true))
        runner.refresh()
        assertNull(state.currentPlan)
        assertEquals(1, state.trainingSessions(today).count { !it.done })
        assertEquals(emptyList(), state.hybridAdvice(today))
        val saved = season.projects().single()
        val sessions = climbing.sessions()
        assertTrue(saved.archived)
        assertEquals(project, saved.id)
        val bytes = SqliteApplicationBackup(db).encode(now)
        boulders.deleteProject(project)
        boulders.delete(sessions.first().id)
        SqliteDataLifecycle(db, System.getProperty("java.io.tmpdir"), { "epoch" }, ::id)
            .restoreApplication(bytes)
        assertEquals(saved, season.projects().single())
        assertEquals(sessions, climbing.sessions())
        val history = ClimbingProjectHistory.summary(saved, climbing.sessions())
        assertEquals(listOf(5, 5), listOf(history.attempts, history.attemptsToSend))
    }

    @Test
    fun aResultIsTheClimbersToChooseAndALaterTryIsNeverAFlash() {
        // 0.40 (C1-12): a problem somebody never sent used to be saved as a flash.
        assertNull(climbOutcome(null, 1, false))
        assertNull(climbOutcome(null, 2, false))
        assertEquals(ClimbOutcome.FLASH, climbOutcome(ClimbOutcome.FLASH, 1, false))
        assertEquals(ClimbOutcome.SEND, climbOutcome(ClimbOutcome.SEND, 1, false))
        assertEquals(ClimbOutcome.NOT_SENT, climbOutcome(ClimbOutcome.NOT_SENT, 1, false))
        assertEquals(ClimbOutcome.SEND, climbOutcome(ClimbOutcome.FLASH, 1, true))
    }

    @Test
    fun aKeptNoteStaysAwayButOthersStillShow() = world {
        plan(run("long", 2, WorkoutCategory.LONG_RUN, 16.0))
        val legs = workout("legs", 1)
        programming.activate(programme(listOf(legs)), null, id(), emptyList())
        runner.refresh()
        val before = coaching.current()
        val note = state.hybridAdvice(today).single()
        ok { checkIns.keepAsPlanned(note.key) }
        assertEquals(emptyList(), state.hybridAdvice(today))
        assertEquals(before, coaching.current())
    }

    /** 0.38: reading a note, answering it and taking the answer back all outlive a restart. */
    @Test
    fun aNoteIsFullOnceAndItsAnswersSurviveARestartAndABackup() = world {
        plan(run("long", 2, WorkoutCategory.LONG_RUN, 16.0))
        programming.activate(programme(listOf(workout("legs", 1))), null, id(), emptyList())
        runner.refresh()
        fun standing() = state.coachingNotes(today).single().standing
        val note = state.hybridAdvice(today).single()
        val before = coaching.current()
        assertEquals(NoteLifecycle.Standing.NEW, standing())
        checkIns.notesSeen()
        // The same for the rest of the day, and nothing else is touched.
        assertEquals(NoteLifecycle.Standing.NEW, standing())
        runner.refresh()
        assertEquals(1, state.seenNotes.size)
        checkIns.notNow(note.key)
        assertEquals(NoteLifecycle.Standing.OPEN, standing())
        runner.refresh()
        assertEquals(NoteLifecycle.Standing.OPEN, standing())
        ok { checkIns.keepAsPlanned(note.key) }
        assertEquals(NoteLifecycle.Standing.KEPT, standing())
        val bytes = SqliteApplicationBackup(db).encode(now)
        SqliteDataLifecycle(db, System.getProperty("java.io.tmpdir"), { "epoch" }, ::id)
            .restoreApplication(bytes)
        runner.refresh()
        assertEquals(NoteLifecycle.Standing.KEPT, standing())
        ok { checkIns.askAgain(note.key) }
        assertEquals(NoteLifecycle.Standing.NEW, standing())
        assertEquals(before, coaching.current())
    }

    @Test
    fun aNoteOffersAChangeThatIsStoredCarriedThroughABackupAndUndone() = world {
        plan(
            run("fast", 1, WorkoutCategory.INTERVALS, 8.0),
            run("long", 3, WorkoutCategory.LONG_RUN, 16.0),
        )
        val legs = workout("legs", 2)
        programming.activate(programme(listOf(legs)), null, id(), emptyList())
        runner.refresh()
        val original = coaching.current()!!.plan()
        val note = state.hybridAdvice(today).single()
        assertEquals(HybridCoordination.Kind.LEG_DAYS_IN_A_ROW, note.kind)
        // Nothing changes until one offered change is chosen; anything else is refused.
        assertEquals(original, coaching.current()!!.plan())
        checkIns.acceptAdvice("long", AcceptedAdjustment.Option.REST)
        assertNotNull(state.error)
        assertEquals(emptyList(), season.adjustments())
        val easier = note.choices.first { it.option == AcceptedAdjustment.Option.FEWER_SETS }
        ok { checkIns.acceptAdvice(easier.session.id, easier.option) }
        val saved = season.adjustments().single()
        assertNull(saved.checkInId)
        assertEquals(HybridCoordination.Kind.LEG_DAYS_IN_A_ROW, saved.advice)
        assertEquals(emptyList(), season.checkIns())
        // Settled: the same clash is not raised again, and a refresh changes nothing more.
        assertEquals(emptyList(), state.hybridAdvice(today))
        runner.refresh()
        assertEquals(listOf(saved), season.adjustments())
        val bytes = SqliteApplicationBackup(db).encode(now)
        SqliteDataLifecycle(db, System.getProperty("java.io.tmpdir"), { "epoch" }, ::id)
            .restoreApplication(bytes)
        assertEquals(listOf(saved), season.adjustments())
        runner.refresh()
        ok { checkIns.undo(saved.id) }
        assertTrue(season.adjustments().single().reversed)
        assertEquals(
            legs.definition().slots().map { it.target()?.sets() },
            state.gymProgramme!!.workouts().single().definition().slots().map {
                it.target()?.sets()
            },
        )
        assertEquals(listOf(note.key), state.hybridAdvice(today).map { it.key })
    }

    @Test
    fun oneRestDayAcceptedFromTheWeeklyNoteIsEnoughForThatWeek() = world {
        plan(
            *(0L..13L)
                .map {
                    if (it % 2 == 1L) run("run$it", it, WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0)
                    else run("run$it", it, WorkoutCategory.EASY_RUN, 5.0)
                }
                .toTypedArray()
        )
        boulders.refresh()
        boulders.planClimb(today.plusDays(2), "Easy")
        runner.refresh()
        val note =
            state.hybridAdvice(today).single { it.kind == HybridCoordination.Kind.NO_REST_DAY }
        val choice = note.choices.single()
        ok { checkIns.acceptAdvice(choice.session.id, choice.option) }
        assertTrue(coaching.current()!!.plan().workouts().none { it.id() == choice.session.id })
        assertTrue(
            state.hybridAdvice(today).none { it.kind == HybridCoordination.Kind.NO_REST_DAY }
        )
        // Making the plan again does not treat a note as tiredness: no other day is eased.
        assertEquals(1, season.adjustments().size)
        ok { checkIns.undo(season.adjustments().single().id) }
        assertTrue(coaching.current()!!.plan().workouts().any { it.id() == choice.session.id })
        // Declined, it stays away for good.
        ok { checkIns.keepAsPlanned(note.key) }
        assertTrue(
            state.hybridAdvice(today).none { it.kind == HybridCoordination.Kind.NO_REST_DAY }
        )
    }

    @Test
    fun chosenStrengthDaysAreIntentionsNotWorkoutsOrRestDays() = world {
        plan(run("a", 1, WorkoutCategory.EASY_RUN, 5.0))
        val base = coaching.current()!!.goalSnapshot()
        val p = base.preferences()
        val profile =
            UserProfile(
                base.raceGoal(),
                TrainingPreferences(
                    p.strategy(),
                    p.runningDays(),
                    3,
                    p.longRunDay(),
                    setOf(today.dayOfWeek),
                    p.scheduleType(),
                    p.units(),
                ),
                false,
            )
        val s = state.copy(profile = profile)
        val entry = sharedCalendarEntries(s, today, today).single()
        assertEquals(INTENDED_STRENGTH, entry.label())
        // Nothing is claimed about a day that has passed.
        assertFalse(s.intendedStrengthDay(today.minusDays(7), today))
        assertTrue(
            sharedCalendarEntries(s, today.minusDays(7), today).none {
                it.category() == CalendarData.Category.STRENGTH
            }
        )
        val week =
            WeekAtAGlance.nextSevenDays(s, today, { it.atZone(ZoneOffset.UTC).toLocalDate() }) {
                it.name
            }
        assertEquals(INTENDED_STRENGTH, week.first().sessions.single().title)
        assertFalse(WeekAtAGlance.summary(week).orEmpty().contains("strength"))
    }
}
