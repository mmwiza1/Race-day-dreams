package org.racedaydreams.coach

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.activity.BestEffortCalculator
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.RunEnvironment
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.baseline.BaselineEngine

class TreadmillEntryTest {
    @get:Rule val compose = createComposeRule()
    private val state = ViewModelStore()

    @After
    fun clearModel() {
        compose.runOnIdle { state.clear() }
    }

    @Test
    fun unplannedTreadmillGuardsRepeatSaveAndRecoversTheSameResultAfterRestoration() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SqliteUserPreferencesRepository(app).clear()
        val model =
            compose.runOnIdle {
                ViewModelProvider(
                    state,
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : androidx.lifecycle.ViewModel> create(
                            modelClass: Class<T>
                        ): T = CoachViewModel(app, SavedStateHandle()) as T
                    },
                )[CoachViewModel::class.java]
            }
        val deliveries = AtomicInteger()
        val store = FeatureStore(app)
        val dark = InstrumentationRegistry.getArguments().getString("part2Evidence") == "dark"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CoachPage {
                        val view by model.state.collectAsState()
                        SharedTreadmillEntry(
                            view,
                            model.runningEvidence,
                            AndroidCoachCalendarDates,
                            { it },
                            null,
                            null,
                            {
                                if (deliveries.incrementAndGet() == 1)
                                    error("Test: result delivery failed")
                            },
                        ) { label, value, change, decimal ->
                            CoachInput(label, value, change, decimal)
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Log an indoor treadmill run").performScrollTo().performClick()
        compose.onNodeWithText("Indoor treadmill run").performScrollTo().assertIsDisplayed()
        capturePart2(app, "treadmill-entry")
        compose
            .onNodeWithText("Actual distance (km)")
            .performScrollTo()
            .performTextReplacement("5.1")
        compose.onNodeWithText("Duration").performScrollTo().performClick()
        compose.onNodeWithText("Duration").assertIsFocused().performTextReplacement("33:30")
        compose
            .onNodeWithText("For example, 33:30 or 1:05:00", useUnmergedTree = true)
            .assertExists()
        capturePart2(app, "treadmill-duration")
        compose.onNodeWithText("Duration").performImeAction()
        compose.onNodeWithText("Start time (HH:mm, local)").assertDoesNotExist()
        compose.onNodeWithText("Set start time or add notes").performScrollTo().performClick()
        compose.onNodeWithText("Start time (HH:mm, local)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Use the current finish time").performScrollTo().performClick()
        compose.onNodeWithText("Start time (HH:mm, local)").assertDoesNotExist()
        compose.onNodeWithText("Save treadmill run").performScrollTo().assertIsDisplayed()
        capturePart2(app, "treadmill-save")
        // Repeat the supported action before the button can recompose with the busy state.
        compose.onNodeWithText("Save treadmill run").performSemanticsAction(
            SemanticsActions.OnClick
        ) { click ->
            assertTrue(click())
            assertTrue(click())
        }
        val savedNotice = "Your run was saved. Select Save again to open it."
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(savedNotice).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(savedNotice).performScrollTo().assertIsDisplayed()
        capturePart2(app, "5b-treadmill-recover")
        assertEquals(1, deliveries.get())
        val first = store.activitySummaries().single()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Save treadmill run").performScrollTo().performClick()
        compose.waitUntil(20_000) { deliveries.get() == 2 }
        val manual = store.activitySummaries().single()
        assertEquals(first, manual)
        assertEquals(5100.0, manual.distanceMetres()!!, 0.0)
        assertEquals(2010L, manual.elapsedTime().seconds)
        assertEquals(RunEnvironment.TREADMILL, manual.environment())
        assertNull(manual.plannedWorkoutId())
        assertNull(manual.movingTime())
        assertTrue(manual.samples().isEmpty())
        assertTrue(BestEffortCalculator.calculate(manual).efforts().isEmpty())
        assertEquals(
            1,
            BaselineEngine.derive(
                    listOf(manual),
                    manual.start().minusSeconds(1),
                    manual.end().plusSeconds(1),
                )
                .activityCount(),
        )
        val imported =
            manual.copy(
                id = "hc:treadmill",
                source = SourceIdentity("health-connect", "treadmill", "com.fitbit.FitbitMobile"),
            )
        store.applyImport("health-connect", listOf(imported), emptyList(), "checkpoint")
        val activities = store.activitySummaries()
        assertEquals(2, activities.size)
        assertEquals(
            5100.0,
            PhysicalRunSessions.counted(activities).single().distanceMetres()!!,
            0.0,
        )
    }
}
