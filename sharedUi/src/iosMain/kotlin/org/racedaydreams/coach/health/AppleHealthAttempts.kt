package org.racedaydreams.coach.health

import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.health.HealthSyncAttempt
import org.racedaydreams.health.HealthSyncAttemptStore
import org.racedaydreams.health.HealthSyncFailure
import org.racedaydreams.health.HealthSyncStatus
import platform.Foundation.NSUserDefaults

/** Times and result names only; not part of training backups. */
internal object AppleHealthAttempts : HealthSyncAttemptStore {
    private const val KEY = "healthkit.last-import.v1"

    override fun load(): HealthSyncAttempt? {
        val saved = NSUserDefaults.standardUserDefaults.dictionaryForKey(KEY) ?: return null
        val at = instant(saved["at"]) ?: return null
        val status = HealthSyncStatus.entries.firstOrNull { it.name == saved["status"] }
        return HealthSyncAttempt(
            at,
            status ?: return null,
            HealthSyncFailure.entries.firstOrNull { it.name == saved["failure"] },
            instant(saved["success"]),
        )
    }

    override fun save(attempt: HealthSyncAttempt) {
        val values = mutableMapOf<Any?, Any?>()
        values["at"] = attempt.attemptedAt.getEpochSecond().toString()
        values["status"] = attempt.status.name
        attempt.failure?.let { values["failure"] = it.name }
        attempt.lastSuccessAt?.let { values["success"] = it.getEpochSecond().toString() }
        NSUserDefaults.standardUserDefaults.setObject(values, forKey = KEY)
    }

    private fun instant(value: Any?): Instant? =
        (value as? String)?.toLongOrNull()?.let { Instants.ofEpochSecond(it) }
}
