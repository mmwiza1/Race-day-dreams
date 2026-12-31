package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseConventions.Count
import org.racedaydreams.domain.strength.ExerciseConventions.Load
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadata.Suitability
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.StrengthExercise.Mode
import org.racedaydreams.domain.strength.StrengthExercise.Region

/**
 * The six exercises added in 0.43, reviewed in docs/exercise-wiki-0.43. Append only: identities,
 * measurement and counting conventions are permanent once released. The seventh approved request, a
 * swing with two kettlebells, is a configuration of the kettlebell swing and not an identity.
 */
internal object CatalogueAdditions043 {
    val entries: List<Exercise025> =
        listOf(
            Exercise025(
                "banded-kettlebell-goblet-squat",
                "Banded Kettlebell Goblet Squat",
                listOf("Banded Goblet Squat"),
                "Functional",
                Region.LOWER,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.SQUAT, Role.HIP_STABILITY),
                Suitability.INTERMEDIATE,
                listOf(setOf(Equipment.KETTLEBELLS, Equipment.RESISTANCE_BAND)),
                Count.STANDARD,
                Load.EACH_IMPLEMENT,
                "squat",
                guide(
                    "banded-kettlebell-goblet-squat",
                    "A goblet squat with one kettlebell at the chest and a loop band just below both knees. The band pulls the knees inwards and you keep them over your toes.",
                    "One kettlebell and a short loop band",
                    "Lay the band flat around both shins just below the knees, clear of the joint. Stand with your feet comfortably apart and hold the bell by its horns against your breastbone.",
                    listOf(
                        "Breathe in and brace, pressing gently outwards against the band.",
                        "Bend your knees and hips together, keeping your heels and both sides of each foot down.",
                        "Go only as deep as your knees still follow your toes.",
                        "Push the floor away and stand tall without leaning back.",
                    ),
                    listOf(
                        "Knees over the middle toes.",
                        "Elbows down, bell close to your chest.",
                        "Press out gently, all the way down and up.",
                    ),
                    listOf(
                        "Letting the band pull your knees in or your feet roll outwards.",
                        "Letting the bell drift away from your chest.",
                        "Squatting on with a band that has slipped or pinches.",
                    ),
                    Breathing.BRACE,
                    "Check the band for cracks before you start, and stop if it slides onto the joint.",
                    setOf(MuscleRegion.QUADRICEPS, MuscleRegion.GLUTE_MAX),
                    setOf(
                        MuscleRegion.GLUTE_MED,
                        MuscleRegion.ADDUCTORS,
                        MuscleRegion.UPPER_BACK,
                        MuscleRegion.RECTUS_ABDOMINIS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_banded_kettlebell_goblet_squat",
                    "An athlete holds one kettlebell at the chest with a purple loop below both knees, first standing and then in a squat with the knees over the toes.",
                    listOf("Hold the horns close", "Squat with knees tracking toes"),
                ),
                listOf("Kettlebell Goblet Squat", "Banded Pause Squat"),
            ),
            Exercise025(
                "three-point-supported-dumbbell-row",
                "Three-Point Supported Dumbbell Row",
                listOf(
                    "Three-Point Row",
                    "Three-Point Single-Arm Dumbbell Row",
                    "Standing Supported Single-Arm Row",
                ),
                "Back",
                Region.UPPER,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.HORIZONTAL_PULL, Role.UNILATERAL),
                Suitability.INTERMEDIATE,
                listOf(setOf(Equipment.DUMBBELLS, Equipment.PLYOMETRIC_BOX)),
                Count.EACH_SIDE,
                Load.EACH_IMPLEMENT,
                "horizontal pull",
                guide(
                    "three-point-supported-dumbbell-row",
                    "A one-arm row with both feet on the floor and the free hand on a solid box at about chest height. The hand helps you hold still while one side of the back works.",
                    "One dumbbell and a solid box or platform at about chest height",
                    "Put one palm on top of the box and step back until your arm is long. Soften your knees, hinge at the hips and let the dumbbell hang under the other shoulder.",
                    listOf(
                        "Brace and press lightly down through the supporting hand.",
                        "Draw your elbow back towards your lower ribs.",
                        "Pause, keeping your chest square to the floor.",
                        "Lower until your arm is long again. Finish one side, then swap.",
                    ),
                    listOf(
                        "Long neck, shoulder away from your ear.",
                        "Pull towards your back pocket.",
                        "Both feet stay planted.",
                    ),
                    listOf(
                        "Shrugging the shoulder up as you pull.",
                        "Turning the hips open to lift the weight higher.",
                        "Leaning on a box that can slide or tip.",
                    ),
                    Breathing.PULL,
                    "Test the box with your weight before you pick up the dumbbell. Never stack loose boxes to reach the height.",
                    setOf(MuscleRegion.LATISSIMUS, MuscleRegion.UPPER_BACK),
                    setOf(
                        MuscleRegion.BICEPS,
                        MuscleRegion.DELTOID_POSTERIOR,
                        MuscleRegion.FOREARM_FLEXORS,
                        MuscleRegion.OBLIQUES,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_three_point_supported_dumbbell_row",
                    "With one palm on a high box and both feet on the floor, an athlete lets a dumbbell hang and then draws it back to the ribs.",
                    listOf("Brace and reach down", "Draw elbow back"),
                ),
                listOf("Dumbbell Row", "Chest-Supported Row"),
            ),
            Exercise025(
                "barbell-split-squat",
                "Barbell Split Squat",
                emptyList(),
                "Unilateral",
                Region.LOWER,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.UNILATERAL, Role.SQUAT),
                Suitability.INTERMEDIATE,
                listOf(setOf(Equipment.BARBELL, Equipment.SQUAT_RACK)),
                Count.EACH_SIDE,
                Load.TOTAL,
                "split",
                guide(
                    "barbell-split-squat",
                    "A split squat with a barbell across the upper back. Both feet stay on the floor in one long stance while the front leg does most of the work.",
                    "A barbell and a rack with safety arms",
                    "Set the safety arms just below your lowest position. Take the bar across your upper back, clear of your neck, step back inside the arms and place your feet in a long stance, hip-width apart.",
                    listOf(
                        "Stand tall with your back heel up and brace.",
                        "Bend both knees and lower straight down until the back knee is near the floor.",
                        "Push through the whole front foot to stand up, without moving either foot.",
                        "Finish one side, rest the bar on the rack, then swap legs.",
                    ),
                    listOf(
                        "Lower like a lift, straight down.",
                        "Front foot flat.",
                        "Bar level, hips facing forwards.",
                    ),
                    listOf(
                        "Standing with both feet on one line and wobbling.",
                        "Letting the front heel lift.",
                        "Stepping into each repetition instead of keeping both feet still.",
                    ),
                    Breathing.BRACE,
                    "Practise the stance and the height of the safety arms with an empty bar first.",
                    setOf(MuscleRegion.QUADRICEPS, MuscleRegion.GLUTE_MAX),
                    setOf(
                        MuscleRegion.GLUTE_MED,
                        MuscleRegion.ADDUCTORS,
                        MuscleRegion.HAMSTRINGS,
                        MuscleRegion.LOWER_BACK,
                        MuscleRegion.OBLIQUES,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_barbell_split_squat",
                    "An athlete with a barbell on the upper back stands in a long split stance and lowers the back knee, both feet staying on the floor.",
                    listOf("Establish the split", "Lower on two tracks"),
                ),
                listOf("Dumbbell Split Squat", "Bodyweight Split Squat"),
            ),
            Exercise025(
                "plate-squat-thrust",
                "Plate Squat Thrust",
                listOf("Plate Ground to Overhead Squat"),
                "Functional",
                Region.FULL,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.SQUAT, Role.VERTICAL_PUSH),
                Suitability.INTERMEDIATE,
                listOf(setOf(Equipment.WEIGHT_PLATE)),
                Count.STANDARD,
                Load.TOTAL,
                "squat",
                guide(
                    "plate-squat-thrust",
                    "Squat until one weight plate taps the floor, then stand up and send it overhead in one continuous drive. It is not the squat thrust that jumps the feet back to a plank.",
                    "One weight plate you can hold securely with both hands",
                    "Stand with your feet wide enough for the plate to pass between them. Hold opposite sides of the plate close to your body, with your fingers clear of the lowest edge.",
                    listOf(
                        "Breathe in, brace and squat down.",
                        "Tap the floor lightly with the edge of the plate, keeping hold of it.",
                        "Stand up strongly and let that drive carry the plate past your chest.",
                        "Finish with straight arms overhead and ribs down, then bring the plate down close to you.",
                    ),
                    listOf(
                        "Quiet tap, straight up.",
                        "Legs start it, arms finish it.",
                        "No stop at the chest.",
                    ),
                    listOf(
                        "Bouncing the plate off the floor.",
                        "Rounding your back to reach down.",
                        "Swinging the plate away from you or arching your back overhead.",
                    ),
                    Breathing.POWER,
                    "Keep your fingers clear of the edge that touches the floor, and stop when your grip fades.",
                    setOf(
                        MuscleRegion.QUADRICEPS,
                        MuscleRegion.GLUTE_MAX,
                        MuscleRegion.DELTOID_ANTERIOR,
                    ),
                    setOf(
                        MuscleRegion.TRICEPS,
                        MuscleRegion.HAMSTRINGS,
                        MuscleRegion.UPPER_BACK,
                        MuscleRegion.RECTUS_ABDOMINIS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_plate_squat_thrust",
                    "An athlete squats until a weight plate touches the floor, drives it up past the chest and finishes tall with the plate overhead.",
                    listOf("Tap between feet", "Drive past chest", "Finish tall"),
                ),
                listOf("Plate Squat to Press", "Medicine-Ball Thruster"),
            ),
            Exercise025(
                "landmine-clean-press",
                "Landmine Clean and Press",
                listOf("Angled Bar Clean to Press"),
                "Functional",
                Region.FULL,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.POWER, Role.HINGE, Role.VERTICAL_PUSH, Role.UNILATERAL),
                Suitability.TECHNICAL,
                listOf(setOf(Equipment.BARBELL, Equipment.LANDMINE_ANCHOR)),
                Count.EACH_SIDE,
                Load.TOTAL,
                "hinge",
                guide(
                    "landmine-clean-press",
                    "Lift the free end of an anchored barbell from low down to one shoulder, then press it up along its arc. Hips, trunk and one arm work in turn.",
                    "A barbell in a fixed landmine anchor",
                    "Face the anchor with the end of the bar beside your working side. Hinge, bend your knees and hold the end of the bar with one hand, back long.",
                    listOf(
                        "Brace, then extend your legs and hips to bring the bar up close to your body.",
                        "Soften your knees and receive it at the same shoulder, elbow under the bar.",
                        "Stand still for a breath, then press up and forwards along the arc.",
                        "Return to the shoulder, hinge and lower the bar. Finish one side, then swap.",
                    ),
                    listOf(
                        "Legs lift it, the arm guides it.",
                        "Elbow under the bar at the shoulder.",
                        "Chest faces the anchor.",
                    ),
                    listOf(
                        "Curling the bar up with the arm, away from your body.",
                        "Twisting your trunk under the bar.",
                        "Lifting while the anchor moves.",
                    ),
                    Breathing.POWER,
                    "Use a bolted or rack-mounted anchor and test it without plates. Stop if it shifts.",
                    setOf(
                        MuscleRegion.DELTOID_ANTERIOR,
                        MuscleRegion.TRICEPS,
                        MuscleRegion.QUADRICEPS,
                    ),
                    setOf(
                        MuscleRegion.GLUTE_MAX,
                        MuscleRegion.HAMSTRINGS,
                        MuscleRegion.OBLIQUES,
                        MuscleRegion.UPPER_BACK,
                        MuscleRegion.TRAPEZIUS_UPPER,
                        MuscleRegion.PECTORALS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_landmine_clean_press",
                    "Four side views show one hand lifting the free end of an anchored bar from low down to the shoulder, pressing it along its arc and returning it to the shoulder.",
                    listOf(
                        "Grip low",
                        "Clean to shoulder",
                        "Press along arc",
                        "Return to shoulder",
                    ),
                ),
                listOf("Landmine Press", "Landmine Thruster"),
            ),
            Exercise025(
                "double-kettlebell-clean",
                "Double Kettlebell Clean",
                listOf("Two Kettlebell Clean", "Double KB Clean"),
                "Functional",
                Region.FULL,
                Mode.WEIGHTED,
                MeasurementProfile.LOAD_REPS,
                listOf(Role.POWER, Role.HINGE),
                Suitability.TECHNICAL,
                listOf(setOf(Equipment.KETTLEBELLS)),
                Count.STANDARD,
                Load.EACH_IMPLEMENT,
                "hinge",
                guide(
                    "double-kettlebell-clean",
                    "Bring two matching kettlebells from between your legs to your shoulders at the same moment. One catch of both bells counts once.",
                    "Two matching kettlebells",
                    "Stand wide enough for both bells to pass between your thighs. Put them side by side in front of you, hinge with soft knees and hold one in each hand.",
                    listOf(
                        "Brace and swing both bells back high between your thighs.",
                        "Snap your hips forwards and keep your elbows close.",
                        "Slide your hands around the handles so both bells settle softly at your shoulders.",
                        "Stand still, then guide both down close to you and hinge again.",
                    ),
                    listOf(
                        "Zip up a jacket with both hands.",
                        "Wrists straight at the shoulders.",
                        "Both bells arrive together.",
                    ),
                    listOf(
                        "Swinging the bells out so that they land hard on your forearms.",
                        "Standing so narrow that the bells hit each other or your knees.",
                        "Dropping one bell or rounding your back on the way down.",
                    ),
                    Breathing.POWER,
                    "Learn the clean with one bell first. Stop if the handles knock together.",
                    setOf(MuscleRegion.GLUTE_MAX, MuscleRegion.HAMSTRINGS),
                    setOf(
                        MuscleRegion.QUADRICEPS,
                        MuscleRegion.UPPER_BACK,
                        MuscleRegion.TRAPEZIUS_UPPER,
                        MuscleRegion.FOREARM_FLEXORS,
                        MuscleRegion.RECTUS_ABDOMINIS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_double_kettlebell_clean",
                    "An athlete grips two kettlebells low between the feet, drives the hips and receives both bells at the shoulders.",
                    listOf("Grip both", "Drive hips", "Receive softly"),
                ),
                listOf("Kettlebell Clean", "Dumbbell Hang Clean"),
            ),
        )

    private val byId = entries.associateBy { it.id }

    fun ids(): Set<String> = byId.keys

    fun find(id: String?): Exercise025? = byId[id]

    /** Never chosen automatically, with the reason. Every one stays available to pick and log. */
    val retained: Map<String, String> =
        linkedMapOf(
            "banded-kettlebell-goblet-squat" to
                "Needs a loop band of a suitable strength, which the equipment list cannot describe.",
            "three-point-supported-dumbbell-row" to
                "Needs a solid box at chest height, which a listed box does not guarantee.",
            "barbell-split-squat" to
                "Needs a practised stance inside safety arms; easier split squats are offered first.",
            "plate-squat-thrust" to "Ballistic whole-body work that needs manual selection.",
            "landmine-clean-press" to "Technical whole-body lift.",
            "double-kettlebell-clean" to
                "Technical lift that needs a matched pair and a sound clean with one bell.",
        )
}
