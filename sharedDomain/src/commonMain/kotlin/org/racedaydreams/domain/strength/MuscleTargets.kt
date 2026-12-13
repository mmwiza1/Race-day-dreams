package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea

/**
 * Fine anatomical regions drawn by the shared muscle map. Each region is a visible, superficial
 * area of the drawing; deep muscles are never given their own region (see [deepNote]).
 *
 * [broadArea] is the canonical link to the coarse [BodyArea] used by programmes, substitution,
 * recovery, volume, custom exercises and backups. Those coarse groups are unchanged; fine targets
 * are a display layer that must agree with them (see [MuscleTargetPolicy]). [NECK] has no coarse
 * group yet.
 */
enum class MuscleRegion(private val displayLabel: String, private val broad: BodyArea?) {
    NECK("Neck", BodyArea.NECK),
    TRAPEZIUS_UPPER("Upper trapezius", BodyArea.UPPER_BACK),
    UPPER_BACK("Mid back", BodyArea.UPPER_BACK),
    LATISSIMUS("Lats", BodyArea.LATS),
    LOWER_BACK("Lower back", BodyArea.TRUNK),
    DELTOID_ANTERIOR("Front shoulders", BodyArea.SHOULDERS),
    DELTOID_LATERAL("Side shoulders", BodyArea.SHOULDERS),
    DELTOID_POSTERIOR("Rear shoulders", BodyArea.SHOULDERS),
    PECTORALS("Chest", BodyArea.CHEST),
    BICEPS("Biceps", BodyArea.BICEPS),
    TRICEPS("Triceps", BodyArea.TRICEPS),
    FOREARM_FLEXORS("Forearm flexors", BodyArea.FOREARMS),
    FOREARM_EXTENSORS("Forearm extensors and brachioradialis", BodyArea.FOREARMS),
    RECTUS_ABDOMINIS("Abs", BodyArea.TRUNK),
    OBLIQUES("Obliques", BodyArea.TRUNK),
    HIP_FLEXORS("Hip flexors", BodyArea.HIP_FLEXORS),
    GLUTE_MAX("Glutes", BodyArea.GLUTES),
    GLUTE_MED("Side glutes", BodyArea.GLUTES),
    QUADRICEPS("Quads", BodyArea.QUADS),
    ADDUCTORS("Inner thighs", BodyArea.HIP_ADDUCTORS),
    HAMSTRINGS("Hamstrings", BodyArea.HAMSTRINGS),
    CALVES("Calves", BodyArea.CALVES),
    TIBIALIS_ANTERIOR("Shins", BodyArea.LOWER_LEG);

    fun label(): String = displayLabel

    /** Stable identifier used in geometry and documentation. Never rename. */
    fun id(): String = name.lowercase()

    fun broadArea(): BodyArea? = broad

    companion object {
        @JvmStatic fun fromId(id: String?): MuscleRegion? = entries.firstOrNull { it.id() == id }
    }
}

enum class BodySide {
    LEFT,
    RIGHT,
}

enum class MuscleRole {
    PRIMARY,
    SECONDARY,

    /** Region lengthened by a mobility or stretching movement; never a strength target. */
    STRETCHED,
}

/**
 * Intended training targets for display. These are not measured activation, recovery or readiness.
 * [sides] limits highlighting to one side for future unilateral use; both sides by default.
 * [deepNote] names deep muscles that cannot be drawn (for example the brachialis); it is used only
 * in accessible text, never as a reason to highlight an unrelated region.
 */
data class MuscleTargets(
    private val primary: Set<MuscleRegion>,
    private val secondary: Set<MuscleRegion> = emptySet(),
    private val stretched: Set<MuscleRegion> = emptySet(),
    private val sides: Set<BodySide> = BodySide.entries.toSet(),
    private val deepNote: String? = null,
) {

    fun primary(): Set<MuscleRegion> = primary

    fun secondary(): Set<MuscleRegion> = secondary

    fun stretched(): Set<MuscleRegion> = stretched

    fun sides(): Set<BodySide> = sides

    fun deepNote(): String? = deepNote

    /** The role drawn for one region on one side, or null when the region stays neutral. */
    fun roleOf(region: MuscleRegion, side: BodySide?): MuscleRole? {
        if (side != null && side !in sides) return null
        return when (region) {
            in primary -> MuscleRole.PRIMARY
            in secondary -> MuscleRole.SECONDARY
            in stretched -> MuscleRole.STRETCHED
            else -> null
        }
    }

    /** One spoken summary for screen readers; it carries everything the colours show. */
    fun accessibleDescription(exerciseName: String): String {
        val parts = mutableListOf<String>()
        if (primary.isNotEmpty()) parts += "Primary: ${names(primary)}."
        if (secondary.isNotEmpty()) parts += "Secondary: ${names(secondary)}."
        if (stretched.isNotEmpty())
            parts += "Stretched or mobilised, not strength work: ${names(stretched)}."
        if (sides.size == 1)
            parts +=
                "${sides.single().name.lowercase().replaceFirstChar { it.uppercase() }} side only."
        deepNote?.let { parts += it }
        return "Muscle map for $exerciseName. " + parts.joinToString(" ")
    }

    private fun names(regions: Set<MuscleRegion>): String =
        MuscleRegion.entries.filter { it in regions }.joinToString(", ") { it.label() }
}

