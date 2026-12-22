package org.racedaydreams.storage

import org.racedaydreams.domain.presentation.BackupText

/** Row counts shown after a restore. */
class SqliteHistoryCounts(private val database: SqlDatabase) {
    fun read() =
        BackupText.Counts(
            count("activities"),
            count("strength_sessions"),
            count("climbing_sessions"),
        )

    private fun count(table: String): Int =
        database.query("SELECT COUNT(*) FROM $table").single().single().sqlLong().toInt()
}
