@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.coach.application

import org.racedaydreams.coach.diagnostics.AppleDiagnostics
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Everything the app keeps on this iPhone, removed together after the person confirmed it.
 *
 * The request is noted before anything is removed and the note goes last, with the other stored
 * choices, so a deletion that was interrupted is finished as the app next opens its data. Clearing
 * the choices also turns every Apple Health import off, so nothing returns by itself. Records in
 * Apple Health are never touched. Home-screen widgets are redrawn from the new, empty data.
 *
 * The database must be closed: closing also moves its write-ahead log into the main file, so
 * removing that file last means the data is either whole or gone.
 */
internal class AppleLocalDataDeletion(
    private val databasePath: String,
    private val defaults: NSUserDefaults,
    private val domain: String,
    private val temporary: String = NSTemporaryDirectory(),
    private val alsoErase: () -> Unit = {
        UNUserNotificationCenter.currentNotificationCenter().run {
            removeAllPendingNotificationRequests()
            removeAllDeliveredNotifications()
        }
        AppleDiagnostics.clear {}
    },
) {
    private val files = NSFileManager.defaultManager

    fun erase() {
        defaults.setBool(true, PENDING)
        defaults.synchronize()
        finish()
    }

    /** Before the database is opened: completes a deletion that was cut short. */
    fun finishInterrupted() {
        if (defaults.boolForKey(PENDING)) finish()
    }

    private fun finish() {
        for (suffix in listOf("-wal", "-shm", "-journal", "")) {
            val path = databasePath + suffix
            if (files.fileExistsAtPath(path))
                check(files.removeItemAtPath(path, null)) { "The app data could not be deleted." }
        }
        // Copies left by an export or restore that was cut short.
        val folder = temporary.trimEnd('/')
        for (name in files.contentsOfDirectoryAtPath(folder, null).orEmpty()) files
            .removeItemAtPath("$folder/$name", null)
        alsoErase()
        defaults.removePersistentDomainForName(domain)
        defaults.synchronize()
    }

    companion object {
        const val PENDING = "deletion.pending"
    }
}
