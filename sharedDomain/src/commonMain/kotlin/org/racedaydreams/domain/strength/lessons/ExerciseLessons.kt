package org.racedaydreams.domain.strength.lessons

import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseInstructionCatalog

/**
 * What an exercise develops, in the fixed words of the Exercise Wiki (0.43). They describe an
 * exercise to a reader. No programme, record or coaching rule reads them.
 */
enum class TrainingBenefit(internal val code: String, val label: String, val meaning: String) {
    STRENGTH("strength", "Muscular strength", "Producing more force."),
    MUSCLE("muscle", "Muscle development", "Building muscle over time."),
    ENDURANCE("endurance", "Muscular endurance", "Repeating or holding an effort for longer."),
    BALANCE("balance", "Balance", "Staying steady on a small or moving base."),
    COORDINATION("coordination", "Coordination", "Timing several parts of the body together."),
    JOINT("joint", "Joint stability", "Keeping a joint steady and in place while it is loaded."),
    TRUNK(
        "trunk",
        "Trunk stability",
        "Keeping the middle of the body firm while arms or legs move.",
    ),
    MOBILITY("mobility", "Mobility", "Moving a joint through its range with control."),
    FLEXIBILITY("flexibility", "Flexibility", "Lengthening muscles to reach further."),
    POWER("power", "Power", "Producing force quickly."),
    GRIP("grip", "Grip strength", "Holding on to something heavy."),
    GRIP_ENDURANCE("gripend", "Grip endurance", "Holding on for longer."),
    CARDIO("cardio", "Cardiovascular conditioning", "Working the heart and lungs."),
    CONTROL("control", "Movement control", "Moving slowly and exactly where you intend."),
    SINGLE("single", "Unilateral strength", "Strength of one arm or leg at a time."),
    ROTATION("rotation", "Rotational control", "Turning the trunk and stopping the turn."),
    ANTI_ROTATION("antirot", "Anti-rotation", "Resisting a pull that tries to turn you."),
    ANTI_EXTENSION("antiext", "Anti-extension", "Resisting a pull that tries to arch your back."),
    ANTI_LATERAL_FLEXION(
        "antilat",
        "Anti-lateral flexion",
        "Resisting a pull that tries to bend you sideways.",
    );

    internal companion object {
        val byCode = entries.associateBy { it.code }
    }
}

/** The sports an article may speak to. */
enum class SportUse(internal val code: String, val label: String) {
    RUNNING("run", "Running"),
    STRENGTH("lift", "Strength training"),
    CLIMBING("climb", "Bouldering and climbing"),
    HYROX("hyrox", "HYROX and hybrid training");

    internal companion object {
        val byCode = entries.associateBy { it.code }
    }
}

/** The teaching part of one exercise. The how-to, muscles and equipment stay in its guide. */
class ExerciseLesson
internal constructor(
    val id: String,
    val purpose: String,
    val main: List<TrainingBenefit>,
    val supporting: List<TrainingBenefit>,
    /** One for each mistake of the guide, in its order. */
    internal val corrections: List<String>,
    val variation: String?,
    val easier: Step,
    val harder: Step,
    val sports: Map<SportUse, String>,
    val instead: String,
) {
    /** Another exercise and why, or a change to this one when [exerciseId] is null. */
    class Step(val exerciseId: String?, val words: String)

    class Correction(val mistake: String, val correction: String)

    fun corrected(): List<Correction> =
        ExerciseInstructionCatalog.find(id)?.mistakes().orEmpty().zip(corrections) {
            mistake,
            correction ->
            // Some guides write "Avoid bouncing"; beside its correction it is the mistake itself.
            Correction(
                mistake.removePrefix("Avoid ").replaceFirstChar { it.uppercase() },
                correction,
            )
        }

    fun develops(benefit: TrainingBenefit): Boolean = benefit in main || benefit in supporting
}

/** Every article, read once when the first one is opened. Nothing here is stored or sent. */
object ExerciseLessons {
    private val all: Map<String, ExerciseLesson> by lazy {
        val out = LinkedHashMap<String, ExerciseLesson>()
        for (text in
            listOf(
                LESSONS_LEGS,
                LESSONS_LUNGE,
                LESSONS_PUSH,
                LESSONS_PULL,
                LESSONS_ARMS,
                LESSONS_CORE,
                LESSONS_WHOLE,
                LESSONS_POWER,
                LESSONS_CONDITIONING,
                LESSONS_MOBILITY,
            )) for (lesson in read(text)) check(out.put(lesson.id, lesson) == null) { lesson.id }
        out
    }

    /** An exercise kept only for older history shares the article of the one that replaced it. */
    fun find(id: String?): ExerciseLesson? = all[ExerciseCatalog.legacyDuplicateOf(id) ?: id]

    fun ids(): Set<String> = all.keys

    internal fun read(text: String): List<ExerciseLesson> {
        val out = ArrayList<ExerciseLesson>()
        var id: String? = null
        var lines = ArrayList<Pair<String, String>>()
        fun close() {
            id?.let { out += lesson(it, lines) }
            lines = ArrayList()
        }
        for (line in text.lineSequence()) {
            if (line.isBlank()) continue
            val key = line.substringBefore(' ')
            val value = line.substringAfter(' ').trim()
            if (key == "#") {
                close()
                id = value
            } else lines.add(key to value)
        }
        close()
        return out
    }

    private fun lesson(id: String, lines: List<Pair<String, String>>): ExerciseLesson {
        fun one(key: String): String =
            requireNotNull(lines.singleOrNull { it.first == key }?.second) { "$id: $key" }
        fun codes(key: String): List<TrainingBenefit> =
            lines
                .firstOrNull { it.first == key }
                ?.second
                .orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { requireNotNull(TrainingBenefit.byCode[it]) { "$id: $it" } }
        fun step(key: String): ExerciseLesson.Step {
            val value = one(key)
            require('|' in value) { "$id: $key" }
            return ExerciseLesson.Step(
                value.substringBefore('|').trim().ifEmpty { null },
                value.substringAfter('|').trim(),
            )
        }
        val sports = LinkedHashMap<SportUse, String>()
        for (use in SportUse.entries) lines
            .firstOrNull { it.first == use.code }
            ?.let { sports[use] = it.second }
        val known =
            setOf("why", "for", "also", "fix", "vary", "easier", "harder", "instead") +
                SportUse.byCode.keys
        for ((key, _) in lines) require(key in known) { "$id: $key" }
        return ExerciseLesson(
            id,
            one("why"),
            codes("for"),
            codes("also"),
            lines.filter { it.first == "fix" }.map { it.second },
            lines.firstOrNull { it.first == "vary" }?.second,
            step("easier"),
            step("harder"),
            sports,
            one("instead"),
        )
    }
}
