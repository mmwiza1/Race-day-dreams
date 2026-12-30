package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.*

/**
 * How a generated programme bends to breaks, recent effort and races (0.25 Part 8D; every programme
 * since 0.36).
 *
 * These are planning rules, stated in the trade-off notes. None of them claims to measure fatigue,
 * readiness or recovery, and none of them prescribes a load.
 * - **Return after a break (F25-13).** When strength sessions were logged before the block and the
 *   most recent one is at least 3 weeks before its start, week 1 is a rebuilding week: one fewer
 *   set per exercise (never below one) and an effort ceiling of RPE 6. After a gap of 8 weeks or
 *   more, week 2 also keeps the lower ceiling (RPE 7). Earlier loads are not assumed to be current.
 *   With no logged history at all there is nothing to return from, so no rebuilding week is added.
 * - **Adaptive lighter week (decision 3.4).** Added only when the evidence supports it, and never
 *   in a rebuilding block:
 *     - when the athlete arrives with at least 6 consecutive weeks of logged training and there is
 *       evidence of accumulated demand (recorded effort averaging RPE 7.5 or more, or a demanding
 *       block: 4+ sessions a week, or a strength or power goal beyond beginner level), week 6
 *       becomes lighter, because by then the run of continuous weeks reaches 12 (0.25 Part 8G);
 *     - when at least 6 working sets in the 3 weeks before the block recorded effort and their mean
 *       is RPE 8.5 or more (RIR 1.5 or less), week 4 becomes lighter instead.
 *
 *   A lighter week has one fewer set per exercise and an effort ceiling one point lower. It is
 *   skipped when a race already reduces the same part of the block. Missing effort is not treated
 *   as low effort; it simply does not trigger the effort rule.
 * - **Races (F25-15).** Sessions from two days before to one day after a race drop their demanding
 *   lower-body work; a full-body day becomes an upper-body one. The rest of the easing time before
 *   a race, and the easy days after it, use one easy set of each exercise.
 */
internal object ProgrammeAdaptation {
    const val REBUILD_GAP_DAYS: Long = 21
    const val LONG_BREAK_DAYS: Long = 56
    const val CONTINUOUS_WEEKS: Int = 6

    /** 0.41: weeks without an easier one before a demanding block ends with one. Our choice. */
    const val EASE_AFTER_WEEKS: Int = 8
    const val HIGH_EFFORT_RPE: Double = 8.5
    const val HIGH_EFFORT_SETS: Int = 6
    const val SUSTAINED_EFFORT_RPE: Double = 7.5

    /** Four or more sessions a week, or heavy strength or power work beyond beginner level. */
    fun demandingBlock(settings: StrengthProgramme.Settings): Boolean =
        settings.frequency() >= 4 ||
            settings.experience() != GymProgramme.Experience.BEGINNER &&
                (settings.goal() == GymProgramme.Goal.STRENGTH ||
                    settings.goal() == GymProgramme.Goal.POWER)

    class History(
        val lastSession: LocalDate?,
        val gapDays: Long?,
        val continuousWeeks: Int,
        val recentEffortSets: Int,
        val recentMeanEffort: Double?,
    )

    fun history(actual: List<StrengthSession>, start: LocalDate): History {
        val dates =
            actual
                .map { CalendarDates.atOffset(it.startedAt(), it.offset()) }
                .filter { it.toEpochDay() < start.toEpochDay() }
        val last = dates.maxByOrNull { it.toEpochDay() }
        val gap = last?.let { start.toEpochDay() - it.toEpochDay() }
        val weeksWithTraining = dates.map { (start.toEpochDay() - 1 - it.toEpochDay()) / 7 }.toSet()
        var continuous = 0
        while (continuous.toLong() in weeksWithTraining) continuous++
        var effortSets = 0
        var effortTotal = 0.0
        for (session in actual) {
            val date = CalendarDates.atOffset(session.startedAt(), session.offset())
            val age = start.toEpochDay() - date.toEpochDay()
            if (age < 1 || age > 21) continue
            for (block in session.exercises()) for (set in block.sets()) {
                if (!TrainingExposure.workingSet(block.exercise().id(), set)) continue
                val effort = set.coachingRpe() ?: continue
                effortSets++
                effortTotal += effort
            }
        }
        return History(
            last,
            gap,
            continuous,
            effortSets,
            if (effortSets == 0) null else effortTotal / effortSets,
        )
    }

    enum class WeekKind {
        REBUILD,
        REBUILD_CEILING,
        LIGHTER,
    }

    class WeekAdjustments(val byWeek: Map<Int, WeekKind>, val notes: List<String>)

    /** Two days before a race to one day after it. */
    fun besideRace(day: LocalDate, races: Collection<LocalDate>): Boolean =
        races.any { it.toEpochDay() - day.toEpochDay() in -1L..2L }

