package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.*

/** Date-free one-off intentions. Selection reuses the planner; no programme or actual is saved. */
object GymNowWorkouts {
    enum class Focus(private val displayTitle: String) {
        FULL_BODY("Full body workout"),
        UPPER("Upper body workout"),
        LOWER("Lower body workout");

        fun title(): String = displayTitle
    }

    enum class MuscleGroup(val label: String, private vararg val areas: BodyArea) {
        CHEST("Chest", BodyArea.CHEST),
        BACK("Back", BodyArea.UPPER_BACK, BodyArea.LATS),
        SHOULDERS("Shoulders", BodyArea.SHOULDERS),
        ARMS("Arms", BodyArea.BICEPS, BodyArea.TRICEPS, BodyArea.FOREARMS),
        LEGS(
            "Legs",
            BodyArea.QUADS,
            BodyArea.HAMSTRINGS,
            BodyArea.GLUTES,
            BodyArea.CALVES,
            BodyArea.LOWER_LEG,
            BodyArea.HIP_ADDUCTORS,
            BodyArea.HIP_FLEXORS,
        ),
        CORE("Core", BodyArea.TRUNK);

        fun matches(metadata: ExerciseMetadata): Boolean =
            areas.any { it in metadata.primaryAreas() }
    }

    data class Request
    @JvmOverloads
    constructor(
        private val minutes: Int,
        private var equipment: Set<String>?,
        private val focus: Focus?,
        private val goal: GymProgramme.Goal?,
        private val experience: GymProgramme.Experience?,
        private val priority: GymProgramme.Priority?,
        private val effort: GymProgramme.Effort?,
        private var muscleGroups: Set<MuscleGroup> = emptySet(),
        val variant: Int = 0,
        /** 0.41: what is really at the athlete's chosen place, instead of the chips. */
        val place: Set<Equipment>? = null,
        /** 0.41: muscles that get no main work today. */
        val spare: Set<BodyArea> = emptySet(),
    ) {
        init {
            require(!equipment.isNullOrEmpty()) {
                "Choose the equipment available, including bodyweight if appropriate."
            }
            require(
                focus != null &&
                    goal != null &&
                    experience != null &&
                    priority != null &&
                    effort != null
            ) {
                "Choose a focus, goal, experience, priority and effort scale."
            }
            require(equipment!!.all { it in GymProgramme.SUPPORTED_EQUIPMENT }) {
                "Choose equipment from the list."
            }
            equipment = Immutable.copySet(equipment!!)
            muscleGroups = Immutable.copySet(muscleGroups)
            require(variant >= 0)
            settings()
        }

        /** The same settings a programme uses, for one session. */
        fun settings() =
            StrengthProgramme.Settings(
                goal(),
                priority(),
                experience(),
                setOf(DayOfWeek.MONDAY),
                1,
                minutes,
                available(),
                TrainingWeek(spare = spare).takeIf { !it.isEmpty() },
            )

        fun available(): Set<Equipment> = place ?: capabilities(equipment())

        fun muscleGroups(): Set<MuscleGroup> = muscleGroups

        fun minutes(): Int = minutes

        fun equipment(): Set<String> = equipment!!

        fun focus(): Focus = focus!!

        fun goal(): GymProgramme.Goal = goal!!

        fun experience(): GymProgramme.Experience = experience!!

        fun priority(): GymProgramme.Priority = priority!!

        fun effort(): GymProgramme.Effort = effort!!

        override fun toString(): String =
            "Request[minutes=$minutes, equipment=$equipment, focus=$focus, goal=$goal, experience=$experience, priority=$priority, effort=$effort]"
    }

    data class Suggestion(
        private val definition: GymWorkoutDefinition?,
        private val explanation: String?,
        private var limitations: List<String>?,
        /** 0.34: why each exercise is there, by slot. Empty for an ordinary strength workout. */
        val reasons: Map<String, String> = emptyMap(),
    ) {
        init {
            if (definition == null) throw NullPointerException("one-off definition")
            require(explanation != null && explanation.trim { it <= ' ' }.isNotEmpty()) {
                "Explain the proposed one-off workout."
            }
            limitations = Immutable.copyList(limitations ?: throw NullPointerException())
        }

        fun definition(): GymWorkoutDefinition = definition!!

        fun explanation(): String = explanation!!

        fun limitations(): List<String> = limitations!!

        override fun toString(): String =
            "Suggestion[definition=$definition, explanation=$explanation, limitations=$limitations]"
    }

