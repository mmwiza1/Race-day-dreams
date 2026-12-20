package org.racedaydreams.coach

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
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

/** UX26-002: delete any run; correct distance/time only for runs entered or recorded in the app. */
@RunWith(AndroidJUnit4::class)
class RunManagementTest {
    @get:Rule val compose = createComposeRule()

    private fun run(provider: String) =
        ActivityRecord(
            "run-$provider",
            SourceIdentity(provider, "record-$provider", "local"),
            Instant.parse("2026-11-15T09:00:00Z"),
            Instant.parse("2026-11-15T09:40:00Z"),
            ZoneOffset.UTC,
            null,
            5000.0,
            Duration.ofMinutes(30),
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

    @Test
    fun appRunCanBeCorrectedWithValidationAndDeletedAfterConfirmation() {
        val corrections = mutableListOf<Pair<Double?, Duration?>>()
        var deletes = 0
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                SharedRunManagement(
                    run("manual"),
                    imperial = false,
                    busy = false,
                    onCorrect = { m, t -> corrections.add(m to t) },
                    onDelete = { deletes++ },
                )
            }
        }
        compose.onNodeWithText("Correct distance or time").performClick()
        compose.onNodeWithText("Distance (km)").performTextReplacement("5.25")
        compose.onNodeWithText("Moving time (h:mm:ss or mm:ss)").performTextReplacement("45:00")
        compose.onNodeWithText("Save correction").performClick()
        compose.onNodeWithText("Moving time cannot exceed", substring = true).assertExists()
        compose.runOnIdle { assertTrue(corrections.isEmpty()) }
        compose.onNodeWithText("Moving time (h:mm:ss or mm:ss)").performTextReplacement("29:30")
        compose.onNodeWithText("Save correction").performClick()
        compose.runOnIdle {
            assertEquals(1, corrections.size)
            assertEquals(5250.0, corrections[0].first!!, 0.001)
            assertEquals(Duration.ofSeconds(1770), corrections[0].second)
        }
        compose.onNodeWithText("Delete run…").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, deletes) }
        compose.onNodeWithText("Delete run…").performClick()
        compose.onNodeWithText("Delete run").performClick()
        compose.runOnIdle { assertEquals(1, deletes) }
    }

    @Test
    fun importedRunCanBeDeletedButNotEdited() {
        var deletes = 0
        compose.setContent {
            RaceDayTheme(dynamicColour = false) {
                SharedRunManagement(run("health-connect"), false, false, { _, _ -> }, { deletes++ })
            }
        }
        compose.onNodeWithText("Correct distance or time").assertDoesNotExist()
        compose.onNodeWithText("Imported runs show the values", substring = true).assertExists()
        compose.onNodeWithText("Delete run…").performClick()
        compose.onNodeWithText("won't be imported again", substring = true).assertExists()
        compose.onNodeWithText("Delete run").performClick()
        compose.runOnIdle { assertEquals(1, deletes) }
    }
}
