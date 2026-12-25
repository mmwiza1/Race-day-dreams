package org.racedaydreams.domain.hyrox

import kotlin.math.roundToLong
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/**
 * 0.35: divides the athlete's target into runs, stations and the way between them. It is a plan for
 * their target, not a prediction. An estimate exists only when their own results carry it (19A §8).
 */
object HyroxTimePlan {
    enum class Basis(val label: String) {
        RACE("From your last comparable HYROX race"),
        OWN("From your own station results"),
        STUDY("From a small study, not from you"),
    }

    enum class Kind {
        RUN,
        STATION,
        TRANSITION,
    }

    data class Part(
        val kind: Kind,
        val label: String,
        val station: HyroxStation?,
        val seconds: Long,
        /** Room around the plan. Not a measured range. */
        val low: Long,
        val high: Long,
        /** The athlete's best recent time for the same work and load, when there is one. */
        val recorded: Long?,
    )

    data class Plan(
        val targetSeconds: Long,
        val basis: Basis,
        /** All seventeen parts in race order, transitions last. They add up to the target. */
        val parts: List<Part>,
        val notes: List<String>,
    ) {
        fun total(kind: Kind): Long = parts.filter { it.kind == kind }.sumOf { it.seconds }

        /** Seconds per km the plan asks of each run. */
        val runPace: Long = parts.first { it.kind == Kind.RUN }.seconds
    }

    data class Estimate(val low: Long, val high: Long, val reasons: List<String>)

    /** Either [estimate], or what is still [missing] for one. */
    data class Outlook(val estimate: Estimate?, val missing: List<String>)

    data class Inputs(
        val today: LocalDate,
        val race: HyroxRace,
        val sessions: List<StrengthSession>,
        val races: List<SeasonRace> = emptyList(),
    )

    /** Shares from 11 recreational athletes in one simulated race: Brandt 2025, 19A §2. */
    private const val RUN_SHARE = .60
    private const val STATION_SHARE = .37

    /** Times for the whole race amount at the race load, newest first. */
    fun recorded(inputs: Inputs): Map<HyroxStation, List<Long>> =
        HyroxAssessment.of(inputs.race, inputs.sessions, inputs.today)
            .associate { row ->
                row.station to
                    row.efforts
                        .filter {
                            it.fullDistance(row.prescription) && it.raceLoad(row.prescription)
                        }
                        // More work than the race would make a time look slow.
                        .filter {
                            (it.work ?: 0.0) <=
                                (row.prescription.metres ?: row.prescription.repetitions!!) * 1.05
                        }
                        .mapNotNull { it.seconds }
            }
            .filterValues { it.isNotEmpty() }

    /** The latest finished race with the same format, loads and full splits, within two years. */
    private fun lastRace(inputs: Inputs): SeasonRace? =
        inputs.races
            .filter { row ->
                val details = row.hyrox
                details?.result?.finishSeconds != null &&
                    details.result.totalRunSeconds != null &&
                    details.result.totalStationSeconds != null &&
                    details.division.format == inputs.race.division.format &&
                    HyroxStation.entries.all {
                        details.prescription(it) == inputs.race.prescription(it)
                    } &&
                    inputs.today.toEpochDay() - row.date.toEpochDay() in 0..730
            }
            .maxByOrNull { it.date.toEpochDay() }

    /** Null, with a reason in [why], when the target cannot be divided honestly. */
    data class Allocation(val plan: Plan?, val why: String?)

