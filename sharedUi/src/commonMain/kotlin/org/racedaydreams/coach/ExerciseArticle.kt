package org.racedaydreams.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.anatomy.ExerciseMuscleMap
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConfigurations
import org.racedaydreams.domain.strength.ExerciseInstructionCatalog
import org.racedaydreams.domain.strength.ExerciseLoggingGuidance
import org.racedaydreams.domain.strength.MuscleTargetCatalog
import org.racedaydreams.domain.strength.ReviewedAlternatives
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.TechniqueGuide
import org.racedaydreams.domain.strength.lessons.ExerciseLesson
import org.racedaydreams.domain.strength.lessons.ExerciseLessons

/** Another exercise worth reading about, and why. */
internal class RelatedExercise(val id: String, val name: String, val why: String?)

/**
 * The exercises offered beside this one: those chosen one by one with what carries over and what
 * does not, then those its guide names. Only exercises that can still be chosen, never itself,
 * never one already shown as easier or harder.
 */
internal fun articleAlternatives(id: String, lesson: ExerciseLesson?): List<RelatedExercise> {
    val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises()).associateBy { it.id() }
    val shown = setOf(id, lesson?.easier?.exerciseId, lesson?.harder?.exerciseId)
    val reviewed =
        ReviewedAlternatives.partial(id).mapNotNull { partial ->
            offered[partial.id]?.let {
                RelatedExercise(partial.id, it.name(), "${partial.keeps} ${partial.differs}")
            }
        }
    val byName = offered.values.associateBy(StrengthExercise::name)
    val named =
        TechniqueGuide.forExercise(id)?.alternatives().orEmpty().mapNotNull { name ->
            byName[name]?.let { RelatedExercise(it.id(), it.name(), null) }
        }
    return (reviewed + named).filter { it.id !in shown }.distinctBy { it.id }.take(4)
}

/**
 * 0.43: the Exercise Wiki article. It shows the same picture, steps and muscles as the short guide,
 * from the same source, and adds what the exercise is for, how to put mistakes right and what to do
 * instead. Reading it never starts, records or changes any training.
 */
