package org.racedaydreams.domain.diagnostics

import kotlin.concurrent.Volatile
import kotlin.random.Random
import kotlin.time.TimeSource

/**
 * Application-wide diagnostic standard (0.26.1). Events describe meaningful subsystem boundaries
 * (an import, a generation, a save) and never carry health records, coordinates, names, tokens or
 * workout histories. Recording is best effort: a diagnostic failure never reaches the caller. See
 * docs/health-connect-diagnostics-0.26.1/DIAGNOSTIC_ARCHITECTURE.md.
 */
enum class DiagnosticOutcome {
    SCHEDULED,
    STARTED,
    COMPLETED,
    PARTIAL,
    FAILED,
    CANCELLED,
    SKIPPED,
}

enum class DiagnosticSeverity {
    INFO,
    WARNING,
    ERROR,
}

/** Stable subsystem names used in exported reports. */
object DiagnosticSubsystem {
    const val HEALTH_CONNECT = "health_connect"
    const val APPLE_HEALTH = "apple_health"
    const val LIFECYCLE = "lifecycle"
    const val RECORDING = "recording"
    const val PREPARATION = "preparation"
    const val STRENGTH = "strength"
    const val COACHING = "coaching"
    const val PERSISTENCE = "persistence"
    const val PERFORMANCE = "performance"
    const val UPDATES = "updates"
    const val DIAGNOSTICS = "diagnostics"
    const val WIDGETS = "widgets"
}

data class DiagnosticEvent(
    val atMillis: Long,
    val subsystem: String,
    val operation: String,
    val outcome: DiagnosticOutcome,
    val severity: DiagnosticSeverity = defaultSeverity(outcome),
    val operationId: String? = null,
    val trigger: String? = null,
    val stage: String? = null,
    val durationMillis: Long? = null,
    val errorCategory: String? = null,
    val exceptionType: String? = null,
    val errorMessage: String? = null,
    val context: Map<String, String> = emptyMap(),
    val recoveryAction: String? = null,
    val recoveryOutcome: String? = null,
    /** Identical repeated events are coalesced; [lastAtMillis] is the newest occurrence. */
    val repeat: Int = 1,
    val lastAtMillis: Long = atMillis,
) {
    internal fun coalesceKey(): List<Any?> =
        listOf(
            subsystem,
            operation,
            outcome,
            severity,
            stage,
            errorCategory,
            exceptionType,
            trigger,
            if (severity == DiagnosticSeverity.INFO) context else null,
        )

    companion object {
        fun defaultSeverity(outcome: DiagnosticOutcome): DiagnosticSeverity =
            when (outcome) {
                DiagnosticOutcome.FAILED -> DiagnosticSeverity.ERROR
                DiagnosticOutcome.PARTIAL,
                DiagnosticOutcome.CANCELLED -> DiagnosticSeverity.WARNING
                else -> DiagnosticSeverity.INFO
            }
    }
}

/**
 * Bounded retention. Old events age out; when the count or byte budget is exceeded the oldest INFO
 * events go first, then WARNING, so routine successes cannot overwrite recent failures.
 */
