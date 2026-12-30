package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable

/**
 * 0.34: one part of a workout, such as a circuit or a set of intervals. It names the exercises it
 * holds and how they are done. Blocks are organisation, not physiology: a length never implies a
 * training effect. There is one level only; a block never holds another block.
 */
data class WorkoutBlock(
    val id: String,
    val title: String,
    val kind: Kind,
    val purpose: Purpose = Purpose.MAIN,
    /** The exercises, in order, by slot identity. Empty only in a structure without exercises. */
    val slotIds: List<String> = emptyList(),
    /** Length of a timed or AMRAP block, the cap of a for-time block, or the time set aside. */
    val seconds: Int? = null,
    /** Rounds of a circuit or for-time block; number of intervals of EMOM and interval blocks. */
    val rounds: Int? = null,
    /** Length of one EMOM interval, or the work part of one interval. */
    val workSeconds: Int? = null,
    /** Easy part between intervals, or rest after each round of a circuit. */
    val restSeconds: Int? = null,
    /** Rest between exercises within a round. */
    val stationRestSeconds: Int? = null,
    /** EMOM: one exercise each interval in turn, instead of every exercise in each interval. */
    val alternating: Boolean = false,
    /** Set-up time before the next block. */
    val transitionSeconds: Int = 0,
    /** An optional block, such as an optional finisher, is never missing work. */
    val optional: Boolean = false,
    /** The athlete fixed this block's time, so automatic sharing leaves it alone. */
    val locked: Boolean = false,
) {
    enum class Kind(val label: String) {
        SETS("Sets"),
        ROUNDS("Circuit"),
        TIMED("Timed block"),
        AMRAP("AMRAP"),
        EMOM("EMOM"),
        INTERVALS("Intervals"),
        FOR_TIME("For time");

        /** True when the block runs against a clock rather than set by set. */
        fun clocked(): Boolean = this != SETS && this != ROUNDS
    }

    enum class Purpose(val label: String) {
        MAIN("Main work"),
        STRENGTH("Strength"),
        CONDITIONING("Conditioning"),
        CORE("Core"),
        FINISHER("Finisher"),
        /** 0.35: kinds of HYROX training. A simulation is never a race result. */
        STATIONS("Station practice"),
        RUN_AND_STATIONS("Runs and stations"),
        PART_SIMULATION("Part simulation"),
        FULL_SIMULATION("Full simulation"),
    }

    init {
        GymWorkoutDefinition.requireId(id, "workout block")
        require(title.isNotBlank() && title.length <= 60) {
            "Name each block in 1 to 60 characters."
        }
        require(slotIds.size <= 20 && slotIds.toSet().size == slotIds.size) {
            "A block holds up to 20 different exercises."
        }
        require(seconds == null || seconds in 10..14400) {
            "A block lasts from 10 seconds to 4 hours."
        }
        require(rounds == null || rounds in 1..100) { "Choose 1 to 100 rounds." }
        require(workSeconds == null || workSeconds in 5..3600) {
            "An interval lasts from 5 seconds to 1 hour."
        }
        require(restSeconds == null || restSeconds in 0..1800) { "Rest is 0 to 30 minutes." }
        require(stationRestSeconds == null || stationRestSeconds in 0..600) {
            "Rest between exercises is 0 to 10 minutes."
        }
        require(transitionSeconds in 0..1800) { "Set-up time is 0 to 30 minutes." }
        when (kind) {
            Kind.SETS -> Unit
            Kind.ROUNDS -> require(rounds != null) { "Choose how many rounds the circuit has." }
            Kind.TIMED,
            Kind.AMRAP -> require(seconds != null) { "Choose how long the block lasts." }
            Kind.EMOM,
            Kind.INTERVALS ->
                require(rounds != null && workSeconds != null) {
                    "Choose the interval length and how many there are."
                }
            Kind.FOR_TIME -> require(rounds != null) { "Choose how many rounds to complete." }
        }
        require(kind == Kind.EMOM || !alternating) { "Only an EMOM can alternate exercises." }
        require((fixedSeconds() ?: 0) <= 14400) { "A block lasts at most 4 hours." }
    }

    /** The exact length of a block that runs to a clock; null when it ends with its work. */
    fun fixedSeconds(): Int? =
        when (kind) {
            Kind.TIMED,
            Kind.AMRAP -> seconds
            Kind.EMOM -> rounds!! * workSeconds!!
            Kind.INTERVALS -> rounds!! * workSeconds!! + (rounds - 1) * (restSeconds ?: 0)
            else -> null
        }

    /** The time the plan sets aside: the exact length, or the time given to an open block. */
    fun plannedSeconds(): Int? = fixedSeconds() ?: seconds
}

