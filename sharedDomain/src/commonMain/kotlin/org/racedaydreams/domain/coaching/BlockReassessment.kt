package org.racedaydreams.domain.coaching

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.time.*

/**
 * Adaptive block reassessment (training Piece 5A), run as part of the weekly review.
 *
 * It compares the last four weeks of actual recorded running with what the plan asked for and with
 * the next two planned weeks, and may offer one runner-approved change:
 * - **rebuild**: recent running is well below the coming weeks, so the next four weeks build
 *   gradually from what the runner is actually doing, then hold that workload pending fresh
 *   evidence;
 * - **progress**: every planned run was completed and the runner consistently ran more than
 *   planned, so the next two weeks' easy and long runs may grow by at most 10% (quality sessions
 *   and intensity are never increased).
 *
 * Only recorded runs before the review week ends count; planned future workouts are never treated
 * as evidence. Weeks with no recorded run are treated as unknown (possibly missing data), not as
 * rest, so they never justify progression and are left out of the rebuild average. Nothing changes
 * until the runner accepts a choice, and holding, reducing and the return bridge (existing
 * weekly-review choices) take priority over both changes.
 */
internal object BlockReassessment {
    class Result(
        val observations: List<String>,
        val recommendation: String?,
        val choice: WeeklyCoaching.Choice?,
    )

    /** Recent four-week evidence; kilometres are per recorded week. */
    class Evidence(
        val weeklyKm: List<Double>,
        val recordedWeeks: Int,
        val planned: Int,
        val completed: Int,
        val plannedKm: Double,
        val longestKm: Double,
        /** Part 3: the longest recorded run in the last two weeks, in minutes (0 if none). */
        val recentLongestMinutes: Long = 0,
        /** Part 3: runs recorded in each of the four weeks. */
        val weeklyRuns: List<Int> = List(4) { 0 },
        /** Part 3: planned distance in each of the four weeks (0 before the plan started). */
        val plannedWeeklyKm: List<Double> = List(4) { 0.0 },
    ) {
        /**
         * Part 3: weeks that represent training: a known distance from at least two runs. A week
         * holding only one run (for example one short comeback run) is observed, not
         * representative, and is left out of averages like a week without records.
         */
        private fun representative(i: Int) = weeklyKm[i] > 0 && (weeklyRuns.getOrNull(i) ?: 2) >= 2

        /** Representative weeks with recorded distance; others are unknown, not zero. */
        fun distanceWeeks(): Int = weeklyKm.indices.count(::representative)

        /** Average over representative weeks only. */
        fun recordedAverage(): Double =
            if (distanceWeeks() == 0) 0.0
            else weeklyKm.indices.filter(::representative).sumOf { weeklyKm[it] } / distanceWeeks()

        /** The highest representative week, or 0. */
        fun toleratedWeek(): Double =
            weeklyKm.indices.filter(::representative).maxOfOrNull { weeklyKm[it] } ?: 0.0
    }

