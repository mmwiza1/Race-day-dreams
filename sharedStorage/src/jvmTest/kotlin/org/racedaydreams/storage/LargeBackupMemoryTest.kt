package org.racedaydreams.storage

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.LargeBackup.use

/**
 * Years of strength history, about 15 MB, must fit in the memory a phone gives an app (192 MB on
 * some). 0.39 first needed more than 224 MB, because it held several whole copies of the text.
 */
class LargeBackupMemoryTest {
    private val folder = createTempDirectory("large-backup").toFile()

    @AfterTest fun clean() = folder.deleteRecursively().let {}

    @Test
    fun aLargeHistoryIsExportedAndRestoredInTheMemoryOfAPhone() {
        val source = File(folder, "source.db")
        LargeBackup.open(source).use { it.transaction { LargeBackup.seed(it) } }
        val file = File(folder, "backup.json")
        run("export", source, file)
        assertTrue(file.length() > 12 * 1024 * 1024, "${file.length()} bytes")
        run("restore", File(folder, "target.db"), file)
    }

    private fun run(vararg arguments: Any) {
        val log = File(folder, "log.txt")
        val process =
            ProcessBuilder(
                    File(System.getProperty("java.home"), "bin/java").path,
                    "-Xmx128m",
                    "-XX:+UseSerialGC",
                    "-cp",
                    System.getProperty("java.class.path"),
                    LargeBackup::class.java.name,
                    *arguments.map(Any::toString).toTypedArray(),
                )
                .redirectErrorStream(true)
                .redirectOutput(log)
                .start()
        assertTrue(process.waitFor(3, TimeUnit.MINUTES), "${arguments[0]} did not finish")
        assertEquals(0, process.exitValue(), log.readText().take(4000))
    }
}

/** Runs in its own process, so that the memory limit is its own. */
internal object LargeBackup {
    private val at = GymEngineArchiveFixtures.at

    @JvmStatic
    fun main(arguments: Array<String>) {
        val (task, database, file) = arguments
        open(File(database)).use {
            when (task) {
                "export" -> File(file).writeBytes(SqliteApplicationBackup(it).encode(at))
                "restore" -> {
                    SqliteApplicationBackupRestore(it) { "restored" }
                        .replace(File(file).readBytes())
                    check(
                        it.query("SELECT COUNT(*) FROM strength_executions")
                            .single()
                            .single()
                            .sqlLong() == 450L
                    )
                }
            }
        }
    }

    fun open(file: File) =
        JdbcDatabase("jdbc:sqlite:$file").also {
            ApplicationSchema.open(it) {
                ApplicationSchema.NewInstallation(at.toString(), "large-backup-test")
            }
        }

    fun <T> JdbcDatabase.use(block: (JdbcDatabase) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    fun seed(database: SqlDatabase) {
        val later = Instants.ofEpochSecond(at.getEpochSecond() + 90_000L, 0L)
        val workouts = SqliteGymExecutions(database, { later }, PortableLegacyStrengthFingerprint)
        for (index in 0 until 450) {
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
            val bench =
                GymWorkoutDefinition.Slot("bench", GymEngineArchiveFixtures.bench, null, null)
            engine.addExercises(listOf(bench), tick(10))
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
