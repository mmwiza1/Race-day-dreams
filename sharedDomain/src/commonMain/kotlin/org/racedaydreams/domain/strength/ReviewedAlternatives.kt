package org.racedaydreams.domain.strength

/**
 * 0.36 (COACH-06): alternatives chosen one at a time for exercises the general rules cannot match.
 *
 * The general rules only offer an exercise with the same role, muscles and kind of measurement.
 * That is right for a squat or a row, but leaves drills, crawls, climbs and some stretches with
 * nothing. Each pair here is a **partial** alternative: [Partial.keeps] says what carries over and
 * [Partial.differs] what does not. None of them inherits a weight, a target or a personal best.
 */
object ReviewedAlternatives {
    data class Partial(val id: String, val keeps: String, val differs: String)

    private const val STAYS = "It stays in one place and is counted in repetitions."
    private const val HELD = "It is a held stretch instead of a moving one."
    private const val MOVING = "It moves in and out of the stretch instead of holding it."
    private const val NO_CLIMB =
        "It does not train climbing the rope, gripping with the feet or coming down safely."

    private val pullUp =
        Partial("pull-up", "Pulls your body up with the same back and arm muscles.", NO_CLIMB)
    private val chinUp =
        Partial("chin-up", "Pulls your body up with your back and biceps.", NO_CLIMB)
    private val pulldown =
        Partial(
            "lat-pulldown",
            "Trains the same back and arm muscles.",
            "The machine sets the load instead of your body weight. $NO_CLIMB",
        )
    private val shoulderTap =
        Partial(
            "plank-shoulder-tap",
            "Holds the trunk still while weight moves from hand to hand.",
            STAYS,
        )
    private val bearTap =
        Partial(
            "bear-plank-shoulder-tap",
            "Uses the same knees-off-the-floor position and shoulder support.",
            STAYS,
        )

