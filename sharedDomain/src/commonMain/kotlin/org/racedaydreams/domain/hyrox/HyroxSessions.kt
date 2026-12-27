package org.racedaydreams.domain.hyrox

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.GymWorkoutDefinition.EffortRange
import org.racedaydreams.domain.strength.GymWorkoutDefinition.EffortScale
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Target
import org.racedaydreams.domain.time.*

/**
 * 0.35: a run inside a workout. It is recorded like any other station, by distance and time, but it
 * is running: it never counts as strength work, and it may appear more than once in one workout.
 */
object RunSegment {
    const val ID = "run-segment"

    val exercise =
        StrengthExercise(
            ID,
            "Run",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            false,
            StrengthExercise.MeasurementProfile.DISTANCE,
        )

    /** The same run, prescribed and recorded by time. Its distance may be added. */
    val timed =
        StrengthExercise(
            ID,
            "Run",
            StrengthExercise.Region.LOWER,
            StrengthExercise.Mode.BODYWEIGHT,
            false,
            StrengthExercise.MeasurementProfile.DURATION,
        )

    @JvmStatic fun matches(exerciseId: String?): Boolean = exerciseId == ID

    /** The app's own definition, unchanged: storage accepts nothing else under this identity. */
    @JvmStatic fun isRun(value: StrengthExercise?): Boolean = value == exercise || value == timed
}

/** Stored with each block of a workout, so a session's kind is never guessed from its title. */
val WorkoutBlock.Purpose.hyrox: Boolean
    get() =
        this == WorkoutBlock.Purpose.STATIONS ||
            this == WorkoutBlock.Purpose.RUN_AND_STATIONS ||
            this == WorkoutBlock.Purpose.PART_SIMULATION ||
            this == WorkoutBlock.Purpose.FULL_SIMULATION

val WorkoutBlock.Purpose.simulation: Boolean
    get() =
        this == WorkoutBlock.Purpose.PART_SIMULATION || this == WorkoutBlock.Purpose.FULL_SIMULATION

val GymWorkoutDefinition.isHyrox: Boolean
    get() = structure()?.blocks?.any { it.purpose.hyrox } == true

/** 0.35: how much of a station to train, one step at a time. Sources and labels: 19A §6. */
object HyroxDose {
    /** Work in one effort, easiest first; the last is the race amount. */
    fun ladder(station: HyroxStation): List<Int> =
        when (station) {
            HyroxStation.SKI,
            HyroxStation.ROW -> listOf(250, 500, 750, 1000)
            HyroxStation.SLED_PUSH,
            HyroxStation.SLED_PULL -> listOf(10, 20, 30, 50)
            HyroxStation.BURPEE_BROAD_JUMP -> listOf(10, 20, 40, 80)
            HyroxStation.FARMERS_CARRY -> listOf(40, 80, 120, 200)
            HyroxStation.SANDBAG_LUNGE -> listOf(10, 20, 40, 60, 100)
            HyroxStation.WALL_BALL -> listOf(10, 15, 25, 40, 60, 100)
        }

    /**
     * The most of one station in a workout, as a share of the race amount. Machines and carries
     * allow more than jumping, lunging and squatting. Product judgement.
     */
    fun most(station: HyroxStation, beginner: Boolean): Double =
        when (station) {
            HyroxStation.SKI,
            HyroxStation.ROW,
            HyroxStation.FARMERS_CARRY -> 3.0
            HyroxStation.SLED_PUSH,
            HyroxStation.SLED_PULL -> 2.4
            else -> 1.5
        } * if (beginner) 2.0 / 3 else 1.0

    data class Dose(
        val work: Int,
        /** A load the athlete has used, or one step from it. Null when they should choose. */
        val loadKg: Double?,
        val step: Int,
        val reason: Reason,
    )

