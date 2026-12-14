package org.racedaydreams.coach

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.racedaydreams.domain.strength.ExerciseConfigurations
import org.racedaydreams.domain.strength.TechniqueGuide
import org.racedaydreams.domain.strength.TechniqueIllustrations

/** Shared picker for loggers and technique screens. A new set starts with no guessed selection. */
@Composable
fun ExerciseConfigurationPicker(
    exerciseId: String,
    selected: String?,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
    editing: Boolean = false,
    offerGuide: Boolean = true,
) {
    val options = ExerciseConfigurations.of(exerciseId)
    if (options.size < 2) return
    val current = ExerciseConfigurations.find(exerciseId, selected)
    var expanded by remember(exerciseId) { mutableStateOf(false) }
    var guideVisible by rememberSaveable(exerciseId) { mutableStateOf(false) }
    Column {
        Text("Equipment configuration", style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(
                    current?.label
                        ?: if (editing) "Configuration not recorded" else "Choose equipment"
                )
            }
            DropdownMenu(expanded, { expanded = false }) {
                options.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.label) },
                        onClick = {
                            expanded = false
                            onSelect(item.id)
                        },
                    )
                }
            }
        }
        if (offerGuide && current?.artwork != null) {
            TextButton(
                onClick = { guideVisible = !guideVisible },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text(if (guideVisible) "Hide equipment guide" else "Show equipment guide")
            }
            if (guideVisible) {
                current.artwork?.let { ConfiguredGuidanceArtwork(it) }
                current.instructions?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** The example is selectable in the library and has no effect on logged sets. */
@Composable
fun ConfigurableExerciseTechnique(exerciseId: String, wideNotes: Boolean): Boolean {
    val options = ExerciseConfigurations.of(exerciseId)
    if (options.isEmpty()) return false
    var key by rememberSaveable(exerciseId) { mutableStateOf(options.first().id) }
    val configuration = ExerciseConfigurations.find(exerciseId, key)
    val art = configuration?.artwork
    ExerciseConfigurationPicker(exerciseId, key, { key = it }, offerGuide = false)
    SharedTechniqueContent(
        guide = TechniqueGuide.forExercise(exerciseId),
        phases = art?.phases(),
        wideNotes = wideNotes,
        exerciseId = exerciseId,
        configurationNotes = configuration?.instructions,
        illustration = { if (art != null) ConfiguredGuidanceArtwork(art) },
    )
    return true
}

@Composable internal expect fun ConfiguredGuidanceArtwork(artwork: TechniqueIllustrations.Artwork)