    fun evidence(
        reviewed: List<PlannedWorkout>,
        actual: Map<String, ActivityRecord>,
        counted: List<ActivityRecord>,
        end: LocalDate,
    ): Evidence {
        val window = end.minusDays(28)
        val weeklyKm = MutableList(4) { 0.0 }
        val weeklyRuns = MutableList(4) { 0 }
        var longest = 0.0
        var recentMinutes = 0L
        // Part 1C: a week holding an incomplete recording has unknown distance, not less.
        val incomplete = BooleanArray(4)
        for (run in counted) {
            val date = coachingDate(run)
            if (coachingBefore(date, window) || !coachingBefore(date, end)) continue
            val week = ((date.toEpochDay() - window.toEpochDay()) / 7).toInt()
            weeklyRuns[week]++
            if (org.racedaydreams.domain.activity.RecordingEvidence.limited(run))
                incomplete[week] = true
            val km = (run.distanceMetres() ?: 0.0) / 1000
            weeklyKm[week] += km
            longest = max(longest, km)
            if (!coachingBefore(date, end.minusDays(14)))
                recentMinutes =
                    max(
                        recentMinutes,
                        (run.end().getEpochSecond() - run.start().getEpochSecond()) / 60,
                    )
        }
        for (week in 0 until 4) if (incomplete[week]) weeklyKm[week] = 0.0
        var planned = 0
        var completed = 0
        var plannedKm = 0.0
        val plannedWeekly = MutableList(4) { 0.0 }
        for (w in reviewed) {
            if (w.category() == WorkoutCategory.RACE) continue
            if (coachingBefore(w.date(), window) || !coachingBefore(w.date(), end)) continue
            planned++
            plannedKm += w.distanceKm() ?: 0.0
            plannedWeekly[((w.date().toEpochDay() - window.toEpochDay()) / 7).toInt()] +=
                w.distanceKm() ?: 0.0
            val a = actual[w.id()]
            if (a != null && coachingBefore(coachingDate(a), end)) completed++
        }
        return Evidence(
            weeklyKm,
            weeklyRuns.count { it > 0 },
            planned,
            completed,
            plannedKm,
            longest,
            recentMinutes,
            weeklyRuns,
            plannedWeekly,
        )
    }

