package org.racedaydreams.domain.strength

/**
 * The 134 exercises added in 0.31.1 after independent review. Append only: identities, measurement
 * and counting conventions are permanent once released.
 */
internal object CatalogueAdditions0311 {
    val entries: List<Exercise025> = CatalogueCore0311.entries + CatalogueFunctional0311.entries

    private val byId = entries.associateBy { it.id }

    fun ids(): Set<String> = byId.keys

    fun find(id: String?): Exercise025? = byId[id]

    /**
     * Whole-body conditioning and warm-up drills. They can be logged and keep their own history,
     * but they are not strength work, so they never add to strength volume, muscle or balance
     * figures.
     */
    val conditioningOnly: Set<String> =
        setOf(
            "stationary-bike",
            "stair-climber",
            "curved-treadmill",
            "vertical-climber",
            "arm-ergometer",
            "shuttle-run",
            "lateral-shuttle",
            "forward-backward-shuttle",
            "band-sprint",
            "band-shuffle",
            "battle-rope-alternating-waves",
            "battle-rope-double-waves",
            "battle-rope-slam",
            "battle-rope-lateral-waves",
            "battle-rope-jacks",
            "battle-rope-circles",
            "standing-cross-knee-drive",
            "jumping-jack",
            "step-jack",
            "jump-rope-single-under",
            "jump-rope-double-under",
            "alternating-rope-skip",
            "seated-shadow-boxing",
        )

    /** Other searched-for names of exercises that existed before 0.31.1. */
    val extraAliases: Map<String, List<String>> =
        mapOf(
            "sled-pull" to listOf("Backward Sled Drag"),
            "sled-push" to listOf("High-Handle Sled Push", "Low-Handle Sled Push"),
            "farmers-carry" to listOf("Kettlebell Farmer’s Carry", "Trap-Bar Farmer’s Carry"),
            "suitcase-carry" to listOf("Kettlebell Suitcase Carry"),
            "overhead-dumbbell-carry" to listOf("Double Kettlebell Overhead Carry"),
            "sandbag-carry" to listOf("Sandbag Bear-Hug Carry"),
            "single-arm-overhead-carry" to listOf("Waiter’s Carry"),
            "jumping-lunge" to listOf("Split Squat Jumps"),
            "kettlebell-snatch" to listOf("Alternating Kettlebell Snatch"),
            "dumbbell-snatch" to listOf("Alternating Dumbbell Snatch"),
            "box-jump" to listOf("Rebound Box Jump"),
            "hang-clean" to listOf("Barbell Hang Power Clean"),
            "squat-jump" to listOf("Suspension Trainer Squat Jump"),
            "goblet-squat" to listOf("Wall-Ball Squat"),
            "weighted-push-up" to listOf("Plate Push-Up"),
            "floor-crunch" to listOf("Plate Crunch"),
            "air-bike" to listOf("Fan Bike Arms-Only", "Fan Bike Legs-Only"),
            "ski-erg" to listOf("Seated SkiErg", "Single-Arm SkiErg"),
            // 0.40, C1-14: the same movement by its everyday name. A squat, then a press from the
            // shoulders; the plate and landmine versions keep their own entries.
            "thruster" to listOf("Dumbbell Squat and Press", "Dumbbell Squat to Press"),
        )
}
