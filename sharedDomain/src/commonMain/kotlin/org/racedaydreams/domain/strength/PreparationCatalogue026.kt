package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseConventions.Count
import org.racedaydreams.domain.strength.ExerciseConventions.Load
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadata.Suitability
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.StrengthExercise.Mode
import org.racedaydreams.domain.strength.StrengthExercise.Region

/** Targeted running drills and timed indoor rowing reviewed for Part 9. */
internal object PreparationCatalogue026 {
    val entries =
        listOf(
            Exercise025(
                "a-march",
                "A-march",
                listOf("A march", "A drill march", "Sprint march"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.ACTIVATION),
                Suitability.BEGINNER_FRIENDLY,
                listOf(emptySet()),
                Count.STANDARD,
                Load.NONE,
                "running drill",
                guide(
                    "a-march",
                    "A controlled march performed in place to rehearse knee drive and opposite-arm timing.",
                    "No equipment",
                    "Stand tall with your feet under your hips and your elbows comfortably bent.",
                    listOf(
                        "Raise one thigh toward hip height only as far as you can keep your pelvis level. Bring the opposite arm forward.",
                        "Keep the supporting foot grounded and lift the toes of the raised foot gently.",
                        "Place the raised foot beneath your hips and repeat on the other side without a hop.",
                    ),
                    listOf("March quietly in an even rhythm.", "Keep your ribs above your pelvis."),
                    listOf(
                        "Leaning back to lift the knee higher.",
                        "Skipping or reaching for the floor in front of you.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Start with a low knee lift. Perform the drill off the treadmill belt on a clear surface.",
                    setOf(MuscleRegion.HIP_FLEXORS, MuscleRegion.CALVES),
                    setOf(
                        MuscleRegion.GLUTE_MED,
                        MuscleRegion.TIBIALIS_ANTERIOR,
                        MuscleRegion.OBLIQUES,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_a_march",
                    "Standing start with both feet down, followed by a controlled knee lift and the opposite arm forward while the supporting foot stays on the floor.",
                    listOf("Stand tall", "Lift one knee with the support foot planted"),
                ),
                listOf("A-skip", "B-skip"),
            ),
            Exercise025(
                "a-skip",
                "A-skip",
                listOf("A skip", "Skipping A", "A drill skip"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DISTANCE,
                listOf(Role.ACTIVATION),
                Suitability.INTERMEDIATE,
                listOf(emptySet()),
                Count.STANDARD,
                Load.NONE,
                "running drill",
                guide(
                    "a-skip",
                    "A travelling knee-drive drill that adds a small rhythmic hop to the A-march.",
                    "No equipment",
                    "Choose a straight clear lane. Stand tall and start with the rhythm of an A-march.",
                    listOf(
                        "Raise one knee and bring the opposite arm forward.",
                        "Add a small hop from the supporting foot, keeping the raised knee comfortably bent.",
                        "Land lightly and bring the raised foot back down beneath the hips. Repeat on the other side, covering little ground per skip.",
                    ),
                    listOf(
                        "Think knee up, then foot down under the hip.",
                        "Keep the hop low and the elbows relaxed.",
                    ),
                    listOf(
                        "Jumping for height or long distance.",
                        "Kicking the raised foot forward or reaching down far ahead.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Use only once you can control the A-march. Use a firm, clear surface and keep the drill easy.",
                    setOf(MuscleRegion.HIP_FLEXORS, MuscleRegion.CALVES),
                    setOf(
                        MuscleRegion.GLUTE_MED,
                        MuscleRegion.TIBIALIS_ANTERIOR,
                        MuscleRegion.QUADRICEPS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_a_skip",
                    "Side views of knee drive, a low airborne hop and the foot returning beneath the body.",
                    listOf("Drive one knee", "Add a small hop", "Return the foot under the hips"),
                ),
                listOf("A-march", "B-skip"),
            ),
            Exercise025(
                "b-skip",
                "B-skip",
                listOf("B skip", "Skipping B", "B drill skip"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DISTANCE,
                listOf(Role.ACTIVATION),
                Suitability.TECHNICAL,
                listOf(emptySet()),
                Count.STANDARD,
                Load.NONE,
                "running drill",
                guide(
                    "b-skip",
                    "A travelling skip for experienced athletes that adds a short lower-leg extension and active return to the A-skip.",
                    "No equipment",
                    "Use a straight clear lane and begin with a familiar low skip rhythm.",
                    listOf(
                        "Raise one knee with the opposite arm forward, as for the A-skip.",
                        "Let the lower leg open briefly in front while you stay tall. Keep the knee soft and avoid snapping into a lock.",
                        "Sweep that foot down and back to meet the surface close beneath the hip. Repeat on the other side.",
                    ),
                    listOf(
                        "Knee lift first, then open and return.",
                        "Keep the sweep small enough to place the foot under you.",
                    ),
                    listOf(
                        "Leading with a straight-leg kick.",
                        "Reaching into a hard heel-first landing or leaning back.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Use only after a fluent A-skip. Practise the sequence slowly first and leave it out if timing or balance breaks down.",
                    setOf(MuscleRegion.HAMSTRINGS, MuscleRegion.HIP_FLEXORS),
                    setOf(
                        MuscleRegion.QUADRICEPS,
                        MuscleRegion.CALVES,
                        MuscleRegion.TIBIALIS_ANTERIOR,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_b_skip",
                    "Side views showing high bent knee, the lower leg opening ahead and the same foot returning under the hip.",
                    listOf(
                        "Lift the bent knee",
                        "Open the lower leg briefly",
                        "Sweep the foot back down",
                    ),
                ),
                listOf("A-march", "A-skip"),
            ),
            Exercise025(
                "butt-kicks",
                "Butt kicks",
                listOf("Heel flicks", "Butt kickers", "Butt kick drill"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.DYNAMIC_MOBILITY),
                Suitability.BEGINNER_FRIENDLY,
                listOf(emptySet()),
                Count.STANDARD,
                Load.NONE,
                "running drill",
                guide(
                    "butt-kicks",
                    "An easy alternating heel recovery drill performed in place.",
                    "No equipment",
                    "Stand tall with your feet under your hips and start with a very light step in place.",
                    listOf(
                        "Bend one knee so the heel cycles up toward the buttock while the other foot supports you.",
                        "Keep the recovery short and allow natural opposite-arm movement.",
                        "Place the recovering foot back under your body and repeat on the other leg.",
                    ),
                    listOf(
                        "Aim for quick, quiet contacts at a comfortable pace.",
                        "The heel does not need to touch.",
                    ),
                    listOf(
                        "Arching your back or throwing the thigh far behind you.",
                        "Pulling the foot by hand or forcing the heel higher.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Keep the first repetitions small and perform off the treadmill. Stop if the movement causes pain.",
                    setOf(MuscleRegion.HAMSTRINGS, MuscleRegion.QUADRICEPS),
                    setOf(MuscleRegion.HIP_FLEXORS, MuscleRegion.CALVES, MuscleRegion.GLUTE_MED),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_butt_kicks",
                    "Side views show an easy step in place and one heel rising behind the body with the other foot supporting.",
                    listOf("Start with a light step", "Recover the heel behind you"),
                ),
                listOf("High Knees"),
            ),
            Exercise025(
                "carioca",
                "Carioca",
                listOf("Grapevine", "Carioca drill", "Karaoke drill", "Lateral crossover"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DISTANCE,
                listOf(Role.ACTIVATION),
                Suitability.INTERMEDIATE,
                listOf(emptySet()),
                Count.EACH_DIRECTION,
                Load.NONE,
                "running drill",
                guide(
                    "carioca",
                    "A lateral coordination drill that alternates crossing in front and behind.",
                    "No equipment",
                    "Find a clear lateral lane. Face forward with soft knees, feet under you and arms loose for balance.",
                    listOf(
                        "Step sideways with the lead foot and cross the trailing foot in front.",
                        "Take another sideways step with the lead foot, then cross the trailing foot behind.",
                        "Continue the side–front–side–behind rhythm. Reverse at the end of the lane and practise with the other foot leading.",
                    ),
                    listOf(
                        "Keep your eyes up and let your hips turn comfortably.",
                        "Use small steps so you have space for each crossing.",
                    ),
                    listOf(
                        "Crossing only in front or only behind.",
                        "Turning it into a forward run, racing the footwork or forcing rotation on a planted foot.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Walk the pattern before speeding up. Choose a level surface with clear space on both sides.",
                    setOf(MuscleRegion.ADDUCTORS, MuscleRegion.GLUTE_MED),
                    setOf(MuscleRegion.OBLIQUES, MuscleRegion.CALVES, MuscleRegion.HIP_FLEXORS),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_carioca",
                    "Front views show a lateral lead step, a front cross and a behind cross. Take a separate side step between the two crossings.",
                    listOf(
                        "Step sideways",
                        "Cross in front",
                        "Step sideways again, then cross behind",
                    ),
                ),
                listOf("High Knees"),
            ),
            Exercise025(
                "ankling",
                "Ankling",
                listOf("Ankling drill", "Ankle dribbles", "Low dribbles"),
                "Mobility",
                Region.LOWER,
                Mode.BODYWEIGHT,
                MeasurementProfile.DISTANCE,
                listOf(Role.ACTIVATION),
                Suitability.BEGINNER_FRIENDLY,
                listOf(emptySet()),
                Count.STANDARD,
                Load.NONE,
                "running drill",
                guide(
                    "ankling",
                    "A low, short-stride travelling drill with light contacts and quick foot recovery near the ankles.",
                    "No equipment",
                    "Stand tall in a clear straight lane with softly bent knees. Start below jogging effort.",
                    listOf(
                        "Move forward with very short alternating steps and keep the recovering foot close to the opposite ankle.",
                        "Place each foot quietly under the hips, then lift it promptly and let the ankle move naturally.",
                        "Let the arms swing gently in opposition. Sustain the same low rhythm for a short bout and then walk.",
                    ),
                    listOf(
                        "Keep both the step length and foot lift small.",
                        "Stay elastic through the ankle without deliberately jamming it stiff.",
                    ),
                    listOf(
                        "Turning it into high knees, exaggerated heel kicks or bouncing for height.",
                        "Reaching out in front or tiptoeing with a rigid ankle.",
                    ),
                    "Keep breathing comfortably at the easy pace of the drill.",
                    "Start slowly on a clear, level surface and avoid using a moving treadmill belt.",
                    setOf(MuscleRegion.CALVES, MuscleRegion.TIBIALIS_ANTERIOR),
                    setOf(MuscleRegion.HIP_FLEXORS, MuscleRegion.GLUTE_MED),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_ankling",
                    "Side views show short, low ankle-height steps with contact under the body and no high knee drive.",
                    listOf(
                        "Keep the lifting foot low",
                        "Touch down lightly beneath the hips",
                        "Lift the trailing foot",
                    ),
                ),
                listOf("High Knees"),
            ),
            Exercise025(
                "rowing-machine",
                "Rowing machine",
                listOf("Indoor rowing", "Rowing ergometer", "Erg row", "Rower", "Ergometer rowing"),
                "Conditioning",
                Region.FULL,
                Mode.BODYWEIGHT,
                MeasurementProfile.DURATION,
                listOf(Role.CONDITIONING),
                Suitability.BEGINNER_FRIENDLY,
                listOf(setOf(Equipment.ROWER)),
                Count.STANDARD,
                Load.NONE,
                "aerobic preparation",
                guide(
                    "rowing-machine",
                    "Steady strokes on an indoor rowing ergometer for an easy aerobic raise or independently logged conditioning.",
                    "Indoor rowing ergometer with a sliding seat, foot straps and a handle",
                    "Set the footrests so the straps cross the widest part of your shoes. Choose a comfortable low starting resistance. Sit tall and take the handle with both hands, palms down and wrists straight.",
                    listOf(
                        "Catch: slide toward the flywheel, just until the shins approach vertical or as far as your comfortable range permits. Keep the arms long and hinge slightly forward from the hips.",
                        "Drive: push the footplates with the legs first, then open the hips and draw the handle toward the lower ribs. Keep the handle path level.",
                        "Finish: sit just behind upright with the legs long, shoulders relaxed and wrists straight.",
                        "Recovery: send the hands away, hinge forward from the hips, then bend the knees and let the seat glide forward once the handle has cleared the knees.",
                    ),
                    listOf(
                        "Legs, torso, arms on the drive. Arms, torso, legs to return.",
                        "As preparation, stay at an easy effort you could talk through.",
                    ),
                    listOf(
                        "Pulling with the arms before the leg drive.",
                        "Rounding the lower back, over-reaching at the catch or lifting the knees before the handle clears.",
                    ),
                    "Breathe steadily. Exhale through the drive and inhale during the relaxed recovery if that feels natural.",
                    "Check the machine is stable and the feet secure. Use a comfortable range and lower resistance while you learn the sequence.",
                    setOf(MuscleRegion.QUADRICEPS, MuscleRegion.GLUTE_MAX),
                    setOf(
                        MuscleRegion.HAMSTRINGS,
                        MuscleRegion.LATISSIMUS,
                        MuscleRegion.UPPER_BACK,
                        MuscleRegion.BICEPS,
                        MuscleRegion.FOREARM_FLEXORS,
                    ),
                ),
                TechniqueIllustrations.Artwork(
                    "guide_rowing_machine",
                    "Four side views in reading order show the catch, leg drive with arms still long, finish with the handle at the lower ribs and the recovery with arms away before the knees bend.",
                    listOf(
                        "Catch: arms long",
                        "Drive: push with the legs first",
                        "Finish: handle at lower ribs",
                        "Recovery: arms away before knees bend",
                    ),
                ),
                listOf("Air Bike"),
            ),
        )

    private val byId = entries.associateBy { it.id }

    fun find(id: String?): Exercise025? = byId[id]

    fun ids(): Set<String> = byId.keys
}