    fun assess(
        version: PlanVersion,
        evidence: Evidence,
        end: LocalDate,
        concerns: Boolean,
        recurringMisses: Boolean,
        /** Part 3: each workout's first prescription, to resume towards after a hold or rebuild. */
        original: Map<String, PlannedWorkout> = emptyMap(),
    ): Result {
        val observations = mutableListOf<String>()
        val goal = version.goalAt(end)
        val prefs = version.goalSnapshot().preferences()
        val race = goal.raceDate()
        val daysToRace = race?.let { it.toEpochDay() - end.toEpochDay() }
        val upcoming = week(version, end) + week(version, end.plusWeeks(1))
        val nextAverage = upcoming.sumOf { it.distanceKm() ?: 0.0 } / 2
        val recorded = evidence.recordedAverage()
        // 0.42: one run missed now and then says nothing about the length of the others, so the
        // coming weeks are compared with a full week of the runs that were done.
        val full =
            if (
                evidence.completed in 1 until evidence.planned &&
                    evidence.recordedWeeks == 4 &&
                    RunFollowThrough.occasional(evidence.planned, evidence.completed)
            )
                evidence.planned.toDouble() / evidence.completed
            else 1.0

        if (evidence.recordedWeeks == 0) {
            if (evidence.planned >= 2)
                observations +=
                    "No runs were recorded in the last four weeks. If you have been running, check that your watch or health app is syncing; if you have not, record a break so your plan can offer a return bridge. Your plan is not changed on missing data."
            return Result(observations, null, null)
        }
        // Part 3: weeks before the plan started are not counted as missing.
        val planWeeks =
            (0 until 4).count {
                end.minusDays(28L - 7 * it).plusDays(6).toEpochDay() >=
                    version.plan().startDate().toEpochDay()
            }
        val missingWeeks =
            (0 until 4).count {
                evidence.weeklyRuns.getOrNull(it) == 0 &&
                    end.minusDays(28L - 7 * it).plusDays(6).toEpochDay() >=
                        version.plan().startDate().toEpochDay()
            }
        if (planWeeks > 0 && missingWeeks > 0)
            observations +=
                (if (planWeeks == 1) "Last week has no recorded runs. It is"
                else
                    "$missingWeeks of the last $planWeeks weeks ${if (missingWeeks == 1) "has" else "have"} no recorded runs. ${if (missingWeeks == 1) "It is" else "They are"}") +
                    " treated as unknown, not as rest, so no increase is suggested from ${if (missingWeeks == 1) "it" else "them"}."
        // Realism: much of the planned training was missed close to the race.
        if (
            daysToRace != null &&
                daysToRace in 0..56 &&
                evidence.planned >= 4 &&
                evidence.completed * 2 < evidence.planned
        )
            observations +=
                "Only ${evidence.completed} of ${evidence.planned} planned runs were recorded in the last four weeks, with ${daysToRace / 7} weeks to race day. Your current training may no longer fully support this race${if (goal.mode() == GoalMode.TARGET_TIME) " or your target time" else ""}. You could keep it as a completion or run/walk goal, or choose a later race. Missed runs are not made up."
        if (concerns) return Result(observations, null, null)
        // Part 3: time-based (run/walk) plans progress by the calendar, so check the coming
        // sessions against what the runner has actually completed recently.
        repeatLevel(version, evidence, end, upcoming, daysToRace)?.let {
            return Result(observations + it.first, it.second, it.third)
        }
        if (nextAverage <= 0) return Result(observations, null, null)

        // Rebuild: recent running is well below the coming weeks.
        if (
            evidence.distanceWeeks() >= 2 &&
                recorded * full < nextAverage * .75 &&
                (daysToRace == null || daysToRace >= 14)
        ) {
            // Misses on a recurring day mean reduced availability, not lower fitness: the fix is
            // the runner's days, which regenerates the plan around the days they actually run.
            if (recurringMisses) {
                observations +=
                    "Your recent running (about ${rounded(recorded)} km a week) is below the coming weeks because the same day keeps being missed. Editing your regular days rebuilds the plan around the days you actually run; no catch-up mileage is added."
                return Result(observations, null, null)
            }
            val replacements = mutableListOf<PlannedWorkout>()
            var heldWeeklyKm = recorded
            var heldRunKm = 0.0
            val upcomingWeeks =
                version
                    .plan()
                    .workouts()
                    .filter {
                        !coachingBefore(it.date(), end) && it.category() != WorkoutCategory.RACE
                    }
                    .groupBy { coachingMonday(it.date()) }
            for ((from, workouts) in upcomingWeeks.entries.sortedBy { it.key.toEpochDay() }) {
                val index = ((from.toEpochDay() - end.toEpochDay()) / 7).toInt()
                val total = workouts.sumOf { it.distanceKm() ?: 0.0 }
                if (total > 0) {
                    val rebuilding = index < 4
                    val ceiling = if (rebuilding) recorded * (1 + .05 * index) else heldWeeklyKm
                    val factor = min(1.0, ceiling / total)
                    val note =
                        if (rebuilding)
                            "Rebuilt from your recent running (about ${rounded(recorded)} km a week); missed sessions are not made up."
                        else
                            "Held at your rebuilt workload until recent runs support a change; missed sessions are not made up."
                    val adjusted =
                        workouts.map { workout ->
                            val km = workout.distanceKm()
                            val safeFactor =
                                if (!rebuilding && km != null && km > 0 && heldRunKm > 0)
                                    min(factor, heldRunKm / km)
                                else factor
                            if (km != null && safeFactor < 1.0) {
                                scale(workout, safeFactor, note, roundDistanceDown = true).also {
                                    if (it.distanceKm() != km) replacements += it
                                }
                            } else workout
                        }
                    if (rebuilding) {
                        heldWeeklyKm = adjusted.sumOf { it.distanceKm() ?: 0.0 }
                        heldRunKm = adjusted.maxOf { it.distanceKm() ?: 0.0 }
                    }
                }
            }
            if (replacements.isNotEmpty()) {
                val recommendation =
                    "Your recorded running over the last four weeks (about ${rounded(recorded)} km a week) is well below the next two planned weeks (about ${rounded(nextAverage)} km). Consider rebuilding gradually from what you are running now, building in small steps for four weeks. Later workouts stay at or below that workload until a review supports another change."
                realism(version, replacements)?.let { observations += it }
                return Result(
                    observations,
                    recommendation,
                    WeeklyCoaching.Choice("rebuild", "Rebuild from my recent running", replacements),
                )
            }
        }

        // Part 3, hold: the coming weeks rise above anything recently recorded while planned runs
        // were being missed. Calendar weeks passing are not evidence that the progression was
        // tolerated, so the runner may hold near their recent level for two weeks instead.
        val tolerated = evidence.toleratedWeek() * full
        if (
            evidence.distanceWeeks() >= 2 &&
                tolerated > 0 &&
                nextAverage > tolerated * 1.10 &&
                evidence.planned >= 4 &&
                evidence.completed < evidence.planned * .8 &&
                (daysToRace == null || daysToRace >= 14)
        ) {
            if (recurringMisses) {
                observations +=
                    "The coming weeks rise above your recent running (up to about ${rounded(tolerated)} km a week) while the same day keeps being missed. Editing your regular days rebuilds the plan around the days you actually run; no catch-up mileage is added."
                return Result(observations, null, null)
            }
            val ceiling = tolerated * 1.05
            val replacements = mutableListOf<PlannedWorkout>()
            for (i in 0 until 2) {
                val workouts = week(version, end.plusWeeks(i.toLong()))
                val total = workouts.sumOf { it.distanceKm() ?: 0.0 }
                if (total <= ceiling) continue
                for (w in workouts) {
                    val km = w.distanceKm() ?: continue
                    val held =
                        scale(
                            w,
                            ceiling / total,
                            "Held near your recent running while planned runs were being missed; missed sessions are not made up.",
                            roundDistanceDown = true,
                        )
                    if (held.distanceKm() != km) replacements += held
                }
            }
            if (replacements.isNotEmpty())
                return Result(
                    observations,
                    "The next two weeks rise to about ${rounded(nextAverage)} km, but your recorded weeks reached about ${rounded(tolerated)} km and ${evidence.planned - evidence.completed} of ${evidence.planned} planned runs were not recorded. Consider holding near your recent level for two weeks before building again. Missed sessions are not made up, and keeping the plan is also fine.",
                    WeeklyCoaching.Choice(
                        "hold-progression",
                        "Hold near my recent running for two weeks",
                        replacements,
                    ),
                )
        }

        // Part 3, resume: the coming weeks are held below their original prescription (after a
        // rebuild, hold or reduction) and the runner has completed what was planned recently. The
        // next two weeks may grow by up to about 10% a week from the recent level, never beyond
        // the original prescription, so a held plan does not stay held for the rest of the build.
        resume(version, evidence, end, original, daysToRace)?.let {
            return Result(observations, it.first, it.second)
        }

        // Progress: everything planned was done and the runner consistently ran more.
        val maintains =
            goal.distance() == RaceDistance.GENERAL_FITNESS &&
                prefs.strategy() != TrainingStrategy.DISTANCE_FIRST
        if (
            !maintains &&
                evidence.recordedWeeks == 4 &&
                evidence.planned >= 4 &&
                evidence.completed == evidence.planned &&
                evidence.plannedKm > 0 &&
                // Part 3: every one of the four weeks was planned and exceeded (pre-plan weeks
                // no longer dilute the planned average).
                evidence.plannedWeeklyKm.all { it > 0 } &&
                evidence.weeklyKm.indices.all {
                    evidence.weeklyKm[it] >= evidence.plannedWeeklyKm[it] * 1.15
                } &&
                (daysToRace == null || daysToRace >= 35)
        ) {
            val replacements = mutableListOf<PlannedWorkout>()
            for (i in 0 until 2) {
                val workouts = week(version, end.plusWeeks(i.toLong()))
                val total = workouts.sumOf { it.distanceKm() ?: 0.0 }
                if (total <= 0 || total >= recorded) continue
                val growable =
                    workouts.filter {
                        it.category() == WorkoutCategory.EASY_RUN ||
                            it.category() == WorkoutCategory.LONG_RUN
                    }
                val growableKm = growable.sumOf { it.distanceKm() ?: 0.0 }
                if (growableKm <= 0) continue
                val target = min(recorded, total * 1.10)
                val factor = min(1.10, 1 + (target - total) / growableKm)
                for (w in growable) {
                    var f = factor
                    val km = w.distanceKm() ?: continue
                    // A long run grows at most 10% beyond the longest recent recorded run.
                    if (w.category() == WorkoutCategory.LONG_RUN)
                        f = min(f, max(1.0, evidence.longestKm * 1.10 / km))
                    if (f > 1.02) {
                        val proposed =
                            scale(
                                w,
                                f,
                                "Cautious progression after four weeks of completing every planned run and running more than planned; intensity is unchanged.",
                                roundDistanceDown = true,
                            )
                        if (proposed.distanceKm()!! > km) replacements += proposed
                    }
                }
            }
            if (replacements.isNotEmpty())
                return Result(
                    observations,
                    "You completed every planned run and consistently ran more than planned for four weeks (about ${rounded(recorded)} km a week). If that feels comfortable, you could let the next two weeks' easy and long runs grow by up to 10%. Quality sessions are unchanged, and keeping the plan is equally fine.",
                    WeeklyCoaching.Choice(
                        "progress",
                        "Progress cautiously for two weeks",
                        replacements,
                    ),
                )
        }
        return Result(observations, null, null)
    }

