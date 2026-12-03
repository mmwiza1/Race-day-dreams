package org.racedaydreams.domain.coaching

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * Part 3: a reproducible six-month adaptive athlete simulation over the production coaching code.
 *
 * Each simulated day records the athlete's actual runs (and gym sessions) against the current plan
 * version; each Monday the real weekly review runs ([WeeklyCoaching.review], including block
 * reassessment, return bridges and pace review), the athlete makes a scripted decision, and the
 * chosen option is applied with [WeeklyCoaching.apply]. Session-level proposals come from
 * [AdaptiveCoaching.review] and are applied with [AdaptiveCoaching.apply]. Plans are generated and
 * rebuilt exactly as `RunningPlanCoordinator.generatePlan` does: the baseline is derived from the
 * recorded runs ([BaselineEngine]), with any manual details overlaid, completed prescriptions are
 * retained ([PlanPreservation]), and a new [PlanVersion] is stored.
 *
 * These are software simulations of plan behaviour. They are not predictions of physiological
 * adaptation, performance or injury risk.
 */
internal class AdaptiveSimulation(
    val name: String,
    var profile: UserProfile,
    val start: LocalDate,
    private val paceSecondsPerKm: Double,
    history: List<ActivityRecord> = emptyList(),
    private val manual: ManualBaselineInput? = null,
) {
    /** What the athlete does with one planned workout. */
    sealed class Outcome {
        object Skip : Outcome()

        data class Done(
            /** Share of the planned distance (or time) actually run. */
            val share: Double = 1.0,
            val rpe: Double? = null,
            /** A native recording whose GPS stopped part-way (0.19 Partial): time, no distance. */
            val partialGps: Boolean = false,
            /** A watch import of the same run, reconciled as one physical run. */
            val duplicateImport: Boolean = false,
        ) : Outcome()
    }

    class Week(
        val index: Int,
        val monday: LocalDate,
        val phase: TrainingPhase.Kind?,
        val plannedKm: Double,
        val plannedMinutes: Long,
        val plannedLong: Double?,
        val plannedLongMinutes: Long?,
        val plannedSessions: List<WorkoutCategory>,
        val plannedRuns: Int,
        var doneKm: Double = 0.0,
        var doneMinutes: Long = 0,
        var doneRuns: Int = 0,
        var doneLong: Double = 0.0,
        var doneSessions: Int = 0,
        var unknownDistanceRuns: Int = 0,
        val events: MutableList<String> = mutableListOf(),
    )

    val activities = history.toMutableList()
    val results = mutableListOf<RecordedResult>()
    val strength = mutableListOf<StrengthSession>()
    val links = mutableListOf<RunExecution>()
    val versions = mutableListOf<PlanVersion>()
    val weeks = mutableListOf<Week>()
    val findings = mutableListOf<String>()
    var interruption: WeeklyCoaching.Interruption? = null
    var unavailable: Set<LocalDate> = emptySet()
    private var serial = 0

    fun current(): PlanVersion = versions.last()

    private fun at(day: LocalDate, hour: Int) =
        Instants.ofEpochSecond(day.toEpochDay() * 86400 + hour * 3600L)

    fun baseline(today: LocalDate): RunnerBaseline {
        val to = at(today, 0)
        val derived =
            BaselineEngine.derive(
                activities,
                results,
                Instants.ofEpochSecond(to.getEpochSecond() - 84 * 86400L),
                to,
            )
        return if (manual == null) derived
        else BaselineEngine.applyManualOverlay(derived, manual, at(start, 0))
    }

    /** As `RunningPlanCoordinator.generatePlan`: a new version from current evidence. */
    fun generate(today: LocalDate, reason: String) {
        val candidate =
            OriginalTrainingPlanGenerator()
                .generate(
                    PlanRequest(
                        profile,
                        baseline(today),
                        today,
                        unavailable,
                        strength,
                        null,
                        "BALANCED",
                        PlanRequest.recentLongestKm(activities, today),
                    )
                )
        val completedIds = links.mapNotNull { it.plannedWorkoutId() }.toSet()
        val completed =
            versions
                .flatMap { it.plan().workouts() }
                .filter { it.id() in completedIds }
                .associateBy { it.id() }
        store(PlanPreservation.retainCompleted(candidate, completed), reason, today)
    }

    private fun store(plan: TrainingPlan, reason: String, today: LocalDate) {
        val number =
            (versions.filter { it.planId() == plan.id() }.maxOfOrNull { it.version() } ?: 0) + 1
        versions +=
            PlanVersion(
                "$name-v${versions.size + 1}",
                plan.id(),
                number,
                at(today, 6),
                reason,
                profile,
                "simulated evidence",
                plan,
            )
    }

    private fun km(w: PlannedWorkout) = w.distanceKm() ?: 0.0

    private fun minutes(w: PlannedWorkout) = (w.duration()?.getSeconds() ?: 0) / 60

    fun gym(day: LocalDate, hardLegs: Boolean, upper: Boolean = !hardLegs) {
        val exercise =
            requireNotNull(ExerciseCatalog.definition(if (upper) "bench-press" else "back-squat"))
                .exercise()
        val sets =
            List(4) {
                StrengthSession.SetEntry(
                    "$name-g${serial}-$it",
                    6,
                    80.0,
                    if (hardLegs) 8.5 else 6.0,
                    false,
                )
            }
        serial++
        strength +=
            StrengthSession(
                "$name-gym-$day",
                at(day, 18),
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(60),
                if (hardLegs) 8.0 else 6.0,
                null,
                listOf(StrengthSession.ExerciseSets(exercise, sets)),
            )
    }

    /** An unplanned run (for example a parkrun, or running during a recorded break). */
    fun extraRun(day: LocalDate, km: Double, rpe: Double? = null): ActivityRecord {
        val seconds = (km * paceSecondsPerKm).toLong()
        val run =
            ActivityRecord(
                "rdd:$name-extra-$day",
                SourceIdentity("rdd", "$name-extra-$day", null),
                at(day, 9),
                Instants.ofEpochSecond(at(day, 9).getEpochSecond() + seconds),
                Offsets.ofTotalSeconds(0),
                Offsets.ofTotalSeconds(0),
                km * 1000,
                Durations.ofSeconds(seconds),
                null,
                null,
                null,
                null,
                rpe,
                null,
                emptyList(),
                emptyList(),
                null,
                null,
            )
        activities += run
        return run
    }

    private fun record(w: PlannedWorkout, o: Outcome.Done): ActivityRecord {
        val day = w.date()
        val plannedKm = w.distanceKm()
        val seconds =
            if (plannedKm != null) (plannedKm * o.share * paceSecondsPerKm).toLong()
            else (minutes(w) * 60 * o.share).toLong()
        val km = if (plannedKm != null) plannedKm * o.share else seconds / paceSecondsPerKm
        val id = "rdd:$name-${w.id()}"
        val quality =
            if (o.partialGps)
                RecordingQuality(
                    RecordingQualityLevel.PARTIAL,
                    km * 400,
                    seconds * 1000,
                    10_000,
                    seconds * 400,
                    seconds * 600,
                    seconds * 500,
                    false,
                )
            else
                RecordingQuality(
                    RecordingQualityLevel.MEASURED,
                    km * 1000,
                    seconds * 1000,
                    10_000,
                    seconds * 1000,
                    0,
                    0,
                    false,
                )
        val run =
            ActivityRecord(
                id,
                SourceIdentity("rdd", id.removePrefix("rdd:"), null),
                at(day, 7),
                Instants.ofEpochSecond(at(day, 7).getEpochSecond() + seconds),
                Offsets.ofTotalSeconds(0),
                Offsets.ofTotalSeconds(0),
                if (o.partialGps) null else km * 1000,
                Durations.ofSeconds(seconds),
                null,
                null,
                null,
                null,
                o.rpe,
                null,
                emptyList(),
                emptyList(),
                w.id(),
                null,
                recordingQuality = quality,
            )
        activities += run
        links += RunExecution(id, w.id(), current().id(), null, null, "")
        if (o.duplicateImport)
            activities +=
                ActivityRecord(
                    "health-connect:$name-${w.id()}",
                    SourceIdentity("health-connect", "$name-${w.id()}", "watch"),
                    Instants.ofEpochSecond(at(day, 7).getEpochSecond() + 20),
                    Instants.ofEpochSecond(at(day, 7).getEpochSecond() + seconds + 10),
                    Offsets.ofTotalSeconds(0),
                    Offsets.ofTotalSeconds(0),
                    km * 1010,
                    Durations.ofSeconds(seconds - 10),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    emptyList(),
                    emptyList(),
                    null,
                    null,
                )
        return run
    }

    /**
     * Runs [weekCount] weeks. [behaviour] decides each planned workout; [weekStart] applies the
     * week's scripted events (gym sessions, schedule changes, extra runs); [weekly] chooses a
     * weekly-review option id (or null to keep the plan); [session] accepts a session proposal
     * option id (or null to keep).
     */
    fun run(
        weekCount: Int,
        behaviour: (week: Int, PlannedWorkout) -> Outcome,
        weekStart: (week: Int, monday: LocalDate) -> Unit = { _, _ -> },
        weekly: (week: Int, WeeklyCoaching.Review) -> String? = { _, r -> defaultChoice(r) },
        session: (week: Int, AdjustmentProposal) -> String? = { _, _ -> null },
    ) {
        val seenProposals = mutableSetOf<String>()
        for (index in 0 until weekCount) {
            val monday = start.plusWeeks(index.toLong())
            weekStart(index, monday)
            val plan = current().plan()
            val inWeek =
                plan.workouts().filter {
                    it.date().toEpochDay() in monday.toEpochDay()..monday.plusDays(6).toEpochDay()
                }
            val training = inWeek.filter { it.category() != WorkoutCategory.RACE }
            val week =
                Week(
                    index,
                    monday,
                    if (inWeek.isEmpty()) null
                    else
                        OriginalTrainingPlanGenerator.phaseAt(plan.phases(), inWeek.first().date()),
                    training.sumOf(::km),
                    training.sumOf(::minutes),
                    training
                        .filter { it.category() == WorkoutCategory.LONG_RUN }
                        .maxOfOrNull(::km)
                        ?.takeIf { it > 0 },
                    training
                        .filter { it.category() == WorkoutCategory.LONG_RUN }
                        .maxOfOrNull(::minutes)
                        ?.takeIf { it > 0 },
                    training
                        .filter { it.category() !in CoachingFixtures.easy }
                        .map { it.category() },
                    training.size,
                )
            if (inWeek.any { it.category() == WorkoutCategory.RACE }) week.events += "race"
            weeks += week
            for (offset in 0..6) {
                val day = monday.plusDays(offset.toLong())
                // Re-read the current version each day: a session proposal may have changed it.
                for (w in current().plan().workouts().filter { it.date() == day }) {
                    when (val o = behaviour(index, w)) {
                        is Outcome.Skip -> Unit
                        is Outcome.Done -> {
                            val run = record(w, o)
                            week.doneRuns++
                            week.doneMinutes +=
                                (run.end().getEpochSecond() - run.start().getEpochSecond()) / 60
                            val counted = run.distanceMetres()
                            if (counted == null) week.unknownDistanceRuns++
                            else week.doneKm += counted / 1000
                            if (w.category() == WorkoutCategory.LONG_RUN)
                                week.doneLong = max(week.doneLong, (counted ?: 0.0) / 1000)
                            if (w.category() !in CoachingFixtures.easy) week.doneSessions++
                        }
                    }
                }
                val proposal =
                    AdaptiveCoaching.review(
                        current(),
                        activities,
                        links,
                        strength,
                        day,
                        at(day, 21),
                    )
                if (proposal != null && seenProposals.add(proposal.id())) {
                    val choice = session(index, proposal)
                    val option = proposal.options().firstOrNull { it.id() == choice }
                    week.events +=
                        "session proposal for ${proposal.workoutId().substringAfterLast(':')}: ${option?.label() ?: "kept"}"
                    if (option != null && option.action() != AdjustmentProposal.Action.KEEP) {
                        val completedIds = links.mapNotNull { it.plannedWorkoutId() }.toSet()
                        if (proposal.workoutId() !in completedIds)
                            store(
                                AdaptiveCoaching.apply(
                                    current().plan(),
                                    proposal,
                                    option,
                                    completedIds,
                                ),
                                "Runner accepted a session adjustment",
                                day,
                            )
                    }
                }
            }
            // Monday review of the week just finished, as the app does on refresh.
            val today = monday.plusWeeks(1)
            val review =
                WeeklyCoaching.review(
                    current(),
                    versions,
                    activities,
                    links,
                    strength,
                    results,
                    today,
                    interruption,
                    emptyList(),
                    baseline(today).confidence(),
                    emptyList(),
                )
            val offered = review.choices().map { it.id()!! }.filter { it != "keep" }
            val choiceId = weekly(index, review)
            val choice = review.choices().firstOrNull { it.id() == choiceId }
            if (offered.isNotEmpty() || choice != null)
                week.events +=
                    "review offered ${offered.joinToString("/").ifEmpty { "keep" }}; chose ${choice?.id() ?: "keep"}"
            if (choice != null && choice.id() != "keep") {
                val completedIds = links.mapNotNull { it.plannedWorkoutId() }.toSet()
                store(
                    WeeklyCoaching.apply(current(), review, choice, completedIds),
                    "Weekly review: ${choice.label()}",
                    today,
                )
            }
            for (o in review.observations()) if (
                o.startsWith("Your race was") ||
                    o.contains("performance") ||
                    o.contains("pace guides") ||
                    o.contains("reduced more than once")
            )
                week.events +=
                    if (o.contains("pace guides") || o.contains("reduced more than once")) o
                    else o.substringBefore(". ") + "."
        }
        check()
    }

    /** Coaching invariants that must hold for every simulated week (software outcomes only). */
    private fun check() {
        // 1. Demanding prescriptions in every stored version stay two days apart.
        for (v in versions) {
            val demanding =
                v.plan()
                    .workouts()
                    .filter {
                        WorkoutCategories.isDemanding(it.category()) &&
                            it.category() != WorkoutCategory.RACE
                    }
                    .sortedBy { it.date().toEpochDay() }
            for (i in 1 until demanding.size) if (
                demanding[i].date().toEpochDay() - demanding[i - 1].date().toEpochDay() < 2
            )
                findings +=
                    "${v.id()}: demanding runs on ${demanding[i - 1].date()} and ${demanding[i].date()}"
            // 2. Explanations agree with the prescription.
            for (w in v.plan().workouts()) {
                val note = w.note() ?: ""
                if (
                    note.contains("supports one structured session") &&
                        w.category() in CoachingFixtures.easy
                )
                    findings += "${v.id()}: ${w.date()} easy run claims a structured session"
            }
            // 3. Readiness wording never claims a finish the rating does not support.
            val a =
                PlanFeasibility.assess(
                    v.plan(),
                    v.goalSnapshot().raceGoal(),
                    v.goalSnapshot().preferences(),
                )
            if (
                a != null &&
                    a.level() != PlanFeasibility.Level.SUPPORTED &&
                    (a.headline() + a.reasons()).contains("prepares you to finish") &&
                    a.level() == PlanFeasibility.Level.NOT_SUPPORTED
            )
                findings += "${v.id()}: Not supported but claims to prepare a finish"
        }
        // 4. No catch-up or escalation after a missed week: after a week with less than half the
        // planned running done, the next planned week stays within about 10% of the last week
        // actually run (the level last tolerated), not the missed plan or the calendar.
        for (i in 1 until weeks.size) {
            val prev = weeks[i - 1]
            val next = weeks[i]
            if (
                prev.plannedKm > 0 &&
                    prev.doneKm + 0.1 < prev.plannedKm * .5 &&
                    prev.unknownDistanceRuns == 0
            ) {
                val tolerated =
                    weeks.subList(0, i).lastOrNull { it.doneKm > it.plannedKm * .5 }?.doneKm ?: 0.0
                if (next.plannedKm > tolerated * 1.10 + 1)
                    findings +=
                        "week ${i + 1}: planned ${r1(next.plannedKm)} km after a missed week; last week run ${r1(tolerated)} km"
            }
        }
        // 5b. Time-based weeks never jump sharply either: within 20% (+5 minutes) of the larger of
        // the two previous planned weeks.
        for (i in 2 until weeks.size) {
            if (weeks[i].plannedKm > 0 || weeks[i - 1].plannedKm > 0) continue
            val ref = max(weeks[i - 1].plannedMinutes, weeks[i - 2].plannedMinutes)
            if (ref > 0 && weeks[i].plannedMinutes > ref * 1.2 + 5)
                findings += "week ${i + 1}: planned ${weeks[i].plannedMinutes} min after $ref min"
        }
        // 5. Planned weekly volume never jumps sharply: within 15% (+1 km) of the larger of the two
        // previous planned weeks.
        for (i in 2 until weeks.size) {
            val ref = max(weeks[i - 1].plannedKm, weeks[i - 2].plannedKm)
            if (ref > 0 && weeks[i].plannedKm > ref * 1.15 + 1)
                findings +=
                    "week ${i + 1}: planned ${r1(weeks[i].plannedKm)} km after ${r1(ref)} km"
        }
    }

    fun report(): String {
        val sb = StringBuilder()
        sb.append(
            "| Wk | Phase | Planned km (min) | Done km (min) | Long planned / done | Sessions planned / done | Notes |\n"
        )
        sb.append("|---:|---|---:|---:|---:|---:|---|\n")
        var previous = 0.0
        for (w in weeks) {
            val cut = previous > 0 && w.plannedKm > 0 && w.plannedKm < previous * .87
            previous = w.plannedKm
            val planned =
                if (w.plannedKm > 0) r1(w.plannedKm).toString() else "(${w.plannedMinutes} min)"
            val done =
                if (w.plannedKm > 0 || w.doneKm > 0)
                    r1(w.doneKm).toString() +
                        (if (w.unknownDistanceRuns > 0) " +${w.unknownDistanceRuns} time-only"
                        else "")
                else "(${w.doneMinutes} min)"
            val long =
                w.plannedLong?.let { "${r1(it)} / ${r1(w.doneLong)}" }
                    ?: w.plannedLongMinutes?.let { "$it min" }
                    ?: "–"
            val notes = (if (cut) listOf("lighter week") else emptyList()) + w.events
            sb.append(
                "| ${w.index + 1} | ${phaseLabel(w.phase)} | $planned | $done | $long | ${w.plannedSessions.size} / ${w.doneSessions} | ${notes.joinToString("; ")} |\n"
            )
        }
        return sb.toString()
    }

    companion object {
        fun r1(v: Double) = round(v * 10) / 10.0

        fun phaseLabel(k: TrainingPhase.Kind?) =
            when (k) {
                null -> "–"
                TrainingPhase.Kind.FOUNDATION -> "Foundation"
                TrainingPhase.Kind.ENDURANCE_DEVELOPMENT -> "Endurance"
                TrainingPhase.Kind.RACE_SPECIFIC -> "Race-specific"
                TrainingPhase.Kind.PEAK -> "Peak"
                TrainingPhase.Kind.TAPER -> "Taper"
                TrainingPhase.Kind.RACE -> "Race"
                else -> k.name
            }

        /** A runner who accepts the most protective option offered, then any rebuild or review. */
        fun defaultChoice(r: WeeklyCoaching.Review): String? {
            val ids = r.choices().map { it.id() }
            for (id in
                listOf(
                    "return",
                    "easy-week",
                    "hold",
                    "repeat-level",
                    "hold-progression",
                    "rebuild",
                    "resume",
                    "paces",
                )) if (id in ids) return id
            return null
        }

        fun near(a: Double, b: Double, tolerance: Double) = abs(a - b) <= tolerance
    }
}
