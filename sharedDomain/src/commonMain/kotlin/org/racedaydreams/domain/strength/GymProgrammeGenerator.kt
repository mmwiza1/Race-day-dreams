package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.abs
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/**
 * Original deterministic six-week blocks; scheduling penalties are inspectable product heuristics.
 */
class GymProgrammeGenerator internal constructor(private val oneOffEquipment: Set<Equipment>?) {
    constructor() : this(null)

    @JvmOverloads
    fun generate(
        id: String?,
        version: Int,
        createdAt: Instant?,
        reason: String?,
        settings: GymProgramme.Settings,
        start: LocalDate,
        runs: List<PlannedWorkout>,
        actual: List<StrengthSession>,
        favourites: Set<String> = emptySet(),
        excluded: Set<String>? = emptySet(),
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
    ): GymProgramme {
        if (excluded == null) throw NullPointerException("exercise exclusions")
        val sessions = mutableListOf<GymProgramme.Session>()
        val tradeoffs = linkedSetOf<String>()
        val end = start.plusWeeks(6).minusDays(1)
        val hardActual = StrengthAnalytics.hardLowerBodyDates(actual)
        val plannedLowerDates = linkedSetOf<LocalDate>()
        val plans = mutableListOf<SessionPlan>()
        var lowerSessionOrdinal = 0
        val templateOrdinals = mutableMapOf<String, Int>()
        val placements = placements(settings, excluded, oneOffEquipment, goals, tradeoffs)
        for (i in 0 until settings.frequency()) {
            val template = template(settings.frequency(), i)
            val lowerTemplate = template == "Lower" || template == "Full body"
            val ordinal = templateOrdinals.getOrElse(template) { 0 }
            templateOrdinals[template] = ordinal + 1
            val built =
                prescriptions(
                    settings,
                    template,
                    ordinal,
                    lowerSessionOrdinal,
                    favourites,
                    excluded,
                    oneOffEquipment,
                    goals,
                    placements[i],
                )
            val exercises = built.exercises
            tradeoffs.addAll(built.notes)
            // The same session with the other main lower lift (squat <-> hinge), used when an
            // upper-emphasis day would otherwise remove a whole lower pattern from the block.
            val alternate =
                if (lowerTemplate)
                    runCatching {
                            prescriptions(
                                    settings,
                                    template,
                                    ordinal,
                                    lowerSessionOrdinal + 1,
                                    favourites,
                                    excluded,
                                    oneOffEquipment,
                                    goals,
                                    placements[i],
                                )
                                .exercises
                        }
                        .getOrNull()
                        ?.takeIf { it.isNotEmpty() }
                else null
            val parity = lowerSessionOrdinal % 2
            if (lowerTemplate) lowerSessionOrdinal++
            val upperVariant =
                if (template == "Full body")
                    runCatching {
                            prescriptions(
                                    settings,
                                    "Upper",
                                    ordinal,
                                    0,
                                    favourites,
                                    excluded,
                                    oneOffEquipment,
                                    goals,
                                    placements[i].filterNot {
                                        StrengthGoalPolicy.lowerBody(it.exerciseId)
                                    },
                                )
                                .exercises
                        }
                        .getOrNull()
                        ?.takeIf { it.isNotEmpty() && !lowerConflict(it) }
                else null
            plans.add(
                SessionPlan(
                    template,
                    exercises,
                    lowerConflict(exercises),
                    upperVariant,
                    if (lowerTemplate) parity else null,
                    alternate,
                    built.candidates,
                    built.compact,
                )
            )
        }
        goals.missingMuscles(plans.flatMap { p -> p.exercises.map { it.exerciseId() } })?.let {
            tradeoffs.add(it)
        }
        for ((index, plan) in plans.withIndex()) {
            shortfallReason(settings, plan.candidates, plan.exercises, plan.compact)?.let {
                tradeoffs.add("${plan.template} ${index + 1}: $it")
            }
        }
        val history = ProgrammeAdaptation.history(actual, start)
        val races =
            runs
                .filter { it.category() == WorkoutCategory.RACE }
                .map { it.date() }
                .filter {
                    it.toEpochDay() >= start.toEpochDay() - 2 &&
                        it.toEpochDay() <= end.toEpochDay() + 2
                }
                .distinct()
                .sortedBy { it.toEpochDay() }
        val weekAdjustments = ProgrammeAdaptation.weekAdjustments(settings, history, races, start)
        tradeoffs.addAll(weekAdjustments.notes)
        val events = mutableListOf<ConflictEvent>()
        for (programmeWeek in 0 until 6) {
            val week = start.plusWeeks(programmeWeek.toLong())
            val candidates =
                (0..6)
                    .map { week.plusDays(it.toLong()) }
                    .filter { it.getDayOfWeek() in settings.days() }
            val best = Search(settings, runs, hardActual, plannedLowerDates, plans, week)
            best.permute(candidates, mutableListOf(), mutableSetOf())
            // Upper-emphasis on days next to demanding runs, but never every lower session of the
            // week: at least one keeps its lower-body work (F25-14).
            val adjacent =
                best.chosen.indices.filter { i ->
                    val plan = plans[i]
                    plan.lower &&
                        plan.upperVariant != null &&
                        settings.priority() != GymProgramme.Priority.STRENGTH_FIRST &&
                        runs.any {
                            demanding(it.category()) &&
                                it.category() != WorkoutCategory.RACE &&
                                (it.date() == best.chosen[i] ||
                                    it.date() == best.chosen[i].plusDays(1))
                        }
                }
            val keepsLower = best.chosen.indices.count { plans[it].lower && it !in adjacent }
            val upperEmphasis =
                if (keepsLower > 0 || adjacent.isEmpty()) adjacent.toSet()
                else adjacent.drop(1).toSet()
            // When upper emphasis removes sessions, rotate the main lower lift across the sessions
            // that keep lower work so both squat and hinge patterns stay in the block.
            val kept =
                best.chosen.indices.filter {
                    plans[it].lower && plans[it].parity != null && it !in upperEmphasis
                }
            val lostPattern =
                upperEmphasis.any { plans[it].parity != null } &&
                    kept.isNotEmpty() &&
                    kept.map { plans[it].parity }.toSet().size == 1 &&
                    plans.any { p -> p.parity != null && p.parity != plans[kept[0]].parity }
            val swapped =
                if (!lostPattern) emptySet()
                else if (kept.size == 1) if (programmeWeek % 2 == 1) kept.toSet() else emptySet()
                else kept.filterIndexed { k, _ -> k % 2 == 1 }.toSet()
            for (i in best.chosen.indices) {
                val day = best.chosen[i]
                val plan = plans[i]
                var exercises =
                    if (i in swapped) plan.alternate ?: plan.exercises else plan.exercises
                var title = "${plan.template} ${i + 1}"
                val race = ProgrammeAdaptation.raceRelation(day, races)
                if (race == ProgrammeAdaptation.RaceRelation.ADJACENT) {
                    exercises =
                        plan.upperVariant ?: ProgrammeAdaptation.withoutDemandingLower(exercises)
                    if (plan.upperVariant != null) title += " (upper emphasis)"
                } else if (i in upperEmphasis) {
                    exercises = plan.upperVariant!!
                    title += " (upper emphasis)"
                } else if (race == ProgrammeAdaptation.RaceRelation.RACE_WEEK) {
                    exercises = ProgrammeAdaptation.reduceLower(exercises)
                }
                exercises =
                    ProgrammeAdaptation.applyWeek(exercises, weekAdjustments.byWeek[programmeWeek])
                val lower = lowerConflict(exercises)
                events.addAll(conflictEvents(day, lower, runs, programmeWeek, i in upperEmphasis))
                if (lower && day.minusDays(1) in hardActual)
                    tradeoffs.add(
                        "Hard lower-body work was actually recorded before ${formatGymProgrammeDate(day)}. Review the proposed session before training."
                    )
                if (lower) plannedLowerDates.add(day)
                sessions.add(
                    GymProgramme.Session(
                        "$id-v$version-$day",
                        day,
                        title,
                        exercises,
                        explanation(settings, exercises),
                    )
                )
            }
        }
        tradeoffs.addAll(summariseConflicts(events))
        sessions.sortBy { it.date().toEpochDay() }
        val lowerDates = plannedLowerDates.sortedBy { it.toEpochDay() }
        val consecutive = linkedMapOf<Pair<DayOfWeek, DayOfWeek>, MutableList<Int>>()
        for (i in 1 until lowerDates.size) {
            val previous = lowerDates[i - 1]
            val day = lowerDates[i]
            if (day.toEpochDay() - previous.toEpochDay() == 1L)
                consecutive
                    .getOrPut(previous.getDayOfWeek() to day.getDayOfWeek()) { mutableListOf() }
                    .add(((day.toEpochDay() - start.toEpochDay()) / 7).toInt())
        }
        for ((days, weeks) in consecutive) tradeoffs.add(
            "Planned lower-body strength falls on consecutive days, ${dayName(days.first)} and ${dayName(days.second)}, ${weekPhrase(weeks)}. Consider moving a session or reducing gym effort; nothing has been removed."
        )
        if (settings.frequency() > 3 && settings.priority() == GymProgramme.Priority.RUNNING_FIRST)
            tradeoffs.add(
                "You selected frequent gym training with running first. Working sets are deliberately limited; more days are not inherently better."
            )
        val pulling =
            plans.any { p ->
                p.exercises.any {
                    val role = ExerciseMetadataCatalog.find(it.exerciseId())?.primaryRole()
                    role == ExerciseMetadata.Role.HORIZONTAL_PULL ||
                        role == ExerciseMetadata.Role.VERTICAL_PULL
                }
            }
        if (!pulling && plans.any { it.template != "Lower" && it.template != "Push" }) {
            val trunkPrescribed =
                plans.any { p ->
                    p.exercises.any {
                        ExerciseCatalog.definition(it.exerciseId())!!.category() == "Core"
                    }
                }
            val upperBack =
                plans.any { p ->
                    p.exercises.any { it.exerciseId() in ProgrammeSlots.upperBack.preferred }
                }
            tradeoffs.add(
                if (upperBack)
                    "No pulling equipment was selected, so this block has no rows or pull-ups. Prone Y raises or band pull-aparts train the upper back and shoulder blades instead; they are not equivalent to rows or pull-ups. A pull-up bar, a secure low bar or a band with a secure anchor would allow them."
                else if (trunkPrescribed)
                    "No pulling equipment was selected. Trunk work fills a practical slot; it is not equivalent to rows or pull-ups."
                else
                    "No pulling equipment was selected. This block does not prescribe rows or pull-ups."
            )
        }
        if (
            settings.goal() == GymProgramme.Goal.POWER &&
                settings.experience() == GymProgramme.Experience.BEGINNER
        )
            tradeoffs.add(
                "Beginner power preparation uses controlled fundamentals; technical Olympic lifts are not automatically prescribed."
            )
        return GymProgramme(
            id,
            version,
            createdAt,
            reason,
            settings,
            start,
            end,
            sessions,
            Immutable.copyList(tradeoffs),
        )
    }

