package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable

/** Original catalogue. Stable identities and definitions remain unchanged across platforms. */
object ExerciseCatalog {
    data class Definition(
        private val exercise: StrengthExercise,
        private val category: String,
        private val equipment: String,
        private val aliases: List<String>,
    ) {
        fun exercise(): StrengthExercise = exercise

        fun category(): String = category

        fun equipment(): String = equipment

        fun aliases(): List<String> = aliases

        override fun toString(): String =
            "Definition[exercise=$exercise, category=$category, equipment=$equipment, aliases=$aliases]"
    }

    private val definitions = build()

    @JvmStatic fun definitions(): List<Definition> = definitions

    @JvmStatic
    fun exercises(): List<StrengthExercise> = Immutable.copyList(definitions.map { it.exercise() })

    /** First definition per ID, built once: definition() is called for every logged set. */
    private val byId: Map<String, Definition> by lazy {
        val out = HashMap<String, Definition>()
        for (definition in definitions) {
            val id = definition.exercise().id()
            if (!out.containsKey(id)) out[id] = definition
        }
        out
    }

    /** Other names the exercise is found by, as people write them (0.41). */
    fun otherNames(id: String?): List<String> =
        (definition(id)?.aliases().orEmpty() + ExerciseOtherNames.of(id))
            .distinctBy(ExerciseWords::read)
            .filter {
                ExerciseWords.read(it) != ExerciseWords.read(definition(id)?.exercise()?.name())
            }

    @JvmStatic fun definition(id: String?): Definition? = if (id == null) null else byId[id]

    /**
     * Verified duplicates kept only so history, records, programmes and drafts still resolve. Each
     * maps to the identity offered for new work. Identities are never deleted or merged: records
     * stay with the identity they were recorded under.
     */
    private val legacyDuplicates =
        mapOf(
            "lunge" to "barbell-lunge",
            "forward-lunge" to "barbell-lunge",
            "dumbbell-lunge" to "reverse-lunge",
            "row" to "barbell-row",
            "calf-raise" to "standing-calf-raise",
        )

    /** The identity offered for new work instead of [id], or null when [id] is not hidden. */
    @JvmStatic fun legacyDuplicateOf(id: String?): String? = legacyDuplicates[id]

    /** [id] plus every hidden legacy ID whose history belongs to it (PA26-006). */
    @JvmStatic
    fun historyIdsOf(id: String): Set<String> =
        setOf(id) + legacyDuplicates.filterValues { it == id }.keys

    /**
     * Approved per-exercise analytics policy (0.24 Part 7C): false only for the explicit 7C
     * mobility, stretch and preparation IDs. Their sets are saved and shown in history but are
     * ignored by PBs, e1RM, strength volume, muscle workload, recovery load and target progression.
     * Every pre-0.24 ID counts exactly as before. Never recorded on stored snapshots.
     */
    @JvmStatic
    fun countsTowardsStrengthAnalytics(id: String?): Boolean =
        id !in MobilityCatalogue024.analyticsExcluded() &&
            id !in MobilityCatalogue025.analyticsExcluded() &&
            id !in PreparationCatalogue026.ids() &&
            id !in CatalogueAdditions0311.conditioningOnly &&
            // 0.35: running inside a workout is running.
            !org.racedaydreams.domain.hyrox.RunSegment.matches(id)

    /**
     * Exercises Gym Now and the programme generators never choose automatically: the 0.24 additions
     * and mobility entries that the issue #65 review ([GenerationReview], 0.25 Part 8D) retained.
     */
    @JvmStatic
    fun excludedFromAutomaticGeneration(id: String?): Boolean = GenerationReview.excluded(id)

    /**
     * Exercises offered for new selection. Hidden duplicates stay available when the person already
     * uses them (history, favourites or programme), so their own continuity is kept.
     */
    @JvmStatic
    fun selectable(
        exercises: List<StrengthExercise>,
        inUse: Collection<String> = emptySet(),
    ): List<StrengthExercise> =
        Immutable.copyList(
            exercises.filter { legacyDuplicateOf(it.id()) == null || it.id() in inUse }
        )

