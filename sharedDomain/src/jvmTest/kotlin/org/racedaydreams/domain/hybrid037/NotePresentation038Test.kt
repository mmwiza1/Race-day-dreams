package org.racedaydreams.domain.coaching

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.racedaydreams.domain.race.RaceSeason
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.recovery.NoteLifecycle.Standing

/** Replays every 0.37 season morning by morning and counts what 0.38 shows of the same notes. */
class NotePresentation038Test {
    @Test
    fun sameNotesFewerInterruptions() {
        val out =
            StringBuilder(
                "season\tanswers\tdays with a note\tnotes on those days\tdifferent notes\tfull cards 0.37\tfull cards 0.38\tnew\tchanged\ton the day\treminders\tkept\tquiet days\tlost\trace notes never full\n"
            )
        for (athlete in Athletes037.all) {
            val season = Season037(athlete)
            val races = RaceSeason(athlete.races)
            val mornings =
                season.days
                    .map { it.date }
                    .associateWith { today ->
                        HybridCoordination.review(seasonSessions(season.days, today), races, today)
                            .filter {
                                it.kind == HybridCoordination.Kind.NO_REST_DAY ||
                                    it.date.toEpochDay() - today.toEpochDay() <
                                        HybridCoordination.HOME_DAYS
                            }
                    }
            for (answers in listOf("none", "keeps each")) {
                var records = emptyList<NoteLifecycle.Record>()
                val kept = mutableSetOf<String>()
                val full = mutableListOf<NoteLifecycle.Shown>()
                var quiet = 0
                var lost = 0
                var before = 0
                val urgent = mutableSetOf<String>()
                for ((today, notes) in mornings) {
                    val basis = NoteLifecycle.basis(races, emptyList(), today)
                    val shown = NoteLifecycle.standings(notes, records, kept, basis, today)
                    // Every note is there in some form unless the athlete answered it.
                    lost +=
                        notes.count { note ->
                            note.key !in kept &&
                                shown.none {
                                    it.advice.key == note.key && it.standing != Standing.KEPT
                                }
                        }
                    if (notes.any { it.key !in kept }) before++
                    val lead = shown.firstOrNull { it.standing.full }
                    if (lead == null && shown.any { it.standing == Standing.OPEN }) quiet++
                    records = NoteLifecycle.seen(shown, records, basis, today)
                    if (lead != null) {
                        full += lead
                        if (answers == "keeps each") {
                            kept += lead.advice.key
                            records = NoteLifecycle.keep(lead.advice.key, records, basis, today)
                        }
                    }
                    notes
                        .filter {
                            it.kind == HybridCoordination.Kind.RACE_NEAR ||
                                it.kind == HybridCoordination.Kind.AFTER_RACE
                        }
                        .forEach { urgent += it.key }
                }
                val missed = urgent - full.map { it.advice.key }.toSet()
                fun count(standing: Standing) = full.count { it.standing == standing }
                val all = mornings.values.flatten()
                out.append(
                    listOf(
                            athlete.name,
                            answers,
                            mornings.values.count { it.isNotEmpty() },
                            all.size,
                            all.map { it.key }.distinct().size,
                            before,
                            full.size,
                            count(Standing.NEW),
                            count(Standing.CHANGED),
                            count(Standing.TODAY),
                            count(Standing.REMINDER),
                            kept.size,
                            quiet,
                            lost,
                            missed.size,
                        )
                        .joinToString("\t") + "\n"
                )
                assertEquals(0, lost, athlete.name)
                assertEquals(emptySet(), missed, "${athlete.name}: race notes never shown in full")
                // An answered note may return before the main race; an open one never adds cards.
                if (answers == "none") assertTrue(full.size <= before, athlete.name)
            }
        }
        System.getenv("SEASON_OUT")?.let { File(it, "presentation.tsv").writeText(out.toString()) }
    }
}
