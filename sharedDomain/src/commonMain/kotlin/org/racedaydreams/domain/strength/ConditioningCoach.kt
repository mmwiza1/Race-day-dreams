package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.GymWorkoutDefinition.EffortRange
import org.racedaydreams.domain.strength.GymWorkoutDefinition.EffortScale
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Target
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.Feeling
import org.racedaydreams.domain.wellbeing.FeelingFactor

/**
 * 0.34: suggests one conditioning or mixed workout. The rules and their sources are in
 * docs/conditioning-0.34/18A-RESEARCH-AND-POLICY.md. The same request gives the same workout;
 * nothing is saved and no programme changes. Athletes can build anything else by hand.
 */
object ConditioningCoach {
    enum class Objective(val label: String) {
        GENERAL("General fitness"),
        ENDURANCE("Muscular endurance"),
        AEROBIC("Aerobic fitness"),
        STRENGTH_AND_FITNESS("Strength and fitness"),
        LOW_IMPACT("Low impact"),
        RUNNING("Support my running"),
        CLIMBING("Support my climbing"),
        EASY("Easy movement"),
    }

    /** The accepted session types (section 3 of the policy). */
    enum class Type(val title: String, val aim: String) {
        FULL_BODY("Full-body circuit", "general fitness across the main movements"),
        UPPER_LOWER(
            "Upper and lower circuit",
            "strength and fitness, moving between upper and lower body so each can rest",
        ),
        STRENGTH_AND_CARDIO("Strength and cardio", "strength first, then conditioning"),
        ENDURANCE("Muscular endurance circuit", "more repetitions before your muscles tire"),
        LOW_IMPACT("Low-impact conditioning", "fitness without jumping or running"),
        INTERVALS("Aerobic intervals", "aerobic fitness, with easy movement between efforts"),
        STRENGTH_FINISHER("Strength with a finisher", "strength, then a short optional finisher"),
        RUNNING_SUPPORT(
            "Running support circuit",
            "single-leg, calf and trunk strength that spares your legs for running",
        ),
        EASY("Easy movement", "gentle movement on a tired day");

        internal val strengthFirst: Boolean
            get() = this == STRENGTH_AND_CARDIO || this == STRENGTH_FINISHER
    }

    /** How the athlete would like the blocks done. */
    enum class Style(val label: String, internal val kind: WorkoutBlock.Kind?) {
        RECOMMENDED("Recommended", null),
        CIRCUIT("Circuits", WorkoutBlock.Kind.ROUNDS),
        TIMED("Timed blocks", WorkoutBlock.Kind.TIMED),
        AMRAP("AMRAP", WorkoutBlock.Kind.AMRAP),
        EMOM("EMOM, taking turns", WorkoutBlock.Kind.EMOM),
        INTERVALS("Intervals", WorkoutBlock.Kind.INTERVALS),
        EMOM_TOGETHER("EMOM, all each minute", WorkoutBlock.Kind.EMOM),
        FOR_TIME("For time", WorkoutBlock.Kind.FOR_TIME),
        LADDER("Ladder", WorkoutBlock.Kind.ROUNDS),
        PYRAMID("Pyramid", WorkoutBlock.Kind.ROUNDS);

        /** 0.41: repetitions of the main exercise from round to round, longest first. */
        internal fun steps(beginner: Boolean): List<List<Int>> =
            when (this) {
                LADDER ->
                    if (beginner) listOf(listOf(12, 10, 8), listOf(12, 10))
                    else listOf(listOf(12, 10, 8, 6), listOf(10, 8, 6), listOf(10, 8))
                PYRAMID ->
                    if (beginner) listOf(listOf(10, 12, 10), listOf(8, 10))
                    else listOf(listOf(10, 8, 6, 8, 10), listOf(10, 8, 10))
                else -> emptyList()
            }
    }

    data class Request(
        val minutes: Int,
        val equipment: Set<String>,
        val experience: GymProgramme.Experience,
        val objective: Objective = Objective.GENERAL,
        val style: Style = Style.RECOMMENDED,
        /** Null lets the coach decide. */
        val blocks: Int? = null,
        val finisher: Boolean = false,
        val variant: Int = 0,
        /**
         * Set for a programme day, which knows its exact equipment. Strength then has days of its
         * own, so the workout is conditioning only.
         */
        val capabilities: Set<Equipment>? = null,
        /** 0.34.1: timed blocks of these lengths, done at the athlete's own pace. */
        val pattern: SessionPlan.Preset? = null,
        /** 0.41: what the chosen place has, instead of the chips. */
        val place: Set<Equipment>? = null,
        /** 0.41: muscles that get no main work today. */
        val spare: Set<ExerciseMetadata.BodyArea> = emptySet(),
        /** 0.41: one planned step up, for the later weeks of a programme's block. */
        val ahead: Boolean = false,
    ) {
        internal val kit: Set<Equipment>
            get() = capabilities ?: place ?: GymNowWorkouts.capabilities(equipment)

        init {
            require(minutes in TrainingWeek.MINUTES) { "Choose 10 minutes to 3 hours." }
            require(equipment.isNotEmpty() || capabilities != null) {
                "Choose the equipment you have."
            }
            require(blocks == null || blocks in 1..MAX_BLOCKS) { "Choose 1 to $MAX_BLOCKS blocks." }
            require(pattern == null || pattern.minutes.isNotEmpty()) { "Choose timed blocks." }
            require(variant >= 0)
        }
    }

    /** What is known about today. Everything is optional; missing facts change nothing. */
    data class Context(
        val history: List<StrengthSession> = emptyList(),
        val asOf: Instant? = null,
        val goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
        val feeling: Feeling? = null,
        /** A race is close or was just run: easy only. */
        val race: String? = null,
        /** Hard running or a leg goal is close, or legs are heavy. */
        val spareLegs: String? = null,
        /** Climbing is close, or the grip is tired. */
        val spareGrip: String? = null,
        val caution: Boolean = false,
    ) {
        companion object {
            /** The same facts strength goals are read with, for one workout today. */
            @JvmStatic
            fun of(
                shared: StrengthGoalCoaching.Context,
                history: List<StrengthSession>,
                goals: StrengthGoalPolicy,
            ): Context {
                val checkIn = shared.checkIn?.takeIf { it.isCurrent(shared.today) }
                val factors = checkIn?.factors.orEmpty()
                val near =
                    shared.nearby.filter {
                        it.date.toEpochDay() - shared.today.toEpochDay() in -1..1
                    }
                return Context(
                    history,
                    shared.asOf,
                    goals,
                    checkIn?.feeling,
                    StrengthGoalCoaching.raceNear(shared),
                    when {
                        FeelingFactor.HEAVY_LEGS in factors -> "You said your legs feel heavy"
                        near.any { it.sport == Sport.RUN && Demand.LOWER_BODY in it.demands } ->
                            "A demanding run is close"
                        else -> null
                    },
                    when {
                        FeelingFactor.GRIP in factors -> "You said your grip is tired"
                        near.any { it.sport == Sport.CLIMB } -> "Climbing is close"
                        else -> null
                    },
                    shared.recoveryCaution,
                )
            }
        }
    }

    const val MAX_BLOCKS = 5

    // ---- Exercises. Best first; each list holds only movements suited to repeated rounds. ----

    internal enum class Movement(val label: String, val purpose: String) {
        SQUAT("a squat or lunge", "Squat: works your legs while your upper body rests."),
        SINGLE_LEG("a squat or lunge", "Single leg: strength and balance, one side at a time."),
        HINGE("a hip hinge", "Hinge: works the back of your legs and hips."),
        PUSH("a push", "Push: works your chest, shoulders and arms while your legs rest."),
        PULL("a pull", "Pull: works your back and balances the pushing."),
        TRUNK("trunk work", "Trunk: steady control between harder exercises."),
        CARDIO("cardio", "Cardio: raises your heart rate without heavy lifting."),
        CARRY("a carry", "Carry: whole-body work with a steady trunk and grip."),
        CALF("calf work", "Calf: lower-leg strength for running."),
    }