    /**
     * Earlier catalogue definitions still found in stored sessions, programmes and drafts. Only the
     * display name may differ from the current definition, except where [optionalLoadAdded] says
     * that an optional weight was added.
     */
    private val priorDefinitions =
        mapOf(
            "thruster" to
                listOf(
                    StrengthExercise(
                        "thruster",
                        "Thruster",
                        StrengthExercise.Region.FULL,
                        StrengthExercise.Mode.WEIGHTED,
                        false,
                        StrengthExercise.MeasurementProfile.LOAD_REPS,
                    )
                ),
            // Before 0.31.1 the ball's weight could not be entered.
            "medicine-ball-slam" to
                listOf(
                    StrengthExercise(
                        "medicine-ball-slam",
                        "Medicine-Ball Slam",
                        StrengthExercise.Region.FULL,
                        StrengthExercise.Mode.BODYWEIGHT,
                        false,
                        StrengthExercise.MeasurementProfile.REPS_ONLY,
                    )
                ),
        )

    /**
     * Repetition-only exercises that later gained an optional weight. A set without a weight means
     * exactly what an earlier set meant, so both share one repetition history.
     */
    private val optionalLoadAdded = setOf("medicine-ball-slam")

    @JvmStatic fun gainedOptionalLoad(id: String?): Boolean = id in optionalLoadAdded

    /** True when [exercise] is the current or an earlier definition of a catalogue identity. */
    @JvmStatic
    fun recognises(exercise: StrengthExercise?): Boolean {
        if (exercise == null) return false
        val current = definition(exercise.id()) ?: return false
        return current.exercise() == exercise ||
            priorDefinitions[exercise.id()].orEmpty().any { it == exercise } ||
            // 0.34: a cardio machine may be recorded by time, distance or calories.
            ExerciseMeasurements.isMachine(exercise.id()) &&
                exercise.measurement() in ExerciseMeasurements.profiles(exercise.id()) &&
                ExerciseMeasurements.recordedBy(current.exercise(), exercise.measurement()) ==
                    exercise
    }

    /**
     * Whether two stored definitions describe the same logged exercise. A catalogue rename keeps
     * the identity, so the earlier and current names compare equal; anything else must match
     * exactly, as before.
     */
    @JvmStatic
    fun sameDefinition(first: StrengthExercise?, second: StrengthExercise?): Boolean {
        if (first == null || second == null) return false
        if (first == second) return true
        return first.id() == second.id() &&
            recognises(first) &&
            recognises(second) &&
            first.region() == second.region() &&
            gainedOptionalLoad(first.id()) ||
            first.id() == second.id() &&
                recognises(first) &&
                recognises(second) &&
                first.region() == second.region() &&
                first.mode() == second.mode() &&
                first.estimateOneRepMax() == second.estimateOneRepMax() &&
                first.measurement() == second.measurement()
    }

    private fun add(
        out: MutableList<Definition>,
        id: String,
        name: String,
        category: String,
        equipment: String,
        region: StrengthExercise.Region,
        mode: StrengthExercise.Mode,
        profile: StrengthExercise.MeasurementProfile,
        estimate: Boolean,
        aliases: List<String>,
    ) {
        out.add(
            Definition(
                StrengthExercise(id, name, region, mode, estimate, profile),
                category,
                equipment,
                Immutable.copyList(aliases),
            )
        )
    }

