package org.racedaydreams.coach

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.application.CoachOperationRunner
import org.racedaydreams.coach.application.StrengthCoordinator
import org.racedaydreams.coach.strength.*
import org.racedaydreams.coach.widgets.WidgetPage
import org.racedaydreams.coach.widgets.WidgetScene
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.domain.GoalMode
import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.race.RaceEffort
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.RaceState
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.storage.*

/**
 * The journeys that must work from end to end, with the storage the app ships: the real schema, the
 * real repositories and their real limits. Only the clock and the ids are replaced. 0.33 failed
 * here because a stand-in repository accepted what the real one refuses.
 */
class CriticalJourneysTest {
    private val start = Instant.parse("2027-03-01T09:00:00Z")
    private val ids = AtomicInteger()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var seconds = 0L
    private var process = "process"

    private fun now(): Instant = start.plusSeconds(seconds)

    private fun today(): LocalDate = now().atZone(ZoneOffset.UTC).toLocalDate()

    private fun id() = "id-${ids.incrementAndGet()}"

    @AfterTest fun close() = scope.cancel()

    private inner class App(
        val db: SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:"),
        val typed: MutableMap<String, Any?> = mutableMapOf(),
    ) {
        init {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(start.toString(), "journeys")
            }
        }

        /** What a locked phone would be told, as last planned. */
        var planned: List<GymBlockAlert> = emptyList()
        val gym = SqliteGymExecutions(db, ::now, PortableLegacyStrengthFingerprint)
        val programmes = SqliteStrengthProgramming(db, ::now) { today() }
        val drafts = SqliteConcreteStrengthProgrammes(db, ::now) { today() }
        val coaching = SqliteCoachingRepository(db, ::now, ::id, PortableLegacyStrengthFingerprint)
        val goals = SqliteStrengthGoals(db)
        val model =
            SharedGymNowCoordinator(
                db,
                gym,
                SqliteGymAssociations(db, ::now),
                programmes,
                coaching,
                { _, _ -> null },
                gym::favourites,
                gym::recentActual,
                gym::finishedActualIds,
                object : GymNowRetainedState {
                    val values = typed

                    override fun get(key: String): Any? = values[key]

                    override fun set(key: String, value: Any?) {
                        values[key] = value
                    }

                    override fun remove(key: String) {
                        values.remove(key)
                    }

                    override fun strings(key: String): List<String>? =
                        (values[key] as? List<*>)?.map { it as String }
                },
                scope,
                { GymExecution.Tick(process, seconds * 1000, now()) },
                { GymRestTimer.Clock("boot", seconds * 1000) },
                { _, _ -> },
                ::now,
                { ZoneOffset.UTC },
                ::id,
                Dispatchers.Unconfined,
                { alerts, _ -> planned = alerts },
            )
        val lifecycle =
            SqliteDataLifecycle(
                db,
                java.nio.file.Files.createTempDirectory("journeys").toString(),
                ::id,
                ::id,
            )
        val state
            get() = model.state.value

        fun act(action: () -> Unit) {
            action()
            runBlocking { withTimeout(20_000) { while (state.busy || state.loading) delay(5) } }
            assertNull(state.error, state.error)
        }

        fun activeGoal() =
            goals.save(
                StrengthGoal(
                    "goal",
                    StrengthGoalKind.LOAD_AND_REPETITIONS,
                    StrengthGoalTarget.Performance(
                        "bench-press",
                        80.0,
                        ExerciseConventions.Load.TOTAL,
                        8,
                    ),
                    StrengthGoal.Priority.PRIMARY,
                    now(),
                    ZoneOffset.UTC,
                ),
                now(),
            )

        fun suggest(pattern: SessionPlan.Preset?, minutes: Int = 45) {
            act {
                model.suggestions.generateConditioning(
                    ConditioningCoach.Request(
                        minutes,
                        setOf("dumbbells", "bench"),
                        GymProgramme.Experience.INTERMEDIATE,
                        pattern = pattern,
                    )
                )
            }
            assertNotNull(state.generated)
        }

        val execution
            get() = state.view!!.observed()!!

        /**
         * Weights are the athlete's to choose, so a first round is typed and later ones confirmed.
         */
        fun round() {
            val ready = model.blocks.readyRound()
            if (ready != null) return act { model.blocks.confirmRound(ready) }
            act { model.blocks.openRound() }
            for (row in state.round!!) if (
                row.exercise.measurement().usesLoad() && row.form.kilograms.isBlank()
            )
                act { model.blocks.changeRound(row.copy(form = row.form.copy(kilograms = "12"))) }
            act { model.blocks.saveRound() }
        }