    internal val pool: Map<Movement, List<String>> =
        mapOf(
            Movement.SQUAT to
                listOf(
                    "goblet-squat",
                    "kettlebell-goblet-squat",
                    "sandbag-front-squat",
                    "banded-pause-squat",
                    "bodyweight-squat",
                    "reverse-lunge-bodyweight",
                    "bodyweight-split-squat",
                    "bodyweight-forward-lunge",
                    "chair-sit-to-stand",
                ),
            Movement.SINGLE_LEG to
                listOf(
                    "reverse-lunge",
                    "step-up",
                    "box-step-up",
                    "stationary-split-squat",
                    "reverse-lunge-bodyweight",
                    "bodyweight-split-squat",
                    "bodyweight-forward-lunge",
                    "bodyweight-lateral-lunge",
                ),
            Movement.HINGE to
                listOf(
                    "kettlebell-sumo-deadlift",
                    "kettlebell-swing",
                    "cable-pull-through",
                    "sandbag-deadlift",
                    "banded-glute-bridge",
                    "glute-bridge",
                    "single-leg-glute-bridge",
                ),
            Movement.PUSH to
                listOf(
                    "dumbbell-floor-press",
                    "kettlebell-floor-press",
                    "standing-dumbbell-arnold-press",
                    "tall-kneeling-overhead-press",
                    "machine-chest-press",
                    "push-up",
                    "incline-push-up",
                    "knee-push-up",
                ),
            Movement.PULL to
                listOf(
                    "dumbbell-row",
                    "seated-cable-row",
                    "machine-row",
                    "standing-bilateral-staggered-stance-dumbbell-row",
                    "single-arm-kettlebell-gorilla-row",
                    "sandbag-row",
                    "lat-pulldown",
                    "inverted-row",
                    "banded-row",
                    "prone-swimmer",
                ),
            Movement.TRUNK to
                listOf(
                    "dead-bug",
                    "plank",
                    "bird-dog",
                    "side-plank",
                    "heel-touch-crunch",
                    "bicycle-crunch",
                    "bear-plank",
                    "plank-walkout",
                ),
            Movement.CARDIO to
                listOf(
                    "rowing-machine",
                    "ski-erg",
                    "air-bike",
                    "stationary-bike",
                    "stair-climber",
                    "arm-ergometer",
                    "vertical-climber",
                    "step-jack",
                    "standing-cross-knee-drive",
                    "jumping-jack",
                    "mountain-climber",
                    "squat-thrust",
                ),
            Movement.CARRY to listOf("farmers-carry", "suitcase-carry", "sandbag-carry"),
            Movement.CALF to
                listOf("single-leg-calf-raise-bodyweight", "seated-dumbbell-calf-raise"),
        )

    /** Repeated jumps or fast landings (rule 4). */
    internal val impact = setOf("jumping-jack", "squat-thrust")

    /** The same movement with another weight: fine on another day, no variety in one workout. */
    private val twins =
        listOf(
            setOf("goblet-squat", "kettlebell-goblet-squat"),
            setOf("dumbbell-floor-press", "kettlebell-floor-press"),
            setOf("reverse-lunge", "reverse-lunge-bodyweight"),
        )

    private val gripHeavy =
        setOf(
            "kettlebell-sumo-deadlift",
            "kettlebell-swing",
            "sandbag-deadlift",
            "rowing-machine",
            "ski-erg",
        )

    internal fun grip(id: String): Boolean =
        id in gripHeavy ||
            id in pool.getValue(Movement.CARRY) ||
            id in pool.getValue(Movement.PULL) && id != "prone-swimmer"

    /** Loads or demands that make tired or protected legs worse. */
    private fun hardOnLegs(id: String): Boolean {
        val stimulus = TrainingClassification.find(id) ?: return false
        return stimulus.lowerBody() && stimulus.demand() >= RecoveryDemand.MODERATE ||
            id in impact ||
            id == "kettlebell-swing"
    }

    private val patterns: Map<Type, List<List<Movement>>> = run {
        val general =
            listOf(
                listOf(Movement.SQUAT, Movement.PULL, Movement.TRUNK),
                listOf(Movement.HINGE, Movement.PUSH, Movement.CARDIO),
                listOf(Movement.SINGLE_LEG, Movement.PUSH, Movement.TRUNK),
                listOf(Movement.HINGE, Movement.TRUNK, Movement.PULL),
                listOf(Movement.SQUAT, Movement.PUSH, Movement.TRUNK),
            )
        mapOf(
            Type.FULL_BODY to general,
            Type.LOW_IMPACT to
                listOf(listOf(Movement.CARDIO, Movement.PUSH, Movement.TRUNK), general[0]) +
                    general.drop(2),
            Type.ENDURANCE to
                listOf(
                    listOf(Movement.SQUAT, Movement.PUSH, Movement.TRUNK),
                    listOf(Movement.HINGE, Movement.TRUNK, Movement.PULL),
                ) + general.drop(2),
            Type.UPPER_LOWER to
                listOf(
                    listOf(Movement.SQUAT, Movement.PULL),
                    listOf(Movement.HINGE, Movement.PUSH, Movement.TRUNK),
                    listOf(Movement.SINGLE_LEG, Movement.PUSH),
                    listOf(Movement.HINGE, Movement.PULL),
                    listOf(Movement.SQUAT, Movement.PUSH),
                ),
            Type.STRENGTH_AND_CARDIO to
                listOf(
                    listOf(Movement.CARDIO, Movement.TRUNK, Movement.CARRY),
                    listOf(Movement.CARDIO, Movement.PUSH, Movement.TRUNK),
                    listOf(Movement.SINGLE_LEG, Movement.PUSH, Movement.TRUNK),
                ),
            Type.RUNNING_SUPPORT to
                listOf(
                    listOf(Movement.SINGLE_LEG, Movement.TRUNK, Movement.CALF, Movement.PUSH),
                    listOf(Movement.HINGE, Movement.TRUNK, Movement.PULL),
                ),
            Type.EASY to
                listOf(
                    listOf(Movement.SQUAT, Movement.TRUNK, Movement.PUSH),
                    listOf(Movement.HINGE, Movement.TRUNK, Movement.PULL),
                ),
        )
    }

    /** A 20-minute session has one block, so it holds every main movement. */
    private val single =
        listOf(Movement.SQUAT, Movement.PUSH, Movement.HINGE, Movement.TRUNK, Movement.PULL)

    // ---- Choosing the session ----

    internal fun type(request: Request, context: Context, notes: MutableList<String>): Type {
        val beginner = request.experience == GymProgramme.Experience.BEGINNER
        if (context.race != null) {
            notes += "${context.race} This is an easy session instead."
            return Type.EASY
        }
        if (context.feeling == Feeling.SIGNIFICANT) {
            notes += "You said you are very tired, so this is an easy session."
            return Type.EASY
        }
        // Timed blocks fill the session, so strength sets and machine intervals have no part in it.
        if (request.pattern != null)
            when (request.objective) {
                Objective.GENERAL -> return Type.FULL_BODY
                Objective.AEROBIC -> return Type.LOW_IMPACT
                Objective.STRENGTH_AND_FITNESS -> {
                    notes += "These timed blocks fill the workout, so there are no strength sets."
                    return Type.UPPER_LOWER
                }
                else -> Unit
            }
        return when (request.objective) {
            Objective.GENERAL ->
                if (
                    request.capabilities == null &&
                        request.finisher &&
                        !beginner &&
                        request.minutes >= 75
                )
                    Type.STRENGTH_FINISHER
                else Type.FULL_BODY
            Objective.ENDURANCE -> Type.ENDURANCE
            Objective.AEROBIC ->
                if (machines(request).isNotEmpty()) Type.INTERVALS
                else {
                    notes +=
                        "Aerobic intervals need a rower, bike, SkiErg or similar machine. This is a low-impact circuit instead; running or brisk walking also works well."
                    Type.LOW_IMPACT
                }
            Objective.STRENGTH_AND_FITNESS ->
                when {
                    beginner || request.minutes < 45 || request.capabilities != null ->
                        Type.UPPER_LOWER
                    request.finisher -> Type.STRENGTH_FINISHER
                    machines(request).isNotEmpty() ||
                        candidates(Movement.CARRY, request, context, Type.STRENGTH_AND_CARDIO)
                            .isNotEmpty() -> Type.STRENGTH_AND_CARDIO
                    else -> Type.STRENGTH_FINISHER
                }
            Objective.LOW_IMPACT -> Type.LOW_IMPACT
            Objective.RUNNING -> Type.RUNNING_SUPPORT
            Objective.CLIMBING -> Type.UPPER_LOWER
            Objective.EASY -> Type.EASY
        }
    }

    private fun machines(request: Request): List<String> {
        val kit = request.kit
        return pool.getValue(Movement.CARDIO).filter {
            ExerciseMeasurements.isMachine(it) && usable(it, kit, request.experience)
        }
    }

    private fun usable(
        id: String,
        kit: Set<Equipment>,
        experience: GymProgramme.Experience,
    ): Boolean {
        val metadata = ExerciseMetadataCatalog.find(id) ?: return false
        return metadata.suitability().appropriateFor(experience) &&
            metadata.equipment().availableWith(kit)
    }

    /** What suits this movement today, best first. */
    internal fun candidates(
        movement: Movement,
        request: Request,
        context: Context,
        type: Type,
        excluded: Set<String> = emptySet(),
    ): List<String> {
        val kit = request.kit
        val gentle =
            request.experience == GymProgramme.Experience.BEGINNER ||
                type == Type.LOW_IMPACT ||
                type == Type.RUNNING_SUPPORT ||
                type == Type.EASY
        val goalLifts = context.goals.goals.mapNotNull { it.exerciseId }.toSet()
        val all = pool.getValue(movement)
        // Full push-ups for whole rounds are hard for someone new, so easier versions come first.
        val ordered =
            if (request.experience == GymProgramme.Experience.BEGINNER)
                all.sortedBy { if (it == "push-up") 1 else 0 }
            else all
        return ordered.filter { id ->
            id !in excluded &&
                // A goal lift keeps its own ordinary sets and progression.
                id !in goalLifts &&
                usable(id, kit, request.experience) &&
                !(gentle && id in impact) &&
                !(context.spareLegs != null && hardOnLegs(id)) &&
                !(context.spareGrip != null && grip(id)) &&
                !(type == Type.EASY && !easy(id))
        }
    }

