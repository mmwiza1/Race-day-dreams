package org.racedaydreams.storage

import java.io.File
import java.nio.file.Files
import java.util.UUID
import kotlin.system.measureNanoTime
import kotlin.test.*
import org.racedaydreams.domain.time.*

/**
 * Post-0.35 audit only. Writes the synthetic hybrid athlete with production repositories to a file
 * database, exports a complete backup, restores it into another file database and compares every
 * table; then times the reads behind the main screens. Times are from a development computer, are
 * reported and never enforced. Set AUDIT_OUT_DIR to write the table.
 */
class AuditStorage035Test {
    private val now = StoredInstant.parse("2026-12-26T06:00:00Z")
    private val today = CalendarDates.of(2026, 12, 26)

    private fun <T> open(block: (SqlDatabase, File) -> T): T {
        val path = Files.createTempFile("rdd-audit-", ".sqlite")
        val db = JdbcDatabase("jdbc:sqlite:$path")
        try {
            return block(db, path.toFile())
        } finally {
            db.close()
            Files.deleteIfExists(path)
        }
    }

    private fun tables(db: SqlDatabase): Map<String, List<String>> =
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")
            .map { (it.single() as SqlValue.Text).value }
            .sorted()
            .associateWith { t -> db.query("SELECT * FROM \"$t\"").map { it.toString() }.sorted() }

    @Test
    fun roundTripAndTimes() {
        val out = System.getenv("AUDIT_OUT_DIR") ?: return
        val times = StringBuilder("history\toperation\tmedian ms\t90th percentile ms\tsamples\n")
        val trip = StringBuilder("history\ttable\trows before\trows after\tsame\n")
        for ((name, weeks) in
            listOf("4 weeks" to 4, "1 year" to 52, "3 years" to 156, "5 years" to 260)) open {
            db,
            file ->
            AuditSeed035Test().fill(db, weeks)
            fun time(what: String, samples: Int = 20, block: () -> Unit) {
                repeat(3) { block() }
                val all = (1..samples).map { measureNanoTime(block) / 1e6 }.sorted()
                times.append(
                    "$name\t$what\t${"%.2f".format(all[samples / 2])}\t${"%.2f".format(all[samples * 9 / 10])}\t$samples\n"
                )
            }
            val activities = SqliteActivities(db) { now }
            val gym = SqliteGymExecutions(db, { now }, PortableLegacyStrengthFingerprint)
            val coaching =
                SqliteCoachingRepository(
                    db,
                    { now },
                    { UUID.randomUUID().toString() },
                    PortableLegacyStrengthFingerprint,
                )
            time("Run summaries") { activities.activitySummaries() }
            time("Runs used for coaching") { activities.coachingActivities(today) }
            time("All runs in full", 10) { activities.activities() }
            time("Latest 100 strength workouts") { gym.recentActual(100) }
            time("Whole strength history", 10) { coaching.strength() }
            time("Bouldering history") { SqliteClimbing(db).sessions() }
            time("Weights") {
                SqliteCoachingContext(db, { now }, { UUID.randomUUID().toString() }).weights()
            }
            time("Goals") { SqliteStrengthGoals(db).goals() }
            val dir = Files.createTempDirectory("rdd-audit").toString()
            time("Complete backup", 3) {
                val made = SqliteCompleteBackup(db).export(dir, now)
                made.seal()
                made.close()
            }
            val made = SqliteCompleteBackup(db).export(dir, now)
            val source = made.seal()
            open { copy, _ ->
                ApplicationSchema.open(copy) {
                    ApplicationSchema.NewInstallation(now.toString(), "other")
                }
                val life =
                    SqliteDataLifecycle(
                        copy,
                        dir,
                        { UUID.randomUUID().toString() },
                        { UUID.randomUUID().toString() },
                    )
                val took = measureNanoTime { life.restoreCompleteBackup(source) } / 1e6
                times.append("$name\tRestore\t${"%.0f".format(took)}\t\t1\n")
                val before = tables(db)
                val after = tables(copy)
                assertEquals(before.keys, after.keys)
                for ((t, rows) in before) if (rows.isNotEmpty() || after.getValue(t).isNotEmpty())
                    trip.append(
                        "$name\t$t\t${rows.size}\t${after.getValue(t).size}\t${rows == after.getValue(t)}\n"
                    )
            }
            times.append("$name\tBackup size, kB\t${source.size / 1024}\t\t1\n")
            times.append("$name\tDatabase size, kB\t${file.length() / 1024}\t\t1\n")
            made.close()
        }
        File(out, "storage-times.tsv").writeText(times.toString())
        File(out, "backup-round-trip.tsv").writeText(trip.toString())
    }
}
