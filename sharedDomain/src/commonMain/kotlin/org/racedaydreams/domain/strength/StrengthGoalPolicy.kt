package org.racedaydreams.domain.strength

import kotlin.math.ceil
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.*

/**
 * 0.33: how active goals shape generated strength work. The programme generator and Gym Now use
 * this one object, so a goal means the same everywhere. [NONE] changes nothing at all.
 *
 * A goal decides three things only: which sessions practise the target exercise, the count, time,
 * effort and rest of those sets, and which of the already suitable extras come first. It never adds
 * a maximal attempt, an exact weight, a longer session or an exercise the athlete cannot equip.
 */
class StrengthGoalPolicy
private constructor(
    /** Active goals, main goal first. */
    val goals: List<StrengthGoal>,
    /** Best recent comparable count or seconds by goal, for submaximal targets. */
    private val recentBest: Map<String, Int>,
    /** A one-off workout: every fitting target goes into the first session that can hold it. */
    private val oneSession: Boolean = false,
    /** 0.41: what the programme itself asks for, beside any goal. */
    private val wished: Set<BodyArea> = emptySet(),
    private val aim: GymProgramme.Goal? = null,
) {
    /** The first weekly session is closest to the goal; the second builds towards it. */
    enum class Emphasis {
        SPECIFIC,
        BUILDING,
    }

    data class Placement(
        val goalId: String,
        val exerciseId: String,
        val emphasis: Emphasis,
        val primary: Boolean,
    )

    /** What a planned session can hold. [lower] is null for a full-body session. */
    data class Shape(val roles: Set<Role>, val lower: Boolean?)

    data class Dose(
        val minimumReps: Int?,
        val maximumReps: Int?,
        val seconds: Int?,
        val minimumRpe: Int,
        val maximumRpe: Int,
        val restSeconds: Int,
    )

    enum class Purpose(val label: String) {
        TARGET("Goal exercise"),
        SUPPORTING("Supports your goal"),
        BALANCE("Keeps training balanced"),
    }

    fun forOneSession() = StrengthGoalPolicy(goals, recentBest, true)

    /** 0.41: with the muscles and the aim of [settings], for arranging one session. */
    internal fun wishing(settings: StrengthProgramme.Settings): StrengthGoalPolicy {
        val areas = MuscleWishes.emphasis(settings.favour())
        val aim =
            settings.goal().takeIf {
                it == GymProgramme.Goal.SUPPORT_CLIMBING || it == GymProgramme.Goal.SUPPORT_HYROX
            }
        return if (areas.isEmpty() && aim == null) this
        else StrengthGoalPolicy(goals, recentBest, oneSession, areas, aim)
    }

    val isEmpty: Boolean
        get() = goals.isEmpty()

    private val leading: StrengthGoalKind?
        get() = goals.firstOrNull()?.kind

    /** Fewer sets, same effort: enough to hold strength (see the 17A research table). */
    val maintenance: Boolean
        get() = leading == StrengthGoalKind.MAINTENANCE

    private val climbing: Boolean
        get() =
            aim == GymProgramme.Goal.SUPPORT_CLIMBING ||
                goals.any { it.kind == StrengthGoalKind.BOULDERING_SUPPORT }

    private val running: Boolean
        get() = goals.any { it.kind == StrengthGoalKind.RUNNING_SUPPORT }

    /** Muscles the athlete asked to favour. */
    val muscles: Set<BodyArea> =
        goals.flatMap { (it.target as? StrengthGoalTarget.Muscles)?.areas ?: emptySet() }.toSet() +
            wished

    private val targetAreas: Set<BodyArea> =
        goals
            .mapNotNull { goal -> goal.exerciseId?.let { ExerciseMetadataCatalog.find(it) } }
            .flatMap { it.primaryAreas() }
            .toSet()

    /**
     * Which session practises which target. The main goal gets two sessions a week when there are
     * two or more, spaced apart; other goals get one. Unsuitable targets are left out and [notes]
     * says so. A session takes at most [MAX_TARGETS] targets.
     */
    fun place(
        sessions: List<Shape>,
        available: (String) -> Boolean,
        notes: MutableCollection<String> = mutableListOf(),
    ): List<List<Placement>> {
        val out = sessions.map { mutableListOf<Placement>() }
        for (goal in goals) {
            val id = goal.exerciseId ?: continue
            val name = ExerciseCatalog.definition(id)?.exercise()?.name()
            if (name == null) {
                notes +=
                    "A goal uses your own exercise, which generated workouts cannot plan. Add it to a workout yourself."
                continue
            }
            if (!available(id)) {
                notes +=
                    "$name is your goal, but it does not fit this equipment or is excluded, so it is not planned. Nothing else counts towards that goal."
                continue
            }
            val fitting = candidates(id, sessions).filter { out[it].size < MAX_TARGETS }
            if (fitting.isEmpty()) {
                notes += "There is no room for $name this week. Your main goal comes first."
                continue
            }
            val primary = goal.priority == StrengthGoal.Priority.PRIMARY
            val chosen =
                if (oneSession) listOf(fitting.first())
                else if (primary)
                    listOf(fitting.first(), fitting[minOf(2, fitting.lastIndex)]).distinct()
                else listOf(fitting.minWith(compareBy({ out[it].size }, { -it })))
            chosen.forEachIndexed { order, session ->
                out[session] +=
                    Placement(
                        goal.id,
                        id,
                        if (order == 0) Emphasis.SPECIFIC else Emphasis.BUILDING,
                        primary,
                    )
            }
        }
        return out
    }

    /**
     * The placement for [exerciseId] in a session. A goal exercise that a session also has by its
     * usual choice builds towards the goal there, rather than following a third, unrelated range.
     */
    fun placed(exerciseId: String, placements: List<Placement>): Placement? =
        placements.firstOrNull { it.exerciseId == exerciseId }
            ?: goals
                .firstOrNull { it.exerciseId == exerciseId }
                ?.let {
                    Placement(
                        it.id,
                        exerciseId,
                        Emphasis.BUILDING,
                        it.priority == StrengthGoal.Priority.PRIMARY,
                    )
                }

    private fun candidates(id: String, sessions: List<Shape>): List<Int> {
        val metadata = ExerciseMetadataCatalog.find(id) ?: return emptyList()
        val lower = lowerBody(id)
        val exact =
            sessions.indices.filter {
                sessions[it].lower == null || metadata.primaryRole() in sessions[it].roles
            }
        return exact.ifEmpty { sessions.indices.filter { sessions[it].lower == lower } }
    }

    /**
     * Puts today's targets into an ordered session. Each takes the place of the exercise that
     * trained the same movement, so the session does not grow. Loaded targets go first, while the
     * athlete is fresh; small ones follow the main lifts. Extras that train the same muscles come
     * before the other extras.
     */
    fun arrange(
        ids: List<String>,
        placements: List<Placement>,
        lower: Boolean? = null,
        direct: (BodyArea) -> String? = { null },
    ): List<String> {
        if (isEmpty && wished.isEmpty() && aim == null) return ids
        var rest = ids.distinct()
        if (climbing) rest = forClimbing(rest)
        val (extras, mains) = rest.partition(ProgrammeTime::accessory)
        val out = (mains + extras.sortedBy { if (supports(it)) 0 else 1 }).toMutableList()
        var heavy = 0
        for (placement in placements) {
            val role = ExerciseMetadataCatalog.require(placement.exerciseId).primaryRole()
            val targets = placements.map { it.exerciseId }
            val replaced =
                out.indexOf(placement.exerciseId).takeIf { it >= 0 }
                    ?: out.indexOfFirst {
                        it !in targets && ExerciseMetadataCatalog.require(it).primaryRole() == role
                    }
            if (replaced >= 0) out.removeAt(replaced)
            if (ProgrammeTime.accessory(placement.exerciseId))
                out.add(minOf(maxOf(2, heavy), out.size), placement.exerciseId)
            else out.add(heavy++, placement.exerciseId)
        }
        // A chosen muscle no exercise here trains directly gets one, after the main lifts.
        var added = 0
        for (area in muscles.sorted()) {
            if (added >= MAX_TARGETS || lower != null && lower != (area in lowerAreas)) continue
            // Only the opening exercises are certain to fit the time, so only they count as cover.
            val opening = out.take(MAIN_LIFTS + added)
            if (opening.any { area in ExerciseMetadataCatalog.require(it).primaryAreas() }) continue
            val id = direct(area) ?: continue
            out.remove(id)
            out.add(minOf(MAIN_LIFTS + added++, out.size), id)
        }
        return out.distinct()
    }

    /**
     * Climbing already trains pulling, grip and the elbow flexors, so grip and biceps extras are
     * left out and one pull a session is enough. The first pull always stays.
     */
    private fun forClimbing(ids: List<String>): List<String> {
        var pulls = 0
        return ids.filter {
                val metadata = ExerciseMetadataCatalog.require(it)
                when (metadata.primaryRole()) {
                    Role.CARRY,
                    Role.GRIP -> false
                    Role.ISOLATION -> BodyArea.BICEPS !in metadata.primaryAreas()
                    Role.HORIZONTAL_PULL,
                    Role.VERTICAL_PULL -> pulls++ == 0
                    else -> true
                }
            }
            .ifEmpty { ids }
    }

    private fun supports(id: String): Boolean {
        val metadata = ExerciseMetadataCatalog.find(id) ?: return false
        val areas = metadata.primaryAreas()
        return areas.any { it in muscles || it in targetAreas } ||
            climbing && metadata.primaryRole() in climbingRoles ||
            running && metadata.primaryRole() in runningRoles
    }

    /** Why an exercise is in a workout, worked out when shown and never stored. */
    fun purpose(exerciseId: String): Purpose =
        when {
            goals.any { it.exerciseId == exerciseId } -> Purpose.TARGET
            supports(exerciseId) -> Purpose.SUPPORTING
            else -> Purpose.BALANCE
        }

    /**
     * Count or time, effort and rest for a target. Effort never passes [maximumRpe], the builder's
     * own limit, so a goal cannot make training harder than the athlete's experience and running
     * allow.
     */
    fun dose(
        placement: Placement,
        beginner: Boolean,
        phase: StrengthProgramme.Phase?,
        minimumRpe: Int,
        maximumRpe: Int,
    ): Dose? {
        val goal = goals.firstOrNull { it.id == placement.goalId } ?: return null
        val target = goal.target as? StrengthGoalTarget.Performance ?: return null
        val specific = placement.emphasis == Emphasis.SPECIFIC
        val best = recentBest[goal.id]
        fun dose(low: Int, high: Int, rest: Int) =
            Dose(low, maxOf(low, high), null, minimumRpe, maximumRpe, rest)
        target.seconds?.let { seconds ->
            // Holds are practised short of the limit: about six tenths of the best recent one.
            val goalSeconds = seconds.coerceAtMost(3600).toInt()
            val share = if (specific) 0.6 else 0.5
            val hold = if (best != null) (best * share).toInt() else minOf(30, goalSeconds / 2)
            return Dose(
                null,
                null,
                (hold / 5 * 5).coerceIn(minOf(10, goalSeconds), goalSeconds),
                minimumRpe,
                maximumRpe,
                if (target.kilograms != null) 120 else 90,
            )
        }
        val reps = requireNotNull(target.repetitions)
        return when {
            goal.kind == StrengthGoalKind.MAXIMUM_STRENGTH ||
                target.kilograms != null && reps <= 5 ->
                when {
                    beginner || phase == StrengthProgramme.Phase.FOUNDATION -> dose(5, 8, 150)
                    !specific -> dose(6, 8, 150)
                    phase == StrengthProgramme.Phase.INTENSIFICATION -> dose(2, 4, 180)
                    else -> dose(3, 5, 180)
                }
            target.kilograms != null && reps < StrengthGoal.ENDURANCE_REPETITIONS ->
                // One session practises the goal's own count; the other uses fewer repetitions,
                // which leaves room for a heavier weight. The ranges never overlap, so each day has
                // its own progression; low counts leave no room for a second range.
                if (specific || reps < 8) dose(maxOf(4, reps - 2), reps, 150)
                else dose(maxOf(4, reps / 2), minOf(maxOf(6, reps * 7 / 10), reps - 3), 150)
            else -> {
                // Many repetitions, or bodyweight: several easy sets rather than one to the limit.
                val from = best ?: ceil(reps * 0.5).toInt()
                val low = maxOf(1, (from * (if (specific) 0.6 else 0.45)).toInt())
                val high =
                    maxOf(low, minOf(reps, ceil(from * (if (specific) 0.8 else 0.6)).toInt()))
                dose(low, high, if (goal.kind == StrengthGoalKind.MUSCULAR_ENDURANCE) 60 else 120)
            }
        }
    }

    /** One sentence for the athlete about a planned target. */
    fun reason(placement: Placement): String {
        val goal = goals.first { it.id == placement.goalId }
        val name = if (placement.primary) "your main goal" else "one of your goals"
        val why =
            if (placement.emphasis == Emphasis.SPECIFIC) "This is close to what the goal asks for."
            else "This session builds towards it with a different count."
        val start =
            if (goal.id in recentBest) ""
            else
                " There is no recent comparable set yet, so choose a comfortable start and leave 3 or more repetitions in reserve."
        return "Practises $name. $why$start"
    }

    /** Programme notes that explain the goals' effect, without promising a result. */
    fun notes(weeklySessions: Int): List<String> = buildList {
        for (goal in goals) {
            goal.exerciseId
                ?.let { ExerciseCatalog.definition(it)?.exercise()?.name() }
                ?.let {
                    if (
                        goal.priority == StrengthGoal.Priority.PRIMARY &&
                            weeklySessions == 1 &&
                            goal.kind.performance
                    )
                        add(
                            "$it is practised once a week because there is one strength session. A second session would give it more practice."
                        )
                }
            when (goal.kind) {
                StrengthGoalKind.MAINTENANCE ->
                    if (maintenance)
                        add(
                            "Keeping your strength needs less work than building it, so each exercise has two sets at your usual effort."
                        )
                StrengthGoalKind.BOULDERING_SUPPORT ->
                    add(
                        "Climbing already trains pulling and grip, so each workout has one pull and no grip or biceps extras. That leaves room for pressing, trunk and shoulder-blade work."
                    )
                StrengthGoalKind.MUSCLE ->
                    if (muscles.isNotEmpty())
                        add(
                            "Extras for ${muscles.sorted().joinToString { it.label().lowercase() }} come first. The app shows training for a muscle, not its size."
                        )
                StrengthGoalKind.CONSISTENCY -> {
                    val wanted = (goal.target as StrengthGoalTarget.Consistency).sessionsPerWeek
                    if (wanted > weeklySessions)
                        add(
                            "Your goal is $wanted sessions a week and this plan has $weeklySessions. Change either one if you like."
                        )
                }
                else -> {}
            }
        }
    }

    /** Chosen muscles that a planned week does not train directly, said plainly. */
    fun missingMuscles(plannedIds: Collection<String>): String? {
        val trained =
            plannedIds.flatMap { ExerciseMetadataCatalog.find(it)?.primaryAreas() ?: emptySet() }
        val missing = muscles.filter { it !in trained }.sorted()
        return if (missing.isEmpty()) null
        else
            "No direct work for ${missing.joinToString { it.label().lowercase() }} fits these sessions. More time, another session or other equipment would allow it."
    }

    companion object {
        val NONE = StrengthGoalPolicy(emptyList(), emptyMap())

        /** Our choice: more targets than this would crowd out the rest of a session. */
        const val MAX_TARGETS = 2

        /** Working sets of each exercise while maintaining. */
        const val MAINTENANCE_SETS = 2

        /** A muscle extra never displaces the lower-body, push and pull that open a session. */
        private const val MAIN_LIFTS = 3

        internal val lowerAreas =
            setOf(
                BodyArea.QUADS,
                BodyArea.HAMSTRINGS,
                BodyArea.GLUTES,
                BodyArea.CALVES,
                BodyArea.LOWER_LEG,
                BodyArea.HIP_ADDUCTORS,
                BodyArea.HIP_FLEXORS,
            )

        /** Familiar direct choices first; any other suitable exercise follows. */
        private val directChoices =
            mapOf(
                BodyArea.CHEST to listOf("dumbbell-fly", "cable-fly", "push-up"),
                BodyArea.UPPER_BACK to listOf("face-pull", "rear-delt-fly", "band-pull-apart"),
                BodyArea.SHOULDERS to listOf("lateral-raise"),
                BodyArea.BICEPS to listOf("dumbbell-curl", "hammer-curl", "cable-curl"),
                BodyArea.TRICEPS to listOf("triceps-pressdown", "dumbbell-overhead-extension"),
                BodyArea.HAMSTRINGS to listOf("seated-leg-curl", "lying-leg-curl"),
                BodyArea.QUADS to listOf("leg-extension"),
                BodyArea.CALVES to listOf("standing-calf-raise", "single-leg-calf-raise-bodyweight"),
            )

        /** A suitable exercise that trains [area] directly, or null when none passes [allowed]. */
        fun directExercise(
            area: BodyArea,
            experience: GymProgramme.Experience,
            allowed: (String) -> Boolean,
        ): String? {
            fun fits(id: String): Boolean {
                val metadata = ExerciseMetadataCatalog.find(id) ?: return false
                return area in metadata.primaryAreas() &&
                    metadata.primaryRole() != Role.POWER &&
                    metadata.suitability().appropriateFor(experience) &&
                    ExerciseCatalog.countsTowardsStrengthAnalytics(id) &&
                    !ExerciseCatalog.excludedFromAutomaticGeneration(id) &&
                    ExerciseCatalog.legacyDuplicateOf(id) == null &&
                    allowed(id)
            }
            directChoices[area]?.firstOrNull(::fits)?.let {
                return it
            }
            return ExerciseCatalog.definitions()
                .map { it.exercise().id() }
                .filter(::fits)
                .minWithOrNull(
                    compareBy(
                        { ExerciseMetadataCatalog.require(it).primaryAreas().size },
                        { if (ProgrammeTime.accessory(it)) 0 else 1 },
                        { it },
                    )
                )
        }

        private val climbingRoles =
            setOf(Role.CORE, Role.SCAPULAR_CONTROL, Role.EXTERNAL_ROTATION, Role.HORIZONTAL_PUSH)
        private val runningRoles =
            setOf(Role.CALF, Role.HIP_STABILITY, Role.UNILATERAL, Role.HAMSTRING, Role.CORE)

        fun of(
            goals: StrengthGoals,
            sessions: List<StrengthSession>,
            asOf: Instant,
            today: LocalDate,
        ): StrengthGoalPolicy {
            val active = goals.active
            if (active.isEmpty()) return NONE
            val from = today.minusDays(StrengthGoalFeasibility.RECENT_DAYS).toEpochDay()
            val best = buildMap {
                for (goal in active) {
                    val target = goal.target as? StrengthGoalTarget.Performance ?: continue
                    StrengthGoalEvidence.comparable(target, sessions, asOf)
                        .filter { it.date.toEpochDay() >= from }
                        .maxOfOrNull { it.set.durationSeconds()?.toInt() ?: it.set.reps() }
                        ?.let { put(goal.id, it) }
                }
            }
            return StrengthGoalPolicy(active, best)
        }

        /**
         * The training goal that suits a goal, offered as a starting choice the athlete can change.
         */
        fun suggestedTrainingGoal(kind: StrengthGoalKind): GymProgramme.Goal =
            when (kind) {
                StrengthGoalKind.MAXIMUM_STRENGTH -> GymProgramme.Goal.STRENGTH
                StrengthGoalKind.MUSCLE -> GymProgramme.Goal.MUSCLE
                StrengthGoalKind.RUNNING_SUPPORT -> GymProgramme.Goal.SUPPORT_RUNNING
                StrengthGoalKind.MUSCULAR_ENDURANCE -> GymProgramme.Goal.ENDURANCE
                StrengthGoalKind.MAINTENANCE -> GymProgramme.Goal.MAINTAIN
                StrengthGoalKind.BOULDERING_SUPPORT -> GymProgramme.Goal.SUPPORT_CLIMBING
                else -> GymProgramme.Goal.GENERAL
            }

        fun lowerBody(id: String): Boolean {
            val exercise = ExerciseCatalog.definition(id)?.exercise() ?: return false
            return exercise.region() == StrengthExercise.Region.LOWER
        }
    }
}
