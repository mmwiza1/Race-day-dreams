package org.racedaydreams.coach

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.*
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.31 (PA26-018/019): the one past-workout form both platforms use. */
class HistoricalStrengthFormTest {
    private val exercises = ExerciseCatalog.exercises()
    private val today = CalendarDates.of(2026, 12, 20)
    private val now = Instants.ofEpochSecond(today.toEpochDay() * 86_400 + 20 * 3600)
    private var next = 0
    private val newId = { "id-${++next}" }

    private fun find(test: (StrengthExercise) -> Boolean) = exercises.first(test)

    private val bench = find { it.name() == "Bench Press" }
    private val squat = find {
        it.id() != bench.id() &&
            it.measurement().name == "LOAD_REPS" &&
            ExerciseConfigurations.of(it.id()).isEmpty()
    }
    private val timed = find { it.measurement().usesDuration() && !it.measurement().usesLoad() }
    private val distance = find {
        it.measurement().usesDistance() && !SetDetailsPolicy.distancePerDirection(it.id())
    }

    private fun form(editing: StrengthSession? = null, unit: MassUnit = MassUnit.KG) =
        HistoricalStrengthForm(editing, today, exercises, unit, false, newId)

    private fun HistoricalStrengthForm.add(load: String, amount: String) {
        if (exercise.measurement().usesLoad()) enterLoad(load)
        enterMeasure(amount)
        assertTrue(commitSet(false), setError)
    }

    private fun HistoricalStrengthForm.finish() = finish("workout", now, LocalZone.SYSTEM)

    private fun entry(
        id: String,
        reps: Int = 5,
        kg: Double = 60.0,
        warmUp: Boolean = false,
        drop: Boolean = false,
        setting: String? = null,
    ) =
        StrengthSession.SetEntry(id, reps, kg, null, warmUp, null, null)
            .withDetails(setting, drop, null, null)

    private val banded = find {
        it.measurement().name == "LOAD_REPS" &&
            SetDetailsPolicy.settingApplies(it.id()) &&
            ExerciseConfigurations.of(it.id()).isEmpty()
    }

    private fun session(
        id: String,
        day: Int,
        vararg sets: StrengthSession.SetEntry,
        exercise: StrengthExercise = bench,
    ) =
        StrengthSession(
            id,
            Instants.ofEpochSecond(CalendarDates.of(2026, 12, day).toEpochDay() * 86_400 + 43_200),
            LocalZone.SYSTEM.offsetAt(now),
            Durations.ofMinutes(45),
            7.0,
            "kept",
            listOf(StrengthSession.ExerciseSets(exercise, sets.toList())),
        )

    @Test
    fun aWorkoutWithSeveralExercisesIsBuiltAndFinishedOnItsOwnDay() {
        val form = form()
        assertFalse(form.changed)
        form.openExercise(bench.id())
        // The label the iPhone UI test types into: "Weight (kg)".
        assertNull(SetDetailsPolicy.loadEntryQualifier(bench.id(), form.loadBasis))
        form.add("60", "5")
        form.duplicateLastSet()
        assertEquals(2, form.sets.map { it.id() }.distinct().size, "each set has its own identity")
        assertTrue(form.saveExercise(false))
        form.openExercise(timed.id())
        form.add("", "1:30")
        assertTrue(form.saveExercise(false))
        form.openExercise(distance.id())
        form.add("20", "40")
        assertTrue(form.finishNeedsChoice)
        form.includeExercise(false)
        assertFalse(form.finishNeedsChoice)
        form.date = "2026-12-01"
        form.minutes = "50"
        form.rpe = "6.5"
        form.notes = "past"
        val workout = form.finish()
        assertEquals(
            listOf(bench.id(), timed.id(), distance.id()),
            workout.exercises().map { it.exercise().id() },
        )
        assertEquals(
            "2026-12-01",
            CalendarDates.atOffset(workout.startedAt(), workout.offset()).toString(),
        )
        assertEquals(90, workout.exercises()[1].sets().single().durationSeconds())
        assertEquals(40.0, workout.exercises()[2].sets().single().distanceMetres())
        assertEquals(6.5, workout.rpe())
        assertEquals(3000, workout.duration().getSeconds())
    }