    private data class SessionPlan(
        val template: String,
        val exercises: List<GymProgramme.Prescription>,
        val lower: Boolean,
        val upperVariant: List<GymProgramme.Prescription>?,
        val parity: Int?,
        val alternate: List<GymProgramme.Prescription>?,
        val candidates: Int = 0,
        val compact: Boolean = false,
    )

    internal data class Built(
        val exercises: List<GymProgramme.Prescription>,
        val notes: List<String>,
        val candidates: Int,
        val compact: Boolean,
    )

    private data class ConflictEvent(
        val gymDay: DayOfWeek,
        val relation: String,
        val run: WorkoutCategory,
        val runDay: DayOfWeek,
        val week: Int,
        val adapted: Boolean,
    )

    private class Search(
        val settings: GymProgramme.Settings,
        val runs: List<PlannedWorkout>,
        val actual: Set<LocalDate>,
        plannedLowerDates: Set<LocalDate>,
        val plans: List<SessionPlan>,
        val week: LocalDate,
    ) {
        val plannedLowerDates = Immutable.copySet(plannedLowerDates)
        var chosen: List<LocalDate> = emptyList()
        var best = Long.MAX_VALUE

        fun permute(
            days: List<LocalDate>,
            current: MutableList<LocalDate>,
            used: MutableSet<LocalDate>,
        ) {
            if (current.size == plans.size) {
                var score = 0L
                val conflictWeight =
                    when (settings.priority()) {
                        GymProgramme.Priority.RUNNING_FIRST -> 100
                        GymProgramme.Priority.BALANCED -> 60
                        else -> 30
                    }
                for (i in current.indices) {
                    val lower = plans[i].lower
                    score += schedulingPenalty(current[i], lower, runs, actual, conflictWeight)
                    if (lower && current[i].minusDays(1) in plannedLowerDates) score += 40
                    for (j in 0 until i) if (
                        lower &&
                            plans[j].lower &&
                            abs(current[i].toEpochDay() - current[j].toEpochDay()) == 1L
                    )
                        score += 40
                    score += abs(current[i].toEpochDay() - week.toEpochDay() - i * 7 / plans.size)
                }
                if (score < best) {
                    best = score
                    chosen = current.toList()
                }
                return
            }
            for (day in days) if (used.add(day)) {
                current.add(day)
                permute(days, current, used)
                current.removeAt(current.lastIndex)
                used.remove(day)
            }
        }
    }

