package org.racedaydreams.audit

import java.io.File
import java.time.Instant
import kotlin.test.Test
import org.racedaydreams.domain.strength.*

/** Post-0.26 audit (development only): which exercises Gym Now chooses per equipment set. */
class Audit026GymNowContentTest {
    @Test
    fun content() {
        val sb = StringBuilder()
        val now = Instant.parse("2026-12-15T09:00:00Z")
        val sets =
            linkedMapOf(
                "q-rope+bw" to setOf("q-rope", "bodyweight"),
                "q-rope" to setOf("q-rope"),
                "bodyweight" to setOf("bodyweight"),
                "rower+bw" to setOf("rowing machine", "bodyweight"),
                "full gym" to setOf("full gym"),
                "full gym+rope machine" to setOf("full gym", "endless rope machine"),
            )
        for ((name, eq) in sets) for (focus in GymNowWorkouts.Focus.entries) for (m in
            listOf(30, 75)) {
            val r = runCatching {
                GymNowWorkouts.generate(
                    "n",
                    now,
                    GymNowWorkouts.Request(
                        m,
                        eq,
                        focus,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    ),
                )
            }
            sb.appendLine(
                "$name\t$focus\t$m\t" +
                    (r.getOrNull()?.definition()?.slots()?.joinToString {
                        "${it.exercise().id()}x${it.target()?.sets()}"
                    } ?: "ERR ${r.exceptionOrNull()?.message}")
            )
        }
        for (eq in listOf(setOf("q-rope", "bodyweight"), setOf("full gym", "q-rope"))) {
            val req =
                GymNowWorkouts.Request(
                    45,
                    eq,
                    GymNowWorkouts.Focus.UPPER,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                )
            val w = GymNowWorkouts.generate("n", now, req).definition()
            for (slot in w.slots()) sb.appendLine(
                "SWAP $eq ${slot.exercise().id()} -> " +
                    GymNowWorkouts.alternatives(req, w, slot, emptySet(), emptySet()).joinToString {
                        it.toString().take(60)
                    }
            )
        }
        File("build/audit026").mkdirs()
        File("build/audit026/gymnow-content.tsv").writeText(sb.toString())
    }
}
