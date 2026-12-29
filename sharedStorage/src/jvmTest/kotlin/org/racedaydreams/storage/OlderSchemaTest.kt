package org.racedaydreams.storage

import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.test.*
import org.racedaydreams.storage.LargeBackup.use

/**
 * C1-24: the step iPhone takes when a newer app opens an older database. For every schema since the
 * first, a database with that schema is filled with what it can hold of a real history, then opened
 * by today's code. With CAMPAIGN_OUT set, the table of campaign 001 is written.
 */
class OlderSchemaTest {
    private fun SqlDatabase.texts(sql: String) =
        query(sql).map { (it.first() as SqlValue.Text).value }

    private fun SqlDatabase.columns(table: String) =
        query("PRAGMA table_info(\"$table\")").map { (it[1] as SqlValue.Text).value }

    private fun SqlDatabase.tables() =
        texts(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name"
        )

    private fun SqlDatabase.schema() =
        tables().associateWith { t ->
            query("PRAGMA table_info(\"$t\")").map { it.drop(1).toString() }.sorted()
        } +
            ("indexes and triggers" to
                texts(
                    "SELECT name FROM sqlite_master WHERE type<>'table' AND name NOT LIKE 'sqlite_%' ORDER BY name"
                ))

    @Test
    fun everyOlderSchemaOpens() {
        val campaign = System.getenv("CAMPAIGN_OUT")?.let(::File)
        val out = campaign ?: kotlin.io.path.createTempDirectory("migrations").toFile()
        val file = File(out, "migrating.db")
        val seed = File(out, "migration-seed.db")
        GZIPInputStream(File("../scripts/audit/seeds/hybrid.sqlite.gz").inputStream()).use { from ->
            seed.outputStream().use { from.copyTo(it) }
        }
        fun choice() =
            ApplicationSchema.NewInstallation(GymEngineArchiveFixtures.at.toString(), "audit")
        file.delete()
        val fresh = LargeBackup.open(file).use { it.schema() }
        val lines =
            mutableListOf(
                "schema\ttables\trows\ttables with rows\trows kept\tsame schema as new\tlinks whole\topened twice\tnote"
            )
        for (version in 1 until ApplicationSchema.VERSION) {
            for (f in listOf("", "-wal", "-shm", "-journal")) File(file.path + f).delete()
            var note = ""
            JdbcDatabase("jdbc:sqlite:$file").use { db ->
                db.execute("PRAGMA foreign_keys = OFF")
                for (step in 0 until version) for (s in SchemaStatements.versions[step]) db.execute(
                    s
                )
                db.execute("PRAGMA user_version = $version")
                db.execute("ATTACH DATABASE '$seed' AS seed")
                val known =
                    db.texts("SELECT name FROM seed.sqlite_master WHERE type='table'").toSet()
                for (t in db.tables().filter { it in known }) {
                    val both =
                        db.columns(t)
                            .filter {
                                it in
                                    db.query("PRAGMA seed.table_info(\"$t\")").map { c ->
                                        (c[1] as SqlValue.Text).value
                                    }
                            }
                            .joinToString { "\"$it\"" }
                    // What an old version could not have written (a new kind of value, say) is
                    // refused by its own rules and left out.
                    runCatching {
                            db.execute(
                                "INSERT OR IGNORE INTO \"$t\" ($both) SELECT $both FROM seed.\"$t\""
                            )
                        }
                        .onFailure { note += "$t left out; " }
                }
                while (true) {
                    val bad =
                        db.query("PRAGMA foreign_key_check")
                            .map { (it[0] as SqlValue.Text).value to it[1].sqlLong() }
                            .distinct()
                    if (bad.isEmpty()) break
                    for ((t, row) in bad) db.execute("DELETE FROM \"$t\" WHERE rowid=$row")
                }
                db.execute("DETACH DATABASE seed")
                val old =
                    db.tables().associateWith { t ->
                        db.columns(t) to
                            db.query("SELECT * FROM \"$t\"").map { it.toString() }.sorted()
                    }
                db.execute("PRAGMA foreign_keys = ON")
                val opened = runCatching { ApplicationSchema.open(db, ::choice) }.exceptionOrNull()
                if (opened != null) note += opened.toString()
                val now = db.tables().toSet()
                val changed =
                    old.filter { (t, was) ->
                            was.second.isNotEmpty() &&
                                (t !in now ||
                                    db.query(
                                            "SELECT ${was.first.joinToString { "\"$it\"" }} FROM \"$t\""
                                        )
                                        .map { it.toString() }
                                        .sorted() != was.second)
                        }
                        .keys
                if (changed.isNotEmpty()) note += "changed: $changed; "
                val once =
                    db.tables().associateWith { t ->
                        db.query("SELECT * FROM \"$t\"").toString().hashCode()
                    }
                val twice =
                    runCatching { ApplicationSchema.open(db, ::choice) }.isSuccess &&
                        once ==
                            db.tables().associateWith { t ->
                                db.query("SELECT * FROM \"$t\"").toString().hashCode()
                            }
                val schema = db.schema()
                if (schema != fresh)
                    note +=
                        "differs: " + (fresh.keys + schema.keys).filter { fresh[it] != schema[it] }
                val whole = changed.isEmpty() && opened == null
                assertTrue(whole && schema == fresh && twice, "schema $version: $note")
                assertTrue(db.query("PRAGMA foreign_key_check").isEmpty(), "links of $version")
                lines +=
                    "$version\t${old.size}\t${old.values.sumOf { it.second.size }}\t${old.values.count { it.second.isNotEmpty() }}\t$whole\t${schema == fresh}\t${db.query("PRAGMA foreign_key_check").isEmpty()}\t$twice\t$note"
            }
        }
        if (campaign != null) File(out, "migrations.tsv").writeText(lines.joinToString("\n") + "\n")
        file.delete()
        seed.delete()
        if (campaign == null) out.deleteRecursively()
    }
}
