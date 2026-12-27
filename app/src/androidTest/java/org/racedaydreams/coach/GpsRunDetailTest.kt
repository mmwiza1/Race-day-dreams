package org.racedaydreams.coach

import androidx.compose.ui.semantics.SemanticsProperties
import android.app.Application
import android.graphics.Bitmap
import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Duration
import java.time.Instant
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.*
import org.racedaydreams.domain.recording.RunMetricsEngine

/** A GPS-recorded run with a synthetic route, through the real recording store and detail screen. */
abstract class GpsRunDetailFixture(effects: CoroutineContext) {
    @OptIn(ExperimentalTestApi::class)
    @get:Rule
    val compose = createComposeRule(effectContext = effects)
    protected val application = ApplicationProvider.getApplicationContext<Application>()
    protected val instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val models = ViewModelStore()
    protected var scale by mutableFloatStateOf(1f)
    protected var dark by mutableStateOf(false)
    protected var state by mutableStateOf(CoachUiState(loading = false))

    @Before fun clear() = SqliteUserPreferencesRepository(application).clear()

    @After
    fun close() {
        instrumentation.runOnMainSync { models.clear() }
        SqliteUserPreferencesRepository(application).clear()
    }

    /** 3.2 km round a loop at a changing pace, with a two-minute stop after 1.5 km. */
    protected fun record(): String {
        val start = Instant.parse("2026-11-15T09:00:00Z")
        val engine = RunMetricsEngine(0, start)
        var metres = 0.0
        var time = 0L
        fun wall() = start.plusMillis(time)
        while (metres < 3200) {
            if (time == 500_000L) {
                engine.pause(time, wall())
                time += 120_000
                engine.resume(time, wall())
            }
            val angle = 2 * Math.PI * metres / 1600
            engine.heartRate(138 + metres / 160, time)
            engine.accept(
                RunMetricsEngine.Fix(
                    wall(),
                    time,
                    0.0022 * Math.sin(angle),
                    0.0022 * (1 - Math.cos(angle)) * 1.04,
                    4.0,
                    20 + 6 * Math.sin(angle),
                    3.0,
                    3.0,
                )
            )
            time += 1000
            metres += 2.9 + 0.3 * Math.sin(metres / 500)
        }
        val store = RecordingStore(application)
        store.start("gps-detail", start, 0)
        store.flush("gps-detail", engine.points(), engine.events(), 0, 0, time - 1000, "ACTIVE")
        return store.finish(store.unfinished()!!, null)
    }

    protected fun show(id: String) {
        lateinit var model: CoachViewModel
        instrumentation.runOnMainSync {
            model = CoachViewModel(application, SavedStateHandle())
            models.put("detail", model)
        }
        state = CoachUiState(loading = false, activities = FeatureStore(application).activities())
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(Modifier.fillMaxSize().testTag("shot")) {
                        ActivityDetailScreen(state, model, id)
                    }
                }
            }
        }
        await("Your recorded route")
    }

    protected fun await(text: String) =
        compose.waitUntil(60_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    protected fun top(text: String): Float =
        compose
            .onAllNodesWithText(text, substring = true)
            .fetchSemanticsNodes()
            .minOfOrNull { it.positionInRoot.y } ?: Float.NaN

    /** The page as consecutive screens, and how many screens down each part starts. */
    protected fun capture(name: String) {
        compose.waitForIdle()
        val page = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy))
        val screen = page.fetchSemanticsNode().size.height
        val range = page.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        val total = (range.maxValue() + screen) / screen
        val parts =
            listOf(
                "Moving time",
                "Elapsed time",
                "Recorded heart rate",
                "Your recorded route",
                "Distance splits",
                "Shoe and your notes",
                "Technical data source",
            )
        val report =
            "screens=%.1f ".format(total) +
                parts.joinToString(" ") { "[$it]=%.2f".format(top(it) / screen) }
        instrumentation.sendStatus(0, Bundle().apply { putString("detail-$name", report) })
        val folder =
            File(application.getExternalFilesDir(null), "user-experience-0.29").apply { mkdirs() }
        for (index in 0 until Math.ceil(total.toDouble()).toInt()) {
            File(folder, "$name-$index.png").outputStream().use {
                compose
                    .onNodeWithTag("shot")
                    .captureToImage()
                    .asAndroidBitmap()
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, screen.toFloat()) }
            compose.waitForIdle()
        }
        page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -1_000_000f) }
        compose.waitForIdle()
    }
}

