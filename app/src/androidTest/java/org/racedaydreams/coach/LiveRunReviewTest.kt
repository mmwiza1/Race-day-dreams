package org.racedaydreams.coach

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.DisciplineAppearance
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.RecordingStore
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.execution.WorkoutExecutionEngine
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.settings.ColourDiscipline

/**
 * Owner visual review of the live running computer with realistic recordings: a free run, an
 * interval session mid-repetition, the paused state, the recorded route and finish approval.
 */
@RunWith(AndroidJUnit4::class)
class LiveRunReviewTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun clearRecording() {
        RecordingStore(context).unfinished()?.let {
            RecordingStore(context).discardUnfinished(it.id)
        }
    }

    @Test
    fun liveRunningComputerShowsRecordingPausedRouteAndFinishStates() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val dark = arguments.getString("part2Evidence") == "dark"
        val large = arguments.getString("largeText") == "true"
        // An irregular park loop of about 3.4 km, recorded at 3.2 m/s with a fix every 5 s.
        val start = Instant.parse("2026-11-29T07:30:00Z")
        val engine = RunMetricsEngine(0, start)
        val fixes = 204
        for (i in 0..fixes) {
            val theta = 2 * PI * i / 216.0
            val radius = 520.0 * (1 + 0.22 * sin(3 * theta) + 0.08 * cos(5 * theta))
            val north = radius * sin(theta)
            val east = radius * 1.35 * cos(theta)
            engine.accept(
                RunMetricsEngine.Fix(
                    start.plusSeconds(i * 5L),
                    i * 5000L,
                    51.5 + north / 111_320.0,
                    -0.1 + east / 69_220.0,
                    4.0,
                    null,
                    null,
                    3.2,
                )
            )
        }
        val store = RecordingStore(context)
        store.unfinished()?.let { store.discardUnfinished(it.id) }
        store.start("review-live-run", start, 0)
        store.flush(
            "review-live-run",
            engine.points().toList(),
            engine.events(),
            0,
            0,
            fixes * 5000L,
            "ACTIVE",
        )
        val recorded = engine.status(fixes * 5000L)
        val metres = recorded.metres()
        val elapsed = fixes * 5000L + 42_000
        val active = fixes * 5000L
        val running = RunMetricsEngine.Status(metres, elapsed, active, 312.0, "GPS ready", false)
        // 1.5 km warm-up, then 800 m repetitions at 4:25–4:40 /km with 400 m recoveries.
        val workout =
            WorkoutExecutionEngine(
                listOf(
                    step("Warm up", WorkoutSegment.Kind.WARM_UP, 1500.0, null, null),
                    step("Repetition 1", WorkoutSegment.Kind.RUN, 800.0, 265.0, 280.0),
                    step("Recovery jog", WorkoutSegment.Kind.RECOVERY, 400.0, null, null),
                    step("Repetition 2", WorkoutSegment.Kind.RUN, 800.0, 265.0, 280.0),
                    step("Recovery jog", WorkoutSegment.Kind.RECOVERY, 400.0, null, null),
                    step("Repetition 3", WorkoutSegment.Kind.RUN, 800.0, 265.0, 280.0),
                    step("Cool down", WorkoutSegment.Kind.COOL_DOWN, 1000.0, null, null),
                )
            )
        var covered = 0.0
        while (covered < 3250.0) {
            covered = minOf(3250.0, covered + 50.0)
            val millis = (covered / 3.2 * 1000).toLong()
            workout.update(WorkoutExecutionEngine.Input(covered, millis, millis, 276.0, true, false))
        }
        val interval =
            RunMetricsEngine.Status(3250.0, 1_032_000, 1_015_000, 276.0, "GPS ready", false)
        val status = mutableStateOf(running)
        val plan = mutableStateOf<WorkoutExecutionEngine.State?>(null)
        val commands = mutableListOf<String>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (large) 2f else 1f)
            ) {
                RaceDayTheme(darkTheme = dark || large, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.RUNNING) {
                        Surface(
                            Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            ActiveRunPanel(
                                status.value,
                                plan.value,
                                152.0,
                                null,
                                null,
                                null,
                                false,
                                commands::add,
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("RECORDING").assertIsDisplayed()
        compose.onNodeWithText("Pause").assertIsDisplayed()
        compose.onNodeWithText("Finish & save").assertIsDisplayed()
        compose.reviewRootCapture(context, "live-free-run")

        plan.value = workout.state()
        status.value = interval
        compose.onNodeWithTag("live-workout-progress").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Step 4 of 7").assertExists()
        compose.onNodeWithText("250 m remaining").assertExists()
        compose.onNodeWithText("Live run").performScrollTo()
        compose.reviewRootCapture(context, "live-interval")
        compose.onNodeWithText("Active average pace").performScrollTo()
        compose.reviewRootCapture(context, "live-interval-details")

        status.value =
            RunMetricsEngine.Status(3250.0, 1_090_000, 1_015_000, null, "GPS ready · paused", true)
        compose.onNodeWithText("PAUSED").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Resume").assertIsDisplayed()
        compose.reviewRootCapture(context, "live-paused")

        plan.value = null
        status.value = running
        compose.onNodeWithTag("live-route-tab").performScrollTo().performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithTag("live-route-canvas").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Live run").performScrollTo()
        compose.reviewRootCapture(context, "live-route")
        compose.onNodeWithTag("live-statistics-tab").performScrollTo().performClick()

        compose.onNodeWithText("Finish & save").performClick()
        compose.onNodeWithText("Save recorded run").assertIsDisplayed()
        compose.reviewRootCapture(context, "live-finish-confirm")
        compose.onNodeWithText("Keep recording").performClick()
        compose.runOnIdle { assertTrue(commands.isEmpty()) }
    }

    private fun step(
        label: String,
        kind: WorkoutSegment.Kind,
        metres: Double,
        fast: Double?,
        slow: Double?,
    ) = WorkoutExecutionEngine.Step(label, kind, metres, null, fast, slow, null)
}
