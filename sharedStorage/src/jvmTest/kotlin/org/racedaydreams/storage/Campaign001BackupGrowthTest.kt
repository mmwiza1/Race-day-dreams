package org.racedaydreams.storage

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.LargeBackup.use

/**
 * Audit only, for campaign 001: how much memory and time a backup needs as the history grows.
 * Without CAMPAIGN_OUT it does nothing. A computer's times say nothing about a phone's.
 */
class Campaign001BackupGrowthTest {
    @Test
    fun growingHistories() {
        val out = File(System.getenv("CAMPAIGN_OUT") ?: return, "backup-growth.tsv")
        val folder = File(out.parentFile, "growth").apply { mkdirs() }
        out.writeText("workouts\tbackup bytes\tdatabase bytes\ttask\tmemory MB\tresult\tms\n")
        for (count in listOf(225, 450, 900, 1800)) {
            val source = File(folder, "source-$count.db").apply { delete() }
            LargeBackup.open(source).use { db ->
                db.transaction { repeat(count / 225) { BackupGrowth.seed(db, it * 225, 225) } }
            }
            val file = File(folder, "backup-$count.json")
            for (task in listOf("export", "restore")) for (memory in
                listOf(64, 96, 128, 192, 256, 384, 512, 768)) {
                val target = File(folder, "target.db").apply { delete() }
                val began = System.nanoTime()
                val process =
                    ProcessBuilder(
                            File(System.getProperty("java.home"), "bin/java").path,
                            "-Xmx${memory}m",
                            "-XX:+UseSerialGC",
                            "-cp",
                            System.getProperty("java.class.path"),
                            BackupGrowth::class.java.name,
                            task,
                            (if (task == "export") source else target).path,
                            file.path,
                        )
                        .redirectErrorStream(true)
                        .redirectOutput(File(folder, "log.txt"))
                        .start()
                val ended =
                    process.waitFor(3, TimeUnit.MINUTES).also { if (!it) process.destroyForcibly() }
                val works = ended && process.exitValue() == 0
                val why =
                    File(folder, "log.txt")
                        .readLines()
                        .firstOrNull { "Error" in it || "Exception" in it }
                        ?.take(120)
                out.appendText(
                    "$count\t${file.length()}\t${source.length()}\t$task\t$memory\t${if (works) "works" else why ?: "stopped"}\t${(System.nanoTime() - began) / 1_000_000}\n"
                )
                if (works || (why != null && "OutOfMemory" !in why)) break
            }
        }
        folder.deleteRecursively()
    }
}

internal object BackupGrowth {
    private val at = GymEngineArchiveFixtures.at

    @JvmStatic
    fun main(arguments: Array<String>) {
        val (task, database, file) = arguments
        LargeBackup.open(File(database)).use {
            if (task == "export") File(file).writeBytes(SqliteApplicationBackup(it).encode(at))
            else SqliteApplicationBackupRestore(it) { "restored" }.replace(File(file).readBytes())
        }
    }

    /** The workouts of [LargeBackup.seed], each with a note of 9,500 letters. */
    fun seed(database: SqlDatabase, first: Int, count: Int) {
        val later = Instants.ofEpochSecond(at.getEpochSecond() + 900_000L, 0L)
        val workouts = SqliteGymExecutions(database, { later }, PortableLegacyStrengthFingerprint)
        for (index in first until first + count) {
            val from = index * 10_000L
            fun tick(after: Long) = GymEngineArchiveFixtures.tick(from + after)
            val engine =
                GymExecutionEngine.start(
                    "history-$index",
                    GymExecution.Origin.FREE,
                    null,
                    null,
                    Offsets.ofTotalSeconds(0),
                    tick(0),
                )
            var stored = workouts.start(engine.snapshot())
            engine.addExercises(
                listOf(
                    GymWorkoutDefinition.Slot("bench", GymEngineArchiveFixtures.bench, null, null)
                ),
                tick(10),
            )
            stored = workouts.save(engine.snapshot(), stored.revision())
            for (set in 0 until 5) engine.saveSet(
                "bench",
                StrengthSession.SetEntry("set-$set", 6, 50.0, 7.0, false),
                tick(1_000L + set),
            )
            workouts.finish(
                engine.finish(tick(2_000), null, "n".repeat(9_500), true),
                stored.revision(),
            )
        }
    }
}
