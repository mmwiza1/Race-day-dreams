package org.racedaydreams.domain.coaching

import kotlin.math.floor
import kotlin.math.min
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*

/**
 * 0.30 (PA26-007): one programme for a season of races.
 *
 * The races that training builds towards ("key" races) each get a consecutive block; there is never
 * more than one programme. The first block comes from the existing generator unchanged. After a key
 * race, a block with enough time to recover, build and taper is generated again from a cautious
 * projection; a shorter one is a bridge: recovery, easy running, then freshness for the next race.
 * Other races are fitted into the block they fall in, with a short easing before them and the usual
 * post-race recovery after them whatever their priority. A season with one race gives exactly the
 * single-race programme.
 *
 * Spacing values are coaching practice and product policy, not physiological limits.
 */
object RaceSeasonPlanner {
    enum class Role {
        /** The programme builds towards this race. */
        KEY,
        /** Too close to the race before it for another build. */
        KEY_AFTER_RECOVERY,
        /** Fitted into the training for a later race. */
        WITHIN_TRAINING,
    }

    class SeasonPlan(val plan: TrainingPlan, val roles: Map<String, Role>)

    class Conflict(
        val earlier: SeasonRace,
        val later: SeasonRace,
        val days: Long,
        val headline: String,
        val tradeOff: String,
        val alternatives: List<String>,
        /** The later race falls inside the recovery from the earlier one. */
        val inRecovery: Boolean,
    )

    /** Usual whole preparation for a distance; a B race this far ahead gets its own build. */
    private fun fullBuildDays(distance: RaceDistance): Long =
        when (distance) {
            RaceDistance.MARATHON -> 112
            RaceDistance.HALF_MARATHON -> 84
            else -> 56
        }

    private fun taperDays(distance: RaceDistance): Long =
        when (distance) {
            RaceDistance.MARATHON -> 14
            RaceDistance.HALF_MARATHON -> 10
            else -> 7
        }

    private fun recoveryDays(distance: RaceDistance): Long =
        (PostRaceRecovery.window(distance)?.noHardDays ?: 0).toLong()

    /** Below this many days between two key races there is no room for another build. */
    fun bridgeLimitDays(earlier: RaceDistance, later: RaceDistance): Long =
        recoveryDays(earlier) + taperDays(later) + 21

    private fun ahead(season: RaceSeason, start: LocalDate) =
        season.ahead(start).filter { it.distance != RaceDistance.GENERAL_FITNESS }

    /** Decided from the last race backwards; a C race is only built for when nothing follows it. */
    private fun keyRaces(races: List<SeasonRace>): List<SeasonRace> {
        val keys = mutableListOf<SeasonRace>()
        for (race in races.asReversed()) {
            val next = keys.firstOrNull()
            val key =
                next == null ||
                    race.priority == RacePriority.A ||
                    race.priority == RacePriority.B &&
                        days(race.date, next.date) >=
                            recoveryDays(race.distance) + fullBuildDays(next.distance)
            if (key) keys.add(0, race)
        }
        return keys
    }

    /** The race the programme currently builds towards, or null without races ahead. */
    fun focus(season: RaceSeason, today: LocalDate): SeasonRace? =
        keyRaces(ahead(season, today)).firstOrNull()