    fun allocate(targetSeconds: Long, inputs: Inputs): Allocation {
        if (targetSeconds !in 2400..21600)
            return Allocation(null, "Choose a target between 40 minutes and 6 hours.")
        val times = recorded(inputs)
        val race = lastRace(inputs)
        if (race == null && inputs.race.division.format == HyroxFormat.DOUBLES)
            return Allocation(
                null,
                "In doubles you and your partner share the stations, and the app does not know how. After a doubles race with splits it can divide a target.",
            )
        val notes = mutableListOf<String>()
        val basis: Basis
        val runWeights: List<Double>
        val stationWeights: Map<HyroxStation, Double>
        val between: Double
        if (race != null) {
            val result = race.hyrox!!.result!!
            basis = Basis.RACE
            runWeights = (1..8).map { result.runSeconds.getValue(it).toDouble() }
            stationWeights = result.stationSeconds.mapValues { it.value.toDouble() }
            between =
                maxOf(
                    0.0,
                    (result.finishSeconds!! - runWeights.sum() - stationWeights.values.sum()),
                )
            notes +=
                "It keeps the pattern of ${race.title}. Every part moves by the same share, including what went badly that day."
        } else {
            val known = times.mapValues { it.value.min().toDouble() }
            val average = known.values.takeIf { it.isNotEmpty() }?.average() ?: 1.0
            val raw = HyroxStation.entries.associateWith { known[it] ?: average }
            // Enough of the athlete's own stations to set the total; the runs get what is left.
            val own = raw.values.sum().takeIf { known.size >= 6 }
            val fair = own != null && own / targetSeconds in .25..0.50
            basis = if (fair) Basis.OWN else Basis.STUDY
            val total = if (fair) own!! else targetSeconds * STATION_SHARE
            val scale = total / raw.values.sum()
            stationWeights = raw.mapValues { it.value * scale }
            between = targetSeconds * (1 - RUN_SHARE - STATION_SHARE)
            runWeights = List(8) { (targetSeconds - total - between) / 8 }
            val missing = HyroxStation.entries.filter { it !in known }
            if (fair) {
                if (missing.isNotEmpty())
                    notes +=
                        "You have no full race effort recorded for ${HyroxFeasibility.list(missing.map { it.label })}, so ${if (missing.size == 1) "it gets" else "they get"} the average of the others."
                notes +=
                    "Your station times were not all set in a race. Tired, they usually take longer."
            } else {
                notes +=
                    "Runs get 60%, stations 37% and transitions 3% of your target, close to what 11 recreational athletes did in one simulated race. Your own balance may be very different."
                if (known.isEmpty())
                    notes +=
                        "The stations are divided evenly, because none of yours is known yet. In reality they differ a lot."
                if (own != null)
                    notes +=
                        "Your recorded station times do not fit this target, so they are shown beside it and not used."
            }
        }
        val sum = runWeights.sum() + stationWeights.values.sum() + between
        val scale = targetSeconds / sum
        val room = if (basis == Basis.STUDY) .12 else .06
        fun part(kind: Kind, label: String, station: HyroxStation?, value: Long) =
            Part(
                kind,
                label,
                station,
                value,
                (value * (1 - room)).roundToLong(),
                (value * (1 + room)).roundToLong(),
                station?.let { times[it]?.min() },
            )
        val parts =
            HyroxStation.entries.flatMap { station ->
                listOf(
                    part(
                        Kind.RUN,
                        "Run ${station.number}",
                        null,
                        (runWeights[station.ordinal] * scale).toLong(),
                    ),
                    part(
                        Kind.STATION,
                        station.label,
                        station,
                        (stationWeights.getValue(station) * scale).toLong(),
                    ),
                )
            }
        // Rounding ends up between the parts, so everything adds up to the target exactly.
        val rest = targetSeconds - parts.sumOf { it.seconds }
        val all = parts + part(Kind.TRANSITION, "Between runs and stations", null, rest)
        val gaps = HyroxStation.entries.filter { it !in inputs.race.equipment }
        if (gaps.isNotEmpty())
            notes +=
                "You cannot train the real ${HyroxFeasibility.list(gaps.map { it.label })}, so their times are the least certain."
        if (basis != Basis.RACE)
            notes +=
                "Every run gets the same time. Yours will differ: later runs are usually slower, and courses vary."
        return Allocation(Plan(targetSeconds, basis, all, notes), null)
    }

    /**
     * A range from the athlete's own results, or what is missing for one. It never uses a fresh
     * running time with a fixed slowdown, because no evidence gives one.
     */
    fun outlook(inputs: Inputs): Outlook {
        val race =
            lastRace(inputs)?.takeIf {
                inputs.today.toEpochDay() - it.date.toEpochDay() <= HyroxAssessment.CURRENT_DAYS
            }
        if (race != null) {
            val finish = race.hyrox!!.result!!.finishSeconds!!
            return Outlook(
                Estimate(
                    (finish * .95).toLong(),
                    (finish * 1.05).toLong(),
                    listOf(
                        "${race.title}, with the same loads, is less than four months ago.",
                        "The range is 5% either way for the course, the day and your training. That width is our judgement.",
                    ),
                ),
                emptyList(),
            )
        }
        val missing = mutableListOf<String>()
        if (inputs.race.division.format == HyroxFormat.DOUBLES)
            missing += "A recent doubles race with splits, because station sharing is not known."
        val times = recorded(inputs)
        if (times.size < 6)
            missing +=
                "A recent result at the full race amount and load for ${6 - times.size} more ${if (6 - times.size == 1) "station" else "stations"}."
        val runs =
            HyroxPacing.runs(inputs.sessions).filter {
                it.after != null &&
                    it.metres >= 800 &&
                    inputs.today.toEpochDay() - it.date.toEpochDay() in
                        0..HyroxAssessment.CURRENT_DAYS
            }
        if (runs.size < 3)
            missing +=
                "${3 - runs.size} more timed ${if (3 - runs.size == 1) "run" else "runs"} of 800 m or longer right after a station."
        if (missing.isNotEmpty()) return Outlook(null, missing)
        val paces = runs.map { it.pace }.sorted()
        val best = times.mapValues { it.value.min() }
        val slow = times.mapValues { it.value.max() }
        val low = paces.first() * 8 + best.values.sum() * 8.0 / best.size
        val high = paces.last() * 8 + slow.values.sum() * 8.0 / slow.size
        // Transitions as in the study; the upper end leaves more room for a whole race's fatigue.
        return Outlook(
            Estimate(
                (low * 1.03).toLong(),
                (high * 1.15).toLong(),
                listOf(
                    "${runs.size} runs after a station and full race efforts at ${times.size} stations, all from the last four months.",
                    "None of them was a whole race. The upper end has 15% more for transitions and tiredness, which is our judgement and not a measured figure.",
                ),
            ),
            emptyList(),
        )
    }
}
