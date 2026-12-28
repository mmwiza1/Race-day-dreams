package org.racedaydreams.coach

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.*
import org.racedaydreams.domain.strength.GymProgramme

/** 0.35.1: the repaired screens, drawn and pressed as a person would. */
@RunWith(AndroidJUnit4::class)
class Reliability0351ScreenTest {
    @get:Rule val compose = createComposeRule()

    private val day = LocalDate.now()
    private val actions = mutableListOf<String>()

    private fun show(scale: Float = 1f, content: @androidx.compose.runtime.Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = scale > 1f, dynamicColour = false) { content() }
            }
        }

    private var saved: UserProfile? = null
    private var draft: GoalFormDraft? = null

    private fun goal(state: CoachUiState, scale: Float = 1f) = show(scale) {
        SharedGoalSetup(
            state,
            AndroidCoachCalendarDates,
            { draft = it },
            { null },
            { profile, _ -> saved = profile },
            { actions.add("leave") },
            { actions.add("discard") },
        ) 
    }

    private fun press(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun next() = compose.onNodeWithTag("goal-next").performScrollTo().performClick()

    @Test
    fun theGoalStepsSayWhatIsMissingAndSaveOnlyAtTheEnd() {
        goal(CoachUiState(loading = false), scale = 2f)
        compose.onNodeWithText("Step 1 of 4 · Your goal").assertExists()
        press("10K (10 km)")
        press("I have a specific race in mind")
        next()
        compose.onNodeWithTag("goal-problem").assert(hasText("race date", substring = true))
        compose.onNodeWithText("Race date: Choose date").performScrollTo().performClick()
        // The calendar opens on today, which is a date a race can have.
        compose.onNodeWithText("Choose date").performClick()
        next()
        compose.onNodeWithText("Step 2 of 4 · Your approach").assertExists()
        next()
        compose.onNodeWithText("Step 3 of 4 · Your week").assertExists()
        press("4")
        next()
        compose.onNodeWithTag("goal-problem").assertExists()
        compose.onNodeWithContentDescription("Preferred running day: Sunday").performScrollTo().performClick()
        next()
        compose.onNodeWithText("Step 4 of 4 · Review").assertExists()
        assertNull(saved)
        press("Back")
        compose.onNodeWithText("Step 3 of 4 · Your week").assertExists()
        next()
        next()
        compose.runOnIdle {
            assertEquals(day, saved!!.raceGoal().raceDate())
            assertEquals(4, saved!!.preferences().runsPerWeek())
            assertEquals(3, draft!!.step)
        }
    }

    /** 0.38 ARCH-01: what Android's own form explained stays explained in the shared one. */
    @Test
    fun aRaceNameThatDisagreesWithItsDistanceIsQuestionedAndThePaceNamesItsDistance() {
        goal(
            CoachUiState(
                loading = false,
                draft =
                    GoalSetup.first()
                        .copy(
                            distance = RaceDistance.TEN_K,
                            event = true,
                            raceName = "Spring half marathon",
                            raceDate = "${day.plusWeeks(12)}",
                            mode = GoalMode.TARGET_TIME,
                            targetTime = "1:00:00",
                            step = 3,
                        )
                        .encode(),
            )
        )
        compose.onNodeWithTag("goal-distance-conflict").performScrollTo().assert(hasText("10K (10 km)", substring = true))
        compose.onNodeWithText("6:00/km over 10K (10 km)").assertExists()
        press("Change race distance")
        compose.onNodeWithText("Step 1 of 4 · Your goal").assertExists()
    }

    @Test
    fun aFailedSaveKeepsTheAnswersAndSaysWhatToDo() {
        var fail: ((String) -> Unit)? = null
        show {
            SharedGoalSetup(
                CoachUiState(loading = false, draft = GoalSetup.first().copy(step = 3).encode()),
                AndroidCoachCalendarDates,
                { draft = it },
                { null },
                { _, failed -> fail = failed },
                {},
                {},
            )
        }
        next()
        compose.onNodeWithText("Saving…").assertExists().assertIsNotEnabled()
        compose.runOnIdle { fail!!("Storage is full.") }
        compose.onNodeWithTag("goal-problem").assert(hasText("Storage is full.", substring = true))
        compose.onNodeWithText("Create my programme").assertIsEnabled()
    }

    @Test
    fun strategiesAreExplainedAndPerformanceSaysWhyItIsUnavailable() {
        goal(CoachUiState(loading = false, draft = GoalSetup.first().copy(step = 1).encode()), scale = 2f)
        press("What do these mean?")
        compose.onNodeWithText("Finish: focus on completing the distance comfortably.").assertExists()
        compose.onNodeWithTag("goal-strategy").performScrollTo().performClick()
        press("Why is Performance unavailable?")
        compose.onNodeWithText("does not yet support a new Performance selection", substring = true).assertExists()
    }

    @Test
    fun hyroxCanBeTheFirstGoalAndLeadsToTheRace() {
        goal(CoachUiState(loading = false))
        press("HYROX")
        compose.onAllNodesWithText("I have a specific race in mind").assertCountEquals(0)
        repeat(3) { next() }
        compose.onNodeWithText("Save and add my race").assertExists()
        next()
        compose.runOnIdle { assertTrue(saved!!.needsHyroxRace()) }
    }

    @Test
    fun unfinishedAnswersReopenAtTheStepThatWasLeft() {
        val left = GoalSetup.first().copy(distance = RaceDistance.MARATHON, step = 2)
        goal(CoachUiState(loading = false, draft = left.encode()))
        compose.onNodeWithText("Step 3 of 4 · Your week").assertExists()
        press("Discard these answers")
        compose.runOnIdle { assertEquals(listOf("discard"), actions) }
    }

    private val gym =
        strengthProgramme(
            "gym",
            day,
            Instant.now(),
            plannedStrength(
                "gym/today",
                day,
                "Lower body strength",
                Instant.now(),
                plannedSet("back-squat", 3, 5..8, rest = 120, effort = 6.0..7.0),
            ),
        )

    /** NAV-06: a strength programme alone still fills the week, and each day opens its session. */
    @Test
    fun aStrengthProgrammeWithoutARunningPlanFillsThePlan() {
        val state = CoachUiState(loading = false, gymProgramme = gym)
        show {
            SharedTrainingPlanScreen(
                state,
                AndroidCoachCalendarDates,
                { "Week of $it" },
                { formatDistance(it, state) },
                { actions.add("generate") },
                { _, _ -> },
                {},
                { actions.add("goal") },
                { actions.add("strength:$it") },
                { _, _ -> },
                { _, _, _ -> },
                {},
                strengthProgramme = { actions.add("programme") },
            )
        }
        compose.onNodeWithTag("plan-day-$day").performScrollTo().assertExists()
        press("View strength workout")
        compose.onNodeWithTag("plan-strength-programme").performScrollTo().performClick()
        press("Set my goal")
        compose.runOnIdle {
            assertEquals(listOf("strength:gym/today", "programme", "goal"), actions)
        }
    }

    /** NAV-06: with no programme yet, a strength-first athlete is offered one before running. */
    @Test
    fun strengthFirstWithoutAProgrammeIsOfferedOne() {
        val state =
            CoachUiState(
                loading = false,
                primaryFocus = org.racedaydreams.domain.settings.PrimaryFocus.STRENGTH,
            )
        show {
            SharedTrainingPlanScreen(
                state,
                AndroidCoachCalendarDates,
                { "Week of $it" },
                { formatDistance(it, state) },
                { actions.add("generate") },
                { _, _ -> },
                {},
                { actions.add("goal") },
                {},
                { _, _ -> },
                { _, _, _ -> },
                {},
                createStrength = { actions.add("create") },
            )
        }
        press("Create gym programme")
        press("Set my goal")
        compose.runOnIdle { assertEquals(listOf("create", "goal"), actions) }
    }

    /** NAV-07: a run recorded in this week opens from Plan, as it does from Calendar. */
    @Test
    fun aRecordedRunOpensFromThePlanWeek() {
        val start = day.atTime(6, 0).toInstant(ZoneOffset.UTC)
        val run =
            org.racedaydreams.domain.activity.ActivityRecord(
                "run/today",
                org.racedaydreams.domain.activity.SourceIdentity("manual", "run/today", null),
                start,
                start.plusSeconds(1800),
                ZoneOffset.UTC,
                ZoneOffset.UTC,
                5000.0,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                emptyList(),
                emptyList(),
                null,
                null,
            )
        val state = CoachUiState(loading = false, gymProgramme = gym, activities = listOf(run))
        show {
            SharedTrainingPlanScreen(
                state,
                AndroidCoachCalendarDates,
                { "Week of $it" },
                { formatDistance(it, state) },
                {},
                { _, _ -> },
                {},
                {},
                {},
                { _, _ -> },
                { _, _, _ -> },
                {},
                activity = { actions.add("run:$it") },
            )
        }
        press("Recorded · View run")
        compose.runOnIdle { assertEquals(listOf("run:run/today"), actions) }
    }

    /** NAV-01: a session that is gone says so and offers a way on. */
    @Test
    fun aMissingSessionIsExplained() {
        show { StrengthSessionMissing({ actions.add("programme") }, { actions.add("history") }) }
        compose.onNodeWithText("Session unavailable").assertExists()
        press("Open workout history")
        compose.runOnIdle { assertEquals(listOf("history"), actions) }
    }

    /** DOC-01: the safety advice both platforms show. */
    @Test
    fun theSafetyAdviceNamesTheSignsToStop() {
        show { FitnessGuidanceCard() }
        compose.onNodeWithText("chest pain", substring = true).assertExists()
    }
}