    companion object {
        @JvmStatic
        fun template(frequency: Int, index: Int): String =
            when {
                frequency <= 3 -> "Full body"
                frequency == 4 -> if (index % 2 == 0) "Upper" else "Lower"
                frequency == 5 -> listOf("Upper", "Lower", "Push", "Pull", "Lower")[index]
                else -> listOf("Push", "Pull", "Lower")[index % 3]
            }

        private fun schedulingPenalty(
            day: LocalDate,
            lower: Boolean,
            runs: List<PlannedWorkout>,
            actual: Set<LocalDate>,
            conflictWeight: Int,
        ): Int {
            if (!lower) return 0
            var penalty = if (day.minusDays(1) in actual) conflictWeight else 0
            for (run in runs) {
                if (!demanding(run.category())) continue
                if (run.date() == day || run.date() == day.plusDays(1)) penalty += conflictWeight
                else if (run.date() == day.minusDays(1)) penalty += conflictWeight / 3
            }
            return penalty
        }

        /**
         * True when a planned session's lower-body demand is worth a running conflict note: its
         * lower-body weighted sets reach [TrainingExposure.PLANNED_LOWER_CONFLICT]. Adductor work
         * counts (decision 3.3); light accessory work such as calf raises alone does not.
         */
        @JvmStatic
        fun lowerConflict(exercises: List<GymProgramme.Prescription>): Boolean {
            var lower = 0.0
            for (prescription in exercises) {
                val definition = ExerciseCatalog.definition(prescription.exerciseId()) ?: continue
                val exercise = definition.exercise()
                if (!ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())) continue
                if (TrainingExposure.lowerBody(exercise))
                    lower += prescription.sets() * TrainingExposure.demand(exercise).weight
            }
            return lower >= TrainingExposure.PLANNED_LOWER_CONFLICT
        }

