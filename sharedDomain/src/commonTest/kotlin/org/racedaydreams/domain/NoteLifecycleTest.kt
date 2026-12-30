package org.racedaydreams.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.recovery.HybridCoordination.Advice
import org.racedaydreams.domain.recovery.HybridCoordination.Kind
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.recovery.NoteLifecycle.Standing
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

/** 0.38: an unchanged note interrupts once; a changed one returns; none is ever lost. */
class NoteLifecycleTest {
    private val monday = CalendarDates.of(2027, 3, 1)
    private var records = emptyList<NoteLifecycle.Record>()
    private var kept = emptySet<String>()

    private fun note(kind: Kind, date: LocalDate, id: String = "s") =
        Advice(
            kind,
            date,
            listOf(Session(Sport.STRENGTH, id, date, "Legs", emptySet())),
            "h",
            "w",
            emptyList(),
        )

    /** One morning: what Home shows, remembered as if it had been read. */
    private fun morning(day: LocalDate, basis: Set<String> = emptySet(), vararg notes: Advice) =
        NoteLifecycle.standings(notes.toList(), records, kept, basis, day)
            .also { records = NoteLifecycle.seen(it, records, basis, day) }
            .map { it.standing }

    @Test
    fun anUnansweredNoteIsFullOnceThenQuietThenAReminder() {
        val rest = note(Kind.NO_REST_DAY, monday)
        // 0.41: every second week, because a weekly repeat of the same words is only noise.
        val weeks = (0L..15L).map { morning(monday.plusDays(it), notes = arrayOf(rest)).single() }
        assertEquals(
            listOf(Standing.NEW) + List(13) { Standing.OPEN } + Standing.REMINDER + Standing.OPEN,
            weeks,
        )
    }

    /** 0.41: two old notes never come back in the same week, and none is lost. */
    @Test
    fun oldNotesTakeTurns() {
        val notes =
            arrayOf(
                note(Kind.LEGS_AND_RUN, monday.plusDays(2)),
                note(Kind.GRIP_AND_PULL, monday.plusDays(3)),
            )
        val full = mutableListOf<Long>()
        for (day in 0L..80L) {
            val shown =
                NoteLifecycle.standings(
                    notes.toList(),
                    records,
                    kept,
                    emptySet(),
                    monday.plusDays(day),
                )
            assertEquals(2, shown.size)
            if (shown.any { it.standing == Standing.REMINDER }) full += day
            records = NoteLifecycle.seen(shown, records, emptySet(), monday.plusDays(day))
        }
        assertTrue(full.size >= 4, "$full")
        assertTrue(full.zipWithNext().all { (a, b) -> b - a >= 7 }, "$full")
    }

    @Test
    fun itStaysTheSameAllDay() {
        val rest = note(Kind.NO_REST_DAY, monday)
        repeat(3) { assertEquals(Standing.NEW, morning(monday, notes = arrayOf(rest)).single()) }
    }

    @Test
    fun aNoteAboutARaceSpeaksUpAgainOnItsDay() {
        val near = note(Kind.RACE_NEAR, monday.plusDays(2))
        val seen = (0L..2L).map { morning(monday.plusDays(it), notes = arrayOf(near)).single() }
        assertEquals(listOf(Standing.NEW, Standing.OPEN, Standing.TODAY), seen)
    }

    @Test
    fun aMovedWorkoutIsANewNote() {
        morning(monday, notes = arrayOf(note(Kind.RACE_NEAR, monday.plusDays(2))))
        assertEquals(
            Standing.NEW,
            morning(monday.plusDays(1), notes = arrayOf(note(Kind.RACE_NEAR, monday.plusDays(3))))
                .single(),
        )
    }

    @Test
    fun aRaceOrTirednessBringsAnOpenNoteBackOnce() {
        val rest = note(Kind.NO_REST_DAY, monday)
        morning(monday, notes = arrayOf(rest))
        val race = setOf("race r 2027-03-14 B")
        assertEquals(Standing.CHANGED, morning(monday.plusDays(1), race, rest).single())
        assertEquals(Standing.OPEN, morning(monday.plusDays(2), race, rest).single())
        // The race moved: that is a change too.
        val moved = setOf("race r 2027-03-13 B")
        assertEquals(Standing.CHANGED, morning(monday.plusDays(3), moved, rest).single())
        val tired = moved + "feeling TIRED"
        assertEquals(Standing.CHANGED, morning(monday.plusDays(4), tired, rest).single())
        // Circumstances that pass are not news.
        assertEquals(Standing.OPEN, morning(monday.plusDays(5), emptySet(), rest).single())
    }

