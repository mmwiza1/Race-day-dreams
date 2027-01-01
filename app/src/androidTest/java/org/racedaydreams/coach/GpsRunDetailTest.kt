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
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.*
import org.racedaydreams.domain.recording.RunMetricsEngine

/**
 * A GPS-recorded run with a synthetic route, through the real recording store and detail screen.
 *
 * The page loads the run and its splits on background threads. As in the app, their results come
 * back on the main thread here. The default test dispatcher carries on in the background thread
 * instead, which now and then failed with "multithreaded access to SnapshotStateObserver" (REL-03).
 */
abstract class GpsRunDetailFixture {
    @OptIn(ExperimentalTestApi::class)
    @get:Rule
    val compose = createComposeRule(effectContext = StandardTestDispatcher())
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
        await("Distance splits")
    }

    /** Opens one analysis card by its name, as a tap does. */
    protected fun card(key: String) {
        compose.onNodeWithTag("analysis-tab-$key").performScrollTo().performClick()
        settle()
    }

    protected fun await(text: String) =
        compose.waitUntil(60_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    /** Runs a scroll that was asked for: with this dispatcher it only starts when the clock moves. */
    protected fun settle() {
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    /**
     * Scrolls until the whole node is on the screen. Compose's own `performScrollTo` asks again and
     * again until the page has moved; here a scroll waits for [settle], so it would never return.
     */
    protected fun SemanticsNodeInteraction.reach(): SemanticsNodeInteraction {
        val page = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        repeat(5) {
            val view = page.fetchSemanticsNode().boundsInRoot
            val node = fetchSemanticsNode()
            val start = node.positionInRoot.y
            val end = start + node.size.height
            val move =
                when {
                    start < view.top -> start - view.top
                    end > view.bottom -> minOf(end - view.bottom, start - view.top)
                    else -> return this
                }
            page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, move) }
            settle()
        }
        throw AssertionError("The page did not scroll to the node: ${fetchSemanticsNode()}")
    }

    protected fun top(text: String): Float =
        compose
            .onAllNodesWithText(text, substring = true)
            .fetchSemanticsNodes()
            .minOfOrNull { it.positionInRoot.y } ?: Float.NaN

    /** The page as consecutive screens, and how many screens down each part starts. */
    protected fun capture(name: String) {
        compose.waitForIdle()
        val page = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        val screen = page.fetchSemanticsNode().size.height
        val range = page.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        val total = (range.maxValue() + screen) / screen
        val parts =
            listOf(
                "Moving time",
                "Elapsed time",
                "Highest heart rate",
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
            settle()
        }
        page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -1_000_000f) }
        settle()
    }
}

/** UX26-006 on a GPS-recorded run with a route, splits, heart rate and one pause. */
@RunWith(AndroidJUnit4::class)
class GpsRunDetailTest : GpsRunDetailFixture() {
    @Test
    fun representativeRunIsCaptured() {
        show(record())
        capture("20-gps-run-detail")
    }

    @Test
    fun figuresComeFirstAndEverythingElseStaysReachable() {
        show(record())
        await("Distance splits")
        // Summary, then heart rate, then the first card, which is splits; moving and elapsed are both named.
        val order =
            listOf(
                "Moving time",
                "Elapsed time, including pauses",
                "Highest heart rate",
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
            section.reach().assertHeightIsAtLeast(48.dp).performClick()
            settle()
            section.assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded")
            )
            compose.onNodeWithText(content).reach().assertIsDisplayed()
        }
    }

    @Test
    fun largeDarkTextKeepsTheFiguresAndSections() {
        scale = 2f
        dark = true
        show(record())
        capture("21-gps-run-detail-200-dark")
        compose.onNodeWithTag("run-detail-manage").reach().assertIsDisplayed()
        compose.onNodeWithText("Manage and source").assertIsDisplayed()
        compose.onNodeWithText("Moving time").reach().assertIsDisplayed()
    }


    @Test
    fun aProfileSelectionCanBeInspectedAndClearedWithoutDragging() {
        show(record())
        card("ROUTE")
        await("Your recorded route")
        compose.onNodeWithTag("route-tint-PACE").assertIsSelected().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("route-markers").reach().performClick()
        settle()
        compose.onNodeWithTag("route-markers").assertIsOff()
        compose.onNodeWithTag("route-profile").reach().performSemanticsAction(
            SemanticsActions.SetProgress
        ) {
            it(2f)
        }
        settle()
        compose.onNodeWithTag("route-readout").reach().assertIsDisplayed()
        compose.onNodeWithText("Clear").reach().performClick()
        settle()
        compose.onNodeWithTag("route-readout").assertDoesNotExist()
        compose.onNodeWithTag("route-tint-HEART_RATE").reach().performClick()
        settle()
        compose.onNodeWithText("Heart rate by distance").reach().assertIsDisplayed()
        compose.onNodeWithTag("route-tint-PLAIN").reach().performClick()
        settle()
        compose.onNodeWithTag("route-profile").assertDoesNotExist()
        compose.onNodeWithTag("recorded-route").reach().assertIsDisplayed()
    }

    @Test
    fun darkRouteAtDoubleTextKeepsModesAndStoryReachable() {
        dark = true
        scale = 2f
        show(record())
        card("ROUTE")
        await("Your recorded route")
        compose.onNodeWithTag("route-tint-HEART_RATE").reach().assertIsDisplayed()
        compose.onNodeWithTag("route-profile").reach().assertIsDisplayed()
        compose.onNodeWithText("Route story").reach().assertIsDisplayed()
    }
}
