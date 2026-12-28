package org.racedaydreams.coach

import kotlinx.serialization.json.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.time.DayOfWeek

/**
 * The goal form's answers exactly as entered, including ones that would not save yet.
 *
 * This is the version 1 document both platforms keep in `onboarding_draft`, so a draft from an
 * earlier version or a restored backup still opens. The `*Text` fields hold input that the typed
 * fields cannot; Android's forms before 0.38 did not write them.
 */
data class GoalFormDraft(
    val distance: RaceDistance,
    val raceName: String,
    val raceDate: String,
    val mode: GoalMode,
    val targetTime: String,
    val strategy: TrainingStrategy,
    val runningDays: Set<DayOfWeek>,
    val runsPerWeek: String,
    val longRunDay: DayOfWeek?,
    val gymDays: Set<DayOfWeek>,
    val schedule: ScheduleType,
    val units: UnitSystem,
    /** A specific race, with its date. HYROX races are added in Your races instead. */
    val event: Boolean = false,
    /** Where setup was left, 0 to 3. */
    val step: Int = 0,
) {
    fun encode(): String =
        buildJsonObject {
                put("version", 1)
                put("step", step)
                put("distance", distance.name)
                put("event", event)
                put("raceName", raceName)
                put("raceDate", validDate())
                put("raceDateText", raceDate)
                put("goalMode", mode.name)
                put("targetTime", targetTime)
                put("strategy", strategy.name)
                put("runningDays", days(runningDays))
                put("runsPerWeek", runsPerWeek.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: 3)
                put("runsPerWeekText", runsPerWeek)
                put("longRunDay", longRunDay?.name)
                put("gymDays", days(gymDays))
                put("scheduleType", schedule.name)
                put("units", units.name)
            }
            .toString()

    private fun validDate() = raceDate.trim().takeIf(ISO_DATE::matches)

    private fun days(values: Set<DayOfWeek>) =
        JsonArray(values.sortedBy { it.getValue() }.map { JsonPrimitive(it.name) })

    companion object {
        private val ISO_DATE = Regex("\\d{4}-\\d{2}-\\d{2}")

        /** An unreadable draft is ignored; the form then starts from the saved goal. */
        fun decode(text: String?): GoalFormDraft? =
            text?.let {
                runCatching {
                        val json = Json.parseToJsonElement(it).jsonObject
                        require(json.getValue("version").jsonPrimitive.int == 1)
                        fun text(key: String) = json.getValue(key).jsonPrimitive.content
                        fun optional(key: String) = json[key]?.jsonPrimitive?.contentOrNull
                        fun days(key: String) =
                            json
                                .getValue(key)
                                .jsonArray
                                .map { day -> DayOfWeek.valueOf(day.jsonPrimitive.content) }
                                .toSet()
                        GoalFormDraft(
                            RaceDistance.valueOf(text("distance")),
                            text("raceName"),
                            optional("raceDateText") ?: optional("raceDate").orEmpty(),
                            GoalMode.valueOf(text("goalMode")),
                            text("targetTime"),
                            TrainingStrategy.valueOf(text("strategy")),
                            days("runningDays"),
                            optional("runsPerWeekText") ?: text("runsPerWeek"),
                            optional("longRunDay")?.let(DayOfWeek::valueOf),
                            days("gymDays"),
                            ScheduleType.valueOf(text("scheduleType")),
                            UnitSystem.valueOf(text("units")),
                            // Before 0.35.1 the iPhone form had no such choice, only the fields.
                            optional("event") == "true" ||
                                optional("raceDateText").orEmpty().isNotBlank(),
                            optional("step")?.toIntOrNull()?.takeIf { it in 0..3 } ?: 0,
                        )
                    }
                    .getOrNull()
            }
    }
}

/** First-time setup was left part-way through the goal form, and its answers can be reopened. */
internal fun CoachUiState.goalSetupUnfinished(): Boolean =
    !loading && profile == null && GoalFormDraft.decode(draft) != null
