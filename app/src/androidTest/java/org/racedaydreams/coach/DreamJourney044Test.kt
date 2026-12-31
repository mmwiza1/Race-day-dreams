package org.racedaydreams.coach

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileInputStream
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.journeys.DreamJourney
import org.racedaydreams.storage.SqliteDreamJourneys

/**
 * 0.44: virtual journeys in the real app, over real saved runs, by the same taps as an athlete. The
 * pictures are screenshots of the running app.
 */
@RunWith(AndroidJUnit4::class)
class DreamJourney044Test {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private var scenario: ActivityScenario<CoachActivity>? = null
    private val london = "london-2026-geo-v1"

    private fun journeys() =
        SqliteDreamJourneys(AndroidSqlConnection.forApplication(context)) { Instant.now() }

    @Before
    fun start() {
        SqliteUserPreferencesRepository(context).clear()
        clear()
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
    }

    private fun clear() = journeys().all().toList().forEach { journeys().remove(it.id) }

    @After
    fun close() {
        scenario?.close()
        shell("settings put system font_scale 1.0")
        shell("cmd uimode night no")
        clear()
        SqliteUserPreferencesRepository(context).clear()
    }

    private fun shell(command: String) {
        InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
            .use { FileInputStream(it.fileDescriptor).use { stream -> stream.readBytes() } }
    }

    private fun picture(name: String) {
        compose.waitForIdle()
        // The city map is prepared in the background.
        Thread.sleep(1_500)
        compose.waitForIdle()
        val file = File(context.getExternalFilesDir(null), "$name.png")
        val shown =
            checkNotNull(
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            )
        file.outputStream().use { shown.compress(Bitmap.CompressFormat.PNG, 100, it) }
        shell("mkdir -p /data/local/tmp/racedaydreams-screenshots")
        shell("cp ${file.absolutePath} /data/local/tmp/racedaydreams-screenshots/$name.png")
    }

    private fun await(matcher: SemanticsMatcher) =
        compose.waitUntil(40_000) {
            compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }

