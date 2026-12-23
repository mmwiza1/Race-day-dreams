package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.GlyphIcon
import org.racedaydreams.coach.SemanticCard
import org.racedaydreams.coach.Tile
import org.racedaydreams.coach.plural
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthSession

/*
 * 0.31.1: personal bests where the athlete meets them. StrengthAchievements decides what counts;
 * these parts only word it. A first result is a benchmark and is never called a PB.
 */

/** The words beside a set: a PB, or the first result of its history. */
class SetBadge(val text: String, val improvement: Boolean)

/** One badge a set; a PB wins when a set is also a first result of another history. */
internal fun setBadges(found: List<StrengthAchievements.Recognition>): Map<String, SetBadge> =
    found
        .sortedBy { it.improvement() }
        .associate {
            it.setId() to
                SetBadge(
                    when {
                        it.improvement() -> "New PB"
                        it.point.key()?.load() != null -> "First benchmark at this weight"
                        else -> "First benchmark"
                    },
                    it.improvement(),
                )
        }

/** Badges for a past workout: new PBs only, so an old first result is not marked for ever. */
fun pastSetBadges(found: List<StrengthAchievements.Achievement>?): Map<String, SetBadge> =
    found.orEmpty().associate { it.point.actual()!!.id() to SetBadge("New PB", true) }

/** New PBs by workout, worked out off the UI thread; empty until ready. */
@Composable
fun rememberWorkoutPbs(
    sessions: List<StrengthSession>
): Map<String, List<StrengthAchievements.Achievement>> {
    val found by
        produceState(emptyMap<String, List<StrengthAchievements.Achievement>>(), sessions) {
            value =
                withContext(Dispatchers.Default) {
                    StrengthAchievements.achievementsByWorkout(sessions)
                }
        }
    return found
}

/** "New personal best", or how many exercises have one; nothing when the workout has none. */
@Composable
fun WorkoutPbBadge(found: List<StrengthAchievements.Achievement>?) {
    val count = StrengthAchievements.exercises(found.orEmpty())
    if (count == 0) return
    Row(
        Modifier.testTag("workout-pb-badge"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(Glyph.TROPHY, MaterialTheme.colorScheme.primary, 18.dp)
        Text(
            if (count == 1) "New personal best" else "New personal bests in $count exercises",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
internal fun SetBadgeText(badge: SetBadge, modifier: Modifier = Modifier) {
    val colour =
        if (badge.improvement) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.testTag(if (badge.improvement) "set-new-pb" else "set-benchmark"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlyphIcon(if (badge.improvement) Glyph.TROPHY else Glyph.FLAG, colour, 16.dp)
        Text(
            badge.text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (badge.improvement) FontWeight.Bold else null,
            color = colour,
        )
    }
}

/** What a finished workout achieved: each PB against the best it beat, then first benchmarks. */
@Composable
internal fun WorkoutPbSummary(
    found: List<StrengthAchievements.Recognition>,
    unit: MassUnit,
    decimal: (Double) -> String,
) {
    val improved = found.filter { it.improvement() }
    val first =
        found.filter { !it.improvement() }.map { it.point.exercise()!!.name() }.distinct() -
            improved.map { it.point.exercise()!!.name() }.toSet()
    val text = RecordText(unit, { "" }, decimal)
    if (improved.isNotEmpty())
        SemanticCard(Tile.Achievement) {
            Column(
                Modifier.fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("workout-new-pbs"),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlyphIcon(Glyph.TROPHY, MaterialTheme.colorScheme.primary, 24.dp)
                    Text(
                        plural(improved.size, "new PB"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                for (item in improved) Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        item.point.exercise()!!.name(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${text.compactValue(item.point)} · previous best ${text.previous(item.point, item.previous!!)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    if (first.isNotEmpty())
        Text(
            "First benchmarks recorded: ${first.take(6).joinToString(", ")}" +
                if (first.size > 6) " +${first.size - 6} more" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("workout-benchmarks"),
        )
}
