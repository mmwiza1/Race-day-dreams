package org.racedaydreams.data

import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticJournal
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSink
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

/**
 * Device-local, bounded diagnostic history (0.26.1). All journal access happens on one low-priority
 * background thread, so callers (including the main thread) only enqueue. Writes are coalesced
 * (2 s, errors immediately) into an AtomicFile under noBackupFilesDir: never part of Android or
 * Race Day Dreams backups, never uploaded. Nothing here can throw into the recorded operation.
 */
object AndroidDiagnostics : DiagnosticSink {
    private const val DIRECTORY = "diagnostics"
    private const val FILE = "events.jsonl"
    private const val FLUSH_DELAY_MILLIS = 2_000L

    private val journal = DiagnosticJournal()
    private var file: AtomicFile? = null
    private var pendingFlush: ScheduledFuture<*>? = null
    @Volatile private var installed = false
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

    @JvmStatic
    fun install(context: Context) {
        if (installed) return
        installed = true
        processStartElapsed =
            runCatching { Process.getStartElapsedRealtime() }.getOrDefault(SystemClock.elapsedRealtime())
        val directory = File(context.applicationContext.noBackupFilesDir, DIRECTORY)
        post {
            directory.mkdirs()
            val target = AtomicFile(File(directory, FILE))
            file = target
            val loaded =
                runCatching {
                        target
                            .readFully()
                            .toString(Charsets.UTF_8)
                            .lineSequence()
                            .filter { it.isNotBlank() }
                            .mapNotNull { line -> runCatching { fromJson(JSONObject(line)) }.getOrNull() }
                            .toList()
                    }
                    .getOrDefault(emptyList())
            // Events recorded before loading finished are kept and placed after the history.
            val early = journal.snapshot()
            journal.replaceAll(loaded + early, nowMillis())
        }
        Diagnostics.sink = this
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

    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun record(event: DiagnosticEvent) {
        post {
            journal.add(event, nowMillis())
            scheduleFlush(immediate = event.severity == DiagnosticSeverity.ERROR)
        }
    }

    /** Snapshot for export; waits briefly for queued events. Empty if the store is unavailable. */
    fun events(timeoutMillis: Long = 2_000): List<DiagnosticEvent> =
        runCatching { executor.submit<List<DiagnosticEvent>> { journal.snapshot() }.get(timeoutMillis, TimeUnit.MILLISECONDS) }
            .getOrDefault(emptyList())

    fun storageSummary(timeoutMillis: Long = 2_000): JSONObject =
        runCatching {
                executor
                    .submit<JSONObject> {
                        JSONObject()
                            .put("events", journal.size)
                            .put("estimatedBytes", journal.estimatedBytes)
                            .put("fileBytes", file?.baseFile?.length() ?: 0L)
                            .put("maxEvents", journal.maxEvents)
                            .put("maxBytes", journal.maxBytes)
                            .put("maxAgeDays", journal.maxAgeMillis / 86_400_000L)
                    }
                    .get(timeoutMillis, TimeUnit.MILLISECONDS)
            }
            .getOrDefault(JSONObject().put("available", false))

    /** Clears diagnostic history only. Training data, settings and backups are untouched. */
    fun clear(context: Context) {
        post {
            journal.clear()
            file?.delete()
            runCatching {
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
        Diagnostics.record(DiagnosticSubsystem.DIAGNOSTICS, "history_cleared", DiagnosticOutcome.COMPLETED)
    }

    /** Test hook: wait for queued work, including a pending flush. */
    internal fun drain() {
        runCatching { executor.submit { flushNow() }.get(5, TimeUnit.SECONDS) }
    }

    private fun post(action: () -> Unit) {
        runCatching { executor.execute { runCatching(action) } }
    }

    private fun scheduleFlush(immediate: Boolean) {
        if (immediate) {
            pendingFlush?.cancel(false)
            pendingFlush = null
            flushNow()
            return
        }
        if (pendingFlush != null) return
        pendingFlush =
            runCatching {
                    executor.schedule({ runCatching { flushNow() } }, FLUSH_DELAY_MILLIS, TimeUnit.MILLISECONDS)
                }
                .getOrNull()
    }

    private fun flushNow() {
        pendingFlush = null
        val target = file ?: return
        val text = buildString { journal.snapshot().forEach { append(toJson(it).toString()).append('\n') } }
        val stream = runCatching { target.startWrite() }.getOrNull() ?: return
        try {
            stream.write(text.toByteArray(Charsets.UTF_8))
            target.finishWrite(stream)
        } catch (_: Exception) {
            target.failWrite(stream)
        }
    }

    fun toJson(event: DiagnosticEvent): JSONObject =
        JSONObject().apply {
            put("at", java.time.Instant.ofEpochMilli(event.atMillis).toString())
            if (event.repeat > 1) {
                put("repeat", event.repeat)
                put("lastAt", java.time.Instant.ofEpochMilli(event.lastAtMillis).toString())
            }
            put("subsystem", event.subsystem)
            put("operation", event.operation)
            put("outcome", event.outcome.name)
            put("severity", event.severity.name)
            event.operationId?.let { put("operationId", it) }
            event.trigger?.let { put("trigger", it) }
            event.stage?.let { put("stage", it) }
            event.durationMillis?.let { put("durationMillis", it) }
            event.errorCategory?.let { put("errorCategory", it) }
            event.exceptionType?.let { put("exceptionType", it) }
            event.errorMessage?.let { put("errorMessage", it) }
            if (event.context.isNotEmpty()) put("context", JSONObject(event.context as Map<*, *>))
            event.recoveryAction?.let { put("recoveryAction", it) }
            event.recoveryOutcome?.let { put("recoveryOutcome", it) }
        }

    fun fromJson(json: JSONObject): DiagnosticEvent {
        fun text(name: String) = json.optString(name).takeIf { json.has(name) && it.isNotEmpty() }
        val at = java.time.Instant.parse(json.getString("at")).toEpochMilli()
        val context = json.optJSONObject("context")
        return DiagnosticEvent(
            atMillis = at,
            subsystem = json.getString("subsystem"),
            operation = json.getString("operation"),
            outcome = DiagnosticOutcome.valueOf(json.getString("outcome")),
            severity = DiagnosticSeverity.valueOf(json.getString("severity")),
            operationId = text("operationId"),
            trigger = text("trigger"),
            stage = text("stage"),
            durationMillis = if (json.has("durationMillis")) json.getLong("durationMillis") else null,
            errorCategory = text("errorCategory"),
            exceptionType = text("exceptionType"),
            errorMessage = text("errorMessage"),
            context = context?.keys()?.asSequence()?.associateWith { context.getString(it) } ?: emptyMap(),
            recoveryAction = text("recoveryAction"),
            recoveryOutcome = text("recoveryOutcome"),
            repeat = json.optInt("repeat", 1),
            lastAtMillis = text("lastAt")?.let { java.time.Instant.parse(it).toEpochMilli() } ?: at,
        )
    }
}
