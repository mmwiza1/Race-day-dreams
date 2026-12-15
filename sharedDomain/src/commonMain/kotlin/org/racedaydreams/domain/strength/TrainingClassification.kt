package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Role

/**
 * How much recovery a working set of an exercise is likely to ask of the muscles it trains
 * directly. These four ordered classes describe exercise content only. They are coaching context,
 * not a measurement of fatigue, and they never replace recorded effort when it exists.
 *
 * [weight] is the share of one demanding set that a set of this class counts as when workload is
 * summed: a light accessory set counts a quarter, so light work adds to the total but cannot on its
 * own look like a demanding compound session (0.25 decision 3.3).
 */
enum class RecoveryDemand(val weight: Double) {
    NONE(0.0),
    LOW(0.25),
    MODERATE(0.5),
    HIGH(1.0),
}

/**
 * The maintained training classification of one built-in exercise (0.25 Part 8B, F24-23).
 *
 * The four layers are deliberately separate:
 * - anatomical involvement is [MuscleTargets] (what the muscle map draws);
 * - [direct] regions receive a full working set each time the exercise is performed;
 * - [indirect] regions are involved but are never credited as dedicated training;
 * - [stretched] regions are mobilised, not trained;
 * - [demand] is the recovery demand of a working set;
 * - [coachingPrimary] and [coachingSecondary] are the broad groups used for programming,
 *   substitutions, focus selection and browsing. They are generated from [direct] and [indirect]
 *   plus reviewed exceptions, so they no longer drift from the anatomy independently.
 */
class TrainingStimulus(
    private val exerciseId: String,
    private val direct: Set<MuscleRegion>,
    private val indirect: Set<MuscleRegion>,
    private val stretched: Set<MuscleRegion>,
    private val demand: RecoveryDemand,
    private val coachingPrimary: Set<BodyArea>,
    private val coachingSecondary: Set<BodyArea>,
    private val reviewNote: String?,
) {
    fun exerciseId(): String = exerciseId

    fun direct(): Set<MuscleRegion> = direct

    fun indirect(): Set<MuscleRegion> = indirect

    fun stretched(): Set<MuscleRegion> = stretched

    fun demand(): RecoveryDemand = demand

    fun coachingPrimary(): Set<BodyArea> = coachingPrimary

    fun coachingSecondary(): Set<BodyArea> = coachingSecondary

    /** Why this exercise departs from the default projection, or null when it does not. */
    fun reviewNote(): String? = reviewNote

    /** True when a lower-body region (including the inner thighs) is trained directly. */
    fun lowerBody(): Boolean = direct.any { it in TrainingClassification.LOWER_REGIONS }

    override fun toString(): String =
        "TrainingStimulus[$exerciseId direct=$direct indirect=$indirect demand=$demand]"
}

object TrainingClassification {
    /** Regions whose direct training counts as lower-body work for running coordination. */
    @JvmStatic
    val LOWER_REGIONS: Set<MuscleRegion> =
        setOf(
            MuscleRegion.GLUTE_MAX,
            MuscleRegion.GLUTE_MED,
            MuscleRegion.QUADRICEPS,
            MuscleRegion.HAMSTRINGS,
            MuscleRegion.ADDUCTORS,
            MuscleRegion.CALVES,
            MuscleRegion.TIBIALIS_ANTERIOR,
        )

    private val MOBILITY_ROLES =
        setOf(Role.DYNAMIC_MOBILITY, Role.STATIC_STRETCH, Role.ACTIVATION, Role.BALANCE)

    /**
     * A reviewed departure from the default projection. [direct]/[indirect] replace the anatomical
     * layers for training credit; [keepPrimary]/[dropPrimary] adjust the coaching groups only.
     */
    internal class Review(
        val reason: String,
        val direct: Set<MuscleRegion>? = null,
        val indirect: Set<MuscleRegion>? = null,
        val keepPrimary: Set<BodyArea> = emptySet(),
        val dropPrimary: Set<BodyArea> = emptySet(),
        val demand: RecoveryDemand? = null,
    )

    private const val VERTICAL_PULL =
        "Retained: vertical pulls stay in the Back programming group with the mid back, which is trained substantially but drawn as supporting on the map; only the lats receive direct set credit."
    private const val CARRY_CORE =
        "Retained: loaded carries are programmed as trunk-stability work, so Core stays a coaching group; the map's drawn regions receive the set credit."
    private const val UNDRAWN_TARGET =
        "Retained: the intended target is a deep or undrawn muscle, so no surface region receives direct credit and the coaching group stays Shoulders."