        private fun conflictEvents(
            day: LocalDate,
            lower: Boolean,
            runs: List<PlannedWorkout>,
            week: Int,
            adapted: Boolean,
        ): List<ConflictEvent> {
            val out = mutableListOf<ConflictEvent>()
            for (run in runs) {
                if (!demanding(run.category())) continue
                val relation =
                    when (run.date()) {
                        day -> "the same day as"
                        day.plusDays(1) -> "the day before"
                        day.minusDays(1) -> "the day after"
                        else -> continue
                    }
                if (!lower && !(adapted && relation != "the day after")) continue
                out.add(
                    ConflictEvent(
                        day.getDayOfWeek(),
                        relation,
                        run.category(),
                        run.date().getDayOfWeek(),
                        week,
                        adapted,
                    )
                )
            }
            return out
        }

        /** One note per repeating weekly pattern instead of one per session (F25-14). */
        private fun summariseConflicts(events: List<ConflictEvent>): List<String> {
            val grouped = linkedMapOf<List<Any>, MutableList<Int>>()
            for (event in events) grouped
                .getOrPut(
                    listOf(event.gymDay, event.relation, event.run, event.runDay, event.adapted)
                ) {
                    mutableListOf()
                }
                .add(event.week)
            return grouped.map { (key, weeks) ->
                val gymDay = dayName(key[0] as DayOfWeek)
                val relation = key[1] as String
                val run = categoryName(key[2] as WorkoutCategory)
                val runDay = dayName(key[3] as DayOfWeek)
                if (key[4] as Boolean)
                    "The $gymDay session uses an upper-body emphasis ${weekPhrase(weeks)} because it is $relation $run on $runDay. Lower-body work stays in your other sessions."
                else {
                    val advice =
                        if (relation == "the day after")
                            "Review recovery and reduce gym effort if needed; nothing has been removed."
                        else
                            "Consider separating sessions or reducing gym effort; nothing has been removed."
                    "Lower-body strength on $gymDay is $relation $run on $runDay ${weekPhrase(weeks)}. $advice"
                }
            }
        }

        internal fun dayName(day: DayOfWeek): String =
            day.name.lowercase().replaceFirstChar { it.uppercaseChar() }

        private fun categoryName(category: WorkoutCategory): String =
            category.name.lowercase().replace('_', ' ')

        /** "every week", "in week 3" or "in weeks 1, 2 and 4" for a six-week block. */
        internal fun weekPhrase(weeks: List<Int>): String {
            val distinct = weeks.distinct().sorted()
            if (distinct.size >= 6) return "every week"
            val labels = distinct.map { (it + 1).toString() }
            return if (labels.size == 1) "in week ${labels[0]}"
            else "in weeks ${labels.dropLast(1).joinToString(", ")} and ${labels.last()}"
        }

