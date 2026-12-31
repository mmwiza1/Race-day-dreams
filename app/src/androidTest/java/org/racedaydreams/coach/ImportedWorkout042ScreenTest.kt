package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.health.*
import org.racedaydreams.coach.strength.GymAnalysis
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.domain.health.HealthAccess

/**
 * 0.42: imported gym workouts at every text size, on a narrow phone and on a tablet. The workout is
 * invented. Pictures go to the app's files for review.
 */
@RunWith(AndroidJUnit4::class)
class ImportedWorkout042ScreenTest {
    @get:Rule val compose = createComposeRule()

    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)
    private var narrow by mutableStateOf(false)
    private var tablet by mutableStateOf(false)
    private var density = 1f

    private val start = Instant.parse("2026-12-28T18:00:00Z")
    private val answers = mutableListOf<ImportedAnswers>()

    private fun workout(
        name: String,
        kind: ImportedKind = ImportedKind.CIRCUIT,
        measures: WorkoutMeasures = WorkoutMeasures.NONE,
    ) =
        ImportedWorkout(
            ImportedWorkouts.id("hc", name),
            "hc",
            name,
            "com.sec.android.app.shealth",
            "Example Watch",
            kind,
            "10",
            null,
            start,
            start.plusSeconds(3_300),
            0,
            measures,
        )

    private val full =
        workout(
            "full",
            measures =
                WorkoutMeasures(
                    3_000,
                    310.0,
                    405.0,
                    128.0,
                    163.0,
                    null,
                    (0..110).map { HeartSample(it * 30, 105 + (it * 7) % 55) },
                    listOf(SourcePart("Squat", 60, 300, 12), SourcePart("Rest", 301, 420)),
                ),
        )

    private fun session(item: ImportedWorkout) =
        StrengthSession(
            item.id,
            item.start,
            ZoneOffset.UTC,
            Duration.ofSeconds(item.seconds),
            null,
            "",
            emptyList(),
        )

    private fun actions() =
        ImportedWorkoutActions(
            { _, answer -> answers += answer },
            {},
            { _, _ -> },
            {},
            { it.toString() },
            { "${it / 1000} km" },
        )

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            val real = LocalDensity.current
            val wide = real.density * compose.onRootWidth(real.density) / 1280f
            density = if (tablet) wide else real.density
            CompositionLocalProvider(LocalDensity provides Density(density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(
                        if (narrow) Modifier.width(320.dp) else Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        content()
                    }
                }
            }
        }

    /** The screen's width in dp, from the device itself. */
    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onRootWidth(density: Float) =
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .resources
            .displayMetrics
            .widthPixels / density

    /** Every look is readable: nothing cut off, and everything to press is large enough. */
    private fun everyLook(name: String) {
        fun look(suffix: String) {
            compose.waitForIdle()
            readable("$name-$suffix")
            val app = ApplicationProvider.getApplicationContext<android.content.Context>()
            val folder = requireNotNull(app.getExternalFilesDir(null))
            val file = File(folder, "imported-$name-$suffix.png")
            file.outputStream().use {
                compose
                    .onRoot()
                    .captureToImage()
                    .asAndroidBitmap()
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            // OUT-08: these go with the release check's own screenshots.
            if (name != "bare" && suffix in setOf("light", "dark", "large")) keep(file)
        }
        look("light")
        dark = true
        look("dark")
        dark = false
        scale = 2f
        look("large")
        narrow = true
        look("narrow-large")
        scale = 1f
        look("narrow")
        narrow = false
        tablet = true
        look("tablet")
        tablet = false
    }

    /** The test shell can write where the check collects; an app's own files go with the app. */
    private fun keep(file: File) {
        val automation =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        fun shell(command: String) =
            automation.executeShellCommand(command).use {
                java.io.FileInputStream(it.fileDescriptor).use { stream -> stream.readBytes() }
            }
        val shared = File("/data/local/tmp/racedaydreams-screenshots", file.name)
        shell("mkdir -p ${shared.parent}")
        shell("cp ${file.absolutePath} ${shared.path}")
    }

    private fun readable(look: String) {
        for (node in compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()) {
            val said =
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text } +
                    node.config
                        .getOrNull(SemanticsProperties.ContentDescription)
                        .orEmpty()
                        .joinToString()
            assertTrue("$look: something to press has no name", said.isNotBlank())
            assertTrue(
                "$look: $said is ${node.touchBoundsInRoot.height / density} dp high",
                node.touchBoundsInRoot.height / density >= 47.5f ||
                    // Partly scrolled out of view.
                    node.boundsInRoot.height < node.size.height,
            )
        }
        val texts =
            compose.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                useUnmergedTree = true,
            )
        for (node in texts.fetchSemanticsNodes()) {
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            for (text in results) assertFalse(
                "$look: \"${text.layoutInput.text}\" is cut off",
                cut(text),
            )
        }
    }

    /**
     * Not hasVisualOverflow: it compares the text with the width it might have used, so every short
     * text beside free space counts as too wide.
     */
    private fun cut(text: TextLayoutResult): Boolean {
        val lines = 0 until text.lineCount
        return text.multiParagraph.didExceedMaxLines ||
            text.didOverflowHeight ||
            text.getLineEnd(lines.last) < text.layoutInput.text.length ||
            lines.any {
                text.isLineEllipsized(it) ||
                    text.getLineRight(it) - text.getLineLeft(it) > text.size.width + 1
            }
    }

    @Test
    fun aMeasuredWorkoutIsReadableAtEverySize() {
        show {
            CoachPage {
                ImportedWorkoutSection(CoachUiState(loading = false), full, session(full), actions())
                GymAnalysis(session(full), full.measures, MassUnit.KG)
            }
        }
        compose.onNodeWithText("Active calories").assertExists()
        compose.onNodeWithText("Total calories").assertExists()
        compose.onNodeWithText("Distance").assertDoesNotExist()
        everyLook("measured")
        tablet = true
        compose.waitForIdle()
        val button = compose.onNodeWithTag("import-details").fetchSemanticsNode().boundsInRoot
        assertTrue("${button.width / density} dp", button.width / density <= 840)
        assertTrue("It stands in the middle", button.left / density > 150)
    }

    @Test
    fun aWorkoutWithoutReadingsSaysSoAndCanBeDescribed() {
        val bare = workout("bare")
        show {
            CoachPage {
                ImportedWorkoutSection(CoachUiState(loading = false), bare, session(bare), actions())
            }
        }
        compose.onNodeWithText("No heart rate or calories", substring = true).assertExists()
        compose.onNodeWithText("0 kcal", substring = true).assertDoesNotExist()
        everyLook("bare")
        compose.onNodeWithText("Type, place and more").performScrollTo().performClick()
        compose.onNodeWithText("Upper body").performScrollTo().performClick()
        assertEquals(WorkoutFocus.UPPER, answers.single().focus)
        everyLook("bare-open")
        compose.onNodeWithTag("import-remove").performScrollTo().performClick()
        compose.onNodeWithText("Take out").performClick()
        assertTrue(answers.last().removed)
    }

    @Test
    fun questionsAndSettingsAreReadableAtEverySize() {
        val twin = workout("twin", ImportedKind.STRENGTH)
        val unknown = workout("unknown", ImportedKind.OTHER)
        val state =
            GymImportState(
                loaded = true,
                available = true,
                on = true,
                access = HealthAccess.ALLOWED,
                measures =
                    mapOf(
                        WorkoutMeasures.Kind.HEART_RATE to HealthAccess.ALLOWED,
                        WorkoutMeasures.Kind.TOTAL_CALORIES to HealthAccess.NOT_ALLOWED,
                    ),
                workouts = listOf(twin, unknown),
                questions =
                    listOf(TwinQuestion(twin.id, WorkoutTwin(WorkoutTwin.Kind.STRENGTH, "own"))),
            )
        show {
            CoachPage {
                GymImportPanel(
                    GymImportActions(state, {}, {}, {}) { _, answer -> answers += answer },
                    "Health Connect",
                    false,
                    {},
                    { it.toString() },
                    { it.toString() },
                )
            }
        }
        everyLook("settings")
        // Two similar buttons are told apart by the workout they are about.
        compose
            .onNodeWithContentDescription("Same workout, Strength training", substring = true)
            .performScrollTo()
            .performClick()
        assertEquals(WorkoutTwin.Kind.STRENGTH, answers.single().sameAs?.kind)
        compose
            .onNodeWithContentDescription("Not gym training", substring = true)
            .performScrollTo()
            .performClick()
        assertTrue(answers.last().removed)
    }

    /** C1-08: lists and calendar keep a readable column too. */
    @Test
    fun aWideListStaysInAReadableColumn() {
        tablet = true
        show {
            androidx.compose.foundation.layout.Column(
                Modifier.readableWidth().testTag("column")
            ) {
                androidx.compose.material3.Text("One line")
            }
        }
        val column = compose.onNodeWithTag("column").fetchSemanticsNode().boundsInRoot
        assertEquals(840f, column.width / density, 2f)
    }
}