    /** Why an amount was chosen. Said once for all the stations it is true of. */
    enum class Reason(val text: String) {
        SHORT("Short starts, as these are not assessed yet"),
        PLANNED("Growing step by step; repeat an earlier amount if you have not done one yet"),
        SAID("Based on what you said you can do"),
        RETURNING("Below your older results, as they are over four weeks ago"),
        HEAVIER("The same distance as last time with a little more weight"),
        FURTHER("One step on from your results"),
        LESS("Less than you have done, on purpose"),
        SAME("The same as your results"),
        RACE("The race amount"),
        STAND_IN("Trained another way, with similar muscles but not the same station"),
    }

    /**
     * What to do next at one station. [planned] is how many weeks of steady training the plan has
     * already set aside for growing; distance or repetitions grow first, then load.
     */
    fun next(
        state: HyroxAssessment.Station,
        race: HyroxRace,
        today: LocalDate,
        phase: HyroxPhase,
        planned: Int,
        ease: Boolean,
        rounds: Int = 1,
        /** Station work goes on, so a station that waits six weeks for its turn is not a break. */
        training: Boolean = false,
    ): Dose {
        val ladder = ladder(state.station)
        val recent =
            state.efforts.filter {
                today.toEpochDay() - it.date.toEpochDay() <= if (training) 42 else 28
            }
        val source = recent.ifEmpty { state.efforts }
        // One workout, such as a simulation, moves an amount up by one step at most.
        val known =
            source
                .groupBy { it.workoutId }
                .values
                .mapNotNull { rows -> rows.mapNotNull { it.work }.maxOrNull() }
                .map { work -> ladder.indexOfLast { it <= work }.coerceAtLeast(0) }
                .sortedDescending()
                .let { steps ->
                    if (steps.size < 2) steps.firstOrNull() else minOf(steps[0], steps[1] + 1)
                }
        val returning = known != null && recent.isEmpty()
        val base =
            when {
                known != null -> if (returning) maxOf(0, known - 1) else known
                race.confidence[state.station] == StationConfidence.RACE_READY -> 2
                race.confidence[state.station] == StationConfidence.PRACTISED -> 1
                else -> 0
            }
        // One step after two weeks at an amount that the latest workout reached again.
        val done = recent.groupBy { it.workoutId }.values
        val grow =
            known != null &&
                recent.any {
                    (it.work ?: 0.0) >= ladder[known] &&
                        today.toEpochDay() - it.date.toEpochDay() >= 14
                } &&
                done
                    .maxBy { rows -> rows.maxOf { it.date.toEpochDay() } }
                    .any { (it.work ?: 0.0) >= ladder[known] }
        // Never more than twice the work of one station in the largest recent workout, so one long
        // effort in a simulation does not become many of them.
        val most = done.maxOfOrNull { rows -> rows.sumOf { it.work ?: 0.0 } }
        val careful =
            if (most == null) ladder.lastIndex
            else ladder.indexOfLast { it * rounds <= most * 2 }.coerceAtLeast(0)
        // The race amount in one go belongs to the race-specific phase.
        val top =
            when (phase) {
                HyroxPhase.GENERAL -> if (race.beginner) 1 else 2
                HyroxPhase.BUILD -> ladder.lastIndex - if (race.beginner) 2 else 1
                HyroxPhase.SPECIFIC -> ladder.lastIndex - if (race.beginner) 1 else 0
                HyroxPhase.TAPER -> 1
            }.coerceIn(0, ladder.lastIndex)
        val ceiling =
            if (phase == HyroxPhase.TAPER) top else maxOf(top, minOf(base, ladder.lastIndex - 1))
        val whole = ladder.last() * most(state.station, race.beginner)
        val room = ladder.indexOfLast { it * rounds <= whole }.coerceAtLeast(0)
        val from = minOf(base + if (grow) 1 else 0, careful)
        val step = (from + planned - if (ease) 1 else 0).coerceIn(0, minOf(ceiling, room))
        val target = state.prescription.loadKg
        val sessions = recent.filter { it.loadKg != null }.groupBy { it.workoutId }.values
        val latest = sessions.firstOrNull()?.mapNotNull { it.loadKg }?.maxOrNull()
        // Only one thing grows: a heavier load waits until the amount of work has stopped growing.
        val ready =
            target != null &&
                latest != null &&
                latest < target &&
                !ease &&
                phase != HyroxPhase.TAPER &&
                step == base &&
                sessions.take(2).size == 2 &&
                sessions.take(2).all { rows ->
                    rows.any { it.loadKg == latest && (it.work ?: 0.0) >= ladder[step] }
                }
        val load =
            when {
                latest == null -> null
                ready -> minOf(target!!, kotlin.math.ceil(latest * 1.1 / 2) * 2)
                else -> latest
            }
        val reason =
            when {
                known == null && planned > 0 && step > base -> Reason.PLANNED
                known == null && race.confidence[state.station] == null -> Reason.SHORT
                known == null -> Reason.SAID
                returning -> Reason.RETURNING
                ready -> Reason.HEAVIER
                step > base -> Reason.FURTHER
                step < base -> Reason.LESS
                else -> Reason.SAME
            }
        return Dose(ladder[step], load, step, reason)
    }
}