        @JvmStatic
        fun hasLowerBodyWork(exercises: List<GymProgramme.Prescription>): Boolean =
            exercises.any {
                val definition = ExerciseCatalog.definition(it.exerciseId())
                definition != null &&
                    definition.exercise().region() != StrengthExercise.Region.UPPER &&
                    definition.category() != "Core"
            }

        @JvmStatic
        fun conflicts(
            day: LocalDate,
            lower: Boolean,
            runs: List<PlannedWorkout>,
            actual: Set<LocalDate>,
        ): List<String> {
            val out = mutableListOf<String>()
            if (!lower) return out
            for (run in runs) {
                if (!demanding(run.category())) continue
                val relation =
                    when (run.date()) {
                        day -> "the same day as"
                        day.plusDays(1) -> "the day before"
                        day.minusDays(1) -> "the day after"
                        else -> continue
                    }
                val advice =
                    if (run.date() == day.minusDays(1))
                        "Review recovery and reduce gym effort if needed; nothing has been removed."
                    else
                        "Consider separating sessions or reducing gym effort; nothing has been removed."
                out.add(
                    "Lower-body strength on ${formatGymProgrammeDate(day)} is $relation ${run.category().name.lowercase().replace('_', ' ')} on ${formatGymProgrammeDate(run.date())}. $advice"
                )
            }
            if (day.minusDays(1) in actual)
                out.add(
                    "Hard lower-body work was actually recorded before ${formatGymProgrammeDate(day)}. Review the proposed session before training."
                )
            return Immutable.copyList(out)
        }

        @JvmStatic
        fun demanding(category: WorkoutCategory?): Boolean =
            category == WorkoutCategory.LONG_RUN ||
                category == WorkoutCategory.INTERVALS ||
                category == WorkoutCategory.TEMPO_THRESHOLD_RUN ||
                category == WorkoutCategory.RACE_PACE_RUN ||
                category == WorkoutCategory.PROGRESSION_RUN ||
                category == WorkoutCategory.RACE ||
                category == WorkoutCategory.TIME_TRIAL

        @JvmStatic
        fun available(id: String?, equipment: Set<String>): Boolean {
            if ("full gym" in equipment)
                return ExerciseCatalog.definition(id) != null &&
                    ExerciseMetadataCatalog.find(id)
                        ?.equipment()
                        ?.availableWith(GymNowWorkouts.capabilities(equipment)) != false
            val definition = ExerciseCatalog.definition(id) ?: return false
            val known = id!!
            if (
                definition.equipment() in
                    setOf("resistance bands", "stable step", "endless rope machine") ||
                    // 0.25 Part 8G (F25-28): 0.24 additions describe alternatives in their
                    // equipment text ("dumbbells or kettlebells"), which never equals a selected
                    // label, so they are matched on their structured equipment like 0.25 ones.
                    known in CatalogueAdditions024.ids() ||
                    CatalogueAdditions025.find(known) != null ||
                    CatalogueAdditions0311.find(known) != null ||
                    MobilityCatalogue025.find(known) != null
            )
                return ExerciseMetadataCatalog.require(known)
                    .equipment()
                    .availableWith(GymNowWorkouts.capabilities(equipment))
            val freeLoad =
                "dumbbells" in equipment || "kettlebells" in equipment || "barbell" in equipment
            if (known == "goblet-squat")
                return "dumbbells" in equipment || "kettlebells" in equipment
            if (known == "dumbbell-row" && "kettlebells" in equipment)
                return "dumbbells" in equipment ||
                    "bench" in equipment ||
                    "stable chair" in equipment
            if (known == "split-squat") return "bench" in equipment && freeLoad
            if (known == "hip-thrust")
                return "bench" in equipment && ("barbell" in equipment || "dumbbells" in equipment)
            if (
                known.contains("pull-up") ||
                    known.contains("chin-up") ||
                    known.startsWith("hanging-") ||
                    known == "toes-to-bar" ||
                    known == "dead-hang"
            )
                return "pull-up bar" in equipment && (!known.startsWith("weighted-") || freeLoad)
            if (known == "inverted-row")
                return "pull-up bar" in equipment || "squat rack" in equipment
            if (known == "bench-dip") return "bench" in equipment
            if (
                known in
                    listOf(
                        "dip",
                        "weighted-dip",
                        "ab-wheel",
                        "nordic-hamstring-curl",
                        "swiss-ball-leg-curl",
                        "sliding-leg-curl",
                    )
            )
                return false
            if (known in listOf("step-up", "box-step-up", "high-step-up"))
                return "bench" in equipment
            val required = definition.equipment()
            if (required == "bodyweight") return true
            if (required !in equipment) return false
            if (known == "back-squat" || known == "front-squat") return "squat rack" in equipment
            if (known.contains("bench-press"))
                return "bench" in equipment &&
                    (required == "dumbbells" || "squat rack" in equipment)
            return true
        }

