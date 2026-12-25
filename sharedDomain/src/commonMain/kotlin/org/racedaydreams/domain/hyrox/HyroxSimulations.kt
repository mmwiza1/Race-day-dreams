package org.racedaydreams.domain.hyrox

import kotlin.math.abs
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.35: rehearsals of a race, what they were in the end, and when they fit (19A §7). */
object HyroxSimulations {
    enum class Type(val label: String, val explanation: String) {
        PRACTICE(
            "Station practice",
            "Two to four stations with rest. It teaches the movements and costs little.",
        ),
        SHORT(
            "Short runs and stations",
            "Short runs with one or two stations after them. It teaches your legs to run tired.",
        ),
        PART(
            "Part of the race",
            "Up to four runs and four stations, in race order. A good rehearsal for most people.",
        ),
        REDUCED(
            "Whole race, reduced",
            "All eight runs and stations with less distance or work. It teaches the order and pacing.",
        ),
        FULL(
            "Whole race at race amounts",
            "Eight 1 km runs and every station in full. It is very tiring and is never required.",
        ),
    }

    /** What the athlete chose. Practice and short sessions use the usual builder instead. */
    data class Setup(
        val stations: List<HyroxStation>,
        val runMetres: Int = 1000,
        /** Share of the race's work at each station. */
        val share: Double = 1.0,
    ) {
        init {
            require(stations.isNotEmpty() && stations.toSet().size == stations.size) {
                "Choose the stations."
            }
            require(stations == stations.sortedBy { it.ordinal }) { "Keep the race order." }
            require(runMetres in 200..1000) { "Choose a run of 200 m to 1 km." }
            require(share in 0.25..1.0) { "Choose a quarter to all of the race work." }
        }

        val full: Boolean = stations.size == 8 && runMetres == 1000 && share == 1.0
    }

    /** Station work at [share] of the race, in round numbers. */
    fun amount(prescription: HyroxPrescription, share: Double): Int {
        val race = prescription.metres ?: prescription.repetitions!!
        if (share >= 1) return race
        val step = if (race >= 500) 50 else 5
        return maxOf(step, (race * share / step).toInt() * step)
    }

    enum class Outcome(val label: String) {
        STANDARD("Full simulation at race standard"),
        MODIFIED("Modified simulation"),
        PART("Part simulation"),
        UNFINISHED("Unfinished simulation"),
    }

    data class Completed(
        val workoutId: String,
        val date: LocalDate,
        val outcome: Outcome,
        /** What was different from the race, in words. Empty only for [Outcome.STANDARD]. */
        val differences: List<String>,
        val time: BlockParts.Time,
    )

    /**
     * What a recorded simulation really was, read from the work that was saved, never from its
     * title. A session with anything less than the race's work is never called a full one, and none
     * is ever a race result.
     */
    fun completed(session: StrengthSession, race: HyroxRace): Completed? {
        val record = session.blocks().firstOrNull { it.block.purpose.simulation } ?: return null
        val differences = mutableListOf<String>()
        val sets =
            session
                .exercises()
                .flatMap { row -> row.sets().map { row.exercise().id() to it } }
                .filter { it.second.id() in record.setIds && !it.second.warmUp() }
        val runs =
            sets
                .filter { RunSegment.matches(it.first) }
                .map { it.second.distanceMetres() ?: it.second.measures()?.metres }
        val efforts = HyroxAssessment.efforts(listOf(session)).filter { it.setId in record.setIds }
        val planned = record.stations.count { !RunSegment.matches(it.exercise().id()) }
        // Race distance, allowing for a watch or treadmill that rounds.
        val longRuns = runs.count { it != null && it >= 990.0 }
        if (runs.size < 8) differences += "${runs.size} of 8 runs"
        else if (longRuns < 8) differences += "Runs shorter than 1 km or without a distance"
        val byStation = efforts.groupBy { it.station }
        if (byStation.size < 8) differences += "${byStation.size} of 8 stations"
        for ((station, rows) in byStation.entries.sortedBy { it.key.ordinal }) {
            val p = race.prescription(station)
            if (rows.none { it.fullDistance(p) }) differences += "${station.label}: less work"
            else if (rows.none { it.fullDistance(p) && it.raceLoad(p) })
                differences +=
                    if (rows.any { it.loadKg == null }) "${station.label}: load not confirmed"
                    else "${station.label}: lighter than the race"
        }
        if (record.segments.isNotEmpty()) {
            val order =
                record.segments
                    .filter { it.kind == BlockPart.Kind.WORK }
                    .sortedBy { it.startMillis }
                    .mapNotNull { part ->
                        record.stations
                            .firstOrNull { it.id() == part.slotId }
                            ?.let { HyroxStation.of(it.exercise().id()) }
                    }
            if (order != order.sortedBy { it.ordinal }) differences += "Another order"
        }
        val finished = record.outcome == BlockOutcome.COMPLETED
        return Completed(
            session.id(),
            CalendarDates.atOffset(session.startedAt(), session.offset()),
            when {
                !finished -> Outcome.UNFINISHED
                differences.isEmpty() -> Outcome.STANDARD
                planned >= 8 -> Outcome.MODIFIED
                else -> Outcome.PART
            },
            differences,
            BlockParts.time(record, session),
        )
    }

