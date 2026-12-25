package org.racedaydreams.domain.recovery

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** Existing preview-only future changes. Reviewed activation stays with the original repository. */
object RecoveryProgrammeProposal {
    @JvmStatic
    fun lighterWeek(
        previous: StrengthProgramme,
        review: TrainingRecovery.Review,
        now: Instant,
        offset: ZoneOffset,
        protectedIds: Set<String>,
    ): StrengthProgrammeEditor.Proposal {
        val today = CalendarDates.atOffset(now, offset)
        require(review.date()!! == today && review.lighterWeek()) {
            "Refresh supported recovery evidence before creating a lighter-week preview."
        }
        var changed = 0
        val blocks = mutableListOf<StrengthProgramme.Block>()
        for (block in previous.blocks()) {
            val workouts = mutableListOf<StrengthProgramme.Workout>()
            for (w in block.workouts()) {
                if (
                    w.date().toEpochDay() < today.toEpochDay() ||
                        w.date().toEpochDay() < previous.effectiveFrom().toEpochDay() ||
                        w.date().toEpochDay() > today.plusDays(6).toEpochDay() ||
                        w.id() in protectedIds
                ) {
                    workouts.add(w)
                    continue
                }
                val less = fewer(w.definition())
                if (less == null) {
                    workouts.add(w)
                    continue
                }
                changed++
                workouts.add(
                    StrengthProgramme.Workout(
                        w.id(),
                        w.date(),
                        StrengthWorkoutBudget.workoutMinutes(less.first, less.second),
                        GymWorkoutDefinition(
                            w.definition().id(),
                            nextConcreteRevision(w.definition().revision()),
                            now,
                            w.definition().title(),
                            less.first,
                            less.second,
                        ),
                        w.notes(),
                    )
                )
            }
            blocks.add(copy(block, workouts))
        }
        require(changed != 0) {
            "No eligible future working-set targets can be reduced. Keep your programme or review it manually."
        }
        return proposal(
            previous,
            blocks,
            today,
            now,
            protectedIds,
            "Athlete requested a lighter-week preview after repeated demanding recorded strength sessions. One fewer working set per targeted exercise for the next seven days, minimum one; loads, effort, tasks and later weeks are unchanged. Activation requires a separate review.",
        )
    }

    /** 0.30 check-in: one fewer working set per exercise (minimum one) in one coming session. */
    fun fewerSets(
        previous: StrengthProgramme,
        workoutId: String,
        today: LocalDate,
        now: Instant,
        protectedIds: Set<String>,
    ): StrengthProgrammeEditor.Proposal {
        val w = changeable(previous, workoutId, today, protectedIds)
        val (slots, structure) =
            requireNotNull(fewer(w.definition())) { "This session already has the fewest sets." }
        return replaceDefinition(
            previous,
            w,
            slots,
            structure,
            today,
            now,
            protectedIds,
            "Athlete chose fewer sets for one session after a check-in. Later sessions are unchanged.",
        )
    }

    /** Puts back the exercises and sets [original] had before [fewerSets]. */
    fun restore(
        previous: StrengthProgramme,
        original: StrengthProgramme.Workout,
        today: LocalDate,
        now: Instant,
        protectedIds: Set<String>,
    ): StrengthProgrammeEditor.Proposal {
        val w = changeable(previous, original.id(), today, protectedIds)
        val wanted = original.definition().slots()
        require(
            w.definition().slots().map { it.id() to it.exercise().id() } ==
                wanted.map { it.id() to it.exercise().id() }
        ) {
            "This session has been edited since, so there is nothing to undo."
        }
        return replaceDefinition(
            previous,
            w,
            wanted,
            original.definition().structure(),
            today,
            now,
            protectedIds,
            "Athlete undid the change made after a check-in.",
        )
    }

    /** Whether [fewerSets] has anything to take away. */
    fun canReduce(definition: GymWorkoutDefinition): Boolean = fewer(definition) != null

