package org.racedaydreams.coach

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.GymNowScreen
import org.racedaydreams.coach.strength.GymNowViewModel
import org.racedaydreams.coach.strength.GymWorkoutBuilderScreen
import org.racedaydreams.coach.strength.GymWorkoutScreen
import org.racedaydreams.coach.theme.DisciplineAppearance
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.CoachingStore
import org.racedaydreams.data.DevelopmentStore
import org.racedaydreams.data.OlderGymBlocks
import org.racedaydreams.data.SqliteGymExecutionRepository
import org.racedaydreams.data.SqliteStrengthProgrammingRepository
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.GymExecution
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthProgrammeEditor

/** Production screens, feature orchestration and real SQLite; no mocked set acknowledgements. */
@RunWith(AndroidJUnit4::class)
class GymNowScreenTest {
    @get:Rule val compose = createComposeRule()

    private val application: Application = ApplicationProvider.getApplicationContext()
    private val shown = mutableStateOf<GymNowViewModel?>(null)
    private val page = mutableStateOf("hub")
    private val stores = mutableListOf<ViewModelStore>()
    private val models = mutableListOf<GymNowViewModel>()
    private lateinit var model: GymNowViewModel

    @Before
    fun clearFixture() {
        io { SqliteUserPreferencesRepository(application).clear() }
    }

    @After
    fun closeFixture() {
        compose.runOnIdle { shown.value = null }
        compose.waitForIdle()
        compose.waitUntil(20_000) { models.none { it.state.value.busy } }
        compose.runOnIdle { stores.forEach { it.clear() } }
        io { SqliteUserPreferencesRepository(application).clear() }
    }

    @Test
    fun overviewLeadsWithOneStartActionThenLabelledGlyphChoices() {
        install(largeDark = true)
        awaitReady()
        compose
            .onNode(hasText("Train your way") and isHeading())
            .performScrollTo()
            .assertIsDisplayed()
        compose
            .onNodeWithText("Start open workout")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
        listOf("Other ways to start", "Saved and recent workouts").forEach {
            compose.onNode(hasText(it) and isHeading()).performScrollTo().assertIsDisplayed()
        }
        listOf(
                "Generate a workout",
                "Build my own workout",
                "Favourite workouts",
                "Repeat previous workout",
            )
            .forEach { choice ->
                compose
                    .onNode(hasText(choice) and hasClickAction())
                    .performScrollTo()
                    .assertHeightIsAtLeast(48.dp)
                    .assertIsEnabled()
            }
        // UX-04: without a programme there is no planned workout to offer.
        compose.onNodeWithText("Start planned workout").assertDoesNotExist()
        click("Generate a workout")
        compose
            .onNode(hasText("Generate a workout") and isHeading())
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Back to Gym now").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun openWorkoutSavesOnlyEnteredActualsAndPauseRequiresExplicitResume() {
        val dark =
            androidx.test.platform.app.InstrumentationRegistry.getArguments()
                .getString("part2Evidence") == "dark"
        val standard =
            androidx.test.platform.app.InstrumentationRegistry.getArguments()
                .getString("standardText") == "true"
        install(largeDark = dark && !standard, darkTheme = dark)
        click("Start open workout")
        await { execution()?.origin() == GymExecution.Origin.FREE }
        assertTrue(execution()!!.actualSets().isEmpty())
        assertTrue(io { CoachingStore(application).strength().isEmpty() })

        click("Add exercise")
        compose.onNodeWithTag("exercise-search").performTextInput("bench press")
        click(requireNotNull(ExerciseCatalog.definition("bench-press")).exercise().name())
        await { execution()?.slots()?.size == 1 }
        val originalInputId = model.state.value.form.id
        assertEquals("", model.state.value.form.kilograms)
        assertEquals("", model.state.value.form.repetitions)
        enter("Actual load · kg", "65")
        enter("Actual repetitions", "7")
        compose.onNodeWithText("RPE · optional").assertDoesNotExist()
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("strength-set-entry").performScrollTo().assertIsDisplayed()
        capturePart2(application, "gym-current-set")
        click("Warm-up and effort (optional)")
        click("Use RIR")
        compose.onNodeWithText("RIR").assertIsSelected()
        enter("RIR · optional", "3")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 1 && model.state.value.form.kilograms.isEmpty() }
        assertNotEquals(originalInputId, model.state.value.form.id)
        assertEquals("", model.state.value.form.repetitions)
        assertEquals("", model.state.value.form.effort)
        // 0.25 Part 8G (F25-19): saving removes the focused RIR field, so the soft keyboard and
        // the rest timer can still be changing the layout. Settle both before one scroll, then
        // make the visibility and content assertions on that same scrolled node.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitForIdle()
        compose
            .onNodeWithTag("strength-set-saved-1")
            .performScrollTo()
            .assertIsDisplayed()
            .assert(
                androidx.compose.ui.test.hasContentDescription("Load (kg) 65 total") and
                    androidx.compose.ui.test.hasContentDescription("Reps 7")
            )
        capturePart2(application, "gym-saved-set")
        val entered = execution()!!.actualSets().single().actual()
        assertEquals(65.0, entered.kilograms(), 0.0)
        assertEquals(7, entered.reps())
        assertEquals(3.0, entered.repetitionsInReserve()!!, 0.0)
        assertNull(entered.rpe())
        assertTrue(io { CoachingStore(application).strength().isEmpty() })

