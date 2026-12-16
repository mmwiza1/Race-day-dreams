package org.racedaydreams.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.racedaydreams.health.HealthAvailability
import org.racedaydreams.health.HealthConnectGateway
import org.racedaydreams.health.HealthSyncFailure
import org.racedaydreams.health.HealthSyncStatus

@Composable
internal fun HealthActivityStatus(state: CoachUiState, refresh: (() -> Unit)? = null) {
    val status = state.activitySync
    if (status.result == null && status.lastChecked == null && !status.checking) return
    val cached = state.activities.any { it.source().provider() == HealthConnectGateway.PROVIDER }
    if (
        state.healthAvailability == HealthAvailability.UNAVAILABLE &&
            status.lastChecked == null &&
            !cached
    )
        return

    val message =
        when {
            status.recovering -> "Checking Health Connect history"
            status.checking -> "Checking for new activities"
            status.result == HealthSyncStatus.PERMISSION_REQUIRED ->
                "Allow exercise access to check for runs."
            status.result == HealthSyncStatus.UPDATE_REQUIRED ->
                "Update Health Connect to check for runs."
            status.result == HealthSyncStatus.UNAVAILABLE -> "Health Connect is unavailable."
            status.result == HealthSyncStatus.FAILED -> failureText(status.failure)
            status.changes.added == 1 -> "1 new run imported"
            status.changes.added > 1 -> "${status.changes.added} new runs imported"
            status.changes.any -> "Imported running history updated"
            status.result == HealthSyncStatus.SUCCESS ||
                status.result == HealthSyncStatus.PARTIAL -> "Up to date. No new runs found."
            else -> null
        }
    fun label(instant: java.time.Instant) =
        instant
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium)
        val lastSuccess = status.lastChecked
        Text(
            if (lastSuccess != null) "Last successful check ${label(lastSuccess)}"
            else "No successful check yet",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val attempted = status.lastAttempted
        if (
            status.result == HealthSyncStatus.FAILED &&
                attempted != null &&
                (lastSuccess == null || attempted > lastSuccess)
        )
            Text(
                "Last attempt ${label(attempted)} did not finish",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        if (status.metricRetries > 0)
            Text(
                "Distance or heart rate for ${status.metricRetries} runs will be retried at the next check.",
                style = MaterialTheme.typography.bodySmall,
            )
        if (status.result == HealthSyncStatus.PARTIAL && status.metricRetries == 0)
            Text(
                "Some distance or older measurements are unavailable with the current access.",
                style = MaterialTheme.typography.bodySmall,
            )
        if (status.bodyFailed)
            Text(
                "Body measurements could not be refreshed.",
                style = MaterialTheme.typography.bodySmall,
            )
        if (
            refresh != null &&
                (HealthConnectGateway.EXERCISE_PERMISSION in state.healthPermissions ||
                    status.lastChecked != null ||
                    cached)
        )
            TextButton(refresh, Modifier.heightIn(min = 48.dp)) { Text("Check for new runs") }
    }
}

private fun failureText(failure: HealthSyncFailure?): String =
    when (failure) {
        HealthSyncFailure.RATE_LIMITED ->
            "Health Connect is limiting requests right now. Try again in a few minutes."
        HealthSyncFailure.PROVIDER_UNAVAILABLE,
        HealthSyncFailure.PROVIDER_ERROR -> "Health Connect did not respond. Try again."
        HealthSyncFailure.STORAGE ->
            "New runs could not be saved. Your existing history is unchanged. Try again."
        else ->
            "Could not check Health Connect. Try again. If this continues, export a diagnostic report from Settings."
    }
