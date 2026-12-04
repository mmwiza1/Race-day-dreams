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
            status.result == HealthSyncStatus.FAILED -> "Could not check Health Connect. Try again."
            status.changes.added == 1 -> "1 new run imported"
            status.changes.added > 1 -> "${status.changes.added} new runs imported"
            status.changes.any -> "Imported running history updated"
            else -> null
        }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium)
        status.lastChecked?.let {
            val label =
                it.atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
            Text(
                "Last activity check $label",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (status.result == HealthSyncStatus.PARTIAL)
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