/** 0.35: builds one HYROX workout in the ordinary workout format. Nothing here is saved. */
object HyroxSessions {
    enum class Kind(val title: String, val purpose: WorkoutBlock.Purpose) {
        STATIONS("HYROX stations", WorkoutBlock.Purpose.STATIONS),
        MIXED("HYROX runs and stations", WorkoutBlock.Purpose.RUN_AND_STATIONS),
        PART("HYROX part simulation", WorkoutBlock.Purpose.PART_SIMULATION),
        FULL("HYROX race simulation", WorkoutBlock.Purpose.FULL_SIMULATION),
        EASY("Easy station practice", WorkoutBlock.Purpose.STATIONS),
    }

    data class Request(
        val kind: Kind,
        val race: HyroxRace,
        val phase: HyroxPhase,
        val minutes: Int,
        /** Results are read as of this day, whenever the workout itself is. */
        val today: LocalDate,
        val stations: List<HyroxAssessment.Station>,
        /** Real equipment for substitutes and strength. */
        val equipment: Set<ExerciseMetadata.Equipment>,
        val excluded: Set<String> = emptySet(),
        /** Weeks of steady training already planned since the results in [stations]. */
        val planned: Int = 0,
        /** Position in the plan. */
        val turn: Int = 0,
        /** The turn each station was last planned in, so that all of them take turns. */
        val lastTurn: Map<HyroxStation, Int> = emptyMap(),
        /** How many part simulations came before; the two halves of the race take turns. */
        val part: Int = 0,
        /** Stations to train first because results or the athlete say they need it. */
        val first: List<HyroxStation> = emptyList(),
        val avoid: Set<HyroxStation> = emptySet(),
        /** The last completed runs-and-stations level, or null. */
        val runLevel: Int? = null,
        val ease: Boolean = false,
        /** Existing strength exercises to keep in front of the stations. */
        val strength: List<Slot> = emptyList(),
        /** The athlete's own simulation. Its length is theirs, so [minutes] does not limit it. */
        val setup: HyroxSimulations.Setup? = null,
        /** Station workouts were done in the last two weeks. */
        val training: Boolean = false,
    )

    data class Session(
        val definition: GymWorkoutDefinition,
        val minutes: Int,
        val explanation: String,
        /** Race stations trained with another exercise, in words. */
        val substitutes: List<String>,
        val stations: List<HyroxStation> = emptyList(),
    )

    /** One change at a time: more rounds, then longer runs. */
    val runLevels: List<Pair<Int, Int>> =
        listOf(2 to 400, 3 to 400, 3 to 600, 3 to 800, 4 to 800, 4 to 1000, 5 to 1000)

