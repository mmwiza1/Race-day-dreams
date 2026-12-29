package org.racedaydreams.storage

import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.LargeBackup.use

/**
 * C1-19: production saving and restoring when a write fails, the phone is full or the app is
 * killed. Afterwards the data must be exactly what it was before, or exactly the new data, and
 * trying again must work. Every build tries a spread of moments; with CAMPAIGN_OUT set, many more
 * are tried and the table of campaign 001 is written.
 */
class FullPhoneTest {
    private class Failing(val real: SqlDatabase, var failAt: Int) : SqlDatabase {
        var writes = 0

        override fun execute(sql: String, arguments: List<SqlValue>) {
            if (++writes == failAt) throw StorageException("audit: the phone is full")
            real.execute(sql, arguments)
        }

        override fun query(sql: String, arguments: List<SqlValue>) = real.query(sql, arguments)

        override fun <T> transaction(block: () -> T): T = real.transaction(block)

        override fun close() = real.close()
    }

    private val campaign = System.getenv("CAMPAIGN_OUT")?.let(::File)
    private val restorePoints = if (campaign == null) 20 else 200
    private val killMoments = if (campaign == null) 4 else 24
    private val at = GymEngineArchiveFixtures.at
    private val lines = mutableListOf("case\ttried\tdata whole\tretry works\tnote")

    private fun unpack(seed: String, to: File) =
        GZIPInputStream(File("../scripts/audit/seeds/$seed.sqlite.gz").inputStream()).use { from ->
            to.outputStream().use { from.copyTo(it) }
        }

    private fun content(db: SqlDatabase): Int {
        assertEquals(
            "ok",
            (db.query("PRAGMA integrity_check").single().single() as SqlValue.Text).value,
        )
        assertTrue(db.query("PRAGMA foreign_key_check").isEmpty())
        return db.query("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")
            .map { (it.single() as SqlValue.Text).value }
            .filter { !it.startsWith("sqlite_") }
            .associateWith { table ->
                db.query("SELECT * FROM \"$table\"").map { it.toString() }.sorted()
            }
            .hashCode()
    }

    private fun restore(db: SqlDatabase, file: File) =
        SqliteApplicationBackupRestore(db) { "restored" }.replace(file.readBytes())

    @Test
    fun nothingIsHalfSaved() {
        val out = campaign ?: kotlin.io.path.createTempDirectory("full-phone").toFile()
        val folder = File(out, "full").apply { mkdirs() }
        val old = File(folder, "old.db").also { unpack("six-sessions", it) }
        val rich = File(folder, "rich.db").also { unpack("hybrid", it) }
        val backup = File(folder, "backup.json")
        LargeBackup.open(rich).use { backup.writeBytes(SqliteApplicationBackup(it).encode(at)) }
        val db = File(folder, "now.db")
        old.copyTo(db, true)
        LargeBackup.open(db).use { now ->
            // Restore: every write in turn is refused. A spread over all of them.
            val before = content(now)
            val count = Failing(now, -1)
            val changed = assertFails {
                now.transaction {
                    restore(count, backup)
                    error("audit: undo")
                }
            }
            assertEquals("audit: undo", changed.message)
            assertEquals(before, content(now))
            val points =
                if (count.writes <= restorePoints) (1..count.writes).toList()
                else
                    (0 until restorePoints)
                        .map { 1 + it * (count.writes - 1) / (restorePoints - 1) }
                        .distinct()
            var whole = 0
            for (k in points) {
                assertFails("write $k did not fail") { restore(Failing(now, k), backup) }
                if (content(now) == before) whole++
            }
            // The real error of SQLite when no page can be added.
            val pages = now.query("PRAGMA page_count").single().single().sqlLong()
            now.query("PRAGMA max_page_count=${pages + 2}")
            val full = runCatching { restore(now, backup) }.exceptionOrNull()
            val same = content(now) == before
            now.query("PRAGMA max_page_count=1000000")
            restore(now, backup)
            val after = content(now)
            lines +=
                "Restore, a write refused\t${points.size} of ${count.writes} writes\t$whole of ${points.size}\t${after != before}\t"
            lines +=
                "Restore, SQLite says full\t1\t$same\t${after != before}\t${full?.let { it::class.simpleName + ": " + it.message }}"
        }
        workout(old, db)
        killed(old, db, backup)
        if (campaign != null)
            File(out, "failed-writes.tsv").writeText(lines.joinToString("\n") + "\n")
        folder.deleteRecursively()
        if (campaign == null) out.deleteRecursively()
        assertTrue(
            lines.drop(1).all { line ->
                val (_, _, whole) = line.split("\t")
                "false" !in line &&
                    (" of " !in whole ||
                        whole.substringBefore(" of ") == whole.substringAfter(" of "))
            },
            lines.joinToString("\n"),
        )
    }

