package org.racedaydreams.audit

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.strength.*

/**
 * Post-0.26 audit (development only): one row per catalogue entry, plus cross-entry checks that the
 * existing structural suites do not cover (name/alias collisions, artwork sharing, missing packaged
 * files, e1RM inconsistencies between closely related entries).
 */
class Audit026CatalogueSweepTest {
    @Test
    fun sweep() {
        val res = File("../app/src/main/res/drawable-nodpi")
        val defs = ExerciseCatalog.definitions()
        val sb =
            StringBuilder(
                "CAT\tid\tname\tcategory\tequipment\taliases\tmode\tmeasurement\te1rm\tguide\tprimary\tsecondary\tstretched\tasset\tasset_file\tanalytics\tgen_excluded\tlegacy_hidden\tselectable\tcontradictions\n"
            )
        val assets = mutableMapOf<String, MutableList<String>>()
        for (d in defs) {
            val e = d.exercise()
            val id = e.id()
            val t = MuscleTargetCatalog.find(id)
            val art = TechniqueIllustrations.forExercise(id)
            art?.let { assets.getOrPut(it.asset()) { mutableListOf() }.add(id) }
            val meta = ExerciseMetadataCatalog.find(id)
            val contra =
                if (t != null && meta != null) MuscleTargetPolicy.contradictions(t, meta)
                else listOf("no-targets-or-meta")
            sb.appendLine(
                listOf(
                        "CAT",
                        id,
                        e.name(),
                        d.category(),
                        d.equipment(),
                        d.aliases().joinToString("|"),
                        e.mode(),
                        e.measurement(),
                        e.estimateOneRepMax(),
                        ExerciseGuideLibrary.byId(id) != null,
                        t?.primary()?.size,
                        t?.secondary()?.size,
                        t?.stretched()?.size,
                        art?.asset(),
                        art?.let { File(res, it.asset() + ".webp").exists() },
                        ExerciseCatalog.countsTowardsStrengthAnalytics(id),
                        ExerciseCatalog.excludedFromAutomaticGeneration(id),
                        ExerciseCatalog.legacyDuplicateOf(id) != null,
                        contra.joinToString("; "),
                    )
                    .joinToString("\t")
            )
        }
        val names =
            defs.groupBy { it.exercise().name().trim().lowercase() }.filter { it.value.size > 1 }
        sb.appendLine(
            "DUP_NAMES\t${names.size}\t" +
                names.entries.joinToString {
                    "${it.key}=${it.value.map { d -> d.exercise().id() }}"
                }
        )
        val nameIndex = defs.associateBy { it.exercise().name().trim().lowercase() }
        val aliasCollisions =
            defs.flatMap { d ->
                d.aliases().mapNotNull { a ->
                    nameIndex[a.trim().lowercase()]
                        ?.takeIf { it.exercise().id() != d.exercise().id() }
                        ?.let { "${d.exercise().id()} alias '$a' = name of ${it.exercise().id()}" }
                }
            }
        sb.appendLine(
            "ALIAS_NAME_COLLISIONS\t${aliasCollisions.size}\t" + aliasCollisions.joinToString(" ; ")
        )
        val aliasShared =
            defs
                .flatMap { d -> d.aliases().map { it.trim().lowercase() to d.exercise().id() } }
                .groupBy({ it.first }, { it.second })
                .filter { it.value.toSet().size > 1 }
        sb.appendLine(
            "ALIAS_SHARED\t${aliasShared.size}\t" +
                aliasShared.entries.joinToString(" ; ") { "${it.key}=${it.value}" }
        )
        sb.appendLine(
            "ASSETS\tdistinct=${assets.size}\twith_art=${assets.values.sumOf { it.size }}\tshared_by_3plus=" +
                assets
                    .filter { it.value.size >= 3 }
                    .entries
                    .joinToString(" ; ") { "${it.key}:${it.value.size}" }
        )
        val files =
            res.listFiles()
                ?.map { it.name.removeSuffix(".webp") }
                ?.filter { it.startsWith("guide_") }
                ?.toSet() ?: emptySet()
        sb.appendLine(
            "UNREFERENCED_GUIDE_FILES\t${(files - assets.keys).size}\t${(files - assets.keys).sorted()}"
        )
        File("build/audit026").mkdirs()
        File("build/audit026/catalogue-sweep.tsv").writeText(sb.toString())
    }
}
