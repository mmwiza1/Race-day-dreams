package org.racedaydreams.domain.strength

/** Only Q-Rope setups with a verified equivalent for an existing generic exercise. */
internal object RopeEquipment {
    val compatibleGenericIds =
        setOf(
            "standing-rope-pull",
            "seated-rope-pull",
            "standing-incline-rope-pull",
            "standing-horizontal-rope-pull",
            "timed-standing-rope-pull",
            "timed-seated-rope-pull",
        )

    val handDrawIds =
        setOf(
            "q-rope-tall-kneeling-pull",
            "q-rope-half-kneeling-diagonal-pull",
            "q-rope-seated-horizontal-row",
            "q-rope-squat-hold-row",
        )

    private val specialistIds =
        handDrawIds +
            setOf(
                "q-rope-alternating-hammer-curl",
                "q-rope-alternating-triceps-pressdown",
                "q-rope-split-stance-chest-press",
                "q-rope-low-anchor-squat",
            )

    fun isSpecialistExercise(id: String?): Boolean = id in specialistIds
}