    /**
     * Start, add an exercise, three sets and finish; each write of each step refused once, then
     * tried again.
     */
    private fun workout(old: File, db: File) {
        old.copyTo(db, true)
        LargeBackup.open(db).use { now ->
            val later = Instants.ofEpochSecond(at.getEpochSecond() + 900_000L, 0L)
            val gate = Failing(now, -1)
            val saved = SqliteGymExecutions(gate, { later }, PortableLegacyStrengthFingerprint)
            fun tick(after: Long) = GymEngineArchiveFixtures.tick(5_000L + after)
            val engine =
                GymExecutionEngine.start(
                    "audit-full",
                    GymExecution.Origin.FREE,
                    null,
                    null,
                    Offsets.ofTotalSeconds(0),
                    tick(0),
                )
            fun <T> step(name: String, block: () -> T): T {
                val before = content(now)
                var k = 0
                var whole = 0
                while (true) {
                    k++
                    gate.writes = 0
                    gate.failAt = k
                    val done = runCatching(block)
                    if (done.isSuccess) {
                        gate.failAt = -1
                        lines += "$name\t${k - 1} writes\t$whole of ${k - 1}\ttrue\t"
                        return done.getOrThrow()
                    }
                    if (
                        "audit" !in
                            done.exceptionOrNull().toString() + done.exceptionOrNull()?.cause
                    )
                        throw done.exceptionOrNull()!!
                    if (content(now) == before) whole++
                }
            }
            var stored = step("Start a workout") { saved.start(engine.snapshot()) }
            engine.addExercises(
                listOf(
                    GymWorkoutDefinition.Slot("bench", GymEngineArchiveFixtures.bench, null, null)
                ),
                tick(10),
            )
            stored = step("Add an exercise") { saved.save(engine.snapshot(), stored.revision()) }
            repeat(3) { n ->
                engine.saveSet(
                    "bench",
                    StrengthSession.SetEntry("set-$n", 6, 50.0, 7.0, false),
                    tick(1_000L + n),
                )
                stored =
                    step("Save set ${n + 1}") { saved.save(engine.snapshot(), stored.revision()) }
            }
            val finished = engine.finish(tick(2_000), null, "audit", true)
            step("Finish the workout") { saved.finish(finished, stored.revision()) }
            assertEquals(
                1L,
                now.query("SELECT COUNT(*) FROM strength_executions WHERE id='audit-full'")
                    .single()
                    .single()
                    .sqlLong(),
            )
        }
    }

    /** Another process restores and is stopped without warning, at several moments. */
    private fun killed(old: File, db: File, backup: File) {
        old.copyTo(db, true)
        val before = LargeBackup.open(db).use { content(it) }
        fun child() =
            ProcessBuilder(
                    File(System.getProperty("java.home"), "bin/java").path,
                    "-cp",
                    System.getProperty("java.class.path"),
                    BackupGrowth::class.java.name,
                    "restore",
                    db.path,
                    backup.path,
                )
                .redirectErrorStream(true)
                .redirectOutput(File(db.parentFile, "log.txt"))
                .start()
        val began = System.nanoTime()
        assertEquals(0, child().waitFor())
        val whole = (System.nanoTime() - began) / 1_000_000
        val done = LargeBackup.open(db).use { content(it) }
        var kept = 0
        var replaced = 0
        var other = 0
        for (k in 1..killMoments) {
            for (f in listOf("", "-wal", "-shm", "-journal")) File(db.path + f).delete()
            old.copyTo(db, true)
            val p = child()
            if (!p.waitFor(whole * (8 + k * 24 / killMoments) / 32, TimeUnit.MILLISECONDS))
                p.destroyForcibly().waitFor()
            when (LargeBackup.open(db).use { content(it) }) {
                before -> kept++
                done -> replaced++
                else -> other++
            }
        }
        lines +=
            "Killed during a restore\t$killMoments moments\t${kept + replaced} of $killMoments\t${other == 0}\told data kept $kept, new data complete $replaced"
    }
}