    /** The same work with other equipment. It builds similar strength and is never the station. */
    private val substitutes: Map<HyroxStation, List<String>> =
        mapOf(
            HyroxStation.SKI to
                listOf("rowing-machine", "air-bike", "lat-pulldown", "banded-row", "inverted-row"),
            HyroxStation.SLED_PUSH to
                listOf("leg-press", "step-up", "box-step-up", "goblet-squat", "bodyweight-squat"),
            HyroxStation.SLED_PULL to
                listOf(
                    "seated-cable-row",
                    "dumbbell-row",
                    "barbell-row",
                    "banded-row",
                    "inverted-row",
                ),
            HyroxStation.BURPEE_BROAD_JUMP to
                listOf("burpee", "squat-thrust", "mountain-climber", "step-jack"),
            HyroxStation.ROW to
                listOf("ski-erg", "air-bike", "stationary-bike", "curved-treadmill", "banded-row"),
            HyroxStation.FARMERS_CARRY to listOf("suitcase-carry", "sandbag-carry", "plank"),
            HyroxStation.SANDBAG_LUNGE to
                listOf(
                    "walking-lunge",
                    "reverse-lunge",
                    "bodyweight-walking-lunge",
                    "reverse-lunge-bodyweight",
                ),
            HyroxStation.WALL_BALL to
                listOf(
                    "kettlebell-thruster",
                    "barbell-thruster",
                    "goblet-squat",
                    "bodyweight-squat",
                ),
        )

    /** Exercises that can stand in for [station] with [equipment], best first. */
    fun alternatives(
        station: HyroxStation,
        equipment: Set<ExerciseMetadata.Equipment>,
        excluded: Set<String> = emptySet(),
        experience: GymProgramme.Experience = GymProgramme.Experience.BEGINNER,
    ): List<String> =
        substitutes.getValue(station).filter { id ->
            val metadata = ExerciseMetadataCatalog.find(id)
            id !in excluded &&
                metadata != null &&
                metadata.equipment().availableWith(equipment) &&
                metadata.suitability().appropriateFor(experience)
        }

    /** The stations an exercise was training: the real one, or every one it can stand in for. */
    internal fun trained(exerciseId: String?): Set<HyroxStation> =
        HyroxStation.of(exerciseId)?.let { setOf(it) }
            ?: substitutes.filterValues { exerciseId in it }.keys

    /** Hard on the legs the day before running, or for landing. */
    val legs =
        setOf(
            HyroxStation.SLED_PUSH,
            HyroxStation.BURPEE_BROAD_JUMP,
            HyroxStation.SANDBAG_LUNGE,
            HyroxStation.WALL_BALL,
        )

    val grip =
        setOf(
            HyroxStation.SKI,
            HyroxStation.SLED_PULL,
            HyroxStation.ROW,
            HyroxStation.FARMERS_CARRY,
        )

    /** How much work one session may hold; exercise choice stays with [level]. */
    private fun limitLevel(request: Request) =
        if (request.race.experience == HyroxExperience.EXPERIENCED)
            GymProgramme.Experience.EXPERIENCED
        else level(request)

    private fun level(request: Request) =
        if (request.race.beginner) GymProgramme.Experience.BEGINNER
        else GymProgramme.Experience.INTERMEDIATE

    /** Stations that take turns, limiting ones first, then those longest unseen. In race order. */
    fun choose(request: Request, count: Int): List<HyroxStation> {
        // What would really be trained; a station nothing can stand in for does not take a turn.
        val trains =
            HyroxStation.entries
                .associateWith { station ->
                    if (
                        station in request.race.equipment && station.exerciseId !in request.excluded
                    )
                        station.exerciseId
                    else
                        alternatives(
                                station,
                                request.equipment,
                                request.excluded + request.strength.map { it.exercise().id() },
                                level(request),
                            )
                            .firstOrNull()
                }
                .filterValues { it != null }
        val possible = trains.keys.filter { it !in request.avoid }.ifEmpty { trains.keys.toList() }
        // A wanted station joins every second turn, not every one.
        val order = possible.sortedBy { request.lastTurn[it] ?: -1 }
        val wanted =
            order.filter { it in request.first }.takeIf { request.turn % 2 == 1 }.orEmpty().take(1)
        val chosen = mutableListOf<HyroxStation>()
        for (station in wanted + order) {
            if (chosen.size == count) break
            if (station in chosen || chosen.any { trains[it] == trains[station] }) continue
            // One jumping or lunging station is enough for someone new.
            if (request.race.beginner && station in impactful && chosen.any { it in impactful })
                continue
            chosen += station
        }
        return chosen.sortedBy { it.ordinal }
    }

