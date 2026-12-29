package org.racedaydreams.coach

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.data.*

/** A corrected run shows only its new figures. */
@RunWith(AndroidJUnit4::class)
class GpsRunCorrectionTest : GpsRunDetailFixture() {
    @Test
    fun aCorrectedRunShowsItsNewFiguresWithoutTheOldSplits() {
        val id = record()
        show(id)
        compose.onAllNodesWithText("Tap a split", substring = true).assertCountEquals(1)
        FeatureStore(application)
            .activityRepository()
            .correctRun(id, 4000.0, Duration.ofSeconds(1100))
        val corrected = FeatureStore(application).activities()
        compose.runOnIdle { state = state.copy(activities = corrected) }
        compose.waitUntil(60_000) {
            compose
                .onAllNodesWithTag("route-distance-corrected")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onAllNodesWithText("Tap a split", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Fastest complete km", substring = true).assertCountEquals(0)
        val words =
            compose
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), true)
                .fetchSemanticsNodes()
                .flatMap { it.config[SemanticsProperties.Text] }
                .map { it.text }
        assertTrue(words.toString(), words.any { Regex("4\\.0( ?km)?").matches(it) })
        assertTrue(words.toString(), words.any { "18:20" in it })
        // The measured distance may not appear as this run's distance anywhere.
        assertTrue(words.toString(), words.none { Regex("(^|\\D)3\\.1( ?km|$)").containsMatchIn(it) })
    }
}
