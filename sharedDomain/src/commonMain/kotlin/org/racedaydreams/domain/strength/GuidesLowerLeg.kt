package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.MuscleRegion.*

/** Family 10: calf raises and the loaded tibialis raise (I-2). */
internal object LowerLegGuides {
    private const val OLD_NAME =
        "This is an older catalogue name kept so your earlier sessions stay linked; choose the current exercise for new workouts."
    private val standingSteps =
        listOf(
            "Rise as high as you can onto the balls of your feet.",
            "Pause briefly at the top.",
            "Lower your heels slowly below the platform, to a comfortable stretch.",
        )
    private val standingCues =
        listOf(
            "Full height at the top",
            "Pause, don't bounce",
            "Knees stay straight but not locked",
        )
    private val standingMistakes =
        listOf("Bouncing at the bottom", "Bending the knees to help", "Short, quick reps")

    val entries: List<GuideEntry> =
        listOf(
            guide(
                "calf-raise",
                "A standing calf raise on a machine. $OLD_NAME The current entry is Standing Calf Raise.",
                "Standing calf raise machine.",
                "Set the shoulder pads so you start with knees straight and heels just below the platform. Stand with the balls of your feet on the edge and hold the handles.",
                standingSteps,
                standingCues,
                standingMistakes,
                Breathing.STEADY,
                null,
                setOf(CALVES),
            ),
            guide(
                "standing-calf-raise",
                "Raising the heels against a machine's shoulder pads with straight knees. With the knees straight, the outer calf (gastrocnemius) does more of the work.",
                "Standing calf raise machine.",
                "Set the shoulder pads so you start with knees straight and heels just below the platform. Stand with the balls of your feet on the edge and hold the handles.",
                standingSteps,
                standingCues,
                standingMistakes,
                Breathing.STEADY,
                null,
                setOf(CALVES),
            ),
            guide(
                "seated-calf-raise",
                "Raising the heels while seated with a pad on top of your knees. The bent knee shifts work to the deeper soleus.",
                "Seated calf raise machine.",
                "Sit with the pad resting on your thighs just above your knees and the balls of your feet on the footplate, heels free. Release the safety lever.",
                listOf(
                    "Push through the balls of your feet to lift your heels as high as possible.",
                    "Pause briefly at the top.",
                    "Lower your heels slowly to a comfortable stretch.",
                    "Re-engage the safety lever after the last rep.",
                ),
                listOf("Full range", "Pause at the top", "Slow lowering"),
                listOf("Bouncing", "Rocking the body", "Half reps"),
                Breathing.STEADY,
                null,
                setOf(CALVES),
                deep = DeepMuscles.SOLEUS,
            ),
            guide(
                "leg-press-calf-raise",
                "A calf raise performed on a leg press, pushing the platform with the balls of your feet while your knees stay straight.",
                "Leg press machine.",
                "Sit in the leg press with the balls of your feet on the bottom edge of the platform, heels hanging off. Straighten your knees without locking them and keep the safeties engaged.",
                listOf(
                    "Push the platform away by pointing your toes.",
                    "Pause briefly.",
                    "Let the platform come back slowly until your heels are stretched.",
                ),
                listOf("Knees stay straight", "Feet secure on the edge", "Slow return"),
                listOf("Bending the knees", "Feet slipping up the platform", "Bouncing"),
                Breathing.STEADY,
                "Keep your feet secure on the platform edge and the safeties set; a slipped foot can drop the sled.",
                setOf(CALVES),
            ),
            guide(
                "single-leg-calf-raise",
                "A standing calf raise on a machine using one leg at a time.",
                "Standing calf raise machine.",
                "Set up under the pads with one forefoot on the platform edge and the other foot lifted clear. Hold the handles.",
                listOf(
                    "Rise as high as you can on the working foot.",
                    "Pause briefly.",
                    "Lower slowly to a comfortable stretch.",
                    "Finish all reps, then switch legs.",
                ),
                listOf("Full height", "Hips level", "Slow lowering"),
                listOf("Using too much load", "Bouncing", "Rolling onto the outside of the foot"),
                Breathing.STEADY,
                null,
                setOf(CALVES),
            ),
            guide(
                "donkey-calf-raise",
                "A calf raise bent forwards at the hips, with the load across your hips and straight knees, giving the calves a long stretch.",
                "Donkey calf raise machine.",
                "Lean forwards with your forearms on the support, the hip pad across your lower back or hips, and the balls of your feet on the platform edge. Keep your knees softly straight.",
                listOf(
                    "Rise onto the balls of your feet.",
                    "Pause briefly.",
                    "Lower your heels slowly to a deep, comfortable stretch.",
                ),
                listOf("Knees stay straight", "Back flat", "Full stretch"),
                listOf("Bending the knees", "Rounding the back", "Bouncing"),
                Breathing.STEADY,
                null,
                setOf(CALVES),
            ),
            guide(
                "tibialis-raise",
                "A loaded raise of the toes towards the shins, with weight on top of the feet. It trains the tibialis anterior on the front of the shin.",
                "A tib bar, a small weight plate secured over the feet, or a tibialis machine, plus a bench.",
                "Sit on the edge of a bench with knees bent and heels on the floor. Hook your feet into the tib bar, or rest a small plate across the tops of your feet and steady it.",
                listOf(
                    "Pull your toes up towards your shins, keeping your heels on the floor.",
                    "Pause briefly at the top.",
                    "Lower your toes slowly until they nearly touch the floor.",
                ),
                listOf("Heels stay down", "Knees stay still", "Slow lowering"),
                listOf(
                    "Lifting the heels",
                    "Using the knees to swing the weight",
                    "Going too heavy too soon",
                ),
                Breathing.STEADY,
                "Start light: the shin muscles are small and tire quickly.",
                setOf(TIBIALIS_ANTERIOR),
            ),
            guide(
                "single-leg-calf-raise-bodyweight",
                "A single-leg calf raise on a step using bodyweight only.",
                "A low, secure step and something stable to hold.",
                "Stand on one foot with the ball of the foot on the edge of the step and your heel off. Hold a support lightly and lift the other foot clear.",
                listOf(
                    "Rise as high as you can on the ball of your foot.",
                    "Pause briefly.",
                    "Lower your heel slowly below the step to a comfortable stretch.",
                    "Finish all reps, then switch legs.",
                ),
                listOf("Full height", "Hold the support lightly", "Slow lowering"),
                listOf("Pulling yourself up with the hands", "Bouncing", "Bending the knee"),
                Breathing.STEADY,
                null,
                setOf(CALVES),
            ),
            guide(
                "seated-dumbbell-calf-raise",
                "A seated calf raise with dumbbells resting on your thighs, for when you don't have a seated calf machine.",
                "A pair of dumbbells, a bench and a low, stable step.",
                "Sit on the bench with knees bent and the balls of your feet on the step. Rest a dumbbell on each thigh near the knee, not on the kneecap, and hold them steady.",
                listOf(
                    "Raise your heels as high as you can.",
                    "Pause briefly.",
                    "Lower your heels slowly to a comfortable stretch.",
                ),
                listOf("Knees stay bent", "Dumbbells steady", "Full range"),
                listOf("Bouncing", "Dumbbells on the kneecaps", "Feet slipping off the step"),
                Breathing.STEADY,
                null,
                setOf(CALVES),
                deep = DeepMuscles.SOLEUS,
            ),
            guide(
                "smith-standing-calf-raise",
                "A standing calf raise with a Smith machine bar across your upper back.",
                "Smith machine and a low, stable step.",
                "Set the safety stops. Place the bar across your upper back, not your neck, and stand with the balls of your feet on the step, heels off. Practise releasing and re-engaging the hooks.",
                listOf(
                    "Release the hooks and rise as high as you can.",
                    "Pause briefly.",
                    "Lower your heels slowly to a comfortable stretch.",
                    "Re-engage the hooks after the last rep.",
                ),
                listOf("Bar on the upper back", "Step stable", "Full range"),
                listOf("Bar on the neck", "Bouncing", "Step sliding"),
                Breathing.STEADY,
                "Set the safety stops and practise the hook mechanism before loading.",
                setOf(CALVES),
            ),
        )
}
