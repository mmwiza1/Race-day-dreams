@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package org.racedaydreams.coach.diagnostics

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.storage.DiagnosticFile
import org.racedaydreams.storage.DiagnosticQueue
import org.racedaydreams.storage.DiagnosticStore
import platform.Foundation.*
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationDidReceiveMemoryWarningNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillTerminateNotification
import platform.darwin.*
import platform.posix.QOS_CLASS_UTILITY

/**
 * The iPhone's device-local diagnostic history (0.31, PM31-02): the [DiagnosticStore] Android uses,
 * over one serial utility queue and a private file that iCloud and computer backups exclude. Never
 * uploaded. Nothing here may throw into the app.
 */
internal object AppleDiagnostics {
    private var store: DiagnosticStore? = null

    /** Before anything else records, at launch. Later calls do nothing. */
    fun install() {
        if (store != null) return
        val created =
            DiagnosticStore(AppleDiagnosticFile(directory()), AppleDiagnosticQueue(), ::nowMillis)
        store = created
        created.start()
        Diagnostics.sink = created
        lifecycle("process_start")
        observe(NSNotificationCenter.defaultCenter, created::flushNow)
    }

    /**
     * What iOS actually reports about this process. A process the system ends while suspended gets
     * no event at all, so history is written when the app leaves the screen, not at termination.
     */
    internal fun observe(center: NSNotificationCenter, flush: () -> Unit) {
        // A nil queue runs on the posting (main) thread, before iOS may suspend the process.
        fun on(name: String?, action: () -> Unit) {
            center.addObserverForName(name, null, null) { _ -> runCatching(action) }
        }
        on(UIApplicationDidEnterBackgroundNotification) {
            lifecycle("app_backgrounded")
            flush()
        }
        on(UIApplicationWillEnterForegroundNotification) { lifecycle("app_foregrounded") }
        on(UIApplicationDidReceiveMemoryWarningNotification) {
            lifecycle("memory_warning", DiagnosticSeverity.WARNING)
        }
        on(UIApplicationWillTerminateNotification) {
            lifecycle("app_terminating")
            flush()
        }
    }

    private fun lifecycle(operation: String, severity: DiagnosticSeverity? = null) =
        Diagnostics.record(
            DiagnosticSubsystem.LIFECYCLE,
            operation,
            DiagnosticOutcome.COMPLETED,
            severity = severity,
        )

    fun events(): List<DiagnosticEvent> = store?.events().orEmpty()

    fun summary(): JsonObject = store?.summary() ?: buildJsonObject { put("available", false) }

    /** The event history and the retained recording reports; never training data or settings. */
    fun clear(alsoClear: () -> Unit) {
        store?.clear(alsoClear)
    }

    private fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

    private fun directory(): NSURL? =
        (NSFileManager.defaultManager
                .URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask)
                .firstOrNull() as? NSURL)
            ?.URLByAppendingPathComponent("diagnostics", isDirectory = true)
}

internal class AppleDiagnosticFile(private val directory: NSURL?) : DiagnosticFile {
    private val manager = NSFileManager.defaultManager
    private val url = directory?.URLByAppendingPathComponent("events.jsonl")

    override fun read(): String? {
        val path = url?.path ?: return null
        if (!manager.fileExistsAtPath(path)) return null
        val data =
            checkNotNull(NSData.dataWithContentsOfFile(path)) { "Unreadable diagnostic history" }
        val text = NSString.create(data = data, encoding = NSUTF8StringEncoding)
        return checkNotNull(text) { "Diagnostic history is not text" }.toString()
    }

    override fun write(text: String) {
        val folder = checkNotNull(directory) { "No private directory" }
        val target = checkNotNull(url) { "No private directory" }
        check(manager.createDirectoryAtURL(folder, true, null, null)) { "Could not create" }
        folder.setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
        val data =
            checkNotNull(NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding)) {
                "Could not encode"
            }
        // Readable after the first unlock, because a run is recorded with the screen locked.
        check(
            data.writeToURL(
                target,
                NSDataWritingAtomic or
                    NSDataWritingFileProtectionCompleteUntilFirstUserAuthentication,
                null,
            )
        ) {
            "Could not write"
        }
    }

    override fun delete() {
        val target = url ?: return
        if (manager.fileExistsAtPath(target.path.orEmpty()))
            check(manager.removeItemAtURL(target, null)) { "Could not delete" }
    }

    override fun size(): Long {
        val path = url?.path ?: return 0
        val attributes = manager.attributesOfItemAtPath(path, null) ?: return 0
        return (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: 0
    }
}

internal class AppleDiagnosticQueue : DiagnosticQueue {
    private val queue =
        dispatch_queue_create(
            "org.racedaydreams.diagnostics",
            dispatch_queue_attr_make_with_qos_class(null, QOS_CLASS_UTILITY, 0),
        )

    override fun post(action: () -> Unit) = dispatch_async(queue) { runCatching(action) }

    override fun postDelayed(delayMillis: Long, action: () -> Unit) =
        dispatch_after(after(delayMillis), queue) { runCatching(action) }

    override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? {
        val done = dispatch_semaphore_create(0)
        var result: T? = null
        dispatch_async(queue) {
            val value = runCatching(action).getOrNull()
            result = value
            dispatch_semaphore_signal(done)
        }
        return if (dispatch_semaphore_wait(done, after(timeoutMillis)) == 0L) result else null
    }

    private fun after(millis: Long) = dispatch_time(DISPATCH_TIME_NOW, millis * 1_000_000)
}
