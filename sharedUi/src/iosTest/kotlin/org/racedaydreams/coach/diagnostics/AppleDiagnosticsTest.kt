@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.racedaydreams.coach.diagnostics

import kotlin.test.*
import org.racedaydreams.domain.diagnostics.*
import org.racedaydreams.storage.DiagnosticStore
import platform.Foundation.*
import platform.UIKit.*

/** Real iOS files, queues and notifications; the shared rules are in DiagnosticStoreTest. */
class AppleDiagnosticsTest {
    private val directory =
        NSURL.fileURLWithPath(NSTemporaryDirectory())
            .URLByAppendingPathComponent("diagnostics-" + NSUUID().UUIDString, true)!!

    @AfterTest
    fun clean() {
        NSFileManager.defaultManager.removeItemAtURL(directory, null)
    }

    private fun event(name: String, outcome: DiagnosticOutcome = DiagnosticOutcome.COMPLETED) =
        DiagnosticEvent(NOW, "strength", name, outcome)

    private fun store(folder: NSURL? = directory) =
        DiagnosticStore(AppleDiagnosticFile(folder), AppleDiagnosticQueue(), { NOW }).also {
            it.start()
        }

    @Test
    fun historySurvivesARestartInAFileExcludedFromBackups() {
        store().apply {
            record(event("first"))
            record(event("second"))
            flushNow(5_000)
        }
        assertEquals(listOf("first", "second"), store().events().map { it.operation })
        val values = directory.resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), null)
        assertEquals(true, (values?.get(NSURLIsExcludedFromBackupKey) as? NSNumber)?.boolValue)
    }

    @Test
    fun aMissingOrDamagedFileIsNotAFailure() {
        assertTrue(store().events().isEmpty())
        AppleDiagnosticFile(directory).write("damaged\n")
        assertEquals("history_damaged", store().events().single().operation)
    }

    @Test
    fun withoutAWritableFolderEventsStayInMemory() {
        val store = store(null)
        store.record(event("kept", DiagnosticOutcome.FAILED))
        assertEquals("kept", store.events().single().operation)
    }

    @Test
    fun clearingDeletesTheFile() {
        val file = AppleDiagnosticFile(directory)
        val store = store()
        store.record(event("private", DiagnosticOutcome.FAILED))
        assertTrue(store.events().isNotEmpty() && file.size() > 0)
        store.clear()
        assertEquals("history_cleared", store.events().single().operation)
        assertEquals(0, file.size())
    }

    @Test
    fun lifecycleNotificationsAreRecordedAndLeavingTheScreenWritesAtOnce() {
        val previous = Diagnostics.sink
        val seen = mutableListOf<String>()
        var flushed = 0
        Diagnostics.sink =
            object : DiagnosticSink {
                override fun nowMillis() = NOW

                override fun record(event: DiagnosticEvent) {
                    seen += event.operation
                }
            }
        try {
            val center = NSNotificationCenter()
            AppleDiagnostics.observe(center) { flushed++ }
            center.postNotificationName(UIApplicationDidEnterBackgroundNotification, null)
            assertEquals(1, flushed)
            center.postNotificationName(UIApplicationWillEnterForegroundNotification, null)
            center.postNotificationName(UIApplicationDidReceiveMemoryWarningNotification, null)
            center.postNotificationName(UIApplicationWillTerminateNotification, null)
            assertEquals(2, flushed)
            assertEquals(
                listOf("app_backgrounded", "app_foregrounded", "memory_warning", "app_terminating"),
                seen,
            )
        } finally {
            Diagnostics.sink = previous
        }
    }

    private companion object {
        const val NOW = 1_797_000_000_000L
    }
}
