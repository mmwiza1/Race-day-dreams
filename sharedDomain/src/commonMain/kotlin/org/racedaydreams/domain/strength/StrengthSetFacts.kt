package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * Equipment configurations of one exercise entry (0.25 Part 8C). An exercise that can be loaded in
 * materially different ways, such as the planned Stationary Overhead March with one or two
 * dumbbells, one or two kettlebells or a plate, declares its configurations here and every set
 * records which one was used ([StrengthSession.SetEntry.configuration]). Each configuration has its
 * own personal-best history; nothing is compared across configurations.
 *
 * No 0.24 catalogue exercise declares configurations; Part 8E.3 adds the first. Exercises without
 * configurations keep using [ExerciseConventions] and the set's load basis.
 */
object ExerciseConfigurations {
    class Configuration(
        val id: String,
        val label: String,
        val load: ExerciseConventions.Load,
        /** Implements lifted in each counted repetition; 1 for a total-load implement. */
        val implements: Int,
        val instructions: String? = null,
        val artwork: TechniqueIllustrations.Artwork? = null,
    ) {
        init {
            require(id.isNotEmpty() && id.all { it in 'a'..'z' || it in '0'..'9' || it == '-' })
            require(label.isNotBlank())
            require(implements in 1..2)
            require(load != ExerciseConventions.Load.TOTAL || implements == 1)
        }
    }

    private fun march(
        id: String,
        label: String,
        load: ExerciseConventions.Load,
        implements: Int,
        instructions: String,
        description: String,
    ) =
        Configuration(
            id,
            label,
            load,
            implements,
            instructions,
            TechniqueIllustrations.Artwork(
                "guide_overhead_march_${id.replace('-', '_')}",
                description,
                listOf(
                    "Both feet down; steady overhead hold",
                    "Lift one knee; keep the load steady",
                ),
            ),
        )

    private val declared =
        mapOf(
            "overhead-march" to
                listOf(
                    march(
                        "single-dumbbell",
                        "One dumbbell",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        1,
                        "Keep one dumbbell over the loaded shoulder and your wrist stacked. Lower it before switching arms. Enter the weight of the single dumbbell.",
                        "One dumbbell stays over the same shoulder while the opposite knee lifts.",
                    ),
                    march(
                        "double-dumbbell",
                        "Two dumbbells",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        2,
                        "Use matched dumbbells, one above each shoulder. Keep them separate. Enter the weight per dumbbell.",
                        "Two dumbbells stay overhead, one in each hand, as one knee lifts.",
                    ),
                    march(
                        "single-kettlebell",
                        "One kettlebell",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        1,
                        "Hold the handle across your palm with the bell outside the forearm. Lower it before changing arms. Enter the weight of the single kettlebell.",
                        "A kettlebell stays outside the loaded forearm overhead while the opposite knee lifts.",
                    ),
                    march(
                        "double-kettlebell",
                        "Two kettlebells",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        2,
                        "Use matched kettlebells. Hold one above each shoulder with the bell outside your forearm. Enter the weight per kettlebell.",
                        "Two bells stay overhead, one outside each forearm, as one knee lifts.",
                    ),
                    march(
                        "weight-plate",
                        "Weight plate",
                        ExerciseConventions.Load.TOTAL,
                        1,
                        "Use a plate you can grip securely with both hands. Keep it centred overhead. Enter the total plate weight.",
                        "Both hands grip a handled plate overhead while the athlete lifts one knee.",
                    ),
                ),
            // 0.43: one bell in both hands, as always, or a matched pair with one in each hand.
            "kettlebell-swing" to
                listOf(
                    Configuration(
                        "single-kettlebell",
                        "One kettlebell",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        1,
                        "Hold one kettlebell with both hands. Enter the weight of the kettlebell.",
                        TechniqueIllustrations.Artwork(
                            "guide_kettlebell_swing",
                            "Two-handed kettlebell swing: hinge with the bell passing back between the legs, then extend hips to float the bell to around chest height with relaxed arms. Keep feet planted and ribs controlled; return to a hinge as the bell falls. This is not an overhead swing.",
                            listOf(
                                "Hinge; bell travels behind",
                                "Extend hips; bell floats forward",
                            ),
                        ),
                    ),
                    Configuration(
                        "double-kettlebell",
                        "Two kettlebells",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        2,
                        "Learn the swing with one bell first. Use a matched pair, one in each hand, and stand wide enough for both to pass between your thighs. Hike them back, snap your hips and let both float to about chest height with long arms. If they hit each other or your knees, stop and widen your stance. One swing of both counts once. Enter the weight per kettlebell.",
                        TechniqueIllustrations.Artwork(
                            "guide_double_kettlebell_swing",
                            "Two matched kettlebells swing from low between the legs to chest height, one in each hand, with long arms and the hips driving.",
                            listOf("Hinge", "Drive", "Let both float"),
                        ),
                    ),
                ),
            // 0.31.1: the same lift with one bell or a matched pair.
            "kettlebell-clean-jerk" to
                listOf(
                    Configuration(
                        "single-kettlebell",
                        "One kettlebell",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        1,
                        "Use one kettlebell and do the same count on each side. Enter the weight of the kettlebell.",
                        CatalogueAdditions0311.find("kettlebell-clean-jerk")?.artwork,
                    ),
                    Configuration(
                        "double-kettlebell",
                        "Two kettlebells",
                        ExerciseConventions.Load.EACH_IMPLEMENT,
                        2,
                        "Use a matched pair and stand a little wider so both bells pass between your legs. One count is one lift of both. Enter the weight per kettlebell.",
                        TechniqueIllustrations.Artwork(
                            "guide_kettlebell_clean_jerk_double_kettlebell",
                            "Four phases show two kettlebells at the start, at the shoulders, caught overhead with bent knees and held standing tall.",
                            listOf(
                                "Hinge and grip both bells",
                                "Settle at the shoulders",
                                "Catch with bent knees",
                                "Stand tall",
                            ),
                        ),
                    ),
                ),
        )

