package org.racedaydreams.domain.hyrox

import kotlin.math.abs
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.35: what the HYROX screens show, read from recorded training and the accepted programme. There
 * is no readiness score: each part is said on its own, and what is unknown is named.
 */
object HyroxProgress {
    data class Week(
        val start: LocalDate,
        val workouts: Int,
        /** Station efforts, rest and runs left out. */
        val stations: Int,
        val runMetres: Double,
    )

    data class Lift(val name: String, val exerciseId: String, val change: Double, val now: Double)

    data class Overview(
        val phase: HyroxPhases.Span?,
        /** Null before the first HYROX workout is planned. */
        val nextWorkout: StrengthProgramme.Workout?,
        /** The last eight calendar weeks, oldest first; the last one is still running. */
        val weeks: List<Week>,
        /**
         * HYROX workouts planned in the last four weeks up to yesterday, and how many were done.
         */
        val planned: Int,
        val done: Int,
        val recorded: Int,
        val raceWork: Int,
        val missing: List<HyroxStation>,
        val difference: HyroxPacing.Difference?,
        val simulations: List<HyroxSimulations.Completed>,
        val lifts: List<Lift>,
        /** At most three, most useful first. */
        val priorities: List<String>,
    )

    /** Lifts that support stations; see [HyroxStationCoaching]. */
    private val support =
        listOf(
            "back-squat",
            "front-squat",
            "deadlift",
            "trap-bar-deadlift",
            "romanian-deadlift",
            "leg-press",
            "barbell-row",
            "dumbbell-row",
            "seated-cable-row",
            "lat-pulldown",
        )

    fun overview(
        race: SeasonRace,
        sessions: List<StrengthSession>,
        programme: StrengthProgramme?,
        /** Planned workouts that have a recorded one. */
        completed: Set<String>,
        today: LocalDate,
        weeklyKm: Double?,
        asOf: Instant,
    ): Overview {
        val details = requireNotNull(race.hyrox)
        val rows = sessions.distinctBy { it.id() }
        fun day(session: StrengthSession) =
            CalendarDates.atOffset(session.startedAt(), session.offset())
        val hyrox = rows.filter { row -> row.blocks().any { it.block.purpose.hyrox } }
        val monday = today.toEpochDay() - (today.getDayOfWeek().getValue() - 1)
        val weeks =
            (7 downTo 0).map { back ->
                val start = monday - back * 7L
                val own = hyrox.filter { day(it).toEpochDay() in start..start + 6 }
                Week(
                    CalendarDates.ofEpochDay(start),
                    own.size,
                    HyroxAssessment.efforts(own).size,
                    own.sumOf { row -> BlockParts.runs(row).sumOf { it.metres } },
                )
            }
        val ours = programme?.workouts().orEmpty().filter { it.definition().isHyrox }
        val lately = ours.filter { today.toEpochDay() - it.date().toEpochDay() in 1..28 }
        val stations = HyroxAssessment.of(details, rows, today)
        val missing =
            stations.filter { it.state == HyroxAssessment.State.NOT_ASSESSED }.map { it.station }
        val simulations = HyroxSimulations.history(rows, details)
        val difference = HyroxPacing.difference(rows, today)
        val phase =
            programme
                ?.takeIf { ours.isNotEmpty() && race.isAhead(today) }
                ?.let {
                    HyroxPhases.plan(it.start(), race.date, details.beginner, race.priority)
                        .firstOrNull { span ->
                            today.toEpochDay() in span.start.toEpochDay()..span.end.toEpochDay()
                        }
                }
        val before = race.date.toEpochDay() - today.toEpochDay()
        val priorities =
            if (!race.isAhead(today)) emptyList()
            else
                buildList {
                        if (before <= 7) {
                            add(
                                "Stay fresh. Nothing you train this week makes you fitter for the race."
                            )
                            return@buildList
                        }
                        if (ours.isEmpty())
                            add(
                                "Add HYROX workouts to your strength programme, so stations have a day."
                            )
                        if (weeklyKm == null) add("Record a run or two, so your running is known.")
                        else if (weeklyKm < 10)
                            add("Easy running. It is the largest part of the race.")
                        val heavy =
                            stations.filter { row ->
                                row.prescription.loadKg != null &&
                                    row.efforts
                                        .mapNotNull { it.loadKg }
                                        .maxOrNull()
                                        ?.let { it < row.prescription.loadKg * .6 } == true
                            }
                        if (heavy.isNotEmpty())
                            add(
                                "More weight, step by step, at ${HyroxFeasibility.list(heavy.take(2).map { it.station.label })}."
                            )
                        val real = missing.filter { it in details.equipment }
                        if (real.isNotEmpty())
                            add(
                                "Try ${HyroxFeasibility.list(real.take(3).map { it.label })}. ${if (real.size == 1) "It is" else "They are"} not recorded yet."
                            )
                        if (difference == null && before > 14)
                            add("Runs right after a station. There are not enough yet to compare.")
                        if (before in 14..42 && simulations.isEmpty())
                            add("One part simulation, to learn the order and your pacing.")
                    }
                    .take(3)
        return Overview(
            phase,
            ours
                .filter { it.date().toEpochDay() >= today.toEpochDay() && it.id() !in completed }
                .minByOrNull { it.date().toEpochDay() },
            weeks,
            lately.size,
            lately.count { it.id() in completed },
            stations.count { it.state == HyroxAssessment.State.KNOWN },
            stations.count { it.raceWorkDone },
            missing,
            difference,
            simulations,
            lifts(rows, asOf, today),
            priorities,
        )
    }

