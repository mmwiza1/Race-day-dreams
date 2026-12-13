package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentRequirement
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadata.Suitability
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.StrengthExercise.Mode
import org.racedaydreams.domain.strength.StrengthExercise.Region

/** One reviewed addition. The guide owns the anatomical regions used by coaching classification. */
internal class Exercise025(
    val id: String,
    name: String,
    aliases: List<String>,
    category: String,
    region: Region,
    mode: Mode,
    profile: MeasurementProfile,
    roles: List<Role>,
    suitability: Suitability,
    requirements: List<Set<Equipment>>,
    val count: ExerciseConventions.Count,
    val load: ExerciseConventions.Load,
    pattern: String,
    val structuredGuide: GuideEntry,
    val artwork: TechniqueIllustrations.Artwork?,
    alternatives: List<String>,
) {
    private val instructions = structuredGuide.instructions
    private val targets = structuredGuide.targets
    private val primaryAreas =
        (targets.primary().ifEmpty { targets.stretched() })
            .mapNotNull { it.broadArea() }
            .toSet()
            .ifEmpty { setOf(if (region == Region.UPPER) BodyArea.NECK else BodyArea.LOWER_LEG) }
    val definition =
        ExerciseCatalog.Definition(
            StrengthExercise(id, name, region, mode, false, profile),
            category,
            instructions.equipment(),
            aliases,
        )
    val metadata =
        ExerciseMetadata(
            id,
            roles.first(),
            roles.toSet(),
            primaryAreas,
            targets.secondary().mapNotNull { it.broadArea() }.toSet() - primaryAreas,
            suitability,
            EquipmentRequirement(requirements),
        )
    val guide =
        TechniqueGuide(
            pattern,
            instructions.setup(),
            instructions.steps().joinToString(" "),
            instructions.cues(),
            instructions.mistakes(),
            (targets.primary() + targets.secondary() + targets.stretched())
                .joinToString { it.label() }
                .ifEmpty { targets.deepNote().orEmpty() },
            alternatives,
        )
}
