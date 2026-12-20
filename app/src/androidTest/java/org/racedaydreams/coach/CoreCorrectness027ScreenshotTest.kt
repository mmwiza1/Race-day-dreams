package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.GymWarmupGuidanceCard
import org.racedaydreams.coach.strength.GymWarmupReasons
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthSession

/**
 * 0.27 10C evidence: real Compose rendering of the changed surfaces on the emulator. Images are
 * written to the app's external files directory under core-correctness-0.27/ and pulled by adb.
 */
@RunWith(AndroidJUnit4::class)
class CoreCorrectness027ScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun save(name: String) {
        compose.waitForIdle()
        val image = compose.onNodeWithTag("shot").captureToImage().asAndroidBitmap()
        val dir = File(context.getExternalFilesDir(null), "core-correctness-0.27").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                Surface(Modifier.testTag("shot")) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                        content()
                    }
                }
            }
        }

    private fun run(provider: String, metres: Double = 5000.0, seconds: Long = 1800) =
        ActivityRecord(
            "run-$provider",
            SourceIdentity(provider, "record-$provider", "local"),
            Instant.parse("2026-11-15T09:00:00Z"),
            Instant.parse("2026-11-15T09:00:00Z").plusSeconds(seconds),
            ZoneOffset.UTC,
            null,
            metres,
            Duration.ofSeconds(seconds),
            null, null, null, null, null, null,
            emptyList(), emptyList(), null, null,
        )

    @Test
    fun runCorrectionForm() {
        show { SharedRunManagement(run("manual"), false, false, { _, _ -> }, {}) }
        compose.onNodeWithText("Correct distance or time").performScrollTo().performClick()
        save("ux26-002-correct-app-run")
    }

    @Test
    fun runDeleteConfirmation() {
        show { SharedRunManagement(run("manual"), false, false, { _, _ -> }, {}) }
        compose.onNodeWithText("Delete run…", substring = true).performScrollTo().performClick()
        save("ux26-002-delete-confirmation")
    }

    @Test
    fun importedRunIsReadOnly() {
        show { SharedRunManagement(run("health-connect"), false, false, { _, _ -> }, {}) }
        save("ux26-002-imported-run-read-only")
    }

    @Test
    fun discardRunConfirmation() {
        show {
            ActiveRunPanel(
                RunMetricsEngine.Status(40.0, 159000, 159000, null, "GPS ready", false),
                null, null, null, null, null, false, {},
            )
        }
        compose.onNodeWithText("Finish & save").performScrollTo().performClick()
        compose.onNodeWithText("Discard run").performClick()
        compose.onNodeWithText("Discard this run?").assertIsDisplayed()
        // The dialog is a separate window: capture the whole screen root for it.
        compose.waitForIdle()
        val image = compose.onAllNodes(isDialog()).onFirst().captureToImage().asAndroidBitmap()
        val dir = File(context.getExternalFilesDir(null), "core-correctness-0.27").apply { mkdirs() }
        File(dir, "ux26-030-discard-confirmation.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun warmUpUnavailableReason() {
        show {
            GymWarmupGuidanceCard(
                "slot", "bench-press", null, false, GymWarmupReasons.ALREADY_WORKED, true,
                MassUnit.KG, { _, _ -> }, {},
            )
        }
        compose.onAllNodes(hasClickAction()).onFirst().performClick()
        save("ux26-020-warm-up-reason")
    }

    @Test
    fun implausibleImportedDistanceNotice() {
        show {
            SharedRecordedRunSummary(run("health-connect", 100_000.0, 600), { "%.1f km".format(it / 1000) }, null)
        }
        save("pa26-017-implausible-imported-distance")
    }

    @Test
    fun partiallyCompletedWorkoutInCalendar() {
        val today = LocalDate.of(2026, 11, 17)
        val bench = requireNotNull(ExerciseCatalog.definition("bench-press")).exercise()
        val session =
            StrengthSession(
                "partial-session",
                today.atTime(7, 0).toInstant(ZoneOffset.UTC),
                ZoneOffset.UTC,
                Duration.ofMinutes(25),
                null,
                null,
                listOf(
                    StrengthSession.ExerciseSets(
                        bench,
                        listOf(StrengthSession.SetEntry("s1", 5, 60.0, null, false)),
                    )
                ),
            )
        val dates =
            object : CoachCalendarDates by AndroidCoachCalendarDates {
                override fun today() = today
            }
        compose.setContent {
            MaterialTheme {
                Surface(Modifier.testTag("shot")) {
                    SharedActivityCalendarScreen(
                        CoachUiState(
                            loading = false,
                            calendarView = "Week",
                            strengthSessions = listOf(session),
                            partialStrengthSessions = setOf("partial-session"),
                        ),
                        onViewChange = {},
                        workout = {},
                        strength = {},
                        activity = {},
                        dates = dates,
                        distanceLabel = { "" },
                        history = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Partially completed", substring = true).performScrollTo()
        save("ux26-013-calendar-partially-completed")
    }
}