    /**
     * Reviewed exceptions. Every other built-in exercise uses the default projection of its
     * anatomical targets. Corrections that simply accept the anatomy need no entry here; they are
     * listed with their reasons in [CORRECTIONS] so the change report can explain them.
     */
    internal val REVIEWS: Map<String, Review> =
        mapOf(
            "pull-up" to Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "weighted-pull-up" to Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "neutral-grip-pull-up" to
                Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "chin-up" to Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "weighted-chin-up" to Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "lat-pulldown" to Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "close-grip-pulldown" to
                Review(VERTICAL_PULL, keepPrimary = setOf(BodyArea.UPPER_BACK)),
            "farmers-carry" to Review(CARRY_CORE, keepPrimary = setOf(BodyArea.TRUNK)),
            "overhead-dumbbell-carry" to Review(CARRY_CORE, keepPrimary = setOf(BodyArea.TRUNK)),
            "sandbag-carry" to
                Review(
                    "$CARRY_CORE The biceps hold the bag isometrically but a bear-hug carry is not arm training, so Biceps is not a coaching group.",
                    keepPrimary = setOf(BodyArea.TRUNK),
                    dropPrimary = setOf(BodyArea.BICEPS),
                ),
            "cable-internal-rotation" to
                Review(
                    "$UNDRAWN_TARGET The subscapularis is the target; the chest assists and is credited as supporting only.",
                    direct = emptySet(),
                    indirect = setOf(MuscleRegion.PECTORALS),
                    keepPrimary = setOf(BodyArea.SHOULDERS),
                ),
            "scapular-push-up" to
                Review(
                    "$UNDRAWN_TARGET Serratus anterior is the target and has no region on the map; the mid back is credited as supporting only.",
                    direct = emptySet(),
                    indirect = setOf(MuscleRegion.UPPER_BACK),
                    keepPrimary = setOf(BodyArea.SHOULDERS),
                ),
        )

    /** Accepted corrections: the anatomical classification replaces the 0.24 coaching group. */
    internal val CORRECTIONS: Map<String, String> =
        buildMap<String, String> {
            fun group(ids: String, reason: String) {
                for (id in ids.split(" ")) put(id, reason)
            }
            group(
                "deadlift deficit-deadlift snatch-grip-deadlift",
                "Corrected: conventional deadlift variations are hinges led by the glutes and hamstrings with the spinal erectors working hard; the 0.24 group credited glutes and quads only.",
            )
            group(
                "clean clean-jerk hang-clean hang-snatch power-clean power-snatch snatch",
                "Corrected: the pull of an Olympic lift is a powerful hip extension, so the hamstrings are a main mover alongside the glutes and quads.",
            )
            group(
                "sumo-deadlift lateral-lunge",
                "Corrected: the wide or lateral stance makes the inner thighs (adductors) a main mover.",
            )
            group(
                "incline-bench-press incline-dumbbell-press incline-machine-chest-press smith-incline-bench-press",
                "Corrected: the incline shifts substantial work to the front shoulders alongside the chest.",
            )
            group(
                "dumbbell-floor-press kettlebell-floor-press",
                "Corrected: the floor shortens the range at the bottom, so the lockout and the triceps carry a main share.",
            )
            group(
                "hammer-curl wall-supported-hammer-curl zottman-curl",
                "Corrected: the neutral or overhand grip makes the brachioradialis (forearm) a main mover with the biceps.",
            )
            group(
                "anchored-band-flutter-kick anchored-band-straight-leg-hold",
                "Corrected: holding or moving straight legs off the floor is hip-flexor work as well as abdominal bracing.",
            )
            group(
                "back-extension-forty-five-degree good-morning block-pull rack-pull",
                "Corrected: the spinal erectors are trained directly. The lower back is credited as a directly trained region, while Core stays a supporting coaching group so these hinges are not chosen for core-focused workouts.",
            )
            group(
                "bird-dog",
                "Corrected: the extended leg is lifted by the glutes; the trunk remains the main coaching target.",
            )
            group(
                "scapular-pull-up",
                "Corrected: depressing the shoulder blades from a hang uses the lats as well as the lower and mid trapezius.",
            )
            group(
                "upright-row",
                "Corrected: the upper trapezius is a main mover with the side shoulders.",
            )
            group(
                "hack-squat pendulum-squat single-leg-wall-sit forward-step-down",
                "Corrected: these are quadriceps-dominant movements; the glutes work but are supporting, not a main group.",
            )
            group(
                "half-kneeling-hip-flexor-stretch standing-quad-stretch",
                "Corrected: the stretch lengthens both the hip flexors and the quadriceps (the rectus femoris crosses the hip), so both are its mobility targets.",
            )
            group(
                "ankle-circles",
                "Corrected: ankle circles mobilise the calves and the shins together.",
            )
            group(
                "air-bike",
                "Corrected: leg drive provides most of the work; the arms assist and are supporting.",
            )
            group(
                "medicine-ball-slam",
                "Corrected: the slam is driven by the lats and trunk flexors; the shoulders lift the ball but are supporting.",
            )
            group(
                "bodyweight-cossack-squat",
                "Corrected: the working leg's glutes and quads do the lifting; the straight leg's inner thigh is stretched, which the map shows separately.",
            )
        }