    /**
     * One set fewer for each exercise done in sets, and one round fewer of a circuit or for-time
     * block. Work against the clock stays as it is. Null when nothing can be reduced.
     */
    private fun fewer(
        definition: GymWorkoutDefinition
    ): Pair<List<GymWorkoutDefinition.Slot>, WorkoutStructure?>? {
        val blocks = definition.structure()?.blocks.orEmpty()
        val structure =
            definition.structure()?.let { old ->
                old.copy(
                    blocks =
                        old.blocks.map {
                            if (inRounds(it) && it.rounds!! > 1) it.copy(rounds = it.rounds - 1)
                            else it
                        }
                )
            }
        val slots =
            definition.slots().map { slot ->
                val block = blocks.firstOrNull { slot.id() in it.slotIds }
                if (
                    slot.target() == null ||
                        block != null && block.kind != WorkoutBlock.Kind.SETS && !inRounds(block)
                )
                    slot
                else
                    GymWorkoutDefinition.Slot(
                        slot.id(),
                        slot.exercise(),
                        slot.target()!!.oneSetFewer(),
                        slot.supersetGroup(),
                    )
            }
        return (slots to structure).takeIf {
            slots != definition.slots() || structure != definition.structure()
        }
    }

    private fun inRounds(block: WorkoutBlock) =
        block.rounds != null &&
            (block.kind == WorkoutBlock.Kind.ROUNDS || block.kind == WorkoutBlock.Kind.FOR_TIME)

    private fun changeable(
        p: StrengthProgramme,
        workoutId: String,
        today: LocalDate,
        protectedIds: Set<String>,
    ): StrengthProgramme.Workout {
        val w = find(p, workoutId)
        require(
            w.id() !in protectedIds &&
                w.date().toEpochDay() >= today.toEpochDay() &&
                w.date().toEpochDay() >= p.effectiveFrom().toEpochDay()
        ) {
            "This session is finished, started or in the past, so it stays as it is."
        }
        return w
    }

    private fun replaceDefinition(
        previous: StrengthProgramme,
        w: StrengthProgramme.Workout,
        slots: List<GymWorkoutDefinition.Slot>,
        structure: WorkoutStructure?,
        today: LocalDate,
        now: Instant,
        protectedIds: Set<String>,
        reason: String,
    ): StrengthProgrammeEditor.Proposal {
        val definition =
            GymWorkoutDefinition(
                w.definition().id(),
                nextConcreteRevision(w.definition().revision()),
                now,
                w.definition().title(),
                slots,
                structure,
            )
        val changed =
            StrengthProgramme.Workout(
                w.id(),
                w.date(),
                StrengthWorkoutBudget.workoutMinutes(slots, structure),
                definition,
                w.notes(),
            )
        return proposal(
            previous,
            previous.blocks().map { block ->
                copy(block, block.workouts().map { if (it.id() == w.id()) changed else it })
            },
            today,
            now,
            protectedIds,
            reason,
        )
    }

    @JvmStatic
    fun alternatives(
        p: StrengthProgramme,
        workoutId: String,
        running: List<PlannedWorkout>,
        today: LocalDate,
        protectedIds: Set<String>,
    ): List<LocalDate> {
        val w = find(p, workoutId)
        if (
            w.date().toEpochDay() < today.toEpochDay() ||
                w.date().toEpochDay() < p.effectiveFrom().toEpochDay() ||
                workoutId in protectedIds
        )
            return emptyList()
        val block = p.blocks().first { b -> b.workouts().any { it.id() == workoutId } }
        val week = (w.date().toEpochDay() - block.start().toEpochDay()) / 7
        val first = block.start().plusWeeks(week)
        val occupied = p.workouts().filter { it.id() != workoutId }.map { it.date() }.toSet()
        val old = penalty(w.date(), running, today)
        val choices = mutableListOf<LocalDate>()
        for (i in 0..6) {
            val date = first.plusDays(i.toLong())
            if (
                date.toEpochDay() < today.toEpochDay() ||
                    date.toEpochDay() < p.effectiveFrom().toEpochDay() ||
                    date == w.date() ||
                    date in occupied ||
                    date.getDayOfWeek() !in p.settings().days()
            )
                continue
            if (penalty(date, running, today) < old) choices.add(date)
        }
        choices.sortWith(
            compareBy<LocalDate> { penalty(it, running, today) }.thenBy { it.toEpochDay() }
        )
        return Immutable.copyList(choices)
    }