        private fun prescriptions(
            settings: GymProgramme.Settings,
            template: String,
            sessionOrdinal: Int,
            lowerSessionOrdinal: Int,
            favourites: Set<String>,
            excluded: Set<String>,
            oneOffEquipment: Set<Equipment>?,
            goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
            placements: List<StrengthGoalPolicy.Placement> = emptyList(),
        ): Built {
            val selection =
                ProgrammeSlots.select(
                    template,
                    settings,
                    sessionOrdinal,
                    lowerSessionOrdinal,
                    favourites,
                    excluded,
                    oneOffEquipment,
                )
            require(selection.slots.isNotEmpty()) {
                "No suitable exercise fits your equipment and exclusions. Review these preferences; existing programmes are unchanged."
            }
            val compact = ProgrammeSlots.compact(settings, sessionOrdinal, lowerSessionOrdinal)
            val ids =
                goals.arrange(
                    selection.slots.map { it.second },
                    placements,
                    when (template) {
                        "Full body" -> null
                        else -> template == "Lower"
                    },
                ) { area ->
                    StrengthGoalPolicy.directExercise(area, settings.experience()) {
                        ProgrammeSlots.eligible(it, settings, excluded, oneOffEquipment)
                    }
                }
            return Built(
                prescriptionsForIds(
                    settings,
                    ids,
                    favourites,
                    compact = compact,
                    goals = goals,
                    placements = placements,
                ),
                selection.notes,
                ids.toSet().size,
                compact,
            )
        }

        /**
         * Targets for each exercise, fitted to the session length by [ProgrammeTime]. The same
         * targets and time model also serve an explicitly focused one-off workout.
         *
         * Main and secondary lifts use the goal's repetition range and rest. Accessories
         * (isolation, trunk, calf, hip-stability, scapular and carry work) use 8–12 repetitions
         * (10–15 for muscle building) and shorter rest, because 4–6 repetition targets suit heavy
         * compound lifts rather than a plank or a curl. Power exercises use 3–5 fast repetitions.
         */
        internal fun prescriptionsForIds(
            settings: GymProgramme.Settings,
            ids: List<String>,
            favourites: Set<String>,
            conservativeTimeBudget: Boolean = false,
            compact: Boolean = false,
            goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
            placements: List<StrengthGoalPolicy.Placement> = emptyList(),
        ): List<GymProgramme.Prescription> {
            var sets =
                if (
                    settings.experience() == GymProgramme.Experience.BEGINNER ||
                        settings.priority() == GymProgramme.Priority.RUNNING_FIRST
                )
                    2
                else 3
            if (
                settings.frequency() >= 4 &&
                    settings.priority() == GymProgramme.Priority.RUNNING_FIRST
            )
                sets = 2
            if (settings.minutes() <= 20 || compact) sets = minOf(sets, 2)
            if (goals.maintenance) sets = minOf(sets, StrengthGoalPolicy.MAINTENANCE_SETS)
            val out = mutableListOf<GymProgramme.Prescription>()
            val budget =
                (settings.minutes() * 60 * (if (conservativeTimeBudget) 0.95 else 1.0)).toInt()
            val runningFirst = settings.priority() == GymProgramme.Priority.RUNNING_FIRST
            val setCap = ProgrammeTime.maxSessionSets(settings.experience(), runningFirst)
            val exerciseCap = ProgrammeTime.maxExercises(settings.minutes())
            var used = ProgrammeTime.warmUpSeconds(settings.minutes())
            for (id in ids.toSet()) {
                if (out.size >= exerciseCap) break
                val prescription =
                    prescription(settings, id, sets, favourites).let { usual ->
                        goals.placed(id, placements)?.let {
                            goalPrescription(settings, usual, goals, it)
                        } ?: usual
                    }
                val cost = ProgrammeTime.exerciseSeconds(prescription)
                if (used + cost > budget && out.isNotEmpty()) continue
                if (out.sumOf { it.sets() } + prescription.sets() > setCap) break
                used += cost
                out.add(prescription)
            }
            // 0.28 PA26-002: fill remaining time with extra sets of the exercises already chosen,
            // main lifts first, within the per-exercise and per-session limits. Never adds
            // exercises, repeats movements or conditioning, and never exceeds the requested time.
            if (!compact && settings.minutes() > 20 && !goals.maintenance) {
                var changed = true
                while (changed) {
                    changed = false
                    val order =
                        out.indices.sortedBy {
                            if (ProgrammeTime.accessory(out[it].exerciseId())) 1 else 0
                        }
                    for (index in order) {
                        val current = out[index]
                        val limit =
                            ProgrammeTime.maxSetsPerExercise(
                                settings.experience(),
                                runningFirst,
                                ProgrammeTime.accessory(current.exerciseId()),
                                settings.minutes(),
                            )
                        if (current.sets() >= limit) continue
                        if (out.sumOf { it.sets() } + 1 > setCap) break
                        val grown = current.copy(sets = current.sets() + 1)
                        val extra =
                            ProgrammeTime.exerciseSeconds(grown) -
                                ProgrammeTime.exerciseSeconds(current)
                        if (used + extra > budget) continue
                        used += extra
                        out[index] = grown
                        changed = true
                    }
                }
            }
            return Immutable.copyList(out)
        }