    private val impactful = setOf(HyroxStation.BURPEE_BROAD_JUMP, HyroxStation.SANDBAG_LUNGE)

    private class Work(
        val exercise: StrengthExercise,
        val target: Target,
        val reason: HyroxDose.Reason,
        val weight: String?,
    )

    private fun effort(request: Request): EffortRange {
        val range =
            when (request.kind) {
                Kind.EASY -> 3.0 to 4.0
                Kind.STATIONS ->
                    if (request.race.beginner || request.ease) 5.0 to 6.0 else 6.0 to 7.0
                Kind.MIXED -> if (request.race.beginner || request.ease) 5.0 to 6.0 else 6.0 to 7.0
                Kind.PART -> if (request.race.beginner) 5.0 to 6.0 else 7.0 to 8.0
                Kind.FULL -> 7.0 to 8.0
            }
        return EffortRange(EffortScale.RPE, range.first, range.second)
    }

    private fun station(
        request: Request,
        station: HyroxStation,
        sets: Int,
        used: Set<String>,
        race: Boolean,
    ): Work? {
        val effort = effort(request)
        val state = request.stations.first { it.station == station }
        val dose =
            HyroxDose.next(
                state,
                request.race,
                request.today,
                request.phase,
                if (request.kind == Kind.EASY) 0 else request.planned / 3,
                request.ease || request.kind == Kind.EASY,
                sets,
                request.training,
            )
        val real = station in request.race.equipment && station.exerciseId !in request.excluded
        if (real) {
            if (station.exerciseId in used) return null
            val exercise = ExerciseCatalog.definition(station.exerciseId)!!.exercise()
            val distance =
                ExerciseMeasurements.profiles(station.exerciseId).firstOrNull { it.usesDistance() }
            val shown =
                if (distance == null) exercise
                else ExerciseMeasurements.recordedBy(exercise, distance)
            val amount =
                if (race) HyroxSimulations.amount(state.prescription, request.setup?.share ?: 1.0)
                else dose.work
            // The app never writes a race weight the athlete has not used into their workout.
            val load = dose.loadKg?.takeIf { shown.measurement().usesLoad() }
            val target =
                if (shown.measurement().usesDistance())
                    Target(sets, null, null, null, amount.toDouble(), effort, null, load)
                else Target(sets, amount, amount, null, null, effort, null, load)
            return Work(
                shown,
                target,
                if (race) HyroxDose.Reason.RACE else dose.reason,
                state.prescription.loadLabel,
            )
        }
        val id =
            alternatives(station, request.equipment, request.excluded + used, level(request))
                .firstOrNull() ?: return null
        val exercise = ExerciseCatalog.definition(id)!!.exercise()
        val profile = exercise.measurement()
        val target =
            when {
                profile.usesDuration() ->
                    Target(
                        sets,
                        null,
                        null,
                        if (request.race.beginner) 60L else 90L,
                        null,
                        effort,
                        null,
                        null,
                    )
                profile.usesDistance() -> Target(sets, null, null, null, 40.0, effort, null, null)
                else -> {
                    val sides = ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE
                    val reps = if (sides) 8 else 12
                    Target(sets, reps, reps + 2, null, null, effort, null, null)
                }
            }
        return Work(exercise, target, HyroxDose.Reason.STAND_IN, null)
    }

    private fun run(metres: Int, sets: Int, request: Request): Target {
        val beginner = request.race.beginner
        val effort =
            when (request.kind) {
                Kind.PART,
                Kind.FULL -> if (beginner) 5.0 to 6.0 else 6.0 to 7.0
                else ->
                    if (beginner || request.phase != HyroxPhase.SPECIFIC) 4.0 to 5.0 else 5.0 to 6.0
            }
        return Target(
            sets,
            null,
            null,
            null,
            metres.toDouble(),
            EffortRange(EffortScale.RPE, effort.first, effort.second),
            null,
            null,
        )
    }

