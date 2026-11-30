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

    @Test
    fun reviewSettingsExerciseLibraryAndCalendar() {
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        await("Today")
        compose.onNode(hasText("Settings") and hasClickAction()).performClick()
        await("Grouped by what you are changing")
        compose.reviewRootCapture(context, "settings")
        compose.onNodeWithTag("settings-training").performScrollTo().performClick()
        compose.onNodeWithTag("settings-training").performScrollTo()
        compose.reviewRootCapture(context, "settings-training")
        compose.onNode(hasText("Back") and hasClickAction()).performClick()

        tab("Calendar")
        await("Training calendar")
        compose.reviewRootCapture(context, "calendar")

        tab("Strength")
        compose.waitUntil(20_000) {
            compose
                .onAllNodes(hasText("Exercises") and hasClickAction())
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNode(hasText("Exercises") and hasClickAction()).performScrollTo().performClick()
        await("Exercise Library")
        compose.reviewRootCapture(context, "exercise-library")
    }
}
