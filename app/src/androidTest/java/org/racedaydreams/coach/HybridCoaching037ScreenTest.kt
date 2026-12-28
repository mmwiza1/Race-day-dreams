package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment

/**
 * 0.37 23C and 23E: the coordination note with its choices, what counts against the plan, weeks
 * without a plan and the calendar's first view. The training is invented. Pictures go to the app's
 * files for review.
 */
@RunWith(AndroidJUnit4::class)
class HybridCoaching037ScreenTest {
    @get:Rule val compose = createComposeRule()

    /** A Thursday, so the week has days on both sides. */
    private val today = LocalDate.of(2026, 11, 19)
    private val monday = today.minusDays(3)
    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)
    private var narrow by mutableStateOf(false)

    private fun at(date: LocalDate, hour: Int = 9): Instant =
        date.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant()

    private fun run(id: String, date: LocalDate, km: Double, planned: String? = null) =
        ActivityRecord(
            id,
            SourceIdentity("rdd", id, null),
            at(date),
            at(date).plusSeconds(3600),
            ZoneOffset.UTC,
            ZoneOffset.UTC,
            km * 1000,
            Duration.ofMinutes(50),
            null,
            null,
            null,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    private fun planned(id: String, date: LocalDate, category: WorkoutCategory, km: Double) =
        PlannedWorkout(id, date, category, km, null, emptyList(), "Example")

    private val profile =
        UserProfile(
            RaceGoal(RaceDistance.GENERAL_FITNESS, "", null, GoalMode.FINISH, null),
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY),
                3,
                DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun plan(created: Instant, vararg workouts: PlannedWorkout) =
        PlanVersion(
            "v1",
            "plan",
            1,
            created,
            "Example",
            profile,
            "",
            TrainingPlan("plan", monday, monday.plusWeeks(8), emptyList(), workouts.toList()),
        )

    private fun presentation(state: CoachUiState) =
        HomePresentation(
            { today },
            { "Thursday, 19 November" },
            ::friendlyDate,
            ::shortDate,
            ::workoutName,
            ::decimal,
            ::formatPaceSeconds,
            ::displayActivityDate,
            { formatDistance(it, state) },
            { it },
            { it.atZone(ZoneId.systemDefault()).toLocalDate() },
        )

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(
                        (if (narrow) Modifier.width(320.dp) else Modifier.fillMaxSize()),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        content()
                    }
                }
            }
        }

    private fun capture(name: String) {
        compose.waitForIdle()
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        val folder = File(app.filesDir, "hybrid-0.37").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** Light, dark, 200% text and a 320 dp wide phone, each with [node] in view. */
    private fun everyLook(name: String, node: () -> SemanticsNodeInteraction) {
        fun look(suffix: String) {
            node().performScrollTo().assertIsDisplayed()
            capture("$name-$suffix")
        }
        look("light")
        dark = true
        look("dark")
        dark = false
        narrow = true
        look("narrow")
        scale = 2f
        look("narrow-large")
        narrow = false
        scale = 1f
        compose.waitForIdle()
    }

    private fun home(state: () -> CoachUiState, keep: (String) -> Unit, choose: (String) -> Unit, later: (String) -> Unit = {}) =
        show {
            SharedHomeScreen(
                state = state(),
                presentation = presentation(state()),
                strengthContent = {},
                weekly = {},
                baseline = {},
                assessment = {},
                history = {},
                plan = {},
                workout = {},
                record = {},
                quick = {},
                race = {},
                noteActions =
                    object : NoteActions {
                        override fun keepAsPlanned(key: String) = keep(key)

                        override fun acceptAdvice(
                            sessionId: String,
                            option: org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option,
                        ) = choose(sessionId)

                        override fun notNow(key: String) = later(key)

                        override fun notesSeen() = Unit
                    },
            )
        }

    @Test
    fun aClashOffersOneChangeAndKeepingThePlan() {
        val legs =
            plannedStrength(
                "gym-legs",
                today,
                "Lower body strength",
                at(monday),
                plannedSet("back-squat", 5, 5..8),
                plannedSet("romanian-deadlift", 4, 6..10),
            )
        var state by mutableStateOf(
            CoachUiState(
                loading = false,
                profile = profile,
                currentPlan =
                    plan(
                        at(monday.minusDays(7)),
                        planned("fast", today.plusDays(1), WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0),
                    ),
                gymProgramme = strengthProgramme("gym", monday, at(monday), legs),
            )
        )
        val later = mutableListOf<String>()
        val chosen = mutableListOf<String>()
        val kept = mutableListOf<String>()
        home({ state }, { kept += it }, { chosen += it }, { later += it })
        everyLook("note") { compose.onNodeWithText("Keep it every week") }
        compose
            .onNodeWithText("Only the session you choose changes", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose
            .onNode(hasText("fewer sets", substring = true, ignoreCase = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        compose.runOnIdle { assertEquals("gym-legs", chosen.single()) }
        compose.onNodeWithText("Keep it every week").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, kept.size) }
        // "Not now": one quiet line, and the whole note one tap behind it.
        compose.onNodeWithText("Not now").performScrollTo().performClick()
        compose.runOnIdle {
            state =
                state.copy(
                    seenNotes = NoteLifecycle.later(later.single(), emptyList(), emptySet(), today)
                )
        }
        compose.onNodeWithText("Keep it every week").assertDoesNotExist()
        everyLook("note-quiet") { compose.onNodeWithTag("open-suggestions") }
        compose.onNodeWithTag("open-suggestions").performScrollTo().performClick()
        compose.onNodeWithText("Keep it every week").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Not now").assertDoesNotExist()
    }

    /** Home must not lead with a workout the athlete has just decided to leave out. */
    @Test
    fun aGymSessionLeftOutForRestIsNotOfferedAgain() {
        val state =
            CoachUiState(
                loading = false,
                gymProgramme =
                    strengthProgramme(
                        "gym",
                        monday,
                        at(monday),
                        plannedStrength(
                            "gym-legs",
                            today,
                            "Lower body strength",
                            at(monday),
                            plannedSet("back-squat", 5, 5..8),
                        ),
                    ),
            )
        val rest =
            AcceptedAdjustment(
                "rest",
                "check",
                at(today),
                AcceptedAdjustment.Target.STRENGTH,
                "gym-legs",
                today,
                AcceptedAdjustment.Option.REST,
            )
        val shown = mutableStateOf(state)
        show {
            SharedHomeScreen(
                state = shown.value,
                presentation = presentation(shown.value),
                strengthContent = {},
                weekly = {},
                baseline = {},
                assessment = {},
                history = {},
                plan = {},
                workout = {},
                record = {},
                quick = {},
                race = {},
            )
        }
        compose.onNodeWithText("Start strength workout").assertExists()
        compose.runOnIdle { shown.value = state.copy(adjustments = listOf(rest)) }
        compose.onNodeWithText("Start strength workout").assertDoesNotExist()
        compose.onNodeWithText("Resting instead").assertExists()
        compose.onNodeWithText("View strength session").assertExists()
    }

    @Test
    fun trainingWithoutAPlanIsDescribed() {
        val state =
            CoachUiState(
                loading = false,
                profile = profile,
                activities =
                    listOf(
                        run("a", monday.minusDays(6), 12.0),
                        run("b", monday.minusDays(3), 8.5),
                    ),
            )
        var page by mutableStateOf("home")
        show {
            if (page == "home")
                CoachPage {
                    SharedHomeCoachingCard(
                        org.racedaydreams.domain.presentation.HomeCoachingSummary.from(
                            null,
                            lastWeek = "2 runs (20.5 km)",
                        )
                    ) {}
                }
            else CoachPage { WeeklyReviewWithoutPlan(state, today) { formatDistance(it, state) } }
        }
        compose.onNodeWithText("Still learning your training").assertDoesNotExist()
        compose.onNodeWithText("Last week: 2 runs (20.5 km).").assertIsDisplayed()
        compose.onNodeWithText("Plan recommendation", substring = true).assertDoesNotExist()
        page = "review"
        everyLook("no-plan") {
            compose.onNodeWithText("Last week you did 2 runs (20.5 km).")
        }
    }

    @Test
    fun progressCountsFromTheDayThePlanBegan() {
        // The plan began on Wednesday; Monday's run is recorded but was never part of it.
        val version =
            plan(
                at(monday.plusDays(2), 6),
                planned("wed", monday.plusDays(2), WorkoutCategory.EASY_RUN, 5.0),
                planned("sun", monday.plusDays(6), WorkoutCategory.LONG_RUN, 15.0),
            )
        val state =
            CoachUiState(
                loading = false,
                profile = profile,
                activities =
                    listOf(
                        run("before", monday, 14.5),
                        run("done", monday.plusDays(2), 5.0, planned = "wed"),
                    ),
                planVersions = listOf(version),
                currentPlan = version,
            )
        show {
            SharedProgressDashboard(
                state,
                presentation(state),
                { it.atZone(ZoneId.systemDefault()).toLocalDate() },
                ProgressLink.entries.toList(),
                {},
            ) {}
        }
        compose.onNodeWithTag("kpi-Distance").assert(hasText("19.5", substring = true))
        compose
            .onNodeWithTag("week-planned-distance")
            .assert(hasText("planned this week · 25%", substring = true))
            .assert(hasText("Your plan began on", substring = true))
        compose.onNodeWithTag("kpi-Planned sessions").performScrollTo().assert(hasText("1 / 2"))
        everyLook("progress-week") { compose.onNodeWithTag("week-planned-distance") }
    }

    @Test
    fun theCalendarOpensOnTodayAndWhatIsNext() {
        val state =
            CoachUiState(
                loading = false,
                profile = profile,
                currentPlan =
                    plan(
                        at(monday.minusDays(7)),
                        planned("tue", monday.plusDays(1), WorkoutCategory.EASY_RUN, 6.0),
                        planned("fri", today.plusDays(1), WorkoutCategory.TEMPO_THRESHOLD_RUN, 8.0),
                    ),
            )
        assertEquals("Week", state.calendarView)
        show {
            SharedActivityCalendarScreen(
                state,
                onViewChange = {},
                workout = {},
                strength = {},
                activity = {},
                dates =
                    object : CoachCalendarDates by AndroidCoachCalendarDates {
                        override fun today() = this@HybridCoaching037ScreenTest.today
                    },
                distanceLabel = { formatDistance(it, state) },
                history = {},
            )
        }
        fun top(text: String) =
            compose
                .onAllNodesWithText(text, substring = true)
                .onFirst()
                .fetchSemanticsNode()
                .positionInRoot
                .y
        val next = top("Tempo")
        val earlier = top("Earlier this week")
        assertTrue(next < earlier)
        assertTrue(earlier < top("Easy run"))
        capture("calendar-light")
        dark = true
        everyLook("calendar-week") { compose.onNodeWithText("Earlier this week") }
        compose.onNodeWithTag("calendar-next-week").performScrollTo().performClick()
        compose
            .onNodeWithText("Week of ${AndroidCoachCalendarDates.label(monday.plusWeeks(1))}")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Earlier this week").assertDoesNotExist()
    }
}