    private val partials: Map<String, List<Partial>> =
        mapOf(
            "bear-crawl" to
                listOf(
                    Partial(
                        "lateral-bear-crawl",
                        "The same position, supported on hands and feet.",
                        "It travels sideways.",
                    ),
                    bearTap,
                    shoulderTap,
                    Partial(
                        "mountain-climber",
                        "Trunk and shoulders work while the legs move.",
                        STAYS,
                    ),
                ),
            "lateral-bear-crawl" to
                listOf(
                    Partial(
                        "bear-crawl",
                        "The same position, supported on hands and feet.",
                        "It travels forwards, so the hips and shoulders work less sideways.",
                    ),
                    bearTap,
                    shoulderTap,
                ),
            "short-foot-exercise" to
                listOf(
                    Partial(
                        "toe-yoga",
                        "Trains control of the small muscles in the foot.",
                        "It moves the toes instead of holding the arch.",
                    )
                ),
            "plantar-fascia-stretch" to
                listOf(
                    Partial(
                        "bent-knee-calf-stretch",
                        "Stretches the lower calf, which pulls on the same heel.",
                        "The sole of the foot is stretched much less.",
                    ),
                    Partial(
                        "straight-knee-calf-stretch",
                        "Stretches the upper calf, which pulls on the same heel.",
                        "The sole of the foot is stretched much less.",
                    ),
                ),
            "doorway-chest-stretch" to
                listOf(
                    Partial(
                        "shoulder-pass-through",
                        "Opens the front of the shoulders and chest.",
                        "$MOVING The shoulders move more than the chest.",
                    )
                ),
            "wrist-circles" to
                listOf(
                    Partial("wrist-flexor-stretch", "Works on wrist movement.", HELD),
                    Partial("wrist-extensor-stretch", "Works on wrist movement.", HELD),
                ),
            "upper-trapezius-stretch" to
                listOf(
                    Partial("neck-side-bend", "Tilts the head the same way.", MOVING),
                    Partial(
                        "levator-scapulae-stretch",
                        "A held stretch for the side and back of the neck.",
                        "The head is turned, so a different muscle is stretched most.",
                    ),
                ),
            "levator-scapulae-stretch" to
                listOf(
                    Partial(
                        "upper-trapezius-stretch",
                        "A held stretch for the side of the neck.",
                        "The head is not turned, so a different muscle is stretched most.",
                    ),
                    Partial("neck-rotation", "Turns the head the same way.", MOVING),
                ),
            "a-march" to
                listOf(
                    Partial(
                        "walking-knee-hug",
                        "Lifts one knee at a time while you stand tall.",
                        "It is a slow stretch and does not practise quick foot contact.",
                    )
                ),
            "a-skip" to
                listOf(
                    Partial(
                        "a-march",
                        "The same knee lift and posture.",
                        "It is walked, without the skip or landing.",
                    ),
                    Partial(
                        "walking-knee-hug",
                        "Lifts one knee at a time while you stand tall.",
                        "It is a slow stretch and does not practise quick foot contact.",
                    ),
                ),
            "b-skip" to
                listOf(
                    Partial(
                        "a-skip",
                        "The same skip and knee lift.",
                        "It leaves out reaching the lower leg forward.",
                    ),
                    Partial(
                        "forward-leg-swing",
                        "Moves the hip and hamstrings through a similar range.",
                        "You stand on one spot, without the skip or landing.",
                    ),
                ),
            "butt-kicks" to
                listOf(
                    Partial(
                        "walking-quad-stretch",
                        "Brings the heel to the hip and moves the front of the thigh.",
                        "It is a slow stretch, without the quick running rhythm.",
                    ),
                    Partial(
                        "a-march",
                        "A running drill that practises posture and rhythm.",
                        "It lifts the knee in front instead of the heel behind.",
                    ),
                ),
            "carioca" to
                listOf(
                    Partial(
                        "lateral-leg-swing",
                        "Moves the hips from side to side.",
                        "You stand on one spot, without the footwork.",
                    )
                ),
            "ankling" to
                listOf(
                    Partial(
                        "a-march",
                        "A running drill with tall posture and controlled foot contact.",
                        "The knees lift higher and the ankles do less.",
                    ),
                    Partial(
                        "ankle-circles",
                        "Moves the ankle and lower leg.",
                        "There is no foot contact or running rhythm.",
                    ),
                ),
            "isometric-towel-curl" to
                listOf(
                    Partial(
                        "banded-curl",
                        "Trains the same front-of-arm muscle.",
                        "The elbow moves instead of holding one position.",
                    ),
                    Partial(
                        "dumbbell-curl",
                        "Trains the same front-of-arm muscle.",
                        "The elbow moves and you choose a weight.",
                    ),
                ),
            "seated-sled-rope-pull" to
                listOf(
                    Partial(
                        "seated-cable-row",
                        "A seated pull for the same back muscles.",
                        "Each pull is the same length and there is no hand-over-hand grip work.",
                    ),
                    Partial(
                        "timed-seated-rope-pull",
                        "The same seated, hand-over-hand pull.",
                        "The machine gives the resistance and it is measured in time.",
                    ),
                    Partial(
                        "banded-row",
                        "Trains the same back muscles.",
                        "It is lighter, without hand-over-hand grip work.",
                    ),
                ),
            "standing-broad-jump" to
                listOf(
                    Partial(
                        "squat-jump",
                        "A two-leg jump with the same muscles.",
                        "It goes up instead of forward and is counted in repetitions.",
                    ),
                    Partial(
                        "box-jump",
                        "A two-leg jump with the same muscles.",
                        "It goes up onto a box and is counted in repetitions.",
                    ),
                ),
            "medicine-ball-chest-pass" to
                listOf(
                    Partial(
                        "push-up",
                        "Trains the same chest and back-of-arm muscles.",
                        "It builds strength, not throwing speed.",
                    )
                ),
            "rope-climb" to listOf(pullUp, chinUp, pulldown),
            "seated-start-fixed-rope-climb" to listOf(pullUp, chinUp, pulldown),
            "suitcase-march" to
                listOf(
                    Partial(
                        "suitcase-carry",
                        "Holds one weight at your side while the trunk stays upright.",
                        "You walk a distance instead of marching on the spot.",
                    ),
                    Partial(
                        "farmers-carry",
                        "Trains grip and an upright trunk.",
                        "A weight in each hand gives less side-to-side trunk work.",
                    ),
                ),
        )

    /** Why an exercise has no alternative at all, in words for the athlete. */
    private val none: Map<String, String> =
        mapOf(
            "cable-internal-rotation" to
                "No other exercise here turns the arm inwards against resistance. Turning it outwards trains the opposite muscles, so it would not replace this."
        )

    fun partial(id: String): List<Partial> = partials[id].orEmpty()

    fun whyNone(id: String): String? = none[id]

    internal fun all(): Map<String, List<Partial>> = partials
}
