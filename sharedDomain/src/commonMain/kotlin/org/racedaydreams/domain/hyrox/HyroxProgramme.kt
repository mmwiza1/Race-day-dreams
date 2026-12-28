package org.racedaydreams.domain.hyrox

import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * What the recorded training says the athlete needs most. It takes at least two results; one bad
 * day never decides it, and with little evidence the plan stays balanced.
 */
enum class HyroxEmphasis(val label: String, val advice: String) {
    BALANCED("Balanced", "Running and strength share the week as usual."),
    STRENGTH(
        "Strength first",
        "You run regularly but have few recent gym sessions, so an extra day stays strength.",
    ),
    RUNNING(
        "Running first",
        "Your gym training is regular but you run little, so more of the station work includes runs. An extra easy run would help most.",
    ),
    RETURNING(
        "Building back",
        "You trained before and have had a break, so work starts below your old results.",
    );

    companion object {
        fun of(
            sessions: List<StrengthSession>,
            weeklyKm: Double?,
            today: LocalDate,
        ): HyroxEmphasis {
            val ages =
                sessions
                    .distinctBy { it.id() }
                    .map {
                        today.toEpochDay() -
                            CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay()
                    }
                    .filter { it >= 0 }
            val recent = ages.count { it <= 56 }
            return when {
                ages.isNotEmpty() && ages.min() > 28 && ages.size >= 4 -> RETURNING
                weeklyKm != null && weeklyKm >= 20 && recent < 4 -> STRENGTH
                weeklyKm != null && weeklyKm < 15 && recent >= 8 -> RUNNING
                else -> BALANCED
            }
        }
    }
}

/**
 * 0.35: turns chosen gym days of a strength programme preview into HYROX work. Runs stay in the
 * running programme. Goal lifts, finished or open workouts, workouts the athlete changed and the
 * day before demanding running are left alone; see 19A §4 to §7.
 */
object HyroxProgramme {
    data class Inputs(
        val now: Instant,
        val today: LocalDate,
        val history: List<StrengthSession> = emptyList(),
        val weeklyKm: Double? = null,
        val goalLifts: Set<String> = emptySet(),
        val demandingRuns: Set<LocalDate> = emptySet(),
        val climbs: Set<LocalDate> = emptySet(),
        val otherRaces: Set<LocalDate> = emptySet(),
        val protectedIds: Set<String> = emptySet(),
        val excluded: Set<String> = emptySet(),
        /** The athlete says they are tired, or readings suggest an easier day. Advice only. */
        val ease: Boolean = false,
        /** Easy days after a finished race end on this day. */
        val recoverUntil: LocalDate? = null,
    )

    data class Result(
        val programme: StrengthProgramme,
        val added: Int,
        val updated: Int,
        /** Workouts the athlete had changed, which stay theirs. */
        val kept: Int,
        val emphasis: HyroxEmphasis,
        val notes: List<String>,
        /** Ordinary strength workouts with fewer sets because of the race. */
        val eased: Int = 0,
    )

    /** Full weeks of station work before running joins it in the general phase. */
    private const val EARLY_RUNS = 6L

    /** Station or mixed days wanted in a week with [days] gym days, hardest last. */
    internal fun wanted(
        phase: HyroxPhase,
        days: Int,
        emphasis: HyroxEmphasis,
    ): List<HyroxSessions.Kind> {
        val stations = HyroxSessions.Kind.STATIONS
        val mixed = HyroxSessions.Kind.MIXED
        val usual =
            when (phase) {
                HyroxPhase.GENERAL -> listOf(stations)
                HyroxPhase.BUILD -> if (days >= 4) listOf(stations, mixed) else listOf(mixed)
                HyroxPhase.SPECIFIC -> if (days >= 3) listOf(stations, mixed) else listOf(mixed)
                HyroxPhase.TAPER -> listOf(mixed)
            }
        return when {
            emphasis == HyroxEmphasis.STRENGTH && usual.size > 1 && phase != HyroxPhase.SPECIFIC ->
                usual.takeLast(1)
            emphasis == HyroxEmphasis.RUNNING && phase == HyroxPhase.GENERAL && days >= 3 ->
                listOf(mixed)
            else -> usual
        }
    }

