package org.racedaydreams.coach

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.DayOfWeek
import java.util.EnumSet
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.*

/**
 * Owner visual review of supporting screens in the full app, so each keeps its real route colour
 * (Settings amber). Dark and 200% text come from the device settings the review batch applies.
 */
@RunWith(AndroidJUnit4::class)
class SupportingScreensReviewTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private var scenario: ActivityScenario<CoachActivity>? = null

    @Before
    fun seed() {
        SqliteUserPreferencesRepository(context).clear()
        SqliteUserPreferencesRepository(context)
            .save(
                UserProfile(
                    RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null),
                    TrainingPreferences(
                        TrainingStrategy.ZONE_2,
                        EnumSet.allOf(DayOfWeek::class.java),
                        3,
                        DayOfWeek.SUNDAY,
                        EnumSet.noneOf(DayOfWeek::class.java),
                        ScheduleType.FLEXIBLE,
                        UnitSystem.METRIC,
                    ),
                    false,
                )
            )
        FeatureStore(context).putSetting("baseline.reviewed", "true")
        FeatureStore(context)
            .saveShoe(
                org.racedaydreams.domain.activity.Shoe(
                    "review-shoe",
                    "Review",
                    "Daily trainer",
                    null,
                    120000.0,
                    false,
                    "Test-only review fixture",
                    true,
                )
            )
    }

    @After
    fun clean() {
        scenario?.close()
        SqliteUserPreferencesRepository(context).clear()
    }

    private fun await(text: String) =
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun tab(label: String) =
        compose
            .onNode(
                hasText(label) and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
            )
            .performClick()

    /**
     * G.1: the six supporting screens brought into the design system — Run now, the treadmill
     * form, Run Analysis on the run it saves, Health Connect data sources, Diagnostics and Shoes.
     */
    @Test
    fun reviewRefinedRunningAndSettingsScreens() {
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        await("Today")
        compose.onNode(hasText("Run now") and hasClickAction()).performScrollTo().performClick()
        await("Your run, your way")
        compose.reviewRootCapture(context, "g1-run-now")

        compose.onNodeWithText("Free run").performScrollTo().performClick()
        await("Log an indoor treadmill run")
        compose.onNodeWithText("Log an indoor treadmill run").performScrollTo().performClick()
        compose.onNodeWithText("Indoor treadmill run").performScrollTo()
        compose.reviewRootCapture(context, "g1-treadmill-form")
        compose.onNodeWithText("Actual distance (km)").performScrollTo().performTextReplacement("5.1")
        compose.onNodeWithText("Duration").performScrollTo().performTextReplacement("33:30")
        compose.onNodeWithText("Save treadmill run").performScrollTo()
        compose.reviewRootCapture(context, "g1-treadmill-save")
        compose.onNodeWithText("Save treadmill run").performClick()
        compose.waitUntil(30_000) { FeatureStore(context).activitySummaries().size == 1 }
        await("Run Analysis")
        // Frame the analysis itself: scroll its last disclosure into view so the section fills
        // the screen rather than leaving its heading at the bottom edge.
        compose.onNodeWithText("Next step").performScrollTo()
        compose.reviewRootCapture(context, "g1-run-analysis")

        compose.onNode(hasText("Settings") and hasClickAction()).performClick()
        await("Grouped by what you are changing")
        compose.onNodeWithTag("settings-health").performScrollTo().performClick()
        await("Activity data source")
        compose.onNodeWithText("Optional Health Connect").performScrollTo()
        compose.reviewRootCapture(context, "g1-data-sources")
        compose.onNodeWithText("What access means").performScrollTo()
        compose.reviewRootCapture(context, "g1-data-sources-activity")
        compose.onNodeWithTag("settings-data").performScrollTo().performClick()
        await("Review diagnostics")
        compose.onNodeWithText("Find recording troubleshooting reports").performScrollTo()
        compose.reviewRootCapture(context, "g1-diagnostics")
        compose.onNodeWithTag("settings-training").performScrollTo().performClick()
        compose.onNodeWithText("Shoes and mileage").performScrollTo().performClick()
        await("Daily trainer")
        compose.reviewRootCapture(context, "g1-shoes")
    }

    @Test
    fun reviewSettingsAndExerciseLibrary() {
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        await("Today")
        compose.onNode(hasText("Settings") and hasClickAction()).performClick()
        await("Grouped by what you are changing")
        compose.reviewRootCapture(context, "settings")
        compose.onNodeWithTag("settings-training").performScrollTo().performClick()
        compose.onNodeWithTag("settings-training").performScrollTo()
        compose.reviewRootCapture(context, "settings-training")
        compose.onNode(hasText("Back") and hasClickAction()).performClick()

        tab("Strength")
        // UX26-026: the library opens from the Strength header, no longer from More detail.
        await("Exercises")
        compose
            .onNode(hasText("Exercises") and hasClickAction())
            .performScrollTo()
            .performClick()
        await("Exercise Library")
        compose.reviewRootCapture(context, "exercise-library")
    }
}
