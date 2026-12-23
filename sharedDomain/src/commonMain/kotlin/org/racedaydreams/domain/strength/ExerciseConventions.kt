package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * How a catalogue exercise is meant to be counted and loaded when it is entered.
 *
 * This is catalogue metadata only. It never changes a stored value and no calculation reads it:
 * records, volume, estimates and progression use the numbers exactly as they were recorded. Sets
 * recorded before 0.24 were entered without these labels, so their meaning is "as recorded"; a
 * convention may only be shown against sets entered with it (see the 0.24 Part 7B.1 notes).
 */
object ExerciseConventions {
    enum class Count {
        /** One count for the whole movement: both sides together, or a single bilateral effort. */
        STANDARD,

        /** Each side is counted separately, and the same count is done on each side. */
        EACH_SIDE,

        /** Each direction of travel is counted separately. */
        EACH_DIRECTION,
    }

    enum class Load {
        /** No external load is recorded. */
        NONE,

        /** The whole external load: the loaded bar, the machine setting, the vest or the plate. */
        TOTAL,

        /** The load of each hand-held implement: one dumbbell or kettlebell of a pair. */
        EACH_IMPLEMENT,
    }

    /**
     * Side-specific or alternating exercises that do not carry the unilateral role. Every catalogue
     * entry with the unilateral role is also counted per side.
     */
    private val eachSideWithoutUnilateralRole =
        setOf(
            "concentration-curl",
            "side-plank",
            "weighted-side-plank",
            "dead-bug",
            "dead-bug-heel-tap",
            "bird-dog",
            "pallof-press",
            "banded-pallof-press",
            "standing-pallof-hold",
            "russian-twist",
            "plank-shoulder-tap",
            "plank-hip-dip",
            "bicycle-crunch",
            "heel-touch-crunch",
            "oblique-crunch",
        )

    private val eachDirection = setOf("lateral-band-walk")

    /** Null for an identity the catalogue does not define, such as a custom exercise. */
    @JvmStatic
    fun count(exerciseId: String?): Count? {
        ExerciseCatalog.definition(exerciseId) ?: return null
        (CatalogueAdditions025.find(exerciseId)
                ?: CatalogueAdditions0311.find(exerciseId)
                ?: MobilityCatalogue025.find(exerciseId)
                ?: PreparationCatalogue026.find(exerciseId))
            ?.let {
                return it.count
            }
        val metadata = ExerciseMetadataCatalog.find(exerciseId) ?: return null
        return when {
            exerciseId in eachDirection -> Count.EACH_DIRECTION
            exerciseId in CatalogueAdditions024.eachDirection() -> Count.EACH_DIRECTION
            exerciseId in eachSideWithoutUnilateralRole -> Count.EACH_SIDE
            exerciseId in CatalogueAdditions024.eachSideWithoutUnilateralRole() -> Count.EACH_SIDE
            exerciseId in MobilityCatalogue024.eachSideWithoutUnilateralRole() -> Count.EACH_SIDE
            ExerciseMetadata.Role.UNILATERAL in metadata.roles() -> Count.EACH_SIDE
            else -> Count.STANDARD
        }
    }

    /** Null for an identity the catalogue does not define, such as a custom exercise. */
    @JvmStatic
    fun load(exerciseId: String?): Load? {
        val definition = ExerciseCatalog.definition(exerciseId) ?: return null
        (CatalogueAdditions025.find(exerciseId)
                ?: CatalogueAdditions0311.find(exerciseId)
                ?: MobilityCatalogue025.find(exerciseId)
                ?: PreparationCatalogue026.find(exerciseId))
            ?.let {
                return it.load
            }
        val metadata = ExerciseMetadataCatalog.find(exerciseId) ?: return null
        if (!definition.exercise().measurement().usesLoad()) return Load.NONE
        val handHeld =
            metadata.equipment().alternatives().any {
                ExerciseMetadata.Equipment.DUMBBELLS in it ||
                    ExerciseMetadata.Equipment.KETTLEBELLS in it
            }
        return if (handHeld) Load.EACH_IMPLEMENT else Load.TOTAL
    }

    internal fun eachSideExceptions(): Set<String> =
        eachSideWithoutUnilateralRole +
            CatalogueAdditions024.eachSideWithoutUnilateralRole() +
            MobilityCatalogue024.eachSideWithoutUnilateralRole()

    internal fun eachDirectionIds(): Set<String> =
        eachDirection + CatalogueAdditions024.eachDirection()
}
