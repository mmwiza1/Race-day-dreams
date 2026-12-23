package org.racedaydreams.data

import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.storage.DiagnosticEventJson
import org.racedaydreams.storage.DiagnosticFile
import org.racedaydreams.storage.DiagnosticQueue
import org.racedaydreams.storage.DiagnosticStore

/**
 * Android's device-local diagnostic history (0.26.1): the shared [DiagnosticStore] over one
 * low-priority background thread and an AtomicFile under noBackupFilesDir, so it is never part of
 * Android or Race Day Dreams backups and never uploaded.
 */
object AndroidDiagnostics {
    private const val DIRECTORY = "diagnostics"
    private const val FILE = "events.jsonl"

    @Volatile private var store: DiagnosticStore? = null
    @Volatile var processStartElapsed: Long = 0L
        private set

    private val executor: ScheduledExecutorService by lazy {
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(
                    {
                        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                        runnable.run()
                    },
                    "rdd-diagnostics",
                )
                .apply { isDaemon = true }
        }
    }

    private val queue =
        object : DiagnosticQueue {
            override fun post(action: () -> Unit) = executor.execute(action)

            override fun postDelayed(delayMillis: Long, action: () -> Unit) {
                executor.schedule(action, delayMillis, TimeUnit.MILLISECONDS)
            }

            override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? =
                executor.submit<T> { action() }.get(timeoutMillis, TimeUnit.MILLISECONDS)
        }

    private class HistoryFile(private val path: File) : DiagnosticFile {
        private val file = AtomicFile(path)

        override fun read(): String? =
            // AtomicFile also restores its backup copy after an interrupted write.
            try {
                file.readFully().toString(Charsets.UTF_8)
            } catch (_: java.io.FileNotFoundException) {
                null
            }

        override fun write(text: String) {
            path.parentFile?.mkdirs()
            val stream = file.startWrite()
            try {
                stream.write(text.toByteArray(Charsets.UTF_8))
                file.finishWrite(stream)
            } catch (failure: Exception) {
                file.failWrite(stream)
                throw failure
            }
        }

        override fun delete() = file.delete()

        override fun size(): Long = path.length()
    }

    @JvmStatic
    fun install(context: Context) {
        if (store != null) return
        processStartElapsed =
            runCatching { Process.getStartElapsedRealtime() }.getOrDefault(SystemClock.elapsedRealtime())
        val path = File(File(context.applicationContext.noBackupFilesDir, DIRECTORY), FILE)
        val created = DiagnosticStore(HistoryFile(path), queue, System::currentTimeMillis)
        store = created
        created.start()
        Diagnostics.sink = created
        Diagnostics.record(
            DiagnosticSubsystem.LIFECYCLE,
            "process_start",
            DiagnosticOutcome.COMPLETED,
            context =
                mapOf(
                    "sinceProcessStartMillis" to SystemClock.elapsedRealtime() - processStartElapsed
                ),
        )
    }

    /** Snapshot for export; waits briefly for queued events. Empty if the store is unavailable. */
    fun events(timeoutMillis: Long = 2_000): List<DiagnosticEvent> =
        store?.events(timeoutMillis).orEmpty()

    fun storageSummary(timeoutMillis: Long = 2_000): JSONObject =
        JSONObject(store?.summary(timeoutMillis)?.toString() ?: """{"available":false}""")

    /** Clears diagnostic history only. Training data, settings and backups are untouched. */
    fun clear(context: Context) {
        store?.clear {
            context.applicationContext
                .getSharedPreferences(
                    org.racedaydreams.health.PreferencesHealthSyncStateStore.NAME,
                    Context.MODE_PRIVATE,
                )
                .edit()
                .clear()
                .apply()
        }
    }

    /** Test hook: wait for queued work, including a pending flush. */
    internal fun drain() {
        store?.flushNow(timeoutMillis = 5_000)
    }

    fun toJson(event: DiagnosticEvent): JSONObject =
        JSONObject(DiagnosticEventJson.encode(event).toString())

    fun fromJson(json: JSONObject): DiagnosticEvent = DiagnosticEventJson.decode(json.toString())
}
