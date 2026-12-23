package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.anatomy.ExerciseMuscleMap
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseInstructionCatalog
import org.racedaydreams.domain.strength.ExerciseInstructions
import org.racedaydreams.domain.strength.ExerciseLoggingGuidance
import org.racedaydreams.domain.strength.MuscleTargetCatalog
import org.racedaydreams.domain.strength.TechniqueGuide
import org.racedaydreams.domain.strength.TechniqueVariations

/**
 * Actual technique content; platform code supplies the reviewed image and original window policy.
 * Presentation follows the expressive language: the steps carry a section label outside a
 * borderless panel, while the cue/mistake notes keep their meaning-bearing tints.
 */
@Composable
fun SharedTechniqueContent(
    guide: TechniqueGuide?,
    phases: List<String>?,
    wideNotes: Boolean,
    exerciseId: String? = null,
    configurationNotes: String? = null,
    illustration: @Composable () -> Unit,
) {
    val instructions = ExerciseInstructionCatalog.find(exerciseId)
    if (guide != null && instructions != null && exerciseId != null) {
        StructuredTechniqueContent(
            exerciseId,
            guide,
            instructions,
            phases,
            wideNotes,
            configurationNotes,
            illustration,
        )
        return
    }
    if (guide == null) {
        Text(
            "A visual guide for this exercise is not available yet. Choose a familiar movement or seek qualified coaching.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    if (phases != null) {
        illustration()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            phases.forEachIndexed { i, label ->
                Text(
                    "${i+1}. $label",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        TechniqueSteps(listOf("1. ${guide.setup()}", "2. ${guide.movement()}"))
    } else {
        Text(
            "Illustrated guidance is not available for this movement yet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TechniqueSteps(listOf(requireNotNull(guide.setup()), requireNotNull(guide.movement())))
    }
    val cues = requireNotNull(guide.cues()).joinToString("\n") { "✓ $it" }
    val mistakes = requireNotNull(guide.mistakes()).joinToString("\n") { "• $it" }
    if (wideNotes) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GuidanceNote("Key cues", cues, modifier = Modifier.weight(1f))
            GuidanceNote(
                "Common mistakes",
                mistakes,
                caution = true,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        GuidanceNote("Key cues", cues)
        GuidanceNote("Common mistakes", mistakes, caution = true)
    }
    Panel(contentPadding = PaddingValues(16.dp)) {
        Text("Primary muscles: ${guide.muscles()}", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Alternatives: ${requireNotNull(guide.alternatives()).joinToString()}",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    WhyDetails(
        "General technique guidance. Start conservatively and seek qualified in-person coaching if you are unsure about a movement. Illustrations are general guidance, not individual form assessment or an exact joint-angle prescription.",
        "About this guidance",
    )
}

/** "How to do it" label outside a borderless panel of the guide's own setup/movement steps. */
@Composable
private fun TechniqueSteps(steps: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("How to do it", Glyph.LIST, ChartHue.PLUM)
        Panel(contentPadding = PaddingValues(16.dp)) {
            steps.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/**
 * The 0.24 guide standard: illustration, overview, muscle map, how to do it (equipment, starting
 * position, numbered steps), cues and mistakes, then breathing, safety and logging. Alternatives
 * and the general disclaimer stay collapsed. Essential steps are never collapsed.
 */
@Composable
private fun StructuredTechniqueContent(
    id: String,
    guide: TechniqueGuide,
    instructions: ExerciseInstructions,
    phases: List<String>?,
    wideNotes: Boolean,
    configurationNotes: String?,
    illustration: @Composable () -> Unit,
) {
    val name = ExerciseCatalog.definition(id)?.exercise()?.name() ?: id
    if (phases != null) {
        illustration()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            phases.forEachIndexed { i, label ->
                Text(
                    "${i + 1}. $label",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    Text(instructions.overview(), style = MaterialTheme.typography.bodyLarge)
    MuscleTargetCatalog.find(id)?.let { targets ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Muscles worked", Glyph.BODY, ChartHue.CORAL)
            Panel(contentPadding = PaddingValues(16.dp)) { ExerciseMuscleMap(name, targets) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("How to do it", Glyph.LIST, ChartHue.PLUM)
        Panel(contentPadding = PaddingValues(16.dp)) {
            LabelledText("Equipment", configurationNotes ?: instructions.equipment())
            LabelledText("Starting position", instructions.setup())
            Text(
                "Steps",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            instructions.steps().forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${i + 1}.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(step, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    val cues = instructions.cues().joinToString("\n") { "✓ $it" }
    val mistakes = instructions.mistakes().joinToString("\n") { "• $it" }
    if (wideNotes) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GuidanceNote("Key cues", cues, modifier = Modifier.weight(1f))
            GuidanceNote(
                "Common mistakes",
                mistakes,
                caution = true,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        GuidanceNote("Key cues", cues)
        GuidanceNote("Common mistakes", mistakes, caution = true)
    }
    val logging = ExerciseLoggingGuidance.forExercise(id)
    if (instructions.breathing() != null || instructions.safety() != null || logging != null) {
        Panel(contentPadding = PaddingValues(16.dp)) {
            instructions.breathing()?.let { LabelledText("Breathing", it) }
            instructions.safety()?.let { LabelledText("Safety", it) }
            logging?.let { LabelledText("Logging", it) }
        }
    }
    TechniqueVariationsSection(id)
    guide
        .alternatives()
        ?.takeIf { it.isNotEmpty() }
        ?.let { WhyDetails(it.joinToString(), "Alternatives") }
    WhyDetails(
        "General technique guidance. Start conservatively and seek qualified in-person coaching if you are unsure about a movement. Illustrations are general guidance, not individual form assessment or an exact joint-angle prescription.",
        "About this guidance",
    )
}

/** Other ways to set up the same exercise. The instructions always show; the picture opens. */
@Composable
private fun TechniqueVariationsSection(id: String) {
    val variations = TechniqueVariations.of(id)
    if (variations.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("Other ways to do it", Glyph.SWAP, ChartHue.TEAL)
        variations.forEach { variation ->
            var shown by rememberSaveable(id, variation.label) { mutableStateOf(false) }
            Panel(contentPadding = PaddingValues(16.dp)) {
                LabelledText(variation.label, variation.instructions)
                TextButton(
                    onClick = { shown = !shown },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch),
                ) {
                    Text(
                        if (shown) "Hide picture: ${variation.label}"
                        else "Show picture: ${variation.label}"
                    )
                }
                if (shown) {
                    ConfiguredGuidanceArtwork(variation.artwork)
                    variation.artwork.phases().forEachIndexed { i, label ->
                        Text(
                            "${i + 1}. $label",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelledText(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
