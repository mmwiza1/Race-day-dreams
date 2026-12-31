package org.racedaydreams.domain.strength.lessons

import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.ExerciseWords
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.MuscleTargetCatalog
import org.racedaydreams.domain.strength.StrengthExercise

/**
 * Reads what somebody wants to be able to do, such as "improve my balance" or "strengthen my hips",
 * and finds the exercises whose article says they develop it. Names are still found by
 * [org.racedaydreams.domain.strength.ExerciseSearch]; this never replaces or reorders them.
 */
object CapabilitySearch {
    class Match
    internal constructor(
        val exercise: StrengthExercise,
        val main: Boolean,
        val why: String,
        /** Where the benefit stands among those of the article; the first is what it is for. */
        internal val place: Int,
        /** The asked body part is what it mainly works, not one that only assists. */
        internal val direct: Boolean,
    )

    class Found(
        /** What was understood, such as "Balance" or "Strength for the hips". */
        val title: String,
        val matches: List<Match>,
        /** True when the words ask for an ability, not just share a word with one. */
        val asked: Boolean,
    )

    private class Place(val label: String, val words: Set<String>, val regions: Set<MuscleRegion>)

    private val places =
        listOf(
            Place("upper back", setOf("upper back"), setOf(MuscleRegion.UPPER_BACK)),
            Place("lower back", setOf("lower back"), setOf(MuscleRegion.LOWER_BACK)),
            Place(
                "back",
                setOf("back"),
                setOf(MuscleRegion.UPPER_BACK, MuscleRegion.LATISSIMUS, MuscleRegion.LOWER_BACK),
            ),
            Place(
                "hips",
                setOf("hip"),
                setOf(
                    MuscleRegion.GLUTE_MED,
                    MuscleRegion.GLUTE_MAX,
                    MuscleRegion.HIP_FLEXORS,
                    MuscleRegion.ADDUCTORS,
                ),
            ),
            Place(
                "glutes",
                setOf("glute", "bum", "bottom"),
                setOf(MuscleRegion.GLUTE_MAX, MuscleRegion.GLUTE_MED),
            ),
            Place(
                "ankles",
                setOf("ankle", "calf", "shin", "achilles"),
                setOf(MuscleRegion.CALVES, MuscleRegion.TIBIALIS_ANTERIOR),
            ),
            Place(
                "shoulders",
                setOf("shoulder"),
                setOf(
                    MuscleRegion.DELTOID_ANTERIOR,
                    MuscleRegion.DELTOID_LATERAL,
                    MuscleRegion.DELTOID_POSTERIOR,
                ),
            ),
            Place("chest", setOf("chest"), setOf(MuscleRegion.PECTORALS)),
            Place("hamstrings", setOf("hamstring"), setOf(MuscleRegion.HAMSTRINGS)),
            Place("thighs", setOf("quad", "thigh", "knee"), setOf(MuscleRegion.QUADRICEPS)),
            Place(
                "arms",
                setOf("arm", "bicep", "tricep"),
                setOf(MuscleRegion.BICEPS, MuscleRegion.TRICEPS),
            ),
            Place(
                "forearms",
                setOf("forearm", "wrist"),
                setOf(MuscleRegion.FOREARM_FLEXORS, MuscleRegion.FOREARM_EXTENSORS),
            ),
            Place(
                "core",
                setOf("core", "trunk", "ab", "stomach", "waist"),
                setOf(MuscleRegion.RECTUS_ABDOMINIS, MuscleRegion.OBLIQUES),
            ),
            Place(
                "legs",
                setOf("leg"),
                setOf(MuscleRegion.QUADRICEPS, MuscleRegion.GLUTE_MAX, MuscleRegion.HAMSTRINGS),
            ),
        )

    private val asking =
        setOf(
            "improve",
            "strengthen",
            "develop",
            "build",
            "increase",
            "better",
            "stronger",
            "train",
            "work",
            "more",
            "gain",
            "help",
        )

    private val strengthWords = setOf("strengthen", "strong", "stronger", "strength", "build")

