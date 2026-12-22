package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic

/** UX26-022: what a backup or restore did, in words that say whether existing data changed. */
object BackupText {
    /** What the app holds after a restore. Counts only; nothing identifies a session. */
    data class Counts(val runs: Int, val workouts: Int, val boulderingSessions: Int)

    data class Outcome(val restored: Boolean, val title: String, val detail: String)

    const val UNCHANGED = "Nothing was replaced. Your existing data is still on this device."

    const val EXPORTED =
        "Backup saved to the file you selected. It is not encrypted, so keep it somewhere you trust."

    const val COMPLETE_EXPORTED =
        "Complete backup saved, with your app history and the detailed recordings on this device. It is not encrypted, so keep it somewhere you trust."

    @JvmStatic
    fun restored(counts: Counts?): Outcome =
        Outcome(
            true,
            "Backup restored",
            (counts?.let {
                "This device now has ${plural(it.runs, "run")}, ${plural(it.workouts, "strength workout")} and ${plural(it.boulderingSessions, "bouldering session")}. "
            } ?: "") +
                "Your goals, programmes and settings came back with them. Imported runs can be read again from their source.",
        )

    /** Names the kind of problem where the reader reported one, then says what is unchanged. */
    @JvmStatic
    fun restoreFailed(reason: String?): Outcome {
        val text = reason.orEmpty()
        val detail =
            when {
                "checksum" in text || "integrity" in text ->
                    "This file does not match its integrity check. It may be damaged or changed since it was saved."
                "Finish or" in text -> "$text."
                "version is not supported" in text ->
                    "This backup was made by a newer version of the app. Update the app, then try again."
                "Unsupported" in text ->
                    "This file is not a complete Race Day Dreams backup, or a newer version of the app made it."
                text.isBlank() -> "The file could not be read as a backup."
                else ->
                    text
                        .removeSuffix(" Your existing data was not replaced.")
                        .removeSuffix(" Your existing data was not changed.")
            }
        return Outcome(false, "Backup not restored", "${detail.replace("..", ".")} $UNCHANGED")
    }

    private fun plural(count: Int, noun: String) = "$count $noun${if (count == 1) "" else "s"}"
}
