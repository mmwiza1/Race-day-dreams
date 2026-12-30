package org.racedaydreams.domain.strength

/**
 * 0.41: one way of writing the words of an exercise, used for the names in the catalogue and for
 * what is typed. Abbreviations, British and American words, joined words and plurals become the
 * same words. Only words that mean the same thing are joined here; two movements never are.
 */
internal object ExerciseWords {
    val joining = setOf("and", "to", "with", "the", "a", "of", "on", "&", "+")

    private val separators =
        charArrayOf(' ', '-', '/', '(', ')', ',', '\t', '\n', '\u000B', '\u000C', '\r')

    /**
     * Longer phrases first, so "one arm" is read before "arm". Each side is already in singular.
     */
    private val phrases: Map<String, List<Pair<List<String>, List<String>>>> =
        listOf(
                "press up" to "push up",
                "pressup" to "push up",
                "pushup" to "push up",
                "pullup" to "pull up",
                "chinup" to "chin up",
                "situp" to "sit up",
                "stepup" to "step up",
                "db" to "dumbbell",
                "dumb bell" to "dumbbell",
                "kb" to "kettlebell",
                "kettle bell" to "kettlebell",
                "bb" to "barbell",
                "bar bell" to "barbell",
                "bw" to "bodyweight",
                "body weight" to "bodyweight",
                "med ball" to "medicine ball",
                "stability ball" to "swiss ball",
                "exercise ball" to "swiss ball",
                "gym ball" to "swiss ball",
                "hex bar" to "trap bar",
                "trx" to "suspension",
                "resistance band" to "band",
                "banded" to "band",
                "elastic" to "band",
                "sa" to "single arm",
                "sl" to "single leg",
                "one arm" to "single arm",
                "one armed" to "single arm",
                "1 arm" to "single arm",
                "one leg" to "single leg",
                "one legged" to "single leg",
                "1 leg" to "single leg",
                "legged" to "leg",
                "armed" to "arm",
                "feet" to "foot",
                "dl" to "deadlift",
                "dead lift" to "deadlift",
                "rdl" to "romanian deadlift",
                "sldl" to "stiff leg deadlift",
                "ohp" to "overhead press",
                "cgbp" to "close grip bench press",
                "ghr" to "glute ham raise",
                "t2b" to "toe to bar",
                "skierg" to "ski erg",
                "qrope" to "q rope",
                "pull down" to "pulldown",
                "push down" to "pushdown",
                "press down" to "pressdown",
                "kick back" to "kickback",
                "roll out" to "rollout",
                "skullcrusher" to "skull crusher",
                "bentover" to "bent over",
                "flye" to "fly",
                "marching" to "march",
                "calve" to "calf",
                "paused" to "pause",
                "abdominal" to "ab",
                "tib" to "tibialis",
                "quadricep" to "quad",
                "hammie" to "hamstring",
                "ham" to "hamstring",
            )
            .map { (from, to) -> from.split(' ') to to.split(' ') }
            .sortedByDescending { it.first.size }
            .groupBy { it.first.first() }

    fun read(text: String?): List<String> {
        val plain =
            text
                ?.trim { it <= ' ' }
                ?.lowercase()
                ?.replace("’", "")
                ?.replace("'", "")
                ?.split(*separators)
                ?.filter { it.isNotEmpty() }
                ?.map(::singular) ?: return emptyList()
        val out = mutableListOf<String>()
        var at = 0
        while (at < plain.size) {
            val found =
                phrases[plain[at]]?.firstOrNull { (from, _) ->
                    at + from.size <= plain.size && plain.subList(at, at + from.size) == from
                }
            if (found == null) out += plain[at++]
            else {
                // "glute ham raise" keeps its own name.
                if (plain[at] == "ham" && at > 0 && plain[at - 1] == "glute") out += "ham"
                else out += found.second
                at += found.first.size
            }
        }
        return out
    }

    private fun singular(word: String): String =
        when {
            word == "calves" -> "calf"
            word == "abs" -> "ab"
            word == "ups" -> "up"
            word.length < 4 || !word.endsWith('s') -> word
            word.endsWith("ies") -> word.dropLast(3) + "y"
            word.endsWith("ches") ||
                word.endsWith("shes") ||
                word.endsWith("xes") ||
                word.endsWith("sses") -> word.dropLast(2)
            word.endsWith("ss") || word.endsWith("us") || word.endsWith("is") -> word
            else -> word.dropLast(1)
        }
}
