package org.racedaydreams.coach

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.strength.ExerciseCatalog

/** C1-13: every row of the exercise list starts at the same place, at both text sizes. */
class ExerciseChooser040Test {
    @get:Rule val compose = createComposeRule()

    private fun show(scale: Float, height: Int? = null) =
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, scale)
            ) {
                RaceDayTheme(darkTheme = false, dynamicColour = false) { Surface {
                        ExerciseChooser(
                            "Choose an exercise",
                            { words ->
                                ExerciseFindings(
                                    ExerciseCatalog.exercises().filter {
                                        words.isBlank() ||
                                            it.name().contains(words, ignoreCase = true)
                                    }
                                )
                            },
                            emptySet(),
                            {},
                            if (height == null) Modifier else Modifier.height(height.dp),
                        ) {}
                    } }
            }
        }

    private fun namesLineUp() {
        val names =
            compose.onAllNodesWithTag("exercise-choice-name", useUnmergedTree = true)
                .fetchSemanticsNodes()
        assertTrue("Only ${names.size} rows are shown", names.size >= 3)
        assertEquals(1, names.map { it.positionInRoot.x }.toSet().size)
    }

    @Test
    fun namesLineUpAtTheUsualTextSize() {
        show(1f)
        namesLineUp()
    }

    @Test
    fun namesLineUpAtTheLargestTextSize() {
        show(2f)
        namesLineUp()
    }

    @Test
    fun theCountMatchesASearch() {
        show(1f)
        val expected =
            ExerciseCatalog.exercises().count { it.name().contains("deadlift", ignoreCase = true) }
        compose.onNodeWithTag("exercise-search").performTextInput("deadlift")
        compose
            .onNodeWithTag("exercise-chooser-count", useUnmergedTree = true)
            .assertTextContains(exerciseCount(expected, "matching"))
    }

    @Test
    fun aVeryShortScreenStillShowsAResult() {
        show(1f, 200)
        compose.onNodeWithTag("exercise-search").performTextInput("squat")
        // The given height stands for what a keyboard leaves, so the real one must not count twice.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitForIdle()
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        assertTrue(
            compose.onAllNodesWithTag("exercise-choice-name", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }
}