    /** The largest changes in estimated best over the last eight weeks, for supporting lifts. */
    private fun lifts(
        sessions: List<StrengthSession>,
        asOf: Instant,
        today: LocalDate,
    ): List<Lift> =
        StrengthRecords.progression(
                sessions.filter { s -> s.exercises().any { it.exercise().id() in support } },
                asOf,
            )
            .filter {
                it.key()!!.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX &&
                    it.key()!!.exerciseId() in support
            }
            .groupBy { it.key()!! }
            .mapNotNull { (key, points) ->
                val now = points.last()
                val then =
                    points.lastOrNull { today.toEpochDay() - it.date()!!.toEpochDay() >= 56 }
                        ?: points.first()
                if (then == now) null
                else
                    Lift(
                        now.exercise()!!.name(),
                        key.exerciseId()!!,
                        now.value() - then.value(),
                        now.value(),
                    )
            }
            .distinctBy { it.exerciseId }
            .sortedByDescending { it.change / it.now }
            .take(3)

    data class Trend(val text: String, val better: Boolean?)

    /** The newest effort against the one before it with the same work and load, or null. */
    fun trend(station: HyroxAssessment.Station): Trend? {
        for (last in station.efforts) {
            val seconds = last.seconds ?: continue
            val before =
                station.efforts.firstOrNull {
                    it.workoutId != last.workoutId &&
                        it.at.getEpochSecond() < last.at.getEpochSecond() &&
                        it.seconds != null &&
                        it.work != null &&
                        it.work == last.work &&
                        it.loadKg == last.loadKg &&
                        it.loadProblem == last.loadProblem
                } ?: continue
            val change = seconds - before.seconds!!
            val work =
                "${last.work!!.toInt()} ${if (station.station == HyroxStation.WALL_BALL) "reps" else "m"}"
            return Trend(
                if (change == 0L) "$work: the same time as before"
                else
                    "$work: ${HyroxResults.clock(abs(change))} ${if (change < 0) "faster" else "slower"} than the time before",
                if (change == 0L) null else change < 0,
            )
        }
        return null
    }
}

/** 0.35: entering, checking and reading an official result. The app never looks one up. */
object HyroxResults {
    fun clock(seconds: Long): String {
        fun two(value: Long) = value.toString().padStart(2, '0')
        return if (seconds < 3600) "${seconds / 60}:${two(seconds % 60)}"
        else "${seconds / 3600}:${two(seconds / 60 % 60)}:${two(seconds % 60)}"
    }

    /** "4:32" or "1:25:07"; null when empty. A bare number is refused, because it is unclear. */
    fun parse(text: String, name: String): Long? {
        val value = text.trim()
        if (value.isEmpty()) return null
        val parts = value.split(":")
        val numbers =
            parts.map { part -> part.toIntOrNull()?.takeIf { it >= 0 && part.length <= 3 } }
        require(
            parts.size in 2..3 &&
                numbers.none { it == null } &&
                numbers.drop(1).all { it!! < 60 } &&
                parts.drop(1).all { it.length == 2 }
        ) {
            "$name: use minutes and seconds, such as 4:32."
        }
        return numbers.fold(0L) { sum, part -> sum * 60 + part!! }
    }

    /** What the athlete typed. Every part may stay empty and then stays unknown. */
    data class Entry(
        val finish: String = "",
        val runs: List<String> = List(8) { "" },
        val stations: List<String> = List(8) { "" },
        val roxzone: String = "",
        val penalty: String = "",
        val finished: Boolean = true,
        val notes: String = "",
    ) {
        fun result(): HyroxResult {
            val finish = if (finished) parse(finish, "Finishing time") else null
            require(finish == null || finish >= 1200) {
                "Check the finishing time. Write hours too, such as 1:25:07."
            }
            val result =
                HyroxResult(
                    finish,
                    runs
                        .mapIndexedNotNull { i, text ->
                            parse(text, "Run ${i + 1}")?.let { i + 1 to it }
                        }
                        .toMap(),
                    HyroxStation.entries
                        .mapNotNull { station ->
                            parse(stations[station.ordinal], station.label)?.let { station to it }
                        }
                        .toMap(),
                    parse(roxzone, "Roxzone"),
                    parse(penalty, "Penalties"),
                    finished,
                    notes.trim(),
                )
            require(
                finish != null ||
                    result.runSeconds.isNotEmpty() ||
                    result.stationSeconds.isNotEmpty() ||
                    result.notes.isNotEmpty() ||
                    !finished
            ) {
                "Add at least one time."
            }
            return result
        }

        companion object {
            fun of(result: HyroxResult?): Entry =
                if (result == null) Entry()
                else
                    Entry(
                        result.finishSeconds?.let(::clock).orEmpty(),
                        (1..8).map { result.runSeconds[it]?.let(::clock).orEmpty() },
                        HyroxStation.entries.map {
                            result.stationSeconds[it]?.let(::clock).orEmpty()
                        },
                        result.roxzoneSeconds?.let(::clock).orEmpty(),
                        result.penaltySeconds?.let(::clock).orEmpty(),
                        result.finished,
                        result.notes,
                    )
        }
    }

