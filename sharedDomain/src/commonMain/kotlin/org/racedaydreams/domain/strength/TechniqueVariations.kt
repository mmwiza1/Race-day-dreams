package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * Other ways to set up an exercise that already exists (0.31.1). Guidance only: a picture and short
 * instructions on the technique screen. A set is recorded exactly as before, so history and
 * personal bests are never split. Use [ExerciseConfigurations] only when a set must say which
 * equipment was used.
 */
object TechniqueVariations {
    class Variation(
        val label: String,
        val instructions: String,
        val artwork: TechniqueIllustrations.Artwork,
    )

    private val declared: Map<String, List<Variation>> =
        mapOf(
            "foot-elevated-single-leg-glute-bridge" to
                listOf(
                    Variation(
                        "With a dumbbell",
                        "Rest one dumbbell across the crease of your hips and hold it with both hands. Enter the weight of the dumbbell.",
                        TechniqueIllustrations.Artwork(
                            "guide_foot_elevated_single_leg_glute_bridge_with_a_dumbbell",
                            "An athlete bridges with one foot on a low step and a dumbbell held across her hips.",
                            listOf("Hold the dumbbell on your hips", "Lift with a level pelvis"),
                        ),
                    )
                ),
            "weighted-push-up" to
                listOf(
                    Variation(
                        "With a weight plate",
                        "Ask a partner to place the plate flat across your upper back and steady it. They also take it off. Enter the weight of the plate.",
                        TechniqueIllustrations.Artwork(
                            "guide_weighted_push_up_with_a_weight_plate",
                            "A partner steadies a weight plate on an athlete's upper back during a push-up.",
                            listOf("Start with the plate steady", "Lower with a straight body"),
                        ),
                    )
                ),
            "floor-crunch" to
                listOf(
                    Variation(
                        "Holding a plate",
                        "Hold a small plate against your chest with both hands. The app records this exercise as repetitions only.",
                        TechniqueIllustrations.Artwork(
                            "guide_floor_crunch_holding_a_plate",
                            "An athlete lying on a mat crunches with a plate held against her chest.",
                            listOf("Plate on your chest", "Curl up a short way"),
                        ),
                    )
                ),
            "farmers-carry" to
                listOf(
                    Variation(
                        "With kettlebells",
                        "Hold one kettlebell at each side with the handle across the middle of your hand. Enter the weight of one kettlebell.",
                        TechniqueIllustrations.Artwork(
                            "guide_farmers_carry_with_kettlebells",
                            "An athlete walks tall with a kettlebell hanging in each hand.",
                            listOf("Stand tall", "Walk with level shoulders"),
                        ),
                    ),
                    Variation(
                        "With a trap bar",
                        "Stand inside the bar and lift it evenly. This exercise records the weight in one hand, so enter half of the loaded bar.",
                        TechniqueIllustrations.Artwork(
                            "guide_farmers_carry_with_a_trap_bar",
                            "An athlete walks inside a loaded trap bar with her arms long.",
                            listOf("Walk without letting the bar tip"),
                        ),
                    ),
                ),
            "sled-rope-pull" to
                listOf(
                    Variation(
                        "One arm at a time",
                        "Pull with the same arm throughout, pinning the rope at your hip while you reach again. Match the distance on the other side.",
                        TechniqueIllustrations.Artwork(
                            "guide_sled_rope_pull_one_arm_at_a_time",
                            "An athlete pulls a sled rope with one arm while the other rests on her hip.",
                            listOf("Pull with one arm"),
                        ),
                    )
                ),
            "sled-push" to
                listOf(
                    Variation(
                        "Low handles",
                        "Hold the low handles with your hips up and back long. This is harder on the legs, so use less weight.",
                        TechniqueIllustrations.Artwork(
                            "guide_sled_push_low_handles",
                            "An athlete leans low and pushes a sled with her hands on its low handles.",
                            listOf("Stay low and drive"),
                        ),
                    )
                ),
            "sled-pull" to
                listOf(
                    Variation(
                        "Walking backwards with a rope",
                        "Hold a rope or strap with long arms, sit back a little and walk backwards with short steps. Check the space behind you.",
                        TechniqueIllustrations.Artwork(
                            "guide_sled_pull_walking_backwards_with_a_rope",
                            "An athlete leans back and walks backwards, pulling a sled with a rope.",
                            listOf("Arms long, short steps back"),
                        ),
                    )
                ),
            "suitcase-carry" to
                listOf(
                    Variation(
                        "With a kettlebell",
                        "Let the kettlebell hang at your side without touching your leg. Enter its weight.",
                        TechniqueIllustrations.Artwork(
                            "guide_suitcase_carry_with_a_kettlebell",
                            "An athlete walks upright with one kettlebell hanging at her side.",
                            listOf("Stay level as you walk"),
                        ),
                    )
                ),
            "overhead-dumbbell-carry" to
                listOf(
                    Variation(
                        "With kettlebells",
                        "Hold a kettlebell over each shoulder with the bell resting behind your forearm. Enter the weight of one kettlebell.",
                        TechniqueIllustrations.Artwork(
                            "guide_overhead_dumbbell_carry_with_kettlebells",
                            "An athlete walks with a kettlebell held overhead in each hand.",
                            listOf("Arms straight, ribs down"),
                        ),
                    )
                ),
            "sandbag-front-squat" to
                listOf(
                    Variation(
                        "Bear hug",
                        "Wrap both arms around an upright bag and hold it tight to your chest as you squat. Enter the weight of the bag.",
                        TechniqueIllustrations.Artwork(
                            "guide_sandbag_front_squat_bear_hug",
                            "An athlete squats while hugging an upright sandbag to her chest.",
                            listOf("Hug the bag", "Squat with your chest tall"),
                        ),
                    )
                ),
            "plank-dumbbell-pull-through" to
                listOf(
                    Variation(
                        "With a sandbag",
                        "Drag the bag across by its handle and let it slide along the floor. Enter the weight of the bag.",
                        TechniqueIllustrations.Artwork(
                            "guide_plank_dumbbell_pull_through_with_a_sandbag",
                            "An athlete in a high plank drags a sandbag across under her body.",
                            listOf("Bag outside one hand", "Drag it across"),
                        ),
                    )
                ),
            "jumping-lunge" to
                listOf(
                    Variation(
                        "Same leg in front",
                        "Jump straight up from a split squat and land in the same position. Finish the count, then change legs.",
                        TechniqueIllustrations.Artwork(
                            "guide_jumping_lunge_same_leg_in_front",
                            "An athlete jumps from a split squat without swapping her feet.",
                            listOf("Dip in a split stance", "Jump and land the same way"),
                        ),
                    )
                ),
            "hurdle-hop" to
                listOf(
                    Variation(
                        "Sideways",
                        "Stand beside a low hurdle and hop over it sideways with both feet. Do the same count in each direction.",
                        TechniqueIllustrations.Artwork(
                            "guide_hurdle_hop_sideways",
                            "An athlete hops sideways over a low hurdle with both feet together.",
                            listOf("Stand beside the hurdle", "Hop across", "Land softly"),
                        ),
                    )
                ),
            "burpee" to
                listOf(
                    Variation(
                        "Without the jump",
                        "Stand up tall instead of jumping. It has less impact and is a good place to start.",
                        TechniqueIllustrations.Artwork(
                            "guide_burpee_without_the_jump",
                            "An athlete finishes a burpee by standing tall instead of jumping.",
                            listOf("Chest to the floor", "Bring the feet in", "Stand tall"),
                        ),
                    ),
                    Variation(
                        "Stepping back",
                        "Step one foot back at a time, then step in again. Your feet never need to jump.",
                        TechniqueIllustrations.Artwork(
                            "guide_burpee_stepping_back",
                            "An athlete steps back into a burpee, lowers to the floor and stands up.",
                            listOf("Step one foot back", "Lower to the floor", "Step in and stand"),
                        ),
                    ),
                    Variation(
                        "Hands on a box",
                        "Put your hands on a stable box or bench instead of the floor. A higher surface makes it easier.",
                        TechniqueIllustrations.Artwork(
                            "guide_burpee_hands_on_a_box",
                            "An athlete steps back into a plank with her hands on a raised box.",
                            listOf("Hands on the box", "Step back to a plank"),
                        ),
                    ),
                ),
            "line-burpee" to
                listOf(
                    Variation(
                        "Sideways over the line",
                        "Lie down beside the line, then jump over it sideways with both feet.",
                        TechniqueIllustrations.Artwork(
                            "guide_line_burpee_sideways_over_the_line",
                            "An athlete does a burpee beside a line and jumps over it sideways.",
                            listOf(
                                "Chest down beside the line",
                                "Bring the feet in",
                                "Jump sideways",
                            ),
                        ),
                    )
                ),
            "box-burpee" to
                listOf(
                    Variation(
                        "Stepping over",
                        "Step up and over the box instead of jumping. Put your whole foot on top.",
                        TechniqueIllustrations.Artwork(
                            "guide_box_burpee_stepping_over",
                            "An athlete does a burpee, then steps up and over a low, stable box.",
                            listOf("Chest to the floor", "Step onto the box", "Step down"),
                        ),
                    )
                ),
            "box-jump" to
                listOf(
                    Variation(
                        "Rebound jumps",
                        "Jump down softly and go straight into the next jump. Only for people with well-practised landings; otherwise step down each time.",
                        TechniqueIllustrations.Artwork(
                            "guide_box_jump_rebound_jumps",
                            "An athlete drops from a box, lands and jumps straight back up.",
                            listOf("Stand on the box", "Land softly", "Jump again"),
                        ),
                    )
                ),
            "goblet-squat" to
                listOf(
                    Variation(
                        "With a wall ball",
                        "Hold the ball at your chest with your elbows down and squat as usual. Enter the weight of the ball.",
                        TechniqueIllustrations.Artwork(
                            "guide_goblet_squat_with_a_wall_ball",
                            "An athlete squats deeply with a large ball held at her chest.",
                            listOf("Hold the ball at your chest", "Squat between your hips"),
                        ),
                    )
                ),
            "wall-ball" to
                listOf(
                    Variation(
                        "Hitting a target",
                        "Pick a point on the wall and throw to the same height every time. Catch the ball as you sink into the next squat.",
                        TechniqueIllustrations.Artwork(
                            "guide_wall_ball_hitting_a_target",
                            "An athlete squats with a ball, throws it at a wall target and catches it.",
                            listOf("Squat with the ball", "Throw at the target", "Catch and sink"),
                        ),
                    )
                ),
            "ski-erg" to
                listOf(
                    Variation(
                        "Sitting down",
                        "Sit tall on a stable bench in front of the machine and pull with your arms and trunk. Useful when you want to rest your legs.",
                        TechniqueIllustrations.Artwork(
                            "guide_ski_erg_sitting_down",
                            "An athlete sits on a bench and pulls both SkiErg handles down.",
                            listOf("Sit tall and pull both handles"),
                        ),
                    ),
                    Variation(
                        "One arm",
                        "Pull one handle at a time without twisting. Change arms halfway through.",
                        TechniqueIllustrations.Artwork(
                            "guide_ski_erg_one_arm",
                            "An athlete stands and pulls one ski machine handle down with one arm.",
                            listOf("Pull one handle, stay square"),
                        ),
                    ),
                ),
            "air-bike" to
                listOf(
                    Variation(
                        "Arms only",
                        "Rest your feet on the pegs and push and pull the handles.",
                        TechniqueIllustrations.Artwork(
                            "guide_air_bike_arms_only",
                            "An athlete pushes and pulls the fan bike handles with her feet on the pegs.",
                            listOf("Feet still, arms drive"),
                        ),
                    ),
                    Variation(
                        "Legs only",
                        "Hold the fixed grips and pedal, keeping your hands clear of the moving handles.",
                        TechniqueIllustrations.Artwork(
                            "guide_air_bike_legs_only",
                            "An athlete pedals a fan bike while holding its fixed, still grips.",
                            listOf("Hands still, legs drive"),
                        ),
                    ),
                ),
            "jump-rope-single-under" to
                listOf(
                    Variation(
                        "With a weighted rope",
                        "A heavier rope turns more slowly and works your shoulders and grip more. Keep the jumps small.",
                        TechniqueIllustrations.Artwork(
                            "guide_jump_rope_single_under_with_a_weighted_rope",
                            "An athlete jumps low with both feet over a thick, weighted skipping rope.",
                            listOf("Small jump, steady turn"),
                        ),
                    )
                ),
            "squat-jump" to
                listOf(
                    Variation(
                        "Holding suspension straps",
                        "Hold the straps lightly for balance and use them to soften your landing.",
                        TechniqueIllustrations.Artwork(
                            "guide_squat_jump_holding_suspension_straps",
                            "An athlete squats, then jumps while lightly holding suspension straps.",
                            listOf("Squat with the straps tight", "Jump and land softly"),
                        ),
                    )
                ),
            "mountain-climber" to
                listOf(
                    Variation(
                        "Feet in suspension straps",
                        "Put your feet in the straps with your hands under your shoulders. Your trunk has to work harder to stay still.",
                        TechniqueIllustrations.Artwork(
                            "guide_mountain_climber_feet_in_suspension_straps",
                            "An athlete draws one knee in with both feet in suspension straps.",
                            listOf("Feet in the straps, one knee in"),
                        ),
                    )
                ),
            "hang-clean" to
                listOf(
                    Variation(
                        "Catching high (power)",
                        "Catch the bar on your shoulders in a shallow squat, elbows forward, then stand up.",
                        TechniqueIllustrations.Artwork(
                            "guide_hang_clean_catching_high_power",
                            "Three phases show a barbell at the hang, a tall extension and a shallow catch on the shoulders.",
                            listOf("Start at the hang", "Drive tall", "Catch in a shallow squat"),
                        ),
                    )
                ),
        )

    @JvmStatic fun of(exerciseId: String?): List<Variation> = declared[exerciseId].orEmpty()

    @JvmStatic fun exerciseIds(): Set<String> = declared.keys
}