    /** Gentle enough for a very tired day or race week. */
    private val easyMovement =
        setOf(
            "chair-sit-to-stand",
            "bodyweight-squat",
            "glute-bridge",
            "banded-glute-bridge",
            "incline-push-up",
            "knee-push-up",
            "banded-row",
            "prone-swimmer",
            "dead-bug",
            "bird-dog",
            "stationary-bike",
            "standing-cross-knee-drive",
        )

    private fun easy(id: String): Boolean = id in easyMovement

    // ---- Effort (section 4) ----

    private fun effort(type: Type, experience: GymProgramme.Experience, capped: Boolean): IntRange {
        val beginner = experience == GymProgramme.Experience.BEGINNER
        return when (type) {
            Type.EASY -> 3..4
            Type.LOW_IMPACT -> if (beginner) 4..5 else 4..6
            Type.RUNNING_SUPPORT -> 5..6
            Type.INTERVALS -> if (beginner || capped) 5..6 else 7..8
            Type.ENDURANCE -> if (beginner || capped) 5..6 else 6..8
            Type.STRENGTH_AND_CARDIO,
            Type.STRENGTH_FINISHER,
            Type.FULL_BODY,
            Type.UPPER_LOWER -> if (beginner || capped) 5..6 else 5..7
        }
    }

    /** Why today should not be vigorous, or null. */
    private fun cap(context: Context): String? {
        if (context.feeling == Feeling.MILD) return "You said you are a little tired"
        if (context.caution) return "Your recent readings differ from your usual ones"
        val now = context.asOf ?: return null
        fun age(session: StrengthSession) =
            now.getEpochSecond() - session.startedAt().getEpochSecond()
        val hard =
            context.history.filter {
                age(it) in 0..7 * DAY &&
                    (it.rpe() ?: 0.0) >= 7 &&
                    ConditioningAnalytics.summary(it).conditioned
            }
        return when {
            hard.any { age(it) < 2 * DAY } -> "You recorded hard conditioning in the last two days"
            hard.size >= 2 -> "You recorded two hard conditioning workouts this week"
            else -> null
        }
    }

    private const val DAY = 86400L

    // ---- Targets ----

    private fun reps(type: Type, sides: Boolean): List<IntRange> =
        if (type == Type.ENDURANCE) if (sides) listOf(8..10, 10..12) else listOf(12..15, 15..20)
        else if (sides) listOf(6..8, 8..10) else listOf(8..10, 10..12)

    private fun target(
        id: String,
        movement: Movement,
        type: Type,
        experience: GymProgramme.Experience,
        effort: IntRange,
        kind: WorkoutBlock.Kind,
        sets: Int,
        /** The work part of one interval. */
        interval: Int? = null,
        /** Several exercises share each minute. */
        together: Boolean = false,
    ): Target {
        val measurement = ExerciseCatalog.definition(id)!!.exercise().measurement()
        val beginner = experience == GymProgramme.Experience.BEGINNER
        val range = EffortRange(EffortScale.RPE, effort.first.toDouble(), effort.last.toDouble())
        val sides = ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE
        return when {
            measurement.usesDuration() -> {
                val machine = movement == Movement.CARDIO
                val seconds =
                    when {
                        together -> if (sides) 8 else 15
                        kind == WorkoutBlock.Kind.EMOM -> if (sides) 15 else 40
                        interval != null -> if (sides) interval / 2 else interval
                        machine && type == Type.STRENGTH_AND_CARDIO -> 90
                        machine -> if (beginner) 45 else 60
                        sides -> 15
                        else -> if (beginner) 20 else 30
                    }
                Target(sets, null, null, seconds.toLong(), null, range, null, null)
            }
            measurement.usesDistance() ->
                Target(
                    sets,
                    null,
                    null,
                    null,
                    if (together) 10.0
                    else if (beginner || kind == WorkoutBlock.Kind.EMOM) 20.0 else 40.0,
                    range,
                    null,
                    null,
                )
            else -> {
                val count =
                    when {
                        // Two exercises leave about half of the minute to rest.
                        together -> if (sides) 2..3 else 4..5
                        movement == Movement.CARDIO -> if (sides) 10..10 else 20..20
                        // Leaves at least 20 seconds of the minute to rest.
                        kind == WorkoutBlock.Kind.EMOM -> if (sides) 5..6 else 8..10
                        else -> reps(type, sides).first()
                    }
                Target(sets, count.first, count.last, null, null, range, null, null)
            }
        }
    }

    // ---- Building ----

    private class Plan(val preparation: Int, val cooldown: Int, val blocks: Int)

    private fun plan(minutes: Int): Plan =
        when {
            minutes < 15 -> Plan(120, 60, 1)
            minutes < 25 -> Plan(180, 120, 1)
            minutes < 40 -> Plan(300, 180, 2)
            minutes < 55 -> Plan(360, 240, 2)
            // Below 75 minutes there are no strength sets, so it takes three blocks (0.40, C1-18).
            minutes < 75 -> Plan(480, 300, 3)
            minutes < 85 -> Plan(600, 300, 2)
            else -> Plan(600, 300, 3)
        }

    /** Conditioning work in one session, not counting rest (section 6). */
    @JvmStatic
    fun workLimit(experience: GymProgramme.Experience): Int =
        60 *
            when (experience) {
                GymProgramme.Experience.BEGINNER -> 20
                GymProgramme.Experience.INTERMEDIATE -> 30
                GymProgramme.Experience.EXPERIENCED -> 40
            }

    /** Time under way in a block: a clocked block counts whole, a circuit without its rests. */
    @JvmStatic
    fun workSeconds(block: WorkoutBlock, stations: List<Slot>): Int =
        when (block.kind) {
            WorkoutBlock.Kind.SETS -> 0
            WorkoutBlock.Kind.INTERVALS -> block.rounds!! * block.workSeconds!!
            WorkoutBlock.Kind.ROUNDS,
            WorkoutBlock.Kind.FOR_TIME ->
                WorkoutDuration.blockSeconds(
                    block.copy(restSeconds = 0, stationRestSeconds = 0, seconds = null),
                    stations,
                )
            else -> block.fixedSeconds()!!
        }

    private class Built(
        val block: WorkoutBlock,
        val slots: List<Slot>,
        val movements: List<Movement>,
        /** True when only a heavier weight, which the athlete chooses, is left to change. */
        val heavier: Boolean = false,
        /** 0.41: what was recorded last time, for a block measured by rounds or time. */
        val last: String? = null,
    )

    /**
     * One workout for today. Each request has [VERSIONS] versions with the same purpose. The one
     * done longest ago comes first, so a week varies while each version returns often enough to
     * progress. "Another version" moves to the next.
     */
    @JvmStatic
    fun suggest(
        workoutId: String,
        createdAt: Instant,
        request: Request,
        context: Context = Context(),
        excluded: Set<String> = emptySet(),
        favourites: Set<String> = emptySet(),
    ): GymNowWorkouts.Suggestion {
        val excluded = excluded + MuscleWishes.exercises(request.spare)
        fun version(variant: Int) =
            build(
                workoutId,
                createdAt,
                request.copy(variant = variant),
                context,
                excluded,
                favourites,
            )
        val recent = recentStations(context)
        // A programme plans its own variety, and intervals progress best on one machine.
        if (
            request.capabilities != null ||
                recent.isEmpty() ||
                request.objective == Objective.AEROBIC && request.pattern == null
        )
            return version(request.variant)
        val versions = (0 until VERSIONS).map(::version)
        val stations = versions.map(::stations)
        // Each recorded workout counts as the version it shares most with, if at least half.
        val lastDone = arrayOfNulls<Long>(VERSIONS)
        for ((at, done) in recent) {
            val shared = stations.map { it.intersect(done).size }
            val nearest = shared.indices.maxBy { shared[it] }
            if (shared[nearest] * 2 >= minOf(stations[nearest].size, done.size))
                lastDone[nearest] = maxOf(lastDone[nearest] ?: Long.MIN_VALUE, at)
        }
        val order = versions.indices.sortedBy { lastDone[it] ?: Long.MIN_VALUE }
        return versions[order[request.variant % VERSIONS]]
    }

    private const val VERSIONS = 3

    private fun stations(suggestion: GymNowWorkouts.Suggestion): Set<String> {
        val definition = suggestion.definition()
        return definition
            .slots()
            .filter { definition.structure()!!.blockOf(it.id())!!.kind != WorkoutBlock.Kind.SETS }
            .map { it.exercise().id()!! }
            .toSet()
    }

    /** When recent conditioning was done, and with which exercises. */
    private fun recentStations(context: Context): List<Pair<Long, Set<String>>> {
        val now = context.asOf?.getEpochSecond() ?: return emptyList()
        return context.history.mapNotNull { session ->
            val at = session.startedAt().getEpochSecond()
            val ids =
                session
                    .blocks()
                    .filter {
                        it.block.kind != WorkoutBlock.Kind.SETS &&
                            it.outcome != BlockOutcome.SKIPPED
                    }
                    .flatMap { record -> record.stations.map { it.exercise().id()!! } }
                    .toSet()
            if (now - at in 0..28 * DAY && ids.isNotEmpty()) at to ids else null
        }
    }

    /** How the time is divided. */
    private class Timing(
        val preparation: Int,
        val cooldown: Int,
        val change: Int,
        val finisher: Int,
        /** Seconds of each block when the athlete chose a pattern. */
        val blocks: List<Int>? = null,
    )