    private fun resume(
        version: PlanVersion,
        evidence: Evidence,
        end: LocalDate,
        original: Map<String, PlannedWorkout>,
        daysToRace: Long?,
    ): Pair<String, WeeklyCoaching.Choice>? {
        if (original.isEmpty() || daysToRace != null && daysToRace < 21) return null
        // Recent tolerance: the last two weeks were planned, representative and completed.
        val recentPlanned = evidence.plannedWeeklyKm.takeLast(2)
        val recentDone = evidence.weeklyKm.takeLast(2)
        if (recentPlanned.any { it <= 0 } || recentDone.any { it <= 0 }) return null
        if (recentDone.indices.any { recentDone[it] < recentPlanned[it] * .9 }) return null
        if (evidence.planned < 4 || evidence.completed < evidence.planned * .9) return null
        // The level resumed from: the recent planned level, or the recent average actually run if
        // lower, so one unusually large week (a race, say) cannot restore the plan by itself.
        val level = min(recentPlanned.maxOrNull()!!, recentDone.average())
        val replacements = mutableListOf<PlannedWorkout>()
        var below = false
        for (i in 0 until 2) {
            val monday = end.plusWeeks(i.toLong())
            // Never lift a taper week: the taper starts from what the runner is doing now.
            if (
                OriginalTrainingPlanGenerator.phaseAt(version.plan().phases(), monday) ==
                    TrainingPhase.Kind.TAPER
            )
                continue
            val workouts = week(version, monday)
            val total = workouts.sumOf { it.distanceKm() ?: 0.0 }
            val originalTotal = workouts.sumOf { (original[it.id()] ?: it).distanceKm() ?: 0.0 }
            if (total <= 0 || originalTotal <= total * 1.1) continue
            below = true
            val target = minOf(originalTotal, level * (if (i == 0) 1.1 else 1.2))
            if (target <= total + .1) continue
            val factor = target / total
            for (w in workouts) {
                val km = w.distanceKm() ?: continue
                val first = original[w.id()] ?: continue
                val firstKm = first.distanceKm() ?: continue
                if (firstKm <= km + .05) continue
                replacements +=
                    if (km * factor >= firstKm - .05) first
                    else
                        scale(
                            w,
                            km * factor / km,
                            "Resuming gradually towards your original plan after completing your recent weeks; missed sessions are not made up.",
                            roundDistanceDown = true,
                        )
            }
        }
        if (!below || replacements.isEmpty()) return null
        return "You completed your planned running for the last two weeks (about ${rounded(level)} km a week), while the coming weeks are held below your original plan. If that felt manageable, you could resume building gradually: the next two weeks grow by up to about 10% a week towards your original plan. Missed sessions are not made up, and keeping the current plan is also fine." to
            WeeklyCoaching.Choice("resume", "Resume building towards my plan", replacements)
    }