        private fun goalPrescription(
            settings: GymProgramme.Settings,
            usual: GymProgramme.Prescription,
            goals: StrengthGoalPolicy,
            placement: StrengthGoalPolicy.Placement,
        ): GymProgramme.Prescription {
            val dose =
                goals.dose(
                    placement,
                    settings.experience() == GymProgramme.Experience.BEGINNER,
                    null,
                    usual.minimumRpe(),
                    usual.maximumRpe(),
                ) ?: return usual
            return GymProgramme.Prescription(
                usual.exerciseId(),
                usual.sets(),
                dose.minimumReps ?: 0,
                dose.maximumReps ?: 0,
                dose.seconds,
                null,
                dose.minimumRpe,
                dose.maximumRpe,
                dose.restSeconds,
                goals.reason(placement),
            )
        }

        /** Which weekly session practises which goal exercise. */
        private fun placements(
            settings: GymProgramme.Settings,
            excluded: Set<String>,
            oneOffEquipment: Set<Equipment>?,
            goals: StrengthGoalPolicy,
            notes: MutableCollection<String>,
        ): List<List<StrengthGoalPolicy.Placement>> {
            if (goals.isEmpty) return List(settings.frequency()) { emptyList() }
            var lower = 0
            val shapes =
                (0 until settings.frequency()).map { index ->
                    val template = template(settings.frequency(), index)
                    val ordinal = if (template == "Lower" || template == "Full body") lower++ else 0
                    StrengthGoalPolicy.Shape(
                        ProgrammeSlots.template(template, settings, index, ordinal)
                            .flatMap { it.roles }
                            .toSet(),
                        when (template) {
                            "Full body" -> null
                            else -> template == "Lower"
                        },
                    )
                }
            notes += goals.notes(settings.frequency())
            return goals.place(
                shapes,
                {
                    it !in excluded &&
                        available(it, settings.equipment()) &&
                        ExerciseMetadataCatalog.find(it)
                            ?.equipment()
                            ?.availableWith(
                                oneOffEquipment ?: GymNowWorkouts.capabilities(settings.equipment())
                            ) == true
                },
                notes,
            )
        }

        /**
         * 0.28 PA26-002: the accurate reason a session is estimated well below the requested
         * length, or null when it fills at least 75% of it.
         */
        internal fun shortfallReason(
            settings: GymProgramme.Settings,
            candidates: Int,
            exercises: List<GymProgramme.Prescription>,
            compact: Boolean = false,
            /** The shown estimate in seconds when it differs from the session model (one-offs). */
            estimateSeconds: Int? = null,
        ): String? {
            val seconds =
                estimateSeconds ?: ProgrammeTime.sessionSeconds(settings.minutes(), exercises)
            if (seconds * 4 >= settings.minutes() * 60 * 3) return null
            val estimate = maxOf(1, (seconds + 30) / 60)
            val runningFirst = settings.priority() == GymProgramme.Priority.RUNNING_FIRST
            val sets = exercises.sumOf { it.sets() }
            val cause =
                when {
                    compact ->
                        "this is a compact session placed to protect your running or recovery"
                    settings.minutes() <= 20 ->
                        "20-minute sessions keep two sets per exercise so the main movements all fit"
                    sets >= ProgrammeTime.maxSessionSets(settings.experience(), runningFirst) &&
                        runningFirst ->
                        "running-first programmes keep strength volume to $sets working sets"
                    sets >= ProgrammeTime.maxSessionSets(settings.experience(), runningFirst) ->
                        "$sets working sets is the session limit for your experience level"
                    exercises.size >= candidates ->
                        "only ${exercises.size} suitable ${if (exercises.size == 1) "exercise fits" else "exercises fit"} your equipment, focus and experience, and each already has its full number of sets"
                    else -> "the remaining exercises would run past the requested time"
                }
            return "Estimated about $estimate of ${settings.minutes()} minutes: $cause. It is not padded with repeated movements."
        }