    /**
     * The chosen timed blocks as they are if they fit. Otherwise, in order: a minute to change
     * equipment, the shortest usual preparation and cooldown, no finisher, and last fewer blocks.
     */
    private fun patternTiming(
        request: Request,
        plan: Plan,
        change: Int,
        finisher: Int,
        notes: MutableList<String>,
    ): Timing {
        val beginner = request.experience == GymProgramme.Experience.BEGINNER
        val longest = if (beginner) LONGEST_BEGINNER else LONGEST
        val asked = request.pattern!!.minutes.map { minOf(it * 60, longest) }
        if (request.pattern.minutes.max() * 60 > longest)
            notes += "Blocks are at most ${longest / 60} minutes while you are new to this."
        val total = request.minutes * 60
        for (count in asked.size downTo 1) {
            val blocks = asked.take(count)
            val finishers =
                if (finisher > 0 && count == asked.size) listOf(finisher, 0) else listOf(0)
            for (last in finishers) for ((preparation, cooldown, between) in
                listOf(
                    Triple(plan.preparation, plan.cooldown, change),
                    Triple(plan.preparation, plan.cooldown, 60),
                    Triple(minOf(plan.preparation, 300), minOf(plan.cooldown, 180), 60),
                )) {
                val changes = (count - 1 + if (last > 0) 1 else 0) * between
                val fits =
                    preparation + cooldown + blocks.sum() + changes + last <= total &&
                        blocks.sum() + last <= clockLimit(request.experience)
                if (!fits) continue
                if (count < asked.size)
                    notes +=
                        "${request.pattern.label} would be too much for this time or your experience, so there ${if (count == 1) "is one block" else "are $count blocks"}."
                else if (last < finisher) notes += "The finisher is left out so the blocks fit."
                return Timing(preparation, cooldown, between, last, blocks)
            }
        }
        throw IllegalArgumentException(
            "These blocks don't fit in ${request.minutes} minutes. Choose shorter blocks or a longer session."
        )
    }

    /**
     * Time on the clock in self-paced blocks the athlete asked for. About a quarter of such a block
     * goes on changing station and easy breaths, so it is not all work. Beginners, who are still
     * learning to pace, keep the whole block inside their limit.
     */
    @JvmStatic
    fun clockLimit(experience: GymProgramme.Experience): Int =
        if (experience == GymProgramme.Experience.BEGINNER) workLimit(experience)
        else workLimit(experience) * 4 / 3

    private fun build(
        workoutId: String,
        createdAt: Instant,
        request: Request,
        context: Context,
        excluded: Set<String>,
        favourites: Set<String>,
    ): GymNowWorkouts.Suggestion {
        require(context.feeling != Feeling.PAIN) {
            "You reported pain or a possible injury, so no conditioning is suggested today. A health professional can help."
        }
        require(context.feeling != Feeling.UNWELL) {
            "You said you are unwell, so no conditioning is suggested today. Rest until you feel better."
        }
        val notes = mutableListOf<String>()
        val type = type(request, context, notes)
        val vigorous = effort(type, request.experience, false)
        val capReason = cap(context)
        val effort = effort(type, request.experience, capReason != null)
        if (effort != vigorous) notes += "$capReason, so the effort is kept moderate."
        if (type != Type.EASY) {
            context.spareLegs?.let { notes += "$it, so demanding leg exercises are left out." }
            context.spareGrip?.let { notes += "$it, so rows, carries and pulls are left out." }
        }
        val plan = plan(request.minutes)
        val total = request.minutes * 60
        val pattern = request.pattern != null && type != Type.EASY
        val usualChange =
            if (
                request.capabilities?.isEmpty()
                    ?: request.equipment.all { it == EquipmentChoices.BODYWEIGHT }
            )
                60
            else 120
        val wantsFinisher =
            type == Type.STRENGTH_FINISHER ||
                request.finisher && type != Type.EASY && type != Type.INTERVALS
        val usualFinisher = if (!wantsFinisher) 0 else if (request.minutes >= 60) 300 else 180
        var wanted: Int? = request.blocks.takeIf { type != Type.INTERVALS }
        val timing =
            if (pattern) patternTiming(request, plan, usualChange, usualFinisher, notes)
            else if (wanted == null || type == Type.STRENGTH_FINISHER || type.strengthFirst)
                Timing(plan.preparation, plan.cooldown, usualChange, usualFinisher)
            else {
                // Asking for more blocks than fit gives shorter or fewer ones, never a refusal.
                val asked = wanted
                fun each(count: Int, change: Int, finisher: Int) =
                    (total -
                        plan.preparation -
                        plan.cooldown -
                        (if (finisher > 0) finisher + change else 0) -
                        (count - 1) * change) / count
                val (count, change, finisher) =
                    (asked downTo 1).firstNotNullOf { count ->
                        listOf(
                                Triple(count, usualChange, usualFinisher),
                                Triple(count, 60, usualFinisher),
                                Triple(count, usualChange, 0),
                                Triple(count, 60, 0),
                            )
                            .firstOrNull { each(it.first, it.second, it.third) >= SHORTEST }
                    }
                wanted = count
                if (count < asked)
                    notes +=
                        "$asked blocks would be under three minutes each in ${request.minutes} minutes, so there ${if (count == 1) "is one" else "are $count"}."
                if (finisher < usualFinisher)
                    notes += "The finisher is left out to give the blocks enough time."
                Timing(plan.preparation, plan.cooldown, change, finisher)
            }
        val change = timing.change
        val finisherSeconds = timing.finisher
        val finisher = finisherSeconds > 0
        val strength =
            type.strengthFirst ||
                !pattern &&
                    request.blocks == null &&
                    request.capabilities == null &&
                    request.minutes >= 75 &&
                    (type == Type.FULL_BODY || type == Type.UPPER_LOWER || type == Type.ENDURANCE)
        var available = total - timing.preparation - timing.cooldown
        if (finisher) available -= finisherSeconds + change
        val built = mutableListOf<Built>()
        val used = mutableSetOf<String>()
        if (strength) {
            val share =
                if (type == Type.STRENGTH_FINISHER) available
                else
                    maxOf(
                        available / 2,
                        available - workLimit(request.experience) * 2,
                        // The shortest useful strength session, if a block still fits after it.
                        // An hour has room for a fuller one: half the session or a little more.
                        if (available >= 2700) 1800 else if (available >= 1800) 1200 else 0,
                    )
            strengthBlock(request, context, favourites, excluded, share)?.let {
                built += it
                used += it.slots.map { slot -> slot.exercise().id() }
                available -= WorkoutDuration.blockSeconds(it.block, it.slots) + change
            }
        }
        // An easy session is short whatever time there is.
        if (type.strengthFirst && built.isEmpty())
            notes +=
                "There isn't enough time or equipment for separate strength sets today, so this is conditioning only."
        var work =
            if (type == Type.EASY) minOf(900, workLimit(request.experience))
            else
                (if (pattern) clockLimit(request.experience) else workLimit(request.experience)) -
                    finisherSeconds
        if (type == Type.INTERVALS) {
            built += intervals(request, context, effort, available, notes)
        } else if (type != Type.STRENGTH_FINISHER) {
            val count =
                timing.blocks?.size
                    ?: wanted
                    ?: if (built.isNotEmpty() && available < 900) 1
                    else if (type.strengthFirst) minOf(2, plan.blocks) else plan.blocks
            val layouts =
                if (count == 1 && type in setOf(Type.FULL_BODY, Type.UPPER_LOWER, Type.ENDURANCE))
                    listOf(single)
                else patterns.getValue(type)
            val each = (available - (count - 1) * change) / count
            require(each >= SHORTEST) {
                "There isn't enough time for $count blocks. Choose fewer blocks or a longer session."
            }
            // Two whole rounds seldom fit in so little time; working at your own pace does.
            val own =
                if (
                    pattern ||
                        request.blocks != null && each < 360 && request.style == Style.RECOMMENDED
                )
                    request.copy(style = Style.TIMED)
                else request
            for (index in 0 until count) {
                val seconds = timing.blocks?.get(index) ?: each
                fun attempt(taken: Set<String>, how: Request) =
                    circuit(
                        "block-${index + 1}",
                        layouts[index % layouts.size],
                        type,
                        how,
                        context,
                        effort,
                        seconds,
                        if (pattern) seconds else work / (count - index),
                        taken,
                        excluded,
                        favourites,
                    )
                val block =
                    attempt(used, own)
                        // With little equipment, exercises return after a block without them.
                        ?: (if (pattern)
                            attempt(built.last().slots.map { it.exercise().id()!! }.toSet(), own)
                                ?: attempt(emptySet(), own)
                        else null)
                        ?: (if (index == 0 && request.blocks != null)
                                attempt(used, request.copy(style = Style.TIMED))
                            else null)
                            ?.also {
                                notes += "There isn't time for whole rounds, so the block is timed."
                            }
                        ?: continue
                work -= workSeconds(block.block, block.slots)
                used += block.slots.map { it.exercise().id() }
                built += block
            }
            if (built.count { it.block.kind != WorkoutBlock.Kind.SETS } < count)
                notes +=
                    "Your equipment and today's limits leave room for fewer different blocks than usual."
        }
        if (finisher)
            circuit(
                    "finisher",
                    listOf(Movement.TRUNK, Movement.CARDIO),
                    Type.LOW_IMPACT,
                    request.copy(style = Style.TIMED),
                    context,
                    effort,
                    finisherSeconds,
                    finisherSeconds,
                    used,
                    excluded,
                    favourites,
                )
                ?.let {
                    built +=
                        Built(
                            it.block.copy(
                                title = "Finisher",
                                purpose = WorkoutBlock.Purpose.FINISHER,
                                optional = true,
                            ),
                            it.slots,
                            it.movements,
                        )
                }
        require(built.isNotEmpty()) {
            "No suitable workout fits these choices. Add equipment or time, or build your own."
        }
        val blocks =
            built.mapIndexed { index, item ->
                val next = built.getOrNull(index + 1)
                item.block.copy(
                    transitionSeconds =
                        if (next == null) 0 else if (kit(item) == kit(next)) 60 else change
                )
            }
        val slots = built.flatMap { it.slots }
        val structure = WorkoutStructure(total, timing.preparation, timing.cooldown, blocks)
        val definition = GymWorkoutDefinition(workoutId, 1, createdAt, type.title, slots, structure)
        val unused = total - WorkoutDuration.structuredSeconds(slots, structure)
        check(unused >= 0) { "The suggested workout is longer than the time chosen." }
        notes += missing(type, built, strength, request, context)
        built
            .filter { it.heavier }
            .takeIf { it.isNotEmpty() }
            ?.let { ready ->
                notes +=
                    "${ready.joinToString(" and ") { it.block.title }}: you have repeated this at its highest repetitions. If it still feels controlled, choose a slightly heavier weight."
            }
        if (request.capabilities == null)
            built.forEach { item -> item.last?.let { notes += "${item.block.title}: $it" } }
        if (untimed(type, request))
            notes +=
                "The rounds have no clock to beat ${if (type == Type.EASY) "today" else "while you are new to this"}, so you can keep good form."
        if (
            request.style.steps(true).isNotEmpty() &&
                slots.none { it.target()!!.ladder().isNotEmpty() }
        )
            notes += "There isn't time for rounds with changing repetitions, so they stay the same."
        goalLeftOut(type, slots, request, context)?.let { notes += it }
        if (unused * 100 > total * (100 - SessionPlan.TARGET_PERCENT)) {
            val work = built.sumOf { workSeconds(it.block, it.slots) }
            val why =
                when {
                    type == Type.EASY -> "Easy days stay short on purpose."
                    work >= workLimit(request.experience) * 85 / 100 ->
                        "${workLimit(request.experience) / 60} minutes of conditioning work is the limit for your experience level."
                    else -> "Another full round would not fit your time and today's limits."
                }
            notes +=
                "About ${(unused + 59) / 60} minutes are left over. $why Use the time to rest longer, or finish early."
        }
        val reasons =
            built
                .flatMap { item -> item.slots.zip(item.movements) }
                .associate { (slot, movement) -> slot.id() to movement.purpose }
        return GymNowWorkouts.Suggestion(
            definition,
            explanation(type, request, effort, built, context),
            notes,
            reasons,
        )
    }