    /**
     * Part 3: for a time-based (run/walk) plan, when the coming sessions are much longer than any
     * run recorded in the last two weeks and planned sessions were missed, offer to repeat a level
     * the runner has completed for two weeks. Durations are capped at about 10% beyond the longest
     * recent run (at least 15 minutes); nothing is added to make up missed sessions.
     */
    private fun repeatLevel(
        version: PlanVersion,
        evidence: Evidence,
        end: LocalDate,
        upcoming: List<PlannedWorkout>,
        daysToRace: Long?,
    ): Triple<List<String>, String, WeeklyCoaching.Choice>? {
        if (upcoming.isEmpty() || upcoming.any { it.distanceKm() != null || it.duration() == null })
            return null
        if (daysToRace != null && daysToRace < 14) return null
        val nextLongest = upcoming.maxOf { it.duration()!!.getSeconds() / 60 }
        val recent = evidence.recentLongestMinutes
        if (recent <= 0 || recent >= nextLongest * .7 || evidence.completed >= evidence.planned)
            return null
        val ceiling = max(15L, (recent * 1.1).toLong())
        val replacements =
            upcoming.mapNotNull { w ->
                val minutes = w.duration()!!.getSeconds() / 60
                if (minutes <= ceiling) null
                else
                    scale(
                        w,
                        ceiling.toDouble() / minutes,
                        "Repeating a level you have completed; missed sessions are not made up.",
                    )
            }
        if (replacements.isEmpty()) return null
        return Triple(
            emptyList(),
            "Your recent runs lasted up to about $recent minutes, while the coming sessions go up to $nextLongest minutes and some planned sessions were missed. Consider repeating a shorter level for two weeks (up to about $ceiling minutes) before moving on. Missed sessions are not made up, and keeping the plan is also fine.",
            WeeklyCoaching.Choice(
                "repeat-level",
                "Repeat a shorter level for two weeks",
                replacements,
            ),
        )
    }