    /** Every exercise with a reviewed classification or demand decision. */
    @JvmStatic
    val REVIEWED_IDS: Set<String>
        get() =
            REVIEWS.keys + CORRECTIONS.keys + DEMAND_REVIEWS.keys + PreparationCatalogue026.ids()

    private val all: Map<String, TrainingStimulus> by lazy {
        ExerciseMetadataCatalog.entries().keys.associateWith { id ->
            val metadata = ExerciseMetadataCatalog.require(id)
            classify(
                id,
                metadata.primaryRole(),
                metadata.roles(),
                MuscleTargetCatalog.find(id)!!,
                ExerciseCatalog.definition(id)?.exercise(),
            )
        }
    }

    /** The maintained classification for a built-in exercise, or null for custom exercises. */
    @JvmStatic fun find(id: String?): TrainingStimulus? = if (id == null) null else all[id]

    @JvmStatic fun all(): Map<String, TrainingStimulus> = all

    /**
     * Pure classification used by [ExerciseMetadataCatalog] while it is being built; it must not
     * read either catalogue.
     */
    @JvmStatic
    fun classify(
        id: String,
        primaryRole: Role,
        roles: Set<Role>,
        targets: MuscleTargets,
        exercise: StrengthExercise?,
    ): TrainingStimulus {
        PreparationCatalogue026.find(id)?.let { entry ->
            val demand =
                if (entry.metadata.suitability() == ExerciseMetadata.Suitability.BEGINNER_FRIENDLY)
                    RecoveryDemand.NONE
                else RecoveryDemand.LOW
            return TrainingStimulus(
                id,
                emptySet(),
                emptySet(),
                emptySet(),
                demand,
                entry.metadata.primaryAreas(),
                entry.metadata.secondaryAreas(),
                "Preparation or conditioning without direct or indirect strength exposure.",
            )
        }
        val review = REVIEWS[id]
        val mobility = primaryRole in MOBILITY_ROLES
        val direct = review?.direct ?: targets.primary()
        val indirect = (review?.indirect ?: targets.secondary()) - direct
        val coreRole = Role.CORE in roles
        fun project(regions: Set<MuscleRegion>, primary: Boolean): Set<BodyArea> =
            regions
                .filter { primary.not() || it != MuscleRegion.LOWER_BACK || coreRole || mobility }
                .mapNotNull { it.broadArea() }
                .toSet()
        var primaryAreas =
            project(direct, true) +
                (if (mobility) targets.stretched().mapNotNull { it.broadArea() } else emptySet())
        if (mobility && primaryAreas.isEmpty() && targets.deepNote() != null) {
            primaryAreas = MobilityCatalogue025.find(id)?.metadata?.primaryAreas().orEmpty()
        }
        primaryAreas = primaryAreas + (review?.keepPrimary ?: emptySet())
        primaryAreas = primaryAreas - (review?.dropPrimary ?: emptySet())
        val demotedLowerBack =
            if (MuscleRegion.LOWER_BACK in direct && !coreRole && !mobility) setOf(BodyArea.TRUNK)
            else emptySet()
        val secondaryAreas = project(indirect, false) + demotedLowerBack - primaryAreas
        val demand = review?.demand ?: demandOf(id, primaryRole, roles, direct, exercise, mobility)
        return TrainingStimulus(
            id,
            direct,
            indirect,
            targets.stretched(),
            demand,
            primaryAreas,
            secondaryAreas,
            review?.reason ?: CORRECTIONS[id],
        )
    }

