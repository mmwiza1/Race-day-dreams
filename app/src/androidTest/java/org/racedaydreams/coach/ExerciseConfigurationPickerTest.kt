package org.racedaydreams.coach

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.racedaydreams.coach.theme.SharedRaceDayTheme
import org.racedaydreams.domain.strength.ExerciseConfigurations

/** Uses the production picker, image resolver and configuration data on Android. */
class ExerciseConfigurationPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectingEachMarchConfigurationUpdatesItsArtworkAndGuide() {
        openPicker(dark = false, fontScale = 1f)
        val options = ExerciseConfigurations.of("overhead-march")
        var selection = "Choose equipment"
        for ((index, option) in options.withIndex()) {
            compose.onNodeWithText(selection).performScrollTo().performClick()
            compose.onAllNodesWithText(option.label).onLast().performClick()
            if (index == 0) compose.onNodeWithText("Show equipment guide").performClick()
            compose
                .onNodeWithContentDescription(option.artwork!!.description())
                .performScrollTo()
                .assertIsDisplayed()
            compose.onNodeWithText(option.instructions!!).performScrollTo().assertIsDisplayed()
            selection = option.label
        }
        compose.onNodeWithText("Weight plate").performScrollTo()
        capture("overhead-march-plate-light")
    }

    @Test
    fun darkLargeTextExposesSelectedConfigurationAndGuide() {
        openPicker(dark = true, fontScale = 2f)
        compose.onNodeWithText("Choose equipment").performClick()
        compose.onNodeWithText("Two kettlebells").performClick()
        compose.onNodeWithText("Show equipment guide").performClick()
        val configuration = ExerciseConfigurations.find("overhead-march", "double-kettlebell")!!
        compose
            .onNodeWithContentDescription(configuration.artwork!!.description())
            .assertIsDisplayed()
        compose.onNodeWithText(configuration.instructions!!).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Two kettlebells").performScrollTo().assertIsDisplayed()
        capture("overhead-march-pair-dark-200")
    }

    private fun openPicker(dark: Boolean, fontScale: Float) =
        compose.setContent {
            SharedRaceDayTheme(darkTheme = dark) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale)
                ) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                            var key by rememberSaveable { mutableStateOf<String?>(null) }
                            ExerciseConfigurationPicker(
                                "overhead-march",
                                key,
                                onSelect = { key = it },
                            )
                        }
                    }
                }
            }
        }

    private fun capture(name: String) {
        if (
            InstrumentationRegistry.getArguments().getString("exerciseConfigurationEvidence") !=
                "true"
        )
            return
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.filesDir, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
