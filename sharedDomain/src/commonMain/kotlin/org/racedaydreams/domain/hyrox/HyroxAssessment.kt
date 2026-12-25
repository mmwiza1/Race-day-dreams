package org.racedaydreams.domain.hyrox

import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** One recorded effort at a real station exercise. Substitutes are never station efforts. */
data class StationEffort(
    val station: HyroxStation,
    val workoutId: String,
    val setId: String,
    val at: Instant,
    val date: LocalDate,
    val metres: Double?,
    val repetitions: Int?,
    val seconds: Long?,
    /** In the race's own terms: sled included, one kettlebell, the bag or the ball. */
    val loadKg: Double?,
    /** Why the load cannot be read in the race's terms, or null. */
    val loadProblem: String?,
) {
    /** The amount of work in the race's unit, or null when it was not recorded. */
    val work: Double?
        get() = if (station == HyroxStation.WALL_BALL) repetitions?.toDouble() else metres

    /** The whole race amount, in one effort. */
    fun fullDistance(p: HyroxPrescription): Boolean =
        (work ?: 0.0) >= (p.metres ?: p.repetitions!!).toDouble()

    /** At least the race load, or a station without one. */
    fun raceLoad(p: HyroxPrescription): Boolean = p.loadKg == null || (loadKg ?: 0.0) >= p.loadKg
}

/** What is known about each station. Nothing here is a score, and unknown is never zero. */
object HyroxAssessment {
    enum class State(val label: String) {
        KNOWN("Recorded"),
        ESTIMATED("Your estimate"),
        NOT_ASSESSED("Not assessed yet"),
    }

    data class Station(
        val station: HyroxStation,
        val prescription: HyroxPrescription,
        val state: State,
        /** Newest first. */
        val efforts: List<StationEffort>,
        val confidence: StationConfidence?,
        val equipment: Boolean,
    ) {
        /** The race amount and load have been done in one effort. */
        val raceWorkDone: Boolean =
            efforts.any { it.fullDistance(prescription) && it.raceLoad(prescription) }

        val new: Boolean = efforts.isEmpty() && (confidence ?: NEW) == NEW

        private companion object {
            val NEW = StationConfidence.NEW
        }
    }

    /** Results older than this no longer describe today. Product policy. */
    const val CURRENT_DAYS = 120L

    fun efforts(sessions: List<StrengthSession>): List<StationEffort> =
        sessions
            .distinctBy { it.id() }
            .flatMap { session ->
                StrengthSetFacts.facts(session)
                    .filter { !it.set.warmUp() && !it.dropStage }
                    .mapNotNull { fact ->
                        val station = HyroxStation.of(fact.exercise.id()) ?: return@mapNotNull null
                        val set = fact.set
                        val measures = set.measures()
                        val load = set.kilograms().takeIf { it > 0 }
                        val problem =
                            when {
                                load == null -> null
                                station == HyroxStation.SLED_PUSH ||
                                    station == HyroxStation.SLED_PULL ->
                                    if (measures?.sledIncluded == true) null
                                    else if (measures?.sledIncluded == false)
                                        "Recorded without the sled's own weight"
                                    else "It is not recorded whether the sled is included"
                                station == HyroxStation.FARMERS_CARRY ->
                                    if (fact.loadBasis == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT)
                                        null
                                    else "Recorded without saying it is the weight in each hand"
                                else -> null
                            }
                        StationEffort(
                            station,
                            session.id(),
                            set.id(),
                            session.startedAt(),
                            CalendarDates.atOffset(session.startedAt(), session.offset()),
                            set.distanceMetres() ?: measures?.metres,
                            set.reps().takeIf { it > 0 } ?: measures?.repetitions,
                            set.durationSeconds() ?: measures?.seconds,
                            load.takeIf { problem == null },
                            problem,
                        )
                    }
            }
            .sortedByDescending { it.at.getEpochSecond() }

