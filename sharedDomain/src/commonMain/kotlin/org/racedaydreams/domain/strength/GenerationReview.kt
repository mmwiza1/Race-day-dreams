package org.racedaydreams.domain.strength

/**
 * Issue #65 review of the 0.24 catalogue additions for automatic generation (0.25 Part 8D).
 *
 * Every 0.24 addition and every mobility entry was kept out of Gym Now and the programme generator
 * until its suitability was reviewed. Each one now has a recorded decision. An approved exercise is
 * only a candidate: it still has to match a session slot's movement role, the selected equipment
 * and, where possible, the selected experience. A retained exercise stays available for selection,
 * logging, history and substitution; it is simply never picked automatically.
 *
 * New built-in exercises are reviewed here when they are added (see the Part 8E handover contract).
 */
internal object GenerationReview {
    /** Approved for automatic generation, with the reason. */
    val approved: Map<String, String> =
        linkedMapOf(
            "tall-kneeling-overhead-press" to
                "Vertical push; kneeling removes leg drive, a sound shoulder-press variation.",
            "half-kneeling-single-arm-press" to
                "Unilateral vertical push with trunk stability demand.",
            "incline-machine-chest-press" to "Beginner-friendly machine horizontal push.",
            "cable-rear-delt-fly" to "Rear-shoulder accessory for a shoulder or pull session.",
            "zottman-curl" to "Biceps and forearm accessory.",
            "wall-supported-dumbbell-curl" to "Strict biceps accessory.",
            "wall-supported-hammer-curl" to "Strict biceps and brachioradialis accessory.",
            "wall-supported-alternating-dumbbell-curl" to "Strict biceps accessory.",
            "high-plank" to "Beginner-friendly trunk accessory.",
            "single-leg-plank" to "Progression of the plank for trunk accessory work.",
            "anchored-band-straight-leg-hold" to
                "Trunk accessory when a secure anchor is selected.",
            "anchored-band-flutter-kick" to "Trunk accessory when a secure anchor is selected.",
            "clamshell" to "Hip-stability accessory, useful for running support.",
            "banded-clamshell" to "Hip-stability accessory, useful for running support.",
            "reverse-clamshell" to "Hip-stability accessory, useful for running support.",
            "lateral-squat-walk" to "Hip-stability accessory, useful for running support.",
            "bodyweight-forward-lunge" to "Beginner-friendly single-leg lower-body work.",
            "dumbbell-forward-lunge" to "Loaded single-leg lower-body work.",
            "dumbbell-walking-lunge" to "Loaded single-leg lower-body work.",
            "barbell-reverse-lunge" to "Loaded single-leg work for experienced lifters.",
            "bodyweight-lateral-lunge" to "Frontal-plane single-leg work.",
            "bodyweight-curtsy-lunge" to "Single-leg work with hip-stability demand.",
            "bodyweight-deficit-reverse-lunge" to "Single-leg work with a longer range.",
            "stationary-split-squat" to "Loaded split squat without a bench.",
            "bodyweight-split-squat" to "Beginner-friendly split squat.",
            "bodyweight-tibialis-raise" to "Lower-leg accessory for running support.",
            "double-elevated-single-leg-hip-thrust" to
                "Intermediate unilateral hip extension; requires a bench and separate step.",
            "foot-elevated-single-leg-glute-bridge" to
                "Beginner-friendly unilateral hip extension; requires a stable step.",
            "medicine-ball-dead-bug" to "Beginner core accessory; requires a medicine ball.",
            "standing-single-arm-staggered-stance-dumbbell-row" to
                "Intermediate single-arm horizontal pull using one dumbbell.",
            "standing-bilateral-staggered-stance-dumbbell-row" to
                "Intermediate bilateral horizontal pull using a matched pair.",
            // 0.28 PA26-003: Q-Rope exercises counted as ordinary repetitions, so the generator's
            // rep targets describe them. They need the Q-Rope selected and log a rope setting,
            // never kg. Hand-over-hand draws, which count total pulls, stay retained.
            "q-rope-alternating-hammer-curl" to
                "Q-Rope biceps accessory when a Q-Rope is selected; rope setting, not kg.",
            "q-rope-alternating-triceps-pressdown" to
                "Q-Rope triceps accessory when a Q-Rope is selected; rope setting, not kg.",
            "q-rope-split-stance-chest-press" to
                "Q-Rope horizontal push when a Q-Rope is selected; rope setting, not kg.",
            "q-rope-low-anchor-squat" to
                "Q-Rope-resisted squat when a Q-Rope is selected; rope setting, not kg.",
        ) + GenerationReview0311.approved