    @JvmStatic
    @JvmOverloads
    fun generate(
        workoutId: String?,
        createdAt: Instant?,
        request: Request,
        favourites: Set<String> = emptySet(),
        excluded: Set<String> = emptySet(),
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
        history: List<StrengthSession> = emptyList(),
    ): Suggestion {
        if (request.muscleGroups().isNotEmpty())
            return focusedWorkout(workoutId, createdAt, request, favourites, excluded, goals)
        val athlete =
            SessionComposer.Athlete(
                request.settings(),
                favourites,
                excluded,
                goals.forOneSession(),
                createdAt?.let {
                    LoadedBodyweight.earned(
                        history,
                        CalendarDates.atOffset(it, Offsets.ofTotalSeconds(0)),
                    )
                } ?: emptyMap(),
            )
        val template =
            when (request.focus()) {
                Focus.FULL_BODY -> "Full body"
                Focus.UPPER -> "Upper"
                Focus.LOWER -> "Lower"
            }
        // Asking for another version takes the week's next session of the same kind.
        val shape = SessionComposer.Shape(template, request.variant, request.variant)
        val goalNotes = mutableListOf<String>()
        val placements =
            athlete.goals
                .place(
                    listOf(
                        StrengthGoalPolicy.Shape(
                            ProgrammeSlots.template(
                                    template,
                                    athlete.settings,
                                    shape.ordinal,
                                    shape.lowerOrdinal,
                                )
                                .flatMap { it.roles }
                                .toSet(),
                            SessionComposer.lower(template),
                        )
                    ),
                    { id ->
                        id !in excluded &&
                            ExerciseMetadataCatalog.find(id)
                                ?.equipment()
                                ?.availableWith(athlete.settings.equipment()) == true
                    },
                    goalNotes,
                )
                .single()
                .filterNot { MuscleWishes.spared(it.exerciseId, request.spare) }
        val session = SessionComposer.compose(athlete, shape, placements = placements)
        val slots = session.slots(request.effort())
        val pull = session.lifts.any { it.pulling }
        val definition =
            GymWorkoutDefinition(workoutId, 1, createdAt, request.focus().title(), slots)
        val limitations = goalNotes.toMutableList()
        TrainingAims.note(request.goal())?.let(limitations::add)
        if (request.spare.isNotEmpty()) limitations.add(MuscleWishes.spareNote(request.spare))
        if (request.focus() != Focus.LOWER)
            Generation.pullingNote(athlete.settings, session.lifts)?.let(limitations::add)
                ?: if (!pull)
                    limitations.add(
                        "There is no room for a row or pull-up today. More time would add one."
                    )
                else Unit
        session.shortfall?.let(limitations::add)
        if (request.goal() == GymProgramme.Goal.POWER)
            limitations.add(
                "Power preparation uses the planner's controlled strength movements and movement-speed intent. It does not add Olympic lifts or maximal testing."
            )
        for (slot in slots) {
            val metadata = ExerciseMetadataCatalog.require(slot.exercise().id())
            if (!metadata.suitability().appropriateFor(request.experience()))
                limitations.add(
                    slot.exercise().name() +
                        " uses a more complex variation than your selected experience. Review its technique guide and choose another variation if preferred."
                )
        }
        var explanation =
            "One-off ${request.focus().title().lowercase()} for ${goalLabel(request.goal())}, using ${request.experience().name.lowercase()} experience and ${request.priority().name.lowercase().replace('_', ' ')} priority. Targets follow the gym planner's current rules. Choose manageable loads; no starting weight has been inferred. This does not change a programme."
        if (slots.any { it.exercise().id() in favourites })
            explanation +=
                " Suitable favourite exercises were preferred within the required movement roles."
        limitations.addAll(equipmentNotes(request, session.lifts, session.seconds))
        return Suggestion(definition, explanation, limitations)
    }