    /** Exercises that do the same job as [slot] in its block, with a target of their own. */
    @JvmStatic
    fun alternatives(
        request: Request,
        context: Context,
        suggestion: GymNowWorkouts.Suggestion,
        slotId: String,
        excluded: Set<String>,
    ): List<Pair<StrengthExercise, Target>> {
        val definition = suggestion.definition()
        val block = definition.structure()?.blockOf(slotId) ?: return emptyList()
        if (block.kind == WorkoutBlock.Kind.SETS) return emptyList()
        val slot = definition.slots().first { it.id() == slotId }
        val movement =
            Movement.entries.firstOrNull {
                slot.exercise().id() in pool.getValue(it) &&
                    it.purpose == suggestion.reasons[slotId]
            } ?: return emptyList()
        val type = Type.entries.firstOrNull { it.title == definition.title() } ?: return emptyList()
        val stations = definition.slots().filter { it.id() in block.slotIds }
        val at = stations.indexOf(slot)
        val others = stations.filter { it != slot }.map { it.exercise().id() }
        // The stations either side, round to round.
        val beside =
            if (stations.size == 1) emptyList()
            else
                listOf(
                    stations[(at + 1) % stations.size].exercise().id(),
                    stations[(at + stations.size - 1) % stations.size].exercise().id(),
                )
        val used = definition.slots().map { it.exercise().id() }.toSet()
        val effort = slot.target()!!.effort()!!
        return candidates(movement, request, context, type, excluded + used)
            .filter { id ->
                (stations.size > 1 || ExerciseMeasurements.isMachine(id)) &&
                    !(grip(id) && beside.any(::grip)) &&
                    !(id in impact && others.any { it in impact }) &&
                    !(ExerciseMeasurements.isMachine(id) &&
                        others.any(ExerciseMeasurements::isMachine))
            }
            .take(6)
            .map { id ->
                val fresh =
                    target(
                        id,
                        movement,
                        type,
                        request.experience,
                        effort.minimum().toInt()..effort.maximum().toInt(),
                        block.kind,
                        slot.target()!!.sets(),
                    )
                ExerciseCatalog.definition(id)!!.exercise() to
                    if (type == Type.INTERVALS) fresh.resized(seconds = slot.target()!!.seconds())
                    else fresh
            }
    }

    private const val SHORTEST = 180
    private const val LONGEST = 840
    private const val LONGEST_BEGINNER = 600

    private fun kit(item: Built): Set<ExerciseMetadata.EquipmentGroup> =
        item.slots
            .mapNotNull { ExerciseMetadataCatalog.find(it.exercise().id()) }
            .flatMap { it.equipment().alternatives()?.firstOrNull().orEmpty() }
            .map { it.group() }
            .toSet()

    /** 0.41: a short optional block after a programme's own strength exercises. */
    internal fun finisher(
        request: Request,
        context: Context,
        used: Set<String>,
        excluded: Set<String>,
        favourites: Set<String>,
        seconds: Int,
    ): Pair<WorkoutBlock, List<Slot>>? {
        val effort = effort(Type.LOW_IMPACT, request.experience, cap(context) != null)
        return circuit(
                "finisher",
                listOf(Movement.TRUNK, Movement.CARDIO),
                Type.LOW_IMPACT,
                request.copy(style = Style.TIMED),
                context,
                effort,
                seconds,
                seconds,
                used,
                excluded + MuscleWishes.exercises(request.spare),
                favourites,
            )
            ?.let {
                it.block.copy(
                    title = "Finisher",
                    purpose = WorkoutBlock.Purpose.FINISHER,
                    optional = true,
                ) to it.slots
            }
    }

    /** Ordinary sets from the existing planner, goal lifts first, cut to the time there is. */
    private fun strengthBlock(
        request: Request,
        context: Context,
        favourites: Set<String>,
        excluded: Set<String>,
        seconds: Int,
    ): Built? {
        // The workout around it has its own warm-up, so the block may use all of its time.
        val minutes = (seconds + ProgrammeTime.warmUpSeconds(seconds / 60)) / 60
        if (minutes < 20) return null
        val suggestion =
            try {
                GymNowWorkouts.generate(
                    "conditioning-strength",
                    REFERENCE,
                    GymNowWorkouts.Request(
                        minutes.coerceAtMost(90),
                        request.equipment,
                        if (context.spareLegs != null) GymNowWorkouts.Focus.UPPER
                        else GymNowWorkouts.Focus.FULL_BODY,
                        if (request.objective == Objective.STRENGTH_AND_FITNESS)
                            GymProgramme.Goal.STRENGTH
                        else GymProgramme.Goal.GENERAL,
                        request.experience,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                        variant = request.variant,
                        place = request.place,
                    ),
                    favourites,
                    excluded,
                    context.goals,
                )
            } catch (nothingFits: IllegalArgumentException) {
                return null
            }
        var slots =
            suggestion
                .definition()
                .slots()
                .filter { context.spareGrip == null || !pulls(it.exercise().id()) }
                .mapIndexed { index, slot -> slot.copy(id = "strength-${index + 1}") }
        val block =
            WorkoutBlock(
                "strength",
                "Strength",
                WorkoutBlock.Kind.SETS,
                WorkoutBlock.Purpose.STRENGTH,
            )
        while (slots.isNotEmpty() && WorkoutDuration.blockSeconds(block, slots) > seconds) {
            val group = slots.last().supersetGroup()
            slots = slots.dropLast(1).filter { group == null || it.supersetGroup() != group }
        }
        if (slots.isEmpty()) return null
        return Built(block.copy(slotIds = slots.map { it.id() }), slots, emptyList())
    }

    private fun pulls(id: String): Boolean {
        val roles = ExerciseMetadataCatalog.find(id)?.roles().orEmpty()
        return ExerciseMetadata.Role.HORIZONTAL_PULL in roles ||
            ExerciseMetadata.Role.VERTICAL_PULL in roles ||
            ExerciseMetadata.Role.CARRY in roles
    }