    /** Retained outside automatic generation, with the reason. */
    val retained: Map<String, String> =
        linkedMapOf(
            "kettlebell-thruster" to
                "Combined squat and press; a conditioning complex the strength time model and rep ranges do not describe.",
            "barbell-thruster" to
                "Combined squat and press; a conditioning complex the strength time model and rep ranges do not describe.",
            "plate-squat-to-press" to
                "Combined squat and press; a conditioning complex the strength time model and rep ranges do not describe.",
            "kettlebell-tandem-around-the-body-pass" to
                "Coordination drill best chosen deliberately.",
            "single-leg-wall-sit" to "Isometric variant; the plain wall sit covers the role.",
            "jumping-lunge" to "Plyometric; needs landing-volume programming the generator lacks.",
            "overhead-dumbbell-lunge" to
                "Adds overhead stability demand; chosen deliberately rather than by default.",
            "overhead-plate-lunge" to
                "Adds overhead stability demand; chosen deliberately rather than by default.",
            "overhead-barbell-lunge" to
                "Adds overhead stability demand; chosen deliberately rather than by default.",
            "slider-reverse-lunge" to
                "Needs sliders and a suitable floor; standard lunges cover the role.",
            "slider-lateral-lunge" to
                "Needs sliders and a suitable floor; standard lunges cover the role.",
            "lunge-with-rotation" to "Multi-planar drill better suited to warm-ups or chosen work.",
            "medicine-ball-rotational-lunge" to
                "Multi-planar drill better suited to warm-ups or chosen work.",
            "clock-lunge" to "Multi-directional drill better suited to warm-ups or chosen work.",
            "box-pistol-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "elevated-pistol-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "counterbalance-pistol-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "eccentric-pistol-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "weighted-pistol-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "shrimp-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "skater-squat" to
                "Single-leg squat progression; needs an ability check the generator does not have.",
            "seated-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "standing-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "seated-incline-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "standing-incline-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "standing-horizontal-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "side-on-rope-pull" to
                "Endless rope counts total pulls; it needs rope-specific targets (Part 8E.3).",
            "timed-seated-rope-pull" to "Timed conditioning effort, not a strength slot.",
            "timed-standing-rope-pull" to "Timed conditioning effort, not a strength slot.",
            "overhead-march" to
                "The logging configuration and overhead stability need a deliberate choice.",
            "jumping-lunge-jump-squat-combination" to
                "The landing sequence needs explicit impact and experience decisions.",
        ) +
            CatalogueAdditions025.ids()
                .filter { RopeEquipment.isSpecialistExercise(it) && it !in approved }
                .associateWith {
                    "Specialist anchor and setting-dependent targets need manual selection."
                } +
            MobilityCatalogue025.ids().associateWith {
                "Mobility is deliberately selected and kept out of strength slots."
            } +
            PreparationCatalogue026.ids().associateWith {
                "Preparation and conditioning are kept out of automatic strength slots."
            } +
            GenerationReview0311.retained +
            CatalogueAdditions043.retained

    /** Mobility and stretching entries are never generated as strength work (Part 7C policy). */
    fun excluded(id: String?): Boolean {
        if (id == null) return false
        if (id in approved) return false
        return id in CatalogueAdditions024.ids() ||
            id in MobilityCatalogue024.ids() ||
            id in CatalogueAdditions025.ids() ||
            id in MobilityCatalogue025.ids() ||
            id in PreparationCatalogue026.ids() ||
            id in CatalogueAdditions0311.ids() ||
            id in CatalogueAdditions043.ids()
    }
}