    /** Null when nothing useful fits: the day then stays as it was. */
    fun build(workoutId: String, revision: Int, at: Instant, request: Request): Session? {
        val total = request.minutes * 60
        val preparation = if (request.minutes < 30) 180 else if (request.minutes < 60) 360 else 600
        val cooldown = if (request.minutes < 30) 60 else 180
        val why = linkedMapOf<HyroxDose.Reason, MutableList<String>>()
        val weights = mutableListOf<String>()
        val swapped = mutableListOf<String>()
        val planned = mutableListOf<HyroxStation>()
        val used = request.strength.map { it.exercise().id() }.toMutableSet()

        fun works(
            stations: List<HyroxStation>,
            sets: Int,
            race: Boolean,
        ): List<Pair<HyroxStation, Work>> {
            why.clear()
            weights.clear()
            swapped.clear()
            planned.clear()
            val seen = used.toMutableSet()
            return stations.mapNotNull { id ->
                station(request, id, sets, seen, race)?.let { work ->
                    seen += work.exercise.id()
                    planned += id
                    val name = id.label.lowercase().replace("skierg", "SkiErg")
                    why.getOrPut(work.reason) { mutableListOf() } +=
                        if (work.reason == HyroxDose.Reason.STAND_IN)
                            "$name (${work.exercise.name().lowercase()})"
                        else name
                    work.weight?.let { weights += "$name $it" }
                    if (work.exercise.id() != id.exerciseId) swapped += id.label
                    id to work
                }
            }
        }

        fun assemble(block: WorkoutBlock, slots: List<Slot>): Session? {
            val lifting =
                if (request.strength.isEmpty()) null
                else
                    WorkoutBlock(
                        "strength",
                        "Strength",
                        WorkoutBlock.Kind.SETS,
                        WorkoutBlock.Purpose.STRENGTH,
                        request.strength.map { it.id() },
                        transitionSeconds = 120,
                    )
            val stamped = block.copy(id = "hyrox-${fingerprint(slots, block)}")
            val structure =
                WorkoutStructure(null, preparation, cooldown, listOfNotNull(lifting, stamped))
            val all = request.strength + slots
            val seconds = WorkoutDuration.structuredSeconds(all, structure)
            if (request.kind != Kind.FULL && request.setup == null && seconds > total) return null
            val modified =
                request.kind == Kind.FULL &&
                    (swapped.isNotEmpty() || slots.size != 16 || request.setup?.full == false)
            val title =
                when {
                    modified -> "HYROX modified simulation"
                    lifting != null -> "Strength and ${request.kind.title.removePrefix("HYROX ")}"
                    else -> request.kind.title
                }
            return Session(
                GymWorkoutDefinition(
                    workoutId,
                    revision,
                    at,
                    title,
                    all,
                    structure.copy(totalSeconds = maxOf(total, seconds).coerceIn(300, 14400)),
                ),
                ((seconds + 59) / 60).coerceIn(1, 180),
                (listOf(intro(request, slots)) +
                        listOfNotNull(shorter(request, seconds)) +
                        why.map { (reason, names) ->
                            "${reason.text}: ${names.joinToString(", ")}."
                        } +
                        listOfNotNull(
                            weights
                                .takeIf { it.isNotEmpty() }
                                ?.let {
                                    "Race weights, not today's: ${it.joinToString("; ")}. Choose a weight you control."
                                }
                        ))
                    .joinToString(" ")
                    .take(2000),
                swapped.toList(),
                planned.toList(),
            )
        }

        fun slot(index: Int, work: Work) = Slot("hyrox-$index", work.exercise, work.target, null)

        // 0.37: an hour with one lift in front still has time for a full station part.
        val roomy = request.minutes >= 60 && request.strength.size == 1
        when (request.kind) {
            Kind.STATIONS,
            Kind.EASY -> {
                val most =
                    when {
                        request.kind == Kind.EASY ||
                            request.minutes < 30 ||
                            request.strength.isNotEmpty() && !roomy -> 2
                        request.minutes < 45 || request.strength.isNotEmpty() -> 3
                        else -> 4
                    }
                val rounds =
                    when {
                        request.kind == Kind.EASY ||
                            request.ease ||
                            request.phase == HyroxPhase.TAPER -> 2
                        else -> (if (request.race.beginner) 3 else 4) + grown(request)
                    }
                for (count in most downTo 1) for (round in rounds downTo 2) {
                    val works = works(choose(request, count), round, false)
                    if (works.isEmpty()) continue
                    val slots = works.mapIndexed { index, (_, work) -> slot(index, work) }
                    val block =
                        block(
                            request,
                            WorkoutBlock.Kind.ROUNDS,
                            works.indices.map { "hyrox-$it" },
                            round,
                            90,
                            45,
                        )
                    // Added rounds stay inside the work limit every conditioning session has.
                    if (
                        round > (if (request.race.beginner) 3 else 4) &&
                            ConditioningCoach.workSeconds(block, slots) >
                                ConditioningCoach.workLimit(limitLevel(request))
                    )
                        continue
                    assemble(block, slots)?.let {
                        return it
                    }
                }
                return null
            }
            Kind.MIXED -> {
                val start = request.runLevel ?: if (request.race.beginner) 0 else 1
                val most =
                    if (request.phase == HyroxPhase.SPECIFIC)
                        runLevels.lastIndex -
                            if (request.minutes >= 75 && !request.race.beginner) 0 else 1
                    else if (request.race.beginner) 2 else 4
                val level =
                    (start + request.planned / 2 - if (request.ease) 1 else 0).coerceIn(
                        0,
                        maxOf(0, most),
                    )
                val count =
                    if (request.minutes < 45 || request.strength.isNotEmpty() && !roomy) 1 else 2
                for (stations in count downTo 1) for (at in level downTo 0) {
                    val (rounds, metres) = runLevels[at]
                    val works = works(choose(request, stations), rounds, false)
                    if (works.isEmpty()) continue
                    val slots =
                        listOf(
                            Slot("hyrox-0", RunSegment.exercise, run(metres, rounds, request), null)
                        ) + works.mapIndexed { index, (_, work) -> slot(index + 1, work) }
                    assemble(
                            block(
                                request,
                                WorkoutBlock.Kind.ROUNDS,
                                slots.map { it.id() },
                                rounds,
                                90,
                                20,
                            ),
                            slots,
                        )
                        ?.let {
                            return it
                        }
                }
                return null
            }
            Kind.PART,
            Kind.FULL -> {
                val setup = request.setup
                val counts =
                    if (setup != null) listOf(setup.stations.size)
                    else if (request.kind == Kind.FULL) listOf(8) else listOf(4, 3, 2)
                val runs =
                    if (setup != null) listOf(setup.runMetres)
                    else if (request.kind == Kind.FULL) listOf(1000)
                    else if (request.race.beginner) listOf(800, 600, 400)
                    else listOf(1000, 800, 600)
                for (count in counts) for (metres in runs) {
                    // Four in race order: the first half one time, the second half the next.
                    val chosen =
                        if (setup != null) setup.stations
                        else if (count == 8) HyroxStation.entries.toList()
                        else
                            HyroxStation.entries
                                .drop(if (request.part % 2 == 0) 0 else 4)
                                .take(4)
                                .filter { it !in request.avoid }
                                .take(count)
                    val works = works(chosen, 1, request.kind == Kind.FULL || setup != null)
                    if (works.size < minOf(2, count)) continue
                    val slots = mutableListOf<Slot>()
                    works.forEach { (_, work) ->
                        slots +=
                            Slot(
                                "hyrox-${slots.size}",
                                RunSegment.exercise,
                                run(metres, 1, request),
                                null,
                            )
                        slots += slot(slots.size, work)
                    }
                    assemble(
                            block(
                                request,
                                WorkoutBlock.Kind.FOR_TIME,
                                slots.map { it.id() },
                                1,
                                null,
                                null,
                            ),
                            slots,
                        )
                        ?.let {
                            return it
                        }
                }
                return null
            }
        }
    }

