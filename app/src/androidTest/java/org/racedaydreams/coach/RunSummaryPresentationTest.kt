package org.racedaydreams.coach

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity

@RunWith(AndroidJUnit4::class)
class RunSummaryPresentationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun elapsedPaceUsesChosenUnitsAndDoesNotSubstituteMovingTime() {
        val recorded = record(1000.0, 140.0, 160.0)
        assertEquals("10:00/km", recordedElapsedPace(recorded, false))
        assertEquals("16:06/mi", recordedElapsedPace(recorded, true))
        assertNull(recordedElapsedPace(record(null, null, null), false))
        assertNull(recordedElapsedPace(record(0.0, null, null), false))
        assertEquals(Duration.ofSeconds(500), recorded.movingTime())
        assertEquals(Duration.ofSeconds(600), recorded.elapsedTime())
    }

    @Test
    fun largeTextSummaryScrollsAndKeepsMeasuredAndCalculatedValuesDistinct() {
        val recorded = record(1000.0, 140.0, 160.0)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                RaceDayTheme(darkTheme = true, dynamicColour = false) {
                    CoachPage {
                        RecordedRunSummary(recorded, CoachUiState())
                        RecordedHeartRateSummary(recorded)
                    }
                }
            }
        }
        // 0.29 UX26-007: a paused run leads with moving time and its own pace; elapsed is labelled.
        compose.onNodeWithText("Moving time").assertExists()
        compose.onNodeWithText("0:08:20").assertExists()
        compose.onNodeWithText("8:20/km").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithText("Elapsed time, including pauses: 0:10:00 · 10:00/km")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Average heart rate").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("140.0 bpm").assertExists()
        compose.onNodeWithText("Highest heart rate").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("160.0 bpm").assertExists()
        assertEquals(140.0, recorded.averageHeartRate()!!, 0.0)
    }

    /** OUT-06: the words were cut to "Distance", at the size of a figure. */
    @Test
    fun aRunWithoutDistanceSaysSoInWholeWords() {
        var scale by androidx.compose.runtime.mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                RaceDayTheme(darkTheme = false, dynamicColour = false) {
                    CoachPage { RecordedRunSummary(record(null, null, null), CoachUiState()) }
                }
            }
        }
        for (size in listOf(1f, 1.5f, 2f)) {
            scale = size
            compose.waitForIdle()
            val words = compose.onNodeWithText("Distance unavailable", useUnmergedTree = true)
            words.performScrollTo().assertIsDisplayed()
            val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            words.performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
            ) {
                it(layouts)
            }
            val layout = layouts.single()
            val text = layout.layoutInput.text.text
            val space = words.fetchSemanticsNode().size
            assertEquals(text.length, layout.getLineEnd(layout.lineCount - 1))
            assertTrue(
                "Lower part cut at text x$size",
                layout.getLineBottom(layout.lineCount - 1) <= space.height + 1f,
            )
            for (line in 0 until layout.lineCount) {
                assertFalse("Shortened at text x$size", layout.isLineEllipsized(line))
                assertTrue(
                    "Wider than its place at text x$size",
                    layout.getLineRight(line) <= space.width + 1f,
                )
                val end = layout.getLineEnd(line)
                assertTrue(
                    "A word is split at text x$size",
                    end == text.length || text[end - 1] == ' ',
                )
            }
        }
    }

    /** OUT-01: a read that fails is not "nothing unfinished". */
    @Test
    fun aFailedReadOfUnfinishedTrainingIsTriedAgain() {
        val climb =
            org.racedaydreams.domain.presentation.UnfinishedWork(
                org.racedaydreams.domain.presentation.UnfinishedWork.Kind.BOULDERING,
                Instant.parse("2026-12-30T09:00:00Z"),
                null,
            )
        val reads = java.util.concurrent.atomic.AtomicInteger()
        var shown by androidx.compose.runtime.mutableStateOf(0)
        compose.setContent {
            val found =
                rememberUnfinishedWork(
                    {
                        when (reads.incrementAndGet()) {
                            1,
                            2 -> error("The database is busy")
                            3 -> listOf(climb)
                            else -> error("Still busy")
                        }
                    },
                    shown,
                )
            RaceDayTheme(darkTheme = false, dynamicColour = false) {
                UnfinishedWorkCard(found, { "today" }) {}
            }
        }
        compose.waitUntil(15_000) {
            compose
                .onAllNodesWithText("Unfinished bouldering session")
                .fetchSemanticsNodes()
                .size == 1
        }
        assertEquals(3, reads.get())
        // Shown again while every read fails: what was found stays.
        shown = 1
        compose.waitUntil(20_000) { reads.get() == 7 }
        compose.onNodeWithText("Unfinished bouldering session").assertExists()
    }

    @Test
    fun reviewTenKilometreRunSummary() {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        val dark = arguments.getString("part2Evidence") == "dark" || large
        val start = Instant.parse("2026-11-29T07:30:00Z")
        val run =
            ActivityRecord(
                "review-summary",
                SourceIdentity("rdd", "review-summary", null),
                start,
                start.plusSeconds(3161),
                ZoneOffset.UTC,
                ZoneOffset.UTC,
                10240.0,
                Duration.ofSeconds(3118),
                148.0,
                171.0,
                null,
                null,
                null,
                null,
                emptyList(),
                emptyList(),
                null,
                null,
            )
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (large) 2f else 1f)
            ) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    org.racedaydreams.coach.theme.DisciplineAppearance(
                        emptyMap(),
                        org.racedaydreams.domain.settings.ColourDiscipline.RUNNING,
                    ) {
                        androidx.compose.material3.Surface(
                            color = androidx.compose.material3.MaterialTheme.colorScheme.background
                        ) {
                            CoachPage {
                                RecordedRunSummary(run, CoachUiState())
                                RecordedHeartRateSummary(run)
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("10.2 km").assertExists()
        compose.onNodeWithText("0:51:58").assertExists()
        compose.onNodeWithText("0:52:41", substring = true).assertExists()
        compose.reviewRootCapture(
            androidx.test.core.app.ApplicationProvider.getApplicationContext(),
            "run-summary",
        )
        compose.onNodeWithText("Highest heart rate").performScrollTo()
        compose.reviewRootCapture(
            androidx.test.core.app.ApplicationProvider.getApplicationContext(),
            "run-summary-heart-rate",
        )
    }

    @Test
    fun missingMeasurementsHaveHonestEmptyStates() {
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                CoachPage {
                    RecordedRunSummary(record(null, null, null), CoachUiState())
                    RecordedHeartRateSummary(record(null, null, null))
                }
            }
        }
        compose.onNodeWithText("Distance unavailable").assertExists()
        compose.onNodeWithText("Not available").assertExists()
        // 0.29 UX26-006: nothing was recorded, so there is no empty heart-rate section.
        compose.onNodeWithTag("recorded-heart-rate").assertDoesNotExist()
        compose.onNodeWithText("0 bpm").assertDoesNotExist()
        compose.onNodeWithText("Highest heart rate").assertDoesNotExist()
    }

    private fun record(distance: Double?, average: Double?, maximum: Double?): ActivityRecord {
        val start = Instant.parse("2026-11-01T10:00:00Z")
        return ActivityRecord(
            "summary-test",
            SourceIdentity("rdd", "summary-test", null),
            start,
            start.plusSeconds(600),
            ZoneOffset.UTC,
            ZoneOffset.UTC,
            distance,
            Duration.ofSeconds(500),
            average,
            maximum,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )
    }
}
