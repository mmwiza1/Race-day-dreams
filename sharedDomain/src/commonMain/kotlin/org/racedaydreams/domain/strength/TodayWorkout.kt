package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.41: one planned workout done with other equipment today. The programme, the place it was
 * planned for and every other workout stay as they are; only the workout that is started differs.
 */
object TodayWorkout {
    data class Change(val from: String, val to: String?, val why: String)

    data class Result(
        val definition: GymWorkoutDefinition,
        val changes: List<Change>,
        /** Exercises that stay as planned. */
        val kept: Int,
        /** Exercises with fewer sets because there is less time, such as "Back squat: 2 sets". */
        val fewer: List<String> = emptyList(),
        /** The new estimate, when time was the question. */
        val minutes: Int? = null,
    )

    /**
     * Exercises that need something missing are replaced by the closest one that is possible here.
     * An exercise with nothing suitable is left out rather than replaced by something unrelated.
     */
    fun with(
        planned: GymWorkoutDefinition,
        settings: StrengthProgramme.Settings,
        equipment: Set<Equipment>,
        excluded: Set<String> = emptySet(),
        favourites: Set<String> = emptySet(),
        custom: Map<String, ExerciseMetadata.EquipmentRequirement> = emptyMap(),
    ): Result {
        val there = settings.with(null).with(equipment)
        val changes = mutableListOf<Change>()
        fun possible(slot: GymWorkoutDefinition.Slot): Boolean {
            val id = slot.exercise().id()
            val needs = ExerciseMetadataCatalog.find(id)?.equipment() ?: custom[id]
            // Nothing is known about it, so the athlete decides.
            return needs?.availableWith(equipment) != false
        }
        val used = planned.slots().filter(::possible).map { it.exercise().id() }.toMutableSet()
        val slots =
            planned.slots().mapNotNull { slot ->
                if (possible(slot)) return@mapNotNull slot
                val from = slot.exercise()
                val choice =
                    ExerciseSubstitutionEngine.rank(
                            ExerciseSubstitutionEngine.Context(
                                from,
                                settings.goal(),
                                settings.experience(),
                                equipment,
                                excluded + used,
                                favourites,
                                emptySet(),
                                ExerciseSubstitutionEngine.Reason.EQUIPMENT_UNAVAILABLE,
                            ),
                            50,
                        )
                        .firstOrNull { planned.structure() == null || !it.measurementChanged() }
                if (choice == null) {
                    require(planned.structure() == null) {
                        "${from.name()} has no match with this equipment, and this workout's timed blocks need every exercise. Choose Gym now for a workout that fits this place."
                    }
                    changes +=
                        Change(from.name(), null, "Nothing suitable fits the equipment here.")
                    return@mapNotNull null
                }
                val to = choice.exercise()
                used += to.id()
                changes += Change(from.name(), to.name(), choice.explanation())
                slot.copy(
                    exercise = to,
                    target =
                        slot.target()?.let { target ->
                            if (planned.structure() != null) target.withoutLoadReference()
                            else
                                SessionComposer.targetFor(
                                    there,
                                    to,
                                    target.sets(),
                                    if (
                                        target.effort()?.scale() ==
                                            GymWorkoutDefinition.EffortScale.RIR
                                    )
                                        GymProgramme.Effort.RIR
                                    else GymProgramme.Effort.RPE,
                                )
                        },
                )
            }
        require(slots.isNotEmpty()) {
            "Nothing in this workout can be done with this equipment. Choose Gym now for a workout that fits this place."
        }
        // A superset that lost its partner is an ordinary exercise.
        val pairs = slots.groupingBy { it.supersetGroup() }.eachCount()
        val whole =
            slots.map { if (pairs[it.supersetGroup()] == 1) it.copy(supersetGroup = null) else it }
        return Result(
            planned.copy(slots = whole),
            changes,
            whole.size - changes.count { it.to != null },
        )
    }

