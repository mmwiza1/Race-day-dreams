package org.racedaydreams.coach

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/** Whether the phone has the little room that opening the saved training needs (C1-35). */
internal object RoomToOpen {
    /** SQLite makes a 32 KB helper file when it opens a database, and may finish earlier work. */
    private const val NEEDED = 256 * 1024
    private const val PLENTY = 8L * 1024 * 1024

    /** Normally one question to the system. Only a nearly full phone is tried with a real file. */
    fun available(folder: File, free: Long = folder.usableSpace): Boolean {
        if (free >= PLENTY) return true
        val trial = File(folder, "room-to-open")
        return try {
            RandomAccessFile(trial, "rw").use {
                it.write(ByteArray(NEEDED))
                it.fd.sync()
            }
            true
        } catch (_: IOException) {
            false
        } finally {
            trial.delete()
        }
    }
}

/** Shown instead of the app, which could not open its database and closed at once before 0.40. */
@Composable
internal fun FullPhonePage(tryAgain: () -> Unit) = CoachPage {
    CoachHeading("Your phone is full")
    Text(
        "Race Day Dreams needs a little free space to open your training.",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        "Your training is safe on this phone. Remove some photos, videos or apps, then come back here. Do not remove Race Day Dreams or clear its data: that would delete your training.",
        style = MaterialTheme.typography.bodyLarge,
    )
    CoachButton("Try again", onClick = tryAgain)
}