    /** Phrases first, so "grip endurance" is never read as endurance alone. */
    private val abilities: List<Pair<String, List<TrainingBenefit>>> =
        listOf(
            "anti rotation" to listOf(TrainingBenefit.ANTI_ROTATION),
            "anti extension" to listOf(TrainingBenefit.ANTI_EXTENSION),
            "anti lateral flexion" to listOf(TrainingBenefit.ANTI_LATERAL_FLEXION),
            "grip endurance" to listOf(TrainingBenefit.GRIP_ENDURANCE),
            "grip" to listOf(TrainingBenefit.GRIP, TrainingBenefit.GRIP_ENDURANCE),
            "single leg" to listOf(TrainingBenefit.SINGLE),
            "single arm" to listOf(TrainingBenefit.SINGLE),
            "unilateral" to listOf(TrainingBenefit.SINGLE),
            "balance" to listOf(TrainingBenefit.BALANCE),
            "coordination" to listOf(TrainingBenefit.COORDINATION),
            "movement control" to listOf(TrainingBenefit.CONTROL),
            "rotational" to listOf(TrainingBenefit.ROTATION),
            "rotation" to listOf(TrainingBenefit.ROTATION),
            "joint stability" to listOf(TrainingBenefit.JOINT),
            "mobility" to listOf(TrainingBenefit.MOBILITY, TrainingBenefit.FLEXIBILITY),
            "mobile" to listOf(TrainingBenefit.MOBILITY, TrainingBenefit.FLEXIBILITY),
            "flexibility" to listOf(TrainingBenefit.FLEXIBILITY, TrainingBenefit.MOBILITY),
            "flexible" to listOf(TrainingBenefit.FLEXIBILITY, TrainingBenefit.MOBILITY),
            "power" to listOf(TrainingBenefit.POWER),
            "explosive" to listOf(TrainingBenefit.POWER),
            "cardio" to listOf(TrainingBenefit.CARDIO),
            "cardiovascular" to listOf(TrainingBenefit.CARDIO),
            "conditioning" to listOf(TrainingBenefit.CARDIO),
            "fitness" to listOf(TrainingBenefit.CARDIO),
            "endurance" to listOf(TrainingBenefit.ENDURANCE),
            "stamina" to listOf(TrainingBenefit.ENDURANCE, TrainingBenefit.CARDIO),
            "muscle" to listOf(TrainingBenefit.MUSCLE),
        )

    private val steadyTrunk =
        listOf(
            TrainingBenefit.TRUNK,
            TrainingBenefit.ANTI_EXTENSION,
            TrainingBenefit.ANTI_ROTATION,
            TrainingBenefit.ANTI_LATERAL_FLEXION,
            TrainingBenefit.ROTATION,
        )

    private val fillers = setOf("my", "the", "a", "an", "i", "want", "for", "than")

    private val aroundName =
        asking +
            setOf(
                "progress",
                "easy",
                "easier",
                "hard",
                "harder",
                "alternative",
                "instead",
                "performance",
            )

    /**
     * "Improve my squat" and "easier pull-up" are about an exercise, not an ability. What is left
     * is its name; its article holds the easier, the harder and the similar exercises. Null when
     * nothing was asked around a name.
     */
    fun exerciseAskedAbout(query: String?): String? {
        val words = ExerciseWords.read(query)
        if (words.none(aroundName::contains)) return null
        return words
            .filter { it !in aroundName && it !in fillers }
            .joinToString(" ")
            .ifEmpty { null }
    }