    /**
     * 0.43: exercises that gained configurations after sets had been saved without one, with the
     * configuration those sets have always meant. The kettlebell swing was taught, counted and
     * loaded as one bell in both hands. That meaning is still stored without a name, so earlier
     * sets, records and backups are unchanged and one-bell swings keep a single history.
     */
    private val unnamed = mapOf("kettlebell-swing" to "single-kettlebell")

    /** What is stored for [configuration]: null when the exercise's ordinary one needs no name. */
    @JvmStatic
    fun stored(exerciseId: String?, configuration: String?): String? =
        configuration?.takeIf { it != unnamed[exerciseId] }

    /** True when a set must say which equipment was used, because nothing can be assumed. */
    @JvmStatic
    fun mustChoose(exerciseId: String?): Boolean =
        of(exerciseId).isNotEmpty() && unnamed[exerciseId] == null

    internal fun exampleArtwork(exerciseId: String?): TechniqueIllustrations.Artwork? =
        declared[exerciseId]?.firstOrNull()?.artwork

    private var byExercise: Map<String, List<Configuration>> = declared

    /** Tests only: replaces declarations until [resetForTest]. */
    internal fun overrideForTest(configurations: Map<String, List<Configuration>>) {
        byExercise = configurations
    }

    internal fun resetForTest() {
        byExercise = declared
    }

    @JvmStatic fun of(exerciseId: String?): List<Configuration> = byExercise[exerciseId].orEmpty()

    @JvmStatic
    fun find(exerciseId: String?, configuration: String?): Configuration? =
        of(exerciseId).firstOrNull { it.id == (configuration ?: unnamed[exerciseId]) }

    /** History keeps unknown values intact and never substitutes a named configuration. */
    @JvmStatic
    fun historyLabel(exerciseId: String?, configuration: String?): String? =
        if (of(exerciseId).isEmpty() || stored(exerciseId, configuration) == null && !mustChoose(exerciseId)) null
        else find(exerciseId, configuration)?.label ?: "Configuration not recorded"
}

/**
 * The single authority for what a logged set means in records, volume and analytics (0.25 Part 8C,
 * F25-02 to F25-05). Every strength calculation reads sets through [facts] so screens cannot
 * disagree.
 *
 * **Working sets.** Not a warm-up, not a drop-set stage and not a mobility exercise excluded from
 * strength analytics. A drop-set stage continues the set before it: its work counts, but it is not
 * another working set.
 *
 * **Load basis.** The set's recorded basis when it has one. Sets saved before 0.24 have none; they
 * are read as the whole load only when that is the only possible meaning (a bar, machine, vest or
 * other single implement with no hand-held alternative). Otherwise, notably dumbbell pairs, the
 * meaning is unknown and the set keeps a separate "as recorded" history. Nothing is reinterpreted.
 *
 * **Count basis.** The set's recorded basis, or one count per movement for exercises that are not
 * done per side or per direction. A pre-0.24 set of a per-side exercise is "as recorded".
 *
 * **External load moved.** For known bases only: the whole load, or each implement × the number of
 * implements lifted per repetition (two for a pair of dumbbells, one for single-arm work), times
 * the completed repetitions (both sides for a per-side count). Body mass is never added. Band and
 * machine settings are labels, never kilograms.
 */
