package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.MuscleRegion.*

/**
 * 0.24 Part 7C guides. Stretches and mobility drills use the `stretched` layer for the regions
 * being lengthened or moved through range, so the map never presents them as strength work.
 */
internal object MobilityGuides {
    private const val GENTLE =
        "Move only within a comfortable, pain-free range and never bounce. Stop if you feel sharp pain, pinching, numbness or tingling."
    private const val BEFORE_POWER =
        "Long static holds are best kept away from the minutes just before maximal or explosive work; use dynamic mobility then instead."

    val entries: List<GuideEntry> =
        listOf(
            guide(
                "half-kneeling-hip-flexor-stretch",
                "A static stretch for the front of the hip of the kneeling leg. Tucking the pelvis and squeezing the glute creates the stretch, rather than lunging further forward.",
                "A mat or folded pad under the knee.",
                "Half-kneel with the back knee on the pad under the hip and the front foot flat, front knee over the ankle. Stand the trunk upright.",
                listOf(
                    "Tuck the pelvis under slightly, as if bringing the belt buckle up.",
                    "Squeeze the glute of the kneeling leg.",
                    "Shift the pelvis gently forward until you feel a stretch at the front of that hip.",
                    "Hold, breathing slowly, then repeat with the other knee down.",
                ),
                listOf("Tuck, then shift", "Glute of the back leg squeezed", "Ribs down"),
                listOf(
                    "Arching the lower back",
                    "Lunging too far forward",
                    "Leaning the trunk forward",
                ),
                Breathing.MOBILITY,
                "$GENTLE $BEFORE_POWER",
                emptySet(),
                setOf(GLUTE_MAX),
                stretched = setOf(HIP_FLEXORS, QUADRICEPS),
            ),
            guide(
                "seated-figure-four-stretch",
                "A seated glute stretch in a figure-four position: the ankle rests across the opposite thigh and a gentle hip hinge creates the stretch.",
                "A stable chair.",
                "Sit tall near the front of the chair with one foot flat. Rest the other ankle across the opposite thigh, just above the knee.",
                listOf(
                    "Lengthen your back.",
                    "Hinge forward slowly from the hips until you feel a stretch in the buttock of the crossed leg.",
                    "Hold, breathing slowly.",
                    "Sit up and repeat with the other leg crossed.",
                ),
                listOf("Hinge from the hips", "Long back", "Relax the crossed knee"),
                listOf(
                    "Pushing the knee down",
                    "Rounding the back",
                    "Flexing the crossed foot hard against the thigh",
                ),
                Breathing.MOBILITY,
                "$GENTLE Ease off if the crossed knee feels strained.",
                emptySet(),
                stretched = setOf(GLUTE_MAX, GLUTE_MED),
                deep = DeepMuscles.DEEP_HIP,
            ),
            guide(
                "standing-quad-stretch",
                "A standing stretch for the front of the thigh, holding the ankle behind you with support for balance.",
                "A wall or stable rail for balance.",
                "Stand tall holding the wall or rail with one hand, feet hip-width apart.",
                listOf(
                    "Bend one knee and take hold of that ankle behind you.",
                    "Bring the heel towards the buttock until you feel a stretch at the front of the thigh.",
                    "Keep the knees close together and tuck the pelvis slightly.",
                    "Hold, then lower and repeat on the other leg.",
                ),
                listOf("Knees together", "Pelvis tucked", "Stand tall"),
                listOf("Arching the back", "Knee drifting out to the side", "Yanking the foot"),
                Breathing.MOBILITY,
                GENTLE,
                emptySet(),
                stretched = setOf(QUADRICEPS, HIP_FLEXORS),
            ),
            guide(
                "ankle-circles",
                "Slow, controlled circles of one ankle to move it through its full range, with support for balance.",
                "A wall or stable rail for balance.",
                "Stand holding the wall or rail and lift one foot just off the floor.",
                listOf(
                    "Draw slow, full circles with the lifted foot, moving only at the ankle.",
                    "Do half of your circles in one direction, then half in the other.",
                    "Count each circle.",
                    "Repeat on the other ankle.",
                ),
                listOf("Move only the ankle", "Big, slow circles", "Standing leg steady"),
                listOf("Circling the whole leg", "Rushing", "Locking the standing knee"),
                Breathing.MOBILITY,
                null,
                emptySet(),
                stretched = setOf(CALVES, TIBIALIS_ANTERIOR),
            ),
            guide(
                "half-kneeling-ankle-rock",
                "A half-kneeling drill that rocks the front knee forward over the toes with the heel down, to improve ankle bend. Using a wall as a target is the knee-to-wall version of the same movement.",
                "A mat or pad under the back knee; optionally a wall in front.",
                "Half-kneel with the front foot flat. If using a wall, face it with the front toes a short distance away.",
                listOf(
                    "Keeping the front heel down, rock the front knee forward over the toes as far as is comfortable.",
                    "If using a wall, aim to touch it lightly with the knee.",
                    "Rock back to the start.",
                    "Count each rock, then switch legs.",
                ),
                listOf("Heel stays down", "Knee tracks over the middle toes", "Smooth rhythm"),
                listOf("Heel lifting", "Knee collapsing inwards", "Forcing the end range"),
                Breathing.MOBILITY,
                null,
                emptySet(),
                stretched = setOf(CALVES),
                deep = DeepMuscles.SOLEUS,
            ),
            guide(
                "straight-knee-calf-stretch",
                "A wall calf stretch with the back knee straight, which targets the upper calf. Bending the back knee would shift it to the deeper calf muscle.",
                "A wall.",
                "Face the wall with both hands on it. Step one foot forward with the knee softly bent and the other leg straight behind, both feet pointing forward.",
                listOf(
                    "Keep the back knee straight and the back heel down.",
                    "Lean gently towards the wall until you feel a stretch in the calf of the back leg.",
                    "Hold, breathing slowly.",
                    "Switch legs.",
                ),
                listOf("Back heel down", "Back knee straight", "Toes forward"),
                listOf("Bouncing", "Back heel lifting", "Back foot turned out"),
                Breathing.MOBILITY,
                "$GENTLE $BEFORE_POWER",
                emptySet(),
                stretched = setOf(CALVES),
            ),
            guide(
                "forward-leg-swing",
                "A dynamic drill swinging one leg forward and back with support, to prepare the hips and hamstrings for running.",
                "A wall or stable rail for balance.",
                "Stand side-on to the wall or rail, holding it with the near hand, weight on the inside leg.",
                listOf(
                    "Swing the outside leg forward and back in a smooth arc.",
                    "Start small and let the range grow over the first few swings.",
                    "Count each forward swing.",
                    "Turn around and swing the other leg.",
                ),
                listOf("Stay tall", "Relaxed, growing swing", "Standing knee soft"),
                listOf(
                    "Kicking hard",
                    "Arching the back on the back swing",
                    "Leaning on the support",
                ),
                Breathing.RHYTHM,
                null,
                emptySet(),
                setOf(GLUTE_MED),
                stretched = setOf(HAMSTRINGS, HIP_FLEXORS),
            ),
            guide(
                "bodyweight-cossack-squat",
                "A bodyweight side-to-side squat that moves the hips through a deep lateral range. The straight leg's inner thigh is stretched while the bent leg works. The loaded barbell version is a separate strength exercise.",
                "None.",
                "Stand in a wide stance with the toes turned slightly out and the arms forward for balance.",
                listOf(
                    "Shift your weight to one side, bending that knee and sitting the hips back.",
                    "Let the other leg straighten with its toes pointing up.",
                    "Go only as deep as you can with the working heel down.",
                    "Push back to the centre.",
                    "Count each side, alternating or finishing one side first.",
                ),
                listOf("Working heel down", "Chest up", "Straight-leg toes up"),
                listOf("Bent knee collapsing inwards", "Rounding the back", "Forcing depth"),
                Breathing.STEADY,
                GENTLE,
                setOf(QUADRICEPS, GLUTE_MAX),
                emptySet(),
                stretched = setOf(ADDUCTORS),
            ),
            guide(
                "bodyweight-tibialis-raise",
                "Lifting the front of the feet towards the shins with the heels down, leaning against a wall. It strengthens the muscles at the front of the shin without equipment. Also called toe raises.",
                "A wall.",
                "Lean your back against the wall with your feet a short step forward, hip-width apart, heels on the floor.",
                listOf(
                    "Keeping your heels down, lift the front of both feet towards your shins as high as you can.",
                    "Pause briefly.",
                    "Lower the feet slowly without slapping them down.",
                ),
                listOf("Heels stay down", "Lift the toes high", "Lower slowly"),
                listOf(
                    "Rocking off the wall",
                    "Slapping the feet down",
                    "Bending the knees to cheat",
                ),
                Breathing.STEADY,
                null,
                setOf(TIBIALIS_ANTERIOR),
            ),
        )
}