        private fun prescription(
            settings: GymProgramme.Settings,
            id: String,
            sets: Int,
            favourites: Set<String>,
        ): GymProgramme.Prescription {
            val goal = settings.goal()
            val accessory = ProgrammeTime.accessory(id)
            val power = ProgrammeTime.power(id)
            val heavyGoal = goal == GymProgramme.Goal.STRENGTH || goal == GymProgramme.Goal.POWER
            val minimum =
                when {
                    power -> 3
                    accessory -> if (goal == GymProgramme.Goal.MUSCLE) 10 else 8
                    goal == GymProgramme.Goal.STRENGTH -> 4
                    goal == GymProgramme.Goal.POWER -> 3
                    goal == GymProgramme.Goal.MUSCLE -> 8
                    else -> 6
                }
            val maximum =
                when {
                    power -> 5
                    accessory -> if (goal == GymProgramme.Goal.MUSCLE) 15 else 12
                    goal == GymProgramme.Goal.STRENGTH -> 6
                    goal == GymProgramme.Goal.POWER -> 5
                    goal == GymProgramme.Goal.MUSCLE -> 12
                    else -> 10
                }
            val minRpe = if (settings.experience() == GymProgramme.Experience.BEGINNER) 5 else 6
            val maxRpe = if (settings.priority() == GymProgramme.Priority.RUNNING_FIRST) 7 else 8
            val rest =
                when {
                    power -> 120
                    accessory -> if (heavyGoal) 90 else 60
                    heavyGoal -> 150
                    else -> 90
                }
            val profile = ExerciseCatalog.definition(id)!!.exercise().measurement()
            val intent =
                if (goal == GymProgramme.Goal.POWER) {
                    if (settings.experience() == GymProgramme.Experience.BEGINNER)
                        "Develop controlled fundamentals before adding power work. No maximal testing."
                    else
                        "Use a manageable moderate load, controlled lowering and an intentionally fast upward phase. Stop before speed or control deteriorates."
                } else
                    "Choose a manageable load or variation within the effort range; progression is optional." +
                        if (id in favourites) " This suitable exercise is one of your favourites."
                        else ""
            return GymProgramme.Prescription(
                id,
                sets,
                if (profile.usesReps()) minimum else 0,
                if (profile.usesReps()) maximum else 0,
                if (profile.usesDuration()) 30 else null,
                if (profile.usesDistance()) 30.0 else null,
                minRpe,
                maxRpe,
                rest,
                intent,
            )
        }

        private fun roleWords(id: String): String =
            when (val role = ExerciseMetadataCatalog.require(id).primaryRole()) {
                ExerciseMetadata.Role.CORE -> "trunk"
                ExerciseMetadata.Role.CALF -> "calf"
                ExerciseMetadata.Role.VERTICAL_PUSH -> "overhead push"
                ExerciseMetadata.Role.HORIZONTAL_PULL,
                ExerciseMetadata.Role.VERTICAL_PULL -> "upper-body pull"
                else -> role.label().lowercase()
            }

        private fun explanation(
            settings: GymProgramme.Settings,
            exercises: List<GymProgramme.Prescription>,
        ): String {
            val movements = linkedSetOf<String>()
            for (prescription in exercises) {
                val guide = TechniqueGuide.forExercise(prescription.exerciseId()) ?: continue
                val pattern = guide.pattern() ?: throw NullPointerException()
                movements.add(
                    when (pattern) {
                        "split" -> "unilateral"
                        "bridge" -> "hip extension"
                        "press" -> "horizontal push"
                        "overhead" -> "overhead push"
                        "row",
                        "pull" -> "upper-body pull"
                        "core",
                        "plank" -> "trunk"
                        "squat",
                        "hinge",
                        "calf" -> pattern
                        // Newer guides describe their pattern in a full phrase, which reads badly
                        // here and can name work the session does not include.
                        else -> roleWords(prescription.exerciseId())
                    }
                )
            }
            return "Stable six-week block. This session includes " +
                movements.joinToString(", ") +
                " work. " +
                (if (settings.goal() == GymProgramme.Goal.SUPPORT_RUNNING)
                    "Selected work supports your running plan."
                else "Exercise and rep ranges reflect your selected strength goal.") +
                " Scheduling uses your available days and " +
                settings.priority().name.lowercase().replace('_', ' ') +
                " priority."
        }
    }
}

internal expect fun formatGymProgrammeDate(day: LocalDate): String