    /**
     * 0.28 PA26-003: what the selected Q-Rope or rowing machine contributed. A rower is never used
     * for strength working sets; when time remains it is offered as clearly optional easy rowing,
     * which is not part of the estimate. An unused Q-Rope is explained rather than silently
     * ignored.
     */
    internal fun equipmentNotes(request: Request, lifts: List<Lift>, seconds: Int): List<String> {
        val notes = mutableListOf<String>()
        val labels = request.equipment()
        if ("q-rope" in labels) {
            val used =
                lifts.any { lift ->
                    lift.metadata.equipment().alternatives().all { Equipment.Q_ROPE in it }
                }
            if (!used)
                notes.add(
                    if (request.experience() == GymProgramme.Experience.BEGINNER)
                        "Your Q-Rope is not used today: beginners get only its two standing arm exercises (hammer curl and triceps pressdown), and this session has no arm slot for them. The rope pulls, press and squat need more setup and coordination; swap one in from the exercise menu if you are confident with it."
                    else
                        "Your Q-Rope is not used today because no Q-Rope exercise matches this session's movements. Rope settings are logged without kg when you choose one."
                )
        }
        if ("rowing machine" in labels) {
            val remaining = request.minutes() - (seconds + 59) / 60
            notes.add(
                if (remaining >= 5)
                    "Optional, not included in the estimate: up to ${minOf(remaining, 15)} minutes of easy rowing as a cool-down if you have time. The rowing machine is used for conditioning, not strength sets, and does not count towards running distance."
                else
                    "The rowing machine is used only for conditioning, so it is not part of this strength session."
            )
        }
        return notes
    }

    private val armAreas = setOf(BodyArea.BICEPS, BodyArea.TRICEPS, BodyArea.FOREARMS)

    /**
     * 0.25 Part 8G (§11): an arms focus leads with direct biceps and triceps work, alternating the
     * two, before compound presses or pulls that only include the arms, and before grip work such
     * as carries and hangs, which train the forearms rather than the biceps or triceps.
     */
    private fun armsOrder(
        ranked: List<ExerciseMetadata>,
        favourites: Set<String>,
    ): List<ExerciseMetadata> {
        fun direct(area: BodyArea) =
            // [ranked] already puts favourites first, then the more demanding variations; among
            // the rest a loadable variation comes before a band-only one when both are available.
            ranked
                .filter { m -> area in m.primaryAreas() && m.primaryAreas().all { it in armAreas } }
                .sortedWith(
                    compareByDescending<ExerciseMetadata> { it.exerciseId() in favourites }
                        .thenByDescending {
                            ExerciseCatalog.definition(it.exerciseId())
                                ?.exercise()
                                ?.measurement()
                                ?.usesLoad() == true
                        }
                )
        val biceps = direct(BodyArea.BICEPS)
        val triceps = direct(BodyArea.TRICEPS).filter { it !in biceps }
        val interleaved = mutableListOf<ExerciseMetadata>()
        for (i in 0 until maxOf(biceps.size, triceps.size)) {
            biceps.getOrNull(i)?.let(interleaved::add)
            triceps.getOrNull(i)?.let(interleaved::add)
        }
        val compound =
            ranked.filter { m ->
                m !in interleaved &&
                    (BodyArea.BICEPS in m.primaryAreas() || BodyArea.TRICEPS in m.primaryAreas())
            }
        return interleaved + compound + ranked.filter { it !in interleaved && it !in compound }
    }

