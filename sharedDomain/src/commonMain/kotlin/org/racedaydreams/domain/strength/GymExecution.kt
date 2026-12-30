package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*

/** A persistable snapshot. Unfinished actuals are not completed StrengthSession evidence. */
data class GymExecution
@JvmOverloads
constructor(
    private val id: String?,
    private val origin: Origin?,
    private val prescription: GymWorkoutDefinition?,
    private val source: SourceReference?,
    private val startedAt: Instant?,
    private val offset: ZoneOffset?,
    private val status: Status?,
    private val lastTick: Tick?,
    private val recordedElapsedMillis: Long,
    private val activeMillis: Long,
    private val selectedSlotId: String?,
    private var slots: List<GymWorkoutDefinition.Slot>?,
    private var actualSets: List<GymExecutionSet>?,
    private var events: List<Event>?,
    private val completedSession: StrengthSession?,
    private val partial: Boolean,
    /** 0.34: blocks started in a structured workout. Always empty for an ordinary one. */
    private var blocks: List<BlockProgress>? = emptyList(),
) {
    enum class Origin {
        PLANNED,
        QUICK,
        CUSTOM,
        REPEATED,
        FAVOURITE,
        GENERATED,
        FREE,
    }

    enum class Status {
        ACTIVE,
        PAUSED,
        RECOVERY_REQUIRED,
        FINISHED,
        DISCARDED,
    }

    enum class SourceKind {
        PROGRAMME,
        SAVED_WORKOUT,
        ACTUAL_SESSION,
    }

    enum class EventType {
        WORKOUT_STARTED,
        EXERCISE_SELECTED,
        EXERCISES_ADDED,
        EXERCISE_REPLACED,
        EXERCISE_SKIPPED,
        SUPERSET_UNGROUPED,
        SET_SAVED,

        /** 0.28 UX26-032: a saved set's evidence was corrected in place (same identity). */
        SET_EDITED,

        /** 0.28 UX26-032: a saved set was removed during the live workout. */
        SET_REMOVED,

        /** 0.34: a block of a structured workout began. */
        BLOCK_STARTED,

        /** 0.34: rounds, an interval or the time of a block was recorded or changed. */
        BLOCK_CHANGED,

        /** 0.34: a block ended, with an outcome the athlete chose. */
        BLOCK_ENDED,
        PAUSED,
        RESUMED,
        RECOVERED_WITH_GAP,
        WORKOUT_COMPLETED,
        WORKOUT_FINISHED_EARLY,
        WORKOUT_DISCARDED,
    }

    /** Preserved provenance, never an instruction to auto-link a spontaneous workout. */
    data class SourceReference(
        private val kind: SourceKind?,
        private val id: String?,
        private val revision: Int,
        private val sessionId: String?,
    ) {
        init {
            if (kind == null) throw NullPointerException("source kind")
            GymWorkoutDefinition.requireId(id, "source")
            if (kind == SourceKind.PROGRAMME) {
                require(revision >= 1) { "Preserve the programme revision." }
                GymWorkoutDefinition.requireId(sessionId, "prescribed session")
            } else
                require(
                    sessionId == null &&
                        !(kind == SourceKind.SAVED_WORKOUT && revision < 1) &&
                        !(kind == SourceKind.ACTUAL_SESSION && revision != 0)
                ) {
                    "Invalid frozen workout source."
                }
        }

        fun kind(): SourceKind = kind!!

        fun id(): String = id!!

        fun revision(): Int = revision

        fun sessionId(): String? = sessionId

        override fun toString(): String =
            "SourceReference[kind=$kind, id=$id, revision=$revision, sessionId=$sessionId]"
    }

    /** Identifies the monotonic clock epoch, never a user/account ID. */
    data class Tick(
        private val continuityId: String?,
        private val monotonicMillis: Long,
        private val wallTime: Instant?,
    ) {
        init {
            GymWorkoutDefinition.requireId(continuityId, "clock continuity")
            require(monotonicMillis >= 0) { "Monotonic time must be non-negative." }
            if (wallTime == null) throw NullPointerException("wall time")
        }

        fun continuityId(): String = continuityId!!

        fun monotonicMillis(): Long = monotonicMillis

        fun wallTime(): Instant = wallTime!!

        override fun toString(): String =
            "Tick[continuityId=$continuityId, monotonicMillis=$monotonicMillis, wallTime=$wallTime]"
    }

    data class Event
    @JvmOverloads
    constructor(
        private val sequence: Int,
        private val type: EventType?,
        private val slotId: String?,
        private val actualSetId: String?,
        private val recordedElapsedMillis: Long,
        private val activeMillis: Long,
        private val observedAt: Instant?,
        /** 0.34: the block a block event is about. */
        private val blockId: String? = null,
    ) {
        init {
            require(
                sequence >= 0 &&
                    recordedElapsedMillis >= 0 &&
                    activeMillis >= 0 &&
                    activeMillis <= recordedElapsedMillis
            ) {
                "Invalid gym event timing."
            }
            if (type == null) throw NullPointerException("event type")
            if (observedAt == null) throw NullPointerException("event observation time")
            if (slotId != null) GymWorkoutDefinition.requireId(slotId, "exercise slot")
            if (actualSetId != null) GymWorkoutDefinition.requireId(actualSetId, "actual set")
            require(
                (type in SET_EVENTS) == (actualSetId != null) &&
                    !(type in SET_EVENTS && slotId == null)
            ) {
                "Set events require exact actual/slot identities."
            }
            require(
                type !in
                    listOf(
                        EventType.EXERCISE_SKIPPED,
                        EventType.SUPERSET_UNGROUPED,
                        EventType.EXERCISE_SELECTED,
                        EventType.EXERCISE_REPLACED,
                        EventType.EXERCISES_ADDED,
                    ) || slotId != null
            ) {
                "Exercise events require the affected slot identity."
            }
            if (blockId != null) GymWorkoutDefinition.requireId(blockId, "workout block")
            require((type in BLOCK_EVENTS) == (blockId != null)) {
                "Block events require the affected block."
            }
        }

        fun blockId(): String? = blockId

        fun sequence(): Int = sequence

        fun type(): EventType = type!!

        fun slotId(): String? = slotId

        fun actualSetId(): String? = actualSetId

        fun recordedElapsedMillis(): Long = recordedElapsedMillis

        fun activeMillis(): Long = activeMillis

        fun observedAt(): Instant = observedAt!!

        override fun toString(): String =
            "Event[sequence=$sequence, type=$type, slotId=$slotId, actualSetId=$actualSetId, recordedElapsedMillis=$recordedElapsedMillis, activeMillis=$activeMillis, observedAt=$observedAt" +
                (if (blockId != null) ", blockId=$blockId" else "") +
                "]"
    }

    init {
        GymWorkoutDefinition.requireId(id, "execution")
        if (origin == null) throw NullPointerException("origin")
        if (startedAt == null) throw NullPointerException("started at")
        if (offset == null) throw NullPointerException("offset")
        if (status == null) throw NullPointerException("status")
        if (lastTick == null) throw NullPointerException("last tick")
        require(prescription != null || origin == Origin.FREE) {
            "Preserve the workout prescription."
        }
        require(origin != Origin.PLANNED || source?.kind() == SourceKind.PROGRAMME) {
            "Planned execution requires the exact preserved programme session."
        }
        require(
            !(origin == Origin.FAVOURITE && source?.kind() != SourceKind.SAVED_WORKOUT) &&
                !(origin == Origin.REPEATED && source == null)
        ) {
            "Preserve the source of a favourite or repeated workout."
        }
        require(
            source?.kind() != SourceKind.SAVED_WORKOUT ||
                prescription != null &&
                    prescription.id() == source.id() &&
                    prescription.revision() == source.revision()
        ) {
            "Saved workout source must match the preserved revision."
        }
        require(
            source?.kind() != SourceKind.PROGRAMME ||
                prescription != null &&
                    prescription.revision() == source.revision() &&
                    prescription.id() == GymWorkoutAdapter.programmeWorkoutId(source)
        ) {
            "Programme source must match the preserved workout identity and revision."
        }
        require(
            recordedElapsedMillis in 0..7L * 24 * 60 * 60 * 1000 &&
                activeMillis in 0..recordedElapsedMillis &&
                activeMillis <= 12L * 60 * 60 * 1000
        ) {
            "Invalid recorded gym timing."
        }
        slots = Immutable.copyList(slots ?: throw NullPointerException())
        GymWorkoutDefinition.validateSlots(slots!!, origin == Origin.FREE)
        val ids = slots!!.map { it.id() }.toSet()
        require(
            !(selectedSlotId != null && selectedSlotId !in ids) &&
                !(selectedSlotId == null && slots!!.isNotEmpty())
        ) {
            "Invalid selected exercise slot."
        }
        actualSets = Immutable.copyList(actualSets ?: throw NullPointerException())
        require(actualSets!!.size <= 10000) { "Too many actual gym sets." }
        val setIds = mutableSetOf<String>()
        val actualById = linkedMapOf<String, GymExecutionSet>()
        for (set in actualSets!!) {
            require(set.slotId() in ids && setIds.add(set.actual().id())) {
                "Invalid or duplicate actual set identity."
            }
            actualById[set.actual().id()] = set
        }
        actualBlocks(actualSets!!)
        blocks = Immutable.copyList(blocks ?: throw NullPointerException())
        for (block in blocks!!) {
            require(prescription?.structure()?.block(block.blockId) != null) {
                "A block belongs to the workout being done."
            }
            require(
                block.startedAtMillis <= activeMillis && (block.endedAtMillis ?: 0) <= activeMillis
            ) {
                "Invalid block timing."
            }
        }
        require(
            blocks!!.map { it.blockId }.toSet().size == blocks!!.size &&
                blocks!!.count { it.endedAtMillis == null } <= 1
        ) {
            "Only one block can be in progress."
        }
        events = Immutable.copyList(events ?: throw NullPointerException())
        require(events!!.isNotEmpty() && events!!.size <= 50000) { "Invalid gym event history." }
        // 0.28 UX26-032: removed sets keep their save event for provenance; they are the only
        // event identities allowed outside the current actual sets.
        val removedIds =
            events!!
                .filter { it.type() == EventType.SET_REMOVED }
                .mapNotNull { it.actualSetId() }
                .toSet()
        require(removedIds.none { it in setIds }) { "A removed set cannot also be recorded." }
        var elapsed = 0L
        var active = 0L
        val savedEvents = mutableSetOf<String?>()
        var replayed = Status.ACTIVE
        var actualIndex = 0
        for ((i, event) in events!!.withIndex()) {
            require(
                event.sequence() == i &&
                    event.recordedElapsedMillis() >= elapsed &&
                    event.activeMillis() >= active &&
                    event.recordedElapsedMillis() <= recordedElapsedMillis &&
                    event.activeMillis() <= activeMillis &&
                    (event.slotId() == null || event.slotId() in ids) &&
                    (event.actualSetId() == null ||
                        event.actualSetId() in setIds ||
                        event.actualSetId() in removedIds)
            ) {
                "Corrupt gym execution events."
            }
            elapsed = event.recordedElapsedMillis()
            active = event.activeMillis()
            if (i == 0)
                require(
                    event.type() == EventType.WORKOUT_STARTED && elapsed == 0L && active == 0L
                ) {
                    "Workout must start once at zero recorded duration."
                }
            else replayed = afterEvent(replayed, event.type())
            if (event.type() == EventType.SET_SAVED) {
                require(savedEvents.add(event.actualSetId())) {
                    "An actual set must have one save event."
                }
                if (event.actualSetId() !in removedIds) {
                    val recorded = actualById[event.actualSetId()]
                    require(
                        recorded != null &&
                            recorded.slotId() == event.slotId() &&
                            actualSets!![actualIndex++].actual().id() == event.actualSetId()
                    ) {
                        "Actual set event and recorded exercise slot disagree."
                    }
                }
            } else if (
                event.type() == EventType.SET_EDITED || event.type() == EventType.SET_REMOVED
            )
                require(event.actualSetId() in savedEvents) {
                    "A set can only be corrected or removed after it was saved."
                }
        }
        require(
            events!!.filter { it.type() == EventType.BLOCK_STARTED }.map { it.blockId() }.toSet() ==
                blocks!!.map { it.blockId }.toSet()
        ) {
            "Block events are incomplete."
        }
        require(savedEvents - removedIds == setIds) { "Actual set events are incomplete." }
        require(events!![0].type() == EventType.WORKOUT_STARTED) { "Missing workout start event." }
        require(status == replayed) { "Workout status disagrees with event transitions." }
        require((status == Status.FINISHED) == (completedSession != null)) {
            "Completed gym evidence is missing or premature."
        }
        require(
            completedSession == null ||
                completedSession.id() == id &&
                    completedSession.startedAt() == startedAt &&
                    completedSession.offset() == offset &&
                    completedSession.duration() == Durations.ofMillis(activeMillis)
        ) {
            "Completed evidence does not match this execution."
        }
        val lastType = events!!.last().type()
        require(
            !(status == Status.FINISHED &&
                lastType !=
                    (if (partial) EventType.WORKOUT_FINISHED_EARLY
                    else EventType.WORKOUT_COMPLETED)) &&
                !(status == Status.DISCARDED && lastType != EventType.WORKOUT_DISCARDED) &&
                !(status != Status.FINISHED && partial)
        ) {
            "Completion state and events disagree."
        }
        require(
            !(status == Status.PAUSED &&
                lastType != EventType.PAUSED &&
                lastType != EventType.RECOVERED_WITH_GAP) &&
                !(status == Status.RECOVERY_REQUIRED && lastType != EventType.RECOVERED_WITH_GAP) &&
                !(status == Status.ACTIVE &&
                    lastType in
                        listOf(
                            EventType.PAUSED,
                            EventType.RECOVERED_WITH_GAP,
                            EventType.WORKOUT_COMPLETED,
                            EventType.WORKOUT_FINISHED_EARLY,
                            EventType.WORKOUT_DISCARDED,
                        ))
        ) {
            "Workout status disagrees with its event history."
        }
        if (completedSession != null) {
            var count = 0
            for (block in completedSession.exercises()) for (set in block.sets()) {
                val recorded = actualById[set.id()]
                require(
                    recorded != null &&
                        recorded.actual() == set &&
                        recorded.exercise() == block.exercise()
                ) {
                    "Completed sets differ from staged actual evidence."
                }
                count++
            }
            require(count == actualSets!!.size) { "Completed evidence omitted actual sets." }
            require(
                partial || !hasUnfinishedTargets(prescription, slots!!, actualSets!!, blocks!!)
            ) {
                "Unfinished prescribed work cannot be labelled fully complete."
            }
        }
    }

    fun id(): String = id!!

    fun origin(): Origin = origin!!

    fun prescription(): GymWorkoutDefinition? = prescription

    fun source(): SourceReference? = source

    fun startedAt(): Instant = startedAt!!

    fun offset(): ZoneOffset = offset!!

    fun status(): Status = status!!

    fun lastTick(): Tick = lastTick!!

    fun recordedElapsedMillis(): Long = recordedElapsedMillis

    fun activeMillis(): Long = activeMillis

    fun selectedSlotId(): String? = selectedSlotId

    fun slots(): List<GymWorkoutDefinition.Slot> = slots!!

    fun actualSets(): List<GymExecutionSet> = actualSets!!

    fun events(): List<Event> = events!!

    fun completedSession(): StrengthSession? = completedSession

    fun partial(): Boolean = partial

    fun plannedAssociation(): SourceReference? =
        if (origin == Origin.PLANNED && status == Status.FINISHED) source else null

    fun hasUnfinishedTargets(): Boolean =
        hasUnfinishedTargets(prescription, slots!!, actualSets!!, blocks!!)

    fun blocks(): List<BlockProgress> = blocks!!

    /** The block in progress, or null. */
    fun openBlock(): BlockProgress? = blocks!!.firstOrNull { it.endedAtMillis == null }

    override fun toString(): String =
        "GymExecution[id=$id, origin=$origin, prescription=$prescription, source=$source, startedAt=$startedAt, offset=$offset, status=$status, lastTick=$lastTick, recordedElapsedMillis=$recordedElapsedMillis, activeMillis=$activeMillis, selectedSlotId=$selectedSlotId, slots=$slots, actualSets=$actualSets, events=$events, completedSession=$completedSession, partial=$partial" +
            (if (blocks!!.isNotEmpty()) ", blocks=$blocks" else "") +
            "]"

    private data class BlockKey(val slotId: String, val exercise: StrengthExercise)

    companion object {
        const val FORMAT_VERSION: Int = 1

        /**
         * 0.28 UX26-032: whether [next] may replace the stored [before] actual sets. Sets are
         * append-only, except that a set may be replaced or removed when this save also appends its
         * SET_EDITED or SET_REMOVED event. Surviving older sets keep their order and new sets only
         * follow them. Events themselves stay strictly append-only (checked by the caller).
         */
        @JvmStatic
        fun setsContinue(before: GymExecution, next: GymExecution): Boolean {
            val old = before.actualSets()
            val now = next.actualSets()
            if (now.size >= old.size && old == now.take(old.size)) return true
            if (next.events().size < before.events().size) return false
            val appended = next.events().drop(before.events().size)
            val edited =
                appended
                    .filter { it.type() == EventType.SET_EDITED }
                    .mapNotNull { it.actualSetId() }
            val removed =
                appended
                    .filter { it.type() == EventType.SET_REMOVED }
                    .mapNotNull { it.actualSetId() }
                    .toSet()
            val oldIds = old.map { it.actual().id() }
            val nowIds = now.map { it.actual().id() }
            // Removed sets are gone, and only sets with a new removal event may disappear.
            if (removed.any { it in nowIds }) return false
            if (oldIds.filter { it !in nowIds }.toSet() != removed.intersect(oldIds.toSet()))
                return false
            // Surviving older sets come first, in their original order.
            val survivors = oldIds.filter { it in nowIds }
            if (nowIds.take(survivors.size) != survivors) return false
            // A surviving set may differ only with a new edit event, and keeps its exercise.
            val byId = now.associateBy { it.actual().id() }
            for (row in old) {
                val replaced = byId[row.actual().id()] ?: continue
                if (replaced == row) continue
                if (row.actual().id() !in edited) return false
                if (replaced.slotId() != row.slotId() || replaced.exercise() != row.exercise())
                    return false
            }
            return true
        }

        @JvmStatic
        @JvmOverloads
        fun hasUnfinishedTargets(
            prescription: GymWorkoutDefinition?,
            slots: List<GymWorkoutDefinition.Slot>,
            sets: List<GymExecutionSet>,
            blocks: List<BlockProgress> = emptyList(),
        ): Boolean {
            val structure = prescription?.structure()
            if (structure != null) {
                if (
                    structure.blocks.any { block ->
                        WorkoutBlocks.unfinished(
                            block,
                            slots,
                            sets,
                            blocks.firstOrNull { it.blockId == block.id },
                        )
                    }
                )
                    return true
                // Exercises added during the workout are extra, so they are never missing work.
                return false
            }
            return unfinishedSlots(slots, sets, if (prescription == null) 0 else 1)
        }

        /** True when a slot has fewer working sets than its target, or than [open] without one. */
        internal fun unfinishedSlots(
            slots: List<GymWorkoutDefinition.Slot>,
            sets: List<GymExecutionSet>,
            open: Int,
        ): Boolean {
            for (slot in slots) {
                val rule = slot.rule()
                if (rule?.optional == true) continue
                // 0.41: any exercise of a choice does the work of all of them.
                val choice =
                    if (rule?.oneOf == null) listOf(slot)
                    else slots.filter { it.rule()?.oneOf == rule.oneOf }
                val expected =
                    minOf(slot.target()?.sets() ?: open, rule?.maximumSets ?: Int.MAX_VALUE)
                val performed =
                    sets.count {
                        choice.any { other ->
                            it.slotId() == other.id() && it.exercise() == other.exercise()
                        } &&
                            it.actual().countsAsWorkingSet()
                    }
                if (performed < expected) return true
            }
            return false
        }

        private val BLOCK_EVENTS =
            setOf(EventType.BLOCK_STARTED, EventType.BLOCK_CHANGED, EventType.BLOCK_ENDED)

        private val SET_EVENTS =
            setOf(EventType.SET_SAVED, EventType.SET_EDITED, EventType.SET_REMOVED)

        private fun afterEvent(before: Status, type: EventType): Status {
            require(
                before != Status.FINISHED &&
                    before != Status.DISCARDED &&
                    type != EventType.WORKOUT_STARTED
            ) {
                "Invalid event after a workout start or terminal event."
            }
            return when (type) {
                EventType.PAUSED -> {
                    require(before == Status.ACTIVE) { "Pause requires an active workout." }
                    Status.PAUSED
                }
                EventType.RESUMED -> {
                    require(before == Status.PAUSED || before == Status.RECOVERY_REQUIRED) {
                        "Resume requires a paused or recovered workout."
                    }
                    Status.ACTIVE
                }
                EventType.RECOVERED_WITH_GAP ->
                    if (before == Status.PAUSED) Status.PAUSED else Status.RECOVERY_REQUIRED
                EventType.WORKOUT_COMPLETED,
                EventType.WORKOUT_FINISHED_EARLY -> Status.FINISHED
                EventType.WORKOUT_DISCARDED -> Status.DISCARDED
                else -> {
                    require(before == Status.ACTIVE) {
                        "Exercise/set events require an active workout."
                    }
                    before
                }
            }
        }

        @JvmStatic
        fun actualBlocks(sets: List<GymExecutionSet>): List<StrengthSession.ExerciseSets> {
            val groups = linkedMapOf<BlockKey, MutableList<StrengthSession.SetEntry>>()
            for (row in sets) groups
                .getOrPut(BlockKey(row.slotId(), row.exercise())) { mutableListOf() }
                .add(row.actual())
            require(groups.size <= 100) { "Too many recorded exercise blocks." }
            return Immutable.copyList(
                groups.map { (key, value) -> StrengthSession.ExerciseSets(key.exercise, value) }
            )
        }
    }
}
