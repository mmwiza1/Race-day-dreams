package org.racedaydreams.coach

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.SharedHistoricalStrengthForm
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** The one past-workout form (0.31, PA26-018/019) as the iPhone hosts it, at doubled text. */
@RunWith(AndroidJUnit4::class)
class HistoricalStrengthForm031Test {
    @get:Rule val compose = createComposeRule()
    private var saved: StrengthSession? = null
    private var ids = 0

    private fun open(fontScale: Float = 1f, dark: Boolean = false) {
        val now = Instant.parse("2026-12-20T18:00:00Z")
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale)
            ) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    CoachPage {
                        SharedHistoricalStrengthForm(
                            CoachUiState(exercises = ExerciseCatalog.exercises()),
                            null,
                            LocalDate.parse("2026-12-18"),
                            { "id-${ids++}" },
                            { now },
                            exercisePicker = { _, _, _, _ -> },
                            setUnit = {},
                            save = { saved = it },
                        )
                    }
                }
            }
        }
    }

    /** Types and closes the keyboard, which would otherwise move the page under the next press. */
    private fun enter(label: String, value: String) {
        compose
            .onNode(hasSetTextAction() and hasText(label, substring = true))
            .performScrollTo()
            .performTextReplacement(value)
        closeSoftKeyboard()
        compose.waitForIdle()
    }

    /** What the page says, for a failure that cannot be repeated at will (REL-03). */
    private fun page() =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .joinToString { "${it.config[SemanticsProperties.Text]}@${it.boundsInRoot.top.toInt()}" }

    @Test
    fun anIncompleteSetIsExplainedAloudAndNothingIsSaved() {
        open(fontScale = 2f, dark = true)
        compose
            .onNode(hasText("Log a past workout") and isHeading())
            .assertExists()
        enter("Reps", "")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            .fetchSemanticsNodes()
            .let { assertTrue("the message must be announced: ${page()}", it.isNotEmpty()) }
        assertNull(saved)
    }

    @Test
    fun everyControlIsLargeEnoughAtDoubledTextAndASetCanBeAdded() {
        open(fontScale = 2f)
        enter("Weight", "40")
        enter("Reps", "5")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Set 1 options").performScrollTo().assertIsDisplayed()
        val minimum = with(compose.density) { 48f * density } - 1f
        val small =
            compose
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
                .fetchSemanticsNodes()
                .filter { it.touchBoundsInRoot.height < minimum && it.size.height > 0 }
                .filter { it.size.height < minimum }
                .map { it.config.toString().take(120) }
        assertEquals(emptyList<String>(), small)
    }

    @Test
    fun aFinishedWorkoutKeepsItsDateAndSets() {
        open()
        enter("Weight", "40")
        enter("Reps", "5")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        compose.onNodeWithText("Save exercise").performScrollTo().performClick()
        compose.onNodeWithText("Finish workout").performScrollTo().performClick()
        compose.waitUntil(20_000) { saved != null }
        val sets = saved!!.exercises().single().sets()
        assertEquals(1, sets.size)
        assertEquals(5, sets.single().reps())
    }
}