/** 0.34: the order and time of a workout's parts. Exercises stay in the workout itself. */
data class WorkoutStructure(
    /** The time the athlete chose for everything, or null when none was chosen. */
    val totalSeconds: Int?,
    val preparationSeconds: Int,
    val cooldownSeconds: Int,
    val blocks: List<WorkoutBlock>,
) {
    init {
        require(totalSeconds == null || totalSeconds in 300..14400) {
            "Choose a session of 5 minutes to 4 hours."
        }
        require(preparationSeconds in 0..3600 && cooldownSeconds in 0..3600) {
            "Preparation and cooldown are up to 1 hour each."
        }
        require(blocks.size in 1..20) { "A structured workout has 1 to 20 blocks." }
        require(blocks.map { it.id }.toSet().size == blocks.size) { "Block IDs must be unique." }
        val slots = blocks.flatMap { it.slotIds }
        require(slots.toSet().size == slots.size) { "An exercise belongs to one block." }
    }

    fun block(id: String?): WorkoutBlock? = blocks.firstOrNull { it.id == id }

    fun blockOf(slotId: String?): WorkoutBlock? = blocks.firstOrNull { slotId in it.slotIds }

    /** True when every block has at least one exercise, so the workout can be done. */
    fun populated(): Boolean = blocks.all { it.slotIds.isNotEmpty() }

    /** Rejects a structure that does not describe exactly these exercises, in this order. */
    fun requireMatches(slots: List<GymWorkoutDefinition.Slot>) {
        require(populated()) { "Add an exercise to every block." }
        require(blocks.flatMap { it.slotIds } == slots.map { it.id() }) {
            "The blocks and the exercises do not match."
        }
        val byId = slots.associateBy { it.id() }
        for (block in blocks) {
            val own = block.slotIds.map(byId::getValue)
            require(
                block.kind == WorkoutBlock.Kind.SETS || own.all { it.supersetGroup() == null }
            ) {
                "Supersets belong in a block of sets."
            }
            for (group in own.mapNotNull { it.supersetGroup() }.toSet()) require(
                slots.filter { it.supersetGroup() == group }.all { it in own }
            ) {
                "A superset stays in one block."
            }
            if (block.kind == WorkoutBlock.Kind.ROUNDS || block.kind == WorkoutBlock.Kind.FOR_TIME)
                for (slot in own) slot.target()?.let {
                    require(it.sets() == block.rounds) { "Each exercise is done once a round." }
                }
        }
    }
}

/** 0.34: how a block ended. Nothing is assumed: an outcome is always chosen or recorded. */
enum class BlockOutcome(val label: String) {
    COMPLETED("Completed"),
    CAP_REACHED("Time cap reached"),
    PARTIAL("Partly completed"),
    ABANDONED("Stopped"),
    SKIPPED("Skipped"),
}

/** 0.34: what happened in one interval. An interval with no result was simply not recorded. */
data class IntervalResult(val index: Int, val outcome: Outcome) {
    enum class Outcome(val label: String) {
        COMPLETED("Done"),
        INCOMPLETE("Not all done"),
        SKIPPED("Skipped"),
    }

    init {
        require(index in 0..99) { "Check the interval number." }
    }
}

/** 0.34: the live state of one block. Its clock is the workout's own active time. */
data class BlockProgress(
    val blockId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val outcome: BlockOutcome? = null,
    /** Whole rounds the athlete confirmed. */
    val rounds: Int = 0,
    /** Repetitions completed in a round that was not finished. */
    val partialRepetitions: Int? = null,
    val intervals: List<IntervalResult> = emptyList(),
    /** Time added to (or taken from) the block during the workout. */
    val adjustmentSeconds: Int = 0,
    /** 0.35: runs, stations and rests done one by one. Empty for every other block. */
    val segments: List<BlockPart> = emptyList(),
) {
    init {
        GymWorkoutDefinition.requireId(blockId, "workout block")
        require(startedAtMillis >= 0 && (endedAtMillis == null || endedAtMillis >= startedAtMillis))
        require((endedAtMillis == null) == (outcome == null)) {
            "A finished block needs an outcome."
        }
        require(rounds in 0..500) { "Check the rounds." }
        require(partialRepetitions == null || partialRepetitions in 1..5000) {
            "Check the repetitions of the unfinished round."
        }
        require(intervals.map { it.index }.toSet().size == intervals.size) {
            "An interval has one result."
        }
        require(adjustmentSeconds in -14400..14400)
        requireSegments(segments)
        require(segments.count { it.endMillis == null } <= if (endedAtMillis == null) 1 else 0) {
            "Only one part can be in progress."
        }
    }

    fun elapsedMillis(activeMillis: Long): Long =
        ((endedAtMillis ?: activeMillis) - startedAtMillis).coerceAtLeast(0)
}