    fun weekAdjustments(
        settings: StrengthProgramme.Settings,
        history: History,
        races: List<LocalDate>,
        start: LocalDate,
        weeks: Int,
        /** 0.41: the last week of each development block that another one follows. */
        blockEnds: List<Int> = emptyList(),
    ): WeekAdjustments {
        val byWeek = mutableMapOf<Int, WeekKind>()
        val notes = mutableListOf<String>()
        val gap = history.gapDays
        val rebuilding = gap != null && gap >= REBUILD_GAP_DAYS
        if (rebuilding) {
            byWeek[0] = WeekKind.REBUILD
            val weeks = gap!! / 7
            if (gap >= LONG_BREAK_DAYS && weeks > 1) {
                byWeek[1] = WeekKind.REBUILD_CEILING
                notes +=
                    "Your last logged strength session was $weeks weeks before this programme. Week 1 uses one fewer set per exercise and an effort ceiling of RPE 6, and week 2 keeps the ceiling at RPE 7, to rebuild gradually. Earlier loads are not assumed to be current; choose loads that feel manageable."
            } else
                notes +=
                    "Your last logged strength session was $weeks weeks before this programme. Week 1 uses one fewer set per exercise and an effort ceiling of RPE 6 to rebuild gradually. Earlier loads are not assumed to be current; choose loads that feel manageable."
        }
        if (!rebuilding) {
            val highEffort =
                history.recentEffortSets >= HIGH_EFFORT_SETS &&
                    (history.recentMeanEffort ?: 0.0) >= HIGH_EFFORT_RPE
            // 0.25 Part 8G (§10): a run of continuous weeks alone no longer triggers a lighter
            // week. It also needs evidence of accumulated demand: recorded effort averaging at
            // least RPE 7.5, or a demanding block (four or more sessions a week, or a strength or
            // power goal beyond beginner level). Training that is progressing comfortably is not
            // reduced just because the calendar says so; missing effort is not read as either.
            val sustainedEffort =
                history.recentEffortSets >= HIGH_EFFORT_SETS &&
                    (history.recentMeanEffort ?: 0.0) >= SUSTAINED_EFFORT_RPE
            val continuity =
                history.continuousWeeks >= CONTINUOUS_WEEKS &&
                    (sustainedEffort || demandingBlock(settings))
            val week =
                when {
                    highEffort -> 3
                    continuity -> 5
                    else -> null
                }
            if (week != null && week < weeks) {
                val weekStart = start.plusWeeks(week.toLong())
                val raceNearby =
                    races.any {
                        it.toEpochDay() >= weekStart.toEpochDay() - 7 &&
                            it.toEpochDay() <= weekStart.toEpochDay() + 13
                    }
                if (!raceNearby) {
                    byWeek[week] = WeekKind.LIGHTER
                    notes +=
                        if (highEffort)
                            "Week ${week + 1} is lighter (one fewer set and a lower effort ceiling) because your recent logged sets averaged RPE ${formatEffort(history.recentMeanEffort!!)} or harder. This is a planning choice, not a measurement of fatigue."
                        else
                            "Week ${week + 1} is lighter (one fewer set and a lower effort ceiling) because this programme follows ${history.continuousWeeks} consecutive weeks of logged strength training ${if (sustainedEffort) "at a recorded effort averaging RPE ${formatEffort(history.recentMeanEffort!!)}" else "and the programme itself is demanding"}. This is a planning choice, not a measurement of fatigue."
                }
            }
        }
        // 0.41: a programme of months only had the lighter week above. Demanding ones may now also
        // end a block with one, after at least two months without. Comfortable training does not.
        val eased = mutableListOf<Int>()
        if (demandingBlock(settings))
            for (week in blockEnds) {
                val monday = start.plusWeeks(week.toLong()).toEpochDay()
                // A race eases the weeks around it by itself.
                val race =
                    races
                        .map { ((it.toEpochDay() - start.toEpochDay()).floorDiv(7L)).toInt() }
                        .filter { it <= week }
                        .maxOrNull()
                val last =
                    listOfNotNull(byWeek.keys.filter { it < week }.maxOrNull(), race).maxOrNull()
                val since = if (last == null) week + 1 + history.continuousWeeks else week - last
                if (
                    since < EASE_AFTER_WEEKS ||
                        races.any { it.toEpochDay() in monday - 7..monday + 13 }
                )
                    continue
                byWeek[week] = WeekKind.LIGHTER
                eased += week + 1
            }
        if (eased.isNotEmpty())
            notes +=
                "Week${if (eased.size > 1) "s" else ""} ${eased.joinToString(" and ")} ${if (eased.size > 1) "are" else "is"} lighter (one fewer set and a lower effort ceiling) before the next block, because this programme is demanding and two months would pass without an easier week. This is a planning choice, not a measurement of fatigue."
        return WeekAdjustments(byWeek, notes)
    }

    private fun formatEffort(value: Double): String {
        val tenths = kotlin.math.round(value * 10).toInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    fun applyWeek(lifts: List<Lift>, kind: WeekKind?): List<Lift> =
        when (kind) {
            null -> lifts
            WeekKind.REBUILD -> lifts.map { ease(it, it.sets - 1, 6.0) }
            WeekKind.REBUILD_CEILING -> lifts.map { ease(it, it.sets, 7.0) }
            WeekKind.LIGHTER ->
                lifts.map { ease(it, it.sets - 1, (it.target.effort()?.maximum() ?: 7.0) - 1) }
        }

    /** One easy set of each exercise: race weeks, the days after a race and the last easy week. */
    fun oneEasySet(lifts: List<Lift>): List<Lift> = lifts.map { ease(it, 1, 6.0) }

    /** Next to a race: demanding lower-body exercises are removed; at least one exercise stays. */
    fun withoutDemandingLower(lifts: List<Lift>): List<Lift> =
        lifts
            .filterNot { demandingLower(it.exercise) }
            .ifEmpty { listOf(ease(lifts.first(), 1, 6.0)) }

    fun demandingLower(exercise: StrengthExercise): Boolean =
        TrainingExposure.lowerBody(exercise) &&
            TrainingExposure.demand(exercise) >= RecoveryDemand.MODERATE

    private fun ease(lift: Lift, sets: Int, maximumEffort: Double): Lift {
        val effort = lift.target.effort() ?: return lift.with(sets = sets.coerceAtLeast(1))
        val ceiling = minOf(maximumEffort, effort.maximum())
        return lift.with(sets.coerceAtLeast(1), minOf(effort.minimum(), ceiling), ceiling)
    }
}
