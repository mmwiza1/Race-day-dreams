package org.racedaydreams.domain.hyrox

import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.time.LocalDate

enum class HyroxExperience(val label: String, val explanation: String) {
    FIRST("My first HYROX", "New to HYROX, or to training like this"),
    SOME("I have done one or two", "Used to running and gym training together"),
    EXPERIENCED("I race regularly", "Several races, and regular station training"),
}

/** What the athlete says about a station they have not recorded here. Never used as a result. */
enum class StationConfidence(val label: String) {
    NEW("New to it"),
    PRACTISED("I have practised it"),
    RACE_READY("I can do the race amount"),
}

/** Times from a finished race. A missing split stays missing; none is worked out from others. */
data class HyroxResult(
    val finishSeconds: Long?,
    val runSeconds: Map<Int, Long> = emptyMap(),
    val stationSeconds: Map<HyroxStation, Long> = emptyMap(),
    /** All time between runs and stations together, as event results show it. */
    val roxzoneSeconds: Long? = null,
    /** Already part of the finishing time. */
    val penaltySeconds: Long? = null,
    /** False when the race was stopped or parts were not done. */
    val finished: Boolean = true,
    val notes: String = "",
) {
    init {
        require(finishSeconds == null || finishSeconds in 1..86400) { "Check the finishing time." }
        require(finished || finishSeconds == null) {
            "Leave the finishing time out when you did not finish."
        }
        require(runSeconds.keys.all { it in 1..8 }) { "A HYROX race has eight runs." }
        val parts =
            runSeconds.values +
                stationSeconds.values +
                listOfNotNull(roxzoneSeconds, penaltySeconds)
        require(parts.all { it in 0..86400 }) { "Check the times." }
        require((runSeconds.values + stationSeconds.values).all { it > 0 }) {
            "Leave a time out when you do not know it."
        }
        val known = runSeconds.values.sum() + stationSeconds.values.sum() + (roxzoneSeconds ?: 0)
        // Event results round each split, so allow a second for every part.
        require(finishSeconds == null || known <= finishSeconds + 17) {
            "The parts add up to more than the finishing time."
        }
        require(notes.length <= 2000) { "Notes can hold 2,000 characters." }
    }

    /** Null until all eight are known. */
    val totalRunSeconds: Long?
        get() = runSeconds.takeIf { it.size == 8 }?.values?.sum()

    val totalStationSeconds: Long?
        get() = stationSeconds.takeIf { it.size == 8 }?.values?.sum()

    /** Known only when the event gave it, or when every other part is known. */
    val transitionSeconds: Long?
        get() =
            roxzoneSeconds
                ?: finishSeconds?.let { all ->
                    val run = totalRunSeconds ?: return@let null
                    val work = totalStationSeconds ?: return@let null
                    (all - run - work).takeIf { it >= 0 }
                }
}

/** 0.35: what makes a season race a HYROX race. Kept inside the race, never beside it. */
data class HyroxRace(
    val division: HyroxDivision,
    /** The rules this race was made with; see [HyroxStandards]. */
    val standardId: String,
    val experience: HyroxExperience,
    /** Gym days a week the athlete can give; runs come from their running days. */
    val gymDays: Int = 2,
    val sessionMinutes: Int = 60,
    /** Stations whose real equipment the athlete can use. */
    val equipment: Set<HyroxStation> = HyroxStation.entries.toSet(),
    val confidence: Map<HyroxStation, StationConfidence> = emptyMap(),
    /** The athlete asked for one full simulation. Never assumed. */
    val fullSimulation: Boolean = false,
    /** Injuries, travel and anything else, in the athlete's words. Shown, not interpreted. */
    val constraints: String = "",
    val result: HyroxResult? = null,
) {
    init {
        require(HyroxStandards.find(standardId) != null) {
            "This race uses rules this version of the app does not have."
        }
        require(gymDays in 1..6) { "Choose 1 to 6 gym days." }
        require(sessionMinutes in 20..120) { "Choose sessions of 20 to 120 minutes." }
        require(constraints.length <= 1000) { "Keep this to 1,000 characters." }
    }

    val standard: HyroxStandard
        get() = HyroxStandards.find(standardId)!!

    fun prescription(station: HyroxStation): HyroxPrescription =
        standard.prescription(station, division)

    val beginner: Boolean
        get() = experience == HyroxExperience.FIRST

    companion object {
        /** A sensible start for a new race; the athlete confirms or changes everything. */
        fun starting(division: HyroxDivision): HyroxRace =
            HyroxRace(division, HyroxStandards.latest.id, HyroxExperience.FIRST)
    }
}

/** Where a preparation stands. Counted back from the race; short ones drop the early phases. */
enum class HyroxPhase(val label: String, val aim: String) {
    GENERAL("General preparation", "Easy running, all-round strength and learning the stations."),
    BUILD("Station and strength", "Stronger lifts, longer station work and first runs after it."),
    SPECIFIC("Race-specific", "Runs and stations together, closer to race order and loads."),
    TAPER("Taper", "Less work, some race effort, and rest."),
}

/** 0.35: phase lengths. Coaching convention and product policy, not physiology; see 19A §4. */
object HyroxPhases {
    data class Span(val phase: HyroxPhase, val start: LocalDate, val end: LocalDate)

    /** From [start] to the day before [race], oldest first; empty when the race is not ahead. */
    fun plan(
        start: LocalDate,
        race: LocalDate,
        beginner: Boolean,
        priority: RacePriority = RacePriority.A,
    ): List<Span> {
        val days = race.toEpochDay() - start.toEpochDay()
        if (days <= 0) return emptyList()
        val weeks = days / 7
        val taper = minOf(days, HyroxTaper.days(weeks, beginner, priority))
        val before = days - taper
        val specific =
            minOf(
                before,
                when {
                    weeks < 8 -> 21L
                    weeks < 12 -> 28L
                    else -> 35L
                },
            )
        val left = before - specific
        val build =
            when {
                weeks < 8 -> left
                weeks < 12 -> maxOf(0L, left - 14)
                else -> minOf(left, if (weeks >= 16) 42L else 28L)
            }
        val spans = mutableListOf<Span>()
        var from = start
        for ((phase, length) in
            listOf(
                HyroxPhase.GENERAL to left - build,
                HyroxPhase.BUILD to build,
                HyroxPhase.SPECIFIC to specific,
                HyroxPhase.TAPER to taper,
            )) if (length > 0) {
            spans += Span(phase, from, from.plusDays(length - 1))
            from = from.plusDays(length)
        }
        return spans
    }

    fun on(
        date: LocalDate,
        start: LocalDate,
        race: LocalDate,
        beginner: Boolean,
        priority: RacePriority = RacePriority.A,
    ): HyroxPhase? =
        plan(start, race, beginner, priority)
            .firstOrNull {
                date.toEpochDay() >= it.start.toEpochDay() &&
                    date.toEpochDay() <= it.end.toEpochDay()
            }
            ?.phase
}

val SeasonRace.isHyrox: Boolean
    get() = hyrox != null