        fun open(block: WorkoutBlock) = act { model.blocks.startBlock(block.id) }
    }

    /** 0.36 (UX-05): a goal the plan cannot train is part of what the preview shows. */
    @Test
    fun aGoalLiftWithoutItsEquipmentIsShownUntilThePlanTrainsIt() {
        val app = App()
        app.activeGoal()
        val model = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val without =
            plan(model, 6, days, null, setOf(ExerciseMetadata.Equipment.DUMBBELLS)).missingGoals
        assertEquals("bench-press", without.single().exerciseId)
        assertEquals(MissingGoal.Reason.EQUIPMENT, without.single().reason)
        assertTrue(ExerciseMetadata.Equipment.BARBELL in without.single().needs)
        // The goal itself is untouched, and choosing the equipment brings the lift back.
        assertEquals(1, app.goals.goals().active.size)
        assertEquals(emptyList(), plan(model, 6, days, null).missingGoals)

        fun design(equipment: String) =
            app.act {
                app.model.suggestions.generate(
                    GymNowWorkouts.Request(
                        45,
                        setOf(equipment),
                        GymNowWorkouts.Focus.FULL_BODY,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                    )
                )
            }
        design("dumbbells")
        assertEquals("bench-press", app.state.generatedMissingGoals.single().exerciseId)
        design("full gym")
        assertEquals(emptyList(), app.state.generatedMissingGoals)
    }

    /** 0.36 (UX-11): forms start from recorded workouts, then from the programme in use. */
    @Test
    fun formsStartFromWhatIsRecordedAndNeverChangeTheProgramme() {
        val app = App()
        app.act { app.model.refresh() }
        assertEquals(SuggestedSetup(), app.state.suggested)
        repeat(3) {
            app.act {
                app.model.suggestions.generate(
                    GymNowWorkouts.Request(
                        30,
                        setOf("dumbbells", "bench"),
                        GymNowWorkouts.Focus.UPPER,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.BEGINNER,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                    )
                )
            }
            app.act { app.model.suggestions.startGenerated {} }
            assertEquals(GymExecution.Origin.GENERATED, app.execution.origin())
            // 0.38 ACC-02: an empty set says why it was not saved, until it is corrected.
            app.model.saveSet()
            runBlocking { withTimeout(20_000) { while (app.state.busy) delay(5) } }
            assertEquals(0, app.execution.actualSets().size)
            assertNotNull(app.state.error)
            app.act { app.model.updateForm { it.copy(kilograms = "12", repetitions = "10") } }
            assertNull(app.state.error)
            app.act { app.model.saveSet() }
            seconds += 1800
            app.act { app.model.finish(true) }
        }
        val recorded = app.state.suggested
        assertEquals(SuggestedSetup.Source.WORKOUTS, recorded.source)
        assertTrue("dumbbells" in recorded.labels())
        assertFalse("full gym" in recorded.labels())

        val model = planner(app)
        assertEquals(recorded.equipment, settle(model) { reload() }.suggested.equipment)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val state = plan(model, 4, days, null, setOf(ExerciseMetadata.Equipment.KETTLEBELLS))
        assertEquals(8, state.overview!!.total)
        assertEquals(listOf("kettlebells"), state.overview!!.equipment)
        settle(model) { activate(state.draft!!, "accept", {}) }

        app.act { app.model.refresh() }
        assertEquals(SuggestedSetup.Source.PROGRAMME, app.state.suggested.source)
        assertTrue("kettlebells" in app.state.suggested.labels())
        // A workout for other equipment today leaves the programme's own choices alone.
        app.act {
            app.model.suggestions.generate(
                GymNowWorkouts.Request(
                    20,
                    setOf("full gym"),
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Experience.EXPERIENCED,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Effort.RPE,
                )
            )
        }
        assertEquals(
            state.draft!!.programme().settings(),
            app.programmes
                .currentReference()!!
                .let { app.programmes.programme(it.id(), it.revision())!! }
                .settings(),
        )
    }

    /**
     * 0.36: one programme from first preview to its replacement, through real storage: edited,
     * used, interrupted by a restart, stopped early, corrected, progressed from the evidence,
     * replaced, and restored elsewhere with every earlier version and result as it was.
     */
    @Test
    fun aProgrammeIsMadeUsedCorrectedProgressedReplacedAndRestored() {
        val app = App()
        app.act { app.model.refresh() }
        app.activeGoal()
        val model = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val previewed = plan(model, 6, days, null).draft!!.programme()
        assertNull(app.programmes.currentReference(), "A preview changes nothing")
        assertTrue(
            previewed.workouts().any { w ->
                w.definition().slots().any { it.exercise().id() == "bench-press" }
            }
        )
        // Edited before it is accepted.
        val opening = previewed.workouts().first()
        val dropped = opening.definition().slots().last()
        val edited = settle(model) { removeSlot(opening.id(), dropped.id()) }.draft!!
        settle(model) { activate(edited, "accept-1", {}) }
        val first = app.programmes.currentReference()!!
        fun stored(reference: StrengthProgrammingRepository.Reference, from: App = app) =
            from.programmes.programme(reference.id(), reference.revision())!!
        assertEquals(edited.programme().workouts(), stored(first).workouts())
        assertFalse(
            stored(first).workouts().first().definition().slots().any { it.id() == dropped.id() }
        )

        fun lift(app: App, kilograms: String, repetitions: String) {
            app.act {
                app.model.updateForm {
                    it.copy(kilograms = kilograms, repetitions = repetitions, effort = "7")
                }
            }
            app.act { app.model.saveSet() }
        }
        /** Every set of the goal lift, and one set of everything else. */
        fun train(app: App, workout: StrengthProgramme.Workout, kilograms: String) {
            app.act { app.model.refresh() }
            app.act { app.model.startPlanned(workout.id()) {} }
            for (slot in
                workout.definition().slots().filter { it.exercise().id() == "bench-press" }) {
                app.act { app.model.select(slot.id()) }
                repeat(slot.target()!!.sets()) {
                    seconds += 180
                    lift(app, kilograms, "${slot.target()!!.maximumReps()}")
                }
            }
            seconds += 600
            app.act { app.model.finish(true) }
        }

        // Interrupted after one set: the app restarts, the workout and programme are both there.
        app.act { app.model.refresh() }
        app.act { app.model.startPlanned(opening.id()) {} }
        val bench =
            app.execution.prescription()!!.slots().first { it.exercise().id() == "bench-press" }
        app.act { app.model.select(bench.id()) }
        lift(app, "60", "${bench.target()!!.maximumReps()}")
        process = "after-restart"
        seconds += 300
        val again = App(app.db)
        again.act { again.model.refresh() }
        assertEquals(first.id(), again.state.programme!!.id())
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        again.act { again.model.resume() }
        assertEquals(1, again.execution.actualSets().size)
        repeat(bench.target()!!.sets() - 1) {
            seconds += 180
            lift(again, "60", "${bench.target()!!.maximumReps()}")
        }
        again.act { again.model.finish(true) }
        val partial = again.gym.recentActual(5).single()
        assertEquals(bench.target()!!.sets(), partial.exercises().sumOf { it.sets().size })
        again.act { again.model.refresh() }
        assertTrue(opening.id() in again.state.completedProgrammeSessions)

        // Corrected afterwards: the workout keeps its place in the programme.
        val form =
            HistoricalStrengthForm(
                partial,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        form.openExercise("bench-press", 0)
        form.editSet(0, false)
        form.enterLoad("62.5")
        assertTrue(form.commitSet(false))
        assertTrue(form.saveExercise(false))
        again.coaching.saveStrength(form.finish(partial.id(), now(), LocalZone.SYSTEM))
        assertEquals(
            62.5,
            again.gym.recentActual(5).single().exercises().single().sets().maxOf { it.kilograms() },
        )
        again.act { again.model.refresh() }
        assertTrue(opening.id() in again.state.completedProgrammeSessions)

        // More evidence, then a reviewed change to what is still to come.
        for (workout in
            stored(first)
                .workouts()
                .drop(1)
                .filter { w -> w.definition().slots().any { it.exercise().id() == "bench-press" } }
                .take(3)) {
            seconds =
                java.time.Duration.between(
                        start,
                        workout.date().atTime(9, 0).toInstant(ZoneOffset.UTC),
                    )
                    .seconds
            train(again, workout, "62.5")
        }
        seconds += 3600
        val planner = planner(again)
        settle(planner) { reload() }
        val future = settle(planner) { prepareFuture {} }
        val done = again.gym.recentActual(20)
        assertEquals(4, future.protectedWorkoutIds.size)
        val ahead =
            future.draft!!.programme().workouts().filter { it.id() !in future.protectedWorkoutIds }
        val target =
            ahead
                .filter { it.date().isAfter(today()) }
                .firstNotNullOf { w ->
                    w.definition()
                        .slots()
                        .firstOrNull { it.exercise().id() == "bench-press" }
                        ?.let { w to it }
                }
        val advice =
            settle(planner) { reviewProgression(target.first.id(), target.second.id()) }
                .progressionReview!!
                .advice
        assertTrue(advice.reason().isNotBlank())
        if (advice.proposedTarget() != null) settle(planner) { saveProgressionProposal() }
        else
            settle(planner) {
                removeSlot(target.first.id(), target.first.definition().slots().last().id())
            }
        settle(planner) { activate(planner.state.value.draft!!, "accept-2", {}) }
        val second = again.programmes.currentReference()!!
        assertEquals(first.id(), second.id())
        assertTrue(second.revision() > first.revision())
        assertEquals(edited.programme().workouts(), stored(first, again).workouts())

        // Replaced by a different programme; the old one and its results stay what they were.
        val next = plan(planner, 4, setOf(DayOfWeek.TUESDAY), null)
        settle(planner) { activate(next.draft!!, "accept-3", {}) }
        val third = again.programmes.currentReference()!!
        assertNotEquals(first.id(), third.id())
        assertEquals(edited.programme().workouts(), stored(first, again).workouts())
        assertEquals(done, again.gym.recentActual(20))

        // Restored elsewhere: the same versions, results, goal, bests and links to the plan.
        var bytes = ByteArray(0)
        again.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(third, restored.programmes.currentReference())
        for (version in listOf(first, second, third)) assertEquals(
            stored(version, again),
            stored(version, restored),
        )
        assertEquals(done, restored.gym.recentActual(20))
        assertEquals(again.goals.goals(), restored.goals.goals())
        assertEquals(
            completedGymSessions(again.db, first.id()),
            completedGymSessions(restored.db, first.id()),
        )
        assertEquals(4, completedGymSessions(restored.db, first.id()).size)
        val bests = StrengthRecords.best(StrengthRecords.progression(done, now()))
        assertTrue(bests.isNotEmpty())
        assertEquals(
            bests,
            StrengthRecords.best(StrengthRecords.progression(restored.gym.recentActual(20), now())),
        )
        restored.act { restored.model.refresh() }
        assertEquals(third.id(), restored.state.programme!!.id())
    }

    /**
     * 0.41: gym on one day and a park on the other, then one gym workout done in a hotel room. The
     * programme, the places and every other day stay as they were.
     */
    @Test
    fun aProgrammeTrainsInTwoPlacesAndOneWorkoutSomewhereElse() {
        val app = App()
        app.act { app.model.refresh() }
        val planner = planner(app)
        val gym =
            TrainingPlace(
                "gym",
                "City gym",
                TrainingPlace.Kind.GYM,
                ExerciseMetadata.Equipment.entries.toSet(),
            )
        val park =
            TrainingPlace(
                "park",
                "River park",
                TrainingPlace.Kind.PARK,
                setOf(ExerciseMetadata.Equipment.PULL_UP_BAR),
            )
        val added = mutableListOf<TrainingPlace>()
        for (place in listOf(gym, park)) planner.places.save(
            place.id,
            place.name,
            place.kind,
            place.equipment,
            added::add,
        )
        runBlocking { withTimeout(20_000) { while (added.size < 2) delay(5) } }
        assertEquals(setOf(gym, park), planner.places.state.value.places.toSet())

        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                45,
                gym.equipment,
                weekAt(null, days, listOf("THURSDAY=park"), planner.places.state.value.places),
            )
        val draft =
            settle(planner) { generate("Two places", today(), 4, settings, null, false, {}) }
                .draft!!
        settle(planner) { activate(draft, "accept", {}) }
        fun stored() =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        val before = stored()
        assertEquals(settings, before.settings())
        fun fits(
            slots: List<GymWorkoutDefinition.Slot>,
            equipment: Set<ExerciseMetadata.Equipment>,
        ) =
            slots.all {
                ExerciseMetadataCatalog.require(it.exercise().id()!!)
                    .equipment()
                    .availableWith(equipment)
            }
        val outside = before.workouts().filter { it.date().dayOfWeek == DayOfWeek.THURSDAY }
        assertEquals(4, outside.size)
        assertTrue(outside.all { fits(it.definition().slots(), park.equipment) })

        val monday = before.workouts().first { it.date().dayOfWeek == DayOfWeek.MONDAY }
        val hotel = setOf(ExerciseMetadata.Equipment.DUMBBELLS)
        assertFalse(fits(monday.definition().slots(), hotel))
        app.act { app.model.refresh() }
        app.act { app.model.previewElsewhere(monday.id()!!, hotel) }
        val preview = app.state.elsewhere!!
        assertTrue(preview.result.changes.isNotEmpty())
        assertNull(app.state.view?.observed(), "A preview starts nothing")
        app.act { app.model.startPlanned(monday.id()!!, preview) {} }
        assertNull(app.state.elsewhere)
        assertEquals(GymExecution.Origin.PLANNED, app.execution.origin())
        assertTrue(fits(app.execution.slots(), hotel))
        assertEquals(preview.planned, app.execution.prescription(), "The plan itself is kept")

        // The changed workout is what a restart brings back, and what is finished.
        process = "after-restart"
        val again = App(app.db)
        again.act { again.model.refresh() }
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        again.act { again.model.resume() }
        assertTrue(fits(again.execution.slots(), hotel))
        val loaded = again.execution.slots().first { it.exercise().measurement().usesLoad() }
        again.act { again.model.select(loaded.id()) }
        again.act { again.model.updateForm { it.copy(kilograms = "12", repetitions = "10") } }
        again.act { again.model.saveSet() }
        seconds += 1800
        again.act { again.model.finish(true) }
        again.act { again.model.refresh() }
        assertTrue(monday.id() in again.state.completedProgrammeSessions)
        assertEquals(before, stored())

        // Taking the park away leaves the programme's own copy.
        var gone = false
        planner.places.remove("park") { gone = true }
        runBlocking { withTimeout(20_000) { while (!gone) delay(5) } }
        assertEquals(before, stored())
        assertEquals(
            settings.week(),
            weekAt(settings.week(), days, listOf("THURSDAY=park"), listOf(gym)),
        )
    }

    /** 0.41 E: muscles by day are stored, kept by a copy of the programme, and really trained. */
    @Test
    fun aProgrammeKeepsTheMusclesChosenForItsDays() {
        val app = App()
        app.act { app.model.refresh() }
        val planner = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        var chosen =
            MuscleChoices.toggle(emptyList(), "ALL", '-', ExerciseMetadata.BodyArea.FOREARMS)
        chosen = MuscleChoices.choose(chosen, "MONDAY", MuscleWishes.Preset.LOWER)
        chosen = MuscleChoices.toggle(chosen, "THURSDAY", '+', ExerciseMetadata.BodyArea.CHEST)
        val week = MuscleChoices.onto(null, chosen, days)
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.ENDURANCE,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                45,
                ExerciseMetadata.Equipment.entries.toSet(),
                week,
            )
        val draft =
            settle(planner) { generate("Muscles", today(), 4, settings, null, false, {}) }.draft!!
        settle(planner) { activate(draft, "accept", {}) }
        val stored =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        assertEquals(settings, stored.settings())
        assertEquals(chosen.toSet(), MuscleChoices.of(stored.settings().week()).toSet())
        for (workout in stored.workouts()) {
            val main = MuscleWishes.coverage(workout.definition()).first
            assertFalse(ExerciseMetadata.BodyArea.FOREARMS in main)
            if (workout.date().dayOfWeek == DayOfWeek.MONDAY)
                assertFalse(ExerciseMetadata.BodyArea.CHEST in main)
            else assertTrue(ExerciseMetadata.BodyArea.CHEST in main)
        }
        // Dropping a day drops its wishes, and nothing else.
        assertEquals(
            setOf(DayOfWeek.MONDAY),
            MuscleChoices.onto(week, chosen, setOf(DayOfWeek.MONDAY))!!.days.keys,
        )
    }

    /** 0.41 F: a length for each day, and a planned workout done in the time there really is. */
    @Test
    fun aShortDayAndAWorkoutInLessTime() {
        val app = App()
        app.act { app.model.refresh() }
        val planner = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val chosen = DayMinutes.with(emptyList(), DayOfWeek.THURSDAY, 20)
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                60,
                ExerciseMetadata.Equipment.entries.toSet(),
                DayMinutes.onto(null, chosen, days),
            )
        val draft =
            settle(planner) { generate("Times", today(), 4, settings, null, false, {}) }.draft!!
        settle(planner) { activate(draft, "accept", {}) }
        fun stored() =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        val before = stored()
        assertEquals(settings, before.settings())
        assertEquals(chosen, DayMinutes.of(before.settings().week()))
        for (workout in before.workouts()) assertTrue(
            workout.estimatedMinutes() <=
                if (workout.date().dayOfWeek == DayOfWeek.THURSDAY) 20 else 60
        )
        val monday = before.workouts().first { it.date().dayOfWeek == DayOfWeek.MONDAY }
        app.act { app.model.refresh() }
        app.act { app.model.previewElsewhere(monday.id()!!, settings.equipment(), 25) }
        val preview = app.state.elsewhere!!
        assertTrue(preview.result.minutes!! <= 25)
        app.act { app.model.startPlanned(monday.id()!!, preview) {} }
        assertEquals(preview.result.definition.slots(), app.execution.slots())
        assertEquals(preview.planned, app.execution.prescription(), "The plan is kept")

        val again = App(app.db)
        again.act { again.model.refresh() }
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        assertEquals(preview.result.definition.slots(), again.execution.slots())
        again.act { again.model.resume() }
        again.act { again.model.select(again.execution.slots()[0].id()) }
        again.act { again.model.updateForm { it.copy(kilograms = "60", repetitions = "5") } }
        again.act { again.model.saveSet() }
        seconds += 1500
        again.act { again.model.finish(true) }
        again.act { again.model.refresh() }
        assertTrue(monday.id() in again.state.completedProgrammeSessions)
        assertEquals(before, stored())
    }

    /** 0.41 G: ways of training chosen in the form reach the stored programme and the workout. */
    @Test
    fun aWayOfTrainingChosenForADayIsPlannedAndDone() {
        val app = App()
        app.act { app.model.refresh() }
        val planner = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val chosen =
            FormatChoices.with(
                FormatChoices.toggle(emptyList(), WorkoutFormat.SETS),
                DayOfWeek.MONDAY,
                WorkoutFormat.EMOM,
            )
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                30,
                emptySet(),
                FormatChoices.onto(null, chosen, days),
            )
        val draft =
            settle(planner) { generate("Formats", today(), 4, settings, null, false, {}) }.draft!!
        settle(planner) { activate(draft, "accept", {}) }
        val stored =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        assertEquals(chosen.toSet(), FormatChoices.of(stored.settings().week()).toSet())
        val monday = stored.workouts().first { it.date().dayOfWeek == DayOfWeek.MONDAY }
        val block = monday.definition().structure()!!.blocks.first()
        assertEquals(WorkoutBlock.Kind.EMOM, block.kind)
        app.act { app.model.refresh() }
        app.act { app.model.startPlanned(monday.id()!!, null) {} }
        app.act { app.model.blocks.startBlock(block.id) }
        seconds += 130
        app.act { app.model.blocks.observeNow() }
        assertEquals(0, app.execution.actualSets().size, "A clock never records a set")
        app.act {
            app.model.blocks.markIntervals(block.id, listOf(0, 1), IntervalResult.Outcome.COMPLETED)
        }
        assertEquals(2, app.execution.blocks().single().intervals.size)
    }

    /** 0.41 J: a busy week is previewed, started, and put back, through real storage. */
    /** 0.41 K1: an own name finds the exercise in Gym Now, and still does after a restore. */
    @Test
    fun anOwnExerciseNameIsFoundAndRestored() {
        val app = App()
        SqliteStrengthChoices(app.db).saveNames("chest-supported-row", listOf("Sam's row"))
        app.act { app.model.refresh() }
        fun found(from: App, words: String) =
            chooserFindings(
                from.state.exercises,
                words,
                emptySet(),
                emptyList(),
                emptySet(),
                emptySet(),
                own = from.state.exerciseNames,
            )
        assertEquals("chest-supported-row", found(app, "sams row").rows.first().id())
        assertEquals(1, found(app, "sams row").named)
        val near = found(app, "sandbag squat thrust")
        assertEquals(0, near.named)
        assertTrue(near.related > 0)

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        restored.act { restored.model.refresh() }
        assertEquals("chest-supported-row", found(restored, "Sam’s Rows").rows.first().id())
        assertEquals(app.state.exerciseNames, restored.state.exerciseNames)
    }

    @Test
    fun aFewDifferentWeeksCanBePutBack() {
        val app = App()
        app.act { app.model.refresh() }
        val planner = planner(app)
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                2,
                45,
                emptySet(),
            )
        val draft =
            settle(planner) { generate("Busy", today(), 6, settings, null, false, {}) }.draft!!
        settle(planner) { activate(draft, "accept", {}) }
        fun stored() =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        fun shape(p: StrengthProgramme) =
            p.workouts().map { w -> w.date() to w.definition().slots() }
        val original = stored()
        assertFalse(planner.state.value.temporaryUndo)
        val preview =
            settle(planner) {
                prepareTemporary(TemporaryChange.Wish(2, sessions = 1, minutes = 20)) {}
            }
        assertEquals(shape(original), shape(stored()), "A preview changes nothing")
        settle(planner) { activate(preview.draft!!, "busy", {}) }
        assertEquals(original.workouts().size - 2, stored().workouts().size)
        assertTrue(planner.state.value.temporaryUndo)
        val back = settle(planner) { prepareTemporaryUndo {} }
        settle(planner) { activate(back.draft!!, "back", {}) }
        assertEquals(shape(original), shape(stored()))
        assertFalse(planner.state.value.temporaryUndo)
    }

    private fun rows(db: SqlDatabase, columns: Map<String, List<String>>) =
        columns.mapValues { (table, names) ->
            db.query("SELECT ${names.joinToString { "\"$it\"" }} FROM \"$table\" ORDER BY rowid")
                .map { it.toString() }
        }

    private fun columns(db: SqlDatabase) =
        db.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name"
            )
            .map { (it[0] as SqlValue.Text).value }
            .associateWith { table ->
                db.query("PRAGMA table_info(\"$table\")").map { (it[1] as SqlValue.Text).value }
            }

    /** 0.41 L: a database written by the published 0.40 app, with the six reference sessions. */
    @Test
    fun whatThePublished040AppSavedIsKeptAndUsed() {
        val file = java.nio.file.Files.createTempFile("from-040", ".db").toFile()
        java.util.zip
            .GZIPInputStream(
                java.io.File("../scripts/audit/seeds/six-sessions.sqlite.gz").inputStream()
            )
            .use { from -> file.outputStream().use { from.copyTo(it) } }
        val db = JdbcDatabase("jdbc:sqlite:$file")
        assertEquals("[Integer(value=26)]", db.query("PRAGMA user_version").single().toString())
        val before = columns(db)
        val kept = rows(db, before)
        val app = App(db)
        assertEquals(kept, rows(db, before), "The update changes no row")
        app.act { app.model.refresh() }
        val history = app.gym.recentActual(20)
        assertEquals(6, history.size)
        assertTrue(history.any { it.blocks().isNotEmpty() })

        // The old history feeds a new kind of programme, which survives a restart.
        val planner = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val park = place()
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                45,
                ExerciseMetadata.Equipment.entries.toSet(),
                weekAt(null, days, listOf("THURSDAY=park"), listOf(park)),
            )
        val draft =
            settle(planner) { generate("After 0.40", today(), 4, settings, null, false, {}) }
                .draft!!
        settle(planner) { activate(draft, "accept", {}) }
        process = "after-restart"
        db.close()
        val again = App(JdbcDatabase("jdbc:sqlite:$file"))
        again.act { again.model.refresh() }
        assertEquals(history, again.gym.recentActual(20))
        val current = again.programmes.currentReference()!!
        assertEquals(
            settings,
            again.programmes.programme(current.id(), current.revision())!!.settings(),
        )

        // And all of it travels in a backup.
        var bytes = ByteArray(0)
        again.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(history, restored.gym.recentActual(20))
        again.db.close()
        file.delete()
    }

    private fun place() =
        TrainingPlace(
            "park",
            "River park",
            TrainingPlace.Kind.PARK,
            setOf(ExerciseMetadata.Equipment.PULL_UP_BAR),
        )

    /** Stops at one write, as when the phone kills the app or the storage is full. */
    private class Cut(private val db: SqlDatabase) : SqlDatabase by db {
        var at = 0
        var written = 0

        override fun execute(sql: String, arguments: List<SqlValue>) {
            if (at > 0 && ++written == at) throw StorageException("Cut short")
            db.execute(sql, arguments)
        }
    }

    /** 0.41 L: whichever write is the last, what 0.41 stores is there completely or not at all. */
    @Test
    fun aWriteCutShortLeavesEverythingAsItWas() {
        val cut = Cut(JdbcDatabase("jdbc:sqlite::memory:"))
        val app = App(cut)
        app.act { app.model.refresh() }
        val planner = planner(app)
        fun wait() = runBlocking {
            withTimeout(20_000) { while (planner.state.value.busy) delay(5) }
        }
        fun everyCut(what: String, action: () -> Unit) {
            val all = columns(cut)
            val before = rows(cut, all)
            for (at in 1..500) {
                cut.at = at
                cut.written = 0
                runCatching(action)
                wait()
                val reached = cut.written >= at
                cut.at = 0
                if (!reached) {
                    assertTrue(at > 1, "$what wrote nothing")
                    assertNotEquals(before, rows(cut, all), what)
                    return
                }
                assertEquals(before, rows(cut, all), "$what, cut at write $at")
            }
            fail("$what never finished")
        }
        val places = SqliteTrainingPlaces(cut)
        val names = SqliteStrengthChoices(cut)
        everyCut("A place") { places.save(place()) }
        everyCut("Two names") { names.saveNames("chest-supported-row", listOf("One", "Two")) }
        everyCut("Other names") { names.saveNames("chest-supported-row", listOf("Three", "Four")) }

        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val settings =
            StrengthProgramme.Settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                days,
                2,
                45,
                ExerciseMetadata.Equipment.entries.toSet(),
                weekAt(null, days, listOf("THURSDAY=park"), listOf(place())),
            )
        val draft =
            settle(planner) { generate("Cut", today(), 6, settings, null, false, {}) }.draft!!
        everyCut("Accepting a programme") { planner.activate(draft, "accept", {}) }
        val change =
            settle(planner) {
                prepareTemporary(TemporaryChange.Wish(2, sessions = 1, minutes = 20)) {}
            }
        everyCut("Accepting other weeks") { planner.activate(change.draft!!, "busy", {}) }
        everyCut("Removing a place") { places.delete("park") }
    }

    private fun planner(app: App): SharedStrengthGenerationCoordinator {
        val retained = arrayOfNulls<String>(1)
        return SharedStrengthGenerationCoordinator(
            app.db,
            app.drafts,
            app.programmes,
            app.coaching,
            app.gym,
            app.gym::recentActual,
            scope,
            { retained[0] },
            { retained[0] = it },
            ::now,
            ::today,
            ::id,
            Dispatchers.Unconfined,
        )
    }

    private fun settle(
        model: SharedStrengthGenerationCoordinator,
        action: SharedStrengthGenerationCoordinator.() -> Unit,
    ): StrengthGenerationState {
        model.action()
        runBlocking {
            withTimeout(20_000) {
                while (model.state.value.busy || model.state.value.loading) delay(5)
            }
        }
        assertNull(model.state.value.error, model.state.value.error)
        return model.state.value
    }

    private fun plan(
        model: SharedStrengthGenerationCoordinator,
        weeks: Int,
        days: Set<DayOfWeek>,
        template: String?,
        equipment: Set<ExerciseMetadata.Equipment> = ExerciseMetadata.Equipment.entries.toSet(),
    ) =
        settle(model) {
            generate(
                "Journey",
                today(),
                weeks,
                StrengthProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Experience.INTERMEDIATE,
                    days,
                    days.size,
                    45,
                    equipment,
                ),
                template,
                false,
                {},
            )
        }

    /**
     * 0.35: a race, a plan for it, one workout of runs and stations, and the plan updated from the
     * result: all through real storage, with nothing done twice and nothing lost.
     */
    @Test
    fun aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate() {
        val app = App()
        val race =
            SeasonRace(
                "race",
                RaceGoal(
                    RaceDistance.HYROX,
                    "City race",
                    today().plusWeeks(6),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
            )
        SqliteSeason(app.db).saveRace(race, today())
        val model = planner(app)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        // The programme never mentions a sled; the race says there is one.
        plan(
            model,
            7,
            days,
            null,
            ExerciseMetadata.Equipment.entries.filter { it.name != "SLED" }.toSet(),
        )
        val plain = model.state.value.draft!!.programme()
        settle(model) { addHyrox() }
        val draft = model.state.value.draft!!
        assertEquals(draft, app.drafts.get(draft.id()))
        val ours = draft.programme().workouts().filter { it.definition().isHyrox }
        assertTrue(ours.size >= 6)
        val ordinary = draft.programme().workouts().filter { !it.definition().isHyrox }
        assertEquals(
            plain
                .workouts()
                .filter { row -> ours.none { it.id() == row.id() } }
                .map { row -> row.definition().slots().map { it.exercise() } },
            ordinary.map { row -> row.definition().slots().map { it.exercise() } },
        )
        // Only the days close to the race are lighter; all others stay exactly as they were.
        for (row in ordinary) if (race.date.toEpochDay() - row.date().toEpochDay() > 7)
            assertEquals(plain.workouts().first { it.id() == row.id() }, row)
        else assertTrue(row.definition().slots().all { it.target()!!.sets() <= 2 })
        settle(model) { activate(draft, "accept", {}) }

        // The widgets read the accepted plan; without the race there is nothing HYROX to show.
        fun widgets(vararg races: SeasonRace) =
            WidgetSnapshot.build(
                CoachUiState(
                    loading = false,
                    races = races.toList(),
                    gymProgramme =
                        app.programmes.currentReference()!!.let {
                            app.programmes.programme(it.id(), it.revision())
                        },
                ),
                today().toEpochDay(),
                "UTC",
            )
        val shown = widgets(race)
        val day = shown.days.first()
        val next = shown.scene(day, WidgetPage.HYROX) as WidgetScene.Day
        assertEquals(ours.minBy { it.date().toEpochDay() }.id(), next.items.single().id)
        assertTrue(next.items.single().context in HyroxPhase.entries.map { it.label })
        val week = shown.scene(day, WidgetPage.HYROX_WEEK) as WidgetScene.Week
        assertEquals("HYROX this week" to 0.0, week.name to week.value)
        assertEquals(shown, WidgetSnapshot.decode(shown.encode()))
        assertTrue(widgets().days.none { row -> row.pages.keys.any { it.hyrox } })

        val mixed =
            ours.first {
                it.definition().structure()!!.blocks.single().purpose ==
                    WorkoutBlock.Purpose.RUN_AND_STATIONS
            }
        seconds = 86400L * (mixed.date().toEpochDay() - today().toEpochDay())
        app.act { app.model.refresh() }
        app.act { app.model.startPlanned(mixed.id()) {} }
        val block = app.execution.prescription()!!.structure()!!.blocks.single()
        app.open(block)
        repeat(block.rounds!!) {
            seconds += 400
            app.round()
        }
        app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED) }
        app.act { app.model.finish() }
        assertFalse(app.state.finishEarlyRequired)

        val stored = app.gym.recentActual(5).single()
        assertEquals(WorkoutBlock.Purpose.RUN_AND_STATIONS, stored.blocks().single().block.purpose)
        val runs = stored.exercises().single { RunSegment.matches(it.exercise().id()) }
        assertEquals(block.rounds!!, runs.sets().size)
        assertTrue(runs.sets().all { it.distanceMetres() == 400.0 })
        // Read back by blocks: every set is inside its block and none is shown twice.
        val inside = RecordedOrder.inBlock(stored, stored.blocks().single().setIds)
        assertEquals(stored.exercises().sumOf { it.sets().size }, inside.sumOf { it.sets.size })
        assertEquals(emptyList(), RecordedOrder.outside(stored))
        // Running inside a workout is never strength work.
        assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(runs.exercise().id()))
        assertTrue(HyroxAssessment.efforts(listOf(stored)).isNotEmpty())

        // The plan is updated from this result only when asked, and the finished day stays.
        val accepted = app.programmes.currentReference()
        settle(model) { prepareFuture({}) }
        assertEquals(accepted, app.programmes.currentReference())
        settle(model) { addHyrox() }
        val update = model.state.value.draft!!
        assertEquals(mixed, update.programme().workouts().first { it.id() == mixed.id() })
        settle(model) { activate(update, "update", {}) }
        assertEquals(2, app.programmes.currentReference()!!.revision())

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(listOf(stored), restored.gym.recentActual(5))
        assertEquals(race, SqliteSeason(restored.db).season().races.single())
        assertEquals(update.programme(), restored.programmes.programme(update.programme().id(), 2))
    }

    /**
     * 0.35: the athlete's own part simulation, reviewed before it starts and never replacing other
     * work, then the race's result, entered, corrected and restored.
     */
    @Test
    fun aSimulationIsReviewedAndARaceResultIsKept() {
        val app = App()
        val season = SqliteSeason(app.db)
        val race =
            SeasonRace(
                "race",
                RaceGoal(RaceDistance.HYROX, "City", today().plusWeeks(5), GoalMode.FINISH, null),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.MEN),
            )
        season.saveRace(race, today())
        val definition =
            HyroxSimulations.build(
                    HyroxSimulations.Type.PART,
                    HyroxSimulations.Setup(listOf(HyroxStation.SKI, HyroxStation.ROW), 400, .5),
                    60,
                    HyroxSimulations.Situation(today(), race),
                    GymNowWorkouts.capabilities(setOf("full gym")),
                    emptySet(),
                    "practice",
                    now(),
                )
                .definition
        // The first press comes before anything has read saved workouts, as from the race page.
        assertTrue(app.state.loading)
        fun review(): String? {
            var answer: String? = "Nothing happened"
            app.act { app.model.suggestions.review(definition, { answer = it }) { answer = null } }
            return answer
        }
        assertNull(review())
        assertEquals(definition.slots().size, app.state.builder.slots.size)
        assertEquals(emptyList(), app.gym.recentActual(5), "Reviewing records nothing")
        // Unsaved work in the builder is never replaced.
        val waiting = app.state.builder
        assertNotNull(review())
        assertEquals(waiting, app.state.builder)
        app.act { app.model.builder.startBuilder {} }
        val block = app.execution.prescription()!!.structure()!!.blocks.single { it.purpose.hyrox }
        app.open(block)
        assertNotNull(review(), "A live workout is never replaced")
        repeat(4) {
            app.act {
                app.model.blocks.startPart(BlockParts.next(block, app.execution.openBlock()!!)!!)
            }
            seconds += 150
            app.act { app.model.blocks.confirmPart(app.model.blocks.readyPart()!!) }
        }
        app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED) }
        app.act { app.model.finish() }
        val stored = app.gym.recentActual(5).single()
        val simulation = HyroxSimulations.completed(stored, race.hyrox!!)!!
        assertEquals(HyroxSimulations.Outcome.PART, simulation.outcome)

        seconds = 86400L * 36
        val first =
            race.copy(
                state = RaceState.COMPLETED,
                effort = RaceEffort.HARD,
                hyrox =
                    race.hyrox!!.copy(
                        result = HyroxResults.Entry("1:30:00", List(8) { "5:10" }).result()
                    ),
            )
        season.saveRace(first, today())
        assertEquals(first, SqliteSeason(app.db).season().races.single())
        val typed = HyroxResults.Entry.of(first.hyrox!!.result)
        val corrected =
            first.copy(hyrox = first.hyrox!!.copy(result = typed.copy(finish = "1:31:05").result()))
        season.saveRace(corrected, today())
        val kept = season.season().races.single()
        assertEquals(5465L, kept.hyrox!!.result!!.finishSeconds)
        assertEquals(8, kept.hyrox!!.result!!.runSeconds.size)
        assertEquals(race.hyrox!!.standardId, kept.hyrox!!.standardId)
        val seen = HyroxResults.analyse(kept, listOf(kept), listOf(stored))!!
        assertEquals(stored.id(), seen.simulation!!.workoutId)
        assertNull(seen.stations)

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(kept, SqliteSeason(restored.db).season().races.single())
        assertEquals(listOf(stored), restored.gym.recentActual(5))
    }

    /**
     * FUNC-04: a practice opened from the race page, interrupted by a restart, and ended after one
     * station. What was done is kept, and it counts as part of a practice, never as a whole one.
     */
    @Test
    fun aPracticeSurvivesARestartAndIsKeptWhenOnlyPartlyDone() {
        val app = App()
        val race =
            SeasonRace(
                "race",
                RaceGoal(RaceDistance.HYROX, "City", today().plusWeeks(5), GoalMode.FINISH, null),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
            )
        SqliteSeason(app.db).saveRace(race, today())
        val definition =
            HyroxSimulations.build(
                    HyroxSimulations.Type.PART,
                    HyroxSimulations.Setup(listOf(HyroxStation.SKI, HyroxStation.ROW), 400, .5),
                    60,
                    HyroxSimulations.Situation(today(), race),
                    GymNowWorkouts.capabilities(setOf("full gym")),
                    emptySet(),
                    "practice",
                    now(),
                )
                .definition
        var refused: String? = null
        app.act { app.model.suggestions.review(definition, { refused = it }) {} }
        assertNull(refused)
        app.act { app.model.builder.startBuilder {} }
        val block = app.execution.prescription()!!.structure()!!.blocks.single { it.purpose.hyrox }
        app.open(block)
        repeat(2) {
            app.act {
                app.model.blocks.startPart(BlockParts.next(block, app.execution.openBlock()!!)!!)
            }
            seconds += 150
            app.act { app.model.blocks.confirmPart(app.model.blocks.readyPart()!!) }
        }

        process = "after-restart"
        seconds += 600
        val again = App(app.db)
        again.act { again.model.refresh() }
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        again.act { again.model.resume() }
        assertEquals(2, again.execution.openBlock()!!.segments.size)
        again.act { again.model.blocks.endBlock(BlockOutcome.PARTIAL) }
        again.act { again.model.finish(true) }
        val stored = again.gym.recentActual(5).single()
        assertEquals(
            BlockOutcome.PARTIAL,
            stored.blocks().single { it.block.purpose.hyrox }.outcome,
        )
        assertEquals(2, stored.exercises().sumOf { it.sets().size })
        assertEquals(emptyList(), again.gym.unfinished())
        // Practising again is possible at once.
        assertEquals(
            HyroxSimulations.Outcome.UNFINISHED,
            HyroxSimulations.completed(stored, race.hyrox!!)!!.outcome,
        )
        again.act { again.model.suggestions.review(definition, { refused = it }) {} }
        assertNull(refused)
    }

    /**
     * 0.35: runs and stations of the athlete's own workout, one at a time: built, saved, started,
     * interrupted by a restart, corrected, finished, corrected again afterwards and restored.
     */
    /** NAV-08: Home and Strength read this; one unfinished workout, before and after a restart. */
    @Test
    fun oneUnfinishedWorkoutIsOfferedAfterARestartUntilItIsFinished() {
        val app = App()
        fun waiting() = SqliteUnfinishedWork(app.db) { false }.read()
        assertEquals(emptyList(), waiting())
        app.act { app.model.startFree {} }
        val shown = waiting().single()
        assertEquals("Unfinished workout", shown.heading())

        process = "after-restart"
        seconds += 600
        val again = App(app.db)
        again.act { again.model.refresh() }
        assertEquals(shown.startedAt, waiting().single().startedAt)
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        assertEquals(1, waiting().size, "Returning to it must not start another")
        again.act { again.model.discardUnfinished(again.gym.unfinished().single().id()!!) }
        assertEquals(emptyList(), waiting())
    }

    /** 0.40, C1-31: a workout being built is still there after the app was closed. */
    @Test
    fun aHalfBuiltWorkoutComesBackUntilItIsStartedOrClearedAway() {
        val first = App()
        first.act { first.model.refresh() }
        first.act { first.model.builder.openBuilder() }
        assertFalse(first.state.builder.resumed)
        first.act { first.model.builder.builderTitle("Legs") }
        first.act {
            assertTrue(
                first.model.builder.builderPutSlot(
                    null,
                    ExerciseCatalog.definition("push-up")!!.exercise(),
                    GymSlotInput(sets = "3", minimumReps = "6", maximumReps = "8"),
                )
            )
        }
        val again = App(first.db, first.typed)
        again.act { again.model.refresh() }
        assertTrue(again.state.builder.unfinished)
        again.act { again.model.builder.openBuilder() }
        assertTrue(again.state.builder.resumed)
        assertEquals("Legs", again.state.builder.title)
        assertEquals("push-up", again.state.builder.slots.single().exercise().id())
        assertEquals(0, first.gym.recentActual(10).size, "a draft is not training")
        again.act { again.model.builder.startBuilder {} }
        val started = App(first.db, first.typed)
        started.act { started.model.refresh() }
        assertFalse(started.state.builder.unfinished)
        started.act { started.model.builder.builderTitle("Next") }
        started.act { started.model.builder.newBuilder() }
        val cleared = App(first.db, first.typed)
        assertFalse(cleared.state.builder.unfinished)
        assertEquals("", cleared.state.builder.title)
    }

    /** 0.41 C: help, a timed trial, the timers and automatic rest, from the builder to a backup. */
    @Test
    fun helpAndTimedEffortsAreRecordedWithTheTimers() {
        val app = App()
        app.act { app.model.refresh() }
        app.act { app.model.builder.newBuilder() }
        app.act { app.model.builder.builderTitle("Pull and push") }
        fun put(id: String, input: GymSlotInput) =
            app.act {
                assertTrue(
                    app.model.builder.builderPutSlot(
                        null,
                        ExerciseCatalog.definition(id)!!.exercise(),
                        input,
                    )
                )
            }
        put(
            "pull-up",
            GymSlotInput(sets = "2", minimumReps = "6", maximumReps = "8", restSeconds = "75"),
        )
        put("push-up", GymSlotInput(sets = "1", mostIn = "0:40"))
        app.act { app.model.builder.startBuilder {} }
        val (pull, push) = app.execution.slots()
        assertEquals(40, push.target()!!.mostInSeconds())

        app.act { app.model.select(pull.id()) }
        app.act {
            app.model.restPreferences(
                app.state.restPreferences.copy(startsItself = true, readySeconds = 10)
            )
        }
        app.act {
            app.model.updateForm {
                it.copy(
                    repetitions = "8",
                    measures = MeasureDraft(help = Assistance.Kind.BAND, helpDetail = "Green"),
                )
            }
        }
        app.act { app.model.saveSet() }
        assertEquals(75, app.state.restTimer!!.secondsRemaining(), "rest began by itself")
        assertEquals("Green", app.state.form.measures.helpDetail, "the same band is still on")

        app.act { app.model.select(push.id()) }
        app.act { app.model.restAction("time") }
        assertEquals(GymRestTimer.Purpose.READY, app.state.restTimer!!.purpose())
        seconds += 12
        app.act { runBlocking { app.model.observeWorkoutTime() } }
        assertEquals(GymRestTimer.Purpose.EXERCISE, app.state.restTimer!!.purpose())
        assertEquals(38, app.state.restTimer!!.secondsRemaining())
        seconds += 60
        app.act { runBlocking { app.model.observeWorkoutTime() } }
        assertEquals(GymRestTimer.Phase.COMPLETE, app.state.restTimer!!.phase())
        assertEquals(1, app.execution.actualSets().size, "a timer never records anything")
        app.model.useTimedSeconds()
        assertEquals("40", app.state.form.measures.time)
        app.act { app.model.updateForm { it.copy(repetitions = "31") } }
        app.act { app.model.saveSet() }
        app.act { app.model.finish(early = true) }

        val stored = app.gym.recentActual(5).single()
        val (pulled, pushed) = stored.exercises().map { it.sets().single() }
        assertEquals(
            Assistance(Assistance.Kind.BAND, band = "Green"),
            pulled.measures()!!.assistance,
        )
        assertEquals(31 to 40L, pushed.reps() to pushed.measures()!!.seconds)
        val kinds =
            StrengthRecords.progression(listOf(stored), now()).map { it.key()!!.kind() }.toSet()
        assertTrue(StrengthRecords.Kind.REPETITIONS_IN_TIME in kinds)

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(app.gym.recentActual(5), restored.gym.recentActual(5))
        restored.act { restored.model.refresh() }
        assertTrue(restored.state.restPreferences.startsItself())
    }

    /** 0.41 K: signals planned for a locked phone, and time to set up; neither does the work. */
    @Test
    fun blocksPlanTheirSignalsAndSetUpTimeWaits() {
        val app = App()
        app.act { app.model.refresh() }
        app.act { app.model.builder.newBuilder() }
        repeat(2) {
            app.act {
                app.model.builder.builderAddBlock(
                    WorkoutBlock.Kind.INTERVALS,
                    WorkoutBlock.Purpose.CONDITIONING,
                )
            }
        }
        app.act { app.model.builder.builderTitle("Two blocks") }
        val (first, second) = app.state.builder.structure!!.blocks
        for (block in listOf(first, second)) {
            app.act {
                app.model.builder.builderChangeBlock(
                    block.copy(
                        rounds = 3,
                        workSeconds = 40,
                        restSeconds = 20,
                        transitionSeconds = if (block == first) 60 else 0,
                    )
                )
            }
            for (id in listOf("burpee", "plank")) app.act {
                assertTrue(
                    app.model.builder.builderPutSlot(
                        null,
                        ExerciseCatalog.definition(id)!!.exercise(),
                        if (id == "plank") GymSlotInput(sets = "1", seconds = "40")
                        else GymSlotInput(sets = "1", minimumReps = "5", maximumReps = "10"),
                        block.id,
                    ),
                    app.state.error,
                )
            }
        }
        app.act { app.model.builder.startBuilder {} }
        app.act { app.model.blocks.startBlock(first.id) }
        assertEquals(emptyList(), app.planned, "notifications are off")
        app.act {
            app.model.restPreferences(
                app.state.restPreferences.copy(notifications = true, startsItself = true)
            )
        }
        assertEquals(listOf(40L, 60, 100, 120, 160), app.planned.map { it.inMillis / 1000 })
        assertEquals("Plank", app.planned[1].title)
        assertEquals(listOf(true), app.planned.filter { it.end }.map { it == app.planned.last() })

        seconds += 50
        app.act { app.model.pause() }
        assertEquals(emptyList(), app.planned, "a paused workout announces nothing")
        seconds += 500
        app.act { app.model.resume() }
        assertEquals(10_000, app.planned.first().inMillis)

        seconds += 130
        app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED) }
        assertEquals(emptyList(), app.planned)
        assertEquals(GymRestTimer.Purpose.SETUP, app.state.restTimer!!.purpose())
        assertEquals(60, app.state.restTimer!!.secondsRemaining())
        seconds += 90
        app.act { runBlocking { app.model.observeWorkoutTime() } }
        assertEquals(GymRestTimer.Phase.COMPLETE, app.state.restTimer!!.phase())
        assertNull(app.execution.openBlock(), "the next block waits for the athlete")
        app.act { app.model.restAction("setup") }
        app.act { app.model.blocks.startBlock(second.id) }
        assertEquals(GymRestTimer.Phase.SKIPPED, app.state.restTimer!!.phase())
        assertEquals(5, app.planned.size)
        assertTrue(app.execution.actualSets().isEmpty(), "no timer records anything")
        app.act { app.model.saveCues(BlockCues(sound = true, countdown = true, colour = false)) }
        app.act { app.model.refresh() }
        assertEquals(BlockCues(sound = true, countdown = true, colour = false), app.state.cues)
    }

    @Test
    fun runsAndStationsAreRecordedOneAtATime() {
        val app = App()
        app.act { app.model.refresh() }
        app.act { app.model.builder.newBuilder() }
        app.act {
            app.model.builder.builderAddBlock(
                WorkoutBlock.Kind.FOR_TIME,
                WorkoutBlock.Purpose.CONDITIONING,
            )
        }
        app.act { app.model.builder.builderTitle("Run and carry") }
        val made = app.state.builder.structure!!.blocks.single()
        app.act { app.model.builder.builderChangeBlock(made.copy(rounds = 2, seconds = null)) }
        fun put(exercise: StrengthExercise, input: GymSlotInput) =
            app.act {
                assertTrue(
                    app.model.builder.builderPutSlot(null, exercise, input, made.id),
                    app.state.error,
                )
            }
        put(RunSegment.exercise, GymSlotInput(sets = "1", metres = "400"))
        put(
            ExerciseCatalog.definition("farmers-carry")!!.exercise(),
            GymSlotInput(sets = "1", metres = "50", referenceKilograms = "16"),
        )
        put(RunSegment.timed, GymSlotInput(sets = "1", seconds = "60"))
        app.act { app.model.builder.saveBuilderFavourite() }
        app.act { app.model.startFavourite(app.gym.favourites(10, 0).single()) {} }
        val block = app.execution.prescription()!!.structure()!!.blocks.single()
        assertTrue(BlockParts.applies(block, app.execution.slots()))
        app.open(block)
        val steps = BlockParts.steps(block)
        fun next(on: App) = BlockParts.next(block, on.execution.openBlock()!!)!!

        assertNull(app.model.blocks.readyPart(), "Nothing is in progress yet")
        app.act { app.model.blocks.startPart(next(app)) }
        seconds += 120
        app.act { app.model.blocks.confirmPart(app.model.blocks.readyPart()!!) }
        val ran = app.execution.actualSets().single().actual()
        assertEquals(400.0 to 120L, ran.distanceMetres() to ran.measures()!!.seconds)
        seconds += 15
        app.act { app.model.blocks.startPart(next(app)) }
        seconds += 45
        app.act { app.model.blocks.observeNow() }
        app.model.blocks.openPart()
        val typed = app.state.part!!
        seconds += 9
        app.model.blocks.changePart(
            typed.copy(
                outcome = BlockPart.Outcome.PARTIAL,
                row = typed.row.copy(form = typed.row.form.copy(metres = "30")),
            )
        )
        app.act { app.model.blocks.savePart() }
        assertNull(app.state.part)
        app.act { app.model.blocks.restBetweenParts() }
        seconds += 60
        app.act { app.model.blocks.startPart(next(app)) }
        seconds += 20

        // The phone restarts: another process, an unknown amount of time, nothing completed by it.
        process = "after-restart"
        seconds = 5000
        val again = App(app.db)
        again.act { again.model.refresh() }
        again.act { again.model.recover(again.gym.unfinished().single().id()!!) {} }
        // Nothing counts until the athlete says they are back.
        seconds += 30
        again.act { again.model.resume() }
        val kept = again.execution.openBlock()!!.segments
        assertEquals(4, kept.size)
        assertNull(kept.last().endMillis)
        seconds += 40
        again.act { again.model.blocks.confirmPart(again.model.blocks.readyPart()!!) }
        val timed = again.execution.actualSets().last().actual()
        assertTrue(timed.durationSeconds()!! in 40..60, "Time away is not training time: $timed")
        again.act { again.model.blocks.correctPart(block.id, steps[1]) }
        val row = again.state.part!!
        assertEquals("30", row.row.form.metres)
        again.model.blocks.changePart(
            row.copy(
                outcome = BlockPart.Outcome.COMPLETED,
                row = row.row.copy(form = row.row.form.copy(metres = "50")),
            )
        )
        again.act { again.model.blocks.savePart() }
        assertEquals(1, again.execution.openBlock()!!.rounds)
        repeat(3) {
            again.act { again.model.blocks.startPart(next(again)) }
            seconds += 100
            again.act { again.model.blocks.confirmPart(again.model.blocks.readyPart()!!) }
        }
        again.act { again.model.blocks.endBlock(BlockOutcome.COMPLETED) }
        again.act { again.model.finish() }
        assertFalse(again.state.finishEarlyRequired)

        val stored = again.gym.recentActual(5).single()
        val record = stored.blocks().single()
        assertEquals(BlockOutcome.COMPLETED to 2, record.outcome to record.rounds)
        val time = BlockParts.time(record, stored)
        assertEquals(
            time.total!!,
            time.running!! + time.stations!! + time.transitions!! + time.rest!! + time.unknown!!,
            .01,
        )
        assertEquals(145.0, time.stations!!, 1.0)
        assertEquals(60.0, time.rest!!, 1.0)
        assertEquals(.8, BlockParts.extraKilometres(listOf(stored), emptyList()), 1e-9)
        val exported = SqliteHealthExports(again.db, ::now).workouts().single()
        assertTrue(exported.mixed)

        // Corrected in history: a removed result leaves its part, and nothing else moves.
        val form =
            HistoricalStrengthForm(
                stored,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        val index = form.groups.indexOfFirst { it.exercise() == RunSegment.timed }
        form.removeExercise(index)
        again.coaching.saveStrength(form.finish(stored.id(), now(), LocalZone.SYSTEM))
        val corrected = again.gym.recentActual(5).single()
        assertEquals(6, corrected.blocks().single().segments.count { it.slotId != null })
        assertEquals(4, corrected.blocks().single().segments.count { it.setId != null })

        var bytes = ByteArray(0)
        again.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(listOf(corrected), restored.gym.recentActual(5))
    }

    /** 0.35: like-for-like station bests from storage, through a correction and a changed race. */
    @Test
    fun stationBestsFollowTheRaceAndItsCorrections() {
        val app = App()
        val season = SqliteSeason(app.db)
        val race =
            SeasonRace(
                "race",
                RaceGoal(RaceDistance.HYROX, "City", today().plusWeeks(12), GoalMode.FINISH, null),
                RacePriority.A,
                hyrox = HyroxRace.starting(HyroxDivision.WOMEN),
            )
        season.saveRace(race, today())
        fun form(from: StrengthSession?) =
            HistoricalStrengthForm(
                from,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        fun ski(id: String, metres: String, time: String) {
            seconds += 86400
            val form = form(null)
            form.openExercise(HyroxStation.SKI.exerciseId)
            // The form opens with time first; the distance is the second measurement.
            form.enterMeasure(time)
            form.enterMeasures(MeasureDraft(distance = metres))
            assertTrue(form.commitSet(false), form.setError)
            assertTrue(form.saveExercise(false))
            form.minutes = "20"
            app.coaching.saveStrength(form.finish(id, now(), LocalZone.SYSTEM))
        }
        ski("first", "1000", "5:20")
        ski("short", "500", "2:10")
        ski("better", "1000", "5:05")
        seconds += 86400
        fun best(): HyroxBenchmarks.Benchmark =
            HyroxBenchmarks.of(
                    HyroxStation.SKI,
                    season.season().races.single().hyrox!!,
                    app.gym.recentActual(20),
                    now(),
                )
                .single { it.raceStandard }
        // A quicker 500 m is another distance, so it is never the 1,000 m best.
        assertEquals("better", best().best.workoutId())
        assertTrue(best().improved)

        // The better time was a typing mistake. The earlier best returns.
        val wrong = app.gym.recentActual(20).single { it.id() == "better" }
        val fix = form(wrong)
        fix.removeExercise(0)
        fix.openExercise(HyroxStation.SKI.exerciseId)
        fix.enterMeasure("6:05")
        fix.enterMeasures(MeasureDraft(distance = "1000"))
        assertTrue(fix.commitSet(false), fix.setError)
        assertTrue(fix.saveExercise(false))
        app.coaching.saveStrength(fix.finish("better", now(), LocalZone.SYSTEM))
        assertEquals("first", best().best.workoutId())

        // A new category, date and target replace the goal once, and change no recorded work.
        val before = app.gym.recentActual(20)
        val changed =
            race.copy(
                goal =
                    RaceGoal(
                        RaceDistance.HYROX,
                        "City",
                        today().plusWeeks(14),
                        GoalMode.TARGET_TIME,
                        Duration.ofMinutes(85),
                    ),
                hyrox = race.hyrox!!.copy(division = HyroxDivision.WOMEN_PRO),
            )
        season.saveRace(changed, today())
        assertEquals(changed, SqliteSeason(app.db).season().races.single())
        assertEquals(before, app.gym.recentActual(20))
        // The SkiErg is the same distance in both categories, so its best still counts.
        assertEquals("first", best().best.workoutId())
    }

    /** 0.35: a race or class entered afterwards, with only what is remembered. */
    @Test
    fun aMixedWorkoutIsEnteredAfterwards() {
        val app = App()
        val form =
            HistoricalStrengthForm(
                null,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        form.openExercise(RunSegment.ID)
        form.enterMeasure("1000")
        form.enterMeasures(MeasureDraft(time = "5:30", source = DistanceSource.TREADMILL))
        assertTrue(form.commitSet(false), form.setError)
        form.enterMeasure("1000")
        assertTrue(form.commitSet(false), form.setError)
        assertTrue(form.saveExercise(false))
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry(
                    "Class",
                    WorkoutBlock.Kind.FOR_TIME,
                    planned = "2",
                    rounds = "2",
                    elapsed = "20:00",
                    transitions = "1:30",
                    exercises = setOf(0),
                ),
            )
        )
        form.minutes = "30"
        app.coaching.saveStrength(form.finish("past", now(), LocalZone.SYSTEM))
        val stored = app.gym.recentActual(5).single()
        val sets = stored.exercises().single().sets()
        assertEquals(DistanceSource.TREADMILL, sets[0].measures()!!.distanceSource)
        val time = BlockParts.time(stored.blocks().single(), stored)
        // One run has no time, so the running time is unknown rather than too short.
        assertNull(time.running)
        assertEquals(90.0, time.transitions)
        assertEquals(2.0, BlockParts.extraKilometres(listOf(stored), emptyList()), 1e-9)
    }

    /**
     * 0.42 K: the owner's board of 29 December 2026 (R6) on a watch, with details added at home.
     * The board is real; EVERY RESULT HERE IS INVENTED. Import, draft, restart, plan, records,
     * repeated and changed synchronisation, deletion at the source, and a backup, all in the app's
     * storage.
     */
    @Test
    fun aWatchWorkoutBecomesTheWorkoutThatWasReallyDone() {
        val file = java.nio.file.Files.createTempFile("watch", ".db").toFile()
        file.delete()
        val typed = mutableMapOf<String, Any?>()
        var app = App(JdbcDatabase("jdbc:sqlite:$file"), typed)
        app.act { app.model.refresh() }
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val planner = planner(app)
        val programme = plan(planner, 4, days, null).draft!!
        settle(planner) { activate(programme, "accept", {}) }

        // The watch: 30 minutes on this Monday morning. One reading a minute, no exercise names.
        fun record(from: Long = -3600, seconds: Long = 1800, beats: Int = 128): SourceWorkout {
            val begin =
                org.racedaydreams.domain.time.Instants.ofEpochSecond(start.epochSecond + from)
            return SourceWorkout(
                ImportedWorkout(
                    ImportedWorkouts.id("hc", "record"),
                    "hc",
                    "record",
                    "com.example.watch",
                    "Watch",
                    ImportedKind.STRENGTH,
                    "STRENGTH_TRAINING",
                    null,
                    begin,
                    org.racedaydreams.domain.time.Instants.ofEpochSecond(
                        begin.getEpochSecond() + seconds
                    ),
                    0,
                    measures =
                        WorkoutMeasures.of(
                            seconds,
                            activeCalories = 240.0,
                            heart = (0..29).map { HeartSample(it * 60, beats + it % 7) },
                        ),
                )
            )
        }
        fun sync(vararg found: SourceWorkout, gone: Set<String> = emptySet()) =
            SqliteImportedWorkouts(app.db)
                .commit(
                    WorkoutChange(found.toList(), gone),
                    WorkoutImportState(
                        org.racedaydreams.domain.health.HealthImportOutcome.IMPORTED,
                        now(),
                        now(),
                        "marker",
                    ),
                )
        fun sessions() = app.coaching.strength()
        fun links() = SqliteCoachingContext(app.db, ::now, ::id).strengthLinks()
        sync(record())
        val bare = sessions().single()
        assertEquals(30 * 60, bare.duration().seconds)
        assertTrue(bare.exercises().isEmpty() && bare.rpe() == null, "Nothing is invented")

        // Linked to the planned Monday, which marks none of its exercises as done.
        val current =
            app.programmes.currentReference()!!.let {
                app.programmes.programme(it.id(), it.revision())!!
            }
        val planned = current.workouts().first { it.date() == today() }
        val offered =
            ImportedPlanMatch.suggestions(
                SqliteImportedWorkouts(app.db).all().single(),
                current,
                emptySet(),
            )
        assertEquals(planned.id(), offered.first().workout.id())
        fun strength() =
            StrengthCoordinator(
                app.programmes,
                SqliteStrengthChoices(app.db),
                SqliteExerciseExclusions(app.db),
                CoachOperationRunner(scope, { CoachUiState() }, Dispatchers.Unconfined),
                app.coaching,
                SqliteCoachingContext(app.db, ::now, ::id),
                ::now,
                ::today,
                ::id,
            )
        strength().linkImported(bare.id()!!, planned.id())
        assertEquals(today(), links()[bare.id()])
        assertEquals(bare, sessions().single())

        // Half the board is typed, then the phone closes the app.
        val catalogue = ExerciseCatalog.exercises()
        fun form(from: StrengthSession) =
            HistoricalStrengthForm(from, today(), catalogue, MassUnit.KG, false, ::id)
        fun retained() =
            object : GymNowRetainedState {
                override fun get(key: String): Any? = typed[key]

                override fun set(key: String, value: Any?) {
                    typed[key] = value
                }

                override fun remove(key: String) {
                    typed.remove(key)
                }

                override fun strings(key: String): List<String>? = null
            }
        fun HistoricalStrengthForm.sets(id: String, vararg sets: Pair<String, String>) {
            openExercise(id)
            for ((load, amount) in sets) {
                if (load.isNotEmpty()) enterLoad(load)
                enterMeasure(amount)
                assertTrue(commitSet(false), "$id: $setError")
            }
            assertTrue(saveExercise(false), "$id: $setError")
        }
        fun name(id: String) = catalogue.first { it.id() == id }
        val first = form(bare)
        first.sets("bench-press", "50" to "10", "55" to "8", "60" to "6", "55" to "8", "50" to "10")
        first.sets("medicine-ball-slam", "6" to "6")
        HistoricalLogDraft(retained(), bare.id()).write(first.snapshot())
        assertEquals(bare, sessions().single(), "A draft is not a result")
        process = "after-restart"
        app.db.close()
        app = App(JdbcDatabase("jdbc:sqlite:$file"), typed)
        sync(record(beats = 131)) // the watch corrects its readings while the form is open
        val form = form(sessions().single())
        form.restore(HistoricalLogDraft(retained(), bare.id()).read(catalogue)!!)
        assertEquals(2, form.groups.size)

        // Block 1 as really done: one round less than the ladder on the ball, no squats at all.
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry("Block 1", length = "14:00", exercises = setOf(0, 1)),
            )
        )
        form.sets("dumbbell-row", "22.5" to "10", "22.5" to "10")
        assertNull(
            form.remember(null, name("split-squat"), "3", "", "", "Barbell, weight forgotten")
        )
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry("Block 2", length = "7:00", exercises = setOf(2, 3)),
            )
        )
        form.sets("romanian-deadlift", "70" to "8", "70" to "8", "75" to "8")
        form.sets("dumbbell-shoulder-press", "16" to "8", "16" to "7")
        form.sets("plank", "" to "20", "" to "20")
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry(
                    "Finisher",
                    WorkoutBlock.Kind.ROUNDS,
                    rounds = "2",
                    exercises =
                        form.blockExercises.indices
                            .filter { form.blockExercises[it].id() == "plank" }
                            .toSet(),
                ),
            )
        )
        val done = form.finish(form.editing?.id() ?: id(), now(), LocalZone.SYSTEM)
        assertEquals(bare.id(), done.id())
        repeat(2) { strength().saveStrength(done) } // pressed twice
        val saved = sessions().single()
        assertEquals(
            listOf(
                "bench-press",
                "medicine-ball-slam",
                "dumbbell-row",
                "romanian-deadlift",
                "dumbbell-shoulder-press",
                "plank",
            ),
            saved.exercises().map { it.exercise().id() },
        )
        assertEquals(listOf("split-squat"), saved.remembered().map { it.exercise.id() })
        assertEquals(3, saved.blocks().size)
        assertEquals(today(), links()[bare.id()])

        // Records, weekly sets and the coach's evidence are those of any other workout.
        fun bests() =
            StrengthRecords.best(StrengthRecords.progression(sessions(), now())).associate {
                (it.exercise()!!.id() to it.key()) to it.value()
            }
        fun week() = StrengthVolume.weekly(sessions(), today(), 1, now()).single()
        val heaviest = bests().filterKeys { it.first == "bench-press" }
        assertTrue(60.0 in heaviest.values, heaviest.toString())
        assertTrue(bests().keys.none { it.first == "split-squat" }, "Remembered is no record")
        assertEquals(15, week().workingSets())
        val before = bests() to week().toString()

        // The app that recorded it changes its times and readings, then deletes it.
        sync(record(seconds = 1920, beats = 190))
        assertEquals(1920, sessions().single().duration().seconds)
        assertEquals(saved.exercises(), sessions().single().exercises())
        assertEquals(before, bests() to week().toString(), "Heart rate changes no coaching")
        sync(gone = setOf("record"))
        assertEquals(saved.exercises(), sessions().single().exercises())
        assertEquals(today(), links()[bare.id()])
        sync(record())
        assertEquals(1, sessions().size)
        assertTrue(SqliteHealthExports(app.db) { now() }.workouts().isEmpty(), "Never sent back")

        // On a new phone: everything typed, no readings, and the next import adds no second one.
        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val last = sessions().single()
        app.db.close()
        file.delete()
        app = App()
        app.lifecycle.restoreApplication(bytes)
        assertEquals(last, sessions().single())
        assertEquals(today(), links()[bare.id()])
        assertTrue(SqliteImportedWorkouts(app.db).all().single().measures.empty)
        sync(record())
        assertEquals(before, bests() to week().toString())
        assertFalse(SqliteImportedWorkouts(app.db).all().single().measures.empty)
    }

    /** 0.42 K1, scenarios 7 to 9: extra weight, a band and an EMOM added to a watch workout. */
    @Test
    fun aWatchWorkoutTakesWeightedBandAndEveryMinuteWork() {
        val app = App()
        val begin = org.racedaydreams.domain.time.Instants.ofEpochSecond(start.epochSecond - 3600)
        val end = org.racedaydreams.domain.time.Instants.ofEpochSecond(start.epochSecond - 1200)
        val imports = SqliteImportedWorkouts(app.db)
        val import =
            ImportedWorkout(
                ImportedWorkouts.id("hk", "record"),
                "hk",
                "record",
                "com.example.watch",
                null,
                ImportedKind.CIRCUIT,
                "crossTraining",
                null,
                begin,
                end,
                0,
                // Energy without heart rate.
                measures = WorkoutMeasures.of(2400, activeCalories = 310.0),
            )
        val state =
            WorkoutImportState(
                org.racedaydreams.domain.health.HealthImportOutcome.IMPORTED,
                now(),
                now(),
                null,
            )
        imports.commit(WorkoutChange(listOf(SourceWorkout(import)), emptySet()), state)
        val form =
            HistoricalStrengthForm(
                app.coaching.strength().single(),
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        form.openExercise("weighted-pull-up")
        form.enterLoad("10")
        form.enterMeasure("5")
        assertTrue(form.commitSet(false) && form.saveExercise(false), form.setError)
        form.openExercise("pull-up")
        form.enterMeasure("8")
        form.enterMeasures(MeasureDraft(help = Assistance.Kind.BAND, helpDetail = "Green"))
        assertTrue(form.commitSet(false) && form.saveExercise(false), form.setError)
        form.openExercise("kettlebell-swing")
        form.enterLoad("16")
        form.enterMeasure("12")
        assertTrue(form.commitSet(false) && form.saveExercise(false), form.setError)
        assertNull(
            form.saveBlock(
                null,
                PastBlockEntry(
                    "Every minute",
                    WorkoutBlock.Kind.EMOM,
                    planned = "10",
                    work = "1:00",
                    outcome = BlockOutcome.PARTIAL,
                    rounds = "7",
                    exercises = setOf(2),
                ),
            )
        )
        app.coaching.saveStrength(form.finish(import.id, now(), LocalZone.SYSTEM))

        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        for (from in listOf(app, restored)) {
            val session = from.coaching.strength().single()
            val (weighted, banded, _) = session.exercises().map { it.sets().single() }
            assertEquals(10.0, weighted.kilograms())
            assertEquals(
                Assistance(Assistance.Kind.BAND, band = "Green"),
                banded.measures()!!.assistance,
            )
            val block = session.blocks().single()
            assertEquals(WorkoutBlock.Kind.EMOM to 10, block.block.kind to block.block.rounds)
            assertEquals(7 to BlockOutcome.PARTIAL, block.rounds to block.outcome)
        }
        assertNull(imports.all().single().measures.averageHeartRate, "Not measured is not zero")
    }

    /** 0.35: a programme with conditioning can be accepted, not only previewed. */
    @Test
    fun aProgrammeWithConditioningCanBeActivated() {
        val app = App()
        val model = planner(app)
        plan(model, 4, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), null)
        settle(model) { addConditioning(ConditioningCoach.Objective.GENERAL) }
        val draft = model.state.value.draft!!
        settle(model) { activate(draft, "accept", {}) }
        assertEquals(
            draft.programme(),
            app.programmes.programme(draft.programme().id(), draft.programme().revision()),
        )
        // Easing one day after a check-in keeps the rest of that workout, and can be accepted too.
        val block =
            draft.programme().workouts().first { row ->
                row.definition().structure() != null &&
                    row.definition().slots().any { it.target()!!.sets() > 1 }
            }
        val eased =
            org.racedaydreams.domain.recovery.RecoveryProgrammeProposal.fewerSets(
                    draft.programme(),
                    block.id(),
                    today(),
                    now(),
                    emptySet(),
                )
                .proposed()
                .workouts()
                .first { it.id() == block.id() }
        assertEquals(
            block.definition().structure()!!.blocks.map { it.id to it.slotIds },
            eased.definition().structure()!!.blocks.map { it.id to it.slotIds },
        )
        assertTrue(StrengthWorkoutBudget.isCurrent(eased))
    }

    @Test
    fun anActiveGoalWithALongHistoryStillGetsAProgramme() {
        val app = App()
        app.activeGoal()
        // More than one page of history, so the real limit on recent workouts is reached.
        repeat(120) { app.gym.saveActual(bench(it)) }
        val model = planner(app)
        plan(model, 4, setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY), "full-body-2")
        assertNull(model.state.value.error, model.state.value.error)
        val draft = model.state.value.draft!!
        assertEquals(draft, app.drafts.get(draft.id()))
        assertTrue(
            draft.programme().workouts().any { workout ->
                workout.definition().slots().any { it.exercise().id() == "bench-press" }
            }
        )
    }

    @Test
    fun anActiveGoalWithALongHistoryStillGetsGymNowSuggestions() {
        val app = App()
        app.activeGoal()
        repeat(120) { app.gym.saveActual(bench(it)) }
        app.act { app.model.refresh() }
        app.act {
            app.model.suggestions.generate(
                GymNowWorkouts.Request(
                    45,
                    setOf("full gym"),
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                )
            )
        }
        assertNotNull(app.state.generated)
        for (pattern in
            listOf(null) + SessionPlan.Preset.entries.filter { it.minutes.isNotEmpty() }) app
            .suggest(pattern)
    }

    /** Suggested, done, stopped, stored, reopened, corrected, backed up and restored. */
    @Test
    fun aTimedWorkoutLivesFromSuggestionToRestoredBackup() {
        val app = App()
        app.act { app.model.refresh() }
        app.suggest(SessionPlan.Preset.THREE_BY_TEN)
        val planned = app.state.generated!!.definition().structure()!!
        assertEquals(
            listOf(600, 600, 600),
            planned.blocks
                .filter { it.kind == WorkoutBlock.Kind.TIMED && it.seconds!! >= 600 }
                .map { it.seconds },
        )
        app.act { app.model.suggestions.startGenerated {} }

        // Whole rounds, one counted only, and part of a round when the time is up.
        app.open(planned.blocks[0])
        repeat(3) {
            seconds += 150
            app.round()
        }
        val recorded = app.execution.actualSets().size
        app.act { app.model.blocks.countRound(1) }
        assertEquals(recorded, app.execution.actualSets().size, "A counted round invents no result")
        seconds += 150
        app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED, "7") }
        // A real gap between blocks, and a pause that is not part of the workout.
        seconds += 40
        app.act { app.model.pause() }
        seconds += 300
        app.act { app.model.resume() }

        // Ended after four of its ten minutes, whatever button was pressed.
        app.open(planned.blocks[1])
        seconds += 240
        app.round()
        app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED) }
        app.act { app.model.finish() }
        assertTrue(app.state.finishEarlyRequired)
        app.act { app.model.finish(early = true) }

        val stored = app.gym.recentActual(5).single()
        val (first, second) = stored.blocks()
        assertEquals(BlockOutcome.COMPLETED, first.outcome)
        assertEquals(4, first.rounds)
        assertEquals(7, first.partialRepetitions)
        assertEquals(600.0, first.elapsedSeconds!!, 1.0)
        assertEquals(BlockOutcome.PARTIAL, second.outcome)
        assertEquals(240.0, second.elapsedSeconds!!, 1.0)

        // Elapsed, blocks and the gap add up; the pause is nowhere; nothing is called active.
        val time = ConditioningAnalytics.timeUse(stored)!!
        assertEquals(880.0, time.workout, 1.0)
        assertEquals(840.0, time.inBlocks, 1.0)
        assertEquals(40.0, time.outside, 1.0)
        val timedEfforts =
            stored.exercises().sumOf { group ->
                group.sets().sumOf { (it.durationSeconds() ?: it.measures()?.seconds ?: 0L) }
            }
        assertEquals(timedEfforts.toDouble().takeIf { it > 0 }, time.measured)
        assertTrue(WorkoutBlockText.timeUse(time).size == 4)
        // Conditioning never raises the count of strength sets.
        assertEquals(
            0,
            ConditioningAnalytics.strengthOnly(listOf(stored)).sumOf { session ->
                session.exercises().sumOf { it.sets().size }
            },
        )

        // Reopened and corrected, as the history form does it.
        val form =
            HistoricalStrengthForm(
                stored,
                today(),
                ExerciseCatalog.exercises(),
                MassUnit.KG,
                false,
                ::id,
            )
        val record = form.reconciledBlocks()[0]
        assertNull(
            form.saveBlock(
                record.block.id,
                HistoricalBlocks.entry(record, form.groups).copy(rounds = "5", partial = "2"),
            )
        )
        app.coaching.saveStrength(form.finish(stored.id(), now(), LocalZone.SYSTEM))
        val corrected = app.gym.recentActual(5).single()
        assertEquals(5, corrected.blocks()[0].rounds)
        assertEquals(2, corrected.blocks()[0].partialRepetitions)
        assertEquals(stored.blocks().map { it.block }, corrected.blocks().map { it.block })
        assertEquals(second, corrected.blocks()[1])

        // Repeated later: the same blocks and targets, and nothing recorded yet.
        seconds += 86400
        app.act { app.model.refresh() }
        app.act { app.model.repeatPrevious(corrected.id()) {} }
        assertEquals(planned.blocks, app.execution.prescription()!!.structure()!!.blocks)
        assertTrue(app.execution.actualSets().isEmpty())

        // Through a real backup into a new installation, with the workout still open.
        app.activeGoal()
        var bytes = ByteArray(0)
        app.lifecycle.withApplicationBackup(now()) { bytes = it }
        val restored = App()
        restored.lifecycle.restoreApplication(bytes)
        assertEquals(app.gym.recentActual(5), restored.gym.recentActual(5))
        assertEquals(app.goals.goals(), restored.goals.goals())
    }

    @Test
    fun aTemplateIsReusedAndABetterResultIsRecognised() {
        val app = App()
        app.act { app.model.refresh() }
        app.act { app.model.builder.newBuilder() }
        app.act {
            app.model.builder.builderAddBlock(
                WorkoutBlock.Kind.AMRAP,
                WorkoutBlock.Purpose.CONDITIONING,
            )
        }
        app.act { app.model.builder.builderTitle("Benchmark") }
        val block = app.state.builder.structure!!.blocks.single()
        for (exercise in listOf("push-up", "bodyweight-squat")) app.act {
            assertTrue(
                app.model.builder.builderPutSlot(
                    null,
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    GymSlotInput(sets = "1", minimumReps = "10", maximumReps = "10"),
                    block.id,
                )
            )
        }
        app.act { app.model.builder.saveStructure("Benchmark structure") }
        app.act { app.model.builder.saveBuilderFavourite() }
        val saved = app.gym.favourites(10, 0).single()

        fun attempt(rounds: Int, part: String?, whole: Boolean = true) {
            seconds += 3 * 86400
            app.act { app.model.refresh() }
            app.act { app.model.startFavourite(saved) {} }
            val open = app.execution.prescription()!!.structure()!!.blocks.single()
            app.open(open)
            repeat(rounds) {
                seconds += 30
                assertNotNull(app.model.blocks.readyRound(), "Bodyweight rounds need no typing")
                app.round()
            }
            seconds += if (whole) open.seconds!! - rounds * 30L else 10
            app.act { app.model.blocks.endBlock(BlockOutcome.COMPLETED, part.orEmpty()) }
            app.act { app.model.finish(early = !whole) }
        }
        attempt(4, "5")
        attempt(4, "12")
        // More rounds in a block that was cut short are not a comparable result.
        attempt(6, null, whole = false)
        val benchmark = ConditioningAnalytics.benchmarks(app.gym.recentActual(100)).single()
        assertEquals(3, benchmark.attempts.size)
        assertEquals(listOf(false, true, false), benchmark.attempts.map { it.improvement })
        assertNull(benchmark.attempts.last().value)
        assertEquals(12, benchmark.best!!.record.partialRepetitions)

        app.act { app.model.builder.newBuilder() }
        app.act { app.model.builder.builderTemplate(app.state.structures.single()) }
        val again = app.state.builder.structure!!.blocks.single()
        assertEquals(block.kind to block.seconds, again.kind to again.seconds)
        assertTrue(again.slotIds.isEmpty())
    }

    private fun bench(day: Int): StrengthSession =
        StrengthSession(
            "bench-$day",
            start.minusSeconds((day + 1) * 86400L),
            ZoneOffset.UTC,
            Duration.ofMinutes(30),
            7.0,
            null,
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition("bench-press")!!.exercise(),
                    (1..3).map {
                        StrengthSession.SetEntry("$day-$it", 8, 60.0, null, false, null, null, null)
                    },
                )
            ),
        )
}
