package org.racedaydreams.storage.audit

import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * Post-0.26 audit (development only, never packaged). Feeds 600 deterministic corruptions of a real
 * current backup to the production restore and checks the target's data is byte-for-byte unchanged
 * whenever a restore is refused. Records the exception types so validation quality is visible.
 */
class Audit026BackupFuzzTest {
    private val at = Instants.ofEpochSecond(1_797_000_000)

    private fun open(): SqlDatabase {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(at.toString(), "audit") }
        return db
    }

    private fun activity(id: String) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            at,
            Instants.ofEpochSecond(at.getEpochSecond() + 1800),
            null,
            null,
            5000.0,
            Durations.ofSeconds(1800),
            null,
            null,
            null,
            null,
            null,
            "audit",
            emptyList(),
            emptyList(),
            null,
            null,
        )

    @Test
    fun fuzz() {
        val source = open()
        val target = open()
        SqliteActivities(source) { at }.upsertManualActivity(activity("src-run"))
        SqliteSettings(source).putSetting("unit", "metric")
        SqliteActivities(target) { at }.upsertManualActivity(activity("owner-run"))
        SqliteSettings(target).putSetting("keep", "yes")
        val good = SqliteApplicationBackup(source).encode(at)
        val before = UserBackupDataJson.element(SqliteApplicationBackup(target).snapshot())
        val rnd = Random(26)
        val text = good.decodeToString()
        val cases = buildList {
            repeat(200) { add("truncate" to good.copyOf(rnd.nextInt(1, good.size))) }
            repeat(200) {
                add(
                    "byteflip" to
                        good.copyOf().also { b ->
                            repeat(3) { b[rnd.nextInt(b.size)] = rnd.nextInt(256).toByte() }
                        }
                )
            }
            val keys =
                Regex("\"([a-zA-Z]+)\":")
                    .findAll(text)
                    .map { it.groupValues[1] }
                    .distinct()
                    .toList()
            repeat(100) {
                val k = keys[rnd.nextInt(keys.size)]
                add(
                    "rename-key:$k" to
                        text.replaceFirst("\"$k\":", "\"${k}X\":").encodeToByteArray()
                )
            }
            repeat(100) {
                val n = Regex("[0-9]+").findAll(text).toList()
                val m = n[rnd.nextInt(n.size)]
                add(
                    "number:${m.value}" to
                        text.replaceRange(m.range, "-99999999999").encodeToByteArray()
                )
            }
        }
        val outcomes = mutableMapOf<String, Int>()
        var changedAfterFailure = 0
        var accepted = 0
        var detail = ""
        for ((kind, bytes) in cases) {
            val result = runCatching {
                SqliteApplicationBackupRestore(target) { "r" }.replace(bytes)
            }
            if (result.isSuccess) {
                accepted++
                // Restore everything to the owner state for the next case.
                SqliteApplicationBackupRestore(target) { "reset" }
                    .replace(
                        SqliteApplicationBackup(
                                open().also {
                                    SqliteActivities(it) { at }
                                        .upsertManualActivity(activity("owner-run"))
                                    SqliteSettings(it).putSetting("keep", "yes")
                                }
                            )
                            .encode(at)
                    )
                detail += "ACCEPTED $kind\n"
                outcomes["accepted:${kind.substringBefore(':')}"] =
                    (outcomes["accepted:${kind.substringBefore(':')}"] ?: 0) + 1
            } else {
                val e = result.exceptionOrNull()!!
                if (
                    e !is IllegalArgumentException &&
                        e !is java.nio.charset.CharacterCodingException
                )
                    detail += "UNUSUAL $kind ${e::class.simpleName}: ${e.message?.take(160)}\n"
                outcomes[e::class.simpleName ?: "?"] =
                    (outcomes[e::class.simpleName ?: "?"] ?: 0) + 1
                val now = UserBackupDataJson.element(SqliteApplicationBackup(target).snapshot())
                if (now != before) changedAfterFailure++
            }
        }
        File("build/audit026").mkdirs()
        File("build/audit026/backup-fuzz.txt")
            .writeText(
                "cases=${cases.size}\naccepted=$accepted\nchanged_after_failure=$changedAfterFailure\noutcomes=$outcomes\nforeign_key_violations=${target.query("PRAGMA foreign_key_check").size}\nintegrity=${target.query("PRAGMA integrity_check")}\n$detail"
            )
        assertEquals(0, changedAfterFailure)
    }
}