/** UX26-006 on a GPS-recorded run with a route, splits, heart rate and one pause. */
@RunWith(AndroidJUnit4::class)
class GpsRunDetailTest : GpsRunDetailFixture(EmptyCoroutineContext) {
    @Test
    fun representativeRunIsCaptured() {
        show(record())
        capture("20-gps-run-detail")
    }

    @Test
    fun figuresComeFirstAndEverythingElseStaysReachable() {
        show(record())
        await("Distance splits")
        // Summary, then heart rate, then route, then splits; moving and elapsed are both named.
        val order =
            listOf(
                "Moving time",
                "Elapsed time, including pauses",
                "Recorded heart rate",
                "Your recorded route",
                "Distance splits",
                "Compare and look back",
                "Shoe and your notes",
                "Manage and source",
            )
        val tops = order.map(::top)
        assertEquals(order.zip(tops).toString(), tops.sorted(), tops)
        val screen = compose.onNodeWithTag("shot").fetchSemanticsNode().size.height
        assertTrue("The essential figures are not on the first screen", tops[1] < screen)
        compose.onAllNodesWithText("Tap a split", substring = true).assertCountEquals(1)
        for ((tag, content) in
            listOf(
                "run-detail-notes" to "Change shoe assignment",
                "run-detail-manage" to "Correct distance or time",
            )) {
            val section = compose.onNodeWithTag(tag)
            section.assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed")
            )
            section.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            compose.onAllNodesWithText(content).assertCountEquals(0)
            section.performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            section.assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded")
            )
            compose.onNodeWithText(content).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun largeDarkTextKeepsTheFiguresAndSections() {
        scale = 2f
        dark = true
        show(record())
        capture("21-gps-run-detail-200-dark")
        compose.onNodeWithTag("run-detail-manage").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Manage and source").assertIsDisplayed()
        compose.onNodeWithText("Moving time").performScrollTo().assertIsDisplayed()
    }
}

/**
 * The page loads the run and its splits on background threads. As in the app, their results come
 * back on the main thread here; the default test dispatcher would carry on in the background thread.
 * Scrolls run one step late with this dispatcher, so tests that scroll stay in the class above.
 */
@RunWith(AndroidJUnit4::class)
class GpsRunCorrectionTest : GpsRunDetailFixture(StandardTestDispatcher()) {
    @Test
    fun aCorrectedRunShowsItsNewFiguresWithoutTheOldSplits() {
        val id = record()
        show(id)
        compose.onAllNodesWithText("Tap a split", substring = true).assertCountEquals(1)
        FeatureStore(application)
            .activityRepository()
            .correctRun(id, 4000.0, Duration.ofSeconds(1100))
        val corrected = FeatureStore(application).activities()
        compose.runOnIdle { state = state.copy(activities = corrected) }
        compose.waitUntil(60_000) {
            compose
                .onAllNodesWithTag("route-distance-corrected")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onAllNodesWithText("Tap a split", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Fastest complete km", substring = true).assertCountEquals(0)
        val words =
            compose
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), true)
                .fetchSemanticsNodes()
                .flatMap { it.config[SemanticsProperties.Text] }
                .map { it.text }
        assertTrue(words.toString(), words.any { Regex("4\\.0( ?km)?").matches(it) })
        assertTrue(words.toString(), words.any { "18:20" in it })
        // The measured distance may not appear as this run's distance anywhere.
        assertTrue(words.toString(), words.none { Regex("(^|\\D)3\\.1( ?km|$)").containsMatchIn(it) })
    }
}