    private fun block(
        request: Request,
        kind: WorkoutBlock.Kind,
        slots: List<String>,
        rounds: Int,
        rest: Int?,
        between: Int?,
    ) =
        WorkoutBlock(
            "hyrox",
            when (request.kind) {
                Kind.STATIONS,
                Kind.EASY -> "Stations"
                Kind.MIXED -> "Runs and stations"
                Kind.PART -> "Part simulation"
                Kind.FULL -> "Simulation"
            },
            kind,
            request.kind.purpose,
            slots,
            rounds = rounds,
            restSeconds = rest,
            stationRestSeconds = between,
        )

    /**
     * 0.36: a longer session adds one round after three steady weeks and a second after six, for
     * athletes with the time. A first race, taper, lighter week or strength day never gets more.
     */
    private fun grown(request: Request): Int =
        when {
            request.strength.isNotEmpty() || request.minutes < 60 -> 0
            request.planned >= 6 && request.minutes >= 75 && !request.race.beginner -> 2
            request.planned >= 3 -> 1
            else -> 0
        }

    /** Why a session uses clearly less than the time chosen, or null when it does not. */
    private fun shorter(request: Request, seconds: Int): String? {
        if (request.setup != null || request.kind == Kind.FULL || request.kind == Kind.EASY)
            return null
        if (seconds * 100 >= request.minutes * 60 * SessionPlan.TARGET_PERCENT) return null
        return "This is about ${(seconds + 59) / 60} of your ${request.minutes} minutes: " +
            when {
                request.phase == HyroxPhase.TAPER -> "it stays short so you arrive fresh."
                request.ease -> "it stays short on a lighter week."
                request.race.beginner ->
                    "enough of this work while it is new to you. It grows as the weeks go on."
                request.planned < 6 -> "rounds and distances grow as you complete steady weeks."
                else -> "more hard work in one session would mostly add tiredness."
            } +
            " Finish early, or use the time for easy movement or stretching."
    }