    fun build(request: PlanRequest, season: RaceSeason): SeasonPlan {
        val start = request.startDate()
        val races = ahead(season, start)
        val generator = OriginalTrainingPlanGenerator()
        if (races.isEmpty()) return SeasonPlan(generator.generate(request), emptyMap())
        val keys = keyRaces(races)
        val roles = mutableMapOf<String, Role>()
        val prefs = request.profile().preferences()
        val blocks = mutableListOf<TrainingPlan>()
        var previous: SeasonRace? = null
        for (key in keys) {
            val profile = UserProfile(key.goal, prefs, request.profile().performanceEligible())
            val before = previous
            val block: TrainingPlan
            if (before == null) {
                block = generator.generate(request.copy(profile = profile))
                roles[key.id] = Role.KEY
            } else {
                val from = before.date.plusDays(1)
                val raced = PostRaceRecovery.CompletedRace(before.date, before.distance)
                if (days(before.date, key.date) <= bridgeLimitDays(before.distance, key.distance)) {
                    block = bridge(blocks, raced, key, prefs, request.unavailableDates())
                    roles[key.id] = Role.KEY_AFTER_RECOVERY
                } else {
                    block =
                        generator.generate(
                            projected(request, profile, blocks, from).copy(completedRace = raced)
                        )
                    roles[key.id] = Role.KEY
                }
            }
            blocks += block
            previous = key
        }
        val planId = blocks.first().id()
        var plan =
            if (blocks.size == 1) blocks.single()
            else
                TrainingPlan(
                    planId,
                    start,
                    blocks.last().endDate(),
                    blocks.flatMap { it.phases() },
                    blocks.flatMapIndexed { i, block ->
                        block.workouts().map {
                            if (i == 0 && it.category() != WorkoutCategory.RACE) it
                            else it.withId(workoutId(planId, it))
                        }
                    },
                )
        for (race in races) if (race.id !in roles) {
            plan = include(plan, race, prefs)
            roles[race.id] = Role.WITHIN_TRAINING
        }
        return SeasonPlan(
            if (races.size == 1) plan
            else
                describe(
                    steady(tidy(plan, prefs), request.baseline().weeklyDistanceKm() ?: 0.0),
                    races,
                    roles,
                ),
            roles,
        )
    }

    private fun workoutId(planId: String, w: PlannedWorkout) =
        if (w.category() == WorkoutCategory.RACE) "$planId:race:${w.date()}"
        else "$planId:${w.date()}"

    /**
     * The same programme with only its secondary races brought up to date, or null when a race it
     * builds towards has changed and the remaining training needs a rebuild. Everything else keeps
     * its place, so a small race never restarts a preparation.
     */
    fun adjust(
        plan: TrainingPlan,
        season: RaceSeason,
        prefs: TrainingPreferences,
        today: LocalDate,
        /** The first day whose session may still change. */
        editableFrom: LocalDate = today,
    ): TrainingPlan? {
        val races = ahead(season, today)
        val built =
            plan
                .phases()
                .filter {
                    it.kind() == TrainingPhase.Kind.RACE &&
                        it.startDate().toEpochDay() >= today.toEpochDay()
                }
                .map { it.startDate() }
        val keys = keyRaces(races)
        if (keys.map { it.date } != built || keys.any { !plan.hasRace(it) }) return null
        val kept =
            plan.workouts().filter { w ->
                w.category() != WorkoutCategory.RACE ||
                    w.date().toEpochDay() < today.toEpochDay() ||
                    races.any { it.isPlannedBy(w) }
            }
        val current = TrainingPlan(plan.id(), plan.startDate(), plan.endDate(), plan.phases(), kept)
        return races
            .filter { !current.hasRace(it) }
            .fold(current) { result, race ->
                onlyFrom(editableFrom, result, include(result, race, prefs))
            }
    }

    sealed interface Update {
        /** The programme already reflects every race. */
        data object None : Update

        /** Only the days around one or more smaller races, or after a hard one, change. */
        class Adjust(val plan: TrainingPlan) : Update

        /** A race the programme builds towards has changed. */
        data object Rebuild : Update
    }

    /** What the programme needs after the runner changed their races. Nothing is applied here. */
    fun update(
        version: PlanVersion,
        season: RaceSeason,
        today: LocalDate,
        editableFrom: LocalDate = today,
    ): Update {
        val goal = version.goalSnapshot().raceGoal()
        val focus = focus(season, today)
        if (
            focus != null &&
                goal.raceDate() == focus.date &&
                (goal.mode() != focus.goal.mode() || goal.targetTime() != focus.goal.targetTime())
        )
            return Update.Rebuild
        val prefs = version.goalSnapshot().preferences()
        val adjusted =
            adjust(version.plan(), season, prefs, today, editableFrom) ?: return Update.Rebuild
        val recovered =
            season.races
                .filter { it.effort == RaceEffort.VERY_HARD }
                .fold(adjusted) { plan, race ->
                    onlyFrom(editableFrom, plan, afterRace(plan, race))
                }
        return if (recovered.workouts() == version.plan().workouts()) Update.None
        else Update.Adjust(recovered)
    }