/**
 * 0.34: a finished block kept with the workout: exactly what was prescribed at the time and what
 * was done. Later changes to a template never reach it.
 */
data class BlockRecord(
    val block: WorkoutBlock,
    /** The exercises as prescribed for this block, with any change made during the workout. */
    val stations: List<GymWorkoutDefinition.Slot>,
    val outcome: BlockOutcome,
    /** Active time spent, or null when the workout was entered later without it. */
    val elapsedSeconds: Double? = null,
    val rounds: Int? = null,
    val partialRepetitions: Int? = null,
    val intervals: List<IntervalResult> = emptyList(),
    /** The recorded efforts that belong to this block. */
    val setIds: List<String> = emptyList(),
    /** 0.35: the parts in the order they were done, when they were done live. */
    val segments: List<BlockPart> = emptyList(),
    /** 0.35: all time between parts, when only that was entered afterwards. */
    val transitionSeconds: Int? = null,
) {
    init {
        require(stations.map { it.id() } == block.slotIds) {
            "A recorded block keeps its own exercises."
        }
        require(
            elapsedSeconds == null || elapsedSeconds.isFinite() && elapsedSeconds in 0.0..43200.0
        ) {
            "Check the block time."
        }
        require(rounds == null || rounds in 0..500) { "Check the rounds." }
        require(partialRepetitions == null || partialRepetitions in 1..5000) {
            "Check the repetitions of the unfinished round."
        }
        require(intervals.map { it.index }.toSet().size == intervals.size)
        require(setIds.toSet().size == setIds.size) { "An effort belongs to a block once." }
        requireSegments(segments)
        require(segments.all { it.endMillis != null }) { "A finished block has finished parts." }
        require(transitionSeconds == null || transitionSeconds in 0..43200) {
            "Check the time between parts."
        }
    }

    /** The same record without efforts that were later deleted from the workout. */
    fun keeping(existing: Set<String>): BlockRecord =
        copy(
            setIds = setIds.filter { it in existing },
            segments = segments.map { if (it.setId in existing) it else it.copy(setId = null) },
        )
}

private fun requireSegments(segments: List<BlockPart>) {
    require(segments.size <= 500) { "A block has up to 500 parts." }
    require(
        segments
            .filter { it.kind == BlockPart.Kind.WORK }
            .map { it.slotId to it.round }
            .let { it.toSet().size == it.size }
    ) {
        "Each part is done once a round."
    }
    require(segments.mapNotNull { it.setId }.let { it.toSet().size == it.size }) {
        "A result belongs to one part."
    }
    require(
        segments.zipWithNext().all { (a, b) -> a.endMillis != null && b.startMillis >= a.endMillis }
    ) {
        "Parts follow each other."
    }
}

