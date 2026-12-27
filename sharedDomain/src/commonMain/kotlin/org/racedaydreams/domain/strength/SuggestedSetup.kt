package org.racedaydreams.domain.strength

import kotlin.math.abs
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.Instant

/**
 * 0.36 (UX-11): what a workout or programme form can start from, using only what the athlete has
 * already set or recorded. Each value names where it came from, every one can be changed, and
 * nothing here is saved: changing a form never changes the current programme.
 */
data class SuggestedSetup(
    val experience: GymProgramme.Experience? = null,
    val equipment: Set<Equipment> = emptySet(),
    val minutes: Int? = null,
    val source: Source = Source.NOTHING,
    /** Finished workouts the suggestion rests on; zero when it comes from a programme. */
    val workouts: Int = 0,
) {
    enum class Source {
        NOTHING,
        PROGRAMME,
        WORKOUTS,
    }

    val known: Boolean
        get() = experience != null || equipment.isNotEmpty() || minutes != null

    /** One sentence naming only what was suggested, or null when nothing was. */
    fun explanation(): String? {
        if (!known) return null
        val parts = buildList {
            if (experience != null) add("level")
            if (equipment.isNotEmpty()) add("equipment")
            if (minutes != null) add("session length")
        }
        val list =
            if (parts.size < 2) parts[0]
            else parts.dropLast(1).joinToString() + " and " + parts.last()
        val from =
            if (source == Source.PROGRAMME) "your current programme"
            else "your last $workouts workouts"
        return "Suggested from $from: $list. Change anything that is different this time."
    }

    /** The chips a Gym Now form selects for [equipment]. A broad chip needs broad evidence. */
    fun labels(): List<String> {
        if (equipment.isEmpty()) return listOf(EquipmentChoices.BODYWEIGHT)
        val machines =
            equipment.count { it.group() == ExerciseMetadata.EquipmentGroup.MACHINES } >= MACHINES
        val cables = Equipment.CABLE_STATION in equipment
        val gym =
            machines && cables && Equipment.BARBELL in equipment && Equipment.DUMBBELLS in equipment
        val named =
            GymProgramme.SUPPORTED_EQUIPMENT.filter { label ->
                when (label) {
                    EquipmentChoices.BODYWEIGHT -> true
                    "full gym" -> gym
                    "machines" -> machines
                    "cables" -> cables
                    else -> {
                        val needed = GymNowWorkouts.capabilities(setOf(label))
                        needed.isNotEmpty() && equipment.containsAll(needed)
                    }
                }
            }
        if (!gym) return named
        // "Full gym" already includes the ordinary items; only what it leaves out is added.
        val included = GymNowWorkouts.capabilities(setOf("full gym"))
        return named.filter {
            it == "full gym" || !included.containsAll(GymNowWorkouts.capabilities(setOf(it)))
        }
    }

    companion object {
        private const val WINDOW_DAYS = 180
        private const val MIN_WORKOUTS = 3
        private const val MACHINES = 3
        private const val INTERMEDIATE_WORKOUTS = 24
        private const val INTERMEDIATE_WEEKS = 12
        private const val DAY = 86_400L

        /**
         * The current programme answers first, because the athlete chose those settings. Otherwise
         * at least three finished workouts from the last 180 days are read:
         * - equipment is only what every way of doing a recorded exercise needs;
         * - regular training in 12 different weeks suggests intermediate. Experienced is never
         *   suggested, because records cannot show technique;
         * - length is the middle recorded duration, to the nearest preset.
         */
        fun of(
            programme: StrengthProgramme.Settings?,
            history: List<StrengthSession>,
            now: Instant,
        ): SuggestedSetup {
            if (programme != null)
                return SuggestedSetup(
                    programme.experience(),
                    programme.equipment(),
                    programme.sessionMinutes(),
                    Source.PROGRAMME,
                )
            val from = now.getEpochSecond() - WINDOW_DAYS * DAY
            val recent =
                history.filter { session ->
                    session.startedAt().getEpochSecond() in from..now.getEpochSecond() &&
                        session.exercises().any { row ->
                            row.sets().any { it.countsAsWorkingSet() }
                        }
                }
            if (recent.size < MIN_WORKOUTS) return SuggestedSetup()
            val equipment =
                recent
                    .flatMap { it.exercises() }
                    .map { it.exercise().id() }
                    .distinct()
                    .mapNotNull { ExerciseMetadataCatalog.find(it)?.equipment()?.alternatives() }
                    .flatMap { setups -> setups.reduce { a, b -> a.intersect(b) } }
                    .toSet()
            val weeks =
                recent.map { it.startedAt().getEpochSecond().floorDiv(7 * DAY) }.distinct().size
            val lengths =
                recent
                    .filter { it.hasRecordedDuration() }
                    .map { (it.duration().getSeconds() / 60).toInt() }
                    .filter { it in 10..180 }
                    .sorted()
            return SuggestedSetup(
                GymProgramme.Experience.INTERMEDIATE.takeIf {
                    recent.size >= INTERMEDIATE_WORKOUTS && weeks >= INTERMEDIATE_WEEKS
                },
                equipment,
                lengths
                    .takeIf { it.size >= MIN_WORKOUTS }
                    ?.let { it[it.size / 2] }
                    ?.let { typical ->
                        SessionPlan.PRESET_MINUTES.minByOrNull { abs(it - typical) }
                    },
                Source.WORKOUTS,
                recent.size,
            )
        }
    }
}