    private fun circuit(
        id: String,
        layout: List<Movement>,
        type: Type,
        request: Request,
        context: Context,
        effort: IntRange,
        seconds: Int,
        work: Int,
        used: Set<String>,
        excluded: Set<String>,
        favourites: Set<String>,
    ): Built? {
        val chosen = mutableListOf<Pair<Movement, String>>()
        for (movement in layout) {
            val suitable = candidates(movement, request, context, type, excluded + used)
            val possible =
                suitable
                    .filter { id -> chosen.none { it.second == id } }
                    .filter { fits(it, chosen) }
            // The last station is followed by the first of the next round (rule 3).
            val best =
                if (movement == layout.last() && chosen.size > 1 && grip(chosen.first().second))
                    possible.filterNot(::grip)
                else if (
                    // A row at the end is worth more than a grip-heavy hinge at the start.
                    chosen.isEmpty() &&
                        layout.last() == Movement.PULL &&
                        candidates(Movement.PULL, request, context, type, excluded + used)
                            .any(::grip)
                )
                    possible.filterNot(::grip).ifEmpty { possible }
                else possible
            if (best.isEmpty()) continue
            val seen = used + chosen.map { it.second }
            val fresh =
                best.sortedBy { id -> twins.any { id in it && it.any { other -> other in seen } } }
            // "Another version" moves through the best three; a favourite comes first at the start.
            val short = fresh.take(3)
            val pick =
                if (request.variant == 0) short.firstOrNull { it in favourites } ?: short.first()
                else short[request.variant % short.size]
            chosen += movement to pick
        }
        // The last station is followed by the first of the next round.
        while (chosen.size > 2 && grip(chosen.last().second) && grip(chosen.first().second)) chosen
            .removeAt(chosen.lastIndex)
        if (chosen.size == 2 && grip(chosen[0].second) && grip(chosen[1].second)) chosen.removeAt(1)
        if (chosen.size < 2) return null
        val kind =
            if (untimed(type, request)) WorkoutBlock.Kind.ROUNDS
            else request.style.kind ?: recommendedKind(type, request.experience)
        // More than two exercises in one minute leave no rest.
        if (request.style == Style.EMOM_TOGETHER)
            while (chosen.size > 2) chosen.removeAt(chosen.lastIndex)
        while (true) {
            val block = block(id, chosen, type, request, effort, kind, seconds, work)
            if (block != null)
                return progressed(block, type, request, context, effort, seconds, work).let {
                    if (request.ahead) planned(it, type, request, context, seconds, work) else it
                }
            if (chosen.size == 2) return null
            chosen.removeAt(chosen.lastIndex)
        }
    }

    /** A clock to beat suits neither someone learning the movements nor a tired day. */
    private fun untimed(type: Type, request: Request): Boolean =
        request.style == Style.FOR_TIME &&
            (request.experience == GymProgramme.Experience.BEGINNER || type == Type.EASY)

    private fun recommendedKind(
        type: Type,
        experience: GymProgramme.Experience,
    ): WorkoutBlock.Kind =
        when {
            type == Type.LOW_IMPACT || type == Type.EASY -> WorkoutBlock.Kind.TIMED
            type == Type.FULL_BODY && experience == GymProgramme.Experience.EXPERIENCED ->
                WorkoutBlock.Kind.TIMED
            else -> WorkoutBlock.Kind.ROUNDS
        }

    /** Rules 3, 4 and 6 against the stations already chosen. */
    private fun fits(id: String, chosen: List<Pair<Movement, String>>): Boolean =
        !(grip(id) && chosen.lastOrNull()?.second?.let(::grip) == true) &&
            !(id in impact && chosen.any { it.second in impact }) &&
            !(ExerciseMeasurements.isMachine(id) &&
                chosen.any { ExerciseMeasurements.isMachine(it.second) })

    private fun block(
        id: String,
        chosen: List<Pair<Movement, String>>,
        type: Type,
        request: Request,
        effort: IntRange,
        kind: WorkoutBlock.Kind,
        seconds: Int,
        work: Int,
    ): Built? {
        val beginner = request.experience == GymProgramme.Experience.BEGINNER
        val slotIds = chosen.indices.map { "$id-${it + 1}" }
        val base =
            WorkoutBlock(
                id,
                "Block ${id.substringAfter("block-", "1")}",
                WorkoutBlock.Kind.TIMED,
                WorkoutBlock.Purpose.CONDITIONING,
                slotIds,
                seconds = 60,
            )
        val together = request.style == Style.EMOM_TOGETHER
        val on = if (beginner) 30 else 40
        fun slots(sets: Int) =
            chosen.mapIndexed { index, (movement, exercise) ->
                Slot(
                    slotIds[index],
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    target(
                        exercise,
                        movement,
                        type,
                        request.experience,
                        effort,
                        kind,
                        sets,
                        on.takeIf { kind == WorkoutBlock.Kind.INTERVALS },
                        together,
                    ),
                    null,
                )
            }
        return when (kind) {
            WorkoutBlock.Kind.TIMED,
            WorkoutBlock.Kind.AMRAP -> {
                val length =
                    minOf(seconds, work, if (beginner) LONGEST_BEGINNER else LONGEST) / 30 * 30
                if (length < 120) null
                else
                    Built(
                        base.copy(kind = kind, seconds = length),
                        slots(1),
                        chosen.map { it.first },
                    )
            }
            WorkoutBlock.Kind.EMOM -> {
                val turns = if (together) 1 else chosen.size
                val rounds = minOf(seconds, work, 1200) / 60 / turns * turns
                if (rounds < maxOf(turns, 3)) null
                else
                    Built(
                        base.copy(
                            kind = kind,
                            seconds = null,
                            rounds = rounds,
                            workSeconds = 60,
                            alternating = !together,
                        ),
                        slots(1),
                        chosen.map { it.first },
                    )
            }
            WorkoutBlock.Kind.FOR_TIME ->
                (2..if (beginner) 4 else 5)
                    .map { rounds ->
                        capped(
                            Built(
                                base.copy(kind = kind, seconds = null, rounds = rounds),
                                slots(rounds),
                                chosen.map { it.first },
                            )
                        )
                    }
                    .lastOrNull {
                        it.block.seconds!! <= seconds && workSeconds(it.block, it.slots) <= work
                    }
            WorkoutBlock.Kind.INTERVALS -> {
                val off = if (beginner) 30 else 20
                val rounds =
                    minOf((seconds + off) / (on + off), work / on, 30) / chosen.size * chosen.size
                if (rounds < chosen.size) null
                else
                    Built(
                        base.copy(
                            kind = kind,
                            seconds = null,
                            rounds = rounds,
                            workSeconds = on,
                            restSeconds = off,
                        ),
                        slots(1),
                        chosen.map { it.first },
                    )
            }
            else -> {
                val between =
                    when (type) {
                        Type.ENDURANCE -> 40
                        Type.RUNNING_SUPPORT -> 30
                        else -> if (beginner) 30 else 20
                    }
                val round = if (type == Type.RUNNING_SUPPORT) 60 else if (beginner) 90 else 75
                fun of(rounds: Int) =
                    base.copy(
                        kind = WorkoutBlock.Kind.ROUNDS,
                        seconds = null,
                        rounds = rounds,
                        restSeconds = round,
                        stationRestSeconds = between,
                    )
                for (steps in request.style.steps(beginner)) {
                    val lead =
                        chosen.indices.firstOrNull {
                            chosen[it].first != Movement.CARDIO &&
                                chosen[it].first != Movement.TRUNK &&
                                slots(1)[it].target()!!.minimumReps() != null
                        } ?: break
                    val stations =
                        slots(steps.size).mapIndexed { index, slot ->
                            if (index != lead) slot
                            else
                                slot.copy(
                                    target =
                                        Target.ladder(
                                            steps.map { GymWorkoutDefinition.LadderStep(it) },
                                            slot.target()!!.effort(),
                                        )
                                )
                        }
                    val candidate = of(steps.size)
                    if (
                        WorkoutDuration.blockSeconds(candidate, stations) <= seconds &&
                            workSeconds(candidate, stations) <= work
                    )
                        return Built(candidate, stations, chosen.map { it.first })
                }
                val rounds =
                    (2..if (beginner) 4 else 5).lastOrNull {
                        val candidate = of(it)
                        val stations = slots(it)
                        WorkoutDuration.blockSeconds(candidate, stations) <= seconds &&
                            workSeconds(candidate, stations) <= work
                    } ?: return null
                Built(of(rounds), slots(rounds), chosen.map { it.first })
            }
        }
    }

    /** A time to stop at: a quarter more than the rounds are likely to take. */
    private fun capped(item: Built): Built {
        val likely = WorkoutDuration.blockSeconds(item.block.copy(seconds = null), item.slots)
        return Built(
            item.block.copy(seconds = (likely * 5 / 4 + 29) / 30 * 30),
            item.slots,
            item.movements,
            item.heavier,
            item.last,
        )
    }

    /** One more step than so far, planned and not earned, so it is offered with a condition. */
    private fun planned(
        item: Built,
        type: Type,
        request: Request,
        context: Context,
        seconds: Int,
        work: Int,
    ): Built {
        val protect = context.spareLegs != null || context.spareGrip != null
        val next = stepped(item, type, request.experience, context.spareLegs != null, protect)
        return next.takeIf { room(it, seconds, work) } ?: item
    }