    @Test
    fun editingOneSetKeepsEverythingElseOfTheWorkout() {
        val saved =
            session(
                "saved",
                10,
                entry("a", 8, 20.0, warmUp = true),
                entry("b", 5, 80.0, setting = "Red band"),
                entry("c", 9, 60.0, drop = true),
                exercise = banded,
            )
        val form = form(saved)
        assertFalse(form.changed)
        assertEquals(saved, form.finish("saved", now, LocalZone.SYSTEM), "no edit, no change")
        form.editSet(1, false)
        form.enterMeasure("6")
        assertTrue(form.commitSet(false))
        assertTrue(form.changed)
        assertTrue(form.saveExercise(false))
        val sets = form.finish("saved", now, LocalZone.SYSTEM).exercises().single().sets()
        assertEquals(listOf("a", "b", "c"), sets.map { it.id() })
        assertEquals(listOf(8, 6, 9), sets.map { it.reps() })
        assertTrue(sets[0].warmUp() && sets[2].dropSet())
        assertEquals("Red band", sets[1].setting())
        form.removeSet(0)
        form.saveExercise(false)
        assertEquals(listOf("b", "c"), form.groups.single().sets().map { it.id() })
    }

    @Test
    fun earlierSetsAreOfferedAndCopiedWithNewIdentities() {
        val earlier = session("early", 5, entry("w", 10, 20.0, warmUp = true), entry("x", 5, 70.0))
        val later = session("late", 15, entry("y", 5, 75.0))
        val form = form()
        form.openExercise(bench.id())
        form.date = "2026-12-06"
        assertEquals(earlier.exercises()[0].sets(), form.previous(listOf(later, earlier)))
        form.copyAll(form.previous(listOf(later, earlier)))
        assertTrue(form.copied && !form.exerciseSaved)
        assertEquals(listOf(20.0, 70.0), form.sets.map { it.kilograms() })
        assertTrue(form.sets.none { it.id() in listOf("w", "x") })
        form.openExercise(bench.id())
        form.fillFrom(earlier.exercises()[0].sets()[1], false)
        assertEquals("70.0" to "5", form.load to form.measure)
        assertTrue(form.sets.isEmpty(), "filled in for review, not added")
        assertEquals(emptyList(), form(earlier).previous(listOf(earlier)), "never from itself")
    }

    @Test
    fun invalidValuesExplainThemselvesAndKeepWhatWasTyped() {
        val form = form()
        form.openExercise(bench.id())
        form.enterLoad("heavy")
        form.enterMeasure("5")
        assertFalse(form.commitSet(false))
        assertEquals("Enter a number for each set measurement.", form.setError)
        assertEquals("heavy", form.load)
        assertFailsWith<IllegalArgumentException> { form.finish() }
        form.clearEntry()
        assertFalse(form.saveExercise(false))
        assertEquals("Add at least one set for this exercise.", form.setError)
        form.add("50", "5")
        form.saveExercise(false)
        form.rpe = "hard"
        assertContains(assertFailsWith<IllegalArgumentException> { form.finish() }.message!!, "RPE")
        form.rpe = ""
        form.date = "2026-12-21"
        assertContains(
            assertFailsWith<IllegalArgumentException> { form.finish() }.message!!,
            "today",
        )
    }

    @Test
    fun changingExerciseNeverDropsSetsSilently() {
        val form = form()
        form.openExercise(bench.id())
        assertFalse(form.switchNeedsChoice)
        form.enterLoad("60")
        assertTrue(form.switchNeedsChoice)
        form.enterMeasure("5")
        form.saveExercise(false)
        form.openExercise(squat.id())
        form.add("90", "3")
        form.saveExercise(false)
        form.openExercise(bench.id(), 0)
        assertEquals(60.0, form.sets.single().kilograms())
        assertTrue(form.alreadyOpen(0))
        form.removeExercise(1)
        assertEquals(0, form.active)
        form.removeExercise(0)
        assertEquals(-1, form.active)
        assertTrue(form.sets.isEmpty() && form.groups.isEmpty())
    }

