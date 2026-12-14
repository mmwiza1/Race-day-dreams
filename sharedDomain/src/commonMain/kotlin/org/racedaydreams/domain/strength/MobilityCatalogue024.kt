package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.CatalogueAdditions024.Entry
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadata.Suitability
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.StrengthExercise.Mode
import org.racedaydreams.domain.strength.StrengthExercise.Region

/**
 * 0.24 Part 7C mobility, stretching and related entries that already have accurate, approved
 * artwork: seven promoted running-routine movements (sharing the routine images) and two bodyweight
 * variations that reuse the pre-0.24 production images, kept byte-identical under new names. The
 * remaining approved mobility candidates are staged in
 * docs/strength-mobility-0.24/7c-staged-mobility.json until their artwork exists.
 *
 * Analytics: every ID in [analyticsExcluded] is saved and shown in history but never counts toward
 * PBs, e1RM, strength volume, muscle workload, recovery load or target progression (approved
 * per-exercise policy, PART_7B_1_IMPLEMENTATION.md §11). No pre-0.24 ID is ever in that set.
 */
internal object MobilityCatalogue024 {
    private val bodyweight = listOf(setOf<Equipment>())
    private const val SIDE = "Finish one side, then the other."

    val entries: List<Entry> =
        listOf(
            Entry(
                "half-kneeling-hip-flexor-stretch",
                "Half-Kneeling Hip Flexor Stretch",
                listOf(
                    "Hip Flexor Stretch",
                    "Kneeling Hip Flexor Stretch",
                    "Kneeling Lunge Stretch",
                ),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.STATIC_STRETCH),
                setOf(BodyArea.HIP_FLEXORS),
                setOf(BodyArea.GLUTES),
                Suitability.BEGINNER_FRIENDLY,
                bodyweight,
                "bodyweight (mat or pad)",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "stretch",
                "Half-kneel on a mat with the front foot flat and the trunk upright.",
                "Squeeze the glute of the kneeling leg and shift the pelvis gently forward until you feel a stretch at the front of that hip. Hold. $SIDE",
                "Tuck the pelvis under slightly before shifting forward.",
                "Avoid arching the lower back to go further.",
                listOf("Standing Quad Stretch", "Couch Stretch"),
                "guide_hip_flexor",
                listOf("Half-kneel; gentle forward shift"),
                "Half-Kneeling Hip Flexor Stretch. Half-kneel on a mat with the front foot flat and the trunk upright. Squeeze the glute of the kneeling leg and gently shift the pelvis forward without arching the back, feeling a stretch at the front of the hip.",
            ),
            Entry(
                "seated-figure-four-stretch",
                "Seated Figure-Four Stretch",
                listOf(
                    "Seated Glute Stretch",
                    "Chair Figure-Four Stretch",
                    "Seated Piriformis Stretch",
                ),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.STATIC_STRETCH),
                setOf(BodyArea.GLUTES),
                emptySet(),
                Suitability.BEGINNER_FRIENDLY,
                listOf(setOf(Equipment.STABLE_CHAIR)),
                "stable chair",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "stretch",
                "Sit tall on a stable chair with one foot flat and rest the other ankle across the opposite thigh.",
                "Keeping your back long, hinge forward gently from the hips until you feel a stretch in the buttock of the crossed leg. Hold. $SIDE",
                "Hinge from the hips with a long back.",
                "Avoid pushing the crossed knee down or rounding forward.",
                listOf("Pigeon Stretch", "Supine Figure-Four Stretch"),
                "guide_seated_glute",
                listOf("Sit securely; gentle stretch"),
                "Seated Figure-Four Stretch. Sit on a stable chair with one foot flat, rest the other ankle across the opposite thigh and hinge forward gently without forcing the knee down.",
            ),
            Entry(
                "standing-quad-stretch",
                "Standing Quad Stretch",
                listOf("Standing Quadriceps Stretch", "Quad Stretch"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.STATIC_STRETCH),
                setOf(BodyArea.QUADS),
                setOf(BodyArea.HIP_FLEXORS),
                Suitability.BEGINNER_FRIENDLY,
                bodyweight,
                "bodyweight (wall or rail for balance)",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "stretch",
                "Stand tall holding a wall or rail with one hand.",
                "Bend one knee and hold that ankle behind you, bringing the heel towards the buttock until you feel a stretch at the front of the thigh. Keep the knees close together. Hold. $SIDE",
                "Knees together and pelvis tucked slightly.",
                "Avoid arching the back or pulling the knee out to the side.",
                listOf("Half-Kneeling Hip Flexor Stretch", "Couch Stretch"),
                "guide_quad_stretch",
                listOf("Stand supported; hold gently"),
                "Standing Quad Stretch. Hold a stable rail, bend the other knee and gently hold the ankle behind you, keeping balance and avoiding force.",
            ),
            Entry(
                "ankle-circles",
                "Ankle Circles",
                listOf("Ankle Rotations", "Standing Ankle Circles"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.REPS_ONLY,
                listOf(Role.DYNAMIC_MOBILITY),
                setOf(BodyArea.LOWER_LEG),
                setOf(BodyArea.CALVES),
                Suitability.BEGINNER_FRIENDLY,
                bodyweight,
                "bodyweight (wall or rail for balance)",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "mobility",
                "Stand holding a wall or rail and lift one foot slightly off the floor.",
                "Draw slow, full circles with the lifted foot, half the circles one way and half the other way. Count each circle. $SIDE",
                "Move the ankle, not the whole leg.",
                "Avoid rushing or making small, jerky circles.",
                listOf("Half-Kneeling Ankle Rock", "Straight-Knee Calf Stretch"),
                "guide_ankle_circles",
                listOf("Supported gentle ankle rotation"),
                "Ankle Circles. Hold a stable rail, lift one foot slightly and rotate the ankle slowly in both directions while the supporting leg and trunk stay steady.",
            ),
            Entry(
                "half-kneeling-ankle-rock",
                "Half-Kneeling Ankle Rock",
                listOf(
                    "Ankle Rocks",
                    "Knee-to-Wall Ankle Mobility",
                    "Knee-to-Wall Stretch",
                    "Ankle Dorsiflexion Rock",
                ),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.REPS_ONLY,
                listOf(Role.DYNAMIC_MOBILITY),
                setOf(BodyArea.CALVES),
                emptySet(),
                Suitability.BEGINNER_FRIENDLY,
                bodyweight,
                "bodyweight (mat; optional wall)",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "mobility",
                "Half-kneel on a mat with the front foot flat. You can face a wall and use it as a target for the front knee.",
                "Keeping the front heel down, rock the front knee forward over the toes as far as is comfortable, then back. Count each rock. $SIDE",
                "The front heel stays down throughout.",
                "Avoid letting the knee collapse inwards or the heel lift.",
                listOf("Ankle Circles", "Bent-Knee Calf Stretch"),
                "guide_ankle_rocks",
                listOf("Half-kneeling", "Rock gently; heel down"),
                "Half-Kneeling Ankle Rock. Half-kneeling with the front foot flat, move the front knee gently forward over the toes while keeping the heel down, then return.",
            ),
            Entry(
                "straight-knee-calf-stretch",
                "Straight-Knee Calf Stretch",
                listOf("Wall Calf Stretch", "Calf Stretch", "Gastrocnemius Stretch"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.STATIC_STRETCH),
                setOf(BodyArea.CALVES),
                emptySet(),
                Suitability.BEGINNER_FRIENDLY,
                listOf(setOf(Equipment.WALL)),
                "wall",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "stretch",
                "Face a wall with both hands on it, one foot forward with the knee softly bent and the other leg straight behind you.",
                "Keeping the back heel down and the back knee straight, lean gently towards the wall until you feel a stretch in the calf of the back leg. Hold. $SIDE",
                "Back heel down and toes pointing forward.",
                "Avoid bouncing or letting the back heel lift.",
                listOf("Half-Kneeling Ankle Rock", "Ankle Circles"),
                "guide_calf_stretch",
                listOf("Back heel down; gentle stretch"),
                "Straight-Knee Calf Stretch. Hold a stable wall, front knee softly bent and back leg straight with the whole back foot including heel down; lean gently without bouncing.",
            ),
            Entry(
                "forward-leg-swing",
                "Forward Leg Swing",
                listOf("Leg Swings", "Front-to-Back Leg Swing", "Forward and Backward Leg Swing"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.REPS_ONLY,
                listOf(Role.DYNAMIC_MOBILITY),
                setOf(BodyArea.HAMSTRINGS, BodyArea.HIP_FLEXORS),
                setOf(BodyArea.GLUTES),
                Suitability.BEGINNER_FRIENDLY,
                bodyweight,
                "bodyweight (wall or rail for balance)",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "mobility",
                "Stand side-on to a wall or rail, holding it with the near hand, weight on the inside leg.",
                "Swing the outside leg gently forward and back in a smooth arc, letting the range build gradually. Count each forward swing. $SIDE",
                "Stay tall and let the swing grow gradually.",
                "Avoid kicking hard or arching the back as the leg goes behind.",
                listOf("Hamstring Sweep", "Lateral Leg Swing"),
                "guide_leg_swings",
                listOf("Swing gently forward", "Return gently behind"),
                "Forward Leg Swing. Hold a stable rail and move one leg gently forward and back while the other foot stays planted and the trunk stays upright.",
            ),
            Entry(
                "bodyweight-cossack-squat",
                "Bodyweight Cossack Squat",
                listOf("Cossack Squat Mobility", "Side-to-Side Cossack Squat"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.REPS_ONLY,
                listOf(Role.DYNAMIC_MOBILITY, Role.SQUAT),
                setOf(BodyArea.HIP_ADDUCTORS),
                setOf(BodyArea.QUADS, BodyArea.GLUTES),
                Suitability.INTERMEDIATE,
                bodyweight,
                "bodyweight",
                ExerciseConventions.Count.EACH_SIDE,
                ExerciseConventions.Load.NONE,
                "mobility",
                "Stand in a wide stance with the toes turned slightly out and the arms forward for balance.",
                "Shift your weight to one side, bending that knee and sitting the hips back while the other leg straightens and its toes lift. Go only as deep as you can with the working heel down, then push back to the centre. $SIDE",
                "Working heel down; straight-leg toes up.",
                "Avoid letting the bent knee collapse inwards or rounding the back.",
                listOf("Cossack Squat", "Adductor Rockback"),
                "guide_bodyweight_cossack_squat",
                listOf("Wide comfortable stance", "Shift to one side; working heel down"),
                "Bodyweight Cossack Squat. Stand in a wide stance with the arms forward. Shift to one side, bending that knee with the heel down while the other leg straightens and its toes lift, then return to the centre.",
            ),
            Entry(
                "bodyweight-tibialis-raise",
                "Bodyweight Tibialis Raise",
                listOf("Toe Raises", "Wall Tibialis Raise", "Standing Toe Raise"),
                "Calves",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.REPS_ONLY,
                listOf(Role.CALF),
                setOf(BodyArea.LOWER_LEG),
                emptySet(),
                Suitability.BEGINNER_FRIENDLY,
                listOf(setOf(Equipment.WALL)),
                "wall",
                ExerciseConventions.Count.STANDARD,
                ExerciseConventions.Load.NONE,
                "calf",
                "Lean your back against a wall with your feet a short step forward and your heels on the floor.",
                "Lift the front of both feet towards your shins as high as you can while the heels stay down, then lower them slowly.",
                "Heels stay down; lift the toes high.",
                "Avoid rocking off the wall or slapping the feet down.",
                listOf("Tibialis Raise", "Ankle Circles"),
                "guide_bodyweight_tibialis_raise",
                listOf("Wall support; heels on floor", "Lift forefeet; keep heels down"),
                "Bodyweight Tibialis Raise. Lean your back against a wall with your feet a short step forward. Keeping your heels down, lift the front of both feet towards your shins, then lower them slowly.",
            ),
        )

    private val byId = entries.associateBy { it.definition.exercise().id() }

    fun ids(): Set<String> = byId.keys

    fun guide(id: String): TechniqueGuide? = byId[id]?.guide

    fun artwork(id: String): TechniqueIllustrations.Artwork? = byId[id]?.artwork

    /**
     * Mobility, stretch and preparation IDs that never count toward strength analytics. The
     * bodyweight tibialis raise is deliberately absent: it is tibialis strengthening, like the
     * existing loaded entry.
     */
    private val excluded: Set<String> by lazy { ids() - "bodyweight-tibialis-raise" }

    fun analyticsExcluded(): Set<String> = excluded

    internal fun eachSideWithoutUnilateralRole(): Set<String> =
        entries
            .filter {
                it.count == ExerciseConventions.Count.EACH_SIDE &&
                    Role.UNILATERAL !in it.metadata.roles()
            }
            .map { it.definition.exercise().id() }
            .toSet()

    /**
     * Running warm-up routine movements and their catalogue identities, for issue #65. Routines
     * themselves are unchanged and keep their own guides.
     */
    val routineLinks: Map<String, String> =
        mapOf(
            "swing" to "forward-leg-swing",
            "hip" to "half-kneeling-hip-flexor-stretch",
            "quad" to "standing-quad-stretch",
            "glute" to "seated-figure-four-stretch",
            "circles" to "ankle-circles",
            "calf-stretch" to "straight-knee-calf-stretch",
            "ankle" to "half-kneeling-ankle-rock",
            "lunge" to "bodyweight-walking-lunge",
            "bridge" to "glute-bridge",
            "calf" to "standing-calf-raise",
        )
}
