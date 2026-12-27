package org.racedaydreams.coach

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.runner.RunWith
import org.racedaydreams.coach.climbing.SharedBoulderingHome
import org.racedaydreams.coach.climbing.SharedBoulderingCoordinator
import org.racedaydreams.coach.strength.SharedHistoricalStrengthForm
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.domain.climbing.GymColour
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.PlateSetups
import org.racedaydreams.storage.GymScaleSettings
import org.racedaydreams.storage.SqliteSettings

/** 0.31: the plate calculator, training words and gym grades as a person uses them. */
@RunWith(AndroidJUnit4::class)
class QualityOfLife031Test {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = MainScope()
    private val database = AndroidSqlConnection.forApplication(context)

    private fun clear() = SqliteSettings(database).removeSetting(GymScaleSettings.KEY)

    @Before fun prepare() = clear()

    @After
    fun cleanup() {
        scope.cancel()
        clear()
    }

    private fun show(content: @Composable () -> Unit) {
        val arguments = InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(density.density, if (large) 2f else density.fontScale)
            ) {
                RaceDayTheme(
                    darkTheme = large || arguments.getString("part2Evidence") == "dark",
                    dynamicColour = false,
                    content = content,
                )
            }
        }
    }

    @Test
    fun theCalculatorAsksForTheBarAndChangesTheSetOnlyWhenAsked() {
        var kept: PlateSetups? = null
        var choose: ((String) -> Unit)? = null
        show {
            CoachPage {
                SharedHistoricalStrengthForm(
                    CoachUiState(exercises = ExerciseCatalog.exercises()),
                    null,
                    org.racedaydreams.domain.time.LocalDate.parse("2026-12-18"),
                    { UUID.randomUUID().toString() },
                    { Instant.parse("2026-12-20T18:00:00Z") },
                    dateField = { _, _ -> },
                    exercisePicker = { _, _, chip, pick -> if (chip) choose = pick },
                    setUnit = {},
                    save = {},
                    savePlates = { kept = it },
                )
            }
        }
        compose.runOnIdle { requireNotNull(choose)("back-squat") }
        val load = hasSetTextAction() and hasText("Weight", substring = true)
        compose.onNode(load).performScrollTo().performTextReplacement("101")
        compose.onNodeWithText("Plates").performScrollTo().performClick()
        compose.onNodeWithText("Enter what your bar weighs.").assertExists()
        compose.onNodeWithTag("plate-bar").performScrollTo().performTextReplacement("20")
        compose.onNodeWithTag("plate-use-100").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("plate-use-102.5").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "qol-plates")
        compose.onNodeWithTag("plate-close").performClick()
        // Closing keeps the bar but leaves the typed weight alone.
        compose.onNode(load and hasText("101")).assertExists()
        assertEquals(2000, kept?.kilograms?.bar)
        assertNull(kept?.pounds?.bar)
        compose.onNodeWithText("Plates").performScrollTo().performClick()
        compose.onNodeWithTag("plate-bar").performScrollTo().performTextReplacement("20")
        compose.onNodeWithTag("plate-use-100").performScrollTo().performClick()
        compose.onNode(load and hasText("100")).assertExists()
    }

    @Test
    fun trainingWordsOpenFromSettings() {
        show { CoachPage { GlossarySettingsRow() } }
        compose.onNodeWithTag("settings-training-words").performScrollTo().performClick()
        compose.onNodeWithText("Tempo").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "qol-words")
        compose.onNodeWithText("Climbing grades").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithTag("glossary").assertDoesNotExist()
    }

    @Test
    fun aGymsColoursAreAddedInOrderAndChosenForCharts() {
        val model =
            SharedBoulderingCoordinator(
                database,
                scope,
                Instant::now,
                { ZoneOffset.UTC },
                { UUID.randomUUID().toString() },
            )
        show {
            SharedBoulderingHome(
                model,
                org.racedaydreams.domain.time.LocalDate.parse("2026-12-20"),
                { it.toString() },
                {},
                {},
                {},
                {},
            )
        }
        compose.waitUntil(5_000) { !model.state.value.loading }
        compose.onNodeWithTag("gym-scale-new").performScrollTo().performClick()
        compose.onNodeWithTag("gym-scale-save").performClick()
        compose.onNodeWithTag("gym-scale-error").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("gym-scale-name").performScrollTo().performTextInput("The Hall")
        for (colour in listOf(GymColour.YELLOW, GymColour.BLACK)) {
            compose.onNodeWithTag("gym-grade-add").performScrollTo().performClick()
            compose.onNodeWithTag("gym-colour-${colour.name}").performScrollTo().performClick()
        }
        compose.reviewRootCapture(context, "qol-gym-grades")
        compose.onNodeWithTag("gym-scale-save").performClick()
        compose.waitUntil(5_000) { model.state.value.scales.scales.size == 1 }
        val scale = model.state.value.scales.scales.single()
        // A colour names its grade until the climber chooses another name.
        assertEquals(listOf("Yellow", "Black"), scale.grades.map { it.name })
        compose.onNodeWithTag("grade-scale-${scale.id}").performScrollTo().performClick()
        compose
            .onNodeWithTag("grade-scale-${scale.id}")
            .performScrollTo()
            .assertIsSelected()
        compose.onNodeWithText("No problems graded in The Hall in this period.").assertExists()
        compose.reviewRootCapture(context, "qol-gym-chosen")
        compose.waitUntil(5_000) {
            GymScaleSettings.read(SqliteSettings(database)).preferredId == scale.id
        }
    }
}