    /** Days already past keep their prescriptions. */
    private fun onlyFrom(today: LocalDate, before: TrainingPlan, after: TrainingPlan) =
        TrainingPlan(
            before.id(),
            before.startDate(),
            before.endDate(),
            before.phases(),
            before.workouts().filter { it.date().toEpochDay() < today.toEpochDay() } +
                after.workouts().filter { it.date().toEpochDay() >= today.toEpochDay() },
        )

    /** Whether the plan's races still ahead are exactly the season's. */
    fun matches(plan: TrainingPlan, season: RaceSeason, today: LocalDate): Boolean {
        val races = ahead(season, today)
        val planned =
            plan.workouts().filter {
                it.category() == WorkoutCategory.RACE &&
                    it.date().toEpochDay() >= today.toEpochDay()
            }
        return planned.size == races.size && races.all { plan.hasRace(it) }
    }

    private fun TrainingPlan.hasRace(race: SeasonRace) = workouts().any { race.isPlannedBy(it) }

    private fun SeasonRace.isPlannedBy(w: PlannedWorkout) =
        w.category() == WorkoutCategory.RACE &&
            w.date() == date &&
            w.distanceKm() == distance.kilometres()

    /**
     * A secondary race inside the training for a later one. It replaces a run rather than adding
     * one, takes the place of that week's long run, eases only the days before it, and is followed
     * by the same recovery as any race: low priority does not mean low effort.
     */
    fun include(plan: TrainingPlan, race: SeasonRace, prefs: TrainingPreferences): TrainingPlan {
        val raceDay = race.date.toEpochDay()
        val monday = raceDay - (race.date.getDayOfWeek().getValue() - 1)
        val easing = easingDays(race)
        val kept =
            plan
                .workouts()
                .filter {
                    val day = it.date().toEpochDay()
                    it.category() == WorkoutCategory.RACE ||
                        day != raceDay &&
                            !(it.category() == WorkoutCategory.LONG_RUN &&
                                day in monday..monday + 6)
                }
                .toMutableList()
        // The race is one of the week's runs; the closest ordinary run makes room for it.
        while (kept.count { it.date().toEpochDay() in monday..monday + 6 } >= prefs.runsPerWeek()) {
            val out =
                kept
                    .filter {
                        it.date().toEpochDay() in monday..monday + 6 &&
                            it.category() != WorkoutCategory.RACE
                    }
                    .minByOrNull { kotlin.math.abs(it.date().toEpochDay() - raceDay) } ?: break
            kept.remove(out)
        }
        val label = "${race.priority.name} race (${race.distance.label()})"
        val changed =
            kept.map { w ->
                val before = raceDay - w.date().toEpochDay()
                when {
                    w.category() == WorkoutCategory.RACE || before !in 1..6 -> w
                    before <= easing ->
                        eased(
                            w,
                            if (w.category() == WorkoutCategory.LONG_RUN) .5
                            else if (before == 1L) .6 else .8,
                            "Kept easy: your $label is ${inDays(before)}.",
                        )
                    w.category() == WorkoutCategory.LONG_RUN ->
                        shorter(w, .7, "Shorter than usual: your $label is ${inDays(before)}.")
                    else -> w
                }
            }
        val all =
            (withinUsualWeek(plan, changed, race, monday) + raceWorkout(plan.id(), race)).sortedBy {
                it.date().toEpochDay()
            }
        return PostRaceRecovery.apply(
            TrainingPlan(plan.id(), plan.startDate(), plan.endDate(), plan.phases(), all),
            PostRaceRecovery.CompletedRace(race.date, race.distance),
        )
    }

    /**
     * The race is part of its week's running. When it would make the week bigger than any of the
     * four training weeks before it, which happens to runners with fewer kilometres, that week has
     * no hard session and its runs shorten, to 60% at the least.
     */
    private fun withinUsualWeek(
        plan: TrainingPlan,
        workouts: List<PlannedWorkout>,
        race: SeasonRace,
        monday: Long,
    ): List<PlannedWorkout> {
        fun PlannedWorkout.inWeek(from: Long) =
            category() != WorkoutCategory.RACE && date().toEpochDay() in from..from + 6
        val most =
            (1L..4L).maxOf { back ->
                plan
                    .workouts()
                    .filter { it.inWeek(monday - 7 * back) }
                    .sumOf { it.distanceKm() ?: 0.0 }
            }
        val training = workouts.filter { it.inWeek(monday) }.sumOf { it.distanceKm() ?: 0.0 }
        val over = training + race.distance.kilometres() - most
        if (most <= 0 || training <= 0 || over <= 0) return workouts
        val factor = maxOf(.6, (training - over) / training)
        return workouts.map { w ->
            if (!w.inWeek(monday) || w.date().toEpochDay() > race.date.toEpochDay()) w
            else
                eased(
                    w,
                    factor,
                    "Easy and shorter: the race itself is most of this week's running.",
                )
        }
    }

