@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.coach.application

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/** PRIV-01: real files and stored choices, in a folder and a defaults suite of this test's own. */
class AppleLocalDataDeletionTest {
    private val files = NSFileManager.defaultManager
    private val name = "deletion-test-${NSUUID().UUIDString}"
    private val folder = NSTemporaryDirectory().trimEnd('/') + "/" + name
    private val database = "$folder/data/app.sqlite"
    private val temporary = "$folder/tmp"
    private val defaults = NSUserDefaults(suiteName = name)
    private var erasedAlso = 0
    private val deletion =
        AppleLocalDataDeletion(database, defaults, name, temporary) { erasedAlso++ }

    init {
        for (path in listOf("$folder/data", temporary)) files.createDirectoryAtPath(
            path,
            true,
            null,
            null,
        )
    }

    @AfterTest
    fun tidy() {
        files.removeItemAtPath(folder, null)
        defaults.removePersistentDomainForName(name)
    }

    private fun fill() {
        for (path in
            listOf(database, "$database-wal", "$database-shm", "$temporary/export.zip")) files
            .createFileAtPath(path, null, null)
        defaults.setBool(true, "healthkit.workouts")
        defaults.setObject("draft", "strength.log.draft")
    }

    private fun assertNothingLeft() {
        assertEquals(0, files.contentsOfDirectoryAtPath("$folder/data", null)?.size)
        assertEquals(0, files.contentsOfDirectoryAtPath(temporary, null)?.size)
        assertFalse(defaults.boolForKey("healthkit.workouts"), "Apple Health would import again")
        assertNull(defaults.stringForKey("strength.log.draft"))
        assertFalse(defaults.boolForKey(AppleLocalDataDeletion.PENDING))
    }

    @Test
    fun everythingIsErasedOnceAndNewDataIsLeftAlone() {
        fill()
        deletion.erase()
        assertNothingLeft()
        assertEquals(1, erasedAlso)
        fill()
        deletion.finishInterrupted()
        assertTrue(files.fileExistsAtPath(database), "Nothing was pending")
        assertEquals(1, erasedAlso)
    }

    @Test
    fun anInterruptedDeletionIsFinishedBeforeTheDataOpens() {
        fill()
        defaults.setBool(true, AppleLocalDataDeletion.PENDING)
        deletion.finishInterrupted()
        assertNothingLeft()
    }
}
