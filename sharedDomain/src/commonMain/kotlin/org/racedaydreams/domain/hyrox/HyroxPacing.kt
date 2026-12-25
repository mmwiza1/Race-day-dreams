package org.racedaydreams.domain.hyrox

import kotlin.math.abs
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.35: pacing in words, and the athlete's own difference between a first run and a run after a
 * station. No study gives one slowdown for everybody, so none is ever applied (19A §2, §7).
 */
object HyroxPacing {
    data class Run(
        val workoutId: String,
        val date: LocalDate,
        val metres: Double,
        val seconds: Long,
        /** The station right before it, or null for the first run. */
        val after: String?,
    ) {
        val pace: Double = seconds * 1000 / metres
    }

    /** Timed runs inside workouts whose order is known. Entered-later workouts do not have one. */
    fun runs(sessions: List<StrengthSession>): List<Run> =
        sessions
            .distinctBy { it.id() }
            .flatMap { session ->
                val sets =
                    session
                        .exercises()
                        .flatMap { it.sets() }
                        .filter { !it.warmUp() }
                        .associateBy { it.id() }
                session.blocks().flatMap { record ->
                    var last: GymWorkoutDefinition.Slot? = null
                    var running = false
                    record.segments
                        .filter {
                            it.kind == BlockPart.Kind.WORK &&
                                it.outcome != BlockPart.Outcome.SKIPPED
                        }
                        .sortedBy { it.startMillis }
                        .mapNotNull { part ->
                            val slot =
                                record.stations.firstOrNull { it.id() == part.slotId }
                                    ?: return@mapNotNull null
                            if (!BlockParts.isRun(slot)) {
                                last = slot
                                return@mapNotNull null
                            }
                            val first = !running && last == null
                            running = true
                            val set = sets[part.setId] ?: return@mapNotNull null
                            val metres = set.distanceMetres() ?: set.measures()?.metres
                            val seconds = set.durationSeconds() ?: set.measures()?.seconds
                            if (
                                part.outcome != BlockPart.Outcome.COMPLETED ||
                                    !first && last == null ||
                                    metres == null ||
                                    metres < 400 ||
                                    seconds == null ||
                                    seconds <= 0
                            )
                                return@mapNotNull null
                            Run(
                                session.id(),
                                CalendarDates.atOffset(session.startedAt(), session.offset()),
                                metres,
                                seconds,
                                last?.exercise()?.name(),
                            )
                        }
                }
            }

    data class Difference(
        /** Seconds per km slower than the first run of the same workout; negative is faster. */
        val typical: Double,
        val least: Double,
        val most: Double,
        val runs: Int,
        val workouts: Int,
    )

    /**
     * Runs after a station against the first run of the same workout over the same distance, once
     * there are at least three in two workouts. Otherwise null: not enough is known.
     */
    fun difference(sessions: List<StrengthSession>, today: LocalDate): Difference? {
        val rows =
            runs(sessions)
                .filter {
                    today.toEpochDay() - it.date.toEpochDay() in 0..HyroxAssessment.CURRENT_DAYS
                }
                .groupBy { it.workoutId }
                .values
                .flatMap { runs ->
                    val first = runs.firstOrNull { it.after == null } ?: return@flatMap emptyList()
                    runs
                        .filter {
                            it.after != null && abs(it.metres - first.metres) <= first.metres * .05
                        }
                        .map { it.workoutId to it.pace - first.pace }
                }
        val workouts = rows.map { it.first }.distinct().size
        if (rows.size < 3 || workouts < 2) return null
        val sorted = rows.map { it.second }.sorted()
        return Difference(median(sorted), sorted.first(), sorted.last(), sorted.size, workouts)
    }

    internal fun median(sorted: List<Double>): Double =
        if (sorted.size % 2 == 1) sorted[sorted.size / 2]
        else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2

    /** Advice for race day and rehearsals, in race order. By effort; never a promised pace. */
    fun advice(race: HyroxRace, stations: List<HyroxAssessment.Station>): List<HyroxRehearsal.Tip> =
        buildList {
            add(
                HyroxRehearsal.Tip(
                    "The first run",
                    "It will feel too easy. Keep it that way: seven more runs and eight stations follow.",
                )
            )
            add(
                HyroxRehearsal.Tip(
                    "The sleds",
                    "Short, steady pushes and pulls with planned pauses. The run after them is usually one of the heaviest.",
                )
            )
            add(
                HyroxRehearsal.Tip(
                    "The machines",
                    "Row and ski at an effort you could hold for longer. A few seconds saved here can cost more on the next run.",
                )
            )
            add(
                HyroxRehearsal.Tip(
                    "Late in the race",
                    "Expect runs 6 to 8 to be slower. Hold the effort, not the pace, and save something for the wall balls.",
                )
            )
            add(
                HyroxRehearsal.Tip(
                    "Between runs and stations",
                    "Keep moving, know where to go, and use the walk to breathe.",
                )
            )
            val unknown = stations.filter { it.new }.map { it.station.label }
            if (unknown.isNotEmpty())
                add(
                    HyroxRehearsal.Tip(
                        "Stations you have not recorded",
                        "${HyroxFeasibility.list(unknown)}: start these calmly, because you do not know their cost yet.",
                    )
                )
            if (race.division.format == HyroxFormat.DOUBLES)
                add(
                    HyroxRehearsal.Tip(
                        "With your partner",
                        "You run every kilometre together, at the pace of whoever needs it easier. Agree before the race who does how much at each station.",
                    )
                )
        }
}
