package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.race.*

/** 0.30 screens with a really planned season, at the text sizes people use. Synthetic data. */
@RunWith(AndroidJUnit4::class)
class HybridCoaching030LayoutTest {
    @get:Rule val compose = createComposeRule()

    private var scale by mutableStateOf(1f)
    private var dark by mutableStateOf(false)
    private var width by mutableStateOf(411)

    private val start = LocalDate.of(2027, 1, 4)
    private val races =
        listOf(
            race("Spring", start.plusDays(83), RacePriority.B),
            race("City", start.plusDays(111), RacePriority.A),
            race("Coast", start.plusDays(139), RacePriority.B),
        )
    private val profile =
        UserProfile(
            races[1].goal,
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                4,
                DayOfWeek.SUNDAY,
                setOf(DayOfWeek.WEDNESDAY),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun race(name: String, date: LocalDate, priority: RacePriority) =
        SeasonRace(
            name,
            RaceGoal(RaceDistance.HALF_MARATHON, "$name Half", date, GoalMode.FINISH, null),
            priority,
        )

    private fun state(): CoachUiState {
        val at = start.atStartOfDay(ZoneOffset.UTC).toInstant()
        val baseline =
            BaselineEngine.applyManualOverlay(
                RunnerBaseline.empty(at.minusSeconds(84 * 86_400L), at),
                ManualBaselineInput(28.0, 4.0, 12.0, null, null, null, null, 8),
                at,
            )
        val plan =
            RaceSeasonPlanner.build(
                    PlanRequest(
                        profile, baseline, start, emptySet(), emptyList(), null, "BALANCED", 12.0, null,
                    ),
                    RaceSeason(races),
                )
                .plan
        val version =
            PlanVersion("v", plan.id(), 1, at, "Created", profile, "Synthetic", plan)
        return CoachUiState(
            loading = false,
            profile = profile,
            currentPlan = version,
            planVersions = listOf(version),
            races = races,
        )
    }

    private fun on(day: LocalDate) =
        object : CoachCalendarDates by AndroidCoachCalendarDates {
            override fun today() = day
        }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(Modifier.width(width.dp).testTag("shot")) { content() }
                }
            }
        }

    private fun look(size: Float, darkTheme: Boolean = false, columns: Int = 411) {
        compose.runOnIdle {
            scale = size
            dark = darkTheme
            width = columns
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = compose.onNodeWithTag("shot").captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "hybrid-coaching-0.30").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** Every rendered line ends at a space, a hyphen or the end of the text. */
    private fun assertWordsWhole() {
        val nodes =
            compose
                .onAllNodes(
                    SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                    useUnmergedTree = true,
                )
                .fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty())
        for (node in nodes) {
            val results = mutableListOf<TextLayoutResult>()
            compose.runOnUiThread {
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            }
            val layout = results.firstOrNull() ?: continue
            val text = layout.layoutInput.text.text
            for (line in 0 until layout.lineCount - 1) {
                val end = layout.getLineEnd(line)
                if (end in 1 until text.length)
                    assertTrue(
                        "\"$text\" splits a word at $end (width $width, text ×$scale)",
                        !text[end - 1].isLetterOrDigit() || !text[end].isLetterOrDigit(),
                    )
            }
        }
    }

    @Test
    fun oneProgrammeHoldsEveryRaceAndEasesBetweenThem() {
        val state = state()
        val runs = state.currentPlan!!.plan().workouts()
        assertEquals(
            races.map { it.date },
            runs.filter { it.category() == WorkoutCategory.RACE }.map { it.date() },
        )
        val after = runs.filter { it.date() > races[0].date && it.date() <= races[0].date.plusDays(7) }
        assertTrue(after.isNotEmpty())
        assertTrue(after.none { AdaptiveCoaching.isQuality(it.category()) })

        show {
            SharedTrainingPlanScreen(
                state,
                on(races[0].date.minusDays(6)),
                { "${friendlyDate(it)} – ${friendlyDate(it.plusDays(6))}" },
                { formatDistance(it, state) },
                {},
                { _, _ -> },
                {},
                {},
                {},
                { _, _ -> },
                { _, _, _ -> },
                {},
                {},
            )
        }
        look(1f)
        compose.onAllNodesWithContentDescription("28", substring = true).onLast().performScrollTo()
        capture("16-plan-race-week")
        compose.onNodeWithContentDescription("Next week", substring = true).performScrollTo().performClick()
        compose.onAllNodesWithContentDescription("Sunday", substring = true).onLast().performScrollTo()
        capture("17-plan-recovery-between-races")
        for (size in listOf(1.3f, 2f)) {
            look(size, columns = 360)
            assertWordsWhole()
        }
    }

    @Test
    fun racesReadWellInDarkAndLargeText() {
        val state = state()
        show {
            SharedRaceSeason(
                state,
                on(start.plusDays(40)),
                RaceSeasonActions({ "new" }, { _, done, _ -> done() }, {}, {}, {}),
                {},
                {},
            ) { label, value, change ->
                DateInput(label, value, change)
            }
        }
        for (columns in listOf(320, 360, 411)) for (size in listOf(1f, 1.3f, 2f)) {
            look(size, columns = columns)
            assertWordsWhole()
        }
        look(1.3f, darkTheme = true)
        capture("18-races-dark-130-text")
    }

    @Test
    fun aStrengthDayWithoutAProgrammeSaysWhatToDoOnStrength() {
        val wednesday = start.plusDays(2)
        val opened = mutableListOf<String>()
        val state = state().copy(plannedClimbs = listOf(PlannedClimb("climb", wednesday)))
        show {
            Column(Modifier.padding(16.dp)) {
                StrengthHomeNotes(state, wednesday, { opened += it }, null)
            }
        }
        for (columns in listOf(320, 411)) for (size in listOf(1f, 1.3f, 2f)) {
            look(size, columns = columns)
            assertWordsWhole()
        }
        look(1f)
        compose.onNodeWithText("Climbing today").assertExists()
        compose
            .onNodeWithText("Create a strength programme")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(listOf("gym-programme-templates"), opened)
        capture("19-strength-day-without-programme")
    }
}