    /** Rest straight after each race, and never more runs in a week than the runner allows. */
    private fun tidy(plan: TrainingPlan, prefs: TrainingPreferences): TrainingPlan {
        val races = plan.workouts().filter { it.category() == WorkoutCategory.RACE }
        val kept =
            plan
                .workouts()
                .filter { w ->
                    w.category() == WorkoutCategory.RACE ||
                        races.none { days(it.date(), w.date()) in 1..restDays(it.distanceKm()!!) }
                }
                .toMutableList()
        for (race in races) {
            val monday = race.date().toEpochDay() - (race.date().getDayOfWeek().getValue() - 1)
            while (
                kept.count { it.date().toEpochDay() in monday..monday + 6 } > prefs.runsPerWeek()
            ) {
                val out =
                    kept.lastOrNull {
                        it.date().toEpochDay() in monday..monday + 6 &&
                            it.category() != WorkoutCategory.RACE
                    } ?: break
                kept.remove(out)
            }
        }
        return TrainingPlan(plan.id(), plan.startDate(), plan.endDate(), plan.phases(), kept)
    }

    /**
     * 0.37 (COACH-02): in the four weeks after a race, running returns in steps from what the
     * recovery weeks held. A week rises by at most a fifth of the busiest week before the race,
     * never passes that week, and stays clearly under it when another race is two weeks away.
     * Coaching judgement: no study gives a safe rate. Quality sessions keep their content; easy and
     * long runs shorten.
     */
    private fun steady(plan: TrainingPlan, usualKm: Double): TrainingPlan {
        val races =
            plan
                .workouts()
                .filter { it.category() == WorkoutCategory.RACE }
                .map { it.date().toEpochDay() }
                .sorted()
        fun monday(day: LocalDate) = day.toEpochDay() - (day.getDayOfWeek().getValue() - 1)
        val weeks =
            plan
                .workouts()
                .filter { it.category() != WorkoutCategory.RACE }
                .groupBy { monday(it.date()) }
                .toList()
                .sortedBy { it.first }
                .associate { it.first to it.second.toMutableList() }
        fun km(week: Long) = weeks[week]?.sumOf { it.distanceKm() ?: 0.0 } ?: 0.0
        for ((week, workouts) in weeks) {
            val last = races.lastOrNull { it < week } ?: continue
            if (week - last > 28) continue
            val busiest =
                maxOf(usualKm, weeks.keys.filter { it <= last }.maxOfOrNull { km(it) } ?: 0.0)
            val planned = km(week)
            if (busiest <= 0 || planned <= 0) continue
            val near = races.any { it - week in 7..14 }
            val most =
                minOf(
                    busiest * if (near) .85 else 1.0,
                    maxOf(km(week - 7), busiest * .4) + busiest * .2,
                )
            if (planned <= most + .05) continue
            fun flexible(w: PlannedWorkout) =
                w.category() == WorkoutCategory.LONG_RUN || w.category() == WorkoutCategory.EASY_RUN
            val room = workouts.filter { flexible(it) }.sumOf { it.distanceKm() ?: 0.0 }
            if (room <= 0) continue
            val factor = maxOf(.6, (room - (planned - most)) / room)
            for ((i, w) in workouts.withIndex()) if (flexible(w))
                workouts[i] =
                    shorter(
                        w,
                        factor,
                        "Shorter for now: your running returns in steps after your race.",
                    )
        }
        return TrainingPlan(
            plan.id(),
            plan.startDate(),
            plan.endDate(),
            plan.phases(),
            (weeks.values.flatten() +
                    plan.workouts().filter { it.category() == WorkoutCategory.RACE })
                .sortedBy { it.date().toEpochDay() },
        )
    }

    private fun restDays(km: Double) = if (km > 10) 2L else 1L