class DiagnosticJournal(
    val maxEvents: Int = DEFAULT_MAX_EVENTS,
    val maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    val maxBytes: Int = DEFAULT_MAX_BYTES,
    private val coalesceWindow: Int = 25,
) {
    private val events = ArrayList<DiagnosticEvent>()
    private var bytes = 0

    val size: Int
        get() = events.size

    val estimatedBytes: Int
        get() = bytes

    fun add(event: DiagnosticEvent, nowMillis: Long = event.atMillis) {
        val key = event.coalesceKey()
        val from = maxOf(0, events.size - coalesceWindow)
        for (index in events.indices.reversed()) {
            if (index < from) break
            val prior = events[index]
            if (prior.coalesceKey() == key) {
                val merged =
                    event.copy(
                        atMillis = prior.atMillis,
                        repeat = prior.repeat + event.repeat,
                        lastAtMillis = event.lastAtMillis,
                    )
                events.removeAt(index)
                bytes -= estimate(prior)
                append(merged)
                enforce(nowMillis)
                return
            }
        }
        append(event)
        enforce(nowMillis)
    }

    private fun append(event: DiagnosticEvent) {
        events.add(event)
        bytes += estimate(event)
    }

    fun enforce(nowMillis: Long) {
        val oldest = nowMillis - maxAgeMillis
        val iterator = events.iterator()
        while (iterator.hasNext()) {
            val event = iterator.next()
            if (event.lastAtMillis < oldest) {
                iterator.remove()
                bytes -= estimate(event)
            }
        }
        while (events.size > maxEvents || bytes > maxBytes) {
            val victim =
                events.indexOfFirst { it.severity == DiagnosticSeverity.INFO }.takeIf { it >= 0 }
                    ?: events
                        .indexOfFirst { it.severity == DiagnosticSeverity.WARNING }
                        .takeIf { it >= 0 }
                    ?: 0
            bytes -= estimate(events.removeAt(victim))
        }
    }

    fun snapshot(): List<DiagnosticEvent> = events.toList()

    fun replaceAll(loaded: List<DiagnosticEvent>, nowMillis: Long) {
        events.clear()
        bytes = 0
        loaded.sortedBy { it.lastAtMillis }.forEach(::append)
        enforce(nowMillis)
    }

    fun clear() {
        events.clear()
        bytes = 0
    }

    companion object {
        const val DEFAULT_MAX_EVENTS = 500
        const val DEFAULT_MAX_AGE_MILLIS = 14L * 24 * 60 * 60 * 1000
        const val DEFAULT_MAX_BYTES = 512 * 1024

        /** Conservative serialized-size estimate (UTF-8 JSON with field names). */
        fun estimate(event: DiagnosticEvent): Int {
            var size = 260
            size += event.subsystem.length + event.operation.length
            size += (event.operationId?.length ?: 0) + (event.trigger?.length ?: 0)
            size += (event.stage?.length ?: 0) + (event.errorCategory?.length ?: 0)
            size += (event.exceptionType?.length ?: 0) + (event.errorMessage?.length ?: 0)
            size += (event.recoveryAction?.length ?: 0) + (event.recoveryOutcome?.length ?: 0)
            event.context.forEach { (k, v) -> size += k.length + v.length + 6 }
            return size
        }
    }
}

/** Removes values that could identify a person, a record or a credential from free text. */
object DiagnosticSanitizer {
    const val MAX_MESSAGE = 160
    private val rules =
        listOf(
            Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}") to "<email>",
            Regex("[a-z][a-z0-9+.-]*://\\S+", RegexOption.IGNORE_CASE) to "<uri>",
            Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") to
                "<id>",
            Regex("(?:/[\\w.@-]+){2,}/?") to "<path>",
            Regex("-?\\d{1,3}\\.\\d{4,}") to "<number>",
            Regex("[A-Za-z0-9+/=_-]{20,}") to "<token>",
            Regex("\\d{5,}") to "<n>",
        )

    fun message(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var text = raw.replace('\n', ' ').replace('\r', ' ')
        for ((pattern, replacement) in rules) text = pattern.replace(text, replacement)
        text = text.trim()
        return if (text.length > MAX_MESSAGE) text.take(MAX_MESSAGE - 1) + "…" else text
    }

    fun exceptionType(error: Throwable?): String? =
        error?.let { it::class.simpleName ?: "Throwable" }

    /** Context values are short identifiers or counts; anything else is truncated and cleaned. */
    fun contextValue(raw: Any?): String = message(raw?.toString())?.take(80) ?: ""
}

/** Platform persistence. Implementations must never block or throw into the caller. */
interface DiagnosticSink {
    fun nowMillis(): Long

    fun record(event: DiagnosticEvent)
}

/** Global, best-effort entry point. No sink (tests) means a no-op. */
object Diagnostics {
    @Volatile var sink: DiagnosticSink? = null

    fun newOperationId(): String =
        Random.nextLong().toULong().toString(16).padStart(16, '0').take(10)