        click("Pause workout")
        await { execution()?.status() == GymExecution.Status.PAUSED }
        compose.onNodeWithText("Actual repetitions").performScrollTo().assertIsNotEnabled()
        click("Resume workout")
        await { execution()?.status() == GymExecution.Status.ACTIVE }
        compose.onNodeWithText("Actual repetitions").performScrollTo().assertIsEnabled()
        click("Finish and save workout")
        await { execution()?.status() == GymExecution.Status.FINISHED }
        compose.onNodeWithText("Workout saved").performScrollTo().assertIsDisplayed()
        capturePart2(application, "gym-completion")
        val saved = io { CoachingStore(application).strength().single() }
        assertEquals(execution()!!.id(), saved.id())
        assertEquals(entered, saved.exercises().single().sets().single())
        assertTrue(io { DevelopmentStore(application).gymLinks().isEmpty() })
        assertFalse(io { SqliteUserPreferencesRepository(application).load().isPresent })
        assertNull(io { OlderGymBlocks.current(application) })
    }

    @Test
    fun manualRowingAndCariocaSaveOnlyTheEnteredMeasurements() {
        install()
        click("Generate a workout")
        click("Rowing machine")
        compose.onNodeWithText("Rowing machine").assertIsSelected()
        compose.reviewRootCapture(application, "026-rower-equipment")
        click("Back to Gym now")
        click("Start open workout")
        await { execution()?.origin() == GymExecution.Origin.FREE }
        click("Add exercise")
        compose.onNodeWithTag("exercise-search").performTextInput("rowing machine")
        click("Rowing machine")
        await { execution()?.slots()?.size == 1 }
        compose.onNodeWithText("Actual duration · seconds").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { model.updateForm { it.copy(seconds = "120") } }
        compose.onNodeWithTag("strength-set-entry").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(application, "026-rower-log")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 1 }
        click("Add exercise")
        compose.onNodeWithTag("exercise-search").performTextInput("carioca")
        click("Carioca")
        await { execution()?.slots()?.size == 2 }
        compose.runOnIdle { model.shared.select(execution()!!.slots().last().id()) }
        await { execution()?.selectedSlotId() == execution()?.slots()?.last()?.id() }
        compose
            .onNodeWithText("Actual distance · metres per direction")
            .performScrollTo()
            .assertIsDisplayed()
        compose.runOnIdle { model.updateForm { it.copy(metres = "8") } }
        compose.onNodeWithTag("strength-set-entry").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(application, "026-carioca-log")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 2 }
        click("Finish and save workout")
        await { execution()?.status() == GymExecution.Status.FINISHED }
        val blocks = io { CoachingStore(application).strength().single().exercises() }
        assertEquals(120L, blocks.first().sets().single().durationSeconds())
        assertNull(blocks.first().sets().single().distanceMetres())
        assertEquals(8.0, blocks.last().sets().single().distanceMetres()!!, 0.0)
    }

    @Test
    fun explicitTotalLoadAndDropSetKeepTheirBasisAndStopRest() {
        install()
        click("Start open workout")
        await { execution()?.origin() == GymExecution.Origin.FREE }
        val exercise = requireNotNull(ExerciseCatalog.definition("split-squat")).exercise()
        compose.runOnIdle { model.addExercise(exercise) }
        await { execution()?.slots()?.size == 1 }

        compose
            .onNodeWithText("Actual load, each weight · kg")
            .performScrollTo()
            .assertIsDisplayed()
        click("Warm-up and effort (optional)")
        compose.onNodeWithText("Weight of each dumbbell").performScrollTo().assertIsSelected()
        click("Total weight (bar or single)")
        compose.onNodeWithText("Total weight (bar or single)").assertIsSelected()
        enter("Actual load, total · kg", "40")
        enter("Actual repetitions per side", "8")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 1 }
        val saved = execution()!!.actualSets().single().actual()
        assertEquals(40.0, saved.kilograms(), 0.0)
        assertEquals(
            org.racedaydreams.domain.strength.ExerciseConventions.Load.TOTAL,
            saved.loadBasis(),
        )
        assertEquals(
            org.racedaydreams.domain.strength.ExerciseConventions.Count.EACH_SIDE,
            saved.countBasis(),
        )

        click("Start rest timer")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.RUNNING
        }
        click("Drop set")
        enter("Actual load, total · kg", "30")
        enter("Actual repetitions per side", "8")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        click("Save actual set")
        await {
            execution()?.actualSets()?.size == 2 &&
                model.state.value.restTimer?.phase() ==
                    org.racedaydreams.domain.strength.GymRestTimer.Phase.SKIPPED
        }
        val drop = execution()!!.actualSets().last().actual()
        assertTrue(drop.dropSet())
        assertEquals(30.0, drop.kilograms(), 0.0)
    }

    @Test
    fun structuredSetRowsKeepBodyweightTimeAndCarryMeasurementsDistinct() {
        val bodyweight = requireNotNull(ExerciseCatalog.definition("push-up")).exercise()
        val timed = requireNotNull(ExerciseCatalog.definition("plank")).exercise()
        val carry = requireNotNull(ExerciseCatalog.definition("farmers-carry")).exercise()
        val saved = org.racedaydreams.coach.strength.StrengthRowState.SAVED
        val kg = org.racedaydreams.domain.body.MassUnit.KG
        val timedSet =
            org.racedaydreams.domain.strength.StrengthSession.SetEntry(
                "time",
                0,
                0.0,
                null,
                false,
                75L,
                null,
            )
        val carrySet =
            org.racedaydreams.domain.strength.StrengthSession.SetEntry(
                "carry",
                0,
                24.0,
                null,
                false,
                null,
                18.288,
            )
        val bodyweightSet =
            org.racedaydreams.domain.strength.StrengthSession.SetEntry("body", 8, 0.0, null, false)
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                CoachPage {
                    org.racedaydreams.coach.strength.StrengthSetTable(
                        bodyweight,
                        kg,
                        listOf(bodyweightSet),
                        saved,
                    )
                    org.racedaydreams.coach.strength.StrengthSetTable(
                        timed,
                        kg,
                        listOf(timedSet),
                        saved,
                    )
                    org.racedaydreams.coach.strength.StrengthSetTable(
                        carry,
                        kg,
                        listOf(carrySet),
                        saved,
                        yards = true,
                    )
                }
            }
        }
        val cells = listOf("Reps 8", "Time 1 minute and 15 seconds", "Distance (yd) 20")
        for (cell in cells) {
            compose
                .onNode(androidx.compose.ui.test.hasContentDescription(cell))
                .performScrollTo()
                .assertIsDisplayed()
        }
        compose
            .onNode(androidx.compose.ui.test.hasContentDescription("Per hand (kg) 24"))
            .assertIsDisplayed()
        compose
            .onNode(androidx.compose.ui.test.hasContentDescription("Load (kg) 0"))
            .assertDoesNotExist()
    }

    /**
     * Visual review fixture: a realistic three-exercise workout with several sets each, logged
     * through the production screen against a previous workout, then finished. Captures are taken
     * only when the review argument is supplied; the assertions run everywhere.
     */
    @Test
    fun multiExerciseWorkoutLogsAgainstPreviousPerformanceAndSummarisesOnFinish() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val dark = arguments.getString("part2Evidence") == "dark"
        val large = arguments.getString("largeText") == "true"
        val exercise = { id: String -> requireNotNull(ExerciseCatalog.definition(id)).exercise() }
        val set = { id: String, reps: Int, kg: Double ->
            org.racedaydreams.domain.strength.StrengthSession.SetEntry(id, reps, kg, null, false)
        }
        val previous =
            org.racedaydreams.domain.strength.StrengthSession(
                "visual-previous",
                Instant.now().minusSeconds(3 * 86_400),
                java.time.ZoneId.systemDefault().rules.getOffset(Instant.now()),
                java.time.Duration.ofMinutes(55),
                null,
                "",
                listOf(
                    org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                        exercise("bench-press"),
                        listOf(set("p1", 8, 60.0), set("p2", 8, 60.0), set("p3", 6, 62.5)),
                    ),
                    org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                        exercise("barbell-row"),
                        listOf(set("p4", 10, 50.0), set("p5", 10, 50.0), set("p6", 9, 50.0)),
                    ),
                    org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                        exercise("overhead-press"),
                        listOf(set("p7", 8, 40.0), set("p8", 7, 40.0)),
                    ),
                ),
            )
        io { CoachingStore(application).saveStrength(previous) }
        try {
            install(largeDark = large, darkTheme = dark || large)
            click("Start open workout")
            await { execution()?.origin() == GymExecution.Origin.FREE }
            // Build the workout through the same coordinator operations the screen's controls use;
            // a short UI path keeps the review stable on slow emulators.
            fun add(id: String) {
                val before = execution()!!.slots().size
                compose.runOnIdle { model.addExercise(exercise(id)) }
                await { execution()?.slots()?.size == before + 1 }
                val added = execution()!!.slots().last().id()
                compose.runOnIdle { model.select(added) }
                await { execution()?.selectedSlotId() == added }
            }
            fun log(kg: String, reps: String) {
                val before = execution()!!.actualSets().size
                compose.runOnIdle {
                    model.updateForm { it.copy(kilograms = kg, repetitions = reps) }
                    model.saveSet()
                }
                await {
                    execution()?.actualSets()?.size == before + 1 &&
                        model.state.value.form.kilograms.isEmpty()
                }
            }
            add("bench-press")
            log("62.5", "8")
            log("62.5", "7")
            // Mid-exercise: two saved sets, last time alongside, the third set typed on screen.
            enter("Actual load · kg", "65")
            compose.onNodeWithText("Last time").performScrollTo()
            reviewCapture("rich-workspace")
            compose.onNodeWithText("Last time").assertIsDisplayed()
            compose.onNodeWithTag("strength-set-saved-1").performScrollTo().assertIsDisplayed()
            enter("Actual repetitions", "6")
            click("Save actual set")
            await { execution()?.actualSets()?.size == 3 }
            add("barbell-row")
            log("52.5", "10")
            log("52.5", "9")
            add("overhead-press")
            log("40", "8")
            reviewCapture("rich-third-exercise")
            click("Finish and save workout")
            await { execution()?.status() == GymExecution.Status.FINISHED }
            compose.onNodeWithText("Workout saved").performScrollTo().assertIsDisplayed()
            reviewCapture("rich-completion")
            compose.onNodeWithText("Done").performScrollTo()
            reviewCapture("rich-completion-sets")
            val saved =
                io { CoachingStore(application).strength() }
                    .single { it.id() == execution()!!.id() }
            assertEquals(3, saved.exercises().size)
            assertEquals(6, saved.exercises().sumOf { it.sets().size })
        } finally {
            io {
                CoachingStore(application).strength().forEach {
                    CoachingStore(application).deleteStrength(it.id())
                }
            }
        }
    }

    /**
     * Phase 8: a larger workout (four exercises, four or five sets each) keeps the current-set
     * entry and the finish action reachable, named and at least 48 dp at every scale, and every
     * saved set stays marked as saved.
     */
    @Test
    fun largeWorkoutKeepsCurrentSetAndFinishReachable() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        val dark = arguments.getString("part2Evidence") == "dark" || large
        val exercise = { id: String -> requireNotNull(ExerciseCatalog.definition(id)).exercise() }
        try {
            install(largeDark = large, darkTheme = dark)
            click("Start open workout")
            await { execution()?.origin() == GymExecution.Origin.FREE }
            fun add(id: String) {
                val before = execution()!!.slots().size
                compose.runOnIdle { model.addExercise(exercise(id)) }
                await { execution()?.slots()?.size == before + 1 }
                val added = execution()!!.slots().last().id()
                compose.runOnIdle { model.select(added) }
                await { execution()?.selectedSlotId() == added }
            }
            fun log(kg: String, reps: String) {
                val before = execution()!!.actualSets().size
                compose.runOnIdle {
                    model.updateForm { it.copy(kilograms = kg, repetitions = reps) }
                    model.saveSet()
                }
                await {
                    execution()?.actualSets()?.size == before + 1 &&
                        model.state.value.form.kilograms.isEmpty()
                }
            }
            listOf("bench-press", "barbell-row", "overhead-press").forEach { id ->
                add(id)
                repeat(4) { log("50", "8") }
            }
            add("back-squat")
            repeat(4) { log("80", "5") }
            // The fifth set of the fourth exercise is being entered.
            enter("Actual load · kg", "82.5")
            compose.onNodeWithTag("strength-set-entry").performScrollTo().assertIsDisplayed()
            reviewCapture("large-workout-current-set")
            // The keyboard closing and the PB marks arriving both move the list, so settle them
            // first. Every saved set must then be reachable.
            androidx.test.espresso.Espresso.closeSoftKeyboard()
            await { model.state.value.recognised.any { it.exerciseId() == "back-squat" } }
            compose.waitForIdle()
            (1..4).forEach {
                // Only the selected exercise's sets are listed; earlier ones may repeat a number.
                compose
                    .onAllNodesWithTag("strength-set-saved-$it")
                    .onFirst()
                    .performScrollTo()
                    .assertIsDisplayed()
            }
            compose
                .onNodeWithText("Finish and save workout")
                .performScrollTo()
                .assertIsDisplayed()
                .assert(hasClickAction())
                .assertHeightIsAtLeast(48.dp)
            reviewCapture("large-workout-finish")
            assertEquals(16, execution()!!.actualSets().size)
        } finally {
            io {
                CoachingStore(application).strength().forEach {
                    CoachingStore(application).deleteStrength(it.id())
                }
            }
        }
    }

    @Test
    fun multiGroupPreviewCanReplaceAnExerciseBeforeStarting() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        val dark = arguments.getString("part2Evidence") == "dark" || large
        install(largeDark = large, darkTheme = dark)
        click("Generate a workout")
        click("Full gym")
        click("Chest")
        click("Shoulders")
        click("Arms")
        click("Review suggested workout")
        await { model.state.value.generated != null }
        compose.onNodeWithText("Chest + Shoulders + Arms").performScrollTo().assertIsDisplayed()
        if (!large) compose.onNodeWithText("Edit workout choices").assertIsDisplayed()
        reviewCapture("gym-multi-group-preview")
        compose.onNodeWithTag("generated-exercise-2").performScrollTo()
        reviewCapture("gym-builder-cards")
        val firstPreview = model.state.value.generated!!.definition().id()
        click("Edit workout choices")
        click("Review suggested workout")
        await {
            model.state.value.generated?.definition()?.id()?.let { it != firstPreview } == true
        }
        compose.onNodeWithText("Chest + Shoulders + Arms").performScrollTo().assertIsDisplayed()
        val original = model.state.value.generated!!.definition()
        var swapped = false
        for (slot in original.slots()) {
            compose
                .onNodeWithTag("generated-exercise-${original.slots().indexOf(slot) + 1}")
                .performScrollTo()
            // Details and the swap open with the exercise's own line.
            compose
                .onNode(
                    hasClickAction() and
                        hasText(slot.exercise().name()) and
                        androidx.compose.ui.test.hasAnyAncestor(
                            androidx.compose.ui.test.hasTestTag(
                                "generated-exercise-${original.slots().indexOf(slot) + 1}"
                            )
                        )
                )
                .performClick()
            click("Find alternative to ${slot.exercise().name()}")
            await { model.state.value.generatedSwap?.slotId == slot.id() }
            val candidate = model.state.value.generatedSwap!!.choices.firstOrNull()
            if (candidate == null) {
                click("Keep original exercise")
                continue
            }
            click("Use ${candidate.exercise().name()}")
            await { model.state.value.generatedSwap == null }
            val revised =
                model.state.value.generated!!.definition().slots().first { it.id() == slot.id() }
            assertEquals(candidate.exercise(), revised.exercise())
            assertEquals(slot.target(), revised.target())
            swapped = true
            break
        }
        assertTrue("At least one compatible preview alternative was exercised", swapped)
        assertNull(execution())
        compose.onNodeWithText("Start this workout").performScrollTo().assertIsDisplayed()
        reviewCapture("gym-generated-start")
        click("Start this workout")
        await { execution()?.origin() == GymExecution.Origin.GENERATED }
        assertTrue(execution()!!.actualSets().isEmpty())
        assertNull(execution()!!.source())
        assertTrue(io { DevelopmentStore(application).gymLinks().isEmpty() })
    }

    @Test
    fun advancedTrainingPreferencesAreOptionalAndKeepSelectionsWhenCollapsed() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        install(
            largeDark = large,
            darkTheme = arguments.getString("part2Evidence") == "dark" || large,
        )
        click("Generate a workout")
        compose.onNodeWithText("Available time").performScrollTo()
        reviewCapture("gym-builder-choices")
        val advanced = compose.onNodeWithTag("gym-now-advanced-training-preferences")
        advanced.performScrollTo()
        advanced.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed")
        )
        compose.onNodeWithText("Effort guidance").assertDoesNotExist()
        compose.onNodeWithText("Training priority").assertDoesNotExist()
        compose.onNodeWithText("Review suggested workout").performScrollTo().assertIsEnabled()
        reviewCapture("gym-advanced-collapsed")

        advanced.performScrollTo().performClick()
        advanced.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded")
        )
        compose.onNodeWithText("RPE").performScrollTo().assertIsSelected()
        compose
            .onNodeWithText("RPE: Rate how demanding each set feels, on a 1–10 scale.")
            .performScrollTo()
            .assertIsDisplayed()
        compose
            .onNodeWithText(
                "RIR: Estimate how many more repetitions you could complete before stopping."
            )
            .performScrollTo()
            .assertIsDisplayed()
        click("RIR")
        compose.onNodeWithText("RIR").assertIsSelected()
        compose
            .onNodeWithText(
                "RIR: Estimate how many more repetitions you could complete before stopping."
            )
            .performScrollTo()
        reviewCapture("gym-advanced-effort")

        compose.onNodeWithText("Strength first").performScrollTo().assertIsSelected()
        click("Balanced")
        compose.onNodeWithText("Balanced").assertIsSelected()
        reviewCapture("gym-advanced-priority")
        advanced.performScrollTo().performClick()
        compose.onNodeWithText("RIR").assertDoesNotExist()
        click("Review suggested workout")
        await { model.state.value.generated != null }
        val suggestion = requireNotNull(model.state.value.generated)
        // The chosen RIR scale applies to every repetition-counted slot. Repetitions in reserve
        // cannot describe a timed hold, so timed slots (core added to short sessions in 0.25
        // Part 8G) keep RPE; GymWorkoutDefinition itself rejects RIR without repetitions.
        val targeted = suggestion.definition().slots().filter { it.target()?.effort() != null }
        val (counted, timed) = targeted.partition { it.exercise().measurement().usesReps() }
        assertTrue("A generated workout has repetition-counted slots", counted.isNotEmpty())
        counted.forEach {
            assertEquals(GymWorkoutDefinition.EffortScale.RIR, it.target()!!.effort()!!.scale())
        }
        timed.forEach {
            assertEquals(GymWorkoutDefinition.EffortScale.RPE, it.target()!!.effort()!!.scale())
        }
        assertTrue(suggestion.explanation().contains("balanced priority"))
    }

    @Test
    fun aGeneratedWorkoutIsReviewedStartedAndCanBeRepeatedAfterDiscarding() {
        install()
        repeat(2) {
            click("Generate a workout")
            click("Review suggested workout")
            await { model.state.value.generated != null }
            val suggestion = requireNotNull(model.state.value.generated)
            val scales =
                suggestion.definition().slots().mapNotNull { it.target()?.effort()?.scale() }
            assertEquals(setOf(GymWorkoutDefinition.EffortScale.RPE), scales.toSet())
            assertTrue(suggestion.explanation().contains("strength first priority"))
            assertNull(execution()?.completedSession())
            click("Start this workout")
            await { execution()?.origin() == GymExecution.Origin.GENERATED }
            assertTrue(execution()!!.slots().isNotEmpty())
            assertTrue(execution()!!.actualSets().isEmpty())
            assertNull(execution()!!.source())
            assertEquals("", model.state.value.form.repetitions)
            assertTrue(io { CoachingStore(application).strength().isEmpty() })
            compose.runOnIdle { model.discard() }
            await { execution()?.status() == GymExecution.Status.DISCARDED }
            click("Done")
            await { model.state.value.unfinished.isEmpty() }
        }
        assertNull(io { OlderGymBlocks.current(application) })
        assertTrue(io { DevelopmentStore(application).gymLinks().isEmpty() })
    }

    @Test
    fun builtFavouriteAndRepeatPreserveIntentionsWithoutCopyingActualEvidence() {
        install()
        click("Build my own workout")
        enter("Workout name", "Bench practice")
        click("Add exercise")
        compose.onNodeWithTag("exercise-search").performTextInput("bench press")
        click(requireNotNull(ExerciseCatalog.definition("bench-press")).exercise().name())
        // Keep the editor's three-set default. Targets remain separate from entered actuals.
        enter("Minimum repetitions", "5")
        enter("Maximum repetitions", "8")
        enter("Reference load · kg, optional", "80")
        click("Save exercise")
        await { model.state.value.builder.slots.size == 1 }
        click("Save as a favourite")
        await { model.state.value.favourites.size == 1 }
        val frozen = model.state.value.favourites.single()
        assertEquals("Bench practice", frozen.title())
        assertEquals(80.0, frozen.slots().single().target()!!.referenceLoadKg()!!, 0.0)
        click("Start this workout")
        await { execution()?.origin() == GymExecution.Origin.CUSTOM }
        assertTrue(execution()!!.actualSets().isEmpty())
        assertEquals("", model.state.value.form.kilograms)
        compose.runOnIdle {
            model.updateForm { it.copy(kilograms = "60", repetitions = "7", effort = "7") }
            model.saveSet()
        }
        await { execution()?.actualSets()?.size == 1 }
        click("Finish and save workout")
        compose.onNodeWithText("Finish early and save").performClick()
        await { execution()?.status() == GymExecution.Status.FINISHED }
        val firstActual = execution()!!.completedSession()
        click("Done")
        click("Favourite workouts")
        click("Start favourite")
        await { execution()?.origin() == GymExecution.Origin.FAVOURITE }
        assertEquals(frozen, execution()!!.prescription())
        assertEquals(frozen.id(), execution()!!.source()!!.id())
        assertTrue(execution()!!.actualSets().isEmpty())
        assertEquals("", model.state.value.form.kilograms)
        compose.runOnIdle { model.discard() }
        await { execution()?.status() == GymExecution.Status.DISCARDED }
        click("Done")
        click("Repeat previous workout")
        click("Repeat workout")
        await { execution()?.origin() == GymExecution.Origin.REPEATED }
        assertTrue(execution()!!.actualSets().isEmpty())
        assertEquals("bench-press", execution()!!.slots().single().exercise().id())
        assertNull(execution()!!.slots().single().target()?.referenceLoadKg())
        assertEquals("", model.state.value.form.kilograms)
        assertEquals(firstActual, io { CoachingStore(application).strength().single() })
        assertTrue(io { DevelopmentStore(application).gymLinks().isEmpty() })
    }

    @Test
    fun earlyFinishRequiresChoiceAndRetainsTheStartedProgrammeVersion() {
        val original = io { OlderGymBlocks.upgraded(application, programme(laterSession = true)) }
        install()
        click("Start planned workout")
        click("Start this session")
        await { execution()?.origin() == GymExecution.Origin.PLANNED }
        val executionId = execution()!!.id()
        assertTrue(execution()!!.actualSets().isEmpty())
        assertEquals("", model.state.value.form.kilograms)
        assertEquals(
            80.0,
            execution()!!.prescription()!!.slots().single().target()!!.referenceLoadKg()!!,
            0.0,
        )
        fun changeProgramme() = io {
            val programmes = SqliteStrengthProgrammingRepository(application)
            val next =
                StrengthProgrammeEditor.fewerSets(
                        original,
                        // The finished one can never be rewritten; a later one can.
                        "later-session",
                        LocalDate.now(),
                        Instant.now(),
                        emptySet(),
                    )
                    .proposed()
            programmes.activate(next, programmes.currentReference(), "next", emptyList())
        }
        // An open workout keeps the programme it started from.
        assertThrows(IllegalArgumentException::class.java) { changeProgramme() }
        assertEquals(1, io { OlderGymBlocks.current(application)!!.revision() })
        enter("Actual load · kg", "60")
        enter("Actual repetitions", "6")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 1 }
        click("Finish and save workout")
        compose.onNodeWithText("Finish this workout early?").assertIsDisplayed()
        assertTrue(io { CoachingStore(application).strength().isEmpty() })
        compose.onNodeWithText("Keep training").performClick()
        assertEquals(GymExecution.Status.ACTIVE, execution()!!.status())
        click("Finish and save workout")
        compose.onNodeWithText("Finish early and save").performClick()
        await { execution()?.status() == GymExecution.Status.FINISHED }
        assertTrue(execution()!!.partial())
        changeProgramme()
        val link = io { DevelopmentStore(application).gymLinks().getValue(executionId) }
        assertEquals("${original.id()}:v1", link.versionKey())
        assertEquals("bench-session", link.prescribedSessionId())
        assertEquals(
            original,
            io { SqliteStrengthProgrammingRepository(application).programme(original.id(), 1) },
        )
        assertEquals(2, io { OlderGymBlocks.current(application)!!.revision() })
        assertEquals(
            60.0,
            io {
                CoachingStore(application)
                    .strength()
                    .single()
                    .exercises()
                    .single()
                    .sets()
                    .single()
                    .kilograms()
            },
            0.0,
        )
    }

    @Test
    fun manualBaselineConfirmationSavesExistingValues() {
        val baseline =
            org.racedaydreams.domain.baseline.ManualBaselineInput(
                24.0,
                3.0,
                10.0,
                null,
                null,
                null,
                null,
                8,
            )
        var submitted: org.racedaydreams.domain.baseline.ManualBaselineInput? = null
        val dark =
            androidx.test.platform.app.InstrumentationRegistry.getArguments()
                .getString("part2Evidence") == "dark"
        compose.setContent {
            RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                Surface(Modifier.fillMaxSize()) {
                    SharedManualBaselineScreen(
                        CoachUiState(manualBaseline = baseline),
                        decimal = { it.toString() },
                        formatPaceSeconds = { it.toString() },
                        save = { submitted = it },
                        onDone = {},
                    )
                }
            }
        }
        val confirm = compose.onNodeWithText("Still accurate: confirm my details")
        confirm.performScrollTo().assertIsDisplayed().assertIsEnabled()
        compose.reviewRootCapture(application, "manual-baseline-confirmation")
        confirm.performClick()
        compose.runOnIdle { assertEquals(baseline, submitted) }
    }

    @Test
    fun explicitPausedRecoveryRetainsTimedActualsAndUnsubmittedFormAtLargeTextInDarkMode() {
        val retained = MemoryDrafts()
        install(retained, largeDark = true)
        click("Start open workout")
        await { execution()?.origin() == GymExecution.Origin.FREE }
        compose.runOnIdle {
            model.addExercise(requireNotNull(ExerciseCatalog.definition("plank")).exercise())
        }
        await { execution()?.slots()?.size == 1 }
        enter("Actual duration · seconds", "20")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose
            .onNodeWithText("Save actual set")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)
        await { execution()?.actualSets()?.size == 1 }
        enter("Actual duration · seconds", "25")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        val unsubmittedId = model.state.value.form.id
        click("Pause workout")
        await { execution()?.status() == GymExecution.Status.PAUSED }
        val original = execution()!!

        // A fresh feature ViewModel receives only Android-saveable draft values. It must not
        // silently adopt the old execution clock or count the unfinished stage as training.
        val nextHandle = compose.runOnIdle { retained.reopened() }
        compose.runOnIdle { shown.value = null }
        compose.waitForIdle()
        awaitReady()
        compose.runOnIdle {
            stores.last().clear()
            model = createModel(nextHandle)
            page.value = "hub"
            shown.value = model
        }
        awaitReady()
        assertNull(execution())
        assertEquals("25", model.state.value.form.seconds)
        assertEquals(unsubmittedId, model.state.value.form.id)
        assertTrue(io { CoachingStore(application).strength().isEmpty() })
        click("Review unfinished workout")
        await { execution()?.status() == GymExecution.Status.PAUSED }
        assertEquals(original.id(), execution()!!.id())
        assertEquals(original.activeMillis(), execution()!!.activeMillis())
        assertEquals(original.actualSets(), execution()!!.actualSets())
        assertEquals("25", model.state.value.form.seconds)
        compose.onNodeWithText("Actual duration · seconds").performScrollTo().assertIsNotEnabled()
        click("Resume workout")
        await { execution()?.status() == GymExecution.Status.ACTIVE }
        compose
            .onNodeWithText("Save actual set")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)
        await { execution()?.actualSets()?.size == 2 }
        assertEquals(
            listOf(20L, 25L),
            execution()!!.actualSets().map { it.actual().durationSeconds() },
        )
        assertEquals(2, execution()!!.actualSets().map { it.actual().id() }.distinct().size)
        click("Finish and save workout")
        await { execution()?.status() == GymExecution.Status.FINISHED }
        compose.onNodeWithText("Workout saved").performScrollTo().assertIsDisplayed()
        val saved = io {
            SqliteGymExecutionRepository(application).load(original.id())!!.execution()
        }
        assertEquals(execution()!!.actualSets(), saved.actualSets())
        assertTrue(saved.events().any { it.type() == GymExecution.EventType.RECOVERED_WITH_GAP })
        assertTrue(io { SqliteGymExecutionRepository(application).unfinished().isEmpty() })
    }

    @Test fun optionalRestAndPreparationPreserveActualsAcrossNavigation() = gymTools(false)

    @Test fun optionalRestAndPreparationRemainUsableAtDoubleTextInDarkMode() = gymTools(true)

    private fun gymTools(largeDark: Boolean) {
        install(largeDark = largeDark)
        click("Start open workout")
        await { execution() != null }
        click("Add exercise")
        compose.onNodeWithTag("exercise-search").performTextInput("bench press")
        click(requireNotNull(ExerciseCatalog.definition("bench-press")).exercise().name())
        await { execution()?.slots()?.size == 1 }
        assertTrue(execution()!!.actualSets().isEmpty())
        // UX26-001 restored preparation, so the collapsed heading now also names the suggestion
        // count ("Optional warm-up · 3 suggested ▾"); match its stable start.
        compose
            .onNodeWithText("Optional warm-up", substring = true)
            .performScrollTo()
            .performClick()
        // 0.26 Part 9E: the open warm-up card always states the analytics exclusion.
        compose
            .onNodeWithText(
                "Warm-up sets do not count towards working sets, PBs, volume or progression. Suggested loads are practice ideas, not completed lifts."
            )
            .performScrollTo()
            .assertIsDisplayed()
        click("Enter my own warm-up")
        assertTrue(model.state.value.form.warmUp)
        assertTrue(execution()!!.actualSets().isEmpty())
        enter("Actual load · kg", "20")
        enter("Actual repetitions", "5")
        click("Save actual set")
        await { execution()?.actualSets()?.size == 1 }
        assertTrue(execution()!!.actualSets().single().actual().warmUp())
        assertFalse(model.state.value.form.warmUp)
        val actuals = execution()!!.actualSets()
        click("Start rest timer")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.RUNNING
        }
        val trigger = model.state.value.restTimer!!.triggerId()
        // A second command while running observes the same deadline, never restarts it.
        compose.runOnIdle { model.restAction("start") }
        await { model.state.value.restTimer?.triggerId() == trigger }
        click("Pause rest")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.PAUSED
        }
        compose.onNodeWithText("Start rest timer").assertDoesNotExist()
        val paused = model.state.value.restTimer!!.remainingMillis()
        click("Add 30 seconds")
        await { model.state.value.restTimer!!.remainingMillis() == paused + 30_000 }
        click("Back to Gym now")
        click("Continue workout")
        assertEquals(paused + 30_000, model.state.value.restTimer!!.remainingMillis())
        click("Resume rest")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.RUNNING
        }
        click("Skip rest")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.SKIPPED
        }
        click("Reset rest")
        await {
            model.state.value.restTimer?.phase() ==
                org.racedaydreams.domain.strength.GymRestTimer.Phase.RUNNING
        }
        click("Timer settings ▾")
        compose
            .onNodeWithContentDescription("Show rest suggestions")
            .performScrollTo()
            .performClick()
        await { !model.state.value.restPreferences.suggestAfterSet() }
        compose
            .onNodeWithText("Default rest when the workout sets none")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(actuals, execution()!!.actualSets())
        assertTrue(io { CoachingStore(application).strength().isEmpty() })
    }

    private fun install(
        retained: MemoryDrafts = MemoryDrafts(),
        largeDark: Boolean = false,
        darkTheme: Boolean = largeDark,
    ) {
        compose.runOnIdle {
            model = createModel(retained)
            shown.value = model
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(density.density, if (largeDark) 2f else density.fontScale)
            ) {
                RaceDayTheme(darkTheme = darkTheme, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.STRENGTH) {
                        Surface(
                            Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            shown.value?.let { feature ->
                                when (page.value) {
                                    "hub" ->
                                        GymNowScreen(
                                            feature,
                                            { page.value = "workout" },
                                            { page.value = "builder" },
                                            {},
                                        )
                                    "builder" ->
                                        GymWorkoutBuilderScreen(
                                            feature,
                                            { page.value = "workout" },
                                            { page.value = "hub" },
                                        )
                                    "workout" -> GymWorkoutScreen(feature) { page.value = "hub" }
                                }
                            }
                        }
                    }
                }
            }
        }
        awaitReady()
    }

    private fun createModel(retained: MemoryDrafts): GymNowViewModel {
        val store = ViewModelStore()
        stores.add(store)
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GymNowViewModel(application, retained) as T
            }
        return ViewModelProvider(store, factory)[GymNowViewModel::class.java].also {
            models.add(it)
        }
    }

    /**
     * Visual-review capture rendered by Compose itself (no system screenshot service), written to
     * the app's files only when the review argument is supplied. Name gets the theme suffix.
     */
    private fun reviewCapture(name: String) {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val label = arguments.getString("part2Evidence") ?: return
        if (label !in setOf("light", "dark")) return
        val suffix = if (arguments.getString("largeText") == "true") "large" else label
        // Keep 200% evidence honest: dialogs take the device font scale, not the override.
        if (suffix == "large")
            check(application.resources.configuration.fontScale >= 1.5f) {
                "200% evidence requires the device font scale at 2.0 so dialogs scale too"
            }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        java.io.File(application.filesDir, "$name-$suffix.png").outputStream().use {
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun execution() = model.state.value.view?.accepted()?.execution()

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun enter(label: String, value: String) {
        compose.onNodeWithText(label).performScrollTo().performTextInput(value)
    }

    private fun awaitReady() = await { true }

    private fun await(condition: () -> Boolean) {
        try {
            compose.waitUntil(20_000) {
                !model.state.value.loading && !model.state.value.busy && condition()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            // Report what the screen model was doing, so an intermittent timeout can be explained.
            val state = model.state.value
            throw AssertionError(
                "Gym condition not met in 20 s: loading=${state.loading} busy=${state.busy} " +
                    "error=${state.error} notice=${state.notice} " +
                    "pending=${state.view?.pending() != null} form=${state.form} " +
                    "sets=${execution()?.actualSets()?.size} status=${execution()?.status()}" +
                    "\nroot=${runCatching { compose.onRoot().fetchSemanticsNode().boundsInRoot }.getOrNull()}" +
                    "\nsave=" +
                    runCatching {
                            compose
                                .onAllNodesWithText("Save actual set")
                                .fetchSemanticsNodes()
                                .joinToString { "${it.boundsInRoot} ${it.config}" }
                        }
                        .getOrNull() +
                    "\nfields=" +
                    runCatching {
                            compose
                                .onAllNodes(hasSetTextAction())
                                .fetchSemanticsNodes()
                                .joinToString { "${it.boundsInRoot} ${it.config}" }
                        }
                        .getOrNull(),
                timeout,
            )
        }
        assertNull("Real gym operation failed: ${model.state.value.error}", model.state.value.error)
    }

    private fun programme(laterSession: Boolean = false): GymProgramme {
        val today = LocalDate.now()
        return GymProgramme(
            "screen-programme",
            1,
            Instant.now(),
            "Athlete accepted retained prescription",
            GymProgramme.Settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(today.dayOfWeek),
                1,
                setOf("full gym"),
                45,
                GymProgramme.Effort.RPE,
            ),
            today,
            today.plusDays(41),
            listOfNotNull(
                    "bench-session" to today,
                    ("later-session" to today.plusDays(7)).takeIf { laterSession },
                )
                .map { (id, date) ->
                    GymProgramme.Session(
                        id,
                        date,
                        "Upper body",
                        listOf(
                            GymProgramme.Prescription(
                                "bench-press",
                                3,
                                5,
                                8,
                                null,
                                null,
                                6,
                                8,
                                120,
                                "Choose manageable actual load",
                                80.0,
                            )
                        ),
                        "Original prescription is retained when another version is accepted.",
                    )
                },
            emptyList(),
        )
    }

    private fun <T> io(block: () -> T): T = runBlocking(Dispatchers.IO) { block() }
}
