package org.racedaydreams.coach

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.LocalDate
import org.junit.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.racedaydreams.coach.health.*
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.health.*
import org.racedaydreams.testing.HealthFixture

/** 0.32: Health and recovery, as a person with, without and partly with readings sees it. */
@RunWith(AndroidJUnit4::class)
class HealthRecovery032Test {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.now()
    private val measures = HealthMeasure.entries.filter { it != HealthMeasure.HRV_SDNN && it != HealthMeasure.EXERCISE_MINUTES }
    private val connected = mutableListOf<Set<HealthMeasure>>()
    private val opened = mutableListOf<HealthMeasure>()
    private var forgotten = 0

    private val actions =
        HealthScreenActions(
            "Health Connect", false, measures, { connected.add(it) }, {}, {}, {}, { forgotten++ },
            { "20 Dec, 08:10" }, androidZone,
        )

    private fun state(
        readings: List<HealthReading> = emptyList(),
        on: Set<HealthMeasure> = readings.map { it.measure }.toSet(),
        outcome: (HealthMeasure) -> HealthImportOutcome = { HealthImportOutcome.IMPORTED },
    ) = HealthSignalsState(
        loaded = true,
        available = true,
        today = today,
        readings = readings,
        imports = on.associateWith { HealthImportState(it, outcome(it), Instant.now(), Instant.now()) },
        access = measures.associateWith { if (it in on) HealthAccess.ALLOWED else HealthAccess.NOT_ALLOWED },
    )

    private fun show(content: @Composable (HomePresentation) -> Unit) {
        val arguments = InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (large) 2f else density.fontScale)
            ) {
                RaceDayTheme(
                    darkTheme = large || arguments.getString("part2Evidence") == "dark",
                    dynamicColour = false,
                ) {
                    // The app's own scaffold paints this behind every page.
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) { content(androidHomePresentation(CoachUiState())) }
                }
            }
        }
    }

    private fun overview(state: HealthSignalsState) = show {
        SharedHealthOverview(CoachUiState(), it, state, actions, { m -> opened.add(m) }, {})
    }

    private fun detail(measure: HealthMeasure, state: HealthSignalsState) = show {
        SharedHealthMeasureScreen(measure, CoachUiState(), it, state, actions)
    }

    @Test
    fun aYearOfReadingsIsGroupedAndEachMeasureOpens() {
        overview(state(HealthFixture.readings(today)))
        compose.waitForIdle()
        compose.reviewRootCapture(context, "health-overview")
        compose.onNodeWithText("Heart and fitness").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "health-overview-heart")
        compose.onNodeWithText("Resting heart rate").performScrollTo().performClick()
        assertEquals(listOf(HealthMeasure.RESTING_HR), opened)
        compose.onNodeWithTag("health-choose").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "health-sources")
    }

    @Test
    fun withoutReadingsNothingIsInventedAndEachChoiceIsExplained() {
        overview(state())
        compose.onNodeWithText("No health readings yet").assertIsDisplayed()
        compose.onNodeWithText("Heart and fitness").assertDoesNotExist()
        compose.reviewRootCapture(context, "health-empty")
        compose.onNodeWithTag("health-choose").performScrollTo().performClick()
        for (measure in measures) assertTrue(compose.onAllNodesWithText(measure.reason).fetchSemanticsNodes().isNotEmpty())
        compose.reviewRootCapture(context, "health-choices")
        compose.onNodeWithTag("health-choices-continue").assertIsNotEnabled()
        compose.onNodeWithText(HealthMeasure.SLEEP_MINUTES.label).performScrollTo().performClick()
        compose.onNodeWithTag("health-choices-continue").performScrollTo().performClick()
        assertEquals(listOf(setOf(HealthMeasure.SLEEP_MINUTES)), connected)
    }

    @Test
    fun noDataAFailureAndNoPermissionReadDifferently() {
        val on = setOf(HealthMeasure.SLEEP_MINUTES, HealthMeasure.RESTING_HR)
        overview(
            state(on = on) {
                if (it == HealthMeasure.RESTING_HR) HealthImportOutcome.FAILED else HealthImportOutcome.NO_DATA
            }
        )
        compose.onNodeWithText("Could not update resting heart rate", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Show each measure").performScrollTo().performClick()
        compose.onNodeWithText("On, but nothing recorded").assertExists()
        compose.onNodeWithText("Last update failed. Saved readings are kept").assertExists()
        assertTrue(compose.onAllNodesWithText("Off").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun readingsOfAMeasureTurnedOffStayUntilThePersonDeletesThem() {
        overview(state(HealthFixture.readings(today, 40), on = setOf(HealthMeasure.STEPS)))
        compose.onNodeWithText("Delete saved readings for measures that are off").performScrollTo().performClick()
        assertEquals(1, forgotten)
    }

    @Test
    fun sleepShowsTheNightItsTimingAndLabelledStages() {
        detail(HealthMeasure.SLEEP_MINUTES, state(HealthFixture.readings(today)))
        compose.waitForIdle()
        compose.reviewRootCapture(context, "health-sleep")
        compose.onNodeWithText("Estimated by your device", substring = true).performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "health-sleep-stages")
        compose.onNodeWithText("Compared with your usual").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aHeartRateChartIsReadableWithoutSeeingIt() {
        detail(HealthMeasure.RESTING_HR, state(HealthFixture.readings(today)))
        compose.waitForIdle()
        compose.onNodeWithTag("health-trend-chart").performScrollTo()
        compose.reviewRootCapture(context, "health-resting")
        val before = compose.onNodeWithTag("health-trend-chart").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.StateDescription]
        compose.onNodeWithText("Earlier day", substring = true).performScrollTo().performClick()
        val after = compose.onNodeWithTag("health-trend-chart").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.StateDescription]
        assertTrue(before != after && "bpm" in before)
        compose.onNodeWithText("About this measure").performScrollTo()
        compose.reviewRootCapture(context, "health-about")
    }

    @Test
    fun addingWorkoutsIsOffUntilChosenAndCanBeTakenBack() {
        val chosen = mutableListOf<Set<HealthExportKind>>()
        var removed = 0
        val panel = mutableStateOf(HealthExportState(available = true))
        show {
            Column {
                HealthExportPanel(
                    "Health Connect",
                    HealthExportActions(panel.value, { kinds -> chosen.add(kinds) }, { removed++ }),
                )
            }
        }
        compose.onNodeWithText("Off. Nothing is being added.").assertExists()
        compose.onNodeWithTag("health-export-choose").performClick()
        compose.onNodeWithText("Runs").performClick()
        compose.onNodeWithTag("health-export-continue").performClick()
        assertEquals(listOf(setOf(HealthExportKind.RUN)), chosen)
        panel.value =
            HealthExportState(true, setOf(HealthExportKind.RUN), setOf(HealthExportKind.RUN), 2)
        compose.onNodeWithText("On for runs. 2 added.").assertExists()
        compose.onNodeWithText("Remove what this app added").performClick()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(1, removed)
    }
}
