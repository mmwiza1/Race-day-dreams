package org.racedaydreams.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.coaching.PlanFeasibility
import org.racedaydreams.domain.coaching.goalAt
import org.racedaydreams.domain.presentation.UnfinishedWork
import org.racedaydreams.domain.time.Instant

/**
 * UX26-005: the unfinished training on this device, read again whenever a [keys] value changes and
 * each time the screen is shown, so a saved or discarded item never lingers. A failed read shows
 * nothing here; each discipline's own screen still reports its state.
 */
@Composable
fun rememberUnfinishedWork(
    read: suspend () -> List<UnfinishedWork>,
    vararg keys: Any?,
): List<UnfinishedWork> {
    val found by
        produceState(emptyList<UnfinishedWork>(), *keys) {
            value =
                try {
                    read()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyList()
                }
        }
    return found
}

/** One card for every unfinished item. Finishing and discarding stay on the item's own screen. */
@Composable
fun UnfinishedWorkCard(
    items: List<UnfinishedWork>,
    startedOn: (Instant) -> String,
    open: (UnfinishedWork.Kind) -> Unit,
) {
    if (items.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth().testTag("unfinished-work"),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        ) {
            items.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny)) {
                    Text(
                        item.heading(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        item.detail(startedOn(item.startedAt)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(
                        onClick = { open(item.kind) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                    ) {
                        Text(item.action())
                    }
                }
            }
            if (items.any { !it.live })
                Text(UnfinishedWork.NOTE, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** UX26-003: the Plan screen's own verdict, until it is acknowledged for this goal. */
@Composable
internal fun HomeFeasibilityNotice(
    state: CoachUiState,
    today: org.racedaydreams.domain.time.LocalDate,
    editGoal: () -> Unit,
    acknowledge: ((String) -> Unit)?,
) {
    val version = state.currentPlan ?: return
    val goal = version.goalAt(today, state.races)
    val assessment =
        remember(version, state.baseline, goal) {
            PlanFeasibility.assess(
                version.plan(),
                goal,
                version.goalSnapshot().preferences(),
                state.baseline,
            )
        } ?: return
    val key = PlanFeasibility.noticeKey(goal, assessment)
    if (state.feasibilityAcknowledged == key) return
    PlanFeasibilityCard(
        assessment,
        editGoal,
        acknowledge = acknowledge?.let { save -> { save(key) } },
    )
}