    /** All recorded simulations, newest first. */
    fun history(sessions: List<StrengthSession>, race: HyroxRace): List<Completed> =
        sessions
            .distinctBy { it.id() }
            .sortedByDescending { it.startedAt().getEpochSecond() }
            .mapNotNull { completed(it, race) }

    /**
     * The workout for one kind, to review before anything starts. [setup] belongs to a part or a
     * whole simulation; practice and short sessions choose stations the way the programme does.
     */
    fun build(
        type: Type,
        setup: Setup?,
        minutes: Int,
        situation: Situation,
        equipment: Set<ExerciseMetadata.Equipment>,
        excluded: Set<String>,
        id: String,
        now: Instant,
    ): HyroxSessions.Session {
        val race = requireNotNull(situation.race.hyrox) { "Choose a HYROX race." }
        val recent = situation.sessions.count { row -> row.blocks().any { it.block.purpose.hyrox } }
        val request =
            HyroxSessions.Request(
                when (type) {
                    Type.PRACTICE -> HyroxSessions.Kind.STATIONS
                    Type.SHORT -> HyroxSessions.Kind.MIXED
                    Type.PART -> HyroxSessions.Kind.PART
                    Type.REDUCED,
                    Type.FULL -> HyroxSessions.Kind.FULL
                },
                race,
                HyroxPhase.SPECIFIC,
                minutes,
                situation.today,
                HyroxAssessment.of(race, situation.sessions, situation.today),
                equipment,
                excluded,
                // Moves on with every workout, so repeated practice covers all stations.
                turn = recent,
                lastTurn = lastTurns(situation),
                runLevel = HyroxProgramme.runLevel(situation.sessions, situation.today),
                ease = situation.tired || situation.recovering,
                setup =
                    when (type) {
                        Type.PRACTICE,
                        Type.SHORT -> null
                        Type.FULL -> Setup(HyroxStation.entries)
                        else -> requireNotNull(setup) { "Choose the stations." }
                    },
            )
        return requireNotNull(HyroxSessions.build(id, 1, now, request)) {
            "Nothing useful fits with this time and equipment. Choose more minutes or other stations."
        }
    }

    /** When each station was last trained, as a turn number that [HyroxSessions.choose] reads. */
    private fun lastTurns(s: Situation): Map<HyroxStation, Int> {
        val order =
            s.sessions
                .filter { row -> row.blocks().any { it.block.purpose.hyrox } }
                .sortedBy { it.startedAt().getEpochSecond() }
        return order
            .flatMapIndexed { index, row ->
                HyroxAssessment.efforts(listOf(row)).map { it.station to index }
            }
            .toMap()
    }

    data class Fit(
        val type: Type,
        /** Reasons to choose something smaller today. The athlete may still go ahead. */
        val cautions: List<String>,
        val suggested: Boolean,
    )

    data class Situation(
        val today: LocalDate,
        val race: SeasonRace,
        val sessions: List<StrengthSession> = emptyList(),
        val otherRaces: List<Pair<String, LocalDate>> = emptyList(),
        /** The athlete says they are tired, sore or unwell. */
        val tired: Boolean = false,
        /** Still inside the easy days after a race. */
        val recovering: Boolean = false,
    )