/**
 * Relationship between anatomical [MuscleTargets] and the coaching [ExerciseMetadata] groups.
 *
 * The two layers answer different questions. Anatomical targets show which visible muscles take a
 * meaningful part in the movement. The coarse groups drive programmes, substitution, recovery and
 * volume attribution, and are deliberately left unchanged (owner decision R-2, 10 December). So the
 * map may show more than the coaching groups, and the two may rank a muscle differently.
 *
 * [contradictions] are genuine errors and must be empty for every built-in exercise:
 * - no primary (or, for a pure stretch, no stretched) region;
 * - a region listed in two roles;
 * - none of the coaching primary groups appears anywhere on the map (the map would describe a
 *   different exercise).
 *
 * [legacyDifferences] are expected, reviewed differences. They are recorded, one line per exercise,
 * in docs/strength-mobility-0.24/legacy-classification-differences.csv, which a test keeps in step
 * with the data. Correcting a coaching group is a separate owner decision because it changes
 * volume, substitution or programme behaviour.
 */
object MuscleTargetPolicy {
    @JvmStatic
    fun contradictions(targets: MuscleTargets, metadata: ExerciseMetadata): List<String> {
        val out = mutableListOf<String>()
        val textOnlyMobility =
            targets.deepNote() != null &&
                !ExerciseCatalog.countsTowardsStrengthAnalytics(metadata.exerciseId()) &&
                targets.primary().isEmpty() &&
                targets.secondary().isEmpty() &&
                targets.stretched().isEmpty()
        if (!textOnlyMobility && targets.primary().isEmpty() && targets.stretched().isEmpty())
            out += "no primary or stretched region"
        val both = targets.primary() intersect targets.secondary()
        if (both.isNotEmpty()) out += "both primary and secondary: ${both.joinToString()}"
        val stretchedTrained =
            targets.stretched() intersect (targets.primary() + targets.secondary())
        if (stretchedTrained.isNotEmpty())
            out += "both trained and stretched: ${stretchedTrained.joinToString()}"
        val drawn =
            (targets.primary() + targets.secondary() + targets.stretched())
                .mapNotNull { it.broadArea() }
                .toSet()
        if (
            !textOnlyMobility &&
                metadata.primaryAreas().isNotEmpty() &&
                (metadata.primaryAreas() intersect drawn).isEmpty()
        )
            out += "no coaching primary group is drawn: ${metadata.primaryAreas()}"
        return out
    }

    /**
     * Reviewed differences between the map and the unchanged coaching groups, in a stable order.
     */
    @JvmStatic
    fun legacyDifferences(targets: MuscleTargets, metadata: ExerciseMetadata): List<String> {
        val out = mutableListOf<String>()
        val drawnPrimary = targets.primary().mapNotNull { it.broadArea() }.toSet()
        val drawnSecondary = targets.secondary().mapNotNull { it.broadArea() }.toSet()
        val drawn = drawnPrimary + drawnSecondary
        fun names(areas: Collection<BodyArea>) =
            BodyArea.entries.filter { it in areas }.joinToString("+") { it.name }
        val coachingOnly = metadata.primaryAreas() - drawnPrimary
        if (coachingOnly.isNotEmpty())
            out += "coaching primary not anatomical primary: ${names(coachingOnly)}"
        val anatomyOnly = drawnPrimary - metadata.primaryAreas()
        if (anatomyOnly.isNotEmpty())
            out += "anatomical primary not coaching primary: ${names(anatomyOnly)}"
        val secondaryNotDrawn = metadata.secondaryAreas() - drawn
        if (secondaryNotDrawn.isNotEmpty())
            out += "coaching secondary not drawn: ${names(secondaryNotDrawn)}"
        val ungrouped = drawn - metadata.primaryAreas() - metadata.secondaryAreas()
        if (ungrouped.isNotEmpty()) out += "drawn without a coaching group: ${names(ungrouped)}"
        return out
    }
}

/**
 * Reviewed anatomical targets for every built-in exercise, from [ExerciseGuideLibrary]. Custom
 * exercises have no entry: nothing is derived or invented for them.
 */
object MuscleTargetCatalog {
    @JvmStatic fun find(id: String?): MuscleTargets? = ExerciseGuideLibrary.byId(id)?.targets

    @JvmStatic fun ids(): Set<String> = ExerciseGuideLibrary.ids()
}