    private fun tap(text: String) {
        val button = hasText(text) and hasClickAction()
        await(button)
        // A question's own buttons are not in a scrolling page.
        val inPage = compose.onAllNodes(button and hasAnyAncestor(hasScrollAction()))
        if (inPage.fetchSemanticsNodes().isEmpty()) compose.onAllNodes(button).onFirst().performClick()
        else inPage.onFirst().performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun shows(text: String) {
        await(hasText(text, substring = true))
        compose.onAllNodesWithText(text, substring = true).onFirst().performScrollTo()
    }

    private fun run(id: String, daysAgo: Long, metres: Double, at: Instant? = null): String {
        val start = at ?: Instant.now().minus(daysAgo, ChronoUnit.DAYS)
        val run =
            ActivityRecord(
                "manual:$id",
                SourceIdentity("manual", id, null),
                start,
                start.plusSeconds(3_000),
                null,
                null,
                metres,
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
        FeatureStore(context).upsertManualActivity(run)
        return run.id()!!
    }

    private fun openJourneys() {
        scenario?.close()
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        await(hasText("Settings") and hasClickAction())
        compose.onNode(hasText("Settings") and hasClickAction()).performClick()
        await(hasTestTag("settings-training"))
        if (compose.onAllNodesWithTag("settings-journeys").fetchSemanticsNodes().isEmpty())
            compose.onNodeWithTag("settings-training").performScrollTo().performClick()
        await(hasTestTag("settings-journeys"))
        compose.onNodeWithTag("settings-journeys").performScrollTo().performClick()
        await(hasContentDescription("Virtual journeys"))
    }

    private fun back() = scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun aJourneyGoesFromTheChoiceOfACourseToItsFinishOverRealRuns() {
        for (n in 1..4) run("journey-$n", 10L - n, 9_000.0)
        val before = FeatureStore(context).activities()
        openJourneys()
        await(hasTestTag("course-$london"))
        picture("journey-routes")
        compose.onNodeWithTag("course-$london").performScrollTo().performClick()
        shows("London Marathon")
        picture("journey-course")
        compose.onAllNodesWithText("Canary Wharf", substring = true).onFirst().performScrollTo()
        picture("journey-landmarks")
        tap("Start this journey")
        shows("In progress. New runs count by themselves.")
        compose.onNodeWithTag("journey-map").performScrollTo()
        picture("journey-active")

        // Earlier runs count only when the athlete adds them.
        assertEquals(0.0, journeys().progress().single().metres, 0.0)
        tap("Add earlier runs")
        repeat(3) { added ->
            tap("Add")
            compose.waitUntil(40_000) { journeys().progress().single().shares.size == added + 1 }
        }
        picture("journey-add-runs")
        tap("Done")
        shows("27.00 km of 42.195 km")
        compose.onNodeWithTag("journey-map").performScrollTo()
        picture("journey-partial")
        tap("Leave out")
        shows("18.00 km of 42.195 km")

        // The run's own page says what it gave, apart from its real figures.
        compose.onAllNodesWithTag("journey-run").onFirst().performScrollTo().performClick()
        await(hasTestTag("journey-run-card"))
        compose.onNodeWithTag("journey-run-card").performScrollTo()
        shows("This run added 9.00 km")
        picture("journey-activity-card")
        back()

        // Paused and resumed; then runs finish the course and the rest of the last is left over.
        tap("Pause")
        shows("Paused. New runs do not count until you resume.")
        picture("journey-paused")
        tap("Resume journey")
        shows("In progress. New runs count by themselves.")
        tap("Add earlier runs")
        for (count in 3..4) {
            tap("Add")
            compose.waitUntil(40_000) { journeys().progress().single().shares.size == count }
        }
        assertEquals(before, FeatureStore(context).activities())
        run("journey-last", 0, 9_000.0, Instant.now())
        openJourneys()
        await(hasText("Completed"))
        picture("journey-history")
        compose.onNodeWithTag("journey-row").performScrollTo().performClick()
        shows("Course completed")
        picture("journey-completed")
        compose.onNodeWithTag("journey-map").performScrollTo()
        picture("journey-completed-map")
        val done = journeys().progress().single()
        assertEquals(DreamJourney.Status.COMPLETED, done.journey.status)
        assertEquals(42_195.0, done.metres, 0.001)
        assertEquals(2_805.0, done.shares.last().rest, 0.001)

        // Removing the journey removes no run.
        val runs = FeatureStore(context).activities()
        tap("Remove")
        tap("Remove journey")
        compose.waitUntil(40_000) { journeys().all().isEmpty() }
        assertEquals(runs, FeatureStore(context).activities())
    }

    /** The athlete corrects and deletes a run on its own page; then a backup and its return. */
    @Test
    fun aCorrectedOrDeletedRunMovesTheJourneyAndABackupBringsItBack() {
        val runs = (1..3).map { run("journey-$it", 10L - it, 6_000.0) }
        journeys().create("journey-change", london, true)
        runs.forEach { journeys().include("journey-change", it, false) }

        fun manageNewestRun() {
            openJourneys()
            tap("Open journey")
            compose.waitUntil(40_000) {
                compose.onAllNodesWithTag("journey-run").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithTag("journey-run").onFirst().performScrollTo().performClick()
            await(hasTestTag("run-detail-manage"))
            compose.onNodeWithTag("run-detail-manage").performScrollTo().performClick()
        }

        manageNewestRun()
        tap("Correct distance or time")
        compose
            .onNode(hasSetTextAction() and hasText("Distance (km)", substring = true))
            .performScrollTo()
            .performTextReplacement("8")
        tap("Save correction")
        compose.waitUntil(40_000) { journeys().progress().single().metres == 20_000.0 }
        back()
        shows("20.00 km of 42.195 km")

        manageNewestRun()
        tap("Delete run…")
        tap("Delete run")
        await(hasText("Run deleted"))
        assertEquals(12_000.0, journeys().progress().single().metres, 0.0)
        back()
        shows("12.00 km of 42.195 km")
        scenario!!.close()

        val application = context as android.app.Application
        val platform =
            org.racedaydreams.coach.application.AndroidSettingsPlatform(
                application,
                SqliteUserPreferencesRepository(context),
                org.racedaydreams.reminders.EveningReminders(application, FeatureStore(context)),
            )
        val file = File(context.filesDir, "journey-backup.json")
        val saved = journeys().all()
        platform.exportBackup(android.net.Uri.fromFile(file))
        platform.reset()
        assertEquals(emptyList<DreamJourney>(), journeys().all())
        platform.restoreBackup(android.net.Uri.fromFile(file))
        file.delete()
        assertEquals(saved, journeys().all())
        assertEquals(12_000.0, journeys().progress().single().metres, 0.0)
        openJourneys()
        shows("12.00 km of 42.195 km")
    }

    @Test
    fun journeysReadWithLargeTextAndInTheDark() {
        val runs = (1..3).map { run("journey-$it", 10L - it, 7_000.0) }
        journeys().create("journey-look", london, true)
        runs.forEach { journeys().include("journey-look", it, false) }
        shell("cmd uimode night yes")
        openJourneys()
        shows("21.00 km of 42.195 km")
        compose.onNodeWithTag("journey-map").performScrollTo()
        picture("journey-home-dark")
        tap("Open journey")
        shows("In progress")
        picture("journey-dark")
        shell("cmd uimode night no")
        shell("settings put system font_scale 2.0")
        openJourneys()
        shows("21.00 km of 42.195 km")
        picture("journey-home-large")
        tap("Open journey")
        compose.onNodeWithTag("journey-map").performScrollTo()
        picture("journey-large")
        // The picture in words: covered, remaining and that it is not where the athlete ran.
        compose
            .onNodeWithTag("journey-map")
            .assertContentDescriptionContains("up to 21.00 km", substring = true)
        compose
            .onNodeWithTag("journey-map")
            .assertContentDescriptionContains("not where you ran", substring = true)
        shows("passed")
        picture("journey-landmarks-large")
    }
}
