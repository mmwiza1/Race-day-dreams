package org.racedaydreams.coach

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.hyrox.HyroxActions
import org.racedaydreams.coach.theme.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*

/**
 * 0.35: the HYROX pages of a race on the real screen, with invented training. Each page is also
 * saved as a picture for review, in both themes and with large text.
 */
@RunWith(AndroidJUnit4::class)
class Hyrox035ScreenTest {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.of(2027, 3, 1)
    private var state by mutableStateOf(CoachUiState(loading = false))
    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)
    private var reviewed: GymWorkoutDefinition? = null

    private fun race(days: Long, result: HyroxResult? = null) =
        SeasonRace(
            "race$days",
            RaceGoal(
                RaceDistance.HYROX,
                "City HYROX",
                today.plusDays(days),
                GoalMode.TARGET_TIME,
                Duration.ofMinutes(95),
            ),
            RacePriority.A,
            if (result == null) RaceState.UPCOMING else RaceState.COMPLETED,
            effort = if (result == null) RaceEffort.UNKNOWN else RaceEffort.HARD,
            hyrox = HyroxRace.starting(HyroxDivision.WOMEN).copy(result = result),
        )

    /** One workout with timed efforts at three stations. */
    private fun workout(daysAgo: Long, seconds: Long): StrengthSession {
        val rows =
            listOf(HyroxStation.SKI, HyroxStation.SLED_PUSH, HyroxStation.ROW).map { station ->
                val base = ExerciseCatalog.definition(station.exerciseId)!!.exercise()
                val sled = station == HyroxStation.SLED_PUSH
                val metres = if (sled) 50.0 else 1000.0
                StrengthSession.ExerciseSets(
                    if (sled) base
                    else
                        ExerciseMeasurements.recordedBy(
                            base,
                            StrengthExercise.MeasurementProfile.DISTANCE,
                        ),
                    listOf(
                        StrengthSession.SetEntry(
                            "$daysAgo-${station.name}",
                            0,
                            if (sled) 102.0 else 0.0,
                            null,
                            false,
                            null,
                            metres,
                            null,
                            measures =
                                SetMeasures(
                                    seconds = if (sled) 170 else seconds,
                                    sledIncluded = true.takeIf { sled },
                                ),
                        )
                    ),
                )
            }
        return StrengthSession(
            "w$daysAgo",
            today.minusDays(daysAgo).atTime(18, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC,
            Duration.ofMinutes(50),
            7.0,
            null,
            rows,
        )
    }

    private fun show(race: SeasonRace) {
        state =
            CoachUiState(
                loading = false,
                races = listOf(race),
                strengthSessions = listOf(workout(3, 285), workout(17, 292), workout(31, 301)),
            )
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        SharedRaceDay(
                            state,
                            today,
                            ::friendlyDate,
                            ::decimal,
                            ::formatPaceSeconds,
                            { _, _, _ -> },
                            {},
                            {},
                            checklist = { goal ->
                                SharedRaceChecklist(goal, { false }, { _, _, _ -> })
                            },
                            raceId = state.races.single().id,
                            hyrox =
                                HyroxActions(
                                    review = { workout, _ -> reviewed = workout },
                                    save = { changed, saved, _ ->
                                        state = state.copy(races = listOf(changed))
                                        saved()
                                    },
                                ),
                        )
                    }
                }
            }
        }
        ready()
    }

    private fun ready() {
        compose.waitUntil(30_000) {
            compose.onAllNodesWithText("Reading your training…").fetchSemanticsNodes().isEmpty()
        }
        compose.waitForIdle()
    }

    private fun open(page: String) {
        compose.onNodeWithTag("hyrox-page-$page").performScrollTo().performClick()
        ready()
    }

    private fun see(text: String) =
        compose.onAllNodesWithText(text, substring = true).onFirst().performScrollTo()

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.filesDir, "hyrox-0.35").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun thePagesBeforeARaceSayWhatIsKnown() {
        show(race(40))
        see("What helps most now").assertIsDisplayed()
        capture("01-overview")
        see("3 of 8").assertIsDisplayed()
        see("Not recorded yet").assertIsDisplayed()
        open("STATIONS")
        see("Not assessed yet").assertExists()
        compose.onNodeWithText("SkiErg").performScrollTo().performClick()
        see("0:07 faster than the time before").assertIsDisplayed()
        capture("02-station")
        open("PACING")
        see("Your target, divided").assertIsDisplayed()
        capture("03-pacing")
        open("PRACTICE")
        see("You review the workout before anything starts").assertExists()
        compose.onNodeWithText("Part of the race", substring = true).performScrollTo().performClick()
        see("Think about this first").assertIsDisplayed()
        capture("04-practice")
        compose.onNodeWithTag("hyrox-review-practice").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(8, reviewed!!.slots().size) }
        dark = true
        open("RACE_DAY")
        see("The race, in order").assertIsDisplayed()
        capture("05-race-day-dark")
        see("Plan to race without your phone").assertIsDisplayed()
        assertEquals(
            0,
            compose.onAllNodesWithText("Phone charged").fetchSemanticsNodes().size,
        )
        compose.onNodeWithTag("hyrox-page-RESULT").assertDoesNotExist()
        dark = false
        scale = 2f
        open("OVERVIEW")
        see("What helps most now").assertIsDisplayed()
        capture("06-overview-large")
        open("STATIONS")
        see("Wall balls").assertIsDisplayed()
        capture("07-stations-large")
    }

    /** The calendar's own typed entry, in the order this phone writes a date. */
    private fun chooseDate(label: String, date: LocalDate) {
        compose.onNodeWithText("$label: Choose date").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Switch to text input mode").performClick()
        val context =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val pattern =
            android.text.format.DateFormat.getDateFormatOrder(context).joinToString("") {
                when (it) {
                    'M' -> "MM"
                    'd' -> "dd"
                    else -> "yyyy"
                }
            }
        compose
            .onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
            .performTextReplacement(
                date.format(java.time.format.DateTimeFormatter.ofPattern(pattern))
            )
        compose.onNodeWithText("Choose date").performClick()
        compose.waitForIdle()
    }

    @Test
    fun aNewRaceAsksForItsCategoryAndWhatTheAthleteCanDo() {
        val saved = mutableListOf<SeasonRace>()
        val real = LocalDate.now()
        state =
            CoachUiState(
                loading = false,
                profile =
                    UserProfile(
                        race(98).goal,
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
                    ),
                races = emptyList(),
            )
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SharedRaceSeason(
                        state,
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
                        {},
                        {},
                    )
                }
            }
        }
        compose.onAllNodesWithText("Add a race").onLast().performScrollTo().performClick()
        compose.onAllNodesWithText("HYROX").onFirst().performScrollTo().performClick()
        chooseDate("Race date", real.plusWeeks(14))
        capture("10-race-goal")
        // Saving without a category explains what is missing.
        compose.onNodeWithText("Save race").performScrollTo().performClick()
        see("Choose your category").assertIsDisplayed()
        assertTrue(saved.isEmpty())
        compose.onNodeWithText("Women", substring = false).performScrollTo().performClick()
        // The message goes once the category is chosen.
        compose.onAllNodesWithText("Choose your category.").assertCountEquals(0)
        capture("11-category")
        compose.onNodeWithText("Minutes for a gym session").performScrollTo()
        capture("12-assessment")
        compose.onNodeWithText("Save race").performScrollTo()
        capture("13-feasibility")
        compose.onNodeWithText("Save race").performClick()
        compose.waitForIdle()
        assertEquals(HyroxDivision.WOMEN, saved.single().hyrox!!.division)
        assertEquals(HyroxStandards.SEASON_2026_27.id, saved.single().hyrox!!.standardId)
    }

    @Test
    fun aResultIsTypedCheckedSavedAndCorrected() {
        show(race(-1))
        compose.onNodeWithTag("hyrox-page-PRACTICE").assertDoesNotExist()
        compose.onNodeWithTag("hyrox-save-result").performScrollTo().performClick()
        see("Add at least one time").assertIsDisplayed()
        compose
            .onNodeWithText("Finishing time, such as 1:25:07")
            .performScrollTo()
            .performTextInput("1:37:20")
        capture("08-result-form")
        compose.onNodeWithTag("hyrox-save-result").performScrollTo().performClick()
        ready()
        see("2:20 slower than your target").assertIsDisplayed()
        see("16 parts have no time").assertIsDisplayed()
        capture("09-result")
        compose.onNodeWithText("Correct this result").performScrollTo().performClick()
        compose
            .onNodeWithText("Finishing time, such as 1:25:07")
            .performScrollTo()
            .performTextReplacement("1:34:00")
        compose.onNodeWithTag("hyrox-save-result").performScrollTo().performClick()
        ready()
        see("1:00 faster than your target").assertIsDisplayed()
        val result = state.races.single().hyrox!!.result!!
        assertEquals(5640L, result.finishSeconds)
        assertTrue(result.runSeconds.isEmpty())
    }
}
