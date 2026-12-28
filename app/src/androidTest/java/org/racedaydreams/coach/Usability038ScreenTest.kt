package org.racedaydreams.coach

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.StrengthEntryCell
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.activity.WorkoutHistoryQuery
import org.racedaydreams.domain.settings.PrimaryFocus

/** 0.38: forms, tabs and waits at the narrowest supported width and the largest text. */
@RunWith(AndroidJUnit4::class)
class Usability038ScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun show(scale: Float = 1f, content: @Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = scale > 1f, dynamicColour = false) {
                    Box(Modifier.width(320.dp)) { content() }
                }
            }
        }

    private fun assertWhole(node: SemanticsNodeInteraction, name: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        // Measured against the box the words are given: the layout's own overflow flag also counts
        // the free space beside a centred word.
        val shown = layouts.single()
        assertEquals("$name is on one line", 1, shown.lineCount)
        assertEquals("$name is cut short", name.length, shown.getLineEnd(0, visibleEnd = true))
        val wide = shown.getLineRight(0) - shown.getLineLeft(0)
        assertTrue("$name needs $wide of ${shown.size.width}", wide <= shown.size.width + 1f)
    }

    @Test
    fun aWrongValueIsReadWithItsOwnFieldAndKeepsWhatWasTyped() {
        val distance = mutableStateOf("")
        val saved = mutableListOf<Double>()
        show(scale = 2f) {
            val form = rememberFormState()
            CoachPage {
                CoachForm(form) {
                    CoachTextInput("Distance (km)", distance.value, { distance.value = it }, true)
                    CoachTextInput("Notes (optional)", "", {})
                }
                FormMessage(form)
                CoachButton("Save run") {
                    form.submit("Check the run.") {
                        saved += numberIn("Distance (km)", distance.value, "Enter a distance.")
                    }
                }
            }
        }
        val field = compose.onNode(hasSetTextAction() and hasText("Distance (km)"))
        field.performTextInput("five")
        compose.onNodeWithText("Save run").performScrollTo().performClick()
        compose
            .onNode(hasSetTextAction() and hasText("five"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Enter a distance."))
        compose
            .onNode(hasSetTextAction() and hasText("Notes (optional)"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        compose.onNode(hasSetTextAction() and hasText("five")).performTextReplacement("5,2")
        compose
            .onNode(hasSetTextAction() and hasText("5,2"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        compose.onNodeWithText("Save run").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(5.2), saved) }
    }

    @Test
    fun aDateIsChosenFromACalendarAndCancellingChangesNothing() {
        val date = mutableStateOf("2027-03-04")
        show {
            CoachPage { CoachDateField("Race date", date.value, { date.value = it }, optional = true) }
        }
        compose.onNodeWithText("Race date: 4 March 2027").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals("2027-03-04", date.value) }
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    /** ACC-04: "Month" read "Mont". */
    @Test
    fun calendarViewsKeepTheirWholeNamesAtTheLargestText() {
        val state = mutableStateOf(CoachUiState(loading = false, calendarView = "Week"))
        show(scale = 2f) {
            SharedActivityCalendarScreen(
                state.value,
                onViewChange = { state.value = state.value.copy(calendarView = it) },
                workout = {},
                strength = {},
                activity = {},
                dates = AndroidCoachCalendarDates,
                distanceLabel = { "" },
                history = {},
            )
        }
        listOf("List", "Week", "Month").forEach { name ->
            assertWhole(
                compose.onNode(
                    hasText(name) and hasAnyAncestor(hasTestTag("calendar-view-selector")),
                    useUnmergedTree = true,
                ),
                name,
            )
        }
        compose.onNodeWithText("Month").performClick()
        compose.onNode(hasText("Month") and isSelected()).assertExists()
    }

    /** ACC-04: the Strength tab of Progress ran off the edge. */
    @Test
    fun progressTabsAreAllInViewAtTheLargestText() {
        val state = CoachUiState(loading = false, primaryFocus = PrimaryFocus.HYBRID)
        show(scale = 2f) {
            SharedProgressDashboard(
                state,
                androidHomePresentation(state),
                { it.atZone(ZoneId.systemDefault()).toLocalDate() },
                ProgressLink.entries.toList(),
                {},
                asOf = Instant.parse("2026-12-28T12:00:00Z"),
            ) {}
        }
        listOf("OVERVIEW", "RUNNING", "STRENGTH").forEach {
            compose.onNodeWithTag("progress-tab-$it").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag("progress-tab-STRENGTH").performClick().assertIsSelected()
        compose.onNodeWithTag("progress-tab-STRENGTH").assert(hasText("Strength training"))
    }

    @Test
    fun aSetValueThatIsNotANumberIsMarked() {
        fun problem(value: String) = StrengthEntryCell("Reps", value, {}, androidx.compose.ui.text.input.KeyboardType.Number).problem
        listOf("", "8", "62.5", "62,5", "1:30", "1:02:03").forEach { assertNull(it, problem(it)) }
        listOf("62.5.0", "eight", "1:75").forEach { assertEquals(it, "Enter a number.", problem(it)) }
    }

    /** ACC-03: a restore showed a moving line without words. */
    @Test
    fun aLongWaitSaysWhatItIsDoingAndAShortOneIsNamed() {
        show {
            CoachPage {
                CoachLoading("Restoring your backup. Keep the app open.")
                CoachBusy("Updating your training")
            }
        }
        compose.onNodeWithText("Restoring your backup. Keep the app open.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Updating your training").assertExists()
    }

    /** The iPhone shows this shared page; Android has its own list with the same filters. */
    @Test
    fun theSharedHistoryPageFiltersAndSaysWhenNothingMatches() {
        show(scale = 2f) {
            SharedActivityHistoryScreen(
                state = CoachUiState(loading = false),
                open = {},
                openStrength = {},
                openClimb = {},
                loadSummaryPage = { _, _, _ -> emptyList() },
                activityDate = { "" },
                strengthDate = { _, _ -> "" },
                distance = { "$it km" },
                elapsedPace = { _, _ -> null },
                emptyMessage = "Nothing yet",
                filterFrom = WorkoutHistoryQuery.Kind.ALL,
            )
        }
        for (kind in listOf("All", "Running", "Strength")) compose
            .onNode(hasText(kind) and hasClickAction())
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        compose.onNode(hasText("Strength") and hasClickAction()).performClick().assertIsSelected()
        compose
            .onNode(hasText("Search and date filters", substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        compose
            .onNode(hasSetTextAction() and hasText("Strength exercise or alias"))
            .performScrollTo()
            .performTextInput("bench")
        compose.onNodeWithText("Clear", substring = true).performScrollTo().assertIsDisplayed()
    }
}
