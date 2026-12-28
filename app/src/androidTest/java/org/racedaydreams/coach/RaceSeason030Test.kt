package org.racedaydreams.coach

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*

/** 0.30 (PA26-007): the season screen's own behaviour; planning rules are tested in sharedDomain. */
class RaceSeason030Test {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.now()

    private fun race(id: String, days: Long, priority: RacePriority = RacePriority.A) =
        SeasonRace(
            id,
            RaceGoal(RaceDistance.HALF_MARATHON, id, today.plusDays(days), GoalMode.FINISH, null),
            priority,
        )

    private fun profile(goal: RaceGoal) =
        UserProfile(
            goal,
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.SUNDAY),
                2,
                java.time.DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    @Test
    fun racesShowPrioritiesConflictsAndOutcomesAndEditOnlyThemselves() {
        val races = listOf(race("Past", -3), race("Autumn", 40), race("Winter", 54))
        val state =
            mutableStateOf(
                CoachUiState(loading = false, profile = profile(races[1].goal), races = races)
            )
        val saved = mutableListOf<SeasonRace>()
        val opened = mutableListOf<String>()
        compose.setContent {
            RaceDayTheme {
                SharedRaceSeason(
                    state.value,
                    AndroidCoachCalendarDates,
                    RaceSeasonActions(
                        { "new" },
                        { race, done, _ ->
                            saved += race
                            done()
                        },
                        {},
                        {},
                        {},
                    ),
                    { opened += it },
                    {},
                )
            }
        }
        // A passed race waits for the runner; nothing completes it.
        compose.onNodeWithText("How did Past go?").assertExists()
        compose.onNodeWithText("Hard, close to my best").performScrollTo().performClick()
        compose.onNodeWithText("I ran it").performScrollTo().performClick()
        assertEquals(RaceState.COMPLETED to RaceEffort.HARD, saved.last().let { it.state to it.effort })
        compose.onNodeWithText("Two main goals close together").assertExists()
        compose.onAllNodesWithText("Edit race")[0].performScrollTo().performClick()
        compose.onNodeWithText("B · Important").performScrollTo().performClick()
        compose.onNodeWithText("Save race").performScrollTo().performClick()
        assertEquals(races[1].copy(priority = RacePriority.B), saved.last())
        compose.onAllNodesWithText("Race Day plan")[1].performScrollTo().performClick()
        assertEquals(listOf("Winter"), opened)
        // A new race needs a date before it can be saved.
        compose.onNodeWithText("Add a race").performScrollTo().performClick()
        compose.onNodeWithText("Save race").performScrollTo().performClick()
        compose.onNodeWithText("Choose the race date.").assertExists()
        // The date itself is marked and brought into view, away from the Save button.
        compose
            .onNode(
                SemanticsMatcher.expectValue(
                    androidx.compose.ui.semantics.SemanticsProperties.Error,
                    "Choose the race date.",
                )
            )
            .assertIsDisplayed()
        assertEquals(2, saved.size)
    }
}