    private fun room(item: Built, seconds: Int, work: Int): Boolean =
        (if (item.block.kind == WorkoutBlock.Kind.FOR_TIME) item.block.seconds!!
        else WorkoutDuration.blockSeconds(item.block, item.slots)) <= seconds &&
            workSeconds(item.block, item.slots) <= work

    private fun intervals(
        request: Request,
        context: Context,
        effort: IntRange,
        available: Int,
        notes: MutableList<String>,
    ): Built {
        val beginner = request.experience == GymProgramme.Experience.BEGINNER
        val options =
            machines(request).filter {
                !(context.spareGrip != null && grip(it)) &&
                    !(context.spareLegs != null && hardOnLegs(it))
            }
        val pool = options.ifEmpty { machines(request) }
        if (options.isEmpty())
            notes += "Every machine you have uses what should rest today, so go easier than usual."
        val machine = pool[request.variant % pool.size]
        val on = if (beginner) 60 else if (available >= 1500) 180 else 120
        val off = if (beginner) 60 else on
        // Beginners start with 8 minutes of work and others 12; progression adds one at a time.
        val start = (if (beginner) 480 else 720) / on
        val rounds = minOf(start, (available + off) / (on + off)).coerceAtLeast(1)
        val block =
            WorkoutBlock(
                "block-1",
                "Intervals",
                WorkoutBlock.Kind.INTERVALS,
                WorkoutBlock.Purpose.CONDITIONING,
                listOf("block-1-1"),
                rounds = rounds,
                workSeconds = on,
                restSeconds = off,
            )
        val slot =
            Slot(
                "block-1-1",
                ExerciseCatalog.definition(machine)!!.exercise(),
                Target(
                    1,
                    null,
                    null,
                    on.toLong(),
                    null,
                    EffortRange(EffortScale.RPE, effort.first.toDouble(), effort.last.toDouble()),
                    null,
                    null,
                ),
                null,
            )
        return progressed(
            Built(block, listOf(slot), listOf(Movement.CARDIO)),
            Type.INTERVALS,
            request,
            context,
            effort,
            available,
            INTERVAL_WORK,
        )
    }

    private const val INTERVAL_WORK = 1200

    // ---- Progression (section 7) ----

    /**
     * The same block as last time, or one step on from it. One thing changes at a time, and only
     * after repeated comparable workouts that were finished at the intended effort.
     */
    private fun progressed(
        fresh: Built,
        type: Type,
        request: Request,
        context: Context,
        effort: IntRange,
        seconds: Int,
        work: Int,
    ): Built {
        if (type == Type.EASY) return fresh
        val ids = fresh.slots.map { it.exercise().id() }
        val earlier =
            context.history
                .sortedByDescending { it.startedAt() }
                .flatMap { session -> session.blocks().map { session to it } }
                .filter { (session, record) ->
                    (context.asOf == null ||
                        !session.startedAt().isAfter(context.asOf) &&
                            context.asOf.getEpochSecond() - session.startedAt().getEpochSecond() <=
                                28 * DAY) &&
                        record.outcome != BlockOutcome.SKIPPED &&
                        record.block.kind == fresh.block.kind &&
                        record.block.alternating == fresh.block.alternating &&
                        record.stations.map { it.target()?.ladder().orEmpty().isNotEmpty() } ==
                            fresh.slots.map { it.target()!!.ladder().isNotEmpty() } &&
                        record.stations.map { it.exercise().id() } == ids &&
                        record.stations.all { it.target() != null }
                }
        val (_, last) = earlier.firstOrNull() ?: return fresh
        fun finished(record: BlockRecord): Boolean =
            record.outcome == BlockOutcome.COMPLETED &&
                (record.block.kind != WorkoutBlock.Kind.ROUNDS ||
                    record.rounds == null ||
                    record.rounds >= record.block.rounds!!) &&
                record.intervals.none { it.outcome != IntervalResult.Outcome.COMPLETED }
        fun conditioned(record: BlockRecord): Boolean =
            record.block.kind != WorkoutBlock.Kind.SETS && record.outcome != BlockOutcome.SKIPPED
        fun hard(session: StrengthSession) = (session.rpe() ?: 0.0) > effort.last + .5
        val before = lastTime(last)
        // The steps of a ladder stay; only the athlete's weight goes up.
        if (fresh.slots.any { it.target()!!.ladder().isNotEmpty() })
            return Built(
                fresh.block,
                fresh.slots,
                fresh.movements,
                earlier.size >= 2 &&
                    earlier.take(2).all { (session, record) ->
                        finished(record) && !hard(session)
                    } &&
                    fresh.slots.any { it.exercise().measurement().usesLoad() },
            )
        val latest = again(fresh, last, effort)
        fun fits(item: Built) = room(item, seconds, work)
        val chosen = if (fits(latest)) latest else fresh
        val repeat = Built(chosen.block, chosen.slots, chosen.movements, last = before)
        val recent = earlier.take(2)
        // Two such workouts in a row count too, even when they were different versions.
        val lastTwo =
            context.history
                .filter { session ->
                    session.blocks().any(::conditioned) &&
                        (context.asOf == null ||
                            context.asOf.getEpochSecond() - session.startedAt().getEpochSecond() in
                                0..14 * DAY)
                }
                .sortedByDescending { it.startedAt() }
                .take(2)
        if (
            recent.size == 2 &&
                recent.all { (session, record) -> hard(session) || !finished(record) } ||
                lastTwo.size == 2 &&
                    lastTwo.all { session ->
                        hard(session) ||
                            session.blocks().filter(::conditioned).any {
                                !it.block.optional && !finished(it)
                            }
                    }
        )
            return eased(repeat).takeIf(::fits) ?: repeat
        val same =
            earlier.takeWhile { (session, record) ->
                finished(record) &&
                    !hard(session) &&
                    record.block.copy(id = "x", title = "x", slotIds = emptyList()) ==
                        last.block.copy(id = "x", title = "x", slotIds = emptyList()) &&
                    record.stations.map { it.target() } == last.stations.map { it.target() }
            }
        val rated = same.take(2).count { it.first.rpe() != null } == 2
        // After more than two weeks away the last level comes first again.
        val away =
            context.asOf != null &&
                context.asOf.getEpochSecond() - earlier.first().first.startedAt().getEpochSecond() >
                    14 * DAY
        val held = away || context.caution || context.feeling == Feeling.MILD
        if (held || same.isEmpty()) return repeat
        // Rounds taken away after hard weeks come back first, one after each good workout: the
        // athlete has managed them before.
        val usual = fresh.block.rounds
        if (type != Type.INTERVALS && usual != null && repeat.block.rounds!! < usual) {
            val step =
                if (repeat.block.kind.counted() || !WorkoutBlocks.takesTurns(repeat.block)) 1
                else ids.size
            rounds(repeat, repeat.block.rounds + step).takeIf(::fits)?.let {
                return it
            }
        }
        if (!(rated || same.size >= 3)) return repeat
        // Near a hard run or a climb only repetitions grow, and never those of the legs.
        val protect = context.spareLegs != null || context.spareGrip != null
        val next = stepped(repeat, type, request.experience, context.spareLegs != null, protect)
        if (next !== repeat && fits(next)) return next
        val loaded = repeat.slots.any { it.exercise().measurement().usesLoad() }
        return Built(
            repeat.block,
            repeat.slots,
            repeat.movements,
            loaded && next === repeat && !protect,
            before,
        )
    }

    private fun WorkoutBlock.Kind.counted() =
        this == WorkoutBlock.Kind.ROUNDS || this == WorkoutBlock.Kind.FOR_TIME

    /** What the athlete recorded, never what was planned. */
    private fun lastTime(record: BlockRecord): String? =
        when (record.block.kind) {
            WorkoutBlock.Kind.TIMED,
            WorkoutBlock.Kind.AMRAP ->
                record.rounds
                    ?.takeIf { it > 0 && record.outcome == BlockOutcome.COMPLETED }
                    ?.let {
                        "you recorded $it ${if (it == 1) "round" else "rounds"} last time. Match that with good form first; one more is progress."
                    }
            WorkoutBlock.Kind.FOR_TIME ->
                record.elapsedSeconds
                    ?.takeIf { record.outcome == BlockOutcome.COMPLETED }
                    ?.let {
                        "it took you ${org.racedaydreams.domain.presentation.WorkoutBlockText.clock((it * 1000).toLong())} last time. Good form comes before a faster time."
                    }
            else -> null
        }

    /** Last time's prescription with today's identities and effort. */
    private fun again(fresh: Built, last: BlockRecord, effort: IntRange): Built =
        Built(
            fresh.block.copy(
                // A timed block follows today's plan; its rounds show the progress.
                seconds = fresh.block.seconds,
                rounds = last.block.rounds,
                workSeconds = last.block.workSeconds,
                restSeconds = last.block.restSeconds,
                stationRestSeconds = last.block.stationRestSeconds,
                alternating = last.block.alternating,
            ),
            fresh.slots.zip(last.stations).map { (slot, before) ->
                val target = before.target()!!
                slot.copy(
                    target =
                        target.copy(
                            effort =
                                EffortRange(
                                    EffortScale.RPE,
                                    effort.first.toDouble(),
                                    effort.last.toDouble(),
                                ),
                            referenceLoadKg = null,
                            ladder = emptyList(),
                        )
                )
            },
            fresh.movements,
        )