    /**
     * Completed runs-and-stations work of the last four weeks, as a step of the plan's own ladder.
     */
    internal fun runLevel(history: List<StrengthSession>, today: LocalDate): Int? {
        val rows =
            history
                .filter {
                    today.toEpochDay() -
                        CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay() in 0..28
                }
                .sortedByDescending { it.startedAt().getEpochSecond() }
                .flatMap { session ->
                    session
                        .blocks()
                        .filter { it.block.purpose == WorkoutBlock.Purpose.RUN_AND_STATIONS }
                        .map { session to it }
                }
        val (session, last) = rows.firstOrNull() ?: return null
        val metres =
            last.stations.firstOrNull { RunSegment.matches(it.exercise().id()) }?.target()?.metres()
                ?: return null
        val rounds = last.rounds ?: last.block.rounds ?: return null
        val level =
            HyroxSessions.runLevels
                .indexOfLast { (r, m) -> r <= rounds && m <= metres }
                .coerceAtLeast(0)
        val good = last.outcome == BlockOutcome.COMPLETED && (session.rpe() ?: 0.0) < 9
        return if (good) minOf(level + 1, HyroxSessions.runLevels.lastIndex) else level
    }

    /** The last two station workouts were both too hard or left unfinished. */
    internal fun struggling(history: List<StrengthSession>, today: LocalDate): Boolean {
        val last =
            history
                .filter { session ->
                    session.blocks().any { it.block.purpose.hyrox } &&
                        today.toEpochDay() -
                            CalendarDates.atOffset(session.startedAt(), session.offset())
                                .toEpochDay() in 0..21
                }
                .sortedByDescending { it.startedAt().getEpochSecond() }
                .take(2)
        return last.size == 2 &&
            last.all { session ->
                (session.rpe() ?: 0.0) >= 9 ||
                    session.blocks().any {
                        it.block.purpose.hyrox && it.outcome != BlockOutcome.COMPLETED
                    }
            }
    }

