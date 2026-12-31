package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.health.HealthExportRecord
import org.racedaydreams.domain.health.HealthImportState

/** The parts of a diagnostic report that describe recorded events, the same on both platforms. */
object DiagnosticReportSections {
    /** Report format shared by Android and iPhone. */
    const val VERSION = 4
    private const val ERROR_HISTORY = 30

    /** Per-subsystem event limits keep a typical export well under 100 KB. */
    private val shared =
        linkedMapOf(
            DiagnosticSubsystem.LIFECYCLE to 20,
            DiagnosticSubsystem.RECORDING to 20,
            DiagnosticSubsystem.PREPARATION to 20,
            DiagnosticSubsystem.STRENGTH to 20,
            DiagnosticSubsystem.COACHING to 20,
            DiagnosticSubsystem.PERSISTENCE to 20,
            DiagnosticSubsystem.PERFORMANCE to 20,
            DiagnosticSubsystem.DIAGNOSTICS to 5,
        )

    /** Subsystems named here are always present, so "no events" differs from "not supported". */
    val android =
        linkedMapOf(DiagnosticSubsystem.HEALTH_CONNECT to 40) +
            shared +
            (DiagnosticSubsystem.UPDATES to 20)
    val apple =
        linkedMapOf(DiagnosticSubsystem.APPLE_HEALTH to 40) +
            shared +
            (DiagnosticSubsystem.WIDGETS to 10)

    fun subsystems(events: List<DiagnosticEvent>, limits: Map<String, Int>): JsonObject =
        buildJsonObject {
            val grouped = events.groupBy { it.subsystem }
            (limits.keys + grouped.keys).distinct().forEach { name ->
                val list = grouped[name].orEmpty()
                putJsonObject(name) {
                    put("eventCount", list.sumOf { it.repeat })
                    putJsonObject("outcomes") {
                        list
                            .groupBy { it.outcome.name }
                            .forEach { (outcome, same) -> put(outcome, same.sumOf { it.repeat }) }
                    }
                    put("lastSuccessAt", list.latest { it.outcome == DiagnosticOutcome.COMPLETED })
                    put("lastFailureAt", list.latest { it.severity == DiagnosticSeverity.ERROR })
                    putJsonArray("recent") {
                        list.takeLast(limits[name] ?: 10).forEach {
                            add(DiagnosticEventJson.encode(it))
                        }
                    }
                }
            }
        }

    /**
     * The optional readings and what this app added: times, outcomes and counts. Never a reading, a
     * record identifier, a source or the provider's marker.
     */
    fun healthReadings(
        imports: List<HealthImportState>,
        exports: List<HealthExportRecord>,
        gym: SqliteImportedWorkouts? = null,
    ): JsonObject = buildJsonObject {
        putJsonArray("imports") {
            for (state in imports) add(
                buildJsonObject {
                    put("measure", state.measure.name)
                    put("outcome", state.outcome.name)
                    put("lastAttemptAt", state.lastAttempt.toString())
                    put("lastSuccessAt", state.lastSuccess?.toString())
                    put("imported", state.imported)
                    put("removed", state.removed)
                    put("skipped", state.skipped)
                    put("markerRecoveries", state.recovered)
                    put("failure", state.failure)
                }
            )
        }
        gym?.let { put("gymWorkouts", gymWorkouts(it)) }
        putJsonObject("added") {
            for (state in HealthExportRecord.State.entries) put(
                state.name,
                exports.count { it.state == state },
            )
        }
    }

    /** No times of workouts, heart rate, calories, names, places or apps. */
    private fun gymWorkouts(store: SqliteImportedWorkouts): JsonObject = buildJsonObject {
        val state = store.state()
        val workouts = store.all()
        val reading = store.reading(workouts)
        put("outcome", state?.outcome?.name)
        put("lastAttemptAt", state?.lastAttempt?.toString())
        put("lastSuccessAt", state?.lastSuccess?.toString())
        put("skipped", state?.skipped)
        put("markerRecoveries", state?.recovered)
        put("failure", state?.failure)
        put("kept", workouts.size)
        put("counted", reading.counted.size)
        put("questions", reading.questions.size)
        put("takenOut", workouts.count { it.answers.removed })
        put("deletedAtSource", workouts.count { it.goneAtSource })
        put("withHeartRate", workouts.count { it.measures.averageHeartRate != null })
        put(
            "withCalories",
            workouts.count {
                it.measures.activeCalories != null || it.measures.totalCalories != null
            },
        )
        putJsonObject("kinds") {
            for ((kind, of) in workouts.groupBy { it.kind }) put(kind.name, of.size)
        }
    }

    fun errorHistory(events: List<DiagnosticEvent>): JsonArray =
        JsonArray(
            events
                .filter { it.severity != DiagnosticSeverity.INFO }
                .takeLast(ERROR_HISTORY)
                .map(DiagnosticEventJson::encode)
        )

    private fun List<DiagnosticEvent>.latest(matching: (DiagnosticEvent) -> Boolean): String? =
        filter(matching).maxOfOrNull { it.lastAtMillis }?.let(DiagnosticEventJson::instant)
}
