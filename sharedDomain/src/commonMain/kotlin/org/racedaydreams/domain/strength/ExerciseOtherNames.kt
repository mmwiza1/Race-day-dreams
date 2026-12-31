package org.racedaydreams.domain.strength

/**
 * 0.41: names that gyms and trainers use for an exercise the catalogue already has. Each was read
 * against that exercise's guide: same movement, same equipment. Word order, plurals, spelling and
 * abbreviations need no entry here, because [ExerciseWords] reads them alike. A name that people
 * use for two different movements is left out.
 */
internal object ExerciseOtherNames {
    fun of(id: String?): List<String> = names[id].orEmpty()

    val names: Map<String, List<String>> =
        mapOf(
            "back-squat" to listOf("Barbell Squat", "Barbell Back Squat"),
            "front-squat" to listOf("Barbell Front Squat"),
            "high-bar-squat" to listOf("Olympic Squat", "High-Bar Back Squat"),
            "low-bar-squat" to listOf("Powerlifting Squat", "Low-Bar Back Squat"),
            "box-squat" to listOf("Squat to Box"),
            "goblet-squat" to listOf("Dumbbell Goblet Squat"),
            "hack-squat" to listOf("Hack Squat Machine"),
            "smith-machine-squat" to listOf("Smith Squat"),
            "leg-press" to listOf("Leg Press Machine"),
            "single-leg-press" to listOf("Single-Leg Leg Press"),
            "leg-extension" to listOf("Quad Extension", "Knee Extension", "Leg Extension Machine"),
            "deadlift" to listOf("Barbell Deadlift"),
            "sumo-deadlift" to listOf("Wide-Stance Deadlift"),
            "romanian-deadlift" to listOf("Barbell Romanian Deadlift"),
            "stiff-leg-deadlift" to listOf("Straight-Leg Deadlift"),
            "rack-pull" to listOf("Rack Deadlift"),
            "block-pull" to listOf("Deadlift from Blocks", "Block Deadlift"),
            "single-leg-rdl" to
                listOf("Single-Leg Deadlift", "Dumbbell Single-Leg Romanian Deadlift"),
            "good-morning" to listOf("Barbell Good Morning"),
            "cable-pull-through" to listOf("Rope Pull-Through"),
            "hip-thrust" to listOf("Barbell Hip Thrust", "Glute Thrust"),
            "glute-bridge" to listOf("Hip Bridge"),
            "lying-leg-curl" to listOf("Prone Leg Curl", "Lying Hamstring Curl"),
            "seated-leg-curl" to listOf("Seated Hamstring Curl"),
            "standing-leg-curl" to listOf("Standing Hamstring Curl"),
            "nordic-hamstring-curl" to listOf("Nordic Curl", "Russian Leg Curl"),
            "swiss-ball-leg-curl" to listOf("Swiss Ball Hamstring Curl"),
            "sliding-leg-curl" to listOf("Slider Hamstring Curl", "Sliding Hamstring Curl"),
            "standing-calf-raise" to listOf("Standing Heel Raise"),
            "seated-calf-raise" to listOf("Seated Heel Raise"),
            "leg-press-calf-raise" to listOf("Calf Press"),
            "single-leg-calf-raise" to listOf("Single-Leg Heel Raise"),
            "bodyweight-tibialis-raise" to listOf("Shin Raise"),
            "smith-machine-bench-press" to listOf("Smith Bench Press"),
            "incline-dumbbell-press" to listOf("Incline Dumbbell Bench Press"),
            "decline-dumbbell-press" to listOf("Decline Dumbbell Bench Press"),
            "machine-chest-press" to listOf("Chest Press Machine", "Seated Chest Press"),
            "dip" to listOf("Parallel Bar Dip", "Assisted Dip", "Band-Assisted Dip"),
            "weighted-dip" to listOf("Loaded Dip"),
            "cable-fly" to listOf("Cable Crossover", "Cable Chest Fly"),
            "pec-deck" to listOf("Machine Chest Fly", "Chest Fly Machine", "Pec Fly Machine"),
            "dumbbell-fly" to listOf("Dumbbell Chest Fly", "Chest Fly"),
            "barbell-row" to listOf("Bent-Over Row", "Bent-Over Barbell Row"),
            "dumbbell-row" to listOf("Single-Arm Dumbbell Row", "Single-Arm Row"),
            "chest-supported-row" to
                listOf("Incline Dumbbell Row", "Incline Bench Row", "Chest-Supported Dumbbell Row"),
            "machine-row" to listOf("Seated Row Machine"),
            "seated-cable-row" to listOf("Cable Row", "Seated Row"),
            "inverted-row" to listOf("Bodyweight Row", "Australian Pull-Up"),
            "pull-up" to listOf("Overhand Pull-Up", "Assisted Pull-Up", "Band-Assisted Pull-Up"),
            "chin-up" to listOf("Underhand Pull-Up", "Assisted Chin-Up", "Band-Assisted Chin-Up"),
            "neutral-grip-pull-up" to
                listOf(
                    "Hammer-Grip Pull-Up",
                    "Parallel-Grip Pull-Up",
                    "Assisted Neutral-Grip Pull-Up",
                ),
            "lat-pulldown" to listOf("Cable Pulldown", "Lat Pull"),
            "straight-arm-pulldown" to listOf("Straight-Arm Lat Pulldown"),
            "face-pull" to listOf("Cable Face Pull", "Rope Face Pull"),
            "overhead-press" to
                listOf(
                    "Barbell Shoulder Press",
                    "Barbell Overhead Press",
                    "Standing Shoulder Press",
                    "Strict Press",
                ),
            "seated-barbell-press" to
                listOf("Seated Overhead Press", "Seated Barbell Shoulder Press"),
            "dumbbell-shoulder-press" to listOf("Dumbbell Overhead Press"),
            "machine-shoulder-press" to listOf("Shoulder Press Machine"),
            "lateral-raise" to listOf("Dumbbell Lateral Raise", "Side Raise", "Side Lateral Raise"),
            "cable-lateral-raise" to listOf("Cable Side Raise"),
            "front-raise" to listOf("Dumbbell Front Raise"),
            "upright-row" to listOf("Dumbbell Upright Row"),
            "barbell-curl" to listOf("Barbell Biceps Curl"),
            "ez-bar-curl" to listOf("EZ Curl"),
            "preacher-curl" to listOf("Scott Curl"),
            "cable-curl" to listOf("Cable Biceps Curl"),
            "triceps-pressdown" to listOf("Cable Pushdown", "Cable Pressdown", "Triceps Pushdown"),
            "rope-pressdown" to listOf("Rope Pushdown", "Rope Triceps Pushdown"),
            "overhead-cable-extension" to listOf("Overhead Cable Triceps Extension"),
            "skull-crusher" to listOf("Lying Triceps Extension", "Nose Breaker"),
            "dumbbell-overhead-extension" to
                listOf("Overhead Triceps Extension", "Dumbbell Overhead Triceps Extension"),
            "bench-dip" to listOf("Triceps Bench Dip"),
            "kettlebell-swing" to
                listOf(
                    "Russian Kettlebell Swing",
                    "Russian Swing",
                    // 0.43: a choice of equipment on this exercise, not another one.
                    "Double Kettlebell Swing",
                    "Two Kettlebell Swing",
                ),
            "american-kettlebell-swing" to listOf("Overhead Kettlebell Swing"),
            "wall-ball" to listOf("Wall Ball Shot"),
            "devil-press" to listOf("Devil's Press"),
            "farmers-carry" to listOf("Farmer's Walk"),
            "suitcase-carry" to listOf("Suitcase Walk"),
            "front-rack-carry" to listOf("Rack Carry", "Front Rack Walk"),
            "sled-push" to listOf("Prowler Push"),
            "ab-wheel" to listOf("Ab Rollout", "Ab Wheel Rollout", "Ab Roller"),
            "cable-crunch" to listOf("Kneeling Cable Crunch"),
            "pallof-press" to listOf("Cable Pallof Press", "Anti-Rotation Press"),
            "dead-hang" to listOf("Bar Hang"),
            "rowing-machine" to listOf("Row Erg"),
            "jump-rope-single-under" to listOf("Jump Rope", "Skip Rope"),
            "stair-climber" to listOf("Stairmaster"),
            "cable-glute-kickback" to listOf("Cable Kickback"),
            "battle-rope-alternating-waves" to listOf("Battle Ropes"),
            "suitcase-march" to listOf("Kettlebell March", "Dumbbell March"),
            "overhead-march" to listOf("Kettlebell Overhead March"),
            "plank-dumbbell-pull-through" to listOf("Dumbbell Plank Pull-Through"),
        )
}
