package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/** Audit only (post-0.35 product audit): every exercise with what the app knows about it. */
class AuditCatalogue035Test {
    @Test
    fun dump() {
        val out = File(System.getenv("AUDIT_OUT_DIR") ?: return)
        val rows =
            mutableListOf(
                "id\tname\tcategory\tequipment\tregion\tmode\tprofile\taliases\tselectable\tduplicate_of\tautomatic\tcounts_in_strength\trole\tareas\tsuitability\tsetups\tartwork\tartwork_phases\tartwork_description\tguide_words\tsteps\tcues\tmistakes\tbreathing\tsafety\tprimary_muscles\tsecondary_muscles\tcontradictions\tcount\tload\tsubstitutes_full_gym\tfirst_substitutes"
            )
        val gym = Equipment.entries.toSet()
        val selectable =
            ExerciseCatalog.definitions().filter {
                ExerciseCatalog.legacyDuplicateOf(it.exercise().id()) == null
            }
        for (d in ExerciseCatalog.definitions()) {
            val e = d.exercise()
            val id = e.id()
            val m = ExerciseMetadataCatalog.find(id)
            val art = TechniqueIllustrations.forExercise(id)
            val g = ExerciseInstructionCatalog.find(id)
            val t = MuscleTargetCatalog.find(id)
            val subs =
                runCatching {
                        ExerciseSubstitutionEngine.rank(
                            ExerciseSubstitutionEngine.Context(
                                e,
                                GymProgramme.Goal.GENERAL,
                                GymProgramme.Experience.INTERMEDIATE,
                                gym,
                                emptySet(),
                                emptySet(),
                                emptySet(),
                                ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
                            ),
                            20,
                        )
                    }
                    .getOrNull()
            rows +=
                listOf(
                        id,
                        e.name(),
                        d.category(),
                        d.equipment(),
                        e.region(),
                        e.mode(),
                        e.measurement(),
                        d.aliases().joinToString("; "),
                        d in selectable,
                        ExerciseCatalog.legacyDuplicateOf(id) ?: "",
                        !ExerciseCatalog.excludedFromAutomaticGeneration(id),
                        ExerciseCatalog.countsTowardsStrengthAnalytics(id),
                        m?.primaryRole() ?: "",
                        m?.primaryAreas()?.joinToString("; ") ?: "",
                        m?.suitability() ?: "",
                        m?.equipment()?.alternatives()?.joinToString(" or ") ?: "",
                        art?.asset() ?: "",
                        art?.phases()?.size ?: 0,
                        art?.description() ?: "",
                        g?.wordCount() ?: 0,
                        g?.steps()?.size ?: 0,
                        g?.cues()?.size ?: 0,
                        g?.mistakes()?.size ?: 0,
                        g?.breathing() != null,
                        g?.safety() != null,
                        t?.primary()?.joinToString("; ") ?: "",
                        t?.secondary()?.joinToString("; ") ?: "",
                        if (t != null && m != null)
                            MuscleTargetPolicy.contradictions(t, m).joinToString("; ")
                        else "no guide",
                        ExerciseConventions.count(id) ?: "",
                        ExerciseConventions.load(id) ?: "",
                        subs?.size ?: -1,
                        subs?.take(3)?.joinToString("; ") { it.exercise().name() } ?: "",
                    )
                    .joinToString("\t") { it.toString().replace('\n', ' ').replace('\t', ' ') }
        }
        File(out, "exercise-catalogue.tsv").writeText(rows.joinToString("\n") + "\n")
    }
}