    private fun rounds(item: Built, rounds: Int): Built =
        Built(
                item.block.copy(rounds = rounds),
                if (!item.block.kind.counted()) item.slots
                else item.slots.map { it.copy(target = it.target()!!.resized(sets = rounds)) },
                item.movements,
                last = item.last,
            )
            .let { if (it.block.kind == WorkoutBlock.Kind.FOR_TIME) capped(it) else it }

    private fun Target.resized(
        sets: Int = sets(),
        reps: IntRange? = minimumReps()?.let { it..maximumReps()!! },
        seconds: Long? = seconds(),
    ) =
        copy(
            sets = sets,
            minimumReps = reps?.first,
            maximumReps = reps?.last,
            seconds = seconds,
            ladder = emptyList(),
        )

    private fun eased(item: Built): Built {
        val block = item.block
        return when (block.kind) {
            WorkoutBlock.Kind.ROUNDS,
            WorkoutBlock.Kind.FOR_TIME,
            WorkoutBlock.Kind.INTERVALS ->
                if (block.rounds!! > 2) rounds(item, block.rounds - 1) else item
            WorkoutBlock.Kind.EMOM -> {
                val turns = if (block.alternating) item.slots.size else 1
                if (block.rounds!! > maxOf(turns, 3)) rounds(item, block.rounds - turns) else item
            }
            else ->
                if (block.seconds!! > 180)
                    Built(block.copy(seconds = block.seconds - 60), item.slots, item.movements)
                else item
        }
    }

    private val legs =
        setOf(Movement.SQUAT, Movement.SINGLE_LEG, Movement.HINGE, Movement.CALF, Movement.CARDIO)

    private fun stepped(
        item: Built,
        type: Type,
        experience: GymProgramme.Experience,
        holdLegs: Boolean,
        repetitionsOnly: Boolean,
    ): Built {
        val block = item.block
        if (type == Type.INTERVALS && repetitionsOnly) return item
        if (type == Type.INTERVALS) {
            val more = rounds(item, block.rounds!! + 1)
            if (workSeconds(more.block, more.slots) <= INTERVAL_WORK) return more
            val longer = block.workSeconds!! + 30
            // Longer efforts keep the total work the same rather than adding both.
            return Built(
                block.copy(rounds = INTERVAL_WORK / longer, workSeconds = longer),
                item.slots.map {
                    it.copy(target = it.target()!!.resized(seconds = longer.toLong()))
                },
                item.movements,
            )
        }
        if (item.slots.any { it.target()!!.ladder().isNotEmpty() }) return item
        // A little more work and a little less rest in the same minute; nothing else changes.
        if (block.kind == WorkoutBlock.Kind.INTERVALS) {
            val work = block.workSeconds!! + 5
            val rest = (block.restSeconds ?: 0) - 5
            val least = if (experience == GymProgramme.Experience.BEGINNER) 25 else 15
            if (repetitionsOnly || rest < least) return item
            return Built(
                block.copy(workSeconds = work, restSeconds = rest),
                item.slots.map { slot ->
                    val sides =
                        ExerciseConventions.count(slot.exercise().id()) ==
                            ExerciseConventions.Count.EACH_SIDE
                    if (slot.target()!!.seconds() == null) slot
                    else
                        slot.copy(
                            target =
                                slot
                                    .target()!!
                                    .resized(seconds = (if (sides) work / 2 else work).toLong())
                        )
                },
                item.movements,
                last = item.last,
            )
        }
        // Two more repetitions still leave about 15 seconds of the minute to rest.
        if (block.kind == WorkoutBlock.Kind.EMOM) {
            if (!block.alternating) return item
            var more = false
            val slots =
                item.slots.zip(item.movements).map { (slot, movement) ->
                    val target = slot.target()!!
                    if (
                        target.maximumReps() != 10 ||
                            movement == Movement.CARDIO ||
                            holdLegs && movement in legs
                    )
                        slot
                    else {
                        more = true
                        slot.copy(target = target.resized(reps = 10..12))
                    }
                }
            return if (more) Built(block, slots, item.movements) else item
        }
        // Rounds in a timed block already grow as the athlete gets fitter.
        if (!block.kind.counted()) return item
        var moved = false
        val slots =
            item.slots.zip(item.movements).map { (slot, movement) ->
                val target = slot.target()!!
                val sides =
                    ExerciseConventions.count(slot.exercise().id()) ==
                        ExerciseConventions.Count.EACH_SIDE
                val next =
                    if (
                        target.minimumReps() == null ||
                            movement == Movement.CARDIO ||
                            holdLegs && movement in legs
                    )
                        null
                    else reps(type, sides).firstOrNull { it.first > target.minimumReps()!! }
                if (next == null) slot
                else {
                    moved = true
                    slot.copy(target = target.resized(reps = next))
                }
            }
        if (moved)
            return Built(block, slots, item.movements, last = item.last).let {
                if (block.kind == WorkoutBlock.Kind.FOR_TIME) capped(it) else it
            }
        if (repetitionsOnly) return item
        if (type == Type.ENDURANCE && (block.stationRestSeconds ?: 0) > 30)
            return Built(block.copy(stationRestSeconds = 30), slots, item.movements)
        val most = if (experience == GymProgramme.Experience.BEGINNER) 4 else 5
        // Loaded stations go up in weight, which only the athlete's equipment can decide.
        val loaded = item.slots.any { it.exercise().measurement().usesLoad() }
        return if (!loaded && block.rounds!! < most) rounds(item, block.rounds + 1) else item
    }

    // ---- Words ----

    /** Conditioning never trains a goal lift, so an athlete with one is told where it belongs. */
    private fun goalLeftOut(
        type: Type,
        slots: List<Slot>,
        request: Request,
        context: Context,
    ): String? {
        if (type == Type.EASY || request.capabilities != null) return null
        val done = slots.map { it.exercise().id() }.toSet()
        val lift =
            context.goals.goals.mapNotNull { it.exerciseId }.firstOrNull { it !in done }
                ?: return null
        val name = ExerciseCatalog.definition(lift)?.exercise()?.name() ?: return null
        return "Your $name goal isn't practised in this workout. A strength workout trains it, and so does Strength and fitness when time and equipment allow."
    }

    private fun missing(
        type: Type,
        built: List<Built>,
        strength: Boolean,
        request: Request,
        context: Context,
    ): List<String> {
        if (strength || type == Type.INTERVALS || type == Type.RUNNING_SUPPORT) return emptyList()
        val have = built.flatMap { it.movements }.map { it.label }.toSet()
        val pullUnloaded =
            context.spareGrip == null &&
                built.flatMap { it.slots }.any { it.exercise().id() == "prone-swimmer" } &&
                built.flatMap { it.slots }.none { grip(it.exercise().id()) }
        val out =
            listOf(Movement.SQUAT, Movement.HINGE, Movement.PUSH, Movement.PULL, Movement.TRUNK)
                .map { it.label }
                .filter { it !in have }
        return listOfNotNull(
            out.takeIf { it.isNotEmpty() }?.let { "Not included today: ${it.joinToString(", ")}." },
            if (pullUnloaded)
                if (Equipment.DUMBBELLS in request.kit || Equipment.KETTLEBELLS in request.kit)
                    "There is no supported row here, so prone swimmers work the upper back lightly. A bench or a sturdy chair adds a row."
                else
                    "There is no true pulling exercise without weights, a band or a bar; prone swimmers work the upper back lightly."
            else null,
        )
    }

    private fun explanation(
        type: Type,
        request: Request,
        effort: IntRange,
        built: List<Built>,
        context: Context,
    ): String {
        val words =
            when {
                effort.last <= 4 -> "easy enough to chat"
                effort.last <= 6 -> "short sentences only"
                else -> "a few words at a time"
            }
        val parts =
            mutableListOf(
                "${type.title}: ${type.aim}.",
                "Conditioning effort is ${effort.first}–${effort.last} out of 10: $words. Finish each exercise with two or three good repetitions left.",
            )
        val kinds = built.map { it.block.kind }.toSet()
        if (WorkoutBlock.Kind.AMRAP in kinds)
            parts += "AMRAP means as many good rounds as you can keep steady, not a race."
        if (WorkoutBlock.Kind.EMOM in kinds)
            parts +=
                if (built.any { it.block.kind == WorkoutBlock.Kind.EMOM && !it.block.alternating })
                    "Start the exercises together each minute and rest for what is left of it."
                else "Start one exercise each minute and rest for what is left of it."
        if (WorkoutBlock.Kind.FOR_TIME in kinds)
            parts +=
                "For time means a steady pace with good form, not a sprint. Stop at the time shown, even with rounds left."
        if (WorkoutBlock.Kind.SETS in kinds)
            parts += "Strength comes first, with full rest, while you are fresh."
        if (context.goals.goals.any { it.exerciseId != null })
            parts += "Your goal lifts keep their own sets and are never used in a circuit."
        if (request.experience == GymProgramme.Experience.BEGINNER)
            parts += "Learn each movement first; speed comes later."
        parts +=
            "Choose weights you can control; none has been guessed. Stop for pain, dizziness or chest symptoms. This does not change a programme."
        return parts.joinToString(" ")
    }

    private val REFERENCE = Instants.ofEpochSecond(1577836800, 0)
}
