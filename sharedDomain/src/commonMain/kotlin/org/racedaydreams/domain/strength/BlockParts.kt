package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.hyrox.*

/** 0.35: how the distance of a run inside a workout is known. Never guessed from anything else. */
enum class DistanceSource(val label: String) {
    TREADMILL("Treadmill display"),
    TRACK("Track or marked laps"),
    WATCH("Watch or GPS"),
    ESTIMATE("My estimate"),
}

/**
 * 0.35: one part of a block, in the order it was done: a run, a station or a rest. Times count from
 * the start of the block on the workout's own active clock, so pauses are outside them.
 */
data class BlockPart(
    val kind: Kind,
    /** The exercise, or null for a rest. */
    val slotId: String?,
    /** Zero-based round. */
    val round: Int,
    val startMillis: Long,
    /** Null while it is going on. */
    val endMillis: Long? = null,
    val outcome: Outcome? = null,
    /** The recorded result. Null when nothing was recorded, or its result was removed. */
    val setId: String? = null,
) {
    enum class Kind {
        WORK,
        REST,
    }

    enum class Outcome(val label: String) {
        COMPLETED("Done"),
        PARTIAL("Not all done"),
        SKIPPED("Skipped"),
    }

    init {
        require((kind == Kind.WORK) == (slotId != null)) { "Only work has an exercise." }
        if (slotId != null) GymWorkoutDefinition.requireId(slotId, "exercise slot")
        if (setId != null) GymWorkoutDefinition.requireId(setId, "actual set")
        require(round in 0..499) { "Check the round." }
        require(startMillis >= 0 && (endMillis == null || endMillis >= startMillis)) {
            "Check the time of this part."
        }
        require((endMillis != null && kind == Kind.WORK) == (outcome != null)) {
            "Finished work needs an outcome."
        }
        require(setId == null || outcome != null && outcome != Outcome.SKIPPED) {
            "Skipped work has no result."
        }
    }

    val seconds: Double?
        get() = endMillis?.let { (it - startMillis) / 1000.0 }
}

/** 0.35: rules for blocks done one part at a time, such as runs and stations. */
object BlockParts {
    data class Step(val round: Int, val slotId: String)

    /** Rounds of runs and stations, which the athlete starts and finishes one by one. */
    @JvmStatic
    fun applies(block: WorkoutBlock, slots: List<GymWorkoutDefinition.Slot>): Boolean =
        (block.kind == WorkoutBlock.Kind.ROUNDS || block.kind == WorkoutBlock.Kind.FOR_TIME) &&
            block.slotIds.isNotEmpty() &&
            (block.purpose.hyrox ||
                slots.any { it.id() in block.slotIds && RunSegment.matches(it.exercise().id()) })

    fun isRun(slot: GymWorkoutDefinition.Slot): Boolean = RunSegment.matches(slot.exercise().id())

    fun steps(block: WorkoutBlock): List<Step> =
        (0 until (block.rounds ?: 1)).flatMap { round -> block.slotIds.map { Step(round, it) } }

    /** The first part that has not been done or left out. A round saved whole counts as done. */
    fun next(block: WorkoutBlock, progress: BlockProgress): Step? {
        val whole = progress.rounds - finishedRounds(block, progress.segments)
        return steps(block).firstOrNull { step ->
            step.round >= whole &&
                progress.segments.none { it.slotId == step.slotId && it.round == step.round }
        }
    }

    /** Rounds in which every part was completed. */
    fun finishedRounds(block: WorkoutBlock, segments: List<BlockPart>): Int =
        (0 until (block.rounds ?: 1)).count { round ->
            block.slotIds.all { id ->
                segments.any {
                    it.slotId == id &&
                        it.round == round &&
                        it.outcome == BlockPart.Outcome.COMPLETED
                }
            }
        }

    /** Ends whatever is still going on. Work that was not confirmed is never complete. */
    fun closed(segments: List<BlockPart>, atMillis: Long): List<BlockPart> =
        segments.map {
            if (it.endMillis != null) it
            else
                it.copy(
                    endMillis = maxOf(atMillis, it.startMillis),
                    outcome =
                        if (it.kind == BlockPart.Kind.WORK) BlockPart.Outcome.PARTIAL else null,
                )
        }

