package org.racedaydreams.domain.recovery

import org.racedaydreams.domain.race.RaceSeason
import org.racedaydreams.domain.recovery.HybridCoordination.Advice
import org.racedaydreams.domain.recovery.HybridCoordination.Kind
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.CheckIn
import org.racedaydreams.domain.wellbeing.CheckInGuidance
import org.racedaydreams.domain.wellbeing.Feeling

/**
 * How a coaching note is presented over time. [HybridCoordination] alone decides what is worth
 * saying; this only remembers what the athlete has read, so an unchanged note interrupts once and
 * then waits quietly. Nothing here removes a note, and nothing here changes training.
 */
object NoteLifecycle {
    enum class Standing(val label: String?, val full: Boolean) {
        NEW("New", true),
        /** Seen or answered before, but a race or tiredness has since come into it. */
        CHANGED("Something has changed", true),
        /** About one day, and that day is today. */
        TODAY(null, true),
        /** Still open after a while. */
        REMINDER("Still open", true),
        /** Read, not answered, and nothing new: one quiet line. */
        OPEN(null, false),
        /** The athlete keeps it as planned. */
        KEPT(null, false),
    }

    /** What is remembered about one note. Days are epoch days. */
    data class Record(
        val key: String,
        val lastSeen: Long,
        val lastFull: Long,
        val standing: Standing,
        val basis: Set<String>,
        val keptBasis: Set<String>? = null,
    )

    data class Shown(val advice: Advice, val standing: Standing)

    /** A race this close makes an old answer worth asking about again. */
    const val RACE_DAYS = 14L
    /** A missing rest day matters more the longer it lasts, but not every week (0.41). */
    const val REST_REMINDER_DAYS = 14L
    const val REMINDER_DAYS = 14L
    /** 0.41: the same training days clash every week, so that is not news again so soon. */
    const val WEEKLY_REMINDER_DAYS = 28L
    /** 0.41: old notes take turns; only one of them is repeated in a week. */
    const val REMINDER_GAP_DAYS = 7L
    /** Not seen for this long, a weekly clash is news again. */
    const val FORGOTTEN_DAYS = 28L
    private const val MOST = 40

    /** The circumstances that can make the same note mean something else. */
    fun basis(season: RaceSeason, checkIns: List<CheckIn>, today: LocalDate): Set<String> =
        buildSet {
            season
                .ahead(today)
                .filter { it.date.toEpochDay() - today.toEpochDay() <= RACE_DAYS }
                .forEach { add("race ${it.id} ${it.date} ${it.priority}") }
            CheckInGuidance.current(checkIns, today)
                ?.takeIf { it.feeling != Feeling.GOOD }
                ?.let { add("feeling ${it.feeling}") }
        }

    /** How each note stands today. Notes to show in full come first, otherwise in their order. */
    fun standings(
        notes: List<Advice>,
        records: List<Record>,
        kept: Set<String>,
        basis: Set<String>,
        today: LocalDate,
    ): List<Shown> {
        val known = records.associateBy { it.key }
        val shown =
            notes.map { Shown(it, standing(it, known[it.key], it.key in kept, basis, today)) }
        // Something shown in full within the last days leaves no room for an old note again.
        val day = today.toEpochDay()
        val recent = records.any { it.lastFull < day && day - it.lastFull < REMINDER_GAP_DAYS }
        var room = !recent
        return shown
            .map {
                val repeated =
                    it.standing == Standing.REMINDER && known[it.advice.key]?.lastFull != day
                if (!repeated || it.advice.kind == Kind.NO_REST_DAY) it
                else if (room) it.also { room = false } else it.copy(standing = Standing.OPEN)
            }
            .sortedBy { if (it.standing == Standing.TODAY) 0 else if (it.standing.full) 1 else 2 }
    }

    /** What is worth asking about again after "Keep as planned": tiredness, or the main race. */
    private fun reopens(circumstance: String) =
        !circumstance.startsWith("race ") || circumstance.endsWith(" A")

    private fun standing(
        note: Advice,
        record: Record?,
        kept: Boolean,
        basis: Set<String>,
        today: LocalDate,
    ): Standing {
        val day = today.toEpochDay()
        // An answer given before 0.38 has no circumstances to compare, and stands.
        if (
            kept &&
                (record?.keptBasis == null || basis.none { it !in record.keptBasis && reopens(it) })
        )
            return Standing.KEPT
        if (record == null || day - record.lastSeen > FORGOTTEN_DAYS)
            return if (kept) Standing.CHANGED else Standing.NEW
        if (basis.any { it !in record.basis }) return Standing.CHANGED
        // The same all day, so nothing shrinks between two looks at Home.
        if (record.lastFull == day) return record.standing
        val since = day - record.lastFull
        return when {
            (note.kind == Kind.RACE_NEAR || note.kind == Kind.AFTER_RACE) && note.date == today ->
                Standing.TODAY
            since >=
                when {
                    note.kind == Kind.NO_REST_DAY -> REST_REMINDER_DAYS
                    note.weekly -> WEEKLY_REMINDER_DAYS
                    else -> REMINDER_DAYS
                } ->
                Standing.REMINDER
            else -> Standing.OPEN
        }
    }