    @Test
    fun weightUnitsConvertWhatIsTypedAndStoreKilograms() {
        val form = form()
        form.openExercise(bench.id())
        form.enterLoad("100")
        form.useUnit(MassUnit.LB)
        assertEquals(220.46, form.load.toDouble(), 0.01)
        form.enterMeasure("5")
        form.commitSet(false)
        assertEquals(100.0, form.sets.single().kilograms(), 0.001)
        form.openExercise(distance.id())
        form.enterLoad("44")
        form.enterMeasure("100")
        form.commitSet(yards = true)
        assertEquals(91.44, form.sets.single().distanceMetres()!!, 0.001)
    }

    @Test
    fun equipmentConfigurationAndLoadBasisAreKept() {
        val march = ExerciseCatalog.definition("overhead-march")!!.exercise()
        val form = form()
        form.openExercise(march.id())
        form.chooseConfiguration("double-kettlebell")
        form.add("12", "8")
        assertEquals("double-kettlebell", form.sets.single().configuration())
        assertEquals(ExerciseConventions.Load.EACH_IMPLEMENT, form.sets.single().loadBasis())
        // The next set starts with the same equipment; another choice clears the typed weight.
        assertEquals("double-kettlebell", form.configuration)
        form.enterLoad("12")
        form.chooseConfiguration(ExerciseConfigurations.of(march.id()).last().id)
        assertEquals("", form.load)
    }

    private class Store : GymNowRetainedState {
        val values = mutableMapOf<String, Any?>()

        override fun get(key: String) = values[key]

        override fun set(key: String, value: Any?) {
            values[key] = value
        }

        override fun remove(key: String) {
            values.remove(key)
        }

        override fun strings(key: String): List<String>? = null
    }

    private fun inProgress(editing: StrengthSession? = null) =
        form(editing).apply {
            openExercise(bench.id(), if (editing == null) -1 else 0)
            add("60", "5")
            markDropSet(true)
            enterLoad("40")
            enterMeasure("9")
            minutes = "30"
            rpe = "8"
        }

    @Test
    fun theUnsavedFormSurvivesProcessDeathAndCanBeDiscarded() {
        for (editing in listOf(null, session("saved", 10, entry("a")))) {
            val store = Store()
            val written = inProgress(editing)
            HistoricalLogDraft(store, editing?.id()).write(written.snapshot())
            val reopened = form(editing)
            reopened.restore(
                HistoricalLogDraft(store, editing?.id()).read(reopened.definitions())!!
            )
            assertEquals(written.snapshot(), reopened.snapshot())
            assertTrue(reopened.commitSet(false) && reopened.sets.last().dropSet())
            reopened.reset()
            assertFalse(reopened.changed)
            assertEquals(form(editing).snapshot(), reopened.snapshot())
            HistoricalLogDraft(store, editing?.id()).clear()
            assertTrue(store.values.isEmpty())
        }
    }

    @Test
    fun androidSavedStateUsesTheSameDraft() {
        val written = inProgress()
        val saver = HistoricalStrengthForm.saver { form() }
        val saved = with(saver) { SaverScope { true }.save(written) }!!
        assertEquals(written.snapshot(), saver.restore(saved)!!.snapshot())
    }

    @Test
    fun aDraftWrittenByAnEarlierVersionStillOpens() {
        val store = Store()
        HistoricalLogDraft(store, null)
            .write(
                HistoricalLogDraft.Snapshot(
                    "2026-12-01",
                    "45",
                    "",
                    listOf(StrengthSession.ExerciseSets(bench, listOf(entry("a")))),
                    squat,
                    listOf(entry("b")),
                )
            )
        for (key in listOf("rpe", "active", "exerciseSaved")) store.remove("log.new.$key")
        val form = form()
        form.restore(HistoricalLogDraft(store, null).read(form.definitions())!!)
        assertTrue(form.finishNeedsChoice)
        form.includeExercise(false)
        assertEquals(
            listOf("a", "b"),
            form.finish().exercises().flatMap { it.sets() }.map { it.id() },
        )
    }

