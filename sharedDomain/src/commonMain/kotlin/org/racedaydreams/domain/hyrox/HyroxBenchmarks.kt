package org.racedaydreams.domain.hyrox

import kotlin.math.abs
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.35: comparable station results, read from the one personal-best engine ([StrengthRecords]).
 * Only the same work, weight, weight meaning, target and measurement are ever compared.
 */
object HyroxBenchmarks {
    enum class Label(val text: String) {
        FIRST("First result"),
        TRAINING("Training best"),
        STANDARD("Best at race standard"),
        SIMULATION("Best, set in a simulation"),
    }

    data class Benchmark(
        val station: HyroxStation,
        val label: Label,
        /** The exact race amount, weight and target of the athlete's own category. */
        val raceStandard: Boolean,
        val best: StrengthRecords.Point,
        val first: StrengthRecords.Point,
    ) {
        val improved: Boolean = best != first
    }

    /** One station's time from somewhere other than ordinary training. */
    data class Split(
        val date: LocalDate,
        val seconds: Long,
        /** A finished official race, or a simulation the athlete recorded here. */
        val race: Boolean,
        /** Whether it was the athlete's race amount at the race load. */
        val standard: Boolean,
        val title: String,
    )

    private val kinds =
        setOf(
            StrengthRecords.Kind.FASTEST_DISTANCE,
            StrengthRecords.Kind.DISTANCE_IN_TIME,
            StrengthRecords.Kind.LOAD_FOR_DISTANCE,
            StrengthRecords.Kind.FASTEST_REPETITIONS,
            StrengthRecords.Kind.REPETITIONS_IN_TIME,
        )

    /** Race standard first, then the newest. */
    fun of(
        station: HyroxStation,
        race: HyroxRace,
        sessions: List<StrengthSession>,
        asOf: Instant,
    ): List<Benchmark> {
        val simulated =
            sessions
                .filter { session -> session.blocks().any { it.block.purpose.simulation } }
                .map { it.id() }
                .toSet()
        return StrengthRecords.progression(
                sessions.filter { session ->
                    session.exercises().any { it.exercise().id() == station.exerciseId }
                },
                asOf,
            )
            .filter { it.key()!!.exerciseId() == station.exerciseId && it.key()!!.kind() in kinds }
            .groupBy { it.key()!! }
            .map { (key, points) ->
                val best = points.last()
                val standard = standard(key, race.prescription(station))
                Benchmark(
                    station,
                    when {
                        best.workoutId() in simulated -> Label.SIMULATION
                        points.size == 1 -> Label.FIRST
                        standard -> Label.STANDARD
                        else -> Label.TRAINING
                    },
                    standard,
                    best,
                    points.first(),
                )
            }
            .sortedWith(
                compareByDescending<Benchmark> { it.raceStandard }
                    .thenByDescending { it.best.at()!!.getEpochSecond() }
            )
    }

    /** True only for a completion time over exactly the race's work, weight and target. */
    fun standard(key: StrengthRecords.Key, race: HyroxPrescription): Boolean {
        fun same(a: Double?, b: Double?) = a != null && b != null && abs(a - b) < 0.001
        val work =
            when (key.kind()) {
                StrengthRecords.Kind.FASTEST_DISTANCE -> same(key.metres(), race.metres?.toDouble())
                StrengthRecords.Kind.FASTEST_REPETITIONS -> key.repetitions() == race.repetitions
                else -> false
            }
        val meaning =
            when (race.station) {
                HyroxStation.SLED_PUSH,
                HyroxStation.SLED_PULL -> key.sledIncluded() == true
                HyroxStation.FARMERS_CARRY ->
                    key.loadBasis() == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT
                // Without a recorded target the throw cannot be called a race one.
                HyroxStation.WALL_BALL ->
                    if (race.targetMetres == null)
                        same(key.targetMetres(), 2.7) || same(key.targetMetres(), 3.0)
                    else same(key.targetMetres(), race.targetMetres)
                else -> true
            }
        return work && meaning && (race.loadKg == null || same(key.load(), race.loadKg))
    }

    /** Simulation and official splits, newest first. They are shown beside the bests, not mixed. */
    fun splits(
        station: HyroxStation,
        race: HyroxRace,
        sessions: List<StrengthSession>,
        races: List<SeasonRace>,
    ): List<Split> {
        val prescription = race.prescription(station)
        val simulations =
            sessions
                .filter { session -> session.blocks().any { it.block.purpose.simulation } }
                .flatMap { session ->
                    HyroxAssessment.efforts(listOf(session))
                        .filter { it.station == station }
                        .mapNotNull { effort ->
                            Split(
                                effort.date,
                                effort.seconds ?: return@mapNotNull null,
                                false,
                                effort.fullDistance(prescription) && effort.raceLoad(prescription),
                                "Simulation",
                            )
                        }
                }
        val official =
            races.mapNotNull { row ->
                val details = row.hyrox ?: return@mapNotNull null
                val seconds = details.result?.stationSeconds?.get(station) ?: return@mapNotNull null
                Split(
                    row.date,
                    seconds,
                    true,
                    details.prescription(station) == prescription &&
                        details.division.format == race.division.format,
                    row.title,
                )
            }
        return (simulations + official).sortedByDescending { it.date.toEpochDay() }
    }

    /** Seconds for 500 m on a machine, or null when time or distance is missing. */
    fun paceFor500(metres: Double?, seconds: Long?): Double? =
        if (metres == null || seconds == null || metres <= 0) null else seconds * 500 / metres
}