    /** Exercises whose recovery demand is set by review rather than by the role rules. */
    internal val DEMAND_REVIEWS: Map<String, Pair<RecoveryDemand, String>> =
        buildMap<String, Pair<RecoveryDemand, String>> {
            put(
                "nordic-hamstring-curl",
                RecoveryDemand.HIGH to
                    "Bodyweight but a near-maximal eccentric hamstring load; treated as demanding for running coordination.",
            )
            put(
                "q-rope-tall-kneeling-pull",
                RecoveryDemand.LOW to
                    "Tall kneeling removes lower-body drive from the repeated vertical pull.",
            )
            put(
                "q-rope-half-kneeling-diagonal-pull",
                RecoveryDemand.LOW to
                    "Supported kneeling diagonal pull primarily loads the upper body.",
            )
            put(
                "q-rope-alternating-hammer-curl",
                RecoveryDemand.LOW to
                    "Local elbow-flexor work with no meaningful lower-body loading.",
            )
            put(
                "q-rope-alternating-triceps-pressdown",
                RecoveryDemand.LOW to "Local elbow-extension work with no lower-body drive.",
            )
            put(
                "q-rope-split-stance-chest-press",
                RecoveryDemand.LOW to "Split stance provides balance while the upper body presses.",
            )
            put(
                "q-rope-low-anchor-squat",
                RecoveryDemand.MODERATE to
                    "Repeated bilateral hip and knee extension against rope resistance.",
            )
            put(
                "q-rope-seated-horizontal-row",
                RecoveryDemand.LOW to "Seated upper-body pulls without standing lower-body work.",
            )
            put(
                "q-rope-squat-hold-row",
                RecoveryDemand.MODERATE to
                    "Sustained squat position adds meaningful quadriceps loading during the pulls.",
            )
            put(
                "double-elevated-single-leg-hip-thrust",
                RecoveryDemand.MODERATE to "Loaded unilateral hip extension through a longer range.",
            )
            put(
                "overhead-march",
                RecoveryDemand.LOW to
                    "Stationary balance and unloaded knee raises with a static overhead hold.",
            )
            put(
                "jumping-lunge-jump-squat-combination",
                RecoveryDemand.MODERATE to
                    "Repeated bilateral and split landings carry meaningful plyometric demand.",
            )
            fun moderate(ids: String, reason: String) {
                for (id in ids.split(" ")) put(id, RecoveryDemand.MODERATE to reason)
            }
            moderate(
                "reverse-nordic glute-ham-raise",
                "Bodyweight, but a hard eccentric thigh load.",
            )
            moderate(
                "goblet-squat kettlebell-goblet-squat cable-pull-through weighted-wall-sit",
                "Loaded squat or hinge pattern whose practical load is limited by the implement or by holding a position; less demanding than a barbell lift.",
            )
            moderate(
                "kettlebell-swing american-kettlebell-swing wall-ball plate-squat-to-press devil-press kettlebell-thruster",
                "Ballistic or conditioning-style lower-body work with light-to-moderate loads.",
            )
        }

    private fun demandOf(
        id: String,
        primaryRole: Role,
        roles: Set<Role>,
        direct: Set<MuscleRegion>,
        exercise: StrengthExercise?,
        mobility: Boolean,
    ): RecoveryDemand {
        DEMAND_REVIEWS[id]?.let {
            return it.first
        }
        if (mobility || direct.isEmpty()) return RecoveryDemand.NONE
        if (
            (Role.ISOLATION in roles && Role.PRIMARY_STRENGTH !in roles) ||
                primaryRole == Role.CALF ||
                primaryRole == Role.HIP_STABILITY ||
                primaryRole == Role.CORE ||
                primaryRole == Role.SCAPULAR_CONTROL
        )
            return RecoveryDemand.LOW
        val loaded = exercise == null || exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
        val lower = direct.any { it in LOWER_REGIONS }
        val unilateral = Role.UNILATERAL in roles
        val upperCompound =
            primaryRole in
                setOf(
                    Role.HORIZONTAL_PUSH,
                    Role.VERTICAL_PUSH,
                    Role.HORIZONTAL_PULL,
                    Role.VERTICAL_PULL,
                )
        val compoundLower =
            Role.SQUAT in roles || Role.HINGE in roles || Role.HIP_EXTENSION in roles
        return when {
            lower && Role.POWER in roles && loaded -> RecoveryDemand.HIGH
            lower && (Role.SQUAT in roles || Role.HINGE in roles) && loaded && !unilateral ->
                RecoveryDemand.HIGH
            lower && Role.POWER in roles -> RecoveryDemand.MODERATE
            lower && compoundLower && loaded -> RecoveryDemand.MODERATE
            lower && Role.HAMSTRING in roles && loaded -> RecoveryDemand.MODERATE
            lower && unilateral && loaded -> RecoveryDemand.MODERATE
            lower && Role.CONDITIONING in roles -> RecoveryDemand.MODERATE
            Role.PRIMARY_STRENGTH in roles && loaded -> RecoveryDemand.MODERATE
            upperCompound &&
                (loaded || Role.VERTICAL_PULL in roles || Role.VERTICAL_PUSH in roles) ->
                RecoveryDemand.MODERATE
            Role.CARRY in roles && loaded -> RecoveryDemand.MODERATE
            Role.CONDITIONING in roles -> RecoveryDemand.MODERATE
            else -> RecoveryDemand.LOW
        }
    }
}