@Composable
internal fun ExerciseArticle(
    id: String,
    picture: (@Composable () -> Unit)?,
    openExercise: ((String) -> Unit)?,
) {
    val guide = ExerciseInstructionCatalog.find(id)
    val lesson = remember(id) { ExerciseLessons.find(id) }
    val name = ExerciseCatalog.definition(id)?.exercise()?.name() ?: id
    if (guide != null) Text(guide.overview(), style = MaterialTheme.typography.bodyLarge)
    picture?.invoke()
    if (guide == null) return
    if (lesson != null)
        ArticleSection("What it is for", Glyph.FLAG, ChartHue.PLUM, "article-benefits") {
            Text(lesson.purpose, style = MaterialTheme.typography.bodyMedium)
            lesson.main.forEach { Labelled("Main benefit: ${it.label.lowercase()}", it.meaning) }
            if (lesson.supporting.isNotEmpty())
                Labelled(
                    "Also helps",
                    lesson.supporting
                        .joinToString { it.label.lowercase() }
                        .replaceFirstChar { it.uppercase() } + ".",
                )
        }
    MuscleTargetCatalog.find(id)?.let { targets ->
        ArticleSection("Muscles worked", Glyph.BODY, ChartHue.CORAL, "article-muscles") {
            ExerciseMuscleMap(name, targets)
        }
    }
    ArticleSection("Equipment and setup", Glyph.DUMBBELL, ChartHue.TEAL, "article-setup") {
        Labelled("Equipment", guide.equipment())
        val choices = ExerciseConfigurations.of(id)
        if (choices.size > 1)
            choices.forEach { choice -> choice.instructions?.let { Labelled(choice.label, it) } }
        Labelled("Starting position", guide.setup())
    }
    ArticleSection("Step by step", Glyph.LIST, ChartHue.PLUM, "article-steps") {
        guide.steps().forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
                Text(
                    "${index + 1}.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(step, style = MaterialTheme.typography.bodyMedium)
            }
        }
        guide.breathing()?.let { Labelled("Breathing", it) }
    }
    if (guide.cues().isNotEmpty())
        ArticleSection("Technique tips", Glyph.SPARK, ChartHue.TEAL, "article-tips") {
            guide.cues().forEach {
                Text("• ${it.trimEnd('.')}.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    if (lesson == null) return
    ArticleSection(
        "Mistakes and how to put them right",
        Glyph.CHECK,
        ChartHue.CORAL,
        "article-mistakes",
    ) {
        lesson.corrected().forEach {
            Column(
                Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
            ) {
                Text(
                    "Mistake: ${it.mistake.trimEnd('.')}.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Try this: ${it.correction}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    ArticleSection("Easier and harder", Glyph.SWAP, ChartHue.TEAL, "article-steps-up") {
        StepLink("Easier", lesson.easier, openExercise)
        StepLink("Harder", lesson.harder, openExercise)
        lesson.variation?.let { Labelled("A fair variation", it) }
    }
    val alternatives = remember(id) { articleAlternatives(id, lesson) }
    ArticleSection(
        "When to choose something else",
        Glyph.SWAP,
        ChartHue.PLUM,
        "article-alternatives",
    ) {
        Text(lesson.instead, style = MaterialTheme.typography.bodyMedium)
        if (alternatives.isNotEmpty()) {
            Text(
                "Similar exercises",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            alternatives.forEach { ExerciseLink(it.name, it.why, it.id, null, openExercise) }
        }
    }
    if (lesson.sports.isNotEmpty())
        ExpandableSection(
            "In your sport",
            lesson.sports.keys.joinToString { it.label },
            "article-sports",
            glyph = Glyph.FLAG,
        ) {
            Panel(contentPadding = PaddingValues(16.dp)) {
                lesson.sports.forEach { (sport, words) -> Labelled(sport.label, words) }
                Text(
                    "General information. It does not change your plan or your goals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    ExpandableSection(
        "Safety and measurement",
        "What to watch for, and how sets are recorded",
        "article-safety",
        glyph = Glyph.SHIELD,
    ) {
        Panel(contentPadding = PaddingValues(16.dp)) {
            guide.safety()?.let { Labelled("Safety", it) }
            ExerciseLoggingGuidance.forExercise(id)?.let { Labelled("Recording a set", it) }
            Text(
                "General guidance, not an assessment of you. Start light, stop if something hurts, and ask a qualified coach if you are unsure about a movement.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ArticleSection(
    title: String,
    glyph: Glyph,
    hue: ChartHue,
    tag: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(Modifier.testTag(tag), verticalArrangement = Arrangement.spacedBy(CoachSpace.Card)) {
        SectionLabel(title, glyph, hue)
        Panel(contentPadding = PaddingValues(16.dp), content = content)
    }
}

@Composable
private fun Labelled(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun StepLink(label: String, step: ExerciseLesson.Step, open: ((String) -> Unit)?) {
    val id = step.exerciseId
    if (id == null) Labelled(label, step.words)
    else
        ExerciseLink(
            ExerciseCatalog.definition(id)?.exercise()?.name() ?: id,
            step.words,
            id,
            label,
            open,
        )
}

/** Leads to another article; Back returns to this one. Plain text where nothing can open. */
@Composable
private fun ExerciseLink(
    name: String,
    why: String?,
    id: String,
    label: String?,
    open: ((String) -> Unit)?,
) {
    val title = if (label == null) name else "$label: $name"
    if (open == null) {
        Labelled(title, why.orEmpty())
        return
    }
    Surface(
        onClick = { open(id) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
            Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch).testTag("article-open-$id"),
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (why != null) Text(why, style = MaterialTheme.typography.bodyMedium)
            }
            LibraryOpenIcon()
        }
    }
}