    private fun intro(request: Request, slots: List<Slot>): String {
        val metres =
            slots
                .filter { RunSegment.matches(it.exercise().id()) }
                .sumOf { it.target()!!.metres()!! * it.target()!!.sets() }
        val running =
            if (metres > 0)
                " It includes ${if (metres % 1000 == 0.0) "${(metres / 1000).toInt()}" else "${metres / 1000}"} km of running, which counts towards your week."
            else ""
        return when (request.kind) {
            Kind.STATIONS ->
                "Station practice with rest between efforts, so each one stays tidy. Stop a round early if your form goes."
            Kind.EASY ->
                "A short, easy reminder of the stations close to your race. Nothing here should tire you."
            Kind.MIXED ->
                "Runs before station work, to learn how your legs feel after it. Run by effort; it will be slower than a fresh run, and that is expected."
            Kind.PART ->
                "Part of a race, in race order and without planned rest. Start calmly: the last run should not be your slowest by far. It is practice, not a race result."
            Kind.FULL ->
                "You asked for one simulation. Treat it as a rehearsal of pacing and kit, then take easy days. It is not a race result."
        } + running
    }

    /** Lets an update tell a workout the athlete changed from one it made itself. */
    private fun fingerprint(slots: List<Slot>, block: WorkoutBlock): String {
        val text =
            slots.joinToString("|") {
                val t = it.target()
                "${it.exercise().id()},${t?.sets()},${t?.minimumReps()},${t?.maximumReps()},${t?.seconds()},${t?.metres()?.toInt()},${t?.referenceLoadKg()?.times(10)?.toInt()}"
            } + "/${block.kind},${block.rounds},${block.restSeconds},${block.stationRestSeconds}"
        var hash = 7L
        for (c in text) hash = (hash * 31 + c.code) and 0xFFFFFFFFFFL
        return hash.toString(16)
    }

    /** True for a HYROX workout exactly as the app made it. */
    fun untouched(definition: GymWorkoutDefinition): Boolean {
        val structure = definition.structure() ?: return false
        val block = structure.blocks.singleOrNull { it.purpose.hyrox } ?: return false
        val slots = definition.slots().filter { it.id() in block.slotIds }
        return block.id == "hyrox-${fingerprint(slots, block)}"
    }
}