    /** Where the time of one block went. Each part is null when it is not known, never zero. */
    data class Time(
        val total: Double?,
        val running: Double?,
        val stations: Double?,
        /** Between one part and the next, as it happened. */
        val transitions: Double?,
        /** Only rest the athlete marked. */
        val rest: Double?,
        /** The rest of the total, which nothing recorded explains. */
        val unknown: Double?,
    )

    @JvmStatic
    fun time(record: BlockRecord, session: StrengthSession): Time {
        val runs =
            record.stations
                .filter { RunSegment.matches(it.exercise().id()) }
                .map { it.id() }
                .toSet()
        val parts = record.segments.filter { it.seconds != null }
        val total = record.elapsedSeconds
        if (parts.isEmpty()) {
            // Entered afterwards: only what was typed is known.
            fun typed(running: Boolean) =
                session
                    .exercises()
                    .filter { RunSegment.matches(it.exercise().id()) == running }
                    .flatMap { it.sets() }
                    .filter { it.id() in record.setIds }
                    .map { it.durationSeconds() ?: it.measures()?.seconds }
                    .takeIf { rows -> rows.isNotEmpty() && rows.all { it != null } }
                    ?.sumOf { it!!.toDouble() }
            val running = typed(true)
            val stations = typed(false)
            val transitions = record.transitionSeconds?.toDouble()
            return Time(
                total,
                running,
                stations,
                transitions,
                null,
                left(total, listOf(running, stations, transitions)),
            )
        }
        fun sum(rows: List<BlockPart>) = rows.takeIf { it.isNotEmpty() }?.sumOf { it.seconds!! }
        val work =
            parts.filter {
                it.kind == BlockPart.Kind.WORK && it.outcome != BlockPart.Outcome.SKIPPED
            }
        val running = sum(work.filter { it.slotId in runs })
        val stations = sum(work.filter { it.slotId !in runs })
        val rest = sum(parts.filter { it.kind == BlockPart.Kind.REST })
        val order = parts.sortedBy { it.startMillis }
        val gaps =
            order.zipWithNext { a, b -> (b.startMillis - a.endMillis!!).coerceAtLeast(0) / 1000.0 }
        val transitions = gaps.takeIf { it.isNotEmpty() }?.sum()
        return Time(
            total,
            running,
            stations,
            transitions,
            rest,
            left(total, listOf(running, stations, transitions, rest)),
        )
    }

    private fun left(total: Double?, known: List<Double?>): Double? =
        total?.let { (it - known.sumOf { part -> part ?: 0.0 }).coerceAtLeast(0.0) }

    data class RunEffort(
        val setId: String,
        val metres: Double,
        val seconds: Long?,
        val source: DistanceSource?,
    )

    /** Runs recorded inside a workout. Lunges, carries and sleds are never running. */
    @JvmStatic
    fun runs(session: StrengthSession): List<RunEffort> =
        session
            .exercises()
            .filter { RunSegment.matches(it.exercise().id()) }
            .flatMap { it.sets() }
            .filter { !it.warmUp() }
            .mapNotNull { set ->
                RunEffort(
                    set.id(),
                    set.distanceMetres() ?: set.measures()?.metres ?: return@mapNotNull null,
                    set.durationSeconds() ?: set.measures()?.seconds,
                    set.measures()?.distanceSource,
                )
            }

    /**
     * Kilometres run inside [sessions] that no recorded run already holds. A run recorded or
     * imported while the workout was going on is the same running, so it counts once, as that run.
     */
    @JvmStatic
    fun extraKilometres(sessions: List<StrengthSession>, runs: List<ActivityRecord>): Double =
        sessions
            .distinctBy { it.id() }
            .filter { session ->
                val from = session.startedAt().getEpochSecond()
                val until = from + session.duration().getSeconds()
                runs.none {
                    val start = it.start().getEpochSecond()
                    val end = it.end().getEpochSecond()
                    start < until && end > from
                }
            }
            .sumOf { session -> runs(session).sumOf { it.metres } } / 1000
}