    private fun build(): List<Definition> {
        val out = mutableListOf<Definition>()
        add(
            out,
            "back-squat",
            "Back Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "front-squat",
            "Front Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "high-bar-squat",
            "High-Bar Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "low-bar-squat",
            "Low-Bar Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "pause-squat",
            "Pause Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "box-squat",
            "Box Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "goblet-squat",
            "Goblet Squat",
            "Squat / quad",
            "dumbbells or kettlebell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "hack-squat",
            "Hack Squat",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "pendulum-squat",
            "Pendulum Squat",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "belt-squat",
            "Belt Squat",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "zercher-squat",
            "Zercher Squat",
            "Squat / quad",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "smith-machine-squat",
            "Smith Machine Squat",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "leg-press",
            "Leg Press",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "single-leg-press",
            "Single-Leg Press",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "leg-extension",
            "Leg Extension",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "sissy-squat",
            "Sissy Squat",
            "Squat / quad",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "deadlift",
            "Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("Conventional Deadlift"),
        )
        add(
            out,
            "sumo-deadlift",
            "Sumo Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "trap-bar-deadlift",
            "Trap-Bar Deadlift",
            "Hinge / posterior chain",
            "trap bar",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("Hex Bar Deadlift", "Hex Deadlift"),
        )
        add(
            out,
            "romanian-deadlift",
            "Romanian Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("RDL", "Romanian DL"),
        )
        add(
            out,
            "stiff-leg-deadlift",
            "Stiff-Leg Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "deficit-deadlift",
            "Deficit Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "rack-pull",
            "Rack Pull",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "block-pull",
            "Block Pull",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "snatch-grip-deadlift",
            "Snatch-Grip Deadlift",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "single-leg-rdl",
            "Single-Leg RDL",
            "Hinge / posterior chain",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "good-morning",
            "Good Morning",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "cable-pull-through",
            "Cable Pull-Through",
            "Hinge / posterior chain",
            "cables",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "hip-thrust",
            "Hip Thrust",
            "Hinge / posterior chain",
            "barbell or dumbbells / bench",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "barbell-glute-bridge",
            "Barbell Glute Bridge",
            "Hinge / posterior chain",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "forward-lunge",
            "Forward Lunge",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "reverse-lunge",
            "Reverse Lunge",
            "Unilateral",
            "dumbbells or kettlebells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Dumbbell Reverse Lunge", "Kettlebell Reverse Lunge", "Goblet Reverse Lunge"),
        )
        add(
            out,
            "walking-lunge",
            "Walking Lunge",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "barbell-lunge",
            "Barbell Lunge",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("Barbell Forward Lunge"),
        )
        add(
            out,
            "dumbbell-lunge",
            "Dumbbell Lunge",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "lateral-lunge",
            "Lateral Lunge",
            "Unilateral",
            "dumbbells or kettlebells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(
                "Dumbbell Lateral Lunge",
                "Kettlebell Lateral Lunge",
                "Goblet Lateral Lunge",
                "Side Lunge",
            ),
        )
        add(
            out,
            "curtsy-lunge",
            "Curtsy Lunge",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Dumbbell Curtsy Lunge"),
        )
        add(
            out,
            "deficit-reverse-lunge",
            "Deficit Reverse Lunge",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "split-squat",
            "Bulgarian Split Squat",
            "Unilateral",
            "barbell, dumbbells or kettlebells / bench",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(
                "BSS",
                "Bulgarian",
                "RFESS",
                "Rear-Foot Elevated Split Squat",
                "Kettlebell Bulgarian Split Squat",
            ),
        )
        add(
            out,
            "front-foot-elevated-split-squat",
            "Front-Foot Elevated Split Squat",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "step-up",
            "Step-Up",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Dumbbell Step Up", "Forward Step Up", "Weighted Step Up"),
        )
        add(
            out,
            "high-step-up",
            "High Step-Up",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Barbell Step Up", "High Box Step Up"),
        )
        add(
            out,
            "box-step-up",
            "Box Step-Up",
            "Unilateral",
            "dumbbells",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Weighted Box Step Up", "Dumbbell Box Step Up"),
        )
        add(
            out,
            "cossack-squat",
            "Cossack Squat",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "pistol-squat",
            "Pistol Squat",
            "Unilateral",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "lunge",
            "Lunge",
            "Unilateral",
            "barbell",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "lying-leg-curl",
            "Lying Leg Curl",
            "Hamstrings",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "seated-leg-curl",
            "Seated Leg Curl",
            "Hamstrings",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "standing-leg-curl",
            "Standing Leg Curl",
            "Hamstrings",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "nordic-hamstring-curl",
            "Nordic Hamstring Curl",
            "Hamstrings",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "glute-ham-raise",
            "Glute-Ham Raise",
            "Hamstrings",
            "glute-ham developer",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "swiss-ball-leg-curl",
            "Swiss-Ball Leg Curl",
            "Hamstrings",
            "exercise ball",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "sliding-leg-curl",
            "Sliding Leg Curl",
            "Hamstrings",
            "sliders",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "calf-raise",
            "Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "standing-calf-raise",
            "Standing Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "seated-calf-raise",
            "Seated Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "leg-press-calf-raise",
            "Leg Press Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "single-leg-calf-raise",
            "Single-Leg Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "donkey-calf-raise",
            "Donkey Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "tibialis-raise",
            "Tibialis Raise",
            "Calves / lower leg",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "bench-press",
            "Bench Press",
            "Chest",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("Barbell Bench Press"),
        )
        add(
            out,
            "close-grip-bench-press",
            "Close-Grip Bench Press",
            "Chest",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "wide-grip-bench-press",
            "Wide-Grip Bench Press",
            "Chest",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "incline-bench-press",
            "Incline Bench Press",
            "Chest",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("Incline Barbell Bench Press"),
        )
        add(
            out,
            "decline-bench-press",
            "Decline Bench Press",
            "Chest",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-bench-press",
            "Dumbbell Bench Press",
            "Chest",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "incline-dumbbell-press",
            "Incline Dumbbell Press",
            "Chest",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Incline DB Press"),
        )
        add(
            out,
            "decline-dumbbell-press",
            "Decline Dumbbell Press",
            "Chest",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "machine-chest-press",
            "Machine Chest Press",
            "Chest",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "smith-machine-bench-press",
            "Smith Machine Bench Press",
            "Chest",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "push-up",
            "Push-Up",
            "Chest",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Press Up", "Pushup", "Standard Push Up", "Regular Push Up"),
        )
        add(
            out,
            "weighted-push-up",
            "Weighted Push-Up",
            "Chest",
            "weighted vest",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED_BODYWEIGHT,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dip",
            "Dip",
            "Chest",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "weighted-dip",
            "Weighted Dip",
            "Chest",
            "dip belt and parallel bars",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED_BODYWEIGHT,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "cable-fly",
            "Cable Fly",
            "Chest",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "pec-deck",
            "Pec Deck",
            "Chest",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-fly",
            "Dumbbell Fly",
            "Chest",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "row",
            "Row",
            "Back",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "barbell-row",
            "Barbell Row",
            "Back",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf(),
        )
        add(
            out,
            "pendlay-row",
            "Pendlay Row",
            "Back",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-row",
            "Dumbbell Row",
            "Back",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "chest-supported-row",
            "Chest-Supported Row",
            "Back",
            // 0.24 Part 7D (F24-26): the guide and artwork show dumbbells on an incline bench.
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "t-bar-row",
            "T-Bar Row",
            "Back",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "machine-row",
            "Machine Row",
            "Back",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "seated-cable-row",
            "Seated Cable Row",
            "Back",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "meadows-row",
            "Meadows Row",
            "Back",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "inverted-row",
            "Inverted Row",
            "Back",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "pull-up",
            "Pull-Up",
            "Back",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "weighted-pull-up",
            "Weighted Pull-Up",
            "Back",
            "dip belt and pull-up bar",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED_BODYWEIGHT,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "chin-up",
            "Chin-Up",
            "Back",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "weighted-chin-up",
            "Weighted Chin-Up",
            "Back",
            "dip belt and pull-up bar",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED_BODYWEIGHT,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "neutral-grip-pull-up",
            "Neutral-Grip Pull-Up",
            "Back",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "lat-pulldown",
            "Lat Pulldown",
            "Back",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Pulldown"),
        )
        add(
            out,
            "close-grip-pulldown",
            "Close-Grip Pulldown",
            "Back",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "straight-arm-pulldown",
            "Straight-Arm Pulldown",
            "Back",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "face-pull",
            "Face Pull",
            "Back",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "overhead-press",
            "Overhead Press",
            "Shoulders",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            true,
            listOf("OHP", "Military Press"),
        )
        add(
            out,
            "push-press",
            "Push Press",
            "Shoulders",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "seated-barbell-press",
            "Seated Barbell Press",
            "Shoulders",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-shoulder-press",
            "Dumbbell Shoulder Press",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "arnold-press",
            "Arnold Press",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "machine-shoulder-press",
            "Machine Shoulder Press",
            "Shoulders",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "landmine-press",
            "Landmine Press",
            "Shoulders",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "lateral-raise",
            "Lateral Raise",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "cable-lateral-raise",
            "Cable Lateral Raise",
            "Shoulders",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "front-raise",
            "Front Raise",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "rear-delt-fly",
            "Rear-Delt Fly",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(
                "Bent-Over Rear Delt Fly",
                "Reverse Fly",
                "Rear Delt Raise",
                "Seated Rear Delt Fly",
                "Seated Reverse Fly",
            ),
        )
        add(
            out,
            "reverse-pec-deck",
            "Reverse Pec Deck",
            "Shoulders",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Rear Delt Machine Fly", "Reverse Fly Machine"),
        )
        add(
            out,
            "upright-row",
            "Upright Row",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "barbell-curl",
            "Barbell Curl",
            "Biceps",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "ez-bar-curl",
            "EZ-Bar Curl",
            "Biceps",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-curl",
            "Dumbbell Curl",
            "Biceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Dumbbell Bicep Curl", "Dumbbell Biceps Curl", "DB Curl", "Supinated Curl"),
        )
        add(
            out,
            "hammer-curl",
            "Hammer Curl",
            "Biceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Neutral Grip Curl", "Dumbbell Hammer Curl"),
        )
        add(
            out,
            "incline-dumbbell-curl",
            "Incline Dumbbell Curl",
            "Biceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Incline Bicep Curl", "Incline DB Curl"),
        )
        add(
            out,
            "preacher-curl",
            "Preacher Curl",
            "Biceps",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "cable-curl",
            "Cable Curl",
            "Biceps",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "concentration-curl",
            "Concentration Curl",
            "Biceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "spider-curl",
            "Spider Curl",
            "Biceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "triceps-pressdown",
            "Triceps Pressdown",
            "Triceps",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Pushdown", "Tricep pushdown"),
        )
        add(
            out,
            "rope-pressdown",
            "Rope Pressdown",
            "Triceps",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "overhead-cable-extension",
            "Overhead Cable Extension",
            "Triceps",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "skull-crusher",
            "Skull Crusher",
            "Triceps",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-overhead-extension",
            "Dumbbell Overhead Extension",
            "Triceps",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "bench-dip",
            "Bench Dip",
            "Triceps",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "jm-press",
            "JM Press",
            "Triceps",
            "barbell",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "power-clean",
            "Power Clean",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "clean",
            "Clean",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "hang-clean",
            "Hang Clean",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "clean-jerk",
            "Clean & Jerk",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "power-snatch",
            "Power Snatch",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "snatch",
            "Snatch",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "hang-snatch",
            "Hang Snatch",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "high-pull",
            "High Pull",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "push-jerk",
            "Push Jerk",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "split-jerk",
            "Split Jerk",
            "Power",
            "barbell",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "kettlebell-swing",
            "Kettlebell Swing",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "american-kettlebell-swing",
            "American Kettlebell Swing",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "kettlebell-clean",
            "Kettlebell Clean",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "kettlebell-snatch",
            "Kettlebell Snatch",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "kettlebell-goblet-squat",
            "Kettlebell Goblet Squat",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "thruster",
            "Dumbbell Thruster",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Thruster", "DB Thruster"),
        )
        add(
            out,
            "wall-ball",
            "Wall Ball",
            "Functional",
            "medicine ball",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "devil-press",
            "Devil Press",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-snatch",
            "Dumbbell Snatch",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "dumbbell-clean-jerk",
            "Dumbbell Clean & Jerk",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "farmers-carry",
            "Farmer’s Carry",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf("Farmer's Carry"),
        )
        add(
            out,
            "suitcase-carry",
            "Suitcase Carry",
            "Functional",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf(),
        )
        add(
            out,
            "front-rack-carry",
            "Front Rack Carry",
            "Functional",
            "kettlebells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf(),
        )
        add(
            out,
            "sled-push",
            "Sled Push",
            "Functional",
            "sled",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf(),
        )
        add(
            out,
            "sled-pull",
            "Sled Pull",
            "Functional",
            "sled",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf(),
        )
        add(
            out,
            "sandbag-carry",
            "Sandbag Carry",
            "Functional",
            "sandbag",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf(),
        )
        add(
            out,
            "sandbag-clean",
            "Sandbag Clean",
            "Functional",
            "sandbag",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "plank",
            "Plank",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf("Front Plank", "Forearm Plank", "Low Plank"),
        )
        add(
            out,
            "weighted-plank",
            "Weighted Plank",
            "Core",
            "weight plate or weighted vest",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DURATION,
            false,
            listOf("Weighted Vest Plank", "Plate-Loaded Plank"),
        )
        add(
            out,
            "side-plank",
            "Side Plank",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf(),
        )
        add(
            out,
            "weighted-side-plank",
            "Weighted Side Plank",
            "Core",
            "weight plate",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DURATION,
            false,
            listOf(),
        )
        add(
            out,
            "dead-bug",
            "Dead Bug",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "bird-dog",
            "Bird Dog",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "hanging-knee-raise",
            "Hanging Knee Raise",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "hanging-leg-raise",
            "Hanging Leg Raise",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "toes-to-bar",
            "Toes-to-Bar",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "ab-wheel",
            "Ab Wheel",
            "Core",
            "ab wheel",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "cable-crunch",
            "Cable Crunch",
            "Core",
            "cables",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "pallof-press",
            "Pallof Press",
            "Core",
            "cables",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "russian-twist",
            "Russian Twist",
            "Core",
            "medicine ball",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "weighted-sit-up",
            "Weighted Sit-Up",
            "Core",
            "weight plate",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED_BODYWEIGHT,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf(),
        )
        add(
            out,
            "ghd-sit-up",
            "GHD Sit-Up",
            "Core",
            "glute-ham developer",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "dead-hang",
            "Dead Hang",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf(),
        )
        add(
            out,
            "wall-sit",
            "Wall Sit",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf("Wall Squat Hold", "Isometric Wall Squat"),
        )
        add(
            out,
            "weighted-wall-sit",
            "Weighted Wall Sit",
            "Core",
            "weight plate, weighted vest or dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DURATION,
            false,
            listOf("Plate Wall Sit", "Weighted Vest Wall Sit"),
        )
        add(
            out,
            "bodyweight-squat",
            "Bodyweight Squat",
            "Squat / quad",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Air Squat", "Free Squat", "Unweighted Squat"),
        )
        add(
            out,
            "reverse-lunge-bodyweight",
            "Bodyweight Reverse Lunge",
            "Unilateral",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "glute-bridge",
            "Glute Bridge",
            "Hinge / posterior chain",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "single-leg-calf-raise-bodyweight",
            "Bodyweight Single-Leg Calf Raise",
            "Calves / lower leg",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(),
        )
        add(
            out,
            "hip-abductor-machine",
            "Hip Abductor Machine",
            "Hips / glutes",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Seated Hip Abduction", "Outer Thigh Machine"),
        )
        add(
            out,
            "hip-adductor-machine",
            "Hip Adductor Machine",
            "Hips / inner thigh",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Seated Hip Adduction", "Inner Thigh Machine"),
        )
        add(
            out,
            "wall-push-up",
            "Wall Push-Up",
            "Chest",
            "wall",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Wall Press-Up"),
        )
        add(
            out,
            "knee-push-up",
            "Knee Push-Up",
            "Chest",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Kneeling Push-Up", "Knee Press-Up"),
        )
        add(
            out,
            "side-lying-hip-abduction",
            "Side-Lying Hip Abduction",
            "Hips / glutes",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Side-Lying Leg Raise"),
        )
        add(
            out,
            "chair-sit-to-stand",
            "Chair Sit-to-Stand",
            "Squat / quad",
            "chair",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Sit to Stand", "Chair Squat"),
        )
        add(
            out,
            "cable-hip-abduction",
            "Cable Hip Abduction",
            "Hips / glutes",
            "cables",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Standing Cable Hip Abduction"),
        )
        add(
            out,
            "cable-hip-adduction",
            "Cable Hip Adduction",
            "Hips / inner thigh",
            "cables",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Standing Cable Hip Adduction"),
        )
        add(
            out,
            "cable-glute-kickback",
            "Cable Glute Kickback",
            "Hips / glutes",
            "cables",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Standing Cable Hip Extension"),
        )
        add(
            out,
            "seated-dumbbell-calf-raise",
            "Seated Dumbbell Calf Raise",
            "Calves / lower leg",
            "dumbbells / bench / step",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Dumbbell Soleus Raise"),
        )
        add(
            out,
            "bear-plank",
            "Bear Plank",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf("Bear Hold", "Hovering Tabletop"),
        )
        add(
            out,
            "scapular-push-up",
            "Scapular Push-Up",
            "Shoulders",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Scapula Push-Up", "Straight-Arm Scapular Press-Up"),
        )
        add(
            out,
            "copenhagen-plank-short-lever",
            "Copenhagen Plank (Short Lever)",
            "Hips / inner thigh",
            "bench",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf("Knee-Supported Copenhagen Plank"),
        )
        add(
            out,
            "copenhagen-plank-long-lever",
            "Copenhagen Plank (Long Lever)",
            "Hips / inner thigh",
            "bench",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DURATION,
            false,
            listOf("Ankle-Supported Copenhagen Plank"),
        )
        add(
            out,
            "dead-bug-heel-tap",
            "Dead Bug Heel Tap",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Bent-Knee Dead Bug", "Supine Heel Tap"),
        )
        add(
            out,
            "single-leg-glute-bridge",
            "Single-Leg Glute Bridge",
            "Hinge / posterior chain",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("One-Leg Glute Bridge"),
        )
        add(
            out,
            "standing-pallof-hold",
            "Standing Pallof Hold",
            "Core",
            "cables",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DURATION,
            false,
            listOf("Cable Anti-Rotation Hold", "Pallof Press Hold"),
        )
        add(
            out,
            "overhead-dumbbell-carry",
            "Overhead Dumbbell Carry",
            "Loaded carries",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf("Two-Arm Overhead Carry"),
        )
        add(
            out,
            "side-lying-hip-adduction",
            "Side-Lying Hip Adduction",
            "Hips / inner thigh",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Side-Lying Inner Thigh Raise"),
        )
        add(
            out,
            "scapular-pull-up",
            "Scapular Pull-Up",
            "Back",
            "pull-up bar",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Straight-Arm Scapular Pull-Up"),
        )
        add(
            out,
            "prone-y-raise",
            "Prone Y Raise",
            "Shoulders",
            "bodyweight",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Floor Y Raise"),
        )
        add(
            out,
            "cable-external-rotation",
            "Cable External Rotation",
            "Shoulders",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Standing Cable External Rotation"),
        )
        add(
            out,
            "smith-romanian-deadlift",
            "Smith Romanian Deadlift",
            "Hinge / posterior chain",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Smith RDL"),
        )
        add(
            out,
            "smith-split-squat",
            "Smith Split Squat",
            "Unilateral",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Smith Stationary Lunge"),
        )
        add(
            out,
            "smith-incline-bench-press",
            "Smith Incline Bench Press",
            "Chest",
            "machines",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Incline Smith Press"),
        )
        add(
            out,
            "smith-standing-calf-raise",
            "Smith Standing Calf Raise",
            "Calves / lower leg",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Smith Calf Raise"),
        )
        add(
            out,
            "dumbbell-floor-press",
            "Dumbbell Floor Press",
            "Chest",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("DB Floor Press"),
        )
        add(
            out,
            "kettlebell-floor-press",
            "Kettlebell Floor Press",
            "Chest",
            "kettlebells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Two-Arm Kettlebell Floor Press"),
        )
        add(
            out,
            "single-leg-hip-thrust",
            "Single-Leg Hip Thrust",
            "Hinge / posterior chain",
            "bench",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Unweighted Single-Leg Hip Thrust"),
        )
        add(
            out,
            "lateral-step-down",
            "Lateral Step-Down",
            "Unilateral",
            "stable step",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Side Step-Down", "Eccentric Lateral Step Down", "Single Leg Lateral Step Down"),
        )
        add(
            out,
            "plank-shoulder-tap",
            "Plank Shoulder Tap",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("High Plank Shoulder Tap", "Plank Taps", "Alternating Plank Tap"),
        )
        add(
            out,
            "side-plank-hip-lift",
            "Side Plank Hip Lift",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Side Plank Hip Raise"),
        )
        add(
            out,
            "single-arm-overhead-carry",
            "Single-Arm Overhead Carry",
            "Loaded carries",
            "dumbbells",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_DISTANCE,
            false,
            listOf("Waiter Carry", "One-Arm Overhead Carry"),
        )
        add(
            out,
            "single-leg-seated-leg-curl",
            "Single-Leg Seated Leg Curl",
            "Hamstrings",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Unilateral Seated Leg Curl"),
        )
        add(
            out,
            "single-leg-leg-extension",
            "Single-Leg Leg Extension",
            "Squat / quad",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Unilateral Leg Extension"),
        )
        add(
            out,
            "reverse-hyperextension",
            "Reverse Hyperextension",
            "Hinge / posterior chain",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Reverse Hyper"),
        )
        add(
            out,
            "supported-single-leg-squat",
            "Supported Single-Leg Squat",
            "Squat / quad",
            "squat rack or suspension trainer",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf(
                "Supported Pistol Squat",
                "Assisted Pistol Squat",
                "Suspension-Assisted Pistol Squat",
                "TRX Pistol Squat",
            ),
        )
        add(
            out,
            "supported-hip-airplane",
            "Supported Hip Airplane",
            "Hips / glutes",
            "squat rack",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Assisted Hip Airplane"),
        )
        add(
            out,
            "reverse-nordic",
            "Reverse Nordic Curl",
            "Squat / quad",
            "bodyweight",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Reverse Nordic", "Kneeling Backward Lean"),
        )
        add(
            out,
            "bear-crawl",
            "Bear Crawl",
            "Core",
            "bodyweight",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.DISTANCE,
            false,
            listOf("Low Bear Crawl"),
        )
        add(
            out,
            "glute-kickback-machine",
            "Glute Kickback Machine",
            "Hips / glutes",
            "machines",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Machine Hip Extension"),
        )
        add(
            out,
            "back-extension-forty-five-degree",
            "45-Degree Back Extension",
            "Hinge / posterior chain",
            "back-extension bench",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("45 Degree Back Extension", "Roman Chair Hip Extension"),
        )
        add(
            out,
            "incline-push-up",
            "Incline Push-Up",
            "Chest",
            "bench",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.BODYWEIGHT,
            StrengthExercise.MeasurementProfile.REPS_ONLY,
            false,
            listOf("Hands-Elevated Push-Up", "Incline Press-Up"),
        )
        add(
            out,
            "cable-y-raise",
            "Cable Y Raise",
            "Shoulders",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Single-Arm Cable Y Raise"),
        )
        add(
            out,
            "side-lying-dumbbell-external-rotation",
            "Side-Lying Dumbbell External Rotation",
            "Shoulders",
            "dumbbells",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Side-Lying Shoulder External Rotation"),
        )
        add(
            out,
            "cable-internal-rotation",
            "Cable Internal Rotation",
            "Shoulders",
            "cables",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
            false,
            listOf("Standing Cable Internal Rotation"),
        )
        out.addAll(FocusedCatalogueAdditions.entries.map { it.definition })
        out.addAll(CatalogueAdditions024.entries.map { it.definition })
        out.addAll(MobilityCatalogue024.entries.map { it.definition })
        out.addAll(MobilityCatalogue025.entries.map { it.definition })
        out.addAll(CatalogueAdditions025.entries.map { it.definition })
        out.addAll(PreparationCatalogue026.entries.map { it.definition })
        out.addAll(CatalogueAdditions0311.entries.map { it.definition })
        out.addAll(CatalogueAdditions043.entries.map { it.definition })
        for ((id, names) in CatalogueAdditions0311.extraAliases) {
            val index = out.indexOfFirst { it.exercise().id() == id }
            val found = out[index]
            out[index] =
                Definition(
                    found.exercise(),
                    found.category(),
                    found.equipment(),
                    Immutable.copyList(found.aliases() + names),
                )
        }
        val ids = mutableSetOf<String>()
        for (definition in out) check(ids.add(definition.exercise().id())) {
            "Duplicate exercise identity"
        }
        return Immutable.copyList(out)
    }
}