    /** Planned training (not the race) in the week starting [from]. */
    private fun week(version: PlanVersion, from: LocalDate): List<PlannedWorkout> =
        version.plan().workouts().filter {
            !coachingBefore(it.date(), from) &&
                coachingBefore(it.date(), from.plusWeeks(1)) &&
                it.category() != WorkoutCategory.RACE
        }

    /** Whether the rebuilt plan lowers the race-readiness rating; judged as a finish goal. */
    internal fun realism(version: PlanVersion, replacements: List<PlannedWorkout>): String? {
        val from = replacements.minOfOrNull { it.date().toEpochDay() } ?: return null
        val goal = version.goalAt(org.racedaydreams.domain.time.CalendarDates.ofEpochDay(from))
        if (goal.raceDate() == null) return null
        val finish =
            RaceGoal(goal.distance(), goal.raceName(), goal.raceDate(), GoalMode.FINISH, null)
        val prefs = version.goalSnapshot().preferences()
        val changes = replacements.associateBy { it.id() }
        val plan = version.plan()
        val rebuilt =
            TrainingPlan(
                plan.id(),
                plan.startDate(),
                plan.endDate(),
                plan.phases(),
                plan.workouts().map { changes[it.id()] ?: it },
            )
        val before = PlanFeasibility.assess(plan, finish, prefs) ?: return null
        val after = PlanFeasibility.assess(rebuilt, finish, prefs) ?: return null
        val target =
            if (goal.mode() == GoalMode.TARGET_TIME)
                " Your target time was set for the original build-up and may no longer be realistic."
            else ""
        return if (after.level().ordinal > before.level().ordinal)
            "With the rebuilt weeks: ${after.headline()} ${after.reasons().firstOrNull() ?: ""}$target"
                .trim()
        else if (target.isNotEmpty()) target.trim() else null
    }