    fun record(
        subsystem: String,
        operation: String,
        outcome: DiagnosticOutcome,
        trigger: String? = null,
        stage: String? = null,
        durationMillis: Long? = null,
        context: Map<String, Any?> = emptyMap(),
        error: Throwable? = null,
        errorCategory: String? = null,
        operationId: String? = null,
        severity: DiagnosticSeverity? = null,
        recoveryAction: String? = null,
        recoveryOutcome: String? = null,
    ) {
        val target = sink ?: return
        try {
            target.record(
                DiagnosticEvent(
                    atMillis = target.nowMillis(),
                    subsystem = subsystem,
                    operation = operation,
                    outcome = outcome,
                    severity = severity ?: DiagnosticEvent.defaultSeverity(outcome),
                    operationId = operationId,
                    trigger = trigger,
                    stage = stage,
                    durationMillis = durationMillis,
                    errorCategory = errorCategory ?: error?.let { "exception" },
                    exceptionType = DiagnosticSanitizer.exceptionType(error),
                    errorMessage = DiagnosticSanitizer.message(error?.message),
                    context =
                        context
                            .filterValues { it != null }
                            .mapValues { DiagnosticSanitizer.contextValue(it.value) },
                    recoveryAction = recoveryAction,
                    recoveryOutcome = recoveryOutcome,
                )
            )
        } catch (_: Throwable) {
            // Diagnostics must never affect the operation being described.
        }
    }

    fun begin(
        subsystem: String,
        operation: String,
        trigger: String? = null,
        context: Map<String, Any?> = emptyMap(),
        announce: Boolean = false,
    ): DiagnosticOperation {
        val op = DiagnosticOperation(subsystem, operation, trigger, newOperationId())
        if (announce) op.event(DiagnosticOutcome.STARTED, context = context)
        return op
    }

    /**
     * Times [block] and records completion or failure; the block's result and errors pass through.
     */
    inline fun <T> measure(
        subsystem: String,
        operation: String,
        trigger: String? = null,
        context: Map<String, Any?> = emptyMap(),
        summary: (T) -> Map<String, Any?> = { emptyMap() },
        block: () -> T,
    ): T {
        val op = begin(subsystem, operation, trigger)
        val result =
            try {
                block()
            } catch (error: Throwable) {
                // sharedDomain has no coroutines dependency; cancellation is recognised by name.
                if (error::class.simpleName?.endsWith("CancellationException") == true)
                    op.event(DiagnosticOutcome.CANCELLED, context = context)
                else op.fail(error, context = context)
                throw error
            }
        op.event(
            DiagnosticOutcome.COMPLETED,
            context = context + runCatching { summary(result) }.getOrDefault(emptyMap()),
        )
        return result
    }
}

/** One correlated operation; every event it records carries the same operation identifier. */
class DiagnosticOperation(
    val subsystem: String,
    val operation: String,
    val trigger: String?,
    val id: String,
) {
    private val started = TimeSource.Monotonic.markNow()
    var stage: String? = null

    val elapsedMillis: Long
        get() = started.elapsedNow().inWholeMilliseconds

    fun event(
        outcome: DiagnosticOutcome,
        context: Map<String, Any?> = emptyMap(),
        stage: String? = this.stage,
        error: Throwable? = null,
        errorCategory: String? = null,
        severity: DiagnosticSeverity? = null,
        recoveryAction: String? = null,
        recoveryOutcome: String? = null,
        name: String = operation,
    ) =
        Diagnostics.record(
            subsystem,
            name,
            outcome,
            trigger = trigger,
            stage = stage,
            durationMillis =
                if (outcome == DiagnosticOutcome.STARTED || outcome == DiagnosticOutcome.SCHEDULED)
                    null
                else elapsedMillis,
            context = context,
            error = error,
            errorCategory = errorCategory,
            operationId = id,
            severity = severity,
            recoveryAction = recoveryAction,
            recoveryOutcome = recoveryOutcome,
        )

    fun fail(
        error: Throwable?,
        context: Map<String, Any?> = emptyMap(),
        errorCategory: String? = null,
        recoveryAction: String? = null,
    ) =
        event(
            DiagnosticOutcome.FAILED,
            context = context,
            error = error,
            errorCategory = errorCategory,
            recoveryAction = recoveryAction,
        )
}
