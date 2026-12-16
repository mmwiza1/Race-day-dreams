package org.racedaydreams.health

import android.content.Context
import java.time.Instant
import org.json.JSONObject

/**
 * Operational state of Health Connect run checks (0.26.1, USER-BUG-001). It survives restarts so
 * Settings can show the last attempt separately from the last success, and so repeated failures
 * inside the change feed can trigger a safe full re-read. It is diagnostic state, not training
 * history: it lives in no-backup preferences and never holds health records or provider cursors.
 */
internal data class HealthSyncState(
    val lastAttemptAt: Instant? = null,
    val lastAttemptStatus: String? = null,
    val lastTrigger: String? = null,
    val lastSuccessAt: Instant? = null,
    val lastFailureAt: Instant? = null,
    val lastFailureCategory: String? = null,
    val lastFailureStage: String? = null,
    val lastFailureException: String? = null,
    val lastFailureMessage: String? = null,
    val consecutiveFailures: Int = 0,
    /** Sanitised aggregate report of the most recent attempt (see DIAGNOSTIC_FIELD_REFERENCE). */
    val lastReport: JSONObject? = null,
) {
    fun toJson(): JSONObject =
        JSONObject()
            .put("lastAttemptAt", lastAttemptAt?.toString() ?: JSONObject.NULL)
            .put("lastAttemptStatus", lastAttemptStatus ?: JSONObject.NULL)
            .put("lastTrigger", lastTrigger ?: JSONObject.NULL)
            .put("lastSuccessAt", lastSuccessAt?.toString() ?: JSONObject.NULL)
            .put("lastFailureAt", lastFailureAt?.toString() ?: JSONObject.NULL)
            .put("lastFailureCategory", lastFailureCategory ?: JSONObject.NULL)
            .put("lastFailureStage", lastFailureStage ?: JSONObject.NULL)
            .put("lastFailureException", lastFailureException ?: JSONObject.NULL)
            .put("lastFailureMessage", lastFailureMessage ?: JSONObject.NULL)
            .put("consecutiveFailures", consecutiveFailures)
            .put("lastReport", lastReport ?: JSONObject.NULL)

    companion object {
        fun fromJson(json: JSONObject?): HealthSyncState {
            if (json == null) return HealthSyncState()
            fun text(name: String) = json.optString(name).takeIf { it.isNotBlank() && it != "null" }
            fun instant(name: String) = text(name)?.let { runCatching { Instant.parse(it) }.getOrNull() }
            return HealthSyncState(
                lastAttemptAt = instant("lastAttemptAt"),
                lastAttemptStatus = text("lastAttemptStatus"),
                lastTrigger = text("lastTrigger"),
                lastSuccessAt = instant("lastSuccessAt"),
                lastFailureAt = instant("lastFailureAt"),
                lastFailureCategory = text("lastFailureCategory"),
                lastFailureStage = text("lastFailureStage"),
                lastFailureException = text("lastFailureException"),
                lastFailureMessage = text("lastFailureMessage"),
                consecutiveFailures = json.optInt("consecutiveFailures", 0),
                lastReport = json.optJSONObject("lastReport"),
            )
        }
    }
}

internal interface HealthSyncStateStore {
    fun read(): HealthSyncState

    fun write(state: HealthSyncState)

    fun clear()
}

internal class InMemoryHealthSyncStateStore : HealthSyncStateStore {
    @Volatile private var state = HealthSyncState()

    override fun read() = state

    override fun write(state: HealthSyncState) {
        this.state = state
    }

    override fun clear() {
        state = HealthSyncState()
    }
}

internal class PreferencesHealthSyncStateStore(context: Context) : HealthSyncStateStore {
    private val preferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    override fun read(): HealthSyncState =
        runCatching {
                HealthSyncState.fromJson(preferences.getString(KEY, null)?.let(::JSONObject))
            }
            .getOrDefault(HealthSyncState())

    override fun write(state: HealthSyncState) {
        // Called from the import's IO dispatcher; apply() never blocks the caller on disk.
        runCatching { preferences.edit().putString(KEY, state.toJson().toString()).apply() }
    }

    override fun clear() {
        runCatching { preferences.edit().remove(KEY).apply() }
    }

    companion object {
        const val NAME = "health-sync-state"
        private const val KEY = "state"

        fun read(context: Context): HealthSyncState = PreferencesHealthSyncStateStore(context).read()
    }
}
