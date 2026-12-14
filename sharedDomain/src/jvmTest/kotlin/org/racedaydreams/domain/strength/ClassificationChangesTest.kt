package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Writes docs/strength-coaching-0.25/classification-changes.csv: every built-in exercise whose
 * coaching groups changed in 0.25 Part 8B, with the previous and revised classification, the
 * reason, the affected coaching behaviour and the analytics impact. Run with
 * REGENERATE_CLASSIFICATION_CSV=1 after an intentional classification change.
 */
class ClassificationChangesTest {
    private val file =
        listOf("../docs", "docs")
            .map { File(it, "strength-coaching-0.25/classification-changes.csv") }
            .first { it.parentFile.isDirectory }

    private fun names(areas: Collection<ExerciseMetadata.BodyArea>) =
        ExerciseMetadata.BodyArea.entries.filter { it in areas }.joinToString("+") { it.name }

    private fun focus(metadata: ExerciseMetadata) =
        GymNowWorkouts.MuscleGroup.entries
            .filter { it.matches(metadata) }
            .joinToString("+") { it.label }

    private fun expected(): String {
        val rows = mutableListOf<String>()
        for ((id, live) in ExerciseMetadataCatalog.entries().toSortedMap()) {
            val old = ExerciseMetadataCatalog.frozen024(id) ?: continue
            val stimulus = TrainingClassification.find(id)!!
            val primaryChanged = old.primaryAreas() != live.primaryAreas()
            val secondaryChanged = old.secondaryAreas() != live.secondaryAreas()
            if (!primaryChanged && !secondaryChanged && stimulus.reviewNote() == null) continue
            val change =
                when {
                    primaryChanged -> "primary"
                    secondaryChanged -> "supporting only"
                    else -> "none (reviewed, retained)"
                }
            val reason =
                stimulus.reviewNote()
                    ?: "Supporting groups refined: generated from the reviewed anatomical targets; the main coaching groups are unchanged."
            val effect =
                if (primaryChanged)
                    "Gym Now focus ${focus(old).ifEmpty { "none" }} -> ${focus(live).ifEmpty { "none" }}; substitutions, search and browse filters use ${names(live.primaryAreas())}."
                else "None: main groups unchanged."
            val analytics =
                if (primaryChanged)
                    "Main-group set credit moves from ${names(old.primaryAreas())} to ${names(live.primaryAreas())}."
                else
                    "Supporting-group credit: ${names(old.secondaryAreas()).ifEmpty { "none" }} -> ${names(live.secondaryAreas()).ifEmpty { "none" }}."
            rows +=
                listOf(
                        id,
                        names(old.primaryAreas()),
                        names(old.secondaryAreas()),
                        names(live.primaryAreas()),
                        names(live.secondaryAreas()),
                        stimulus.direct().map { it.id() }.sorted().joinToString("+"),
                        stimulus.indirect().map { it.id() }.sorted().joinToString("+"),
                        stimulus.demand().name,
                        change,
                        reason,
                        effect,
                        analytics,
                    )
                    .joinToString(",") { "\"${it.replace("\"", "'")}\"" }
        }
        return (listOf(
                "id,previous_primary,previous_secondary,revised_primary,revised_secondary,direct_regions,indirect_regions,recovery_demand,change,reason,coaching_effect,analytics_impact"
            ) + rows)
            .joinToString("\n", postfix = "\n")
    }

    @Test
    fun csvMatchesTheCatalogue() {
        val text = expected()
        if (System.getenv("REGENERATE_CLASSIFICATION_CSV") == "1") file.writeText(text)
        assertEquals(text, file.takeIf { it.exists() }?.readText(), "Regenerate ${file.path}")
    }
}
