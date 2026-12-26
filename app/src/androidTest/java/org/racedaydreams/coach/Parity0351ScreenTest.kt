package org.racedaydreams.coach

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.presentation.DeletionText
import org.racedaydreams.domain.presentation.UnfinishedWork

/** 0.35.1: Settings, deletion, unfinished work and tabs, pressed as a person would. */
@RunWith(AndroidJUnit4::class)
class Parity0351ScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun show(scale: Float = 1f, content: @androidx.compose.runtime.Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = scale > 1f, dynamicColour = false) { content() }
            }
        }

    @Test
    fun everySettingsCategoryIsOneNamedControlThatOpens() {
        val last = mutableStateOf<String?>(null)
        val pages = mutableListOf<SettingsCategory>()
        show(scale = 2f) {
            CoachPage {
                SettingsIntroduction()
                SettingsCategory.entries.forEach { category ->
                    if (category.opensPage) SettingsPageLink(category) { pages += category }
                    else
                        SettingsSection(category, last) {
                            androidx.compose.material3.Text("Inside ${category.title}")
                        }
                }
            }
        }
        SettingsCategory.entries.forEach { category ->
            compose
                .onNodeWithTag(category.tag)
                .performScrollTo()
                .assert(hasText(category.title) and hasText(category.description) and hasClickAction())
                .performClick()
            if (!category.opensPage) {
                compose.onNodeWithText("Inside ${category.title}").assertExists()
                compose.runOnIdle { assertEquals(category.tag, last.value) }
            }
        }
        compose.runOnIdle { assertEquals(SettingsCategory.entries.filter { it.opensPage }, pages) }
    }

    @Test
    fun deletingSaysWhatGoesAndWhatStaysAndCancelIsSafe() {
        val done = mutableListOf<String>()
        show(scale = 2f) {
            DeleteDataDialog(
                DeletionText.Platform.ANDROID,
                backup = { done += "backup" },
                delete = { done += "delete" },
                cancel = { done += "cancel" },
            )
        }
        (DeletionText.REMOVED + DeletionText.kept(DeletionText.Platform.ANDROID)).forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("Save a backup first").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("delete-data-confirm").performClick()
        compose.runOnIdle { assertEquals(listOf("backup", "cancel", "delete"), done) }
    }

    @Test
    fun theStrengthTabShowsTheUnfinishedWorkoutThatHomeShows() {
        val opened = mutableListOf<UnfinishedWork.Kind>()
        show {
            SharedStrengthDashboard(
                CoachUiState(loading = false),
                LocalDate.now(),
                Instant.now(),
                ::shortDate,
                ::friendlyDate,
                ::decimal,
                StrengthLink.entries.toList(),
                open = {},
                openWorkout = {},
                unfinished =
                    listOf(
                        UnfinishedWork(UnfinishedWork.Kind.RUN, Instant.now(), 600),
                        UnfinishedWork(UnfinishedWork.Kind.STRENGTH, Instant.now(), 1200, "Push day", 4),
                    ),
                openUnfinished = { opened += it },
            )
        }
        compose.onAllNodesWithTag("unfinished-work").assertCountEquals(1)
        compose.onNodeWithText("Unfinished workout").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Unfinished run").assertDoesNotExist()
        compose.onNodeWithText("Review workout").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(UnfinishedWork.Kind.STRENGTH), opened) }
    }

    @Test
    fun aWorkoutTimeIsNeverCutShortOnANarrowScreen() {
        show(scale = 1.3f) {
            androidx.compose.foundation.layout.Box(Modifier.width(320.dp)) {
                org.racedaydreams.coach.strength.StrengthStatRow(
                    listOf("1" to "Exercise", "1" to "Working set", "10:00:40" to "Workout time")
                )
            }
        }
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose
            .onNodeWithText("10:00:40")
            .assertIsDisplayed()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) {
                it(layouts)
            }
        assertFalse("The time is cut short", layouts.single().hasVisualOverflow)
    }

    @Test
    fun exerciseTabsKeepTheirWholeNamesOnANarrowScreenAndWithLargeText() {
        val chosen = mutableStateOf("Overview")
        val scale = mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale.value)
            ) {
                RaceDayTheme(dynamicColour = false) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.width(320.dp).testTag("narrow")
                    ) {
                        CoachSectionTabs(exerciseTabs, chosen.value) { chosen.value = it }
                    }
                }
            }
        }
        for (size in listOf(1f, 2f)) {
            scale.value = size
            compose.waitForIdle()
            val page = compose.onNodeWithTag("narrow").fetchSemanticsNode().boundsInRoot
            exerciseTabs.forEach {
                val tab = compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot
                assertTrue("$it runs off the page at $size", tab.right <= page.right + 1f)
                compose.onNodeWithText(it).performClick().assertIsSelected()
            }
        }
    }

    private val exerciseTabs = listOf("Overview", "How to do it", "History", "Progress")
}
