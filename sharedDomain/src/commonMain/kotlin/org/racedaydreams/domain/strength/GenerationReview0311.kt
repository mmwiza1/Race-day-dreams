package org.racedaydreams.domain.strength

/** The 0.31.1 part of [GenerationReview]: every addition has a recorded decision and reason. */
internal object GenerationReview0311 {
    val approved: Map<String, String> =
        linkedMapOf(
            "kettlebell-sumo-deadlift" to
                "Beginner-friendly loaded hinge that needs only one kettlebell.",
            "single-arm-kettlebell-gorilla-row" to
                "Horizontal pull that needs one kettlebell and no bench.",
            "single-arm-dumbbell-bench-press" to "Unilateral horizontal push with trunk demand.",
            "standing-dumbbell-arnold-press" to "Standing vertical push with a pair of dumbbells.",
            "bench-bird-dog-row" to "Supported row with a trunk stability demand.",
            "banded-pause-squat" to "Low-load squat for bands and bodyweight.",
            "dynamic-plank-leg-raise" to "Controlled plank progression.",
            "half-kneeling-pallof-press" to "Anti-rotation trunk accessory.",
            "dumbbell-side-bend" to "Simple loaded side-trunk accessory.",
            "stability-ball-rollout" to "Gentle trunk extension accessory.",
            "toe-touch-crunch" to "Equipment-free trunk accessory.",
            "seated-knee-tuck" to "Equipment-free trunk accessory.",
            "long-lever-plank" to "Plank progression without equipment.",
            "plank-walkout" to "Equipment-free trunk accessory.",
            "prone-trunk-extension" to "Beginner-friendly back-extension accessory.",
            "alternating-superman" to "Beginner-friendly back-extension accessory.",
            "prone-swimmer" to "Equipment-free upper-back accessory.",
            "pike-push-up" to "Vertical push that needs no equipment.",
            "sandbag-front-squat" to "Loaded squat for people who have a sandbag.",
            "sandbag-deadlift" to "Loaded hinge for people who have a sandbag.",
            "sandbag-row" to "Horizontal pull for people who have a sandbag.",
        )

    /**
     * A slot with nothing suited to a beginner may use a more complex variation. These are never
     * that variation: a missing movement is better than one that is too hard to control.
     */
    val neverABeginnerFallback: Set<String> =
        setOf(
            "pike-push-up",
            // 0.36 (COACH-06): many beginners cannot yet repeat a full pull-up with control. A
            // pull-up goal still plans one, and the athlete can always add it.
            "pull-up",
            "chin-up",
            "neutral-grip-pull-up",
        )

    val retained: Map<String, String> =
        LinkedHashMap<String, String>().apply {
            listOf(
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
                    "burpee",
                    "line-burpee",
                    "box-burpee",
                    "burpee-broad-jump",
                    "squat-thrust",
                    "mountain-climber",
                    "cross-body-mountain-climber",
                    "lateral-box-step-over",
                    "suspension-sprinter-start",
                )
                .forEach {
                    put(
                        it,
                        "Conditioning and warm-up drills are chosen deliberately, not used to fill a strength slot.",
                    )
                }
            listOf(
                    "standing-broad-jump",
                    "lateral-bound",
                    "tuck-jump",
                    "forward-hop",
                    "lateral-hop",
                    "single-leg-broad-jump",
                    "depth-jump",
                    "hurdle-hop",
                    "pogo-jump",
                )
                .forEach {
                    put(
                        it,
                        "Jumping and landing adds impact on top of running, so it needs a deliberate choice.",
                    )
                }
            listOf(
                    "rotational-wall-throw",
                    "medicine-ball-overhead-throw",
                    "medicine-ball-chest-pass",
                    "medicine-ball-scoop-toss",
                    "rotational-ball-slam",
                    "sandbag-to-shoulder",
                    "sandbag-clean-press",
                    "sandbag-over-shoulder",
                    "rotational-sandbag-clean",
                    "kettlebell-clean-press",
                    "kettlebell-high-pull",
                    "kettlebell-clean-jerk",
                    "dumbbell-hang-clean",
                    "dumbbell-clean-press",
                    "dumbbell-push-jerk",
                    "dumbbell-man-maker",
                    "rotational-kettlebell-swing",
                    "landmine-rotational-press",
                    "tactical-lunge",
                )
                .forEach {
                    put(
                        it,
                        "Needs taught technique or a clear throwing space, which the generator cannot check.",
                    )
                }
            listOf("rope-climb", "seated-start-fixed-rope-climb").forEach {
                put(
                    it,
                    "Climbing a rope needs a rated anchor, a mat, supervision and the strength to come down.",
                )
            }
            listOf(
                    "sled-rope-pull",
                    "harness-sled-drag",
                    "lateral-sled-drag",
                    "sled-sprint",
                    "seated-sled-rope-pull",
                    "single-arm-front-rack-carry",
                    "sandbag-shoulder-carry",
                    "sandbag-front-rack-carry",
                    "zercher-carry",
                    "plate-pinch-carry",
                    "yoke-carry",
                    "sandbag-walking-lunge",
                    "lateral-bear-crawl",
                    "farmers-hold",
                    "suitcase-march",
                )
                .forEach {
                    put(
                        it,
                        "Sled, carry and lane work needs space and equipment the generator does not ask about.",
                    )
                }
            listOf(
                    "medicine-ball-thruster",
                    "single-arm-dumbbell-thruster",
                    "landmine-thruster",
                    "band-thruster",
                    "sandbag-shoulder-squat",
                )
                .forEach {
                    put(
                        it,
                        "Combined squat and press or offset loading is a deliberate choice, as with other thrusters.",
                    )
                }
            listOf("doorframe-row", "bodyweight-triceps-extension").forEach {
                put(it, "Needs a fixed support that must be checked in person.")
            }
            listOf("isometric-towel-curl").forEach {
                put(it, "Effort cannot be measured, so the coach could not progress it.")
            }
            listOf(
                    "side-v-up",
                    "plate-weighted-dead-bug",
                    "hollow-body-rock",
                    "standing-ab-wheel-rollout",
                    "body-saw-plank",
                    "stability-ball-stir-the-pot",
                    "plank-dumbbell-pull-through",
                    "bear-plank-shoulder-tap",
                    "pallof-press-overhead-reach",
                    "stability-ball-plank-knee-tuck",
                    "medicine-ball-squeeze-bear-plank",
                    "side-plank-reach-through",
                    "side-plank-leg-raise",
                    "star-side-plank",
                    "kneeling-cable-woodchop",
                    "low-to-high-cable-lift",
                    "supine-windshield-wiper-strength",
                    "supine-single-leg-raise",
                    "flutter-kick",
                    "scissor-kick",
                    "hanging-rotational-knee-raise",
                    "l-sit",
                    "tuck-l-sit",
                    "alternating-cross-body-medicine-ball-hollow-press",
                    "sorensen-hold",
                    "banded-bird-dog",
                    "v-up",
                    "suspension-fallout",
                )
                .forEach {
                    put(
                        it,
                        "Demanding or specialised trunk exercise that suits a personal choice better than a default.",
                    )
                }
        }
}