object StrengthSetFacts {
    enum class LoadBasis {
        /** No external load recorded (bodyweight, timed hold without load, setting only). */
        NONE,
        TOTAL,
        EACH_IMPLEMENT,

        /** Recorded before 0.24 where the weight could mean either a pair's total or one weight. */
        AS_RECORDED,
    }

    class SetFact(
        val exercise: StrengthExercise,
        val set: StrengthSession.SetEntry,
        val session: StrengthSession,
        /** Position of the set within its exercise block. */
        val index: Int,
        val working: Boolean,
        val dropStage: Boolean,
        val loadBasis: LoadBasis,
        /** Null when the count meaning is unknown (a pre-0.24 per-side set). */
        val countBasis: ExerciseConventions.Count?,
        val configuration: String?,
        /** Completed repetitions including both sides, or null when unknown or not counted. */
        val completedRepetitions: Int?,
        /** External kilograms moved by this set, or null when not known or not loaded. */
        val externalLoadKg: Double?,
        /** True when the set may stand as a personal-best performance. */
        val recordEligible: Boolean,
        /** True when the set counts towards strength totals: not mobility, not conditioning. */
        val strength: Boolean,
        /** 0.34: done in a conditioning block, so it is an effort and not another working set. */
        val conditioning: Boolean = false,
    )

    /** Implements lifted per counted repetition for hand-held exercises whose guide uses one. */
    private val singleImplement =
        setOf(
            "goblet-squat",
            "kettlebell-goblet-squat",
            "dumbbell-row",
            "standing-single-arm-staggered-stance-dumbbell-row",
            "concentration-curl",
            "dumbbell-overhead-extension",
            "kettlebell-swing",
            "american-kettlebell-swing",
            "kettlebell-clean",
            "kettlebell-snatch",
            "dumbbell-snatch",
            "suitcase-carry",
            "single-arm-overhead-carry",
            "side-lying-dumbbell-external-rotation",
            "half-kneeling-single-arm-press",
            "kettlebell-tandem-around-the-body-pass",
            "overhead-dumbbell-lunge",
            "weighted-pistol-squat",
            // One weight lifted per repetition although a pair is held.
            "wall-supported-alternating-dumbbell-curl",
            // Choice exercises whose per-weight option is a single dumbbell on the hips.
            "hip-thrust",
            // 0.31.1: one weight in one hand, or one shared by both.
            "single-arm-front-rack-carry",
            "single-arm-dumbbell-thruster",
            "kettlebell-clean-press",
            "kettlebell-high-pull",
            "kettlebell-clean-jerk",
            "rotational-kettlebell-swing",
            "tactical-lunge",
            "suitcase-march",
            // 0.43: one bell at the chest; one dumbbell in the free hand.
            "banded-kettlebell-goblet-squat",
            "three-point-supported-dumbbell-row",
        )

