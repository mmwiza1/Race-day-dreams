package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.time.Instants

/**
 * One diagnostic event as one JSON line, identical on Android and iPhone (the field names Android
 * has written since 0.26.1), so a history or report from either can be read by the same tools.
 */
object DiagnosticEventJson {
    fun encode(event: DiagnosticEvent): JsonObject = buildJsonObject {
        put("at", instant(event.atMillis))
        if (event.repeat > 1) {
            put("repeat", event.repeat)
            put("lastAt", instant(event.lastAtMillis))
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
        if (event.context.isNotEmpty())
            putJsonObject("context") { event.context.forEach { (key, value) -> put(key, value) } }
        event.recoveryAction?.let { put("recoveryAction", it) }
        event.recoveryOutcome?.let { put("recoveryOutcome", it) }
    }

    /** Throws for anything that is not a complete event; the store skips such a line. */
    fun decode(line: String): DiagnosticEvent {
        val json = Json.parseToJsonElement(line).jsonObject
        fun text(name: String) =
            json[name]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }
        fun required(name: String) = requireNotNull(text(name)) { "Missing $name" }
        val at = millis(required("at"))
        return DiagnosticEvent(
            atMillis = at,
            subsystem = required("subsystem"),
            operation = required("operation"),
            outcome = DiagnosticOutcome.valueOf(required("outcome")),
            severity = DiagnosticSeverity.valueOf(required("severity")),
            operationId = text("operationId"),
            trigger = text("trigger"),
            stage = text("stage"),
            durationMillis = json["durationMillis"]?.jsonPrimitive?.long,
            errorCategory = text("errorCategory"),
            exceptionType = text("exceptionType"),
            errorMessage = text("errorMessage"),
            context =
                json["context"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty(),
            recoveryAction = text("recoveryAction"),
            recoveryOutcome = text("recoveryOutcome"),
            repeat = json["repeat"]?.jsonPrimitive?.int ?: 1,
            lastAtMillis = text("lastAt")?.let(::millis) ?: at,
        )
    }

    fun instant(millis: Long): String =
        Instants.ofEpochSecond(millis.floorDiv(1000L), millis.mod(1000L) * 1_000_000L).toString()

    private fun millis(text: String): Long {
        val at = StoredInstant.parse(text)
        return at.getEpochSecond() * 1000 + at.getNano() / 1_000_000
    }
}