    data class Row(
        val label: String,
        val station: HyroxStation?,
        val seconds: Long?,
        /** From the athlete's target, divided with what was known before the race. */
        val planned: Long?,
        /** The same part of the latest comparable race before it. */
        val previous: Long?,
    )

    data class Analysis(
        val rows: List<Row>,
        val running: Long?,
        val stations: Long?,
        val transitions: Long?,
        val target: Long?,
        val plan: HyroxTimePlan.Plan?,
        val previous: SeasonRace?,
        val simulation: HyroxSimulations.Completed?,
        /** Plain readings of the numbers above; never a cause or a promise. */
        val findings: List<String>,
    )

    fun analyse(
        race: SeasonRace,
        races: List<SeasonRace>,
        sessions: List<StrengthSession>,
    ): Analysis? {
        val details = race.hyrox ?: return null
        val result = details.result ?: return null
        val others =
            races.filter { it.id != race.id && it.date.toEpochDay() < race.date.toEpochDay() }
        val earlier =
            sessions.filter {
                CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay() <
                    race.date.toEpochDay()
            }
        val target = race.goal.targetTime()?.getSeconds()
        val plan =
            target?.let {
                HyroxTimePlan.allocate(
                        it,
                        HyroxTimePlan.Inputs(race.date, details, earlier, others),
                    )
                    .plan
            }
        val previous =
            others.lastOrNull { row ->
                val other = row.hyrox
                other?.result != null &&
                    other.division.format == details.division.format &&
                    HyroxStation.entries.all { other.prescription(it) == details.prescription(it) }
            }
        val before = previous?.hyrox?.result
        fun planned(label: String) = plan?.parts?.first { it.label == label }?.seconds
        val rows =
            HyroxStation.entries.flatMap { station ->
                val run = "Run ${station.number}"
                listOf(
                    Row(
                        run,
                        null,
                        result.runSeconds[station.number],
                        planned(run),
                        before?.runSeconds?.get(station.number),
                    ),
                    Row(
                        station.label,
                        station,
                        result.stationSeconds[station],
                        planned(station.label),
                        before?.stationSeconds?.get(station),
                    ),
                )
            }
        val findings = buildList {
            val finish = result.finishSeconds
            if (finish != null && target != null)
                add(
                    when {
                        finish == target -> "Exactly your target."
                        finish < target -> "${clock(target - finish)} faster than your target."
                        else -> "${clock(finish - target)} slower than your target."
                    }
                )
            if (finish != null && before?.finishSeconds != null) {
                val change = finish - before.finishSeconds
                add(
                    "${clock(abs(change))} ${if (change <= 0) "faster" else "slower"} than ${previous.title}. Courses differ, so this is not all fitness."
                )
            }
            val runs = result.runSeconds
            if ((1..3).all { it in runs } && (6..8).all { it in runs }) {
                val first = (1..3).sumOf { runs.getValue(it) } / 3
                val last = (6..8).sumOf { runs.getValue(it) } / 3
                add(
                    when {
                        last - first > 5 ->
                            "Your last three runs were ${clock(last - first)} slower each than your first three. Slowing is common; an easier start is one thing to try."
                        first - last > 5 ->
                            "Your last three runs were ${clock(first - last)} faster each than your first three."
                        else -> "Your first and last three runs were almost even."
                    }
                )
            }
            val slower =
                rows
                    .filter { it.station != null && it.seconds != null && it.planned != null }
                    .maxByOrNull { it.seconds!! - it.planned!! }
                    ?.takeIf { it.seconds!! - it.planned!! >= 20 }
            if (slower != null && plan?.basis != HyroxTimePlan.Basis.STUDY)
                add(
                    "${slower.label} took ${clock(slower.seconds!! - slower.planned!!)} more than planned, the most of all stations."
                )
            val unknown = rows.count { it.seconds == null }
            if (unknown > 0)
                add(
                    "$unknown ${if (unknown == 1) "part has" else "parts have"} no time. Totals that need them stay empty."
                )
            if ((result.penaltySeconds ?: 0) > 0)
                add("${clock(result.penaltySeconds!!)} of the finishing time were penalties.")
        }
        return Analysis(
            rows,
            result.totalRunSeconds,
            result.totalStationSeconds,
            result.transitionSeconds,
            target,
            plan,
            previous,
            HyroxSimulations.history(earlier, details).firstOrNull {
                race.date.toEpochDay() - it.date.toEpochDay() <= 90
            },
            findings,
        )
    }
}