    /** Null when the words name no ability. [exercises] are the ones the filters already kept. */
    fun find(exercises: List<StrengthExercise>, query: String?): Found? {
        val words = ExerciseWords.read(query)
        if (words.isEmpty()) return null
        val text = " ${words.joinToString(" ")} "
        fun says(phrase: String) = " $phrase " in text
        val asked = words.any(asking::contains)
        val steady = listOf("stability", "stable", "steady").any(::says)
        val named = abilities.firstOrNull { says(it.first) }
        val place =
            places
                .firstOrNull { place -> place.words.any(::says) }
                // "Single-leg strength" is about one leg at a time, not about a body part.
                ?.takeUnless { named?.second == listOf(TrainingBenefit.SINGLE) }
        if (steady && listOf("running", "runner", "run").any(::says))
            return running(exercises, asked)
        val strong = words.any(strengthWords::contains)
        val wanted: List<TrainingBenefit> =
            when {
                place?.label == "core" && named == null -> steadyTrunk
                steady && named == null -> listOf(TrainingBenefit.JOINT, TrainingBenefit.CONTROL)
                named != null -> named.second
                strong ->
                    listOf(TrainingBenefit.STRENGTH, TrainingBenefit.MUSCLE, TrainingBenefit.SINGLE)
                else -> return null
            }
        // One word that is also a body part or a movement is still a name first.
        val title = title(place, steady, named, wanted)
        val matches =
            exercises.mapNotNull { match(it, wanted, place?.takeIf { p -> p.label != "core" }) }
        return Found(title, order(matches), asked || steady)
    }

    /** Every exercise that develops one benefit, for browsing. */
    fun developing(exercises: List<StrengthExercise>, benefit: TrainingBenefit): List<Match> =
        order(exercises.mapNotNull { match(it, listOf(benefit), null) })

    private fun title(
        place: Place?,
        steady: Boolean,
        named: Pair<String, List<TrainingBenefit>>?,
        wanted: List<TrainingBenefit>,
    ): String =
        when {
            place?.label == "core" && named == null -> "A stronger, steadier core"
            steady && named == null ->
                place?.let { "Stability for the ${it.label}" } ?: "Stability and control"
            named?.first == "grip" -> "Grip"
            place == null -> wanted.first().label
            named != null -> "${wanted.first().label} for the ${place.label}"
            else -> "Strength for the ${place.label}"
        }

    private fun match(
        exercise: StrengthExercise,
        wanted: List<TrainingBenefit>,
        place: Place?,
    ): Match? {
        val lesson = ExerciseLessons.find(exercise.id()) ?: return null
        val targets = MuscleTargetCatalog.find(exercise.id())
        val direct =
            place == null ||
                (targets?.primary().orEmpty() + targets?.stretched().orEmpty()).any {
                    it in place.regions
                }
        val helps = direct || targets?.secondary().orEmpty().any { it in place!!.regions }
        if (!helps) return null
        val main = lesson.main.filter { it in wanted }
        val also = lesson.supporting.filter { it in wanted }
        if (main.isEmpty() && also.isEmpty()) return null
        val first = main.isNotEmpty() && direct
        val benefit = (main + also).first().label.lowercase()
        val where =
            place?.let {
                if (direct) ", for the ${it.label}" else ", with some work for the ${it.label}"
            }
        return Match(
            exercise,
            first,
            (if (main.isNotEmpty()) "Mainly " else "Also ") + benefit + where.orEmpty(),
            (lesson.main + lesson.supporting).indexOfFirst { it in wanted },
            direct,
        )
    }

    /** What the articles themselves say about running on one leg, balance and control. */
    private fun running(exercises: List<StrengthExercise>, asked: Boolean): Found {
        val wanted =
            listOf(
                TrainingBenefit.SINGLE,
                TrainingBenefit.BALANCE,
                TrainingBenefit.CONTROL,
                TrainingBenefit.JOINT,
            )
        val matches =
            exercises.mapNotNull {
                if (ExerciseLessons.find(it.id())?.sports?.containsKey(SportUse.RUNNING) != true)
                    null
                else match(it, wanted, places.first { place -> place.label == "hips" })
            }
        return Found("Stability for running", order(matches), asked)
    }

    /**
     * Main benefit first, then the asked body part before a helper, then what a beginner can do,
     * then the name. No invented scores.
     */
    private fun order(matches: List<Match>): List<Match> =
        matches.sortedWith(
            compareBy<Match> { !it.main }
                .thenBy { !it.direct }
                .thenBy {
                    ExerciseMetadataCatalog.find(it.exercise.id())?.suitability()?.ordinal
                        ?: ExerciseMetadata.Suitability.entries.size
                }
                .thenBy { it.place }
                .thenBy { it.exercise.name() }
        )
}
