package org.racedaydreams.coach

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.SharedExerciseBrowseScreen
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthExercise

/**
 * Direct shared entry point, real production controls/artwork, and explicit native ID authority.
 */
@RunWith(AndroidJUnit4::class)
class SharedExerciseBrowseScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun preparationCatalogueCardsOpenTheirOwnGuideAndAnatomicalMap() {
        val ids =
            listOf(
                "a-march",
                "a-skip",
                "b-skip",
                "butt-kicks",
                "carioca",
                "ankling",
                "rowing-machine",
            )
        val item = mutableStateOf(ids.first())
        val openGuide = mutableStateOf(false)
        val darkLarge = mutableStateOf(false)
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(density.density, if (darkLarge.value) 2f else density.fontScale)
            ) {
                MaterialTheme(
                    colorScheme =
                        if (darkLarge.value) darkColorScheme() else MaterialTheme.colorScheme
                ) {
                    Surface(Modifier.fillMaxSize()) {
                        val id = item.value
                        val exercise = ExerciseCatalog.definition(id)!!.exercise()
                        key(id, openGuide.value, darkLarge.value) {
                            if (openGuide.value) {
                                Column(
                                    Modifier.fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        exercise.name(),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    TechniqueSection(id)
                                }
                            } else {
                                SharedExerciseBrowseScreen(
                                    state =
                                        CoachUiState(loading = false, exercises = listOf(exercise)),
                                    onCreateCustom = {},
                                    open = { selected ->
                                        if (selected == id) openGuide.value = true
                                    },
                                    thumbnail = { ExerciseLibraryThumbnail(it) },
                                    nextExerciseId = { "unused" },
                                )
                            }
                        }
                    }
                }
            }
        }
        for (id in ids) {
            compose.runOnIdle {
                item.value = id
                openGuide.value = false
            }
            val name = ExerciseCatalog.definition(id)!!.exercise().name()
            val library = compose.onNodeWithTag("exercise-browser-list")
            library.performScrollToNode(hasText("Explore all exercises"))
            compose.onNodeWithText("Explore all exercises").performClick()
            library.performScrollToNode(hasText(name))
            compose.onNodeWithText(name).assertIsDisplayed()
            compose.reviewRootCapture(context, "026-card-$id")
            compose.onNodeWithText(name).performClick()
            compose.onNodeWithText(name).assertIsDisplayed()
            compose.reviewRootCapture(context, "026-guide-$id")
            compose.onNodeWithText("Muscles worked").performScrollTo().assertIsDisplayed()
            if (id in setOf("carioca", "rowing-machine")) {
                compose.reviewRootCapture(context, "026-map-$id")
            }
        }
        compose.runOnIdle { darkLarge.value = true }
        compose.onNodeWithText("Rowing machine").assertIsDisplayed()
        compose.reviewRootCapture(context, "026-guide-rower-dark-200")
        compose.onNodeWithText("Muscles worked").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "026-map-rower-dark-200")
    }

    @Test
    fun preparationShowsTheRunningDrillAndExplicitRowerOption() {
        val strength = mutableStateOf(false)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val run = RunningPreparation.options(RunningPreparationContext(WorkoutCategory.INTERVALS))
        val lift =
            StrengthPreparation.options(
                StrengthPreparationContext(
                    listOf(
                        GymWorkoutDefinition.Slot(
                            "squat",
                            ExerciseCatalog.definition("goblet-squat")!!.exercise(),
                            null,
                            null,
                        )
                    ),
                    40,
                    GymProgramme.Experience.BEGINNER,
                    emptyList(),
                    java.time.Instant.EPOCH,
                    setOf(Equipment.ROWER),
                )
            )
        compose.setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    key(strength.value) {
                        val discipline =
                            if (strength.value) PreparationDiscipline.STRENGTH
                            else PreparationDiscipline.RUNNING
                        val progress =
                            androidx.compose.runtime.remember {
                                mutableStateOf(
                                    PreparationProgress(discipline, discipline.name)
                                        .choose(
                                            if (strength.value) PreparationLevel.STANDARD
                                            else PreparationLevel.EXTENDED
                                        )
                                )
                            }
                        Column(
                            Modifier.fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            PreparationSection(
                                if (strength.value) lift else run,
                                PreparationPreference.SHOW_STANDARD,
                                progress.value,
                                { progress.value = it },
                                if (strength.value) Tile.Strength else Tile.Planned,
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Optional preparation", substring = true).performClick()
        compose.onNodeWithText("A-skip", substring = true).performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "026-running-preparation")
        compose.runOnIdle { strength.value = true }
        compose.onNodeWithText("Optional preparation", substring = true).performClick()
        compose
            .onNodeWithText("Rowing machine", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.reviewRootCapture(context, "026-strength-preparation")
    }

    @Test
    fun darkLargeTextCustomDialogUsesHostIdentityOnlyAfterExplicitSave() {
        val identities = AtomicInteger()
        val saved = AtomicReference<StrengthExercise>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                MaterialTheme(colorScheme = darkColorScheme()) {
                    SharedExerciseBrowseScreen(
                        state = CoachUiState(loading = false),
                        onCreateCustom = { saved.set(it) },
                        open = {},
                        thumbnail = { ExerciseLibraryThumbnail(it) },
                        nextExerciseId = {
                            identities.incrementAndGet()
                            "host-chosen-exercise"
                        },
                    )
                }
            }
        }
        compose.runOnIdle {
            assertEquals(0, identities.get())
            assertNull(saved.get())
        }
        compose
            .onNodeWithContentDescription("Add custom exercise")
            .assertIsDisplayed()
            .performClick()
        compose.onNodeWithText("Exercise name").performTextInput("My exercise")
        compose.runOnIdle {
            assertEquals(0, identities.get())
            assertNull(saved.get())
        }
        compose.onNodeWithText("Save custom exercise").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, identities.get())
            assertEquals("host-chosen-exercise", saved.get().id())
            assertEquals("My exercise", saved.get().name())
            assertEquals(StrengthExercise.MeasurementProfile.LOAD_REPS, saved.get().measurement())
            assertFalse(saved.get().estimateOneRepMax())
        }
        compose.onNodeWithText("Custom exercise").assertDoesNotExist()
    }

    @Test
    fun compactStrengthHeaderCarriesTheSingleLibraryHeadingAndAddAction() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                MaterialTheme {
                    SharedExerciseBrowseScreen(
                        state = CoachUiState(loading = false),
                        onCreateCustom = {},
                        open = {},
                        thumbnail = { ExerciseLibraryThumbnail(it) },
                        nextExerciseId = { "unused" },
                    )
                }
            }
        }
        compose.onNodeWithTag("screen-header").assertIsDisplayed()
        compose
            .onAllNodes(hasText("Exercise Library") and isHeading())
            .assertCountEquals(1)
            .onFirst()
            .assertIsDisplayed()
        // Decorative glyph and eyebrow never replace the spoken add label.
        compose
            .onNode(hasAnyAncestor(hasTestTag("screen-header")) and hasClickAction())
            .assertContentDescriptionEquals("Add custom exercise")
            .assertHeightIsAtLeast(CoachSpace.Touch)
        compose
            .onNodeWithTag("exercise-browser-list")
            .performScrollToNode(hasText("A few useful starting points"))
        compose.onNode(hasText("A few useful starting points") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun classifiedCustomActionRemainsOwnedByHostWithoutCreatingAnUnclassifiedExercise() {
        val classified = AtomicInteger()
        compose.setContent {
            MaterialTheme {
                SharedExerciseBrowseScreen(
                    state = CoachUiState(loading = false),
                    onCreateCustom = { error("The classified flow must retain its metadata.") },
                    open = {},
                    thumbnail = { ExerciseLibraryThumbnail(it) },
                    nextExerciseId = {
                        error("Opening a classified form is not a saved exercise.")
                    },
                    onCreateClassifiedCustom = { classified.incrementAndGet() },
                )
            }
        }
        compose.onNodeWithContentDescription("Add custom exercise").performClick()
        compose.runOnIdle { assertEquals(1, classified.get()) }
        compose.onNodeWithText("Custom exercise").assertDoesNotExist()
    }
}
