package preview

/** Prototype of the proposed page rules, so they can be tested before anything is built. Not app code. */
enum class Content { DAY, RUN, STRENGTH, CLIMB, RUN_WEEK, STRENGTH_WEEK, RACE, CLIMB_PROGRESS, WEEK_PLAN, REST }

enum class Sport(val next: Content, val progress: Content) {
    RUN(Content.RUN, Content.RUN_WEEK), STRENGTH(Content.STRENGTH, Content.STRENGTH_WEEK), CLIMB(Content.CLIMB, Content.CLIMB_PROGRESS)
}

/** Facts the snapshot already holds. [available] is content with something true to show at this size. */
data class Facts(
    val left: List<Sport> = emptyList(),
    /** Finished today, oldest first. */
    val done: List<Sport> = emptyList(),
    val restDay: Boolean = false,
    val raceDays: Int? = null,
    val racePriority: Char = 'A',
    val available: Set<Content> = Content.entries.toSet(),
)

data class Pick(val content: Content, val why: String)

object Policy {
    fun raceWindow(priority: Char) = when (priority) { 'A' -> 14; 'B' -> 7; else -> 2 }

    /** The first rule whose content is both chosen and available wins. Null means the "nothing to show" page. */
    fun smart(f: Facts, chosen: List<Content>): Pick? {
        val ok = chosen.filter { it in f.available }
        val picks = sequence {
            if (f.raceDays == 0) yield(Pick(Content.RACE, "It is race day"))
            if (f.left.isNotEmpty()) {
                val why = if (f.done.isNotEmpty()) "You have more to do today" else "This is next today"
                if (f.left.size > 1 || f.done.isNotEmpty()) yield(Pick(Content.DAY, why))
                f.left.forEach { yield(Pick(it.next, why)) }
                yield(Pick(Content.DAY, why))
            }
            if (f.raceDays != null && f.raceDays in 1..raceWindow(f.racePriority)) yield(Pick(Content.RACE, "Your race is close"))
            if (f.left.isEmpty()) f.done.asReversed().distinct().forEach { yield(Pick(it.progress, "Today's training is done")) }
            if (f.restDay) yield(Pick(Content.REST, "Today is a rest day"))
            ok.forEach { yield(Pick(it, "First in your list")) }
        }
        return picks.firstOrNull { it.content in ok }
    }

    /** Pages start again at the first each day; the same time always gives the same page. */
    fun rotating(chosen: List<Content>, available: Set<Content>, minutesIntoDay: Int, interval: Int): Content? =
        chosen.filter { it in available }.let { if (it.isEmpty()) null else it[minutesIntoDay / interval % it.size] }

    const val HOLD_MINUTES = 120

    /** A page the person chose stays for two hours, unless it no longer has anything true to show. */
    fun held(page: Content?, ageMinutes: Int, available: Set<Content>) = page != null && ageMinutes in 0 until HOLD_MINUTES && page in available
}
