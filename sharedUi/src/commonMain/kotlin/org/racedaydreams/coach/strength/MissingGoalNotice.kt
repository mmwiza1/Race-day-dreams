package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.MissingGoal

/**
 * A goal exercise the plan leaves out, shown where the plan is reviewed and never folded away.
 * [reconsider] is offered when changing the athlete's choices could bring it back.
 */
@Composable
internal fun MissingGoalNotice(
    goal: MissingGoal,
    plan: String,
    enabled: Boolean,
    reconsider: (() -> Unit)?,
) {
    SemanticCard(Tile.Insight) {
        Text(
            goal.title(plan),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        goal.explanation().forEach { Text(it) }
        if (reconsider != null)
            OutlinedButton(
                onClick = reconsider,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
            ) {
                Text(
                    if (goal.reason == MissingGoal.Reason.EQUIPMENT) "Review my equipment"
                    else "Change my choices"
                )
            }
    }
}
