package org.racedaydreams.coach

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.application.CoachOperationRunner
import org.racedaydreams.coach.application.StrengthGoalCoordinator
import org.racedaydreams.coach.strength.*
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseConventions.Load
import org.racedaydreams.domain.strength.StrengthGoal.Priority
import org.racedaydreams.domain.strength.StrengthGoalTarget.Performance
import org.racedaydreams.storage.SqliteStrengthGoals

/** 0.33: the goal screens as ten kinds of athlete see them. Every person and set is invented. */
@RunWith(AndroidJUnit4::class)
class StrengthGoals033ScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val today = LocalDate.of(2027, 4, 20)
    private val now = today.atTime(12, 0).toInstant(ZoneOffset.UTC)
    private val set = today.minusWeeks(12).atTime(9, 0).toInstant(ZoneOffset.UTC)

    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)
    private var state by mutableStateOf(CoachUiState(loading = false))

    private val presentation =
        GoalPresentation(
            object : CoachCalendarDates by AndroidCoachCalendarDates {
                override fun today() = this@StrengthGoals033ScreenTest.today
            },
            { now },
            ::shortDate,
        )

    /** Presses reach a coordinator that has nothing stored, so no test touches saved goals. */
    private val actions by lazy {
        val runner = CoachOperationRunner(CoroutineScope(Dispatchers.Main), { state })
        StrengthGoalCoordinator(
            runner,
            SqliteStrengthGoals(AndroidSqlConnection.forApplication(context)),
            { now },
            { ZoneOffset.UTC },
            { "unused" },
        )
    }

    private fun goal(
        id: String,
        kind: StrengthGoalKind,
        target: StrengthGoalTarget,
        priority: Priority = Priority.PRIMARY,
        date: LocalDate? = null,
    ) = StrengthGoal(id, kind, target, priority, set, ZoneOffset.UTC, date)

    private val squat =
        goal(
            "squat", StrengthGoalKind.LOAD_AND_REPETITIONS,
            Performance("back-squat", 100.0, Load.TOTAL, 10), date = LocalDate.of(2027, 12, 1),
        )

    private fun workout(daysAgo: Long, id: String, reps: Int, kg: Double = 0.0, seconds: Long? = null) =
        StrengthSession(
            "$id-$daysAgo",
            today.minusDays(daysAgo).atTime(8, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC,
            Duration.ofMinutes(45),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(id)!!.exercise(),
                    (1..3).map {
                        StrengthSession.SetEntry("$id-$daysAgo-$it", reps, kg, 7.0, false, seconds, null)
                    },
                )
            ),
        )

    /** Rising 2.5 kg every second week, eleven weekly workouts, up to [top] for ten. */
    private fun rising(id: String, top: Double) =
        (0..10L).map { week -> workout(week * 7 + 1, id, 10, top - 2.5 * (week / 2)) }

    private val histories: Map<String, CoachUiState> by lazy {
        fun with(sessions: List<StrengthSession>, vararg goals: StrengthGoal) =
            CoachUiState(
                loading = false,
                strengthSessions = sessions,
                strengthGoals = StrengthGoals(goals.toList()),
            )
        val pullUps =
            goal("pull-ups", StrengthGoalKind.BODYWEIGHT_REPETITIONS, Performance("pull-up", repetitions = 10))
        val muscle =
            goal(
                "muscle", StrengthGoalKind.MUSCLE,
                StrengthGoalTarget.Muscles(setOf(ExerciseMetadata.BodyArea.CHEST, ExerciseMetadata.BodyArea.LATS)),
            )
        val bench =
            goal("bench", StrengthGoalKind.LOAD_AND_REPETITIONS, Performance("bench-press", 80.0, Load.TOTAL, 8))
        val pulls = (0..8L).map { workout(it * 7 + 2, "pull-up", (8 - it / 2).toInt()) }
        val races =
            listOf(2, 16, 30).map { day ->
                SeasonRace(
                    "r$day",
                    RaceGoal(
                        RaceDistance.HALF_MARATHON, "Race of $day May", LocalDate.of(2027, 5, day), GoalMode.FINISH, null,
                    ),
                    if (day == 2) RacePriority.A else RacePriority.B,
                )
            }
        mapOf(
            "01-new-athlete" to with(emptyList(), pullUps),
            "02-experienced" to with(rising("back-squat", 87.5), squat),
            "03-several-goals" to
                with(
                    rising("back-squat", 87.5) + pulls, squat,
                    pullUps.copy(priority = Priority.SECONDARY), muscle.copy(priority = Priority.SECONDARY),
                ),
            "04-weight-and-repetitions" to with(rising("bench-press", 72.5), bench),
            "05-bodyweight" to with(pulls, pullUps),
            "06-hold" to
                with(
                    (0..8L).map { workout(it * 7 + 2, "plank", 0, seconds = 100 - it * 5) },
                    goal("plank", StrengthGoalKind.HOLD, Performance("plank", seconds = 120)),
                ),
            "07-muscle" to with(rising("bench-press", 72.5) + pulls, muscle),
            "08-reached" to with(rising("back-squat", 100.0), squat),
            "09-level" to with((0..9L).map { workout(it * 5 + 1, "back-squat", 8, 85.0) }, squat),
            "10-interrupted" to
                with((0..5L).map { workout(it * 7 + 30, "back-squat", 10, 85.0) }, squat),
            "11-race-season" to with(rising("back-squat", 87.5), squat).copy(races = races),
        )
    }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(
                        Modifier.testTag("shot"),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        // A new athlete is a new screen, as when it is opened from a list.
                        key(state) { content() }
                    }
                }
            }
        }

    private fun look(next: CoachUiState, darkTheme: Boolean = false, size: Float = 1f) {
        compose.runOnIdle {
            state = next
            dark = darkTheme
            scale = size
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = compose.onNodeWithTag("shot").captureToImage().asAndroidBitmap()
        val folder = File(context.filesDir, "strength-goals-0.33").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun text(value: String) = compose.onNodeWithText(value, substring = true)

    @Test
    fun eachAthleteSeesTheirOwnNextStep() {
        state = histories.getValue("01-new-athlete")
        show {
            SharedStrengthGoalDetail(
                state, state.strengthGoals.open.first().id, presentation, actions, {}, {}, {}, {}, {},
            )
        }
        val expected =
            mapOf(
                "01-new-athlete" to "Finding your starting point",
                "08-reached" to "You reached this goal",
                "09-level" to "Level for a while",
                "10-interrupted" to "Coming back",
                "11-race-season" to "Holding for a race",
            )
        for ((name, history) in histories) {
            look(history)
            expected[name]?.let {
                assertTrue(name, compose.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty())
            }
            // No goal is ever turned into a percentage.
            assertEquals(name, 0, compose.onAllNodesWithText("%", substring = true).fetchSemanticsNodes().size)
            capture("$name-1")
            if (history.strengthGoals.open.first().exerciseId != null) {
                text("Your recorded sets").performScrollTo()
                capture("$name-2")
            }
            compose.onNodeWithText("In your programme").performScrollTo()
            capture("$name-3")
        }
        look(histories.getValue("02-experienced"), darkTheme = true)
        capture("dark-goal-1")
        compose.onNodeWithTag("goal-chart").performScrollTo()
        capture("dark-goal-2")
        look(histories.getValue("11-race-season"), size = 2f)
        capture("large-goal-1")
        compose.onNodeWithTag("goal-chart").performScrollTo()
        capture("large-goal-2")
    }

    @Test
    fun theOverviewListsGoalsAndWhereTheyCompete() {
        show { SharedStrengthGoals(state, presentation, {}, {}) }
        look(CoachUiState(loading = false))
        text("Goals are optional").assertExists()
        capture("overview-empty")
        val several = histories.getValue("03-several-goals")
        look(several.copy(races = histories.getValue("11-race-season").races))
        assertEquals(3, compose.onAllNodesWithTag("goal-card").fetchSemanticsNodes().size)
        text("Worth knowing").assertExists()
        capture("overview-1")
        text("Worth knowing").performScrollTo()
        capture("overview-2")
        look(several, darkTheme = true, size = 2f)
        capture("overview-dark-large")
        val done = squat.completed(now, StrengthGoalEvidence.achievement(squat, rising("back-squat", 100.0), now))
        look(several.copy(strengthGoals = StrengthGoals(listOf(done))))
        text("Goal history").performScrollTo().performClick()
        text("Completed on").assertExists()
        capture("overview-history")
    }

    @Test
    fun theStrengthTabShowsTheMainGoalFirst() {
        val opened = mutableListOf<String>()
        show {
            SharedStrengthDashboard(
                state, today, now, ::shortDate, ::friendlyDate, ::decimal, StrengthLink.entries.toList(),
                open = { opened += it.name }, openWorkout = {}, openGoal = { opened += it },
            )
        }
        look(CoachUiState(loading = false))
        compose.onNodeWithTag("strength-goals-open").performScrollTo().performClick()
        look(histories.getValue("03-several-goals"))
        compose.onNodeWithTag("strength-goal-open").performScrollTo()
        capture("strength-tab")
        compose.onNodeWithTag("strength-goal-open").performClick()
        assertEquals(listOf("GOALS", "squat"), opened)
    }

    @Test
    fun theFormExplainsWhatIsMissingAndJudgesOnlyRecordedSets() {
        show {
            SharedStrengthGoalForm(
                state, state.strengthGoals.open.firstOrNull()?.id, null, presentation, actions,
                { label, value, change -> DateInput(label, value, change) },
            ) {}
        }
        look(CoachUiState(loading = false))
        capture("form-new")
        compose.onNodeWithTag("goal-save").performScrollTo().performClick()
        compose.onNodeWithTag("goal-error").assertTextContains("Choose an exercise.")
        look(histories.getValue("11-race-season"))
        capture("form-edit-1")
        text("How realistic it looks").performScrollTo()
        capture("form-edit-2")
        text("What this is based on").assertExists()
        look(histories.getValue("02-experienced"), darkTheme = true, size = 2f)
        capture("form-large")
    }
}