    /** How each kind fits today. One is suggested; nothing is forbidden or scheduled by asking. */
    fun fits(s: Situation): List<Fit> {
        val details = s.race.hyrox ?: return emptyList()
        val day = s.today.toEpochDay()
        val before = s.race.date.toEpochDay() - day
        fun ago(session: StrengthSession) =
            day - CalendarDates.atOffset(session.startedAt(), session.offset()).toEpochDay()
        val hyrox = s.sessions.filter { row -> row.blocks().any { it.block.purpose.hyrox } }
        val recent = hyrox.count { ago(it) in 0..42 }
        val lastPart =
            s.sessions
                .filter { row -> row.blocks().any { it.block.purpose.simulation } }
                .map(::ago)
                .filter { it >= 0 }
                .minOrNull()
        val whole =
            s.sessions
                .filter { row ->
                    row.blocks().any { it.block.purpose == WorkoutBlock.Purpose.FULL_SIMULATION }
                }
                .map(::ago)
                .filter { it in 0..90 }
                .minOrNull()
        val near =
            s.otherRaces
                .map { it.first to it.second.toEpochDay() - day }
                .filter { abs(it.second) <= 14 }
                .minByOrNull { abs(it.second) }
        val cautions =
            Type.entries.associateWith { type ->
                buildList {
                    val hard = type.ordinal >= Type.PART.ordinal
                    val all = type.ordinal >= Type.REDUCED.ordinal
                    if (s.recovering && type != Type.PRACTICE)
                        add("You are still in the easy days after a race.")
                    if (s.tired && type != Type.PRACTICE) add("You said you are not feeling fresh.")
                    if (before in 0..4 && type != Type.PRACTICE)
                        add("Your race is in $before ${if (before == 1L) "day" else "days"}.")
                    else if (hard && before in 0..10)
                        add("Your race is in $before days. A rehearsal now would cost freshness.")
                    else if (all && before in 0..20)
                        add("A whole rehearsal is best 3 to 4 weeks before the race.")
                    if (hard && lastPart != null && lastPart < 12)
                        add(
                            "You did a simulation ${if (lastPart == 0L) "today" else if (lastPart == 1L) "yesterday" else "$lastPart days ago"}. Every second week is enough."
                        )
                    if (type == Type.FULL && whole != null)
                        add("You already did a whole simulation in this preparation.")
                    if (hard && recent < 4)
                        add(
                            "You have $recent recent HYROX ${if (recent == 1) "workout" else "workouts"}. Learn the stations in smaller sessions first."
                        )
                    if (type == Type.FULL && details.beginner)
                        add(
                            "A first race does not need a full simulation. Part of it teaches the same."
                        )
                    if (hard && near != null)
                        add(
                            if (near.second >= 0) "${near.first} is in ${near.second} days."
                            else "${near.first} was ${-near.second} days ago."
                        )
                }
            }
        // A full one is only ever the athlete's own idea.
        val best =
            listOf(Type.PART, Type.SHORT, Type.PRACTICE).firstOrNull {
                cautions.getValue(it).isEmpty()
            } ?: Type.PRACTICE
        return Type.entries.map { Fit(it, cautions.getValue(it), it == best) }
    }
}

/** 0.35: what a rehearsal can teach, and what the app cannot judge. */
object HyroxRehearsal {
    data class Tip(val title: String, val text: String)

    val tips: List<Tip> =
        listOf(
            Tip("Order", "Each 1 km run is followed by one station, always in the same order."),
            Tip(
                "From run to station",
                "Ease the last steps of the run, breathe, and know your first movement before you arrive.",
            ),
            Tip(
                "From station to run",
                "Walk out if you need to, then take short steps. Find your effort before your speed.",
            ),
            Tip(
                "Equipment",
                "Try the real sled, SkiErg, rower and wall-ball target before race day. Set the damper and the foot straps yourself.",
            ),
            Tip(
                "Breaks",
                "Plan short breaks in the carry, lunges and wall balls before you have to stop.",
            ),
            Tip(
                "Movement standards",
                "Read the rulebook and film a set, or ask a coach. The app cannot see you move, so it never says whether a repetition counts.",
            ),
        )
}