    /**
     * How a set saved without a load basis is read, per catalogue exercise, computed once (these
     * lookups run for every logged set). Absent means "as recorded".
     */
    private val unrecordedLoad: Map<String, LoadBasis> by lazy {
        val out = HashMap<String, LoadBasis>()
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            val catalogue = ExerciseConventions.load(id)
            val choice = SetDetailsPolicy.loadBasisChoice(id)
            when {
                catalogue == ExerciseConventions.Load.TOTAL && !choice -> out[id] = LoadBasis.TOTAL
                catalogue == ExerciseConventions.Load.EACH_IMPLEMENT &&
                    !choice &&
                    implementsPerRepetition(id, null) == 1 -> out[id] = LoadBasis.EACH_IMPLEMENT
            }
        }
        out
    }

    /** Catalogue exercises counted per side or direction, whose unrecorded count is unknown. */
    private val unrecordedCountUnknown: Set<String> by lazy {
        ExerciseCatalog.definitions()
            .map { it.exercise().id() }
            .filter {
                val count = ExerciseConventions.count(it)
                count != null && count != ExerciseConventions.Count.STANDARD
            }
            .toHashSet()
    }

    /** Implements lifted per repetition when the load is recorded per implement. */
    @JvmStatic
    fun implementsPerRepetition(exerciseId: String?, configuration: String?): Int {
        ExerciseConfigurations.find(exerciseId, configuration)?.let {
            return it.implements
        }
        return if (exerciseId in singleImplement) 1 else 2
    }

    @JvmStatic
    fun effectiveLoadBasis(exercise: StrengthExercise, set: StrengthSession.SetEntry): LoadBasis {
        if (!exercise.measurement().usesLoad() || set.kilograms() <= 0.0) return LoadBasis.NONE
        if (set.configuration() != null || ExerciseConfigurations.mustChoose(exercise.id())) {
            ExerciseConfigurations.find(exercise.id(), set.configuration())?.let {
                return it.load.toBasis()
            }
            if (ExerciseConfigurations.of(exercise.id()).isNotEmpty()) return LoadBasis.AS_RECORDED
        }
        set.loadBasis()?.let {
            return it.toBasis()
        }
        if (!ExerciseCatalog.recognises(exercise)) return LoadBasis.AS_RECORDED
        return unrecordedLoad[exercise.id()] ?: LoadBasis.AS_RECORDED
    }

    @JvmStatic
    fun effectiveCountBasis(
        exercise: StrengthExercise,
        set: StrengthSession.SetEntry,
    ): ExerciseConventions.Count? {
        set.countBasis()?.let {
            return it
        }
        if (!ExerciseCatalog.recognises(exercise)) return ExerciseConventions.Count.STANDARD
        return if (exercise.id() in unrecordedCountUnknown) null
        else ExerciseConventions.Count.STANDARD
    }

    private fun ExerciseConventions.Load.toBasis(): LoadBasis =
        when (this) {
            ExerciseConventions.Load.NONE -> LoadBasis.NONE
            ExerciseConventions.Load.TOTAL -> LoadBasis.TOTAL
            ExerciseConventions.Load.EACH_IMPLEMENT -> LoadBasis.EACH_IMPLEMENT
        }

    /** Facts for every set of [session], in recorded order. */
    @JvmStatic
    fun facts(session: StrengthSession): List<SetFact> {
        val out = ArrayList<SetFact>()
        val conditioning = ConditioningAnalytics.conditioningSets(session)
        for (block in session.exercises()) {
            val exercise = block.exercise()
            val counts = ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())
            var previous: SetFact? = null
            for ((index, set) in block.sets().withIndex()) {
                val effort = set.id() in conditioning
                val strength = counts && !effort
                val loadBasis = effectiveLoadBasis(exercise, set)
                val countBasis = effectiveCountBasis(exercise, set)
                val reps =
                    if (!exercise.measurement().usesReps() || countBasis == null) null
                    else
                        when (countBasis) {
                            ExerciseConventions.Count.STANDARD -> set.reps()
                            ExerciseConventions.Count.EACH_SIDE,
                            ExerciseConventions.Count.EACH_DIRECTION -> set.reps() * 2
                        }
                val load =
                    when (loadBasis) {
                        LoadBasis.TOTAL -> set.kilograms()
                        LoadBasis.EACH_IMPLEMENT ->
                            set.kilograms() *
                                implementsPerRepetition(exercise.id(), set.configuration())
                        else -> null
                    }
                val dropStage = set.dropSet() && !set.warmUp()
                val validStage =
                    !dropStage ||
                        previous != null &&
                            !previous.set.warmUp() &&
                            set.kilograms() > 0.0 &&
                            set.kilograms() < previous.set.kilograms() &&
                            loadBasis == previous.loadBasis &&
                            loadBasis != LoadBasis.AS_RECORDED &&
                            set.configuration() == previous.set.configuration()
                val fact =
                    SetFact(
                        exercise,
                        set,
                        session,
                        index,
                        working = strength && set.countsAsWorkingSet(),
                        dropStage = dropStage,
                        loadBasis = loadBasis,
                        countBasis = countBasis,
                        configuration =
                            ExerciseConfigurations.stored(exercise.id(), set.configuration()),
                        completedRepetitions = if (set.warmUp()) null else reps,
                        externalLoadKg =
                            if (
                                set.warmUp() ||
                                    load == null ||
                                    reps == null ||
                                    exercise.id() == "overhead-march"
                            )
                                null
                            else load * reps,
                        recordEligible =
                            // Bikes, ropes and the like have only the records of one exact
                            // distance or time (StrengthRecords.conditioning).
                            (counts ||
                                exercise.id() in CatalogueAdditions0311.conditioningOnly ||
                                ExerciseMeasurements.isMachine(exercise.id())) &&
                                !set.warmUp() &&
                                validStage &&
                                set.measures()?.assistance?.comparable() != false &&
                                !RopeEquipment.isSpecialistExercise(exercise.id()) &&
                                (ExerciseConfigurations.of(exercise.id()).isEmpty() ||
                                    ExerciseConfigurations.find(
                                        exercise.id(),
                                        set.configuration(),
                                    ) != null),
                        strength = strength,
                        conditioning = effort,
                    )
                out += fact
                previous = fact
            }
        }
        return out
    }
}
