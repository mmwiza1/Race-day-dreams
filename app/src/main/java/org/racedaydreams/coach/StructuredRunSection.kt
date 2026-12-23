package org.racedaydreams.coach

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.activity.SharedStructuredRunSection
import org.racedaydreams.data.SupportStore
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.storage.SqliteRunningSupportArchives

@Composable
fun StructuredRunSection(state: CoachUiState, model: CoachViewModel, activity: ActivityRecord) {
    val context = LocalContext.current
    val run by
        produceState<SqliteRunningSupportArchives.StructuredRun?>(null, activity.id()) {
            value =
                withContext(Dispatchers.IO) {
                    SupportStore(context).structuredRun(activity.source().recordId())
                }
        }
    run?.let {
        SharedStructuredRunSection(
            it,
            activity,
            state,
            { UUID.randomUUID().toString() },
            { result -> model.runningEvidence.saveResult(result) },
        )
    }
}
