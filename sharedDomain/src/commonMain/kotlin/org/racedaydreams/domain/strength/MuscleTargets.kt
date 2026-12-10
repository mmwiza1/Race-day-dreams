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
    NECK("Neck", null),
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
        if (stretched.isNotEmpty()) parts += "Stretches: ${names(stretched)}."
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
 * Canonical relationship between fine [MuscleTargets] and the coarse [ExerciseMetadata] groups:
 * 1. primary targets map exactly onto the metadata primary groups (every metadata primary group is
 *    drawn as primary, and nothing else is);
 * 2. secondary targets map only onto metadata primary or secondary groups (no unsupported region);
 * 3. every metadata secondary group is drawn (primary or secondary);
 * 4. no region is both primary and secondary, and there is at least one primary.
 *
 * Stretched regions are checked separately in 7C. A non-empty result is a contradiction to fix in
 * the data, never something to hide.
 */
object MuscleTargetPolicy {
    @JvmStatic
    fun problems(targets: MuscleTargets, metadata: ExerciseMetadata): List<String> {
        val out = mutableListOf<String>()
        if (targets.primary().isEmpty()) out += "no primary region"
        val both = targets.primary() intersect targets.secondary()
        if (both.isNotEmpty()) out += "both primary and secondary: ${both.joinToString()}"
        val drawnPrimary = targets.primary().mapNotNull { it.broadArea() }.toSet()
        val drawnSecondary = targets.secondary().mapNotNull { it.broadArea() }.toSet()
        val missingPrimary = metadata.primaryAreas() - drawnPrimary
        if (missingPrimary.isNotEmpty())
            out += "metadata primary not drawn as primary: $missingPrimary"
        val extraPrimary = drawnPrimary - metadata.primaryAreas()
        if (extraPrimary.isNotEmpty()) out += "drawn primary not primary in metadata: $extraPrimary"
        val unsupported = drawnSecondary - metadata.primaryAreas() - metadata.secondaryAreas()
        if (unsupported.isNotEmpty())
            out += "secondary region without a metadata group: $unsupported"
        val missingSecondary = metadata.secondaryAreas() - drawnPrimary - drawnSecondary
        if (missingSecondary.isNotEmpty()) out += "metadata secondary not drawn: $missingSecondary"
        return out
    }
}

/**
 * Reviewed fine targets for catalogue exercises. Exercises without an entry (and every custom
 * exercise) keep their existing text; nothing is derived or invented for them.
 */
object MuscleTargetCatalog {
    private val brachialis =
        "The brachialis, a deep elbow flexor under the biceps, also works; it is not drawn separately."

    private val entries: Map<String, MuscleTargets> =
        mapOf(
            "back-squat" to
                MuscleTargets(
                    primary = setOf(MuscleRegion.QUADRICEPS, MuscleRegion.GLUTE_MAX),
                    secondary = setOf(MuscleRegion.LOWER_BACK),
                ),
            "bench-press" to
                MuscleTargets(
                    primary = setOf(MuscleRegion.PECTORALS),
                    secondary = setOf(MuscleRegion.DELTOID_ANTERIOR, MuscleRegion.TRICEPS),
                ),
            "deadlift" to
                MuscleTargets(
                    primary = setOf(MuscleRegion.GLUTE_MAX, MuscleRegion.QUADRICEPS),
                    secondary =
                        setOf(
                            MuscleRegion.HAMSTRINGS,
                            MuscleRegion.LOWER_BACK,
                            MuscleRegion.UPPER_BACK,
                            MuscleRegion.TRAPEZIUS_UPPER,
                        ),
                ),
            "dumbbell-curl" to curl(brachialis),
            "barbell-curl" to curl(brachialis),
            "ez-bar-curl" to curl(brachialis),
            "incline-dumbbell-curl" to curl(brachialis),
            "preacher-curl" to curl(brachialis),
            "concentration-curl" to curl(brachialis),
            "hammer-curl" to
                MuscleTargets(
                    primary = setOf(MuscleRegion.BICEPS),
                    secondary = setOf(MuscleRegion.FOREARM_EXTENSORS),
                    deepNote =
                        "The neutral grip shifts more work to the brachioradialis on the thumb side of the forearm and to the deep brachialis.",
                ),
        )

    private fun curl(note: String) =
        MuscleTargets(
            primary = setOf(MuscleRegion.BICEPS),
            secondary = setOf(MuscleRegion.FOREARM_FLEXORS),
            deepNote = note,
        )

    @JvmStatic fun find(id: String?): MuscleTargets? = if (id == null) null else entries[id]

    @JvmStatic fun ids(): Set<String> = entries.keys
}