    private fun focusedWorkout(
        workoutId: String?,
        createdAt: Instant?,
        request: Request,
        favourites: Set<String>,
        excluded: Set<String>,
        goals: StrengthGoalPolicy,
    ): Suggestion {
        val selected = MuscleGroup.entries.filter { it in request.muscleGroups() }
        val equipment = request.available()
        val candidates =
            ExerciseCatalog.definitions().mapNotNull { definition ->
                val id = definition.exercise().id()
                val metadata = ExerciseMetadataCatalog.find(id) ?: return@mapNotNull null
                metadata.takeIf {
                    id !in excluded &&
                        ExerciseCatalog.legacyDuplicateOf(id) == null &&
                        !MuscleWishes.spared(id, request.spare) &&
                        (!ExerciseCatalog.excludedFromAutomaticGeneration(id) ||
                            TrainingAims.mobility(id, request.goal())) &&
                        metadata.equipment().availableWith(equipment) &&
                        metadata.suitability().appropriateFor(request.experience()) &&
                        Role.CONDITIONING !in metadata.roles() &&
                        Role.POWER !in metadata.roles()
                }
            }
        // 0.25 Part 8D (F25-16): rank by movement role rather than alphabetically. Within a group,
        // favourites come first, then more demanding compound work, and the list alternates
        // between movement roles so legs offer a squat, a hinge and a single-leg choice, and back
        // offers both a row and a vertical pull before any second variation of the same role.
        val slotsByGroup =
            selected.associateWith { group ->
                val ranked =
                    candidates
                        .filter(group::matches)
                        .sortedWith(
                            compareByDescending<ExerciseMetadata> { it.exerciseId() in favourites }
                                .thenByDescending { Role.PRIMARY_STRENGTH in it.roles() }
                                .thenByDescending {
                                    TrainingClassification.find(it.exerciseId())?.demand()
                                        ?: RecoveryDemand.LOW
                                }
                                .thenBy { it.exerciseId() }
                        )
                if (group == MuscleGroup.ARMS) armsOrder(ranked, favourites) else diversify(ranked)
            }
        val proposed = linkedSetOf<String>()
        val gained = mutableSetOf<MuscleGroup>()
        // 0.33: a goal exercise that trains a chosen muscle group comes first.
        val placements =
            goals
                .place(
                    listOf(StrengthGoalPolicy.Shape(emptySet(), null)),
                    { id ->
                        id !in excluded &&
                            ExerciseMetadataCatalog.find(id)?.let { metadata ->
                                metadata.equipment().availableWith(equipment) &&
                                    !MuscleWishes.spared(id, request.spare) &&
                                    selected.any { it.matches(metadata) }
                            } == true
                    },
                )
                .single()
        for (placement in placements) {
            proposed.add(placement.exerciseId)
            val metadata = ExerciseMetadataCatalog.require(placement.exerciseId)
            gained.addAll(selected.filter { it.matches(metadata) })
        }
        // Round-robin through the selected groups and fit the result once to the whole budget.
        repeat(ProgrammeTime.maxExercises(request.minutes())) { round ->
            for (group in selected) {
                val ordered = slotsByGroup.getValue(group)
                if (round == 0 && group in gained || ordered.isEmpty()) continue
                val window = minOf(ordered.size, 3)
                val first = request.variant % window
                val rotated =
                    ordered.take(window).let { it.drop(first) + it.take(first) } +
                        ordered.drop(window)
                val chosen = rotated.firstOrNull { it.exerciseId() !in proposed } ?: continue
                proposed.add(chosen.exerciseId())
                gained.addAll(selected.filter { it.matches(chosen) })
            }
        }
        require(proposed.isNotEmpty()) {
            "No exercise fits the selected muscle groups, equipment and experience."
        }
        val session =
            SessionComposer.fromIds(
                SessionComposer.Athlete(request.settings(), favourites, excluded, goals),
                proposed.toList(),
                placements,
                // Two exercises for each muscle come before their extra sets; more only fill time.
                placements.size + selected.size * 2,
            )
        val slots = session.slots(request.effort())
        val covered = slots.map { ExerciseMetadataCatalog.require(it.exercise().id()) }
        val missing = selected.filter { group -> covered.none(group::matches) }
        val limits =
            listOfNotNull(
                if (missing.isEmpty()) null
                else
                    "No main exercise for ${missing.joinToString { it.label }} fits this session. Try more time or equipment.",
                session.shortfall,
                TrainingAims.note(request.goal()),
                request.spare.takeIf { it.isNotEmpty() }?.let(MuscleWishes::spareNote),
            ) + equipmentNotes(request, session.lifts, session.seconds)
        return Suggestion(
            GymWorkoutDefinition(
                workoutId,
                1,
                createdAt,
                selected.joinToString(" + ") { it.label },
                slots,
            ),
            "Focus on ${selected.joinToString { it.label.lowercase() }} in one ${request.minutes()}-minute workout. The targets use your goal and experience. Choose a manageable load.",
            limits,
        )
    }

    /** Interleaves candidates by primary role, keeping each role's own order. */
    private fun diversify(ordered: List<ExerciseMetadata>): List<ExerciseMetadata> {
        val byRole = linkedMapOf<Role, ArrayDeque<ExerciseMetadata>>()
        for (metadata in ordered) byRole
            .getOrPut(metadata.primaryRole()) { ArrayDeque() }
            .add(metadata)
        val out = mutableListOf<ExerciseMetadata>()
        while (byRole.values.any { it.isNotEmpty() }) for (queue in byRole.values) queue
            .removeFirstOrNull()
            ?.let(out::add)
        return out
    }

