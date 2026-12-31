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
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.data.FeatureStore
import org.racedaydreams.data.SqliteUserPreferencesRepository

/**
 * 0.43: the Exercise Wiki in the real app, from Settings to an article and back. The pictures are
 * screenshots of the running app and are kept with the other screenshots of the release check.
 */
@RunWith(AndroidJUnit4::class)
class ExerciseWiki043Test {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private var scenario: ActivityScenario<CoachActivity>? = null

    @Before
    fun start() {
        SqliteUserPreferencesRepository(context).clear()
        FeatureStore(context).settingsRepository().putSetting("starting.path", "record")
    }

    @After
    fun close() {
        scenario?.close()
        shell("settings put system font_scale 1.0")
        shell("cmd uimode night no")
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

    private fun openWiki() {
        scenario?.close()
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        await(hasText("Settings") and hasClickAction())
        compose.onNode(hasText("Settings") and hasClickAction()).performClick()
        await(hasTestTag("settings-exercises"))
        compose.onNodeWithTag("settings-exercises").performScrollTo().performClick()
        await(hasTestTag("wiki-home"))
    }

    private fun back() = scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun list() = compose.onNodeWithTag("exercise-browser-list")

    private fun openRow(id: String) {
        await(hasTestTag("exercise-browser-list"))
        list().performScrollToNode(hasTestTag("exercise-row-$id"))
        compose.onNodeWithTag("exercise-row-$id").performClick()
        await(hasTestTag("article-benefits"))
    }

    /** Brings a part of the article to the top of the screen, whatever stands before it. */
    private fun show(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo()
        compose.waitForIdle()
    }

    @Test
    fun aWishLeadsToAnArticleAndBackWithoutChangingAnything() {
        val before = FeatureStore(context).settingsRepository().getSetting("strength.programme")
        openWiki()
        picture("wiki-home")
        compose.onNodeWithTag("wiki-wish-Improve my balance").performScrollTo().performClick()
        await(hasTestTag("wiki-understood"))
        compose
            .onNodeWithTag("wiki-understood")
            .assertIsDisplayed()
            .assertTextContains("Balance", substring = true)
        picture("wiki-capability-balance")

        openRow("single-leg-rdl")
        picture("wiki-article-top")
        show("article-benefits")
        compose.onNodeWithText("Main benefit: balance").assertExists()
        picture("wiki-article-benefits")
        compose.onNodeWithText("Muscle names").performScrollTo()
        compose.waitForIdle()
        picture("wiki-article-muscles")
        show("article-steps")
        picture("wiki-article-technique")
        show("article-mistakes")
        compose.onAllNodesWithText("Try this:", substring = true).onFirst().assertExists()
        picture("wiki-article-mistakes")
        show("article-steps-up")
        picture("wiki-article-related")

        // One article leads to another, and Back returns to each page as it was left.
        val link =
            compose.onAllNodes(
                SemanticsMatcher("leads to another article") {
                    it.config
                        .getOrElseNullable(
                            androidx.compose.ui.semantics.SemanticsProperties.TestTag
                        ) {
                            null
                        }
                        ?.startsWith("article-open-") == true
                }
            )
        link.onFirst().performScrollTo().performClick()
        compose.waitForIdle()
        await(hasTestTag("article-benefits"))
        back()
        await(hasText("Main benefit: balance"))
        back()
        await(hasTestTag("exercise-row-single-leg-rdl"))
        list().performScrollToNode(hasTestTag("exercise-search"))
        compose.onNodeWithTag("exercise-search").assertTextContains("Improve my balance")

        assertEquals(
            before,
            FeatureStore(context).settingsRepository().getSetting("strength.programme"),
        )
    }

    @Test
    fun namesFiltersAndTheNewExercisesAreFound() {
        openWiki()
        compose.onNodeWithTag("exercise-search").performTextReplacement("three point row")
        await(hasTestTag("exercise-row-three-point-supported-dumbbell-row"))
        picture("wiki-search-name")
        openRow("three-point-supported-dumbbell-row")
        picture("wiki-article-new-exercise")
        back()
        await(hasTestTag("exercise-search"))
        compose.onNodeWithTag("exercise-search").performScrollTo()
        compose.onNodeWithTag("exercise-search").performTextReplacement("strengthen my hips")
        await(hasTestTag("wiki-understood"))
        compose.onNodeWithTag("exercise-filters").performScrollTo().performClick()
        list().performScrollToNode(hasTestTag("exercise-browse-Equipment"))
        compose.onNodeWithTag("exercise-browse-Equipment").performScrollTo().performClick()
        list().performScrollToNode(hasTestTag("exercise-equipment-BODYWEIGHT"))
        compose.onNodeWithTag("exercise-equipment-BODYWEIGHT").performScrollTo().performClick()
        picture("wiki-equipment-filter")
        list().performScrollToNode(hasTestTag("wiki-understood"))
        compose.onNodeWithTag("exercise-row-barbell-glute-bridge").assertDoesNotExist()
        list().performScrollToNode(hasTestTag("exercise-row-glute-bridge"))
        picture("wiki-equipment-filter-results")
    }

    @Test
    fun theWikiIsReadableWithLargeTextAndInTheDark() {
        shell("cmd uimode night yes")
        openWiki()
        picture("wiki-home-dark")
        list().performScrollToNode(hasTestTag("wiki-home"))
        compose.onNodeWithTag("exercise-search").performTextReplacement("goblet")
        openRow("goblet-squat")
        picture("wiki-article-dark")
        show("article-mistakes")
        picture("wiki-article-mistakes-dark")
        shell("cmd uimode night no")
        shell("settings put system font_scale 2.0")
        openWiki()
        picture("wiki-home-large")
        compose.onNodeWithTag("exercise-search").performTextReplacement("goblet")
        openRow("goblet-squat")
        picture("wiki-article-large")
        show("article-steps-up")
        picture("wiki-article-related-large")
    }
}
