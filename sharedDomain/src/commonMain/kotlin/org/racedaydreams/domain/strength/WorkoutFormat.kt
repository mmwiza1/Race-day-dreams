package org.racedaydreams.domain.strength

/** 0.41: how the athlete would like to train on a day, or in general. */
enum class WorkoutFormat(
    val label: String,
    val explanation: String,
    /** The conditioning style; null while the day stays a strength workout. */
    internal val style: ConditioningCoach.Style?,
) {
    SETS("Strength sets", "Ordinary sets with rest between them.", null),
    LADDER(
        "Strength with a ladder",
        "The first big exercise has fewer repetitions each set, so you can choose more weight.",
        null,
    ),
    PYRAMID(
        "Strength with a pyramid",
        "Repetitions of the first big exercise go down and up again.",
        null,
    ),
    FINISHER(
        "Strength with a finisher",
        "Your strength exercises, then a short block you may leave out.",
        null,
    ),
    CIRCUIT("Circuit", "Rounds of several exercises.", ConditioningCoach.Style.CIRCUIT),
    TIMED("Timed blocks", "Your own pace until the time is up.", ConditioningCoach.Style.TIMED),
    AMRAP("AMRAP", "As many good rounds as you can keep steady.", ConditioningCoach.Style.AMRAP),
    EMOM(
        "EMOM, taking turns",
        "One exercise each minute, then rest until the next.",
        ConditioningCoach.Style.EMOM,
    ),
    EMOM_TOGETHER(
        "EMOM, all each minute",
        "The same short work at the start of every minute.",
        ConditioningCoach.Style.EMOM_TOGETHER,
    ),
    INTERVALS("Intervals", "Fixed work and easy time.", ConditioningCoach.Style.INTERVALS),
    FOR_TIME(
        "For time",
        "A fixed number of rounds at a controlled effort, with a time to stop at.",
        ConditioningCoach.Style.FOR_TIME,
    );

    /** True when the whole day is conditioning rather than strength. */
    val conditioning: Boolean
        get() = style != null
}