/** 0.34: where a block's clock stands. A pure function of time, so a restart cannot change it. */
data class BlockClock(
    val phase: Phase,
    /** Zero-based interval, for EMOM and interval blocks. */
    val interval: Int?,
    /** Left in this interval or phase, or in the block; null when nothing is counting down. */
    val remainingMillis: Long?,
    val blockRemainingMillis: Long?,
    val elapsedMillis: Long,
    /** The exercise this interval is for, when intervals take turns. */
    val slotId: String?,
    /** 0.41: every exercise the athlete can choose from for this turn; [slotId] is the first. */
    val choices: List<String> = listOfNotNull(slotId),
) {
    enum class Phase {
        WORK,
        REST,
        TIME_UP,
    }

    companion object {
        /**
         * 0.41: when this block changes next, each with how it stands then, soonest first; the last
         * is the end of its time. For signals planned ahead, such as on a locked phone.
         */
        fun changes(
            block: WorkoutBlock,
            elapsedMillis: Long,
            adjustmentSeconds: Int = 0,
            slots: List<GymWorkoutDefinition.Slot> = emptyList(),
        ): List<Pair<Long, BlockClock>> = buildList {
            var now = at(block, elapsedMillis, adjustmentSeconds, slots)
            var wait = 0L
            while (now.phase != Phase.TIME_UP) {
                wait += now.remainingMillis ?: break
                now = at(block, elapsedMillis + wait, adjustmentSeconds, slots)
                add(wait to now)
            }
        }

        @JvmStatic
        @JvmOverloads
        fun at(
            block: WorkoutBlock,
            elapsedMillis: Long,
            adjustmentSeconds: Int = 0,
            slots: List<GymWorkoutDefinition.Slot> = emptyList(),
        ): BlockClock {
            val elapsed = elapsedMillis.coerceAtLeast(0)
            val length =
                (block.fixedSeconds() ?: block.seconds.takeIf { block.kind.clocked() })?.let {
                    (it + adjustmentSeconds).coerceAtLeast(0) * 1000L
                }
            val left = length?.let { (it - elapsed).coerceAtLeast(0) }
            if (length != null && elapsed >= length)
                return BlockClock(Phase.TIME_UP, null, 0, 0, elapsed, null)
            if (block.kind != WorkoutBlock.Kind.EMOM && block.kind != WorkoutBlock.Kind.INTERVALS)
                return BlockClock(Phase.WORK, null, left, left, elapsed, null)
            val work = block.workSeconds!! * 1000L
            val rest =
                if (block.kind == WorkoutBlock.Kind.INTERVALS) (block.restSeconds ?: 0) * 1000L
                else 0L
            val interval = (elapsed / (work + rest)).toInt()
            val within = elapsed % (work + rest)
            val turn =
                if (WorkoutBlocks.takesTurns(block)) WorkoutBlocks.turn(block, slots, interval)
                else emptyList()
            val phaseLeft = if (within < work) work - within else work + rest - within
            return BlockClock(
                if (within < work) Phase.WORK else Phase.REST,
                interval,
                minOf(phaseLeft, left!!),
                left,
                elapsed,
                turn.firstOrNull(),
                turn,
            )
        }
    }
}

/** 0.34: rules shared by the live workout and its history. */
object WorkoutBlocks {
    /** True when each interval belongs to one exercise. */
    @JvmStatic
    fun takesTurns(block: WorkoutBlock): Boolean =
        block.kind == WorkoutBlock.Kind.INTERVALS || block.alternating

    /**
     * 0.41: the exercise of [interval], or all of a choice. An exercise that has had its sets gives
     * its turns to the others; when all have, the rest of the block is free and this is empty. It
     * follows from the plan alone, so a restart or an unanswered interval cannot change it.
     */
    @JvmStatic
    fun turn(
        block: WorkoutBlock,
        slots: List<GymWorkoutDefinition.Slot>,
        interval: Int,
    ): List<String> {
        val rules = slots.associate { it.id() to it.rule() }
        val stations = stations(block, rules)
        if (stations.isEmpty()) return emptyList()
        val most = stations.map { ids -> ids.mapNotNull { rules[it]?.maximumSets }.maxOrNull() }
        if (most.all { it == null }) return stations[interval % stations.size]
        val taken = IntArray(stations.size)
        var next = -1
        repeat(interval + 1) {
            next =
                (1..stations.size)
                    .map { (next + it) % stations.size }
                    .firstOrNull { most[it] == null || taken[it] < most[it]!! }
                    ?: return emptyList()
            taken[next]++
        }
        return stations[next]
    }

    /** The exercises of a block, with those that are one choice together. */
    private fun stations(
        block: WorkoutBlock,
        rules: Map<String, GymWorkoutDefinition.SlotRule?>,
    ): List<List<String>> =
        block.slotIds
            .groupBy { id -> rules[id]?.oneOf?.let { "choice $it" } ?: "exercise $id" }
            .values
            .toList()

    /**
     * 0.41: what one round of the block still holds, in order. Exercises that are a choice count as
     * one, shown by the one done last. An exercise at its set limit is finished, so it is left out.
     */
    @JvmStatic
    fun due(
        block: WorkoutBlock,
        slots: List<GymWorkoutDefinition.Slot>,
        sets: List<GymExecutionSet>,
    ): List<Due> {
        val working = sets.filter { it.actual().countsAsWorkingSet() }
        val rules = slots.associate { it.id() to it.rule() }
        return stations(block, rules).map { ids ->
            val own = working.filter { it.slotId() in ids }
            val shown = own.lastOrNull()?.slotId() ?: ids.first()
            Due(
                shown,
                own.size,
                ids.mapNotNull { rules[it]?.maximumSets }.maxOrNull(),
                ids.all { rules[it]?.optional == true },
            )
        }
    }