    fun of(race: HyroxRace, sessions: List<StrengthSession>, today: LocalDate): List<Station> {
        val all =
            efforts(sessions)
                .filter {
                    val age = today.toEpochDay() - it.date.toEpochDay()
                    age in 0..CURRENT_DAYS
                }
                .groupBy { it.station }
        return HyroxStation.entries.map { station ->
            val own = all[station].orEmpty()
            val confidence = race.confidence[station]
            Station(
                station,
                race.prescription(station),
                when {
                    own.isNotEmpty() -> State.KNOWN
                    confidence != null -> State.ESTIMATED
                    else -> State.NOT_ASSESSED
                },
                own,
                confidence,
                station in race.equipment,
            )
        }
    }
}

/** 0.35: whether the time, training and evidence suit the aim. In words; never a probability. */
object HyroxFeasibility {
    enum class State(val label: String) {
        COMPLETION("Getting ready to finish"),
        PERFORMANCE("Training for a time"),
        AMBITIOUS("Ambitious"),
        INSUFFICIENT("Not enough known yet"),
        LIMITED("Limited preparation"),
    }

    enum class Topic(val label: String) {
        TIME("Time"),
        RUNNING("Running"),
        STATIONS("Stations"),
        EQUIPMENT("Equipment"),
        STRENGTH("Strength"),
        RACES("Other races"),
        TARGET("Target time"),
    }

    data class Finding(val topic: Topic, val text: String, val limits: Boolean)

    data class Assessment(
        val state: State,
        val summary: String,
        val findings: List<Finding>,
        val suggestions: List<String>,
    )

    data class Inputs(
        val today: LocalDate,
        val raceDate: LocalDate,
        val targetSeconds: Long? = null,
        /** Recorded kilometres a week lately; null when there is no usable history. */
        val weeklyKm: Double? = null,
        val longestRunKm: Double? = null,
        val runsPerWeek: Int? = null,
        /** Names of active strength goals. */
        val strengthGoals: List<String> = emptyList(),
        /** Other races ahead, with how many days before (negative) or after this one they are. */
        val otherRaces: List<Pair<String, Long>> = emptyList(),
        /** The app's own range from comparable results, when there is enough; see the time plan. */
        val estimate: LongRange? = null,
    )