    /** What to remember after [shown] was on Home. The same input gives the same records. */
    fun seen(
        shown: List<Shown>,
        records: List<Record>,
        basis: Set<String>,
        today: LocalDate,
    ): List<Record> {
        val day = today.toEpochDay()
        val known = records.associateBy { it.key }
        // Home has room for one note in full. Any other waits for its own turn.
        val full = shown.firstOrNull { it.standing.full }?.advice?.key
        val now =
            shown.mapNotNull { (note, standing) ->
                val old = known[note.key]
                when {
                    note.key == full ->
                        Record(
                            note.key,
                            day,
                            day,
                            standing,
                            old?.basis.orEmpty() + basis,
                            old?.keptBasis,
                        )
                    standing.full -> old
                    else -> old?.copy(lastSeen = day)
                }
            }
        val keys = now.map { it.key }.toSet()
        val others =
            records.filter {
                it.key !in keys && (it.keptBasis != null || day - it.lastSeen <= FORGOTTEN_DAYS)
            }
        return (others + now).takeLast(MOST)
    }

    /** "Not now": the note waits quietly until something changes or its reminder is due. */
    fun later(
        key: String,
        records: List<Record>,
        basis: Set<String>,
        today: LocalDate,
    ): List<Record> {
        val day = today.toEpochDay()
        val old = records.firstOrNull { it.key == key }
        return records.filter { it.key != key } +
            Record(key, day, day, Standing.OPEN, old?.basis.orEmpty() + basis, old?.keptBasis)
    }

    /** "Keep as planned", with the circumstances it was answered in. */
    fun keep(
        key: String,
        records: List<Record>,
        basis: Set<String>,
        today: LocalDate,
    ): List<Record> =
        later(key, records, basis, today).map {
            if (it.key == key) it.copy(keptBasis = basis) else it
        }

    /** Takes back "Keep as planned", so the note shows in full again. */
    fun reopen(key: String, records: List<Record>): List<Record> = records.filter { it.key != key }

    /** What a kept note was about, in words, or null when its day has passed. */
    fun describe(key: String, today: LocalDate): String? {
        val parts = key.split(':')
        val kind = Kind.entries.firstOrNull { it.name == parts.first() } ?: return null
        val name =
            when (kind) {
                Kind.RACE_NEAR -> "Training close to a race"
                Kind.AFTER_RACE -> "Training soon after a race"
                Kind.LEGS_AND_RUN -> "Leg work close to a hard run"
                Kind.GRIP_AND_PULL -> "Climbing close to pulling work"
                Kind.NO_EASIER_DAY -> "A week without an easier day"
                Kind.LEG_DAYS_IN_A_ROW -> "Hard leg days in a row"
                Kind.NO_REST_DAY -> "Two weeks without a rest day"
            }
        if (parts.getOrNull(1) != "weekly") {
            val (year, month, day) =
                parts[1].split('-').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 }
                    ?: return null
            val date = CalendarDates.of(year, month, day)
            return name.takeIf { date.toEpochDay() >= today.toEpochDay() }
        }
        val days =
            parts
                .getOrNull(2)
                ?.split('+')
                .orEmpty()
                .map { it.substringAfter('-') }
                .distinct()
                .sortedBy { DAYS.indexOf(it) }
                .map { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
        return if (days.isEmpty()) name else "$name: ${days.joinToString(" and ")}, every week"
    }

    private val DAYS =
        listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")

    /** One line for each record. A line that cannot be read is left out, never an error. */
    fun encode(records: List<Record>): String =
        records.joinToString("\n") {
            listOf(
                    it.key,
                    it.lastSeen,
                    it.lastFull,
                    it.standing.name,
                    it.basis.sorted().joinToString("|"),
                    it.keptBasis?.sorted()?.joinToString("|", prefix = "=").orEmpty(),
                )
                .joinToString("\t")
        }

    fun decode(text: String?): List<Record> =
        text.orEmpty().split('\n').mapNotNull { line ->
            val part = line.split('\t')
            if (part.size != 6) return@mapNotNull null
            fun set(value: String) = value.split('|').filter { it.isNotEmpty() }.toSet()
            Record(
                part[0],
                part[1].toLongOrNull() ?: return@mapNotNull null,
                part[2].toLongOrNull() ?: return@mapNotNull null,
                Standing.entries.firstOrNull { it.name == part[3] } ?: return@mapNotNull null,
                set(part[4]),
                part[5].takeIf { it.startsWith("=") }?.let { set(it.drop(1)) },
            )
        }
}
