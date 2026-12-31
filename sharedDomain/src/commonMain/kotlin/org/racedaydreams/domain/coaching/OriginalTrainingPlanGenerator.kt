package org.racedaydreams.domain.coaching

import kotlin.jvm.JvmStatic
import kotlin.math.max
import kotlin.math.min
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.roundedNanos
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthProgrammeEditor
import org.racedaydreams.domain.time.*

/** Original deterministic training heuristics, not commercial schedules or new prescriptions. */
class OriginalTrainingPlanGenerator : TrainingPlanGenerator {
    override fun generate(
        profile: UserProfile,
        baseline: RunnerBaseline,
        startDate: LocalDate,
    ): TrainingPlan =
        generate(PlanRequest(profile, baseline, startDate, Immutable.set(), Immutable.list()))

    fun generate(request: PlanRequest): TrainingPlan {
        val profile = request.profile()
        val baseline = request.baseline()
        val goal = profile.raceGoal()
        val prefs = profile.preferences()
        val start = request.startDate()
        val race = goal.raceDate()
        val end = race ?: start.plusWeeks(12).minusDays(1)
        require(!before(end, start)) {
            "The race is in the past. Review its date before generating a plan."
        }
        require(days(start, end) <= 36525) {
            "Check the race year; dates beyond 100 years are not supported."
        }
        require(race == null || race !in request.unavailableDates()) {
            "Race day is explicitly marked unavailable. Review that one-off conflict; no plan was changed."
        }
        val id = StrengthProgrammeEditor.nameUuid("$start:$goal:$prefs")
        val weeks = (days(start, end) / 7).toInt() + 1
        val weeklyEvidence = baseline.weeklyDistanceKm()
        val longestEvidence = baseline.longestRunKm()
        var established =
            weeklyEvidence != null &&
                weeklyEvidence >= 10 &&
                longestEvidence != null &&
                longestEvidence >= 3
        val recentBoundary = Instants.ofEpochSecond(start.minusDays(21).toEpochDay() * 86400)
        val last = baseline.lastActivityAt()
        val reviewed = baseline.manualRecordedAt()
        val recent =
            last != null && !last.isBefore(recentBoundary) ||
                reviewed != null && !reviewed.isBefore(recentBoundary)
        if (!recent) established = false
        val performance =
            PerformanceEligibilityEvaluator.evaluate(
                    baseline,
                    Instants.ofEpochSecond(start.toEpochDay() * 86400 + 23 * 3600 + 59 * 60),
                )
                .eligible()
        var consistent = baseline.consistentWeeks()
        // Piece 4: graded readiness for intensity from current evidence, replacing the single
        // 20 km/week switch. It is reassessed whenever a plan is generated or rebuilt from the
        // latest actual evidence; planned future runs are never treated as proof of fitness.
        // The running frequency the plan actually schedules. Intensity is decided from this, not
        // from the requested days, so equivalent schedules get the same sessions (audit R-02):
        // three requested days reduced to two by Fewer longer runs is treated like two days.
        var frequency = if (established) prefs.runsPerWeek() else min(3, prefs.runsPerWeek())
        if (request.distribution() == "FEWER_LONGER" && frequency > 2) frequency--
        val aerobicOnly =
            prefs.strategy() == TrainingStrategy.ZONE_2 ||
                goal.distance() == RaceDistance.GENERAL_FITNESS
        // Part 2: a recent break, even one empty week, resets the baseline's consecutive-week
        // count to the weeks since it. Sessions (after any returning weeks, which stay easy) use
        // the consistency built before the break, so an interruption does not discard established
        // readiness for the whole plan.
        if (established && consistent != null)
            consistent =
                max(
                    consistent,
                    ReturningRunner.consistentBeforeLatestBreak(baseline, start.toEpochDay()),
                )
        val readiness =
            when {
                !established || aerobicOnly || consistent == null || consistent < 3 ->
                    QualityWorkouts.Readiness.NONE
                weeklyEvidence!! >= 15 && consistent >= 6 && frequency >= 3 ->
                    if (prefs.strategy() == TrainingStrategy.PERFORMANCE && performance)
                        QualityWorkouts.Readiness.PERFORMANCE
                    else QualityWorkouts.Readiness.CONTROLLED
                // Part 3 (owner decision): two running days can hold a controlled session every
                // other week for an established, consistent runner with enough current volume.
                // Never the Performance dose; beginners, returning weeks and Zone 2 stay easy.
                frequency == 2 && weeklyEvidence >= TWO_DAY_KM && consistent >= TWO_DAY_WEEKS ->
                    QualityWorkouts.Readiness.CONTROLLED
                else -> QualityWorkouts.Readiness.STRIDES
            }
        // Returning from a break of two weeks or more in the last six: easy running first.
        val sixWeeksAgo = Instants.ofEpochSecond(start.minusDays(42).toEpochDay() * 86400)
        val recentGaps =
            baseline.gaps().filter {
                it.daysWithoutRecordedRun() >= 14 && !it.before().isBefore(sixWeeksAgo)
            }
        // Part 2: a break with no recorded runs up to the plan's start counts too (it used to be
        // missed when there was no comeback run yet).
        val startInstant = Instants.ofEpochSecond(start.toEpochDay() * 86400)
        val trailingDays =
            if (last == null) 0L
            else (startInstant.getEpochSecond() - last.getEpochSecond()) / 86400
        val returning = recentGaps.isNotEmpty() || established && trailingDays >= 14
        // Part 3: shorter breaks (from the baseline's 10-day gap) are looked at too; they lower the
        // restart only when representative weeks since show reduced tolerance.
        val breaks =
            baseline.gaps().filter {
                it.daysWithoutRecordedRun() >= ReturningRunner.SHORTEST_BREAK_DAYS &&
                    !it.before().isBefore(sixWeeksAgo)
            }
        val interruptionDays =
            max(breaks.maxOfOrNull { it.daysWithoutRecordedRun() } ?: 0L, trailingDays)
        val paces = QualityWorkouts.paces(baseline)
        var lastTemplate: QualityWorkouts.Template? = null
        var qualitySessions = 0
        // Part 3: after a break, historical ability comes from representative weeks before it.
        val preBreak =
            if (established && breaks.isNotEmpty())
                ReturningRunner.historicalWeekly(baseline, breaks)
            else null
        val historicalEvidence = preBreak ?: weeklyEvidence
        var base = if (established) historicalEvidence!! else 0.0
        val previousFrequency = baseline.runsPerWeek()
        if (established && previousFrequency != null && previousFrequency > frequency)
            base *= frequency / previousFrequency
        // Part 2: after an interruption the weekly average still describes the runner's earlier
        // running (weeks without records are deliberately not counted as zero), not what they
        // tolerate now. The plan restarts below it and rebuilds with the usual bounded growth;
        // the earlier level stays the target. Product heuristic within common coaching guidance
        // to restart at about 50–75% of previous volume after a 2–4 week break, lower after
        // longer ones (docs/coaching-0.20/PART_2_IMPLEMENTATION.md). A manually stated, recently
        // reviewed weekly volume is the runner's own current number and is not reduced.
        var historicalBase = base
        val manualCurrent =
            baseline.provenance()[RunnerBaseline.WEEKLY_DISTANCE] == BaselineProvenance.MANUAL &&
                reviewed != null &&
                !reviewed.isBefore(recentBoundary)
        val reentry =
            if (!established || manualCurrent) null
            else ReturningRunner.reentry(interruptionDays, breaks, baseline, historicalBase)
        if (reentry != null) base = reentry.startKm
        // Part 3: without a break, recent representative weeks well below the longer-term average
        // are the current level (one small step above it); the average stays the target.
        val recentAverage =
            if (!established || manualCurrent || reentry != null || historicalEvidence!! <= 0) null
            else
                ReturningRunner.recentAverage(baseline, start.toEpochDay())
                    ?.times(historicalBase / historicalEvidence)
        val recentLevel =
            if (recentAverage != null && recentAverage < historicalBase * .75)
                min(historicalBase, recentAverage * 1.1)
            else null
        if (recentLevel != null) base = recentLevel
        // Recent building above the 12-week average is credited, and becomes the target floor.
        val recentCredit =
            if (recentAverage != null && recentAverage >= historicalBase * 1.1) recentAverage
            else null
        if (recentCredit != null) {
            base = recentCredit
            historicalBase = recentCredit
        }
        // 0.41: a plan's own lighter weeks are part of its average. A runner without a race, who
        // plans again every month and runs all of it, lost about 5% each time: 20 km a week became
        // 12 in a year. The usual week is what they hold; a race plan grows from the average as
        // before, and a break or less running still starts lower.
        val usualWeek =
            if (
                !established ||
                    race != null ||
                    manualCurrent ||
                    reentry != null ||
                    recentLevel != null ||
                    (consistent ?: 0) < SETTLED_WEEKS
            )
                null
            else
                ReturningRunner.usualWeek(baseline, start.toEpochDay())
                    ?.times(historicalBase / historicalEvidence!!)
        if (usualWeek != null && usualWeek > base) {
            base = usualWeek
            historicalBase = max(historicalBase, usualWeek)
        }
        // 0.42: a run missed now and then lowers the weekly total but not the length of the others.
        val kept =
            if (!established || manualCurrent || reentry != null) null
            else
                request.followThrough()?.weeklyKm(recentLevel ?: base, frequency)?.takeIf {
                    it > base
                }
        if (kept != null) {
            base = kept
            historicalBase = max(historicalBase, kept)
        }
        // Part 3: after a break with no representative week since (for example one short comeback
        // run), the restart is held for the first two plan weeks until it has been tolerated.
        val confirmTolerance = reentry != null && reentry.unconfirmed() && returning
        // Piece 3: the long run's share of the week is contextual guidance that depends on how
        // many days the runner runs (fewer runs concentrate more of the week in the long run),
        // not one universal 48% rule.
        // Part 3: lower shares for four or more days (the December audit found 41–45% on four- and
        // five-day plans), with a little more for the marathon, whose long run is its key session.
        // Two-day plans legitimately concentrate more of the week in the long run.
        val longShare =
            when {
                frequency <= 2 -> .6
                frequency == 3 -> .45
                frequency == 4 -> .38
                frequency == 5 -> .33
                else -> .3
            } + (if (goal.distance() == RaceDistance.MARATHON) .07 else .0)
        // Part 3: the long run never takes more than this share of the week, even to hold a long
        // run the runner already does, so the other runs keep useful distance (it grows back as
        // the week grows). Two days legitimately concentrate the most.
        // 0.30 (PA26-011): the limit follows the race as well as the running days, and it also
        // applies to a long run the runner already does. The audit found three-day 10K plans
        // holding 54–70% of the week in one run.
        val concentration = longRunShareLimit(frequency, goal.distance(), base)
        // A minimum useful long run for the race may take up to 45% of the week when the share
        // alone would leave it short (Part 3): a guide for growth, never beyond the 30-day guide.
        val usefulLong =
            when (goal.distance()) {
                RaceDistance.MARATHON -> 28.0
                RaceDistance.HALF_MARATHON -> 16.0
                RaceDistance.TEN_K,
                RaceDistance.HYROX -> 12.0
                RaceDistance.FIVE_K -> 8.0
                else -> 0.0
            }
        // 0.41: a runner with a settled habit goes on developing the long run after the foundation,
        // as far
        // as their own weeks, the 30-day guide, the time it takes and the usual ceiling allow. The
        // minimum above used to work as a ceiling: long half-marathon plans stopped at 16 km.
        // Someone new, returning, or running less than usual keeps the minimum.
        val settled =
            established &&
                !returning &&
                reentry == null &&
                recentLevel == null &&
                (consistent ?: 0) >= SETTLED_WEEKS
        // With a pace estimate, long runs stay within a duration suited to the race (Part 3),
        // unless the runner already does longer.
        val longMinutes =
            when (goal.distance()) {
                RaceDistance.MARATHON -> 180
                RaceDistance.HALF_MARATHON -> 150
                RaceDistance.TEN_K,
                RaceDistance.HYROX -> 105
                RaceDistance.FIVE_K -> 90
                else -> 120
            }
        // The share is guidance for how far the long run grows, never a reason to cut a credible,
        // recent long run the runner already does (Piece 3 correction). A recovery safeguard
        // still keeps at least 30% of each week for the other runs.
        // The recent longest run guides long-run growth; after an interruption it is reduced in
        // the same proportion as the week (a single comeback run does not restore it).
        val longestNow =
            if (!established) 0.0
            else if (reentry != null) longestEvidence!! * reentry.fraction
            // Part 3: otherwise long runs grow from the longest run of the last 30 days when it
            // is known and shorter (a single-run spike beyond it is the research risk signal).
            else
                min(
                    longestEvidence!!,
                    request.recentLongestKm()?.takeIf { it > 0 } ?: longestEvidence,
                )
        val longBase = if (established) min(longestNow, base * .7) else 0.0
        // Part 3 (owner decision), narrowed in 0.30 (PA26-011): a long run above the share limit is
        // only held for a half marathon or marathon, whose long run is the key session, and only
        // when recent reliable evidence shows it is tolerated now: a counted run at least that long
        // in the last 30 days, or a recently confirmed manual baseline. Never for a returning
        // runner on the strength of historical mileage.
        val demonstratedLong =
            established &&
                reentry == null &&
                goal.distance() in listOf(RaceDistance.HALF_MARATHON, RaceDistance.MARATHON) &&
                (manualCurrent || (request.recentLongestKm() ?: 0.0) >= longBase - .05)
        val distance = goal.distance().kilometres()
        var taperDays =
            if (race == null) 0
            else
                when (goal.distance()) {
                    RaceDistance.MARATHON -> if (historicalBase >= 45) 21 else 14
                    RaceDistance.HALF_MARATHON -> 14
                    RaceDistance.TEN_K,
                    RaceDistance.HYROX -> 10
                    else -> 7
                }
        taperDays = min(taperDays, max(0, days(start, end).toInt()))
        val taperStart = end.minusDays(taperDays.toLong())
        val phases =
            phases(
                start,
                end,
                race,
                taperStart,
                established,
                weeks,
                raceSpecificMinimumDays(goal.distance()),
            )
        val workouts = mutableListOf<PlannedWorkout>()
        val logged = StrengthAnalytics.hardLowerBodyDates(request.strengthSessions())
        // Part 3: future gym days are projected from the runner's own recent logs, not assumed.
        // A weekday with two or more hard lower-body sessions in the last four weeks is treated
        // like one in future weeks; gym weekdays whose recent logs were not hard lower-body work
        // (upper body or lighter) carry no placement cost; gym days without logs stay a small
        // preference only.
        val pattern = GymPattern.from(request.strengthSessions(), start, prefs.gymDays())
        val heavy = HashSet(logged)
        run {
            var d = start
            while (!after(d, end)) {
                if (d.getDayOfWeek() in pattern.lowerBodyDays) heavy.add(d)
                d = d.plusDays(1)
            }
        }
        // Piece 3: an individual target for the busiest week. It starts from a reference for the
        // distance, scaled by running days, and is limited by the runner's own starting volume
        // (at most about 80% more, or 10 km for small volumes). It is never below what the runner
        // already does, so established runners are not cut back. Growth towards it is bounded
        // week by week below; once reached, the week is held rather than pushed further.
        val referencePeak =
            when (goal.distance()) {
                RaceDistance.MARATHON -> 55.0
                RaceDistance.HALF_MARATHON -> 40.0
                RaceDistance.TEN_K,
                RaceDistance.HYROX -> 35.0
                RaceDistance.FIVE_K -> 28.0
                else -> 30.0
            } *
                when {
                    frequency <= 2 -> .7
                    frequency == 3 -> .85
                    frequency == 4 -> 1.0
                    else -> 1.15
                }
        // General fitness maintains the runner's current volume by default; it builds gently only
        // when they have chosen the Distance First approach (Piece 3 correction).
        val generalFitness = goal.distance() == RaceDistance.GENERAL_FITNESS
        val gentleProgression = prefs.strategy() == TrainingStrategy.DISTANCE_FIRST
        // 0.37 (COACH-03): 18 weeks or more leave time to develop further, at the same weekly rate
        // and never past the reference for the race: from 80% more up to 120% more at 24 weeks.
        val longPlan = ((weeks - 16) / 2).coerceIn(0, 4)
        val volumeCap =
            if (generalFitness)
                (if (gentleProgression) max(historicalBase, min(30.0, historicalBase * 1.3 + 2))
                else historicalBase)
            // Experienced runners already near or above the reference may build about 30% more.
            // After an interruption the busiest week still follows the earlier level (Part 2):
            // historical ability is the target; the restart only lowers where the plan begins.
            else
                max(
                    historicalBase,
                    min(
                        max(referencePeak, historicalBase * 1.3),
                        max(historicalBase * (1.8 + longPlan * .1), historicalBase + 10),
                    ),
                )
        // The long-run ceiling is the usual peak for the distance, but never below the longest run
        // the runner already does: established 5K and 10K runners keep their tolerated long runs.
        val longCap =
            max(
                when (goal.distance()) {
                    RaceDistance.MARATHON -> 32.0
                    RaceDistance.HALF_MARATHON -> if (base >= 40) 21.0 else 19.0
                    RaceDistance.TEN_K,
                    RaceDistance.HYROX -> 14.0
                    RaceDistance.FIVE_K -> 10.0
                    else -> 14.0
                },
                if (established) longestEvidence!! else 0.0,
            )
        val caution =
            if (
                race != null &&
                    distance > 10 &&
                    (!established || longBase < distance * .45) &&
                    weeks < 12
            )
                " Your current history gives less preparation time than normally recommended for this distance. This plan does not accelerate mileage to catch up. Consider changing the date/distance or keeping a conservative completion focus."
            else ""
        // Part 3: say where the starting volume comes from, so a confirmed manual figure, an older
        // manual estimate and recorded (possibly incomplete) evidence are not confused.
        val weeklyProvenance = baseline.provenance()[RunnerBaseline.WEEKLY_DISTANCE]
        val incompleteWeeks =
            baseline.weeklyHistory().count { it.recordedRuns() > 0 && it.distanceKm() == null }
        val evidenceNote =
            if (!established) ""
            else
                (if (request.seasonWeeks() != null)
                    "Starting weekly distance: ${rounded(base)} km, a cautious estimate from the training planned before your previous race; review it then. "
                else if (manualCurrent)
                    "Starting weekly distance: ${rounded(base)} km, from the recent running you confirmed in the last ${MANUAL_REVIEW_DAYS} days. "
                else if (weeklyProvenance == BaselineProvenance.MANUAL)
                    "Starting weekly distance: ${rounded(base)} km, from running you entered more than ${MANUAL_REVIEW_DAYS} days ago. If it is still accurate, confirm it on your running baseline; if not, update it. "
                else
                    "Starting weekly distance: ${rounded(base)} km, from your recorded runs (adjusted to your running days). ") +
                    (if (kept != null)
                        "You did ${request.followThrough()!!.done} of ${request.followThrough()!!.asked} planned runs in the last four weeks, so your runs keep their usual length. Missed running is not made up. "
                    else "") +
                    (if (incompleteWeeks > 0 && weeklyProvenance != BaselineProvenance.MANUAL)
                        "$incompleteWeeks recent week${if (incompleteWeeks == 1) " has" else "s have"} incomplete or time-only recordings, so ${if (incompleteWeeks == 1) "it is" else "they are"} not counted in that average rather than counted as less running. "
                    else "")
        // Part 3: a run/walk plan rebuilt for a runner who has been running recently starts from
        // the length of their usual recent runs, not from the first week again.
        val timeOffset =
            if (established || !recent) 0
            else
                baseline.typicalRunMinutes()?.let { ((it - 15) / 2).toInt().coerceIn(0, 7) * 2 }
                    ?: request.seasonWeeks()
                    ?: 0
        // 0.42 (C1-05): one session a week grows towards the time a first 5 km takes, walking
        // included. It starts near what the runner does now and adds three minutes a week, less
        // than the usual nine-week beginner courses, whose sessions last 28 to 40 minutes. Races
        // beyond 5 km go on from there at the slower pace below. Nobody has to run without a break.
        val firstRaceMinutes = beginnerRaceMinutes(baseline.easyPaceSecondsPerKm())
        val comfortable =
            if (!recent || baseline.typicalRunMinutes() == null) FIRST_LONGER_MINUTES
            else
                max(
                        baseline.typicalRunMinutes() ?: 0.0,
                        (request.recentLongestKm() ?: 0.0) *
                            (baseline.easyPaceSecondsPerKm() ?: 0.0) / 60,
                    )
                    .toInt()
                    .coerceIn(15, firstRaceMinutes)
        var previousDemanding: LocalDate? = null
        val easyPaceForLong = baseline.easyPaceSecondsPerKm()
        val templateCounts = mutableMapOf<QualityWorkouts.Template, Int>()
        // Piece 3 progression state, carried from week to week.
        var level = base
        var lastFullLong = longBase
        val plannedLongs = mutableListOf<Pair<LocalDate, Double>>()
        val initialMonday = monday(start)
        var week = initialMonday
        while (!after(week, end)) {
            val from = if (before(week, start)) start else week
            val to = if (after(week.plusDays(6), end)) end else week.plusDays(6)
            val index = (days(initialMonday, week) / 7).toInt()
            val phase = phaseAt(phases, from)
            // Taper is decided from the week's own distance to race day, by race distance
            // (Piece 3), not by whether any day of the week touches the taper window.
            val taper = race != null && days(from, race) < taperDays
            val raceWeekNow = race != null && days(from, race) < 7
            // In the taper (not race week), only a shorter version of a familiar session.
            val sharpen = taper && !raceWeekNow && qualitySessions > 0
            val returningWeek = returning && index < 3
            val sessionWindow =
                (race == null || days(from, race) <= 140) &&
                    (prefs.strategy() != TrainingStrategy.DISTANCE_FIRST ||
                        phase == TrainingPhase.Kind.RACE_SPECIFIC ||
                        phase == TrainingPhase.Kind.PEAK)
            // Two running days: a session every other week (Part 3). Before the session window,
            // an aerobic progression run every other week (Part 3); none in cutback weeks.
            val alternate = if (frequency <= 2) index % 2 == 1 else index % 2 == 0
            // Only in the eight weeks or so before the window: a distant foundation (more than 28
            // weeks out) stays near the runner's current, easy running.
            val progressionWeek =
                !sessionWindow &&
                    race != null &&
                    days(from, race) <= 196 &&
                    alternate &&
                    index % 4 != 3 &&
                    !taper
            val wantsQuality =
                readiness >= QualityWorkouts.Readiness.CONTROLLED &&
                    !returningWeek &&
                    (!taper || sharpen) &&
                    (frequency > 2 || index % 2 == 1) &&
                    (sessionWindow || progressionWeek)
            val blocked = HashSet(request.unavailableDates())
            val schedule =
                ConstraintScheduler.select(
                    from,
                    to,
                    frequency,
                    prefs,
                    blocked,
                    heavy,
                    wantsQuality,
                    race,
                    previousDemanding,
                    pattern.lightDays,
                )
            val selectedDays = requireNotNull(schedule.days())
            var quality = schedule.quality()
            if (
                quality != null && previousDemanding != null && days(previousDemanding, quality) < 2
            )
                quality = null
            val distantFoundation = race != null && days(from, race) > 196
            // Every fourth week is lighter, relative to the current level, and never on top of a
            // taper (the two reductions no longer stack).
            val cutback = index % 4 == 3 && !taper
            // Part 3: the busiest week is reached in the race-specific and peak phases rather than
            // early in the build, so long plans keep developing instead of holding one plateau for
            // months. Never below what the runner already does.
            val phaseCap =
                if (race == null) volumeCap
                else
                    max(
                        historicalBase,
                        volumeCap *
                            when (phase) {
                                TrainingPhase.Kind.FOUNDATION -> .85
                                TrainingPhase.Kind.ENDURANCE_DEVELOPMENT -> .93
                                else -> 1.0
                            },
                    )
            val holding = confirmTolerance && index < 2
            if (index > 0 && !cutback && !taper && !holding) {
                // Bounded growth from the current level (about 7% a week, 0.5–3 km), slower while
                // a race is still more than 28 weeks away, and held once the target is reached.
                val step = (level * .07).coerceIn(.5, 3.0) * (if (distantFoundation) .5 else 1.0)
                level = max(level, min(phaseCap, level + step))
                // While the race is more than 28 weeks away, stay near the starting volume
                // (existing foundation safeguard): the real build starts closer to the race.
                if (distantFoundation) level = min(level, base + 6)
            }
            // A week with one or two running days left (a part week) concentrates like two days.
            val shareLimit = if (selectedDays.size <= 2) .7 else concentration
            val build = if (cutback) level * .8 else level
            val raceWeek = race != null && days(from, race) < 7
            // Part 3: the marathon's three-week taper steps down to about 80%, 65% and then 45%
            // of the build (the taper meta-analyses favour a total volume reduction of about
            // 41–60% over about two weeks, keeping some intensity and frequency); other distances
            // are unchanged.
            val toRace = if (race == null) 0L else days(from, race)
            val taperFactor =
                if (!taper) 1.0
                else if (goal.distance() == RaceDistance.MARATHON)
                    (if (raceWeek) .45 else if (toRace >= 14) .8 else .65)
                else if (raceWeek) (if (distance > 10) .5 else .6) else .75
            val weekly = build * taperFactor * selectedDays.size / frequency
            // The long run follows its own track: no more than about 10% (and 1.5 km) beyond the
            // longest run of the last 30 days, a risk signal from research rather than a target;
            // within the week's share for the runner's running days; and within the distance's
            // usual ceiling, which is never below the runner's own longest run.
            val windowStart = from.minusDays(30)
            val recentLong =
                max(
                    if (established && days(start, from) < 30) longestNow else 0.0,
                    plannedLongs.filter { after(it.first, windowStart) }.maxOfOrNull { it.second }
                        ?: 0.0,
                )
            val progressionLimit =
                if (holding) longBase
                else if (recentLong > 0) min(recentLong * 1.10, recentLong + 1.5) else longBase
            // Guided growth (the share for the runner's days), or holding the long run they already
            // do (scaled by the taper), whichever is larger; never beyond the 30-day guide, the
            // distance ceiling or 70% of the week.
            val heldLong = longBase * taperFactor
            val guided =
                max(
                    weekly * longShare,
                    min(
                        if (
                            // Each phase keeps its own part of the ceiling below.
                            settled && phase != TrainingPhase.Kind.FOUNDATION
                        )
                            max(usefulLong, longCap)
                        else usefulLong,
                        weekly * (if (frequency <= 3) .5 else .45),
                    ),
                )
            // Long-run growth also follows the phase (Part 3): about 80% of the ceiling in
            // foundation, 90% in endurance development, the full ceiling once race-specific.
            val phaseLongCap =
                if (race == null) longCap
                else
                    longCap *
                        when (phase) {
                            TrainingPhase.Kind.FOUNDATION -> .8
                            TrainingPhase.Kind.ENDURANCE_DEVELOPMENT -> .9
                            else -> 1.0
                        }
            val durationCap =
                if (established && easyPaceForLong != null && easyPaceForLong > 0)
                    longMinutes * 60.0 / easyPaceForLong
                else Double.MAX_VALUE
            var longKm =
                min(
                    max(minOf(longCap, phaseLongCap, durationCap), heldLong),
                    // Growth stops at the concentration limit. Holding a long run the runner
                    // already does may use up to 60% of the week for the longer races (0.30,
                    // PA26-011; previously 70% for every race).
                    min(
                        progressionLimit,
                        max(
                            min(guided, weekly * shareLimit),
                            min(
                                heldLong,
                                weekly * (if (demonstratedLong) max(.6, shareLimit) else shareLimit),
                            ),
                        ),
                    ),
                )
            longKm = min(longKm, longCap)
            val concentrated =
                max(guided, heldLong) > weekly * shareLimit + .05 &&
                    longKm <= weekly * shareLimit + .05 &&
                    longKm >= weekly * shareLimit - .05
            val durationLimited = durationCap < weekly * longShare && longKm >= durationCap - .05
            // General-fitness maintenance also holds the long run at the runner's own level.
            // After an interruption it rebuilds towards the earlier long run (Part 2), still within
            // the 30-day progression guide above.
            if (generalFitness && !gentleProgression)
                longKm = min(longKm, if (reentry != null) longestEvidence ?: longBase else longBase)
            if (distantFoundation) longKm = min(longKm, longBase + 3)
            if (cutback) longKm = min(longKm, lastFullLong * .8)
            // A long run kept in the taper is clearly shorter than the last full one.
            if (taper) longKm = min(longKm, lastFullLong * .7)
            if (request.distribution() == "MORE_SHORTER") longKm *= .85
            val n = selectedDays.size
            // Each day's role is settled before any distance is allocated (Piece 1). A long run
            // that would follow a demanding day too closely, including one at the end of the
            // previous week, moves to another available day when spacing allows; otherwise the
            // week has no long run and its whole budget is shared by the remaining runs, so the
            // planned kilometres no longer silently disappear.
            val ordered = selectedDays.sortedBy { it.toEpochDay() }
            val demandingBefore = previousDemanding
            var effectiveQuality: LocalDate? = null
            var effectiveLong: LocalDate? = null
            var longDemoted = false
            // In a half or marathon taper, a shorter long run is kept until 10 days out.
            fun longAllowed(day: LocalDate) =
                !taper || distance > 10 && race != null && days(day, race) >= 10
            run {
                var last = demandingBefore
                for (day in ordered) {
                    val wantsLong = n >= 2 && day == schedule.longRun() && longAllowed(day)
                    val wantsQuality = day == quality
                    if (last != null && days(last, day) < 2) {
                        if (wantsLong) longDemoted = true
                        continue
                    }
                    if (wantsLong) effectiveLong = day
                    if (wantsQuality) effectiveQuality = day
                    if (wantsLong || wantsQuality) last = day
                }
            }
            var longMoved = false
            if (longDemoted) {
                effectiveLong =
                    relocatedLongDay(
                        ordered.filter { longAllowed(it) },
                        effectiveQuality,
                        demandingBefore,
                        heavy,
                    )
                longMoved = effectiveLong != null
            }
            val hasLong = effectiveLong != null
            // Everyday runs are never longer than the week's long run (or, with no long run, the
            // distance's long-run ceiling, itself never below the runner's own longest run).
            val sessionCap = if (hasLong) max(rounded(longKm), .1) else longCap
            val maximumMinutesBudget = request.maximumMinutes()
            val easyPace = baseline.easyPaceSecondsPerKm()
            // With a pace estimate, the usual session budget becomes a real limit for everyday
            // runs. The long run is exempt by design and its estimated duration is explained.
            val budgetKm =
                if (established && maximumMinutesBudget != null && easyPace != null && easyPace > 0)
                    maximumMinutesBudget * 60.0 / easyPace
                else null
            val plannedKm = mutableMapOf<LocalDate, Double>()
            if (established)
                for (day in ordered) {
                    val raw =
                        if (n == 1) weekly
                        else if (day == effectiveLong) longKm
                        else if (hasLong) (weekly - longKm) / (n - 1) else weekly / n
                    var km = rounded(min(rounded(raw), sessionCap))
                    if (budgetKm != null && day != effectiveLong)
                        km = min(km, kotlin.math.floor(budgetKm * 10) / 10)
                    plannedKm[day] = km
                }
            // 0.30 (PA26-012): the same weekly distance over more days leaves each day shorter, so
            // the week's one structured session silently disappeared. Its day may take distance
            // from the other easy runs; the week's total and the number of sessions do not grow.
            val sessionDay = effectiveQuality
            if (
                established &&
                    sessionDay != null &&
                    readiness >= QualityWorkouts.Readiness.CONTROLLED
            ) {
                val others = ordered.filter { it != effectiveLong && it != sessionDay }
                val now = plannedKm.getValue(sessionDay)
                val template =
                    if (!sessionWindow) QualityWorkouts.Template.PROGRESSION
                    else QualityWorkouts.template(goal.distance(), phase, index)
                val ceiling = minOf(sessionCap, budgetKm ?: Double.MAX_VALUE, weekly * .3)
                fun shared(target: Double, floorKm: Double): Double? {
                    if (target <= now || others.isEmpty() || target > ceiling) return null
                    val each = (target - now) / others.size
                    return each.takeIf {
                        others.all { d -> plannedKm.getValue(d) - each >= floorKm }
                    }
                }
                for ((target, floorKm) in
                    listOf(
                        QualityWorkouts.minimumKm(template) to 3.0,
                        QualityWorkouts.minimumKm(QualityWorkouts.Template.THRESHOLD) to 2.0,
                    )) {
                    if (template == QualityWorkouts.Template.PROGRESSION && floorKm < 3.0) break
                    if (now >= target) break
                    val each = shared(target, floorKm) ?: continue
                    others.forEach { plannedKm[it] = rounded(plannedKm.getValue(it) - each) }
                    plannedKm[sessionDay] = target
                    break
                }
            }
            val plannedTotal = plannedKm.values.sum()
            val shortfall = if (established) weekly - plannedTotal else 0.0
            val capacityNote =
                if (shortfall > 0.15 * n + 0.05)
                    "This week's runs add up to ${rounded(plannedTotal)} km, below the ${rounded(weekly)} km budget, because " +
                        (if (
                            budgetKm != null &&
                                plannedKm.any { (d, km) ->
                                    d != effectiveLong &&
                                        km >= kotlin.math.floor(budgetKm * 10) / 10
                                }
                        )
                            "everyday runs are kept within your usual ${maximumMinutesBudget}-minute session budget"
                        else
                            "everyday runs are kept no longer than ${if (hasLong) "this week's long run" else "the usual long run for this distance"} (${rounded(sessionCap)} km)") +
                        "; the difference is not added elsewhere. "
                else ""
            val relocationNote =
                if (longMoved)
                    "The long run moved within this week so it does not follow another demanding run too closely. "
                else if (longDemoted)
                    "No day this week leaves enough recovery after the previous demanding run, so there is no long run and the week's distance is shared across the other runs. "
                else ""
            // Strides: once a week on an easy run when there is no quality session, and in race
            // week at least two days before the race; never on the long run.
            val stridesDay =
                if (
                    readiness >= QualityWorkouts.Readiness.STRIDES &&
                        effectiveQuality == null &&
                        !(returning && index < 1)
                )
                    ordered.firstOrNull {
                        it != effectiveLong &&
                            (plannedKm[it] ?: 0.0) >= 3 &&
                            (race == null || days(it, race) >= 2)
                    }
                else null
            for (day in selectedDays) {
                var isLong = day == effectiveLong
                var isQuality = day == effectiveQuality
                val km: Double? = if (established) plannedKm[day] else null
                // Piece 4: a distance- and phase-specific session, smaller after hard legs or in
                // the taper; if it does not fit the day's distance, the day stays easy.
                val afterHardLegs = day in heavy || day.minusDays(1) in heavy
                val planned =
                    if (!sessionWindow) QualityWorkouts.Template.PROGRESSION
                    else if (afterHardLegs) QualityWorkouts.Template.THRESHOLD
                    else if (sharpen && lastTemplate != null) lastTemplate!!
                    else QualityWorkouts.template(goal.distance(), phase, index)
                val reduced = sharpen || afterHardLegs
                // If the race-specific session does not fit the day, a threshold session is used
                // before the day is left easy. Doses progress with each template's use (Part 3).
                fun dose(t: QualityWorkouts.Template) =
                    QualityWorkouts.build(
                        t,
                        km!!,
                        readiness,
                        paces,
                        reduced,
                        templateCounts[t] ?: 0,
                    )
                val session =
                    if (isQuality && km != null)
                        dose(planned)
                            ?: if (planned == QualityWorkouts.Template.PROGRESSION) null
                            else dose(QualityWorkouts.Template.THRESHOLD)
                    else null
                if (session == null) isQuality = false
                // A quality day too short for a session keeps a few strides instead.
                val strides =
                    !isQuality &&
                        (day == stridesDay ||
                            day == effectiveQuality &&
                                km != null &&
                                km >= 3 &&
                                (race == null || days(day, race) >= 2))
                var category =
                    if (isLong) WorkoutCategory.LONG_RUN
                    else if (session != null) session.category
                    else if (
                        prefs.strategy() == TrainingStrategy.ZONE_2 ||
                            goal.distance() == RaceDistance.GENERAL_FITNESS
                    )
                        WorkoutCategory.ZONE_2_RUN
                    else WorkoutCategory.EASY_RUN
                val maximumMinutes = request.maximumMinutes()
                // Run/walk without distance evidence: everyday sessions stay short (up to 30
                // minutes or the usual budget). Piece 3: the weekly longer session grows gently
                // (about 3 minutes a fortnight) towards a ceiling suited to the race distance, so
                // beginners can progress beyond 30 minutes; it is shortened in the taper.
                val walkLongCap =
                    when (goal.distance()) {
                        RaceDistance.MARATHON -> 90
                        RaceDistance.HALF_MARATHON -> 70
                        RaceDistance.TEN_K,
                        RaceDistance.HYROX -> 50
                        RaceDistance.FIVE_K -> firstRaceMinutes
                        // General fitness: the longer session grows only with Distance First.
                        else -> if (gentleProgression) 40 else 30
                    }
                // Part 3: time-based plans also have a lighter week every fourth week (about 80%),
                // like distance plans; the next week returns to the planned level, never higher.
                val lighter = if (cutback) .8 else 1.0
                val duration =
                    if (established) null
                    else if (isLong && !(generalFitness && !gentleProgression))
                    // The runner's usual time budget, when set, still applies (athlete choice).
                    Durations.ofMinutes(
                            max(
                                    15,
                                    (min(
                                            maximumMinutes ?: walkLongCap,
                                            min(
                                                walkLongCap,
                                                max(
                                                    15 + (index + timeOffset) / 2 * 3,
                                                    if (race == null) 0
                                                    else
                                                        min(
                                                            firstRaceMinutes,
                                                            comfortable + index * 3,
                                                        ),
                                                ),
                                            ),
                                        ) * taperFactor * lighter)
                                        .toInt(),
                                )
                                .let { if (maximumMinutes != null) min(it, maximumMinutes) else it }
                                .toLong()
                        )
                    else
                        Durations.ofMinutes(
                            max(
                                    15,
                                    (min(
                                            if (maximumMinutes == null) 30
                                            else min(30, maximumMinutes),
                                            15 + (index + timeOffset) / 2 * 2,
                                        ) * lighter)
                                        .toInt(),
                                )
                                .toLong()
                        )
                // 0.41: near a half or full marathon, a long run that no longer grows finishes
                // steadily every other week. Never in an easier week, the taper or after hard legs.
                val steadyFinish =
                    isLong &&
                        km != null &&
                        settled &&
                        distance > 10 &&
                        readiness >= QualityWorkouts.Readiness.CONTROLLED &&
                        (phase == TrainingPhase.Kind.RACE_SPECIFIC ||
                            phase == TrainingPhase.Kind.PEAK) &&
                        !cutback &&
                        !taper &&
                        !afterHardLegs &&
                        index % 2 == 0 &&
                        recentLong > 0 &&
                        km <= recentLong + .3
                val segments = mutableListOf<WorkoutSegment>()
                if (!established) {
                    segments.add(
                        segment(
                            WorkoutSegment.Kind.WARM_UP,
                            Durations.ofMinutes(5),
                            2.0,
                            "Comfortable walk; shorten or pause if needed.",
                        )
                    )
                    val minutes = (duration!!.getSeconds() / 60).toInt() - 10
                    segments.add(
                        segment(
                            WorkoutSegment.Kind.RUN,
                            Durations.ofMinutes(minutes.toLong()),
                            3.0,
                            runWalkGuidance(index + timeOffset),
                        )
                    )
                    segments.add(
                        segment(
                            WorkoutSegment.Kind.COOL_DOWN,
                            Durations.ofMinutes(5),
                            2.0,
                            "Comfortable walk.",
                        )
                    )
                } else if (session != null) {
                    segments += session.segments
                } else if (steadyFinish && km != null) {
                    segments += QualityWorkouts.steadyFinish(km)
                } else if (strides && km != null) {
                    segments += QualityWorkouts.strides(km)
                } else
                    segments.add(
                        WorkoutSegment(
                            WorkoutSegment.Kind.RUN,
                            km,
                            null,
                            null,
                            null,
                            null,
                            3.0,
                            "Easy conversational effort; generally able to speak in full sentences. Walk breaks are welcome.",
                        )
                    )
                var reason =
                    (if (isLong)
                        "Develop endurance for ${goal.distance().label()}. " +
                            (if (reentry != null)
                                "Long runs restart at about ${rounded(longBase)} km after your break (your longest before it was ${rounded(longestEvidence!!)} km) and build back gradually: "
                            else
                                "Long runs build gradually from your recent longest run (${rounded(longBase)} km): ") +
                            "at most about 10% beyond the longest of the last 30 days, and about ${(longShare * 100).toInt()}% of the week for $frequency running days. " +
                            (if (steadyFinish)
                                "This one is no longer than your recent long runs, so its last part is a little quicker instead. "
                            else "")
                    else if (session != null)
                        session.explanation +
                            (if (session.template == QualityWorkouts.Template.PROGRESSION)
                                " Harder sessions start nearer your race; this keeps variety without adding intensity. "
                            else if (frequency <= 2)
                                " Your recent running supports one structured session every other week on two running days; every other run stays easy. "
                            else
                                " Your recent running supports one structured session a week; every other run stays easy. ") +
                            (if (
                                afterHardLegs &&
                                    session.template != QualityWorkouts.Template.PROGRESSION
                            )
                                (if (day in logged || day.minusDays(1) in logged)
                                    "It is a shorter threshold session because of your logged hard lower-body training. "
                                else
                                    "It is a shorter threshold session because your recent logs show hard lower-body training on ${(if (day.getDayOfWeek() in pattern.lowerBodyDays) day else day.minusDays(1)).getDayOfWeek().name.lowercase().replaceFirstChar { it.uppercase() }}s. ")
                            else "")
                    else if (strides)
                        "Build aerobic endurance with easy running, finishing with a few relaxed strides for leg speed without making the run hard. " +
                            (if (readiness == QualityWorkouts.Readiness.STRIDES)
                                (if (frequency < 3)
                                    "With two running days, a structured session every other week is added once your recent running reaches about ${TWO_DAY_KM.toInt()} km a week over $TWO_DAY_WEEKS consistent weeks; rebuild your plan then. "
                                else
                                    "A weekly structured session is added when your recent running reaches about 15 km a week over 6 consistent weeks on 3 or more days; rebuild your plan then. ")
                            else if (
                                frequency <= 2 && readiness >= QualityWorkouts.Readiness.CONTROLLED
                            )
                                "With two running days, structured sessions come every other week so most of your running stays easy and your long run keeps its recovery. "
                            else "")
                    else
                        "Build aerobic endurance while keeping effort controlled to leave room for recovery. ") +
                        // Part 2: say so when a structured session was due but could not be placed.
                        (if (!isLong && session == null && wantsQuality && effectiveQuality == null)
                            "No structured session this week: no running day leaves at least two days' recovery from the long run and the previous demanding run, so every run stays easy. "
                        else "") +
                        (if (established)
                            (if (reentry != null)
                                "Starting weekly distance after your break: ${rounded(base)} km. "
                            else evidenceNote) +
                                "This week's budget: ${rounded(weekly)} km. Busiest week this plan builds towards: about ${rounded(volumeCap)} km, reached gradually and then held. "
                        else
                            "Current workload evidence is missing, low or stale, so this is a short run/walk session rather than a mileage prescription. " +
                                (if (isLong && race != null)
                                    "This is the week's longer session. It grows by a few minutes a week, because a first 5 km often takes 35 to 45 minutes. Walk as much as you like. "
                                else "")) +
                        // Part 2: why a returning runner is below their earlier mileage.
                        (if (recentCredit != null)
                            "Your recent complete weeks average about ${rounded(recentCredit)} km, above your longer-term average, so the plan starts from them. "
                        else "") +
                        (if (recentLevel != null && level < historicalBase - .5)
                            "Your recent complete weeks are below your longer-term average of about ${rounded(historicalBase)} km a week, so the plan starts from your recent running (about ${rounded(recentLevel)} km) and builds back gradually; that average stays the target. "
                        else "") +
                        (if (reentry != null && level < historicalBase - .5)
                            "You averaged about ${rounded(historicalEvidence!!)} km a week before ${reentry.interruptionDays} days without a recorded run" +
                                (if (historicalBase < historicalEvidence - .05)
                                    " (about ${rounded(historicalBase)} km for your $frequency running days). "
                                else ". ") +
                                "The plan restarts at about ${rounded(reentry.startKm)} km and builds back gradually; that earlier level stays the target, not the starting point. " +
                                (if (reentry.credited())
                                    "It starts higher than after a full break because ${weeksSince(reentry)} averaged about ${rounded(reentry.recentKm!!)} km. "
                                else if (reentry.reduced())
                                    "It starts from what you are running now: ${weeksSince(reentry)} averaged about ${rounded(reentry.recentKm!!)} km, below what a break of this length alone would suggest. "
                                else "") +
                                (if (confirmTolerance)
                                    "The first two weeks hold this level until you have run a complete week again; then it builds. Missed running is not made up. "
                                else "") +
                                "If you kept running without recording it, update your recent running and rebuild your plan. "
                        else "") +
                        "This week is part of ${phaseName(phase)}. " +
                        (if (taper)
                            "Volume is reduced before race day; arriving recovered is the priority. "
                        else "") +
                        (if (prefs.strategy() == TrainingStrategy.PERFORMANCE && !performance)
                            "Current evidence does not support extra Performance intensity; your saved preference is unchanged. "
                        else "") +
                        schedule.explanation() +
                        caution
                if (maximumMinutes != null) {
                    reason += " Your usual time preference is $maximumMinutes minutes. "
                    if (km != null && easyPace != null && easyPace > 0) {
                        val estimate = kotlin.math.round(km * easyPace / 60).toLong()
                        reason +=
                            if (isLong && estimate > maximumMinutes)
                                "This long run is estimated at about $estimate minutes at your usual easy pace, longer than your usual budget by design; move it to a day with more time or shorten by effort. "
                            else "Estimated about $estimate minutes at your usual easy pace. "
                    } else if (km != null)
                        reason +=
                            "This distance prescription has no reliable pace-based duration estimate; shorten by effort to your time budget rather than adding catch-up distance. "
                }
                if (isLong && concentrated)
                    reason +=
                        " This long run is kept to about ${(shareLimit * 100).toInt()}% of this week's distance so your other runs keep enough distance; it grows as your weekly running grows. "
                if (isLong && durationLimited)
                    reason +=
                        " Long runs are kept to about $longMinutes minutes at your usual easy pace for this race distance. "
                reason += (if (isLong || !hasLong) relocationNote else "") + capacityNote
                reason += " Your running days are a maximum, not an obligation."
                workouts.add(
                    PlannedWorkout("$id:$day", day, category, km, duration, segments, reason)
                )
                if (isLong || isQuality) previousDemanding = day
                if (session != null) {
                    templateCounts[session.template] = (templateCounts[session.template] ?: 0) + 1
                    if (session.template != QualityWorkouts.Template.PROGRESSION) {
                        qualitySessions++
                        if (!sharpen && !afterHardLegs) lastTemplate = session.template
                    }
                }
                if (isLong && km != null) {
                    plannedLongs += day to km
                    if (!cutback && !taper) lastFullLong = km
                }
            }
            week = week.plusWeeks(1)
        }
        if (race != null)
            workouts.add(
                PlannedWorkout(
                    "$id:race",
                    race,
                    WorkoutCategory.RACE,
                    distance,
                    null,
                    Immutable.list(
                        WorkoutSegment(
                            WorkoutSegment.Kind.RUN,
                            distance,
                            null,
                            null,
                            null,
                            null,
                            null,
                            "Runner-owned race goal. Adjust effort to conditions and how you feel; completion is not guaranteed by a training plan.",
                        )
                    ),
                    "Your chosen race anchors this programme. The target has not been changed." +
                        caution +
                        " " +
                        postRace(goal.distance()),
                )
            )
        workouts.sortBy { it.date().toEpochDay() }
        // 0.37 (COACH-03): a long plan says why its busiest weeks stop growing.
        val held =
            race != null && established && !generalFitness && weeks >= 16 && level >= volumeCap - .5
        val limit =
            if (volumeCap >= referencePeak - .05)
                "that is the usual level for this race with $frequency runs a week"
            else "it follows from the distance you run now"
        val explained =
            if (!held) phases
            else
                phases.map {
                    if (it.kind() != TrainingPhase.Kind.RACE_SPECIFIC) it
                    else
                        TrainingPhase(
                            it.kind(),
                            it.startDate(),
                            it.endDate(),
                            "Your busiest weeks are about ${rounded(volumeCap)} km and are held here, not pushed further: $limit. More weeks add steady practice, not more distance. ${it.explanation()}",
                        )
                }
        if (race != null) {
            val monday = monday(race)
            while (workouts.count { !before(it.date(), monday) } > prefs.runsPerWeek()) {
                for (i in workouts.size - 1 downTo 0) if (
                    workouts[i].category() != WorkoutCategory.RACE &&
                        !before(workouts[i].date(), monday)
                ) {
                    workouts.removeAt(i)
                    break
                }
            }
        }
        return PostRaceRecovery.apply(
            TrainingPlan(id, start, end, explained, workouts),
            request.completedRace(),
        )
    }

    companion object {
        /** Part 3: two-day plans need this recent weekly volume (km) for a structured session. */
        internal const val TWO_DAY_KM = 20.0

        /** Part 3: ...and this many consistent weeks. */
        internal const val TWO_DAY_WEEKS = 8

        /** 0.41: consistent weeks before the long run develops past the useful minimum. */
        internal const val SETTLED_WEEKS = 8

        /**
         * Part 3: a realistic run/walk suggestion that grows gently with the plan week (about one
         * more minute of running per fortnight), always optional. Original guidance, not NHS Couch
         * to 5K.
         */
        /** Part 3: the manual-baseline review threshold (owner-approved, unchanged). */
        internal const val MANUAL_REVIEW_DAYS = 21

        /**
         * Part 3: recovery after the race (coaching convention; individual needs vary). The plan
         * ends on race day; the next one starts from the runner's recovered, recorded running.
         */
        internal fun postRace(distance: RaceDistance): String =
            "After the race: " +
                when (distance) {
                    RaceDistance.MARATHON ->
                        "keep to rest, walking or short easy runs for about two weeks, and avoid hard sessions for about three."
                    RaceDistance.HALF_MARATHON ->
                        "keep to easy running for about a week, and avoid hard sessions for about ten days."
                    RaceDistance.TEN_K ->
                        "keep to easy running for about five days before any harder session."
                    RaceDistance.HYROX ->
                        "keep to easy running and leave the stations alone for about five days, and avoid hard sessions for about a week."
                    else -> "keep to easy running for a few days before any harder session."
                } +
                " Recovery varies from person to person; take longer if you are sore or tired. Set your next goal when you feel recovered, and your new plan starts from your recent running."

        /** Where a new runner's one longer session starts, walks included. */
        private const val FIRST_LONGER_MINUTES = 20

        /** The time a first 5 km may take: from the runner's own pace when known, 35 to 45. */
        internal fun beginnerRaceMinutes(easyPaceSecondsPerKm: Double?): Int =
            easyPaceSecondsPerKm?.let { (it * 5 / 60).toInt().coerceIn(35, 45) } ?: 40

        private fun weeksSince(r: ReturningRunner.Reentry): String =
            if (r.representativeWeeks == 1) "your one complete week of running since"
            else "your ${r.representativeWeeks} complete weeks of running since"

        internal fun runWalkGuidance(index: Int): String {
            val run = 1 + index / 2
            return if (run >= 8)
                "Run continuously at a conversational effort if it feels comfortable, alternating with walking as needed; walk breaks are always welcome."
            else
                "Alternate easy running and walking as needed: try about $run minute${if (run == 1) "" else "s"} of running, then 1–2 minutes of walking, and repeat. Conversational effort; continuous running is optional."
        }

        /**
         * Where a demoted long run can move within its week (Piece 1): only the week's scheduled,
         * available run days; at least two days from the previous demanding run and from the week's
         * quality session; and, using the scheduler's own soft recovery costs, away from hard
         * lower-body strength days and the day after them. Among equally suitable days the latest
         * is chosen. Returns null when no day leaves enough recovery.
         */
        internal fun relocatedLongDay(
            days: List<LocalDate>,
            quality: LocalDate?,
            previousDemanding: LocalDate?,
            hardLowerBody: Set<LocalDate>,
        ): LocalDate? {
            fun spaced(a: LocalDate?, b: LocalDate) = a == null || kotlin.math.abs(days(a, b)) >= 2
            return days
                .filter { it != quality && spaced(previousDemanding, it) && spaced(quality, it) }
                .minWithOrNull(
                    compareBy<LocalDate> {
                            (if (it in hardLowerBody) 90 else 0) +
                                (if (it.minusDays(1) in hardLowerBody) 120 else 0)
                        }
                        .thenByDescending { it.toEpochDay() }
                )
        }

        private fun days(from: LocalDate, to: LocalDate): Long = to.toEpochDay() - from.toEpochDay()

        private fun before(a: LocalDate, b: LocalDate): Boolean = a.toEpochDay() < b.toEpochDay()

        private fun after(a: LocalDate, b: LocalDate): Boolean = a.toEpochDay() > b.toEpochDay()

        private fun monday(day: LocalDate): LocalDate =
            day.minusDays((day.getDayOfWeek().getValue() - 1).toLong())

        private fun rounded(value: Double): Double = roundedNanos(value * 10) / 10.0

        private fun segment(
            kind: WorkoutSegment.Kind,
            duration: Duration,
            rpe: Double,
            guidance: String,
        ): WorkoutSegment = WorkoutSegment(kind, null, duration, null, null, null, rpe, guidance)

        @JvmStatic
        fun phaseAt(phases: List<TrainingPhase>, date: LocalDate): TrainingPhase.Kind =
            phases
                .firstOrNull { !before(date, it.startDate()) && !after(date, it.endDate()) }
                ?.kind() ?: TrainingPhase.Kind.FOUNDATION

        /**
         * 0.30 (PA26-011): the largest part of a week one long run may take. Common coaching
         * guidance is 25–30% on high-frequency plans and up to about half on three days; it is a
         * convention, not a physiological limit. Exceptions: two running days, and small weeks
         * (under 20 km), where half the week would be too short to be a useful long run.
         */
        internal fun longRunShareLimit(
            frequency: Int,
            distance: RaceDistance,
            weeklyKm: Double,
        ): Double =
            when {
                frequency <= 2 -> .7
                frequency == 3 && weeklyKm < 20 -> .6
                frequency == 3 ->
                    when (distance) {
                        RaceDistance.MARATHON -> .6
                        RaceDistance.HALF_MARATHON -> .55
                        else -> .5
                    }
                frequency == 4 -> if (distance == RaceDistance.MARATHON) .5 else .45
                else -> .45
            }

        /** PA26-026: the shortest race-specific block before the taper, when time allows. */
        internal fun raceSpecificMinimumDays(distance: RaceDistance): Int =
            when (distance) {
                RaceDistance.MARATHON -> 28
                RaceDistance.HALF_MARATHON -> 21
                RaceDistance.TEN_K,
                RaceDistance.HYROX,
                RaceDistance.FIVE_K -> 14
                RaceDistance.GENERAL_FITNESS -> 0
            }

        private fun phases(
            start: LocalDate,
            end: LocalDate,
            race: LocalDate?,
            taper: LocalDate,
            established: Boolean,
            weeks: Int,
            raceSpecificMinimum: Int = 0,
        ): List<TrainingPhase> {
            val result = mutableListOf<TrainingPhase>()
            // PA26-026: the race-specific block is reserved backwards from the taper, so a plan
            // regenerated mid-block (shorter horizon) keeps it rather than receiving only the days
            // left after endurance. It never takes more than 60% of the days before the taper.
            val reserved =
                if (race == null) 0L
                else min(raceSpecificMinimum.toLong(), (days(start, taper) * 6) / 10)
            var previous: TrainingPhase.Kind? = null
            var phaseStart = start
            val horizon = days(start, end) + 1
            var day = start
            val beyond = end.plusDays(1)
            while (!after(day, beyond)) {
                val index = days(start, day)
                val kind: TrainingPhase.Kind? =
                    if (after(day, end)) null
                    else if (race != null && day == race) TrainingPhase.Kind.RACE
                    else if (race != null && !before(day, taper)) TrainingPhase.Kind.TAPER
                    else if (race != null && horizon > 280) {
                        if (days(day, race) > 196) TrainingPhase.Kind.FOUNDATION
                        else if (days(day, race) > 140) TrainingPhase.Kind.ENDURANCE_DEVELOPMENT
                        else if (days(day, race) > 28) TrainingPhase.Kind.RACE_SPECIFIC
                        else TrainingPhase.Kind.PEAK
                    } else if (
                        index <
                            (if (established) {
                                if (weeks >= 20) horizon * .2 else 0.0
                            } else horizon * .3)
                    )
                        TrainingPhase.Kind.FOUNDATION
                    else {
                        val proportional =
                            if (race == null || index < horizon * .6)
                                TrainingPhase.Kind.ENDURANCE_DEVELOPMENT
                            else if (index < horizon * .85) TrainingPhase.Kind.RACE_SPECIFIC
                            else TrainingPhase.Kind.PEAK
                        // The reservation only turns endurance days into race-specific ones; the
                        // peak days before the taper keep their own phase.
                        if (
                            proportional == TrainingPhase.Kind.ENDURANCE_DEVELOPMENT &&
                                race != null &&
                                reserved > 0 &&
                                days(day, taper) <= reserved
                        )
                            TrainingPhase.Kind.RACE_SPECIFIC
                        else proportional
                    }
                if (kind != previous) {
                    if (previous != null)
                        result.add(
                            TrainingPhase(
                                previous,
                                phaseStart,
                                day.minusDays(1),
                                "Based on the ${maxOf(1, horizon / 7)} weeks you have and ${if (established) "your regular running" else "little recorded running"}. These dates can change as you train.",
                            )
                        )
                    phaseStart = day
                    previous = kind
                }
                day = day.plusDays(1)
            }
            return Immutable.copyList(result)
        }
    }

    private fun phaseName(phase: TrainingPhase.Kind): String =
        when (phase) {
            TrainingPhase.Kind.FOUNDATION -> "building your base"
            TrainingPhase.Kind.ENDURANCE_DEVELOPMENT -> "building endurance"
            TrainingPhase.Kind.RACE_SPECIFIC -> "training for your race"
            TrainingPhase.Kind.PEAK -> "your fullest training"
            TrainingPhase.Kind.TAPER -> "easing off before your race"
            TrainingPhase.Kind.RACE -> "race week"
        }
}