    /** 0.34: SkiErg 100 m with its time, then 30 seconds with distance and calories. */
    @Test
    fun oneMachineCanBeLoggedTwoWaysAndCorrected() {
        val form = form()
        form.openExercise("ski-erg")
        form.measureBy(StrengthExercise.MeasurementProfile.DISTANCE)
        form.enterMeasure("100")
        form.enterMeasures(MeasureDraft(time = "0:21"))
        assertTrue(form.commitSet(false), form.setError)
        assertTrue(form.saveExercise(false))
        form.openExercise("ski-erg")
        form.enterMeasure("30")
        form.enterMeasures(MeasureDraft(distance = "140", calories = "9"))
        assertTrue(form.commitSet(false), form.setError)
        form.editSet(0, false)
        assertEquals("140", form.measures.distance)
        form.enterMeasures(form.measures.copy(calories = "10"))
        assertTrue(form.commitSet(false), form.setError)
        assertTrue(form.saveExercise(false))
        val saved = form.finish().exercises()
        assertEquals(listOf("ski-erg", "ski-erg"), saved.map { it.exercise().id() })
        assertEquals(SetMeasures(seconds = 21), saved[0].sets().single().measures())
        assertEquals(
            SetMeasures(metres = 140.0, calories = 10),
            saved[1].sets().single().measures(),
        )
    }

    @Test
    fun anUnsavedMachineEffortSurvivesRestoringTheDraft() {
        val form = form()
        form.openExercise("ski-erg")
        form.measureBy(StrengthExercise.MeasurementProfile.CALORIES)
        form.enterMeasure("20")
        form.enterMeasures(MeasureDraft(time = "1:05"))
        val again = form()
        again.restore(form.snapshot())
        assertEquals("1:05", again.measures.time)
        assertTrue(again.commitSet(false), again.setError)
        assertEquals(20, again.sets.single().mainCalories())
        assertEquals(65L, again.sets.single().anySeconds())
    }

    @Test
    fun wrongMeasurementsAreNamedAndYardsAreConverted() {
        val exercise =
            ExerciseMeasurements.recordedBy(
                exercises.first { it.id() == "ski-erg" },
                StrengthExercise.MeasurementProfile.DURATION,
            )
        assertEquals(
            "Calories: enter a whole number.",
            MeasureDraft(calories = "nine").problem(exercise),
        )
        assertEquals(91.44, MeasureDraft(distance = "100").parse(exercise, true)!!.metres)
        assertNull(MeasureDraft().parse(exercise))
    }

    private fun watchWorkout() =
        StrengthSession(
            "import:hc:a",
            Instants.ofEpochSecond(now.getEpochSecond() - 7200),
            LocalZone.SYSTEM.offsetAt(now),
            Durations.ofSeconds(2437),
            null,
            "",
            emptyList(),
        )

    private fun circuit(vararg exercises: StrengthExercise): GymWorkoutDefinition {
        val slots =
            exercises.mapIndexed { i, e -> GymWorkoutDefinition.Slot("slot-$i", e, null, null) }
        return GymWorkoutDefinition(
            "plan",
            1,
            now,
            "Tuesday circuit",
            slots,
            WorkoutStructure(
                null,
                0,
                0,
                listOf(
                    WorkoutBlock(
                        "b",
                        "Main circuit",
                        WorkoutBlock.Kind.ROUNDS,
                        slotIds = slots.map { it.id() },
                        rounds = 4,
                    )
                ),
            ),
        )
    }

    @Test
    fun aWatchWorkoutKeepsItsTimeAndIdentityWhenDetailsAreAdded() {
        val watch = watchWorkout()
        val form = form(watch)
        assertTrue(form.imported)
        assertFalse(form.changed)
        assertEquals(watch, form.finish(watch.id(), now, LocalZone.SYSTEM))
        form.openExercise(bench.id())
        form.add("60", "8")
        assertTrue(form.saveExercise(false))
        val saved = form.finish(watch.id(), now, LocalZone.SYSTEM)
        assertEquals(watch.id(), saved.id())
        assertEquals(watch.startedAt(), saved.startedAt())
        assertEquals(2437L, saved.duration().getSeconds())
        assertEquals(1, saved.exercises().size)
    }