    /**
     * Uses the same explicit equipment capabilities as live substitution. Broad labels ("full gym",
     * "machines") never imply specialist equipment such as an endless rope machine.
     */
    fun capabilities(labels: Set<String>): Set<Equipment> {
        // Named equipment requires its own selection when a broad capability would be ambiguous.
        val explicit = buildSet {
            if ("endless rope machine" in labels) add(Equipment.ENDLESS_ROPE_MACHINE)
            if ("q-rope" in labels) add(Equipment.Q_ROPE)
            if ("rowing machine" in labels) add(Equipment.ROWER)
        }
        if ("full gym" in labels)
            return Equipment.entries.filter { !it.specialist() && it != Equipment.ROWER }.toSet() +
                explicit
        return explicit +
            buildSet {
                for (label in labels) {
                    when (label) {
                        "barbell" -> add(Equipment.BARBELL)
                        "dumbbells" -> add(Equipment.DUMBBELLS)
                        "kettlebells" -> add(Equipment.KETTLEBELLS)
                        "squat rack" -> add(Equipment.SQUAT_RACK)
                        "bench" -> add(Equipment.BENCH)
                        "machines",
                        "cables" -> {
                            val group =
                                if (label == "machines") ExerciseMetadata.EquipmentGroup.MACHINES
                                else ExerciseMetadata.EquipmentGroup.CABLES
                            Equipment.entries.filterTo(this) {
                                it.group() == group && !it.specialist() && it != Equipment.ROWER
                            }
                        }
                        "pull-up bar" -> add(Equipment.PULL_UP_BAR)
                        "trap bar" -> add(Equipment.TRAP_BAR)
                        "sled" -> add(Equipment.SLED)
                        "resistance bands" -> add(Equipment.RESISTANCE_BAND)
                        "band anchor" -> add(Equipment.SECURE_BAND_ANCHOR)
                        "stable step" -> add(Equipment.STABLE_STEP)
                        "stable chair" -> add(Equipment.STABLE_CHAIR)
                        "adjustable bench" -> {
                            add(Equipment.BENCH)
                            add(Equipment.ADJUSTABLE_BENCH)
                        }
                        // A fixed bar at about hip height, such as one in a rack or a dip station.
                        "low bar" -> add(Equipment.SECURE_LOW_BAR)
                        "medicine ball" -> add(Equipment.MEDICINE_BALL)
                        "weight plate" -> add(Equipment.WEIGHT_PLATE)
                    }
                }
            }
    }

    fun alternatives(
        request: Request,
        definition: GymWorkoutDefinition,
        slot: GymWorkoutDefinition.Slot,
        excluded: Set<String>,
        favourites: Set<String>,
    ): List<ExerciseSubstitutionEngine.Suggestion> {
        val used = definition.slots().map { it.exercise().id() }.toSet()
        val original = ExerciseMetadataCatalog.find(slot.exercise().id()) ?: return emptyList()
        val groups = request.muscleGroups().filter { it.matches(original) }
        return ExerciseSubstitutionEngine.rank(
                ExerciseSubstitutionEngine.Context(
                    slot.exercise(),
                    request.goal(),
                    request.experience(),
                    request.available(),
                    excluded + used,
                    favourites,
                    emptySet(),
                    ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
                ),
                20,
            )
            .filter {
                val alternative = ExerciseMetadataCatalog.require(it.exercise().id())
                // 0.28 PA26-028: an alternative may change how the task is measured (for
                // example a loaded row to a band row) within the same task type; the engine
                // labels the change and the target carries no load across.
                groups.all { group -> group.matches(alternative) }
            }
            .take(6)
    }

    private fun goalLabel(goal: GymProgramme.Goal): String =
        when (goal) {
            GymProgramme.Goal.SUPPORT_RUNNING -> "running support"
            GymProgramme.Goal.STRENGTH -> "getting stronger"
            GymProgramme.Goal.MUSCLE -> "building muscle"
            GymProgramme.Goal.GENERAL -> "general strength and fitness"
            GymProgramme.Goal.POWER -> "power preparation"
            GymProgramme.Goal.ENDURANCE -> "muscular endurance"
            GymProgramme.Goal.MOBILITY -> "mobility"
            GymProgramme.Goal.BALANCE -> "balance and stability"
            GymProgramme.Goal.MAINTAIN -> "keeping your fitness"
            GymProgramme.Goal.SUPPORT_CLIMBING -> "climbing support"
            GymProgramme.Goal.SUPPORT_HYROX -> "HYROX support"
        }
}
