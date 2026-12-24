package org.racedaydreams.domain.presentation

import org.racedaydreams.domain.WorkoutCategory

/**
 * 0.31: the one place training words are explained. Screens show these texts rather than their own.
 * Each entry says what the app does with the word, and where a figure is estimated, says so.
 */
object TrainingGlossary {
    enum class Group(val label: String) {
        RUNNING("Running"),
        STRENGTH("Strength"),
        CLIMBING("Bouldering"),
    }

    enum class Term(val group: Group, val title: String, val text: String) {
        EASY(
            Group.RUNNING,
            "Easy run",
            "Relaxed running at a pace where you can speak in full sentences. Most running weeks are mostly easy. Slowing down or walking is fine.",
        ),
        LONG_RUN(
            Group.RUNNING,
            "Long run",
            "Usually the longest run of your week, at an easy effort unless the plan says otherwise. It builds the ability to keep going.",
        ),
        TEMPO(
            Group.RUNNING,
            "Tempo",
            "Comfortably hard running, also called threshold. You can speak a few words at a time but not chat.",
        ),
        INTERVALS(
            Group.RUNNING,
            "Intervals",
            "Faster repeats with easy running or rest between them. The repeats should feel similar to each other, not all-out.",
        ),
        RACE_PACE(
            Group.RUNNING,
            "Race pace",
            "The pace you are aiming to hold in your race. Any pace shown is a guide from your goal or results, so effort comes first in heat, wind or hills.",
        ),
        TAPER(
            Group.RUNNING,
            "Taper",
            "Less training in the last days or weeks before a race, so that you arrive rested. Do not add missed runs back in.",
        ),
        RECOVERY(
            Group.RUNNING,
            "Recovery",
            "Easier days that let your body adapt to training. The app's recovery notes are guidance based on what you record or connect, not a medical assessment.",
        ),
        RPE(
            Group.STRENGTH,
            "RPE, rating of perceived effort",
            "How hard something felt to you, up to 10 for the hardest you could do. It is your own judgement, used for runs and for strength sets. Leave it blank if unsure.",
        ),
        RIR(
            Group.STRENGTH,
            "RIR, reps in reserve",
            "How many more repetitions you think you could have done with good form. RIR 2 means about two left. It is an estimate.",
        ),
        WORKING_SET(
            Group.STRENGTH,
            "Working set",
            "A set that counts as training. Working sets are used for your volume, records and next targets.",
        ),
        WARM_UP_SET(
            Group.STRENGTH,
            "Warm-up set",
            "A lighter set to prepare for your working sets. It is saved but does not count towards volume or records.",
        ),
        DROP_SET(
            Group.STRENGTH,
            "Drop set",
            "A set with less weight, started straight after the one before with little or no rest.",
        ),
        ESTIMATED_MAX(
            Group.STRENGTH,
            "e1RM, estimated one-rep max",
            "A calculation of the most you might lift once, from a set of 2 to 10 repetitions. It is an estimate, not a lift you have done, and you never need to test it.",
        ),
        OVERLOAD(
            Group.STRENGTH,
            "Progressive overload",
            "Gradually doing a little more over time: more repetitions, then more weight. The app suggests a step only when your logged sets support it.",
        ),
        PLATEAU(
            Group.STRENGTH,
            "Plateau",
            "Several weeks of comparable workouts without a better set. It is normal, and one hard day is not a plateau. Rest, a small change or patience can all be the right answer.",
        ),
        FLASH(
            Group.CLIMBING,
            "Flash",
            "Climbing a problem on your very first try. If you tried it on another day, it is a send.",
        ),
        SEND(
            Group.CLIMBING,
            "Send",
            "Climbing a problem from start to finish without falling. Flashes count as sends too.",
        ),
        PROJECT(
            Group.CLIMBING,
            "Project",
            "A problem you come back to over several sessions. Following one here adds up the tries you record.",
        ),
        GRADES(
            Group.CLIMBING,
            "Climbing grades",
            "How hard a problem is thought to be. V-scale and Fontainebleau are widely used, and a conversion between them is approximate. Many gyms use their own colours or circuits, which only compare within that gym, so the app never converts them.",
        ),
    }

    /** The words worth explaining beside a planned run of this kind. */
    fun forRun(category: WorkoutCategory?): List<Term> =
        when (category) {
            WorkoutCategory.EASY_RUN,
            WorkoutCategory.ZONE_2_RUN -> listOf(Term.EASY, Term.RPE)
            WorkoutCategory.RECOVERY_RUN -> listOf(Term.RECOVERY, Term.EASY, Term.RPE)
            WorkoutCategory.LONG_RUN -> listOf(Term.LONG_RUN, Term.EASY, Term.RPE)
            WorkoutCategory.TEMPO_THRESHOLD_RUN -> listOf(Term.TEMPO, Term.RPE)
            WorkoutCategory.INTERVALS -> listOf(Term.INTERVALS, Term.RPE)
            WorkoutCategory.RACE_PACE_RUN -> listOf(Term.RACE_PACE, Term.RPE)
            WorkoutCategory.RACE -> listOf(Term.RACE_PACE, Term.TAPER)
            else -> listOf(Term.RPE)
        }
}