    /**
     * Why the accepted plan no longer fits, in the athlete's words; empty when it still does. It
     * only informs: the plan changes when the athlete reviews and accepts an update.
     */
    fun reasons(programme: StrengthProgramme, race: SeasonRace, inputs: Inputs): List<String> {
        val details = race.hyrox ?: return emptyList()
        if (!race.isAhead(inputs.today)) return emptyList()
        val today = inputs.today.toEpochDay()
        val ours = programme.workouts().filter { it.definition().isHyrox }
        val ahead =
            ours.filter { it.date().toEpochDay() >= today && it.id() !in inputs.protectedIds }
        if (ours.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        if (
            ahead.any {
                it.date().toEpochDay() >= race.date.toEpochDay() ||
                    it.notes()
                        ?.startsWith(
                            HyroxPhases.on(
                                    it.date(),
                                    programme.start(),
                                    race.date,
                                    details.beginner,
                                    race.priority,
                                )
                                ?.label ?: "-"
                        ) == false && HyroxSessions.untouched(it.definition())
            }
        )
            out += "Your race date or experience has changed since the plan was made."
        if (
            ahead.any { workout ->
                workout.definition().slots().any {
                    val station = HyroxStation.of(it.exercise().id())
                    station != null && station !in details.equipment
                }
            }
        )
            out += "Some planned stations use equipment you no longer have."
        val missed =
            ours.count {
                today - it.date().toEpochDay() in 1..14 && it.id() !in inputs.protectedIds
            }
        if (missed >= 2)
            out +=
                "You missed $missed station workouts in the last two weeks, so the next steps may be too large."
        if (struggling(inputs.history, inputs.today))
            out += "Your last two station workouts were very hard or unfinished."
        val states = HyroxAssessment.of(details, inputs.history, inputs.today)
        val better =
            ahead
                .take(4)
                .flatMap { it.definition().slots() }
                .mapNotNull { slot ->
                    val station = HyroxStation.of(slot.exercise().id()) ?: return@mapNotNull null
                    val target = slot.target() ?: return@mapNotNull null
                    val planned =
                        target.metres()
                            ?: target.minimumReps()?.toDouble()
                            ?: return@mapNotNull null
                    val done = states.first { it.station == station }.efforts
                    // Two workouts beyond the plan, never one good day.
                    station.takeIf {
                        done
                            .filter { (it.work ?: 0.0) > planned }
                            .map { it.workoutId }
                            .distinct()
                            .size >= 2 &&
                            planned * target.sets() <
                                HyroxDose.ladder(station).last() *
                                    HyroxDose.most(station, details.beginner) / 2
                    }
                }
                .distinct()
        if (better.isNotEmpty())
            out +=
                "Your results are ahead of the plan at ${HyroxFeasibility.list(better.map { it.label.lowercase().replace("skierg", "SkiErg") })}."
        return out
    }

    /**
     * A station the athlete said they have is part of their equipment, even when the programme was
     * made without naming it.
     */
    private fun withStations(
        settings: StrengthProgramme.Settings,
        details: HyroxRace,
    ): StrengthProgramme.Settings {
        val all = settings.equipment().toMutableSet()
        for (station in details.equipment) {
            val needs = ExerciseMetadataCatalog.find(station.exerciseId)?.equipment() ?: continue
            if (!needs.availableWith(all)) all += needs.alternatives().minBy { (it - all).size }
        }
        return if (all == settings.equipment()) settings
        else
            StrengthProgramme.Settings(
                settings.goal(),
                settings.priority(),
                settings.experience(),
                settings.days(),
                settings.frequency(),
                settings.sessionMinutes(),
                all,
            )
    }

    fun apply(programme: StrengthProgramme, race: SeasonRace, inputs: Inputs): Result {
        val details = requireNotNull(race.hyrox) { "Choose a HYROX race." }
        require(race.isAhead(inputs.today)) { "This race is not ahead of you." }
        val settings = withStations(programme.settings(), details)
        val start = programme.start()
        val states = HyroxAssessment.of(details, inputs.history, inputs.today)
        val emphasis = HyroxEmphasis.of(inputs.history, inputs.weeklyKm, inputs.today)
        val struggling = struggling(inputs.history, inputs.today)
        val runLevel = runLevel(inputs.history, inputs.today)
        val first = needs(states)
        // Days that already hold hard work; one mixed workout is one hard day.
        val hard = inputs.demandingRuns.toMutableSet()
        var added = 0
        var updated = 0
        var kept = 0
        var blocked = 0
        var besideRace = 0
        var eased = 0
        var turn = 0
        var parts = 0
        var training = false
        var simulatedOn: LocalDate? = null
        val lastTurn = mutableMapOf<HyroxStation, Int>()
        // The turns go on from the workouts already done, so an update never starts them again.
        inputs.history
            .distinctBy { it.id() }
            .filter { session ->
                inputs.today.toEpochDay() -
                    CalendarDates.atOffset(session.startedAt(), session.offset()).toEpochDay() in
                    0..42
            }
            .sortedBy { it.startedAt().getEpochSecond() }
            .forEach { session ->
                val done = session.blocks().filter { it.block.purpose.hyrox }
                if (done.isEmpty()) return@forEach
                val day = CalendarDates.atOffset(session.startedAt(), session.offset())
                if (inputs.today.toEpochDay() - day.toEpochDay() <= 14) training = true
                if (done.any { it.block.purpose == WorkoutBlock.Purpose.PART_SIMULATION }) parts++
                if (done.any { it.block.purpose == WorkoutBlock.Purpose.FULL_SIMULATION })
                    simulatedOn = day
                done
                    .flatMap { it.stations }
                    .flatMap { HyroxSessions.trained(it.exercise().id()) }
                    .forEach { lastTurn[it] = turn }
                turn++
            }
        var simulated =
            inputs.history.any { session ->
                session.blocks().any { it.block.purpose == WorkoutBlock.Purpose.FULL_SIMULATION } &&
                    race.date.toEpochDay() -
                        CalendarDates.atOffset(session.startedAt(), session.offset())
                            .toEpochDay() <= 60
            }
        val equipment = settings.equipment()

        fun open(workout: StrengthProgramme.Workout) =
            workout.id() !in inputs.protectedIds &&
                workout.date().toEpochDay() >= inputs.today.toEpochDay() &&
                workout.date().toEpochDay() >= programme.effectiveFrom().toEpochDay() &&
                workout.date().toEpochDay() < race.date.toEpochDay()

        val blocks =
            programme.blocks().map { block ->
                val weeks =
                    block.workouts().groupBy { (it.date().toEpochDay() - start.toEpochDay()) / 7 }
                val changed = mutableMapOf<String, StrengthProgramme.Workout>()
                for ((week, workouts) in weeks.entries.sortedBy { it.key }) {
                    val days = workouts.sortedBy { it.date().toEpochDay() }
                    val anchor =
                        days.firstOrNull { it.date().toEpochDay() < race.date.toEpochDay() }
                            ?: continue
                    val phase =
                        HyroxPhases.on(
                            anchor.date(),
                            start,
                            race.date,
                            details.beginner,
                            race.priority,
                        ) ?: continue
                    val existing = days.filter { it.definition().isHyrox }
                    val mine =
                        existing.filter { open(it) && HyroxSessions.untouched(it.definition()) }
                    kept += existing.count { open(it) && it !in mine }
                    val frequency = days.size
                    val usual = wanted(phase, frequency, emphasis)
                    // 0.37 (COACH-04): in a long preparation, running between stations starts early
                    // and every other week, so it can grow in small steps.
                    val early =
                        phase == HyroxPhase.GENERAL &&
                            week >= EARLY_RUNS &&
                            week % 2 == 0L &&
                            usual == listOf(HyroxSessions.Kind.STATIONS)
                    val kinds = if (early) listOf(HyroxSessions.Kind.MIXED) else usual
                    val need = (kinds.size - (existing.size - mine.size)).coerceAtLeast(0)
                    fun goals(workout: StrengthProgramme.Workout) =
                        workout.definition().slots().any {
                            it.exercise().id() in inputs.goalLifts && !it.id().startsWith("hyrox-")
                        }
                    // Days without a goal lift first. Where every day has one, the lifts stay in
                    // front and a shorter station part follows.
                    val fresh =
                        days
                            .filter { workout ->
                                open(workout) &&
                                    workout.definition().structure() == null &&
                                    clear(workout.date(), hard, inputs)
                            }
                            .sortedWith(
                                compareBy<StrengthProgramme.Workout> { goals(it) }
                                    .thenByDescending { it.date().toEpochDay() }
                            )
                            .let { rows ->
                                if (
                                    existing.isNotEmpty() ||
                                        frequency > 1 && rows.any { !goals(it) }
                                )
                                    rows.filter { !goals(it) }
                                else rows.take(1)
                            }
                    // At least one ordinary strength day stays when there is more than one gym day.
                    val room = maxOf(0, frequency - existing.size - if (frequency > 1) 1 else 0)
                    val chosen =
                        (mine + fresh.take(minOf(room, maxOf(0, need - mine.size)))).sortedBy {
                            it.date().toEpochDay()
                        }
                    if (chosen.isEmpty() && need > 0 && existing.isEmpty())
                        if (
                            days.any { workout ->
                                inputs.otherRaces.any {
                                    it.toEpochDay() - workout.date().toEpochDay() in -7..2
                                }
                            }
                        )
                            besideRace++
                        else blocked++
                    val planned =
                        ((anchor.date().toEpochDay() -
                                maxOf(inputs.today.toEpochDay(), start.toEpochDay())) / 7)
                            .coerceAtLeast(0)
                            .toInt()
                    // Every fourth week, and a programme's own recovery block, is lighter.
                    val lighter =
                        week % 4 == 3L ||
                            block.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT
                    chosen.forEachIndexed { index, workout ->
                        val before = race.date.toEpochDay() - workout.date().toEpochDay()
                        val nearRace =
                            inputs.otherRaces.any {
                                it.toEpochDay() - workout.date().toEpochDay() in -7..4
                            }
                        val calmBefore =
                            inputs.otherRaces.none {
                                it.toEpochDay() - workout.date().toEpochDay() in -14..14
                            }
                        val recovering =
                            inputs.recoverUntil?.let {
                                workout.date().toEpochDay() <= it.toEpochDay()
                            } == true
                        // Easier work for the week after a full simulation.
                        val after =
                            simulatedOn?.let {
                                workout.date().toEpochDay() - it.toEpochDay() <= 8
                            } == true
                        val kind =
                            when {
                                before <= 4 || nearRace || recovering -> HyroxSessions.Kind.EASY
                                phase == HyroxPhase.TAPER -> kinds.last()
                                details.fullSimulation &&
                                    race.priority == RacePriority.A &&
                                    // Never the first demanding thing someone does.
                                    turn >= 4 &&
                                    !struggling &&
                                    !inputs.ease &&
                                    race.date.toEpochDay() - start.toEpochDay() >= 42 &&
                                    !goals(workout) &&
                                    !details.beginner &&
                                    !simulated &&
                                    before in 21..28 &&
                                    calmBefore &&
                                    index == chosen.lastIndex -> HyroxSessions.Kind.FULL
                                phase == HyroxPhase.SPECIFIC &&
                                    index == chosen.lastIndex &&
                                    before > 10 &&
                                    week % 2 == 0L &&
                                    !lighter &&
                                    !struggling &&
                                    !after &&
                                    turn >= 4 &&
                                    settings.sessionMinutes() >= 45 &&
                                    !goals(workout) &&
                                    frequency > 1 -> HyroxSessions.Kind.PART
                                else ->
                                    kinds[
                                        (kinds.size - chosen.size + index).coerceIn(kinds.indices)]
                            }
                        val nextDay = workout.date().plusDays(1)
                        val avoid = buildSet {
                            if (
                                nextDay in inputs.demandingRuns ||
                                    workout.date() in inputs.demandingRuns
                            )
                                addAll(HyroxSessions.legs)
                            if (workout.date() in inputs.climbs || nextDay in inputs.climbs)
                                addAll(HyroxSessions.grip)
                            if (before <= 5) {
                                add(HyroxStation.BURPEE_BROAD_JUMP)
                                add(HyroxStation.SANDBAG_LUNGE)
                            }
                        }
                        // With one gym day a week, the first lifts stay in front of the stations.
                        val strength =
                            if (
                                frequency > 1 && !goals(workout) ||
                                    kind == HyroxSessions.Kind.EASY && !goals(workout)
                            )
                                emptyList()
                            else
                                workout
                                    .definition()
                                    .slots()
                                    .filter {
                                        it.supersetGroup() == null &&
                                            !RunSegment.matches(it.exercise().id())
                                    }
                                    .filter { it.id().startsWith("hyrox-").not() }
                                    .sortedBy {
                                        if (it.exercise().id() in inputs.goalLifts) 0 else 1
                                    }
                                    .take(
                                        maxOf(
                                            // Other days hold the other lifts, so the time goes
                                            // to the stations (0.37).
                                            if (settings.sessionMinutes() >= 60 && frequency == 1) 2
                                            else 1,
                                            workout.definition().slots().count {
                                                it.exercise().id() in inputs.goalLifts
                                            },
                                        )
                                    )
                        val request =
                            HyroxSessions.Request(
                                kind,
                                details,
                                phase,
                                settings.sessionMinutes(),
                                inputs.today,
                                states,
                                equipment,
                                inputs.excluded,
                                planned - planned / 4,
                                turn,
                                lastTurn.toMap(),
                                parts,
                                first,
                                avoid,
                                runLevel,
                                lighter || struggling || after || inputs.ease && planned == 0,
                                strength,
                                training = training,
                            )
                        val revision = workout.definition().revision() + 1
                        val lifts = strength.count { it.exercise().id() in inputs.goalLifts }
                        val least = strength.take(maxOf(1, lifts))
                        fun make(r: HyroxSessions.Request) =
                            HyroxSessions.build(workout.definition().id(), revision, inputs.now, r)
                        val made =
                            make(request)
                                ?: make(request.copy(strength = least))
                                ?: make(
                                    request.copy(
                                        kind = HyroxSessions.Kind.STATIONS,
                                        strength = least,
                                    )
                                )
                                ?: return@forEachIndexed
                        if (kind == HyroxSessions.Kind.FULL) {
                            simulated = true
                            simulatedOn = workout.date()
                        }
                        if (kind == HyroxSessions.Kind.PART) parts++
                        for (station in made.stations) lastTurn[station] = turn
                        turn++
                        if (kind != HyroxSessions.Kind.EASY) hard += workout.date()
                        val same =
                            workout.definition().isHyrox &&
                                workout.definition().slots() == made.definition.slots() &&
                                workout.definition().title() == made.definition.title()
                        if (same) return@forEachIndexed
                        if (workout.definition().isHyrox) updated++ else added++
                        changed[workout.id()] =
                            StrengthProgramme.Workout(
                                workout.id(),
                                workout.date(),
                                made.minutes,
                                made.definition,
                                "${phase.label}. ${made.explanation}".take(2000),
                            )
                    }
                }
                block.copy(
                    workouts =
                        block.workouts().map { workout ->
                            changed[workout.id()]
                                ?: easier(programme, workout, race, start, inputs)?.also { eased++ }
                                ?: workout
                        }
                )
            }
        val notes = mutableListOf(emphasis.advice)
        if (struggling)
            notes +=
                "Your last two station workouts were very hard or unfinished, so the next ones are smaller."
        if (blocked > 0)
            notes +=
                "$blocked ${if (blocked == 1) "week has" else "weeks have"} no station day, because of goal lifts or hard runs close by. Another gym day would make room."
        if (besideRace > 0)
            notes +=
                "$besideRace ${if (besideRace == 1) "week has" else "weeks have"} no station day on purpose: a race is close, and arriving fresh and recovering come first."
        longerPractice(blocks, inputs, race, parts, simulated)?.let { notes += it }
        if (kept > 0)
            notes +=
                "$kept ${if (kept == 1) "workout you changed was" else "workouts you changed were"} kept."
        if (programme.workouts().any { it.date() == race.date && it.id() !in inputs.protectedIds })
            notes += "A strength workout falls on race day. Skip it, or move it to another day."
        if (eased > 0)
            notes +=
                "$eased strength ${if (eased == 1) "workout has" else "workouts have"} at most two sets of each exercise, to keep you fresh for the race and to recover after it."
        val next = programme.copy(settings = settings, blocks = blocks)
        require(
            added + updated + kept > 0 ||
                blocks.any { b -> b.workouts().any { it.definition().isHyrox } }
        ) {
            "No gym day can hold station work without moving a goal lift or a hard run. Add a gym day, or move one."
        }
        return Result(next, added, updated, kept, emphasis, notes, eased)
    }

    /**
     * COACH-04: says when the plan holds no longer practice of running between stations, and how to
     * add one. It is a suggestion; the plan never adds a day.
     */
    private fun longerPractice(
        blocks: List<StrengthProgramme.Block>,
        inputs: Inputs,
        race: SeasonRace,
        parts: Int,
        simulated: Boolean,
    ): String? {
        val days = race.date.toEpochDay() - inputs.today.toEpochDay()
        if (parts > 0 || simulated || days !in 14L..182L) return null
        val longest =
            blocks
                .flatMap { it.workouts() }
                .filter {
                    it.definition().isHyrox && it.date().toEpochDay() < race.date.toEpochDay()
                }
                .maxOfOrNull { workout ->
                    workout
                        .definition()
                        .slots()
                        .filter { RunSegment.matches(it.exercise().id()) }
                        .sumOf { (it.target()?.metres() ?: 0.0) * (it.target()?.sets() ?: 0) }
                }
                ?.toInt() ?: 0
        return "There is no part simulation in your plan, because no gym day without a goal lift, a hard run or a race beside it is free for one. " +
            (if (longest > 0)
                "The most running inside one workout is $longest m; the race has 8,000 m. "
            else "") +
            "Your other runs build your running. If you can, do one part simulation two to four weeks before the race, on a day without a hard run beside it."
    }

    /**
     * Ordinary strength work in the taper and in the easy days after the race keeps its exercises
     * and weights with at most two sets each. Null when nothing changes.
     */
    private fun easier(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        race: SeasonRace,
        start: LocalDate,
        inputs: Inputs,
    ): StrengthProgramme.Workout? {
        val day = workout.date().toEpochDay()
        val before = race.date.toEpochDay() - day
        val days =
            HyroxTaper.days(
                (race.date.toEpochDay() - start.toEpochDay()) / 7,
                race.hyrox!!.beginner,
                race.priority,
            )
        if (
            workout.id() in inputs.protectedIds ||
                day < inputs.today.toEpochDay() ||
                day < programme.effectiveFrom().toEpochDay() ||
                workout.definition().structure() != null ||
                before !in -HyroxRecovery.window(race).easyOnlyDays.toLong()..days
        )
            return null
        val slots =
            workout.definition().slots().map { slot ->
                var target = slot.target() ?: return@map slot
                while (target.sets() > 2) target = target.oneSetFewer()
                if (target == slot.target()) slot
                else
                    GymWorkoutDefinition.Slot(
                        slot.id(),
                        slot.exercise(),
                        target,
                        slot.supersetGroup(),
                    )
            }
        if (slots == workout.definition().slots()) return null
        return StrengthProgramme.Workout(
            workout.id(),
            workout.date(),
            StrengthWorkoutBudget.workoutMinutes(slots, programme.settings().sessionMinutes()),
            GymWorkoutDefinition(
                workout.definition().id(),
                workout.definition().revision() + 1,
                inputs.now,
                workout.definition().title(),
                slots,
            ),
            workout.notes(),
        )
    }

    /** Stations most in need of practice: those with two poor results or none at all. */
    internal fun needs(states: List<HyroxAssessment.Station>): List<HyroxStation> =
        states
            .filter { it.equipment }
            .filter { state ->
                val loads = state.efforts.filter { it.loadKg != null }.groupBy { it.workoutId }
                state.new ||
                    state.prescription.loadKg != null &&
                        loads.size >= 2 &&
                        loads.values.take(2).all { rows ->
                            rows.maxOf { it.loadKg!! } < state.prescription.loadKg * .6
                        }
            }
            .map { it.station }

    /** Not the day before demanding running, nor a third hard day in a row. */
    private fun clear(day: LocalDate, hard: Set<LocalDate>, inputs: Inputs): Boolean =
        day.plusDays(1) !in inputs.demandingRuns &&
            !(day.minusDays(1) in hard && day.minusDays(2) in hard) &&
            inputs.otherRaces.none { it.toEpochDay() - day.toEpochDay() in -7..2 }
}