    @JvmStatic
    fun move(
        previous: StrengthProgramme,
        workoutId: String,
        destination: LocalDate,
        running: List<PlannedWorkout>,
        today: LocalDate,
        now: Instant,
        protectedIds: Set<String>,
    ): StrengthProgrammeEditor.Proposal {
        require(destination in alternatives(previous, workoutId, running, today, protectedIds)) {
            "That date is no longer an eligible lower-conflict option. Refresh the schedule."
        }
        val blocks =
            previous.blocks().map { block ->
                copy(
                    block,
                    block
                        .workouts()
                        .map { w ->
                            if (w.id() == workoutId)
                                StrengthProgramme.Workout(
                                    w.id(),
                                    destination,
                                    w.expectedMinutes(),
                                    w.definition(),
                                    w.notes(),
                                )
                            else w
                        }
                        .sortedBy { it.date().toEpochDay() },
                )
            }
        return proposal(
            previous,
            blocks,
            today,
            now,
            protectedIds,
            "Athlete requested a lower-conflict gym date for $workoutId on $destination. Workout targets and running plans are unchanged; review and activate separately.",
        )
    }

    private fun penalty(date: LocalDate, running: List<PlannedWorkout>, today: LocalDate): Int {
        var total = 0
        for (run in running) if (
            TrainingRecovery.demanding(run) && run.date().toEpochDay() >= today.toEpochDay()
        ) {
            val gap = run.date().toEpochDay() - date.toEpochDay()
            total +=
                when {
                    gap == 0L -> 4
                    gap == 1L -> 3
                    gap == -1L -> 1
                    run.category() == WorkoutCategory.RACE && gap in 2L..6L -> 2
                    else -> 0
                }
        }
        return total
    }

    private fun find(p: StrengthProgramme, id: String): StrengthProgramme.Workout =
        p.workouts().firstOrNull { it.id() == id }
            ?: throw IllegalArgumentException("Programme workout is unavailable.")

    private fun copy(
        b: StrengthProgramme.Block,
        workouts: List<StrengthProgramme.Workout>,
    ): StrengthProgramme.Block =
        StrengthProgramme.Block(
            b.id(),
            b.phase(),
            b.name(),
            b.start(),
            b.weeks(),
            workouts,
            b.explanation(),
        )

    private fun proposal(
        old: StrengthProgramme,
        blocks: List<StrengthProgramme.Block>,
        today: LocalDate,
        now: Instant,
        protectedIds: Set<String>,
        reason: String,
    ): StrengthProgrammeEditor.Proposal {
        val effective = listOf(today, old.effectiveFrom(), old.start()).maxBy { it.toEpochDay() }
        require(
            effective.toEpochDay() <= old.end().toEpochDay() && !now.isBefore(old.createdAt())
        ) {
            "Review the programme dates and device clock before creating a proposal."
        }
        val next =
            StrengthProgramme(
                old.id(),
                nextConcreteRevision(old.revision()),
                old.revision(),
                now,
                old.name(),
                old.origin(),
                old.templateId(),
                old.settings(),
                blocks,
                effective,
                reason,
                old.tradeoffs(),
            )
        return StrengthProgrammeEditor.Proposal(old, next, protectedIds, emptyList())
    }
}