    /**
     * Resizes [w] by [factor] while keeping a structured session's repetitions and recoveries: only
     * the easy parts (warm-up, cool-down, easy running) change. A session that would no longer fit
     * becomes an easy run.
     */
    fun scale(
        w: PlannedWorkout,
        factor: Double,
        note: String,
        roundDistanceDown: Boolean = false,
    ): PlannedWorkout {
        val km = w.distanceKm()
        val duration =
            w.duration()?.let { Durations.ofSeconds(max(60L, (it.getSeconds() * factor).toLong())) }
        val newKm =
            km?.let {
                val tenths = it * factor * 10
                max(.1, (if (roundDistanceDown) floor(tenths + 1e-9) else round(tenths)) / 10.0)
            }
        fun fixed(s: WorkoutSegment) =
            s.kind() == WorkoutSegment.Kind.RECOVERY ||
                s.kind() == WorkoutSegment.Kind.RUN && (s.rpe() ?: 0.0) > 3.0
        val fixedKm = w.segments().filter(::fixed).sumOf { it.distanceKm() ?: 0.0 }
        val flexible = w.segments().filter { !fixed(it) && it.distanceKm() != null }
        val flexibleKm = flexible.sumOf { it.distanceKm()!! }
        val structured = w.segments().any(::fixed)
        val untimed = km != null && newKm != null
        val recoveryKm = QualityWorkouts.estimatedRecoveryKm(w.segments())
        val remaining = if (untimed) newKm!! - fixedKm - recoveryKm else 0.0
        val minimum = if (AdaptiveCoaching.isQuality(w.category())) 2.0 else 1.0
        if (structured && untimed && (flexibleKm <= 0 || remaining < minimum))
            return PlannedWorkout(
                w.id(),
                w.date(),
                WorkoutCategory.EASY_RUN,
                newKm,
                null,
                listOf(
                    WorkoutSegment(
                        WorkoutSegment.Kind.RUN,
                        newKm,
                        null,
                        null,
                        null,
                        null,
                        3.0,
                        "Easy conversational running.",
                    )
                ),
                "$note This day is now an easy run. Original prescription is retained in plan history.",
            )
        // Allocate tenths cumulatively so the independently displayed steps reconcile with
        // the workout total, counting timed recovery only as an estimate, never a distance target.
        var remainingTenths = if (untimed) round(remaining * 10).toInt() else 0
        var remainingOriginalKm = flexibleKm
        val segments =
            w.segments().map { s ->
                if (structured && fixed(s)) s
                else
                    WorkoutSegment(
                        s.kind(),
                        s.distanceKm()?.let { original ->
                            if (!untimed || remainingOriginalKm <= 0) {
                                max(.1, round(original * factor * 10) / 10.0)
                            } else {
                                val tenths =
                                    round(remainingTenths * original / remainingOriginalKm)
                                        .toInt()
                                        .coerceAtLeast(1)
                                remainingTenths -= tenths
                                remainingOriginalKm -= original
                                tenths / 10.0
                            }
                        },
                        s.duration()?.let {
                            Durations.ofSeconds(max(1L, (it.getSeconds() * factor).toLong()))
                        },
                        s.minimumSecondsPerKm(),
                        s.maximumSecondsPerKm(),
                        s.heartRateZone(),
                        s.rpe(),
                        s.guidance(),
                    )
            }
        return PlannedWorkout(
            w.id(),
            w.date(),
            w.category(),
            newKm,
            duration,
            segments,
            "$note Original prescription is retained in plan history.",
        )
    }

    private fun rounded(value: Double): String {
        val tenths = round(value * 10).toLong()
        return "${tenths / 10}.${tenths % 10}"
    }
}
