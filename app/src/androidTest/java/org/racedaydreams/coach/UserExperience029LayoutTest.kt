package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.SharedExerciseBrowseScreen
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.PlanFeasibility
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.ExerciseCatalog

/**
 * 0.29 layouts at the sizes people use: words stay whole, controls are at least 48 dp and named,
 * and the evidence images are captured from the same rendering that is asserted. Synthetic data.
 */
@RunWith(AndroidJUnit4::class)
class UserExperience029LayoutTest {
    @get:Rule val compose = createComposeRule()

    private var scale by mutableStateOf(1f)
    private var dark by mutableStateOf(false)
    private var width by mutableStateOf(360)

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(Modifier.width(width.dp).testTag("shot")) { content() }
                }
            }
        }

    private fun look(size: Float, darkTheme: Boolean = false, columns: Int = 360) {
        compose.runOnIdle {
            scale = size
            dark = darkTheme
            width = columns
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = compose.onNodeWithTag("shot").captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "user-experience-0.29").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** Every rendered line ends at a space, a hyphen or the end of the text. */
    private fun assertWordsWhole() {
        val nodes =
            compose
                .onAllNodes(
                    SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                    useUnmergedTree = true,
                )
                .fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty())
        for (node in nodes) {
            val results = mutableListOf<TextLayoutResult>()
            compose.runOnUiThread {
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            }
            val layout = results.firstOrNull() ?: continue
            val text = layout.layoutInput.text.text
            for (line in 0 until layout.lineCount - 1) {
                val end = layout.getLineEnd(line)
                if (end in 1 until text.length)
                    assertTrue(
                        "\"$text\" splits a word at $end (width $width, text ×$scale)",
                        !text[end - 1].isLetterOrDigit() || !text[end].isLetterOrDigit(),
                    )
            }
        }
    }

    /** Controls a person can tap are at least 48 dp each way and announced with a role. */
    private fun assertTouchable(node: SemanticsNodeInteraction) {
        node.assertTouchHeightIsAtLeast(48.dp).assertTouchWidthIsAtLeast(48.dp)
        assertTrue(node.fetchSemanticsNode().config.contains(SemanticsProperties.Role))
    }

    private fun SemanticsNodeInteraction.assertTouchHeightIsAtLeast(minimum: androidx.compose.ui.unit.Dp) =
        apply {
            val node = fetchSemanticsNode()
            val height = with(node.layoutInfo.density) { node.touchBoundsInRoot.height.toDp() }
            assertTrue("height $height", height >= minimum - 0.5.dp)
        }

    private fun SemanticsNodeInteraction.assertTouchWidthIsAtLeast(minimum: androidx.compose.ui.unit.Dp) =
        apply {
            val node = fetchSemanticsNode()
            val wide = with(node.layoutInfo.density) { node.touchBoundsInRoot.width.toDp() }
            assertTrue("width $wide", wide >= minimum - 0.5.dp)
        }

    @Test
    fun strengthFiguresAndActionsKeepWordsWholeAtEverySize() {
        show {
            Column(Modifier.padding(16.dp)) {
                ScreenHero(
                    Discipline.STRENGTH,
                    Glyph.DUMBBELL,
                    "Strength training",
                    "Strength",
                    "Start a workout or log one you've done.",
                    "Gym now" to {},
                    listOf("Log a past workout" to {}, "Gym programme" to {}, "Exercises" to {}),
                )
                StatRow(
                    listOf(Stat("Workouts recorded", "12"), Stat("Exercises with a PB, 28 days", "3"))
                )
                QuickStartTiles(
                    listOf(
                        QuickStart("Start unplanned workout", Glyph.DUMBBELL, Discipline.STRENGTH) {},
                        QuickStart("Bouldering", Glyph.PEAK, Discipline.BOULDERING) {},
                    )
                )
            }
        }
        for (columns in listOf(320, 360, 411)) for (size in listOf(1f, 1.3f, 1.6f, 2f)) {
            look(size, columns = columns)
            assertWordsWhole()
        }
        look(1.3f)
        capture("07-strength-hero-130-text")
        for (label in listOf("Log a past workout", "Gym programme", "Exercises", "Bouldering"))
            assertTouchable(compose.onNodeWithText(label))
    }

    @Test
    fun aMistypedSearchShowsSimilarNamesAndSaysSo() {
        show {
            SharedExerciseBrowseScreen(
                state = CoachUiState(loading = false, exercises = ExerciseCatalog.exercises()),
                onCreateCustom = {},
                open = {},
                thumbnail = { ExerciseLibraryThumbnail(it) },
                nextExerciseId = { "unused" },
            )
        }
        look(1f, columns = 411)
        compose.onNodeWithTag("exercise-search").performTextInput("squatt")
        compose.onNodeWithTag("exercise-search").performImeAction()
        compose.waitForIdle()
        compose.onNodeWithTag("exercise-search").assertIsNotFocused()
        compose
            .onNodeWithTag("exercise-browser-list")
            .performScrollToNode(hasText("Nothing is spelled exactly like that", substring = true))
        compose.onNodeWithText("similar exercises", substring = true).assertExists()
        capture("08-library-similar-names")
        compose.onNodeWithTag("exercise-search").performTextReplacement("goblet squat")
        compose.waitForIdle()
        compose
            .onNodeWithTag("exercise-browser-list")
            .performScrollToNode(hasText("matching exercise", substring = true))
        compose.onNodeWithText("Nothing is spelled", substring = true).assertDoesNotExist()
    }

    @Test
    fun aMobilityGuideOpensWithItsPictureNameAndPlainSummary() {
        show { Guide("pigeon-stretch") }
        look(1f, columns = 411)
        compose.onNodeWithText("Mobility exercise", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithText("Strength exercise", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Fold over a bent front leg", substring = true).assertExists()
        capture("10-mobility-guide-overview")
        look(1f, darkTheme = true, columns = 411)
        capture("11-mobility-guide-overview-dark")
        compose.onNodeWithText("Steps, muscles and tips").performScrollTo().performClick()
        compose.onNodeWithText("Muscles worked").assertExists()
    }

    @Composable
    private fun Guide(id: String) =
        SharedExerciseDetail(
            state = CoachUiState(loading = false, exercises = ExerciseCatalog.exercises()),
            id = id,
            onExerciseChoice = { _, _, _ -> },
            onExclusion = { _, _ -> },
            onSaveExercise = {},
            onDeleteHistorical = {},
            source = {},
            formatDate = ::friendlyDate,
            formatNumber = ::decimal,
            displaySet = org.racedaydreams.domain.strength.StrengthMeasurements::display,
            technique = { TechniqueSection(it) },
            illustration = { exercise ->
                exerciseArtwork(exercise)?.let { art -> { IllustratedMovement(art) } }
            },
        )

    @Test
    fun readinessCheckNamesTheLimitTheReasonsAndTheChoices() {
        var acknowledged = false
        show {
            Column(Modifier.padding(16.dp)) {
                PlanFeasibilityCard(
                    PlanFeasibility.Assessment(
                        PlanFeasibility.Level.NOT_SUPPORTED,
                        "This race is too soon for a full build-up",
                        listOf("Your longest recent run is 5 km."),
                        listOf("Choose a later race", "Choose a shorter distance"),
                    ),
                    editGoal = {},
                    acknowledge = { acknowledged = true },
                )
            }
        }
        look(1f)
        capture("12-race-readiness")
        look(2f)
        assertWordsWhole()
        capture("13-race-readiness-200-text")
        compose.onNodeWithText("Got it, hide this on Home").performClick()
        assertTrue(acknowledged)
    }

    @Test
    fun deniedLocationIsExplainedWithEveryWayForward() {
        val pressed = mutableListOf<String>()
        show {
            Column(Modifier.padding(16.dp)) {
                LocationPermissionNotice(
                    { pressed += "grant" },
                    { pressed += "settings" },
                    { pressed += "treadmill" },
                    { pressed += "dismiss" },
                )
            }
        }
        look(1f)
        capture("14-location-off")
        for (label in
            listOf("Allow location", "Open app settings", "Log an indoor run instead", "Not now")) {
            assertTouchable(compose.onNodeWithText(label))
            compose.onNodeWithText(label).performClick()
        }
        assertEquals(listOf("grant", "settings", "treadmill", "dismiss"), pressed)
        look(2f)
        assertWordsWhole()
    }

    @Test
    fun aBeginnerSeesOneWarmUpChoiceInsteadOfThreeIdenticalOnes() {
        val options =
            RunningPreparation.options(
                RunningPreparationContext(
                    WorkoutCategory.EASY_RUN,
                    listOf(
                        WorkoutSegment(
                            WorkoutSegment.Kind.WARM_UP,
                            null,
                            java.time.Duration.ofMinutes(5),
                            null,
                            null,
                            null,
                            null,
                            "Warm up",
                        )
                    ),
                    runner = RunnerStatus.BEGINNER,
                )
            )
        show {
            var progress by remember {
                mutableStateOf(PreparationProgress(PreparationDiscipline.RUNNING, "ux029"))
            }
            Column(Modifier.padding(16.dp)) {
                PreparationSection(
                    options,
                    PreparationPreference.SHOW_STANDARD,
                    progress,
                    { progress = it },
                    Tile.Planned,
                )
            }
        }
        look(1f)
        compose.onAllNodes(hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Optional preparation · Short warm-up", substring = true).assertExists()
        compose.onNode(hasText("Short warm-up", substring = true) and isSelectable()).assertIsSelected()
        for (label in listOf("Quick ·", "Standard ·", "Extended ·"))
            compose.onNodeWithText(label, substring = true).assertDoesNotExist()
        assertTouchable(compose.onNodeWithText("Skip"))
        capture("15-beginner-warm-up")
        look(1.6f, darkTheme = true)
        assertWordsWhole()
        capture("16-beginner-warm-up-large-dark")
    }

    @Test
    fun weeklyTilesStackInsteadOfSplittingWords() {
        val now = Instant.now()
        val bench = requireNotNull(ExerciseCatalog.definition("bench-press")).exercise()
        fun gym(id: String) =
            org.racedaydreams.domain.strength.StrengthSession(
                id,
                now,
                java.time.ZoneOffset.UTC,
                java.time.Duration.ofMinutes(45),
                null,
                "",
                listOf(
                    org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                        bench,
                        listOf(
                            org.racedaydreams.domain.strength.StrengthSession.SetEntry(
                                "s-$id",
                                6,
                                60.0,
                                7.0,
                                false,
                                null,
                                null,
                            )
                        ),
                    )
                ),
            )
        val climb =
            org.racedaydreams.domain.climbing.ClimbingSession(
                "climb",
                now,
                java.time.ZoneOffset.UTC,
                3600,
                "Local wall",
                "",
                emptyList(),
            )
        val state = 
            CoachUiState(
                loading = false,
                primaryFocus = org.racedaydreams.domain.settings.PrimaryFocus.HYBRID,
                strengthSessions = listOf(gym("a"), gym("b")),
            )
        show {
            Surface(Modifier.fillMaxSize()) {
                SharedProgressDashboard(
                    state,
                    androidHomePresentation(state),
                    { it.atZone(ZoneId.systemDefault()).toLocalDate() },
                    ProgressLink.entries.toList(),
                    {},
                    now,
                    {},
                    climbing = listOf(climb),
                    openBouldering = {},
                ) {}
            }
        }
        for ((columns, size) in listOf(411 to 1f, 360 to 1.3f, 320 to 1f, 360 to 2f)) {
            look(size, darkTheme = columns == 411, columns = columns)
            compose.onNodeWithTag("progress-hybrid-summary").performScrollTo()
            assertWordsWhole()
            if (columns == 411) capture("17-progress-week-dark")
            if (columns == 360 && size == 1.3f) capture("18-progress-week-130-text")
        }
    }
}