    @Test
    fun partlyRememberedExercisesAreKeptApartFromResults() {
        val form = form()
        assertNotNull(form.remember(null, bench, "three", "", "", ""))
        assertNull(form.remember(null, bench, "3", "", "60,5", "felt fine"))
        assertNull(form.remember(null, squat, "", "", "", ""))
        val saved = form.finish()
        assertTrue(saved.exercises().isEmpty())
        assertEquals(60.5, saved.remembered().first().kilograms)
        assertNull(saved.remembered().first().repetitions)
        assertTrue(StrengthAnalytics.progression(listOf(saved)).isEmpty())
        assertNull(form.remember(0, bench, "4", "", "", ""))
        form.forgetRemembered(1)
        assertEquals(listOf(4), form.remembered.map { it.sets })
    }

    @Test
    fun aPlanIsAReminderAndNeverAResult() {
        val form = form(watchWorkout())
        form.startFrom(circuit(bench, squat, timed))
        assertEquals(3, form.unanswered.size)
        assertTrue(form.finish("import:hc:a", now, LocalZone.SYSTEM).exercises().isEmpty())
        form.openExercise(bench.id())
        form.add("50", "10")
        assertTrue(form.saveExercise(false))
        assertNull(form.remember(null, squat, "", "", "", ""))
        form.notDone("slot-2")
        assertTrue(form.unanswered.isEmpty())
        val saved = form.finish("import:hc:a", now, LocalZone.SYSTEM)
        assertEquals(listOf(bench.id()), saved.exercises().map { it.exercise().id() })
        assertEquals(listOf(squat.id()), saved.remembered().map { it.exercise.id() })
    }

    @Test
    fun roundsCanBeKnownWithoutTheSets() {
        val form = form(watchWorkout())
        val plan = circuit(bench, squat)
        form.startFrom(plan)
        assertNull(form.remember(null, bench, "", "", "", ""))
        assertNull(form.remember(null, squat, "", "", "", ""))
        val entry =
            HistoricalBlocks.planned(plan.structure()!!.blocks.single(), plan, form.blockExercises)
        assertEquals("", entry.rounds)
        assertEquals("Say how this block ended.", form.saveBlock(null, entry))
        assertNull(
            form.saveBlock(
                null,
                entry.copy(rounds = "3", outcome = BlockOutcome.PARTIAL, answered = true),
            )
        )
        val block = form.finish("import:hc:a", now, LocalZone.SYSTEM).blocks().single()
        assertEquals(3, block.rounds)
        assertNull(block.elapsedSeconds)
        assertEquals(2, block.stations.size)
        assertEquals(
            setOf(0, 1),
            HistoricalBlocks.entry(block, form.groups, form.remembered.map { it.exercise })
                .exercises,
        )
    }

    @Test
    fun exercisesCanChangePlacesAndTheOpenOneStaysOpen() {
        val form = form()
        for (exercise in listOf(bench, squat)) {
            form.openExercise(exercise.id())
            form.add("60", "5")
            assertTrue(form.saveExercise(false))
        }
        form.moveExercise(1, later = false)
        assertEquals(listOf(squat.id(), bench.id()), form.groups.map { it.exercise().id() })
        assertEquals(0, form.active)
        assertEquals(squat.id(), form.exercise.id())
        form.moveExercise(0, later = false)
        form.moveExercise(1, later = true)
        assertEquals(listOf(squat.id(), bench.id()), form.groups.map { it.exercise().id() })
        assertEquals(2, form.finish().exercises().size)
    }

    @Test
    fun aDraftKeepsReminderAnswersAndPartialDetails() {
        val form = form(watchWorkout())
        form.startFrom(circuit(bench, squat, timed))
        form.notDone("slot-2")
        form.remember(null, bench, "3", "", "", "light")
        val saver = HistoricalStrengthForm.saver { form(watchWorkout()) }
        val saved = with(saver) { SaverScope { true }.save(form) }
        val restored = saver.restore(saved!!)!!
        assertTrue(restored.changed)
        assertEquals(form.remembered, restored.remembered)
        assertEquals(listOf("slot-1"), restored.unanswered.map { it.id() })
        restored.reset()
        assertFalse(restored.changed)
    }
}
