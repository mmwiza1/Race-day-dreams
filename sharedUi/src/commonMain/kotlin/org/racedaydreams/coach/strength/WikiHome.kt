@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.Panel
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.lessons.CapabilitySearch
import org.racedaydreams.domain.strength.lessons.TrainingBenefit

/**
 * What the Wiki lists. A name always wins; words that ask for an ability are answered from the
 * articles. Filters and hidden exercises apply to both.
 */
internal class WikiFound(
    val rows: List<StrengthExercise>,
    val relatedFrom: Int?,
    val similar: Boolean,
    /** What a wish was understood as, or null for a search by name. */
    val understood: String?,
    /** A wish that shares the words of a name search, offered beside its results. */
    val offer: String?,
    /** Why each exercise is listed, by exercise. */
    val why: Map<String?, String>,
) {
    companion object {
        fun of(
            exercises: List<StrengthExercise>,
            query: String,
            favourites: Set<String>,
            recent: List<String>,
            hidden: Set<String>,
            own: Map<String, List<String>>,
            benefit: String?,
            keep: (StrengthExercise) -> Boolean,
        ): WikiFound {
            fun named(words: String) =
                ExerciseSearch.find(exercises, words, favourites, recent, hidden, own).only(keep)
            val names = named(query)
            val shown by lazy { exercises.filter { it.id() !in hidden && keep(it) } }
            if (query.isBlank()) {
                if (benefit == null)
                    return WikiFound(names.rows, names.relatedFrom, false, null, null, emptyMap())
                return answer(
                    CapabilitySearch.developing(shown, TrainingBenefit.valueOf(benefit)),
                    TrainingBenefit.valueOf(benefit).label,
                )
            }
            val wish = CapabilitySearch.find(shown, query)
            if (wish != null && (wish.asked || names.named == 0))
                return answer(wish.matches, wish.title)
            if (wish == null && names.named == 0)
                CapabilitySearch.exerciseAskedAbout(query)?.let(::named)?.let {
                    if (it.named > 0)
                        return WikiFound(
                            it.rows,
                            it.relatedFrom,
                            it.similar,
                            null,
                            null,
                            emptyMap(),
                        )
                }
            return WikiFound(
                names.rows,
                names.relatedFrom,
                names.similar,
                null,
                wish?.title,
                emptyMap(),
            )
        }

        private fun answer(matches: List<CapabilitySearch.Match>, title: String) =
            WikiFound(
                matches.map { it.exercise },
                null,
                false,
                title,
                null,
                matches.associate { it.exercise.id() to it.why },
            )
    }
}

private val wishes =
    listOf(
        "Improve my balance",
        "Strengthen my hips",
        "Improve running stability",
        "Develop grip endurance",
        "Improve ankle mobility",
        "Strengthen my core",
        "Improve single-leg strength",
        "Develop explosive power",
    )

/** The first thing on the Wiki: a few wishes to tap, and the ways to browse. */
@Composable
internal fun WikiHome(ask: (String) -> Unit, browse: (String) -> Unit) {
    Panel(Modifier.testTag("wiki-home"), PaddingValues(16.dp)) {
        Text(
            "What would you like to improve?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Type it above in your own words, or start with one of these.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        ) {
            wishes.forEach { wish ->
                AssistChip(
                    onClick = { ask(wish) },
                    label = { Text(wish) },
                    modifier = Modifier.heightIn(min = CoachSpace.Touch).testTag("wiki-wish-$wish"),
                )
            }
        }
        Text(
            "Or browse by",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        ) {
            for ((label, category) in
                listOf(
                    "Benefit" to "Benefit",
                    "Muscle" to "Body area",
                    "Movement" to "Movement",
                    "Equipment" to "Equipment",
                    "Sport" to "Sport",
                )) AssistChip(
                onClick = { browse(category) },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = CoachSpace.Touch).testTag("wiki-browse-$label"),
            )
        }
    }
}

/** One choice of several, or none. */
@Composable
internal fun WikiChoices(
    choices: List<Pair<String, String>>,
    selected: String?,
    tag: String,
    choose: (String?) -> Unit,
) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        choices.forEach { (key, label) ->
            CoachFilterChip(
                selected = selected == key,
                onClick = { choose(if (selected == key) null else key) },
                label = { Text(label) },
                modifier = Modifier.testTag("$tag-$key"),
            )
        }
    }
