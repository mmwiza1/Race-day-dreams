package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.lessons.*

/**
 * 0.43 content standard (docs/exercise-wiki-0.43/STANDARD.md). These checks find what a machine can
 * find. They do not replace reading the articles, which is recorded separately.
 */
class ExerciseLessonsTest {
    private val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises())
    private val lessons = offered.map { assertNotNull(ExerciseLessons.find(it.id()), it.id()) }

    private fun fail(problems: List<String>) =
        assertTrue(problems.isEmpty(), problems.joinToString("\n", "\n"))

    private fun ExerciseLesson.sentences(): List<String> =
        listOfNotNull(purpose, variation, easier.words, harder.words, instead) +
            corrected().map { it.correction } +
            sports.values

    @Test
    fun everySelectableExerciseHasOneCompleteArticle() {
        assertEquals(517, offered.size)
        assertEquals(offered.map { it.id() }.toSet(), ExerciseLessons.ids())
        fail(
            lessons.mapNotNull { lesson ->
                val guide = assertNotNull(ExerciseInstructionCatalog.find(lesson.id))
                when {
                    lesson.purpose.length < 45 -> "${lesson.id}: thin purpose"
                    lesson.main.isEmpty() || lesson.main.size > 3 -> "${lesson.id}: main benefits"
                    lesson.main.any { it in lesson.supporting } -> "${lesson.id}: benefit twice"
                    (lesson.main + lesson.supporting).let { it.size != it.toSet().size } ->
                        "${lesson.id}: benefit repeated"
                    lesson.corrected().size != guide.mistakes().size ->
                        "${lesson.id}: ${lesson.corrected().size} corrections for ${guide.mistakes().size} mistakes"
                    guide.steps().size < 2 -> "${lesson.id}: steps"
                    guide.overview().isBlank() || guide.equipment().isBlank() ->
                        "${lesson.id}: guide"
                    lesson.sentences().any { it.length < 8 } -> "${lesson.id}: empty words"
                    else -> null
                }
            }
        )
        // Every correction belongs to a mistake; none is dropped by pairing them.
        assertEquals(
            lessons.sumOf { ExerciseInstructionCatalog.find(it.id)!!.mistakes().size },
            lessons.sumOf { it.corrections.size },
        )
    }

    @Test
    fun easierAndHarderLeadToRealExercisesAndNeverContradict() {
        val ids = offered.map { it.id() }.toSet()
        val problems = mutableListOf<String>()
        for (lesson in lessons) {
            for (step in listOf(lesson.easier, lesson.harder)) {
                val to = step.exerciseId ?: continue
                if (to !in ids) problems += "${lesson.id} -> $to is not offered"
                if (to == lesson.id) problems += "${lesson.id} leads to itself"
            }
            val easier = lesson.easier.exerciseId
            val harder = lesson.harder.exerciseId
            if (easier != null && easier == harder) problems += "${lesson.id}: both ways to $easier"
            if (easier != null && ExerciseLessons.find(easier)?.easier?.exerciseId == lesson.id)
                problems += "${lesson.id} and $easier are each easier than the other"
            if (harder != null && ExerciseLessons.find(harder)?.harder?.exerciseId == lesson.id)
                problems += "${lesson.id} and $harder are each harder than the other"
        }
        fail(problems.distinct())
    }

    @Test
    fun benefitsAgreeWithTheKindOfExercise() {
        val problems = mutableListOf<String>()
        for (lesson in lessons) {
            val metadata = ExerciseMetadataCatalog.require(lesson.id)
            val roles = metadata.roles()
            val exercise = ExerciseCatalog.definition(lesson.id)!!.exercise()
            fun check(ok: Boolean, words: String) {
                if (!ok) problems += "${lesson.id}: $words"
            }
            if (ExerciseMetadata.Role.STATIC_STRETCH in roles) {
                check(
                    lesson.main.all {
                        it == TrainingBenefit.FLEXIBILITY || it == TrainingBenefit.MOBILITY
                    },
                    "a held stretch is for ${lesson.main}",
                )
                check(!lesson.develops(TrainingBenefit.STRENGTH), "a stretch builds strength")
            }
            if (ExerciseMetadata.Role.POWER == metadata.primaryRole())
                check(lesson.develops(TrainingBenefit.POWER), "a power exercise without power")
            if (ExerciseMetadata.Role.GRIP == metadata.primaryRole())
                check(
                    lesson.develops(TrainingBenefit.GRIP) ||
                        lesson.develops(TrainingBenefit.GRIP_ENDURANCE),
                    "a grip exercise without grip",
                )
            if (ExerciseMetadata.Role.CORE == metadata.primaryRole())
                check(
                    TrainingBenefit.CARDIO !in lesson.main ||
                        ExerciseMetadata.Role.CONDITIONING in roles,
                    "trunk work as cardio",
                )
            if (exercise.mode() == StrengthExercise.Mode.WEIGHTED && exercise.estimateOneRepMax())
                check(
                    lesson.develops(TrainingBenefit.STRENGTH) ||
                        lesson.develops(TrainingBenefit.POWER),
                    "a heavy lift without strength",
                )
        }
        fail(problems)
    }

    @Test
    fun nothingClaimsWhatAnExerciseCannotPromise() {
        val claims =
            listOf(
                "prevents injur",
                "prevent injur",
                "injury-proof",
                "bulletproof",
                "guarantee",
                "cures",
                "heals",
                "fixes your",
                "corrects posture",
                "burns fat",
                "tones",
                "detox",
                "scientifically",
                "the best exercise",
                "will make you faster",
            )
        // Saying that there is no proof or promise is allowed, and wanted.
        val denied = Regex("\\b(no|not|never|nor|missing|proof that)\\b")
        val fillers =
            listOf(
                "maintain good form",
                "use good form",
                "proper technique",
                "correct technique",
                "engage your core",
                "avoid injury",
                "listen to your body",
                "todo",
                "tbc",
                "lorem",
                "placeholder",
            )
        val problems = mutableListOf<String>()
        for (lesson in lessons) {
            val guide = ExerciseInstructionCatalog.find(lesson.id)!!
            for (sentence in lesson.sentences() + guide.overview() + guide.steps() + guide.cues()) {
                val low = sentence.lowercase()
                claims
                    .filter { it in low && !denied.containsMatchIn(low) }
                    .forEach { problems += "${lesson.id}: claims \"$it\": $sentence" }
                fillers.filter { it in low }.forEach { problems += "${lesson.id}: says \"$it\"" }
                if ('%' in sentence) problems += "${lesson.id}: a percentage"
                if (Regex("\\b\\d+ ?(sets|reps|x)\\b").containsMatchIn(low))
                    problems += "${lesson.id}: a prescription: $sentence"
            }
        }
        fail(problems)
    }

    @Test
    fun wordsAreBritishAndComplete() {
        val american =
            Regex(
                "\\b(center|color|stabiliz|program\\b|programs|favorite|meter\\b|meters|fiber|gray|behavior|emphasiz|minimiz|maximiz)",
                RegexOption.IGNORE_CASE,
            )
        fail(
            lessons.flatMap { lesson ->
                (lesson.sentences()).mapNotNull {
                    when {
                        american.containsMatchIn(it) -> "${lesson.id}: American: $it"
                        "  " in it || it.trim() != it -> "${lesson.id}: spaces: $it"
                        it.last() !in ".!?" -> "${lesson.id}: unfinished: $it"
                        !it.first().isUpperCase() && !it.first().isDigit() ->
                            "${lesson.id}: starts small: $it"
                        else -> null
                    }
                }
            }
        )
    }

    @Test
    fun articlesAreWrittenForTheirOwnExercise() {
        val purposes = lessons.groupBy { it.purpose }.filterValues { it.size > 1 }
        fail(purposes.map { (words, same) -> "${same.map { it.id }}: $words" })
        // The same short correction may be right twice, but no article is a copy of another.
        val copies = mutableListOf<String>()
        val byText = lessons.groupBy { it.corrections.sorted() }
        for ((_, same) in byText) if (same.size > 1) copies += "${same.map { it.id }} corrections"
        for ((words, same) in lessons.groupBy { it.instead }) if (same.size > 3)
            copies += "${same.size} times: $words"
        fail(copies)
    }

    @Test
    fun climbingWordsKeepGeneralStrengthApartFromFingers() {
        val problems = mutableListOf<String>()
        for (lesson in lessons) {
            val words = lesson.sports[SportUse.CLIMBING]?.lowercase() ?: continue
            if (
                "finger strength" in words &&
                    "not" !in words &&
                    "else" !in words &&
                    "elsewhere" !in words
            )
                problems += "${lesson.id}: $words"
        }
        fail(problems)
    }

    @Test
    fun olderDuplicatesOpenTheArticleOfTheirReplacement() {
        for (old in listOf("lunge", "forward-lunge", "dumbbell-lunge", "row", "calf-raise")) {
            val lesson = assertNotNull(ExerciseLessons.find(old), old)
            assertEquals(ExerciseCatalog.legacyDuplicateOf(old), lesson.id)
        }
        assertNull(ExerciseLessons.find("custom-1"))
        assertNull(ExerciseLessons.find(null))
    }
}