    /**
     * The same workout in [minutes] or less. Big exercises come first, each with a useful two sets;
     * then their other sets, then small exercises. Weights and repetitions stay; only sets and long
     * rests shrink, so what is done still counts towards the same plan.
     */
    fun within(result: Result, minutes: Int): Result {
        require(minutes in TrainingWeek.MINUTES) { TrainingWeek.MINUTES_WORDS }
        val planned = result.definition
        val before = WorkoutDuration.estimatedMinutes(planned)
        if (before <= minutes) return result.copy(minutes = before)
        val blocks = planned.structure()
        if (blocks != null) throw IllegalArgumentException(blocksWithin(planned, blocks, minutes))
        val longestRest =
            if (minutes <= ProgrammeTime.SHORT) 90 else if (minutes <= 30) 120 else 180
        val slots =
            planned.slots().map { slot ->
                val target = slot.target()
                val rest = target?.restSeconds()
                if (rest == null || rest <= longestRest) slot
                else slot.copy(target = target.copy(restSeconds = longestRest))
            }
        val sets = IntArray(slots.size)
        fun wanted(index: Int) = slots[index].target()?.sets() ?: 1
        fun trimmed() =
            slots.mapIndexedNotNull { index, slot ->
                if (sets[index] == 0) null
                else slot.target()?.let { slot.copy(target = it.copy(sets = sets[index])) } ?: slot
            }
        fun fits() = WorkoutDuration.estimatedMinutes(trimmed(), minutes) <= minutes
        fun raise(index: Int, to: Int) {
            val old = sets[index]
            sets[index] = minOf(to, wanted(index))
            if (!fits()) sets[index] = old
        }
        val (small, big) =
            slots.indices.partition { ProgrammeTime.accessory(slots[it].exercise().id()!!) }
        for (group in listOf(big, small)) {
            for (index in group) raise(index, 2)
            for (round in 3..group.maxOfOrNull(::wanted).let { it ?: 0 }) for (index in group) if (
                sets[index] > 0
            )
                raise(index, round)
        }
        if (sets.all { it == 0 }) raise((big + small).first(), 1)
        require(sets.any { it > 0 }) {
            "Not even one exercise fits $minutes minutes. Choose Gym now for a short workout of its own."
        }
        val kept = trimmed()
        val pairs = kept.groupingBy { it.supersetGroup() }.eachCount()
        val whole =
            kept.map { if (pairs[it.supersetGroup()] == 1) it.copy(supersetGroup = null) else it }
        return result.copy(
            definition = planned.copy(slots = whole),
            changes =
                result.changes +
                    slots.indices
                        .filter { sets[it] == 0 }
                        .map { Change(slots[it].exercise().name(), null, "No time for it today.") },
            kept = slots.indices.count { sets[it] == wanted(it) },
            fewer =
                slots.indices
                    .filter { sets[it] in 1 until wanted(it) }
                    .map {
                        "${slots[it].exercise().name()}: ${sets[it]} ${if (sets[it] == 1) "set" else "sets"} instead of ${wanted(it)}"
                    },
            minutes = WorkoutDuration.estimatedMinutes(whole, minutes),
        )
    }

    /** Timed blocks keep their clocks, so with less time whole blocks are left for another day. */
    private fun blocksWithin(
        planned: GymWorkoutDefinition,
        structure: WorkoutStructure,
        minutes: Int,
    ): String {
        val fitting =
            (structure.blocks.size - 1 downTo 1).firstOrNull { count ->
                WorkoutDuration.structuredSeconds(
                    planned.slots(),
                    structure.copy(blocks = structure.blocks.take(count)),
                ) <= minutes * 60
            }
        return if (fitting == null)
            "The first timed block does not fit $minutes minutes. Choose Gym now for a short workout of its own."
        else
            "This workout runs in timed blocks. In $minutes minutes you can do the first ${if (fitting == 1) "block" else "$fitting blocks"} and then finish; what you did is saved."
    }
}