    /** Extra recovery after a race that was harder than expected. Only ever eases the plan. */
    fun afterRace(plan: TrainingPlan, race: SeasonRace): TrainingPlan =
        if (race.state != RaceState.COMPLETED) plan
        else
            PostRaceRecovery.apply(
                plan,
                PostRaceRecovery.CompletedRace(race.date, race.distance, race.effort),
            )

    /** Days before a secondary race with easier training; strength before a B race uses it too. */
    fun easingDays(race: SeasonRace): Long =
        when {
            race.priority == RacePriority.C -> 2
            race.distance == RaceDistance.MARATHON -> 7
            race.distance == RaceDistance.HALF_MARATHON -> 4
            else -> 3
        }

    private fun inDays(days: Long) = if (days == 1L) "the next day" else "$days days later"

    private fun raceWorkout(planId: String, race: SeasonRace): PlannedWorkout =
        PlannedWorkout(
            "$planId:race:${race.date}",
            race.date,
            WorkoutCategory.RACE,
            race.distance.kilometres(),
            null,
            listOf(
                WorkoutSegment(
                    WorkoutSegment.Kind.RUN,
                    race.distance.kilometres(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    "Your race. Adjust effort to conditions and how you feel.",
                )
            ),
            OriginalTrainingPlanGenerator.postRace(race.distance),
        )

    /** Each race says what it is in the season, so the reason for its training is visible. */
    private fun describe(
        plan: TrainingPlan,
        races: List<SeasonRace>,
        roles: Map<String, Role>,
    ): TrainingPlan {
        val byDate = races.associateBy { it.date }
        return TrainingPlan(
            plan.id(),
            plan.startDate(),
            plan.endDate(),
            plan.phases(),
            plan.workouts().map { w ->
                val race = byDate[w.date()]
                if (w.category() != WorkoutCategory.RACE || race == null) w
                else
                    w.withNote(
                        when (roles[race.id]) {
                            Role.WITHIN_TRAINING ->
                                "This ${race.priority.name} race is part of the training for a later race: a few easier days before it, then recovery. "
                            Role.KEY_AFTER_RECOVERY ->
                                "This race follows closely on another, so the days between are for recovery and staying fresh, not a new build. "
                            else -> "Your programme builds towards this race. "
                        } + OriginalTrainingPlanGenerator.postRace(race.distance)
                    )
            },
        )
    }

    // ---- Between key races ----

    private class Level(
        val weeklyKm: Double,
        val longKm: Double,
        val easyKm: Double,
        val easySeconds: Long,
        val runs: Int,
        val weekdays: Set<DayOfWeek>,
    )

    /** The level planned in the five weeks before the last taper of the season so far. */
    private fun level(blocks: List<TrainingPlan>): Level {
        val block = blocks.last { b -> b.workouts().any { it.category() != WorkoutCategory.RACE } }
        val end = block.endDate().toEpochDay()
        val runs = block.workouts().filter { it.category() != WorkoutCategory.RACE }
        val weeks =
            runs.groupBy { it.date().toEpochDay() - (it.date().getDayOfWeek().getValue() - 1) }
        val recent = weeks.filterKeys { it in end - 56..end }
        val busiest =
            recent.values.maxBy { w -> w.sumOf { it.distanceKm() ?: seconds(it) / 360.0 } }
        val easy = busiest.filter { it.category() != WorkoutCategory.LONG_RUN }.ifEmpty { busiest }
        return Level(
            busiest.sumOf { it.distanceKm() ?: 0.0 },
            busiest.maxOf { it.distanceKm() ?: 0.0 },
            easy.map { it.distanceKm() ?: 0.0 }.average(),
            easy.map { seconds(it) }.average().toLong(),
            busiest.size,
            busiest.map { it.date().getDayOfWeek() }.toSet(),
        )
    }

    private fun seconds(w: PlannedWorkout) = w.duration()?.getSeconds() ?: 0L

    /** The next build starts from about 85% of the level planned before the previous race. */
    private fun projected(
        request: PlanRequest,
        profile: UserProfile,
        blocks: List<TrainingPlan>,
        from: LocalDate,
    ): PlanRequest {
        val weeks = ((from.toEpochDay() - request.startDate().toEpochDay()) / 7).toInt()
        val level = level(blocks)
        val old = request.baseline()
        val at = Instants.ofEpochSecond(from.toEpochDay() * 86400)
        val km = tenth(level.weeklyKm * .85)
        val baseline =
            if (level.weeklyKm <= 0) old
            else
                old.copy(
                    weeklyDistanceKm = km,
                    runsPerWeek = level.runs.toDouble(),
                    longestRunKm = tenth(level.longKm * .85),
                    consistentWeeks = maxOf(old.consistentWeeks() ?: 0, min(weeks, 12)),
                    provenance =
                        old.provenance() +
                            (RunnerBaseline.WEEKLY_DISTANCE to BaselineProvenance.MANUAL),
                    weeklyHistory = emptyList(),
                    gaps = emptyList(),
                    windowEnd = if (at.isAfter(old.windowEnd())) at else old.windowEnd(),
                    lastActivityAt = null,
                    manualRecordedAt = at,
                )
        return request.copy(
            profile = profile,
            baseline = baseline,
            startDate = from,
            strengthSessions = emptyList(),
            recentLongestKm = tenth(level.longKm * .85).takeIf { it > 0 },
            seasonWeeks = weeks,
        )
    }

    /** Recovery, then easy maintenance, then freshness. No structure and no growing long run. */
    private fun bridge(
        blocks: List<TrainingPlan>,
        raced: PostRaceRecovery.CompletedRace,
        next: SeasonRace,
        prefs: TrainingPreferences,
        unavailable: Set<LocalDate>,
    ): TrainingPlan {
        val level = level(blocks)
        val from = raced.date.plusDays(1)
        val window = PostRaceRecovery.window(raced)!!
        val planId = blocks.first().id()
        val nextDay = next.date.toEpochDay()
        val easing = min(taperDays(next.distance), 7L)
        val longDay = prefs.longRunDay()
        val workouts = mutableListOf<PlannedWorkout>()
        var strides = false
        var day = from
        while (day.toEpochDay() < nextDay) {
            val since = day.toEpochDay() - raced.date.toEpochDay()
            val left = nextDay - day.toEpochDay()
            // Rest the day after a race of any length and the day before the next one.
            val rest =
                since <= restDays(raced.distance.kilometres()) ||
                    left == 1L ||
                    day in unavailable ||
                    day.getDayOfWeek() !in level.weekdays
            if (!rest) {
                val long =
                    level.longKm > 0 &&
                        since > window.easyOnlyDays &&
                        left > easing &&
                        day.getDayOfWeek() == longDay
                val factor =
                    when {
                        long -> .6
                        left <= easing -> .6
                        since <= window.easyOnlyDays -> .6
                        since <= window.noHardDays -> .8
                        else -> .9
                    }
                val sharpen =
                    !long &&
                        !strides &&
                        level.easyKm >= 5 &&
                        since > window.noHardDays &&
                        left in 3..easing
                strides = strides || sharpen
                val cap = if (since <= window.easyOnlyDays) window.easyCapKm else window.longCapKm
                val km =
                    if (level.easyKm <= 0) null
                    else tenth(min(cap, (if (long) level.longKm else level.easyKm) * factor))
                val time =
                    if (km != null) null
                    else
                        Durations.ofSeconds(
                            (level.easySeconds * factor).toLong().coerceAtLeast(600)
                        )
                workouts +=
                    PlannedWorkout(
                        "$planId:$day",
                        day,
                        if (long) WorkoutCategory.LONG_RUN else WorkoutCategory.EASY_RUN,
                        km,
                        time,
                        if (sharpen && km != null) QualityWorkouts.strides(km)
                        else listOf(easySegment(km, time)),
                        when {
                            since <= window.noHardDays ->
                                "Recovery after your ${raced.distance.label()}. Skip or shorten it if you are still sore."
                            left <= easing ->
                                "Staying fresh for your next race, ${inDays(left)}. Nothing here needs to feel hard."
                            else ->
                                "Easy running between two close races. There is not enough time for another build, so this keeps the fitness you have."
                        },
                    )
            }
            day = day.plusDays(1)
        }
        val phases = mutableListOf<TrainingPhase>()
        val taperFrom = maxOf(from.toEpochDay(), nextDay - easing)
        val gap = nextDay - from.toEpochDay()
        if (taperFrom > from.toEpochDay())
            phases +=
                TrainingPhase(
                    TrainingPhase.Kind.FOUNDATION,
                    from,
                    from.plusDays(taperFrom - from.toEpochDay() - 1),
                    "Recovery and easy running between two close races.",
                )
        if (gap > 0)
            phases +=
                TrainingPhase(
                    TrainingPhase.Kind.TAPER,
                    from.plusDays(taperFrom - from.toEpochDay()),
                    next.date.minusDays(1),
                    "Staying fresh for the next race.",
                )
        phases += TrainingPhase(TrainingPhase.Kind.RACE, next.date, next.date, "Race day.")
        return TrainingPlan(planId, from, next.date, phases, workouts + raceWorkout(planId, next))
    }

    // ---- Conflicts ----

    /** Close pairs, in plain words. Nothing is moved, downgraded or removed. */
    fun conflicts(season: RaceSeason, today: LocalDate): List<Conflict> =
        ahead(season, today).zipWithNext().mapNotNull { (a, b) -> conflict(a, b) }

    private fun conflict(a: SeasonRace, b: SeasonRace): Conflict? {
        val gap = days(a.date, b.date)
        val recovery = recoveryDays(a.distance)
        val room = bridgeLimitDays(a.distance, b.distance)
        val bothMain = a.priority == RacePriority.A && b.priority == RacePriority.A
        val between = "$gap ${if (gap == 1L) "day" else "days"}"
        val headline: String
        val tradeOff: String
        when {
            gap <= recovery -> {
                headline = "${b.title} falls in the recovery from ${a.title}"
                tradeOff =
                    "There are $between between them. After a ${a.distance.label()} we usually plan about $recovery days without hard running, so you may start ${b.title} tired."
            }
            a.priority == RacePriority.A && b.priority != RacePriority.C && gap <= room -> {
                headline =
                    if (bothMain) "Two main goals close together"
                    else "No time for another build before ${b.title}"
                tradeOff =
                    "There are $between between ${a.title} and ${b.title}. That allows recovery and easy running, but not a second build, so ${b.title} relies on the fitness from ${a.title}."
            }
            b.priority == RacePriority.A && gap <= taperDays(b.distance) -> {
                headline = "${a.title} falls in the taper for ${b.title}"
                tradeOff =
                    "There are $between between them. Racing hard here can leave you less fresh for ${b.title}."
            }
            else -> return null
        }
        val alternatives = buildList {
            add("Keep both, and run one of them at an easy effort.")
            if (bothMain) add("Make one of them a B race, so the programme protects the other.")
            else if (a.priority != RacePriority.C && b.priority == RacePriority.A)
                add("Treat ${a.title} as a C race and run it as training.")
            add("Choose a different date or distance for one of them.")
        }
        return Conflict(a, b, gap, headline, tradeOff, alternatives, gap <= recovery)
    }

    // ---- Helpers ----

    private fun PlannedWorkout.withId(id: String) =
        PlannedWorkout(id, date(), category(), distanceKm(), duration(), segments(), note())

    private fun PlannedWorkout.withNote(note: String) =
        PlannedWorkout(id(), date(), category(), distanceKm(), duration(), segments(), note)

    private fun easySegment(km: Double?, time: Duration?) =
        WorkoutSegment(
            WorkoutSegment.Kind.RUN,
            km,
            time,
            null,
            null,
            null,
            3.0,
            "Easy, conversational effort.",
        )

    private fun eased(w: PlannedWorkout, factor: Double, note: String): PlannedWorkout {
        val km = w.distanceKm()?.let { tenth(it * factor) }
        val time = w.duration()?.let { Durations.ofSeconds((it.getSeconds() * factor).toLong()) }
        return PlannedWorkout(
            w.id(),
            w.date(),
            WorkoutCategory.EASY_RUN,
            km,
            time,
            listOf(easySegment(km, time)),
            note,
        )
    }

    private fun shorter(w: PlannedWorkout, factor: Double, note: String): PlannedWorkout {
        val e = eased(w, factor, note)
        return PlannedWorkout(
            e.id(),
            e.date(),
            w.category(),
            e.distanceKm(),
            e.duration(),
            e.segments(),
            note,
        )
    }

    private fun tenth(value: Double) = floor(value * 10 + 1e-6) / 10

    private fun days(from: LocalDate, to: LocalDate): Long = to.toEpochDay() - from.toEpochDay()
}
