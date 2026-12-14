package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Keeps docs/strength-mobility-0.24/legacy-classification-differences.csv in step with the
 * catalogue. The CSV records where the anatomical map differed from the 0.24 coaching muscle groups
 * (ExerciseMetadataCatalog.frozen024). Since 0.25 Part 8B the live groups are generated from the
 * anatomy; the reviewed outcome of every difference is in
 * docs/strength-coaching-0.25/classification-changes.csv (ClassificationChangesTest). Run with
 * REGENERATE_LEGACY_CSV=1 to rewrite the file after an intentional change.
 */
class LegacyClassificationDifferencesTest {
    private val file =
        listOf("../docs", "docs")
            .map { File(it, "strength-mobility-0.24/legacy-classification-differences.csv") }
            .first { it.parentFile.isDirectory }

    private fun expected(): String {
        val rows =
            MuscleTargetCatalog.ids().sorted().mapNotNull { id ->
                val metadata = ExerciseMetadataCatalog.frozen024(id) ?: return@mapNotNull null
                val targets = MuscleTargetCatalog.find(id)!!
                val differences = MuscleTargetPolicy.legacyDifferences(targets, metadata)
                if (differences.isEmpty()) null
                else
                    listOf(
                            id,
                            metadata.primaryAreas().map { it.name }.sorted().joinToString("+"),
                            metadata.secondaryAreas().map { it.name }.sorted().joinToString("+"),
                            targets.primary().map { it.id() }.sorted().joinToString("+"),
                            targets.secondary().map { it.id() }.sorted().joinToString("+"),
                            differences.joinToString("; "),
                        )
                        .joinToString(",") { "\"$it\"" }
            }
        return (listOf(
                "id,coaching_primary,coaching_secondary,anatomical_primary,anatomical_secondary,differences"
            ) + rows)
            .joinToString("\n", postfix = "\n")
    }

    @Test
    fun csvMatchesTheCatalogue() {
        val text = expected()
        if (System.getenv("REGENERATE_LEGACY_CSV") == "1") file.writeText(text)
        assertEquals(text, file.takeIf { it.exists() }?.readText(), "Regenerate ${file.path}")
    }
}
