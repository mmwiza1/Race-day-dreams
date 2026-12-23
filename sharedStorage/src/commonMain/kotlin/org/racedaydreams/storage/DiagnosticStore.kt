package org.racedaydreams.storage

import kotlin.concurrent.Volatile
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticJournal
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSink
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem

/** One small private file outside every backup. Any call may throw; the store absorbs it. */
interface DiagnosticFile {
    /** The whole text, or null when there is no history yet. */
    fun read(): String?

    /**
     * Replaces the file as a whole: a stopped process leaves the old text or the new, never half.
     */
    fun write(text: String)

    fun delete()

    fun size(): Long
}

/** Runs actions one at a time, in order, away from the caller. */
interface DiagnosticQueue {
    fun post(action: () -> Unit)

    fun postDelayed(delayMillis: Long, action: () -> Unit)

    /** Waits for [action] to run after everything already queued; null after the timeout. */
    fun <T : Any> await(timeoutMillis: Long, action: () -> T): T?
}

/**
 * The device-local diagnostic history on Android and iPhone (0.31). Callers only enqueue; the
 * bounded [DiagnosticJournal] and the file are touched on [queue] alone. Routine events are written
 * together after [FLUSH_DELAY_MILLIS], errors at once. Nothing here is uploaded, backed up or able
 * to throw into the operation being described: a full disk costs diagnostics, never training data.
 */
class DiagnosticStore(
    private val file: DiagnosticFile,
    private val queue: DiagnosticQueue,
    private val clock: () -> Long,
    private val journal: DiagnosticJournal = DiagnosticJournal(),
) : DiagnosticSink {
    private var ready = false
    private var dirty = false
    private var flushQueued = false
    private var writeFailures = 0
    @Volatile private var started = false

    /** Loads the retained history. Events recorded before this finishes are kept after it. */
    fun start() {
        if (started) return
        started = true
        post {
            var damaged = 0
            val loaded = ArrayList<DiagnosticEvent>()
            val text =
                runCatching { if (file.size() > MAX_FILE_BYTES) null else file.read().orEmpty() }
                    .getOrNull()
            if (text == null) damaged++
            text
                ?.lineSequence()
                ?.filter { it.isNotBlank() }
                ?.forEach { line ->
                    runCatching { DiagnosticEventJson.decode(line) }
                        .onSuccess { loaded += it }
                        .onFailure { damaged++ }
                }
            journal.replaceAll(loaded + journal.snapshot(), clock())
            ready = true
            if (damaged > 0) {
                journal.add(
                    DiagnosticEvent(
                        clock(),
                        DiagnosticSubsystem.DIAGNOSTICS,
                        "history_damaged",
                        DiagnosticOutcome.PARTIAL,
                        context = mapOf("unreadableEntries" to damaged.toString()),
                        recoveryAction = "readable-events-kept",
                    )
                )
                dirty = true
            }
            if (dirty) flush()
        }
    }

    override fun nowMillis(): Long = clock()

    override fun record(event: DiagnosticEvent) = post {
        journal.add(event, clock())
        dirty = true
        if (event.severity == DiagnosticSeverity.ERROR) flush()
        else if (!flushQueued) {
            flushQueued = true
            queue.postDelayed(FLUSH_DELAY_MILLIS) {
                runCatching {
                    flushQueued = false
                    flush()
                }
            }
        }
    }

    /** Snapshot for a report, after everything already recorded; empty if unavailable. */
    fun events(timeoutMillis: Long = 2_000): List<DiagnosticEvent> =
        runCatching { queue.await(timeoutMillis) { journal.snapshot() } }.getOrNull().orEmpty()

    fun summary(timeoutMillis: Long = 2_000): JsonObject =
        runCatching {
                queue.await(timeoutMillis) {
                    buildJsonObject {
                        put("events", journal.size)
                        put("estimatedBytes", journal.estimatedBytes)
                        put("fileBytes", runCatching { file.size() }.getOrDefault(0L))
                        put("maxEvents", journal.maxEvents)
                        put("maxBytes", journal.maxBytes)
                        put("maxAgeDays", journal.maxAgeMillis / 86_400_000L)
                        put("writeFailures", writeFailures)
                    }
                }
            }
            .getOrNull() ?: buildJsonObject { put("available", false) }

    /** Removes the diagnostic history only, then notes that it was cleared. */
    fun clear(alsoClear: () -> Unit = {}) {
        post {
            journal.clear()
            dirty = false
            runCatching { file.delete() }
            runCatching(alsoClear)
        }
        record(
            DiagnosticEvent(
                clock(),
                DiagnosticSubsystem.DIAGNOSTICS,
                "history_cleared",
                DiagnosticOutcome.COMPLETED,
            )
        )
    }

    /** Writes now and waits briefly: used when the app is about to be suspended or closed. */
    fun flushNow(timeoutMillis: Long = 1_000) {
        runCatching {
            queue.await(timeoutMillis) {
                flush()
                true
            }
        }
    }

    private fun flush() {
        if (!ready || !dirty) return
        try {
            file.write(
                buildString {
                    journal.snapshot().forEach {
                        append(DiagnosticEventJson.encode(it).toString()).append('\n')
                    }
                }
            )
            dirty = false
        } catch (_: Throwable) {
            // Kept in memory and tried again with the next event.
            writeFailures++
        }
    }

    private fun post(action: () -> Unit) {
        runCatching { queue.post { runCatching(action) } }
    }

    companion object {
        const val FLUSH_DELAY_MILLIS = 2_000L

        /** Far above the journal's own limit: a larger file is damaged and is not read. */
        const val MAX_FILE_BYTES = 4L * 1024 * 1024
    }
}