    data class Due(
        val slotId: String,
        val done: Int,
        val maximumSets: Int?,
        val optional: Boolean,
    ) {
        val finished: Boolean
            get() = maximumSets != null && done >= maximumSets
    }

    /** The next exercise of a circuit: the first one with the fewest efforts, in order. */
    @JvmStatic
    @JvmOverloads
    fun nextStation(
        block: WorkoutBlock,
        sets: List<GymExecutionSet>,
        slots: List<GymWorkoutDefinition.Slot> = emptyList(),
    ): String? = due(block, slots, sets).filterNot { it.finished }.minByOrNull { it.done }?.slotId

    /**
     * Efforts recorded for every exercise of the block, which is what a whole round means. An
     * optional or finished exercise never holds a round back.
     */
    @JvmStatic
    @JvmOverloads
    fun recordedRounds(
        block: WorkoutBlock,
        sets: List<GymExecutionSet>,
        slots: List<GymWorkoutDefinition.Slot> = emptyList(),
    ): Int {
        val due = due(block, slots, sets)
        return (due.filterNot { it.finished || it.optional }.minOfOrNull { it.done })
            ?: due.maxOfOrNull { it.done }
            ?: 0
    }

    /** True when prescribed work of [block] was not done. */
    @JvmStatic
    fun unfinished(
        block: WorkoutBlock,
        slots: List<GymWorkoutDefinition.Slot>,
        sets: List<GymExecutionSet>,
        progress: BlockProgress?,
    ): Boolean {
        if (progress == null && block.optional) return false
        val own = slots.filter { it.id() in block.slotIds }
        if (block.kind == WorkoutBlock.Kind.SETS) return GymExecution.unfinishedSlots(own, sets, 1)
        return progress?.outcome != BlockOutcome.COMPLETED
    }

    /** The finished blocks of [execution], in order. Blocks never started are left out. */
    @JvmStatic
    fun records(execution: GymExecution, activeMillis: Long): List<BlockRecord> {
        val structure = execution.prescription()?.structure() ?: return emptyList()
        val slots = execution.slots().associateBy { it.id() }
        return Immutable.copyList(
            structure.blocks.mapNotNull { block ->
                val progress = execution.blocks().firstOrNull { it.blockId == block.id }
                val own = execution.actualSets().filter { it.slotId() in block.slotIds }
                if (progress == null && own.isEmpty()) return@mapNotNull null
                val stations = block.slotIds.mapNotNull(slots::get)
                val rounds =
                    when (block.kind) {
                        WorkoutBlock.Kind.SETS -> null
                        WorkoutBlock.Kind.TIMED,
                        WorkoutBlock.Kind.INTERVALS -> progress?.rounds?.takeIf { it > 0 }
                        else -> maxOf(progress?.rounds ?: 0, 0)
                    }
                BlockRecord(
                    if (progress != null && progress.adjustmentSeconds != 0)
                        adjusted(block, progress)
                    else block,
                    stations,
                    progress?.outcome
                        ?: if (unfinished(block, execution.slots(), own, progress))
                            BlockOutcome.PARTIAL
                        else BlockOutcome.COMPLETED,
                    progress?.elapsedMillis(activeMillis)?.let { it / 1000.0 },
                    rounds,
                    progress?.partialRepetitions,
                    progress?.intervals.orEmpty(),
                    own.map { it.actual().id() },
                    BlockParts.closed(
                        progress?.segments.orEmpty(),
                        progress?.elapsedMillis(activeMillis) ?: 0,
                    ),
                )
            }
        )
    }

    /** The block as it was really done after time was added or removed. */
    @JvmStatic
    fun adjusted(block: WorkoutBlock, progress: BlockProgress): WorkoutBlock =
        when (block.kind) {
            WorkoutBlock.Kind.EMOM,
            WorkoutBlock.Kind.INTERVALS -> {
                val each =
                    block.workSeconds!! +
                        if (block.kind == WorkoutBlock.Kind.EMOM) 0 else block.restSeconds ?: 0
                block.copy(
                    rounds = (block.rounds!! + progress.adjustmentSeconds / each).coerceIn(1, 100)
                )
            }
            WorkoutBlock.Kind.TIMED,
            WorkoutBlock.Kind.AMRAP,
            WorkoutBlock.Kind.FOR_TIME ->
                block.copy(
                    seconds =
                        block.seconds?.let { (it + progress.adjustmentSeconds).coerceIn(10, 14400) }
                )
            else -> block
        }
}