    @Test
    fun aKeptNoteReturnsOnlyForTirednessOrTheMainRace() {
        val rest = note(Kind.NO_REST_DAY, monday)
        morning(monday, notes = arrayOf(rest))
        kept = setOf(rest.key)
        records = NoteLifecycle.keep(rest.key, records, emptySet(), monday)
        assertEquals(Standing.KEPT, morning(monday.plusDays(30), emptySet(), rest).single())
        assertEquals(
            Standing.KEPT,
            morning(monday.plusDays(31), setOf("race r d C"), rest).single(),
        )
        val main = setOf("race m d A")
        assertEquals(Standing.CHANGED, morning(monday.plusDays(32), main, rest).single())
        records = NoteLifecycle.keep(rest.key, records, main, monday.plusDays(32))
        assertEquals(Standing.KEPT, morning(monday.plusDays(33), main, rest).single())
    }

    /** Answers given in 0.37 were stored without their circumstances. */
    @Test
    fun anAnswerFromBeforeThisVersionStands() {
        val rest = note(Kind.NO_REST_DAY, monday)
        kept = setOf(rest.key)
        assertEquals(Standing.KEPT, morning(monday, setOf("race m d A"), rest).single())
    }

    @Test
    fun oneNoteIsFullAtATimeAndTheNextWaitsItsTurn() {
        val a = note(Kind.LEGS_AND_RUN, monday, "a")
        val b = note(Kind.GRIP_AND_PULL, monday, "b")
        morning(monday, emptySet(), a, b)
        // Yesterday's note is quiet, so the one that was waiting leads.
        assertEquals(
            listOf(Standing.NEW, Standing.OPEN),
            morning(monday.plusDays(1), emptySet(), a, b),
        )
        assertEquals(setOf(a.key, b.key), records.map { it.key }.toSet())
    }

    @Test
    fun notNowIsQuietAtOnceAndKeepCanBeTakenBack() {
        val rest = note(Kind.NO_REST_DAY, monday)
        morning(monday, notes = arrayOf(rest))
        records = NoteLifecycle.later(rest.key, records, emptySet(), monday)
        assertEquals(Standing.OPEN, morning(monday, notes = arrayOf(rest)).single())
        records = NoteLifecycle.reopen(rest.key, records)
        assertEquals(Standing.NEW, morning(monday, notes = arrayOf(rest)).single())
    }

    @Test
    fun recordsSurviveStorageAndDamageIsIgnored() {
        val rest = note(Kind.NO_REST_DAY, monday)
        morning(monday, setOf("race r 2027-03-14 B", "feeling TIRED"), rest)
        records = NoteLifecycle.keep(rest.key, records, emptySet(), monday)
        assertEquals(records, NoteLifecycle.decode(NoteLifecycle.encode(records)))
        assertEquals(records, NoteLifecycle.decode("broken\n" + NoteLifecycle.encode(records)))
        assertEquals(emptyList(), NoteLifecycle.decode(null))
    }

    @Test
    fun keptNotesAreDescribedInPlainWords() {
        fun words(key: String) = NoteLifecycle.describe(key, monday)
        assertEquals(
            "Leg work close to a hard run: Tuesday and Wednesday, every week",
            words("LEGS_AND_RUN:weekly:RUN-WEDNESDAY+STRENGTH-TUESDAY"),
        )
        assertEquals("Two weeks without a rest day", words("NO_REST_DAY:weekly"))
        assertEquals("Training close to a race", words("RACE_NEAR:2027-03-02:x"))
        assertNull(words("RACE_NEAR:2027-02-02:x"))
        assertNull(words("signals:2027-03-01"))
        assertTrue(Kind.entries.none { it.name in words("NO_REST_DAY:weekly")!! })
    }
}
