package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.*

/**
 * Block-level adaptations of a generated six-week gym programme (0.25 Part 8D).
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
 *   lower-body work (an upper-body variant is used where the template has one). Sessions three to
 *   six days before a race keep their lower-body exercises with one fewer set and an effort ceiling
 *   of RPE 7. Each race is handled separately, so two races close together each get their own
 *   reduction and normal training resumes between them when there is room.
 */
internal object ProgrammeAdaptation {
    const val REBUILD_GAP_DAYS: Long = 21
    const val LONG_BREAK_DAYS: Long = 56
    const val CONTINUOUS_WEEKS: Int = 6
    const val HIGH_EFFORT_RPE: Double = 8.5
    const val HIGH_EFFORT_SETS: Int = 6
    const val SUSTAINED_EFFORT_RPE: Double = 7.5

    /** Four or more sessions a week, or heavy strength or power work beyond beginner level. */
    fun demandingBlock(settings: GymProgramme.Settings): Boolean =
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

    enum class RaceRelation {
        ADJACENT,
        RACE_WEEK,
    }

    fun raceRelation(day: LocalDate, races: List<LocalDate>): RaceRelation? {
        var result: RaceRelation? = null
        for (race in races) {
            val before = race.toEpochDay() - day.toEpochDay()
            if (before in -1L..2L) return RaceRelation.ADJACENT
            if (before in 3L..6L) result = RaceRelation.RACE_WEEK
        }
        return result
    }

    fun weekAdjustments(
        settings: GymProgramme.Settings,
        history: History,
        races: List<LocalDate>,
        start: LocalDate,
    ): WeekAdjustments {
        val byWeek = mutableMapOf<Int, WeekKind>()
        val notes = mutableListOf<String>()
        val gap = history.gapDays
        val rebuilding = gap != null && gap >= REBUILD_GAP_DAYS
        if (rebuilding) {
            byWeek[0] = WeekKind.REBUILD
            val weeks = gap!! / 7
            if (gap >= LONG_BREAK_DAYS) {
                byWeek[1] = WeekKind.REBUILD_CEILING
                notes +=
                    "Your last logged strength session was $weeks weeks before this block. Week 1 uses one fewer set per exercise and an effort ceiling of RPE 6, and week 2 keeps the ceiling at RPE 7, to rebuild gradually. Earlier loads are not assumed to be current; choose loads that feel manageable."
            } else
                notes +=
                    "Your last logged strength session was $weeks weeks before this block. Week 1 uses one fewer set per exercise and an effort ceiling of RPE 6 to rebuild gradually. Earlier loads are not assumed to be current; choose loads that feel manageable."
        }
        if (races.isNotEmpty())
            notes +=
                "Race${if (races.size > 1) "s" else ""} on ${races.joinToString(", ") { formatGymProgrammeDate(it) }}: demanding lower-body work is removed from two days before to the day after each race, and lower-body sets are reduced in the rest of that race week. Upper-body work continues."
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
            if (week != null) {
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
                            "Week ${week + 1} is lighter (one fewer set and a lower effort ceiling) because this block follows ${history.continuousWeeks} consecutive weeks of logged strength training ${if (sustainedEffort) "at a recorded effort averaging RPE ${formatEffort(history.recentMeanEffort!!)}" else "and the block itself is demanding"}. This is a planning choice, not a measurement of fatigue."
                }
            }
        }
        return WeekAdjustments(byWeek, notes)
    }

    private fun formatEffort(value: Double): String {
        val tenths = kotlin.math.round(value * 10).toInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    fun applyWeek(
        exercises: List<GymProgramme.Prescription>,
        kind: WeekKind?,
    ): List<GymProgramme.Prescription> =
        when (kind) {
            null -> exercises
            WeekKind.REBUILD -> exercises.map { adjust(it, it.sets() - 1, 6, "Rebuilding week.") }
            WeekKind.REBUILD_CEILING ->
                exercises.map { adjust(it, it.sets(), 7, "Rebuilding week.") }
            WeekKind.LIGHTER ->
                exercises.map { adjust(it, it.sets() - 1, it.maximumRpe() - 1, "Lighter week.") }
        }

    /** Race week: demanding lower-body exercises keep fewer sets and a lower effort ceiling. */
    fun reduceLower(exercises: List<GymProgramme.Prescription>): List<GymProgramme.Prescription> =
        exercises.map {
            if (demandingLower(it.exerciseId())) adjust(it, it.sets() - 1, 7, "Race week.") else it
        }

    /** Next to a race: demanding lower-body exercises are removed; at least one exercise stays. */
    fun withoutDemandingLower(
        exercises: List<GymProgramme.Prescription>
    ): List<GymProgramme.Prescription> {
        val kept = exercises.filterNot { demandingLower(it.exerciseId()) }
        return kept.ifEmpty {
            listOf(adjust(exercises.first(), 1, 6, "Race week: one easy set only."))
        }
    }

    private fun demandingLower(id: String): Boolean {
        val exercise = ExerciseCatalog.definition(id)?.exercise() ?: return false
        return TrainingExposure.lowerBody(exercise) &&
            TrainingExposure.demand(exercise) >= RecoveryDemand.MODERATE
    }

    private fun adjust(
        prescription: GymProgramme.Prescription,
        sets: Int,
        maxRpe: Int,
        label: String,
    ): GymProgramme.Prescription {
        val ceiling = maxRpe.coerceAtMost(prescription.maximumRpe())
        return GymProgramme.Prescription(
            prescription.exerciseId(),
            sets.coerceAtLeast(1),
            prescription.minimumReps(),
            prescription.maximumReps(),
            prescription.seconds(),
            prescription.metres(),
            prescription.minimumRpe().coerceAtMost(ceiling),
            ceiling,
            prescription.restSeconds(),
            "$label ${prescription.intent()}",
        )
    }
}