    fun assess(
        race: HyroxRace,
        stations: List<HyroxAssessment.Station>,
        inputs: Inputs,
    ): Assessment {
        val findings = mutableListOf<Finding>()
        val suggestions = mutableListOf<String>()
        fun note(topic: Topic, limits: Boolean, text: String) {
            findings += Finding(topic, text, limits)
        }
        val weeks = (inputs.raceDate.toEpochDay() - inputs.today.toEpochDay()) / 7
        when {
            weeks < 4 -> {
                note(
                    Topic.TIME,
                    true,
                    "$weeks full ${if (weeks == 1L) "week" else "weeks"} to the race. That is time to get used to the stations and stay fresh, not to build fitness.",
                )
                suggestions += "Aim to finish, or choose a later race for a target."
            }
            weeks < 8 ->
                note(
                    Topic.TIME,
                    race.beginner,
                    "$weeks weeks to the race: a short preparation with one main block.",
                )
            else -> note(Topic.TIME, false, "$weeks weeks to the race.")
        }
        val km = inputs.weeklyKm
        val long = inputs.longestRunKm
        when {
            km == null ->
                note(
                    Topic.RUNNING,
                    true,
                    "No recent running is recorded, so your running is unknown.",
                )
            km < 10 || (long ?: 0.0) < 5 -> {
                note(
                    Topic.RUNNING,
                    true,
                    "The race has 8 km of running between stations. Your recent running is below what usually prepares for that.",
                )
                suggestions += "Build easy running first. It is the largest part of the race."
            }
            else -> note(Topic.RUNNING, false, "Your recent running is a base to build on.")
        }
        if ((inputs.runsPerWeek ?: 3) < 2) {
            note(Topic.RUNNING, true, "One run a week leaves little running practice.")
            suggestions += "Add a second easy run if your week allows."
        }
        val missing = stations.filter { !it.equipment }.map { it.station.label.lowercase() }
        if (missing.isNotEmpty()) {
            note(
                Topic.EQUIPMENT,
                true,
                "You cannot train the real ${list(missing)}. Other exercises build similar strength, but not the station itself.",
            )
            suggestions +=
                "Find one session with the real ${list(missing)} before race day, even at another gym."
        }
        val unknown = stations.filter { it.state == HyroxAssessment.State.NOT_ASSESSED }
        val recorded = stations.count { it.state == HyroxAssessment.State.KNOWN }
        if (unknown.isNotEmpty())
            note(
                Topic.STATIONS,
                false,
                "$recorded of 8 stations have a recent result. The rest are found out in training; no test is needed first.",
            )
        else note(Topic.STATIONS, false, "$recorded of 8 stations have a recent result.")
        val heavy =
            stations.filter { s ->
                s.prescription.loadKg != null &&
                    s.efforts
                        .mapNotNull { it.loadKg }
                        .maxOrNull()
                        ?.let { it < s.prescription.loadKg * .6 } == true
            }
        if (heavy.isNotEmpty())
            note(
                Topic.STRENGTH,
                true,
                "Your heaviest recent ${list(heavy.map { it.station.label.lowercase() })} is well below the race load.",
            )
        if (race.gymDays == 1) {
            note(Topic.TIME, true, "One gym day has to hold both strength and stations.")
            suggestions += "A second gym day would let you train strength and stations separately."
        }
        if (inputs.strengthGoals.isNotEmpty())
            note(
                Topic.STRENGTH,
                false,
                "${list(inputs.strengthGoals)} stays a goal. Its lifts keep their place; progress may be slower while stations and running grow.",
            )
        for ((name, days) in inputs.otherRaces.filter { it.second in -21L..21L }) {
            val apart = kotlin.math.abs(days)
            note(
                Topic.RACES,
                apart < 14,
                "$name is $apart ${if (apart == 1L) "day" else "days"} ${if (days < 0) "before" else "after"} this race, so one of them will not get your best training.",
            )
            if (apart < 14) suggestions += "Choose which matters more and set its priority to A."
        }
        val target = inputs.targetSeconds
        val estimate = inputs.estimate
        if (target != null)
            when {
                estimate == null ->
                    note(
                        Topic.TARGET,
                        false,
                        "There is not enough to say if this target is realistic. It is kept as your plan.",
                    )
                target < estimate.first * .97 ->
                    note(
                        Topic.TARGET,
                        true,
                        "Your target is faster than your recorded results point to today.",
                    )
                else ->
                    note(Topic.TARGET, false, "Your target is in reach of your recorded results.")
            }
        val limited = findings.filter { it.limits }.map { it.topic }.toSet()
        val state =
            when {
                weeks < 4 || Topic.RUNNING in limited && km != null -> State.LIMITED
                target != null && estimate == null || km == null -> State.INSUFFICIENT
                target != null && Topic.TARGET in limited -> State.AMBITIOUS
                limited.size >= 3 -> State.LIMITED
                target != null -> State.PERFORMANCE
                else -> State.COMPLETION
            }
        return Assessment(
            state,
            when (state) {
                State.COMPLETION -> "Your time and training suit preparing to finish well."
                State.PERFORMANCE -> "Your results support training towards your target."
                State.AMBITIOUS ->
                    "You can train towards this target, but your results are not there yet."
                State.INSUFFICIENT ->
                    "The programme can start now. A few recorded runs and stations will make it more personal."
                State.LIMITED ->
                    "You can prepare, but with limits. Finishing comfortably is a good aim."
            },
            findings,
            suggestions.distinct(),
        )
    }

    internal fun list(items: List<String>): String =
        when (items.size) {
            0 -> ""
            1 -> items.single()
            else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
        }
}
