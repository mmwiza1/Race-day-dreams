package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.StrengthEntryCell
import org.racedaydreams.coach.strength.StrengthRowState
import org.racedaydreams.coach.strength.StrengthSetEntry
import org.racedaydreams.coach.strength.StrengthSetTable
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.strength.EquipmentChoices
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.StrengthSession

/**
 * 0.28 11C evidence: real Compose rendering of the changed strength controls, light, dark and
 * enlarged text (font scale 1.6). Written under the app's external files dir in
 * strength-intelligence-0.28/ and pulled with adb. Synthetic data.
 */
@RunWith(AndroidJUnit4::class)
class StrengthIntelligence028ScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private enum class Look(val suffix: String, val dark: Boolean, val scale: Float) {
        LIGHT("light", false, 1f),
        DARK("dark", true, 1f),
        LARGE("large-text", false, 1.6f),
    }

    private fun shoot(name: String, content: @Composable () -> Unit) {
        val look = mutableStateOf(Look.LIGHT)
        compose.setContent {
            val current = look.value
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, current.scale)) {
                RaceDayTheme(darkTheme = current.dark, dynamicColour = false) {
                    Surface(Modifier.testTag("shot")) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                            content()
                        }
                    }
                }
            }
        }
        for (next in Look.values()) {
            compose.runOnIdle { look.value = next }
            compose.waitForIdle()
            val image = compose.onNodeWithTag("shot").captureToImage().asAndroidBitmap()
            val dir = File(context.getExternalFilesDir(null), "strength-intelligence-0.28").apply { mkdirs() }
            File(dir, "$name-${next.suffix}.png").outputStream().use {
                image.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    private fun exercise(id: String) = ExerciseCatalog.exercises().first { it.id() == id }

    private fun set(id: String, reps: Int, kg: Double, load: ExerciseConventions.Load? = null) =
        StrengthSession.SetEntry(id, reps, kg, 7.0, false).withDetails(null, false, null, load)

    private fun entry(kg: String, reps: String, replaces: Int?, problem: String?) =
        StrengthSetEntry(
            number = (replaces ?: 1) + 1,
            previous = null,
            load = StrengthEntryCell("Load", kg, {}, KeyboardType.Decimal),
            amounts = listOf(StrengthEntryCell("Repetitions", reps, {}, KeyboardType.Number)),
            commitLabel = if (replaces != null) "Save correction" else "Save set",
            onCommit = {},
            enabled = true,
            canCommit = problem == null,
            replaces = replaces,
            problem = problem,
        )

    @Test
    fun liveSetCorrection() {
        val bench = exercise("bench-press")
        shoot("ux26-032-live-set-correction") {
            StrengthSetTable(
                bench,
                MassUnit.KG,
                listOf(set("a", 8, 60.0), set("b", 6, 62.5)),
                StrengthRowState.SAVED,
                editing = 0,
                onEdit = {},
                entry = entry("65", "8", 0, null),
                actions = { i -> TextButton(onClick = {}) { Text("Remove set ${i + 1}") } },
            )
        }
    }

    @Test
    fun inlineEntryValidation() {
        val bench = exercise("bench-press")
        val problem =
            EntryNumbers.setProblem(bench.measurement(), true, "62.5.0", "6", "", "", "")
        shoot("ux26-011-inline-validation") {
            StrengthSetTable(
                bench,
                MassUnit.KG,
                listOf(set("a", 8, 60.0)),
                StrengthRowState.SAVED,
                entry = entry("62.5.0", "6", null, problem),
            )
        }
    }

    @Test
    fun singleImplementWording() {
        val goblet = exercise("goblet-squat")
        val pair = exercise("dumbbell-bench-press")
        shoot("ux26-033-single-weight") {
            Text("Two dumbbells: load is per dumbbell")
            StrengthSetTable(
                pair,
                MassUnit.KG,
                listOf(set("p", 10, 20.0, ExerciseConventions.Load.EACH_IMPLEMENT)),
                StrengthRowState.SAVED,
            )
            Text("Goblet squat: one weight, no per-implement wording")
            StrengthSetTable(
                goblet,
                MassUnit.KG,
                listOf(set("a", 10, 20.0, ExerciseConventions.Load.EACH_IMPLEMENT)),
                StrengthRowState.SAVED,
            )
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun equipmentChoices() {
        // Same chips and label source as Gym Now and the programme wizard, after the user removed
        // the only chip: bodyweight stays visibly selected.
        val selection = EquipmentChoices.toggle(listOf("bodyweight"), "bodyweight")
        shoot("ux26-024-equipment-chips") {
            Text(if (EquipmentChoices.bodyweightOnly(selection)) "Bodyweight only selected" else "")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GymProgramme.SUPPORTED_EQUIPMENT.take(12).forEach { value ->
                    CoachFilterChip(
                        selected = EquipmentChoices.selected(value, selection),
                        onClick = {},
                        label = { Text(EquipmentChoices.label(value)) },
                    )
                }
            }
        }
    }
}
